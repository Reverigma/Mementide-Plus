package com.reverigma.mementideplus.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 界面风格（设置页可切换）：
 * - FROSTED：磨砂玻璃——半透明玻璃质感（卡片/底栏/按钮如玻璃浮于背景之上，内容被"磨"成色块）
 * - NATIVE：安卓原生——Kotlin + Jetpack Compose **Material 3 原生外观**
 *           （实心表面 + M3 组件与层级阴影 + M3 形状/配色，无玻璃、无纸感）
 */
enum class UiStyle { FROSTED, NATIVE }

/** 当前界面风格，由 MainActivity 依据设置注入；组件据此选择"玻璃分支"或"Material 3 原生分支" */
val LocalUiStyle = staticCompositionLocalOf { UiStyle.FROSTED }

/** 是否 Material 3 原生风格 */
val UiStyle.isNative: Boolean get() = this == UiStyle.NATIVE

/**
 * 玻璃表面透明度（**仅磨砂玻璃使用**；原生风格为不透明实心表面，恒为 1）。
 * 各组件统一取此值，保证同档下卡片/底栏/按钮/FAB 观感一致。
 */
fun glassAlpha(style: UiStyle, dark: Boolean): Float = when (style) {
    UiStyle.FROSTED -> if (dark) 0.64f else 0.72f
    UiStyle.NATIVE -> 1f
}
