package com.reverigma.mementideplus.ui.home.dialogs

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reverigma.mementideplus.R
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import com.reverigma.mementideplus.data.model.CONTRACT_PENDING_CONFIRM
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.data.service.ContractEngine
import com.reverigma.mementideplus.util.DateUtils
import java.time.LocalDate

private val PaperBg = Color(0xFF1B2026)
private val PaperInk = Color(0xFFEDF3F9)
private val PaperMuted = Color(0xFF9FB0BF)
private val PaperLine = Color(0x1FFFFFFF)
private val Accent = Color(0xFF5FC6F5)
private val Warn = Color(0xFFF7C46C)
private val Danger = Color(0xFFFF7A6E)

/**
 * 「契约纸」底部面板：长按已立契的习惯卡片时展开。
 * 一张深色羊皮纸，条款、进度、打卡点阵、处置方式都写在同一张纸上。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractPaperSheet(
    habit: Habit,
    contract: Contract,
    doneDates: Set<String>,
    onDismiss: () -> Unit,
    onSubmitEvidence: () -> Unit,
    onCancel: () -> Unit,
    onHistory: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val now = System.currentTimeMillis()
    val today = DateUtils.todayStr()
    val monday = DateUtils.thisWeekMonday(today)
    val weekDone = doneDates.count { it >= monday }
    val recentDays = remember(today, doneDates) {
        (6 downTo 0).map { offset ->
            val d = LocalDate.parse(today).minusDays(offset.toLong()).toString()
            d to (d in doneDates)
        }
    }
    val statusText = when (contract.status) {
        CONTRACT_COOLING -> "冷静期"
        CONTRACT_PENDING_CONFIRM -> "待确认"
        CONTRACT_ACTIVE -> "进行中"
        else -> "已结束"
    }
    val statusColor = if (contract.status == CONTRACT_ACTIVE) Accent else Warn
    val daysLeft = ContractEngine.daysLeft(contract, now).coerceAtLeast(0)
    val coolingLeft = ((contract.coolEndAt - now) / 86_400_000L).coerceAtLeast(0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(PaperBg)
                .border(1.dp, Color(0x335FC6F5), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .padding(horizontal = 24.dp)
                .padding(top = 26.dp, bottom = 20.dp)
                .navigationBarsPadding()
        ) {
            // 抬头：火漆印 + 契约书
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    // 背后的柔光，让魔法阵像点了火
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                    colors = listOf(Color(0x335FC6F5), Color(0x005FC6F5))
                                ),
                                shape = CircleShape
                            )
                    )
                    Image(
                        painter = painterResource(R.drawable.contract_sigil),
                        contentDescription = null,
                        modifier = Modifier.size(60.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("契约书", color = PaperMuted, fontSize = 12.sp, letterSpacing = 3.sp)
                    Text(habit.name, color = PaperInk, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    statusText,
                    color = statusColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(30.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = PaperLine)
            Spacer(Modifier.height(16.dp))

            // 条款
            TermRow("每周最低", "${contract.minWeeklySubmits} 次")
            TermRow("契约周期", "${contract.periodDays} 天")
            if (contract.status == CONTRACT_COOLING) {
                TermRow("冷静期剩", "$coolingLeft 天")
            } else {
                TermRow("剩余", "$daysLeft 天")
            }
            TermRow("押金", "¥${contract.depositAmount}")
            TermRow("未达标", "押金全额捐出 · 不退还", valueColor = Danger)

            Spacer(Modifier.height(18.dp))

            // 本周进度
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("本周", color = PaperMuted, fontSize = 13.sp)
                Spacer(Modifier.width(10.dp))
                Text(
                    "$weekDone / ${contract.minWeeklySubmits}",
                    color = PaperInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (weekDone >= contract.minWeeklySubmits) "本周已达标" else "还差 ${contract.minWeeklySubmits - weekDone} 次",
                    color = if (weekDone >= contract.minWeeklySubmits) Accent else PaperMuted,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF2A333C))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(
                            (weekDone.toFloat() / contract.minWeeklySubmits.coerceAtLeast(1))
                                .coerceIn(0f, 1f)
                        )
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Accent)
                )
            }

            Spacer(Modifier.height(18.dp))

            // 最近 7 天
            Text("最近 7 天", color = PaperMuted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                recentDays.forEach { (date, done) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (done) Accent else Color(0xFF2A333C))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            date.takeLast(2),
                            color = PaperMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // 处置方式
            if (contract.status == CONTRACT_ACTIVE) {
                PaperButton(text = "打卡附图片 / 备注", primary = true, onClick = onSubmitEvidence)
                Spacer(Modifier.height(10.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onHistory) {
                    Text("契约履历", color = Accent, fontSize = 14.sp)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onCancel) {
                    Text("认输", color = Danger, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (contract.status == CONTRACT_ACTIVE) {
                    "认输 = 结束契约，押金将全额捐出。长按卡片随时翻出这页。"
                } else {
                    "认输 = 结束契约，押金全额退回，但会记一笔。长按卡片随时翻出这页。"
                },
                color = Color(0xFF6C7A88),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun TermRow(key: String, value: String, valueColor: Color = PaperInk) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(key, color = PaperMuted, fontSize = 14.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PaperButton(text: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (primary) Accent else Color(0xFF2A333C))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (primary) Color(0xFF06222F) else PaperInk,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
