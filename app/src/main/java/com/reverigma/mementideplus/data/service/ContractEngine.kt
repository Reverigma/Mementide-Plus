package com.reverigma.mementideplus.data.service

import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.EvidenceRecord
import java.util.concurrent.TimeUnit

/**
 * 契约判定引擎（简化版）：
 * - 不再有作废/验证码/GPS/参照物判定——所有打卡有效。
 * - 规则：周期结束时，若平均每周有效提交 < 契约设定的 minWeeklySubmits → 判负（捐款）；否则成功（退押金）。
 * - 缺席周（0 提交）累计达 RULE_MAX_MISSED_WEEKS 也判负（防止全程不打卡拖到最后）。
 * - 同时负责状态推进：冷静期结束→待二次确认；激活后到期末→判定。
 */
object ContractEngine {

    data class Judgment(
        val missedWeeks: Int,
        val weeklyShortfalls: Int,
        val judged: Boolean,          // 是否已到判定点（期末 or 提前判负）
        val newStatus: String,        // 目标状态
        val reason: String            // 判负原因（成功为空）
    )

    private const val WEEK_MS = 7L * 24 * 3600 * 1000

    /** 纯判定：给定契约 + 打卡记录 + 当前时间 */
    fun judge(contract: Contract, records: List<EvidenceRecord>, now: Long): Judgment {
        val valid = records.filter { it.valid }

        // 以激活时间为周期起点（未激活则以创建时间为准）
        val start = if (contract.activatedAt > 0) contract.activatedAt else contract.createdAt
        val end = start + contract.periodDays * 24L * 3600 * 1000
        val periodEnded = now >= end

        // 按周统计有效提交
        var missed = 0
        var shortfall = 0
        var weekIndex = 0
        while (true) {
            val wStart = start + weekIndex * WEEK_MS
            if (wStart >= end) break
            val wEnd = minOf(wStart + WEEK_MS, end)
            val isCompleted = now >= wEnd
            val cnt = valid.count { it.submittedAt in wStart until wEnd }
            if (isCompleted) {
                when {
                    cnt == 0 -> missed++
                    cnt < contract.minWeeklySubmits -> shortfall++
                }
            }
            weekIndex++
        }
        val totalWeeks = weekIndex.coerceAtLeast(1)

        // 判负条件：缺席累计达上限，或周期结束且平均每周不足
        val failReason = when {
            missed >= com.reverigma.mementideplus.data.model.RULE_MAX_MISSED_WEEKS ->
                "缺席 $missed 周（≥${com.reverigma.mementideplus.data.model.RULE_MAX_MISSED_WEEKS}）"
            periodEnded && (valid.size.toDouble() / totalWeeks) < contract.minWeeklySubmits ->
                "周期结束：平均每周 ${(valid.size.toDouble() / totalWeeks).toInt()} 次，低于约定的 ${contract.minWeeklySubmits} 次"
            else -> ""
        }

        val fail = failReason.isNotEmpty()
        val newStatus = when {
            contract.status == CONTRACT_COOLING && now >= contract.coolEndAt && contract.coolEndAt > 0 -> CONTRACT_PENDING_CONFIRM
            contract.status == CONTRACT_PENDING_CONFIRM -> CONTRACT_PENDING_CONFIRM   // 等用户二次确认
            contract.status == CONTRACT_ACTIVE && fail -> CONTRACT_FAILED
            contract.status == CONTRACT_ACTIVE && periodEnded -> CONTRACT_SUCCESS
            else -> contract.status
        }

        return Judgment(
            missedWeeks = missed,
            weeklyShortfalls = shortfall,
            judged = (contract.status == CONTRACT_ACTIVE && (fail || periodEnded)),
            newStatus = newStatus,
            reason = failReason
        )
    }

    /** 证书/展示用：周期剩余天数 */
    fun daysLeft(contract: Contract, now: Long): Long {
        val start = if (contract.activatedAt > 0) contract.activatedAt else contract.createdAt
        val end = start + contract.periodDays * 24L * 3600 * 1000
        return TimeUnit.MILLISECONDS.toDays(end - now).coerceAtLeast(0)
    }
}
