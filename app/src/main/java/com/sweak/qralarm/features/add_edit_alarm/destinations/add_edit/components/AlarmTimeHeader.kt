package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space

@Composable
fun AlarmTimeHeader(
    hourOfDay: Int,
    minute: Int,
    onTimeChanged: (hourOfDay: Int, minute: Int) -> Unit,
    onDialerPickerClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        QRAlarmTimePicker(
            selectedHourOfDay = hourOfDay,
            selectedMinute = minute,
            onTimeChanged = onTimeChanged,
            isEnabled = true,
            modifier = Modifier.align(Alignment.Center)
        )

        IconButton(
            onClick = onDialerPickerClicked,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = MaterialTheme.space.xSmall)
        ) {
            Icon(
                imageVector = QRAlarmIcons.Clock,
                contentDescription = stringResource(R.string.content_description_clock_icon)
            )
        }
    }
}

@Preview
@Composable
private fun AlarmTimeHeaderPreview() {
    QRAlarmTheme {
        AlarmTimeHeader(
            hourOfDay = 8,
            minute = 0,
            onTimeChanged = { _, _ -> },
            onDialerPickerClicked = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}
