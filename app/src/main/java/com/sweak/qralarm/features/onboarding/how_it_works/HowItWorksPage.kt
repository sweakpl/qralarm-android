package com.sweak.qralarm.features.onboarding.how_it_works

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.preview.AdaptivePreviews
import com.sweak.qralarm.core.designsystem.theme.Gold
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.adaptive.AdaptiveScreen
import com.sweak.qralarm.core.ui.adaptive.TwoPaneRow
import com.sweak.qralarm.core.ui.adaptive.adaptiveContentWidth
import com.sweak.qralarm.features.onboarding.how_it_works.components.StepsCard

@Composable
fun HowItWorksPage(modifier: Modifier = Modifier) {
    AdaptiveScreen(
        singlePane = { HowItWorksPageSinglePane(modifier = modifier) },
        twoPane = { HowItWorksPageTwoPane(modifier = modifier) }
    )
}

@Composable
private fun HowItWorksPageSinglePane(modifier: Modifier = Modifier) {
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
        HowItWorksTexts(
            modifier = Modifier.padding(bottom = MaterialTheme.space.mediumLarge)
        )

        StepsCard()
    }
}

@Composable
private fun HowItWorksPageTwoPane(modifier: Modifier = Modifier) {
    TwoPaneRow(
        start = {
            HowItWorksTexts(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = MaterialTheme.space.medium)
            )
        },
        end = {
            StepsCard(modifier = Modifier.padding(vertical = MaterialTheme.space.medium))
        },
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = MaterialTheme.space.mediumLarge)
    )
}

@Composable
private fun HowItWorksTexts(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.the_cure_isnt_louder),
            style = MaterialTheme.typography.displaySmall
        )
        Text(
            text = stringResource(R.string.its_further_away),
            style = MaterialTheme.typography.displaySmall,
            color = Gold,
            modifier = Modifier.padding(bottom = MaterialTheme.space.mediumLarge)
        )

        Text(
            text = stringResource(R.string.how_it_works_subtitle),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@AdaptivePreviews
@Composable
private fun HowItWorksPagePreview() {
    QRAlarmTheme {
        HowItWorksPage(modifier = Modifier.fillMaxSize())
    }
}
