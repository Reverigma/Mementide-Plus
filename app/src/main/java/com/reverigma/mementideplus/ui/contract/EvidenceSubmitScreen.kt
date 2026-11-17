package com.reverigma.mementideplus.ui.contract

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.components.ActionButton
import com.reverigma.mementideplus.ui.components.AppCard

/**
 * 契约打卡（原「证据提交」简化版）：
 * 可选一张图片 + 一段文字，也可什么都不附直接打卡。每日唯一，同日重复提交覆盖。
 */
@Composable
fun EvidenceSubmitScreen(
    contractId: String,
    viewModel: EvidenceViewModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {}
) {
    val s by viewModel.state.collectAsState()

    LaunchedEffect(contractId) { viewModel.start(contractId) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.onPhotoPicked(uri)
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack) { Text("返回") }
        }
        Text("今日打卡", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "可附一张图片或写点什么，也可以直接打卡。每天一次。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("图片（可选）", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (s.photoPath.isBlank()) "未选择图片" else "已选择图片",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionButton(onClick = { photoPicker.launch("image/*") }, text = "选择图片")
                    if (s.photoPath.isNotBlank()) {
                        ActionButton(onClick = viewModel::clearPhoto, text = "移除")
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("备注（可选）", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = s.note,
                    onValueChange = viewModel::setNote,
                    label = { Text("写点什么…") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        ActionButton(
            onClick = viewModel::submit,
            text = when {
                s.submitting -> "提交中…"
                s.submittedToday -> "更新今日打卡"
                else -> "打卡"
            },
            enabled = !s.submitting
        )

        if (s.message.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                s.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
