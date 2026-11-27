package com.reverigma.mementideplus.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.reverigma.mementideplus.BuildConfig
import com.reverigma.mementideplus.reminder.ReminderScheduler
import com.reverigma.mementideplus.ui.components.DockClearance
import com.reverigma.mementideplus.ui.settings.sections.AdvancedModeSection
import com.reverigma.mementideplus.ui.settings.sections.AppLockSection
import com.reverigma.mementideplus.ui.settings.sections.AppearanceSection
import com.reverigma.mementideplus.ui.settings.sections.BackgroundImageSection
import com.reverigma.mementideplus.ui.settings.sections.BackupSection
import com.reverigma.mementideplus.ui.settings.sections.CardDetailSection
import com.reverigma.mementideplus.ui.settings.sections.ContractModeSection
import com.reverigma.mementideplus.ui.settings.sections.DiagnosticsSection
import com.reverigma.mementideplus.ui.settings.sections.FeedbackSection
import com.reverigma.mementideplus.ui.settings.sections.GuideSection
import com.reverigma.mementideplus.ui.settings.sections.PosterSection
import com.reverigma.mementideplus.ui.settings.sections.ReminderSection
import com.reverigma.mementideplus.ui.settings.sections.ShareSection
import com.reverigma.mementideplus.ui.settings.sections.StatsViewSection
import com.reverigma.mementideplus.ui.settings.sections.UpdateSection
import com.reverigma.mementideplus.util.CrashLog
import com.reverigma.mementideplus.util.DateUtils
import com.reverigma.mementideplus.util.ImageStore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val appLockEnabled by viewModel.appLockEnabled.collectAsState()
    val hasPin by viewModel.hasPin.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val reminderEnabled by viewModel.reminderEnabled.collectAsState()
    val reminderTime by viewModel.reminderTime.collectAsState()
    val advancedMode by viewModel.advancedMode.collectAsState()
    val cardDetail by viewModel.cardDetail.collectAsState()
    val contractMode by viewModel.contractMode.collectAsState()
    val contractModeWarning by viewModel.contractModeWarning.collectAsState()
    val statsMonthCalendar by viewModel.statsMonthCalendar.collectAsState()
    val statsHeatmap by viewModel.statsHeatmap.collectAsState()
    val statsViewOrder by viewModel.statsViewOrder.collectAsState()
    val posterTap by viewModel.posterTap.collectAsState()
    val updateSource by viewModel.updateSource.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val appBgImage by viewModel.appBackgroundImage.collectAsState()
    var showSetPin by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    // 状态提示 4 秒后自动消失
    LaunchedEffect(status) {
        if (status != null) {
            kotlinx.coroutines.delay(4000)
            status = null
        }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun scheduleReminder() {
        val parts = viewModel.reminderTime.value.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 21
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        ReminderScheduler.schedule(context, hour, minute)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setReminderEnabled(true)
            scheduleReminder()
            status = "已开启每日提醒"
        } else {
            status = "需要通知权限才能开启提醒"
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            try {
                val json = viewModel.exportData()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                status = "已导出备份"
            } catch (e: Exception) {
                CrashLog.record("settings.backup-export", e)
                status = "导出失败：${e.message}"
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                val n = viewModel.importData(json)
                status = "已导入 $n 条记录"
            } catch (e: Exception) {
                CrashLog.record("settings.backup-import", e)
                status = "导入失败：${e.message}"
            }
        }
    }

    // 自定义软件背景图
    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val newPath = ImageStore.saveFromUri(context, uri, "app_background")
            if (newPath != null) {
                if (appBgImage.isNotBlank() && appBgImage != newPath) ImageStore.deleteFile(appBgImage)
                viewModel.setAppBackgroundImage(newPath)
                status = "已设置背景图"
            } else {
                status = "设置背景图失败"
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // 标题在内容流内（不占额外区域、不遮挡），底部给悬浮 Dock 留出可视空间
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = DockClearance)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "设置",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "个性化你的 Mementide Plus",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            ContractModeSection(
                enabled = contractMode,
                onToggle = viewModel::requestContractMode,
                warningVisible = contractModeWarning,
                onConfirmDisable = viewModel::confirmDisableContractMode,
                onDismissWarning = viewModel::dismissContractModeWarning
            )

            AppearanceSection(
                themeMode = themeMode,
                onSelectTheme = viewModel::setThemeMode
            )

            BackgroundImageSection(
                imagePath = appBgImage,
                onPick = { bgPicker.launch("image/*") },
                onRemove = {
                    ImageStore.deleteFile(appBgImage)
                    viewModel.setAppBackgroundImage("")
                    status = "已移除背景图"
                }
            )

            AppLockSection(
                enabled = appLockEnabled,
                hasPin = hasPin,
                onToggle = viewModel::setAppLockEnabled,
                onChangePin = { showSetPin = true },
                onRemovePin = viewModel::removePin
            )

            ReminderSection(
                enabled = reminderEnabled,
                time = reminderTime,
                onToggle = { checked ->
                    if (checked) {
                        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            viewModel.setReminderEnabled(true)
                            scheduleReminder()
                        } else {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        viewModel.setReminderEnabled(false)
                        ReminderScheduler.cancel(context)
                    }
                },
                onEditTime = { showTimePicker = true }
            )

            AdvancedModeSection(
                enabled = advancedMode,
                onToggle = viewModel::setAdvancedMode
            )

            CardDetailSection(
                enabled = cardDetail,
                onToggle = viewModel::setCardDetail
            )

            GuideSection(onReplay = viewModel::resetGuide)

            StatsViewSection(
                monthCalendar = statsMonthCalendar,
                heatmap = statsHeatmap,
                viewOrder = statsViewOrder,
                onMonthCalendarChange = viewModel::setStatsMonthCalendar,
                onHeatmapChange = viewModel::setStatsHeatmap,
                onSetViewOrder = viewModel::setStatsViewOrder
            )

            PosterSection(
                enabled = posterTap,
                onToggle = viewModel::setPosterTap
            )

            ShareSection(updateSource = updateSource)

            FeedbackSection()

            UpdateSection(
                updateState = updateState,
                updateSource = updateSource,
                onCheck = { viewModel.checkForUpdates(BuildConfig.VERSION_NAME) },
                onSetSource = viewModel::setUpdateSource
            )

            BackupSection(
                onExport = { exportLauncher.launch("mementide-plus-backup-${DateUtils.todayStr()}.json") },
                onImport = { importLauncher.launch(arrayOf("application/json")) }
            )

            DiagnosticsSection(onStatus = { status = it })

            status?.let {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        it,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val initial = viewModel.reminderTime.value.split(":")
        val timeState = rememberTimePickerState(
            initialHour = initial.getOrNull(0)?.toIntOrNull() ?: 21,
            initialMinute = initial.getOrNull(1)?.toIntOrNull() ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val hh = "%02d".format(timeState.hour)
                    val mm = "%02d".format(timeState.minute)
                    viewModel.setReminderTime("$hh:$mm")
                    scheduleReminder()
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("取消") } },
            text = { TimePicker(state = timeState) }
        )
    }

    if (showSetPin) {
        SetPinDialog(
            title = if (hasPin) "更改 PIN" else "设置 PIN",
            onDismiss = { showSetPin = false },
            onConfirm = { pin ->
                viewModel.setPin(pin)
                if (!appLockEnabled) viewModel.setAppLockEnabled(true)
                showSetPin = false
            }
        )
    }

    UpdateStateDialogs(
        updateState = updateState,
        onDismiss = viewModel::dismissUpdate,
        onStartDownload = viewModel::startDownload,
        onStatus = { status = it }
    )
}
