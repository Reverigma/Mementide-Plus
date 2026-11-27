package com.reverigma.mementideplus.ui.settings.sections

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.components.AppCard

/** 高级模式：卡片上显示补录、编辑、删除等进阶操作。 */
@Composable
fun AdvancedModeSection(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    SettingSwitchCard(
        title = "高级模式",
        description = "开启后，习惯和纪念日卡片上显示补录、编辑、删除等进阶操作。默认关闭，保持界面简洁。",
        checked = enabled,
        onCheckedChange = onToggle
    )
}

/** 卡片显示信息：控制每周目标与契约剩余天数等明细。 */
@Composable
fun CardDetailSection(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    SettingSwitchCard(
        title = "卡片显示信息",
        description = "控制今日页卡片上的明细：每周目标、契约剩余天数。默认关闭，卡片只留名字和连续天数。",
        checked = enabled,
        onCheckedChange = onToggle
    )
}

/** 功能引导：右侧是「重看」按钮，不是开关。 */
@Composable
fun GuideSection(onReplay: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("功能引导", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "重看今日页的三步指引：轻点打卡、长按立契、底部四个入口。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onReplay) { Text("重看") }
            }
        }
    }
}

/** 海报预览：点卡片图标弹出海报。 */
@Composable
fun PosterSection(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    SettingSwitchCard(
        title = "海报预览",
        description = "点击习惯或纪念日卡片上的图标，弹出对应的海报，可右上角分享。",
        checked = enabled,
        onCheckedChange = onToggle
    )
}
