package com.sweak.qralarm.core.ui.adaptive

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

object AdaptiveDefaults {
    val MaxContentWidth = 600.dp
}

fun Modifier.adaptiveContentWidth(): Modifier = this
    .fillMaxWidth()
    .wrapContentWidth(Alignment.CenterHorizontally)
    .widthIn(max = AdaptiveDefaults.MaxContentWidth)
    .fillMaxWidth()

@Composable
fun rememberAdaptiveHorizontalPadding(minPadding: Dp): Dp {
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }

    return remember(windowWidth, minPadding) {
        max(minPadding, (windowWidth - AdaptiveDefaults.MaxContentWidth) / 2)
    }
}
