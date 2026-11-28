package com.example.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity

enum class GoalType(val label: String) {
  DAILY("Daily"),
  WEEKLY("Weekly"),
}

enum class LogStatus {
  NONE,
  PARTIAL,
  COMPLETED,
  MISSED,
  SKIPPED;

  companion object {
    fun fromString(raw: String?): LogStatus =
      entries.firstOrNull { it.name == raw } ?: NONE
  }
}

enum class TodayFilter(val label: String) {
  ALL("All"),
  REMAINING("To Do"),
  COMPLETED("Done"),
  MISSED("Missed"),
}

enum class AnalyticsPeriod(val label: String) {
  WEEKLY("Weekly"),
  MONTHLY("Monthly"),
}

data class HabitIconOption(
  val key: String,
  val label: String,
  val icon: ImageVector,
)

object HabitIconCatalog {
  val all: List<HabitIconOption> =
    listOf(
      HabitIconOption("check", "Routine", Icons.Rounded.CheckCircle),
      HabitIconOption("water", "Hydrate", Icons.Rounded.LocalDrink),
      HabitIconOption("run", "Run", Icons.Rounded.DirectionsRun),
      HabitIconOption("walk", "Walk", Icons.Rounded.DirectionsWalk),
      HabitIconOption("fitness", "Workout", Icons.Rounded.FitnessCenter),
      HabitIconOption("book", "Read", Icons.Rounded.AutoStories),
      HabitIconOption("meditate", "Mindful", Icons.Rounded.SelfImprovement),
      HabitIconOption("sleep", "Sleep", Icons.Rounded.Bedtime),
      HabitIconOption("journal", "Journal", Icons.Rounded.EditNote),
      HabitIconOption("nutrition", "Eat Well", Icons.Rounded.Restaurant),
      HabitIconOption("code", "Focus", Icons.Rounded.Code),
      HabitIconOption("music", "Practice", Icons.Rounded.MusicNote),
      HabitIconOption("sun", "Morning", Icons.Rounded.WbSunny),
      HabitIconOption("nature", "Calm", Icons.Rounded.Spa),
      HabitIconOption("heart", "Health", Icons.Rounded.Favorite),
      HabitIconOption("savings", "Save", Icons.Rounded.Savings),
    )

  fun iconFor(key: String): ImageVector =
    all.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.CheckCircle
}

data class HabitColorOption(
  val hex: Long,
  val name: String,
) {
  val color: Color
    get() = Color(hex)
}

object HabitColorCatalog {
  val all: List<HabitColorOption> =
    listOf(
      HabitColorOption(0xFF2D6A4FL, "Forest Sage"),
      HabitColorOption(0xFFE07A5FL, "Terracotta"),
      HabitColorOption(0xFF2A9D8FL, "Jade Teal"),
      HabitColorOption(0xFFF4A261L, "Warm Amber"),
      HabitColorOption(0xFF3D5A80L, "Slate Indigo"),
      HabitColorOption(0xFF81B29AL, "Eucalyptus"),
      HabitColorOption(0xFFE76F51L, "Burnt Coral"),
      HabitColorOption(0xFF6D597AL, "Plum Dusk"),
      HabitColorOption(0xFF457B9DL, "Coastal Blue"),
      HabitColorOption(0xFFB56576L, "Rosewood"),
    )
}

data class StarterHabitTemplate(
  val name: String,
  val description: String,
  val iconKey: String,
  val colorHex: Long,
  val goalType: GoalType,
  val targetCount: Int,
  val reminderHour: Int,
  val reminderMinute: Int,
)

object StarterTemplates {
  val all: List<StarterHabitTemplate> =
    listOf(
      StarterHabitTemplate(
        name = "Morning Hydration",
        description = "Drink a tall glass of water right after waking",
        iconKey = "water",
        colorHex = 0xFF2A9D8FL,
        goalType = GoalType.DAILY,
        targetCount = 1,
        reminderHour = 7,
        reminderMinute = 30,
      ),
      StarterHabitTemplate(
        name = "Read 15 Pages",
        description = "Calm screen-free reading session",
        iconKey = "book",
        colorHex = 0xFFE07A5FL,
        goalType = GoalType.DAILY,
        targetCount = 1,
        reminderHour = 21,
        reminderMinute = 0,
      ),
      StarterHabitTemplate(
        name = "Active Movement",
        description = "30 minutes of walking, running, or stretching",
        iconKey = "run",
        colorHex = 0xFF2D6A4FL,
        goalType = GoalType.WEEKLY,
        targetCount = 4,
        reminderHour = 17,
        reminderMinute = 30,
      ),
      StarterHabitTemplate(
        name = "Mindful Breathing",
        description = "5 minutes of quiet reset",
        iconKey = "meditate",
        colorHex = 0xFF6D597AL,
        goalType = GoalType.DAILY,
        targetCount = 1,
        reminderHour = 12,
        reminderMinute = 30,
      ),
    )
}

