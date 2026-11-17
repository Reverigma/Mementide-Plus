package com.reverigma.mementideplus.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp

/*
 * 复古纸质/手账风格（Retro Paper / Journal）M3 色板：
 * - 浅色：米色纸底 + 纸白卡片 + 墨褐文字 + 朱砂「印章」主色 + 鼠尾草绿/蜂蜜佐色
 * - 深色：近黑中性灰界面 + 石墨卡片 + 天青强调（Clash Verge 式控制台配色），文字冷白
 * - 打卡像盖邮戳（主色），卡片用描边 + 柔和阴影（纸卡质感），大圆角更圆润
 */

private val Primary = Color(0xFFB5492B)          // 印章朱砂红
private val OnPrimary = Color(0xFFFFF6EC)
private val PrimaryContainer = Color(0xFFF3DCCB)
private val OnPrimaryContainer = Color(0xFF4A3120)

private val Secondary = Color(0xFF7A8B6A)        // 鼠尾草绿
private val OnSecondary = Color(0xFFFFF6EC)
private val SecondaryContainer = Color(0xFFDCE3CD)
private val OnSecondaryContainer = Color(0xFF2E3A26)

private val Tertiary = Color(0xFFBA8A2E)         // 蜂蜜 / 芥末
private val OnTertiary = Color(0xFFFFF6EC)
private val TertiaryContainer = Color(0xFFF1E3C2)
private val OnTertiaryContainer = Color(0xFF44340F)

private val Error = Color(0xFFB3402E)
private val OnError = Color(0xFFFFF6EC)
private val ErrorContainer = Color(0xFFF6DDD3)
private val OnErrorContainer = Color(0xFF6B2718)

// 浅色（米纸）：背景暖米，卡片纸白，文字墨褐
private val Background = Color(0xFFF6EFDF)
private val OnBackground = Color(0xFF433529)
private val Surface = Color(0xFFFFFBF0)
private val OnSurface = Color(0xFF433529)
private val SurfaceVariant = Color(0xFFEDE3D0)
private val OnSurfaceVariant = Color(0xFF6F6250)   // 加深：在卡片上 4.66 / 背景上 5.18（原 3.89 不达标）
private val Outline = Color(0xFF9E866F)            // 加深到 3.01:1（原 1.71，卡片/输入框边界几乎看不见）
private val OutlineVariant = Color(0xFFC7B496)     // 分隔线 1.76（原 1.25）
private val InverseSurface = Color(0xFF3C3127)
private val InverseOnSurface = Color(0xFFF1E7D6)
private val InversePrimary = Color(0xFFE9BE9C)
private val SurfaceTint = Primary

private val SurfaceContainerLowest = Color(0xFFFFFDF6)
private val SurfaceContainerLow = Color(0xFFF9F1E2)
private val SurfaceContainer = Color(0xFFF2E9D6)
private val SurfaceContainerHigh = Color(0xFFECDFC8)
private val SurfaceContainerHighest = Color(0xFFE4D3B8)

// 深色（近黑中性灰 + 天青强调，参考 Clash Verge 的控制台配色）：冷调炭黑底、石墨卡片、细描边，天青主色负责按钮/选中态，绿色只做成功态
private val DarkPrimary = Color(0xFF35BDFF)        // 天青（按钮 / FAB / 选中）
private val DarkOnPrimary = Color(0xFF04141F)
private val DarkPrimaryContainer = Color(0xFF0F3A4F)
private val DarkOnPrimaryContainer = Color(0xFFB6E7FF)

private val DarkSecondary = Color(0xFF8C9BAA)      // 石板灰蓝（次要信息）
private val DarkOnSecondary = Color(0xFF0E1620)
private val DarkSecondaryContainer = Color(0xFF2A333C)
private val DarkOnSecondaryContainer = Color(0xFFD3DEE8)

private val DarkTertiary = Color(0xFF4ADE80)       // 成功绿（沿用参考图里的对勾色）
private val DarkOnTertiary = Color(0xFF04240F)
private val DarkTertiaryContainer = Color(0xFF16351F)
private val DarkOnTertiaryContainer = Color(0xFFBBF7D0)

private val DarkError = Color(0xFFFF6B6B)
private val DarkOnError = Color(0xFF2A0A0A)
private val DarkErrorContainer = Color(0xFF40201F)
private val DarkOnErrorContainer = Color(0xFFFFD5D0)

private val DarkBackground = Color(0xFF17181A)     // 近黑页面底
private val DarkOnBackground = Color(0xFFE7E9EC)
private val DarkSurface = Color(0xFF212327)        // 石墨卡片
private val DarkOnSurface = Color(0xFFE7E9EC)
private val DarkSurfaceVariant = Color(0xFF2A2D31)
private val DarkOnSurfaceVariant = Color(0xFF9CA3AA)
private val DarkOutline = Color(0xFF6B737D)        // 3.0:1（输入框/可交互描边）
private val DarkOutlineVariant = Color(0xFF33383E) // 分隔线 / 卡片描边
private val DarkInverseSurface = Color(0xFFE7E9EC)
private val DarkInverseOnSurface = Color(0xFF1B1C1F)
private val DarkInversePrimary = Color(0xFF0A6E9E)
private val DarkSurfaceTint = DarkPrimary

private val DarkSurfaceContainerLowest = Color(0xFF131416)
private val DarkSurfaceContainerLow = Color(0xFF1B1C1F)
private val DarkSurfaceContainer = Color(0xFF212327)
private val DarkSurfaceContainerHigh = Color(0xFF26292D)
private val DarkSurfaceContainerHighest = Color(0xFF2D3035)

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = Tertiary,
    onTertiary = OnTertiary,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    error = Error,
    onError = OnError,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    outline = Outline,
    outlineVariant = OutlineVariant,
    inverseSurface = InverseSurface,
    inverseOnSurface = InverseOnSurface,
    inversePrimary = InversePrimary,
    surfaceTint = SurfaceTint,
    surfaceContainerLowest = SurfaceContainerLowest,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHighest,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    inversePrimary = DarkInversePrimary,
    surfaceTint = DarkSurfaceTint,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
)

/** 大圆角：纸卡更圆润 */
private val MementideShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun MementideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    // 系统栏（状态栏/导航栏）跟随**App 选择的模式**，而不是系统模式：
    // 否则"系统深色 + App 浅色"时会出现深色状态栏压在米色界面上。
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = MementideShapes,
        typography = Typography(),
        content = content
    )
}
