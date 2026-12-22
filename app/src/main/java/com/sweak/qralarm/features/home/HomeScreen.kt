package com.sweak.qralarm.features.home

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.preview.AdaptivePreviews
import com.sweak.qralarm.core.designsystem.theme.BlueZodiac
import com.sweak.qralarm.core.designsystem.theme.Jacarta
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.isQRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.adaptive.AdaptiveLazyColumn
import com.sweak.qralarm.core.ui.compose_util.ObserveAsEvents
import com.sweak.qralarm.core.ui.compose_util.OnResume
import com.sweak.qralarm.core.ui.compose_util.getAlarmInString
import com.sweak.qralarm.core.ui.compose_util.rememberAlarmPermissionsRequester
import com.sweak.qralarm.core.ui.model.AlarmRepeatingScheduleWrapper
import com.sweak.qralarm.features.home.components.AlarmCard
import com.sweak.qralarm.features.home.components.AlarmsListHeader
import com.sweak.qralarm.features.home.components.HomeDialogs
import com.sweak.qralarm.features.home.components.NoAlarmsCard
import com.sweak.qralarm.features.home.components.model.AlarmWrapper

@Composable
fun HomeScreen(
    onAddNewAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
    onMenuClicked: () -> Unit,
    onRedirectToScanner: (alarmId: Long) -> Unit,
    onRedirectToEmergency: (alarmId: Long) -> Unit,
    onGoToOptimizationClicked: () -> Unit
) {
    val homeViewModel = hiltViewModel<HomeViewModel>()
    val homeScreenState by homeViewModel.state.collectAsStateWithLifecycle()

    val permissionsRequester = rememberAlarmPermissionsRequester(
        onCameraRationaleRequired = {
            homeViewModel.onEvent(
                HomeScreenUserEvent.CameraPermissionDeniedDialogVisible(isVisible = true)
            )
        },
        onNotificationsRationaleRequired = {
            homeViewModel.onEvent(
                HomeScreenUserEvent.NotificationsPermissionDeniedDialogVisible(isVisible = true)
            )
        }
    )

    val context = LocalContext.current

    ObserveAsEvents(
        flow = homeViewModel.backendEvents,
        onEvent = { event ->
            when (event) {
                is HomeScreenBackendEvent.RedirectToAddEditAlarm -> {
                    if (event.alarmId == null) {
                        onAddNewAlarm()
                    } else {
                        onEditAlarm(event.alarmId)
                    }
                }

                is HomeScreenBackendEvent.CanNotEditAlarm -> {
                    Toast.makeText(
                        context,
                        R.string.cancellation_lock_active_use_toggle_to_disable,
                        Toast.LENGTH_LONG
                    ).show()
                }

                is HomeScreenBackendEvent.CanNotDisableAlarm -> onRedirectToScanner(event.alarmId)
            }
        }
    )

    OnResume {
        if (homeScreenState.permissionsDialogState.isVisible) {
            homeViewModel.onEvent(
                HomeScreenUserEvent.TryChangeAlarmEnabled(
                    cameraPermissionStatus = permissionsRequester.isCameraPermissionGranted,
                    notificationsPermissionStatus =
                        permissionsRequester.isNotificationsPermissionGranted
                )
            )
        }
    }

    HomeScreenContent(
        state = homeScreenState,
        onEvent = { event ->
            when (event) {
                is HomeScreenUserEvent.MenuClicked -> onMenuClicked()
                is HomeScreenUserEvent.AlarmEnabledChangeClicked -> {
                    homeViewModel.onEvent(
                        event = HomeScreenUserEvent.TryChangeAlarmEnabled(
                            alarmId = event.alarmId,
                            enabled = event.enabled,
                            ignoreCancelLock = event.fromSnackbar,
                            cameraPermissionStatus = permissionsRequester.isCameraPermissionGranted,
                            notificationsPermissionStatus =
                                permissionsRequester.isNotificationsPermissionGranted
                        )
                    )
                }

                is HomeScreenUserEvent.RequestPermission -> {
                    permissionsRequester.request(event.permission)
                }

                is HomeScreenUserEvent.GoToApplicationSettingsClicked -> {
                    homeViewModel.onEvent(
                        HomeScreenUserEvent.CameraPermissionDeniedDialogVisible(
                            isVisible = false
                        )
                    )
                    homeViewModel.onEvent(
                        HomeScreenUserEvent.NotificationsPermissionDeniedDialogVisible(
                            isVisible = false
                        )
                    )
                    permissionsRequester.openApplicationSettings()
                }

                is HomeScreenUserEvent.GoToOptimizationClicked -> {
                    homeViewModel.onEvent(
                        HomeScreenUserEvent.OptimizationGuideDialogVisible(isVisible = false)
                    )
                    homeViewModel.onEvent(
                        HomeScreenUserEvent.AlarmMissedDialogVisible(isVisible = false)
                    )

                    onGoToOptimizationClicked()
                }

                is HomeScreenUserEvent.EmergencyClicked -> onRedirectToEmergency(event.alarmId)
                else -> homeViewModel.onEvent(event)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreenContent(
    state: HomeScreenState,
    onEvent: (HomeScreenUserEvent) -> Unit
) {
    UpcomingAlarmSnackbar(state = state, onEvent = onEvent)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.home),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onEvent(HomeScreenUserEvent.MenuClicked) }
                    ) {
                        Icon(
                            imageVector = QRAlarmIcons.Menu,
                            contentDescription =
                                stringResource(R.string.content_description_menu_icon)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEvent(HomeScreenUserEvent.AddNewAlarm) }
            ) {
                Icon(
                    imageVector = QRAlarmIcons.Add,
                    contentDescription = stringResource(R.string.content_description_add_icon),
                    modifier = Modifier.size(size = MaterialTheme.space.large)
                )
            }
        },
        floatingActionButtonPosition = FabPosition.End,
        snackbarHost = { SnackbarHost(hostState = state.snackbarHostState) }
    ) { paddingValues ->
        AnimatedContent(
            targetState = state.isLoading,
            contentAlignment = Alignment.Center,
            label = "homeScreenLoadingAnimation",
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (MaterialTheme.isQRAlarmTheme)
                        Modifier.background(
                            brush = Brush.verticalGradient(listOf(Jacarta, BlueZodiac))
                        )
                    else Modifier
                )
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
                AdaptiveLazyColumn(modifier = Modifier.padding(paddingValues = paddingValues)) {
                    item {
                        AlarmsListHeader(
                            onAddNewAlarmClicked = { onEvent(HomeScreenUserEvent.AddNewAlarm) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = MaterialTheme.space.medium,
                                    top = MaterialTheme.space.medium,
                                    end = MaterialTheme.space.small,
                                    bottom = MaterialTheme.space.mediumLarge
                                )
                        )
                    }

                    if (state.activeAlarmWrappers.isEmpty() &&
                        state.nonActiveAlarmWrappers.isEmpty()
                    ) {
                        item {
                            NoAlarmsCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MaterialTheme.space.medium)
                            )
                        }
                    }

                    alarmsSection(
                        titleResId = R.string.active_alarms,
                        alarmWrappers = state.activeAlarmWrappers,
                        onEvent = onEvent
                    )

                    alarmsSection(
                        titleResId = R.string.non_active_alarms,
                        alarmWrappers = state.nonActiveAlarmWrappers,
                        onEvent = onEvent
                    )

                    item {
                        Spacer(
                            modifier = Modifier.height(
                                MaterialTheme.space.run { xxLarge + small }
                            )
                        )
                    }
                }
            }
        }
    }

    HomeDialogs(state = state, onEvent = onEvent)
}

