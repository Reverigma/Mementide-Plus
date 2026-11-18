package com.reverigma.mementideplus.ui.contract

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reverigma.mementideplus.data.model.CHARITY_POOL
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.Charity
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.DEFAULT_MIN_WEEKLY_SUBMITS
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.data.repo.ContractRepository
import com.reverigma.mementideplus.data.repo.FailureRateRepository
import com.reverigma.mementideplus.data.repo.FailureRateResult
import com.reverigma.mementideplus.data.repo.HabitRepository
import com.reverigma.mementideplus.widget.HabitWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** 契约创建步骤：GOAL → DEPOSIT → CHARITY → AGREE → DONE */
enum class ContractStep {
    GOAL, DEPOSIT, CHARITY, AGREE, DONE
}

data class ContractDraft(
    val step: ContractStep = ContractStep.GOAL,
    val name: String = "",                     // 用户自定义契约名称（mode b 下预填且锁定）
    val linkedHabitId: String = "",            // mode b 注入的已有习惯 id（空=mode a，需创建新习惯）
    val nameLocked: Boolean = false,           // mode b 时名称只读
    val minWeeklySubmits: Int = DEFAULT_MIN_WEEKLY_SUBMITS,  // 每周最低打卡次数
    val minWeeklyFloor: Int = 1,               // 升格时不能低于原习惯的每周目标
    val periodDays: Int = 30,
    val depositAmount: Int = 100,
    val charities: List<Charity> = emptyList(),
    val agreed: Boolean = false,
    val contractId: String? = null
)

@HiltViewModel
class ContractViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repo: ContractRepository,
    private val failureRepo: FailureRateRepository,
    private val habitRepo: HabitRepository
) : ViewModel() {

    private val _draft = MutableStateFlow(ContractDraft())
    val draft: StateFlow<ContractDraft> = _draft

    /** 最近 30 天打卡算出的失败率（null = 数据不足） */
    private val _failureRate = MutableStateFlow<FailureRateResult?>(null)
    val failureRate: StateFlow<FailureRateResult?> = _failureRate

    fun setName(v: String) { _draft.value = _draft.value.copy(name = v) }
    fun setMinWeekly(n: Int) {
        val d = _draft.value
        _draft.value = d.copy(minWeeklySubmits = n.coerceIn(d.minWeeklyFloor, 7))
    }
    fun setAmount(amount: Int) { _draft.value = _draft.value.copy(depositAmount = amount.coerceIn(1, 100_000)) }
    fun setAgreed(a: Boolean) { _draft.value = _draft.value.copy(agreed = a) }

    /** 加载最近 30 天打卡数据，仅用于创建页底部的激励/警醒提示 */
    fun loadInit() {
        viewModelScope.launch {
            _failureRate.value = failureRepo.recent(30)
        }
    }

    /**
     * mode b 入口：从已有习惯升级为契约。预填名称并锁定，绑定 habitId。
     * 由导航参数传入，ContractScreen 在 LaunchedEffect 里调用。
     */
    fun startWithHabit(habitId: String, name: String) {
        if (habitId.isBlank()) return
        viewModelScope.launch {
            // 契约的每周次数只能等于或高于原习惯目标，不能更低
            val floor = habitRepo.habits().first()
                .find { it.id == habitId }?.targetPerWeek?.coerceIn(1, 7) ?: 1
            val d = _draft.value
            _draft.value = d.copy(
                linkedHabitId = habitId,
                name = name,
                nameLocked = true,
                minWeeklyFloor = floor,
                minWeeklySubmits = d.minWeeklySubmits.coerceIn(floor, 7)
            )
        }
    }

    /** 进入公益机构步骤：从池中随机抽2个 */
    fun toCharityStep() {
        _draft.value = _draft.value.copy(step = ContractStep.CHARITY, charities = CHARITY_POOL.shuffled().take(2))
    }

    fun next() {
        val cur = _draft.value.step
        _draft.value = _draft.value.copy(step = when (cur) {
            ContractStep.GOAL -> ContractStep.DEPOSIT
            ContractStep.DEPOSIT -> { toCharityStep(); return }
            ContractStep.CHARITY -> ContractStep.AGREE
            ContractStep.AGREE -> ContractStep.DONE
            ContractStep.DONE -> ContractStep.DONE
        })
    }

    fun prev() {
        val cur = _draft.value.step
        _draft.value = _draft.value.copy(step = when (cur) {
            ContractStep.AGREE -> ContractStep.CHARITY
            ContractStep.CHARITY -> ContractStep.DEPOSIT
            ContractStep.DEPOSIT -> ContractStep.GOAL
            else -> ContractStep.GOAL
        })
    }

    /**
     * 用户同意协议并确认 → 进入7天冷静期，契约创建。
     * - mode a（linkedHabitId 空）：先创建一个新 Habit，再用其 id 创建 Contract。
     * - mode b（linkedHabitId 非空）：直接基于已有习惯创建 Contract。
     * ContractRepository.create 会校验"一习惯最多一非终态契约"约束。
     */
    fun createContract() {
        val d = _draft.value
        if (d.name.isBlank()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val habitId = if (d.linkedHabitId.isNotBlank()) {
                d.linkedHabitId
            } else {
                val newId = UUID.randomUUID().toString()
                val all = habitRepo.habits().first()
                val nextOrder = (all.maxOfOrNull { it.sortOrder } ?: -1) + 1
                habitRepo.addHabit(
                    Habit(
                        id = newId,
                        name = d.name,
                        emoji = "✅",
                        iconName = "star",
                        colorInt = 0xFF1F7FD0.toInt(),
                        targetPerWeek = d.minWeeklySubmits.coerceAtLeast(1),
                        sortOrder = nextOrder
                    )
                )
                newId
            }
            // 契约每周次数不低于原习惯目标（升格入口的门槛不能被滑动条绕开）
            val contractWeekly = d.minWeeklySubmits.coerceIn(d.minWeeklyFloor, 7)
            val contract = Contract(
                id = UUID.randomUUID().toString(),
                name = d.name,
                linkedHabitId = habitId,
                minWeeklySubmits = contractWeekly,
                periodDays = d.periodDays,
                depositAmount = d.depositAmount,
                charityIds = d.charities.joinToString(",") { it.id },
                status = CONTRACT_COOLING,
                createdAt = now,
                coolEndAt = now + 7L * 24 * 3600 * 1000
            )
            val ok = repo.create(contract)
            if (ok) {
                // 升级已有习惯时，把习惯的每周目标同步到契约要求，避免卡片显示不一致
                if (d.linkedHabitId.isNotBlank()) {
                    habitRepo.habits().first().find { it.id == habitId }?.let { h ->
                        if (h.targetPerWeek != contractWeekly) {
                            habitRepo.updateHabit(h.copy(targetPerWeek = contractWeekly))
                        }
                    }
                }
                _draft.value = d.copy(step = ContractStep.DONE, contractId = contract.id)
                HabitWidgetProvider.updateAll(appContext)
            }
        }
    }

    fun reset() { _draft.value = ContractDraft() }
}
