package com.reverigma.mementideplus.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String = "✅",
    /** 非空时使用 Material Icon（存图标名），空时使用 emoji */
    val iconName: String = "",
    /** 关联图片的本地绝对路径（可选），生成海报时作为背景图 */
    val imagePath: String = "",
    val colorInt: Int = 0xFF1F7FD0.toInt(),   // 默认天青蓝（与主题强调色同族）
    val targetPerWeek: Int = 7,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    /** 已用黄金契约抹去的伤痕数（1 次黄金契约 = 1 道伤痕） */
    val forgivenScars: Int = 0
)
