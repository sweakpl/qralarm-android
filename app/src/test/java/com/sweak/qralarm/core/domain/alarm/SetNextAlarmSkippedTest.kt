package com.sweak.qralarm.core.domain.alarm

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.sweak.qralarm.core.domain.fake.FakeAlarmsRepository
import com.sweak.qralarm.core.domain.fixture.alarm
import io.mockk.coEvery
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SetNextAlarmSkippedTest {

    private val alarmsRepository = FakeAlarmsRepository()
    private val alarmScheduler = mockk<AlarmScheduler>(relaxUnitFun = true)
    private val rescheduleAlarms = mockk<RescheduleAlarms>(relaxed = true)
    private val setNextAlarmSkipped = SetNextAlarmSkipped(
        alarmsRepository = alarmsRepository,
        alarmScheduler = alarmScheduler,
        rescheduleAlarms = rescheduleAlarms
    )

    @Test
    fun `given alarm with nothing skipped, when skipping, then it is skipped until its next occurrence`() = runTest {
        // Given
        val alarmId = alarmsRepository.addOrEditAlarm(
            alarm(nextAlarmTimeInMillis = 1_000, skipAlarmUntilTimeInMillis = null)
        )

        // When
        setNextAlarmSkipped(alarmId = alarmId, skipped = true)

        // Then
        assertThat(alarmsRepository.getAlarm(alarmId)?.skipAlarmUntilTimeInMillis)
            .isEqualTo(1_000L)
    }

    @Test
    fun `given alarm with a skipped occurrence, when undoing the skip, then nothing is skipped`() = runTest {
        // Given
        val alarmId = alarmsRepository.addOrEditAlarm(
            alarm(nextAlarmTimeInMillis = 2_000, skipAlarmUntilTimeInMillis = 1_000)
        )

        // When
        setNextAlarmSkipped(alarmId = alarmId, skipped = false)

        // Then
        assertThat(alarmsRepository.getAlarm(alarmId)?.skipAlarmUntilTimeInMillis).isNull()
    }

    @Test
    fun `given an alarm, when skipping, then the upcoming notification is cancelled before rescheduling`() = runTest {
        // Given
        val alarmId = alarmsRepository.addOrEditAlarm(alarm())

        // When
        setNextAlarmSkipped(alarmId = alarmId, skipped = true)

        // Then
        coVerifyOrder {
            alarmScheduler.cancelUpcomingAlarmNotification(alarmId)
            rescheduleAlarms()
        }
    }

    @Test
    fun `given alarm with nothing skipped, when skipping, then the skip is saved before rescheduling`() = runTest {
        // Given
        val alarmId = alarmsRepository.addOrEditAlarm(
            alarm(nextAlarmTimeInMillis = 1_000, skipAlarmUntilTimeInMillis = null)
        )
        var skippedUntilWhenRescheduling: Long? = null
        coEvery { rescheduleAlarms() } coAnswers {
            skippedUntilWhenRescheduling =
                alarmsRepository.getAlarm(alarmId)?.skipAlarmUntilTimeInMillis
        }

        // When
        setNextAlarmSkipped(alarmId = alarmId, skipped = true)

        // Then
        assertThat(skippedUntilWhenRescheduling).isEqualTo(1_000L)
    }
}
