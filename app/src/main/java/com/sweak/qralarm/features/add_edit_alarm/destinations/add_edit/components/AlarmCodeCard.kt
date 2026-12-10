package com.sweak.qralarm.features.add_edit_alarm.destinations.add_edit.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.isQRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.components.NavigationButton
import com.sweak.qralarm.core.ui.components.ToggleSetting
import com.sweak.qralarm.core.ui.model.Code
import com.sweak.qralarm.core.ui.toBidiIsolated
import com.sweak.qralarm.features.add_edit_alarm.components.SettingDivider
import com.sweak.qralarm.features.add_edit_alarm.components.SimpleSetting

@Composable
fun AlarmCodeCard(
    isCodeEnabled: Boolean,
    assignedCode: Code?,
    onCodeEnabledChanged: (Boolean) -> Unit,
    onEditCodeNameClicked: () -> Unit,
    onAssignCodeClicked: () -> Unit,
    onClearAssignedCodeClicked: () -> Unit,
    onAlarmsChainClicked: () -> Unit,
    onDownloadCodeClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        ToggleSetting(
            isChecked = isCodeEnabled,
            onCheckedChange = onCodeEnabledChanged,
            title = stringResource(R.string.use_qr_bar_code),
            compactHeight = true
        )

        AnimatedVisibility(visible = isCodeEnabled) {
            Column {
                SettingDivider()

                AnimatedContent(
                    targetState = assignedCode != null,
                    label = "Code assigning animation"
                ) { isAnyCodeAssigned ->
                    Column {
                        if (isAnyCodeAssigned) {
                            AssignedCode(
                                code = assignedCode,
                                onEditCodeNameClicked = onEditCodeNameClicked,
                                onAssignNewCodeClicked = onAssignCodeClicked,
                                onClearAssignedCodeClicked = onClearAssignedCodeClicked
                            )
                        } else {
                            AssignCodePrompt(onAssignCodeClicked = onAssignCodeClicked)
                        }

                        SettingDivider()

                        SimpleSetting(
                            onClick = onAlarmsChainClicked,
                            title = stringResource(R.string.alarms_chain),
                            description = pluralStringResource(R.plurals.alarms_active, 0, 0),
                            icon = QRAlarmIcons.Chain,
                            iconContentDescription =
                                stringResource(R.string.content_description_chain_icon)
                        )

                        SettingDivider()

                        SimpleSetting(
                            onClick = onDownloadCodeClicked,
                            title = stringResource(R.string.dont_have_code)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignedCode(
    code: Code?,
    onEditCodeNameClicked: () -> Unit,
    onAssignNewCodeClicked: () -> Unit,
    onClearAssignedCodeClicked: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(all = MaterialTheme.space.medium)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = MaterialTheme.space.smallMedium)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.space.small)
            ) {
                Icon(
                    imageVector = QRAlarmIcons.QrCode,
                    contentDescription = stringResource(R.string.content_description_qr_code_icon),
                    modifier = Modifier.size(MaterialTheme.space.mediumLarge)
                )

                Text(
                    text = code?.name ?: stringResource(R.string.code_assigned),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Text(
                text = stringResource(
                    R.string.current_code,
                    (code?.value ?: "").toBidiIsolated()
                ),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = MaterialTheme.space.xSmall)
            )
        }

        AssignedCodeMenu(
            onEditCodeNameClicked = onEditCodeNameClicked,
            onAssignNewCodeClicked = onAssignNewCodeClicked,
            onClearAssignedCodeClicked = onClearAssignedCodeClicked
        )
    }
}

@Composable
private fun AssignedCodeMenu(
    onEditCodeNameClicked: () -> Unit,
    onAssignNewCodeClicked: () -> Unit,
    onClearAssignedCodeClicked: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    IconButton(onClick = { expanded = true }) {
        Icon(
            imageVector = QRAlarmIcons.More,
            contentDescription = stringResource(R.string.content_description_more_icon)
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = with(MaterialTheme) {
                if (isQRAlarmTheme) colorScheme.surfaceContainerHighest
                else colorScheme.surfaceContainer
            }
        ) {
            val themedItemColors = with(MaterialTheme) {
                if (isQRAlarmTheme) {
                    MenuDefaults.itemColors(
                        textColor = colorScheme.onSurface,
                        leadingIconColor = colorScheme.onSurface
                    )
                } else {
                    MenuDefaults.itemColors()
                }
            }

            AssignedCodeMenuItem(
                text = stringResource(R.string.edit_code_name),
                icon = QRAlarmIcons.Edit,
                iconContentDescription = stringResource(R.string.content_description_edit_icon),
                colors = themedItemColors,
                onClick = {
                    expanded = false
                    onEditCodeNameClicked()
                }
            )

            AssignedCodeMenuItem(
                text = stringResource(R.string.assign_new_code),
                icon = QRAlarmIcons.QrCodeScanner,
                iconContentDescription =
                    stringResource(R.string.content_description_qr_code_scanner_icon),
                colors = themedItemColors,
                onClick = {
                    expanded = false
                    onAssignNewCodeClicked()
                }
            )

            AssignedCodeMenuItem(
                text = stringResource(R.string.clear_assigned_code),
                icon = QRAlarmIcons.Delete,
                iconContentDescription = stringResource(R.string.content_description_delete_icon),
                colors = MenuDefaults.itemColors(
                    textColor = MaterialTheme.colorScheme.error,
                    leadingIconColor = MaterialTheme.colorScheme.error
                ),
                onClick = {
                    expanded = false
                    onClearAssignedCodeClicked()
                }
            )
        }
    }
}

@Composable
private fun AssignedCodeMenuItem(
    text: String,
    icon: ImageVector,
    iconContentDescription: String,
    colors: MenuItemColors,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(text = text, style = MaterialTheme.typography.labelMedium) },
        leadingIcon = { Icon(imageVector = icon, contentDescription = iconContentDescription) },
        onClick = onClick,
        colors = colors
    )
}

@Composable
private fun AssignCodePrompt(onAssignCodeClicked: () -> Unit) {
    Column {
        Text(
            text = stringResource(R.string.assign_specific_code),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(
                start = MaterialTheme.space.medium,
                top = MaterialTheme.space.medium,
                end = MaterialTheme.space.medium,
                bottom = MaterialTheme.space.xSmall
            )
        )

        Text(
            text = stringResource(R.string.assign_specific_code_description),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = MaterialTheme.space.medium)
        )

        NavigationButton(
            text = stringResource(R.string.scan_your_own_code),
            onClick = onAssignCodeClicked,
            modifier = Modifier.padding(all = MaterialTheme.space.medium)
        )
    }
}

@Preview
@Composable
private fun AlarmCodeCardAssignedPreview() {
    QRAlarmTheme {
        AlarmCodeCard(
            isCodeEnabled = true,
            assignedCode = Code(value = "https://example.com", name = "Kitchen"),
            onCodeEnabledChanged = {},
            onEditCodeNameClicked = {},
            onAssignCodeClicked = {},
            onClearAssignedCodeClicked = {},
            onAlarmsChainClicked = {},
            onDownloadCodeClicked = {}
        )
    }
}

@Preview
@Composable
private fun AlarmCodeCardNotAssignedPreview() {
    QRAlarmTheme {
        AlarmCodeCard(
            isCodeEnabled = true,
            assignedCode = null,
            onCodeEnabledChanged = {},
            onEditCodeNameClicked = {},
            onAssignCodeClicked = {},
            onClearAssignedCodeClicked = {},
            onAlarmsChainClicked = {},
            onDownloadCodeClicked = {}
        )
    }
}
