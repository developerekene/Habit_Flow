package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.domain.DayKey
import com.example.domain.GoalType
import com.example.domain.HabitIconCatalog
import com.example.domain.LogStatus
import com.example.domain.MonthCalendarCell
import com.example.ui.HabitDetailUiState
import com.example.ui.components.DayLogActionDialog
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
  uiState: HabitDetailUiState,
  onBack: () -> Unit,
  onPrevMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onEditHabit: (HabitEntity) -> Unit,
  onDeleteHabit: (Long) -> Unit,
  onToggleToday: (HabitEntity) -> Unit,
  onUpdateDayStatus: (HabitEntity, Int, LogStatus, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val habit = uiState.habit
  var selectedCell by remember { mutableStateOf<MonthCalendarCell?>(null) }
  var showDeleteDialog by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text(habit?.name ?: "Habit Detail") },
      navigationIcon = {
        IconButton(
          onClick = onBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
      },
      actions = {
        if (habit != null) {
          IconButton(
            onClick = { onEditHabit(habit) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_edit_button"),
          ) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit habit")
          }
          IconButton(
            onClick = { showDeleteDialog = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_delete_button"),
          ) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "Delete habit",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      },
      colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )

    if (habit == null) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Habit not found.", style = MaterialTheme.typography.bodyLarge)
      }
      return
    }

    val habitColor = Color(habit.colorHex)
    val streakUnit = if (habit.goalType == GoalType.WEEKLY.name) "wks" else "days"

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Header Summary Card
        item(key = "summary_header") {
          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = habitColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, habitColor.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier =
                    Modifier.size(52.dp)
                      .clip(RoundedCornerShape(16.dp))
                      .background(habitColor),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = HabitIconCatalog.iconFor(habit.iconKey),
                    contentDescription = habit.name,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                  )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(text = habit.name, style = MaterialTheme.typography.titleLarge)
                  if (habit.description.isNotBlank()) {
                    Text(
                      text = habit.description,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  val goalText =
                    if (habit.goalType == GoalType.WEEKLY.name) {
                      "Weekly goal: ${habit.targetCount}x per week"
                    } else {
                      "Daily goal: ${habit.targetCount}x per day"
                    }
                  Text(
                    text = goalText,
                    style = MaterialTheme.typography.labelMedium,
                    color = habitColor,
                  )
                }
              }

              if (habit.reminderEnabled) {
                val amPm = if (habit.reminderHour < 12) "AM" else "PM"
                val displayHour = when {
                  habit.reminderHour == 0 -> 12
                  habit.reminderHour > 12 -> habit.reminderHour - 12
                  else -> habit.reminderHour
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = habitColor,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = String.format(Locale.getDefault(), "Reminder at %d:%02d %s", displayHour, habit.reminderMinute, amPm),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Button(
                onClick = { onToggleToday(habit) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("detail_log_today_button"),
              ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Toggle Today's Check-In")
              }
            }
          }
        }

        // 4 Stat Metric Cards
        item(key = "metrics") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              DetailStatCard(
                label = "Current Streak",
                value = "${uiState.currentStreak} $streakUnit",
                accent = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
              )
              DetailStatCard(
                label = "Best Streak",
                value = "${uiState.bestStreak} $streakUnit",
                accent = habitColor,
                modifier = Modifier.weight(1f),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              DetailStatCard(
                label = "Total Done",
                value = "${uiState.totalCompletions}",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
              DetailStatCard(
                label = "Missed (60d)",
                value = "${uiState.missedCount}",
                accent = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // Monthly Completion Calendar
        item(key = "calendar") {
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("habit_history_calendar"),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.minimumInteractiveComponentSize()) {
                  Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Text(
                  text = DayKey.formatMonthYear(uiState.monthReferenceDayKey),
                  style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.minimumInteractiveComponentSize()) {
                  Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                }
              }

              // Weekday header
              Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                  Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                  )
                }
              }

              // Calendar grid rows
              val rows = uiState.monthCells.chunked(7)
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { weekRow ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    weekRow.forEach { cell ->
                      val cellBg =
                        when {
                          !cell.isCurrentMonth -> Color.Transparent
                          cell.status == LogStatus.COMPLETED -> habitColor
                          cell.status == LogStatus.PARTIAL -> habitColor.copy(alpha = 0.35f)
                          cell.status == LogStatus.MISSED -> MaterialTheme.colorScheme.errorContainer
                          cell.status == LogStatus.SKIPPED -> MaterialTheme.colorScheme.surfaceVariant
                          else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }
                      val cellTextColor =
                        when {
                          !cell.isCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                          cell.status == LogStatus.COMPLETED -> Color.White
                          cell.status == LogStatus.MISSED -> MaterialTheme.colorScheme.onErrorContainer
                          cell.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                          else -> MaterialTheme.colorScheme.onSurface
                        }

                      Box(
                        modifier =
                          Modifier.weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cellBg)
                            .then(
                              if (cell.isCurrentMonth && !cell.isFuture) {
                                Modifier.clickable { selectedCell = cell }
                              } else {
                                Modifier
                              }
                            ),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = "${cell.dayOfMonth}",
                          style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight =
                              if (cell.status == LogStatus.COMPLETED) FontWeight.Bold
                              else FontWeight.Medium,
                          ),
                          color = cellTextColor,
                        )
                      }
                    }
                  }
                }
              }

              // Legend
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                CalendarLegendItem(color = habitColor, label = "Done")
                CalendarLegendItem(color = MaterialTheme.colorScheme.errorContainer, label = "Missed")
                CalendarLegendItem(color = MaterialTheme.colorScheme.surfaceVariant, label = "Skipped")
              }
            }
          }
        }

        // Recent Log History
        item(key = "history_title") {
          Text(
            text = "Recent Check-In History",
            style = MaterialTheme.typography.titleMedium,
          )
        }

        if (uiState.recentLogs.isEmpty()) {
          item(key = "no_logs") {
            Text(
              text = "Tap any past or today date on the calendar to log or update history.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          items(uiState.recentLogs, key = { it.id }) { log ->
            val status = LogStatus.fromString(log.status)
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector =
                      when (status) {
                        LogStatus.COMPLETED -> Icons.Rounded.Check
                        LogStatus.MISSED -> Icons.Rounded.EventBusy
                        else -> Icons.Rounded.LocalFireDepartment
                      },
                    contentDescription = null,
                    tint =
                      when (status) {
                        LogStatus.COMPLETED -> habitColor
                        LogStatus.MISSED -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                      },
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(
                      text = DayKey.formatFullDate(log.dayKey),
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                    if (log.note.isNotBlank()) {
                      Text(
                        text = log.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
                Text(
                  text = status.name.lowercase().replaceFirstChar { it.uppercase() },
                  style = MaterialTheme.typography.labelMedium,
                  color =
                    if (status == LogStatus.MISSED) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }

  selectedCell?.let { cell ->
    DayLogActionDialog(
      habitName = habit?.name ?: "",
      dayKey = cell.dayKey,
      currentStatus = cell.status,
      currentNote = cell.note,
      onDismiss = { selectedCell = null },
      onSelectStatus = { status, note ->
        if (habit != null) {
          onUpdateDayStatus(habit, cell.dayKey, status, note)
        }
        selectedCell = null
      },
    )
  }

  if (showDeleteDialog && habit != null) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text("Delete \"${habit.name}\"?") },
      text = { Text("This removes the habit and all its local completion history.") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteDialog = false
            onDeleteHabit(habit.id)
          }
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun DetailStatCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
        ),
        color = accent,
      )
    }
  }
}

@Composable
private fun CalendarLegendItem(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
