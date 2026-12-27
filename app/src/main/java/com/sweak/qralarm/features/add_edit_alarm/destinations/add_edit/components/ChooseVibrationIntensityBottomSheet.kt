package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.component.QRAlarmSlider
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.domain.alarm.MAX_VIBRATION_INTENSITY_PERCENTAGE
import com.sweak.qralarm.core.domain.alarm.areVibrationsEnabled
import com.sweak.qralarm.core.ui.components.BottomSheetContent
import com.sweak.qralarm.core.ui.compose_util.getVibrationIntensityString
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseVibrationIntensityBottomSheet(
    initialVibrationIntensityPercentage: Int,
    onPreviewVibration: (vibrationIntensityPercentage: Int) -> Unit,
    onDismissRequest: (newVibrationIntensityPercentage: Int) -> Unit
) {
    val modalBottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    var selectedVibrationIntensityPercentage by rememberSaveable(
        initialVibrationIntensityPercentage
    ) {
        mutableIntStateOf(initialVibrationIntensityPercentage)
    }

    ModalBottomSheet(
        onDismissRequest = { onDismissRequest(selectedVibrationIntensityPercentage) },
        sheetState = modalBottomSheetState
    ) {
        BottomSheetContent {
            Text(
                text = stringResource(R.string.vibrations),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(bottom = MaterialTheme.space.mediumLarge)
            )

            Text(
                text = getVibrationIntensityString(selectedVibrationIntensityPercentage),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = MaterialTheme.space.small)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = QRAlarmIcons.Vibration,
                    contentDescription = stringResource(R.string.content_description_vibration_icon),
                    modifier = Modifier.size(size = MaterialTheme.space.large)
                )

                QRAlarmSlider(
                    value = selectedVibrationIntensityPercentage.toFloat(),
                    valueRange = 0f..MAX_VIBRATION_INTENSITY_PERCENTAGE.toFloat(),
                    steps = 9,
                    onValueChange = { newValue ->
                        selectedVibrationIntensityPercentage = newValue.roundToInt()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = MaterialTheme.space.medium)
                )

                IconButton(
                    onClick = { onPreviewVibration(selectedVibrationIntensityPercentage) },
                    enabled = areVibrationsEnabled(selectedVibrationIntensityPercentage)
                ) {
                    Icon(
                        imageVector = QRAlarmIcons.Play,
                        contentDescription = stringResource(R.string.content_description_play_icon)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun ChooseVibrationIntensityBottomSheetPreview() {
    QRAlarmTheme {
        ChooseVibrationIntensityBottomSheet(
            initialVibrationIntensityPercentage = 70,
            onPreviewVibration = {},
            onDismissRequest = {}
        )
    }
}
