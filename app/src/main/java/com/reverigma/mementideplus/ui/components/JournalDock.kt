package com.reverigma.mementideplus.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reverigma.mementideplus.ui.theme.LocalUiStyle
import com.reverigma.mementideplus.ui.theme.isNative
import com.reverigma.mementideplus.ui.theme.glassAlpha

/**
 * 真正意义上的"悬浮玻璃胶囊"底部导航：
 * - 整条为胶囊（stadium）形，**半透明玻璃**：内容从下方穿过并透出来（不是不透明贴图）
 * - 顶部一道高光（玻璃上沿反光）+ 柔和阴影（浮在内容之上）
 * - 选中项为内部**滑动的小胶囊**（玻璃质感），带弹性动画
 */
@Composable
fun JournalDock(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        Triple(Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle, "今日"),
        Triple(Icons.Filled.Cake, Icons.Outlined.Cake, "纪念日"),
        Triple(Icons.Filled.BarChart, Icons.Outlined.BarChart, "统计"),
        Triple(Icons.Filled.Settings, Icons.Outlined.Settings, "设置")
    )

    // ---- 安卓原生：Material 3 NavigationBar ----
    if (LocalUiStyle.current.isNative) {
        NavigationBar(modifier = modifier.navigationBarsPadding()) {
            tabs.forEachIndexed { index, tab ->
                NavigationBarItem(
                    selected = index == selected,
                    onClick = { onSelect(index) },
                    icon = { Icon(if (index == selected) tab.first else tab.second, tab.third) },
                    label = { Text(tab.third) },
                    // M3 默认选中指示器是 secondaryContainer（本主题=鼠尾草绿，跟品牌不搭）→
                    // 改用与磨砂玻璃胶囊相同的 primaryContainer（浅朱砂）
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
        return
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline
    val style = LocalUiStyle.current
    val alpha = glassAlpha(style, isDark) * DOCK_ALPHA_FACTOR
    val capsule = Brush.verticalGradient(listOf(
        surface.copy(alpha = alpha),
        surface.copy(alpha = alpha * 0.92f)
    ))
    // 顶部高光（玻璃上沿反光）
    val specular = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = if (isDark) 0.12f else 0.30f), Color.Transparent)
    )
    val shadowColor = if (isDark) Color(0x73000000) else Color(0x453C3127)
    val pillColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        val cellWidth = maxWidth / tabs.size
        // 选中胶囊滑动位置（弹性）
        val pillOffset by animateDpAsState(
            targetValue = cellWidth * selected + 6.dp,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
            label = "dockPill"
        )
        val pillWidth = cellWidth - 12.dp

        // 玻璃胶囊本体
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(30.dp),
                    spotColor = shadowColor,
                    ambientColor = shadowColor
                )
                .clip(RoundedCornerShape(30.dp))
                .background(capsule)
                .border(1.dp, outline.copy(alpha = 0.6f), RoundedCornerShape(30.dp))
        ) {
            // 顶部玻璃高光
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .background(specular)
            )
            // 滑动选中胶囊
            Box(
                Modifier
                    .offset(x = pillOffset)
                    .width(pillWidth)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(pillColor)
            )
            // tab 内容
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { i, (filled, outlined, label) ->
                    val isSel = selected == i
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onSelect(i) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (isSel) filled else outlined,
                                contentDescription = label,
                                tint = if (isSel) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(if (isSel) 24.dp else 22.dp)
                                    .graphicsLayer {
                                        val s = if (isSel) 1f else 0.92f
                                        scaleX = s; scaleY = s
                                    }
                            )
                            Text(
                                label,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                color = if (isSel) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 底部悬浮胶囊(Dock)对滚动内容的**安全让位高度**（与胶囊几何同源，改胶囊高度时这里同步）：
 * 底边距 12dp + 胶囊高 60dp = 72dp，再留 8dp 视觉间隙。
 * 滚动列表底部留出它，划到底时最后一项刚好停在胶囊上方；滚动途中内容仍会从胶囊下方经过（玻璃透出）。
 */
val DockClearance = 80.dp

/**
 * 胶囊相对卡片的**透明度倍率**：胶囊浮在内容上方，需要更透才能透出下面滚过的内容。
 * 1.0 = 和卡片一样实（会导致后面内容被"洗白"看不出）；0.5 表示只有卡片一半的不透明度。
 */
private const val DOCK_ALPHA_FACTOR = 0.45f   // 0.45×0.80 = 0.36，与提亮前（0.5×0.72）一致 —— 胶囊通透度不变
