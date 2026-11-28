package com.example.domain

import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.MilestoneEntity
import kotlin.math.max
import kotlin.math.min

object HabitCalculator {

  fun isScheduledOn(habit: HabitEntity, dayKey: Int): Boolean {
    if (habit.goalType == GoalType.WEEKLY.name) return true
    val bit = 1 shl DayKey.dayOfWeekIndex(dayKey)
    return (habit.scheduledDaysMask and bit) != 0
  }

  fun isDailyHabit(habit: HabitEntity): Boolean = habit.goalType != GoalType.WEEKLY.name

  fun computeStreaks(
    habit: HabitEntity,
    logsForHabit: List<HabitLogEntity>,
    todayKey: Int = DayKey.today(),
  ): Pair<Int, Int> {
    val logMap = logsForHabit.associateBy { it.dayKey }
    return if (isDailyHabit(habit)) {
      computeDailyStreaks(habit, logMap, todayKey)
    } else {
      computeWeeklyStreaks(habit, logsForHabit, todayKey)
    }
  }

  private fun isLogCompletedForDaily(habit: HabitEntity, log: HabitLogEntity?): Boolean {
    if (log == null) return false
    return log.status == LogStatus.COMPLETED.name || log.completedCount >= habit.targetCount
  }

  private fun computeDailyStreaks(
    habit: HabitEntity,
    logMap: Map<Int, HabitLogEntity>,
    todayKey: Int,
  ): Pair<Int, Int> {
    val earliestLog = logMap.keys.minOrNull() ?: todayKey
    val startBound = min(habit.createdDayKey, earliestLog)

    // Current streak: walk backwards from todayKey
    var currentStreak = 0
    val todayLog = logMap[todayKey]
    val todayExplicitlyMissed = todayLog?.status == LogStatus.MISSED.name

    if (!todayExplicitlyMissed) {
      var cursor = todayKey
      // If today is scheduled and not yet completed, start checking from yesterday
      if (isScheduledOn(habit, todayKey) && !isLogCompletedForDaily(habit, todayLog)) {
        cursor = DayKey.addDays(todayKey, -1)
      }
      var guard = 0
      while (cursor >= startBound && guard < 1500) {
        guard++
        if (isScheduledOn(habit, cursor)) {
          val log = logMap[cursor]
          if (isLogCompletedForDaily(habit, log)) {
            currentStreak++
          } else if (log?.status == LogStatus.SKIPPED.name) {
            // Skipped day preserves streak without incrementing
          } else {
            break
          }
        }
        cursor = DayKey.addDays(cursor, -1)
      }
    }

    // Best streak: walk forward from startBound to todayKey
    var bestStreak = 0
    var running = 0
    var cursor = startBound
    var guard = 0
    while (cursor <= todayKey && guard < 2000) {
      guard++
      if (isScheduledOn(habit, cursor)) {
        val log = logMap[cursor]
        if (isLogCompletedForDaily(habit, log)) {
          running++
          if (running > bestStreak) bestStreak = running
        } else if (log?.status == LogStatus.SKIPPED.name) {
          // Preserve running streak
        } else {
          running = 0
        }
      }
      cursor = DayKey.addDays(cursor, 1)
    }

    return currentStreak to max(bestStreak, currentStreak)
  }

