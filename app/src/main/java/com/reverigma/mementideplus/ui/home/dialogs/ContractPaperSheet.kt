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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.reverigma.mementideplus.ui.components.displayColor
import com.reverigma.mementideplus.ui.components.SigilProgress
import com.reverigma.mementideplus.ui.components.SigilTone
import com.reverigma.mementideplus.util.DateUtils
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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
    contractMode: Boolean = true,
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
    val haptic = LocalHapticFeedback.current
    // 砸印时纸面震动的余波
    val shake = remember { Animatable(0f) }
    val paperScroll = rememberScrollState()

    // 待确认的契约纸先是一张空纸：只有那枚会发光的阵，按满三秒，契文才浮现
    val isPending = contract.status == CONTRACT_PENDING_CONFIRM
    val hold = remember { Animatable(0f) }
    val stamp = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }
    var sealed by remember(contract.id) { mutableStateOf(false) }
    var revealed by remember(contract.id) { mutableStateOf(!isPending || !contractMode) }
    val reveal = remember { Animatable(if (revealed) 1f else 0f) }
    LaunchedEffect(revealed) {
        if (revealed) {
            reveal.animateTo(
                1f,
                tween(700, delayMillis = 80, easing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f))
            )
        }
    }
    // 阵色一次定死：立契后状态翻成“进行中”，阵不能跟着换颜色
    val sigilTint = remember(contract.id) {
        when {
            ghost || tone == SigilTone.ASH -> Color(0xFF8A8F98)
            tone == SigilTone.GOLD -> Color(0xFFFFAA1E)
            tone == SigilTone.RED -> SigilTone.RED.color
            tone == SigilTone.EMBER -> SigilTone.EMBER.color
            else -> SigilTone.SEAL.color
        }
    }
    val sigilBaseAlpha = remember(contract.id) {
        when (tone) {
            SigilTone.GOLD, SigilTone.RED, SigilTone.EMBER -> 0.22f
            else -> 0.13f
        }
    }
    val pendingAlive = contractMode && isPending && !revealed

    fun triggerShake() {
        scope.launch {
            shake.snapTo(0f)
            shake.animateTo(1f, tween(460, easing = LinearEasing))
        }
    }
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
                                // 砸印余震：振幅随 shake 衰减，纸面像被按了一下
                                if (shake.value > 0f) {
                                    translationX += sin(shake.value * 31f) * 5.dp.toPx() * (1f - shake.value)
                                    translationY += cos(shake.value * 23f) * 3.dp.toPx() * (1f - shake.value)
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
                            val backdropFilter = remember(sigilTint) {
                                ColorFilter.tint(sigilTint, BlendMode.SrcIn)
                            }
                            // 空纸阶段：阵自己会发光，越按住越亮
                            if (pendingAlive) {
                                Canvas(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(BackdropSize * 1.5f)
                                        .graphicsLayer { alpha = backdropFade }
                                ) {
                                    // 用转动角做呼吸，慢到像火在烧
                                    val breathe = 0.5f + 0.5f * sin(ringAngle / 57.29578f * 3f)
                                    val intensity =
                                        (0.14f + 0.08f * breathe + 0.45f * hold.value).coerceIn(0f, 1f)
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                sigilTint.copy(alpha = intensity),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = size.minDimension * 0.5f
                                    )
                                }
                            }
                            // 契约模式关闭时不画纸背巨阵，纸就是一张普通的确认页
                            if (contractMode) {
                                Image(
                                    painter = painterResource(R.drawable.contract_sigil_deep),
                                    contentDescription = null,
                                    colorFilter = backdropFilter,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(BackdropSize)
                                        .graphicsLayer {
                                            val boost = if (pendingAlive) 1f + 1.5f * hold.value else 1f
                                            alpha = (sigilBaseAlpha * backdropFade * boost).coerceIn(0f, 1f)
                                            val grow = 0.92f + 0.08f * backdropFade
                                            val press = if (pendingAlive) 0.97f + 0.08f * hold.value else 1f
                                            scaleX = grow * press
                                            scaleY = grow * press
                                            rotationZ = ringAngle + if (pendingAlive) 28f * hold.value else 0f
                                        }
                                )
                            }
                            // 按住时沿阵外缘走一圈的进度线
                            if (pendingAlive) {
                                Canvas(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(BackdropSize * 1.08f)
                                        .graphicsLayer { alpha = backdropFade }
                                ) {
                                    val p = hold.value.coerceIn(0f, 1f)
                                    if (p > 0f) {
                                        drawArc(
                                            color = sigilTint.copy(alpha = 0.9f),
                                            startAngle = -90f,
                                            sweepAngle = 360f * p,
                                            useCenter = false,
                                            topLeft = Offset(size.width * 0.03f, size.height * 0.03f),
                                            size = Size(size.width * 0.94f, size.height * 0.94f),
                                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }
                            }
                            // 砸印：金色冲击波从阵心推开
                            if (sealed) {
                                Canvas(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(BackdropSize * 1.3f)
                                ) {
                                    val fade = (1f - stamp.value).coerceIn(0f, 1f)
                                    drawCircle(
                                        color = sigilTint.copy(alpha = 0.5f * fade),
                                        radius = size.minDimension * 0.38f * (1f + 0.55f * stamp.value)
                                    )
                                    drawCircle(
                                        color = sigilTint.copy(alpha = 0.35f * fade),
                                        radius = size.minDimension * 0.3f * (1f + 0.95f * stamp.value),
                                        style = Stroke(1.5.dp.toPx())
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(paperScroll)
                                    .graphicsLayer {
                                        alpha = contentAlpha * reveal.value
                                        translationY = (1f - reveal.value) * 22.dp.toPx()
                                    }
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
                                Text(
                                    if (contractMode) "阵纹" else "伤痕",
                                    color = PaperMuted,
                                    fontSize = 12.sp,
                                    letterSpacing = 2.sp
                                )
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

                                // 契约模式关闭时没有立契仪式，用普通按钮直接确认
                                if (contract.status == CONTRACT_PENDING_CONFIRM && !contractMode) {
                                    PaperButton(
                                        text = "立契 · 冻结 ¥${contract.depositAmount}",
                                        primary = true
                                    ) { onConfirm() }
                                    Spacer(Modifier.height(10.dp))
                                }
                                // 处置方式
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
                                            if (contractMode)
                                                "按住阵心三秒完成立契，确认后冻结押金；逾期未确认将自动解封并退回押金。"
                                            else
                                                "确认后冻结押金；逾期未确认将自动解封并退回押金。"
                                        CONTRACT_ACTIVE ->
                                            "认输 = 结束契约，押金将全额捐出。长按卡片随时翻出这页。"
                                        else ->
                                            "认输 = 撤销契约，押金全额退回，但会记一笔。长按卡片随时翻出这页。"
                                    },
                                    color = Color(0xFF6C7A88),
                                    fontSize = 11.sp
                                )
                            }

                            // 空纸阶段唯一的可交互对象：那枚正在发光的阵本身
                            if (pendingAlive) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(BackdropSize * 1.12f)
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onPress = {
                                                    hold.snapTo(0f)
                                                    holding = true
                                                    val job = scope.launch {
                                                        coroutineScope {
                                                            // 四拍触感，闭着眼也数得到还剩多久
                                                            launch {
                                                                while (hold.value < 1f) {
                                                                    delay(750)
                                                                    if (hold.value < 1f) {
                                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    }
                                                                }
                                                            }
                                                            hold.animateTo(1f, tween(3000, easing = LinearEasing))
                                                        }
                                                        sealed = true
                                                        holding = false
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        triggerShake()
                                                        launch {
                                                            stamp.animateTo(
                                                                1f,
                                                                spring(dampingRatio = 0.42f, stiffness = 620f)
                                                            )
                                                        }
                                                        // 印落下去，契文才开始一行行浮出来
                                                        revealed = true
                                                        onConfirm()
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
                                        .semantics { contentDescription = "契约阵，按住三秒立契" }
                                )
                            }

                            if (pendingAlive) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .offset(y = BackdropSize * 0.5f + 36.dp)
                                        .graphicsLayer { alpha = backdropFade },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (holding) "按住不放 · 松手作废" else "按住阵心 · 立契",
                                        color = if (holding) sigilTint else PaperInk,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("满三秒，契文才会浮现", color = PaperMuted, fontSize = 11.sp)
                                }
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
