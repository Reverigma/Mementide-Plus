package com.reverigma.mementideplus.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DateUtilsTest {

    @Test
    fun `今天已打卡时连续天数包含今天`() {
        val done = setOf("2026-11-28", "2026-11-27", "2026-11-26")
        assertEquals(3, DateUtils.currentStreak(done, "2026-11-28"))
    }

    @Test
    fun `今天未打卡时从昨天往前数`() {
        val done = setOf("2026-11-27", "2026-11-26")
        assertEquals(2, DateUtils.currentStreak(done, "2026-11-28"))
    }

    @Test
    fun `中间断一天就停止计数`() {
        val done = setOf("2026-11-28", "2026-11-26", "2026-11-25")
        assertEquals(1, DateUtils.currentStreak(done, "2026-11-28"))
    }

    @Test
    fun `没有任何记录时连续天数为零`() {
        assertEquals(0, DateUtils.currentStreak(emptySet(), "2026-11-28"))
    }

    @Test
    fun `跨月与跨年加减天数正确`() {
        assertEquals("2026-02-28", DateUtils.minusDays("2026-03-01", 1))
        assertEquals("2027-01-01", DateUtils.addDaysStr("2026-12-31", 1))
        assertEquals("2026-11-23", DateUtils.thisWeekMonday("2026-11-28"))
        // 周一本身取自己
        assertEquals("2026-11-23", DateUtils.thisWeekMonday("2026-11-23"))
    }

    @Test
    fun `日期格式化`() {
        assertEquals("2026年8月4日", DateUtils.formatDate("2026-08-04"))
        assertEquals(LocalDate.parse("2026-08-04"), DateUtils.parse("2026-08-04"))
    }

    @Test
    fun `DatePicker 毫秒按UTC零点往返`() {
        val ms = DateUtils.pickerMillisForDate("2026-11-23")
        assertEquals(Instant.parse("2026-11-23T00:00:00Z").toEpochMilli(), ms)
        assertEquals("2026-11-23", DateUtils.dateFromPickerMillis(ms))
    }

    @Test
    fun `星期序号符合周一为1`() {
        assertEquals(1, DateUtils.dayOfWeekValue("2026-11-23"))
        assertEquals(7, DateUtils.dayOfWeekValue("2026-11-29"))
    }
}
