package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.HabitEntity
import com.example.data.local.ThemeMode
import com.example.domain.DayKey
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.HabitDetailScreen
import com.example.ui.screens.HabitEditorSheet
import com.example.ui.screens.MilestonesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import kotlinx.coroutines.flow.MutableStateFlow

object HabitFlowRoutes {
  const val ROUTE_TODAY = "today"
  const val ROUTE_ANALYTICS = "analytics"
  const val ROUTE_MILESTONES = "milestones"
  const val ROUTE_SETTINGS = "settings"
  const val ROUTE_HABIT_DETAIL = "habit_detail/{habitId}"

  fun detailRoute(habitId: Long): String = "habit_detail/$habitId"
}

private data class TopTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val topTabs =
  listOf(
    TopTab(
      route = HabitFlowRoutes.ROUTE_TODAY,
      label = "Today",
      selectedIcon = Icons.Rounded.Today,
      unselectedIcon = Icons.Outlined.Today,
    ),
    TopTab(
      route = HabitFlowRoutes.ROUTE_ANALYTICS,
      label = "Progress",
      selectedIcon = Icons.Rounded.BarChart,
      unselectedIcon = Icons.Outlined.BarChart,
    ),
    TopTab(
      route = HabitFlowRoutes.ROUTE_MILESTONES,
      label = "Milestones",
      selectedIcon = Icons.Rounded.EmojiEvents,
      unselectedIcon = Icons.Outlined.EmojiEvents,
    ),
    TopTab(
      route = HabitFlowRoutes.ROUTE_SETTINGS,
      label = "Settings",
      selectedIcon = Icons.Rounded.Settings,
      unselectedIcon = Icons.Outlined.Settings,
    ),
  )

@Composable
fun HabitFlowApp(viewModel: HabitFlowViewModel) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val todayState by viewModel.todayUiState.collectAsStateWithLifecycle()
  val analyticsSummary by viewModel.analyticsSummary.collectAsStateWithLifecycle()
  val milestones by viewModel.milestonesUiState.collectAsStateWithLifecycle()
  val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
  val masterReminders by viewModel.masterRemindersEnabled.collectAsStateWithLifecycle()
  val newlyUnlockedMilestone by viewModel.newlyUnlockedMilestone.collectAsStateWithLifecycle()

  var showEditorSheet by remember { mutableStateOf(false) }
  var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

  val isTopLevelRoute =
    topTabs.any { tab -> currentDestination?.hierarchy?.any { it.route == tab.route } == true }
  val isTodayRoute =
    currentDestination?.hierarchy?.any { it.route == HabitFlowRoutes.ROUTE_TODAY } == true

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      containerColor = MaterialTheme.colorScheme.background,
      bottomBar = {
        if (!useRail && isTopLevelRoute) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            topTabs.forEach { tab ->
              val selected =
                currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationBarItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                      saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_${tab.route}"),
              )
            }
          }
        }
      },
      floatingActionButton = {
        if (isTodayRoute) {
          FloatingActionButton(
            onClick = {
              editingHabit = null
              showEditorSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("add_habit_fab"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create new habit")
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail && isTopLevelRoute) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            Spacer(modifier = Modifier.weight(0.1f))
            topTabs.forEach { tab ->
              val selected =
                currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                      saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("rail_${tab.route}"),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
          }
        }

        NavHost(
          navController = navController,
          startDestination = HabitFlowRoutes.ROUTE_TODAY,
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable(HabitFlowRoutes.ROUTE_TODAY) {
            TodayScreen(
              uiState = todayState,
              themeMode = themeMode,
              onToggleQuickTheme = {
                val next = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                viewModel.setThemeMode(next)
              },
              onSelectDay = viewModel::selectDay,
              onSelectFilter = viewModel::setFilter,
              onToggleHabit = viewModel::toggleOrIncrementHabit,
              onSetHabitStatus = viewModel::markHabitStatus,
              onOpenCreateHabit = {
                editingHabit = null
                showEditorSheet = true
              },
              onEditHabit = { habit ->
                editingHabit = habit
                showEditorSheet = true
              },
              onDeleteHabit = viewModel::deleteHabit,
              onOpenHabitDetail = { habitId ->
                navController.navigate(HabitFlowRoutes.detailRoute(habitId))
              },
              onAddStarterTemplate = viewModel::addStarterTemplate,
            )
          }

          composable(HabitFlowRoutes.ROUTE_ANALYTICS) {
            AnalyticsScreen(
              summary = analyticsSummary,
              onSelectPeriod = viewModel::setAnalyticsPeriod,
              onOpenHabitDetail = { habitId ->
                navController.navigate(HabitFlowRoutes.detailRoute(habitId))
              },
            )
          }

          composable(HabitFlowRoutes.ROUTE_MILESTONES) {
            MilestonesScreen(milestones = milestones)
          }

          composable(HabitFlowRoutes.ROUTE_SETTINGS) {
            SettingsScreen(
              themeMode = themeMode,
              masterRemindersEnabled = masterReminders,
              onSelectThemeMode = viewModel::setThemeMode,
              onToggleMasterReminders = viewModel::setMasterRemindersEnabled,
              onSendTestReminder = { viewModel.sendTestReminder() },
              onClearAllData = viewModel::clearAllData,
            )
          }

          composable(
            route = HabitFlowRoutes.ROUTE_HABIT_DETAIL,
            arguments = listOf(navArgument("habitId") { type = NavType.LongType }),
          ) { backStackEntry ->
            val habitId = backStackEntry.arguments?.getLong("habitId") ?: 0L
            val monthRefFlow = remember(habitId) {
              MutableStateFlow(DayKey.firstDayOfMonth(DayKey.today()))
            }
            val detailState by
              remember(habitId) { viewModel.observeHabitDetail(habitId, monthRefFlow) }
                .collectAsStateWithLifecycle(initialValue = HabitDetailUiState())

            HabitDetailScreen(
              uiState = detailState,
              onBack = { navController.popBackStack() },
              onPrevMonth = {
                monthRefFlow.value = DayKey.addMonths(monthRefFlow.value, -1)
              },
              onNextMonth = {
                monthRefFlow.value = DayKey.addMonths(monthRefFlow.value, 1)
              },
              onEditHabit = { habit ->
                editingHabit = habit
                showEditorSheet = true
              },
              onDeleteHabit = { id ->
                viewModel.deleteHabit(id)
                navController.popBackStack()
              },
              onToggleToday = { habit ->
                viewModel.toggleOrIncrementHabit(habit, DayKey.today())
              },
              onUpdateDayStatus = viewModel::markHabitStatus,
            )
          }
        }
      }
    }
  }

  if (showEditorSheet) {
    HabitEditorSheet(
      existingHabit = editingHabit,
      onDismiss = { showEditorSheet = false },
      onSave = { habit ->
        viewModel.saveHabit(habit)
        showEditorSheet = false
      },
    )
  }

  newlyUnlockedMilestone?.let { milestone ->
    MilestoneCelebrationDialog(
      milestone = milestone,
      onDismiss = viewModel::dismissNewMilestone,
    )
  }
}
