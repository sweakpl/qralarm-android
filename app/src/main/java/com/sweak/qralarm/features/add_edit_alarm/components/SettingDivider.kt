package com.sweak.qralarm.features.add_edit_alarm.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sweak.qralarm.core.designsystem.theme.space

@Composable
fun SettingDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = LocalContentColor.current,
        modifier = Modifier.padding(horizontal = MaterialTheme.space.medium)
    )
}
