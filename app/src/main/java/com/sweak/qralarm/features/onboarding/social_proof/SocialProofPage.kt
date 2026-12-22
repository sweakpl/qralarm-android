package com.sweak.qralarm.features.onboarding.social_proof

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
import androidx.compose.ui.text.style.TextAlign
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.preview.AdaptivePreviews
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.adaptive.AdaptiveScreen
import com.sweak.qralarm.core.ui.adaptive.TwoPaneRow
import com.sweak.qralarm.core.ui.adaptive.adaptiveContentWidth
import com.sweak.qralarm.features.onboarding.social_proof.components.ReviewsCarousel

@Composable
fun SocialProofPage(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    AdaptiveScreen(
        singlePane = { SocialProofPageSinglePane(isActive = isActive, modifier = modifier) },
        twoPane = { SocialProofPageTwoPane(isActive = isActive, modifier = modifier) }
    )
}

@Composable
private fun SocialProofPageSinglePane(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                top = MaterialTheme.space.xLarge,
                bottom = MaterialTheme.space.small
            )
    ) {
        SocialProofTitle(
            modifier = Modifier
                .adaptiveContentWidth()
                .padding(
                    start = MaterialTheme.space.mediumLarge,
                    end = MaterialTheme.space.mediumLarge,
                    bottom = MaterialTheme.space.mediumLarge
                )
        )

        ReviewsCarousel(
            isActive = isActive,
            modifier = Modifier.adaptiveContentWidth()
        )
    }
}

@Composable
private fun SocialProofPageTwoPane(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    TwoPaneRow(
        start = {
            SocialProofTitle(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = MaterialTheme.space.mediumLarge,
                        top = MaterialTheme.space.medium,
                        bottom = MaterialTheme.space.medium
                    )
            )
        },
        end = {
            ReviewsCarousel(
                isActive = isActive,
                modifier = Modifier.padding(vertical = MaterialTheme.space.medium)
            )
        },
        modifier = modifier.fillMaxSize()
    )
}

@Composable
private fun SocialProofTitle(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.thousands_of_mornings_changed),
        style = MaterialTheme.typography.displayLarge,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@AdaptivePreviews
@Composable
private fun SocialProofPagePreview() {
    QRAlarmTheme {
        SocialProofPage(
            isActive = true,
            modifier = Modifier.fillMaxSize()
        )
    }
}
