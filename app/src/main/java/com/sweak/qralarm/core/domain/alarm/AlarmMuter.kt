package com.sweak.qralarm.core.domain.alarm

interface AlarmMuter {
    /** Honored only once while an alarm is ringing. */
    fun muteTemporarily(durationInSeconds: Int)

    /** Lasts [EMERGENCY_TASK_ALARM_MUTE_DURATION_IN_SECONDS], restarting with every call. */
    fun muteForEmergencyTask()
}
