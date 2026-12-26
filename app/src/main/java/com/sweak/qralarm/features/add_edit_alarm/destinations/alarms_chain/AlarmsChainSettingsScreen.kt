package com.sweak.qralarm.features.add_edit_alarm.destinations.alarms_chain

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
import com.sweak.qralarm.core.ui.adaptive.AdaptiveLazyColumn
import com.sweak.qralarm.core.ui.components.ToggleSetting
import com.sweak.qralarm.features.add_edit_alarm.AlarmDraftHandle
import com.sweak.qralarm.features.add_edit_alarm.destinations.alarms_chain.components.AddNewChainedAlarmCard
import com.sweak.qralarm.features.add_edit_alarm.destinations.alarms_chain.components.OriginalAlarmCard
import com.sweak.qralarm.features.add_edit_alarm.model.AlarmDraft

@Composable
fun AlarmsChainSettingsScreen(
    alarmDraftHandle: AlarmDraftHandle,
    onCancelClicked: () -> Unit,
    onRedirectToQRAlarmPro: () -> Unit
) {
    val draft by alarmDraftHandle.draft.collectAsStateWithLifecycle()

    AlarmsChainSettingsScreenContent(
        draft = draft,
        onEvent = { event ->
            when (event) {
                is AlarmsChainSettingsScreenUserEvent.OnCancelClicked -> {
                    onCancelClicked()
                }

                is AlarmsChainSettingsScreenUserEvent.TryUseEarlyChainDismissal,
                is AlarmsChainSettingsScreenUserEvent.AddNewChainedAlarmClicked -> {
                    onRedirectToQRAlarmPro()
                }
            }
        }
    )
}

@Composable
private fun AlarmsChainSettingsScreenContent(
    draft: AlarmDraft,
    onEvent: (AlarmsChainSettingsScreenUserEvent) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.alarms_chain),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onEvent(AlarmsChainSettingsScreenUserEvent.OnCancelClicked) }
                    ) {
                        Icon(
                            imageVector = QRAlarmIcons.BackArrow,
                            contentDescription =
                                stringResource(R.string.content_description_back_arrow_icon)
                        )
                    }
                }
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (MaterialTheme.isQRAlarmTheme)
                        Modifier.background(
                            brush = Brush.verticalGradient(listOf(Jacarta, BlueZodiac))
                        )
                    else Modifier
                )
        ) {
            AdaptiveLazyColumn(modifier = Modifier.padding(paddingValues = paddingValues)) {
                item(key = "alarms_chain_description") {
                    Text(
                        text = stringResource(R.string.alarms_chain_description),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .padding(
                                start = MaterialTheme.space.medium,
                                top = MaterialTheme.space.medium,
                                end = MaterialTheme.space.medium,
                                bottom = MaterialTheme.space.large
                            )
                    )
                }

                item(key = "early_chain_dismissal_setting") {
                    Card(
                        modifier = Modifier
                            .padding(
                                start = MaterialTheme.space.medium,
                                end = MaterialTheme.space.medium,
                                bottom = MaterialTheme.space.large
                            )
                    ) {
                        ToggleSetting(
                            isChecked = false,
                            onCheckedChange = {
                                onEvent(AlarmsChainSettingsScreenUserEvent.TryUseEarlyChainDismissal)
                            },
                            title = stringResource(R.string.early_chain_dismissal),
                            description = stringResource(R.string.early_chain_dismissal_description)
                        )
                    }
                }

                item(key = "original_alarm_card") {
                    if (draft.alarmHourOfDay != null && draft.alarmMinute != null) {
                        OriginalAlarmCard(
                            alarmHourOfDay = draft.alarmHourOfDay,
                            alarmMinute = draft.alarmMinute,
                            modifier = Modifier.padding(horizontal = MaterialTheme.space.medium)
                        )
                    }
                }

                item(key = "add_new_chained_alarm_card") {
                    AddNewChainedAlarmCard(
                        onAddNewChainedAlarmClicked = {
                            onEvent(AlarmsChainSettingsScreenUserEvent.AddNewChainedAlarmClicked)
                        },
                        modifier = Modifier
                            .padding(
                                start = MaterialTheme.space.medium,
                                end = MaterialTheme.space.medium,
                                bottom = MaterialTheme.space.medium
                            )
                    )
                }
            }
        }
    }
}

@AdaptivePreviews
@Composable
private fun AlarmsChainSettingsScreenContentPreview() {
    QRAlarmTheme {
        AlarmsChainSettingsScreenContent(
            draft = AlarmDraft(alarmHourOfDay = 7, alarmMinute = 30),
            onEvent = {}
        )
    }
}