package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.domain.DayKey
import com.example.domain.GoalType
import com.example.domain.HabitColorCatalog
import com.example.domain.HabitIconCatalog
import com.example.notifications.NotificationHelper
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
  existingHabit: HabitEntity?,
  onDismiss: () -> Unit,
  onSave: (HabitEntity) -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var name by remember(existingHabit) { mutableStateOf(existingHabit?.name ?: "") }
  var description by remember(existingHabit) { mutableStateOf(existingHabit?.description ?: "") }
  var selectedIconKey by remember(existingHabit) { mutableStateOf(existingHabit?.iconKey ?: "check") }
  var selectedColorHex by remember(existingHabit) {
    mutableStateOf(existingHabit?.colorHex ?: HabitColorCatalog.all.first().hex)
  }
  var goalType by remember(existingHabit) {
    mutableStateOf(
      if (existingHabit?.goalType == GoalType.WEEKLY.name) GoalType.WEEKLY else GoalType.DAILY
    )
  }
  var targetCount by remember(existingHabit) { mutableIntStateOf(existingHabit?.targetCount ?: 1) }
  var scheduledDaysMask by remember(existingHabit) {
    mutableIntStateOf(existingHabit?.scheduledDaysMask ?: HabitEntity.ALL_DAYS_MASK)
  }
  var reminderEnabled by remember(existingHabit) {
    mutableStateOf(existingHabit?.reminderEnabled ?: false)
  }
  var reminderHour by remember(existingHabit) { mutableIntStateOf(existingHabit?.reminderHour ?: 8) }
  var reminderMinute by remember(existingHabit) {
    mutableIntStateOf(existingHabit?.reminderMinute ?: 0)
  }
  var showTimePicker by remember { mutableStateOf(false) }
  var permissionDeniedNotice by remember { mutableStateOf(false) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        reminderEnabled = true
        permissionDeniedNotice = false
      } else {
        reminderEnabled = false
        permissionDeniedNotice = true
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp)
          .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Text(
        text = if (existingHabit == null) "Create New Habit" else "Edit Habit",
        style = MaterialTheme.typography.headlineSmall,
      )

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Habit name") },
        placeholder = { Text("e.g., Morning Stretch, Read 15 pages") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("habit_name_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Cue or note (optional)") },
        placeholder = { Text("e.g., Right after morning coffee") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("habit_description_input"),
      )

      // Goal Frequency Type
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Goal Frequency", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          GoalType.entries.forEachIndexed { idx, type ->
            SegmentedButton(
              selected = goalType == type,
              onClick = {
                goalType = type
                if (type == GoalType.WEEKLY && targetCount > 7) targetCount = 3
                if (type == GoalType.WEEKLY && targetCount == 1) targetCount = 3
              },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = GoalType.entries.size),
              modifier = Modifier.testTag("goal_type_${type.name.lowercase()}"),
            ) {
              Text(if (type == GoalType.DAILY) "Daily Goal" else "Weekly Goal")
            }
          }
        }
      }

      // Target Count Stepper
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (goalType == GoalType.DAILY) "Daily target" else "Weekly target",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text =
                if (goalType == GoalType.DAILY) "$targetCount time(s) per day"
                else "$targetCount time(s) per week",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { if (targetCount > 1) targetCount-- },
              enabled = targetCount > 1,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("target_decrement"),
            ) {
              Icon(Icons.Rounded.Remove, contentDescription = "Decrease target")
            }
            Text(
              text = "$targetCount",
              style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
              ),
              modifier = Modifier.padding(horizontal = 10.dp),
            )
            val maxTarget = if (goalType == GoalType.DAILY) 10 else 7
            IconButton(
              onClick = { if (targetCount < maxTarget) targetCount++ },
              enabled = targetCount < maxTarget,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("target_increment"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Increase target")
            }
          }
        }
      }

      // Scheduled Days of Week (only for Daily goals)
      if (goalType == GoalType.DAILY) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Active Days", style = MaterialTheme.typography.titleSmall)
          val dayOrder = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 0 to "S")
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            dayOrder.forEach { (bitIdx, label) ->
              val isSelected = (scheduledDaysMask and (1 shl bitIdx)) != 0
              val activeColor = Color(selectedColorHex)
              Surface(
                onClick = {
                  val nextMask = scheduledDaysMask xor (1 shl bitIdx)
                  if (nextMask != 0) scheduledDaysMask = nextMask
                },
                shape = CircleShape,
                color =
                  if (isSelected) activeColor else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(42.dp).minimumInteractiveComponentSize(),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color =
                      if (isSelected) Color.White
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      // Color Picker
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Accent Colour", style = MaterialTheme.typography.titleSmall)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HabitColorCatalog.all.forEach { option ->
            val selected = option.hex == selectedColorHex
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(option.color)
                  .then(
                    if (selected) {
                      Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    } else {
                      Modifier
                    }
                  )
                  .clickable { selectedColorHex = option.hex },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = option.name,
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }

      // Icon Picker
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Habit Icon", style = MaterialTheme.typography.titleSmall)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val activeColor = Color(selectedColorHex)
          HabitIconCatalog.all.forEach { iconOpt ->
            val selected = iconOpt.key == selectedIconKey
            Surface(
              onClick = { selectedIconKey = iconOpt.key },
              shape = RoundedCornerShape(14.dp),
              color =
                if (selected) activeColor.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
              border =
                if (selected) BorderStroke(2.dp, activeColor)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.size(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = iconOpt.icon,
                  contentDescription = iconOpt.label,
                  tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }

      // Reminder Settings
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text("Local Reminder", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "Offline notification alert",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = reminderEnabled,
              onCheckedChange = { wantEnable ->
                if (!wantEnable) {
                  reminderEnabled = false
                  permissionDeniedNotice = false
                } else {
                  if (NotificationHelper.hasNotificationPermission(context)) {
                    reminderEnabled = true
                    permissionDeniedNotice = false
                  } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    reminderEnabled = true
                  }
                }
              },
              modifier = Modifier.testTag("habit_reminder_switch"),
            )
          }

          if (permissionDeniedNotice) {
            Text(
              text = "Notification permission was denied. Enable notifications in system settings to receive reminders.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }

          if (reminderEnabled) {
            OutlinedButton(
              onClick = { showTimePicker = true },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              val amPm = if (reminderHour < 12) "AM" else "PM"
              val displayHour = when {
                reminderHour == 0 -> 12
                reminderHour > 12 -> reminderHour - 12
                else -> reminderHour
              }
              Text(
                text = String.format(Locale.getDefault(), "Remind at %d:%02d %s", displayHour, reminderMinute, amPm),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
              )
            }
          }
        }
      }

      // Save / Cancel Actions
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).height(50.dp),
        ) {
          Text("Cancel")
        }
        Button(
          onClick = {
            val trimmed = name.trim()
            if (trimmed.isNotEmpty()) {
              onSave(
                HabitEntity(
                  id = existingHabit?.id ?: 0L,
                  name = trimmed,
                  description = description.trim(),
                  iconKey = selectedIconKey,
                  colorHex = selectedColorHex,
                  goalType = goalType.name,
                  targetCount = targetCount,
                  scheduledDaysMask = scheduledDaysMask,
                  reminderEnabled = reminderEnabled,
                  reminderHour = reminderHour,
                  reminderMinute = reminderMinute,
                  createdDayKey = existingHabit?.createdDayKey ?: DayKey.today(),
                  archived = existingHabit?.archived ?: false,
                  sortOrder = existingHabit?.sortOrder ?: 0,
                )
              )
            }
          },
          enabled = name.trim().isNotEmpty(),
          modifier = Modifier.weight(1.4f).height(50.dp).testTag("save_habit_button"),
        ) {
          Text(if (existingHabit == null) "Create Habit" else "Save Changes")
        }
      }
    }
  }

  if (showTimePicker) {
    val pickerState = rememberTimePickerState(
      initialHour = reminderHour,
      initialMinute = reminderMinute,
      is24Hour = false,
    )
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      title = { Text("Select Reminder Time") },
      text = { TimePicker(state = pickerState) },
      confirmButton = {
        Button(
          onClick = {
            reminderHour = pickerState.hour
            reminderMinute = pickerState.minute
            showTimePicker = false
          }
        ) {
          Text("Set Time")
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
      },
    )
  }
}
