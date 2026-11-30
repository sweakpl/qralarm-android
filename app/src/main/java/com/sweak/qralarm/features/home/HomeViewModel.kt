package com.sweak.qralarm.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sweak.qralarm.alarm.QRAlarmManager
import com.sweak.qralarm.core.domain.alarm.Alarm
import com.sweak.qralarm.core.domain.alarm.AlarmsRepository
import com.sweak.qralarm.core.domain.alarm.CanManipulateAlarm
import com.sweak.qralarm.core.domain.alarm.CopyAlarm
import com.sweak.qralarm.core.domain.alarm.DeleteAlarm
import com.sweak.qralarm.core.domain.alarm.DisableAlarm
import com.sweak.qralarm.core.domain.alarm.RescheduleAlarms
import com.sweak.qralarm.core.domain.alarm.SetAlarm
import com.sweak.qralarm.core.domain.user.UserDataRepository
import com.sweak.qralarm.core.domain.user.model.OptimizationGuideState
import com.sweak.qralarm.core.ui.getDaysHoursAndMinutesUntilAlarm
import com.sweak.qralarm.core.ui.model.PermissionsDialogState
import com.sweak.qralarm.core.ui.permissions.RequiredPermissionsGate
import com.sweak.qralarm.features.home.util.AlarmWrapperMapper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val alarmsRepository: AlarmsRepository,
    private val qrAlarmManager: QRAlarmManager,
    private val userDataRepository: UserDataRepository,
    private val rescheduleAlarms: RescheduleAlarms,
    private val setAlarm: SetAlarm,
    private val disableAlarm: DisableAlarm,
    private val canManipulateAlarm: CanManipulateAlarm,
    private val deleteAlarm: DeleteAlarm,
    private val copyAlarm: CopyAlarm,
    private val requiredPermissionsGate: RequiredPermissionsGate,
    private val alarmWrapperMapper: AlarmWrapperMapper,
    private val clock: Clock
) : ViewModel() {

    private var _state = MutableStateFlow(HomeScreenState())
    val state = _state.asStateFlow()

    private val backendEventsChannel = Channel<HomeScreenBackendEvent>()
    val backendEvents = backendEventsChannel.receiveAsFlow()

    private var isTogglingAlarm = false
    private var alarmIdAwaitingPermissions: Long? = null
    private var justEditedAlarm: JustEditedAlarm? = null

    init {
        viewModelScope.launch {
            alarmsRepository.getAllAlarms().collect { allAlarms ->
                val newlyEnabledAlarm = justEditedAlarm?.let { justEditedAlarm ->
                    // Delay added for the alarms list animation to be visible as the Flow update
                    // Comes while the HomeScreen is still hidden behind AddEditAlarmScreen:
                    delay(500.milliseconds)

                    findNewlyEnabledAlarm(allAlarms, justEditedAlarm)
                }

                val (activeAlarms, nonActiveAlarms) = allAlarms.partition { it.isAlarmEnabled }
                val activeAlarmWrappers = alarmWrapperMapper.toAlarmWrappers(activeAlarms)
                val nonActiveAlarmWrappers = alarmWrapperMapper.toAlarmWrappers(nonActiveAlarms)
                val newUpcomingAlarmMessage = newlyEnabledAlarm?.let { getUpcomingAlarmMessage(it) }

                _state.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        activeAlarmWrappers = activeAlarmWrappers,
                        nonActiveAlarmWrappers = nonActiveAlarmWrappers,
                        upcomingAlarmMessage =
                            newUpcomingAlarmMessage ?: currentState.upcomingAlarmMessage
                    )
                }

                justEditedAlarm = null
            }
        }

        viewModelScope.launch {
            val optimizationGuideState = userDataRepository.optimizationGuideState.first()

            if (optimizationGuideState != OptimizationGuideState.HAS_BEEN_SEEN) {
                viewModelScope.launch {
                    userDataRepository.optimizationGuideState.collect { optimizationGuideState ->
                        _state.update { currentState ->
                            currentState.copy(
                                isOptimizationGuideDialogVisible =
                                    optimizationGuideState == OptimizationGuideState.SHOULD_BE_SEEN
                            )
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            userDataRepository.isAlarmMissedDetected.collect { alarmMissedDetected ->
                if (alarmMissedDetected) {
                    _state.update { currentState ->
                        currentState.copy(isAlarmMissedDialogVisible = true)
                    }
                }
            }
        }
    }

    private fun findNewlyEnabledAlarm(
        allAlarms: List<Alarm>,
        justEditedAlarm: JustEditedAlarm
    ): Alarm? {
        return when (justEditedAlarm) {
            is JustEditedAlarm.New -> {
                val previousAlarmIds =
                    (state.value.activeAlarmWrappers + state.value.nonActiveAlarmWrappers)
                        .map { it.alarmId }

                allAlarms.find { it.alarmId !in previousAlarmIds }
            }

            is JustEditedAlarm.Existing -> {
                allAlarms.find { it.alarmId == justEditedAlarm.alarmId && it.isAlarmEnabled }
            }
        }
    }

    private fun getUpcomingAlarmMessage(alarm: Alarm): HomeScreenState.UpcomingAlarmMessage {
        return HomeScreenState.UpcomingAlarmMessage(
            alarmContentHash = alarm.hashCode(),
            alarmId = alarm.alarmId,
            daysHoursAndMinutesUntilAlarm = getDaysHoursAndMinutesUntilAlarm(
                alarmTimeInMillis = alarm.nextAlarmTimeInMillis,
                currentTimeInMillis = clock.millis()
            )
        )
    }

    fun onEvent(event: HomeScreenUserEvent) {
        when (event) {
            is HomeScreenUserEvent.AddNewAlarm -> viewModelScope.launch {
                justEditedAlarm = JustEditedAlarm.New
                backendEventsChannel.send(HomeScreenBackendEvent.RedirectToAddEditAlarm())
            }

            is HomeScreenUserEvent.EditAlarmClicked -> viewModelScope.launch {
                if (canManipulateAlarm(alarmId = event.alarmId)) {
                    justEditedAlarm = JustEditedAlarm.Existing(event.alarmId)
                    backendEventsChannel.send(
                        HomeScreenBackendEvent.RedirectToAddEditAlarm(alarmId = event.alarmId)
                    )
                } else {
                    backendEventsChannel.send(HomeScreenBackendEvent.CanNotEditAlarm)
                }
            }

            is HomeScreenUserEvent.TryChangeAlarmEnabled -> {
                if (event.enabled == false) {
                    if (event.alarmId == null) return

                    viewModelScope.launch {
                        if (event.ignoreCancelLock ||
                            canManipulateAlarm(alarmId = event.alarmId)
                        ) {
                            toggleAlarm(
                                alarmId = event.alarmId,
                                enabled = event.enabled
                            )
                        } else {
                            backendEventsChannel.send(
                                HomeScreenBackendEvent.CanNotDisableAlarm(alarmId = event.alarmId)
                            )
                        }
                    }

                    return
                }

                if (event.alarmId != null && event.enabled != null) {
                    alarmIdAwaitingPermissions = event.alarmId
                } else if (alarmIdAwaitingPermissions == null) {
                    _state.update { currentState ->
                        currentState.copy(permissionsDialogState = PermissionsDialogState())
                    }

                    return
                }

                val isCodeEnabled = state.value.nonActiveAlarmWrappers
                    .find { it.alarmId == event.alarmId }?.isCodeEnabled == true

                val decision = requiredPermissionsGate.evaluate(
                    dialogState = state.value.permissionsDialogState,
                    isCameraPermissionGranted = event.cameraPermissionStatus,
                    isNotificationsPermissionGranted = event.notificationsPermissionStatus,
                    isCameraPermissionRequired = isCodeEnabled
                )

                when (decision) {
                    is RequiredPermissionsGate.Decision.Proceed -> {
                        alarmIdAwaitingPermissions?.let { alarmId ->
                            toggleAlarm(alarmId = alarmId, enabled = true)
                        }

                        _state.update { currentState ->
                            currentState.copy(permissionsDialogState = PermissionsDialogState())
                        }
                    }

                    is RequiredPermissionsGate.Decision.ShowDialog -> {
                        _state.update { currentState ->
                            currentState.copy(permissionsDialogState = decision.dialogState)
                        }
                    }
                }
            }

            is HomeScreenUserEvent.HideMissingPermissionsDialog -> {
                _state.update { currentState ->
                    currentState.copy(permissionsDialogState = PermissionsDialogState())
                }
            }

            is HomeScreenUserEvent.NotificationsPermissionDeniedDialogVisible -> {
                _state.update { currentState ->
                    currentState.copy(
                        isNotificationsPermissionDeniedDialogVisible = event.isVisible
                    )
                }
            }

            is HomeScreenUserEvent.CameraPermissionDeniedDialogVisible -> {
                _state.update { currentState ->
                    currentState.copy(isCameraPermissionDeniedDialogVisible = event.isVisible)
                }
            }

            is HomeScreenUserEvent.OptimizationGuideDialogVisible -> {
                _state.update { currentState ->
                    currentState.copy(isOptimizationGuideDialogVisible = event.isVisible)
                }
            }

            is HomeScreenUserEvent.AlarmMissedDialogVisible -> viewModelScope.launch {
                userDataRepository.setAlarmMissedDetected(detected = false)

                _state.update { currentState ->
                    currentState.copy(isAlarmMissedDialogVisible = event.isVisible)
                }
            }

            is HomeScreenUserEvent.TryDeleteAlarm -> viewModelScope.launch {
                if (canManipulateAlarm(alarmId = event.alarmId)) {
                    _state.update { currentState ->
                        currentState.copy(
                            deleteAlarmDialogState = HomeScreenState.DeleteAlarmDialogState(
                                isVisible = true,
                                alarmId = event.alarmId
                            )
                        )
                    }
                } else {
                    backendEventsChannel.send(HomeScreenBackendEvent.CanNotEditAlarm)
                }
            }

            is HomeScreenUserEvent.HideDeleteAlarmDialog -> {
                _state.update { currentState ->
                    currentState.copy(
                        deleteAlarmDialogState = HomeScreenState.DeleteAlarmDialogState(
                            isVisible = false
                        )
                    )
                }
            }

            is HomeScreenUserEvent.DeleteAlarm -> viewModelScope.launch {
                deleteAlarm(alarmId = event.alarmId)

                _state.update { currentState ->
                    currentState.copy(
                        deleteAlarmDialogState = HomeScreenState.DeleteAlarmDialogState(
                            isVisible = false
                        ),
                        upcomingAlarmMessage =
                            if (currentState.upcomingAlarmMessage?.alarmId == event.alarmId) null
                            else currentState.upcomingAlarmMessage
                    )
                }
            }

            is HomeScreenUserEvent.SkipNextAlarmChanged -> viewModelScope.launch {
                if (canManipulateAlarm(alarmId = event.alarmId)) {
                    alarmsRepository.setSkipNextAlarm(
                        alarmId = event.alarmId,
                        skip = event.skip
                    )
                    qrAlarmManager.cancelUpcomingAlarmNotification(alarmId = event.alarmId)
                    rescheduleAlarms()
                } else {
                    backendEventsChannel.send(HomeScreenBackendEvent.CanNotEditAlarm)
                }
            }

            is HomeScreenUserEvent.CopyAlarm -> viewModelScope.launch {
                copyAlarm(event.alarmId)
            }

            is HomeScreenUserEvent.UpcomingAlarmMessageShown -> {
                _state.update { currentState ->
                    currentState.copy(
                        upcomingAlarmMessage =
                            if (currentState.upcomingAlarmMessage?.alarmContentHash == event.alarmContentHash) {
                                null
                            } else {
                                currentState.upcomingAlarmMessage
                            }
                    )
                }
            }

            else -> { /* no-op */
            }
        }
    }

    private fun toggleAlarm(alarmId: Long, enabled: Boolean) {
        if (isTogglingAlarm) return

        viewModelScope.launch {
            isTogglingAlarm = true
            alarmIdAwaitingPermissions = null

            var setAlarmResult: SetAlarm.Result? = null

            if (enabled) {
                alarmsRepository.setSkipNextAlarm(
                    alarmId = alarmId,
                    skip = false
                )
                setAlarmResult = setAlarm(
                    alarmId = alarmId,
                    isReschedulingMissedAlarm = false
                )
            } else {
                disableAlarm(alarmId = alarmId)

                _state.update { currentState ->
                    currentState.copy(
                        upcomingAlarmMessage =
                            if (currentState.upcomingAlarmMessage?.alarmId == alarmId) null
                            else currentState.upcomingAlarmMessage
                    )
                }
            }

            setAlarmResult?.let { result ->
                if (result is SetAlarm.Result.Success) {
                    val alarm = alarmsRepository.getAlarm(
                        alarmId = alarmId
                    ) ?: return@let

                    val upcomingAlarmMessage = getUpcomingAlarmMessage(alarm)

                    _state.update { currentState ->
                        currentState.copy(upcomingAlarmMessage = upcomingAlarmMessage)
                    }
                }
            }
        }.invokeOnCompletion {
            isTogglingAlarm = false
        }
    }

    private sealed interface JustEditedAlarm {
        data object New : JustEditedAlarm
        data class Existing(val alarmId: Long) : JustEditedAlarm
    }
}
