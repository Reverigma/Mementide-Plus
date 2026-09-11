package com.reverigma.mementideplus.data.repo

import com.reverigma.mementideplus.data.dao.HabitDao
import com.reverigma.mementideplus.data.dao.HabitRecordDao
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 自律失败率：由 App **自己的打卡数据**算出（不再需要从外部导入文件）。
 *
 * 口径：最近 [days] 天内
 *   应打卡次数 = Σ 每个习惯的 targetPerWeek × (该习惯在窗口内存在的周数)
 *   实际打卡次数 = 窗口内 done = true 的记录数
 *   失败率 = 1 − 实际 / 应打卡
 *
 * 数据太少（应打卡不足一周）时 rate = null，界面提示"数据不足"。
 */
data class FailureRateResult(
    val rate: Double?,
    val actual: Int,
    val expected: Double,
    val windowDays: Int
)

@Singleton
class FailureRateRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val recordDao: HabitRecordDao
) {

    suspend fun recent(days: Int = 30): FailureRateResult {
        val habits = habitDao.getAll()
        val records = recordDao.getAll()
        val today = LocalDate.now()
        val windowStart = today.minusDays((days - 1).toLong())
        var expected = 0.0
        var actual = 0

        habits.forEach { h ->
            val created = Instant.ofEpochMilli(h.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
            val start = if (created.isAfter(windowStart)) created else windowStart
            if (start.isAfter(today)) return@forEach
            val n = ChronoUnit.DAYS.between(start, today) + 1
            if (n <= 0) return@forEach
            expected += h.targetPerWeek * (n / 7.0)
            val from = start.toString()
            val to = today.toString()
            actual += records.count {
                it.habitId == h.id && it.done && it.date >= from && it.date <= to
            }
        }

        val rate = if (expected >= 7.0) (1.0 - actual / expected).coerceIn(0.0, 1.0) else null
        return FailureRateResult(rate, actual, expected, days)
    }

    companion object {
        /** 失败率越高 → 建议押金越高（100 / 200 / 500） */
        fun suggestDeposit(rate: Double): Int = when {
            rate < 0.20 -> 100
            rate < 0.50 -> 200
            else -> 500
        }
    }
}
