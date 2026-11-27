package com.reverigma.mementideplus.ui.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.ui.components.HabitIcon
import com.reverigma.mementideplus.ui.components.SigilProgress
import com.reverigma.mementideplus.ui.components.SigilTone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 卡片左侧头像：
 * - 无契约阵时是普通圆形图标（带打卡弹跳）；
 * - 有阵时魔法阵直接成为头像外环，习惯图标嵌在阵心，并承载待立契呼吸与打卡脉冲。
 * 动画值以取值函数传入，保证在绘制阶段读取，不触发逐帧重组。
 */
@Composable
fun HabitCardAvatar(
    iconName: String,
    tint: Color,
    showRing: Boolean,
    popScale: () -> Float,
    posterEnabled: Boolean,
    onPoster: () -> Unit,
    pendingSeal: Boolean,
    effectColor: Color,
    pendingGlow: () -> Float,
    pendingSpin: () -> Float,
    sigilBurst: () -> Float,
    burstReverse: Boolean,
    ringProgress: Float,
    ringTone: SigilTone,
    live: Boolean,
    scars: Int,
    ghost: Boolean,
    sigilSpin: () -> Float
) {
    Box {
        // 有进行中的契约 → 显示进度环；否则显示最近一次契约的结果环（成功金/失败红）
        if (!showRing) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = 0.20f),
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer { scaleX = popScale(); scaleY = popScale() }
                    .then(
                        if (posterEnabled) {
                            Modifier.clickable(onClick = onPoster)
                        } else Modifier
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    HabitIcon(
                        iconName = iconName,
                        tint = tint,
                        iconSize = 22
                    )
                }
            }
        } else {
            // 契约态：魔法阵直接成为头像外环，习惯图标嵌在阵心
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer { scaleX = popScale(); scaleY = popScale() }
                    .drawBehind {
                        // 待立契：这枚阵就是入口，在等一根手指
                        if (pendingSeal) {
                            val glow = pendingGlow()
                            val r = size.minDimension / 2f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        effectColor.copy(alpha = 0.14f + 0.12f * glow),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = r * 1.6f
                                ),
                                radius = r * 1.6f
                            )
                            // 三道短弧绕阵慢行：阵还活着，只是没落印
                            rotate(360f * pendingSpin()) {
                                val inset = r * 0.06f
                                repeat(3) { i ->
                                    drawArc(
                                        color = effectColor.copy(alpha = 0.5f + 0.3f * glow),
                                        startAngle = i * 120f,
                                        sweepAngle = 42f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                            // 一圈外扩的脉冲：呼吸的节拍
                            drawCircle(
                                color = effectColor.copy(alpha = 0.28f * (1f - glow)),
                                radius = r * (1f + 0.32f * glow),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        // 打卡：柔光 + 冲击波 + 八向火星；取消打卡：同样的元素反向收回
                        val t = sigilBurst()
                        if (t > 0f && t < 1f) {
                            val rev = burstReverse
                            val u = if (rev) 1f - t else t          // 0→1 的扩散量
                            val fade = if (rev) 0.2f + 0.8f * t else 1f - t
                            val base = size.minDimension / 2f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        effectColor.copy(
                                            alpha = if (rev) 0.12f + 0.3f * t else 0.34f * fade
                                        ),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = base * 1.5f
                                ),
                                radius = base * 1.5f
                            )
                            drawCircle(
                                color = effectColor.copy(alpha = 0.55f * fade),
                                radius = base * (1f + 0.62f * u),
                                style = Stroke(
                                    width = 0.6.dp.toPx() + 1.8.dp.toPx() * fade
                                )
                            )
                            repeat(8) { i ->
                                val a = i * (PI.toFloat() / 4f)
                                val dist = base * (0.72f + 0.9f * u)
                                drawCircle(
                                    color = effectColor.copy(alpha = 0.85f * fade),
                                    radius = (1.2.dp.toPx() * fade).coerceAtLeast(0.3.dp.toPx()),
                                    center = Offset(
                                        center.x + cos(a) * dist,
                                        center.y + sin(a) * dist
                                    )
                                )
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                SigilProgress(
                    progress = ringProgress,
                    tone = ringTone,
                    glow = live || ringTone == SigilTone.GOLD,
                    scars = scars,
                    ghost = ghost,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = 360f * sigilSpin() }
                )
                Surface(
                    shape = CircleShape,
                    color = tint.copy(alpha = 0.32f),
                    modifier = Modifier
                        .size(30.dp)
                        .then(
                            // 海报预览优先：设置里开着时，点阵心永远是预览，和打卡/立契无关
                            if (posterEnabled) {
                                Modifier.clickable(onClick = onPoster)
                            } else Modifier
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        HabitIcon(
                            iconName = iconName,
                            tint = tint,
                            iconSize = 16
                        )
                    }
                }
            }
        }
    }
}
