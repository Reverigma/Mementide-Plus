package com.reverigma.mementideplus.data.service

import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.EvidenceRecord
import com.reverigma.mementideplus.data.model.RULE_MAX_MISSED_WEEKS
import com.reverigma.mementideplus.data.model.RULE_MAX_VOID
import com.reverigma.mementideplus.data.model.RULE_MIN_WEEKLY_SUBMITS
import java.util.concurrent.TimeUnit

/**
 * 契约判定引擎（PRD 防作弊规则，非 AI，纯规则）：
 * - 每周有效提交 < 3 次 → 判负
 * - 缺席（0 提交）累计 ≥ 3 周 → 判负
 * - 累计作废 ≥ 3 次 → 判负
 * - 周期结束且无上述违规 → 成功
 * 同时负责状态推进：冷静期结束→待二次确认；激活后到期末→判定。
 */
object ContractEngine {

    data class Judgment(
        val voidCount: Int,
        val missedWeeks: Int,
        val weeklyShortfalls: Int,
        val judged: Boolean,          // 是否已到判定点（期末 or 提前判负）
        val newStatus: String,        // 目标状态
        val reason: String            // 判负原因（成功为空）
    )

    private const val WEEK_MS = 7L * 24 * 3600 * 1000

    /** 纯判定：给定契约 + 证据 + 当前时间 */
    fun judge(contract: Contract, records: List<EvidenceRecord>, now: Long): Judgment {
        val valid = records.filter { it.valid }
        val voided = records.count { !it.valid }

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
                    cnt < RULE_MIN_WEEKLY_SUBMITS -> shortfall++
                }
            }
            weekIndex++
        }

        // 判负条件
        val failReason = when {
            voided >= RULE_MAX_VOID -> "累计作废 ${voided} 次（≥$RULE_MAX_VOID）"
            missed >= RULE_MAX_MISSED_WEEKS -> "缺席 $missed 周（≥$RULE_MAX_MISSED_WEEKS）"
            shortfall > 0 -> "有 $shortfall 周提交不足 $RULE_MIN_WEEKLY_SUBMITS 次"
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
            voidCount = voided,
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
