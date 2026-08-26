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

/**
 * 玻璃卡片（iOS 液态玻璃 / 磨砂玻璃，按设置切换）：
 * - 半透明玻璃底（透出背景渐变），顶部一道高光（玻璃上沿反光）
 * - 大圆角 + 柔和阴影
 * - iOS：半透稍实（内容通透）；磨砂：更透更"雾"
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
    val base = when (style) {
        GlassStyle.IOS -> if (dark) 0.55f else 0.62f
        GlassStyle.FROSTED -> if (dark) 0.36f else 0.42f
    }
    val glass = Brush.verticalGradient(listOf(
        surface.copy(alpha = base),
        surface.copy(alpha = base * 0.58f)
    ))
    val specular = Brush.verticalGradient(listOf(
        Color.White.copy(alpha = if (dark) 0.14f else 0.45f),
        Color.Transparent
    ))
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
                .height(16.dp)
                .background(specular)
        )
        content()
    }
}
