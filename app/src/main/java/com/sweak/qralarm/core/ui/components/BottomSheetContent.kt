package com.sweak.qralarm.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sweak.qralarm.core.designsystem.component.verticalScrollWithScrollbar
import com.sweak.qralarm.core.designsystem.theme.space

@Composable
fun BottomSheetContent(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScrollWithScrollbar()
            .padding(
                start = MaterialTheme.space.mediumLarge,
                end = MaterialTheme.space.mediumLarge,
                bottom = MaterialTheme.space.xLarge
            ),
        content = content
    )
}
