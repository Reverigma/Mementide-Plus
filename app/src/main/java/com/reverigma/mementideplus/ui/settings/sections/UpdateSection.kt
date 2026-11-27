package com.reverigma.mementideplus.ui.settings.sections

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.components.AppCard
import com.reverigma.mementideplus.ui.settings.UpdateCheckState

/** 检查更新：手动检查 + 更新源切换 + 错误提示。 */
@Composable
fun UpdateSection(
    updateState: UpdateCheckState,
    updateSource: String,
    onCheck: () -> Unit,
    onSetSource: (String) -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("检查更新", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "手动点击检查最新版本，发现新版可应用内直接下载安装，不强制更新。不会自动检查。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    enabled = updateState !is UpdateCheckState.Checking,
                    onClick = onCheck
                ) {
                    Text(
                        if (updateState is UpdateCheckState.Checking) "检查中…" else "检查"
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            // 更新源切换
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "更新源",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    shape = RoundedCornerShape(50),
                    selected = updateSource == "gitee",
                    onClick = { onSetSource("gitee") },
                    label = { Text("Gitee") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        selectedContainerColor = Color.Transparent,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
                Spacer(Modifier.width(8.dp))
                FilterChip(
                    shape = RoundedCornerShape(50),
                    selected = updateSource == "github",
                    onClick = { onSetSource("github") },
                    label = { Text("GitHub") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        selectedContainerColor = Color.Transparent,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            if (updateState is UpdateCheckState.Error) {
                Spacer(Modifier.height(10.dp))
                Text(
                    updateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
