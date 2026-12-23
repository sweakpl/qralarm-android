package com.sweak.qralarm.features.emergency.task

import com.sweak.qralarm.core.domain.alarm.AlarmMuter
import com.sweak.qralarm.core.domain.alarm.AlarmNotifier
import com.sweak.qralarm.core.domain.alarm.AlarmRingingState
import com.sweak.qralarm.core.domain.alarm.DismissAlarm
import com.sweak.qralarm.core.domain.user.UserDataRepository
import com.sweak.qralarm.fixture.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class EmergencyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val alarmRingingState = mockk<AlarmRingingState>()
    private val userDataRepository = mockk<UserDataRepository>()
    private val alarmMuter = mockk<AlarmMuter>(relaxUnitFun = true)

    private fun viewModel(
        requiredMatches: Int,
        isAnyAlarmRinging: Boolean
    ): EmergencyViewModel {
        every { userDataRepository.emergencyRequiredMatches } returns flowOf(requiredMatches)
        every { userDataRepository.emergencySliderRange } returns flowOf(1..100)
        every { alarmRingingState.isAnyAlarmRinging } returns isAnyAlarmRinging

        return EmergencyViewModel(
            idOfAlarmToCancel = 1L,
            dismissAlarm = mockk<DismissAlarm>(),
            alarmRingingState = alarmRingingState,
            userDataRepository = userDataRepository,
            alarmNotifier = mockk<AlarmNotifier>(),
            alarmMuter = alarmMuter
        )
    }

    private fun selectTargetValue(viewModel: EmergencyViewModel) {
        val targetValue = viewModel.state.value.emergencyTaskConfig.targetValue
        viewModel.onEvent(EmergencyScreenUserEvent.OnTaskValueChanged(targetValue))
        viewModel.onEvent(EmergencyScreenUserEvent.OnTaskValueSelected)
    }

    @Test
    fun `given a ringing alarm, when a value is matched with more matches remaining, then the alarm is muted`() =
        runTest {
            // Given
            val viewModel = viewModel(requiredMatches = 3, isAnyAlarmRinging = true)

            // When
            selectTargetValue(viewModel)

            // Then
            verify(exactly = 1) { alarmMuter.muteForEmergencyTask() }
        }

    @Test
    fun `given no ringing alarm, when a value is matched, then nothing is muted`() =
        runTest {
            // Given
            val viewModel = viewModel(requiredMatches = 3, isAnyAlarmRinging = false)

            // When
            selectTargetValue(viewModel)

            // Then
            verify(exactly = 0) { alarmMuter.muteForEmergencyTask() }
        }
}
