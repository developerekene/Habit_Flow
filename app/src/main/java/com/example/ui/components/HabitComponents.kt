package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DayKey
import com.example.domain.GoalType
import com.example.domain.HabitIconCatalog
import com.example.domain.HabitUiItem
import com.example.domain.LogStatus
import com.example.domain.MilestoneDefinition
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CircularProgressRing(
  progress: Float,
  size: Dp = 84.dp,
  strokeWidth: Dp = 9.dp,
  trackColor: Color,
  progressColor: Color,
  centerTitle: String,
  centerSubtitle: String? = null,
  centerTextColor: Color = Color.White,
  modifier: Modifier = Modifier,
) {
  val animatedProgress by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
      label = "progress_ring",
    )

  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      if (animatedProgress > 0f) {
        drawArc(
          color = progressColor,
          startAngle = -90f,
          sweepAngle = 360f * animatedProgress,
          useCenter = false,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = centerTitle,
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
        ),
        color = centerTextColor,
      )
      if (centerSubtitle != null) {
        Text(
          text = centerSubtitle,
          style = MaterialTheme.typography.labelSmall,
          color = centerTextColor.copy(alpha = 0.8f),
        )
      }
    }
  }
}

@Composable
fun HabitCard(
  item: HabitUiItem,
  onToggleComplete: () -> Unit,
  onOpenDetail: () -> Unit,
  onMarkMissedOrSkip: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val habit = item.entity
  val habitColor = Color(habit.colorHex)
  val isDone = item.isCompletedOnSelectedDay
  val isMissed = item.isMissedOnSelectedDay
  val isSkipped = item.selectedDayStatus == LogStatus.SKIPPED
  var menuExpanded by remember { mutableStateOf(false) }

  val cardContainer by
    animateColorAsState(
      targetValue =
        when {
          isDone -> MaterialTheme.colorScheme.surfaceContainerLow
          isMissed -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
          else -> MaterialTheme.colorScheme.surface
        },
      animationSpec = tween(220),
      label = "habit_card_bg",
    )

  val borderColor =
    when {
      isDone -> habitColor.copy(alpha = 0.45f)
      isMissed -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
      else -> MaterialTheme.colorScheme.outlineVariant
    }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onOpenDetail)
        .testTag("habit_card_${habit.id}"),
    shape = MaterialTheme.shapes.large,
    color = cardContainer,
    border = BorderStroke(1.dp, borderColor),
    tonalElevation = if (isDone) 0.dp else 2.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Habit icon badge
      Box(
        modifier =
          Modifier.size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(habitColor.copy(alpha = if (isDone) 0.22f else 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = HabitIconCatalog.iconFor(habit.iconKey),
          contentDescription = habit.name,
          tint = habitColor,
          modifier = Modifier.size(24.dp),
        )
      }

      Spacer(modifier = Modifier.width(14.dp))

      // Middle info
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = habit.name,
            style = MaterialTheme.typography.titleMedium.copy(
              textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
            ),
            color =
              if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
              else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (habit.reminderEnabled) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Rounded.NotificationsActive,
              contentDescription = "Reminder enabled",
              tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
              modifier = Modifier.size(14.dp),
            )
          }
        }

        if (habit.description.isNotBlank()) {
          Text(
            text = habit.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Goal badge
          val goalLabel =
            if (item.goalType == GoalType.WEEKLY) {
              "${item.weeklyCompletedCount}/${habit.targetCount} this wk"
            } else if (habit.targetCount > 1) {
              "${item.selectedDayCount}/${habit.targetCount} today"
            } else {
              "Daily"
            }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = goalLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }

          // Streak pill
          if (item.currentStreak > 0) {
            val unit = if (item.goalType == GoalType.WEEKLY) "w" else "d"
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.LocalFireDepartment,
                  contentDescription = "Current streak",
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = "${item.currentStreak}$unit",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }
            }
          }

          // Missed / Skipped status pill
          if (isMissed) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.errorContainer,
            ) {
              Text(
                text = "Missed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          } else if (isSkipped) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = "Skipped",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      // Overflow menu for Missed / Edit / Delete
      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("habit_menu_${habit.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = "Habit options",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
          DropdownMenuItem(
            text = { Text("Log Missed / Skip") },
            leadingIcon = {
              Icon(Icons.Rounded.EventBusy, contentDescription = null)
            },
            onClick = {
              menuExpanded = false
              onMarkMissedOrSkip()
            },
          )
          DropdownMenuItem(
            text = { Text("Edit Habit") },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onEdit()
            },
          )
          DropdownMenuItem(
            text = { Text("Delete Habit", color = MaterialTheme.colorScheme.error) },
            leadingIcon = {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
              )
            },
            onClick = {
              menuExpanded = false
              onDelete()
            },
          )
        }
      }

      // Primary Check / Increment Button (48dp touch target)
      val checkBg by
        animateColorAsState(
          targetValue = if (isDone) habitColor else MaterialTheme.colorScheme.surfaceVariant,
          animationSpec = tween(200),
          label = "check_bg",
        )
      Surface(
        onClick = onToggleComplete,
        modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("complete_habit_${habit.id}"),
        shape = CircleShape,
        color = checkBg,
        border =
          if (isDone) null
          else BorderStroke(2.dp, habitColor.copy(alpha = 0.7f)),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          when {
            isDone -> {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Completed",
                tint = Color.White,
                modifier = Modifier.size(24.dp),
              )
            }
            item.goalType == GoalType.DAILY && habit.targetCount > 1 -> {
              if (item.selectedDayCount > 0) {
                Text(
                  text = "${item.selectedDayCount}",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color = habitColor,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = "Increment habit progress",
                  tint = habitColor,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
            else -> {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Mark habit completed",
                tint = habitColor.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayLogActionDialog(
  habitName: String,
  dayKey: Int,
  currentStatus: LogStatus,
  currentNote: String,
  onDismiss: () -> Unit,
  onSelectStatus: (LogStatus, String) -> Unit,
) {
  var note by remember(dayKey, currentNote) { mutableStateOf(currentNote) }
  val quickReasons = listOf("Too busy", "Resting", "Forgot", "Travel")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(text = habitName, style = MaterialTheme.typography.titleLarge)
        Text(
          text = DayKey.formatFullDate(dayKey),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Update status or add a reflection note:",
          style = MaterialTheme.typography.bodyMedium,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          quickReasons.forEach { reason ->
            FilterChip(
              selected = note == reason,
              onClick = { note = if (note == reason) "" else reason },
              label = { Text(reason) },
            )
          }
        }
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Optional note") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { onSelectStatus(LogStatus.MISSED, note) },
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              Icons.Rounded.Close,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Missed", color = MaterialTheme.colorScheme.error)
          }
          OutlinedButton(
            onClick = { onSelectStatus(LogStatus.SKIPPED, note) },
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              Icons.Rounded.SkipNext,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Skip")
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = { onSelectStatus(LogStatus.COMPLETED, note) }) {
        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Completed")
      }
    },
    dismissButton = {
      Row {
        if (currentStatus != LogStatus.NONE) {
          TextButton(onClick = { onSelectStatus(LogStatus.NONE, "") }) {
            Text("Clear")
          }
        }
        TextButton(onClick = onDismiss) {
          Text("Cancel")
        }
      }
    },
  )
}

@Composable
fun MilestoneCelebrationDialog(
  milestone: MilestoneDefinition,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_milestone_trophy),
          contentDescription = "Achievement unlocked",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(96.dp).clip(CircleShape),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Milestone Unlocked!",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.tertiary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = milestone.title,
          style = MaterialTheme.typography.headlineSmall,
          textAlign = TextAlign.Center,
        )
      }
    },
    text = {
      Text(
        text = milestone.description,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth().testTag("dismiss_milestone_button"),
      ) {
        Text("Keep Going")
      }
    },
  )
}
