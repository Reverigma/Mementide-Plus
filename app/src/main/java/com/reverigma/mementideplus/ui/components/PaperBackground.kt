package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.reverigma.mementideplus.ui.theme.LocalUiStyle
import com.reverigma.mementideplus.ui.theme.isNative
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * 复古纸感背景（全 App 统一，**由主题驱动**）：
 * - 底色直接用主题的 background（浅=米纸，深=中性炭黑），不再硬编码旧深棕
 * - 柔光用主题 primary/secondary 低透明度光斑，随深浅色自动变化
 */
@Composable
fun paperBackgroundBrush(): Brush {
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.5f
    // 顶部略微提亮/变浅，营造纸张质感；都用主题色的派生，避免与主题脱节
    val top = if (isDark) blend(bg, Color.White, 0.05f) else blend(bg, Color.White, 0.30f)
    return Brush.verticalGradient(listOf(top, bg))
}

@Composable
private fun blend(c: Color, target: Color, t: Float): Color =
    Color(
        red = c.red + (target.red - c.red) * t,
        green = c.green + (target.green - c.green) * t,
        blue = c.blue + (target.blue - c.blue) * t,
        alpha = c.alpha
    )

/** 统一的页面背景修饰符：纸渐变 + 主题色柔光斑 */
@Composable
fun paperBackgroundModifier(): Modifier {
    val bg = MaterialTheme.colorScheme.background
    // ---- 安卓原生：纯 Material 3 背景色（无纸渐变、无柔光斑） ----
    if (LocalUiStyle.current.isNative) return Modifier.background(bg)
    val isDark = bg.luminance() < 0.5f
    val glowA = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.10f else 0.12f)
    val glowB = MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.08f else 0.10f)
    return Modifier
        .background(paperBackgroundBrush())
        .drawBehind {
            val w = size.width
            val h = size.height
            listOf(
                Offset(w * 0.12f, h * 0.06f) to w * 0.9f to glowA,
                Offset(w * 0.9f, h * 0.92f) to w * 0.8f to glowB
            ).forEach { (pair, color) ->
                val (center, radius) = pair
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color, Color.Transparent),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }
}

@Composable
fun PaperBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize().then(paperBackgroundModifier())) {
        content()
    }
}
