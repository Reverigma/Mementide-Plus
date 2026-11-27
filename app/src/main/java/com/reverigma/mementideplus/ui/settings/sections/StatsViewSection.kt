package com.reverigma.mementideplus.ui.settings.sections

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.components.AppCard

/** 统计页视图：展示哪些视图、显示顺序，以及月度日历 / 热力图开关。 */
@Composable
fun StatsViewSection(
    monthCalendar: Boolean,
    heatmap: Boolean,
    viewOrder: String,
    onMonthCalendarChange: (Boolean) -> Unit,
    onHeatmapChange: (Boolean) -> Unit,
    onSetViewOrder: (String) -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("统计页视图", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "选择统计页展示哪些视图，并调整显示顺序（默认只显示月度日历）。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            // 顺序控制
            val orderList = viewOrder.split(",")
            val orderLabel = orderList.joinToString(" → ") {
                when (it) {
                    "month" -> "月度日历"
                    "heatmap" -> "热力图"
                    else -> it
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "当前顺序：$orderLabel",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "统计页按此顺序从上到下显示",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    enabled = orderList.size > 1,
                    onClick = { onSetViewOrder(orderList.reversed().joinToString(",")) }
                ) { Text("交换顺序") }
            }
            Spacer(Modifier.height(6.dp))

            // 月度日历
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("月度日历", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "按天显示打卡密度，可翻月、标记今天",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = monthCalendar,
                    onCheckedChange = {
                        onMonthCalendarChange(it)
                        if (it && !heatmap && viewOrder.contains("heatmap")) {
                            onSetViewOrder("month,heatmap")
                        }
                    }
                )
            }
            Spacer(Modifier.height(6.dp))

            // 近 18 周热力图
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("近 18 周打卡热力图", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "一屏看 18 周连续趋势（绿阶）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = heatmap,
                    onCheckedChange = {
                        onHeatmapChange(it)
                        if (it && !monthCalendar && viewOrder.contains("month")) {
                            onSetViewOrder("heatmap,month")
                        }
                    }
                )
            }
        }
    }
}
