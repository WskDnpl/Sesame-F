package io.github.wskdnpl.sesameh.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.wskdnpl.sesameh.ui.miuix.LiquidGlass
import io.github.wskdnpl.sesameh.ui.miuix.isAppInDarkMode
import io.github.wskdnpl.sesameh.ui.miuix.readUiDarkMode
import io.github.wskdnpl.sesameh.ui.miuix.readUiFollowSystem
import io.github.wskdnpl.sesameh.ui.miuix.saveUiMode
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

/** 主题设置中的基础配色模式；深浅色偏好与动态取色可自由组合 */
enum class DynamicThemeMode(
    val label: String,
    val summary: String,
    val monet: Boolean,
    val followSystem: Boolean = false,
    val forcedDark: Boolean? = null
) {
    System("跟随系统", "跟随系统深浅色，可用自定义强调色", false, followSystem = true),
    Light("浅色", "固定浅色配色，可用自定义强调色", false, forcedDark = false),
    Dark("深色", "固定深色配色，可用自定义强调色", false, forcedDark = true),
    MonetSystem("Monet(跟随系统)", "跟随系统深浅色与壁纸取色", true, followSystem = true),
    MonetLight("Monet(浅色)", "浅色模式下的壁纸动态取色", true, forcedDark = false),
    MonetDark("Monet(深色)", "深色模式下的壁纸动态取色", true, forcedDark = true);

    fun colorSchemeMode(): ColorSchemeMode = when (this) {
        System -> ColorSchemeMode.System
        Light -> ColorSchemeMode.Light
        Dark -> ColorSchemeMode.Dark
        MonetSystem -> ColorSchemeMode.MonetSystem
        MonetLight -> ColorSchemeMode.MonetLight
        MonetDark -> ColorSchemeMode.MonetDark
    }

    /** 保持同样的深浅色行为，但切换到能让自定义强调色/风格/标准生效的动态调色板模式 */
    fun withDynamicPalette(): DynamicThemeMode = when (this) {
        System, MonetSystem -> MonetSystem
        Light, MonetLight -> MonetLight
        Dark, MonetDark -> MonetDark
    }
}

/** 色彩风格：对应 Miuix/Material 动态调色板生成器 */
data class PaletteStyleOption(val style: ThemePaletteStyle, val label: String, val summary: String)

val DynamicPaletteStyles = listOf(
    PaletteStyleOption(ThemePaletteStyle.TonalSpot, "TonalSpot", "经典平衡，色相与饱和度适中"),
    PaletteStyleOption(ThemePaletteStyle.Neutral, "Neutral", "低饱和中性色，克制耐看"),
    PaletteStyleOption(ThemePaletteStyle.Vibrant, "Vibrant", "高饱和鲜亮配色"),
    PaletteStyleOption(ThemePaletteStyle.Expressive, "Expressive", "大胆撞色，层次鲜明"),
    PaletteStyleOption(ThemePaletteStyle.Rainbow, "Rainbow", "多色相彩虹调色板"),
    PaletteStyleOption(ThemePaletteStyle.FruitSalad, "FruitSalad", "明快果色混搭"),
    PaletteStyleOption(ThemePaletteStyle.Monochrome, "Monochrome", "黑白灰单色风格"),
    PaletteStyleOption(ThemePaletteStyle.Fidelity, "Fidelity", "最大程度保留强调色原色")
)

data class ColorSpecOption(val spec: ThemeColorSpec, val label: String, val summary: String)

val DynamicColorSpecs = listOf(
    ColorSpecOption(ThemeColorSpec.Spec2021, "2021", "Material You 经典色彩标准"),
    ColorSpecOption(ThemeColorSpec.Spec2025, "2025", "Material 2025 新版色彩标准")
)

/** 强调色预设色板（与系统取色无关的常用色） */
val DynamicAccentPresets = listOf(
    Color(0xFF2E7D32), Color(0xFF00897B), Color(0xFF0277BD),
    Color(0xFF3949AB), Color(0xFF6A1B9A), Color(0xFFAD1457),
    Color(0xFFD84315), Color(0xFFF9A825), Color(0xFF607D8B)
)

/**
 * 全局动态配色偏好：主题模式、自定义强调色（keyColor）、色彩风格与色彩标准。
 *
 * <p>与 Miuix ThemeController 的构造参数一一对应；「跟随系统 / 浅色 / 深色」决定深浅偏好，
 * 自定义强调色、色彩风格与色彩标准独立叠加在深浅偏好之上，不会互相覆盖。
 * 设置独立保存，不随单个主题包切换而丢失（主题包仍管理自己的字体/玻璃/悬浮底栏等设置）。
 */
object DynamicColorPrefs {
    private const val TAG = "DynamicColorPrefs"
    private const val PREFS_NAME = "sesame_dynamic_color"
    private const val KEY_MODE = "theme_mode"
    private const val KEY_KEY_COLOR = "key_color"
    private const val KEY_PALETTE = "palette_style"
    private const val KEY_SPEC = "color_spec"
    private const val KEY_DYNAMIC_PALETTE = "dynamic_palette"

    /** null 表示用户尚未在主题设置中显式选择，沿用旧的深浅色 + Monet 开关 */
    var themeMode by mutableStateOf<DynamicThemeMode?>(null)
        private set

    /** null 表示跟随系统壁纸取色 */
    var keyColor by mutableStateOf<Color?>(null)
        private set

    var paletteStyle by mutableStateOf(ThemePaletteStyle.TonalSpot)
        private set

    var colorSpec by mutableStateOf(ThemeColorSpec.Spec2021)
        private set

    /** 是否启用动态调色板：自定义强调色 / 色彩风格 / 色彩标准 / 壁纸取色都需要它 */
    var dynamicPaletteEnabled by mutableStateOf(false)
        private set

