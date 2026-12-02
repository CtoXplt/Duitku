package com.example.util

import com.example.data.model.TxType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val indonesiaLocale = Locale("id", "ID")
    private val integerFormatter: NumberFormat = NumberFormat.getNumberInstance(indonesiaLocale).apply {
        maximumFractionDigits = 0
        isGroupingUsed = true
    }

    fun formatRupiah(amount: Long): String {
        val sign = if (amount < 0) "-" else ""
        return "${sign}Rp ${integerFormatter.format(abs(amount))}"
    }

    fun formatRupiahSigned(amount: Long, type: TxType): String {
        val prefix = if (type == TxType.INCOME) "+ " else "- "
        return "${prefix}Rp ${integerFormatter.format(abs(amount))}"
    }

    fun formatDigitsPreview(rawDigits: String): String {
        val clean = rawDigits.filter { it.isDigit() }
        if (clean.isEmpty()) return ""
        val value = clean.toLongOrNull() ?: return ""
        return integerFormatter.format(value)
    }

    fun formatCompactRupiah(amount: Long): String {
        val absVal = abs(amount)
        val prefix = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000L -> "${prefix}${String.format(indonesiaLocale, "%.1f", absVal / 1_000_000_000.0)} M"
            absVal >= 1_000_000L -> "${prefix}${String.format(indonesiaLocale, "%.1f", absVal / 1_000_000.0)} jt"
            absVal >= 1_000L -> "${prefix}${absVal / 1_000L} rb"
            else -> "${prefix}$absVal"
        }
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val sdf = SimpleDateFormat("MMMM yyyy", indonesiaLocale)
        return sdf.format(cal.time).replaceFirstChar { it.titlecase(indonesiaLocale) }
    }

    fun formatShortMonth(monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMM", indonesiaLocale).format(cal.time)
    }

    fun formatFullDate(timestamp: Long): String {
        return SimpleDateFormat("EEEE, d MMMM yyyy", indonesiaLocale)
            .format(Date(timestamp))
            .replaceFirstChar { it.titlecase(indonesiaLocale) }
    }

    fun formatMediumDate(timestamp: Long): String {
        return SimpleDateFormat("d MMM yyyy", indonesiaLocale).format(Date(timestamp))
    }

    fun formatDayHeader(timestamp: Long): String {
        val todayStart = startOfDay(System.currentTimeMillis())
        val targetStart = startOfDay(timestamp)
        val dayDiff = ((todayStart - targetStart) / 86_400_000L).toInt()
        return when (dayDiff) {
            0 -> "Hari Ini, " + SimpleDateFormat("d MMM yyyy", indonesiaLocale).format(Date(timestamp))
            1 -> "Kemarin, " + SimpleDateFormat("d MMM yyyy", indonesiaLocale).format(Date(timestamp))
            else -> formatFullDate(timestamp)
        }
    }

    fun formatShortDayName(timestamp: Long): String {
        return SimpleDateFormat("EEE", indonesiaLocale)
            .format(Date(timestamp))
            .take(3)
            .replaceFirstChar { it.titlecase(indonesiaLocale) }
    }

    fun formatDayNumber(timestamp: Long): String {
        return SimpleDateFormat("d", indonesiaLocale).format(Date(timestamp))
    }

    fun formatTime(timestamp: Long): String {
        return SimpleDateFormat("HH:mm", indonesiaLocale).format(Date(timestamp))
    }

    fun formatIsoLocal(timestamp: Long): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(timestamp))
    }

    fun startOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun startOfMonth(year: Int, monthZeroBased: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfMonth(year: Int, monthZeroBased: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun startOfYear(year: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfYear(year: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun shiftDays(timestamp: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }

    fun shiftMonth(year: Int, monthZeroBased: Int, delta: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun firstDayOfWeekOffsetMondayStart(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        // Calendar.MONDAY=2 .. Calendar.SUNDAY=1 -> convert to 0..6 (Mon..Sun)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
    }

    fun startOfCurrentWeekMonday(now: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDay(now)
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        return cal.timeInMillis
    }
}
