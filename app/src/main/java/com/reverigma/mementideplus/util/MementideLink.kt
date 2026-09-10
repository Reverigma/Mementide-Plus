package com.reverigma.mementideplus.util

import org.json.JSONObject

/**
 * Mementide Plus 联动（PRD：Mementide 增加"导出失败率"，用户可导入平台B 作为建议押金的参考）。
 * 平台B 侧只负责**导入**：解析 Mementide 导出的 JSON（失败率），给出建议押金档位。
 * 不强制联动，用户可独立使用。
 */
object MementideLink {

    /**
     * 解析 Mementide 导出的失败率。
     * 期望 JSON 形如 {"app":"Mementide Plus","failureRate":0.35,...}
     * 兼容：若无 failureRate 但有 habits 统计，则由 (1 - 完成率) 估算。
     * @return 0..1 的失败率；无法解析返回 null
     */
    fun parseFailureRate(json: String): Double? {
        return try {
            val root = JSONObject(json)
            if (root.has("failureRate")) {
                root.optDouble("failureRate", -1.0).takeIf { it in 0.0..1.0 }
            } else {
                // 兜底：由习惯完成情况估算失败率
                val habits = root.optJSONArray("habits") ?: return null
                if (habits.length() == 0) return null
                var done = 0
                var target = 0
                for (i in 0 until habits.length()) {
                    val o = habits.getJSONObject(i)
                    done += o.optInt("doneCount", 0)
                    target += o.optInt("targetCount", 0)
                }
                if (target <= 0) null else (1.0 - done.toDouble() / target).coerceIn(0.0, 1.0)
            }
        } catch (_: Exception) {
            null
        }
    }

    /** 失败率越高 → 建议押金越高（100 / 200 / 500） */
    fun suggestDeposit(failureRate: Double): Int = when {
        failureRate < 0.20 -> 100
        failureRate < 0.50 -> 200
        else -> 500
    }
}
