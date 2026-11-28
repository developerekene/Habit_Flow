package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AnalyticsPeriod
import com.example.domain.AnalyticsSummary
import com.example.domain.ChartBarPoint
import com.example.domain.HabitIconCatalog
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AnalyticsScreen(
  summary: AnalyticsSummary,
  onSelectPeriod: (AnalyticsPeriod) -> Unit,
  onOpenHabitDetail: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedBarIndex by remember(summary.period) { mutableIntStateOf(-1) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item(key = "title") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Progress & Insights", style = MaterialTheme.typography.headlineMedium)
          Text(
            text = "Weekly and monthly consistency across all active habits.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "period_selector") {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          AnalyticsPeriod.entries.forEachIndexed { idx, period ->
            SegmentedButton(
              selected = summary.period == period,
              onClick = { onSelectPeriod(period) },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = AnalyticsPeriod.entries.size),
              modifier = Modifier.testTag("analytics_period_${period.name.lowercase()}"),
            ) {
              Text(period.label)
            }
          }
        }
      }

      // KPI Grid
      item(key = "kpis") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AnalyticsKpiCard(
              title = "Consistency",
              value = "${summary.consistencyPercent}%",
              accent = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            AnalyticsKpiCard(
              title = "Top Streak",
              value = "${summary.topStreak}",
              accent = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AnalyticsKpiCard(
              title = "Completed",
              value = "${summary.totalCompleted}",
              accent = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            AnalyticsKpiCard(
              title = "Missed",
              value = "${summary.totalMissed}",
              accent = MaterialTheme.colorScheme.error,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Custom Canvas Bar + Trend Chart
      item(key = "chart_card") {
        Surface(
          shape = MaterialTheme.shapes.extraLarge,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("progress_chart_card"),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text =
                    if (summary.period == AnalyticsPeriod.WEEKLY) "Last 7 Days"
                    else "4-Week Monthly Trend",
                  style = MaterialTheme.typography.titleMedium,
                )
                val selectedPoint = summary.chartPoints.getOrNull(selectedBarIndex)
                Text(
                  text =
                    if (selectedPoint != null) {
                      "${selectedPoint.label}: ${selectedPoint.completedCount}/${selectedPoint.scheduledCount} done (${(selectedPoint.completionRate * 100).toInt()}%)"
                    } else {
                      "Tap any bar below for breakdown"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                imageVector = Icons.Rounded.BarChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            }

            if (summary.chartPoints.isEmpty() || summary.perHabitStats.isEmpty()) {
              Box(
                modifier = Modifier.fillMaxWidth().height(160.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Create and log habits to see your progress charts.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            } else {
              InteractiveProgressChart(
                points = summary.chartPoints,
                selectedIndex = selectedBarIndex,
                onSelectIndex = { idx ->
                  selectedBarIndex = if (selectedBarIndex == idx) -1 else idx
                },
              )
            }
          }
        }
      }

      // Completed vs Missed Ratio Bar
      if (summary.totalCompleted + summary.totalMissed > 0) {
        item(key = "completed_vs_missed") {
          val total = summary.totalCompleted + summary.totalMissed
          val completedRatio = summary.totalCompleted.toFloat() / total.toFloat()
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text("Completed vs. Missed", style = MaterialTheme.typography.titleSmall)
              Row(
                modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)),
              ) {
                if (completedRatio > 0f) {
                  Box(
                    modifier =
                      Modifier.weight(completedRatio.coerceAtLeast(0.01f))
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary)
                  )
                }
                val missedRatio = 1f - completedRatio
                if (missedRatio > 0f) {
                  Box(
                    modifier =
                      Modifier.weight(missedRatio.coerceAtLeast(0.01f))
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.78f))
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Done: ${summary.totalCompleted}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "Missed: ${summary.totalMissed}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }

      // Per-Habit Breakdown
      item(key = "breakdown_header") {
        Text("Habit Breakdown", style = MaterialTheme.typography.titleMedium)
      }

      if (summary.perHabitStats.isEmpty()) {
        item(key = "breakdown_empty") {
          Text(
            text = "No active habits yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        items(summary.perHabitStats, key = { it.habit.id }) { stat ->
          val habitColor = Color(stat.habit.colorHex)
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier =
              Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable { onOpenHabitDetail(stat.habit.id) },
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                      Modifier.size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(habitColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = HabitIconCatalog.iconFor(stat.habit.iconKey),
                      contentDescription = null,
                      tint = habitColor,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(
                      text = stat.habit.name,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${stat.completedCount} done • ${stat.missedCount} missed",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  if (stat.currentStreak > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(15.dp),
                      )
                      Text(
                        text = "${stat.currentStreak}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                      )
                    }
                  }
                  Text(
                    text = "${stat.consistencyPercent}%",
                    style = MaterialTheme.typography.titleSmall.copy(
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = FontWeight.Bold,
                    ),
                    color = habitColor,
                  )
                }
              }

              LinearProgressIndicator(
                progress = { stat.consistencyPercent / 100f },
                color = habitColor,
                trackColor = habitColor.copy(alpha = 0.15f),
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AnalyticsKpiCard(
  title: String,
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
        text = title,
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
private fun InteractiveProgressChart(
  points: List<ChartBarPoint>,
  selectedIndex: Int,
  onSelectIndex: (Int) -> Unit,
) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val trendColor = MaterialTheme.colorScheme.tertiary
  val gridLineColor = MaterialTheme.colorScheme.outlineVariant

  val animatedRates =
    points.map { point ->
      val anim by
        animateFloatAsState(
          targetValue = point.completionRate,
          animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
          label = "bar_${point.label}",
        )
      anim
    }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Box(modifier = Modifier.fillMaxWidth().height(165.dp)) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val count = points.size.coerceAtLeast(1)
        val slotWidth = size.width / count
        val barWidth = (slotWidth * 0.48f).coerceAtMost(38.dp.toPx())
        val topPad = 10.dp.toPx()
        val usableHeight = size.height - topPad

        // Subtle horizontal guide lines
        listOf(0f, 0.5f, 1f).forEach { level ->
          val y = topPad + usableHeight * (1f - level)
          drawLine(
            color = gridLineColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
          )
        }

        val trendPoints = mutableListOf<Offset>()
        points.forEachIndexed { idx, _ ->
          val rate = animatedRates[idx]
          val centerX = slotWidth * idx + slotWidth / 2f
          val barLeft = centerX - barWidth / 2f
          val barHeight = (usableHeight * rate).coerceAtLeast(if (rate > 0f) 6.dp.toPx() else 0f)

          // Background track
          drawRoundRect(
            color = trackColor.copy(alpha = 0.6f),
            topLeft = Offset(barLeft, topPad),
            size = Size(barWidth, usableHeight),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
          )

          // Filled bar
          if (barHeight > 0f) {
            val isHighlighted = selectedIndex == idx
            drawRoundRect(
              color = if (isHighlighted) trendColor else primaryColor,
              topLeft = Offset(barLeft, size.height - barHeight),
              size = Size(barWidth, barHeight),
              cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            )
          }

          trendPoints.add(Offset(centerX, size.height - barHeight))
        }

        // Smooth trend overlay line
        if (trendPoints.size > 1) {
          val path = Path().apply {
            moveTo(trendPoints.first().x, trendPoints.first().y)
            for (i in 1 until trendPoints.size) {
              lineTo(trendPoints[i].x, trendPoints[i].y)
            }
          }
          drawPath(
            path = path,
            color = trendColor.copy(alpha = 0.85f),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
          )
          trendPoints.forEach { pt ->
            drawCircle(color = trendColor, radius = 4.dp.toPx(), center = pt)
          }
        }
      }

      // Transparent tap targets aligned with columns
      Row(modifier = Modifier.fillMaxSize()) {
        points.forEachIndexed { idx, _ ->
          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxSize()
                .clickable { onSelectIndex(idx) }
          )
        }
      }
    }

    // X-axis labels
    Row(modifier = Modifier.fillMaxWidth()) {
      points.forEachIndexed { idx, pt ->
        Column(
          modifier = Modifier.weight(1f).clickable { onSelectIndex(idx) },
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = pt.label,
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Medium
            ),
            color =
              if (selectedIndex == idx) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = pt.subLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
