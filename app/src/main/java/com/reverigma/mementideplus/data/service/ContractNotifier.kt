package com.reverigma.mementideplus.data.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.reverigma.mementideplus.MainActivity
import com.reverigma.mementideplus.R
import com.reverigma.mementideplus.data.model.Contract
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 契约预警通知（PRD：距失败 3 天时发送强提醒，告知即将扣款）。
 * 离线桩：仅 App 通知（短信通道需联网，留接口）。
 */
@Singleton
class ContractNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun notifyPreWarning(contract: Contract, daysLeft: Long) {
        ensureChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, 200, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = "你的「${contract.name.ifBlank { "自律契约" }}」还剩 $daysLeft 天。若未达成，" +
            "押金 ¥${contract.depositAmount} 将被划转至公益机构。请尽快打卡。"
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("契约即将到期｜押金即将扣款")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(200, n)
        } catch (_: SecurityException) {
        }
    }

    /** 封印期最后 24 小时：二次确认窗口开启 */
    fun notifyConfirmWindow(contract: Contract) {
        post(
            201,
            "封印即将到期｜最后 24 小时",
            "「${contract.name.ifBlank { "自律契约" }}」的封印只剩最后 24 小时可确认。" +
                "确认后冻结押金 ¥${contract.depositAmount}；逾期未确认将自动解封并退回押金。"
        )
    }

    /** 封印到期未确认：自动解封并退回押金 */
    fun notifyAutoReleased(contract: Contract) {
        post(
            202,
            "封印已解除｜押金已退回",
            "「${contract.name.ifBlank { "自律契约" }}」在最后 24 小时内没有确认，契约已自动作废，" +
                "押金 ¥${contract.depositAmount} 原路退回。"
        )
    }

    private fun post(id: Int, title: String, text: String) {
        ensureChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "契约预警", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "契约到期前的扣款预警"
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    companion object {
        const val CHANNEL_ID = "contract_warning"
    }
}
