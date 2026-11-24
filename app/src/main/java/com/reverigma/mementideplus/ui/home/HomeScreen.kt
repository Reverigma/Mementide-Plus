package com.reverigma.mementideplus.ui.home

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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
import com.reverigma.mementideplus.ui.components.ActionButton
import com.reverigma.mementideplus.ui.components.DockClearance
import com.reverigma.mementideplus.ui.components.AppCard
import com.reverigma.mementideplus.ui.components.HabitIcon
import com.reverigma.mementideplus.ui.components.OnResumeRefresh
import com.reverigma.mementideplus.ui.components.PosterDialog
import com.reverigma.mementideplus.ui.components.SigilProgress
import com.reverigma.mementideplus.ui.components.SigilTone
import com.reverigma.mementideplus.ui.components.displayColor
import com.reverigma.mementideplus.ui.home.dialogs.BackfillDateDialog
import com.reverigma.mementideplus.ui.home.dialogs.ContractPaperSheet
import com.reverigma.mementideplus.ui.home.dialogs.SurrenderContractDialog
import com.reverigma.mementideplus.util.AchievementCardGenerator
import com.reverigma.mementideplus.util.AchievementShare
import com.reverigma.mementideplus.util.CertificateGenerator
import com.reverigma.mementideplus.util.DateUtils
import com.reverigma.mementideplus.util.ImageStore
import com.reverigma.mementideplus.util.rememberMaterialIconBitmap
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    modifier: Modifier = Modifier,
    onAddHabit: () -> Unit = {},
    onAddContract: () -> Unit = {},
    onStartContractForHabit: (habitId: String, name: String) -> Unit = { _, _ -> },
    onSubmitEvidence: (contractId: String) -> Unit = {},
    onContractPaperChange: (Boolean) -> Unit = {},
    /** 功能引导进行中：第一张卡片把位置报给外层，用于挖空高亮。 */
    guideActive: Boolean = false,
    onGuideCardBounds: (Rect?) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val advancedMode by viewModel.advancedMode.collectAsState()
    val posterTap by viewModel.posterTap.collectAsState()
    var habitToBackfill by remember { mutableStateOf<Habit?>(null) }
    var habitToEdit by remember { mutableStateOf<Habit?>(null) }
    // 编辑时是否锁定每周次数：有进行中/冷静期/待确认契约则锁，防止绕过契约要求
    var editTargetLocked by remember { mutableStateOf(false) }
    var habitToDelete by remember { mutableStateOf<Habit?>(null) }
    var habitPoster by remember { mutableStateOf<HabitItem?>(null) }
    var contractSheetFor by remember { mutableStateOf<HabitItem?>(null) }
    // 契约纸的展开原点：卡片矩形 + 头像魔法阵矩形（窗口坐标）
    var paperOriginCard by remember { mutableStateOf<Rect?>(null) }

    // 契约纸展开时通知外层收起 Dock/FAB（它们在 NavHost 之上，会浮在纸上）
    LaunchedEffect(contractSheetFor) {
        onContractPaperChange(contractSheetFor != null)
    }
    var surrenderFor by remember { mutableStateOf<HabitItem?>(null) }
    var historyFor by remember { mutableStateOf<HabitItem?>(null) }

    // 回前台/跨天时按最新日期刷新（今天/周一起点变化）
    OnResumeRefresh(onResume = viewModel::refresh)

    // 引导进行中且没有卡片：告诉外层没有可高亮的卡片（改指 FAB）
    LaunchedEffect(guideActive, state.items.isEmpty()) {
        if (guideActive && state.items.isEmpty()) onGuideCardBounds(null)
    }

    // 取消/放弃契约成功后的嘲讽，一次性 Toast
    val taunt by viewModel.taunt.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(taunt) {
        taunt?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.consumeTaunt()
        }
    }

    // 列表：标题在内容流内（不占额外区域、不遮挡），底部给悬浮 Dock 留出可视空间
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp, end = 20.dp, top = 16.dp, bottom = DockClearance
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
            item {
                Text(
                    "今日",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    state.dateLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                if (state.total > 0) {
                    TodayProgress(state.doneCount, state.total)
                }
            }

            if (state.items.isEmpty()) {
                item { EmptyHabits(onAdd = onAddHabit) }
            } else {
                itemsIndexed(state.items, key = { _, it -> it.habit.id }) { index, item ->
                    HabitCard(
                        item = item,
                        modifier = if (guideActive && index == 0) {
                            Modifier.onGloballyPositioned { onGuideCardBounds(it.boundsInRoot()) }
                        } else Modifier,
                        showAdvanced = advancedMode,
                        posterEnabled = posterTap,
                        contractReady = viewModel.contractBlockReason(item) == null,
                        onPoster = { habitPoster = item },
                        onToggle = {
                            val c = item.activeContract
                            if (c != null && c.status == CONTRACT_ACTIVE) {
                                viewModel.toggleContractCheckin(c.id)
                            } else {
                                viewModel.toggleToday(item.habit)
                            }
                        },
                        onBackfill = { habitToBackfill = item.habit },
                        onEdit = {
                            habitToEdit = item.habit
                            editTargetLocked = item.activeContract != null
                        },
                        onDelete = { habitToDelete = item.habit },
                        onActivateContract = { viewModel.activateContract(item.activeContract?.id.orEmpty()) },
                        onCancelContract = { surrenderFor = item },
                        onSubmitEvidence = { item.activeContract?.let { onSubmitEvidence(it.id) } },
                        onStartContractForHabit = {
                            val reason = viewModel.contractBlockReason(item)
                            if (reason != null) viewModel.taunt(reason)
                            else onStartContractForHabit(item.habit.id, item.habit.name)
                        },
                        onOpenContract = { card ->
                            paperOriginCard = card
                            contractSheetFor = item
                        },
                        onHistory = { historyFor = item }
                    )
                }
            }
        }

    if (habitToEdit != null) {
        AddHabitDialog(
            initial = habitToEdit,
            targetLocked = editTargetLocked,
            onDismiss = { habitToEdit = null },
            onConfirm = { name, iconName, color, target, imagePath ->
                viewModel.updateHabit(habitToEdit!!, name, iconName, color, target, imagePath)
                habitToEdit = null
            }
        )
    }

    if (habitToBackfill != null) {
        BackfillDateDialog(
            habit = habitToBackfill!!,
            contractActive = state.items.firstOrNull { it.habit.id == habitToBackfill!!.id }?.activeContract != null,
            doneDates = state.items.firstOrNull { it.habit.id == habitToBackfill!!.id }?.doneDates ?: emptySet(),
            onDismiss = { habitToBackfill = null },
            onConfirm = { date, done, timestamp ->
                viewModel.setDoneForDate(habitToBackfill!!.id, date, done, timestamp)
                habitToBackfill = null
            }
        )
    }

    if (habitToDelete != null) {
        AlertDialog(
            onDismissRequest = { habitToDelete = null },
            title = { Text("删除习惯") },
            text = { Text("确定删除「${habitToDelete!!.name}」？相关打卡记录也会一并删除。") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteHabit(habitToDelete!!); habitToDelete = null }
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { habitToDelete = null }) { Text("取消") } }
        )
    }

    // 长按已立契的卡片 → 契约纸
    // 手势闭包可能持有打卡前的旧快照，这里按 id 从最新 state 取一次，纸面才不会显示过期铭文
    val sheetItem = contractSheetFor?.let { chosen ->
        state.items.firstOrNull { it.habit.id == chosen.habit.id }
    }
    if (sheetItem != null) {
        val item = sheetItem
        val c = item.activeContract
        if (c != null) {
            val look = cardSigil(item, System.currentTimeMillis())
            ContractPaperSheet(
                habit = item.habit,
                contract = c,
                doneDates = item.doneDates,
                tone = look.tone,
                ghost = look.ghost,
                scars = look.scars,
                goldAvailable = look.goldAvailable,
                sigilValue = look.progress,
                originCard = paperOriginCard,
                onDismiss = { contractSheetFor = null },
                onSubmitEvidence = {
                    contractSheetFor = null
                    onSubmitEvidence(c.id)
                },
                onCancel = {
                    contractSheetFor = null
                    surrenderFor = item
                },
                onHistory = {
                    contractSheetFor = null
                    historyFor = item
                },
                onConfirm = {
                    contractSheetFor = null
                    viewModel.activateContract(c.id)
                },
                onCleanse = { viewModel.cleanseScar(item) }
            )
        } else {
            contractSheetFor = null
        }
    }

    // 认输：待确认=撤销、冷静期=退押金记一笔、进行中=押金捐出；三者共用一个入口
    surrenderFor?.let { item ->
        val c = item.activeContract
        if (c != null) {
            SurrenderContractDialog(
                habitName = item.habit.name,
                status = c.status,
                depositAmount = c.depositAmount,
                onDismiss = { surrenderFor = null },
                onConfirm = {
                    surrenderFor = null
                    if (c.status == CONTRACT_ACTIVE) {
                        viewModel.surrenderContract(c.id)
                    } else {
                        viewModel.cancelContract(id = c.id, wasCooling = c.status == CONTRACT_COOLING)
                    }
                }
            )
        } else {
            surrenderFor = null
        }
    }

    // 契约履历
    historyFor?.let { item ->
        ContractHistoryDialog(item = item, onDismiss = { historyFor = null })
    }

    // 打卡成就海报预览
    if (habitPoster != null) {
        val posterItem = habitPoster!!
        val iconBmp = rememberMaterialIconBitmap(
            iconName = posterItem.habit.iconName.ifBlank { "star" },
            sizeDp = 280,
            tint = Color(posterItem.habit.colorInt)
        )
        // key 需含海报展示字段：改名称/图标/颜色/背景图后海报要随之更新
        val bmp = remember(
            posterItem.habit.id,
            posterItem.doneToday,
            posterItem.streak,
            posterItem.totalDone,
            posterItem.thisWeekDone,
            posterItem.habit.name,
            posterItem.habit.iconName,
            posterItem.habit.colorInt,
            posterItem.habit.imagePath
        ) {
            val bg = posterItem.habit.imagePath.ifBlank { null }?.let { ImageStore.decodeScaled(it) }
            AchievementCardGenerator.generate(
                posterItem.habit,
                posterItem.streak,
                posterItem.totalDone,
                posterItem.thisWeekDone,
                iconBmp,
                bg
            )
        }
        val ctx = LocalContext.current
        PosterDialog(
            bitmap = bmp,
            onShare = {
                AchievementShare.shareBitmap(
                    ctx, bmp,
                    "我在 Mementide Plus 连续打卡 ${posterItem.streak} 天（${posterItem.habit.name}）💪"
                )
                habitPoster = null
            },
            onDismiss = { habitPoster = null }
        )
    }
}

