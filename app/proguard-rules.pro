# R8 混淆规则（release 已开启 minifyEnabled + shrinkResources）
#
# Hilt、Room、Compose、Navigation、ProfileInstaller 均自带 consumer 规则，
# 这里只补本项目里「由系统按清单/类名回调」或「反射边界」需要保留的项。

# 桌面小组件：系统实例化并回调 onUpdate/onReceive 等
-keep class com.reverigma.mementideplus.widget.HabitWidgetProvider { *; }
-keep class com.reverigma.mementideplus.widget.WidgetEntryPoint { *; }

# 广播接收器：提醒、快捷打卡、开机重建闹钟均由系统经清单调用
-keep class com.reverigma.mementideplus.reminder.ReminderReceiver { *; }
-keep class com.reverigma.mementideplus.reminder.QuickCheckReceiver { *; }
-keep class com.reverigma.mementideplus.reminder.BootReceiver { *; }

# Application 入口（同时是 Hilt 根）
-keep class com.reverigma.mementideplus.MementidePlusApp { *; }

# 保留源文件名与行号，线上崩溃栈可按类还原
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
