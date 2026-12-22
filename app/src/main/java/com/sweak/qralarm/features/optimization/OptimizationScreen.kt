package com.sweak.qralarm.features.optimization

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.preview.AdaptivePreviews
import com.sweak.qralarm.core.designsystem.theme.BlueZodiac
import com.sweak.qralarm.core.designsystem.theme.Jacarta
import com.sweak.qralarm.core.designsystem.theme.QRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.isQRAlarmTheme
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.adaptive.FillOrScrollColumn
import com.sweak.qralarm.core.ui.adaptive.ScreenLayout
import com.sweak.qralarm.core.ui.adaptive.adaptiveContentWidth
import com.sweak.qralarm.core.ui.adaptive.rememberScreenLayout
import com.sweak.qralarm.core.ui.compose_util.OnResume
import com.sweak.qralarm.features.optimization.components.BackgroundWorkPage
import com.sweak.qralarm.features.optimization.components.BestSettingsPage
import com.sweak.qralarm.features.optimization.components.FullyOptimizePage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@SuppressLint("BatteryLife")
@Composable
fun OptimizationScreen(
    isLaunchedFromMenu: Boolean,
    onBackClicked: () -> Unit
) {
    val optimizationViewModel =
        hiltViewModel<OptimizationViewModel, OptimizationViewModel.Factory> { factory ->
            factory.create(isLaunchedFromMenu = isLaunchedFromMenu)
        }
    val optimizationScreenState by optimizationViewModel.state.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val resources = LocalResources.current
    val uriHandler = LocalUriHandler.current

    OnResume { optimizationViewModel.refresh() }

    OptimizationScreenContent(
        state = optimizationScreenState,
        onEvent = { event ->
            when (event) {
                is OptimizationScreenUserEvent.OnBackClicked -> onBackClicked()
                is OptimizationScreenUserEvent.EnableBackgroundWork -> {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                        )
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            resources.getString(
                                R.string.setting_unavailable_refer_to_the_next_step
                            ),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                is OptimizationScreenUserEvent.BackgroundWorkWebsiteClicked -> {
                    try {
                        uriHandler.openUri(resources.getString(R.string.dontkilmyapp_com_full_uri))
                    } catch (exception: Exception) {
                        if (exception is ActivityNotFoundException ||
                            exception is IllegalArgumentException
                        ) {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.issue_opening_the_page),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

                is OptimizationScreenUserEvent.ApplicationSettingsClicked -> {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = "package:${context.packageName}".toUri()
                        }
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptimizationScreenContent(
    state: OptimizationScreenState,
    onEvent: (OptimizationScreenUserEvent) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.optimize_qralarm),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onEvent(OptimizationScreenUserEvent.OnBackClicked) }
                    ) {
                        Icon(
                            imageVector = QRAlarmIcons.BackArrow,
                            contentDescription =
                                stringResource(R.string.content_description_back_arrow_icon)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        val pagerState = rememberPagerState(pageCount = { 3 })
        val composableScope = rememberCoroutineScope()
        var buttonsDisabledTimeout by remember { mutableIntStateOf(0) }
        val screenLayout = rememberScreenLayout()

        LaunchedEffect(true) {
            if (state.shouldDelayInstructionsTransitions) {
                buttonsDisabledTimeout = 5

                repeat(5) {
                    delay(1.seconds)
                    buttonsDisabledTimeout -= 1
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (MaterialTheme.isQRAlarmTheme)
                        Modifier.background(
                            brush = Brush.verticalGradient(listOf(Jacarta, BlueZodiac))
                        )
                    else Modifier
                )
                .padding(paddingValues = paddingValues)
        ) {
            if (screenLayout == ScreenLayout.TwoPane) {
                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(MaterialTheme.space.mediumLarge),
                    modifier = Modifier.weight(1f)
                ) {
                    FillOrScrollColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        OptimizationHeader(modifier = Modifier.adaptiveContentWidth())
                    }

                    OptimizationPager(
                        state = state,
                        pagerState = pagerState,
                        verticalArrangement = Arrangement.Center,
                        onEvent = onEvent,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                OptimizationHeader(modifier = Modifier.adaptiveContentWidth())

                HorizontalDivider(
                    thickness = 1.dp,
                    color = LocalContentColor.current,
                    modifier = Modifier
                        .adaptiveContentWidth()
                        .padding(horizontal = MaterialTheme.space.medium)
                )

                OptimizationPager(
                    state = state,
                    pagerState = pagerState,
                    verticalArrangement = Arrangement.Top,
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = LocalContentColor.current,
                modifier = Modifier
                    .adaptiveContentWidth()
                    .padding(horizontal = MaterialTheme.space.medium)
            )

            Row(
                modifier = Modifier
                    .adaptiveContentWidth()
                    .padding(all = MaterialTheme.space.medium)
            ) {
                TextButton(
                    onClick = {
                        if (pagerState.currentPage != 0) {
                            composableScope.launch {
                                pagerState.animateScrollToPage(page = pagerState.currentPage - 1)
                            }
                        }
                    },
                    enabled = pagerState.currentPage != 0 && buttonsDisabledTimeout <= 0,
                    modifier = Modifier.padding(horizontal = MaterialTheme.space.medium)
                ) {
                    Text(text = stringResource(R.string.previous))
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage == 2) {
                            onEvent(OptimizationScreenUserEvent.OnBackClicked)
                        } else {
                            composableScope.launch {
                                if (state.shouldDelayInstructionsTransitions) {
                                    buttonsDisabledTimeout = 5
                                }

                                pagerState.animateScrollToPage(page = pagerState.currentPage + 1)

                                if (state.shouldDelayInstructionsTransitions) {
                                    repeat(5) {
                                        delay(1.seconds)
                                        buttonsDisabledTimeout -= 1
                                    }
                                }
                            }
                        }
                    },
                    enabled = buttonsDisabledTimeout <= 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(
                            if (pagerState.currentPage == 2) R.string.lets_go
                            else R.string.next_step
                        ) + if (buttonsDisabledTimeout != 0) " ($buttonsDisabledTimeout)" else ""
                    )
                }
            }
        }
    }
}

@Composable
private fun OptimizationHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.ensure_the_best_performance),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .padding(
                    start = MaterialTheme.space.medium,
                    top = MaterialTheme.space.mediumLarge,
                    end = MaterialTheme.space.medium,
                    bottom = MaterialTheme.space.small
                )
        )

        Text(
            text = stringResource(R.string.optimization_screen_description),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .padding(
                    start = MaterialTheme.space.medium,
                    end = MaterialTheme.space.medium,
                    bottom = MaterialTheme.space.mediumLarge
                )
        )
    }
}

