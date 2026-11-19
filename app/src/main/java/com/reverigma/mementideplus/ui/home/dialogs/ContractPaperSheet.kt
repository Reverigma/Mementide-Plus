package com.reverigma.mementideplus.ui.home.dialogs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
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
import com.reverigma.mementideplus.ui.components.SigilTone
import com.reverigma.mementideplus.util.DateUtils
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
 * @param originSigil 卡片头像魔法阵的矩形，用于阵法的起飞点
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
    originSigil: Rect?,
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
    val startSigil = originSigil?.translate(-overlayOrigin.x, -overlayOrigin.y)
    val paper = paperRect
    val startSize = with(density) { 56.dp.toPx() }
    val endSize = with(density) { BackdropSize.toPx() }

    // 片段进度：纸面 0–1，阵法飞行 0.08–0.48，文字 0.40–0.70
    val flightT = ((pv - 0.08f) / 0.40f).coerceIn(0f, 1f)
    val flightEase = flightT * flightT * (3f - 2f * flightT)
    val contentAlpha = ((pv - 0.40f) / 0.30f).coerceIn(0f, 1f)
    val takeOver = ((flightT - 0.82f) / 0.18f).coerceIn(0f, 1f)

    // 起飞点：卡片头像上的阵；落点：纸背巨阵的最终位置——同一枚阵飞进去长成背景
    val flightStart = startSigil ?: cardRect?.let {
        val half = startSize / 2f
        Rect(it.center.x - half, it.center.y - half, it.center.x + half, it.center.y + half)
    }
    val flightEnd = paper?.let {
        val half = endSize / 2f
        Rect(it.center.x - half, it.center.y - half, it.center.x + half, it.center.y + half)
    }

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
                                // 还没量到最终矩形时不画，避免第一帧闪一张全尺寸纸
                                alpha = if (paper == null) 0f else 1f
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
                                        alpha = backdropAlpha * takeOver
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
                                    PaperButton(text = "确认开始契约", primary = true) { close(onConfirm) }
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

        // 飞行中的那枚阵：从卡片头像出发，旋转一圈、逐段点亮，落进抬头
        if (flightStart != null && flightEnd != null && pv > 0.001f) {
            val t = flightEase
            val rect = Rect(
                flightStart.left + (flightEnd.left - flightStart.left) * t,
                flightStart.top + (flightEnd.top - flightStart.top) * t,
                flightStart.right + (flightEnd.right - flightStart.right) * t,
                flightStart.bottom + (flightEnd.bottom - flightStart.bottom) * t
            )
            val sidePx = rect.width
            val sideDp = with(density) { sidePx.toDp() }
            val flyAlpha = if (flightT <= 0.88f) 1f else (1f - takeOver)
            val lit = sigilProgress * ((flightT - 0.12f) / 0.7f).coerceIn(0f, 1f)
            val iconDp = (16f * (sideDp.value / 56f)).roundToInt().coerceAtLeast(10)
            Box(
                modifier = Modifier
                    .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                    .size(sideDp)
                    .graphicsLayer { alpha = flyAlpha },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.14f
                            scaleY = 1.14f
                        }
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tone.color.copy(alpha = 0.30f),
                                    tone.color.copy(alpha = 0f)
                                )
                            ),
                            shape = CircleShape
                        )
                )
                SigilProgress(
                    progress = lit,
                    tone = tone,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = 360f * t }
                )
                Surface(
                    shape = CircleShape,
                    color = tint.copy(alpha = 0.32f),
                    modifier = Modifier.size(sideDp * (30f / 56f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        HabitIcon(iconName = habit.iconName, tint = tint, iconSize = iconDp)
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
