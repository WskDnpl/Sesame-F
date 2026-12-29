package io.github.wskdnpl.sesameh.ui.theme.layouts

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

/** 底部导航切换时页面横移的位移比例（相对页面宽度），留出部分位移并配合淡入淡出，减轻重页面切换负担 */
internal const val TAB_SLIDE_FRACTION = 0.32f

/**
 * 底部导航切换的横向滑动过渡：向右切页时新页从右侧滑入、旧页向左滑出；向左切页方向相反。
 * 统一供内置页、原生主题页与声明式主题页使用，保证三种界面切换手感一致。
 */
internal fun tabSlideTransition(initialTab: Int, targetTab: Int): ContentTransform {
    val dir = if (targetTab >= initialTab) 1 else -1
    val enter = slideInHorizontally(
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        initialOffsetX = { fullWidth -> (dir * fullWidth * TAB_SLIDE_FRACTION).toInt() }
    ) + fadeIn(tween(durationMillis = 220, easing = FastOutSlowInEasing))
    val exit = slideOutHorizontally(
        animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing),
        targetOffsetX = { fullWidth -> (-dir * fullWidth * TAB_SLIDE_FRACTION).toInt() }
    ) + fadeOut(tween(durationMillis = 180, easing = FastOutLinearInEasing))
    return enter togetherWith exit
}
