package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HabitEntity
import com.example.data.local.ThemeMode
import com.example.domain.DayKey
import com.example.domain.HabitIconCatalog
import com.example.domain.HabitUiItem
import com.example.domain.LogStatus
import com.example.domain.StarterHabitTemplate
import com.example.domain.StarterTemplates
import com.example.domain.TodayFilter
import com.example.ui.TodayUiState
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.DayLogActionDialog
import com.example.ui.components.HabitCard
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
  uiState: TodayUiState,
  themeMode: ThemeMode,
  onToggleQuickTheme: () -> Unit,
  onSelectDay: (Int) -> Unit,
  onSelectFilter: (TodayFilter) -> Unit,
  onToggleHabit: (HabitEntity, Int) -> Unit,
  onSetHabitStatus: (HabitEntity, Int, LogStatus, String) -> Unit,
  onOpenCreateHabit: () -> Unit,
  onEditHabit: (HabitEntity) -> Unit,
  onDeleteHabit: (Long) -> Unit,
  onOpenHabitDetail: (Long) -> Unit,
  onAddStarterTemplate: (StarterHabitTemplate) -> Unit,
  modifier: Modifier = Modifier,
) {
  var actionTargetItem by remember { mutableStateOf<HabitUiItem?>(null) }
  var deleteConfirmHabit by remember { mutableStateOf<HabitEntity?>(null) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top Greeting Row
      item(key = "header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "HabitFlow",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.OfflineBolt,
                    contentDescription = "Offline ready",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(12.dp),
                  )
                  Text(
                    text = "Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
            Text(
              text =
                if (uiState.selectedDayKey == uiState.todayKey) {
                  "Today, ${DayKey.formatFullDate(uiState.selectedDayKey)}"
                } else {
                  DayKey.formatFullDate(uiState.selectedDayKey)
                },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          IconButton(
            onClick = onToggleQuickTheme,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("quick_theme_toggle"),
          ) {
            val isDark = themeMode == ThemeMode.DARK
            Icon(
              imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
              contentDescription = "Switch theme",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Daily Progress Hero Overview Card
      item(key = "hero_overview") {
        val overview = uiState.overview
        val percent = (overview.progressFraction * 100).toInt()
        Surface(
          shape = MaterialTheme.shapes.extraLarge,
          modifier = Modifier.fillMaxWidth().testTag("daily_overview_card"),
          tonalElevation = 4.dp,
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = R.drawable.img_today_header_bg),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.matchParentSize(),
            )
            Box(
              modifier =
                Modifier.matchParentSize()
                  .background(
                    Brush.horizontalGradient(
                      colors =
                        listOf(
                          Color(0xE80F291E),
                          Color(0xD6183D2D),
                        )
                    )
                  )
            )
            Row(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CircularProgressRing(
                progress = overview.progressFraction,
                size = 86.dp,
                strokeWidth = 9.dp,
                trackColor = Color.White.copy(alpha = 0.18f),
                progressColor = Color(0xFFF4A261),
                centerTitle = "$percent%",
                centerSubtitle = if (overview.totalScheduled > 0) "${overview.completedCount}/${overview.totalScheduled}" else null,
                centerTextColor = Color.White,
              )

              Spacer(modifier = Modifier.width(18.dp))

              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text =
                    when {
                      overview.totalScheduled == 0 -> "Ready for a fresh routine"
                      overview.completedCount == overview.totalScheduled -> "All goals completed!"
                      overview.completedCount > 0 -> "Keep the momentum going"
                      else -> "Small steps add up"
                    },
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                )
                Text(
                  text =
                    if (overview.totalScheduled == 0) {
                      "Add a daily or weekly habit to start building consistency."
                    } else {
                      "${overview.completedCount} of ${overview.totalScheduled} scheduled habits done"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.85f),
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (overview.topActiveStreak > 0) {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = Color.White.copy(alpha = 0.16f),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.LocalFireDepartment,
                          contentDescription = null,
                          tint = Color(0xFFF4A261),
                          modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                          text = "Best active: ${overview.topActiveStreak}",
                          style = MaterialTheme.typography.labelSmall,
                          color = Color.White,
                        )
                      }
                    }
                  }
                  if (overview.missedRecentlyCount > 0) {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = Color(0xFFE07A5F).copy(alpha = 0.35f),
                      modifier = Modifier.clickable { onSelectFilter(TodayFilter.MISSED) },
                    ) {
                      Text(
                        text = "${overview.missedRecentlyCount} missed",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFE5DD),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 7-Day Interactive Week Strip
      item(key = "week_strip") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          uiState.weekDays.forEach { dayKey ->
            val selected = dayKey == uiState.selectedDayKey
            val isToday = dayKey == uiState.todayKey
            Surface(
              onClick = { onSelectDay(dayKey) },
              shape = RoundedCornerShape(16.dp),
              color =
                when {
                  selected -> MaterialTheme.colorScheme.primary
                  isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                  else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
              border =
                if (isToday && !selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                else null,
              modifier = Modifier.weight(1f).padding(horizontal = 3.dp).testTag("week_day_$dayKey"),
            ) {
              Column(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = DayKey.formatWeekdayLetter(dayKey),
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${DayKey.dayOfMonth(dayKey)}",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      // Filter Chips
      if (uiState.allItems.isNotEmpty()) {
        item(key = "filters") {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TodayFilter.entries) { filter ->
              val countSuffix =
                when (filter) {
                  TodayFilter.ALL -> " (${uiState.allItems.size})"
                  TodayFilter.MISSED ->
                    if (uiState.overview.missedRecentlyCount > 0) " (${uiState.overview.missedRecentlyCount})"
                    else ""
                  else -> ""
                }
              FilterChip(
                selected = uiState.activeFilter == filter,
                onClick = { onSelectFilter(filter) },
                label = { Text("${filter.label}$countSuffix") },
                modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
              )
            }
          }
        }
      }

      // Missed Habit Recovery Section (when viewing Missed filter or when recent missed exist)
      if (uiState.recentMissedEntries.isNotEmpty() &&
        (uiState.activeFilter == TodayFilter.MISSED || uiState.activeFilter == TodayFilter.ALL)
      ) {
        item(key = "missed_banner") {
          AnimatedVisibility(visible = true) {
            Surface(
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth().testTag("missed_recovery_card"),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.EventBusy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Recently Missed (${uiState.recentMissedEntries.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                uiState.recentMissedEntries.take(3).forEach { missed ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.weight(1f),
                    ) {
                      Box(
                        modifier =
                          Modifier.size(30.dp)
                            .clip(CircleShape)
                            .background(Color(missed.habit.colorHex).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = HabitIconCatalog.iconFor(missed.habit.iconKey),
                          contentDescription = null,
                          tint = Color(missed.habit.colorHex),
                          modifier = Modifier.size(16.dp),
                        )
                      }
                      Spacer(modifier = Modifier.width(10.dp))
                      Column {
                        Text(
                          text = missed.habit.name,
                          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text =
                            if (missed.note.isNotBlank()) "${DayKey.formatShortDate(missed.dayKey)} • ${missed.note}"
                            else "Missed on ${DayKey.formatShortDate(missed.dayKey)}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      TextButton(
                        onClick = {
                          onSetHabitStatus(missed.habit, missed.dayKey, LogStatus.SKIPPED, "Excused")
                        },
                      ) {
                        Text("Skip")
                      }
                      TextButton(
                        onClick = {
                          onSetHabitStatus(missed.habit, missed.dayKey, LogStatus.COMPLETED, "")
                        },
                      ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Done")
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Empty State vs Habit Cards
      if (uiState.allItems.isEmpty()) {
        item(key = "empty_state") {
          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("empty_habits_state"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_empty_habits),
                contentDescription = "Start building habits illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.large),
              )
              Text(
                text = "Build your daily rhythm",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
              )
              Text(
                text = "Create unlimited personal habits with custom colors, icons, streaks, and local offline reminders.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = onOpenCreateHabit,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("empty_create_habit_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Your First Habit")
              }

              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Or start in 1 tap with a template:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                StarterTemplates.all.forEach { tpl ->
                  OutlinedButton(
                    onClick = { onAddStarterTemplate(tpl) },
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Icon(
                      imageVector = HabitIconCatalog.iconFor(tpl.iconKey),
                      contentDescription = null,
                      tint = Color(tpl.colorHex),
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tpl.name, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
          }
        }
      } else if (uiState.filteredItems.isEmpty()) {
        item(key = "filtered_empty") {
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "No habits in \"${uiState.activeFilter.label}\"",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = "Switch filters or tap + to add a new habit.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(uiState.filteredItems, key = { it.entity.id }) { item ->
          HabitCard(
            item = item,
            onToggleComplete = { onToggleHabit(item.entity, uiState.selectedDayKey) },
            onOpenDetail = { onOpenHabitDetail(item.entity.id) },
            onMarkMissedOrSkip = { actionTargetItem = item },
            onEdit = { onEditHabit(item.entity) },
            onDelete = { deleteConfirmHabit = item.entity },
          )
        }
      }
    }
  }

  actionTargetItem?.let { item ->
    DayLogActionDialog(
      habitName = item.entity.name,
      dayKey = uiState.selectedDayKey,
      currentStatus = item.selectedDayStatus,
      currentNote = item.selectedDayNote,
      onDismiss = { actionTargetItem = null },
      onSelectStatus = { status, note ->
        onSetHabitStatus(item.entity, uiState.selectedDayKey, status, note)
        actionTargetItem = null
      },
    )
  }

  deleteConfirmHabit?.let { habit ->
    AlertDialog(
      onDismissRequest = { deleteConfirmHabit = null },
      title = { Text("Delete \"${habit.name}\"?") },
      text = {
        Text("This permanently deletes this habit and its local completion history.")
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteHabit(habit.id)
            deleteConfirmHabit = null
          }
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteConfirmHabit = null }) { Text("Cancel") }
      },
    )
  }
}