  private fun computeWeeklyStreaks(
    habit: HabitEntity,
    logsForHabit: List<HabitLogEntity>,
    todayKey: Int,
  ): Pair<Int, Int> {
    val weekCounts = mutableMapOf<Int, Int>()
    for (log in logsForHabit) {
      if (log.status == LogStatus.COMPLETED.name || log.completedCount > 0) {
        val weekStart = DayKey.startOfWeekMonday(log.dayKey)
        weekCounts[weekStart] = (weekCounts[weekStart] ?: 0) + max(log.completedCount, if (log.status == LogStatus.COMPLETED.name) 1 else 0)
      }
    }

    val currentWeekStart = DayKey.startOfWeekMonday(todayKey)
    val earliestWeekStart =
      DayKey.startOfWeekMonday(
        min(habit.createdDayKey, logsForHabit.minOfOrNull { it.dayKey } ?: todayKey)
      )

    var currentStreak = 0
    var cursorWeek =
      if ((weekCounts[currentWeekStart] ?: 0) >= habit.targetCount) {
        currentWeekStart
      } else {
        DayKey.addDays(currentWeekStart, -7)
      }

    var guard = 0
    while (cursorWeek >= earliestWeekStart && guard < 300) {
      guard++
      if ((weekCounts[cursorWeek] ?: 0) >= habit.targetCount) {
        currentStreak++
      } else {
        break
      }
      cursorWeek = DayKey.addDays(cursorWeek, -7)
    }

    var bestStreak = 0
    var running = 0
    var scanWeek = earliestWeekStart
    guard = 0
    while (scanWeek <= currentWeekStart && guard < 300) {
      guard++
      if ((weekCounts[scanWeek] ?: 0) >= habit.targetCount) {
        running++
        if (running > bestStreak) bestStreak = running
      } else {
        running = 0
      }
      scanWeek = DayKey.addDays(scanWeek, 7)
    }

    return currentStreak to max(bestStreak, currentStreak)
  }

  fun computeRecentMissedDays(
    habit: HabitEntity,
    logsForHabit: List<HabitLogEntity>,
    todayKey: Int = DayKey.today(),
    lookbackDays: Int = 14,
  ): List<Int> {
    val logMap = logsForHabit.associateBy { it.dayKey }
    val missed = mutableListOf<Int>()
    val startDay = max(habit.createdDayKey, DayKey.addDays(todayKey, -lookbackDays))

    var cursor = DayKey.addDays(todayKey, -1)
    while (cursor >= startDay) {
      val log = logMap[cursor]
      val status = LogStatus.fromString(log?.status)
      if (isDailyHabit(habit)) {
        if (isScheduledOn(habit, cursor) && status != LogStatus.COMPLETED && status != LogStatus.SKIPPED) {
          missed.add(cursor)
        }
      } else {
        if (status == LogStatus.MISSED) {
          missed.add(cursor)
        }
      }
      cursor = DayKey.addDays(cursor, -1)
    }
    // Also include today if explicitly marked MISSED
    if (LogStatus.fromString(logMap[todayKey]?.status) == LogStatus.MISSED) {
      missed.add(0, todayKey)
    }
    return missed
  }

  fun buildHabitUiItem(
    habit: HabitEntity,
    logsForHabit: List<HabitLogEntity>,
    selectedDayKey: Int,
    todayKey: Int = DayKey.today(),
  ): HabitUiItem {
    val logMap = logsForHabit.associateBy { it.dayKey }
    val selectedLog = logMap[selectedDayKey]
    val (currentStreak, bestStreak) = computeStreaks(habit, logsForHabit, todayKey)

    val weekStart = DayKey.startOfWeekMonday(selectedDayKey)
    val weekEnd = DayKey.addDays(weekStart, 6)
    val weeklyCompleted =
      logsForHabit
        .filter { it.dayKey in weekStart..weekEnd }
        .sumOf { log ->
          if (log.status == LogStatus.COMPLETED.name) max(1, log.completedCount)
          else log.completedCount
        }

    val totalCompletions =
      logsForHabit.count {
        it.status == LogStatus.COMPLETED.name ||
          (isDailyHabit(habit) && it.completedCount >= habit.targetCount)
      }

    return HabitUiItem(
      entity = habit,
      selectedDayKey = selectedDayKey,
      selectedDayCount = selectedLog?.completedCount ?: 0,
      selectedDayStatus = LogStatus.fromString(selectedLog?.status),
      selectedDayNote = selectedLog?.note ?: "",
      isScheduledOnSelectedDay = isScheduledOn(habit, selectedDayKey),
      currentStreak = currentStreak,
      bestStreak = bestStreak,
      weeklyCompletedCount = weeklyCompleted,
      recentMissedDays = computeRecentMissedDays(habit, logsForHabit, todayKey, lookbackDays = 7),
      totalCompletions = totalCompletions,
    )
  }

