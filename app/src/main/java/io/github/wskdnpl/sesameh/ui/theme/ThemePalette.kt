package io.github.wskdnpl.sesameh.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.clickable
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.glass.glassPanel
import io.github.wskdnpl.sesameh.ui.miuix.liquidGlassStyle
import io.github.wskdnpl.sesameh.ui.miuix.liquidGlassMaterial
import io.github.wskdnpl.sesameh.ui.miuix.LocalLiquidGlassBackdrop
import io.github.wskdnpl.sesameh.ui.miuix.LiquidGlass
import io.github.wskdnpl.sesameh.ui.miuix.GlassLevel
import androidx.compose.ui.graphics.luminance

/**
 * 声明式主题运行时调色板：由主题 tokens + 模式（浅/深）解析而来。
 * 字段语义与插画主题/通用主题组件对应，颜色全部来自主题，不引用 Miuix 配色。
 */
data class ThemePalette(
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorder: Color,
    val innerCard: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val titleOnBackdrop: Color,
    val pillBackground: Color,
    val pillText: Color,
    val green: Color,
    val orange: Color,
    val blue: Color,
    val purple: Color,
    val selectedGreen: Color,
    val chartGrid: Color,
    val chartAxis: Color,
    val dialogLight: Color = Color(0xFFF3FAFF),
    val dialogDark: Color = Color(0xFF123049),
    val background: Color = Color(0xFFEAF6FF),
    val surface: Color = Color(0xFFFFFFFF),
    val onSurface: Color = Color(0xFF1B4B68),
    val onSurfaceMuted: Color = Color(0xFF5E8199),
    val outline: Color = Color(0x331E5A7A),
    val error: Color = Color(0xFFB3261E),
    /** 主题包可选的页面背景渐变 token；缺省时宿主按既有样式回退 */
    val backgroundTop: Color? = null,
    val backgroundBottom: Color? = null
)

val IllustratedLightPalette = ThemePalette(
    cardTop = Color(0xE6FFFFFF),
    cardBottom = Color(0xBFDDF1FF),
    cardBorder = Color(0xE6FFFFFF),
    innerCard = Color(0x80FFFFFF),
    divider = Color(0x331E5A7A),
    textPrimary = Color(0xFF1B4B68),
    textSecondary = Color(0xFF3A6A86),
    textMuted = Color(0xFF5E8199),
    titleOnBackdrop = Color.White,
    pillBackground = Color(0xD9FFFFFF),
    pillText = Color(0xFF1B4B68),
    green = Color(0xFF2F9E5B),
    orange = Color(0xFFED7B3B),
    blue = Color(0xFF2D8FD0),
    purple = Color(0xFF7B61D9),
    selectedGreen = Color(0xFF2EBD80),
    chartGrid = Color(0x33204F6B),
    chartAxis = Color(0x66204F6B),
    dialogLight = Color(0xFFF3FAFF),
    dialogDark = Color(0xFF123049),
    background = Color(0xFFEAF6FF),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B4B68),
    onSurfaceMuted = Color(0xFF5E8199),
    outline = Color(0x331E5A7A)
)

val IllustratedDarkPalette = ThemePalette(
    cardTop = Color(0xD9163853),
    cardBottom = Color(0xC20A2236),
    cardBorder = Color(0x33FFFFFF),
    innerCard = Color(0x1FFFFFFF),
    divider = Color(0x33FFFFFF),
    textPrimary = Color(0xFFF1F8FF),
    textSecondary = Color(0xFFD3E4F2),
    textMuted = Color(0xFFA9C4D8),
    titleOnBackdrop = Color.White,
    pillBackground = Color(0x992E5673),
    pillText = Color(0xFFEAF5FF),
    green = Color(0xFF8CE8B0),
    orange = Color(0xFFFFB38A),
    blue = Color(0xFF8DD0FF),
    purple = Color(0xFFC4B2FF),
    selectedGreen = Color(0xFF2EBD80),
    chartGrid = Color(0x33FFFFFF),
    chartAxis = Color(0x66FFFFFF),
    dialogLight = Color(0xFFF3FAFF),
    dialogDark = Color(0xFF123049),
    background = Color(0xFF0D1B2A),
    surface = Color(0xFF163853),
    onSurface = Color(0xFFF1F8FF),
    onSurfaceMuted = Color(0xFFA9C4D8),
    outline = Color(0x33FFFFFF)
)

fun defaultThemePalette(dark: Boolean): ThemePalette =
    if (dark) IllustratedDarkPalette else IllustratedLightPalette

/**
 * 由当前主题强调色派生的调色板：卡片底色透明，图表/胶囊/图标/数值随强调色变化。
 * 辅色按强调色色相偏移生成，保留渐变层次，避免换强调色时出现固定的绿橙蓝撞色。
 */
