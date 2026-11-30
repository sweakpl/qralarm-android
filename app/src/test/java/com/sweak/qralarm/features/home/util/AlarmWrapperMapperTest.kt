package com.sweak.qralarm.features.home.util

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.extracting
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.sweak.qralarm.core.domain.alarm.Alarm
import com.sweak.qralarm.core.domain.alarm.CanManipulateAlarm
import com.sweak.qralarm.core.domain.fake.FakeAlarmsRepository
import com.sweak.qralarm.core.domain.fixture.alarm
import com.sweak.qralarm.core.domain.fixture.epochMillisAt
import com.sweak.qralarm.core.domain.fixture.fixedClock
import com.sweak.qralarm.core.ui.model.AlarmRepeatingScheduleWrapper
import com.sweak.qralarm.core.ui.model.AlarmRepeatingScheduleWrapper.AlarmRepeatingMode.MON_FRI
import com.sweak.qralarm.core.ui.model.AlarmRepeatingScheduleWrapper.AlarmRepeatingMode.ONLY_ONCE
import com.sweak.qralarm.features.home.components.model.AlarmWrapper
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class AlarmWrapperMapperTest {

    private val alarmsRepository = FakeAlarmsRepository()
    private val clock = fixedClock(TODAY.atTime(6, 0))
    private val mapper = AlarmWrapperMapper(
        canManipulateAlarm = CanManipulateAlarm(alarmsRepository = alarmsRepository, clock = clock),
        clock = clock
    )

    private suspend fun map(alarm: Alarm): AlarmWrapper {
        val alarmId = alarmsRepository.addOrEditAlarm(alarm)

        return mapper.toAlarmWrappers(
            alarms = listOf(alarm.copy(alarmId = alarmId))
        ).single()
    }

    @Test
    fun `given a one-time alarm, when mapping, then its details are kept`() = runTest {
        // Given
        val alarm = alarm(
            alarmHourOfDay = 7,
            alarmMinute = 30,
            isAlarmEnabled = true,
            repeatingMode = Alarm.RepeatingMode.Once,
            nextAlarmTimeInMillis = epochMillisAt(TODAY.atTime(7, 30)),
            isUsingCode = true
        ).copy(alarmLabel = "Work")

        // When
        val result = map(alarm)

        // Then
        assertThat(result).isEqualTo(
            AlarmWrapper(
                alarmId = 1,
                alarmHourOfDay = 7,
                alarmMinute = 30,
                alarmLabel = "Work",
                nextAlarmTimeInMillis = epochMillisAt(TODAY.atTime(7, 30)),
                alarmRepeatingScheduleWrapper =
                    AlarmRepeatingScheduleWrapper(alarmRepeatingMode = ONLY_ONCE),
                isAlarmEnabled = true,
                isCodeEnabled = true,
                skipNextAlarmConfig = AlarmWrapper.SkipNextAlarmConfig(
                    isSkippingSupported = false,
                    isSkippingNextAlarm = false
                ),
                isEmergencyAvailable = false
            )
        )
    }

    @Test
    fun `given alarms in any order, when mapping, then they are sorted by the time of day`() =
        runTest {
            // Given
            val alarms = listOf(
                alarm(alarmHourOfDay = 22, alarmMinute = 0),
                alarm(alarmHourOfDay = 7, alarmMinute = 45),
                alarm(alarmHourOfDay = 7, alarmMinute = 15)
            )

            // When
            val result = mapper.toAlarmWrappers(alarms = alarms)

            // Then
            assertThat(result).extracting { it.alarmHourOfDay to it.alarmMinute }
                .containsExactly(7 to 15, 7 to 45, 22 to 0)
        }

    @Test
    fun `given an enabled repeating alarm, when mapping, then skipping is supported`() = runTest {
        // Given
        val alarm = alarm(isAlarmEnabled = true, repeatingMode = WORKDAYS)

        // When
        val result = map(alarm)

        // Then
        assertThat(result.alarmRepeatingScheduleWrapper.alarmRepeatingMode).isEqualTo(MON_FRI)
        assertThat(result.skipNextAlarmConfig.isSkippingSupported).isTrue()
    }

    @Test
    fun `given a disabled repeating alarm, when mapping, then skipping is not supported`() =
        runTest {
            // Given
            val alarm = alarm(isAlarmEnabled = false, repeatingMode = WORKDAYS)

            // When
            val result = map(alarm)

            // Then
            assertThat(result.skipNextAlarmConfig.isSkippingSupported).isFalse()
        }

    @Test
    fun `given the skipped occurrence is still ahead, when mapping, then the next alarm is skipped`() =
        runTest {
            // Given
            val alarm = alarm(skipAlarmUntilTimeInMillis = epochMillisAt(TODAY.atTime(6, 1)))

            // When
            val result = map(alarm)

            // Then
            assertThat(result.skipNextAlarmConfig.isSkippingNextAlarm).isTrue()
        }

    @Test
    fun `given the skipped occurrence is now, when mapping, then the next alarm is not skipped`() =
        runTest {
            // Given
            val alarm = alarm(skipAlarmUntilTimeInMillis = epochMillisAt(TODAY.atTime(6, 0)))

            // When
            val result = map(alarm)

            // Then
            assertThat(result.skipNextAlarmConfig.isSkippingNextAlarm).isFalse()
        }

    @Test
    fun `given the cancel lock is active and the emergency task is on, when mapping, then the emergency is available`() =
        runTest {
            // Given
            val alarm = LOCKED_ALARM.copy(isEmergencyTaskEnabled = true)

            // When
            val result = map(alarm)

            // Then
            assertThat(result.isEmergencyAvailable).isTrue()
        }

    @Test
    fun `given the cancel lock is active and the emergency task is off, when mapping, then the emergency is not available`() =
        runTest {
            // Given
            val alarm = LOCKED_ALARM.copy(isEmergencyTaskEnabled = false)

            // When
            val result = map(alarm)

            // Then
            assertThat(result.isEmergencyAvailable).isFalse()
        }

    @Test
    fun `given the cancel lock is not active yet and the emergency task is on, when mapping, then the emergency is not available`() =
        runTest {
            // Given
            val alarm = LOCKED_ALARM.copy(
                isEmergencyTaskEnabled = true,
                nextAlarmTimeInMillis = epochMillisAt(TODAY.atTime(9, 0))
            )

            // When
            val result = map(alarm)

            // Then
            assertThat(result.isEmergencyAvailable).isFalse()
        }

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 1, 10)

        val WORKDAYS = Alarm.RepeatingMode.Days(
            repeatingDaysOfWeek = listOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY
            )
        )

        val LOCKED_ALARM = alarm(
            isAlarmEnabled = true,
            isUsingCode = true,
            cancelLockDurationInMinutes = 60,
            nextAlarmTimeInMillis = epochMillisAt(TODAY.atTime(6, 30))
        )
    }
}
