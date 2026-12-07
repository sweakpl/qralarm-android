package com.sweak.qralarm.features.custom_code_scanner

import androidx.camera.core.ImageAnalysis
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isInstanceOf
import com.sweak.qralarm.core.ui.components.code_scanner.CodeScannerCamera
import com.sweak.qralarm.core.ui.components.code_scanner.CodeScannerCameraInitializationException
import com.sweak.qralarm.core.ui.components.code_scanner.analyzer.ZXingCodeAnalyzer
import com.sweak.qralarm.fixture.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CustomCodeScannerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val codeScannerCamera = mockk<CodeScannerCamera>()

    @Test
    fun `given the camera fails, when it is initialized, then the error is sent once`() =
        runTest {
            // Given
            val analyzer = slot<ImageAnalysis.Analyzer>()
            coEvery {
                codeScannerCamera.run(any(), any(), any(), capture(analyzer), any())
            } throws CodeScannerCameraInitializationException(IllegalArgumentException())
            val viewModel = CustomCodeScannerViewModel(
                shouldScanForDefaultCode = true,
                userDataRepository = mockk(),
                codesRepository = mockk(),
                codeScannerCamera = codeScannerCamera
            )
            val backendEvents = mutableListOf<CustomCodeScannerScreenBackendEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.backendEvents.collect { backendEvents.add(it) }
            }

            // When
            viewModel.onEvent(
                CustomCodeScannerScreenUserEvent.InitializeCamera(
                    appContext = mockk(),
                    lifecycleOwner = mockk(),
                    windowInfo = mockk()
                )
            )

            // Then
            assertThat(analyzer.captured).isInstanceOf<ZXingCodeAnalyzer>()
            assertThat(backendEvents).containsExactly(
                CustomCodeScannerScreenBackendEvent.CameraInitializationError
            )
        }
}
