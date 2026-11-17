package com.reverigma.mementideplus.ui.contract

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.repo.ContractRepository
import com.reverigma.mementideplus.data.service.ContractEngine
import com.reverigma.mementideplus.util.CertificateGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 我的契约：列表 + 状态 + 冷却倒计时 + 二次确认/取消 + 证据/证书入口。
 * 打开时跑一次 [ContractRepository.refresh]（推进状态、到判定点则执行）。
 */
@HiltViewModel
class ContractListViewModel @Inject constructor(
    private val repo: ContractRepository
) : ViewModel() {

    data class ContractRow(
        val contract: Contract,
        val needConfirm: Boolean,   // 冷却期已过、待二次确认
        val canCancel: Boolean,     // 冷静期内可取消
        val canSubmitEvidence: Boolean, // 进行中可提交证据
        val daysLeft: Long,
        val certificate: String     // 失败时生成的捐款证书文本
    )

    /** 证书弹窗内容（null=不显示） */
    private val _certificate = MutableStateFlow<String?>(null)
    val certificate: StateFlow<String?> = _certificate

    init { viewModelScope.launch { repo.refresh() } }

    val contracts: StateFlow<List<ContractRow>> = repo.contracts()
        .map { list ->
            val now = System.currentTimeMillis()
            list.map { c ->
                ContractRow(
                    contract = c,
                    needConfirm = c.status == CONTRACT_PENDING_CONFIRM,
                    canCancel = c.status == CONTRACT_COOLING,
                    canSubmitEvidence = c.status == CONTRACT_ACTIVE,
                    daysLeft = ContractEngine.daysLeft(c, now),
                    certificate = if (c.status == "failed" && c.verdictAt > 0)
                        CertificateGenerator.certificateText(c, c.decidedCharityId, c.verdictAt) else ""
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refresh() { viewModelScope.launch { repo.refresh() } }

    fun confirmActivate(id: String) {
        viewModelScope.launch { if (repo.activate(id)) repo.refresh() }
    }

    fun cancelContract(id: String) {
        viewModelScope.launch { if (repo.cancel(id)) repo.refresh() }
    }

    /** 进行中契约主动认输 → 立即判负捐款 */
    fun surrenderContract(id: String) {
        viewModelScope.launch { if (repo.surrender(id)) repo.refresh() }
    }

    fun showCertificate(text: String) { _certificate.value = text }
    fun dismissCertificate() { _certificate.value = null }
}
