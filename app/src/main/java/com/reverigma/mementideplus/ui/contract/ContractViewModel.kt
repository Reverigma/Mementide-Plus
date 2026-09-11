package com.reverigma.mementideplus.ui.contract

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reverigma.mementideplus.data.model.CHARITY_POOL
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.Charity
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.DEPOSIT_OPTIONS
import com.reverigma.mementideplus.data.model.GOAL_TYPE_WEIGHT
import com.reverigma.mementideplus.data.repo.ContractRepository
import com.reverigma.mementideplus.data.repo.FailureRateRepository
import com.reverigma.mementideplus.data.repo.FailureRateResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** 契约创建步骤：GOAL → DEPOSIT → CHARITY → AGREE → DONE */
enum class ContractStep {
    GOAL, DEPOSIT, CHARITY, AGREE, DONE
}

data class ContractDraft(
    val step: ContractStep = ContractStep.GOAL,
    val goalValue: String = "",
    val periodDays: Int = 30,
    val depositAmount: Int = 100,
    val charities: List<Charity> = emptyList(),   // 随机抽的2个公益机构
    val agreed: Boolean = false,
    val contractId: String? = null,
    val failureRate: Double? = null,        // 从 Mementide 导入的失败率
    val suggestedDeposit: Int? = null       // 由失败率推算的建议押金
)

@HiltViewModel
class ContractViewModel @Inject constructor(
    private val repo: ContractRepository,
    private val failureRepo: FailureRateRepository
) : ViewModel() {

    private val _draft = MutableStateFlow(ContractDraft())
    val draft: StateFlow<ContractDraft> = _draft

    /** 最近 30 天打卡算出的失败率（null = 数据不足） */
    private val _failureRate = MutableStateFlow<FailureRateResult?>(null)
    val failureRate: StateFlow<FailureRateResult?> = _failureRate

    fun setGoalValue(v: String) { _draft.value = _draft.value.copy(goalValue = v) }
    fun setAmount(amount: Int) { _draft.value = _draft.value.copy(depositAmount = amount) }
    fun setAgreed(a: Boolean) { _draft.value = _draft.value.copy(agreed = a) }

    /**
     * 失败率由 App 自己的打卡数据算出（见 [FailureRateRepository]），
     * 不再需要从外部文件导入。
     */
    fun loadFailureRate() {
        viewModelScope.launch {
            val r = failureRepo.recent(30)
            _failureRate.value = r
            _draft.value = _draft.value.copy(suggestedDeposit = r.rate?.let { FailureRateRepository.suggestDeposit(it) })
        }
    }

    /** 采用建议押金 */
    fun applySuggestedDeposit() {
        _draft.value.suggestedDeposit?.let { sug -> _draft.value = _draft.value.copy(depositAmount = sug) }
    }

    /** 进入公益机构步骤：从池中随机抽2个 */
    fun toCharityStep() {
        _draft.value = _draft.value.copy(step = ContractStep.CHARITY, charities = CHARITY_POOL.shuffled().take(2))
    }

    fun next() {
        val cur = _draft.value.step
        _draft.value = _draft.value.copy(step = when (cur) {
            ContractStep.GOAL -> ContractStep.DEPOSIT
            ContractStep.DEPOSIT -> { toCharityStep(); return }   // 转场顺带抽公益机构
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

    /** 用户同意协议并确认 → 进入7天冷静期，契约创建 */
    fun createContract() {
        val d = _draft.value
        val now = System.currentTimeMillis()
        val contract = Contract(
            id = UUID.randomUUID().toString(),
            goalValue = d.goalValue,
            periodDays = d.periodDays,
            depositAmount = d.depositAmount,
            charityIds = d.charities.joinToString(",") { it.id },
            status = CONTRACT_COOLING,
            createdAt = now,
            coolEndAt = now + 7L * 24 * 3600 * 1000
        )
        viewModelScope.launch {
            repo.create(contract)
            _draft.value = d.copy(step = ContractStep.DONE, contractId = contract.id)
        }
    }

    fun reset() { _draft.value = ContractDraft() }
}
