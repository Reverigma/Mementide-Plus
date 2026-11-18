package com.reverigma.mementideplus.util

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val ISO = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayStr(): String = LocalDate.now().format(ISO)
    fun parse(s: String): LocalDate = LocalDate.parse(s, ISO)
    fun format(d: LocalDate): String = d.format(ISO)

    /** 例如 "2026年8月4日 星期二" */
    fun formatTodayLabel(): String =
        LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINESE))

    /** 例如 "2026年8月4日" */
    fun formatDate(s: String): String = parse(s)
        .format(DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINESE))

    /** 供 Material3 DatePicker 初始化使用 */
    fun epochMillisForDate(s: String): Long =
        parse(s).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** 把 DatePicker 返回的毫秒转回 yyyy-MM-dd（按本机时区） */
    fun fromEpochMillis(millis: Long): String =
        java.time.Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().format(ISO)

    // Material3 DatePicker 的日期毫秒按 UTC 零点解释，和本地零点差一个时区。
    // 这两个专门给 DatePicker 用，避免北京时间下默认选中"昨天"。
    fun pickerMillisForDate(s: String): Long =
        parse(s).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

    fun dateFromPickerMillis(millis: Long): String =
        java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate().format(ISO)

    /** 连续打卡天数：从今天（或昨天，若今天未打）往前数连续的完成日 */
    fun currentStreak(doneDates: Set<String>, today: String): Int {
        var streak = 0
        var cursor = today
        if (!doneDates.contains(cursor)) cursor = minusDays(today, 1)
        while (doneDates.contains(cursor)) {
            streak++
            cursor = minusDays(cursor, 1)
        }
        return streak
    }

    fun minusDays(date: String, n: Int): String = parse(date).minusDays(n.toLong()).format(ISO)
    fun addDaysStr(date: String, n: Int): String = parse(date).plusDays(n.toLong()).format(ISO)
    fun dayOfWeekValue(date: String): Int = parse(date).dayOfWeek.value

    /** 本周一（周一为一周起点）的 yyyy-MM-dd */
    fun thisWeekMonday(today: String): String {
        val t = parse(today)
        val back = (t.dayOfWeek.value - 1).toLong()
        return t.minusDays(back).format(ISO)
    }
}
