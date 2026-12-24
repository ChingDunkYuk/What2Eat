package com.what2eat.core.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.what2eat.feature.decision.DecisionFlowScreen
import com.what2eat.feature.fandraw.FanDrawScreen
import com.what2eat.feature.foodpool.FoodOptionDetailScreen
import com.what2eat.feature.foodpool.FoodOptionEditScreen
import com.what2eat.feature.foodpool.FoodPoolScreen
import com.what2eat.feature.history.HistoryScreen
import com.what2eat.feature.home.HomeScreen
import com.what2eat.feature.pooldecision.PoolDecisionScreen
import com.what2eat.feature.preference.PreferenceScreen
import com.what2eat.feature.settings.SettingsScreen

/**
 * What2Eat 主导航入口。
 *
 * 单 Activity + Navigation Compose，底部四 Tab + 偏好页 + 决策流程页。
 */
@Composable
fun What2EatNavHost(initialOptionId: String? = null) {
    val navController = rememberNavController()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // 由外部分享"查看详情"跳入时，导航到对应详情页
    LaunchedEffect(initialOptionId) {
        if (!initialOptionId.isNullOrBlank()) {
            navController.navigate(What2EatRoutes.foodOptionDetailRoute(initialOptionId))
        }
    }

    // 判断当前是否在底部 Tab 页面上（控制底栏可见性）
    val showBottomBar = bottomNavItems.any { dest ->
        currentDestination?.hierarchy?.any {
            it.route?.substringBefore("?") == dest.route
        } == true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomNavItems.forEach { destination ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.route?.substringBefore("?") == destination.route
                                } == true
                                val itemColor = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            navController.navigate(destination.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = destination.icon,
                                        contentDescription = stringResource(destination.labelResId),
                                        tint = itemColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = stringResource(destination.labelResId),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = itemColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavDestination.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ── 底部导航页面 ──

            composable(BottomNavDestination.Home.route) {
                HomeScreen(
                    onDecideFirstClick = {
                        navController.navigate(What2EatRoutes.decisionFlowRoute(startNew = true))
                    },
                    onPoolDecideClick = {
                        navController.navigate(What2EatRoutes.POOL_DECISION)
                    },
                    onFanDrawClick = {
                        navController.navigate(What2EatRoutes.fanDrawRoute("ALL"))
                    },
                    onContinueSessionClick = {
                        navController.navigate(What2EatRoutes.decisionFlowRoute(startNew = false))
                    },
                    onReviewClick = {
                        // v1.7.0：首页待整理提醒 → 直达吃饭池「待整理」Tab
                        navController.navigate(What2EatRoutes.foodPoolRoute("NEEDS_REVIEW")) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    },
                    onHistoryClick = {
                        navController.navigate(BottomNavDestination.History.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onFoodPoolClick = {
                        navController.navigate(BottomNavDestination.FoodPool.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(
                route = What2EatRoutes.FOOD_POOL_WITH_TAB,
                arguments = listOf(
                    navArgument("tab") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val initialTab = entry.arguments?.getString("tab")?.takeIf { it.isNotBlank() }
                FoodPoolScreen(
                    initialTab = initialTab,
                    onAddClick = {
                        navController.navigate(What2EatRoutes.foodOptionEditRoute(optionId = null))
                    },
                    onOptionClick = { option ->
                        navController.navigate(What2EatRoutes.foodOptionDetailRoute(option.id))
                    },
                    onEditOptionClick = { option ->
                        navController.navigate(What2EatRoutes.foodOptionEditRoute(option.id))
                    }
                )
            }

            // ── 吃饭池：新增/编辑 ──
            composable(
                route = What2EatRoutes.FOOD_OPTION_EDIT,
                arguments = listOf(
                    navArgument("optionId") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val optionId = entry.arguments?.getString("optionId")?.takeIf { it.isNotBlank() }
                FoodOptionEditScreen(
                    optionId = optionId,
                    onBack = { navController.popBackStack() }
                )
            }

            // ── 吃饭池：详情 ──
            composable(
                route = What2EatRoutes.FOOD_OPTION_DETAIL,
                arguments = listOf(
                    navArgument("optionId") { type = NavType.StringType }
                )
            ) { entry ->
                val optionId = entry.arguments?.getString("optionId") ?: return@composable
                FoodOptionDetailScreen(
                    optionId = optionId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id ->
                        navController.navigate(What2EatRoutes.foodOptionEditRoute(id))
                    }
                )
            }

            composable(BottomNavDestination.History.route) {
                HistoryScreen()
            }

            composable(BottomNavDestination.Settings.route) {
                SettingsScreen(
                    onNavigateToPreference = { personId ->
                        navController.navigate(What2EatRoutes.preferenceRoute(personId))
                    }
                )
            }

            // ── 从吃饭池决定 ──

            composable(What2EatRoutes.POOL_DECISION) {
                PoolDecisionScreen(
                    onExit = { navController.popBackStack() },
                    onGoToPool = {
                        navController.navigate(BottomNavDestination.FoodPool.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onSwitchToFanDraw = {
                        navController.navigate(What2EatRoutes.fanDrawRoute("POOL"))
                    }
                )
            }

            // ── 扇形灵签抽卡页面 ──

            composable(
                route = What2EatRoutes.FAN_DRAW,
                arguments = listOf(
                    navArgument("source") {
                        type = NavType.StringType
                        defaultValue = "ALL"
                    }
                )
            ) {
                FanDrawScreen(
                    onExit = { navController.popBackStack() },
                    onGoToFoodPool = {
                        navController.navigate(BottomNavDestination.FoodPool.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            // ── 偏好设置页面 ──

            composable(
                route = What2EatRoutes.PREFERENCE,
                arguments = listOf(
                    navArgument("personId") { type = NavType.StringType }
                )
            ) {
                PreferenceScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            // ── 决策流程页面 ──

            composable(
                route = What2EatRoutes.DECISION_FLOW,
                arguments = listOf(
                    navArgument("startNew") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) {
                DecisionFlowScreen(
                    onExit = { navController.popBackStack() },
                    onCompleted = { navController.popBackStack() }
                )
            }
        }
    }
}
