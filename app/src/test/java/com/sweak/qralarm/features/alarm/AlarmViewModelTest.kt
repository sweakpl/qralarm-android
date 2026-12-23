package com.sweak.qralarm.features.alarm

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.sweak.qralarm.core.domain.alarm.Alarm
import com.sweak.qralarm.core.domain.alarm.AlarmMuter
import com.sweak.qralarm.core.domain.alarm.AlarmsRepository
import com.sweak.qralarm.core.domain.alarm.DismissAlarm
import com.sweak.qralarm.core.domain.alarm.SnoozeAlarm
import com.sweak.qralarm.core.domain.fixture.alarm
import com.sweak.qralarm.core.ui.model.PermissionsDialogState
import com.sweak.qralarm.fixture.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val alarmsRepository = mockk<AlarmsRepository>()
    private val alarmMuter = mockk<AlarmMuter>(relaxUnitFun = true)

    private fun viewModel(alarm: Alarm): AlarmViewModel {
        every { alarmsRepository.getAlarmFlow(ALARM_ID) } returns MutableStateFlow(alarm)

        return AlarmViewModel(
            idOfAlarm = ALARM_ID,
            isTransient = false,
            alarmsRepository = alarmsRepository,
            snoozeAlarm = mockk<SnoozeAlarm>(),
            dismissAlarm = mockk<DismissAlarm>(),
            alarmMuter = alarmMuter
        )
    }

    private fun TestScope.collectBackendEvents(
        viewModel: AlarmViewModel,
        onBackendEvent: (AlarmScreenBackendEvent) -> Unit = {}
    ): List<AlarmScreenBackendEvent> {
        val backendEvents = mutableListOf<AlarmScreenBackendEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.backendEvents.collect {
                backendEvents.add(it)
                onBackendEvent(it)
            }
        }
        return backendEvents
    }

    // Changes the state while an event is still being handled, which makes an `update` in progress
    // run its lambda again. Repeating the same change leaves an equal state, so it reruns only once.
    private fun changeState(viewModel: AlarmViewModel, isDeniedDialogVisible: Boolean) {
        viewModel.onEvent(
            AlarmScreenUserEvent.CameraPermissionDeniedDialogVisible(
                isVisible = isDeniedDialogVisible
            )
        )
    }

    private fun tryStopAlarm(viewModel: AlarmViewModel, cameraPermissionStatus: Boolean) =
        viewModel.onEvent(AlarmScreenUserEvent.TryStopAlarm(cameraPermissionStatus))

    @Test
    fun `given the camera permission is granted, when stopping an alarm with a code, then it is muted and the code scan is requested`() =
        runTest {
            // Given
            val viewModel = viewModel(ALARM_WITH_CODE)
            val backendEvents = collectBackendEvents(viewModel)

            // When
            tryStopAlarm(viewModel, cameraPermissionStatus = true)

            // Then
            verify(exactly = 1) { alarmMuter.muteTemporarily(durationInSeconds = 15) }
            assertThat(backendEvents).containsExactly(
                AlarmScreenBackendEvent.RequestCodeScanToStopAlarm
            )
            assertThat(viewModel.state.value.permissionsDialogState)
                .isEqualTo(PermissionsDialogState())
        }

    @Test
    fun `given the camera permission is missing, when stopping an alarm with a code, then it is muted and the dialog shows`() =
        runTest {
            // Given
            val viewModel = viewModel(ALARM_WITH_CODE)
            val backendEvents = collectBackendEvents(viewModel)

            // When
            tryStopAlarm(viewModel, cameraPermissionStatus = false)

            // Then
            verify(exactly = 1) { alarmMuter.muteTemporarily(durationInSeconds = 15) }
            assertThat(backendEvents).isEmpty()
            assertThat(viewModel.state.value.permissionsDialogState)
                .isEqualTo(PermissionsDialogState(isVisible = true, cameraPermissionState = false))
        }

    @Test
    fun `given the dialog shows, when the camera permission gets granted, then only the dialog is refreshed`() =
        runTest {
            // Given
            val viewModel = viewModel(ALARM_WITH_CODE)
            val backendEvents = collectBackendEvents(viewModel)
            tryStopAlarm(viewModel, cameraPermissionStatus = false)
            val backendEventsBeforeGrant = backendEvents.toList()

            // When
            tryStopAlarm(viewModel, cameraPermissionStatus = true)

            // Then
            assertThat(backendEvents).isEqualTo(backendEventsBeforeGrant)
            assertThat(viewModel.state.value.permissionsDialogState)
                .isEqualTo(PermissionsDialogState(isVisible = true, cameraPermissionState = true))
        }

    @Test
    fun `given the dialog shows the permission as granted, when it finishes, then it hides and the code scan is requested`() =
        runTest {
            // Given
            val viewModel = viewModel(ALARM_WITH_CODE)
            val backendEvents = collectBackendEvents(viewModel)
            tryStopAlarm(viewModel, cameraPermissionStatus = false)
            tryStopAlarm(viewModel, cameraPermissionStatus = true)

            // When
            tryStopAlarm(viewModel, cameraPermissionStatus = true)

            // Then
            assertThat(backendEvents).containsExactly(
                AlarmScreenBackendEvent.RequestCodeScanToStopAlarm
            )
            assertThat(viewModel.state.value.permissionsDialogState)
                .isEqualTo(PermissionsDialogState())
        }

    @Test
    fun `when the state changes while the stop is being handled, then every effect still happens once`() =
        runTest {
            // Given
            val viewModel = viewModel(ALARM_WITH_CODE)
            every { alarmMuter.muteTemporarily(any()) } answers {
                changeState(viewModel, isDeniedDialogVisible = true)
            }
            val backendEvents = collectBackendEvents(
                viewModel = viewModel,
                onBackendEvent = { changeState(viewModel, isDeniedDialogVisible = false) }
            )

            // When
            tryStopAlarm(viewModel, cameraPermissionStatus = false)
            tryStopAlarm(viewModel, cameraPermissionStatus = true)
            tryStopAlarm(viewModel, cameraPermissionStatus = true)

            // Then
            assertThat(backendEvents).containsExactly(
                AlarmScreenBackendEvent.RequestCodeScanToStopAlarm
            )
            verify(exactly = 1) { alarmMuter.muteTemporarily(durationInSeconds = 15) }
        }

    private companion object {
        const val ALARM_ID = 1L

        val ALARM_WITH_CODE = alarm(isUsingCode = true, isAlarmRunning = true).copy(
            alarmId = ALARM_ID,
            temporaryMuteDurationInSeconds = 15
        )
    }
}
