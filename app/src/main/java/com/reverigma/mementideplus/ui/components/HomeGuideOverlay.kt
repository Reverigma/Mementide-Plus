package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** 一步引导的文案。 */
data class GuideStep(
    val title: String,
    val body: String
)

/**
 * 今日页功能引导：整屏压暗，目标区域挖空并描边，气泡贴在目标上方或下方。
 * 遮罩会吞掉空白处的点击，避免引导期间误触打卡；气泡内的按钮正常可点。
 *
 * @param target 目标控件在根视图中的矩形；为 null 时气泡居中、不挖空。
 */
@Composable
fun HomeGuideOverlay(
    step: GuideStep,
    stepIndex: Int,
    stepCount: Int,
    target: Rect?,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val density = LocalDensity.current
    val gapPx = with(density) { 14.dp.toPx() }
    val marginPx = with(density) { 20.dp.toPx() }
    var bubbleSize by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val bubbleWidthPx = minOf(maxWidthPx - marginPx * 2, with(density) { 340.dp.toPx() })
        val bubbleX = ((maxWidthPx - bubbleWidthPx) / 2f).coerceAtLeast(marginPx)

        val bubbleY = if (target == null) {
            (maxHeightPx - bubbleSize.height) / 2f
        } else {
            val below = target.bottom + gapPx
            val above = target.top - gapPx - bubbleSize.height
            when {
                bubbleSize.height > 0 && below + bubbleSize.height <= maxHeightPx - marginPx -> below
                bubbleSize.height > 0 && above >= marginPx -> above
                else -> (maxHeightPx - bubbleSize.height) / 2f
            }
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            val dim = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                target?.let { addRoundRect(RoundRect(it, CornerRadius(18.dp.toPx()))) }
            }
            drawPath(dim, Color.Black.copy(alpha = 0.62f))
            target?.let {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.7f),
                    topLeft = it.topLeft,
                    size = it.size,
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        Column(
            Modifier
                .offset { IntOffset(bubbleX.roundToInt(), bubbleY.roundToInt()) }
                .width(with(density) { bubbleWidthPx.toDp() })
                .alpha(if (bubbleSize.height == 0) 0f else 1f)
                .onSizeChanged { bubbleSize = it }
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Text(
                "${stepIndex + 1} / $stepCount",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                step.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                step.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onSkip) { Text("跳过") }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onNext)
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        if (stepIndex == stepCount - 1) "开始使用" else "下一步",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