@Composable
private fun TodayProgress(done: Int, total: Int) {
    val fraction = if (total > 0) done.toFloat() / total else 0f
    // 圆环圆弧增长 + 数字滚动
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(600),
        label = "progress"
    )
    val animatedDone by animateIntAsState(
        targetValue = done,
        animationSpec = tween(600),
        label = "done"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { 1f },
                modifier = Modifier.size(52.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeWidth = 5.dp,
                strokeCap = StrokeCap.Round,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
            CircularProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier.size(52.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 5.dp,
                strokeCap = StrokeCap.Round,
                trackColor = Color.Transparent
            )
            Text(
                "$animatedDone/$total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                if (done == total) "全部完成" else "已完成 $done / $total",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                when {
                    done == 0 -> "今天还没有打卡哦"
                    done < total -> "继续加油，坚持就是胜利"
                    else -> "太棒了，今天全部达标"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyHabits(onAdd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.TaskAlt,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "还没有习惯",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "添加第一个习惯，开启每天的打卡之旅",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        ActionButton(onClick = onAdd, text = "添加习惯")
    }
}

@Composable
private fun HabitCard(
    item: HabitItem,
    modifier: Modifier = Modifier,
    showAdvanced: Boolean,
    posterEnabled: Boolean,
    /** 最近 7 天是否已达到立契门槛：长按外缘用淡金提示「够格立契」 */
    contractReady: Boolean,
    onPoster: () -> Unit,
    onToggle: () -> Unit,
    onBackfill: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onActivateContract: () -> Unit,
    onCancelContract: () -> Unit,
    onSubmitEvidence: () -> Unit,
    onStartContractForHabit: () -> Unit,
    onOpenContract: (Rect) -> Unit,
    onHistory: () -> Unit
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
    var lastDone by remember { mutableStateOf(item.doneToday) }
    // 契约打卡的「点亮脉冲」：阵法转一圈 + 冲击波 + 火星 + 卡片描边闪一下
    val sigilBurst = remember { Animatable(0f) }
    val sigilSpin = remember { Animatable(0f) }
    // 冲击波方向：打卡=向外，取消打卡=向内坍缩
    var burstReverse by remember { mutableStateOf(false) }
    // 头像上那枚阵 = 状态凭证，不是装饰（规则见文件末尾的 cardSigil）。
    // 有未结束契约时每分钟重算一次，让封印期的阵影随时间推进。
    var sigilNow by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeContract?.id) {
        while (activeContract != null) {
            kotlinx.coroutines.delay(60_000)
            sigilNow = System.currentTimeMillis()
        }
    }
    val sigil = cardSigil(item, sigilNow)
    val liveContract = activeContract?.takeIf { it.status == CONTRACT_ACTIVE }
    val ringProgress = sigil.progress
    val ringTone = sigil.tone
    val ghostRing = sigil.ghost
    val showRing = sigil.show
    val scars = sigil.scars
    val effectColor = ringTone.displayColor(ghostRing)
    // 长按外缘：颜色取阵色；没有阵时，够格立契用淡金，否则用墨线
    val edgeInk = MaterialTheme.colorScheme.onSurfaceVariant
    val edgeColor = when {
        showRing -> effectColor
        contractReady -> SigilTone.GOLD.color
        else -> edgeInk
    }
    val edgeWeight = when {
        !showRing && contractReady -> 0.55f
        !showRing -> 0.5f
        ghostRing -> 0.5f
        else -> 1f
    }
    LaunchedEffect(item.doneToday) {
        if (item.doneToday && !lastDone) {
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
                    burstReverse = false
                    sigilBurst.snapTo(0f)
                    sigilBurst.animateTo(1f, tween(620, easing = LinearEasing))
                }
            } else {
                popScale.snapTo(1f)
                popScale.animateTo(1.25f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh))
                popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            }
        } else if (!item.doneToday && lastDone) {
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
                    burstReverse = true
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
        lastDone = item.doneToday
    }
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
                    onTap = { onToggle() },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch { holdProgress.snapTo(0f) }
                        if (activeContract == null) onStartContractForHabit()
                        else onOpenContract(cardRect)
                    }
                )
            }
            .drawWithContent {
                drawContent()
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
            Box {
                // 有进行中的契约 → 显示进度环；否则显示最近一次契约的结果环（成功金/失败红）
                if (!showRing) {
                    Surface(
                        shape = CircleShape,
                        color = tint.copy(alpha = 0.20f),
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer { scaleX = popScale.value; scaleY = popScale.value }
                            .then(
                                if (posterEnabled) {
                                    Modifier.clickable(onClick = onPoster)
                                } else Modifier
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HabitIcon(
                                iconName = h.iconName,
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
                            .graphicsLayer { scaleX = popScale.value; scaleY = popScale.value }
                            .drawBehind {
                                // 打卡：柔光 + 冲击波 + 八向火星；取消打卡：同样的元素反向收回
                                val t = sigilBurst.value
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
                                                ),                                                Color.Transparent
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
                            glow = liveContract != null || ringTone == SigilTone.GOLD,
                            scars = scars,
                            ghost = ghostRing,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = 360f * sigilSpin.value }
                        )
                        Surface(
                            shape = CircleShape,
                            color = tint.copy(alpha = 0.32f),
                            modifier = Modifier
                                .size(30.dp)
                                .then(
                                    if (posterEnabled) {
                                        Modifier.clickable(onClick = onPoster)
                                    } else Modifier
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                HabitIcon(
                                    iconName = h.iconName,
                                    tint = tint,
                                    iconSize = 16
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    h.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.doneToday) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.doneToday) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.streak > 0) {
                        Text(
                            "连续 ${item.streak} 天",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Text(
                        "每周 ${h.targetPerWeek} 次",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                    // 契约勋章：每次结束留一枚，成功金色、失败/认输红色，永久累积
                    // 勋章只记录真结果：金色履约 / 红色真损失；冷静期撤回不留勋章
                    val successes = item.contractHistory.filter { it.status == CONTRACT_SUCCESS }
                    // 被抹去的伤痕也从业履里撤掉（从最旧的一笔失败开始）
                    val failures = item.contractHistory
                        .filter { it.status == CONTRACT_FAILED }
                        .sortedBy { it.verdictAt }
                        .drop(item.habit.forgivenScars.coerceAtLeast(0))
                    val medals = (successes + failures).sortedBy { it.verdictAt }
                    if (medals.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            medals.takeLast(3).forEach { m ->
                                SigilProgress(
                                    progress = 1f,
                                    tone = if (m.status == CONTRACT_SUCCESS) SigilTone.GOLD else SigilTone.RED,
                                    modifier = Modifier.size(20.dp),
                                    glow = false
                                )
                            }
                            if (medals.size > 3) {
                                Text(
                                    "+${medals.size - 3}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (activeContract != null) {
                    val c = activeContract
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when (c.status) {
                                CONTRACT_COOLING -> "封印中 · 剩 ${((c.coolEndAt - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0)} 天"
                                CONTRACT_PENDING_CONFIRM -> "待二次确认"
                                CONTRACT_ACTIVE -> "契约中 · 剩 ${ContractEngine.daysLeft(c, System.currentTimeMillis())} 天"
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (c.status == CONTRACT_PENDING_CONFIRM) {
                                MaterialTheme.colorScheme.error
                            } else {
                                effectColor
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            // 等待二次确认时才放按钮；其余状态右侧不再有任何勾选/对勾标记
            if (activeContract?.status == CONTRACT_PENDING_CONFIRM) {
                ActionButton(
                    onClick = onActivateContract,
                    text = "确认开始契约",
                    icon = null
                )
            }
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

/** 契约履历：撤回次数记账 + 每份契约结局 + 未达标时的捐款证书 */
@Composable
private fun ContractHistoryDialog(item: HabitItem, onDismiss: () -> Unit) {
    var certText by remember { mutableStateOf<String?>(null) }
    // 撤回次数：取消时刻早于冷静期结束 = 冷静期内撤回；否则 = 熬过冷静期后放弃
    val coolingWithdraws = item.contractHistory.count {
        it.status == CONTRACT_CANCELLED && it.verdictAt > 0 && it.verdictAt < it.coolEndAt
    }
    val lateWithdraws = item.contractHistory.count {
        it.status == CONTRACT_CANCELLED && it.verdictAt > 0 && it.verdictAt >= it.coolEndAt
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("契约履历") },
        text = {
            Column {
                if (coolingWithdraws + lateWithdraws > 0) {
                    Text(
                        "累计撤回：封印期内 $coolingWithdraws 次 · 到期后 $lateWithdraws 次",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(8.dp))
                }
                item.contractHistory.forEach { c ->
                    val verdict = if (c.verdictAt > 0) " · ${DateUtils.fromEpochMillis(c.verdictAt)}" else ""
                    Text(
                        "${c.name} · ${contractStatusLabel(c.status)} · 押金 ${c.depositAmount} 元$verdict",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (c.status == CONTRACT_FAILED) {
                        TextButton(
                            onClick = { certText = CertificateGenerator.certificateText(c, c.decidedCharityId, c.verdictAt) }
                        ) { Text("查看捐款证书") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )

    // 捐款证书弹窗
    if (certText != null) {
        AlertDialog(
            onDismissRequest = { certText = null },
            title = { Text("捐款证书") },
            text = { Text(certText!!) },
            confirmButton = { TextButton(onClick = { certText = null }) { Text("关闭") } }
        )
    }
}

private fun contractStatusLabel(s: String): String = when (s) {
    CONTRACT_ACTIVE -> "进行中"
    CONTRACT_SUCCESS -> "已达成"
    CONTRACT_FAILED -> "未达成"
    CONTRACT_CANCELLED -> "已取消"
    CONTRACT_PENDING_CONFIRM -> "待二次确认"
    else -> "封印中"
}

/** 卡片头像上那枚阵的样子：卡片和契约纸共用同一份判定，保证开纸时颜色不跳。 */
private data class CardSigil(
    val show: Boolean,
    val tone: SigilTone,
    val progress: Float,
    val ghost: Boolean,
    /** 永久伤痕（失败数 − 已抹去数） */
    val scars: Int,
    /** 还能用来抹伤痕的黄金契约次数（成功数 − 已抹去数） */
    val goldAvailable: Int
)

private const val SIGIL_DAY_MS = 86_400_000L
private const val SIGIL_SCAR_FRESH_MS = 14L * SIGIL_DAY_MS
private const val SIGIL_EMBER_MS = 90L * SIGIL_DAY_MS

/**
 * 阵火 + 伤疤模型：
 * - 颜色只看「最近一次真结果」：成功→金；失败 14 天内→新伤红；失败 90 天内→余烬；更久→灰烬。
 * - 蓝色只属于进行中的契约，不再用来表示「打平」或「愈合」。
 * - 伤痕永久留在阵上，只能靠消耗黄金契约主动抹去。
 */
private fun cardSigil(item: HabitItem, now: Long): CardSigil {
    val contract = item.activeContract
    val live = contract?.takeIf { it.status == CONTRACT_ACTIVE }
    val results = item.contractHistory.filter {
        it.status == CONTRACT_SUCCESS || it.status == CONTRACT_FAILED
    }
    val goldCount = results.count { it.status == CONTRACT_SUCCESS }
    val failCount = results.size - goldCount
    val forgiven = item.habit.forgivenScars.coerceAtLeast(0)
    val scars = (failCount - forgiven).coerceAtLeast(0)
    val goldAvailable = (goldCount - forgiven).coerceAtLeast(0)

    val last = results.maxByOrNull { it.verdictAt }
    val sinceLast = if (last != null) (now - last.verdictAt).coerceAtLeast(0L) else Long.MAX_VALUE
    val historyTone = when {
        last == null -> null
        last.status == CONTRACT_SUCCESS && sinceLast <= SIGIL_EMBER_MS -> SigilTone.GOLD
        last.status == CONTRACT_FAILED && sinceLast <= SIGIL_SCAR_FRESH_MS -> SigilTone.RED
        last.status == CONTRACT_FAILED && sinceLast <= SIGIL_EMBER_MS -> SigilTone.EMBER
        else -> SigilTone.ASH
    }
    // 进度：进行中按打卡推进；已有履历时整枚保持满格（履历不因新契约封印而熄灭），
    // 没有任何履历的阵影才按封印倒计时点亮。
    val progress = when {
        live != null -> ContractEngine.sigilProgress(live, item.doneDates, now)
        historyTone != null -> 1f
        contract != null -> ContractEngine.sigilProgress(contract, item.doneDates, now)
        else -> 1f
    }
    val tone = when {
        live != null && progress >= 0.999f -> SigilTone.GOLD
        live != null -> SigilTone.SEAL
        else -> historyTone ?: SigilTone.SEAL
    }
    // 阵影：只属于尚未结束的契约（封印期/待确认）。取消或结束后立刻收走
    val ghost = live == null && contract != null && historyTone == null
    return CardSigil(
        show = live != null || historyTone != null || ghost,
        tone = tone,
        progress = progress,
        ghost = ghost,
        scars = scars,
        goldAvailable = goldAvailable
    )
}


