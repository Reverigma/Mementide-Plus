package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * @param desaturate 降饱和（红阵伤疤化用）
 * @param scarred 在阵上压两道暗色裂纹
 * @param ghost 阵影：只立契未生效/只有撤回时，保留图案但压暗去色，不发光
 */
@Composable
fun SigilProgress(
    progress: Float,
    tone: SigilTone,
    modifier: Modifier = Modifier,
    startAngle: Float = 135f,
    glow: Boolean = true,
    desaturate: Boolean = false,
    scarred: Boolean = false,
    ghost: Boolean = false
) {
    val seal = ImageBitmap.imageResource(R.drawable.contract_sigil)
    val gold = ImageBitmap.imageResource(R.drawable.contract_sigil_gold)
    val red = ImageBitmap.imageResource(R.drawable.contract_sigil_red)
    val saturation = when {
        ghost -> 0.25f
        desaturate -> 0.7f
        else -> 1f
    }
    val filter = remember(saturation) {
        if (saturation < 1f) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })
        } else {
            null
        }
    }
    Canvas(modifier = modifier) {
        val side = min(size.width, size.height)
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        val offset = IntOffset(left.roundToInt(), top.roundToInt())
        val dst = IntSize(side.roundToInt(), side.roundToInt())
        val p = progress.coerceIn(0f, 1f)

        // 未点亮：整体压暗
        drawImage(seal, dstOffset = offset, dstSize = dst, alpha = if (ghost) 0.55f else 0.45f, colorFilter = filter)

        if (p > 0.001f) {
            if (p < 0.999f) {
                // 从正上方顺时针扫过，已扫到的尖角保持原色
                val rect = Rect(left, top, left + side, top + side)
                val path = Path().apply { addArc(rect, startAngle, 360f * p) }
                clipPath(path) {
                    drawImage(seal, dstOffset = offset, dstSize = dst, colorFilter = filter)
                }
            } else {
                // 全部点亮：用专门的金色/红色原图，并加辉光
                if (glow && !ghost) {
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
                drawImage(lit, dstOffset = offset, dstSize = dst, alpha = if (ghost) 0.62f else 1f, colorFilter = filter)

                if (scarred) {
                    // 两道裂纹：先画暗色主裂，再压一条极细的高光，像真的裂开
                    val w = side
                    val crack1 = Path().apply {
                        moveTo(left + w * 0.26f, top + w * 0.14f)
                        lineTo(left + w * 0.47f, top + w * 0.40f)
                        lineTo(left + w * 0.38f, top + w * 0.56f)
                        lineTo(left + w * 0.52f, top + w * 0.78f)
                        lineTo(left + w * 0.44f, top + w * 0.92f)
                    }
                    val crack2 = Path().apply {
                        moveTo(left + w * 0.78f, top + w * 0.24f)
                        lineTo(left + w * 0.64f, top + w * 0.42f)
                        lineTo(left + w * 0.74f, top + w * 0.60f)
                    }
                    for (path in listOf(crack1, crack2)) {
                        drawPath(
                            path = path,
                            color = Color(0xCC0B0E12),
                            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = path,
                            color = Color(0x40FFFFFF),
                            style = Stroke(width = w * 0.014f, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }
    }
}
