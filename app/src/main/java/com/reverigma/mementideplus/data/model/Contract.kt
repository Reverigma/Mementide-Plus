package com.reverigma.mementideplus.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 契约状态 */
const val CONTRACT_COOLING = "cooling"            // 7天冷静期
const val CONTRACT_PENDING_CONFIRM = "pending"   // 冷静期结束，待二次确认
const val CONTRACT_ACTIVE = "active"             // 已激活，进行中
const val CONTRACT_SUCCESS = "success"           // 达成，押金退回
const val CONTRACT_FAILED = "failed"             // 未达成，押金捐出
const val CONTRACT_CANCELLED = "cancelled"       // 冷静期取消

/** 合同 目标类型（初期仅减重） */
const val GOAL_TYPE_WEIGHT = "weight"

/** 押金档位（元） */
val DEPOSIT_OPTIONS = listOf(100, 200, 500)

/** 判定规则常量（PRD） */
const val RULE_MIN_WEEKLY_SUBMITS = 3     // 每周至少提交3次
const val RULE_MAX_VOID = 3               // 累计作废≥3 判负
const val RULE_MAX_MISSED_WEEKS = 3       // 缺席(0提交)累计≥3周 判负
const val RULE_GPS_TOLERANCE_METERS = 10_000.0  // GPS 与首次不在同一城市(>10km) → 该次作废
const val COOLING_DAYS = 7L

/**
 * 强制自律契约（平台B）。
 * 达成退回押金；未达成随机捐给公益机构。
 */
@Entity(tableName = "contracts")
data class Contract(
    @PrimaryKey val id: String,
    val goalType: String = GOAL_TYPE_WEIGHT,       // 目标类型（初期仅减重）
    val goalValue: String = "",                    // 目标数值，如 "5"（kg）
    val periodDays: Int = 30,                      // 周期（初期仅30天）
    val depositAmount: Int = 100,                  // 押金档位
    val charityIds: String = "",                   // 随机抽的2个公益机构 id（逗号分隔）
    val status: String = CONTRACT_COOLING,         // 契约状态
    val createdAt: Long = System.currentTimeMillis(),
    val coolEndAt: Long = 0L,                      // 冷静期结束时间戳
    val activatedAt: Long = 0L,                    // 二次确认激活时间戳
    val decidedCharityId: String = "",             // 失败时随机选中的公益机构 id

    // ---- 证据/防作弊所需 ----
    val refLat: Double = 0.0,                      // 首次称重 GPS（参照点）
    val refLng: Double = 0.0,
    val refNote: String = "",                      // 首次选定的参照物描述（如"矿泉水瓶"）
    val voidCount: Int = 0,                        // 累计作废次数
    val missedWeeks: Int = 0,                      // 缺席(0提交)累计周数
    val verdictAt: Long = 0L,                      // 判定时间戳（成功/失败时写入）
    val preWarned: Boolean = false                 // 是否已发过"失败前3天"预警（防重复）
)
