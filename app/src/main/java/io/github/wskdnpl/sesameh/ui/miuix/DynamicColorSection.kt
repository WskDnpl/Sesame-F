package io.github.wskdnpl.sesameh.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import io.github.wskdnpl.sesameh.ui.theme.DynamicAccentPresets
import io.github.wskdnpl.sesameh.ui.theme.DynamicColorPrefs
import io.github.wskdnpl.sesameh.ui.theme.DynamicColorSpecs
import io.github.wskdnpl.sesameh.ui.theme.DynamicPaletteStyles
import io.github.wskdnpl.sesameh.ui.theme.DynamicThemeMode
import io.github.wskdnpl.sesameh.ui.theme.LocalHostThemeStyle
import io.github.wskdnpl.sesameh.ui.theme.ThemeActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 主题设置页顶部的「动态配色」分区：基础配色模式、自定义强调色、色彩风格与色彩标准。
 * 对应 Miuix ThemeController 的 colorSchemeMode / keyColor / paletteStyle / colorSpec，
 * 改动即时写入全局偏好并重建配色，不依赖具体主题包。
 */
@Composable
internal fun DynamicColorSection() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var modeDialog by remember { mutableStateOf(false) }
    var accentDialog by remember { mutableStateOf(false) }
    var styleDialog by remember { mutableStateOf(false) }
    var specDialog by remember { mutableStateOf(false) }

    val mode = DynamicColorPrefs.effectiveMode(context)
    val keyColor = DynamicColorPrefs.keyColor
    val styleLabel = DynamicPaletteStyles.firstOrNull { it.style == DynamicColorPrefs.paletteStyle }?.label
        ?: DynamicColorPrefs.paletteStyle.name
    val specOption = DynamicColorSpecs.firstOrNull { it.spec == DynamicColorPrefs.colorSpec }

    SmallTitle(text = "动态配色")
    CardColumn {
        ArrowPreference(
            title = "主题",
            summary = "选择应用的主题模式与取色方式",
            endActions = { PreferenceEndLabel(mode.label) },
            onClick = { modeDialog = true }
        )
        ArrowPreference(
            title = "强调色",
            summary = "生成动态配色方案的关键颜色",
            endActions = {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(keyColor ?: MiuixTheme.colorScheme.primary)
                        .border(
                            1.dp,
                            MiuixTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                            CircleShape
                        )
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(20.dp)
                )
            },
            onClick = { accentDialog = true }
        )
        ArrowPreference(
            title = "色彩风格",
            summary = "动态取色的调色板风格",
            endActions = { PreferenceEndLabel(styleLabel) },
            onClick = { styleDialog = true }
        )
        ArrowPreference(
            title = "色彩标准",
            summary = "Material 颜色标准版本",
            endActions = { PreferenceEndLabel(specOption?.label ?: "2021") },
            onClick = { specDialog = true }
        )
    }

    if (modeDialog) {
        DialogBox(onDismiss = { modeDialog = false }) {
            Text(
                text = "主题",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MiuixTheme.colorScheme.onBackground
            )
            DynamicThemeMode.entries.forEach { option ->
                RadioButtonPreference(
                    title = option.label,
                    summary = option.summary,
                    selected = mode == option,
                    onClick = {
                        DynamicColorPrefs.setThemeMode(context, option)
                        modeDialog = false
                    }
                )
            }
        }
    }

    if (styleDialog) {
        DialogBox(onDismiss = { styleDialog = false }) {
            Text(
                text = "色彩风格",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MiuixTheme.colorScheme.onBackground
            )
            DynamicPaletteStyles.forEach { option ->
                RadioButtonPreference(
                    title = option.label,
                    summary = option.summary,
                    selected = DynamicColorPrefs.paletteStyle == option.style,
                    onClick = {
                        DynamicColorPrefs.setPaletteStyle(context, option.style)
                        styleDialog = false
                    }
                )
            }
        }
    }

    if (specDialog) {
        DialogBox(onDismiss = { specDialog = false }) {
            Text(
                text = "色彩标准",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MiuixTheme.colorScheme.onBackground
            )
            DynamicColorSpecs.forEach { option ->
                RadioButtonPreference(
                    title = option.label,
                    summary = option.summary,
                    selected = DynamicColorPrefs.colorSpec == option.spec,
                    onClick = {
                        DynamicColorPrefs.setColorSpec(context, option.spec)
                        specDialog = false
                    }
                )
            }
        }
    }

    if (accentDialog) {
        AccentColorDialog(initial = keyColor, onDismiss = { accentDialog = false }) { chosen ->
            DynamicColorPrefs.setKeyColor(context, chosen)
            accentDialog = false
        }
    }
}

@Composable
private fun RowScope.PreferenceEndLabel(label: String) {
    Text(
        text = label,
        fontSize = 14.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        maxLines = 1
    )
    Spacer(Modifier.width(8.dp))
    Icon(
        imageVector = Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.size(20.dp)
    )
}

