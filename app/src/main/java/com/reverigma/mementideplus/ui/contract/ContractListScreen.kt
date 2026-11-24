package com.reverigma.mementideplus.ui.contract

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_CANCELLED
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.ui.components.ActionButton
import com.reverigma.mementideplus.ui.components.AppCard
import com.reverigma.mementideplus.ui.components.SealRitual

/** 我的契约：列表 + 状态 + 操作（二次确认/取消/提交证据/查看证书） */
@Composable
fun ContractListScreen(
    viewModel: ContractListViewModel,
    modifier: Modifier = Modifier,
    onSubmitEvidence: (String) -> Unit = {}
) {
    val rows by viewModel.contracts.collectAsState()
    val cert by viewModel.certificate.collectAsState()
    // 待确认的契约不在列表里直接生效，先进入立契仪式
    var sealing by remember { mutableStateOf<ContractListViewModel.ContractRow?>(null) }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(20.dp)) {
                Text("我的契约", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
            }
            if (rows.isEmpty()) {
                Text(
                    "还没有契约。回首页点「发起强制自律契约」创建。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(rows, key = { it.contract.id }) { row ->
                        ContractRowCard(
                            row = row,
                            onConfirm = { sealing = row },
                            onCancel = { viewModel.cancelContract(row.contract.id) },
                            onSurrender = { viewModel.surrenderContract(row.contract.id) },
                            onSubmitEvidence = { onSubmitEvidence(row.contract.id) },
                            onShowCertificate = { viewModel.showCertificate(row.certificate) }
                        )
                    }
                }
            }
        }

        sealing?.let { row ->
            val c = row.contract
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF20A0E13))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        c.name.ifBlank { "未命名契约" },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFEDF3F9)
                    )
                    Text(
                        "押金 ${c.depositAmount} 元 · 每周 ≥${c.minWeeklySubmits} 次",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9FB0BF),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(20.dp))
                    SealRitual(
                        onSealed = {
                            sealing = null
                            viewModel.confirmActivate(c.id)
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { sealing = null }) {
                        Text("再想想", color = Color(0xFF9FB0BF))
                    }
                }
            }
        }
    }

    if (cert != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissCertificate() },
            title = { Text("捐款电子证书") },
            text = { Text(cert!!, style = MaterialTheme.typography.bodySmall) },
            confirmButton = { TextButton(onClick = { viewModel.dismissCertificate() }) { Text("知道了") } }
        )
    }
}

@Composable
private fun ContractRowCard(
    row: ContractListViewModel.ContractRow,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onSurrender: () -> Unit,
    onSubmitEvidence: () -> Unit,
    onShowCertificate: () -> Unit
) {
    val c = row.contract
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    c.name.ifBlank { "未命名契约" },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(statusLabel(c.status), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "押金 ${c.depositAmount} 元 · 每周 ≥${c.minWeeklySubmits} 次 · ${c.periodDays}天",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (c.status == CONTRACT_ACTIVE) {
                Spacer(Modifier.height(4.dp))
                Text("剩余 ${row.daysLeft} 天 · 缺席 ${c.missedWeeks} 周", style = MaterialTheme.typography.bodySmall)
            }

            when {
                c.status == CONTRACT_PENDING_CONFIRM -> {
                    Spacer(Modifier.height(10.dp))
                    Text("冷静期已结束。请二次确认是否开始契约（确认后将冻结押金）。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionButton(onClick = onConfirm, text = "确认开始契约")
                        ActionButton(onClick = onCancel, text = "放弃（退回押金）")
                    }
                }
                c.status == CONTRACT_COOLING -> {
                    Spacer(Modifier.height(10.dp))
                    Text("冷静期中，可无理由取消。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    ActionButton(onClick = onCancel, text = "认输")
                }
                c.status == CONTRACT_ACTIVE -> {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionButton(onClick = onSubmitEvidence, text = "今日打卡")
                        ActionButton(onClick = onSurrender, text = "认输捐款")
                    }
                }
                c.status == CONTRACT_FAILED -> {
                    Spacer(Modifier.height(10.dp))
                    ActionButton(onClick = onShowCertificate, text = "查看捐款证书")
                }
            }
        }
    }
}

private fun statusLabel(s: String): String = when (s) {
    CONTRACT_ACTIVE -> "进行中"
    CONTRACT_SUCCESS -> "已达成（押金退回）"
    CONTRACT_FAILED -> "未达成（已捐出）"
    CONTRACT_CANCELLED -> "已取消（押金退回）"
    CONTRACT_PENDING_CONFIRM -> "待二次确认"
    else -> "冷静期"
}
