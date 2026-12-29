package blbl.cat3399.core.ui

import android.content.Context
import android.content.res.Configuration
import android.util.DisplayMetrics
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Force UI density to be based on the chosen baseline, so that the visual size is stable across:
 * - different resolutions (e.g. 720p / 1080p / 1440p / 4K)
 * - different "screen scale" / density settings (e.g. 1.5x / 3x)
 *
 * Adaptive rule (aligned with newBV-Bangumi): use the **long side** of the screen and keep the
 * logical width constant at about 1280dp, with 720p = 1.0x as the baseline:
 * - 720p (1280x720) -> density 1.0
 * - 1080p (1920x1080) -> density 1.5
 * - 1440p (2560x1440) -> density 2.0
 * - 4K (3840x2160) -> density 3.0
 *
 * Using the long side (instead of the short side) keeps the same logical width on tablets,
 * foldables and phones whose aspect ratio is not 16:9; orientation changes keep the same scale.
 * This is applied automatically on every Activity creation (including first launch), so no
 * first-run picker is needed. The manual [UiScale.factor] preference is layered on top by
 * call sites and is never overwritten here.
 *
 * Implementation: override [Configuration.densityDpi] for the Activity context.
 * This makes XML dp/sp resources and runtime dp/sp conversions behave consistently without
 * requiring every screen to manually multiply by a scale factor.
 */
object UiDensity {
    fun wrap(base: Context): Context {
        val res = base.resources
        val dm = res.displayMetrics

        val longSidePx =
            max(dm.widthPixels, dm.heightPixels)
                .toFloat()
                .takeIf { it.isFinite() && it > 0f }
                ?: UiScale.BASELINE_LONG_SIDE_PX

        val targetDensity = computeTargetDensity(longSidePx) ?: dm.density

        val targetDensityDpi =
            (targetDensity * DisplayMetrics.DENSITY_DEFAULT)
                .roundToInt()
                .coerceAtLeast(1)

        val currentDensityDpi = res.configuration.densityDpi
        if (currentDensityDpi == targetDensityDpi) return base

        val config = Configuration(res.configuration)
        config.densityDpi = targetDensityDpi
        return base.createConfigurationContext(config)
    }

    /**
     * 长边像素 → 目标 density(720p=1.0 基准,1080p=1.5、1440p=2.0、4K=3.0)。
     * 非法输入返回 null,由调用方回退到系统 density。纯函数,便于单测。
     */
    fun computeTargetDensity(longSidePx: Float): Float? =
        (UiScale.BASELINE_DENSITY * (longSidePx / UiScale.BASELINE_LONG_SIDE_PX))
            .takeIf { it.isFinite() && it > 0f }

    /** 长边像素 + density → 目标 densityDpi(四舍五入,至少为 1)。纯函数,便于单测。 */
    fun targetDensityDpiForLongSidePx(longSidePx: Float): Int? =
        computeTargetDensity(longSidePx)?.let { (it * DisplayMetrics.DENSITY_DEFAULT).roundToInt().coerceAtLeast(1) }
}
