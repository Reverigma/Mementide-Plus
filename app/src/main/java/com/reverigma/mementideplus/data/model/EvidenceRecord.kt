package com.reverigma.mementideplus.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 证据记录（平台B）：一次打卡/称重证据。
 * PRD：仅上传**视频哈希值(SHA-256) + 时间戳 + GPS**，原始视频留本地。
 * 防作弊：每次称重前 App 下发当日4位随机码，用户需在视频中比出；参照物/GPS 需与首次一致。
 */
@Entity(tableName = "evidence_records")
data class EvidenceRecord(
    @PrimaryKey val id: String,
    val contractId: String,
    val date: String,              // yyyy-MM-dd（一天一条，同日重复提交覆盖）
    val submittedAt: Long,         // 提交时间戳
    val code: String,              // 当日4位验证码
    val videoPath: String = "",    // 本地视频路径（不上传）
    val videoHash: String = "",    // 视频 SHA-256（上传/入库的只有哈希）
    val gpsLat: Double = 0.0,
    val gpsLng: Double = 0.0,
    val refOk: Boolean = true,     // 参照物是否一致（首次之后）
    val valid: Boolean = true,     // 是否有效（不被作废）
    val voidReason: String = ""    // 作废原因
)
