package com.reverigma.mementideplus.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_CANCELLED
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.data.model.HabitRecord
import com.reverigma.mementideplus.data.repo.ContractRepository
import com.reverigma.mementideplus.data.repo.EvidenceRepository
import com.reverigma.mementideplus.data.repo.HabitRepository
import com.reverigma.mementideplus.data.settings.AppSettings
import com.reverigma.mementideplus.util.DateUtils
import com.reverigma.mementideplus.widget.HabitWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlin.math.ceil

/** 非终态：还在进行中（冷静期/待确认/激活），一个习惯最多一个 */
private val ACTIVE_CONTRACT_STATUSES = setOf(CONTRACT_COOLING, CONTRACT_PENDING_CONFIRM, CONTRACT_ACTIVE)
/** 终态：已结束（成功/失败/取消），作为履历 */
private val TERMINAL_CONTRACT_STATUSES = setOf(CONTRACT_SUCCESS, CONTRACT_FAILED, CONTRACT_CANCELLED)

data class HabitItem(
    val habit: Habit,
    val doneToday: Boolean,
    val streak: Int,
    val totalDone: Int = 0,
    val thisWeekDone: Int = 0,
    /** 该习惯已打卡的日期集合（供契约补录对话框判断哪些天可撤回） */
    val doneDates: Set<String> = emptySet(),
    /** 该习惯当前的非终态契约（最多一个，null=无进行中契约） */
    val activeContract: Contract? = null,
    /** 该习惯的已结束契约履历（按 verdictAt 倒序，可为空） */
    val contractHistory: List<Contract> = emptyList()
)