@Composable
private fun OptimizationPager(
    state: OptimizationScreenState,
    pagerState: PagerState,
    verticalArrangement: Arrangement.Vertical,
    onEvent: (OptimizationScreenUserEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = false,
        modifier = modifier
    ) { page ->
        FillOrScrollColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = verticalArrangement
        ) {
            when (page) {
                0 -> BackgroundWorkPage(
                    isIgnoringBatteryOptimizations = state.isIgnoringBatteryOptimizations,
                    onClick = {
                        onEvent(OptimizationScreenUserEvent.EnableBackgroundWork)
                    },
                    modifier = Modifier
                        .adaptiveContentWidth()
                        .padding(all = MaterialTheme.space.medium)
                )

                1 -> BestSettingsPage(
                    onClick = {
                        onEvent(OptimizationScreenUserEvent.ApplicationSettingsClicked)
                    },
                    modifier = Modifier
                        .adaptiveContentWidth()
                        .padding(all = MaterialTheme.space.medium)
                )

                2 -> FullyOptimizePage(
                    onClick = {
                        onEvent(OptimizationScreenUserEvent.BackgroundWorkWebsiteClicked)
                    },
                    modifier = Modifier
                        .adaptiveContentWidth()
                        .padding(all = MaterialTheme.space.medium)
                )
            }
        }
    }
}

@AdaptivePreviews
@Composable
private fun OptimizationScreenContentPreview() {
    QRAlarmTheme {
        OptimizationScreenContent(
            state = OptimizationScreenState(),
            onEvent = {}
        )
    }
}