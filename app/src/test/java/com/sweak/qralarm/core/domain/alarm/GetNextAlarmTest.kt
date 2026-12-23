package com.sweak.qralarm.core.domain.alarm

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.sweak.qralarm.core.domain.fake.FakeAlarmsRepository
import com.sweak.qralarm.core.domain.fixture.alarm
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetNextAlarmTest {

    private val alarmsRepository = FakeAlarmsRepository()

    private val getNextAlarm = GetNextAlarm(alarmsRepository = alarmsRepository)

    private suspend fun store(alarm: Alarm): Alarm =
        alarmsRepository.getAlarm(alarmsRepository.addOrEditAlarm(alarm))!!

    @Test
    fun `given no alarms, when the next alarm is read, then there is none`() = runTest {
        // When
        val nextAlarm = getNextAlarm()

        // Then
        assertThat(nextAlarm).isNull()
    }

    @Test
    fun `given only a disabled alarm that is not snoozed, when the next alarm is read, then there is none`() =
        runTest {
            // Given
            store(
                alarm(
                    isAlarmEnabled = false,
                    nextAlarmTimeInMillis = 1_000L,
                    isAlarmSnoozed = false,
                    nextSnoozedAlarmTimeInMillis = 2_000L
                )
            )

            // When
            val nextAlarm = getNextAlarm()

            // Then
            assertThat(nextAlarm).isNull()
        }

    @Test
    fun `given several enabled alarms, when the next alarm is read, then it is the earliest one`() =
        runTest {
            // Given
            store(alarm(isAlarmEnabled = true, nextAlarmTimeInMillis = 3_000L))
            val earliest = store(alarm(isAlarmEnabled = true, nextAlarmTimeInMillis = 2_000L))
            store(alarm(isAlarmEnabled = false, nextAlarmTimeInMillis = 1_000L))

            // When
            val nextAlarm = getNextAlarm()

            // Then
            assertThat(nextAlarm).isEqualTo(
                GetNextAlarm.NextAlarm.Regular(timeInMillis = 2_000L, alarm = earliest)
            )
        }

    @Test
    fun `given a disabled snoozed alarm earlier than an enabled one, when the next alarm is read, then it is the snooze`() =
        runTest {
            // Given
            store(alarm(isAlarmEnabled = true, nextAlarmTimeInMillis = 3_000L))
            store(
                alarm(
                    isAlarmEnabled = false,
                    nextAlarmTimeInMillis = 1_000L,
                    isAlarmSnoozed = true,
                    nextSnoozedAlarmTimeInMillis = 2_000L
                )
            )

            // When
            val nextAlarm = getNextAlarm()

            // Then
            assertThat(nextAlarm).isEqualTo(
                GetNextAlarm.NextAlarm.Snoozed(timeInMillis = 2_000L)
            )
        }

    @Test
    fun `given a snooze at the time of an enabled alarm, when the next alarm is read, then the snooze wins`() =
        runTest {
            // Given
            store(alarm(isAlarmEnabled = true, nextAlarmTimeInMillis = 2_000L))
            store(
                alarm(
                    isAlarmEnabled = false,
                    isAlarmSnoozed = true,
                    nextSnoozedAlarmTimeInMillis = 2_000L
                )
            )

            // When
            val nextAlarm = getNextAlarm()

            // Then
            assertThat(nextAlarm).isEqualTo(
                GetNextAlarm.NextAlarm.Snoozed(timeInMillis = 2_000L)
            )
        }
}
