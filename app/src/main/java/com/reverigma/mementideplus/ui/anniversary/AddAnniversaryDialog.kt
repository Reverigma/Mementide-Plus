package com.reverigma.mementideplus.ui.anniversary

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.data.model.Anniversary
import com.reverigma.mementideplus.data.model.CALENDAR_LUNAR
import com.reverigma.mementideplus.data.model.CALENDAR_SOLAR
import com.reverigma.mementideplus.data.model.REPEAT_MONTHLY
import com.reverigma.mementideplus.data.model.REPEAT_NONE
import com.reverigma.mementideplus.data.model.REPEAT_YEARLY
import com.reverigma.mementideplus.ui.components.ActionButton
import com.reverigma.mementideplus.ui.components.ColorPickerRow
import com.reverigma.mementideplus.ui.components.IconPicker
import com.reverigma.mementideplus.ui.home.ImagePickRow
import com.reverigma.mementideplus.util.DateUtils
import com.reverigma.mementideplus.util.ImageStore
import com.reverigma.mementideplus.util.LunarCalendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAnniversaryDialog(
    initial: Anniversary? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, iconName: String, colorInt: Int, date: String, repeat: String, note: String, calendarType: String, imagePath: String) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var iconName by remember(initial?.id) { mutableStateOf(initial?.iconName?.takeIf { it.isNotBlank() } ?: "cake") }
    var color by remember(initial?.id) { mutableStateOf(initial?.colorInt ?: 0xFFE11D48.toInt()) }
    var date by remember(initial?.id) { mutableStateOf(initial?.date ?: DateUtils.todayStr()) }
    var repeat by remember(initial?.id) { mutableStateOf(initial?.repeatType ?: REPEAT_YEARLY) }
    var note by remember(initial?.id) { mutableStateOf(initial?.note ?: "") }
    var calendarType by remember(initial?.id) { mutableStateOf(initial?.calendarType ?: CALENDAR_SOLAR) }
    var imagePath by remember(initial?.id) { mutableStateOf(initial?.imagePath ?: "") }
    // 农历选择：月份 1-12、日 1-30。
    // 注意：公历 date 是 "yyyy-MM-dd"，农历 date 存 "MM-dd"——不能用同一套 split 解析，
    // 否则编辑公历纪念日时会拿年份当农历月份，导致 LunarCalendar.lunarLabel 数组越界崩溃。
    val initialLunar = remember(initial?.id) {
        if (initial?.calendarType == CALENDAR_LUNAR) {
            val parts = initial.date.split("-")
            Pair(
                parts.getOrNull(0)?.toIntOrNull()?.coerceIn(1, 12) ?: 1,
                parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 30) ?: 1
            )
        } else {
            // 公历/新建：把当前选择的公历日期转成农历作为默认值，用户可再改
            val solar = try {
                DateUtils.parse(initial?.date ?: DateUtils.todayStr())
            } catch (_: Exception) {
                java.time.LocalDate.now()
            }
            val l = LunarCalendar.solarToLunar(solar)
            Pair(l[1].coerceIn(1, 12), l[2].coerceIn(1, 30))
        }
    }
    var lunarMonth by remember(initial?.id) { mutableStateOf(initialLunar.first) }
    var lunarDay by remember(initial?.id) { mutableStateOf(initialLunar.second) }
    var showPicker by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            ImageStore.saveFromUri(context, uri, "anniversary_images")?.let { newPath ->
                if (newPath != imagePath) ImageStore.deleteFile(imagePath)
                imagePath = newPath
            }
        }
    }

    val colors = listOf(
        0xFFE11D48, 0xFF4F46E5, 0xFF0EA5E9, 0xFF10B981,
        0xFFF59E0B, 0xFFEF4444, 0xFF8B5CF6, 0xFFEC4899
    ).map { it.toInt() }
    // 农历月/日下拉展开状态
    var lunarMonthMenu by remember { mutableStateOf(false) }
    var lunarDayMenu by remember { mutableStateOf(false) }

    if (showPicker && calendarType == CALENDAR_SOLAR) {
        val state = rememberDatePickerState(initialSelectedDateMillis = DateUtils.epochMillisForDate(date))
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    date = DateUtils.fromEpochMillis(state.selectedDateMillis ?: return@TextButton)
                    showPicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("取消") } }
        ) {
            DatePicker(state = state)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        title = { Text(if (initial == null) "新建纪念日" else "编辑纪念日") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
                Text("历法", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = calendarType == CALENDAR_SOLAR,
                        onClick = {
                            if (calendarType == CALENDAR_LUNAR) {
                                // 农历 → 公历：date 存的是 "MM-dd"，需先合成完整公历日期
                                // （否则下方 formatDate / DatePicker 对 "MM-dd" 解析会 DateTimeParseException 崩溃）
                                date = try {
                                    DateUtils.format(
                                        LunarCalendar.lunarToSolar(
                                            java.time.LocalDate.now().year,
                                            lunarMonth,
                                            lunarDay
                                        )
                                    )
                                } catch (_: Exception) {
                                    DateUtils.todayStr()
                                }
                            }
                            calendarType = CALENDAR_SOLAR
                        },
                        label = { Text("公历") }
                    )
                    FilterChip(
                        selected = calendarType == CALENDAR_LUNAR,
                        onClick = { calendarType = CALENDAR_LUNAR },
                        label = { Text("农历") }
                    )
                }
                Text("图标", style = MaterialTheme.typography.labelMedium)
                IconPicker(
                    selectedIconName = iconName,
                    onIconSelected = { iconName = it }
                )
                Text("颜色", style = MaterialTheme.typography.labelMedium)
                ColorPickerRow(
                    selected = color,
                    colors = colors,
                    onSelected = { color = it }
                )
                if (calendarType == CALENDAR_SOLAR) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("日期：${DateUtils.formatDate(date)}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { showPicker = true }) { Text("选择日期") }
                    }
                } else {
                    // 农历月/日：紧凑下拉选择
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box {
                            TextButton(onClick = { lunarMonthMenu = true }) {
                                Text(LunarCalendar.lunarLabel(lunarMonth, 1).substringBefore("月") + "月")
                                Icon(Icons.Filled.ArrowDropDown, null, modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = lunarMonthMenu, onDismissRequest = { lunarMonthMenu = false }) {
                                (1..12).forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(LunarCalendar.lunarLabel(m, 1).substringBefore("月") + "月") },
                                        onClick = { lunarMonth = m; lunarMonthMenu = false }
                                    )
                                }
                            }
                        }
                        Box {
                            TextButton(onClick = { lunarDayMenu = true }) {
                                Text(LunarCalendar.lunarLabel(1, lunarDay).substringAfter("月"))
                                Icon(Icons.Filled.ArrowDropDown, null, modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = lunarDayMenu, onDismissRequest = { lunarDayMenu = false }) {
                                (1..30).forEach { d ->
                                    DropdownMenuItem(
                                        text = { Text(LunarCalendar.lunarLabel(1, d).substringAfter("月")) },
                                        onClick = { lunarDay = d; lunarDayMenu = false }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            LunarCalendar.lunarLabel(lunarMonth, lunarDay),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text("重复", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(REPEAT_YEARLY to "每年", REPEAT_MONTHLY to "每月", REPEAT_NONE to "不重复").forEach { (v, l) ->
                        FilterChip(selected = repeat == v, onClick = { repeat = v }, label = { Text(l) })
                    }
                }
                if (calendarType == CALENDAR_LUNAR && repeat == REPEAT_MONTHLY) {
                    Text(
                        "提示：农历「每月」将按每月同一天（农历日）处理。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
                ImagePickRow(
                    imagePath = imagePath,
                    onPick = { imagePicker.launch("image/*") },
                    onRemove = { ImageStore.deleteFile(imagePath); imagePath = "" }
                )
            }
        },
        confirmButton = {
            ActionButton(
                onClick = {
                    val finalDate = if (calendarType == CALENDAR_LUNAR) {
                        "%02d-%02d".format(lunarMonth, lunarDay)
                    } else {
                        date
                    }
                    onConfirm(name.trim(), iconName, color, finalDate, repeat, note.trim(), calendarType, imagePath)
                },
                text = if (initial == null) "创建" else "保存",
                icon = null,
                enabled = name.isNotBlank()
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
