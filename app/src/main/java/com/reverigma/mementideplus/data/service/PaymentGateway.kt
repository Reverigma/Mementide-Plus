package com.reverigma.mementideplus.data.service

import javax.inject.Inject
import javax.inject.Singleton

/**
 * 支付网关（PRD：预授权冻结 / 解冻退回 / 划转捐款）。
 * 离线环境无法真连支付宝/微信 → 本桩只做本地状态模拟并返回成功；
 * 接入真实通道时替换实现（接口不变）。
 */
interface PaymentGateway {
    /** 冻结押金（预授权） */
    suspend fun hold(contractId: String, amountYuan: Int): PayResult
    /** 解冻并原路退回（达成） */
    suspend fun release(contractId: String, amountYuan: Int): PayResult
    /** 划转捐款至公益机构（失败） */
    suspend fun donate(contractId: String, amountYuan: Int, charityId: String): PayResult
}

data class PayResult(val ok: Boolean, val message: String = "")

@Singleton
class StubPaymentGateway @Inject constructor() : PaymentGateway {
    override suspend fun hold(contractId: String, amountYuan: Int) =
        PayResult(true, "已冻结 ¥$amountYuan（本地桩）")

    override suspend fun release(contractId: String, amountYuan: Int) =
        PayResult(true, "已原路退回 ¥$amountYuan（本地桩）")

    override suspend fun donate(contractId: String, amountYuan: Int, charityId: String) =
        PayResult(true, "已划转 ¥$amountYuan 至 $charityId（本地桩）")
}
