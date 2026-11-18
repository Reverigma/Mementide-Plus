package com.reverigma.mementideplus.ui.home.dialogs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reverigma.mementideplus.R
import com.reverigma.mementideplus.data.model.CONTRACT_ACTIVE
import com.reverigma.mementideplus.data.model.CONTRACT_COOLING
import kotlinx.coroutines.delay

/**
 * 「认输」确认框 —— 反悔只有这一个词，三种阶段只是代价不同：
 * 待确认 = 撤销（无损失）；冷静期 = 押金全退但记一笔；进行中 = 押金捐出、契约失败。
 * 点确认后契约纸从中间撕开、盖「作废」章，动画结束才真正执行。
 */
@Composable
fun SurrenderContractDialog(
    habitName: String,
    status: String,
    depositAmount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var torn by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (torn) 1f else 0f,
        animationSpec = tween(durationMillis = 520),
        label = "tear"
    )
    val stamp by animateFloatAsState(
        targetValue = if (torn) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "stamp"
    )

    LaunchedEffect(torn) {
        if (torn) {
            delay(720)
            onConfirm()
        }
    }

    val body = when (status) {
        CONTRACT_COOLING -> "封印期内认输，押金 ¥$depositAmount 全额退回，「$habitName」降回普通习惯。\n这一次会被记在账上。"
        CONTRACT_ACTIVE -> "认输后押金 ¥$depositAmount 全额捐出，「$habitName」降回普通习惯，这份契约记为失败。"
        else -> "封印的最后 24 小时，还没确认——现在认输就是撤销，不会损失什么。"
    }

    AlertDialog(
        onDismissRequest = { if (!torn) onDismiss() },
        title = { Text(if (torn) "已认输" else "认输？") },
        text = {
            Column {
                Text(if (torn) "纸撕了，账还在。" else body)
                Spacer(Modifier.height(18.dp))
                TearingPaper(progress = progress, stamp = stamp)
            }
        },
        confirmButton = {
            if (!torn) {
                TextButton(onClick = { torn = true }) {
                    Text("认输", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (!torn) {
                TextButton(onClick = onDismiss) { Text("再想想") }
            }
        }
    )
}

@Composable
private fun TearingPaper(progress: Float, stamp: Float) {
    val shapeOuter = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        // 左半张
        Box(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = -progress * 120f
                    translationY = progress * 18f
                    rotationZ = -progress * 9f
                }
                .clip(shapeOuter)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shapeOuter)
                .padding(14.dp)
        ) {
            PaperLines(alignEnd = true)
        }
        // 右半张
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.5f)
                .fillMaxHeight()
                .graphicsLayer {
                    translationX = progress * 120f
                    translationY = progress * 26f
                    rotationZ = progress * 9f
                }
                .clip(shapeOuter)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shapeOuter)
                .padding(14.dp)
        ) {
            PaperLines(alignEnd = false)
        }
        // 作废章
        if (stamp > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        scaleX = stamp
                        scaleY = stamp
                        rotationZ = -14f
                        alpha = stamp
                    }
                    .border(3.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(6.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    "作废",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun PaperLines(alignEnd: Boolean) {
    Column(
        modifier = Modifier.fillMaxHeight(),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Image(
            painter = painterResource(R.drawable.contract_sigil),
            contentDescription = null,
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer { alpha = 0.6f }
        )
        Spacer(Modifier.height(12.dp))
        repeat(3) {
            Box(
                modifier = Modifier
                    .padding(vertical = 5.dp)
                    .fillMaxWidth(0.72f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(46.dp)
                .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
        )
    }
}
