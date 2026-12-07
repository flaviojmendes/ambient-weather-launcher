package com.ambient.weatherlauncher.ui.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.SparseIntArray
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.WidgetContentTint
import com.ambient.weatherlauncher.ui.theme.EcosystemThemeVisualSpec
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap

/**
 * Builds Android 12+ (API 31+) Material You dynamic color resource overrides from the active
 * [EcosystemThemeVisualSpec] so third-party AppWidgets natively repaint their surfaces, pills,
 * buttons, and text in the launcher's chosen theme.
 */
internal fun buildThemeWidgetColorResources(
    spec: EcosystemThemeVisualSpec,
    tint: WidgetContentTint = WidgetContentTint.ORIGINAL
): SparseIntArray {
    val map = SparseIntArray()
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return map

    val accentBase = when (tint) {
        WidgetContentTint.WARM_AMBER -> 0xFFFFB74D.toInt()
        WidgetContentTint.CYAN_HUD -> 0xFF38BDF8.toInt()
        WidgetContentTint.MONOCHROME -> 0xFFE4E4E7.toInt()
        WidgetContentTint.AMBIENT_WHITE -> 0xFFF8FAFC.toInt()
        WidgetContentTint.ORIGINAL -> spec.accentPrimary.toArgb()
    }
    val secondaryAccent = when (tint) {
        WidgetContentTint.WARM_AMBER -> 0xFFFFD88E.toInt()
        WidgetContentTint.CYAN_HUD -> 0xFF22D3EE.toInt()
        WidgetContentTint.MONOCHROME -> 0xFFA1A1AA.toInt()
        WidgetContentTint.AMBIENT_WHITE -> 0xFFE2E8F0.toInt()
        WidgetContentTint.ORIGINAL -> spec.accentSecondary.toArgb()
    }
    val deepBg = blendArgbOpaque(spec.deepBackdrop.toArgb(), spec.frameBottomColor.toArgb(), 0.45f)
    val cardBg = blendArgbOpaque(spec.frameTopColor.toArgb(), spec.frameBottomColor.toArgb(), 0.55f)
    val elevatedBg = blendArgbOpaque(cardBg, accentBase, 0.14f)
    val softSurface = blendArgbOpaque(cardBg, 0xFFFFFFFF.toInt(), 0.10f)
    val textPrimary = spec.textPrimary.toArgb() or 0xFF000000.toInt()
    val textSecondary = spec.textSecondary.toArgb() or 0xFF000000.toInt()

    // Accent 1 ramp (primary highlights, FABs, selected chips)
    map.put(android.R.color.system_accent1_50, blendArgbOpaque(accentBase, 0xFFFFFFFF.toInt(), 0.72f))
    map.put(android.R.color.system_accent1_100, blendArgbOpaque(accentBase, 0xFFFFFFFF.toInt(), 0.48f))
    map.put(android.R.color.system_accent1_200, blendArgbOpaque(accentBase, 0xFFFFFFFF.toInt(), 0.24f))
    map.put(android.R.color.system_accent1_300, accentBase)
    map.put(android.R.color.system_accent1_400, blendArgbOpaque(accentBase, deepBg, 0.16f))
    map.put(android.R.color.system_accent1_500, blendArgbOpaque(accentBase, deepBg, 0.30f))
    map.put(android.R.color.system_accent1_600, blendArgbOpaque(accentBase, deepBg, 0.45f))
    map.put(android.R.color.system_accent1_700, blendArgbOpaque(accentBase, deepBg, 0.62f))
    map.put(android.R.color.system_accent1_800, blendArgbOpaque(accentBase, deepBg, 0.76f))
    map.put(android.R.color.system_accent1_900, blendArgbOpaque(accentBase, deepBg, 0.86f))

    // Accent 2 ramp (secondary chips, tonal containers)
    map.put(android.R.color.system_accent2_100, blendArgbOpaque(secondaryAccent, 0xFFFFFFFF.toInt(), 0.40f))
    map.put(android.R.color.system_accent2_200, secondaryAccent)
    map.put(android.R.color.system_accent2_600, blendArgbOpaque(secondaryAccent, deepBg, 0.52f))
    map.put(android.R.color.system_accent2_700, blendArgbOpaque(secondaryAccent, deepBg, 0.68f))
    map.put(android.R.color.system_accent2_800, elevatedBg)
    map.put(android.R.color.system_accent2_900, cardBg)

    // Accent 3 ramp (tertiary badges)
    map.put(android.R.color.system_accent3_100, blendArgbOpaque(secondaryAccent, 0xFFFFFFFF.toInt(), 0.52f))
    map.put(android.R.color.system_accent3_200, blendArgbOpaque(secondaryAccent, accentBase, 0.35f))
    map.put(android.R.color.system_accent3_700, blendArgbOpaque(secondaryAccent, deepBg, 0.60f))
    map.put(android.R.color.system_accent3_800, elevatedBg)

    // Neutral 1 & 2 ramps (widget card surfaces & typography)
    map.put(android.R.color.system_neutral1_10, textPrimary)
    map.put(android.R.color.system_neutral1_50, textPrimary)
    map.put(android.R.color.system_neutral1_100, textPrimary)
    map.put(android.R.color.system_neutral1_200, textSecondary)
    map.put(android.R.color.system_neutral1_300, blendArgbOpaque(textSecondary, cardBg, 0.28f))
    map.put(android.R.color.system_neutral1_700, softSurface)
    map.put(android.R.color.system_neutral1_800, elevatedBg)
    map.put(android.R.color.system_neutral1_900, cardBg)
    map.put(android.R.color.system_neutral1_1000, deepBg)

    map.put(android.R.color.system_neutral2_50, textPrimary)
    map.put(android.R.color.system_neutral2_100, textPrimary)
    map.put(android.R.color.system_neutral2_200, textSecondary)
    map.put(android.R.color.system_neutral2_700, softSurface)
    map.put(android.R.color.system_neutral2_800, elevatedBg)
    map.put(android.R.color.system_neutral2_900, cardBg)

    return map
}

