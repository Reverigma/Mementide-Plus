package com.reverigma.mementideplus.data.repo

import com.reverigma.mementideplus.data.dao.ContractDao
import com.reverigma.mementideplus.data.dao.EvidenceDao
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_CANCELLED
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.service.ContractEngine
import com.reverigma.mementideplus.data.service.ContractNotifier
import com.reverigma.mementideplus.data.service.PaymentGateway
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 强制自律契约仓储：创建/冷静期/二次确认/判定执行/认输。
 * 判定由 [ContractEngine]（纯规则）驱动；执行走 [PaymentGateway]（本地桩，待接入真实支付）。
 */
@Singleton
class ContractRepository @Inject constructor(
    private val dao: ContractDao,
    private val evidenceDao: EvidenceDao,
    private val payment: PaymentGateway,
    private val notifier: ContractNotifier
) {
    fun contracts(): Flow<List<Contract>> = dao.observeAll()

    /** 历史撤回次数：用于按次数加码嘲讽 */
    data class CancelStats(val inCooling: Int, val afterCooling: Int)

    suspend fun cancelStats(): CancelStats =
        CancelStats(dao.countCancelledInCooling(), dao.countCancelledAfterCooling())

    /**
     * 创建契约。约束：一个习惯同时最多一个非终态契约（cooling/pending/active）。
     * 若该习惯已有非终态契约则拒绝（返回 false）。
     */
    suspend fun create(contract: Contract): Boolean {
        if (contract.linkedHabitId.isBlank()) return false
        if (dao.activeForHabit(contract.linkedHabitId) != null) return false
        dao.insert(contract)
        return true
    }

    /** 该习惯的已结束契约履历（success/failed/cancelled） */
    suspend fun historyForHabit(habitId: String): List<Contract> = dao.historyForHabit(habitId)

    /** 该习惯是否还挂着未结束的契约（cooling/pending/active） */
    suspend fun activeForHabit(habitId: String): Contract? = dao.activeForHabit(habitId)

    /** 是否存在未结束的契约：备份覆盖、删除习惯等破坏性操作前必须拦 */
    suspend fun hasUnfinished(): Boolean = dao.countUnfinished() > 0

    suspend fun update(contract: Contract) = dao.update(contract)

    /** 二次确认：冷静期结束后用户主动"确认开始" → 激活（冻结押金）。仅允许待确认状态，防重复冻结。 */
    suspend fun activate(id: String): Boolean {
        val c = dao.getById(id) ?: return false
        if (c.status != CONTRACT_PENDING_CONFIRM) return false
        val result = payment.hold(c.id, c.depositAmount)
        if (!result.ok) return false
        dao.update(c.copy(status = CONTRACT_ACTIVE, activatedAt = System.currentTimeMillis()))
        return true
    }

    /**
     * 未激活前无理由取消 → 原路退回。
     * 冷静期内取消、二次确认前放弃都走这里；放弃同样写入 verdictAt，保留在契约履历中。
     */
    suspend fun cancel(id: String): Boolean {
        val c = dao.getById(id) ?: return false
        if (c.status != CONTRACT_COOLING && c.status != CONTRACT_PENDING_CONFIRM) return false
        val result = payment.release(c.id, c.depositAmount)
        if (!result.ok) return false
        dao.update(c.copy(status = CONTRACT_CANCELLED, verdictAt = System.currentTimeMillis()))
        return true
    }

    /**
     * 进行中契约主动认输 → 立即判负并捐款。
     * 比被动等引擎判负更体面，也防止用户为逃避捐款而卸载 App。
     */
    suspend fun surrender(id: String): Boolean {
        val c = dao.getById(id) ?: return false
        if (c.status != CONTRACT_ACTIVE) return false
        val now = System.currentTimeMillis()
        val picked = c.charityIds.split(",").filter { it.isNotBlank() }.randomOrNull().orEmpty()
        val result = payment.donate(c.id, c.depositAmount, picked)
        if (!result.ok) return false
        dao.update(
            c.copy(
                status = CONTRACT_FAILED,
                decidedCharityId = picked,
                verdictAt = now
            )
        )
        return true
    }

    /**
     * 刷新所有契约：推进状态 + 到判定点则执行（退回/捐款）。
     * 在 App 打开/进入契约页时调用。
     */
    suspend fun refresh(now: Long = System.currentTimeMillis()) {
        dao.getAll().forEach { original ->
            var c = original
            val records = evidenceDao.getByContract(c.id)
            val j = ContractEngine.judge(c, records, now)

            // 失败前3天强提醒——先算，最后统一写回，避免被后续状态更新覆盖
            if (c.status == CONTRACT_ACTIVE && !c.preWarned) {
                val left = ContractEngine.daysLeft(c, now)
                if (left in 0..3) {
                    notifier.notifyPreWarning(c, left)
                    c = c.copy(preWarned = true)
                }
            }

            // 状态推进 / 判定执行
            val wasStatus = c.status
            c = when {
                // 封印逾期未确认：自动解封，押金原路退回
                j.newStatus == CONTRACT_CANCELLED && j.newStatus != c.status -> {
                    payment.release(c.id, c.depositAmount)
                    notifier.notifyAutoReleased(c)
                    c.copy(status = CONTRACT_CANCELLED, verdictAt = now)
                }
                j.newStatus == CONTRACT_SUCCESS && j.newStatus != c.status -> {
                    payment.release(c.id, c.depositAmount)
                    c.copy(status = CONTRACT_SUCCESS, verdictAt = now, missedWeeks = j.missedWeeks)
                }
                j.newStatus == CONTRACT_FAILED && j.newStatus != c.status -> {
                    val picked = c.charityIds.split(",").filter { it.isNotBlank() }.randomOrNull().orEmpty()
                    payment.donate(c.id, c.depositAmount, picked)
                    c.copy(
                        status = CONTRACT_FAILED,
                        decidedCharityId = picked,
                        verdictAt = now,
                        missedWeeks = j.missedWeeks
                    )
                }
                j.newStatus != c.status -> c.copy(status = j.newStatus)
                else -> c
            }

            // 刚进入最后 24 小时确认窗口 → 提醒一次
            if (wasStatus == CONTRACT_COOLING && c.status == CONTRACT_PENDING_CONFIRM) {
                notifier.notifyConfirmWindow(c)
            }

            // 一次性写回（含 preWarned / 统计）
            if (c != original) dao.update(c)
        }
    }

    suspend fun all(): List<Contract> = dao.getAll()
}