  fun buildMonthGrid(
    habit: HabitEntity,
    logsForHabit: List<HabitLogEntity>,
    monthReferenceDayKey: Int,
    todayKey: Int = DayKey.today(),
  ): List<MonthCalendarCell> {
    val year = DayKey.year(monthReferenceDayKey)
    val month = DayKey.month(monthReferenceDayKey)
    val firstOfMonth = DayKey.of(year, month, 1)
    val leadingBlanks = DayKey.mondayFirstIndex(firstOfMonth)
    val daysInMonth = DayKey.daysInMonth(year, month)
    val logMap = logsForHabit.associateBy { it.dayKey }

    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
    val startCellDay = DayKey.addDays(firstOfMonth, -leadingBlanks)
    val cells = mutableListOf<MonthCalendarCell>()

    for (i in 0 until totalCells) {
      val dayKey = DayKey.addDays(startCellDay, i)
      val isCurrentMonth = DayKey.month(dayKey) == month && DayKey.year(dayKey) == year
      val isFuture = dayKey > todayKey
      val isScheduled = isScheduledOn(habit, dayKey)
      val log = logMap[dayKey]
      var status = LogStatus.fromString(log?.status)

      if (
        status == LogStatus.NONE &&
          !isFuture &&
          dayKey < todayKey &&
          dayKey >= habit.createdDayKey &&
          isDailyHabit(habit) &&
          isScheduled
      ) {
        status = LogStatus.MISSED
      }

      cells.add(
        MonthCalendarCell(
          dayKey = dayKey,
          dayOfMonth = DayKey.dayOfMonth(dayKey),
          isCurrentMonth = isCurrentMonth,
          isFuture = isFuture,
          isScheduled = isScheduled,
          status = status,
          completedCount = log?.completedCount ?: 0,
          note = log?.note ?: "",
        )
      )
    }
    return cells
  }