data class HabitUiItem(
  val entity: HabitEntity,
  val selectedDayKey: Int,
  val selectedDayCount: Int,
  val selectedDayStatus: LogStatus,
  val selectedDayNote: String,
  val isScheduledOnSelectedDay: Boolean,
  val currentStreak: Int,
  val bestStreak: Int,
  val weeklyCompletedCount: Int,
  val recentMissedDays: List<Int>,
  val totalCompletions: Int,
) {
  val goalType: GoalType
    get() = if (entity.goalType == GoalType.WEEKLY.name) GoalType.WEEKLY else GoalType.DAILY

  val isCompletedOnSelectedDay: Boolean
    get() = selectedDayStatus == LogStatus.COMPLETED ||
      (goalType == GoalType.DAILY && selectedDayCount >= entity.targetCount) ||
      (goalType == GoalType.WEEKLY && selectedDayCount >= 1 && selectedDayStatus == LogStatus.COMPLETED)

  val isMissedOnSelectedDay: Boolean
    get() = selectedDayStatus == LogStatus.MISSED ||
      (selectedDayKey < DayKey.today() &&
        goalType == GoalType.DAILY &&
        isScheduledOnSelectedDay &&
        selectedDayStatus != LogStatus.COMPLETED &&
        selectedDayStatus != LogStatus.SKIPPED &&
        selectedDayKey >= entity.createdDayKey)
}

data class DailyOverviewStats(
  val totalScheduled: Int,
  val completedCount: Int,
  val missedRecentlyCount: Int,
  val topActiveStreak: Int,
) {
  val progressFraction: Float
    get() = if (totalScheduled == 0) 0f else (completedCount.toFloat() / totalScheduled).coerceIn(0f, 1f)
}

data class MissedHabitEntry(
  val habit: HabitEntity,
  val dayKey: Int,
  val note: String,
)

data class ChartBarPoint(
  val label: String,
  val subLabel: String,
  val completedCount: Int,
  val scheduledCount: Int,
  val missedCount: Int,
) {
  val completionRate: Float
    get() = if (scheduledCount == 0) 0f else (completedCount.toFloat() / scheduledCount).coerceIn(0f, 1f)
}

data class PerHabitAnalytics(
  val habit: HabitEntity,
  val completedCount: Int,
  val scheduledCount: Int,
  val missedCount: Int,
  val currentStreak: Int,
  val bestStreak: Int,
) {
  val consistencyPercent: Int
    get() = if (scheduledCount == 0) 0 else ((completedCount * 100f) / scheduledCount).toInt().coerceIn(0, 100)
}

data class AnalyticsSummary(
  val period: AnalyticsPeriod,
  val consistencyPercent: Int,
  val totalCompleted: Int,
  val totalMissed: Int,
  val topStreak: Int,
  val chartPoints: List<ChartBarPoint>,
  val perHabitStats: List<PerHabitAnalytics>,
)

data class MilestoneDefinition(
  val key: String,
  val title: String,
  val description: String,
  val targetValue: Int,
  val category: String,
  val accentHex: Long,
)

data class MilestoneUiItem(
  val definition: MilestoneDefinition,
  val currentValue: Int,
  val isUnlocked: Boolean,
  val unlockedAtMillis: Long?,
) {
  val progressFraction: Float
    get() = if (definition.targetValue <= 0) 1f else (currentValue.toFloat() / definition.targetValue).coerceIn(0f, 1f)
}

data class MonthCalendarCell(
  val dayKey: Int,
  val dayOfMonth: Int,
  val isCurrentMonth: Boolean,
  val isFuture: Boolean,
  val isScheduled: Boolean,
  val status: LogStatus,
  val completedCount: Int,
  val note: String,
)