fun accentThemePalette(accent: Color, dark: Boolean): ThemePalette {
    val base = defaultThemePalette(dark)
    // 纯 Kotlin RGB→HSV，避免依赖 android.graphics.Color，便于在 JVM 单测中校验
    val r = accent.red
    val g = accent.green
    val b = accent.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val h = when {
        delta <= 0f -> 0f
        max == r -> (60f * ((g - b) / delta) + 360f) % 360f
        max == g -> 60f * ((b - r) / delta) + 120f
        else -> 60f * ((r - g) / delta) + 240f
    }
    val s = if (max <= 0f) 0f else delta / max
    val v = max
    fun shifted(deltaH: Float, satScale: Float = 0.85f, valBoost: Float = 1.1f): Color {
        val hh = ((h + deltaH) % 360f + 360f) % 360f / 60f
        val ss = (s * satScale).coerceIn(0.12f, 1f)
        val vv = (v * valBoost).coerceIn(0.35f, 1f)
        val c = vv * ss
        val x = c * (1f - kotlin.math.abs(hh % 2f - 1f))
        val m = vv - c
        val (r1, g1, b1) = when (hh.toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(r1 + m, g1 + m, b1 + m, accent.alpha)
    }
    // 保留 base 的 cardTop/cardBottom 供组件判断深浅；默认首页卡片走 ThemeCard(glassOutline = true)，不画底色与边框
    return base.copy(
        innerCard = accent.copy(alpha = if (dark) 0.12f else 0.14f),
        // 仅用于弹窗等原有容器；首页卡片已全部取消描边
        cardBorder = if (dark) Color(0x3DFFFFFF) else Color(0x3D1E5A7A),
        textPrimary = if (dark) Color(0xFFF1F8FF) else Color(0xFF122C3D),
        textSecondary = if (dark) Color(0xFFD3E4F2) else Color(0xFF2F5264),
        textMuted = if (dark) Color(0xFFA9C4D8) else Color(0xFF5D7A8A),
        green = accent,
        selectedGreen = accent,
        blue = shifted(22f),
        orange = shifted(-38f, valBoost = 1.15f),
        purple = shifted(58f, satScale = 0.75f),
        chartGrid = if (dark) Color(0x26FFFFFF) else Color(0x261E5A7A),
        chartAxis = if (dark) Color(0x4DFFFFFF) else Color(0x4D1E5A7A)
    )
}

/** 用主题 tokens 的 colors 覆盖默认调色板（未提供的键用默认值） */
fun resolveThemePalette(tokens: ThemeTokens, dark: Boolean): ThemePalette {
    val base = defaultThemePalette(dark)
    val map = tokens.colors(dark)
    if (map.isEmpty()) return base
    fun c(key: String, def: Color): Color = map[key] ?: def
    return ThemePalette(
        cardTop = c("cardTop", base.cardTop),
        cardBottom = c("cardBottom", base.cardBottom),
        cardBorder = c("cardBorder", base.cardBorder),
        innerCard = c("innerCard", base.innerCard),
        divider = c("divider", base.divider),
        textPrimary = c("textPrimary", base.textPrimary),
        textSecondary = c("textSecondary", base.textSecondary),
        textMuted = c("textMuted", base.textMuted),
        titleOnBackdrop = c("titleOnBackdrop", base.titleOnBackdrop),
        pillBackground = c("pillBackground", base.pillBackground),
        pillText = c("pillText", base.pillText),
        green = c("green", base.green),
        orange = c("orange", base.orange),
        blue = c("blue", base.blue),
        purple = c("purple", base.purple),
        selectedGreen = c("selectedGreen", base.selectedGreen),
        chartGrid = c("chartGrid", base.chartGrid),
        chartAxis = c("chartAxis", base.chartAxis),
        dialogLight = c("dialogLight", base.dialogLight),
        dialogDark = c("dialogDark", base.dialogDark),
        background = c("background", base.background),
        surface = c("surface", base.surface),
        onSurface = c("onSurface", base.onSurface),
        onSurfaceMuted = c("onSurfaceMuted", base.onSurfaceMuted),
        outline = c("outline", base.outline),
        error = c("error", base.error),
        backgroundTop = map["backgroundTop"],
        backgroundBottom = map["backgroundBottom"]
    )
}

/** 当前声明式页面的调色板/设计 token（由页面渲染器提供） */
val LocalThemePalette = compositionLocalOf { IllustratedLightPalette }
val LocalThemeTokens = compositionLocalOf { ThemeTokens() }

/** 声明式主题接管经典页面外观时的样式快照（由 MiuixBaseActivity 提供） */
data class HostThemeStyle(
    val palette: ThemePalette,
    val dark: Boolean,
    val tokens: ThemeTokens,
    val backgroundPath: String?
)

val LocalHostThemeStyle = compositionLocalOf<HostThemeStyle?> { null }

/** 主题自己的玻璃卡片容器（纯 Compose 实现，颜色/圆角/阴影全部来自主题 token） */
@Composable
fun ThemeCard(
    modifier: Modifier = Modifier,
    corner: Dp? = null,
    padding: Dp = 14.dp,
    color: Color? = null,
    borderColor: Color? = null,
    radiusOverride: Dp? = null,
    glassOutline: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalThemePalette.current
    if (glassOutline) {
        // 无底色无边框：由外层整体色块承载背景，卡片只保留内边距
        Column(modifier.fillMaxWidth().padding(padding), content = content)
        return
    }
    val tokens = LocalThemeTokens.current
    val radius = radiusOverride ?: corner ?: tokens.cardRadiusDp.dp
    val shape = RoundedCornerShape(radius)
    val level = LiquidGlass.effectiveLevel
    val glassOn = color == null && level != GlassLevel.OFF
    val backdrop = LocalLiquidGlassBackdrop.current
    val dark = palette.background.luminance() < 0.35f
    val glassStyle = remember(dark, LiquidGlass.refraction) { liquidGlassStyle(dark) }
    if (glassOn && backdrop != null && LiquidGlass.realGlassSupported) {
        // 主题自己的「液态玻璃」选项：使用宿主提供的背景采样层绘制真实玻璃卡片
        Box(
            modifier
                .fillMaxWidth()
                .glassPanel(
                    backdrop = requireNotNull(backdrop),
                    shape = GlassShape(cornerRadius = radius),
                    style = glassStyle,
                    material = liquidGlassMaterial(dark),
                    shading = level == GlassLevel.ENHANCED,
                    shadow = GlassShadows.Regular
                )
        ) {
            Column(Modifier.fillMaxWidth().padding(padding), content = content)
        }
        return
    }
    val glassFallback = glassOn
    val bgModifier = when {
        color != null -> Modifier.background(color)
        glassFallback -> Modifier.background(
            Brush.verticalGradient(
                if (dark) listOf(Color(0xE62A2F3A), Color(0xD91B2029))
                else listOf(Color(0xE6F4F8FC), Color(0xCCE6EEF7))
            )
        )
        else -> Modifier.background(Brush.verticalGradient(listOf(palette.cardTop, palette.cardBottom)))
    }
    val border = borderColor ?: if (glassFallback) {
        Color.White.copy(alpha = if (dark) 0.38f else 0.7f)
    } else {
        palette.cardBorder
    }
    Box(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (glassFallback) 14.dp else 8.dp,
                shape = shape,
                clip = false,
                ambientColor = tokens.cardShadow,
                spotColor = tokens.cardShadow
            )
            .clip(shape)
            .then(bgModifier)
            .border(if (glassFallback) 1.2.dp else 1.dp, border, shape)
            .padding(padding)
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

/** 把主题颜色 token 名或 #RRGGBB/#AARRGGBB 解析成颜色；未知 token 返回 fallback */
fun resolveThemeColor(value: String?, palette: ThemePalette, fallback: Color): Color {
    if (value.isNullOrBlank()) return fallback
    if (value.startsWith("#")) {
        return try {
            ThemeParser.parseThemeColor(value, "color")
        } catch (t: Throwable) {
            fallback
        }
    }
    return when (value) {
        "cardTop" -> palette.cardTop
        "cardBottom" -> palette.cardBottom
        "cardBorder" -> palette.cardBorder
        "innerCard" -> palette.innerCard
        "divider" -> palette.divider
        "textPrimary" -> palette.textPrimary
        "textSecondary" -> palette.textSecondary
        "textMuted" -> palette.textMuted
        "titleOnBackdrop" -> palette.titleOnBackdrop
        "pillBackground" -> palette.pillBackground
        "pillText" -> palette.pillText
        "green" -> palette.green
        "orange" -> palette.orange
        "blue" -> palette.blue
        "purple" -> palette.purple
        "selectedGreen" -> palette.selectedGreen
        "chartGrid" -> palette.chartGrid
        "chartAxis" -> palette.chartAxis
        "dialogLight" -> palette.dialogLight
        "dialogDark" -> palette.dialogDark
        "background" -> palette.background
        "surface" -> palette.surface
        "onSurface" -> palette.onSurface
        "onSurfaceMuted" -> palette.onSurfaceMuted
        "outline" -> palette.outline
        "error" -> palette.error
        else -> fallback
    }
}

/** 主题设置/弹窗按钮：声明式主题生效时使用主题自己的按钮颜色与圆角，经典主题回退 Miuix 按钮 */
@Composable
fun ThemeActionButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    enabled: Boolean = true
) {
    val style = LocalHostThemeStyle.current
    if (style == null) {
        top.yukonga.miuix.kmp.basic.TextButton(text = text, onClick = onClick)
        return
    }
    val p = style.palette
    val bg = when {
        !enabled -> p.outline
        primary -> p.selectedGreen
        else -> p.pillBackground
    }
    val fg = when {
        !enabled -> p.textMuted
        primary -> if (style.dark) p.background else Color.White
        else -> p.pillText
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(style.tokens.smallCardRadiusDp.dp))
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = text,
            style = TextStyle(fontSize = 14.sp, color = fg, fontWeight = FontWeight.SemiBold),
            maxLines = 1
        )
    }
}