private fun blendArgbOpaque(from: Int, to: Int, ratio: Float): Int {
    val t = ratio.coerceIn(0f, 1f)
    val inv = 1f - t
    val r = (AndroidColor.red(from) * inv + AndroidColor.red(to) * t).toInt().coerceIn(0, 255)
    val g = (AndroidColor.green(from) * inv + AndroidColor.green(to) * t).toInt().coerceIn(0, 255)
    val b = (AndroidColor.blue(from) * inv + AndroidColor.blue(to) * t).toInt().coerceIn(0, 255)
    return AndroidColor.rgb(r, g, b)
}

class StyledAppWidgetHostView(context: Context) : AppWidgetHostView(context) {

    private var styleConfig: BoundWidgetConfig? = null
    private var themeSpec: EcosystemThemeVisualSpec? = null
    private var lastAppliedColorSignature: Int = 0
    private val originalTextColors = WeakHashMap<TextView, ColorStateList>()
    private val originalBackgrounds = WeakHashMap<View, Drawable?>()

    override fun updateAppWidget(remoteViews: RemoteViews?) {
        originalTextColors.clear()
        originalBackgrounds.clear()
        super.updateAppWidget(remoteViews)
        applyStyleToViewHierarchy()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        applyStyleToViewHierarchy()
    }

    fun applyStyleConfig(
        config: BoundWidgetConfig,
        activeThemeSpec: EcosystemThemeVisualSpec? = null
    ) {
        val themeChanged = themeSpec != activeThemeSpec
        val configChanged = styleConfig != config
        styleConfig = config
        if (activeThemeSpec != null) {
            themeSpec = activeThemeSpec
        }

        // Android 12+ native dynamic widget theming: re-colors Material You AppWidgets to match EcosystemTheme
        val spec = themeSpec
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && spec != null) {
            val sig = (spec.hashCode() * 31) + config.contentTint.ordinal
            if (sig != lastAppliedColorSignature) {
                lastAppliedColorSignature = sig
                runCatching {
                    setColorResources(buildThemeWidgetColorResources(spec, config.contentTint))
                }
            }
        }

