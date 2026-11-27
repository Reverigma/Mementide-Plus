package com.reverigma.mementideplus.ui.settings.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.BuildConfig
import com.reverigma.mementideplus.ui.components.ActionButton
import com.reverigma.mementideplus.ui.components.AppCard
import com.reverigma.mementideplus.util.AppShare

/** 分享软件：下载链接；本机有安装包时可直接分享安装包。 */
@Composable
fun ShareSection(updateSource: String) {
    val context = LocalContext.current
    // 本机是否留有更新下载的安装包（可直接分享）。不做 remember：状态变化即重新探测
    val downloadedApk = AppShare.downloadedApk(context)
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("分享软件", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "把 Mementide Plus 分享给朋友（附下载链接）；若本机已下载过安装包，也可以直接分享安装包。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionButton(
                    onClick = {
                        AppShare.shareLink(context, updateSource, BuildConfig.VERSION_NAME)
                    },
                    text = "分享下载链接"
                )
                if (downloadedApk != null) {
                    ActionButton(
                        onClick = {
                            AppShare.shareApk(context, downloadedApk, updateSource, BuildConfig.VERSION_NAME)
                        },
                        text = "分享安装包"
                    )
                }
            }
        }
    }
}
