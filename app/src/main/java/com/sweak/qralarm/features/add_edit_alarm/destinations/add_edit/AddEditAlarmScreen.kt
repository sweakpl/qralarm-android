package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.preview.AdaptivePreviews
import com.sweak.qralarm.core.designsystem.theme.BlueZodiac
import com.sweak.qralarm.core.designsystem.theme.Jacarta
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.isQRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.adaptive.adaptiveContentWidth
import com.sweak.qralarm.core.ui.compose_util.ObserveAsEvents
import com.sweak.qralarm.core.ui.compose_util.OnResume
import com.sweak.qralarm.core.ui.compose_util.TimeTickReceiver
import com.sweak.qralarm.core.ui.compose_util.rememberAlarmPermissionsRequester
import com.sweak.qralarm.core.ui.model.AlarmPermission
import com.sweak.qralarm.core.ui.model.AlarmRepeatingScheduleWrapper.AlarmRepeatingMode.ONLY_ONCE
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components.AddEditAlarmDialogs
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components.AlarmBasicSettingsCard
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components.AlarmCodeCard
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components.AlarmLabelCard
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components.AlarmScheduleCard
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components.AlarmTimeHeader
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components.DeleteAlarmButton
import com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components.MoreAlarmSettingsCard
import com.sweak.qralarm.features.add_edit_alarm.model.AlarmDraft
import com.sweak.qralarm.features.add_edit_alarm.util.writeDefaultCodeImage
import kotlinx.coroutines.launch