        if (configChanged || themeChanged || childCount > 0) {
            applyStyleToViewHierarchy()
        }
    }

    private fun applyStyleToViewHierarchy() {
        val cfg = styleConfig ?: return
        val rootChild = getChildAt(0) ?: return

        rootChild.scaleX = cfg.contentScale
        rootChild.scaleY = cfg.contentScale

        // Strip or restore opaque backgrounds on the widget root and top-level card wrappers (depth <= 3)
        val backgroundTarget = findViewById<View>(android.R.id.background)
        val candidateBackgroundViews = LinkedHashSet<View>()
        candidateBackgroundViews.add(rootChild)
        if (backgroundTarget != null) {
            candidateBackgroundViews.add(backgroundTarget)
        }
        collectContainerBackgroundViews(rootChild, depth = 0, maxDepth = 2, out = candidateBackgroundViews)

        for (bgView in candidateBackgroundViews) {
            if (!originalBackgrounds.containsKey(bgView)) {
                originalBackgrounds[bgView] = bgView.background
            }
            if (cfg.stripInternalBackground) {
                bgView.background = null
            } else {
                val saved = originalBackgrounds[bgView]
                if (bgView.background == null && saved != null) {
                    bgView.background = saved
                }
            }
        }

        traverseAndStyle(rootChild, cfg, themeSpec)
    }

    private fun collectContainerBackgroundViews(
        view: View,
        depth: Int,
        maxDepth: Int,
        out: MutableSet<View>
    ) {
        if (depth >= maxDepth || view !is ViewGroup) return
        val rootW = width.coerceAtLeast(1)
        val rootH = height.coerceAtLeast(1)
        for (i in 0 until view.childCount) {
            val child = view.getChildAt(i)
            if (child is ViewGroup) {
                // Only strip backgrounds on containers that behave like full/major card shells,
                // preserving small chips, buttons, and indicator pills.
                val isLargeContainer = (child.width == 0 && child.height == 0) ||
                    (child.width >= rootW * 0.55f && child.height >= rootH * 0.45f)
                if (isLargeContainer) {
                    out.add(child)
                }
                collectContainerBackgroundViews(child, depth + 1, maxDepth, out)
            }
        }
    }

    private fun traverseAndStyle(
        view: View,
        cfg: BoundWidgetConfig,
        spec: EcosystemThemeVisualSpec?
    ) {
        when (view) {
            is TextView -> {
                if (!originalTextColors.containsKey(view)) {
                    originalTextColors[view] = view.textColors
                }
                when (cfg.contentTint) {
                    WidgetContentTint.ORIGINAL -> {
                        if (cfg.stripInternalBackground && spec != null) {
                            // Ensure crisp theme-matched legibility when stock widget background is stripped
                            val currentLuminance = relativeLuminance(view.currentTextColor)
                            if (currentLuminance < 0.42f) {
                                view.setTextColor(spec.textPrimary.toArgb())
                                view.setShadowLayer(4f, 0f, 1.5f, 0x66000000)
                            } else {
                                originalTextColors[view]?.let { view.setTextColor(it) }
                                view.setShadowLayer(3f, 0f, 1f, 0x44000000)
                            }
                        } else {
                            originalTextColors[view]?.let { view.setTextColor(it) }
                            view.setShadowLayer(0f, 0f, 0f, 0)
                        }
                    }
                    WidgetContentTint.AMBIENT_WHITE -> {
                        val target = spec?.textPrimary?.toArgb() ?: 0xFFF7FAFF.toInt()
                        view.setTextColor(target)
                        view.setShadowLayer(5f, 0f, 1.5f, 0x77000000)
                    }
                    WidgetContentTint.WARM_AMBER -> {
                        view.setTextColor(0xFFFFE1A6.toInt())
                        view.setShadowLayer(5f, 0f, 1.5f, 0x77000000)
                    }
                    WidgetContentTint.CYAN_HUD -> {
                        val target = spec?.accentPrimary?.toArgb() ?: 0xFF8ED4FF.toInt()
                        view.setTextColor(blendArgbOpaque(target, 0xFFFFFFFF.toInt(), 0.35f))
                        view.setShadowLayer(5f, 0f, 1.5f, 0x77000000)
                    }
                    WidgetContentTint.MONOCHROME -> {
                        view.setTextColor(0xFFEAEFF7.toInt())
                        view.setShadowLayer(4f, 0f, 1f, 0x66000000)
                    }
                }
            }

            is ImageView -> {
                when (cfg.contentTint) {
                    WidgetContentTint.MONOCHROME -> {
                        view.colorFilter = MONOCHROME_COLOR_FILTER
                    }
                    else -> {
                        if (view.colorFilter === MONOCHROME_COLOR_FILTER) {
                            view.clearColorFilter()
                        }
                    }
                }
            }
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                traverseAndStyle(view.getChildAt(i), cfg, spec)
            }
        }
    }

    private fun relativeLuminance(argb: Int): Float {
        val r = AndroidColor.red(argb) / 255f
        val g = AndroidColor.green(argb) / 255f
        val b = AndroidColor.blue(argb) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    companion object {
        private val MONOCHROME_COLOR_FILTER = ColorMatrixColorFilter(
            ColorMatrix().apply { setSaturation(0f) }
        )
    }
}

