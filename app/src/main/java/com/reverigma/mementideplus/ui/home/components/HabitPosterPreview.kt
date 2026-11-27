package com.reverigma.mementideplus.ui.home.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.reverigma.mementideplus.ui.components.PosterDialog
import com.reverigma.mementideplus.ui.home.HabitItem
import com.reverigma.mementideplus.util.AchievementCardGenerator
import com.reverigma.mementideplus.util.AchievementShare
import com.reverigma.mementideplus.util.ImageStore
import com.reverigma.mementideplus.util.rememberMaterialIconBitmap

/** 打卡成就海报预览：按当前习惯数据即时生成，分享后关闭。 */
@Composable
fun HabitPosterPreview(posterItem: HabitItem, onDismiss: () -> Unit) {
    val iconBmp = rememberMaterialIconBitmap(
        iconName = posterItem.habit.iconName.ifBlank { "star" },
        sizeDp = 280,
        tint = Color(posterItem.habit.colorInt)
    )
    // key 需含海报展示字段：改名称/图标/颜色/背景图后海报要随之更新
    val bmp = remember(
        posterItem.habit.id,
        posterItem.doneToday,
        posterItem.streak,
        posterItem.totalDone,
        posterItem.thisWeekDone,
        posterItem.habit.name,
        posterItem.habit.iconName,
        posterItem.habit.colorInt,
        posterItem.habit.imagePath
    ) {
        val bg = posterItem.habit.imagePath.ifBlank { null }?.let { ImageStore.decodeScaled(it) }
        AchievementCardGenerator.generate(
            posterItem.habit,
            posterItem.streak,
            posterItem.totalDone,
            posterItem.thisWeekDone,
            iconBmp,
            bg
        )
    }
    val ctx = LocalContext.current
    PosterDialog(
        bitmap = bmp,
        onShare = {
            AchievementShare.shareBitmap(
                ctx, bmp,
                "我在 Mementide Plus 连续打卡 ${posterItem.streak} 天（${posterItem.habit.name}）💪"
            )
            onDismiss()
        },
        onDismiss = onDismiss
    )
}