  fun computeAnalytics(
    habits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    period: AnalyticsPeriod,
    todayKey: Int = DayKey.today(),
  ): AnalyticsSummary {
    val logsByHabit = allLogs.groupBy { it.habitId }
    val chartPoints = mutableListOf<ChartBarPoint>()

    val rangeDays = if (period == AnalyticsPeriod.WEEKLY) 7 else 28
    val startRange = DayKey.addDays(todayKey, -(rangeDays - 1))

    if (period == AnalyticsPeriod.WEEKLY) {
      for (offset in 6 downTo 0) {
        val dayKey = DayKey.addDays(todayKey, -offset)
        var scheduled = 0
        var completed = 0
        var missed = 0

        for (habit in habits) {
          if (dayKey < habit.createdDayKey) continue
          val log = logsByHabit[habit.id]?.firstOrNull { it.dayKey == dayKey }
          val status = LogStatus.fromString(log?.status)

          if (isDailyHabit(habit)) {
            if (isScheduledOn(habit, dayKey)) {
              scheduled++
              if (status == LogStatus.COMPLETED || (log?.completedCount ?: 0) >= habit.targetCount) {
                completed++
              } else if (dayKey < todayKey && status != LogStatus.SKIPPED || status == LogStatus.MISSED) {
                missed++
              }
            }
          } else {
            if (status == LogStatus.COMPLETED || (log?.completedCount ?: 0) > 0) {
              scheduled++
              completed++
            } else if (status == LogStatus.MISSED) {
              scheduled++
              missed++
            }
          }
        }

        chartPoints.add(
          ChartBarPoint(
            label = DayKey.formatWeekdayShort(dayKey).take(3),
            subLabel = DayKey.dayOfMonth(dayKey).toString(),
            completedCount = completed,
            scheduledCount = scheduled,
            missedCount = missed,
          )
        )
      }
    } else {
      // 4 weekly buckets across the last 28 days
      for (weekIdx in 3 downTo 0) {
        val bucketEnd = DayKey.addDays(todayKey, -(weekIdx * 7))
        val bucketStart = DayKey.addDays(bucketEnd, -6)
        var scheduled = 0
        var completed = 0
        var missed = 0

        var cursor = bucketStart
        while (cursor <= bucketEnd) {
          for (habit in habits) {
            if (cursor < habit.createdDayKey) continue
            val log = logsByHabit[habit.id]?.firstOrNull { it.dayKey == cursor }
            val status = LogStatus.fromString(log?.status)
            if (isDailyHabit(habit)) {
              if (isScheduledOn(habit, cursor)) {
                scheduled++
                if (status == LogStatus.COMPLETED || (log?.completedCount ?: 0) >= habit.targetCount) {
                  completed++
                } else if (cursor < todayKey && status != LogStatus.SKIPPED || status == LogStatus.MISSED) {
                  missed++
                }
              }
            } else {
              if (status == LogStatus.COMPLETED || (log?.completedCount ?: 0) > 0) {
                scheduled++
                completed++
              } else if (status == LogStatus.MISSED) {
                scheduled++
                missed++
              }
            }
          }
          cursor = DayKey.addDays(cursor, 1)
        }

        chartPoints.add(
          ChartBarPoint(
            label = "W${4 - weekIdx}",
            subLabel = DayKey.formatShortDate(bucketStart),
            completedCount = completed,
            scheduledCount = scheduled,
            missedCount = missed,
          )
        )
      }
    }

    val perHabitStats =
      habits.map { habit ->
        val habitLogs = logsByHabit[habit.id].orEmpty()
        val logMap = habitLogs.associateBy { it.dayKey }
        val (currentStreak, bestStreak) = computeStreaks(habit, habitLogs, todayKey)

        var scheduled = 0
        var completed = 0
        var missed = 0

        if (isDailyHabit(habit)) {
          var cursor = max(habit.createdDayKey, startRange)
          while (cursor <= todayKey) {
            if (isScheduledOn(habit, cursor)) {
              scheduled++
              val log = logMap[cursor]
              val status = LogStatus.fromString(log?.status)
              if (status == LogStatus.COMPLETED || (log?.completedCount ?: 0) >= habit.targetCount) {
                completed++
              } else if ((cursor < todayKey && status != LogStatus.SKIPPED) || status == LogStatus.MISSED) {
                missed++
              }
            }
            cursor = DayKey.addDays(cursor, 1)
          }
        } else {
          // Weekly habit: evaluate weeks intersecting range
          val weeksCount = if (period == AnalyticsPeriod.WEEKLY) 1 else 4
          scheduled = habit.targetCount * weeksCount
          completed =
            habitLogs
              .filter { it.dayKey in startRange..todayKey }
              .sumOf {
                if (it.status == LogStatus.COMPLETED.name) max(1, it.completedCount)
                else it.completedCount
              }
          missed = max(0, scheduled - completed).let { remaining ->
            // Only count missed from fully elapsed weeks or explicit MISSED logs
            val explicitMissed = habitLogs.count { it.dayKey in startRange..todayKey && it.status == LogStatus.MISSED.name }
            if (period == AnalyticsPeriod.WEEKLY) explicitMissed else max(explicitMissed, (habit.targetCount * 3 - completed).coerceAtLeast(0))
          }
        }

        PerHabitAnalytics(
          habit = habit,
          completedCount = completed,
          scheduledCount = max(scheduled, completed),
          missedCount = missed,
          currentStreak = currentStreak,
          bestStreak = bestStreak,
        )
      }

    val totalCompleted = chartPoints.sumOf { it.completedCount }
    val totalScheduled = chartPoints.sumOf { it.scheduledCount }
    val totalMissed = chartPoints.sumOf { it.missedCount }
    val consistencyPercent =
      if (totalScheduled == 0) 0 else ((totalCompleted * 100f) / totalScheduled).toInt().coerceIn(0, 100)
    val topStreak = perHabitStats.maxOfOrNull { it.bestStreak } ?: 0

    return AnalyticsSummary(
      period = period,
      consistencyPercent = consistencyPercent,
      totalCompleted = totalCompleted,
      totalMissed = totalMissed,
      topStreak = topStreak,
      chartPoints = chartPoints,
      perHabitStats = perHabitStats.sortedByDescending { it.consistencyPercent },
    )
  }
}

