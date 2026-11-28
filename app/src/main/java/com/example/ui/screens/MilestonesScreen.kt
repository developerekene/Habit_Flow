package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.MilestoneUiItem
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MilestonesScreen(
  milestones: List<MilestoneUiItem>,
  modifier: Modifier = Modifier,
) {
  val unlockedCount = milestones.count { it.isUnlocked }
  val totalCount = milestones.size

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "header") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Milestones", style = MaterialTheme.typography.headlineMedium)
          Text(
            text = "Celebrate consistency and long-term habit breakthroughs.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "hero_trophy") {
        Surface(
          shape = MaterialTheme.shapes.extraLarge,
          color = Color(0xFF183A2C),
          modifier = Modifier.fillMaxWidth().testTag("milestones_hero_card"),
          tonalElevation = 4.dp,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_milestone_trophy),
              contentDescription = "HabitFlow Trophy Medallion",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "$unlockedCount of $totalCount Unlocked",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
              )
              Text(
                text =
                  if (unlockedCount == 0) "Complete your first habit to earn your opening badge."
                  else "Every small daily win compounds into lasting change.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.84f),
              )
              LinearProgressIndicator(
                progress = { if (totalCount == 0) 0f else unlockedCount.toFloat() / totalCount },
                color = Color(0xFFF4A261),
                trackColor = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
              )
            }
          }
        }
      }

      items(milestones, key = { it.definition.key }) { item ->
        val accent = Color(item.definition.accentHex)
        val unlocked = item.isUnlocked

        Surface(
          shape = MaterialTheme.shapes.large,
          color =
            if (unlocked) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceContainerLow,
          border =
            BorderStroke(
              width = 1.dp,
              color =
                if (unlocked) accent.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .alpha(if (unlocked) 1f else 0.85f)
              .testTag("milestone_card_${item.definition.key}"),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(
                    if (unlocked) accent.copy(alpha = 0.18f)
                    else MaterialTheme.colorScheme.surfaceVariant
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                contentDescription = if (unlocked) "Unlocked" else "Locked",
                tint = if (unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
              )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = item.definition.title,
                  style = MaterialTheme.typography.titleMedium,
                )
                if (unlocked) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Unlocked",
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                  )
                } else {
                  Text(
                    text = "${item.currentValue}/${item.definition.targetValue}",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Text(
                text = item.definition.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              if (unlocked && item.unlockedAtMillis != null) {
                val formattedDate =
                  SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                    .format(Date(item.unlockedAtMillis))
                Text(
                  text = "Unlocked $formattedDate",
                  style = MaterialTheme.typography.labelSmall,
                  color = accent,
                )
              } else {
                LinearProgressIndicator(
                  progress = { item.progressFraction },
                  color = accent,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                )
              }
            }
          }
        }
      }
    }
  }
}
