package com.reverigma.mementideplus.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 玻璃风格：两种可切换、**且各自有明确差异**的玻璃质感。
 * - IOS：iOS 液态玻璃——通透（内容/背景清晰透出）
 * - FROSTED：磨砂玻璃——更实、内容被"磨"成色块、看不清细节
 */
enum class GlassStyle { IOS, FROSTED }

/** 当前玻璃风格，由 MainActivity 依据设置注入；组件据此选玻璃透明度/处理 */
val LocalGlassStyle = staticCompositionLocalOf { GlassStyle.IOS }

/**
 * 玻璃表面透明度（各组件的**统一来源**，保证卡/底栏/按钮/FAB 观感一致）：
 * - IOS：通透玻璃（低 alpha，背景/内容清晰透出）
 * - FROSTED：磨砂玻璃（高 alpha，内容被"磨"成色块、看不清细节）
 */
fun glassAlpha(style: GlassStyle, dark: Boolean): Float = when (style) {
    GlassStyle.IOS -> if (dark) 0.40f else 0.46f
    GlassStyle.FROSTED -> if (dark) 0.64f else 0.72f
}
