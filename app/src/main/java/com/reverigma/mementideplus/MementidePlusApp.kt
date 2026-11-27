package com.reverigma.mementideplus

import android.app.Application
import com.reverigma.mementideplus.reminder.ReminderReceiver
import com.reverigma.mementideplus.util.CrashLog
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MementidePlusApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // 尽早安装全局未捕获异常处理器，后续初始化崩溃也能落盘
        CrashLog.install(this)
        ReminderReceiver.ensureChannel(this)
    }
}
