package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import kotlinx.coroutines.flow.drop

@Composable
fun AlarmLabelCard(
    initialAlarmLabel: String?,
    onAlarmLabelChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(all = MaterialTheme.space.medium)) {
            Text(
                text = stringResource(R.string.alarm_label),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = MaterialTheme.space.medium)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.space.medium)
            ) {
                Icon(
                    imageVector = QRAlarmIcons.Label,
                    contentDescription = stringResource(R.string.content_description_label_icon),
                    modifier = Modifier.size(size = MaterialTheme.space.mediumLarge)
                )

                val alarmLabelState = rememberTextFieldState(initialAlarmLabel ?: "")
                val currentOnAlarmLabelChanged by rememberUpdatedState(onAlarmLabelChanged)

                LaunchedEffect(alarmLabelState) {
                    snapshotFlow { alarmLabelState.text.toString() }
                        .drop(1)
                        .collect { newAlarmLabel -> currentOnAlarmLabelChanged(newAlarmLabel) }
                }

                BasicTextField(
                    state = alarmLabelState,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        color = LocalContentColor.current
                    ),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    decorator = { innerTextField ->
                        if (alarmLabelState.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.enter_your_alarm_label),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = LocalContentColor.current.copy(alpha = 0.6f)
                                )
                            )
                        }

                        innerTextField()
                    },
                    cursorBrush = SolidColor(LocalContentColor.current),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Preview
@Composable
private fun AlarmLabelCardPreview() {
    QRAlarmTheme {
        AlarmLabelCard(initialAlarmLabel = null, onAlarmLabelChanged = {})
    }
}
