package com.reverigma.mementideplus.ui.contract

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.reverigma.mementideplus.ui.components.ActionButton
import com.reverigma.mementideplus.ui.components.GlassCard

/**
 * 证据提交（P0 核心）：
 * 显示当日验证码（供视频中比出）；选择视频 → App 计算 SHA-256、记录 GPS/时间戳；
 * 原视频留本地，只入库哈希+时间戳+GPS。
 */
@Composable
fun EvidenceSubmitScreen(
    contractId: String,
    viewModel: EvidenceViewModel,
    modifier: Modifier = Modifier
) {
    val s by viewModel.state.collectAsState()
    val ctx = LocalContext.current

    LaunchedEffect(contractId) { viewModel.start(contractId) }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.onVideoPicked(uri)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) fetchGps(ctx, viewModel)
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("提交今日证据", style = MaterialTheme.typography.headlineSmall)

        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("今日验证码（请在视频中用手比出）", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
                Text(s.todayCode.ifBlank { "----" }, fontSize = 40.sp, color = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("视频证据", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (s.videoPath.isBlank()) "未选择视频" else "已选择（本地留档）",
                    style = MaterialTheme.typography.bodySmall
                )
                if (s.videoHash.isNotBlank()) {
                    Text("SHA-256：${s.videoHash.take(24)}…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                ActionButton(onClick = { videoPicker.launch("video/*") }, text = "选择视频")
            }
        }

        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("位置（与首次同城 10km 内）", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (s.gpsLat != 0.0 || s.gpsLng != 0.0) "GPS：%.5f, %.5f".format(s.gpsLat, s.gpsLng) else "GPS：未获取",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
                ActionButton(onClick = {
                    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        fetchGps(ctx, viewModel)
                    } else {
                        permLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                }, text = "获取位置")
            }
        }

        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                Checkbox(checked = s.refOk, onCheckedChange = viewModel::setRefOk)
                Text("参照物与首次一致（如矿泉水瓶同框）", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(Modifier.height(16.dp))
        ActionButton(onClick = viewModel::submit, text = if (s.submitting) "提交中…" else "提交证据", enabled = !s.submitting)

        if (s.message.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                s.message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (s.lastResult?.valid == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** 取最近一次定位（无权限/无定位则不改动，保持 0,0） */
private fun fetchGps(ctx: Context, vm: EvidenceViewModel) {
    try {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        if (loc != null) vm.setGps(loc.latitude, loc.longitude)
    } catch (_: SecurityException) {
    } catch (_: Exception) {
    }
}
