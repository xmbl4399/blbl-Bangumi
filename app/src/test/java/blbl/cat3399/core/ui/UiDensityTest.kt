package blbl.cat3399.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UiDensityTest {
    @Test
    fun targetDensityFollowsLongSideWith720pAsBaseline() {
        assertEquals(1.0f, UiDensity.computeTargetDensity(1280f)!!, 0.0001f)
        assertEquals(1.5f, UiDensity.computeTargetDensity(1920f)!!, 0.0001f)
        assertEquals(2.0f, UiDensity.computeTargetDensity(2560f)!!, 0.0001f)
        assertEquals(3.0f, UiDensity.computeTargetDensity(3840f)!!, 0.0001f)
    }

    @Test
    fun targetDensityDpiMatchesBaselineResolutionTable() {
        assertEquals(160, UiDensity.targetDensityDpiForLongSidePx(1280f))
        assertEquals(240, UiDensity.targetDensityDpiForLongSidePx(1920f))
        assertEquals(320, UiDensity.targetDensityDpiForLongSidePx(2560f))
        assertEquals(480, UiDensity.targetDensityDpiForLongSidePx(3840f))
    }

    @Test
    fun non16by9ScreensKeepSameLogicalWidth() {
        // 折叠屏/平板/手机：逻辑宽度 = longSide / density = longSide / (1.5 * longSide / 1920) = 1280dp 恒定
        listOf(1600f, 2048f, 2560f, 2712f, 3840f).forEach { longSide ->
            val density = UiDensity.computeTargetDensity(longSide)!!
            assertEquals(1280f, longSide / density, 0.01f)
        }
    }

    @Test
    fun invalidLongSideFallsBackToNull() {
        assertNull(UiDensity.computeTargetDensity(0f))
        assertNull(UiDensity.computeTargetDensity(-1f))
        assertNull(UiDensity.computeTargetDensity(Float.NaN))
    }
}
