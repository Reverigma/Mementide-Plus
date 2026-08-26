package com.reverigma.mementideplus.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 玻璃风格：两种可切换的玻璃质感。
 * - IOS：iOS 液态玻璃——半透清晰（内容通透、高光强），默认
 * - FROSTED：磨砂玻璃——更透但更"雾"，内容在后面变淡/虚化
 */
enum class GlassStyle { IOS, FROSTED }

/** 当前玻璃风格，由 MainActivity 依据设置注入；组件据此选玻璃透明度/处理 */
val LocalGlassStyle = staticCompositionLocalOf { GlassStyle.IOS }
