package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.HabitDatabase
import com.example.data.local.ThemePreferences
import com.example.domain.DayKey
import com.example.domain.LogStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HabitReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val habitId = intent.getLongExtra(NotificationHelper.EXTRA_HABIT_ID, -1L)
    if (habitId <= 0L) return

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = ThemePreferences(context)
        val masterEnabled = prefs.masterRemindersEnabled.first()
        val dao = HabitDatabase.getInstance(context).habitDao()
        val habit = dao.getHabitById(habitId)
        if (habit != null && masterEnabled && habit.reminderEnabled && !habit.archived) {
          val todayLog = dao.getLog(habit.id, DayKey.today())
          val alreadyDone = todayLog?.status == LogStatus.COMPLETED.name
          if (!alreadyDone) {
            NotificationHelper.showHabitReminder(
              context = context,
              habitId = habit.id,
              habitName = habit.name,
              habitCue = habit.description,
            )
          }
          ReminderScheduler.scheduleReminder(context, habit)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = ThemePreferences(context)
        val masterEnabled = prefs.masterRemindersEnabled.first()
        val dao = HabitDatabase.getInstance(context).habitDao()
        val habits = dao.getHabitsWithReminders()
        ReminderScheduler.rescheduleAll(context, habits, masterEnabled)
      } finally {
        pendingResult.finish()
      }
    }
  }
}
