package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.component.QRAlarmComboBox
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.components.BottomSheetContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseSnoozeConfigurationBottomSheet(
    initialSnoozeNumberToDurationPair: Pair<Int, Int>,
    availableSnoozeNumbers: List<Int>,
    availableSnoozeDurationsInMinutes: List<Int>,
    onDismissRequest: (newSnoozeNumberToDurationPair: Pair<Int, Int>) -> Unit
) {
    val modalBottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    var selectedNumberOfSnoozes by rememberSaveable {
        mutableIntStateOf(initialSnoozeNumberToDurationPair.first)
    }
    var selectedSnoozeDurationInMinutes by rememberSaveable {
        mutableIntStateOf(initialSnoozeNumberToDurationPair.second)
    }

    ModalBottomSheet(
        onDismissRequest = {
            onDismissRequest(
                Pair(
                    first = selectedNumberOfSnoozes,
                    second = selectedSnoozeDurationInMinutes
                )
            )
        },
        sheetState = modalBottomSheetState
    ) {
        BottomSheetContent {
            Text(
                text = stringResource(R.string.snooze),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(bottom = MaterialTheme.space.mediumLarge)
            )

            Text(
                text = stringResource(R.string.number_of_snoozes),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = MaterialTheme.space.small)
            )

            QRAlarmComboBox(
                menuItems = availableSnoozeNumbers.map { snoozeNumber ->
                    pluralStringResource(
                        R.plurals.number_of_snoozes_plural,
                        snoozeNumber,
                        snoozeNumber
                    )
                },
                selectedIndex = availableSnoozeNumbers.indexOf(selectedNumberOfSnoozes),
                onMenuItemClick = { index ->
                    selectedNumberOfSnoozes = availableSnoozeNumbers[index]
                }
            )

            AnimatedVisibility(visible = selectedNumberOfSnoozes != 0) {
                Column {
                    Text(
                        text = stringResource(R.string.snooze_duration),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier
                            .padding(
                                top = MaterialTheme.space.mediumLarge,
                                bottom = MaterialTheme.space.small
                            )
                    )

                    QRAlarmComboBox(
                        menuItems = availableSnoozeDurationsInMinutes.map { snoozeDuration ->
                            pluralStringResource(
                                R.plurals.minutes,
                                snoozeDuration,
                                snoozeDuration
                            )
                        },
                        selectedIndex = availableSnoozeDurationsInMinutes.indexOf(
                            selectedSnoozeDurationInMinutes
                        ),
                        onMenuItemClick = { index ->
                            selectedSnoozeDurationInMinutes =
                                availableSnoozeDurationsInMinutes[index]
                        }
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun ChooseSnoozeConfigurationBottomSheetPreview() {
    QRAlarmTheme {
        ChooseSnoozeConfigurationBottomSheet(
            initialSnoozeNumberToDurationPair = Pair(3, 10),
            availableSnoozeNumbers = listOf(0, 1, 2, 3),
            availableSnoozeDurationsInMinutes = listOf(2, 3, 5, 10, 15, 20),
            onDismissRequest = {}
        )
    }
}