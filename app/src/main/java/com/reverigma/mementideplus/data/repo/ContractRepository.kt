package com.reverigma.mementideplus.data.repo

import com.reverigma.mementideplus.data.dao.ContractDao
import com.reverigma.mementideplus.data.dao.EvidenceDao
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_CANCELLED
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
 * 强制自律契约仓储：创建/冷静期/二次确认/判定执行。
 * 判定由 [ContractEngine]（纯规则）驱动；执行走 [PaymentGateway]（本地桩）。
 */
@Singleton
class ContractRepository @Inject constructor(
    private val dao: ContractDao,
    private val evidenceDao: EvidenceDao,
    private val payment: PaymentGateway,
    private val notifier: ContractNotifier
) {
    fun contracts(): Flow<List<Contract>> = dao.observeAll()

    suspend fun create(contract: Contract) = dao.insert(contract)

    suspend fun update(contract: Contract) = dao.update(contract)

    /** 二次确认：冷静期结束后用户主动"确认开始" → 激活（冻结押金） */
    suspend fun activate(id: String) {
        val c = dao.getById(id) ?: return
        if (c.status != CONTRACT_PENDING_CONFIRM && c.status != CONTRACT_ACTIVE) return
        payment.hold(c.id, c.depositAmount)
        dao.update(c.copy(status = CONTRACT_ACTIVE, activatedAt = System.currentTimeMillis()))
    }

    /** 冷静期内无理由取消 → 原路退回 */
    suspend fun cancel(id: String) {
        val c = dao.getById(id) ?: return
        if (c.status != "cooling") return
        payment.release(c.id, c.depositAmount)
        dao.update(c.copy(status = CONTRACT_CANCELLED))
    }

    /**
     * 刷新所有契约：推进状态 + 到判定点则执行（退回/捐款）。
     * 在 App 打开/进入契约页时调用（离线无后台定时任务）。
     */
    suspend fun refresh(now: Long = System.currentTimeMillis()) {
        dao.getAll().forEach { original ->
            var c = original
            val records = evidenceDao.getByContract(c.id)
            val j = ContractEngine.judge(c, records, now)

            // 失败前3天强提醒（PRD）——先算，最后统一写回，避免被后续状态更新覆盖
            if (c.status == CONTRACT_ACTIVE && !c.preWarned) {
                val left = ContractEngine.daysLeft(c, now)
                if (left in 0..3) {
                    notifier.notifyPreWarning(c, left)
                    c = c.copy(preWarned = true)
                }
            }

            // 状态推进 / 判定执行
            c = when {
                j.newStatus == CONTRACT_SUCCESS && j.newStatus != c.status -> {
                    payment.release(c.id, c.depositAmount)
                    c.copy(status = CONTRACT_SUCCESS, verdictAt = now, voidCount = j.voidCount, missedWeeks = j.missedWeeks)
                }
                j.newStatus == CONTRACT_FAILED && j.newStatus != c.status -> {
                    // 失败：从随机抽的2个公益机构中再随机选1个执行捐款
                    val picked = c.charityIds.split(",").filter { it.isNotBlank() }.randomOrNull().orEmpty()
                    payment.donate(c.id, c.depositAmount, picked)
                    c.copy(
                        status = CONTRACT_FAILED,
                        decidedCharityId = picked,
                        verdictAt = now,
                        voidCount = j.voidCount,
                        missedWeeks = j.missedWeeks
                    )
                }
                j.newStatus != c.status -> c.copy(status = j.newStatus)
                else -> c
            }

            // 一次性写回（含 preWarned / 统计）
            if (c != original) dao.update(c)
        }
    }

    suspend fun all(): List<Contract> = dao.getAll()
}
