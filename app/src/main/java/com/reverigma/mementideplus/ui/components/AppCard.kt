package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * 通用卡片（安卓原生 / Material 3）。
 *
 * - 底色用 `surface`：比页面背景明显更亮，卡片才"浮"得起来
 * - **tonalElevation = 0**：M3 的 elevation 会叠一层 `surfaceTint`(=主色) 色调，
 *   实测会把 surface rgb(255,251,240) 压成 rgb(251,242,230)，白提亮；层次改由阴影承担
 * - 不用 `CardDefaults.cardColors()` 默认值：它会落到 SurfaceVariant，比背景暗一大截，
 *   导致"卡片多的页面明显比卡片少的页面暗"
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp
    ) {
        Box { content() }
    }
}