/** 自定义强调色弹窗：跟随系统 / 预设色板 / 色相-饱和度-明度 / Hex 输入 */
@Composable
private fun AccentColorDialog(
    initial: Color?,
    onDismiss: () -> Unit,
    onConfirm: (Color?) -> Unit
) {
    val hsv = remember(initial) { initial?.let { colorToHsv(it) } ?: floatArrayOf(125f, 0.55f, 0.50f) }
    var hue by remember(initial) { mutableFloatStateOf(hsv[0]) }
    var saturation by remember(initial) { mutableFloatStateOf(hsv[1]) }
    var brightness by remember(initial) { mutableFloatStateOf(hsv[2]) }
    var hexText by remember(initial) {
        mutableStateOf(initial?.let { DynamicColorPrefs.toHexColor(it) } ?: "")
    }
    val draft = hsvToColor(floatArrayOf(hue, saturation, brightness))
    val hexError = hexText.isNotBlank() && DynamicColorPrefs.parseHexColor(hexText) == null

    fun syncFromSliders() {
        hexText = DynamicColorPrefs.toHexColor(hsvToColor(floatArrayOf(hue, saturation, brightness)))
    }

    DialogBox(onDismiss = onDismiss) {
        Text(
            text = "强调色",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = MiuixTheme.colorScheme.onBackground
        )
        RadioButtonPreference(
            title = "跟随系统（壁纸取色）",
            summary = "不指定强调色，由系统壁纸生成配色",
            selected = initial == null,
            onClick = { onConfirm(null) }
        )
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                text = "预设颜色",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DynamicAccentPresets.take(5).forEach { preset ->
                    AccentSwatch(preset, selected = initial == preset) {
                        val h = colorToHsv(preset)
                        hue = h[0]; saturation = h[1]; brightness = h[2]
                        hexText = DynamicColorPrefs.toHexColor(preset)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DynamicAccentPresets.drop(5).forEach { preset ->
                    AccentSwatch(preset, selected = initial == preset) {
                        val h = colorToHsv(preset)
                        hue = h[0]; saturation = h[1]; brightness = h[2]
                        hexText = DynamicColorPrefs.toHexColor(preset)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(draft)
                        .border(1.dp, MiuixTheme.colorScheme.onSurface.copy(alpha = 0.22f), CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = DynamicColorPrefs.toHexColor(draft),
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onBackground
                )
            }
            Spacer(Modifier.height(6.dp))
            SliderPreference(
                title = "色相",
                value = hue,
                valueRange = 0f..360f,
                valueText = "${hue.roundInt()}°",
                onClick = {},
                onValueChange = { hue = it; syncFromSliders() },
                onValueChangeFinished = {}
            )
            SliderPreference(
                title = "饱和度",
                value = saturation,
                valueRange = 0f..1f,
                valueText = "${(saturation * 100).roundInt()}%",
                onClick = {},
                onValueChange = { saturation = it; syncFromSliders() },
                onValueChangeFinished = {}
            )
            SliderPreference(
                title = "明度",
                value = brightness,
                valueRange = 0f..1f,
                valueText = "${(brightness * 100).roundInt()}%",
                onClick = {},
                onValueChange = { brightness = it; syncFromSliders() },
                onValueChangeFinished = {}
            )
            Spacer(Modifier.height(8.dp))
            TextField(
                value = hexText,
                onValueChange = { input ->
                    hexText = input
                    DynamicColorPrefs.parseHexColor(input)?.let { parsed ->
                        val h = colorToHsv(parsed)
                        hue = h[0]; saturation = h[1]; brightness = h[2]
                    }
                },
                label = "十六进制颜色，如 #2E7D32",
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (hexError) {
                Text(
                    text = "请输入 6 位或 8 位十六进制颜色值",
                    fontSize = 12.sp,
                    color = Color(0xFFD32F2F),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                ThemeActionButton(text = "取消", onClick = onDismiss)
                Spacer(Modifier.width(8.dp))
                ThemeActionButton(
                    text = "确定",
                    primary = true,
                    onClick = {
                        val parsed = if (hexText.isNotBlank()) DynamicColorPrefs.parseHexColor(hexText) else draft
                        if (parsed != null) onConfirm(parsed)
                    }
                )
            }
        }
    }
}

@Composable
private fun AccentSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    val outline = if (selected) MiuixTheme.colorScheme.primary
    else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.18f)
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(if (selected) 2.5.dp else 1.dp, outline, CircleShape)
            .clickable(onClick = onClick)
    )
}

private fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv
}

private fun hsvToColor(hsv: FloatArray): Color = Color(android.graphics.Color.HSVToColor(hsv))

private fun Float.roundInt(): Int = java.lang.Math.round(this)
