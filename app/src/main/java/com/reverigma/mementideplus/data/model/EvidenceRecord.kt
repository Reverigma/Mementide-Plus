package com.reverigma.mementideplus.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 契约打卡记录（原「证据记录」简化版）。
 * 每次打卡可附带一张图片或一段文字，也可什么都不附。
 * 不再有验证码/视频/GPS/参照物/作废逻辑——所有打卡天然有效，
 * 判定只看周期内每周提交次数是否达标。
 */
@Entity(tableName = "evidence_records")
data class EvidenceRecord(
    @PrimaryKey val id: String,
    val contractId: String,
    val date: String,              // yyyy-MM-dd（一天一条，同日重复提交覆盖）
    val submittedAt: Long,         // 提交时间戳
    val photoPath: String = "",    // 可选图片本地路径
    val note: String = "",         // 可选文字备注
    val valid: Boolean = true      // 始终为 true（保留字段兼容旧数据）
)