class StyledAppWidgetHost(
    context: Context,
    hostId: Int
) : AppWidgetHost(context, hostId) {

    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?
    ): AppWidgetHostView {
        return StyledAppWidgetHostView(context)
    }
}

class WidgetHostManager(private val context: Context) {

    private val appContext = context.applicationContext
    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    val appWidgetHost: AppWidgetHost = StyledAppWidgetHost(appContext, HOST_ID)

    private val viewCache = ConcurrentHashMap<Int, AppWidgetHostView>()

    fun startListening() {
        runCatching {
            appWidgetHost.startListening()
        }
    }

    fun stopListening() {
        runCatching {
            appWidgetHost.stopListening()
        }
    }

    fun allocateAppWidgetId(): Int {
        return appWidgetHost.allocateAppWidgetId()
    }

    fun deleteAppWidgetId(appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        viewCache.remove(appWidgetId)
        runCatching {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        return runCatching {
            appWidgetManager.getAppWidgetInfo(appWidgetId)
        }.getOrNull()
    }

    fun resolveWidgetLabel(info: AppWidgetProviderInfo): String {
        return runCatching {
            info.loadLabel(appContext.packageManager)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Widget"
    }

    fun launchConfigureActivity(
        activity: Activity,
        appWidgetId: Int,
        requestCode: Int
    ): Boolean {
        return try {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                requestCode,
                null
            )
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun getOrCreateHostView(
        hostContext: Context,
        appWidgetId: Int
    ): AppWidgetHostView? {
        val info = getAppWidgetInfo(appWidgetId) ?: return null
        val cached = viewCache[appWidgetId]
        if (cached != null && cached.appWidgetInfo?.provider == info.provider) {
            return cached
        }
        val created = runCatching {
            appWidgetHost.createView(hostContext, appWidgetId, info)?.apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull() ?: return null

        viewCache[appWidgetId] = created
        return created
    }

    fun applyWidgetStyle(
        hostView: AppWidgetHostView,
        config: BoundWidgetConfig,
        activeThemeSpec: EcosystemThemeVisualSpec? = null
    ) {
        (hostView as? StyledAppWidgetHostView)?.applyStyleConfig(config, activeThemeSpec)
    }

    fun resolveInitialWidgetSizeDp(info: AppWidgetProviderInfo): Pair<Int, Int> {
        val density = appContext.resources.displayMetrics.density.coerceAtLeast(1f)
        val cellW = 76
        val cellH = 74
        val rawW = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
            info.targetCellWidth * cellW
        } else {
            (info.minWidth / density).toInt().coerceAtLeast(cellW)
        }
        val rawH = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
            info.targetCellHeight * cellH
        } else {
            (info.minHeight / density).toInt().coerceAtLeast(cellH)
        }
        return rawW.coerceIn(140, 420) to rawH.coerceIn(84, 340)
    }

    fun updateWidgetSize(
        hostView: AppWidgetHostView,
        widthDp: Int,
        heightDp: Int
    ) {
        val safeW = widthDp.coerceAtLeast(52)
        val safeH = heightDp.coerceAtLeast(52)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                hostView.updateAppWidgetSize(
                    Bundle.EMPTY,
                    listOf(SizeF(safeW.toFloat(), safeH.toFloat()))
                )
            } else {
                @Suppress("DEPRECATION")
                hostView.updateAppWidgetSize(null, safeW, safeH, safeW, safeH)
            }
        }
    }

    companion object {
        const val HOST_ID = 1024
        const val REQUEST_CONFIGURE_WIDGET = 41024
    }
}
