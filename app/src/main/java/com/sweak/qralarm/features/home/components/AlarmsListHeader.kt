package com.sweak.qralarm.features.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
fun AlarmsListHeader(
    onAddNewAlarmClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.alarms),
            style = MaterialTheme.typography.displaySmall
        )

        IconButton(onClick = onAddNewAlarmClicked) {
            Icon(
                imageVector = QRAlarmIcons.Add,
                contentDescription = stringResource(R.string.content_description_add_icon),
                modifier = Modifier.size(size = MaterialTheme.space.large)
            )
        }
    }
}

@Preview
@Composable
private fun AlarmsListHeaderPreview() {
    QRAlarmTheme {
        AlarmsListHeader(onAddNewAlarmClicked = {}, modifier = Modifier.fillMaxWidth())
    }
}
