package com.example.data

import android.content.Context
import com.example.data.local.HabitDao
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePreferences
import com.example.domain.DayKey
import com.example.domain.GoalType
import com.example.domain.LogStatus
import com.example.domain.MilestoneCatalog
import com.example.domain.MilestoneDefinition
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class HabitRepository(
  private val context: Context,
  private val dao: HabitDao,
  private val prefs: ThemePreferences,
) {
  val activeHabits: Flow<List<HabitEntity>> = dao.observeActiveHabits()
  val allHabits: Flow<List<HabitEntity>> = dao.observeAllHabits()
  val allLogs: Flow<List<HabitLogEntity>> = dao.observeAllLogs()
  val unlockedMilestones: Flow<List<MilestoneEntity>> = dao.observeUnlockedMilestones()
  val themeMode: Flow<ThemeMode> = prefs.themeMode
  val masterRemindersEnabled: Flow<Boolean> = prefs.masterRemindersEnabled

  fun observeHabit(habitId: Long): Flow<HabitEntity?> = dao.observeHabitById(habitId)

  fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> =
    dao.observeLogsForHabit(habitId)

  suspend fun saveHabit(habit: HabitEntity): Long {
    val id =
      if (habit.id == 0L) {
        dao.insertHabit(habit)
      } else {
        dao.updateHabit(habit)
        habit.id
      }
    val saved = habit.copy(id = id)
    val masterEnabled = prefs.masterRemindersEnabled.first()
    if (masterEnabled && saved.reminderEnabled && !saved.archived) {
      ReminderScheduler.scheduleReminder(context, saved)
    } else {
      ReminderScheduler.cancelReminder(context, id)
    }
    syncMilestones()
    return id
  }

  suspend fun deleteHabit(habitId: Long) {
    ReminderScheduler.cancelReminder(context, habitId)
    dao.deleteHabitById(habitId)
  }

  suspend fun toggleOrIncrementHabit(habit: HabitEntity, dayKey: Int): List<MilestoneDefinition> {
    val existing = dao.getLog(habit.id, dayKey)
    val currentCount = existing?.completedCount ?: 0
    val currentStatus = LogStatus.fromString(existing?.status)
    val isDaily = habit.goalType != GoalType.WEEKLY.name

    if (isDaily) {
      if (habit.targetCount <= 1) {
        if (currentStatus == LogStatus.COMPLETED) {
          dao.deleteLog(habit.id, dayKey)
        } else {
          dao.upsertLog(
            HabitLogEntity(
              id = existing?.id ?: 0L,
              habitId = habit.id,
              dayKey = dayKey,
              completedCount = 1,
              status = LogStatus.COMPLETED.name,
              note = "",
            )
          )
        }
      } else {
        val nextCount =
          if (currentStatus == LogStatus.COMPLETED || currentCount >= habit.targetCount) 0
          else currentCount + 1
        if (nextCount == 0) {
          dao.deleteLog(habit.id, dayKey)
        } else {
          val nextStatus =
            if (nextCount >= habit.targetCount) LogStatus.COMPLETED.name else LogStatus.PARTIAL.name
          dao.upsertLog(
            HabitLogEntity(
              id = existing?.id ?: 0L,
              habitId = habit.id,
              dayKey = dayKey,
              completedCount = nextCount,
              status = nextStatus,
              note = existing?.note ?: "",
            )
          )
        }
      }
    } else {
      // Weekly habit: tap logs +1 completion on that day (or toggles 0 <-> 1)
      if (currentStatus == LogStatus.COMPLETED && currentCount >= 1) {
        dao.deleteLog(habit.id, dayKey)
      } else {
        dao.upsertLog(
          HabitLogEntity(
            id = existing?.id ?: 0L,
            habitId = habit.id,
            dayKey = dayKey,
            completedCount = 1,
            status = LogStatus.COMPLETED.name,
            note = "",
          )
        )
      }
    }

    return syncMilestones()
  }

  suspend fun setDayLogStatus(
    habit: HabitEntity,
    dayKey: Int,
    status: LogStatus,
    note: String = "",
  ): List<MilestoneDefinition> {
    val existing = dao.getLog(habit.id, dayKey)
    when (status) {
      LogStatus.NONE -> dao.deleteLog(habit.id, dayKey)
      LogStatus.COMPLETED ->
        dao.upsertLog(
          HabitLogEntity(
            id = existing?.id ?: 0L,
            habitId = habit.id,
            dayKey = dayKey,
            completedCount = habit.targetCount.coerceAtLeast(1),
            status = LogStatus.COMPLETED.name,
            note = note,
          )
        )
      LogStatus.MISSED,
      LogStatus.SKIPPED,
      LogStatus.PARTIAL ->
        dao.upsertLog(
          HabitLogEntity(
            id = existing?.id ?: 0L,
            habitId = habit.id,
            dayKey = dayKey,
            completedCount = if (status == LogStatus.MISSED || status == LogStatus.SKIPPED) 0 else 1,
            status = status.name,
            note = note,
          )
        )
    }
    return syncMilestones()
  }

  suspend fun syncMilestones(): List<MilestoneDefinition> {
    val habits = dao.observeAllHabits().first()
    val logs = dao.observeAllLogs().first()
    val existingUnlocked = dao.getUnlockedMilestonesOnce()
    val existingKeys = existingUnlocked.map { it.key }.toSet()

    val evaluated = MilestoneCatalog.evaluate(habits, logs, existingUnlocked, DayKey.today())
    val newlyUnlocked =
      evaluated.filter { it.isUnlocked && it.definition.key !in existingKeys }

    if (newlyUnlocked.isNotEmpty()) {
      val now = System.currentTimeMillis()
      dao.insertMilestones(
        newlyUnlocked.map { MilestoneEntity(key = it.definition.key, unlockedAtMillis = now) }
      )
    }
    return newlyUnlocked.map { it.definition }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    prefs.setThemeMode(mode)
  }

  suspend fun setMasterRemindersEnabled(enabled: Boolean) {
    prefs.setMasterRemindersEnabled(enabled)
    val habits = dao.getHabitsWithReminders()
    ReminderScheduler.rescheduleAll(context, habits, enabled)
  }

  fun sendTestReminder(habitName: String = "Evening Wind-Down") {
    NotificationHelper.showHabitReminder(
      context = context,
      habitId = 9999L,
      habitName = habitName,
      habitCue = "Your HabitFlow offline reminders are active and ready.",
    )
  }

  suspend fun clearAllData() {
    val habits = dao.getHabitsWithReminders()
    habits.forEach { ReminderScheduler.cancelReminder(context, it.id) }
    dao.deleteAllLogs()
    dao.deleteAllHabits()
    dao.deleteAllMilestones()
  }
}
