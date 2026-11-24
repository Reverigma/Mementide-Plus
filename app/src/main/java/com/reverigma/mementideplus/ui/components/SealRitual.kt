package com.reverigma.mementideplus.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SealGold = Color(0xFFFFC94D)
private val SealInk = Color(0xFFEDF3F9)
private val SealMuted = Color(0xFF9FB0BF)

/**
 * 立契仪式：按住阵心三秒，外圈阵纹由灰烬一圈圈烧成金色。
 * 按满后整枚阵砸下、冲击波推开、金字浮现「契 成」，才算真的立契。
 * 中途松手，火就退回去——不可逆的事不该被一次误触完成。
 *
 * @param onStrike 砸印的同一刻触发，交给宿主去做纸面震颤等环境反馈
 * @param onSealed 仪式播完、可以真正激活契约时回调
 */
@Composable
fun SealRitual(
    modifier: Modifier = Modifier,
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

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(148.dp)
                .graphicsLayer {
                    // 砸印：从 1.32 倍压回原大，一边回落一边落定
                    val s = if (sealed) 1f + 0.32f * (1f - stamp.value) else 1f
                    scaleX = s
                    scaleY = s
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            hold.snapTo(0f)
                            holding = true
                            val job = scope.launch {
                                coroutineScope {
                                    // 节拍：每四分之一圈震一下，闭着眼也知道还剩多久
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
                                delay(520)
                                onSealed()
                            }
                            tryAwaitRelease()
                            if (!sealed) {
                                holding = false
                                job.cancel()
                                hold.animateTo(0f, tween(260, easing = LinearEasing))
                            }
                        }
                    )
                }
                .semantics { contentDescription = "阵心，按住三秒立契" },
            contentAlignment = Alignment.Center
        ) {
            // 阵心本体：未点亮的一圈是暗金，按住后顺时针逐段烧成亮金
            SigilProgress(
                progress = hold.value,
                tone = SigilTone.GOLD,
                modifier = Modifier.size(120.dp),
                glow = true
            )
            if (sealed) {
                Canvas(Modifier.size(148.dp)) {
                    // spring 会回弹过 1，透明度必须先夹住，否则 Color.copy 会因负 alpha 崩溃
                    val fade = (1f - stamp.value).coerceIn(0f, 1f)
                    drawCircle(
                        color = SealGold.copy(alpha = 0.55f * fade),
                        radius = size.minDimension * 0.38f * (1f + 0.6f * stamp.value),
                        style = Stroke(2.dp.toPx())
                    )
                    drawCircle(
                        color = SealGold.copy(alpha = 0.3f * fade),
                        radius = size.minDimension * 0.32f * (1f + 0.9f * stamp.value),
                        style = Stroke(1.dp.toPx())
                    )
                }
                Canvas(Modifier.size(148.dp)) {
                    val fade = (1f - stamp.value).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SealGold.copy(alpha = 0.5f * fade),
                                Color.Transparent
                            )
                        ),
                        radius = size.minDimension * 0.5f
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (sealed) {
            Text(
                "契 成",
                color = SealGold,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 8.sp,
                modifier = Modifier.graphicsLayer {
                    scaleX = 1f + 0.45f * (1f - stamp.value)
                    scaleY = 1f + 0.45f * (1f - stamp.value)
                    alpha = stamp.value.coerceIn(0f, 1f)
                }
            )
        } else {
            Text(
                text = if (holding) "按住不放 · 松手作废" else "按住阵心 · 立契",
                color = if (holding) SealGold else SealInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(4.dp))
            Text("满三秒，契约才会生效", color = SealMuted, fontSize = 11.sp)
        }
    }
}
