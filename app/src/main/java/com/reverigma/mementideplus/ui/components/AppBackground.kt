package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import com.reverigma.mementideplus.util.ImageStore

/**
 * 应用背景层：
 * - 若设置了自定义背景图：全屏铺满（Crop）+ 一层轻微遮罩（保证玻璃卡片/文字可读）
 * - 否则：用默认的纸感渐变背景
 */
@Composable
fun AppBackground(
    imagePath: String?,
    content: @Composable BoxScope.() -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        if (imagePath.isNullOrBlank()) {
            Box(Modifier.fillMaxSize().then(paperBackgroundModifier()))
        } else {
            val bmp = remember(imagePath) { ImageStore.decodeScaled(imagePath) }?.asImageBitmap()
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // 轻遮罩：让浮在上面的玻璃内容可读，深浅色分别用暗/亮遮罩
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(if (isDark) Color.Black.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.16f))
                )
            } else {
                Box(Modifier.fillMaxSize().then(paperBackgroundModifier()))
            }
        }
        content()
    }
}
