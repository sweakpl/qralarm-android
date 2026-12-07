package com.sweak.qralarm.features.home

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.extracting
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.sweak.qralarm.alarm.QRAlarmManager
import com.sweak.qralarm.core.domain.alarm.Alarm
import com.sweak.qralarm.core.domain.alarm.AlarmScheduler
import com.sweak.qralarm.core.domain.alarm.AlarmsRepository
import com.sweak.qralarm.core.domain.alarm.CanManipulateAlarm
import com.sweak.qralarm.core.domain.alarm.CopyAlarm
import com.sweak.qralarm.core.domain.alarm.DeleteAlarm
import com.sweak.qralarm.core.domain.alarm.DisableAlarm
import com.sweak.qralarm.core.domain.alarm.RescheduleAlarms
import com.sweak.qralarm.core.domain.alarm.SetAlarm
import com.sweak.qralarm.core.domain.fixture.alarm
import com.sweak.qralarm.core.domain.fixture.epochMillisAt
import com.sweak.qralarm.core.domain.fixture.fixedClock
import com.sweak.qralarm.core.domain.user.UserDataRepository
import com.sweak.qralarm.core.domain.user.model.OptimizationGuideState
import com.sweak.qralarm.core.ui.AlarmSaveMarker
import com.sweak.qralarm.core.ui.model.PermissionsDialogState
import com.sweak.qralarm.core.ui.permissions.RequiredPermissionsGate
import com.sweak.qralarm.features.home.util.AlarmWrapperMapper
import com.sweak.qralarm.fixture.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val clock = fixedClock(TODAY.atTime(6, 0))
    private val alarms = MutableStateFlow(emptyList<Alarm>())

    private val alarmsRepository = mockk<AlarmsRepository>(relaxUnitFun = true) {
        every { getAllAlarms() } returns alarms
    }
    private val userDataRepository = mockk<UserDataRepository>(relaxUnitFun = true) {
        every { optimizationGuideState } returns flowOf(OptimizationGuideState.HAS_BEEN_SEEN)
        every { isAlarmMissedDetected } returns flowOf(false)
    }
    private val alarmScheduler = mockk<AlarmScheduler> {
        every { canScheduleExactAlarms() } returns true
        every { canUseFullScreenIntent() } returns true
    }
    private val setAlarm = mockk<SetAlarm>()
    private val alarmSaveMarker = AlarmSaveMarker()
    private val canManipulateAlarm = mockk<CanManipulateAlarm> {
        coEvery { this@mockk(alarmId = any()) } returns true
    }

    private fun viewModel() = HomeViewModel(
        alarmsRepository = alarmsRepository,
        qrAlarmManager = mockk<QRAlarmManager>(),
        userDataRepository = userDataRepository,
        rescheduleAlarms = mockk<RescheduleAlarms>(),
        setAlarm = setAlarm,
        disableAlarm = mockk<DisableAlarm>(),
        canManipulateAlarm = canManipulateAlarm,
        deleteAlarm = mockk<DeleteAlarm>(),
        copyAlarm = mockk<CopyAlarm>(),
        alarmSaveMarker = alarmSaveMarker,
        requiredPermissionsGate = RequiredPermissionsGate(alarmScheduler = alarmScheduler),
        alarmWrapperMapper = AlarmWrapperMapper(
            canManipulateAlarm = canManipulateAlarm,
            clock = clock
        ),
        clock = clock
    )

    private fun TestScope.collectBackendEvents(viewModel: HomeViewModel) {
        backgroundScope.launch { viewModel.backendEvents.collect { } }
    }

    private fun tryEnableAlarm(
        viewModel: HomeViewModel,
        alarmId: Long? = ALARM_ID,
        enabled: Boolean? = true,
        notificationsPermissionStatus: Boolean = true
    ) = viewModel.onEvent(
        HomeScreenUserEvent.TryChangeAlarmEnabled(
            alarmId = alarmId,
            enabled = enabled,
            cameraPermissionStatus = true,
            notificationsPermissionStatus = notificationsPermissionStatus
        )
    )

    @Test
    fun `given enabled and disabled alarms, when they load, then they are split and the loading ends`() =
        runTest(testDispatcher) {
            // Given
            alarms.value = listOf(
                alarm(isAlarmEnabled = true).copy(alarmId = 1),
                alarm(isAlarmEnabled = false).copy(alarmId = 2)
            )

            // When
            val state = viewModel().state.value

            // Then
            assertThat(state.isLoading).isFalse()
            assertThat(state.activeAlarmWrappers).extracting { it.alarmId }.containsExactly(1L)
            assertThat(state.nonActiveAlarmWrappers).extracting { it.alarmId }.containsExactly(2L)
            assertThat(state.upcomingAlarmMessage).isNull()
        }

    @Test
    fun `given a new alarm is being saved, when it appears, then its upcoming message shows after the delay`() =
        runTest(testDispatcher) {
            // Given
            val existingAlarm = alarm(isAlarmEnabled = true).copy(alarmId = 1)
            val newAlarm = alarm(
                isAlarmEnabled = true,
                nextAlarmTimeInMillis = epochMillisAt(TODAY.atTime(7, 30))
            ).copy(alarmId = 2)
            alarms.value = listOf(existingAlarm)
            val viewModel = viewModel()
            alarmSaveMarker.markSaveStarted(idOfAlarmToEdit = 0)

            // When
            alarms.value = listOf(existingAlarm, newAlarm)
            val messageBeforeDelay = viewModel.state.value.upcomingAlarmMessage
            advanceTimeBy(501.milliseconds)

            // Then
            assertThat(messageBeforeDelay).isNull()
            assertThat(viewModel.state.value.upcomingAlarmMessage).isEqualTo(
                HomeScreenState.UpcomingAlarmMessage(
                    alarmContentHash = newAlarm.hashCode(),
                    alarmId = 2,
                    daysHoursAndMinutesUntilAlarm = Triple(0, 1, 30)
                )
            )
        }

    @Test
    fun `given an edited alarm is being saved, when the alarms change, then its upcoming message shows`() =
        runTest(testDispatcher) {
            // Given
            val editedAlarm = alarm(isAlarmEnabled = false).copy(alarmId = 1)
            val otherAlarm = alarm(isAlarmEnabled = true).copy(alarmId = 2)
            alarms.value = listOf(otherAlarm, editedAlarm)
            val viewModel = viewModel()
            alarmSaveMarker.markSaveStarted(idOfAlarmToEdit = 1)

            // When
            alarms.value = listOf(otherAlarm, editedAlarm.copy(isAlarmEnabled = true))
            advanceTimeBy(501.milliseconds)

            // Then
            assertThat(viewModel.state.value.upcomingAlarmMessage?.alarmId).isEqualTo(1L)
        }

    @Test
    fun `given nothing was being edited, when the alarms change, then no upcoming message shows`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = viewModel()

            // When
            alarms.value = listOf(alarm(isAlarmEnabled = true).copy(alarmId = 1))

            // Then
            assertThat(viewModel.state.value.activeAlarmWrappers)
                .extracting { it.alarmId }.containsExactly(1L)
            assertThat(viewModel.state.value.upcomingAlarmMessage).isNull()
        }

    @Test
    fun `given adding an alarm was left without saving, when an alarm is copied, then no upcoming message shows`() =
        runTest(testDispatcher) {
            // Given
            val sourceAlarm = alarm(isAlarmEnabled = true).copy(alarmId = 1)
            alarms.value = listOf(sourceAlarm)
            val viewModel = viewModel()
            collectBackendEvents(viewModel)
            viewModel.onEvent(HomeScreenUserEvent.AddNewAlarm)

            // When
            alarms.value = listOf(sourceAlarm, sourceAlarm.copy(alarmId = 2, isAlarmEnabled = false))
            advanceTimeBy(501.milliseconds)

            // Then
            assertThat(viewModel.state.value.nonActiveAlarmWrappers)
                .extracting { it.alarmId }.containsExactly(2L)
            assertThat(viewModel.state.value.upcomingAlarmMessage).isNull()
        }

    @Test
    fun `given editing an alarm was left without saving, when another alarm is disabled, then no upcoming message shows`() =
        runTest(testDispatcher) {
            // Given
            val notEditedAlarm = alarm(isAlarmEnabled = true).copy(alarmId = 1)
            val otherAlarm = alarm(isAlarmEnabled = true).copy(alarmId = 2)
            alarms.value = listOf(notEditedAlarm, otherAlarm)
            val viewModel = viewModel()
            collectBackendEvents(viewModel)
            viewModel.onEvent(HomeScreenUserEvent.EditAlarmClicked(alarmId = 1))

            // When
            alarms.value = listOf(notEditedAlarm, otherAlarm.copy(isAlarmEnabled = false))
            advanceTimeBy(501.milliseconds)

            // Then
            assertThat(viewModel.state.value.nonActiveAlarmWrappers)
                .extracting { it.alarmId }.containsExactly(2L)
            assertThat(viewModel.state.value.upcomingAlarmMessage).isNull()
        }

    @Test
    fun `given all permissions are granted, when enabling an alarm, then it is set and its upcoming message shows`() =
        runTest(testDispatcher) {
            // Given
            val enabledAlarm = givenAlarmCanBeSet()
            val viewModel = viewModel()

            // When
            tryEnableAlarm(viewModel)

            // Then
            coVerify(exactly = 1) {
                setAlarm(alarmId = ALARM_ID, isReschedulingMissedAlarm = false)
            }
            assertThat(viewModel.state.value.upcomingAlarmMessage).isEqualTo(
                HomeScreenState.UpcomingAlarmMessage(
                    alarmContentHash = enabledAlarm.hashCode(),
                    alarmId = ALARM_ID,
                    daysHoursAndMinutesUntilAlarm = Triple(0, 1, 30)
                )
            )
        }

    @Test
    fun `given enabling an alarm waits for a permission, when it gets granted, then that alarm is set`() =
        runTest(testDispatcher) {
            // Given
            givenAlarmCanBeSet()
            val viewModel = viewModel()
            tryEnableAlarm(viewModel, notificationsPermissionStatus = false)
            val isDialogVisibleWhileMissing = viewModel.state.value.permissionsDialogState.isVisible

            // When
            repeat(2) { tryEnableAlarm(viewModel, alarmId = null, enabled = null) }

            // Then
            assertThat(isDialogVisibleWhileMissing).isTrue()
            coVerify(exactly = 1) {
                setAlarm(alarmId = ALARM_ID, isReschedulingMissedAlarm = false)
            }
            assertThat(viewModel.state.value.permissionsDialogState)
                .isEqualTo(PermissionsDialogState())
        }

    @Test
    fun `given no alarm waits to be enabled, when the permissions are checked again, then nothing is set`() =
        runTest(testDispatcher) {
            // Given
            givenAlarmCanBeSet()
            val viewModel = viewModel()
            tryEnableAlarm(viewModel)

            // When
            tryEnableAlarm(viewModel, alarmId = null, enabled = null)

            // Then
            coVerify(exactly = 1) {
                setAlarm(alarmId = ALARM_ID, isReschedulingMissedAlarm = false)
            }
        }

    private fun givenAlarmCanBeSet(): Alarm {
        val nextAlarmTimeInMillis = epochMillisAt(TODAY.atTime(7, 30))
        val enabledAlarm = alarm(
            isAlarmEnabled = true,
            nextAlarmTimeInMillis = nextAlarmTimeInMillis
        ).copy(alarmId = ALARM_ID)

        alarms.value = listOf(enabledAlarm.copy(isAlarmEnabled = false))
        coEvery { alarmsRepository.getAlarm(ALARM_ID) } returns enabledAlarm
        coEvery { setAlarm(alarmId = ALARM_ID, isReschedulingMissedAlarm = false) } returns
                SetAlarm.Result.Success(alarmTimInMillis = nextAlarmTimeInMillis)

        return enabledAlarm
    }

    private companion object {
        const val ALARM_ID = 1L
        val TODAY: LocalDate = LocalDate.of(2026, 1, 10)
    }
}
