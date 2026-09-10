package com.reverigma.mementideplus.ui.contract

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reverigma.mementideplus.data.model.EvidenceRecord
import com.reverigma.mementideplus.data.repo.EvidenceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

/** 证据提交状态 */
data class EvidenceUiState(
    val contractId: String = "",
    val todayCode: String = "",
    val videoPath: String = "",
    val videoHash: String = "",
    val gpsLat: Double = 0.0,
    val gpsLng: Double = 0.0,
    val refOk: Boolean = true,
    val submitting: Boolean = false,
    val lastResult: EvidenceRecord? = null,
    val message: String = ""
)

/**
 * 证据上传（P0 核心）：
 * 当日验证码 → 选择视频（本地留档）→ 计算 SHA-256 → 取 GPS → 提交（防作弊校验）。
 */
@HiltViewModel
class EvidenceViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repo: EvidenceRepository
) : ViewModel() {

    private val _state = MutableStateFlow(EvidenceUiState())
    val state: StateFlow<EvidenceUiState> = _state

    fun start(contractId: String) {
        if (_state.value.contractId == contractId) return
        _state.value = EvidenceUiState(contractId = contractId)
        viewModelScope.launch {
            val code = repo.todayCode(contractId)
            _state.value = _state.value.copy(todayCode = code)
        }
    }

    fun setRefOk(ok: Boolean) { _state.value = _state.value.copy(refOk = ok) }

    /** 把选中的视频复制到应用私有目录（原视频留本地，不入库路径以外的内容） */
    fun onVideoPicked(uri: Uri) {
        viewModelScope.launch {
            val f = withContext(Dispatchers.IO) {
                try {
                    val dir = File(appContext.filesDir, "evidence").apply { mkdirs() }
                    val out = File(dir, "${UUID.randomUUID()}.mp4")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                    }
                    out
                } catch (_: Exception) { null }
            }
            if (f != null) {
                val hash = com.reverigma.mementideplus.util.EvidenceUtils.sha256(f)
                _state.value = _state.value.copy(videoPath = f.absolutePath, videoHash = hash)
            } else {
                _state.value = _state.value.copy(message = "视频读取失败")
            }
        }
    }

    /** 设置 GPS（由界面读取后传入；未取到用 0,0） */
    fun setGps(lat: Double, lng: Double) { _state.value = _state.value.copy(gpsLat = lat, gpsLng = lng) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        _state.value = s.copy(submitting = true, message = "")
        viewModelScope.launch {
            val file = s.videoPath.takeIf { it.isNotBlank() }?.let { File(it) }
            val rec = repo.submit(s.contractId, file, s.gpsLat, s.gpsLng, s.todayCode, s.refOk)
            _state.value = _state.value.copy(
                submitting = false,
                lastResult = rec,
                message = if (rec.valid) "提交成功（有效）" else "本次作废：${rec.voidReason}"
            )
        }
    }
}
