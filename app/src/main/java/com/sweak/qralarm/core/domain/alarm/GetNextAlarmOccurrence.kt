package com.sweak.qralarm.core.domain.alarm

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * @param onlyOnceAlarmDateInMillis only its date is used, and only by [Alarm.RepeatingMode.Once]
 * @param skipUntilTimeInMillis used only by [Alarm.RepeatingMode.Days]
 */
fun getNextAlarmOccurrence(
    hourOfDay: Int,
    minute: Int,
    repeatingMode: Alarm.RepeatingMode,
    onlyOnceAlarmDateInMillis: Long,
    skipUntilTimeInMillis: Long?,
    now: ZonedDateTime
): ZonedDateTime {
    val alarmTime = LocalTime.of(hourOfDay, minute)

    // Built from the date each time, so that a daylight saving gap does not shift later days
    fun occurrenceOn(date: LocalDate) =
        ZonedDateTime.ofLocal(date.atTime(alarmTime), now.zone, now.offset)

    var date = when (repeatingMode) {
        is Alarm.RepeatingMode.Once ->
            Instant.ofEpochMilli(onlyOnceAlarmDateInMillis).atZone(now.zone).toLocalDate()

        is Alarm.RepeatingMode.Days -> now.toLocalDate()
    }

    fun isValid(occurrence: ZonedDateTime): Boolean {
        if (occurrence <= now) return false

        return when (repeatingMode) {
            is Alarm.RepeatingMode.Once -> true
            is Alarm.RepeatingMode.Days ->
                occurrence.dayOfWeek in repeatingMode.repeatingDaysOfWeek &&
                        (skipUntilTimeInMillis == null ||
                                occurrence.toInstant().toEpochMilli() > skipUntilTimeInMillis)
        }
    }

    while (!isValid(occurrenceOn(date))) {
        date = date.plusDays(1)
    }

    return occurrenceOn(date)
}
