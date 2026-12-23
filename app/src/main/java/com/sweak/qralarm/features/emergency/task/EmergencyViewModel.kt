package com.sweak.qralarm.features.emergency.task

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sweak.qralarm.core.domain.alarm.AlarmMuter
import com.sweak.qralarm.core.domain.alarm.AlarmNotifier
import com.sweak.qralarm.core.domain.alarm.AlarmRingingState
import com.sweak.qralarm.core.domain.alarm.DismissAlarm
import com.sweak.qralarm.core.domain.alarm.EMERGENCY_TASK_ALARM_MUTE_DURATION_IN_SECONDS
import com.sweak.qralarm.core.domain.user.UserDataRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@HiltViewModel(assistedFactory = EmergencyViewModel.Factory::class)
class EmergencyViewModel @AssistedInject constructor(
    @Assisted private val idOfAlarmToCancel: Long,
    private val dismissAlarm: DismissAlarm,
    private val alarmRingingState: AlarmRingingState,
    private val userDataRepository: UserDataRepository,
    private val alarmNotifier: AlarmNotifier,
    private val alarmMuter: AlarmMuter
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(idOfAlarmToCancel: Long): EmergencyViewModel
    }

    private var _state = MutableStateFlow(EmergencyScreenState())
    val state = _state.asStateFlow()

    private val backendEventsChannel = Channel<EmergencyScreenBackendEvent>()
    val backendEvents = backendEventsChannel.receiveAsFlow()

    private var alarmMuteIndicationJob: Job? = null

    init {
        viewModelScope.launch {
            val requiredMatches = userDataRepository.emergencyRequiredMatches.first()
            val valueRange = userDataRepository.emergencySliderRange.first()
            val targetValue = Random.nextInt(range = valueRange)
            var currentValue = Random.nextInt(range = valueRange)

            while (currentValue == targetValue) {
                // Ensure current value is not equal to target value
                currentValue = Random.nextInt(range = valueRange)
            }

            _state.update { currentState ->
                currentState.copy(
                    emergencyTaskConfig = currentState.emergencyTaskConfig.copy(
                        valueRange = valueRange,
                        targetValue = targetValue,
                        currentValue = currentValue,
                        remainingMatches = requiredMatches,
                        isCompleted = false
                    )
                )
            }
        }
    }

    fun onEvent(event: EmergencyScreenUserEvent) {
        when (event) {
            is EmergencyScreenUserEvent.OnTaskStarted -> {
                _state.update { currentState ->
                    currentState.copy(isTaskStarted = true)
                }
            }

            is EmergencyScreenUserEvent.OnTaskValueChanged -> {
                _state.update { currentState ->
                    currentState.copy(
                        emergencyTaskConfig = currentState.emergencyTaskConfig.copy(
                            currentValue = event.value
                        )
                    )
                }
            }

            is EmergencyScreenUserEvent.OnTaskValueSelected -> {
                val selectedValue = state.value.emergencyTaskConfig.currentValue
                val targetValue = state.value.emergencyTaskConfig.targetValue

                if (selectedValue == targetValue) {
                    val remainingMatches = state.value.emergencyTaskConfig.remainingMatches - 1

                    if (remainingMatches > 0 && alarmRingingState.isAnyAlarmRinging) {
                        indicateAlarmMute()
                    }

                    if (remainingMatches <= 0) {
                        _state.update { currentState ->
                            currentState.copy(
                                emergencyTaskConfig = currentState.emergencyTaskConfig.copy(
                                    isCompleted = true,
                                    remainingMatches = 0
                                )
                            )
                        }

                        completeEmergencyTask()
                    } else {
                        val valueRange = state.value.emergencyTaskConfig.valueRange
                        var newTargetValue = Random.nextInt(range = valueRange)

                        while (newTargetValue == selectedValue) {
                            // Ensure new target value is not equal to current value
                            newTargetValue = Random.nextInt(range = valueRange)
                        }

                        _state.update { currentState ->
                            currentState.copy(
                                emergencyTaskConfig = currentState.emergencyTaskConfig.copy(
                                    targetValue = newTargetValue,
                                    remainingMatches = remainingMatches
                                )
                            )
                        }
                    }
                }
            }

            else -> { /* no-op */
            }
        }
    }

    private fun completeEmergencyTask() = viewModelScope.launch {
        val dismissalResult = if (idOfAlarmToCancel == 0L) {
            null
        } else {
            dismissAlarm(
                alarmId = idOfAlarmToCancel,
                reason = DismissAlarm.Reason.EmergencyTaskCompleted
            )
        }

        delay(1500.milliseconds)

        if (dismissalResult is DismissAlarm.Result.RepeatingAlarmDisabled) {
            alarmNotifier.notifyAboutEmergencyDisabledRepeatingAlarm()
        }

        backendEventsChannel.send(EmergencyScreenBackendEvent.EmergencyTaskCompleted)
    }

    private fun indicateAlarmMute() {
        alarmMuteIndicationJob?.cancel()
        alarmMuteIndicationJob = viewModelScope.launch {
            alarmMuter.muteForEmergencyTask()

            _state.update { currentState ->
                currentState.copy(alarmMuteProgress = 1f)
            }

            repeat(EMERGENCY_TASK_ALARM_MUTE_DURATION_IN_SECONDS) {
                delay(1.seconds)
                _state.update { currentState ->
                    currentState.copy(
                        alarmMuteProgress =
                            0.1f * (EMERGENCY_TASK_ALARM_MUTE_DURATION_IN_SECONDS - it - 1)
                    )
                }
            }

            delay(1.seconds)
        }.also {
            it.invokeOnCompletion {
                alarmMuteIndicationJob = null
                _state.update { currentState ->
                    currentState.copy(alarmMuteProgress = null)
                }
            }
        }
    }
}