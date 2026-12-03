package com.example.util

import androidx.annotation.StringRes
import com.example.R
import java.util.Calendar
import java.util.Locale

@StringRes
fun timeOfDayGreetingRes(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Int {
    return when (hourOfDay) {
        in 5..11 -> R.string.greeting_morning
        in 12..16 -> R.string.greeting_afternoon
        in 17..20 -> R.string.greeting_evening
        else -> R.string.greeting_night
    }
}

fun formatHoursMinutes(totalMinutes: Int, hoursShort: String, minutesShort: String): String {
    val safeMinutes = totalMinutes.coerceAtLeast(0)
    val hours = safeMinutes / 60
    val mins = safeMinutes % 60
    return when {
        hours > 0 && mins > 0 -> "$hours $hoursShort $mins $minutesShort"
        hours > 0 -> "$hours $hoursShort 00 $minutesShort"
        else -> "$mins $minutesShort"
    }
}

fun formatGoalHours(goalMinutes: Int, hoursShort: String): String {
    val hours = (goalMinutes / 60).coerceAtLeast(1)
    return "$hours $hoursShort"
}

fun formatTargetChipDuration(totalMinutes: Int, hoursShort: String, minutesShort: String): String {
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hours > 0 && mins == 0 -> "$hours $hoursShort"
        hours > 0 -> "$hours $hoursShort $mins $minutesShort"
        else -> "$mins $minutesShort"
    }
}

fun formatTimerMmSs(remainingSeconds: Int): String {
    val safe = remainingSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
