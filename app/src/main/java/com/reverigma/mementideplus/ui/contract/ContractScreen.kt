package com.reverigma.mementideplus.ui.contract

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.data.model.DEPOSIT_OPTIONS
import com.reverigma.mementideplus.ui.components.ActionButton
import com.reverigma.mementideplus.ui.components.GlassCard
import com.reverigma.mementideplus.util.MementideLink

/**
 * 强制自律契约创建流程（P0 骨架）：
 * GOAL → DEPOSIT → CHARITY → AGREE → DONE。
 * 后端/支付为 stub，仅做本地状态流转 + 7天冷静期。
 */
private const val PICK_MIME = "application/json"

@Composable
fun ContractScreen(viewModel: ContractViewModel, modifier: Modifier = Modifier) {
    val d by viewModel.draft.collectAsState()
    val ctx = LocalContext.current
    // Mementide 联动：导入失败率 JSON
    val ratePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val json = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                MementideLink.parseFailureRate(json)?.let { viewModel.applyFailureRate(it) }
            } catch (_: Exception) { }
        }
    }

    Column(modifier.fillMaxSize()) {
        // 顶部：标题 + 关闭
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            TextButton(onClick = { if (d.step != ContractStep.GOAL) viewModel.prev() else viewModel.reset() }) {
                Text(if (d.step != ContractStep.GOAL) "上一步" else "取消")
            }
            Spacer(Modifier.weight(1f))
            Text("发起强制自律契约", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (d.step) {
                ContractStep.GOAL -> GoalStep(
                    value = d.goalValue,
                    onValue = viewModel::setGoalValue,
                    failureRate = d.failureRate,
                    suggestedDeposit = d.suggestedDeposit,
                    onImportFailureRate = { ratePicker.launch(PICK_MIME) }
                )
                ContractStep.DEPOSIT -> DepositStep(amount = d.depositAmount, onAmount = viewModel::setAmount)
                ContractStep.CHARITY -> CharityStep(charities = d.charities)
                ContractStep.AGREE -> AgreeStep(agreed = d.agreed, onAgreed = viewModel::setAgreed)
                ContractStep.DONE -> DoneStep(contractId = d.contractId)
            }
        }

        // 底部操作
        if (d.step != ContractStep.DONE) {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth().padding(20.dp)
            ) {
                if (d.step != ContractStep.AGREE) {
                    ActionButton(onClick = viewModel::next, text = "下一步")
                } else {
                    ActionButton(onClick = viewModel::createContract, text = "同意并进入7天冷静期", enabled = d.agreed)
                }
            }
        }
    }
}

@Composable
private fun GoalStep(
    value: String,
    onValue: (String) -> Unit,
    failureRate: Double?,
    suggestedDeposit: Int?,
    onImportFailureRate: () -> Unit
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("目标类型", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("减重（初期仅支持）", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(14.dp))
            Text("目标数值", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = value,
                onValueChange = onValue,
                label = { Text("如 5") },
                suffix = { Text("kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            Text("周期：30天（初期固定）", style = MaterialTheme.typography.bodyMedium)
        }
    }

    // Mementide 联动：导入失败率作为建议押金参考（不强制）
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("参考 Mementide Plus（可选）", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "从 Mementide Plus 导入失败率，作为建议押金的参考。不导入也可继续。",
                style = MaterialTheme.typography.bodySmall
            )
            if (failureRate != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "失败率 ${(failureRate * 100).toInt()}% → 建议押金 ${suggestedDeposit} 元（已预选）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(10.dp))
            ActionButton(onClick = onImportFailureRate, text = "导入失败率")
        }
    }
}

@Composable
private fun DepositStep(amount: Int, onAmount: (Int) -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("押金金额", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("达成全额退回；未达成将捐给公益机构。", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DEPOSIT_OPTIONS.forEach { a ->
                    ClickablePill(text = "$a 元", selected = amount == a, onClick = { onAmount(a) })
                }
            }
        }
    }
}

@Composable
private fun CharityStep(charities: List<com.reverigma.mementideplus.data.model.Charity>) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("公益机构", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("系统随机分配，不可指定；失败时将从以下2个中随机选1个捐款。", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(14.dp))
            charities.forEach { c ->
                Text("• ${c.name}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun AgreeStep(agreed: Boolean, onAgreed: (Boolean) -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("《预授权捐款协议》", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "我已知晓并同意：未达成目标时，平台将指令支付机构把押金划转至上述公益机构；划转后不可撤销、不可退款；平台不托管资金，仅发起支付指令。创建后有7天冷静期，期间可无理由取消；冷静期结束需二次确认方可激活。",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = agreed, onCheckedChange = onAgreed)
                Text("我已阅读并同意", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun DoneStep(contractId: String?) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("契约已创建", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text("已进入 7 天冷静期，期间可无理由取消。冷静期结束需二次确认方可激活。", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Text("契约编号：${contractId?.take(8).orEmpty()}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** 押金档位可选胶囊 */
@Composable
private fun ClickablePill(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(c.surface.copy(alpha = if (selected) 0.60f else 0.40f))
            .border(1.dp, if (selected) c.primary else c.outline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) c.primary else c.onSurface
        )
    }
}
