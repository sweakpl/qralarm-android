package com.sweak.qralarm.alarm.navigation

import android.os.SystemClock
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.sweak.qralarm.core.navigation.NavigationState
import com.sweak.qralarm.core.navigation.Navigator
import com.sweak.qralarm.core.navigation.routes.AlarmRoute
import com.sweak.qralarm.core.navigation.routes.DisableAlarmScannerRoute
import com.sweak.qralarm.core.navigation.routes.EmergencyRoute
import com.sweak.qralarm.core.navigation.toEntries
import com.sweak.qralarm.features.alarm.AlarmScreen
import com.sweak.qralarm.features.disable_alarm_scanner.DisableAlarmScannerScreen
import com.sweak.qralarm.features.emergency.task.EmergencyScreen
import kotlin.time.Duration.Companion.seconds

@Composable
fun AlarmNavContent(
    navigationState: NavigationState,
    navigator: Navigator,
    isTransient: Boolean,
    onStopAlarm: () -> Unit,
    onSnoozeAlarm: () -> Unit,
    onAlarmDisabledWithCode: (uriStringToTryToOpen: String?) -> Unit,
    onEmergencyTaskCompleted: () -> Unit
) {
    val onCloseClicked = rememberDebouncedGoBack(navigator)

    val alarmEntryProvider = entryProvider {
        entry<AlarmRoute> { route ->
            AlarmScreen(
                idOfAlarm = route.idOfAlarm,
                isTransient = isTransient,
                onStopAlarm = onStopAlarm,
                onRequestCodeScan = {
                    navigator.navigate(
                        DisableAlarmScannerRoute(
                            idOfAlarm = route.idOfAlarm,
                            isDisablingBeforeAlarmFired = false
                        )
                    )
                },
                onSnoozeAlarm = onSnoozeAlarm,
                onEmergencyClicked = {
                    navigator.navigate(EmergencyRoute(idOfAlarmToCancel = route.idOfAlarm))
                }
            )
        }

        entry<DisableAlarmScannerRoute> { route ->
            DisableAlarmScannerScreen(
                idOfAlarm = route.idOfAlarm,
                isDisablingBeforeAlarmFired = route.isDisablingBeforeAlarmFired,
                onAlarmDisabled = onAlarmDisabledWithCode,
                onCloseClicked = onCloseClicked
            )
        }

        entry<EmergencyRoute> { route ->
            EmergencyScreen(
                idOfAlarmToCancel = route.idOfAlarmToCancel,
                onCloseClicked = onCloseClicked,
                onEmergencyTaskCompleted = onEmergencyTaskCompleted
            )
        }
    }

    NavDisplay(
        entries = navigationState.toEntries(
            entryProvider = { alarmEntryProvider(it) }
        ),
        onBack = { navigator.goBack() },
        transitionSpec = { fadeIn() togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith fadeOut() },
        predictivePopTransitionSpec = { EnterTransition.None togetherWith fadeOut() }
    )
}

// Prevents excessive back navigation due to a double close press:
@Composable
private fun rememberDebouncedGoBack(navigator: Navigator): () -> Unit = remember(navigator) {
    var lastGoBackTimeMillis: Long? = null

    return@remember {
        val currentTimeMillis = SystemClock.elapsedRealtime()
        val millisSinceLastGoBack = lastGoBackTimeMillis?.let { currentTimeMillis - it }

        if (millisSinceLastGoBack == null ||
            millisSinceLastGoBack >= GO_BACK_DEBOUNCE_DURATION.inWholeMilliseconds
        ) {
            lastGoBackTimeMillis = currentTimeMillis
            navigator.goBack()
        }
    }
}

private val GO_BACK_DEBOUNCE_DURATION = 3.seconds
