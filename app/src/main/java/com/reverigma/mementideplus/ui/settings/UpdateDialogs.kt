package com.reverigma.mementideplus.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.BuildConfig
import java.io.File

/** 检查更新结果对话框（仅提示，不强制；下载与应用内完成）。 */
@Composable
fun UpdateStateDialogs(
    updateState: UpdateCheckState,
    onDismiss: () -> Unit,
    onStartDownload: () -> Unit,
    onStatus: (String) -> Unit
) {
    val context = LocalContext.current
    when (val us = updateState) {
        is UpdateCheckState.HasUpdate -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("发现新版本") },
                text = {
                    Text(
                        "Mementide Plus 有新版本 ${us.latestVersion}（当前 ${BuildConfig.VERSION_NAME}）。\n\n是否下载安装？不强制更新，可稍后再决定。"
                    )
                },
                confirmButton = {
                    TextButton(onClick = onStartDownload) { Text("下载更新") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("稍后再说") }
                }
            )
        }
        is UpdateCheckState.Downloading -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("正在下载更新") },
                text = {
                    Column {
                        if (us.progress >= 0f) {
                            // 服务端返回了总长度：显示确定进度条 + 百分比
                            LinearProgressIndicator(
                                progress = { us.progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "已下载 ${(us.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            // 未返回总长度（-1）：不确定进度条
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "正在下载…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("后台下载") }
                }
            )
        }
        is UpdateCheckState.DownloadReady -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("下载完成") },
                text = { Text("新版本已下载完成，是否现在安装？") },
                confirmButton = {
                    TextButton(onClick = {
                        // 安装前校验文件确实存在（可能被系统清理或损坏）
                        if (!File(us.filePath).exists() || File(us.filePath).length() <= 0) {
                            onStatus("安装包不存在或已损坏，请重新下载")
                            onDismiss()
                        } else if (!context.packageManager.canRequestPackageInstalls()) {
                            // 未授权「安装未知应用」，先引导去系统设置授权
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    android.net.Uri.parse("package:${context.packageName}")
                                )
                            )
                            onDismiss()
                        } else {
                            installDownloadedApk(context, us.filePath)
                            onDismiss()
                        }
                    }) { Text("安装") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("稍后") }
                }
            )
        }
        is UpdateCheckState.UpToDate -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("已是最新版本") },
                text = { Text("当前已是最新版本 ${BuildConfig.VERSION_NAME}") },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("好的") }
                }
            )
        }
        else -> {}
    }
}