data class HomeUiState(
    val items: List<HabitItem> = emptyList(),
    val dateLabel: String = "",
    val doneCount: Int = 0,
    val total: Int = 0
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repo: HabitRepository,
    private val contractRepo: ContractRepository,
    private val evidenceRepo: EvidenceRepository,
    private val appSettings: AppSettings
) : ViewModel() {

    /** 强制重算信号：跨天/回前台时触发，让日期标签与打卡状态按最新日期刷新 */
    private val refreshTick = MutableStateFlow(0L)

    /**
     * 响应式聚合：习惯表 + 全部打卡记录 + 全部契约（一次查询，消除逐习惯 N+1）。
     * 数据变更由 Room Flow 自动推送；跨天由 refreshTick 强制重算。
     * 契约按 linkedHabitId 分桶到对应习惯卡片（非终态→activeContract，终态→contractHistory）。
     */
    val uiState: StateFlow<HomeUiState> = combine(
        repo.habits(),
        repo.allRecords(),
        contractRepo.contracts(),
        refreshTick
    ) { habits, records, contracts, _ ->
        buildUiState(habits, records, contracts)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    /** 高级模式：卡片显示补录/编辑/删除按钮。 */
    val advancedMode: StateFlow<Boolean> = appSettings.advancedMode

    /** 点击卡片 emoji 弹出海报预览。 */
    val posterTap: StateFlow<Boolean> = appSettings.posterTap

    /** 卡片显示明细：每周目标、契约剩余天数等（默认关）。 */
    val cardDetail: StateFlow<Boolean> = appSettings.cardDetail

    /** 契约模式总开关：关闭后只保留打卡与记录，不再新建契约、不显示阵与仪式。 */
    val contractMode: StateFlow<Boolean> = appSettings.contractMode

    /** 回前台 / 切页 / 跨天时调用，强制按当前日期重算，并推进契约判定 */
    fun refresh() {
        refreshTick.value++
        viewModelScope.launch { contractRepo.refresh() }
    }

    private fun buildUiState(habits: List<Habit>, records: List<HabitRecord>, contracts: List<Contract>): HomeUiState {
        val today = DateUtils.todayStr()
        val mon = DateUtils.thisWeekMonday(today)
        val doneByHabit = records
            .filter { it.done }
            .groupBy { it.habitId }
            .mapValues { (_, rs) -> rs.map { it.date }.toSet() }
        val contractsByHabit = contracts.filter { it.linkedHabitId.isNotBlank() }.groupBy { it.linkedHabitId }
        val items = habits.map { h ->
            val doneDates = doneByHabit[h.id] ?: emptySet()
            val cs = contractsByHabit[h.id] ?: emptyList()
            HabitItem(
                habit = h,
                doneToday = today in doneDates,
                streak = DateUtils.currentStreak(doneDates, today),
                totalDone = doneDates.size,
                thisWeekDone = doneDates.count { it >= mon },
                doneDates = doneDates,
                activeContract = cs.firstOrNull { it.status in ACTIVE_CONTRACT_STATUSES },
                contractHistory = cs.filter { it.status in TERMINAL_CONTRACT_STATUSES }
            )
        }
        return HomeUiState(
            items = items,
            dateLabel = DateUtils.formatTodayLabel(),
            doneCount = items.count { it.doneToday },
            total = items.size
        )
    }

    // ---- 嘲讽 Toast 通道：取消契约后、或试图直接删除契约习惯时使用 ----
    private val _taunt = MutableStateFlow<String?>(null)
    val taunt: StateFlow<String?> = _taunt

    /** 触发一条提示（复用嘲讽 Toast 通道） */
    fun taunt(msg: String) { _taunt.value = msg }

    /**
     * 立契门槛：最近 7 天（含今天）的打卡数必须达到习惯的每周目标。
     * 习惯创建不足 7 天时，按「已过天数 / 7」折算应完成的次数，避免新习惯被永久锁死。
     * @return null = 可以升格；否则返回拦截理由
     */
    fun contractBlockReason(item: HabitItem): String? {
        val target = item.habit.targetPerWeek.coerceAtLeast(1)
        val elapsedDays = (((System.currentTimeMillis() - item.habit.createdAt) / 86_400_000L) + 1)
            .toInt().coerceIn(1, 7)
        val required = ceil(target * elapsedDays / 7.0).toInt().coerceIn(1, target)
        val since = LocalDate.parse(DateUtils.todayStr()).minusDays(6).toString()
        val recent = item.doneDates.count { it >= since }
        if (recent >= required) return null
        return "最近 7 天只打了 $recent 次，离立契门槛还差 ${required - recent} 次（每周目标 $target 次）。先证明你能做到，再来升级。"
    }

    /** 契约还在时点删除 → 不删，只嘲讽；必须先去取消契约降回普通习惯 */
    private fun deleteBlockedTaunt(status: String): String = when (status) {        CONTRACT_COOLING -> listOf(
            "删得挺快。可惜它在封印期——封印期不是删除期。先认输，降回普通习惯，再删。",
            "想绕过去？这个习惯正被契约钉着。封印期内删除无效，先去取消。"
        )
        CONTRACT_PENDING_CONFIRM -> listOf(
            "熬过 7 天，不能当没发生过。想删？先认输，把它降回普通习惯。",
            "契约还在，删除键就装死。先取消，再删。"
        )
        else -> listOf(
            "进行中的契约不吃删除这一套。要退出请走：认输 → 降回普通习惯 → 再删。",
            "删不掉的。它现在是契约，不是习惯。先取消，再说。"
        )
    }.random()

    private fun coolingTaunt(times: Int): String {
        val pool = when {
            times <= 1 -> listOf(
                "这就反悔了？押金一分没动，你也没损失——只是又少了一次。",
                "7 天都没扛过，下次别写「每天」，写「偶尔」吧。"
            )
            times <= 3 -> listOf(
                "这已经是第 $times 次在封印期反悔了。封印期对你来说不是冷静，是撤退倒计时。",
                "第 $times 次。7 天的封印还没走完，你的决心先到期了。"
            )
            else -> listOf(
                "第 $times 次在封印期就跑。你不缺冷静，你缺的是别点「升级为契约」。",
                "第 $times 次了。这个入口对你来说像试衣间——进去照一眼，然后空手出来。"
            )
        }
        return pool.random()
    }

    private fun afterCoolingTaunt(times: Int): String {
        val pool = when {
            times <= 1 -> listOf(
                "熬过了 7 天，然后在按下开始键之前逃了。\n你不是没时间，你只是不想被自己盯着。",
                "七天的封印，冷静地得出了「算了」。\n犹豫本身就是答案，只是你不爱听。"
            )
            times <= 3 -> listOf(
                "第 $times 次熬完封印再放弃。\n你不是在犹豫，你是在给自己排练「算了」。",
                "第 $times 次了。你把最难的部分（等）做完了，然后把意义也等没了。"
            )
            else -> listOf(
                "第 $times 次了。七天又七天，你把「想过」当成了「做过」。\n这次要么别开始，要么别再点进来。",
                "第 $times 次在起点前转身。\n押金一次没扣，你一次也没赢自己。"
            )
        }
        return pool.random()
    }

    // ---- 契约操作：委托 contractRepo/evidenceRepo，完成后刷新 + 刷 widget ----

    /** 二次确认：冷静期结束后用户主动"确认开始" → 激活（冻结押金） */
    fun activateContract(id: String) {
        viewModelScope.launch {
            contractRepo.activate(id)
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** 冷静期内取消 / 待二次确认时放弃 → 退回押金，成功后给一句（或两句）嘲讽 */
    fun cancelContract(id: String, wasCooling: Boolean) {
        viewModelScope.launch {
            val ok = contractRepo.cancel(id)
            if (ok) {
                // 统计已包含刚取消的这一次，次数越多话越狠
                val stats = contractRepo.cancelStats()
                _taunt.value = if (wasCooling) {
                    coolingTaunt(stats.inCooling)
                } else {
                    afterCoolingTaunt(stats.afterCooling)
                }
            }
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** Toast 一次性消费 */
    fun consumeTaunt() {
        _taunt.value = null
    }

    /** 进行中契约主动认输 → 立即判负捐款 */
    fun surrenderContract(id: String) {
        viewModelScope.launch {
            contractRepo.surrender(id)
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /**
     * 抹去一道旧伤：消耗 1 次黄金契约（一次成功履历），永久减少一道伤痕，不可撤销。
     * 账本记在习惯的 forgivenScars 上：伤痕 = 失败数 − forgiven，可用黄金契约 = 成功数 − forgiven。
     */
    fun cleanseScar(item: HabitItem) {
        viewModelScope.launch {
            val forgiven = item.habit.forgivenScars.coerceAtLeast(0)
            val scars = item.contractHistory.count { it.status == CONTRACT_FAILED } - forgiven
            val gold = item.contractHistory.count { it.status == CONTRACT_SUCCESS } - forgiven
            if (scars <= 0) {
                _taunt.value = "这枚阵上没有可抹去的伤痕。"
                return@launch
            }
            if (gold <= 0) {
                _taunt.value = "没有可用的黄金契约。先赢下一张，再来赎回旧伤。"
                return@launch
            }
            repo.updateHabit(item.habit.copy(forgivenScars = forgiven + 1))
            _taunt.value = "旧伤抹去一道。剩下的疤会替你记住代价。"
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** 契约今日打卡：图+文+或空；同时给关联习惯写打卡记录，刷新 widget */
    fun submitContractCheckin(contractId: String, photoPath: String, note: String) {
        viewModelScope.launch {
            evidenceRepo.submit(contractId, photoPath, note)
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** 卡片上的契约打卡勾选：已打卡则撤销，否则直接打勾（等价于无图无备注的打卡） */
    fun toggleContractCheckin(contractId: String) {
        viewModelScope.launch {
            if (evidenceRepo.hasToday(contractId)) evidenceRepo.undoToday(contractId)
            else evidenceRepo.submit(contractId)
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    fun toggleToday(habit: Habit) {
        viewModelScope.launch {
            val today = DateUtils.todayStr()
            val done = repo.isDone(habit.id, today)
            repo.setDone(habit.id, today, !done)
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** 补录 / 撤销某一天的打卡；可指定打卡时间（epoch millis） */
    fun setDoneForDate(habitId: String, date: String, done: Boolean, timestamp: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            val active = contractRepo.activeForHabit(habitId)
            if (active != null) {
                // 契约只许往回撤，不许往前补：否则「严格」就成了摆设。
                if (done) {
                    _taunt.value = "契约不接受补录。漏掉的那天就是漏掉了——这才是契约。"
                    return@launch
                }
                if (date >= DateUtils.todayStr()) {
                    _taunt.value = "今天还没过完，撤销请直接点卡片。契约不接受提前改写。"
                    return@launch
                }
                evidenceRepo.undo(active.id, date)
            }
            repo.setDone(habitId, date, done, timestamp)
            refresh()
        }
    }

    fun addHabit(name: String, iconName: String, colorInt: Int, targetPerWeek: Int, imagePath: String = "") {
        viewModelScope.launch {
            val all = repo.habits().first()
            val nextOrder = (all.maxOfOrNull { it.sortOrder } ?: -1) + 1
            repo.addHabit(
                Habit(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    emoji = "",
                    iconName = iconName,
                    imagePath = imagePath,
                    colorInt = colorInt,
                    targetPerWeek = targetPerWeek,
                    sortOrder = nextOrder
                )
            )
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** 上移一个位置（sortOrder 交换） */
    fun moveHabitUp(habit: Habit) {
        viewModelScope.launch {
            val all = repo.habits().first().sortedBy { it.sortOrder }
            val idx = all.indexOfFirst { it.id == habit.id }
            if (idx <= 0) return@launch
            val prev = all[idx - 1]
            repo.updateHabit(habit.copy(sortOrder = prev.sortOrder))
            repo.updateHabit(prev.copy(sortOrder = habit.sortOrder))
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** 下移一个位置（sortOrder 交换） */
    fun moveHabitDown(habit: Habit) {
        viewModelScope.launch {
            val all = repo.habits().first().sortedBy { it.sortOrder }
            val idx = all.indexOfFirst { it.id == habit.id }
            if (idx < 0 || idx >= all.size - 1) return@launch
            val next = all[idx + 1]
            repo.updateHabit(habit.copy(sortOrder = next.sortOrder))
            repo.updateHabit(next.copy(sortOrder = habit.sortOrder))
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** 置顶：排到最前 */
    fun moveHabitToTop(habit: Habit) {
        viewModelScope.launch {
            val all = repo.habits().first().sortedBy { it.sortOrder }
            val minOrder = all.minOfOrNull { it.sortOrder } ?: 0
            repo.updateHabit(habit.copy(sortOrder = minOrder - 1))
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** 编辑习惯：保留 id 与打卡记录，仅更新展示属性 */
    fun updateHabit(habit: Habit, name: String, iconName: String, colorInt: Int, targetPerWeek: Int, imagePath: String = "") {
        viewModelScope.launch {
            // 契约期间每周次数锁定：不允许通过编辑习惯绕过契约要求
            val locked = contractRepo.activeForHabit(habit.id) != null
            repo.updateHabit(
                habit.copy(
                    name = name,
                    emoji = "",
                    iconName = iconName,
                    imagePath = imagePath,
                    colorInt = colorInt,
                    targetPerWeek = if (locked) habit.targetPerWeek else targetPerWeek
                )
            )
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }

    /** 删除习惯：若还挂着未结束的契约则拒绝（高级模式也不行），并嘲讽一句 */
    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            val active = contractRepo.activeForHabit(habit.id)
            if (active != null) {
                _taunt.value = deleteBlockedTaunt(active.status)
                return@launch
            }
            repo.deleteHabit(habit)
            refresh()
            HabitWidgetProvider.updateAll(appContext)
        }
    }
}