object MilestoneCatalog {
  val definitions: List<MilestoneDefinition> =
    listOf(
      MilestoneDefinition(
        key = "first_step",
        title = "First Step",
        description = "Complete your very first habit check-in.",
        targetValue = 1,
        category = "Getting Started",
        accentHex = 0xFF2D6A4FL,
      ),
      MilestoneDefinition(
        key = "streak_3",
        title = "Spark Ignited",
        description = "Maintain a 3-day or 3-week streak on any habit.",
        targetValue = 3,
        category = "Streaks",
        accentHex = 0xFFF4A261L,
      ),
      MilestoneDefinition(
        key = "streak_7",
        title = "Week Warrior",
        description = "Reach a 7-period consecutive streak.",
        targetValue = 7,
        category = "Streaks",
        accentHex = 0xFFE07A5FL,
      ),
      MilestoneDefinition(
        key = "streak_14",
        title = "Fortnight Focus",
        description = "Hold a 14-day unbroken streak.",
        targetValue = 14,
        category = "Streaks",
        accentHex = 0xFF2A9D8FL,
      ),
      MilestoneDefinition(
        key = "streak_30",
        title = "Monthly Master",
        description = "Achieve a legendary 30-day streak.",
        targetValue = 30,
        category = "Streaks",
        accentHex = 0xFF8338ECL,
      ),
      MilestoneDefinition(
        key = "perfect_day",
        title = "Perfect Day",
        description = "Complete 100% of your scheduled habits in a single day.",
        targetValue = 1,
        category = "Consistency",
        accentHex = 0xFF3D5A80L,
      ),
      MilestoneDefinition(
        key = "habit_architect",
        title = "Habit Architect",
        description = "Build a routine with 5 or more active habits.",
        targetValue = 5,
        category = "Routine",
        accentHex = 0xFF6D597AL,
      ),
      MilestoneDefinition(
        key = "total_25",
        title = "Quarter Century",
        description = "Log 25 total habit completions.",
        targetValue = 25,
        category = "Volume",
        accentHex = 0xFF457B9DL,
      ),
      MilestoneDefinition(
        key = "total_100",
        title = "Century Club",
        description = "Log 100 total habit completions offline.",
        targetValue = 100,
        category = "Volume",
        accentHex = 0xFFB56576L,
      ),
    )

  fun evaluate(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    unlockedEntities: List<MilestoneEntity>,
    todayKey: Int = DayKey.today(),
  ): List<MilestoneUiItem> {
    val unlockedMap = unlockedEntities.associateBy { it.key }
    val logsByHabit = logs.groupBy { it.habitId }

    val totalCompletions =
      logs.count { it.status == LogStatus.COMPLETED.name || it.completedCount > 0 }

    val maxBestStreak =
      habits.maxOfOrNull { habit ->
        HabitCalculator.computeStreaks(habit, logsByHabit[habit.id].orEmpty(), todayKey).second
      } ?: 0

    val activeHabitCount = habits.count { !it.archived }

    // Check if any day had >= 1 scheduled daily habit and 100% completion
    val completedDaysCount =
      logs
        .filter { it.status == LogStatus.COMPLETED.name }
        .groupBy { it.dayKey }
        .count { (dayKey, dayLogs) ->
          val scheduledDaily = habits.filter { HabitCalculator.isDailyHabit(it) && dayKey >= it.createdDayKey && HabitCalculator.isScheduledOn(it, dayKey) }
          scheduledDaily.isNotEmpty() &&
            scheduledDaily.all { h -> dayLogs.any { it.habitId == h.id && it.status == LogStatus.COMPLETED.name } }
        }

    return definitions.map { def ->
      val currentVal =
        when (def.key) {
          "first_step" -> min(1, totalCompletions)
          "streak_3" -> min(3, maxBestStreak)
          "streak_7" -> min(7, maxBestStreak)
          "streak_14" -> min(14, maxBestStreak)
          "streak_30" -> min(30, maxBestStreak)
          "perfect_day" -> min(1, completedDaysCount)
          "habit_architect" -> min(5, activeHabitCount)
          "total_25" -> min(25, totalCompletions)
          "total_100" -> min(100, totalCompletions)
          else -> 0
        }
      val existing = unlockedMap[def.key]
      val isUnlocked = existing != null || currentVal >= def.targetValue
      MilestoneUiItem(
        definition = def,
        currentValue = currentVal,
        isUnlocked = isUnlocked,
        unlockedAtMillis = existing?.unlockedAtMillis,
      )
    }
  }
}
