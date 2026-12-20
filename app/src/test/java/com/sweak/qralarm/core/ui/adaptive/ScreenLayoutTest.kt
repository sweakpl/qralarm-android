package com.sweak.qralarm.core.ui.adaptive

import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(TestParameterInjector::class)
class ScreenLayoutTest {

    enum class WindowCase(
        val widthDp: Float,
        val heightDp: Float,
        val expectedLayout: ScreenLayout
    ) {
        PHONE_PORTRAIT(widthDp = 411f, heightDp = 891f, expectedLayout = ScreenLayout.SinglePane),
        SMALL_PHONE_LANDSCAPE(widthDp = 592f, heightDp = 360f, expectedLayout = ScreenLayout.SinglePane),
        PHONE_LANDSCAPE(widthDp = 800f, heightDp = 360f, expectedLayout = ScreenLayout.TwoPane),
        LARGE_PHONE_LANDSCAPE(widthDp = 891f, heightDp = 411f, expectedLayout = ScreenLayout.TwoPane),
        FOLDABLE_UNFOLDED(widthDp = 673f, heightDp = 841f, expectedLayout = ScreenLayout.SinglePane),
        MEDIUM_WIDTH_MEDIUM_HEIGHT(widthDp = 700f, heightDp = 480f, expectedLayout = ScreenLayout.SinglePane),
        TABLET_PORTRAIT(widthDp = 800f, heightDp = 1280f, expectedLayout = ScreenLayout.SinglePane),
        TABLET_LANDSCAPE(widthDp = 1280f, heightDp = 800f, expectedLayout = ScreenLayout.TwoPane),
        DESKTOP_WINDOW(widthDp = 1920f, heightDp = 1080f, expectedLayout = ScreenLayout.TwoPane),
        EXPANDED_WIDTH_AT_BREAKPOINT(widthDp = 840f, heightDp = 900f, expectedLayout = ScreenLayout.TwoPane)
    }

    @Test
    fun `screenLayoutFor picks the layout from width and height size classes`(
        @TestParameter windowCase: WindowCase
    ) {
        val windowSizeClass = WindowSizeClass.BREAKPOINTS_V2.computeWindowSizeClass(
            widthDp = windowCase.widthDp,
            heightDp = windowCase.heightDp
        )

        assertThat(screenLayoutFor(windowSizeClass)).isEqualTo(windowCase.expectedLayout)
    }
}
