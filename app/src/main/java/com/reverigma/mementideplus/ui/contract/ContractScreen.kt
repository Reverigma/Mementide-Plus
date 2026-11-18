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
import androidx.compose.material3.Slider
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
import com.reverigma.mementideplus.data.repo.FailureRateResult
import com.reverigma.mementideplus.ui.components.ActionButton
import com.reverigma.mementideplus.ui.components.AppCard
import kotlin.math.roundToInt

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
                    minWeeklyFloor = d.minWeeklyFloor,
                    onMinWeekly = viewModel::setMinWeekly
                )
                ContractStep.DEPOSIT -> DepositStep(amount = d.depositAmount, onAmount = viewModel::setAmount)
                ContractStep.CHARITY -> CharityStep(charities = d.charities)
                ContractStep.AGREE -> AgreeStep(agreed = d.agreed, onAgreed = viewModel::setAgreed)
                ContractStep.DONE -> DoneStep(contractId = d.contractId)
            }

            // 最下方：根据过往打卡记录给一句激励 / 警醒（仅第一步显示）
            if (d.step == ContractStep.GOAL) {
                MotivationHint(rate)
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
                    ActionButton(onClick = viewModel::createContract, text = "同意并封印 7 天", enabled = d.agreed)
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
    minWeeklyFloor: Int,
    onMinWeekly: (Int) -> Unit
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

            Text("每周最低打卡次数：$minWeekly 次", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                if (minWeeklyFloor > 1) {
                    "周期结束时，若平均每周打卡不足此次数则判负（押金捐出）。升格后不能低于该习惯的每周目标（$minWeeklyFloor 次），只能更高。"
                } else {
                    "周期结束时，若平均每周打卡不足此次数则判负（押金捐出）。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            if (minWeeklyFloor >= 7) {
                Text(
                    "已锁定为每周 7 次（习惯当前目标）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                // 下限＝习惯当前每周目标，只能往上调，不能用来绕过立契门槛
                Slider(
                    value = minWeekly.toFloat(),
                    onValueChange = { onMinWeekly(it.roundToInt()) },
                    valueRange = minWeeklyFloor.toFloat()..7f,
                    steps = (7 - minWeeklyFloor) - 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 依据最近 30 天打卡数据给一句短提示（数据不足时说句轻的） */
@Composable
private fun MotivationHint(rate: FailureRateResult?) {
    val days = rate?.windowDays ?: 30
    val r = rate?.rate
    val text = when {
        r == null -> "记录还不多，先跑起来——完成比完美重要。"
        r <= 0.2 -> "最近 $days 天你几乎都做到了，这次也稳住。"
        r <= 0.5 -> "最近 $days 天完成得还不错，别在最后一周松劲。"
        else -> "最近 $days 天有 ${(r * 100).toInt()}% 的日子没做到，这次把目标定小一点更容易坚持。"
    }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (r != null && r > 0.5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

@Composable
private fun DepositStep(amount: Int, onAmount: (Int) -> Unit) {
    // 输入框文本与金额双向同步：点快捷胶囊时 reset
    var text by remember(amount) { mutableStateOf(amount.toString()) }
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
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(6)
                    text = digits
                    digits.toIntOrNull()?.let(onAmount)
                },
                label = { Text("自定义金额（元）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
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
                "我已知晓并同意：未达成目标时，平台将指令支付机构把押金划转至上述公益机构；划转后不可撤销、不可退款；平台不托管资金，仅发起支付指令。创建后契约封印 7 天，期间认输可退回押金；最后 24 小时才可确认激活，逾期未确认将自动解封并退回押金。",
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
            Text("契约已封印 7 天，期间认输可退回押金。最后 24 小时才可确认激活；逾期未确认会自动作废、押金退回。", style = MaterialTheme.typography.bodySmall)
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
