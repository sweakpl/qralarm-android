package com.sweak.qralarm.features.onboarding.oversleeping_problem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sweak.qralarm.core.designsystem.preview.AdaptivePreviews
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.adaptive.AdaptiveScreen
import com.sweak.qralarm.core.ui.adaptive.TwoPaneRow
import com.sweak.qralarm.core.ui.adaptive.adaptiveContentWidth
import com.sweak.qralarm.features.onboarding.oversleeping_problem.components.SoundsFamiliarCard
import com.sweak.qralarm.features.onboarding.oversleeping_problem.components.StatisticCard

@Composable
fun OversleepingProblemPage(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    AdaptiveScreen(
        singlePane = {
            OversleepingProblemPageSinglePane(isActive = isActive, modifier = modifier)
        },
        twoPane = {
            OversleepingProblemPageTwoPane(isActive = isActive, modifier = modifier)
        }
    )
}

@Composable
private fun OversleepingProblemPageSinglePane(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .adaptiveContentWidth()
            .padding(
                start = MaterialTheme.space.medium,
                top = MaterialTheme.space.xLarge,
                end = MaterialTheme.space.medium,
                bottom = MaterialTheme.space.small
            )
    ) {
        StatisticCard(
            isActive = isActive,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = MaterialTheme.space.mediumLarge)
        )
        SoundsFamiliarCard(
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun OversleepingProblemPageTwoPane(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    TwoPaneRow(
        start = {
            StatisticCard(
                isActive = isActive,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = MaterialTheme.space.medium)
            )
        },
        end = {
            SoundsFamiliarCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = MaterialTheme.space.medium)
            )
        },
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = MaterialTheme.space.mediumLarge)
    )
}

@AdaptivePreviews
@Composable
private fun OversleepingProblemPagePreview() {
    QRAlarmTheme {
        OversleepingProblemPage(
            isActive = true,
            modifier = Modifier.fillMaxSize()
        )
    }
}
