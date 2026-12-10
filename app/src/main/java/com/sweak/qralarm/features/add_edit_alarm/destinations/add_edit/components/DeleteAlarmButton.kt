package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space

@Composable
fun DeleteAlarmButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.error),
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.space.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = QRAlarmIcons.Delete,
                contentDescription = stringResource(R.string.content_description_delete_icon),
                tint = MaterialTheme.colorScheme.error
            )

            Text(
                text = stringResource(R.string.delete_alarm),
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Preview
@Composable
private fun DeleteAlarmButtonPreview() {
    QRAlarmTheme {
        DeleteAlarmButton(onClick = {})
    }
}
