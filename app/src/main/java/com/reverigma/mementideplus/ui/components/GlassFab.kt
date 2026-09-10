package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.theme.LocalUiStyle
import com.reverigma.mementideplus.ui.theme.isNative
import com.reverigma.mementideplus.ui.theme.vividVariant
import com.reverigma.mementideplus.ui.theme.glassAlpha

/**
 * 玻璃悬浮按钮（FAB）——与卡片/底栏/按钮同套玻璃语言：
 * 半透明玻璃底 + 主色图标 + 主色描边，圆角方块保留 FAB 身份。
 */
@Composable
fun GlassFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surface = MaterialTheme.colorScheme.surface
    val style = LocalUiStyle.current
    // ---- 安卓原生：Material 3 FloatingActionButton ----
    if (style.isNative) {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            // 用品牌主色（M3 默认是浅桃色 primaryContainer，在米纸底上发灰、不搭）
            containerColor = MaterialTheme.colorScheme.primary.vividVariant(),
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Filled.Add, "添加")
        }
        return
    }
    val alpha = glassAlpha(style, dark)
    val glass = Brush.verticalGradient(listOf(
        surface.copy(alpha = alpha),
        surface.copy(alpha = alpha * 0.92f)
    ))
    val primary = MaterialTheme.colorScheme.primary
    val shadowColor = if (dark) Color(0x73000000) else Color(0x453C3127)

    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .size(56.dp)
            .shadow(10.dp, shape, spotColor = shadowColor, ambientColor = shadowColor)
            .clip(shape)
            .background(glass)
            .border(1.dp, primary.copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Add, "添加", tint = primary)
    }
}
