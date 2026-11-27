package com.reverigma.mementideplus.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.data.service.ContractEngine
import com.reverigma.mementideplus.ui.components.SigilProgress
import com.reverigma.mementideplus.ui.components.SigilTone
import com.reverigma.mementideplus.ui.home.HabitItem

/** 卡片中部的文字信息：名称、连续天数、可选的每周目标与契约勋章、契约状态行。 */
@Composable
fun HabitCardInfo(
    item: HabitItem,
    showDetail: Boolean,
    contractMode: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val h = item.habit
    val activeContract = item.activeContract
    Column(modifier = modifier) {
        Text(
            h.name,
            style = MaterialTheme.typography.titleMedium,
            color = if (item.doneToday) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (item.doneToday) TextDecoration.LineThrough else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.streak > 0) {
                Text(
                    "连续 ${item.streak} 天",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (showDetail) {
                Text(
                    "每周 ${h.targetPerWeek} 次",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
            // 契约勋章：每次结束留一枚，成功金色、失败/认输红色，永久累积
            // 勋章只记录真结果：金色履约 / 红色真损失；冷静期撤回不留勋章
            val successes = item.contractHistory.filter { it.status == CONTRACT_SUCCESS }
            // 被抹去的伤痕也从业履里撤掉（从最旧的一笔失败开始）
            val failures = item.contractHistory
                .filter { it.status == CONTRACT_FAILED }
                .sortedBy { it.verdictAt }
                .drop(item.habit.forgivenScars.coerceAtLeast(0))
            val medals = (successes + failures).sortedBy { it.verdictAt }
            if (contractMode && medals.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    medals.takeLast(3).forEach { m ->
                        SigilProgress(
                            progress = 1f,
                            tone = if (m.status == CONTRACT_SUCCESS) SigilTone.GOLD else SigilTone.RED,
                            modifier = Modifier.size(20.dp),
                            glow = false
                        )
                    }
                    if (medals.size > 3) {
                        Text(
                            "+${medals.size - 3}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (activeContract != null) {
            val c = activeContract
            val statusText = when (c.status) {
                CONTRACT_COOLING -> "封印中 · 剩 ${((c.coolEndAt - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0)} 天"
                CONTRACT_PENDING_CONFIRM -> if (contractMode) "待立契 · 轻点翻纸" else "待确认 · 轻点查看"
                CONTRACT_ACTIVE -> "契约中 · 剩 ${ContractEngine.daysLeft(c, System.currentTimeMillis())} 天"
                else -> ""
            }
            // 关掉卡片明细后，只剩待确认这一条入口提示——它关系到押金，不能藏
            if (showDetail || c.status == CONTRACT_PENDING_CONFIRM) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (contractMode) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (c.status == CONTRACT_PENDING_CONFIRM) FontWeight.Medium else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
