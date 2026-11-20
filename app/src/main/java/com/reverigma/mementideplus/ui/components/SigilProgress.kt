package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.reverigma.mementideplus.R
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 阵的语义：五角星和紧贴它的小圈是"当前阶段"，不再变动；
 * 从这条线往外——外圈、尖刺根部到刺尖——才是"下一阶段的累积"。
 * 0.56 正好落在小圈外侧、外圈内侧的间隙里。
 */
private const val BandInnerRatio = 0.56f

/**
 * 魔法阵配色（阵火 + 伤疤模型）：
 * - SEAL 天青：契约进行中（唯一使用蓝色的场景）
 * - GOLD 金：最近一次结算成功，炉火正旺
 * - RED 红：14 天内的新伤
 * - EMBER 余烬：失败已进入冷却，火还暗着烧
 * - ASH 灰烬：长期没有结算，火熄了
 * 伤疤与颜色独立：裂痕数量 = 真实失败次数 − 已抹去次数，永久留在阵上。
 */
enum class SigilTone(val color: Color) {
    SEAL(Color(0xFF277FDA)),
    GOLD(Color(0xFFFFC94D)),
    RED(Color(0xFFE5544B)),
    EMBER(Color(0xFFB0553B)),
    ASH(Color(0xFF8A8F98))
}

/** 阵在界面上实际呈现的颜色：阵影是去饱和的灰蓝，灰烬本身就是灰。所有衍生特效都该用它。 */
fun SigilTone.displayColor(ghost: Boolean): Color = when {
    ghost -> Color(0xFF5F768C)
    this == SigilTone.ASH -> SigilTone.ASH.color
    else -> color
}

/**
 * 用魔法阵外圈尖角表示契约进度：按角度均分，进度每推进一段就点亮一批尖角。
 * @param progress 0f–1f；>=1 时整枚点亮并换色
 * @param scars 永久伤痕数量：0–3 道，按数量在阵上压暗色裂纹
 * @param ghost 阵影：只立契未生效且没有履历时，保留图案但压暗去色，不发光
 */
@Composable
fun SigilProgress(
    progress: Float,
    tone: SigilTone,
    modifier: Modifier = Modifier,
    startAngle: Float = 135f,
    glow: Boolean = true,
    scars: Int = 0,
    ghost: Boolean = false
) {
    val seal = ImageBitmap.imageResource(R.drawable.contract_sigil_deep)
    val gold = ImageBitmap.imageResource(R.drawable.contract_sigil_gold)
    val red = ImageBitmap.imageResource(R.drawable.contract_sigil_red)
    val saturation = when {
        ghost || tone == SigilTone.ASH -> 0.2f
        tone == SigilTone.EMBER -> 0.55f
        else -> 1f
    }
    val filter = remember(saturation) {
        if (saturation < 1f) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })
        } else {
            null
        }
    }
    // 未点亮的阵再压暗、降饱和一档，已扫过的扇形才有明显色差
    val unlitFilter = remember(saturation) {
        val m = ColorMatrix().apply { setToSaturation(saturation * 0.55f) }
        for (row in 0..2) {
            for (col in 0..3) m[row, col] = m[row, col] * 0.62f
        }
        ColorFilter.colorMatrix(m)
    }
    Canvas(modifier = modifier) {
        val side = min(size.width, size.height)
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        val offset = IntOffset(left.roundToInt(), top.roundToInt())
        val dst = IntSize(side.roundToInt(), side.roundToInt())
        val p = progress.coerceIn(0f, 1f)
        // 底色和已点亮的扇形都用这枚阵自己的图：金阵的未点亮部分也必须是暗金，不能是蓝
        val baseImage = when (tone) {
            SigilTone.GOLD -> gold
            SigilTone.RED, SigilTone.EMBER -> red
            else -> seal
        }

        // 未点亮：整体压暗（蓝阵不能太淡，否则在白卡上会显得比金/红小一圈）
        drawImage(baseImage, dstOffset = offset, dstSize = dst, alpha = if (ghost) 0.55f else 0.62f, colorFilter = unlitFilter)

        // 进行中的阵即使只点亮了一部分，也给一层很淡的辉光，撑住存在感
        if (glow && !ghost && p < 0.999f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tone.color.copy(alpha = 0.16f), Color.Transparent),
                    center = center,
                    radius = side * 0.7f
                ),
                radius = side * 0.7f
            )
        }

        if (p > 0.001f) {
            if (p < 0.999f) {
                // 从 135° 起顺时针点亮，但只点亮外圈和圈外的尖刺：
                // 内圈与五角星始终保持同一种暗色，不会和叠在上面的半透明图标调出杂色
                val rect = Rect(left, top, left + side, top + side)
                val cx = rect.center.x
                val cy = rect.center.y
                val outer = rect.width / 2f
                val inner = outer * BandInnerRatio
                // 外圈扇形减去内圈，得到的才是真正的环带
                val sector = Path().apply {
                    moveTo(cx, cy)
                    arcTo(rect, startAngle, 360f * p, forceMoveTo = false)
                    close()
                }
                val hole = Path().apply {
                    addOval(Rect(cx - inner, cy - inner, cx + inner, cy + inner))
                }
                val band = Path()
                band.op(sector, hole, PathOperation.Difference)
                clipPath(band) {
                    // 用阵色直接给这块环带上色：原图的尖刺偏白，在白卡上会"点亮即消失"
                    drawImage(
                        baseImage,
                        dstOffset = offset,
                        dstSize = dst,
                        colorFilter = ColorFilter.tint(tone.displayColor(ghost), BlendMode.SrcIn)
                    )
                }
            } else {
                // 全部点亮：用专门的金色/红色原图
                if (glow && !ghost && tone != SigilTone.EMBER && tone != SigilTone.ASH) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tone.color.copy(alpha = 0.45f), Color.Transparent),
                            center = center,
                            radius = side * 0.72f
                        ),
                        radius = side * 0.72f
                    )
                }
                val lit = baseImage
                drawImage(lit, dstOffset = offset, dstSize = dst, alpha = if (ghost) 0.62f else 1f, colorFilter = filter)
            }
        }

        // 永久伤痕：每碎一次一道，最多画三道；不随愈合消失
        val crackCount = scars.coerceIn(0, 3)
        if (crackCount > 0) {
            val w = side
            val cracks = listOf(
                Path().apply {
                    moveTo(left + w * 0.26f, top + w * 0.14f)
                    lineTo(left + w * 0.47f, top + w * 0.40f)
                    lineTo(left + w * 0.38f, top + w * 0.56f)
                    lineTo(left + w * 0.52f, top + w * 0.78f)
                    lineTo(left + w * 0.44f, top + w * 0.92f)
                },
                Path().apply {
                    moveTo(left + w * 0.78f, top + w * 0.24f)
                    lineTo(left + w * 0.64f, top + w * 0.42f)
                    lineTo(left + w * 0.74f, top + w * 0.60f)
                },
                Path().apply {
                    moveTo(left + w * 0.18f, top + w * 0.62f)
                    lineTo(left + w * 0.30f, top + w * 0.74f)
                }
            )
            for (path in cracks.take(crackCount)) {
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
