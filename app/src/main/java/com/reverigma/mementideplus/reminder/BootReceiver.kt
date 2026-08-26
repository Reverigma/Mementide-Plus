package com.reverigma.mementideplus.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reverigma.mementideplus.data.settings.AppSettings

/**
 * 设备重启 / 应用升级后重新挂载每日提醒。
 * AlarmManager 的闹钟不跨重启（setInexactRepeating 不会自动恢复），
 * 没有此 receiver 会导致重启后提醒永久失效（开关却仍显示开启）。
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val app = context.applicationContext
                val settings = AppSettings(app)
                if (settings.reminderEnabled.value) {
                    val parts = settings.reminderTime.value.split(":")
                    ReminderScheduler.schedule(
                        app,
                        parts.getOrNull(0)?.toIntOrNull() ?: 21,
                        parts.getOrNull(1)?.toIntOrNull() ?: 0
                    )
                }
            }
        }
    }
}
