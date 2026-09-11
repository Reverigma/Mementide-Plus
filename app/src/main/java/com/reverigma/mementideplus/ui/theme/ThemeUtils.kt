package com.reverigma.mementideplus.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * 提亮一档的颜色，用于**填充按钮 / FAB 的底色**：
 * 让按钮看起来更"跳"、更亮；文字/图标仍用 primary，保证可读性不下降。
 */
fun Color.vividVariant(amount: Float = 0.12f): Color = lerp(this, Color.White, amount)
