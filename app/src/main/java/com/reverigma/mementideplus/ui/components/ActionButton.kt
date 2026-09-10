package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.theme.LocalUiStyle
import com.reverigma.mementideplus.ui.theme.isNative
import com.reverigma.mementideplus.ui.theme.vividVariant
import com.reverigma.mementideplus.ui.theme.glassAlpha

/**
 * 玻璃胶囊按钮——与卡片/底栏同套玻璃语言：
 * 半透明玻璃底 + 主色文字/图标 + 细主色描边，随风格（iOS/磨砂）与明暗走。
 * 用于"新增习惯/新增纪念日/创建/保存"等主操作。
 */
@Composable
fun ActionButton(
    onClick: () -> Unit,
    text: String,
    icon: ImageVector? = Icons.Outlined.Add,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surface = MaterialTheme.colorScheme.surface
    val style = LocalUiStyle.current
    // ---- 安卓原生：Material 3 填充按钮 ----
    if (style.isNative) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            // 底色比 primary 提亮一档，按钮更亮更跳（文字仍用 onPrimary 保证可读）
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary.vividVariant(),
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (icon != null) {
                Icon(icon, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
        return
    }
    val alpha = glassAlpha(style, dark)
    val glass = Brush.verticalGradient(listOf(
        surface.copy(alpha = alpha),
        surface.copy(alpha = alpha * 0.92f)
    ))
    val primary = MaterialTheme.colorScheme.primary
    val contentAlpha = if (enabled) 1f else 0.4f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(glass)
            .border(1.dp, primary.copy(alpha = if (enabled) 0.55f else 0.25f), RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    icon, null,
                    tint = primary.copy(alpha = contentAlpha),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = primary.copy(alpha = contentAlpha)
            )
        }
    }
}