    private var loaded = false

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        themeMode = sp.getString(KEY_MODE, null)?.let { name ->
            DynamicThemeMode.entries.firstOrNull { it.name == name }
        }
        keyColor = parseHexColor(sp.getString(KEY_KEY_COLOR, null))
        paletteStyle = sp.getString(KEY_PALETTE, null)?.let { name ->
            ThemePaletteStyle.entries.firstOrNull { it.name == name }
        } ?: ThemePaletteStyle.TonalSpot
        colorSpec = sp.getString(KEY_SPEC, null)?.let { name ->
            ThemeColorSpec.entries.firstOrNull { it.name == name }
        } ?: ThemeColorSpec.Spec2021
        dynamicPaletteEnabled = sp.getBoolean(KEY_DYNAMIC_PALETTE, keyColor != null)
        loaded = true
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun persist(context: Context, block: android.content.SharedPreferences.Editor.() -> Unit) {
        runCatching { prefs(context).edit().apply(block).apply() }
            .onFailure { io.github.wskdnpl.sesameh.util.Log.err(TAG, "保存动态配色失败：${it.message}") }
    }

    /** 用户在主题弹窗中选中的模式：未显式设置时由旧 UI 偏好推导，保持旧配置行为不变 */
    fun selectedMode(context: Context): DynamicThemeMode {
        themeMode?.let { return it }
        val followSystem = readUiFollowSystem(context)
        val dark = readUiDarkMode(context)
        val monet = LiquidGlass.monetEnabled
        return when {
            followSystem -> if (monet) DynamicThemeMode.MonetSystem else DynamicThemeMode.System
            dark -> if (monet) DynamicThemeMode.MonetDark else DynamicThemeMode.Dark
            else -> if (monet) DynamicThemeMode.MonetLight else DynamicThemeMode.Light
        }
    }

    /**
     * 实际生效的模式：保留用户选择的深浅偏好，仅在启用动态调色板时切到同深浅的 Monet 模式，
     * 让 Miuix ThemeController 使用自定义强调色/风格/标准生成配色（或系统壁纸取色）。
     */
    fun effectiveMode(context: Context): DynamicThemeMode {
        val selected = selectedMode(context)
        return if (dynamicPaletteEnabled) selected.withDynamicPalette() else selected
    }

    fun isDark(context: Context): Boolean =
        effectiveMode(context).forcedDark ?: isAppInDarkMode(context)

    fun controller(context: Context): ThemeController = ThemeController(
        colorSchemeMode = effectiveMode(context).colorSchemeMode(),
        keyColor = keyColor,
        colorSpec = colorSpec,
        paletteStyle = paletteStyle
    )

    fun setThemeMode(context: Context, mode: DynamicThemeMode) {
        loaded = true
        themeMode = mode
        persist(context) { putString(KEY_MODE, mode.name) }
        // 与原有深浅色/Monet 开关保持同步，避免其它入口读到旧状态
        saveUiMode(
            context,
            darkMode = mode.forcedDark,
            followSystem = mode.followSystem
        )
        LiquidGlass.setMonetEnabled(context, effectiveMode(context).monet)
    }

    /** 设置自定义强调色；传 null 表示清除自定义色并恢复系统壁纸取色，深浅偏好始终不变 */
    fun setKeyColor(context: Context, color: Color?) {
        loaded = true
        keyColor = color
        dynamicPaletteEnabled = true
        persist(context) {
            putString(KEY_KEY_COLOR, color?.let { toHexColor(it) } ?: "")
            putBoolean(KEY_DYNAMIC_PALETTE, true)
        }
        // 动态调色板需要 Monet 模式，但深浅偏好仍由 themeMode 决定，不覆盖用户选择
        syncLegacyUiState(context)
    }

    fun setPaletteStyle(context: Context, style: ThemePaletteStyle) {
        loaded = true
        paletteStyle = style
        enableDynamicPalette(context)
        persist(context) { putString(KEY_PALETTE, style.name) }
    }

    fun setColorSpec(context: Context, spec: ThemeColorSpec) {
        loaded = true
        colorSpec = spec
        enableDynamicPalette(context)
        persist(context) { putString(KEY_SPEC, spec.name) }
    }

    /** 启用动态调色板；固定配色模式下缺少种子色时补一个默认主色，让风格/标准立即生效 */
    private fun enableDynamicPalette(context: Context) {
        dynamicPaletteEnabled = true
        if (keyColor == null && !selectedMode(context).monet) {
            keyColor = ThemeController().lightColors.primary
            persist(context) { putString(KEY_KEY_COLOR, keyColor?.let { toHexColor(it) } ?: "") }
        }
        syncLegacyUiState(context)
    }

    /** 同步旧 UI 深浅偏好与 Monet 开关；themeMode 保持用户所选，不被动态取色覆盖 */
    private fun syncLegacyUiState(context: Context) {
        val selected = selectedMode(context)
        saveUiMode(
            context,
            darkMode = selected.forcedDark,
            followSystem = selected.followSystem
        )
        LiquidGlass.setMonetEnabled(context, effectiveMode(context).monet)
    }

    fun toHexColor(color: Color): String {
        val argb = color.toArgb()
        val rgb = argb and 0x00FFFFFF
        return "#" + rgb.toString(16).padStart(6, '0').uppercase()
    }

    fun parseHexColor(raw: String?): Color? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().removePrefix("#")
        val hex = if (cleaned.length == 6) "FF$cleaned" else if (cleaned.length == 8) cleaned else return null
        val argb = hex.toLongOrNull(16) ?: return null
        return Color(argb.toInt())
    }
}
