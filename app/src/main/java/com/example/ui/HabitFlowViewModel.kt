package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HabitRepository
import com.example.data.local.HabitDatabase
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePreferences
import com.example.domain.AnalyticsPeriod
import com.example.domain.AnalyticsSummary
import com.example.domain.DailyOverviewStats
import com.example.domain.DayKey
import com.example.domain.HabitCalculator
import com.example.domain.HabitUiItem
import com.example.domain.LogStatus
import com.example.domain.MilestoneCatalog
import com.example.domain.MilestoneDefinition
import com.example.domain.MilestoneUiItem
import com.example.domain.MissedHabitEntry
import com.example.domain.MonthCalendarCell
import com.example.domain.StarterHabitTemplate
import com.example.domain.TodayFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayUiState(
  val todayKey: Int = DayKey.today(),
  val selectedDayKey: Int = DayKey.today(),
  val weekDays: List<Int> = emptyList(),
  val activeFilter: TodayFilter = TodayFilter.ALL,
  val allItems: List<HabitUiItem> = emptyList(),
  val filteredItems: List<HabitUiItem> = emptyList(),
  val overview: DailyOverviewStats = DailyOverviewStats(0, 0, 0, 0),
  val recentMissedEntries: List<MissedHabitEntry> = emptyList(),
)

data class HabitDetailUiState(
  val habit: HabitEntity? = null,
  val currentStreak: Int = 0,
  val bestStreak: Int = 0,
  val totalCompletions: Int = 0,
  val missedCount: Int = 0,
  val monthReferenceDayKey: Int = DayKey.firstDayOfMonth(DayKey.today()),
  val monthCells: List<MonthCalendarCell> = emptyList(),
  val recentLogs: List<HabitLogEntity> = emptyList(),
)

class HabitFlowViewModel(application: Application) : AndroidViewModel(application) {

  private val database = HabitDatabase.getInstance(application)
  private val prefs = ThemePreferences(application)
  private val repository = HabitRepository(application, database.habitDao(), prefs)

  private val _selectedDayKey = MutableStateFlow(DayKey.today())
  private val _activeFilter = MutableStateFlow(TodayFilter.ALL)
  private val _analyticsPeriod = MutableStateFlow(AnalyticsPeriod.WEEKLY)
  private val _newlyUnlockedMilestone = MutableStateFlow<MilestoneDefinition?>(null)

  val newlyUnlockedMilestone: StateFlow<MilestoneDefinition?> =
    _newlyUnlockedMilestone.asStateFlow()

