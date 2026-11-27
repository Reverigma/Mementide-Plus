package com.reverigma.mementideplus.ui.home.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.ui.components.AppCard
import com.reverigma.mementideplus.ui.components.SigilTone
import com.reverigma.mementideplus.ui.components.displayColor
import com.reverigma.mementideplus.ui.home.HabitItem
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HabitCard(
    item: HabitItem,
    modifier: Modifier = Modifier,
    showAdvanced: Boolean,
    posterEnabled: Boolean,
    /** 契约模式总开关：关闭后不显示阵与仪式，也不再新建契约 */
    contractMode: Boolean,
    /** 卡片明细：每周目标与契约剩余天数，默认关 */
    showDetail: Boolean,
    /** 最近 7 天是否已达到立契门槛：长按外缘用淡金提示「够格立契」 */
    contractReady: Boolean,
    onPoster: () -> Unit,
    onToggle: () -> Unit,
    onBackfill: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCancelContract: () -> Unit,
    onStartContractForHabit: () -> Unit,
    onOpenContract: (Rect) -> Unit
) {
    val h = item.habit
    val tint = Color(h.colorInt)
    val activeContract = item.activeContract
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    // 卡片 / 头像魔法阵在窗口中的位置：契约纸从卡片原位长出来，阵法从原地起飞
    var cardRect by remember { mutableStateOf(Rect.Zero) }
    // 长按进度：按住 500ms 描边合拢，中途松手就退回，按满震动
    val holdProgress = remember { Animatable(0f) }
    // 打卡弹跳：只在「本次组合期间由未打卡变为已打卡」时触发一次。
    // lastDone 记录上一个状态；切页/滚动回来重新组合时 lastDone 初始为当前值，不会误弹。
    val popScale = remember { Animatable(1f) }
    // 契约打卡的「点亮脉冲」：阵法转一圈 + 冲击波 + 火星 + 卡片描边闪一下
    val sigilBurst = remember { Animatable(0f) }
    val sigilSpin = remember { Animatable(0f) }
    // 冲击波方向：打卡=向外，取消打卡=向内坍缩
    var burstReverse by remember { mutableStateOf(false) }
    // 头像上那枚阵 = 状态凭证，不是装饰（规则见 HabitSigil.kt 的 cardSigil）。
    // 有未结束契约时每分钟重算一次，让封印期的阵影随时间推进。
    var sigilNow by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeContract?.id) {
        while (activeContract != null) {
            kotlinx.coroutines.delay(60_000)
            sigilNow = System.currentTimeMillis()
        }
    }
    // 关掉契约模式后，卡片退回普通图标：没有阵、没有呼吸、没有仪式
    val sigil = if (contractMode) {
        cardSigil(item, sigilNow)
    } else {
        CardSigil(show = false, tone = SigilTone.SEAL, progress = 1f, ghost = false, scars = 0, goldAvailable = 0)
    }
    val liveContract = activeContract?.takeIf { it.status == CONTRACT_ACTIVE }
    val ringProgress = sigil.progress
    val ringTone = sigil.tone
    val ghostRing = sigil.ghost
    val showRing = sigil.show
    val scars = sigil.scars
    val effectColor = ringTone.displayColor(ghostRing)
    // 待立契：整张卡片屏息，左阵就是入口——同色呼吸辉光 + 绕行的短弧 + 外扩脉冲
    // （契约模式关闭时只剩朴素状态，不做仪式）
    val pendingSeal = contractMode && activeContract?.status == CONTRACT_PENDING_CONFIRM
    val pendingPulse = rememberInfiniteTransition(label = "pendingSeal")
    val pendingGlow by pendingPulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pendingGlow"
    )
    val pendingSpin by pendingPulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pendingSpin"
    )
    // 长按外缘：颜色取阵色；没有阵时，够格立契用淡金，否则用墨线
    val edgeInk = MaterialTheme.colorScheme.onSurfaceVariant
    val edgeColor = when {
        showRing -> effectColor
        contractMode && contractReady -> SigilTone.GOLD.color
        else -> edgeInk
    }
    val edgeWeight = when {
        !showRing && contractMode && contractReady -> 0.55f
        !showRing -> 0.5f
        ghostRing -> 0.5f
        else -> 1f
    }
    HabitCheckinAnimation(
        doneToday = item.doneToday,
        showRing = showRing,
        popScale = popScale,
        sigilSpin = sigilSpin,
        sigilBurst = sigilBurst,
        onBurstReverse = { burstReverse = it }
    )
    AppCard(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { cardRect = it.boundsInRoot() }
            .graphicsLayer {
                val shrink = 1f - 0.025f * holdProgress.value
                scaleX = shrink
                scaleY = shrink
            }
            .then(
                if (activeContract != null) {
                    Modifier.border(1.dp, edgeInk.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                } else Modifier
            )
            .pointerInput(item.habit.id, activeContract?.id, activeContract?.status) {
                detectTapGestures(
                    onPress = {
                        coroutineScope {
                            val job = launch {
                                holdProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(500, easing = LinearEasing)
                                )
                            }
                            tryAwaitRelease()
                            job.cancel()
                            holdProgress.animateTo(0f, tween(160))
                        }
                    },
                    // 待立契时整张卡就是入口：轻点翻出契约纸，进去再决定立不立。
                    // 契约模式关掉后入口依然保留，避免借关开关把待确认的契约躲过去。
                    onTap = {
                        if (activeContract?.status == CONTRACT_PENDING_CONFIRM) {
                            onOpenContract(cardRect)
                        } else {
                            onToggle()
                        }
                    },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch { holdProgress.snapTo(0f) }
                        when {
                            activeContract != null -> onOpenContract(cardRect)
                            contractMode -> onStartContractForHabit()
                        }
                    }
                )
            }
            .drawWithContent {
                drawContent()
                // 待立契：整张卡的同色描边跟着阵一起呼吸
                if (pendingSeal) {
                    drawRoundRect(
                        color = effectColor.copy(alpha = 0.14f + 0.16f * pendingGlow),
                        cornerRadius = CornerRadius(20.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                val p = holdProgress.value
                if (p > 0.01f) {
                    drawRoundRect(
                        color = edgeColor.copy(alpha = 0.9f * p * edgeWeight),
                        cornerRadius = CornerRadius(20.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx() + 2.dp.toPx() * p)
                    )
                }
                // 契约打卡瞬间，卡片描边跟着亮一下再退回去
                val burst = sigilBurst.value
                if (burst > 0f && burst < 1f) {
                    drawRoundRect(
                        color = effectColor.copy(alpha = 0.6f * sin(PI.toFloat() * burst)),
                        cornerRadius = CornerRadius(20.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitCardAvatar(
                iconName = h.iconName,
                tint = tint,
                showRing = showRing,
                popScale = { popScale.value },
                posterEnabled = posterEnabled,
                onPoster = onPoster,
                pendingSeal = pendingSeal,
                effectColor = effectColor,
                pendingGlow = { pendingGlow },
                pendingSpin = { pendingSpin },
                sigilBurst = { sigilBurst.value },
                burstReverse = burstReverse,
                ringProgress = ringProgress,
                ringTone = ringTone,
                live = liveContract != null,
                scars = scars,
                ghost = ghostRing,
                sigilSpin = { sigilSpin.value }
            )
            Spacer(Modifier.width(14.dp))
            HabitCardInfo(
                item = item,
                showDetail = showDetail,
                contractMode = contractMode,
                accentColor = effectColor,
                modifier = Modifier.weight(1f)
            )
            if (showAdvanced) {
                IconButton(onClick = onBackfill, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Filled.EditCalendar,
                        "补录",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Outlined.Edit,
                        "编辑",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // 第三格：没契约=删除；有契约=认输（反悔只有这一个词，代价随阶段变）
                when {
                    activeContract == null -> IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Filled.Delete,
                            "删除",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    else -> IconButton(onClick = onCancelContract, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Outlined.Flag,
                            "认输",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}
