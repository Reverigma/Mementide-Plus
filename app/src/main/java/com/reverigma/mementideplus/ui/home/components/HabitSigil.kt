package com.reverigma.mementideplus.ui.home.components

import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_FAILED
import com.reverigma.mementideplus.data.model.CONTRACT_SUCCESS
import com.reverigma.mementideplus.data.service.ContractEngine
import com.reverigma.mementideplus.ui.components.SigilTone
import com.reverigma.mementideplus.ui.home.HabitItem

/** 卡片头像上那枚阵的样子：卡片和契约纸共用同一份判定，保证开纸时颜色不跳。 */
data class CardSigil(
    val show: Boolean,
    val tone: SigilTone,
    val progress: Float,
    val ghost: Boolean,
    /** 永久伤痕（失败数 − 已抹去数） */
    val scars: Int,
    /** 还能用来抹伤痕的黄金契约次数（成功数 − 已抹去数） */
    val goldAvailable: Int
)

private const val SIGIL_DAY_MS = 86_400_000L
private const val SIGIL_SCAR_FRESH_MS = 14L * SIGIL_DAY_MS
private const val SIGIL_EMBER_MS = 90L * SIGIL_DAY_MS

/**
 * 阵火 + 伤疤模型：
 * - 颜色只看「最近一次真结果」：成功→金；失败 14 天内→新伤红；失败 90 天内→余烬；更久→灰烬。
 * - 蓝色只属于进行中的契约，不再用来表示「打平」或「愈合」。
 * - 伤痕永久留在阵上，只能靠消耗黄金契约主动抹去。
 */
fun cardSigil(item: HabitItem, now: Long): CardSigil {
    val contract = item.activeContract
    val live = contract?.takeIf { it.status == CONTRACT_ACTIVE }
    val results = item.contractHistory.filter {
        it.status == CONTRACT_SUCCESS || it.status == CONTRACT_FAILED
    }
    val goldCount = results.count { it.status == CONTRACT_SUCCESS }
    val failCount = results.size - goldCount
    val forgiven = item.habit.forgivenScars.coerceAtLeast(0)
    val scars = (failCount - forgiven).coerceAtLeast(0)
    val goldAvailable = (goldCount - forgiven).coerceAtLeast(0)

    val last = results.maxByOrNull { it.verdictAt }
    val sinceLast = if (last != null) (now - last.verdictAt).coerceAtLeast(0L) else Long.MAX_VALUE
    val historyTone = when {
        last == null -> null
        last.status == CONTRACT_SUCCESS && sinceLast <= SIGIL_EMBER_MS -> SigilTone.GOLD
        last.status == CONTRACT_FAILED && sinceLast <= SIGIL_SCAR_FRESH_MS -> SigilTone.RED
        last.status == CONTRACT_FAILED && sinceLast <= SIGIL_EMBER_MS -> SigilTone.EMBER
        else -> SigilTone.ASH
    }
    // 进度：进行中按打卡推进；已有履历时整枚保持满格（履历不因新契约封印而熄灭），
    // 没有任何履历的阵影才按封印倒计时点亮。
    val progress = when {
        live != null -> ContractEngine.sigilProgress(live, item.doneDates, now)
        historyTone != null -> 1f
        contract != null -> ContractEngine.sigilProgress(contract, item.doneDates, now)
        else -> 1f
    }
    val tone = when {
        live != null && progress >= 0.999f -> SigilTone.GOLD
        live != null -> SigilTone.SEAL
        else -> historyTone ?: SigilTone.SEAL
    }
    // 阵影：只属于尚未结束的契约（封印期/待确认）。取消或结束后立刻收走
    val ghost = live == null && contract != null && historyTone == null
    return CardSigil(
        show = live != null || historyTone != null || ghost,
        tone = tone,
        progress = progress,
        ghost = ghost,
        scars = scars,
        goldAvailable = goldAvailable
    )
}
