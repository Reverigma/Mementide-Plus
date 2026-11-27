package com.reverigma.mementideplus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.navArgument
import com.reverigma.mementideplus.ui.anniversary.AddAnniversaryDialog
import com.reverigma.mementideplus.ui.anniversary.AnniversaryScreen
import com.reverigma.mementideplus.ui.anniversary.AnniversaryViewModel
import com.reverigma.mementideplus.ui.components.AppBackground
import com.reverigma.mementideplus.ui.components.AppFab
import com.reverigma.mementideplus.ui.components.GuideStep
import com.reverigma.mementideplus.ui.components.HomeGuideOverlay
import com.reverigma.mementideplus.ui.components.JournalDock
import com.reverigma.mementideplus.ui.contract.ContractScreen
import com.reverigma.mementideplus.ui.contract.ContractViewModel
import com.reverigma.mementideplus.ui.contract.EvidenceSubmitScreen
import com.reverigma.mementideplus.ui.contract.EvidenceViewModel
import com.reverigma.mementideplus.ui.home.AddHabitDialog
import com.reverigma.mementideplus.ui.home.HomeScreen
import com.reverigma.mementideplus.ui.home.HomeViewModel
import com.reverigma.mementideplus.ui.lock.LockScreen
import com.reverigma.mementideplus.ui.settings.SettingsScreen
import com.reverigma.mementideplus.ui.settings.SettingsViewModel
import com.reverigma.mementideplus.ui.stats.StatsScreen
import com.reverigma.mementideplus.ui.stats.StatsViewModel
import com.reverigma.mementideplus.ui.theme.MementideTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val settingsVm: SettingsViewModel by viewModels()
    private var lastStopTime = 0L

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val themeMode by settingsVm.themeMode.collectAsState()
            val isDark = when (themeMode) {
                2 -> true
                1 -> false
                else -> isSystemInDarkTheme()
            }
            val appBackground by settingsVm.appBackgroundImage.collectAsState()
            MementideTheme(darkTheme = isDark) {
                val homeVm: HomeViewModel = hiltViewModel()
                val anniVm: AnniversaryViewModel = hiltViewModel()
                val statsVm: StatsViewModel = hiltViewModel()
                val contractVm: ContractViewModel = hiltViewModel()
                val evidenceVm: EvidenceViewModel = hiltViewModel()
                var showAddHabit by remember { mutableStateOf(false) }
                var showAddAnni by remember { mutableStateOf(false) }
                // 契约纸是卡片原位上浮的整屏层，展开时收起 Dock/FAB，避免浮在纸上来
                var contractPaperOpen by remember { mutableStateOf(false) }

                // 功能引导：首次进入今日页展示一次，设置页可重看
                val guideSeen by settingsVm.guideSeen.collectAsState()
                val contractMode by settingsVm.contractMode.collectAsState()
                var guideIndex by remember { mutableStateOf(0) }
                var guideCardRect by remember { mutableStateOf<Rect?>(null) }
                var guideDockRect by remember { mutableStateOf<Rect?>(null) }
                var guideFabRect by remember { mutableStateOf<Rect?>(null) }
                LaunchedEffect(guideSeen) { if (!guideSeen) guideIndex = 0 }

                val lockEnabled by settingsVm.appLockEnabled.collectAsState()
                val hasPin by settingsVm.hasPin.collectAsState()
                val needsLock by settingsVm.needsLock.collectAsState()

                if (lockEnabled && hasPin && needsLock) {
                    LockScreen(
                        verify = settingsVm::verifyPin,
                        onSuccess = { settingsVm.unlock() },
                        modifier = Modifier.fillMaxSize()
                    )
                    return@MementideTheme
                }

                // 全局唯一背景层：自定义背景图（或默认渐变），页面内容浮在其上
                AppBackground(imagePath = appBackground) {
                    val navController = rememberNavController()
                    val backStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = backStackEntry?.destination?.route
                    // 契约相关页面为全屏流程，隐藏 tab 覆盖层
                    // 注意：contract 路由注册为 "contract?habitId={habitId}&name={name}"，实际 route 带参数模板，
                    // 必须用前缀匹配，否则等值判断永远不成立、全屏页会漏出 Dock 与 FAB。
                    val isFlowRoute = currentRoute?.startsWith("contract") == true ||
                        currentRoute?.startsWith("evidence") == true
                    val selected = when (currentRoute) {
                        "anniversary" -> 1
                        "stats" -> 2
                        "settings" -> 3
                        else -> 0
                    }
                    val guideActive = !guideSeen && selected == 0 && !isFlowRoute && !contractPaperOpen

                    NavHost(
                        navController = navController,
                        startDestination = "today",
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable("today") {
                            HomeScreen(
                                homeVm,
                                Modifier.fillMaxSize(),
                                onAddHabit = { showAddHabit = true },
                                onAddContract = { navController.navigate("contract") },
                                onStartContractForHabit = { id, name ->
                                    val encoded = java.net.URLEncoder.encode(name, "UTF-8")
                                    navController.navigate("contract?habitId=$id&name=$encoded")
                                },
                                onSubmitEvidence = { cid -> navController.navigate("evidence/$cid") },
                                onContractPaperChange = { contractPaperOpen = it },
                                guideActive = guideActive,
                                onGuideCardBounds = { guideCardRect = it }
                            )
                        }
                        composable("anniversary") {
                            AnniversaryScreen(anniVm, Modifier.fillMaxSize(), onAddAnniversary = { showAddAnni = true })
                        }
                        composable("stats") {
                            StatsScreen(statsVm, Modifier.fillMaxSize())
                        }
                        composable(
                            route = "contract?habitId={habitId}&name={name}",
                            arguments = listOf(
                                navArgument("habitId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                                navArgument("name") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val hid = entry.arguments?.getString("habitId")
                            val nm = entry.arguments?.getString("name")
                            ContractScreen(
                                contractVm,
                                Modifier.fillMaxSize(),
                                initialHabitId = hid,
                                initialName = nm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("evidence/{contractId}") { entry ->
                            val cid = entry.arguments?.getString("contractId").orEmpty()
                            EvidenceSubmitScreen(
                                cid,
                                evidenceVm,
                                Modifier.fillMaxSize(),
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(settingsVm, Modifier.fillMaxSize())
                        }
                    }

                    // 覆盖层：悬浮纸感 Dock + FAB（不占内容流空间）
                    Box(Modifier.fillMaxSize()) {
                        if (!isFlowRoute && !contractPaperOpen && selected != 2 && selected != 3) {
                            AppFab(
                                onClick = { if (selected == 0) showAddHabit = true else showAddAnni = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 20.dp, bottom = 104.dp)
                                    // 放在 padding 之后，只量按钮本体，别把外边距一起挖开
                                    .onGloballyPositioned { guideFabRect = it.boundsInRoot() }
                            )
                        }
                        if (!isFlowRoute && !contractPaperOpen) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .onGloballyPositioned { guideDockRect = it.boundsInRoot() }
                            ) {
                                JournalDock(
                                    selected = selected,
                                    onSelect = { index ->
                                        val route = when (index) {
                                            1 -> "anniversary"
                                            2 -> "stats"
                                            3 -> "settings"
                                            else -> "today"
                                        }
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                            }
                        }
                        // 今日页 FAB 直接新建习惯；契约通过习惯菜单「升级为契约」创建

                        // 功能引导：等目标控件测量完成再出现，避免气泡先居中再跳位
                        if (guideActive && guideDockRect != null &&
                            (guideCardRect != null || guideFabRect != null)
                        ) {
                            val hasCard = guideCardRect != null
                            val steps = if (hasCard) buildList {
                                add(GuideStep("轻点卡片", "点一下就算今天完成，再点一次可以撤销。"))
                                if (contractMode) {
                                    add(GuideStep("长按卡片", "长按可以把习惯升级为契约：先押一笔钱，做到期才退。"))
                                }
                                add(GuideStep("四个入口", "今日、纪念日、统计、设置，都在底部这一条。"))
                            } else listOf(
                                GuideStep("先建一个习惯", "点右下角的加号，写下你想坚持的事。"),
                                GuideStep("四个入口", "今日、纪念日、统计、设置，都在底部这一条。")
                            )
                            val idx = guideIndex.coerceIn(0, steps.lastIndex)
                            val target = when {
                                !hasCard && idx == 0 -> guideFabRect
                                hasCard && idx <= 1 -> guideCardRect
                                else -> guideDockRect
                            }
                            HomeGuideOverlay(
                                step = steps[idx],
                                stepIndex = idx,
                                stepCount = steps.size,
                                target = target,
                                onNext = {
                                    if (idx < steps.lastIndex) guideIndex = idx + 1
                                    else settingsVm.markGuideSeen()
                                },
                                onSkip = { settingsVm.markGuideSeen() }
                            )
                        }
                    }
                }

                if (showAddHabit) {
                    AddHabitDialog(
                        onDismiss = { showAddHabit = false },
                        onConfirm = { n, ic, c, t, img ->
                            homeVm.addHabit(n, ic, c, t, img)
                            showAddHabit = false
                        }
                    )
                }
                if (showAddAnni) {
                    AddAnniversaryDialog(
                        onDismiss = { showAddAnni = false },
                        onConfirm = { n, ic, c, d, r, nt, ct, img ->
                            anniVm.add(n, ic, c, d, r, nt, ct, img)
                            showAddAnni = false
                        }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val elapsed = if (lastStopTime == 0L) Long.MAX_VALUE else System.currentTimeMillis() - lastStopTime
        if (elapsed > 30_000) settingsVm.lock()
    }

    override fun onStop() {
        super.onStop()
        lastStopTime = System.currentTimeMillis()
    }
}