@Composable
fun AddEditAlarmScreen(
    addEditAlarmViewModel: AddEditAlarmViewModel,
    onCancelClicked: () -> Unit,
    onAlarmSaved: () -> Unit,
    onScanCustomCodeClicked: () -> Unit,
    onAdvancedSettingsClicked: () -> Unit,
    onSpecialSettingsClicked: () -> Unit,
    onAlarmsChainSettingsClicked: () -> Unit,
    onAlarmDeleted: () -> Unit
) {
    val addEditAlarmScreenState by addEditAlarmViewModel.state.collectAsStateWithLifecycle()

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = object : ActivityResultContracts.GetContent() {
            override fun createIntent(context: Context, input: String): Intent {
                return super.createIntent(context, input).apply {
                    putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                }
            }
        },
        onResult = { uri ->
            addEditAlarmViewModel.onEvent(
                AddEditAlarmScreenUserEvent.CustomRingtoneUriRetrieved(customRingtoneUri = uri)
            )
        }
    )

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current

    val saveDefaultCodeImageLauncher = rememberLauncherForActivityResult(
        contract = object : ActivityResultContracts.CreateDocument("image/png") {},
        onResult = { uri ->
            if (uri != null) {
                coroutineScope.launch {
                    Toast.makeText(
                        context,
                        if (writeDefaultCodeImage(context, uri)) R.string.saved_qr_code
                        else R.string.could_not_save_qr_code,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    )

    var isInTheCameraPermissionFlowForCustomCodeScan by rememberSaveable { mutableStateOf(false) }
    val permissionsRequester = rememberAlarmPermissionsRequester(
        onCameraRationaleRequired = {
            addEditAlarmViewModel.onEvent(
                AddEditAlarmScreenUserEvent.CameraPermissionDeniedDialogVisible(isVisible = true)
            )
        },
        onNotificationsRationaleRequired = {
            addEditAlarmViewModel.onEvent(
                AddEditAlarmScreenUserEvent.NotificationsPermissionDeniedDialogVisible(
                    isVisible = true
                )
            )
        }
    )

    ObserveAsEvents(
        flow = addEditAlarmViewModel.backendEvents,
        onEvent = { event ->
            when (event) {
                is AddEditAlarmScreenBackendEvent.AlarmChangesDiscarded -> onCancelClicked()
                is AddEditAlarmScreenBackendEvent.AlarmSaved -> onAlarmSaved()
                is AddEditAlarmScreenBackendEvent.CustomRingtoneRetrievalFinished -> {
                    Toast.makeText(
                        context,
                        if (event.isSuccess) R.string.ringtone_successfully_uploaded
                        else R.string.ringtone_upload_unsuccessful,
                        Toast.LENGTH_LONG
                    ).show()
                }

                is AddEditAlarmScreenBackendEvent.CustomCodeAssignmentFinished -> {
                    Toast.makeText(
                        context,
                        R.string.code_successfully_assigned,
                        Toast.LENGTH_LONG
                    ).show()
                }

                is AddEditAlarmScreenBackendEvent.AlarmDeleted -> onAlarmDeleted()
                is AddEditAlarmScreenBackendEvent.AlarmRingtonePreviewPlaybackError -> {
                    Toast.makeText(
                        context,
                        R.string.there_was_an_issue_playing_ringtone,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    )

    OnResume {
        if (isInTheCameraPermissionFlowForCustomCodeScan) {
            isInTheCameraPermissionFlowForCustomCodeScan = false

            if (permissionsRequester.isCameraPermissionGranted) {
                onScanCustomCodeClicked()
            }
        } else if (addEditAlarmScreenState.ui.permissionsDialogState.isVisible) {
            addEditAlarmViewModel.onEvent(
                AddEditAlarmScreenUserEvent.TrySaveAlarm(
                    cameraPermissionStatus = permissionsRequester.isCameraPermissionGranted,
                    notificationsPermissionStatus =
                        permissionsRequester.isNotificationsPermissionGranted
                )
            )
        }
    }

    BackHandler {
        addEditAlarmViewModel.onEvent(AddEditAlarmScreenUserEvent.OnCancelClicked)
    }

    TimeTickReceiver {
        addEditAlarmViewModel.onEvent(AddEditAlarmScreenUserEvent.RefreshAlarmCountdown)
    }

    AddEditAlarmScreenContent(
        state = addEditAlarmScreenState,
        onEvent = { event ->
            when (event) {
                is AddEditAlarmScreenUserEvent.ConfirmDiscardAlarmChanges -> onCancelClicked()
                is AddEditAlarmScreenUserEvent.SaveAlarmClicked -> {
                    addEditAlarmViewModel.onEvent(
                        AddEditAlarmScreenUserEvent.TrySaveAlarm(
                            cameraPermissionStatus = permissionsRequester.isCameraPermissionGranted,
                            notificationsPermissionStatus =
                                permissionsRequester.isNotificationsPermissionGranted
                        )
                    )
                }

                is AddEditAlarmScreenUserEvent.RequestPermission -> {
                    permissionsRequester.request(event.permission)
                }

                is AddEditAlarmScreenUserEvent.PickCustomRingtone -> {
                    try {
                        audioPickerLauncher.launch("audio/*")
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            resources.getString(R.string.issue_opening_the_page),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                is AddEditAlarmScreenUserEvent.TryScanSpecificCode -> {
                    addEditAlarmViewModel.onEvent(
                        AddEditAlarmScreenUserEvent.AssignCodeDialogVisible(isVisible = false)
                    )

                    if (!permissionsRequester.isCameraPermissionGranted) {
                        isInTheCameraPermissionFlowForCustomCodeScan = true
                        permissionsRequester.request(AlarmPermission.CAMERA)
                    } else {
                        onScanCustomCodeClicked()
                    }
                }

                is AddEditAlarmScreenUserEvent.GoToApplicationSettingsClicked -> {
                    addEditAlarmViewModel.onEvent(
                        AddEditAlarmScreenUserEvent.CameraPermissionDeniedDialogVisible(
                            isVisible = false
                        )
                    )
                    addEditAlarmViewModel.onEvent(
                        AddEditAlarmScreenUserEvent.NotificationsPermissionDeniedDialogVisible(
                            isVisible = false
                        )
                    )
                    permissionsRequester.openApplicationSettings()
                }

                is AddEditAlarmScreenUserEvent.AdvancedSettingsClicked -> {
                    onAdvancedSettingsClicked()
                }

                is AddEditAlarmScreenUserEvent.SpecialSettingsClicked -> {
                    onSpecialSettingsClicked()
                }

                is AddEditAlarmScreenUserEvent.DownloadCode -> {
                    addEditAlarmViewModel.onEvent(
                        AddEditAlarmScreenUserEvent.DownloadCodeDialogVisible(isVisible = false)
                    )

                    try {
                        saveDefaultCodeImageLauncher.launch("QRAlarmCode.png")
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            resources.getString(R.string.issue_opening_the_page),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                is AddEditAlarmScreenUserEvent.AlarmsChainSettingsClicked -> {
                    onAlarmsChainSettingsClicked()
                }

                else -> addEditAlarmViewModel.onEvent(event)
            }
        }
    )
}

@Composable
private fun AddEditAlarmScreenContent(
    state: AddEditAlarmState,
    onEvent: (AddEditAlarmScreenUserEvent) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.alarm),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onEvent(AddEditAlarmScreenUserEvent.OnCancelClicked) }
                    ) {
                        Icon(
                            imageVector = QRAlarmIcons.Close,
                            contentDescription =
                                stringResource(R.string.content_description_close_icon)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onEvent(AddEditAlarmScreenUserEvent.SaveAlarmClicked) }
                    ) {
                        Icon(
                            imageVector = QRAlarmIcons.Done,
                            tint = with(MaterialTheme) {
                                if (isQRAlarmTheme) colorScheme.onSurface
                                else LocalContentColor.current
                            },
                            contentDescription =
                                stringResource(R.string.content_description_done_icon)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        AnimatedContent(
            targetState = state.ui.isLoading,
            contentAlignment = Alignment.Center,
            label = "addEditAlarmScreenLoadingAnimation",
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (MaterialTheme.isQRAlarmTheme)
                        Modifier.background(
                            brush = Brush.verticalGradient(listOf(Jacarta, BlueZodiac))
                        )
                    else Modifier
                )
                .verticalScroll(rememberScrollState())
        ) { isLoading ->
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(paddingValues = paddingValues)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(MaterialTheme.space.xLarge)
                            .align(alignment = Alignment.Center)
                    )
                }
            } else {
                AddEditAlarmSections(
                    state = state,
                    onEvent = onEvent,
                    modifier = Modifier
                        .padding(paddingValues = paddingValues)
                        .adaptiveContentWidth()
                )
            }
        }
    }

    AddEditAlarmDialogs(state = state, onEvent = onEvent)
}

@Composable
private fun AddEditAlarmSections(
    state: AddEditAlarmState,
    onEvent: (AddEditAlarmScreenUserEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val draft = state.draft
    val cardModifier = Modifier
        .fillMaxWidth()
        .padding(
            start = MaterialTheme.space.medium,
            end = MaterialTheme.space.medium,
            bottom = MaterialTheme.space.mediumLarge
        )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        if (draft.alarmHourOfDay != null && draft.alarmMinute != null) {
            AlarmTimeHeader(
                hourOfDay = draft.alarmHourOfDay,
                minute = draft.alarmMinute,
                onTimeChanged = { hourOfDay, minute ->
                    onEvent(
                        AddEditAlarmScreenUserEvent.AlarmTimeChanged(
                            newAlarmHourOfDay = hourOfDay,
                            newAlarmMinute = minute,
                            source = AddEditAlarmScreenUserEvent.AlarmTimeChanged.Source.Spinner
                        )
                    )
                },
                onDialerPickerClicked = {
                    onEvent(AddEditAlarmScreenUserEvent.DialerPickerDialogVisible(isVisible = true))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = MaterialTheme.space.xSmall)
            )
        }

        AlarmScheduleCard(
            daysHoursAndMinutesUntilAlarm = state.ui.daysHoursAndMinutesUntilAlarm,
            onlyOnceAlarmDateInMillis = draft.onlyOnceAlarmDateInMillis,
            isOnlyOnce = draft.alarmRepeatingScheduleWrapper.alarmRepeatingMode == ONLY_ONCE,
            onAlarmDateClicked = {
                onEvent(AddEditAlarmScreenUserEvent.DatePickerDialogVisible(isVisible = true))
            },
            modifier = cardModifier
        )

        AlarmBasicSettingsCard(
            alarmRepeatingScheduleWrapper = draft.alarmRepeatingScheduleWrapper,
            snoozeNumberToDurationPair = draft.snoozeNumberToDurationPair,
            ringtone = draft.ringtone,
            vibrationIntensityPercentage = draft.vibrationIntensityPercentage,
            isVibrationIntensitySupported = state.ui.isVibrationIntensitySupported,
            onRepeatingClicked = {
                onEvent(
                    AddEditAlarmScreenUserEvent
                        .ChooseAlarmRepeatingScheduleDialogVisible(isVisible = true)
                )
            },
            onSnoozeClicked = {
                onEvent(
                    AddEditAlarmScreenUserEvent
                        .ChooseAlarmSnoozeConfigurationDialogVisible(isVisible = true)
                )
            },
            onRingtoneClicked = {
                onEvent(
                    AddEditAlarmScreenUserEvent.ChooseAlarmRingtoneDialogVisible(isVisible = true)
                )
            },
            onVibrationsClicked = {
                onEvent(
                    AddEditAlarmScreenUserEvent
                        .ChooseVibrationIntensityDialogVisible(isVisible = true)
                )
            },
            onVibrationsEnabledChanged = {
                onEvent(AddEditAlarmScreenUserEvent.VibrationsEnabledChanged(areEnabled = it))
            },
            modifier = cardModifier
        )

        val areSavedCodesAvailable = state.previouslySavedCodes.isNotEmpty()

        AlarmCodeCard(
            isCodeEnabled = draft.isCodeEnabled,
            assignedCode = draft.temporaryAssignedCode ?: draft.currentlyAssignedCode,
            onCodeEnabledChanged = {
                onEvent(AddEditAlarmScreenUserEvent.CodeEnabledChanged(isEnabled = it))
            },
            onEditCodeNameClicked = {
                onEvent(AddEditAlarmScreenUserEvent.EditCodeNameDialogVisible(isVisible = true))
            },
            onAssignCodeClicked = {
                onEvent(
                    if (areSavedCodesAvailable) {
                        AddEditAlarmScreenUserEvent.AssignCodeDialogVisible(isVisible = true)
                    } else {
                        AddEditAlarmScreenUserEvent.TryScanSpecificCode
                    }
                )
            },
            onClearAssignedCodeClicked = {
                onEvent(AddEditAlarmScreenUserEvent.ClearAssignedCode)
            },
            onAlarmsChainClicked = {
                onEvent(AddEditAlarmScreenUserEvent.AlarmsChainSettingsClicked)
            },
            onDownloadCodeClicked = {
                onEvent(AddEditAlarmScreenUserEvent.DownloadCodeDialogVisible(isVisible = true))
            },
            modifier = cardModifier
        )

        AlarmLabelCard(
            initialAlarmLabel = draft.alarmLabel,
            onAlarmLabelChanged = {
                onEvent(AddEditAlarmScreenUserEvent.AlarmLabelChanged(newAlarmLabel = it))
            },
            modifier = cardModifier
        )

        MoreAlarmSettingsCard(
            onAdvancedSettingsClicked = {
                onEvent(AddEditAlarmScreenUserEvent.AdvancedSettingsClicked)
            },
            onSpecialSettingsClicked = {
                onEvent(AddEditAlarmScreenUserEvent.SpecialSettingsClicked)
            },
            modifier = cardModifier
        )

        if (state.ui.isEditingExistingAlarm) {
            DeleteAlarmButton(
                onClick = {
                    onEvent(AddEditAlarmScreenUserEvent.DeleteAlarmDialogVisible(isVisible = true))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = MaterialTheme.space.medium,
                        top = MaterialTheme.space.small,
                        end = MaterialTheme.space.medium
                    )
            )
        }

        Spacer(modifier = Modifier.height(MaterialTheme.space.mediumLarge))
    }
}

@AdaptivePreviews
@Composable
private fun AddEditAlarmScreenContentPreview() {
    QRAlarmTheme {
        AddEditAlarmScreenContent(
            state = AddEditAlarmState(
                draft = AlarmDraft(alarmHourOfDay = 8, alarmMinute = 0),
                ui = AddEditAlarmUiState(isLoading = false)
            ),
            onEvent = { }
        )
    }
}