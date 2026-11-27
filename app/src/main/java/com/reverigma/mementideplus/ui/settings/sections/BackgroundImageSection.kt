package com.reverigma.mementideplus.ui.settings.sections

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.components.AppCard
import com.reverigma.mementideplus.util.ImageStore

/** 自定义软件背景图：预览、更换、移除。 */
@Composable
fun BackgroundImageSection(
    imagePath: String,
    onPick: () -> Unit,
    onRemove: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("背景图", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "选择一张图片作为软件背景，不设置则用主题纯色背景。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (imagePath.isNotBlank()) {
                    val preview = remember(imagePath) {
                        ImageStore.decodeScaled(imagePath)
                    }?.asImageBitmap()
                    if (preview != null) {
                        Image(
                            bitmap = preview,
                            contentDescription = "背景图预览",
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    TextButton(onClick = onPick) { Text("更换") }
                    TextButton(onClick = onRemove) { Text("移除", color = MaterialTheme.colorScheme.error) }
                } else {
                    TextButton(onClick = onPick) { Text("选择图片") }
                }
            }
        }
    }
}
