package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object Formatters {

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return if (digitGroups <= 1) {
            String.format(Locale.US, "%.0f %s", value, units[digitGroups])
        } else {
            String.format(Locale.US, "%.1f %s", value, units[digitGroups])
        }
    }

    fun formatDateShort(epochMs: Long): String {
        if (epochMs <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return sdf.format(Date(epochMs))
    }

    fun formatDateTimeFull(epochMs: Long): String {
        if (epochMs <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
        return sdf.format(Date(epochMs))
    }

    fun formatBitrate(bps: Long): String {
        if (bps <= 0L) return "Unknown"
        val mbps = bps / 1_000_000.0
        return if (mbps >= 1.0) {
            String.format(Locale.US, "%.1f Mbps", mbps)
        } else {
            String.format(Locale.US, "%.0f kbps", bps / 1_000.0)
        }
    }

    fun formatDateSectionHeader(epochMs: Long): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = epochMs }

        val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
        val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)

        return when {
            sameYear && dayDiff == 0 -> "Today"
            sameYear && dayDiff == 1 -> "Yesterday"
            sameYear && dayDiff in 2..6 -> "This Week"
            sameYear -> SimpleDateFormat("MMMM", Locale.getDefault()).format(Date(epochMs))
            else -> SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(epochMs))
        }
    }

    fun formatMonthYear(epochMs: Long): String {
        if (epochMs <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return sdf.format(Date(epochMs))
    }

    fun formatAlphabetIndex(title: String): String {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return "#"
        val firstChar = trimmed.first()
        return if (firstChar.isLetter()) {
            firstChar.uppercaseChar().toString()
        } else {
            "#"
        }
    }
}
