package com.reverigma.mementideplus.ui.settings.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 应用锁：开关 + 启用后的更改/移除 PIN 入口。 */
@Composable
fun AppLockSection(
    enabled: Boolean,
    hasPin: Boolean,
    onToggle: (Boolean) -> Unit,
    onChangePin: () -> Unit,
    onRemovePin: () -> Unit
) {
    SettingSwitchCard(
        title = "应用锁",
        description = "开启后，打开应用需输入 PIN。默认关闭，纯本地、不上传。",
        checked = enabled,
        onCheckedChange = { checked ->
            if (checked) {
                if (hasPin) onToggle(true) else onChangePin()
            } else {
                onToggle(false)
            }
        },
        extra = {
            if (enabled) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onChangePin) { Text("更改 PIN") }
                    TextButton(onClick = onRemovePin) { Text("关闭并移除 PIN") }
                }
            }
        }
    )
}
