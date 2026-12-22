package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.component.verticalScrollWithScrollbar
import com.sweak.qralarm.core.designsystem.preview.AdaptivePreviews
import com.sweak.qralarm.core.designsystem.theme.ButterflyBush
import com.sweak.qralarm.core.designsystem.theme.Jacarta
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.isQRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.adaptive.ScreenLayout
import com.sweak.qralarm.core.ui.adaptive.rememberScreenLayout

@Composable
fun DialerTimePickerDialog(
    initialHourOfDay: Int,
    initialMinute: Int,
    onDismissRequest: () -> Unit,
    onTimeConfirmed: (hourOfDay: Int, minute: Int) -> Unit
) {
    val isHorizontalLayout = rememberScreenLayout() == ScreenLayout.TwoPane

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = !isHorizontalLayout
        )
    ) {
        Surface(
            color = with(MaterialTheme) {
                if (isQRAlarmTheme) colorScheme.surfaceContainerHighest
                else colorScheme.surface
            },
            modifier = Modifier.clip(MaterialTheme.shapes.medium)
        ) {
            Column(
                modifier = if (isHorizontalLayout) {
                    Modifier.width(IntrinsicSize.Max)
                } else {
                    Modifier.wrapContentSize()
                }
            ) {
                val timePickerState = rememberTimePickerState(
                    initialHour = initialHourOfDay,
                    initialMinute = initialMinute,
                    is24Hour = DateFormat.is24HourFormat(LocalContext.current)
                )

                val timePickerColors = if (MaterialTheme.isQRAlarmTheme) {
                    TimePickerDefaults.colors(
                        clockDialColor = Color.White,
                        clockDialContentColor = Jacarta,
                        selectorColor = Jacarta,
                        periodSelectorBorderColor = Jacarta,
                        periodSelectorSelectedContainerColor = Jacarta,
                        periodSelectorSelectedContentColor = Color.White,
                        periodSelectorContentColor = Color.White,
                        timeSelectorSelectedContainerColor = Jacarta,
                        timeSelectorSelectedContentColor = Color.White,
                        timeSelectorContainerColor = ButterflyBush,
                        timeSelectorContentColor = Color.White
                    )
                } else TimePickerDefaults.colors()

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .weight(1f, fill = false)
                        .verticalScrollWithScrollbar()
                ) {
                    TimePicker(
                        state = timePickerState,
                        colors = timePickerColors,
                        layoutType = if (isHorizontalLayout) {
                            TimePickerLayoutType.Horizontal
                        } else {
                            TimePickerLayoutType.Vertical
                        },
                        modifier = Modifier.padding(
                            start = MaterialTheme.space.medium,
                            top = MaterialTheme.space.medium,
                            end = MaterialTheme.space.medium
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = MaterialTheme.space.medium)
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            color = with(MaterialTheme) {
                                if (isQRAlarmTheme) colorScheme.onSurface else Color.Unspecified
                            }
                        )
                    }

                    Spacer(modifier = Modifier.width(MaterialTheme.space.medium))

                    val buttonColors = if (MaterialTheme.isQRAlarmTheme) {
                        ButtonDefaults.buttonColors(
                            containerColor = Jacarta,
                            contentColor = Color.White
                        )
                    } else ButtonDefaults.buttonColors()

                    Button(
                        onClick = {
                            onTimeConfirmed(timePickerState.hour, timePickerState.minute)
                        },
                        colors = buttonColors,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.ok),
                            modifier = Modifier.padding(MaterialTheme.space.xSmall)
                        )
                    }
                }
            }
        }
    }
}

@AdaptivePreviews
@Composable
private fun DialerTimePickerDialogPreview() {
    QRAlarmTheme {
        DialerTimePickerDialog(
            initialHourOfDay = 8,
            initialMinute = 30,
            onDismissRequest = {},
            onTimeConfirmed = { _, _ -> }
        )
    }
}