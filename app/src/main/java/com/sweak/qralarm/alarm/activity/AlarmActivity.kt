package com.sweak.qralarm.alarm.activity

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.sweak.qralarm.alarm.navigation.AlarmNavContent
import com.sweak.qralarm.app.activity.MainActivity
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.domain.alarm.StopAlarmRinging
import com.sweak.qralarm.core.domain.user.UserDataRepository
import com.sweak.qralarm.core.domain.user.model.Theme
import com.sweak.qralarm.core.navigation.Navigator
import com.sweak.qralarm.core.navigation.rememberNavigationState
import com.sweak.qralarm.core.navigation.routes.AlarmRoute
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@AndroidEntryPoint
class AlarmActivity : FragmentActivity() {

    @Inject
    lateinit var userDataRepository: UserDataRepository

    @Inject
    lateinit var stopAlarmRinging: StopAlarmRinging

    private var alarmId: Long = 0L
    private var isLaunchedFromMainActivity: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        showOverLockScreen()

        alarmId = intent.extras?.getLong(EXTRA_ALARM_ID) ?: 0
        isLaunchedFromMainActivity =
            intent.extras?.getBoolean(EXTRA_LAUNCHED_FROM_MAIN_ACTIVITY) == true

        setContent {
            val theme by userDataRepository.theme.collectAsStateWithLifecycle(Theme.Default)

            QRAlarmTheme(theme = theme) {
                val startRoute = AlarmRoute(idOfAlarm = alarmId)
                val navigationState = rememberNavigationState(
                    startRoute = startRoute,
                    topLevelRoutes = setOf(startRoute)
                )
                val navigator = remember { Navigator(navigationState) }

                AlarmNavContent(
                    navigationState = navigationState,
                    navigator = navigator,
                    isTransient = !isLaunchedFromMainActivity,
                    onStopAlarm = { finishAlarm() },
                    onSnoozeAlarm = ::finishSnoozedAlarm,
                    onAlarmDisabledWithCode = { uriStringToTryToOpen ->
                        if (uriStringToTryToOpen == null) {
                            finishAlarm(
                                onRingingStopped = {
                                    navigator.goBack()
                                    delay(ALARM_CONFIRMATION_DISPLAY_DURATION)
                                }
                            )
                        } else {
                            finishAlarmAndOpenUri(
                                uriString = uriStringToTryToOpen,
                                onUnlockCancelled = { navigator.goBack() }
                            )
                        }
                    },
                    onEmergencyTaskCompleted = { finishAlarm() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        isLaunchedFromMainActivity =
            intent.extras?.getBoolean(EXTRA_LAUNCHED_FROM_MAIN_ACTIVITY) == true
    }

    private fun finishAlarm(
        openUri: Uri? = null,
        onRingingStopped: suspend () -> Unit = {}
    ) {
        lifecycleScope.launch {
            stopAlarmRinging(alarmId = alarmId)
            onRingingStopped()
            finish()

            val isUriOpened = openUri != null && tryOpenUri(openUri)

            if (!isUriOpened && isLaunchedFromMainActivity) {
                startActivity(Intent(this@AlarmActivity, MainActivity::class.java))
            }
        }
    }

    private fun finishAlarmAndOpenUri(uriString: String, onUnlockCancelled: () -> Unit) {
        val hasWebScheme = uriString.startsWith("http://") || uriString.startsWith("https://")
        val uri = (if (hasWebScheme) uriString else "http://$uriString").toUri()

        val keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager

        if (!keyguardManager.isKeyguardSecure || !keyguardManager.isDeviceLocked) {
            finishAlarm(openUri = uri)
            return
        }

        keyguardManager.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = finishAlarm(openUri = uri)

                override fun onDismissCancelled() = onUnlockCancelled()
            }
        )
    }

    private fun tryOpenUri(uri: Uri): Boolean =
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
            true
        } catch (_: Exception) {
            false
        }

    // An activity launched from MainActivity stays open to show the snoozed alarm:
    private fun finishSnoozedAlarm() {
        lifecycleScope.launch {
            stopAlarmRinging(alarmId = alarmId)

            if (!isLaunchedFromMainActivity) {
                delay(ALARM_CONFIRMATION_DISPLAY_DURATION)
                finish()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.apply {
                addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
                addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
            }
        }

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        const val EXTRA_ALARM_ID = "alarmId"
        const val EXTRA_LAUNCHED_FROM_MAIN_ACTIVITY = "launchedFromMainActivity"

        private val ALARM_CONFIRMATION_DISPLAY_DURATION = 3.seconds
    }
}
