package com.reverigma.mementideplus.ui.home.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_CANCELLED
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.ui.home.HabitItem
import com.reverigma.mementideplus.util.CertificateGenerator
import com.reverigma.mementideplus.util.DateUtils

/** 契约履历：撤回次数记账 + 每份契约结局 + 未达标时的捐款证书 */
@Composable
fun ContractHistoryDialog(item: HabitItem, onDismiss: () -> Unit) {
    var certText by remember { mutableStateOf<String?>(null) }
    // 撤回次数：取消时刻早于冷静期结束 = 冷静期内撤回；否则 = 熬过冷静期后放弃
    val coolingWithdraws = item.contractHistory.count {
        it.status == CONTRACT_CANCELLED && it.verdictAt > 0 && it.verdictAt < it.coolEndAt
    }
    val lateWithdraws = item.contractHistory.count {
        it.status == CONTRACT_CANCELLED && it.verdictAt > 0 && it.verdictAt >= it.coolEndAt
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("契约履历") },
        text = {
            Column {
                if (coolingWithdraws + lateWithdraws > 0) {
                    Text(
                        "累计撤回：封印期内 $coolingWithdraws 次 · 到期后 $lateWithdraws 次",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(8.dp))
                }
                item.contractHistory.forEach { c ->
                    val verdict = if (c.verdictAt > 0) " · ${DateUtils.fromEpochMillis(c.verdictAt)}" else ""
                    Text(
                        "${c.name} · ${contractStatusLabel(c.status)} · 押金 ${c.depositAmount} 元$verdict",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (c.status == CONTRACT_FAILED) {
                        TextButton(
                            onClick = { certText = CertificateGenerator.certificateText(c, c.decidedCharityId, c.verdictAt) }
                        ) { Text("查看捐款证书") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )

    // 捐款证书弹窗
    if (certText != null) {
        AlertDialog(
            onDismissRequest = { certText = null },
            title = { Text("捐款证书") },
            text = { Text(certText!!) },
            confirmButton = { TextButton(onClick = { certText = null }) { Text("关闭") } }
        )
    }
}

private fun contractStatusLabel(s: String): String = when (s) {
    CONTRACT_ACTIVE -> "进行中"
    CONTRACT_SUCCESS -> "已达成"
    CONTRACT_FAILED -> "未达成"
    CONTRACT_CANCELLED -> "已取消"
    CONTRACT_PENDING_CONFIRM -> "待二次确认"
    else -> "封印中"
}
