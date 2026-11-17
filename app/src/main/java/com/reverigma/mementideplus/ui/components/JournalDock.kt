package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 底部导航（安卓原生 / Material 3 NavigationBar）。
 * 选中指示器刻意改为品牌色（primaryContainer）——M3 默认是 secondaryContainer，
 * 在本主题里是石板蓝灰，与品牌天青蓝无关。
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
    NavigationBar(modifier = modifier.navigationBarsPadding()) {
        tabs.forEachIndexed { index, tab ->
            NavigationBarItem(
                selected = index == selected,
                onClick = { onSelect(index) },
                icon = { Icon(if (index == selected) tab.first else tab.second, tab.third) },
                label = { Text(tab.third) },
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
}

/**
 * 底部导航对滚动内容的**安全让位高度**：NavigationBar 高 80dp，再留一点视觉间隙。
 * 滚动列表底部留出它，划到底时最后一项刚好停在导航栏上方。
 */
val DockClearance = 96.dp