@Composable
private fun UpcomingAlarmSnackbar(
    state: HomeScreenState,
    onEvent: (HomeScreenUserEvent) -> Unit
) {
    val upcomingAlarmMessage = state.upcomingAlarmMessage ?: return
    val upcomingAlarmMessageBody = getAlarmInString(
        daysHoursAndMinutesUntilAlarm = upcomingAlarmMessage.daysHoursAndMinutesUntilAlarm
    )
    val cancelActionLabel = stringResource(R.string.cancel)

    LaunchedEffect(key1 = upcomingAlarmMessage) {
        val result = state.snackbarHostState.showSnackbar(
            message = upcomingAlarmMessageBody,
            actionLabel = cancelActionLabel,
            duration = SnackbarDuration.Short
        )
        onEvent(
            HomeScreenUserEvent.UpcomingAlarmMessageShown(
                alarmContentHash = upcomingAlarmMessage.alarmContentHash
            )
        )

        if (result == SnackbarResult.ActionPerformed) {
            onEvent(
                HomeScreenUserEvent.AlarmEnabledChangeClicked(
                    alarmId = upcomingAlarmMessage.alarmId,
                    enabled = false,
                    fromSnackbar = true
                )
            )
        }
    }
}

private fun LazyListScope.alarmsSection(
    @StringRes titleResId: Int,
    alarmWrappers: List<AlarmWrapper>,
    onEvent: (HomeScreenUserEvent) -> Unit
) {
    if (alarmWrappers.isEmpty()) return

    item {
        Text(
            text = stringResource(titleResId),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .padding(
                    start = MaterialTheme.space.medium,
                    end = MaterialTheme.space.medium,
                    bottom = MaterialTheme.space.medium
                )
                .animateItem()
        )
    }

    items(
        items = alarmWrappers,
        key = { it.alarmId }
    ) {
        AlarmCard(
            alarmWrapper = it,
            onClick = { alarmId ->
                onEvent(HomeScreenUserEvent.EditAlarmClicked(alarmId = alarmId))
            },
            onAlarmEnabledChanged = { alarmId, enabled ->
                onEvent(
                    HomeScreenUserEvent.AlarmEnabledChangeClicked(
                        alarmId = alarmId,
                        enabled = enabled
                    )
                )
            },
            onSkipNextAlarmChanged = { alarmId, skip ->
                onEvent(HomeScreenUserEvent.SkipNextAlarmChanged(alarmId = alarmId, skip = skip))
            },
            onCopyAlarmClick = { alarmId ->
                onEvent(HomeScreenUserEvent.CopyAlarm(alarmId = alarmId))
            },
            onDeleteAlarmClick = { alarmId ->
                onEvent(HomeScreenUserEvent.TryDeleteAlarm(alarmId = alarmId))
            },
            onEmergencyClick = { alarmId ->
                onEvent(HomeScreenUserEvent.EmergencyClicked(alarmId = alarmId))
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = MaterialTheme.space.medium,
                    end = MaterialTheme.space.medium,
                    bottom = MaterialTheme.space.medium
                )
                .animateItem()
        )
    }
}

