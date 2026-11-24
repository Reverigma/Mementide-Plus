package com.reverigma.mementideplus.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reverigma.mementideplus.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

private val SealInk = Color(0xFFEDF3F9)
private val SealMuted = Color(0xFF9FB0BF)

/**
 * 立契阵：直接复用契约纸上那枚压印巨阵，按阵色发光。
 * 按住三秒，阵自己越烧越亮、外缘走一圈光，满格后砸印；松手则火退回去。
 * 首页的契约纸用纸背自带的阵，这个组件给契约列表的立契浮层用。
 */
@Composable
fun SealRitual(
    modifier: Modifier = Modifier,
    tone: SigilTone = SigilTone.GOLD,
    holdMillis: Int = 3000,
    onStrike: () -> Unit = {},
    onSealed: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val hold = remember { Animatable(0f) }
    val stamp = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }
    var sealed by remember { mutableStateOf(false) }

    val tint = remember(tone) { tone.color }
    val filter = remember(tint) { ColorFilter.tint(tint, BlendMode.SrcIn) }
    val spin = rememberInfiniteTransition(label = "sealSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(90000, easing = LinearEasing)),
        label = "sealRotate"
    )

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(240.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            hold.snapTo(0f)
                            holding = true
                            val job = scope.launch {
                                coroutineScope {
                                    launch {
                                        while (hold.value < 1f) {
                                            delay(holdMillis / 4L)
                                            if (hold.value < 1f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                    hold.animateTo(1f, tween(holdMillis, easing = LinearEasing))
                                }
                                sealed = true
                                holding = false
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStrike()
                                stamp.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 620f))
                                delay(360)
                                onSealed()
                            }
                            tryAwaitRelease()
                            if (!sealed) {
                                holding = false
                                job.cancel()
                                hold.animateTo(0f, tween(240, easing = LinearEasing))
                            }
                        }
                    )
                }
                .semantics { contentDescription = "契约阵，按住三秒立契" },
            contentAlignment = Alignment.Center
        ) {
            // 阵自己的光：呼吸 + 按住时越来越亮
            Canvas(Modifier.matchParentSize()) {
                val breathe = 0.5f + 0.5f * sin(spin.value / 57.29578f * 3f)
                val intensity = (0.16f + 0.08f * breathe + 0.42f * hold.value).coerceIn(0f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tint.copy(alpha = intensity), Color.Transparent)
                    ),
                    radius = size.minDimension * 0.5f
                )
            }
            Image(
                painter = painterResource(R.drawable.contract_sigil_deep),
                contentDescription = null,
                colorFilter = filter,
                modifier = Modifier
                    .size(216.dp)
                    .graphicsLayer {
                        alpha = (0.32f + 0.6f * hold.value).coerceIn(0f, 1f)
                        rotationZ = spin.value + 24f * hold.value
                        val s = 0.96f + 0.08f * hold.value
                        scaleX = s
                        scaleY = s
                    }
            )
            // 按住时沿阵外缘走一圈的进度线
            Canvas(Modifier.matchParentSize()) {
                val p = hold.value.coerceIn(0f, 1f)
                if (p > 0f) {
                    drawArc(
                        color = tint.copy(alpha = 0.9f),
                        startAngle = -90f,
                        sweepAngle = 360f * p,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.03f, size.height * 0.03f),
                        size = Size(size.width * 0.94f, size.height * 0.94f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            if (sealed) {
                Canvas(Modifier.matchParentSize()) {
                    val fade = (1f - stamp.value).coerceIn(0f, 1f)
                    drawCircle(
                        color = tint.copy(alpha = 0.5f * fade),
                        radius = size.minDimension * 0.38f * (1f + 0.55f * stamp.value)
                    )
                    drawCircle(
                        color = tint.copy(alpha = 0.35f * fade),
                        radius = size.minDimension * 0.3f * (1f + 0.95f * stamp.value),
                        style = Stroke(1.5.dp.toPx())
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (sealed) {
            Text(
                "契 成",
                color = tint,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 8.sp,
                modifier = Modifier.graphicsLayer { alpha = stamp.value.coerceIn(0f, 1f) }
            )
        } else {
            Text(
                text = if (holding) "按住不放 · 松手作废" else "按住阵心 · 立契",
                color = if (holding) tint else SealInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(4.dp))
            Text("满三秒，契约才会生效", color = SealMuted, fontSize = 11.sp)
        }
    }
}
