package blbl.cat3399.core.ui

import android.content.Context
import blbl.cat3399.core.net.BiliClient
import blbl.cat3399.core.prefs.AppPrefs

object UiScale {
    // Baseline chosen from a known-good TV layout:
    // 1920x1080 with screen scale shown as 1.5x in "设备信息 -> 屏幕" (long side 1920px).
    const val BASELINE_DENSITY = 1.5f
    const val BASELINE_LONG_SIDE_PX = 1920f

    /**
     * User-adjustable UI scale factor (manual preference, 0.70x~1.40x, default 1.0x).
     *
     * Device/resolution/system-scale normalization is handled automatically by [UiDensity]
     * (long side based, baseline = 720p@1.0 / 1080p@1.5, logical width ~1280dp).
     * This factor is purely user preference and is layered on top by call sites; it is never
     * overwritten by the automatic resolution adaptation.
     */
    fun factor(context: Context): Float {
        val prefs =
            try {
                BiliClient.prefs
            } catch (_: UninitializedPropertyAccessException) {
                AppPrefs(context.applicationContext)
            }
        val raw = prefs.uiScaleFactor
        return raw.coerceIn(AppPrefs.UI_SCALE_FACTOR_MIN, AppPrefs.UI_SCALE_FACTOR_MAX)
    }
}
