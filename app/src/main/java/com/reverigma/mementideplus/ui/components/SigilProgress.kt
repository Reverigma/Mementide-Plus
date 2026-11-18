package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.reverigma.mementideplus.R
import kotlin.math.min
import kotlin.math.roundToInt

/** 魔法阵配色：封印/进行中为天青，履约完成为金，失败或认输为红 */
enum class SigilTone(val color: Color) {
    SEAL(Color(0xFF5FC6F5)),
    GOLD(Color(0xFFFFC94D)),
    RED(Color(0xFFE5544B))
}

/**
 * 用魔法阵外圈尖角表示契约进度：按角度均分，进度每推进一段就点亮一批尖角。
 * @param progress 0f–1f；>=1 时整枚点亮并换色、加辉光
 */
@Composable
fun SigilProgress(
    progress: Float,
    tone: SigilTone,
    modifier: Modifier = Modifier,
    startAngle: Float = 135f,
    glow: Boolean = true
) {
    val seal = ImageBitmap.imageResource(R.drawable.contract_sigil)
    val gold = ImageBitmap.imageResource(R.drawable.contract_sigil_gold)
    val red = ImageBitmap.imageResource(R.drawable.contract_sigil_red)
    Canvas(modifier = modifier) {
        val side = min(size.width, size.height)
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        val offset = IntOffset(left.roundToInt(), top.roundToInt())
        val dst = IntSize(side.roundToInt(), side.roundToInt())
        val p = progress.coerceIn(0f, 1f)

        // 未点亮：整体压暗
        drawImage(seal, dstOffset = offset, dstSize = dst, alpha = 0.45f)

        if (p <= 0.001f) return@Canvas

        if (p < 0.999f) {
            // 从正上方顺时针扫过，已扫到的尖角保持原色
            val rect = Rect(left, top, left + side, top + side)
            val path = Path().apply { addArc(rect, startAngle, 360f * p) }
            clipPath(path) {
                drawImage(seal, dstOffset = offset, dstSize = dst)
            }
        } else {
            // 全部点亮：用专门的金色/红色原图，并加辉光
            if (glow) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tone.color.copy(alpha = 0.45f), Color.Transparent),
                        center = center,
                        radius = side * 0.72f
                    ),
                    radius = side * 0.72f
                )
            }
            val lit = when (tone) {
                SigilTone.GOLD -> gold
                SigilTone.RED -> red
                SigilTone.SEAL -> seal
            }
            drawImage(lit, dstOffset = offset, dstSize = dst)
        }
    }
}
