package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.component.QRAlarmDialog
import com.sweak.qralarm.core.ui.components.EditCodeNameBottomSheet
import com.sweak.qralarm.core.ui.components.MissingPermissionsBottomSheet
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.AddEditAlarmScreenUserEvent
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.AddEditAlarmState

@Composable
fun AddEditAlarmDialogs(
    state: AddEditAlarmState,
    onEvent: (AddEditAlarmScreenUserEvent) -> Unit
) {
    val draft = state.draft
    val ui = state.ui

    if (ui.isDiscardAlarmChangesDialogVisible) {
        QRAlarmDialog(
            title = stringResource(R.string.discard_changes),
            message = stringResource(R.string.discard_changes_description),
            onDismissRequest = {
                onEvent(
                    AddEditAlarmScreenUserEvent.DiscardAlarmChangesDialogVisible(isVisible = false)
                )
            },
            onPositiveClick = {
                onEvent(
                    AddEditAlarmScreenUserEvent.DiscardAlarmChangesDialogVisible(isVisible = false)
                )
            },
            onNegativeClick = {
                onEvent(AddEditAlarmScreenUserEvent.ConfirmDiscardAlarmChanges)
            },
            positiveButtonText = stringResource(R.string.cancel),
            negativeButtonText = stringResource(R.string.discard)
        )
    }

    if (ui.isDialerPickerDialogVisible &&
        draft.alarmHourOfDay != null &&
        draft.alarmMinute != null
    ) {
        DialerTimePickerDialog(
            initialHourOfDay = draft.alarmHourOfDay,
            initialMinute = draft.alarmMinute,
            onDismissRequest = {
                onEvent(AddEditAlarmScreenUserEvent.DialerPickerDialogVisible(isVisible = false))
            },
            onTimeConfirmed = { hourOfDay, minute ->
                onEvent(
                    AddEditAlarmScreenUserEvent.AlarmTimeChanged(
                        newAlarmHourOfDay = hourOfDay,
                        newAlarmMinute = minute,
                        source = AddEditAlarmScreenUserEvent.AlarmTimeChanged.Source.Dialog
                    )
                )
            }
        )
    }

    if (ui.isDatePickerDialogVisible &&
        draft.alarmHourOfDay != null &&
        draft.alarmMinute != null
    ) {
        AlarmDatePickerDialog(
            initialDateInMillis = draft.onlyOnceAlarmDateInMillis,
            alarmHourOfDay = draft.alarmHourOfDay,
            alarmMinute = draft.alarmMinute,
            onDismissRequest = {
                onEvent(AddEditAlarmScreenUserEvent.DatePickerDialogVisible(isVisible = false))
            },
            onDateConfirmed = { selectedDateInMillis ->
                onEvent(
                    AddEditAlarmScreenUserEvent.AlarmDateSelected(
                        selectedDateInMillis = selectedDateInMillis
                    )
                )
            }
        )
    }

    if (ui.isChooseAlarmRepeatingScheduleDialogVisible) {
        ChooseAlarmRepeatingScheduleBottomSheet(
            initialAlarmRepeatingScheduleWrapper = draft.alarmRepeatingScheduleWrapper,
            onDismissRequest = { newAlarmRepeatingSchedule ->
                onEvent(
                    AddEditAlarmScreenUserEvent.AlarmRepeatingScheduleSelected(
                        newAlarmRepeatingScheduleWrapper = newAlarmRepeatingSchedule
                    )
                )
            }
        )
    }

    if (ui.isChooseAlarmSnoozeConfigurationDialogVisible) {
        ChooseSnoozeConfigurationBottomSheet(
            initialSnoozeNumberToDurationPair = draft.snoozeNumberToDurationPair,
            availableSnoozeNumbers = ui.availableSnoozeNumbers,
            availableSnoozeDurationsInMinutes = ui.availableSnoozeDurationsInMinutes,
            onDismissRequest = { newSnoozeNumberToDurationPair ->
                onEvent(
                    AddEditAlarmScreenUserEvent.AlarmSnoozeConfigurationSelected(
                        newSnoozeNumberToDurationPair = newSnoozeNumberToDurationPair
                    )
                )
            }
        )
    }

    if (ui.isChooseAlarmRingtoneConfigDialogVisible) {
        ChooseAlarmRingtoneConfigDialogBottomSheet(
            initialRingtone = draft.ringtone,
            availableRingtonesWithPlaybackState = state.availableRingtonesWithPlaybackState,
            isCustomRingtoneUploaded = draft.currentCustomAlarmRingtoneUri != null ||
                    draft.temporaryCustomAlarmRingtoneUri != null,
            onTogglePlaybackState = { toggledAlarmRingtone ->
                onEvent(
                    AddEditAlarmScreenUserEvent.ToggleAlarmRingtonePlayback(
                        ringtone = toggledAlarmRingtone
                    )
                )
            },
            onPickCustomRingtone = {
                onEvent(AddEditAlarmScreenUserEvent.PickCustomRingtone)
            },
            alarmVolumePercentage = draft.alarmVolumePercentage,
            onDismissRequest = { newAlarmRingtone, newAlarmVolumePercentage ->
                onEvent(
                    AddEditAlarmScreenUserEvent.AlarmRingtoneConfigSelected(
                        newRingtone = newAlarmRingtone,
                        newAlarmVolumePercentage = newAlarmVolumePercentage
                    )
                )
            }
        )
    }

    if (ui.isChooseVibrationIntensityDialogVisible) {
        ChooseVibrationIntensityBottomSheet(
            initialVibrationIntensityPercentage = draft.vibrationIntensityPercentage,
            onPreviewVibration = { vibrationIntensityPercentage ->
                onEvent(
                    AddEditAlarmScreenUserEvent.PreviewVibration(
                        vibrationIntensityPercentage = vibrationIntensityPercentage
                    )
                )
            },
            onDismissRequest = { newVibrationIntensityPercentage ->
                onEvent(
                    AddEditAlarmScreenUserEvent.VibrationIntensitySelected(
                        newVibrationIntensityPercentage = newVibrationIntensityPercentage
                    )
                )
            }
        )
    }

    if (ui.isCameraPermissionDeniedDialogVisible) {
        QRAlarmDialog(
            title = stringResource(R.string.camera_permission_required),
            message = stringResource(R.string.camera_permission_required_description),
            onDismissRequest = {
                onEvent(
                    AddEditAlarmScreenUserEvent.CameraPermissionDeniedDialogVisible(
                        isVisible = false
                    )
                )
            },
            onPositiveClick = {
                onEvent(AddEditAlarmScreenUserEvent.GoToApplicationSettingsClicked)
            },
            positiveButtonText = stringResource(R.string.settings),
            negativeButtonText = stringResource(R.string.cancel)
        )
    }

    if (ui.isNotificationsPermissionDeniedDialogVisible) {
        QRAlarmDialog(
            title = stringResource(R.string.notifications_permission_required),
            message = stringResource(R.string.notifications_permission_required_description),
            onDismissRequest = {
                onEvent(
                    AddEditAlarmScreenUserEvent.NotificationsPermissionDeniedDialogVisible(
                        isVisible = false
                    )
                )
            },
            onPositiveClick = {
                onEvent(AddEditAlarmScreenUserEvent.GoToApplicationSettingsClicked)
            },
            positiveButtonText = stringResource(R.string.settings),
            negativeButtonText = stringResource(R.string.cancel)
        )
    }

    if (ui.isAssignCodeDialogVisible) {
        AssignCodeBottomSheet(
            onScanCodeClicked = { onEvent(AddEditAlarmScreenUserEvent.TryScanSpecificCode) },
            availableCodes = state.previouslySavedCodes,
            onChooseCodeFromList = { code ->
                onEvent(AddEditAlarmScreenUserEvent.CodeChosenFromList(code = code))
            },
            onDismissRequest = {
                onEvent(AddEditAlarmScreenUserEvent.AssignCodeDialogVisible(isVisible = false))
            }
        )
    }

    if (ui.editCodeNameDialogState.isVisible) {
        EditCodeNameBottomSheet(
            initialCodeName = ui.editCodeNameDialogState.initialCodeName,
            onConfirmClicked = { newName ->
                onEvent(AddEditAlarmScreenUserEvent.CodeNameEdited(newName = newName))
            },
            onDismissRequest = {
                onEvent(AddEditAlarmScreenUserEvent.EditCodeNameDialogVisible(isVisible = false))
            }
        )
    }

    if (ui.permissionsDialogState.isVisible) {
        MissingPermissionsBottomSheet(
            permissionsDialogState = ui.permissionsDialogState,
            onPermissionClick = { onEvent(AddEditAlarmScreenUserEvent.RequestPermission(it)) },
            onAllPermissionsGranted = { onEvent(AddEditAlarmScreenUserEvent.SaveAlarmClicked) },
            onDismissRequest = { onEvent(AddEditAlarmScreenUserEvent.HideMissingPermissionsDialog) }
        )
    }

    if (ui.isDeleteAlarmDialogVisible) {
        QRAlarmDialog(
            title = stringResource(R.string.delete_this_alarm),
            onDismissRequest = {
                onEvent(AddEditAlarmScreenUserEvent.DeleteAlarmDialogVisible(isVisible = false))
            },
            onPositiveClick = {
                onEvent(AddEditAlarmScreenUserEvent.DeleteAlarm)
            },
            positiveButtonText = stringResource(R.string.delete),
            positiveButtonColor = MaterialTheme.colorScheme.error,
            negativeButtonText = stringResource(R.string.cancel)
        )
    }

    if (ui.isDownloadCodeDialogVisible) {
        DownloadCodeBottomSheet(
            onDownloadCodeClicked = {
                onEvent(AddEditAlarmScreenUserEvent.DownloadCode)
            },
            onDismissRequest = {
                onEvent(AddEditAlarmScreenUserEvent.DownloadCodeDialogVisible(isVisible = false))
            }
        )
    }
}
