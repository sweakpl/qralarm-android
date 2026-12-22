package com.sweak.qralarm.features.custom_code_scanner

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sweak.qralarm.core.domain.alarm.CodesRepository
import com.sweak.qralarm.core.domain.user.UserDataRepository
import com.sweak.qralarm.core.ui.components.code_scanner.CodeScannerCamera
import com.sweak.qralarm.core.ui.components.code_scanner.CodeScannerCameraInitializationException
import com.sweak.qralarm.core.ui.components.code_scanner.analyzer.CodeDetector
import com.sweak.qralarm.core.ui.components.code_scanner.analyzer.ConsecutiveMatchCodeDetector
import com.sweak.qralarm.core.ui.components.code_scanner.analyzer.ZXingCodeAnalyzer
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = CustomCodeScannerViewModel.Factory::class)
class CustomCodeScannerViewModel @AssistedInject constructor(
    @Assisted private val shouldScanForDefaultCode: Boolean,
    private val userDataRepository: UserDataRepository,
    private val codesRepository: CodesRepository,
    private val codeScannerCamera: CodeScannerCamera
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(shouldScanForDefaultCode: Boolean): CustomCodeScannerViewModel
    }

    private var cameraJob: Job? = null

    private var _state = MutableStateFlow(CustomCodeScannerScreenState())
    var state = _state.asStateFlow()

    private val backendEventsChannel = Channel<CustomCodeScannerScreenBackendEvent>()
    val backendEvents = backendEventsChannel.receiveAsFlow()

    private var hasHandledFoundCode = false

    fun onEvent(event: CustomCodeScannerScreenUserEvent) {
        when (event) {
            is CustomCodeScannerScreenUserEvent.InitializeCamera -> {
                val previousCameraJob = cameraJob
                cameraJob = viewModelScope.launch {
                    previousCameraJob?.cancelAndJoin()

                    try {
                        codeScannerCamera.run(
                            context = event.appContext,
                            lifecycleOwner = event.lifecycleOwner,
                            windowInfo = event.windowInfo,
                            analyzer = getCodeAnalyzer(),
                            onSurfaceRequest = { surfaceRequest ->
                                _state.update { currentState ->
                                    currentState.copy(surfaceRequest = surfaceRequest)
                                }
                            }
                        )
                    } catch (_: CodeScannerCameraInitializationException) {
                        backendEventsChannel.send(
                            CustomCodeScannerScreenBackendEvent.CameraInitializationError
                        )
                    }
                }
            }

            is CustomCodeScannerScreenUserEvent.ToggleFlash -> {
                codeScannerCamera.toggleTorch()?.let { flashEnabled ->
                    _state.update { currentState ->
                        currentState.copy(isFlashEnabled = flashEnabled)
                    }
                }
            }

            else -> { /* no-op */
            }
        }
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
}
