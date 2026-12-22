package com.sweak.qralarm.core.ui.components.code_scanner.compose

import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.SurfaceRequest
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import com.sweak.qralarm.R
import com.sweak.qralarm.core.designsystem.icon.QRAlarmIcons
import com.sweak.qralarm.core.designsystem.theme.space
import com.sweak.qralarm.core.ui.adaptive.ScreenLayout
import com.sweak.qralarm.core.ui.adaptive.rememberScreenLayout
import com.sweak.qralarm.core.ui.components.CodeNameChip
import com.sweak.qralarm.core.ui.components.code_scanner.ScanOverlay

@Composable
fun CodeScanner(
    surfaceRequest: SurfaceRequest?,
    isFlashEnabled: Boolean,
    codeName: String?,
    onCloseClicked: () -> Unit,
    onToggleFlash: () -> Unit,
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier
) {
    val layoutDirection = LocalLayoutDirection.current

    Box(modifier = modifier) {
        surfaceRequest?.let { request ->
            CameraXViewfinder(
                implementationMode = ImplementationMode.EMBEDDED,
                surfaceRequest = request,
                modifier = Modifier.fillMaxSize()
            )
        }

        ScanOverlay()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(
                    start = paddingValues.calculateStartPadding(layoutDirection) +
                            MaterialTheme.space.mediumLarge,
                    top = paddingValues.calculateTopPadding() + MaterialTheme.space.mediumLarge,
                    end = paddingValues.calculateEndPadding(layoutDirection) +
                            MaterialTheme.space.mediumLarge
                )
        ) {
            val isTwoPane = rememberScreenLayout() == ScreenLayout.TwoPane

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onCloseClicked) {
                    Icon(
                        imageVector = QRAlarmIcons.Close,
                        contentDescription =
                            stringResource(R.string.content_description_close_icon),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(MaterialTheme.space.xLarge)
                    )
                }

                if (isTwoPane) {
                    CodeName(
                        codeName = codeName,
                        modifier = Modifier
                            .weight(1f)
                            .wrapContentWidth()
                    )
                }

                IconButton(onClick = onToggleFlash) {
                    Icon(
                        imageVector =
                            if (isFlashEnabled) QRAlarmIcons.FlashOff
                            else QRAlarmIcons.FlashOn,
                        contentDescription =
                            stringResource(R.string.content_description_flash_icon),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(MaterialTheme.space.xLarge)
                    )
                }
            }

            if (!isTwoPane) {
                CodeName(
                    codeName = codeName,
                    modifier = Modifier.padding(top = MaterialTheme.space.medium)
                )
            }
        }
    }
}

@Composable
private fun CodeName(
    codeName: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = codeName != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        CodeNameChip(codeName = codeName ?: "")
    }
}
