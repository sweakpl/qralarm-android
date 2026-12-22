package com.sweak.qralarm.core.ui.components.code_scanner

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import androidx.annotation.MainThread
import androidx.camera.camera2.Camera2Config
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.ui.platform.WindowInfo
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.awaitCancellation
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@MainThread
class CodeScannerCamera @Inject constructor() {

    private var camera: Camera? = null
    private var isTorchEnabled = false

    /**
     * Runs the camera until the calling coroutine gets cancelled, then releases it.
     *
     * @throws CodeScannerCameraInitializationException when the camera can't be bound. Everything
     * has been released by then.
     */
    suspend fun run(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        windowInfo: WindowInfo,
        analyzer: ImageAnalysis.Analyzer,
        onSurfaceRequest: (SurfaceRequest) -> Unit
    ): Nothing {
        val previewUseCase = getPreviewUseCase(onSurfaceRequest)
        val imageAnalysisUseCase = getImageAnalysisUseCase()
        val analyzerExecutor = Executors.newSingleThreadExecutor()
        var processCameraProvider: ProcessCameraProvider? = null
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val displayListener = object : DisplayManager.DisplayListener {
            override fun onDisplayChanged(displayId: Int) {
                if (displayId != Display.DEFAULT_DISPLAY) return

                val rotation = displayManager.getDisplay(displayId)?.rotation ?: return
                previewUseCase.targetRotation = rotation
                imageAnalysisUseCase.targetRotation = rotation
            }

            override fun onDisplayAdded(displayId: Int) = Unit

            override fun onDisplayRemoved(displayId: Int) = Unit
        }

        try {
            imageAnalysisUseCase.setAnalyzer(analyzerExecutor, analyzer)

            try {
                ProcessCameraProvider.configureInstance(Camera2Config.defaultConfig())
            } catch (_: IllegalStateException) { /* already configured */
            }

            try {
                processCameraProvider =
                    ProcessCameraProvider.awaitInstance(context).also { it.unbindAll() }

                camera = processCameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    DEFAULT_BACK_CAMERA,
                    previewUseCase,
                    imageAnalysisUseCase
                ).apply {
                    configureAutoFocus(windowInfo)
                    if (isTorchEnabled) {
                        cameraControl.enableTorch(true)
                    }
                }
            } catch (exception: Exception) {
                throw if (exception.isCameraInitializationError()) {
                    CodeScannerCameraInitializationException(exception)
                } else {
                    exception
                }
            }

            displayManager.registerDisplayListener(
                displayListener,
                Handler(Looper.getMainLooper())
            )

            awaitCancellation()
        } finally {
            displayManager.unregisterDisplayListener(displayListener)
            // A newer scanner may have taken the camera over by now (its unbindAll() on start
            // removed our use cases), so release only what is still ours to not stop its camera.
            if (processCameraProvider?.isBound(imageAnalysisUseCase) == true) {
                turnOffTorch()
            }
            imageAnalysisUseCase.clearAnalyzer()
            processCameraProvider?.unbind(previewUseCase, imageAnalysisUseCase)
            camera = null
            analyzerExecutor.shutdownNow()
        }
    }

    /**
     * @return whether the torch is enabled now or null when there is no running camera.
     */
    fun toggleTorch(): Boolean? {
        val cameraControl = camera?.cameraControl ?: return null

        isTorchEnabled = !isTorchEnabled
        cameraControl.enableTorch(isTorchEnabled)

        return isTorchEnabled
    }

    private fun turnOffTorch() {
        if (isTorchEnabled) {
            camera?.cameraControl?.enableTorch(false)
        }
    }

    private fun getPreviewUseCase(onSurfaceRequest: (SurfaceRequest) -> Unit) =
        Preview.Builder().build().apply {
            setSurfaceProvider { onSurfaceRequest(it) }
        }

    private fun getImageAnalysisUseCase() =
        ImageAnalysis.Builder().apply {
            setResolutionSelector(ResolutionSelector.Builder().build())

            // ZXing doesn't rotate the frames itself, so the camera has to do it. But the
            // Android 13 ImageWriter double-closes buffer fences in the frame rotation path,
            // crashing PowerVR devices - this got fixed in Android 14
            // https://android.googlesource.com/platform/frameworks/base/+/1165c90081ab1ae67b74fffff2c604573b3bde45
            if (Build.VERSION.SDK_INT != Build.VERSION_CODES.TIRAMISU) {
                setOutputImageRotationEnabled(true)
            }
        }.build()

    private fun Camera.configureAutoFocus(windowInfo: WindowInfo) {
        val windowHeight = windowInfo.containerSize.height.toFloat()
        val windowWidth = windowInfo.containerSize.width.toFloat()
        val autoFocusPoint = SurfaceOrientedMeteringPointFactory(
            windowWidth,
            windowHeight
        ).createPoint(windowWidth / 2, windowHeight / 2)

        cameraControl.startFocusAndMetering(
            FocusMeteringAction
                .Builder(autoFocusPoint, FocusMeteringAction.FLAG_AF)
                .setAutoCancelDuration(2, TimeUnit.SECONDS)
                .build()
        )
    }

    private fun Exception.isCameraInitializationError() =
        this is IllegalStateException ||
                this is IllegalArgumentException ||
                this is UnsupportedOperationException ||
                this is CameraInfoUnavailableException ||
                this is InitializationException
}

class CodeScannerCameraInitializationException(
    override val cause: Exception
) : Exception(cause)
