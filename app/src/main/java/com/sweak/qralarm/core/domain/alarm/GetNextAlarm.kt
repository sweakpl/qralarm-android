package com.sweak.qralarm.core.domain.alarm

import kotlinx.coroutines.flow.first
import javax.inject.Inject

class GetNextAlarm @Inject constructor(
    private val alarmsRepository: AlarmsRepository
) {
    suspend operator fun invoke(): NextAlarm? {
        val alarms = alarmsRepository.getAllAlarms().first()

        val snoozed = alarms.mapNotNull { alarm ->
            alarm.snoozeConfig.nextSnoozedAlarmTimeInMillis
                ?.takeIf { alarm.snoozeConfig.isAlarmSnoozed }
                ?.let { NextAlarm.Snoozed(timeInMillis = it) }
        }

        val regular = alarms
            .filter { it.isAlarmEnabled }
            .map { NextAlarm.Regular(timeInMillis = it.nextAlarmTimeInMillis, alarm = it) }

        // On equal times the earliest in this order wins
        return (snoozed + regular).minByOrNull { it.timeInMillis }
    }

    sealed class NextAlarm {
        abstract val timeInMillis: Long

        data class Regular(override val timeInMillis: Long, val alarm: Alarm) : NextAlarm()

        data class Snoozed(override val timeInMillis: Long) : NextAlarm()
    }
}
