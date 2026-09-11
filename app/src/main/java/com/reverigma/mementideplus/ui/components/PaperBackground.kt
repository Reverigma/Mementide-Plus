package com.reverigma.mementideplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** 页面背景（安卓原生 / Material 3）：直接用主题 background，无渐变、无柔光斑 */
@Composable
fun paperBackgroundModifier(): Modifier =
    Modifier.background(MaterialTheme.colorScheme.background)
