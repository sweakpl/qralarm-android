package com.sweak.qralarm.features.custom_code_scanner

import android.util.Log
import androidx.camera.camera2.Camera2Config
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.ui.platform.WindowInfo
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sweak.qralarm.core.domain.alarm.CodesRepository
import com.sweak.qralarm.core.domain.user.UserDataRepository
import com.sweak.qralarm.core.ui.components.code_scanner.analyzer.CodeDetector
import com.sweak.qralarm.core.ui.components.code_scanner.analyzer.ConsecutiveMatchCodeDetector
import com.sweak.qralarm.core.ui.components.code_scanner.analyzer.ZXingCodeAnalyzer
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@HiltViewModel(assistedFactory = CustomCodeScannerViewModel.Factory::class)
class CustomCodeScannerViewModel @AssistedInject constructor(
    @Assisted private val shouldScanForDefaultCode: Boolean,
    private val userDataRepository: UserDataRepository,
    private val codesRepository: CodesRepository
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(shouldScanForDefaultCode: Boolean): CustomCodeScannerViewModel
    }

    private var _state = MutableStateFlow(CustomCodeScannerScreenState())
    var state = _state.asStateFlow()

    private val backendEventsChannel = Channel<CustomCodeScannerScreenBackendEvent>()
    val backendEvents = backendEventsChannel.receiveAsFlow()

    private var camera: Camera? = null

    private var hasHandledFoundCode = false

    fun onEvent(event: CustomCodeScannerScreenUserEvent) {
        when (event) {
            is CustomCodeScannerScreenUserEvent.InitializeCamera -> viewModelScope.launch {
                val cameraPreviewUseCase = getCameraPreviewUseCase()
                val imageAnalysisUseCase = getImageAnalysisUseCase()
                val cameraExecutor = Executors.newSingleThreadExecutor()

                imageAnalysisUseCase.setAnalyzer(cameraExecutor, getCodeAnalyzer())

                try {
                    ProcessCameraProvider.configureInstance(Camera2Config.defaultConfig())
                } catch (_: IllegalStateException) { /* no-op */
                }

                var processCameraProvider: ProcessCameraProvider? = null

                try {
                    // Fails with InitializationException when CameraX finds no usable camera
                    val provider = ProcessCameraProvider.awaitInstance(event.appContext)
                        .also { it.unbindAll() }
                    processCameraProvider = provider

                    camera = provider.bindToLifecycle(
                        event.lifecycleOwner,
                        DEFAULT_BACK_CAMERA,
                        cameraPreviewUseCase,
                        imageAnalysisUseCase
                    ).apply {
                        configureAutoFocus(event.windowInfo)
                    }
                } catch (exception: Exception) {
                    if (exception !is IllegalStateException &&
                        exception !is IllegalArgumentException &&
                        exception !is UnsupportedOperationException &&
                        exception !is CameraInfoUnavailableException &&
                        exception !is InitializationException
                    ) {
                        throw exception
                    }

                    cleanUpCameraResources(
                        cameraPreviewUseCase,
                        imageAnalysisUseCase,
                        processCameraProvider,
                        cameraExecutor
                    )
                    backendEventsChannel.send(
                        CustomCodeScannerScreenBackendEvent.CameraInitializationError
                    )
                }

                try {
                    awaitCancellation()
                } finally {
                    cleanUpCameraResources(
                        cameraPreviewUseCase,
                        imageAnalysisUseCase,
                        processCameraProvider,
                        cameraExecutor
                    )
                }
            }

            is CustomCodeScannerScreenUserEvent.ToggleFlash -> {
                camera?.let {
                    val flashEnabled = !state.value.isFlashEnabled
                    it.cameraControl.enableTorch(flashEnabled)

                    _state.update { currentState ->
                        currentState.copy(isFlashEnabled = flashEnabled)
                    }
                }
            }

            else -> { /* no-op */
            }
        }
    }

    private fun cleanUpCameraResources(
        cameraPreviewUseCase: Preview,
        imageAnalysisUseCase: ImageAnalysis,
        processCameraProvider: ProcessCameraProvider?,
        cameraExecutor: ExecutorService?
    ) {
        // A newer scanner may have taken the camera over by now (its unbindAll() on start
        // removed our use cases), so release only what is still ours to not stop its camera.
        if (processCameraProvider?.isBound(imageAnalysisUseCase) == true) {
            turnOffFlash()
        }
        imageAnalysisUseCase.clearAnalyzer()
        processCameraProvider?.unbind(cameraPreviewUseCase, imageAnalysisUseCase)
        camera = null
        cameraExecutor?.let { if (!it.isShutdown) it.shutdownNow() }
    }

    private fun getCodeAnalyzer(): ZXingCodeAnalyzer {
        return ZXingCodeAnalyzer(ConsecutiveMatchCodeDetector(getBarcodeDetector()))
    }

    private fun getBarcodeDetector(): CodeDetector =
        object : CodeDetector {
            override fun onCodeFound(codeValue: String, hasStrongErrorCorrection: Boolean) {
                if (hasHandledFoundCode) return
                hasHandledFoundCode = true

                viewModelScope.launch {
                    if (shouldScanForDefaultCode) {
                        codesRepository.setDefaultAlarmCode(value = codeValue, name = null)
                    } else {
                        userDataRepository.setTemporaryScannedCode(code = codeValue)
                    }

                    backendEventsChannel.send(
                        CustomCodeScannerScreenBackendEvent.CustomCodeSaved
                    )
                }
            }

            override fun onError(exception: Exception) {
                Log.e("BarcodeDetector", exception.toString())
            }
        }

    private fun getCameraPreviewUseCase() =
        Preview.Builder().build().apply {
            setSurfaceProvider { newSurfaceRequest ->
                _state.update { currentState ->
                    currentState.copy(surfaceRequest = newSurfaceRequest)
                }
            }
        }

    private fun getImageAnalysisUseCase() =
        ImageAnalysis.Builder().apply {
            setResolutionSelector(ResolutionSelector.Builder().build())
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

    private fun turnOffFlash() {
        if (state.value.isFlashEnabled) {
            camera?.cameraControl?.enableTorch(false)
        }
    }
}