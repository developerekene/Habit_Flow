package com.example

import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.domain.AnalyticsPeriod
import com.example.domain.DayKey
import com.example.domain.GoalType
import com.example.domain.HabitCalculator
import com.example.domain.LogStatus
import com.example.domain.MilestoneCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitCalculatorTest {

  @Test
  fun `daily streak counts consecutive completions and detects missed days`() {
    val today = DayKey.of(2026, 11, 18)
    val dMinus1 = DayKey.addDays(today, -1)
    val dMinus2 = DayKey.addDays(today, -2)
    val dMinus3 = DayKey.addDays(today, -3)
    val dMinus4 = DayKey.addDays(today, -4)

    val habit =
      HabitEntity(
        id = 1L,
        name = "Morning Run",
        createdDayKey = dMinus4,
        goalType = GoalType.DAILY.name,
        targetCount = 1,
      )

    val logs =
      listOf(
        HabitLogEntity(habitId = 1L, dayKey = today, completedCount = 1, status = LogStatus.COMPLETED.name),
        HabitLogEntity(habitId = 1L, dayKey = dMinus1, completedCount = 1, status = LogStatus.COMPLETED.name),
        // dMinus2 is missed
        HabitLogEntity(habitId = 1L, dayKey = dMinus3, completedCount = 1, status = LogStatus.COMPLETED.name),
        HabitLogEntity(habitId = 1L, dayKey = dMinus4, completedCount = 1, status = LogStatus.COMPLETED.name),
      )

    val (currentStreak, bestStreak) = HabitCalculator.computeStreaks(habit, logs, today)
    assertEquals(2, currentStreak)
    assertEquals(2, bestStreak)

    val missedDays = HabitCalculator.computeRecentMissedDays(habit, logs, today, lookbackDays = 7)
    assertEquals(listOf(dMinus2), missedDays)
  }

  @Test
  fun `weekly analytics and milestone evaluation work accurately`() {
    val today = DayKey.of(2026, 11, 18)
    val habit =
      HabitEntity(
        id = 2L,
        name = "Read Book",
        createdDayKey = DayKey.addDays(today, -2),
        goalType = GoalType.DAILY.name,
        targetCount = 1,
      )
    val logs =
      listOf(
        HabitLogEntity(habitId = 2L, dayKey = today, completedCount = 1, status = LogStatus.COMPLETED.name),
        HabitLogEntity(habitId = 2L, dayKey = DayKey.addDays(today, -1), completedCount = 1, status = LogStatus.COMPLETED.name),
        HabitLogEntity(habitId = 2L, dayKey = DayKey.addDays(today, -2), completedCount = 1, status = LogStatus.COMPLETED.name),
      )

    val analytics = HabitCalculator.computeAnalytics(listOf(habit), logs, AnalyticsPeriod.WEEKLY, today)
    assertEquals(100, analytics.consistencyPercent)
    assertEquals(3, analytics.totalCompleted)
    assertEquals(0, analytics.totalMissed)
    assertEquals(3, analytics.topStreak)

    val milestones = MilestoneCatalog.evaluate(listOf(habit), logs, emptyList(), today)
    assertTrue(milestones.first { it.definition.key == "first_step" }.isUnlocked)
    assertTrue(milestones.first { it.definition.key == "streak_3" }.isUnlocked)
    assertTrue(milestones.first { it.definition.key == "perfect_day" }.isUnlocked)
  }
}
