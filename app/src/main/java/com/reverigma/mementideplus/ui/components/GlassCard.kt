package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.theme.GlassStyle
import com.reverigma.mementideplus.ui.theme.LocalGlassStyle
import com.reverigma.mementideplus.ui.theme.glassAlpha

/**
 * 玻璃卡片——**与底栏 JournalDock 同一套玻璃设计**：
 * - 半透明竖直渐变玻璃底（透出背景），顶部一道高光（玻璃上沿反光）
 * - 大圆角 + 柔和阴影
 * - iOS / 磨砂按设置切换（透明度、高光强度与 Dock 一致）
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surface = MaterialTheme.colorScheme.surface
    val style = LocalGlassStyle.current
    // 与 JournalDock 完全一致的玻璃渐变（iOS/磨砂 × 浅/深）
    val alpha = glassAlpha(style, dark)
    val glass = Brush.verticalGradient(listOf(
        surface.copy(alpha = alpha),
        surface.copy(alpha = alpha * 0.92f)
    ))
    // 顶部玻璃高光（与 Dock 相同）
    val specular = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = if (dark) 0.20f else 0.60f), Color.Transparent)
    )
    val shadowColor = if (dark) Color(0x66000000) else Color(0x3A3C3127)

    Box(
        modifier = modifier
            .shadow(8.dp, shape, spotColor = shadowColor, ambientColor = shadowColor)
            .clip(shape)
            .background(glass)
    ) {
        // 顶部玻璃高光（玻璃上沿反光），在内容之下
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(specular)
        )
        content()
    }
}
