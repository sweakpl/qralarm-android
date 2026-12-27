package com.sweak.qralarm.core.ui.compose_util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.sweak.qralarm.R
import com.sweak.qralarm.core.domain.alarm.Alarm.Ringtone
import com.sweak.qralarm.core.domain.alarm.areVibrationsEnabled
import com.sweak.qralarm.core.ui.model.AlarmRepeatingScheduleWrapper
import com.sweak.qralarm.core.ui.model.AlarmRepeatingScheduleWrapper.AlarmRepeatingMode
import com.sweak.qralarm.core.ui.shortName
import com.sweak.qralarm.core.ui.toLocalizedPercentageString
import java.time.DayOfWeek

@Composable
fun getAlarmInString(daysHoursAndMinutesUntilAlarm: Triple<Int, Int, Int>): String {
    val days = daysHoursAndMinutesUntilAlarm.first
    val hours = daysHoursAndMinutesUntilAlarm.second
    val minutes = daysHoursAndMinutesUntilAlarm.third

    return buildString {
        append(stringResource(R.string.alarm_in))
        append(' ')
        if (days != 0) {
            append(pluralStringResource(R.plurals.days, days, days))
            append(' ')
        }
        if (hours != 0 || days != 0) {
            append(pluralStringResource(R.plurals.hours, hours, hours))
            append(' ')
        }
        append(
            pluralStringResource(
                R.plurals.minutes,
                if (minutes == 0) 1 else minutes,
                if (minutes == 0) 1 else minutes
            )
        )
    }
}

@Composable
fun getAlarmRepeatingScheduleString(
    alarmRepeatingScheduleWrapper: AlarmRepeatingScheduleWrapper
): String {
    return when (alarmRepeatingScheduleWrapper.alarmRepeatingMode) {
        AlarmRepeatingMode.ONLY_ONCE -> stringResource(R.string.only_once)
        AlarmRepeatingMode.MON_FRI -> {
            DayOfWeek.MONDAY.shortName() + " - " + DayOfWeek.FRIDAY.shortName()
        }

        AlarmRepeatingMode.SAT_SUN -> {
            DayOfWeek.SATURDAY.shortName() + ", " + DayOfWeek.SUNDAY.shortName()
        }

        AlarmRepeatingMode.EVERYDAY -> stringResource(R.string.everyday)
        AlarmRepeatingMode.CUSTOM -> {
            val days = alarmRepeatingScheduleWrapper.alarmDaysOfWeek

            if (days.size == 1) {
                days.first().shortName()
            } else if (days.size == 2) {
                days.joinToString { it.shortName() }
            } else if (areAllDaysAfterOneAnother(days)) {
                days.first().shortName() + " - " + days.last().shortName()
            } else {
                days.joinToString { it.shortName() }
            }
        }
    }
}

@Composable
fun getAlarmRingtoneString(ringtone: Ringtone): String {
    return when (ringtone) {
        Ringtone.GENTLE_GUITAR -> stringResource(R.string.gentle_guitar)
        Ringtone.KALIMBA -> stringResource(R.string.kalimba)
        Ringtone.CLASSIC_ALARM -> stringResource(R.string.classic_alarm)
        Ringtone.ALARM_CLOCK -> stringResource(R.string.alarm_clock)
        Ringtone.ROOSTER -> stringResource(R.string.rooster)
        Ringtone.AIR_HORN -> stringResource(R.string.air_horn)
        Ringtone.SYSTEM_DEFAULT -> stringResource(R.string.system_default_ringtone)
        Ringtone.CUSTOM_SOUND -> stringResource(R.string.custom_sound)
    }
}

@Composable
fun getVibrationIntensityString(vibrationIntensityPercentage: Int): String {
    return if (areVibrationsEnabled(vibrationIntensityPercentage)) {
        vibrationIntensityPercentage.toLocalizedPercentageString()
    } else {
        stringResource(R.string.disabled)
    }
}

@Composable
fun getSecondsDurationString(durationInSeconds: Int): String {
    return if (durationInSeconds == 0) {
        stringResource(R.string.disabled)
    } else {
        pluralStringResource(R.plurals.seconds_abbreviated, durationInSeconds, durationInSeconds)
    }
}

@Composable
fun getCancelLockDurationString(durationInMinutes: Int): String {
    return when {
        durationInMinutes == 0 -> stringResource(R.string.disabled)
        durationInMinutes >= 60 && durationInMinutes % 60 == 0 -> {
            val hours = durationInMinutes / 60
            pluralStringResource(R.plurals.hours, hours, hours)
        }

        else -> {
            pluralStringResource(R.plurals.minutes, durationInMinutes, durationInMinutes)
        }
    }
}

@Composable
fun getCancelLockDurationAbbreviatedString(durationInMinutes: Int): String {
    return when {
        durationInMinutes == 0 -> stringResource(R.string.disabled)
        durationInMinutes >= 60 && durationInMinutes % 60 == 0 -> {
            val hours = durationInMinutes / 60
            pluralStringResource(R.plurals.hours_abbreviated, hours, hours)
        }

        else -> {
            pluralStringResource(
                R.plurals.minutes_abbreviated,
                durationInMinutes,
                durationInMinutes
            )
        }
    }
}

private fun areAllDaysAfterOneAnother(days: List<DayOfWeek>): Boolean {
    days.forEachIndexed { index, day ->
        if (index == days.size - 1) return true
        if (days[index + 1].value - day.value != 1) return false
    }

    return false
}