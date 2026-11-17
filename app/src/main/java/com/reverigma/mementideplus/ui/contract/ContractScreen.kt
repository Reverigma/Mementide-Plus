package com.reverigma.mementideplus.ui.contract

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.reverigma.mementideplus.data.model.DEPOSIT_OPTIONS
import com.reverigma.mementideplus.data.repo.FailureRateRepository
import com.reverigma.mementideplus.data.repo.FailureRateResult
import com.reverigma.mementideplus.ui.components.ActionButton
import com.reverigma.mementideplus.ui.components.AppCard

/**
 * 强制自律契约创建流程：
 * GOAL（名称/每周次数）→ DEPOSIT → CHARITY → AGREE → DONE。
 * 两种入口：mode a（initialHabitId=null）创建新习惯+契约；mode b（initialHabitId 非空）升级已有习惯为契约（名称预填锁定）。
 * 后端/支付为 stub，仅做本地状态流转 + 7天冷静期。
 */
@Composable
fun ContractScreen(
    viewModel: ContractViewModel,
    modifier: Modifier = Modifier,
    initialHabitId: String? = null,
    initialName: String? = null,
    onBack: () -> Unit = {}
) {
    val d by viewModel.draft.collectAsState()
    val rate by viewModel.failureRate.collectAsState()
    LaunchedEffect(initialHabitId, initialName) {
        if (!initialHabitId.isNullOrEmpty()) viewModel.startWithHabit(initialHabitId, initialName.orEmpty())
        viewModel.loadInit()
    }

    Column(modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            TextButton(
                onClick = {
                    if (d.step != ContractStep.GOAL) {
                        viewModel.prev()
                    } else {
                        viewModel.reset()
                        onBack()
                    }
                }
            ) {
                Text(if (d.step != ContractStep.GOAL) "上一步" else "返回")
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
                    name = d.name,
                    onName = viewModel::setName,
                    nameLocked = d.nameLocked,
                    minWeekly = d.minWeeklySubmits,
                    onMinWeekly = viewModel::setMinWeekly,
                    rate = rate,
                    deposit = d.depositAmount,
                    onApplySuggested = viewModel::applySuggestedDeposit
                )
                ContractStep.DEPOSIT -> DepositStep(amount = d.depositAmount, onAmount = viewModel::setAmount)
                ContractStep.CHARITY -> CharityStep(charities = d.charities)
                ContractStep.AGREE -> AgreeStep(agreed = d.agreed, onAgreed = viewModel::setAgreed)
                ContractStep.DONE -> DoneStep(contractId = d.contractId)
            }
        }

        if (d.step != ContractStep.DONE) {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth().padding(20.dp)
            ) {
                if (d.step != ContractStep.AGREE) {
                    ActionButton(onClick = viewModel::next, text = "下一步", enabled = d.step != ContractStep.GOAL || d.name.isNotBlank())
                } else {
                    ActionButton(onClick = viewModel::createContract, text = "同意并进入7天冷静期", enabled = d.agreed)
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth().padding(20.dp)
            ) {
                ActionButton(
                    onClick = {
                        viewModel.reset()
                        onBack()
                    },
                    text = "完成"
                )
            }
        }
    }
}

@Composable
private fun GoalStep(
    name: String,
    onName: (String) -> Unit,
    nameLocked: Boolean,
    minWeekly: Int,
    onMinWeekly: (Int) -> Unit,
    rate: FailureRateResult?,
    deposit: Int,
    onApplySuggested: () -> Unit
) {
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("契约名称", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = onName,
                label = { Text(if (nameLocked) "升级已有习惯" else "如：每天健身") },
                enabled = !nameLocked,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))

            Text("每周最低打卡次数", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "周期结束时，若平均每周打卡不足此次数则判负（押金捐出）。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..7).forEach { n ->
                    ClickablePill(text = "$n 次", selected = minWeekly == n, onClick = { onMinWeekly(n) })
                }
            }
        }
    }

    // 失败率：由本机最近 30 天的打卡数据算出，作为建议押金的参考
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("参考你的打卡记录", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            val r = rate
            val fr = r?.rate
            if (fr == null) {
                Text(
                    "打卡数据还不够（不足一周），暂时无法估算失败率。继续创建也可以。",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                val sug = FailureRateRepository.suggestDeposit(fr)
                Text(
                    "最近 ${r.windowDays} 天：应打卡 ${r.expected.toInt()} 次，实际 ${r.actual} 次",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "自律失败率 ${(fr * 100).toInt()}% → 建议押金 $sug 元",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                ActionButton(
                    onClick = onApplySuggested,
                    text = if (deposit == sug) "已采用建议押金 $sug 元" else "采用建议押金 $sug 元",
                    enabled = deposit != sug
                )
            }
        }
    }
}

@Composable
private fun DepositStep(amount: Int, onAmount: (Int) -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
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
    AppCard(Modifier.fillMaxWidth()) {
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
    AppCard(Modifier.fillMaxWidth()) {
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
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("契约已创建", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text("已进入 7 天冷静期，期间可无理由取消。冷静期结束需二次确认方可激活。", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Text("契约编号：${contractId?.take(8).orEmpty()}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** 押金/次数可选胶囊 */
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
