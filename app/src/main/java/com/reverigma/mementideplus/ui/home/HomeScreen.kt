package com.reverigma.mementideplus.ui.home

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.ui.components.DockClearance
import com.reverigma.mementideplus.ui.components.OnResumeRefresh
import com.reverigma.mementideplus.ui.home.components.EmptyHabits
import com.reverigma.mementideplus.ui.home.components.HabitCard
import com.reverigma.mementideplus.ui.home.components.HabitPosterPreview
import com.reverigma.mementideplus.ui.home.components.TodayProgress
import com.reverigma.mementideplus.ui.home.components.cardSigil
import com.reverigma.mementideplus.ui.home.dialogs.BackfillDateDialog
import com.reverigma.mementideplus.ui.home.dialogs.ContractHistoryDialog
import com.reverigma.mementideplus.ui.home.dialogs.ContractPaperSheet
import com.reverigma.mementideplus.ui.home.dialogs.SurrenderContractDialog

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
    val cardDetail by viewModel.cardDetail.collectAsState()
    val contractMode by viewModel.contractMode.collectAsState()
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
        contentPadding = PaddingValues(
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
                    contractMode = contractMode,
                    showDetail = cardDetail,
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
                    onCancelContract = { surrenderFor = item },
                    onStartContractForHabit = {
                        val reason = viewModel.contractBlockReason(item)
                        if (reason != null) viewModel.taunt(reason)
                        else onStartContractForHabit(item.habit.id, item.habit.name)
                    },
                    onOpenContract = { card ->
                        paperOriginCard = card
                        contractSheetFor = item
                    }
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
                contractMode = contractMode,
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
                    // 不关纸：让印落下去之后，契文在眼前一行行浮出来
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
    val poster = habitPoster
    if (poster != null) {
        HabitPosterPreview(posterItem = poster, onDismiss = { habitPoster = null })
    }
}
