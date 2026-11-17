package com.reverigma.mementideplus.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

const val REPEAT_YEARLY = "yearly"
const val REPEAT_MONTHLY = "monthly"
const val REPEAT_NONE = "none"
const val CALENDAR_SOLAR = "solar"
const val CALENDAR_LUNAR = "lunar"

/**
 * 纪念日。
 * date 为首次发生日期：公历(solar)存 "yyyy-MM-dd"；农历(lunar)存 "MM-dd"（如 "08-15" = 八月十五）。
 * repeatType 决定倒计时如何循环：每年 / 每月 / 不重复。
 * 重复方式仅在创建时设定，之后不可改（卡片上不再提供切换）。
 */
@Entity(tableName = "anniversaries")
data class Anniversary(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String = "🎉",
    /** 非空时使用 Material Icon（存图标名），空时使用 emoji */
    val iconName: String = "",
    /** 关联图片的本地绝对路径（可选），生成海报时作为背景图 */
    val imagePath: String = "",
    val colorInt: Int = 0xFF1F7FD0.toInt(),       // 卡片主题色（天青蓝，与主题一致；原为陶土）
    val date: String,                          // solar: yyyy-MM-dd；lunar: MM-dd（农历月日）
    val repeatType: String = REPEAT_YEARLY,    // yearly | monthly | none
    val note: String = "",
    val calendarType: String = CALENDAR_SOLAR, // solar | lunar
    val createdAt: Long = System.currentTimeMillis()
)
