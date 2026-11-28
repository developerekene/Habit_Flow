package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.local.HabitEntity
import com.example.domain.GoalType
import java.util.Calendar

object ReminderScheduler {

  private fun buildPendingIntent(context: Context, habitId: Long): PendingIntent {
    val intent =
      Intent(context, HabitReminderReceiver::class.java).apply {
        putExtra(NotificationHelper.EXTRA_HABIT_ID, habitId)
      }
    return PendingIntent.getBroadcast(
      context,
      habitId.toInt(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun scheduleReminder(context: Context, habit: HabitEntity) {
    if (!habit.reminderEnabled || habit.archived) {
      cancelReminder(context, habit.id)
      return
    }
    NotificationHelper.ensureChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val triggerAt = computeNextTriggerMillis(habit)
    val pendingIntent = buildPendingIntent(context, habit.id)
    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
  }

  fun cancelReminder(context: Context, habitId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pendingIntent = buildPendingIntent(context, habitId)
    alarmManager.cancel(pendingIntent)
  }

  fun rescheduleAll(context: Context, habits: List<HabitEntity>, masterEnabled: Boolean) {
    for (habit in habits) {
      if (masterEnabled && habit.reminderEnabled && !habit.archived) {
        scheduleReminder(context, habit)
      } else {
        cancelReminder(context, habit.id)
      }
    }
  }

  private fun computeNextTriggerMillis(habit: HabitEntity): Long {
    val now = Calendar.getInstance()
    val candidate =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, habit.reminderHour)
        set(Calendar.MINUTE, habit.reminderMinute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }

    if (candidate.timeInMillis <= now.timeInMillis) {
      candidate.add(Calendar.DAY_OF_YEAR, 1)
    }

    if (habit.goalType != GoalType.WEEKLY.name && habit.scheduledDaysMask != 0) {
      for (i in 0 until 7) {
        val dayBit = 1 shl (candidate.get(Calendar.DAY_OF_WEEK) - 1)
        if ((habit.scheduledDaysMask and dayBit) != 0) {
          break
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    return candidate.timeInMillis
  }
}
