package com.sweak.qralarm.alarm

import android.content.Context
import android.content.Intent
import com.sweak.qralarm.core.domain.alarm.AlarmMuter
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class BroadcastAlarmMuter @Inject constructor(
    @param:ApplicationContext private val context: Context
) : AlarmMuter {

    override fun muteTemporarily(durationInSeconds: Int) {
        context.sendBroadcast(
            Intent(ACTION_TEMPORARY_ALARM_MUTE).apply {
                setPackage(context.packageName)
                putExtra(EXTRA_TEMPORARY_MUTE_DURATION_SECONDS, durationInSeconds)
            }
        )
    }

    override fun muteForEmergencyTask() {
        context.sendBroadcast(
            Intent(ACTION_EMERGENCY_TASK_ALARM_MUTE).apply {
                setPackage(context.packageName)
            }
        )
    }
}
