package com.sweak.qralarm.core.designsystem.component

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.nonInteractiveScrollbar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun Modifier.verticalScrollWithScrollbar(): Modifier {
    val scrollState = rememberScrollState()
    val scrollIndicatorState = scrollState.scrollIndicatorState

    return this
        .then(
            if (scrollIndicatorState != null) {
                Modifier.nonInteractiveScrollbar(
                    state = scrollIndicatorState,
                    orientation = Orientation.Vertical,
                    isFadeEnabled = false
                )
            } else {
                Modifier
            }
        )
        .verticalScroll(scrollState)
}
