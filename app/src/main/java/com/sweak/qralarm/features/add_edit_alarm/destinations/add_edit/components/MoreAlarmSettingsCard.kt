package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.features.add_edit_alarm.components.SettingDivider
import com.sweak.qralarm.features.add_edit_alarm.components.SimpleSetting

@Composable
fun MoreAlarmSettingsCard(
    onAdvancedSettingsClicked: () -> Unit,
    onSpecialSettingsClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        SimpleSetting(
            onClick = onAdvancedSettingsClicked,
            title = stringResource(R.string.advanced_settings),
            description = buildString {
                append(stringResource(R.string.gentle_wake_up))
                append(", ")
                append(stringResource(R.string.temporary_mute))
            }
        )

        SettingDivider()

        SimpleSetting(
            onClick = onSpecialSettingsClicked,
            title = stringResource(R.string.special_settings),
            description = buildString {
                append(stringResource(R.string.do_not_leave_alarm))
                append(", ")
                append(stringResource(R.string.block_volume_down))
            },
            icon = QRAlarmIcons.Star,
            iconContentDescription = stringResource(R.string.content_description_star_icon)
        )
    }
}

@Preview
@Composable
private fun MoreAlarmSettingsCardPreview() {
    QRAlarmTheme {
        MoreAlarmSettingsCard(onAdvancedSettingsClicked = {}, onSpecialSettingsClicked = {})
    }
}
