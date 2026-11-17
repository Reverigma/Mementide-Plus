package com.reverigma.mementideplus.ui.contract

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reverigma.mementideplus.data.repo.EvidenceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

/** 契约打卡状态 */
data class EvidenceUiState(
    val contractId: String = "",
    val photoPath: String = "",       // 可选图片本地路径
    val note: String = "",            // 可选文字备注
    val submittedToday: Boolean = false,  // 今日是否已打卡
    val submitting: Boolean = false,
    val message: String = ""
)

/**
 * 契约打卡（原「证据提交」简化版）：
 * 可选一张图片 + 一段文字，也可什么都不附直接打卡。每日唯一。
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
            val today = com.reverigma.mementideplus.util.DateUtils.todayStr()
            val done = repo.records(contractId).first().any { it.date == today }
            _state.value = _state.value.copy(submittedToday = done)
        }
    }

    fun setNote(n: String) { _state.value = _state.value.copy(note = n) }

    /** 把选中的图片复制到应用私有目录 */
    fun onPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            val f = withContext(Dispatchers.IO) {
                try {
                    val dir = File(appContext.filesDir, "evidence").apply { mkdirs() }
                    val ext = when (appContext.contentResolver.getType(uri)) {
                        "image/png" -> "png"
                        "image/webp" -> "webp"
                        else -> "jpg"
                    }
                    val out = File(dir, "${UUID.randomUUID()}.$ext")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                    }
                    out
                } catch (_: Exception) { null }
            }
            if (f != null) {
                _state.value = _state.value.copy(photoPath = f.absolutePath)
            } else {
                _state.value = _state.value.copy(message = "图片读取失败")
            }
        }
    }

    fun clearPhoto() { _state.value = _state.value.copy(photoPath = "") }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        _state.value = s.copy(submitting = true, message = "")
        viewModelScope.launch {
            repo.submit(s.contractId, s.photoPath, s.note)
            _state.value = _state.value.copy(
                submitting = false,
                submittedToday = true,
                message = "今日已打卡"
            )
        }
    }
}
