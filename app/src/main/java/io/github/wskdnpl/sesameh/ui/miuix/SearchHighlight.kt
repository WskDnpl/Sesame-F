package io.github.wskdnpl.sesameh.ui.miuix

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 搜索态返回拦截：系统返回键第一次只收起软键盘（由输入法消费），
 * 第二次到达页面时只收拢搜索并清空内容，不直接退出页面。
 */
@Composable
fun SearchCollapseBackHandler(enabled: Boolean, onCollapse: () -> Unit) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    BackHandler(enabled = enabled) {
        onCollapse()
        focusManager.clearFocus()
        keyboard?.hide()
    }
}

/** 搜索命中片段的统一高亮样式：加粗 + 主题色文字 + 半透明底色。 */
@Composable
fun searchHighlightStyle(): SpanStyle {
    val primary = MiuixTheme.colorScheme.primary
    return SpanStyle(
        color = primary,
        fontWeight = FontWeight.Bold,
        background = primary.copy(alpha = 0.22f)
    )
}

/**
 * 追加文本并把所有忽略大小写的命中片段高亮；用于已有 AnnotatedString 的复合行（如日志时间轴）。
 */
fun AnnotatedString.Builder.appendHighlighted(
    text: String,
    query: String,
    baseStyle: SpanStyle = SpanStyle(),
    highlight: SpanStyle
) {
    val key = query.trim()
    if (key.isEmpty()) {
        withStyle(baseStyle) { append(text) }
        return
    }
    var cursor = 0
    while (cursor < text.length) {
        val idx = text.indexOf(key, startIndex = cursor, ignoreCase = true)
        if (idx < 0) {
            withStyle(baseStyle) { append(text, cursor, text.length) }
            break
        }
        if (idx > cursor) withStyle(baseStyle) { append(text, cursor, idx) }
        withStyle(baseStyle + highlight) { append(text, idx, idx + key.length) }
        cursor = idx + key.length
    }
}

/** 带搜索高亮的单行文本。 */
@Composable
fun HighlightedText(
    text: String,
    query: String,
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.onBackground,
    style: TextStyle = MiuixTheme.textStyles.body2,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val highlight = searchHighlightStyle()
    val annotated = androidx.compose.ui.text.buildAnnotatedString {
        appendHighlighted(text, query, SpanStyle(color = color), highlight)
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow
    )
}

/** 搜索结果用的带右箭头Preference行：标题与摘要均支持命中高亮。 */
@Composable
fun HighlightedArrowRow(
    title: String,
    summary: String? = null,
    query: String = "",
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            HighlightedText(
                text = title,
                query = query,
                style = MiuixTheme.textStyles.body2.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                color = MiuixTheme.colorScheme.onBackground,
                maxLines = 2
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                HighlightedText(
                    text = summary,
                    query = query,
                    style = MiuixTheme.textStyles.body2.copy(fontSize = 12.sp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SearchSelectionIndicator(checked: Boolean, radio: Boolean) {
    val color = if (checked) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary
    if (radio) {
        Box(
            Modifier.size(20.dp).border(2.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Box(Modifier.size(10.dp).background(color, CircleShape))
            }
        }
    } else {
        Box(
            Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)).border(2.dp, color, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/** 搜索态下的勾选项：标题高亮命中片段，整行可点。 */
@Composable
fun HighlightedCheckRow(
    title: String,
    checked: Boolean,
    query: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchSelectionIndicator(checked, radio = false)
        Spacer(Modifier.width(10.dp))
        HighlightedText(
            text = title,
            query = query,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onBackground,
            maxLines = 2
        )
    }
}

/** 搜索态下的单选选项：标题高亮命中片段，整行可点。 */
@Composable
fun HighlightedRadioRow(
    title: String,
    selected: Boolean,
    query: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchSelectionIndicator(selected, radio = true)
        Spacer(Modifier.width(10.dp))
        HighlightedText(
            text = title,
            query = query,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onBackground,
            maxLines = 2
        )
    }
}
