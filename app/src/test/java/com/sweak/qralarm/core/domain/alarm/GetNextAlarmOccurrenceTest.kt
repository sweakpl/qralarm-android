package com.sweak.qralarm.core.domain.alarm

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.sweak.qralarm.core.domain.fixture.TEST_ZONE
import com.sweak.qralarm.core.domain.fixture.epochMillisAt
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

class GetNextAlarmOccurrenceTest {

    @Test
    fun `given one-time alarm dated before the spring-forward night, when getting next occurrence after it, then it keeps its wall-clock time`() {
        // Given
        val now = SPRING_FORWARD_SUNDAY.atTime(10, 0).atZone(TEST_ZONE)

        // When
        val result = getNextAlarmOccurrence(
            hourOfDay = 2,
            minute = 30,
            repeatingMode = Alarm.RepeatingMode.Once,
            onlyOnceAlarmDateInMillis = epochMillisAt(SPRING_FORWARD_SUNDAY.minusDays(2).atTime(2, 30)),
            skipUntilTimeInMillis = null,
            now = now
        )

        // Then
        assertThat(result).isEqualTo(
            SPRING_FORWARD_SUNDAY.plusDays(1).atTime(2, 30).atZone(TEST_ZONE)
        )
    }

    @Test
    fun `given repeating alarm and a day passed over in the spring-forward gap, when getting next occurrence, then it keeps its wall-clock time`() {
        // Given
        val now = SPRING_FORWARD_SUNDAY.minusDays(1).atTime(10, 0).atZone(TEST_ZONE)

        // When
        val result = getNextAlarmOccurrence(
            hourOfDay = 2,
            minute = 30,
            repeatingMode = Alarm.RepeatingMode.Days(listOf(DayOfWeek.MONDAY)),
            onlyOnceAlarmDateInMillis = 0L,
            skipUntilTimeInMillis = null,
            now = now
        )

        // Then
        assertThat(result).isEqualTo(
            SPRING_FORWARD_SUNDAY.plusDays(1).atTime(2, 30).atZone(TEST_ZONE)
        )
    }

    @Test
    fun `given the repeated hour after clocks fall back, when getting next occurrence later in that hour, then it is today`() {
        // Given
        val now = ZonedDateTime.ofLocal(
            FALL_BACK_SUNDAY.atTime(2, 15),
            TEST_ZONE,
            ZoneOffset.ofHours(1)
        )

        // When
        val result = getNextAlarmOccurrence(
            hourOfDay = 2,
            minute = 30,
            repeatingMode = Alarm.RepeatingMode.Days(listOf(DayOfWeek.SUNDAY)),
            onlyOnceAlarmDateInMillis = 0L,
            skipUntilTimeInMillis = null,
            now = now
        )

        // Then
        assertThat(result.toInstant()).isEqualTo(
            FALL_BACK_SUNDAY.atTime(2, 30).toInstant(ZoneOffset.ofHours(1))
        )
    }

    private companion object {
        val SPRING_FORWARD_SUNDAY: LocalDate = LocalDate.of(2026, 3, 29)
        val FALL_BACK_SUNDAY: LocalDate = LocalDate.of(2026, 10, 25)
    }
}
