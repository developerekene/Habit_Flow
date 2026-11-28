package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * API-24-compatible day key helper using YYYYMMDD integer encoding (e.g., 20261118).
 * Avoids java.time (API 26+) while maintaining exact local-calendar semantics.
 */
object DayKey {

  fun today(): Int = fromCalendar(Calendar.getInstance())

  fun fromCalendar(cal: Calendar): Int {
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return y * 10000 + m * 100 + d
  }

  fun of(year: Int, month1to12: Int, dayOfMonth: Int): Int =
    year * 10000 + month1to12 * 100 + dayOfMonth

  fun year(dayKey: Int): Int = dayKey / 10000

  fun month(dayKey: Int): Int = (dayKey / 100) % 100

  fun dayOfMonth(dayKey: Int): Int = dayKey % 100

  fun toCalendar(dayKey: Int): Calendar =
    Calendar.getInstance().apply {
      set(Calendar.YEAR, year(dayKey))
      set(Calendar.MONTH, month(dayKey) - 1)
      set(Calendar.DAY_OF_MONTH, dayOfMonth(dayKey))
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

  fun addDays(dayKey: Int, deltaDays: Int): Int {
    val cal = toCalendar(dayKey)
    cal.add(Calendar.DAY_OF_YEAR, deltaDays)
    return fromCalendar(cal)
  }

  fun addMonths(yearMonthKey: Int, deltaMonths: Int): Int {
    val cal = toCalendar(yearMonthKey)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, deltaMonths)
    return fromCalendar(cal)
  }

  /** Returns bit index 0 = Sunday .. 6 = Saturday matching Calendar.DAY_OF_WEEK - 1. */
  fun dayOfWeekIndex(dayKey: Int): Int {
    val cal = toCalendar(dayKey)
    return cal.get(Calendar.DAY_OF_WEEK) - 1
  }

  /** Returns Monday-first index: 0 = Monday .. 6 = Sunday. */
  fun mondayFirstIndex(dayKey: Int): Int {
    val sunFirst = dayOfWeekIndex(dayKey)
    return (sunFirst + 6) % 7
  }

  /** Returns the Monday dayKey of the week containing [dayKey]. */
  fun startOfWeekMonday(dayKey: Int): Int = addDays(dayKey, -mondayFirstIndex(dayKey))

  fun firstDayOfMonth(dayKey: Int): Int = of(year(dayKey), month(dayKey), 1)

  fun daysInMonth(year: Int, month1to12: Int): Int {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month1to12 - 1)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  fun daysBetween(startDayKey: Int, endDayKey: Int): Int {
    if (startDayKey == endDayKey) return 0
    val c1 = toCalendar(startDayKey)
    val c2 = toCalendar(endDayKey)
    // Normalize to noon to avoid DST 23h/25h edge drift
    c1.set(Calendar.HOUR_OF_DAY, 12)
    c2.set(Calendar.HOUR_OF_DAY, 12)
    val diffMillis = c2.timeInMillis - c1.timeInMillis
    return (diffMillis / 86_400_000L).toInt()
  }

  fun formatWeekdayLetter(dayKey: Int): String {
    return when (dayOfWeekIndex(dayKey)) {
      0 -> "S"
      1 -> "M"
      2 -> "T"
      3 -> "W"
      4 -> "T"
      5 -> "F"
      else -> "S"
    }
  }

  fun formatWeekdayShort(dayKey: Int): String {
    val fmt = SimpleDateFormat("EEE", Locale.getDefault())
    return fmt.format(toCalendar(dayKey).time)
  }

  fun formatFullDate(dayKey: Int): String {
    val fmt = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
    return fmt.format(toCalendar(dayKey).time)
  }

  fun formatShortDate(dayKey: Int): String {
    val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
    return fmt.format(toCalendar(dayKey).time)
  }

  fun formatMonthYear(dayKey: Int): String {
    val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    return fmt.format(toCalendar(dayKey).time)
  }
}
