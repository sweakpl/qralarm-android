package com.sweak.qralarm.features.disable_alarm_scanner

import android.os.Build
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
import com.sweak.qralarm.core.domain.alarm.Alarm
import com.sweak.qralarm.core.domain.alarm.AlarmsRepository
import com.sweak.qralarm.core.domain.alarm.DismissAlarm
import com.sweak.qralarm.core.ui.components.code_scanner.analyzer.CodeDetector
import com.sweak.qralarm.core.ui.components.code_scanner.analyzer.ZXingCodeAnalyzer
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel(assistedFactory = DisableAlarmScannerViewModel.Factory::class)
class DisableAlarmScannerViewModel @AssistedInject constructor(
    @Assisted private val idOfAlarm: Long,
    @Assisted private val isDisablingBeforeAlarmFired: Boolean,
    private val alarmsRepository: AlarmsRepository,
    private val dismissAlarm: DismissAlarm
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            idOfAlarm: Long,
            isDisablingBeforeAlarmFired: Boolean
        ): DisableAlarmScannerViewModel
    }

    private lateinit var alarm: Alarm

    private var camera: Camera? = null
    private var shouldScan = true

    private var _state = MutableStateFlow(DisableAlarmScannerScreenState())
    val state = _state.asStateFlow()

    private val backendEventsChannel = Channel<DisableAlarmScannerScreenBackendEvent>()
    val backendEvents = backendEventsChannel.receiveAsFlow()

    private var lastWrongCodeWarningMillis = 0L
    private val wrongCodeWarningDelayMillis = 3000L

    init {
        viewModelScope.launch {
            alarmsRepository.getAlarm(alarmId = idOfAlarm)?.let {
                alarm = it

                _state.update { currentState ->
                    currentState.copy(codeName = alarm.assignedCode?.name)
                }
            }
        }
    }

    fun onEvent(event: DisableAlarmScannerScreenUserEvent) {
        when (event) {
            is DisableAlarmScannerScreenUserEvent.InitializeCamera -> viewModelScope.launch {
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
                        DisableAlarmScannerScreenBackendEvent.CameraInitializationError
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

            is DisableAlarmScannerScreenUserEvent.ToggleFlash -> {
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

    private fun getCodeAnalyzer(): ImageAnalysis.Analyzer {
        return ZXingCodeAnalyzer(getBarcodeDetector())
    }

    private fun getBarcodeDetector(): CodeDetector =
        object : CodeDetector {
            override fun onCodeFound(codeValue: String, hasStrongErrorCorrection: Boolean) {
                if (shouldScan && ::alarm.isInitialized) {
                    shouldScan = false

                    viewModelScope.launch {
                        if (alarm.assignedCode == null) {
                            dismissAlarmWithCode(codeValue)
                        } else {
                            if (codeValue == alarm.assignedCode?.value) {
                                dismissAlarmWithCode(codeValue)
                            } else {
                                showIncorrectCodeWarning()

                                shouldScan = true
                            }
                        }
                    }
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

    private fun turnOffFlash() {
        if (state.value.isFlashEnabled) {
            camera?.cameraControl?.enableTorch(false)
        }
    }

    private suspend fun dismissAlarmWithCode(scannedCodeText: String) {
        dismissAlarm(
            alarmId = alarm.alarmId,
            reason = if (isDisablingBeforeAlarmFired) {
                DismissAlarm.Reason.CodeScannedBeforeAlarmFired
            } else {
                DismissAlarm.Reason.CodeScanned
            }
        )

        sendCorrectCodeScannedConfirmation(scannedCodeText)
    }

    private suspend fun sendCorrectCodeScannedConfirmation(scannedCodeText: String) {
        backendEventsChannel.send(
            DisableAlarmScannerScreenBackendEvent.CorrectCodeScanned(
                uriStringToOpen =
                    if (alarm.isOpenCodeLinkEnabled) scannedCodeText else null
            )
        )
    }

    private suspend fun showIncorrectCodeWarning() = coroutineScope {
        val currentTimeInMillis = System.currentTimeMillis()

        if (currentTimeInMillis - lastWrongCodeWarningMillis > wrongCodeWarningDelayMillis) {
            _state.update { currentState ->
                currentState.copy(shouldShowIncorrectCodeWarning = true)
            }

            lastWrongCodeWarningMillis = currentTimeInMillis

            launch {
                delay(2500.milliseconds)

                _state.update { currentState ->
                    currentState.copy(shouldShowIncorrectCodeWarning = false)
                }
            }
        }
    }
}
