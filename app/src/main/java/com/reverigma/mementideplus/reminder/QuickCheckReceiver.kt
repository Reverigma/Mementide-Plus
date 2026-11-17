package com.reverigma.mementideplus.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.HabitRecord
import com.reverigma.mementideplus.util.DateUtils
import com.reverigma.mementideplus.widget.HabitWidgetProvider
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking

const val ACTION_QUICK_CHECK = "com.reverigma.mementideplus.action.QUICK_CHECK"
const val EXTRA_QUICK_HABIT_ID = "quick_habit_id"

/**
 * 每日提醒通知里的「顺手打卡」：不打开 App 直接把某个习惯标记为今天完成。
 * - 该习惯有进行中的契约时，走契约打卡（写证据 + 关联习惯记录），保证契约进度同步；
 * - 否则只写习惯记录。
 * 只做「完成」，不做切换，避免误触把已打的卡撤销。
 */
class QuickCheckReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_QUICK_CHECK) return
        val habitId = intent.getStringExtra(EXTRA_QUICK_HABIT_ID) ?: return

        val pendingResult = goAsync()
        try {
            val app = context.applicationContext
            val entryPoint = EntryPointAccessors.fromApplication(app, ReminderEntryPoint::class.java)
            runBlocking {
                val today = DateUtils.todayStr()
                val habit = entryPoint.habitDao().getById(habitId) ?: return@runBlocking
                val active = entryPoint.contractDao().activeForHabit(habitId)
                if (active != null && active.status == CONTRACT_ACTIVE) {
                    // 契约打卡：会同时写入关联习惯的今日记录
                    entryPoint.evidenceRepository().submit(active.id)
                } else {
                    entryPoint.recordDao().upsert(
                        HabitRecord(
                            habitId = habit.id,
                            date = today,
                            done = true,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
            HabitWidgetProvider.updateAll(app)
            // 已处理过这条提醒，撤掉通知，避免继续显示旧的未完成数量
            NotificationManagerCompat.from(app).cancel(ReminderReceiver.NOTIFY_ID_REMINDER)
        } finally {
            pendingResult.finish()
        }
    }
}