@AdaptivePreviews
@Composable
private fun HomeScreenContentPreview() {
    QRAlarmTheme {
        HomeScreenContent(
            state = HomeScreenState(
                isLoading = false,
                activeAlarmWrappers = listOf(
                    AlarmWrapper(
                        alarmId = 0,
                        alarmHourOfDay = 8,
                        alarmMinute = 0,
                        alarmLabel = "Work alarm",
                        nextAlarmTimeInMillis = 1732604400000,
                        alarmRepeatingScheduleWrapper = AlarmRepeatingScheduleWrapper(
                            alarmRepeatingMode = AlarmRepeatingScheduleWrapper.AlarmRepeatingMode.EVERYDAY
                        ),
                        isAlarmEnabled = true,
                        isCodeEnabled = true,
                        skipNextAlarmConfig = AlarmWrapper.SkipNextAlarmConfig(
                            isSkippingNextAlarm = true,
                            isSkippingSupported = true
                        ),
                        isEmergencyAvailable = true
                    )
                ),
                nonActiveAlarmWrappers = listOf(
                    AlarmWrapper(
                        alarmId = 1,
                        alarmHourOfDay = 9,
                        alarmMinute = 0,
                        alarmLabel = "Weekend alarm",
                        nextAlarmTimeInMillis = 1732604400000,
                        alarmRepeatingScheduleWrapper = AlarmRepeatingScheduleWrapper(),
                        isAlarmEnabled = false,
                        isCodeEnabled = false,
                        skipNextAlarmConfig = AlarmWrapper.SkipNextAlarmConfig(),
                        isEmergencyAvailable = false
                    )
                )
            ),
            onEvent = {}
        )
    }
}