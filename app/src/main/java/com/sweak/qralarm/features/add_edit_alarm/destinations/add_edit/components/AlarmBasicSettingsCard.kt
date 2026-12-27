package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.domain.alarm.Alarm.Ringtone
import com.sweak.qralarm.core.domain.alarm.areVibrationsEnabled
import com.sweak.qralarm.core.ui.components.ToggleSetting
import com.sweak.qralarm.core.ui.compose_util.getAlarmRepeatingScheduleString
import com.sweak.qralarm.core.ui.compose_util.getAlarmRingtoneString
import com.sweak.qralarm.core.ui.compose_util.getVibrationIntensityString
import com.sweak.qralarm.core.ui.model.AlarmRepeatingScheduleWrapper
import com.sweak.qralarm.features.add_edit_alarm.components.ChoiceSetting
import com.sweak.qralarm.features.add_edit_alarm.components.SettingDivider

@Composable
fun AlarmBasicSettingsCard(
    alarmRepeatingScheduleWrapper: AlarmRepeatingScheduleWrapper,
    snoozeNumberToDurationPair: Pair<Int, Int>,
    ringtone: Ringtone,
    vibrationIntensityPercentage: Int,
    isVibrationIntensitySupported: Boolean,
    onRepeatingClicked: () -> Unit,
    onSnoozeClicked: () -> Unit,
    onRingtoneClicked: () -> Unit,
    onVibrationsClicked: () -> Unit,
    onVibrationsEnabledChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        ChoiceSetting(
            onClick = onRepeatingClicked,
            title = stringResource(R.string.repeating),
            choiceName = getAlarmRepeatingScheduleString(alarmRepeatingScheduleWrapper)
        )

        SettingDivider()

        ChoiceSetting(
            onClick = onSnoozeClicked,
            title = stringResource(R.string.snooze),
            choiceName = getAlarmSnoozeModeString(snoozeNumberToDurationPair)
        )

        SettingDivider()

        ChoiceSetting(
            onClick = onRingtoneClicked,
            title = stringResource(R.string.ringtone),
            choiceName = getAlarmRingtoneString(ringtone)
        )

        SettingDivider()

        if (isVibrationIntensitySupported) {
            ChoiceSetting(
                onClick = onVibrationsClicked,
                title = stringResource(R.string.vibrations),
                choiceName = getVibrationIntensityString(vibrationIntensityPercentage)
            )
        } else {
            ToggleSetting(
                isChecked = areVibrationsEnabled(vibrationIntensityPercentage),
                onCheckedChange = onVibrationsEnabledChanged,
                title = stringResource(R.string.vibrations),
                compactHeight = true
            )
        }
    }
}

@Composable
private fun getAlarmSnoozeModeString(snoozeNumberToDurationPair: Pair<Int, Int>): String {
    if (snoozeNumberToDurationPair.first == 0) {
        return stringResource(R.string.no_snoozes)
    }

    return pluralStringResource(
        R.plurals.snoozes_times_minutes_abbreviated,
        snoozeNumberToDurationPair.second,
        snoozeNumberToDurationPair.first,
        snoozeNumberToDurationPair.second
    )
}

@Preview
@Composable
private fun AlarmBasicSettingsCardPreview() {
    QRAlarmTheme {
        AlarmBasicSettingsCard(
            alarmRepeatingScheduleWrapper = AlarmRepeatingScheduleWrapper(),
            snoozeNumberToDurationPair = 3 to 10,
            ringtone = Ringtone.GENTLE_GUITAR,
            vibrationIntensityPercentage = 100,
            isVibrationIntensitySupported = true,
            onRepeatingClicked = {},
            onSnoozeClicked = {},
            onRingtoneClicked = {},
            onVibrationsClicked = {},
            onVibrationsEnabledChanged = {}
        )
    }
}
