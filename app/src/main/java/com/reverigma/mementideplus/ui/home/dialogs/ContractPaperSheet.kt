package com.reverigma.mementideplus.ui.home.dialogs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reverigma.mementideplus.R
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_CANCELLED
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.data.service.ContractEngine
import com.reverigma.mementideplus.ui.components.HabitIcon
import com.reverigma.mementideplus.ui.components.SigilProgress
import com.reverigma.mementideplus.ui.components.displayColor
import com.reverigma.mementideplus.ui.components.SigilProgress
import com.reverigma.mementideplus.ui.components.SigilTone
import com.reverigma.mementideplus.util.DateUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

private val PaperBg = Color(0xFF1B2026)
private val PaperInk = Color(0xFFEDF3F9)
private val PaperMuted = Color(0xFF9FB0BF)
private val PaperLine = Color(0x1FFFFFFF)
private val Accent = Color(0xFF5FC6F5)
private val Warn = Color(0xFFF7C46C)
private val Danger = Color(0xFFFF7A6E)
private val Scrim = Color(0xE60A0E13)

private val PaperPadH = 24.dp
private val PaperPadTop = 26.dp
private val BackdropSize = 272.dp
private val PaperShape = RoundedCornerShape(28.dp)

/**
 * 「契约纸」：长按已立契的习惯卡片时，卡片原地生长成这张深色羊皮纸。
 * 卡片头像上的魔法阵会同一时刻起飞，旋转一圈、逐段点亮，最终落进抬头里 —— 是同一枚阵。
 *
 * @param originCard 卡片在窗口中的矩形（根坐标），用于从卡片原位展开
 * @param originCard 卡片矩形，契约书从它展开
 */
