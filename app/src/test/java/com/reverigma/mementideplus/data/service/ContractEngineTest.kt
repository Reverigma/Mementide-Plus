package com.reverigma.mementideplus.data.service

import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_CANCELLED
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.EvidenceRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/**
 * 契约判定引擎的单元测试。
 * 时间全部用固定基准 + 天数偏移构造，不依赖当前时钟。
 */
class ContractEngineTest {

    private val base = 1_700_000_000_000L
    private val day = 24L * 3600 * 1000
    private val week = 7 * day

    private fun contract(
        status: String,
        createdAt: Long,
        coolEndAt: Long = 0L,
        activatedAt: Long = 0L,
        minWeekly: Int = 3,
        periodDays: Int = 30
    ) = Contract(
        id = "c1",
        status = status,
        createdAt = createdAt,
        coolEndAt = coolEndAt,
        activatedAt = activatedAt,
        minWeeklySubmits = minWeekly,
        periodDays = periodDays
    )

    private fun record(at: Long, valid: Boolean = true) = EvidenceRecord(
        id = "e-$at-$valid",
        contractId = "c1",
        date = "",
        submittedAt = at,
        valid = valid
    )

    // ---- 状态推进 ----

    @Test
    fun `封印期未到确认窗口时保持冷静期`() {
        val c = contract(
            CONTRACT_COOLING,
            createdAt = base - 2 * day,
            coolEndAt = base + 5 * day
        )
        val j = ContractEngine.judge(c, emptyList(), base)
        assertEquals(CONTRACT_COOLING, j.newStatus)
        assertFalse(j.judged)
    }

    @Test
    fun `封印期最后24小时进入待确认`() {
        val coolEnd = base + 12 * 3600 * 1000L
        val c = contract(CONTRACT_COOLING, createdAt = base - 6 * day, coolEndAt = coolEnd)
        val j = ContractEngine.judge(c, emptyList(), base)
        assertEquals(CONTRACT_PENDING_CONFIRM, j.newStatus)
    }

    @Test
    fun `待确认超过封印结束时间自动取消`() {
        val c = contract(
            CONTRACT_PENDING_CONFIRM,
            createdAt = base - 8 * day,
            coolEndAt = base - 1000
        )
        val j = ContractEngine.judge(c, emptyList(), base)
        assertEquals(CONTRACT_CANCELLED, j.newStatus)
    }

    @Test
    fun `待确认未逾期保持待确认`() {
        val c = contract(
            CONTRACT_PENDING_CONFIRM,
            createdAt = base - 8 * day,
            coolEndAt = base + 2 * 3600 * 1000L
        )
        val j = ContractEngine.judge(c, emptyList(), base)
        assertEquals(CONTRACT_PENDING_CONFIRM, j.newStatus)
        assertFalse(j.judged)
    }

    // ---- 期末判定 ----

    @Test
    fun `周期结束且平均达标判成功`() {
        val start = base - 28 * day
        val c = contract(CONTRACT_ACTIVE, createdAt = start, activatedAt = start, periodDays = 28)
        val records = (0 until 4).flatMap { w ->
            (0 until 3).map { d -> record(start + w * week + d * day + 1000) }
        }
        val j = ContractEngine.judge(c, records, base)
        assertEquals(CONTRACT_SUCCESS, j.newStatus)
        assertTrue(j.judged)
        assertEquals("", j.reason)
    }

    @Test
    fun `周期结束但平均不足判失败并给出原因`() {
        val start = base - 28 * day
        val c = contract(CONTRACT_ACTIVE, createdAt = start, activatedAt = start, periodDays = 28)
        val records = (0 until 4).map { w -> record(start + w * week + 1000) }
        val j = ContractEngine.judge(c, records, base)
        assertEquals(CONTRACT_FAILED, j.newStatus)
        assertTrue(j.judged)
        assertTrue(j.reason.contains("周期结束"))
    }

    @Test
    fun `中途已有三周缺席时提前判负`() {
        val start = base - 21 * day
        val c = contract(CONTRACT_ACTIVE, createdAt = start, activatedAt = start, periodDays = 60)
        val j = ContractEngine.judge(c, emptyList(), base)
        assertEquals(CONTRACT_FAILED, j.newStatus)
        assertTrue(j.judged)
        assertTrue(j.reason.contains("缺席"))
        assertEquals(3, j.missedWeeks)
    }

    @Test
    fun `无效记录不参与判定`() {
        val start = base - 28 * day
        val c = contract(CONTRACT_ACTIVE, createdAt = start, activatedAt = start, periodDays = 28)
        val records = (0 until 12).map { i -> record(start + i * day + 1000, valid = false) }
        val j = ContractEngine.judge(c, records, base)
        assertEquals(CONTRACT_FAILED, j.newStatus)
    }

    @Test
    fun `进行中不打分`() {
        val start = base - 3 * day
        val c = contract(CONTRACT_ACTIVE, createdAt = start, activatedAt = start, periodDays = 30)
        val j = ContractEngine.judge(c, listOf(record(start + 1000)), base)
        assertEquals(CONTRACT_ACTIVE, j.newStatus)
        assertFalse(j.judged)
    }

    // ---- 剩余天数 ----

    @Test
    fun `剩余天数按激活时间计算并夹到0`() {
        val c = contract(CONTRACT_ACTIVE, createdAt = base - 40 * day, activatedAt = base - 10 * day, periodDays = 30)
        assertEquals(20L, ContractEngine.daysLeft(c, base))
        assertEquals(0L, ContractEngine.daysLeft(c, base + 40 * day))
    }

    // ---- 阵进度 ----

    @Test
    fun `封印期进度按时间走`() {
        val c = contract(CONTRACT_COOLING, createdAt = base - 3 * day, coolEndAt = base + 3 * day)
        assertEquals(0.5f, ContractEngine.sigilProgress(c, emptySet(), base), 0.001f)
    }

    @Test
    fun `进行中进度按已达成次数与总要求之比`() {
        val start = base - 7 * day
        val c = contract(CONTRACT_ACTIVE, createdAt = start, activatedAt = start, minWeekly = 3, periodDays = 30)
        val firstDay = Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()).toLocalDate()
        val done = setOf(
            firstDay.toString(),
            firstDay.plusDays(1).toString(),
            firstDay.plusDays(2).toString()
        )
        // 5 周 × 每周 3 次 = 15 次要求，完成 3 次
        assertEquals(0.2f, ContractEngine.sigilProgress(c, done, base), 0.001f)
    }

    @Test
    fun `进度始终夹在0到1之间`() {
        val start = base - 7 * day
        val c = contract(CONTRACT_ACTIVE, createdAt = start, activatedAt = start, minWeekly = 1, periodDays = 7)
        val firstDay = Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()).toLocalDate()
        val many = (0 until 30).map { firstDay.plusDays(it.toLong()).toString() }.toSet()
        assertEquals(0f, ContractEngine.sigilProgress(c, emptySet(), base), 0.001f)
        assertEquals(1f, ContractEngine.sigilProgress(c, many, base), 0.001f)
        assertEquals(1f, ContractEngine.sigilProgress(contract(CONTRACT_SUCCESS, createdAt = start), emptySet(), base), 0.001f)
    }
}
