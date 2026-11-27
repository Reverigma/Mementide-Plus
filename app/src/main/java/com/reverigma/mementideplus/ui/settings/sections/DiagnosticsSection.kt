package com.reverigma.mementideplus.ui.settings.sections

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.components.AppCard
import com.reverigma.mementideplus.util.CrashLog
import com.reverigma.mementideplus.util.DateUtils
import kotlinx.coroutines.launch

/** 诊断日志：崩溃与关键异常的本地记录，可导出为 txt 或清空。 */
@Composable
fun DiagnosticsSection(onStatus: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sizeBytes by remember { mutableStateOf(CrashLog.sizeBytes(context)) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) scope.launch {
            try {
                val text = CrashLog.read(context)
                context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                onStatus("已导出诊断日志")
            } catch (e: Exception) {
                CrashLog.record("settings.log-export", e)
                onStatus("导出日志失败：${e.message}")
            }
        }
    }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("诊断日志", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "自动记录崩溃与关键异常，仅保存在本机。遇到问题可先导出日志再反馈。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Text(
                if (sizeBytes > 0) "当前日志：${formatSize(sizeBytes)}" else "当前还没有日志记录",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = sizeBytes > 0,
                    onClick = { exportLauncher.launch("mementide-plus-log-${DateUtils.todayStr()}.txt") }
                ) { Text("导出日志") }
                TextButton(
                    enabled = sizeBytes > 0,
                    onClick = {
                        CrashLog.clear(context)
                        sizeBytes = 0
                        onStatus("已清空诊断日志")
                    }
                ) {
                    Text(
                        "清空",
                        color = if (sizeBytes > 0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun formatSize(bytes: Long): String =
    if (bytes < 1024) "$bytes B" else "%.1f KB".format(bytes / 1024f)
