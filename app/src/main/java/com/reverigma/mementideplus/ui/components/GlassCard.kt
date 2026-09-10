package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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

    // ---- 安卓原生：Material 3 表面 ----
    // 底色用 surface（比页面背景亮：浅色 +11.6 / 深色 +7.2），卡片才"浮"得起来。
    // 两个坑都避开了：
    //  1) 不能用 CardDefaults.cardColors() 默认值 —— 会落到 SurfaceVariant，比背景暗一大截；
    //  2) 不能用 Card 的 elevation —— 它会按高度叠一层 surfaceTint(=primary) 色调，
    //     实测把 surface 从 rgb(255,251,240) 拉成 rgb(251,242,230)，白提亮了。
    //     所以这里用 Surface 且 tonalElevation = 0，层次只由阴影承担。
    if (style.isNative) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 2.dp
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
