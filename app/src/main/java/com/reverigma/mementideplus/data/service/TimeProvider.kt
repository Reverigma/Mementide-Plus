package com.reverigma.mementideplus.data.service

import javax.inject.Inject
import javax.inject.Singleton

/**
 * 时间源（PRD：NTP 时间同步，防用户改本地时间作弊）。
 * 离线环境无法真连 NTP → 本桩用系统时间，并标记"未同步真值"；
 * 联网后替换实现即可（接口不变）。
 */
interface TimeProvider {
    /** 当前时间（epoch millis） */
    fun now(): Long
    /** 是否已与可信时间源同步（离线桩恒为 false） */
    val trusted: Boolean
}

@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun now(): Long = System.currentTimeMillis()
    override val trusted: Boolean = false   // TODO 联网后接入 NTP
}
