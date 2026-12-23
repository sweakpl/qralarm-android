package com.sweak.qralarm.core.domain.alarm

import javax.inject.Inject

class SetNextAlarmSkipped @Inject constructor(
    private val alarmsRepository: AlarmsRepository,
    private val alarmScheduler: AlarmScheduler,
    private val rescheduleAlarms: RescheduleAlarms
) {
    suspend operator fun invoke(alarmId: Long, skipped: Boolean) {
        alarmsRepository.setSkipNextAlarm(alarmId = alarmId, skip = skipped)
        alarmScheduler.cancelUpcomingAlarmNotification(alarmId = alarmId)
        rescheduleAlarms()
    }
}
