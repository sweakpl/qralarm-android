package com.sweak.qralarm.core.domain.alarm

import javax.inject.Inject

class StopAlarmRinging @Inject constructor(
    private val alarmsRepository: AlarmsRepository,
    private val alarmScheduler: AlarmScheduler
) {
    suspend operator fun invoke(alarmId: Long) {
        alarmsRepository.setAlarmRunning(alarmId = alarmId, running = false)
        alarmScheduler.stopRinging()
    }
}
