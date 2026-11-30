package com.sweak.qralarm.features.home.util

import com.sweak.qralarm.core.domain.alarm.Alarm
import com.sweak.qralarm.core.domain.alarm.CanManipulateAlarm
import com.sweak.qralarm.core.ui.convertAlarmRepeatingMode
import com.sweak.qralarm.core.ui.model.AlarmRepeatingScheduleWrapper.AlarmRepeatingMode.ONLY_ONCE
import com.sweak.qralarm.features.home.components.model.AlarmWrapper
import java.time.Clock
import javax.inject.Inject

class AlarmWrapperMapper @Inject constructor(
    private val canManipulateAlarm: CanManipulateAlarm,
    private val clock: Clock
) {
    suspend fun toAlarmWrappers(alarms: List<Alarm>): List<AlarmWrapper> {
        return alarms
            .mapNotNull { alarm -> toAlarmWrapper(alarm) }
            .sortedWith(compareBy(AlarmWrapper::alarmHourOfDay, AlarmWrapper::alarmMinute))
    }

    private suspend fun toAlarmWrapper(alarm: Alarm): AlarmWrapper? {
        val alarmRepeatingScheduleWrapper =
            convertAlarmRepeatingMode(alarm.repeatingMode) ?: return null

        return AlarmWrapper(
            alarmId = alarm.alarmId,
            alarmHourOfDay = alarm.alarmHourOfDay,
            alarmMinute = alarm.alarmMinute,
            alarmLabel = alarm.alarmLabel,
            nextAlarmTimeInMillis = alarm.nextAlarmTimeInMillis,
            alarmRepeatingScheduleWrapper = alarmRepeatingScheduleWrapper,
            isAlarmEnabled = alarm.isAlarmEnabled,
            isCodeEnabled = alarm.isUsingCode,
            skipNextAlarmConfig = AlarmWrapper.SkipNextAlarmConfig(
                isSkippingSupported =
                    alarmRepeatingScheduleWrapper.alarmRepeatingMode != ONLY_ONCE &&
                            alarm.isAlarmEnabled,
                isSkippingNextAlarm =
                    alarm.skipAlarmUntilTimeInMillis != null &&
                            alarm.skipAlarmUntilTimeInMillis > clock.millis()
            ),
            isEmergencyAvailable =
                alarm.isEmergencyTaskEnabled && !canManipulateAlarm(alarmId = alarm.alarmId)
        )
    }
}
