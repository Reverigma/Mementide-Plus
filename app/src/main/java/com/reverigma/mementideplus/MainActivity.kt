package com.reverigma.mementideplus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
                var showFabMenu by remember { mutableStateOf(false) }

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
                                onSubmitEvidence = { cid -> navController.navigate("evidence/$cid") }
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
                        if (!isFlowRoute && selected != 2 && selected != 3) {
                            AppFab(
                                onClick = { if (selected == 0) showFabMenu = true else showAddAnni = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 20.dp, bottom = 104.dp)
                            )
                        }
                        if (!isFlowRoute) JournalDock(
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
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                        // 今日页 FAB 双选项：添加习惯 / 发起契约
                        if (showFabMenu) {
                            val sheetState = rememberModalBottomSheetState()
                            ModalBottomSheet(
                                onDismissRequest = { showFabMenu = false },
                                sheetState = sheetState
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                    Text(
                                        "添加习惯",
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showFabMenu = false
                                                showAddHabit = true
                                            }
                                            .padding(vertical = 16.dp)
                                    )
                                    Text(
                                        "发起契约",
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showFabMenu = false
                                                navController.navigate("contract")
                                            }
                                            .padding(vertical = 16.dp)
                                    )
                                }
                            }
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
