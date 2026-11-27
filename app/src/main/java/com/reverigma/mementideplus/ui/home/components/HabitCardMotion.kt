package com.reverigma.mementideplus.ui.home.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch

/**
 * 打卡/取消打卡的动效编排：
 * - 卡片带阵时给阵一次「点亮脉冲」（转一圈 + 冲击波 + 火星）；
 * - 普通习惯只做弹跳。
 * 只在「本次组合期间由未打卡变为已打卡」时触发一次；lastDone 记录上一个状态，
 * 切页/滚动回来重新组合时 lastDone 初始为当前值，不会误弹。
 */
@Composable
fun HabitCheckinAnimation(
    doneToday: Boolean,
    showRing: Boolean,
    popScale: Animatable<Float, *>,
    sigilSpin: Animatable<Float, *>,
    sigilBurst: Animatable<Float, *>,
    onBurstReverse: (Boolean) -> Unit
) {
    var lastDone by remember { mutableStateOf(doneToday) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(doneToday) {
        if (doneToday && !lastDone) {
            if (showRing) {
                // 卡片上带着阵（含阵影）时，打卡给这枚阵一次脉冲；普通习惯仍是小弹跳
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                launch {
                    popScale.snapTo(1f)
                    popScale.animateTo(1.32f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh))
                    popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    sigilSpin.snapTo(0f)
                    sigilSpin.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
                }
                launch {
                    onBurstReverse(false)
                    sigilBurst.snapTo(0f)
                    sigilBurst.animateTo(1f, tween(620, easing = LinearEasing))
                }
            } else {
                popScale.snapTo(1f)
                popScale.animateTo(1.25f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh))
                popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            }
        } else if (!doneToday && lastDone) {
            if (showRing) {
                // 取消打卡：阵法逆时针转回去，冲击波和火星朝阵心收
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                launch {
                    popScale.snapTo(1f)
                    popScale.animateTo(0.9f, tween(110))
                    popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    sigilSpin.snapTo(0f)
                    sigilSpin.animateTo(-1f, tween(520, easing = FastOutSlowInEasing))
                }
                launch {
                    onBurstReverse(true)
                    sigilBurst.snapTo(0f)
                    sigilBurst.animateTo(1f, tween(520, easing = LinearEasing))
                }
            } else {
                // 普通习惯：轻轻一缩，和打卡的弹跳对称
                popScale.snapTo(1f)
                popScale.animateTo(0.94f, tween(110))
                popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            }
        }
        lastDone = doneToday
    }
}
