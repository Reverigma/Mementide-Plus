package com.reverigma.mementideplus.ui.settings.sections

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 每日提醒：开关 + 启用后的提醒时间与修改入口。 */
@Composable
fun ReminderSection(
    enabled: Boolean,
    time: String,
    onToggle: (Boolean) -> Unit,
    onEditTime: () -> Unit
) {
    SettingSwitchCard(
        title = "每日提醒",
        description = "每天定时提醒未完成的习惯，纪念日当天也会提醒。",
        checked = enabled,
        onCheckedChange = onToggle,
        extra = {
            if (enabled) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Notifications,
                        null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "提醒时间：$time",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onEditTime) { Text("修改") }
                }
            }
        }
    )
}
