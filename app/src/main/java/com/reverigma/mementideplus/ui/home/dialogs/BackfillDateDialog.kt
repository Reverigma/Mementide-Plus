package com.reverigma.mementideplus.ui.home.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.util.DateUtils
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * 补录对话框。
 *
 * 普通习惯：可以标记任意一天为已完成/未完成。
 * 契约中的习惯（[contractActive] = true）：**只允许把过去已完成的日期撤回成未完成**，
 * 未完成的日期不能补成已完成，今天也不能在这里改——契约只认现场打卡。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackfillDateDialog(
    habit: Habit,
    contractActive: Boolean = false,
    doneDates: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onConfirm: (date: String, done: Boolean, timestamp: Long) -> Unit
) {
    var showPicker by remember { mutableStateOf(true) }
    var showTimePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(DateUtils.todayStr()) }
    var done by remember { mutableStateOf(true) }
    // 默认时间为"当前时间"
    var hour by remember { mutableStateOf(java.time.LocalTime.now().hour) }
    var minute by remember { mutableStateOf(java.time.LocalTime.now().minute) }

    // 契约模式下的拦截原因（null = 这一天可以撤回）
    val today = DateUtils.todayStr()
    val contractBlockReason: String? = when {
        selectedDate >= today -> "今天还没结束，撤销请直接点卡片。"
        selectedDate !in doneDates -> "这一天没有打卡记录，契约不接受补录。"
        else -> null
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("选择打卡时间") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    hour = timeState.hour
                    minute = timeState.minute
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("取消") } }
        )
    }

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = DateUtils.pickerMillisForDate(selectedDate))
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = {
                    selectedDate = DateUtils.dateFromPickerMillis(state.selectedDateMillis ?: return@TextButton)
                    showPicker = false
                }) { Text("下一步") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
        ) {
            DatePicker(state = state)
        }
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(if (contractActive) "契约打卡 · ${habit.name}" else "补录「${habit.name}」") },
            text = {
                Column {
                    Text("日期：${DateUtils.formatDate(selectedDate)}")
                    Spacer(Modifier.height(12.dp))
                    if (contractActive) {
                        Text("只允许把已经完成的过去日期撤回。未完成的日期不能补成已完成。")
                        Spacer(Modifier.height(10.dp))
                        Text(
                            contractBlockReason ?: "这一天可以撤回。",
                            color = if (contractBlockReason != null) {
                                androidx.compose.material3.MaterialTheme.colorScheme.error
                            } else {
                                androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("打卡时间：${"%02d".format(hour)}:${"%02d".format(minute)}")
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { showTimePicker = true }) { Text("修改") }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("标记为已完成")
                            Spacer(Modifier.width(8.dp))
                            Switch(checked = done, onCheckedChange = { done = it })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !contractActive || contractBlockReason == null,
                    onClick = {
                        if (contractActive) {
                            val timestamp = LocalDateTime.of(
                                LocalDate.parse(selectedDate),
                                LocalTime.of(12, 0)
                            ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            onConfirm(selectedDate, false, timestamp)
                        } else {
                            val timestamp = LocalDateTime.of(
                                LocalDate.parse(selectedDate),
                                LocalTime.of(hour, minute)
                            ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            onConfirm(selectedDate, done, timestamp)
                        }
                    }
                ) { Text(if (contractActive) "撤回" else "保存") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
        )
    }
}
