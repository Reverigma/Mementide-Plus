package com.reverigma.mementideplus.ui.settings.sections

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** 契约模式（总开关）：关掉后不再新建契约，但已立契约照常计时。 */
@Composable
fun ContractModeSection(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    warningVisible: Boolean,
    onConfirmDisable: () -> Unit,
    onDismissWarning: () -> Unit
) {
    SettingSwitchCard(
        title = "契约模式",
        description = "关闭后只保留打卡与记录：不能新建契约，也不显示阵、立契仪式和仪式化界面。已经立过的契约仍保留入口并照常计时，关开关逃不掉。默认开启。",
        checked = enabled,
        onCheckedChange = onToggle
    )
    if (warningVisible) {
        AlertDialog(
            onDismissRequest = onDismissWarning,
            title = { Text("还有契约没结束") },
            text = {
                Text("关掉契约模式后不能再新建契约，但已经立过的契约入口会保留、照常计时，押金和失败照旧结算。")
            },
            confirmButton = {
                TextButton(onClick = onConfirmDisable) {
                    Text("仍然关闭", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissWarning) {
                    Text("取消")
                }
            }
        )
    }
}
