package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.sweak.qralarm.core.domain.alarm.AddOrEditAlarm
import com.sweak.qralarm.core.domain.alarm.Alarm.Ringtone
import com.sweak.qralarm.core.domain.alarm.AlarmScheduler
import com.sweak.qralarm.core.domain.alarm.CodesRepository
import com.sweak.qralarm.core.domain.alarm.SetAlarm
import com.sweak.qralarm.core.domain.fixture.fixedClock
import com.sweak.qralarm.core.domain.user.UserDataRepository
import com.sweak.qralarm.core.domain.user.model.OptimizationGuideState
import com.sweak.qralarm.core.ui.AlarmSaveMarker
import com.sweak.qralarm.core.ui.permissions.RequiredPermissionsGate
import com.sweak.qralarm.core.ui.sound.AlarmRingtonePlayer
import com.sweak.qralarm.features.add_edit_alarm.fake.FakeAlarmDraftHandle
import com.sweak.qralarm.features.add_edit_alarm.model.AlarmDraft
import com.sweak.qralarm.features.add_edit_alarm.util.AlarmDraftMapper
import com.sweak.qralarm.features.add_edit_alarm.util.AlarmScheduleCalculator
import com.sweak.qralarm.features.add_edit_alarm.util.RingtonePreviewController
import com.sweak.qralarm.fixture.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class AddEditAlarmViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val onPreviewCompleted = slot<(Boolean) -> Unit>()
    private val alarmRingtonePlayer = mockk<AlarmRingtonePlayer>(relaxed = true) {
        every {
            playAlarmRingtonePreview(
                ringtone = any(),
                onPreviewCompleted = capture(onPreviewCompleted)
            )
        } returns Unit
    }
    private val userDataRepository = mockk<UserDataRepository>(relaxed = true) {
        every { temporaryScannedCode } returns MutableStateFlow(null)
        every { optimizationGuideState } returns flowOf(OptimizationGuideState.HAS_BEEN_SEEN)
    }
    private val codesRepository = mockk<CodesRepository> {
        every { getDefaultAlarmCodeFlow() } returns flowOf(null)
    }
    private val alarmSaveMarker = AlarmSaveMarker()
    private val addOrEditAlarm = mockk<AddOrEditAlarm>()
    private val setAlarm = mockk<SetAlarm>()
    private val alarmScheduler = mockk<AlarmScheduler>(relaxUnitFun = true) {
        every { canScheduleExactAlarms() } returns true
        every { canUseFullScreenIntent() } returns true
    }

    private fun viewModel(
        idOfAlarmToEdit: Long,
        alarmDraftHandle: FakeAlarmDraftHandle
    ): AddEditAlarmViewModel {
        val clock = fixedClock(LocalDateTime.of(2026, 11, 16, 6, 0))
        val alarmScheduleCalculator = AlarmScheduleCalculator(clock)

        return AddEditAlarmViewModel(
            idOfAlarm = idOfAlarmToEdit,
            alarmDraftHandle = alarmDraftHandle,
            ringtonePreviewController = RingtonePreviewController(alarmRingtonePlayer),
            userDataRepository = userDataRepository,
            codesRepository = codesRepository,
            alarmScheduler = alarmScheduler,
            addOrEditAlarm = addOrEditAlarm,
            alarmSaveMarker = alarmSaveMarker,
            deleteAlarm = mockk(),
            setAlarm = setAlarm,
            alarmScheduleCalculator = alarmScheduleCalculator,
            alarmDraftMapper = AlarmDraftMapper(alarmScheduleCalculator, clock),
            requiredPermissionsGate = RequiredPermissionsGate(alarmScheduler = alarmScheduler)
        )
    }

    private fun TestScope.collectBackendEvents(
        viewModel: AddEditAlarmViewModel
    ): List<AddEditAlarmScreenBackendEvent> {
        val backendEvents = mutableListOf<AddEditAlarmScreenBackendEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.backendEvents.toList(backendEvents)
        }
        return backendEvents
    }

    @Test
    fun `given the flow is still loading, when it finishes, then the screen leaves loading with the available ringtones`() {
        // Given
        coEvery { alarmRingtonePlayer.isSystemDefaultAlarmRingtoneAvailable() } returns false
        val alarmDraftHandle = FakeAlarmDraftHandle(AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0))
        alarmDraftHandle.isLoading.value = true
        val viewModel = viewModel(idOfAlarmToEdit = 5, alarmDraftHandle = alarmDraftHandle)
        assertThat(viewModel.state.value.ui.isLoading).isTrue()

        // When
        alarmDraftHandle.isLoading.value = false

        // Then
        val state = viewModel.state.value
        assertThat(state.ui.isLoading).isFalse()
        assertThat(state.ui.isEditingExistingAlarm).isTrue()
        assertThat(state.availableRingtonesWithPlaybackState).isEqualTo(
            (Ringtone.entries - Ringtone.SYSTEM_DEFAULT).associateWith { false }
        )
    }

    @Test
    fun `given an existing alarm with unsaved changes, when cancel is clicked, then the discard dialog is shown`() =
        runTest {
            // Given
            val alarmDraftHandle = FakeAlarmDraftHandle(
                AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0)
            )
            alarmDraftHandle.hasUnsavedChanges = true
            val viewModel = viewModel(idOfAlarmToEdit = 5, alarmDraftHandle = alarmDraftHandle)
            val backendEvents = collectBackendEvents(viewModel)

            // When
            viewModel.onEvent(AddEditAlarmScreenUserEvent.OnCancelClicked)

            // Then
            assertThat(viewModel.state.value.ui.isDiscardAlarmChangesDialogVisible).isTrue()
            assertThat(backendEvents).isEqualTo(emptyList())
        }

    @Test
    fun `given a new alarm with unsaved changes, when cancel is clicked, then the changes are discarded without asking`() =
        runTest {
            // Given
            val alarmDraftHandle = FakeAlarmDraftHandle(
                AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0)
            )
            alarmDraftHandle.hasUnsavedChanges = true
            val viewModel = viewModel(idOfAlarmToEdit = 0, alarmDraftHandle = alarmDraftHandle)
            val backendEvents = collectBackendEvents(viewModel)

            // When
            viewModel.onEvent(AddEditAlarmScreenUserEvent.OnCancelClicked)

            // Then
            assertThat(viewModel.state.value.ui.isDiscardAlarmChangesDialogVisible).isFalse()
            assertThat(backendEvents).containsExactly(
                AddEditAlarmScreenBackendEvent.AlarmChangesDiscarded
            )
        }

    @Test
    fun `given a new alarm, when it is saved, then it is marked as saved before it is written`() =
        runTest {
            // Given
            var markerAtWrite: AlarmSaveMarker.SavedAlarm? = null
            coEvery {
                addOrEditAlarm(alarm = any(), temporaryCustomRingtoneContentUriString = any())
            } answers {
                markerAtWrite = alarmSaveMarker.consume()
                AddOrEditAlarm.Result.Success(alarmId = 7)
            }
            coEvery { setAlarm(alarmId = 7, isReschedulingMissedAlarm = false) } returns
                    SetAlarm.Result.Success(alarmTimInMillis = 0)
            val viewModel = viewModel(
                idOfAlarmToEdit = 0,
                alarmDraftHandle = FakeAlarmDraftHandle(
                    AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0)
                )
            )
            val backendEvents = collectBackendEvents(viewModel)

            // When
            viewModel.onEvent(
                AddEditAlarmScreenUserEvent.TrySaveAlarm(
                    cameraPermissionStatus = true,
                    notificationsPermissionStatus = true
                )
            )

            // Then
            assertThat(markerAtWrite).isEqualTo(AlarmSaveMarker.SavedAlarm.New)
            assertThat(backendEvents).containsExactly(AddEditAlarmScreenBackendEvent.AlarmSaved)
        }

    @Test
    fun `given an existing alarm with unsaved changes, when its changes are discarded, then nothing is marked as saved`() =
        runTest {
            // Given
            val alarmDraftHandle = FakeAlarmDraftHandle(
                AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0)
            )
            alarmDraftHandle.hasUnsavedChanges = true
            val viewModel = viewModel(idOfAlarmToEdit = 5, alarmDraftHandle = alarmDraftHandle)
            viewModel.onEvent(AddEditAlarmScreenUserEvent.OnCancelClicked)

            // When
            viewModel.onEvent(AddEditAlarmScreenUserEvent.ConfirmDiscardAlarmChanges)

            // Then
            assertThat(alarmSaveMarker.consume()).isNull()
        }

    @Test
    fun `given a ringtone preview is playing, when a ringtone config is selected, then the preview stops`() {
        // Given
        coEvery { alarmRingtonePlayer.isSystemDefaultAlarmRingtoneAvailable() } returns true
        val alarmDraftHandle = FakeAlarmDraftHandle(
            AlarmDraft(
                alarmHourOfDay = 7,
                alarmMinute = 0,
                ringtone = Ringtone.GENTLE_GUITAR,
                alarmVolumePercentage = null
            )
        )
        val viewModel = viewModel(idOfAlarmToEdit = 5, alarmDraftHandle = alarmDraftHandle)
        viewModel.onEvent(
            AddEditAlarmScreenUserEvent.ToggleAlarmRingtonePlayback(ringtone = Ringtone.KALIMBA)
        )
        assertThat(viewModel.state.value.availableRingtonesWithPlaybackState[Ringtone.KALIMBA])
            .isEqualTo(true)

        // When
        viewModel.onEvent(
            AddEditAlarmScreenUserEvent.AlarmRingtoneConfigSelected(
                newRingtone = Ringtone.KALIMBA,
                newAlarmVolumePercentage = 80
            )
        )

        // Then
        val state = viewModel.state.value
        assertThat(state.availableRingtonesWithPlaybackState.values.none { it }).isTrue()
        assertThat(state.draft.ringtone).isEqualTo(Ringtone.KALIMBA)
        assertThat(state.draft.alarmVolumePercentage).isEqualTo(80)
    }

    @Test
    fun `given a ringtone preview is playing, when its playback fails, then the error is reported and nothing is playing`() =
        runTest {
            // Given
            coEvery { alarmRingtonePlayer.isSystemDefaultAlarmRingtoneAvailable() } returns true
            val alarmDraftHandle = FakeAlarmDraftHandle(
                AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0)
            )
            val viewModel = viewModel(idOfAlarmToEdit = 5, alarmDraftHandle = alarmDraftHandle)
            val backendEvents = collectBackendEvents(viewModel)
            viewModel.onEvent(
                AddEditAlarmScreenUserEvent.ToggleAlarmRingtonePlayback(ringtone = Ringtone.KALIMBA)
            )

            // When
            onPreviewCompleted.captured(true)

            // Then
            assertThat(backendEvents).containsExactly(
                AddEditAlarmScreenBackendEvent.AlarmRingtonePreviewPlaybackError
            )
            assertThat(viewModel.state.value.availableRingtonesWithPlaybackState.values.none { it })
                .isTrue()
        }

    @Test
    fun `given the vibration sheet is open, when an intensity is previewed, then it vibrates once and the draft is unchanged`() {
        // Given
        val alarmDraftHandle = FakeAlarmDraftHandle(
            AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0, vibrationIntensityPercentage = 100)
        )
        val viewModel = viewModel(idOfAlarmToEdit = 5, alarmDraftHandle = alarmDraftHandle)
        viewModel.onEvent(
            AddEditAlarmScreenUserEvent.ChooseVibrationIntensityDialogVisible(isVisible = true)
        )

        // When
        viewModel.onEvent(
            AddEditAlarmScreenUserEvent.PreviewVibration(vibrationIntensityPercentage = 30)
        )

        // Then
        verify(exactly = 1) { alarmRingtonePlayer.vibrateOnce(intensityPercentage = 30) }
        assertThat(viewModel.state.value.draft.vibrationIntensityPercentage).isEqualTo(100)
        assertThat(viewModel.state.value.ui.isChooseVibrationIntensityDialogVisible).isTrue()
    }

    @Test
    fun `given the vibration sheet is open, when an intensity is selected, then the draft is updated, the preview stops and the sheet closes`() {
        // Given
        val alarmDraftHandle = FakeAlarmDraftHandle(
            AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0, vibrationIntensityPercentage = 100)
        )
        val viewModel = viewModel(idOfAlarmToEdit = 5, alarmDraftHandle = alarmDraftHandle)
        viewModel.onEvent(
            AddEditAlarmScreenUserEvent.ChooseVibrationIntensityDialogVisible(isVisible = true)
        )

        // When
        viewModel.onEvent(
            AddEditAlarmScreenUserEvent.VibrationIntensitySelected(
                newVibrationIntensityPercentage = 30
            )
        )

        // Then
        verify(exactly = 1) { alarmRingtonePlayer.stop() }
        assertThat(viewModel.state.value.draft.vibrationIntensityPercentage).isEqualTo(30)
        assertThat(viewModel.state.value.ui.isChooseVibrationIntensityDialogVisible).isFalse()
    }

    @Test
    fun `given a device that cannot vary vibration strength, when the screen loads, then vibration intensity is not supported`() {
        // Given
        every { alarmRingtonePlayer.isVibrationIntensitySupported } returns false

        // When
        val viewModel = viewModel(
            idOfAlarmToEdit = 5,
            alarmDraftHandle = FakeAlarmDraftHandle(AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0))
        )

        // Then
        assertThat(viewModel.state.value.ui.isLoading).isFalse()
        assertThat(viewModel.state.value.ui.isVibrationIntensitySupported).isFalse()
    }

    @Test
    fun `given a device that can vary vibration strength, when the screen loads, then vibration intensity is supported`() {
        // Given
        every { alarmRingtonePlayer.isVibrationIntensitySupported } returns true

        // When
        val viewModel = viewModel(
            idOfAlarmToEdit = 5,
            alarmDraftHandle = FakeAlarmDraftHandle(AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0))
        )

        // Then
        assertThat(viewModel.state.value.ui.isLoading).isFalse()
        assertThat(viewModel.state.value.ui.isVibrationIntensitySupported).isTrue()
    }

    @Test
    fun `given vibrations are off, when they are switched on, then the intensity is the maximum`() {
        // Given
        val alarmDraftHandle = FakeAlarmDraftHandle(
            AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0, vibrationIntensityPercentage = 0)
        )
        val viewModel = viewModel(idOfAlarmToEdit = 5, alarmDraftHandle = alarmDraftHandle)

        // When
        viewModel.onEvent(AddEditAlarmScreenUserEvent.VibrationsEnabledChanged(areEnabled = true))

        // Then
        assertThat(viewModel.state.value.draft.vibrationIntensityPercentage).isEqualTo(100)
    }

    @Test
    fun `given vibrations are on, when they are switched off, then the intensity is zero`() {
        // Given
        val alarmDraftHandle = FakeAlarmDraftHandle(
            AlarmDraft(alarmHourOfDay = 7, alarmMinute = 0, vibrationIntensityPercentage = 40)
        )
        val viewModel = viewModel(idOfAlarmToEdit = 5, alarmDraftHandle = alarmDraftHandle)

        // When
        viewModel.onEvent(AddEditAlarmScreenUserEvent.VibrationsEnabledChanged(areEnabled = false))

        // Then
        assertThat(viewModel.state.value.draft.vibrationIntensityPercentage).isEqualTo(0)
    }
}
