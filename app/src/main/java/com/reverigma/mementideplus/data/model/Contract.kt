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

/** 押金档位（元） */
val DEPOSIT_OPTIONS = listOf(100, 200, 500)

/** 判定规则常量 */
const val RULE_MAX_MISSED_WEEKS = 3       // 缺席(0提交)累计≥3周 判负
const val COOLING_DAYS = 7L
const val CONFIRM_WINDOW_MS = 24L * 3600 * 1000   // 封印期最后 24 小时可二次确认

/** 默认每周最低提交次数 */
const val DEFAULT_MIN_WEEKLY_SUBMITS = 3

/**
 * 强制自律契约：习惯的「限时强化模式」。
 * - linkedHabitId 为必填：每个契约必须绑定一个习惯；契约期间提交证据即给该习惯打卡，
 *   契约结束后习惯保留在列表里，可再发起新契约。
 * - 一个习惯同时最多一个非终态契约（cooling/pending/active），由 ContractRepository.create 校验。
 * - 周期结束时，若平均每周有效提交 < minWeeklySubmits → 判负，押金捐给公益机构；否则成功退回押金。
 * - 押金/捐款为真实承诺；支付通道暂为本地桩，待接入真实支付接口。
 */
@Entity(tableName = "contracts")
data class Contract(
    @PrimaryKey val id: String,
    val name: String = "",                        // 用户自定义契约名称
    val linkedHabitId: String = "",               // 必填：绑定的习惯 id
    val minWeeklySubmits: Int = DEFAULT_MIN_WEEKLY_SUBMITS,  // 用户自定义每周最低提交次数
    val periodDays: Int = 30,                     // 周期天数
    val depositAmount: Int = 100,                 // 押金档位
    val charityIds: String = "",                  // 随机抽的2个公益机构 id（逗号分隔）
    val status: String = CONTRACT_COOLING,        // 契约状态
    val createdAt: Long = System.currentTimeMillis(),
    val coolEndAt: Long = 0L,                     // 冷静期结束时间戳
    val activatedAt: Long = 0L,                   // 二次确认激活时间戳
    val decidedCharityId: String = "",            // 失败时随机选中的公益机构 id

    // ---- 已废弃字段（保留列以兼容旧数据，不再读写） ----
    val goalType: String = "weight",              // 旧：目标类型
    val goalValue: String = "",                   // 旧：目标数值
    val refLat: Double = 0.0,                     // 旧：GPS 参照点
    val refLng: Double = 0.0,
    val refNote: String = "",                     // 旧：参照物描述
    val voidCount: Int = 0,                       // 旧：累计作废次数
    val missedWeeks: Int = 0,                     // 缺席(0提交)累计周数（仍展示用）
    val verdictAt: Long = 0L,                     // 判定时间戳（成功/失败时写入）
    val preWarned: Boolean = false                // 是否已发过"失败前3天"预警（防重复）
)
