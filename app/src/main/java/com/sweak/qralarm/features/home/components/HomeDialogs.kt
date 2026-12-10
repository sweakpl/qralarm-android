package com.sweak.qralarm.features.home.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.component.QRAlarmDialog
import com.sweak.qralarm.core.ui.components.MissingPermissionsBottomSheet
import com.sweak.qralarm.features.home.HomeScreenState
import com.sweak.qralarm.features.home.HomeScreenUserEvent

@Composable
fun HomeDialogs(
    state: HomeScreenState,
    onEvent: (HomeScreenUserEvent) -> Unit
) {
    if (state.permissionsDialogState.isVisible) {
        MissingPermissionsBottomSheet(
            permissionsDialogState = state.permissionsDialogState,
            onPermissionClick = { onEvent(HomeScreenUserEvent.RequestPermission(it)) },
            onAllPermissionsGranted = { onEvent(HomeScreenUserEvent.AlarmEnabledChangeClicked()) },
            onDismissRequest = { onEvent(HomeScreenUserEvent.HideMissingPermissionsDialog) }
        )
    }

    if (state.isCameraPermissionDeniedDialogVisible) {
        QRAlarmDialog(
            title = stringResource(R.string.camera_permission_required),
            message = stringResource(R.string.camera_permission_required_description),
            onDismissRequest = {
                onEvent(HomeScreenUserEvent.CameraPermissionDeniedDialogVisible(isVisible = false))
            },
            onPositiveClick = {
                onEvent(HomeScreenUserEvent.GoToApplicationSettingsClicked)
            },
            positiveButtonText = stringResource(R.string.settings),
            negativeButtonText = stringResource(R.string.cancel)
        )
    }

    if (state.isNotificationsPermissionDeniedDialogVisible) {
        QRAlarmDialog(
            title = stringResource(R.string.notifications_permission_required),
            message = stringResource(R.string.notifications_permission_required_description),
            onDismissRequest = {
                onEvent(
                    HomeScreenUserEvent.NotificationsPermissionDeniedDialogVisible(
                        isVisible = false
                    )
                )
            },
            onPositiveClick = {
                onEvent(HomeScreenUserEvent.GoToApplicationSettingsClicked)
            },
            positiveButtonText = stringResource(R.string.settings),
            negativeButtonText = stringResource(R.string.cancel)
        )
    }

    if (state.isOptimizationGuideDialogVisible) {
        QRAlarmDialog(
            title = stringResource(R.string.ensure_the_best_performance),
            message = stringResource(R.string.optimization_dialog_description),
            onDismissRequest = {
                onEvent(HomeScreenUserEvent.OptimizationGuideDialogVisible(isVisible = false))
            },
            onPositiveClick = { onEvent(HomeScreenUserEvent.GoToOptimizationClicked) },
            positiveButtonText = stringResource(R.string.lets_go)
        )
    }

    if (state.isAlarmMissedDialogVisible) {
        QRAlarmDialog(
            title = stringResource(R.string.alarm_didnt_ring),
            message = stringResource(R.string.alarm_didnt_ring_description),
            onDismissRequest = {
                onEvent(HomeScreenUserEvent.AlarmMissedDialogVisible(isVisible = false))
            },
            onPositiveClick = { onEvent(HomeScreenUserEvent.GoToOptimizationClicked) },
            positiveButtonText = stringResource(R.string.optimize_now)
        )
    }

    if (state.deleteAlarmDialogState.isVisible) {
        QRAlarmDialog(
            title = stringResource(R.string.delete_this_alarm),
            onDismissRequest = { onEvent(HomeScreenUserEvent.HideDeleteAlarmDialog) },
            onPositiveClick = {
                state.deleteAlarmDialogState.alarmId?.let {
                    onEvent(HomeScreenUserEvent.DeleteAlarm(alarmId = it))
                }
            },
            positiveButtonText = stringResource(R.string.delete),
            positiveButtonColor = MaterialTheme.colorScheme.error,
            negativeButtonText = stringResource(R.string.cancel)
        )
    }
}