@Composable
fun ContractPaperSheet(
    habit: Habit,
    contract: Contract,
    doneDates: Set<String>,
    tone: SigilTone,
    ghost: Boolean,
    scars: Int,
    goldAvailable: Int,
    sigilValue: Float,
    originCard: Rect?,
    onDismiss: () -> Unit,
    onSubmitEvidence: () -> Unit,
    onCancel: () -> Unit,
    onHistory: () -> Unit,
    onConfirm: () -> Unit = {},
    onCleanse: () -> Unit = {}
) {
    val now = System.currentTimeMillis()
    val today = DateUtils.todayStr()
    val monday = DateUtils.thisWeekMonday(today)
    val weekDone = doneDates.count { it >= monday }
    val recentDays = remember(today, doneDates) {
        (6 downTo 0).map { offset ->
            val d = LocalDate.parse(today).minusDays(offset.toLong()).toString()
            d to (d in doneDates)
        }
    }
    val statusText = when (contract.status) {
        CONTRACT_COOLING -> "封印中"
        CONTRACT_PENDING_CONFIRM -> "待确认"
        CONTRACT_ACTIVE -> "进行中"
        else -> "已结束"
    }
    val statusColor = if (contract.status == CONTRACT_ACTIVE) Accent else Warn
    val daysLeft = ContractEngine.daysLeft(contract, now).coerceAtLeast(0)
    val coolingLeft = ((contract.coolEndAt - now) / 86_400_000L).coerceAtLeast(0)
    val sigilProgress = sigilValue
    val tint = Color(habit.colorInt)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    // 抹疤是消耗品：纸面内先本地扣减，数据库更新后卡片与下次开纸自然同步
    var localScars by remember(scars) { mutableStateOf(scars) }
    var localGold by remember(goldAvailable) { mutableStateOf(goldAvailable) }
    // 纸背巨阵：90 秒一圈，慢到像呼吸
    val ringSpin = rememberInfiniteTransition(label = "sigilRing")
    val ringAngle by ringSpin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(90_000, easing = LinearEasing)),
        label = "sigilRingAngle"
    )

    val anim = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    // 覆盖层自身在窗口里的原点：把卡片的根坐标换算到覆盖层坐标系
    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
    var paperRect by remember { mutableStateOf<Rect?>(null) }

    fun close(action: (() -> Unit)? = null) {
        if (closing) return
        closing = true
        scope.launch {
            anim.animateTo(0f, tween(240, easing = FastOutLinearInEasing))
            if (action != null) action() else onDismiss()
        }
    }

    BackHandler(enabled = true) { close() }

    // 纸面量到最终尺寸后再展开：只等第一次有效测量，之后不再被测量变化打断
    LaunchedEffect(Unit) {
        snapshotFlow { paperRect }.filterNotNull().first()
        anim.animateTo(1f, tween(620, easing = CubicBezierEasing(0.18f, 1f, 0.28f, 1f)))
    }

    val pv = anim.value
    // 卡片矩形 / 阵法矩形换算到覆盖层局部坐标
    val cardRect = originCard?.translate(-overlayOrigin.x, -overlayOrigin.y)
    val paper = paperRect

    // 文字随纸面展开淡入；巨阵由纸面自己渐渐显形，卡片始终不动
    val contentAlpha = ((pv - 0.40f) / 0.30f).coerceIn(0f, 1f)
    val backdropFade = (pv / 0.45f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayOrigin = it.boundsInRoot().topLeft }
    ) {
        // 暗场：随纸面一起压暗，点空白处收回
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (pv * 2.4f).coerceIn(0f, 1f) }
                .background(Scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { close() }
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val maxPaperHeight = maxHeight * 0.92f
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                // 这一层不挂 graphicsLayer，量到的就是纸面最终矩形
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxPaperHeight)
                        .onGloballyPositioned { paperRect = it.boundsInRoot() }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                // 还没量到最终矩形时不画，避免第一帧闪一张全尺寸纸；
                                // 收尾阶段随 pv 淡出，不能留一块不透明的黑纸盖住卡片
                                alpha = if (paper == null) 0f else (pv / 0.18f).coerceIn(0f, 1f)
                                if (paper != null && cardRect != null) {
                                    val sx = (cardRect.width / paper.width).coerceIn(0.05f, 1f)
                                    val sy = (cardRect.height / paper.height).coerceIn(0.03f, 1f)
                                    scaleX = sx + (1f - sx) * pv
                                    scaleY = sy + (1f - sy) * pv
                                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                                    translationX = (cardRect.center.x - paper.center.x) * (1f - pv)
                                    translationY = (cardRect.center.y - paper.center.y) * (1f - pv)
                                }
                                rotationZ = -2.2f * (1f - pv)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(24.dp, PaperShape)
                                .clip(PaperShape)
                                .background(PaperBg)
                                .border(1.dp, tone.color.copy(alpha = 0.26f), PaperShape)
                        ) {
                            // 整纸巨阵：压印的浮雕慢慢转，颜色直接取阵色（金纸就是金阵，灰阵就是灰阵）
                            val backdropColor = when {
                                ghost || tone == SigilTone.ASH -> Color(0xFF8A8F98)
                                tone == SigilTone.GOLD -> Color(0xFFFFAA1E)
                                tone == SigilTone.RED -> SigilTone.RED.color
                                tone == SigilTone.EMBER -> SigilTone.EMBER.color
                                else -> SigilTone.SEAL.color
                            }
                            val backdropAlpha = when (tone) {
                                // 暖色在深色纸上对比低，要给得比蓝/灰更足才看得见颜色
                                SigilTone.GOLD, SigilTone.RED, SigilTone.EMBER -> 0.22f
                                else -> 0.13f
                            }
                            val backdropFilter = remember(backdropColor) {
                                ColorFilter.tint(backdropColor, BlendMode.SrcIn)
                            }
                            Image(
                                painter = painterResource(R.drawable.contract_sigil_deep),
                                contentDescription = null,
                                colorFilter = backdropFilter,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                .size(BackdropSize)
                                    .graphicsLayer {
                                        alpha = backdropAlpha * backdropFade
                                        scaleX = 0.92f + 0.08f * backdropFade
                                        scaleY = 0.92f + 0.08f * backdropFade
                                        rotationZ = ringAngle
                                    }
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .graphicsLayer { alpha = contentAlpha }
                                    .padding(horizontal = PaperPadH)
                                    .padding(top = PaperPadTop, bottom = 20.dp)
                                    .navigationBarsPadding()
                            ) {
                                // 抬头只留文字，阵交给纸背那一枚
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = tint.copy(alpha = 0.32f),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            HabitIcon(
                                                iconName = habit.iconName,
                                                tint = tint,
                                                iconSize = 22
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text("契约书", color = PaperMuted, fontSize = 12.sp, letterSpacing = 3.sp)
                                        Text(
                                            habit.name,
                                            color = PaperInk,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        statusText,
                                        color = statusColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(30.dp))
                                            .background(statusColor.copy(alpha = 0.14f))
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }

                                Spacer(Modifier.height(18.dp))
                                HorizontalDivider(color = PaperLine)
                                Spacer(Modifier.height(16.dp))

                                // 条款
                                TermRow("每周最低", "${contract.minWeeklySubmits} 次")
                                TermRow("契约周期", "${contract.periodDays} 天")
                                if (contract.status == CONTRACT_COOLING) {
                                    TermRow("封印剩余", "$coolingLeft 天")
                                } else {
                                    TermRow("剩余", "$daysLeft 天")
                                }
                                TermRow("押金", "¥${contract.depositAmount}")
                                TermRow("未达标", "押金全额捐出 · 不退还", valueColor = Danger)

                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(color = PaperLine)
                                Spacer(Modifier.height(14.dp))

                                // 阵纹：伤痕就是阵上的真实裂纹，点一枚就焚一次黄金契约
                                Text("阵纹", color = PaperMuted, fontSize = 12.sp, letterSpacing = 2.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (localScars == 0) {
                                        Text("阵上无伤", color = PaperMuted, fontSize = 13.sp)
                                    } else {
                                        val shown = localScars.coerceAtMost(5)
                                        repeat(shown) {
                                            BurnableScar(
                                                enabled = localGold > 0,
                                                onBurned = {
                                                    onCleanse()
                                                    localScars -= 1
                                                    localGold -= 1
                                                }
                                            )
                                        }
                                        if (localScars > shown) {
                                            Text(
                                                "+${localScars - shown}",
                                                color = PaperMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        "黄金契约 ×$localGold",
                                        color = if (localGold > 0) Warn else PaperMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                if (localScars > 0) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        if (localGold > 0) "点一枚伤痕，焚一次黄金契约。"
                                        else "没有可用的黄金契约——先赢下一张，再来赎回旧伤。",
                                        color = Color(0xFF6C7A88),
                                        fontSize = 11.sp
                                    )
                                }

                                Spacer(Modifier.height(18.dp))

                                // 本周进度
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("本周", color = PaperMuted, fontSize = 13.sp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "$weekDone / ${contract.minWeeklySubmits}",
                                        color = PaperInk,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        if (weekDone >= contract.minWeeklySubmits) "本周已达标"
                                        else "还差 ${contract.minWeeklySubmits - weekDone} 次",
                                        color = if (weekDone >= contract.minWeeklySubmits) Accent else PaperMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF2A333C))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(
                                                (weekDone.toFloat() / contract.minWeeklySubmits.coerceAtLeast(1))
                                                    .coerceIn(0f, 1f)
                                            )
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Accent)
                                    )
                                }

                                Spacer(Modifier.height(18.dp))

                                // 最近 7 天
                                Text("最近 7 天", color = PaperMuted, fontSize = 12.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    recentDays.forEach { (date, done) ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(if (done) Accent else Color(0xFF2A333C))
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                date.takeLast(2),
                                                color = PaperMuted,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(22.dp))

                                // 处置方式
                                if (contract.status == CONTRACT_PENDING_CONFIRM) {
                                    HoldToSealButton { close(onConfirm) }
                                    Spacer(Modifier.height(10.dp))
                                }
                                if (contract.status == CONTRACT_ACTIVE) {
                                    PaperButton(text = "打卡附图片 / 备注", primary = true) {
                                        close(onSubmitEvidence)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { close(onHistory) }) {
                                        Text("契约履历", color = Accent, fontSize = 14.sp)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    TextButton(onClick = { close(onCancel) }) {
                                        Text("认输", color = Danger, fontSize = 14.sp)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    when (contract.status) {
                                        CONTRACT_PENDING_CONFIRM ->
                                            "最后 24 小时已可确认。确认后冻结押金；逾期未确认将自动解封并退回押金。"
                                        CONTRACT_ACTIVE ->
                                            "认输 = 结束契约，押金将全额捐出。长按卡片随时翻出这页。"
                                        else ->
                                            "认输 = 撤销契约，押金全额退回，但会记一笔。长按卡片随时翻出这页。"
                                    },
                                    color = Color(0xFF6C7A88),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 阵上一道可点燃的伤痕：点一下会烧成余烬，然后回调扣一次黄金契约。 */
@Composable
private fun BurnableScar(enabled: Boolean, onBurned: () -> Unit) {
    val burn = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .size(46.dp)
            .graphicsLayer {
                val t = burn.value
                scaleX = 1f - 0.5f * t
                scaleY = 1f - 0.5f * t
                alpha = 1f - t
            }
            .clickable(enabled = enabled) {
                if (burn.value != 0f) return@clickable
                scope.launch {
                    burn.animateTo(1f, tween(420, easing = FastOutLinearInEasing))
                    onBurned()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        SigilProgress(
            progress = 1f,
            tone = SigilTone.RED,
            modifier = Modifier.fillMaxSize(),
            scars = 1,
            glow = false
        )
    }
}

@Composable
private fun TermRow(key: String, value: String, valueColor: Color = PaperInk) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(key, color = PaperMuted, fontSize = 14.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PaperButton(
    text: String,
    primary: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                when {
                    !enabled -> Color(0xFF232A31)
                    primary -> Accent
                    else -> Color(0xFF2A333C)
                }
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = when {
                !enabled -> Color(0xFF6C7A88)
                primary -> Color(0xFF06222F)
                else -> PaperInk
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * 按住立契：不点按，按住 3 秒才算数。
 * 金色从左向右灌满按钮，每四分之一圈震一下；灌满后阵印砸下、闪过一道光，才真正激活契约。
 * 中途松手即作废并回弹——不可逆的事，不该被一次误触完成。
 */
@Composable
private fun HoldToSealButton(
    holdMillis: Int = 3000,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val stamp = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }
    var sealed by remember { mutableStateOf(false) }
    val sigil = painterResource(R.drawable.contract_sigil_gold)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF1F272E))
            .border(
                width = 1.dp,
                color = Accent.copy(
                    alpha = if (sealed) 0.9f else if (holding) 0.55f else 0.22f
                ),
                shape = RoundedCornerShape(26.dp)
            )
            .pointerInput(Unit) {
                if (sealed) return@pointerInput
                detectTapGestures(
                    onPress = {
                        progress.snapTo(0f)
                        holding = true
                        val ticks = 4
                        val stepMs = holdMillis / ticks
                        // 进度条只负责画；三秒的节拍用触感提示，不看屏幕也知道还剩多久
                        val job = scope.launch {
                            repeat(ticks) { i ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                progress.animateTo(
                                    targetValue = (i + 1) / ticks.toFloat(),
                                    animationSpec = tween(stepMs, easing = LinearEasing)
                                )
                            }
                            sealed = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            stamp.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.45f, stiffness = 800f)
                            )
                            delay(120)
                            onClick()
                        }
                        tryAwaitRelease()
                        if (!sealed) {
                            holding = false
                            job.cancel()
                            progress.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(200, easing = FastOutLinearInEasing)
                            )
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            val p = progress.value.coerceIn(0f, 1f)
            if (sealed) {
                drawRect(brush = Brush.horizontalGradient(listOf(Warn, Color(0xFFF4DFAF), Warn)))
                // 盖印瞬间扫过一道斜光
                val sweep = size.width * (1.8f * stamp.value - 0.9f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.35f to Color.White.copy(alpha = 0.30f),
                        0.5f to Color.White.copy(alpha = 0.45f),
                        0.65f to Color.White.copy(alpha = 0.30f),
                        1f to Color.Transparent,
                        startX = sweep - size.width * 0.3f,
                        endX = sweep + size.width * 0.3f
                    )
                )
            } else if (p > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Accent.copy(alpha = 0.30f), Accent.copy(alpha = 0.58f)),
                        endX = size.width * p
                    ),
                    size = Size(size.width * p, size.height)
                )
                // 推进前沿的一道亮线
                if (p < 0.995f) {
                    drawRect(
                        color = Color(0xFFBFE9FF).copy(alpha = 0.9f),
                        topLeft = Offset(size.width * p - 1.5.dp.toPx(), 0f),
                        size = Size(3.dp.toPx(), size.height)
                    )
                }
            }
        }

        if (sealed) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = sigil,
                    contentDescription = null,
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer {
                            scaleX = 1f + 0.5f * (1f - stamp.value)
                            scaleY = 1f + 0.5f * (1f - stamp.value)
                            alpha = stamp.value
                        }
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "契 成",
                    color = Color(0xFF3A2A08),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    modifier = Modifier.graphicsLayer {
                        scaleX = 1f + 0.18f * (1f - stamp.value)
                        scaleY = 1f + 0.18f * (1f - stamp.value)
                        alpha = stamp.value
                    }
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = sigil,
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { alpha = 0.35f + 0.65f * progress.value }
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (holding) "继续按住 · 松手作废" else "按住不放 · 立契",
                    color = PaperInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}
