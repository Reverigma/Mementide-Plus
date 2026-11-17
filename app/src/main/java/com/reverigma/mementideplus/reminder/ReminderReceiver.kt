package com.reverigma.mementideplus.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.reverigma.mementideplus.MainActivity
import com.reverigma.mementideplus.R
import com.reverigma.mementideplus.data.dao.HabitRecordDao
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.data.settings.AppSettings
import com.reverigma.mementideplus.util.AnniversaryCountdown
import com.reverigma.mementideplus.util.DateUtils
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking

/**
 * 每日提醒：打卡提醒 + 纪念日当天提醒。
 * 打卡提醒的文案按当前数据生成（契约剩余天数 / 连续天数 / 昨天漏打），并附带最多 3 个「顺手打卡」按钮。
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val settings = AppSettings(context.applicationContext)
        if (!settings.reminderEnabled.value) return

        val pendingResult = goAsync()
        try {
            val app = context.applicationContext
            val entryPoint = EntryPointAccessors.fromApplication(app, ReminderEntryPoint::class.java)
            val habitDao = entryPoint.habitDao()
            val recordDao = entryPoint.recordDao()
            val anniDao = entryPoint.anniversaryDao()
            val contractDao = entryPoint.contractDao()

            val today = DateUtils.todayStr()

            // 打卡提醒：今天还有多少未完成的习惯
            runBlocking {
                val habits = habitDao.getAll()
                val doneIds = recordDao.getDoneHabitIds(today).toSet()
                val undone = habits.filter { it.id !in doneIds }
                if (undone.isNotEmpty()) {
                    val activeContract = contractDao.getAll().firstOrNull { it.status == CONTRACT_ACTIVE }
                    notify(
                        app,
                        id = NOTIFY_ID_REMINDER,
                        title = "今日打卡提醒",
                        text = buildReminderText(habits, undone, activeContract, recordDao, today),
                        appSettings = settings,
                        quickCheckHabits = undone
                    )
                }

                // 纪念日提醒：今天到期的纪念日
                val annis = anniDao.getAll()
                val todayAnniversaries = annis.filter {
                    AnniversaryCountdown.countdownDays(it, today) == 0L
                }
                if (todayAnniversaries.isNotEmpty()) {
                    val names = todayAnniversaries.joinToString("、") { it.name }
                    notify(
                        app,
                        id = NOTIFY_ID_ANNIVERSARY,
                        title = "纪念日提醒",
                        text = "今天是 $names，别忘了庆祝一下 🎉",
                        appSettings = settings
                    )
                }
            }
        } finally {
            pendingResult.finish()
        }
    }

    /** 按当前数据挑一句最相关的提醒，而不是固定的「还有 N 个未打卡」 */
    private suspend fun buildReminderText(
        habits: List<Habit>,
        undone: List<Habit>,
        activeContract: Contract?,
        recordDao: HabitRecordDao,
        today: String
    ): String {
        val undoneIds = undone.map { it.id }.toSet()

        // 1. 契约今天还没打 → 最优先（有真实成本）
        if (activeContract != null && activeContract.linkedHabitId in undoneIds) {
            val end = activeContract.activatedAt + activeContract.periodDays * DAY_MS
            val daysLeft = ((end - System.currentTimeMillis() + DAY_MS - 1) / DAY_MS).coerceAtLeast(0)
            val name = activeContract.name.ifBlank { "契约" }
            return if (daysLeft > 0) {
                "契约「$name」还剩 $daysLeft 天，今天还差 1 次打卡"
            } else {
                "契约「$name」今天到期，还差最后 1 次打卡"
            }
        }

        // 2. 快断掉的连续天数
        val streak = undone.mapNotNull { h ->
            val s = DateUtils.currentStreak(recordDao.getDoneDates(h.id).toSet(), today)
            if (s >= 3) h to s else null
        }.maxByOrNull { it.second }
        if (streak != null) {
            return "「${streak.first.name}」连续 ${streak.second} 天了，别在今天断"
        }

        // 3. 昨天漏打（只算每天都要求的习惯，避免「每周 3 次」被冤枉）
        val yesterday = DateUtils.minusDays(today, 1)
        val yesterdayDone = recordDao.getDoneHabitIds(yesterday).toSet()
        val todayStart = System.currentTimeMillis() - DAY_MS
        val missedYesterday = habits.count {
            it.id !in yesterdayDone && it.createdAt < todayStart && it.targetPerWeek >= 7
        }
        if (missedYesterday > 0) {
            return "昨天漏了 $missedYesterday 个，今天补得回来（还差 ${undone.size} 个）"
        }

        return if (undone.size == 1) "还有 1 个习惯未打卡，去完成吧"
        else "还有 ${undone.size} 个习惯未打卡，去完成吧"
    }

    private fun notify(
        context: Context,
        id: Int,
        title: String,
        text: String,
        appSettings: AppSettings,
        quickCheckHabits: List<Habit> = emptyList()
    ) {
        val channelId = CHANNEL_ID
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        // 最多 3 个「顺手打卡」按钮，直接写记录，不用进 App
        quickCheckHabits.take(3).forEachIndexed { index, habit ->
            val checkIntent = Intent(context, QuickCheckReceiver::class.java).apply {
                action = ACTION_QUICK_CHECK
                putExtra(EXTRA_QUICK_HABIT_ID, habit.id)
            }
            val checkPending = PendingIntent.getBroadcast(
                context, 2000 + index, checkIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, habit.name.take(8), checkPending)
        }

        val notification = builder.build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // 权限被拒则静默
        }
    }

    companion object {
        const val CHANNEL_ID = "daily_reminder"
        const val NOTIFY_ID_REMINDER = 100
        const val NOTIFY_ID_ANNIVERSARY = 101
        private const val DAY_MS = 24L * 60 * 60 * 1000

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "每日提醒",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "习惯打卡与纪念日提醒"
                }
                context.getSystemService(NotificationManager::class.java)
                    ?.createNotificationChannel(channel)
            }
        }
    }
}
