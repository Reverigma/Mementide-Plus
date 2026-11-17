package com.reverigma.mementideplus.util

import com.reverigma.mementideplus.data.model.CHARITY_POOL
import com.reverigma.mementideplus.data.model.Contract

/**
 * 捐款电子证书生成（失败时）。
 * 离线桩：生成证书文本（含编号/日期/金额/公益机构）；联网后可渲染为图片/PDF。
 */
object CertificateGenerator {

    fun charityName(id: String): String =
        CHARITY_POOL.firstOrNull { it.id == id }?.name ?: id

    fun certificateText(contract: Contract, decidedCharityId: String, decidedAt: Long): String {
        val no = "MPB-" + contract.id.take(8).uppercase()
        val date = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA).format(java.util.Date(decidedAt))
        return """
            |———————————— 捐款电子证书 ————————————
            |
            |证书编号：$no
            |捐款日期：$date
            |捐款金额：¥${contract.depositAmount}
            |受赠机构：${charityName(decidedCharityId)}
            |契约名称：${contract.name.ifBlank { "自律契约" }} / ${contract.periodDays} 天
            |
            |本捐款因未达成上述自律契约，由「强制自律」平台依《预授权捐款协议》
            |自动划转至上述公益机构。划转不可撤销、不可退款。
            |
            |              「强制自律」平台（本地桩凭证）
            |————————————————————————————————
        """.trimMargin()
    }
}