  val themeMode: StateFlow<ThemeMode> =
    repository.themeMode.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = ThemeMode.SYSTEM,
    )

  val masterRemindersEnabled: StateFlow<Boolean> =
    repository.masterRemindersEnabled.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = true,
    )

  val todayUiState: StateFlow<TodayUiState> =
    combine(
        repository.activeHabits,
        repository.allLogs,
        _selectedDayKey,
        _activeFilter,
      ) { habits, logs, selectedDay, filter ->
        val today = DayKey.today()
        val logsByHabit = logs.groupBy { it.habitId }
        val weekDays = (6 downTo 0).map { offset -> DayKey.addDays(today, -offset) }

        val items =
          habits.map { habit ->
            HabitCalculator.buildHabitUiItem(
              habit = habit,
              logsForHabit = logsByHabit[habit.id].orEmpty(),
              selectedDayKey = selectedDay,
              todayKey = today,
            )
          }

        val scheduledItems =
          items.filter { it.isScheduledOnSelectedDay || !HabitCalculator.isDailyHabit(it.entity) }
        val completedCount = scheduledItems.count { it.isCompletedOnSelectedDay }
        val topActiveStreak = items.maxOfOrNull { it.currentStreak } ?: 0

        val recentMissed = mutableListOf<MissedHabitEntry>()
        for (item in items) {
          val habitLogs = logsByHabit[item.entity.id].orEmpty().associateBy { it.dayKey }
          for (missedDay in item.recentMissedDays.take(2)) {
            recentMissed.add(
              MissedHabitEntry(
                habit = item.entity,
                dayKey = missedDay,
                note = habitLogs[missedDay]?.note ?: "",
              )
            )
          }
        }
        recentMissed.sortByDescending { it.dayKey }

        val filtered =
          when (filter) {
            TodayFilter.ALL -> items
            TodayFilter.REMAINING ->
              items.filter { !it.isCompletedOnSelectedDay && !it.isMissedOnSelectedDay }
            TodayFilter.COMPLETED -> items.filter { it.isCompletedOnSelectedDay }
            TodayFilter.MISSED ->
              items.filter { it.isMissedOnSelectedDay || it.recentMissedDays.isNotEmpty() }
          }

        TodayUiState(
          todayKey = today,
          selectedDayKey = selectedDay,
          weekDays = weekDays,
          activeFilter = filter,
          allItems = items,
          filteredItems = filtered,
          overview =
            DailyOverviewStats(
              totalScheduled = scheduledItems.size,
              completedCount = completedCount,
              missedRecentlyCount = recentMissed.size,
              topActiveStreak = topActiveStreak,
            ),
          recentMissedEntries = recentMissed,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodayUiState(weekDays = (6 downTo 0).map { DayKey.addDays(DayKey.today(), -it) }),
      )

  val analyticsPeriod: StateFlow<AnalyticsPeriod> = _analyticsPeriod.asStateFlow()

  val analyticsSummary: StateFlow<AnalyticsSummary> =
    combine(repository.activeHabits, repository.allLogs, _analyticsPeriod) { habits, logs, period ->
        HabitCalculator.computeAnalytics(habits, logs, period, DayKey.today())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue =
          AnalyticsSummary(
            period = AnalyticsPeriod.WEEKLY,
            consistencyPercent = 0,
            totalCompleted = 0,
            totalMissed = 0,
            topStreak = 0,
            chartPoints = emptyList(),
            perHabitStats = emptyList(),
          ),
      )

  val milestonesUiState: StateFlow<List<MilestoneUiItem>> =
    combine(repository.allHabits, repository.allLogs, repository.unlockedMilestones) {
        habits,
        logs,
        unlocked ->
        MilestoneCatalog.evaluate(habits, logs, unlocked, DayKey.today())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  fun observeHabitDetail(habitId: Long, monthRefFlow: Flow<Int>): Flow<HabitDetailUiState> {
    return combine(
      repository.observeHabit(habitId),
      repository.observeLogsForHabit(habitId),
      monthRefFlow,
    ) { habit, logs, monthRef ->
      if (habit == null) {
        HabitDetailUiState()
      } else {
        val today = DayKey.today()
        val (curStreak, bestStreak) = HabitCalculator.computeStreaks(habit, logs, today)
        val missedDays = HabitCalculator.computeRecentMissedDays(habit, logs, today, lookbackDays = 60)
        val totalDone =
          logs.count {
            it.status == LogStatus.COMPLETED.name ||
              (HabitCalculator.isDailyHabit(habit) && it.completedCount >= habit.targetCount)
          }
        HabitDetailUiState(
          habit = habit,
          currentStreak = curStreak,
          bestStreak = bestStreak,
          totalCompletions = totalDone,
          missedCount = missedDays.size,
          monthReferenceDayKey = monthRef,
          monthCells = HabitCalculator.buildMonthGrid(habit, logs, monthRef, today),
          recentLogs = logs.take(20),
        )
      }
    }
  }

  fun selectDay(dayKey: Int) {
    _selectedDayKey.value = dayKey
  }

  fun setFilter(filter: TodayFilter) {
    _activeFilter.value = filter
  }

  fun setAnalyticsPeriod(period: AnalyticsPeriod) {
    _analyticsPeriod.value = period
  }

  fun toggleOrIncrementHabit(habit: HabitEntity, dayKey: Int = _selectedDayKey.value) {
    viewModelScope.launch {
      val newlyUnlocked = repository.toggleOrIncrementHabit(habit, dayKey)
      if (newlyUnlocked.isNotEmpty()) {
        _newlyUnlockedMilestone.value = newlyUnlocked.first()
      }
    }
  }

  fun markHabitStatus(
    habit: HabitEntity,
    dayKey: Int,
    status: LogStatus,
    note: String = "",
  ) {
    viewModelScope.launch {
      val newlyUnlocked = repository.setDayLogStatus(habit, dayKey, status, note)
      if (newlyUnlocked.isNotEmpty()) {
        _newlyUnlockedMilestone.value = newlyUnlocked.first()
      }
    }
  }

  fun saveHabit(habit: HabitEntity) {
    viewModelScope.launch {
      repository.saveHabit(habit)
    }
  }

  fun addStarterTemplate(template: StarterHabitTemplate) {
    viewModelScope.launch {
      val entity =
        HabitEntity(
          name = template.name,
          description = template.description,
          iconKey = template.iconKey,
          colorHex = template.colorHex,
          goalType = template.goalType.name,
          targetCount = template.targetCount,
          scheduledDaysMask = HabitEntity.ALL_DAYS_MASK,
          reminderEnabled = false,
          reminderHour = template.reminderHour,
          reminderMinute = template.reminderMinute,
          createdDayKey = DayKey.today(),
        )
      repository.saveHabit(entity)
    }
  }

  fun deleteHabit(habitId: Long) {
    viewModelScope.launch {
      repository.deleteHabit(habitId)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      repository.setThemeMode(mode)
    }
  }

  fun setMasterRemindersEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.setMasterRemindersEnabled(enabled)
    }
  }

  fun sendTestReminder(habitName: String = "Daily Focus Check-in") {
    repository.sendTestReminder(habitName)
  }

  fun clearAllData() {
    viewModelScope.launch {
      repository.clearAllData()
    }
  }

  fun dismissNewMilestone() {
    _newlyUnlockedMilestone.value = null
  }
}
