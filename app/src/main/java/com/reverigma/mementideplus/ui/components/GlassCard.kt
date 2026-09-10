package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.reverigma.mementideplus.ui.theme.LocalUiStyle
import com.reverigma.mementideplus.ui.theme.glassAlpha
import com.reverigma.mementideplus.ui.theme.isNative

/**
 * 通用卡片，两种界面风格共用：
 * - 磨砂玻璃：半透明玻璃底（透出背景）+ 顶部高光 + 柔和阴影，与底栏 JournalDock 同一套玻璃
 * - 安卓原生：Material 3 `Card`（实心表面 + 层级阴影 + M3 形状），无玻璃/高光
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalUiStyle.current

    // ---- 安卓原生：Material 3 Card ----
    // 注意：CardDefaults.cardColors() 的默认底色会落到 SurfaceVariant（比页面背景暗一大截），
    // 导致"卡片多的页面明显比卡片少的页面暗"。这里显式取与背景同调的 surfaceContainerLow，
    // 只靠阴影做层次，各页亮度才一致。
    if (style.isNative) {
        Card(
            modifier = modifier,
            shape = shape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Box { content() }
        }
        return
    }

    // ---- 磨砂玻璃 ----
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surface = MaterialTheme.colorScheme.surface
    val alpha = glassAlpha(style, dark)
    val glass = Brush.verticalGradient(listOf(
        surface.copy(alpha = alpha),
        surface.copy(alpha = alpha * 0.92f)
    ))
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
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(specular)
        )
        content()
    }
}
