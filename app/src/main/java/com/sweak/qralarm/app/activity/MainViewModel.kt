package com.sweak.qralarm.app.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sweak.qralarm.core.domain.alarm.AlarmRingingState
import com.sweak.qralarm.core.domain.alarm.AlarmsRepository
import com.sweak.qralarm.core.domain.alarm.CodesRepository
import com.sweak.qralarm.core.domain.alarm.MigrateCustomRingtonesToDeviceProtectedStorage
import com.sweak.qralarm.core.domain.alarm.RescheduleAlarms
import com.sweak.qralarm.core.domain.user.EMERGENCY_DEFAULT_REQUIRED_MATCHES
import com.sweak.qralarm.core.domain.user.ShouldShowWhatsNew
import com.sweak.qralarm.core.domain.user.UserDataRepository
import com.sweak.qralarm.core.domain.user.WHATS_NEW_VERSION_CODE
import com.sweak.qralarm.features.emergency.settings.util.EMERGENCY_AVAILABLE_REQUIRED_MATCHES
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val alarmsRepository: AlarmsRepository,
    private val alarmRingingState: AlarmRingingState,
    private val codesRepository: CodesRepository,
    private val rescheduleAlarms: RescheduleAlarms,
    private val shouldShowWhatsNew: ShouldShowWhatsNew,
    private val migrateCustomRingtonesToDeviceProtectedStorage: MigrateCustomRingtonesToDeviceProtectedStorage
) : ViewModel() {

    private var _state = MutableStateFlow(MainActivityState())
    val state = _state.asStateFlow()

    private val backendEventsChannel = Channel<MainActivityBackendEvent>()
    val backendEvents = backendEventsChannel.receiveAsFlow()

    private var activeAlarmsObservationJob: Job? = null

    init {
        viewModelScope.launch {
            rescheduleAlarms(rescheduleAlarmsIfMissedByFiveMinutes = false)
            codesRepository.migrateLegacyDefaultAlarmCode()
            migrateCustomRingtonesToDeviceProtectedStorage()
            migrateToNewEmergencyRequiredMatches()

            val isIntroductionFinished = userDataRepository.isIntroductionFinished.first()
            val isWhatsNewDialogVisible = shouldShowWhatsNew()

            _state.update { currentState ->
                currentState.copy(
                    shouldShowSplashScreen = false,
                    isIntroductionFinished = isIntroductionFinished,
                    isWhatsNewDialogVisible = isWhatsNewDialogVisible
                )
            }
        }

        viewModelScope.launch {
            userDataRepository.theme.collect { theme ->
                _state.update { currentState ->
                    currentState.copy(theme = theme)
                }
            }
        }
    }

    private suspend fun migrateToNewEmergencyRequiredMatches() {
        val currentEmergencyRequiredMatches = userDataRepository.emergencyRequiredMatches.first()

        if (currentEmergencyRequiredMatches !in EMERGENCY_AVAILABLE_REQUIRED_MATCHES) {
            userDataRepository.setEmergencyRequiredMatches(
                matches = EMERGENCY_DEFAULT_REQUIRED_MATCHES
            )
        }
    }

    private suspend fun observeActiveAlarms() {
        alarmsRepository.getAllAlarms().collect { alarms ->
            alarms.firstOrNull { alarm ->
                alarm.isAlarmRunning || alarm.snoozeConfig.isAlarmSnoozed
            }?.let { activeAlarm ->
                if (activeAlarm.isAlarmRunning && !alarmRingingState.isAnyAlarmRinging) {
                    alarmsRepository.setAlarmRunning(
                        alarmId = activeAlarm.alarmId,
                        running = false
                    )
                    return@let
                }

                backendEventsChannel.send(
                    MainActivityBackendEvent.NavigateToActiveAlarm(
                        alarmId = activeAlarm.alarmId
                    )
                )
            }
        }
    }

    fun onEvent(event: MainActivityUserEvent) {
        when (event) {
            is MainActivityUserEvent.OnResumed -> {
                activeAlarmsObservationJob?.cancel()
                activeAlarmsObservationJob = viewModelScope.launch { observeActiveAlarms() }
            }

            is MainActivityUserEvent.OnPaused -> {
                activeAlarmsObservationJob?.cancel()
                activeAlarmsObservationJob = null
            }

            is MainActivityUserEvent.OnOnboardingFinished -> viewModelScope.launch {
                userDataRepository.setIntroductionFinished(finished = true)
            }

            is MainActivityUserEvent.OnWhatsNewDialogDismissed -> viewModelScope.launch {
                userDataRepository.setWhatsNewLastShownVersionCode(WHATS_NEW_VERSION_CODE)
                _state.update { it.copy(isWhatsNewDialogVisible = false) }
            }
        }
    }
}
