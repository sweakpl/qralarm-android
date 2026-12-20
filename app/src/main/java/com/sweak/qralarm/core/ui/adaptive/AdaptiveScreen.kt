package com.sweak.qralarm.core.ui.adaptive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.sweak.qralarm.core.designsystem.theme.space

@Composable
fun AdaptiveScreen(
    singlePane: @Composable () -> Unit,
    twoPane: (@Composable () -> Unit)? = null
) {
    val screenLayout = rememberScreenLayout()

    if (twoPane != null && screenLayout == ScreenLayout.TwoPane) {
        twoPane()
    } else {
        singlePane()
    }
}

@Composable
fun TwoPaneRow(
    start: @Composable ColumnScope.() -> Unit,
    end: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    startWeight: Float = 0.5f,
    verticalArrangement: Arrangement.Vertical = Arrangement.Center,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally
) {
    require(startWeight > 0f && startWeight < 1f)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.space.mediumLarge)
    ) {
        FillOrScrollColumn(
            modifier = Modifier.weight(startWeight),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = start
        )
        FillOrScrollColumn(
            modifier = Modifier.weight(1f - startWeight),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = end
        )
    }
}
