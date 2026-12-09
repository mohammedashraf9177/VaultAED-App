package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/**
 * API-24-compatible calendar and epoch-day helpers (no java.time desugaring required).
 * All epochDay values represent exact local calendar dates as days since 1970-01-01.
 */
object DateUtils {
    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val local = Calendar.getInstance()
        return epochDayOf(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH) + 1,
            local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun epochDayOf(year: Int, month1Based: Int, dayOfMonth: Int): Long {
        val cal = GregorianCalendar(utcZone).apply {
            clear()
            set(year, month1Based - 1, dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis / MILLIS_PER_DAY
    }

    fun yearMonthDay(epochDay: Long): Triple<Int, Int, Int> {
        val cal = GregorianCalendar(utcZone).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val (y, m, _) = yearMonthDay(todayEpochDay())
        return y to m
    }

    fun shiftMonth(year: Int, month1Based: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = GregorianCalendar(utcZone).apply {
            clear()
            set(year, month1Based - 1, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun daysInMonth(year: Int, month1Based: Int): Int {
        val cal = GregorianCalendar(utcZone).apply {
            clear()
            set(year, month1Based - 1, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Sunday .. 6 for Saturday */
    fun firstDayOfWeekInMonth(year: Int, month1Based: Int): Int {
        val cal = GregorianCalendar(utcZone).apply {
            clear()
            set(year, month1Based - 1, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun formatShortDate(epochDay: Long): String {
        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.US).apply {
            timeZone = utcZone
        }
        return fmt.format(Date(epochDay * MILLIS_PER_DAY))
    }

    fun formatDayLabel(epochDay: Long): String {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.US).apply {
            timeZone = utcZone
        }
        return fmt.format(Date(epochDay * MILLIS_PER_DAY))
    }

    fun formatIsoDate(epochDay: Long): String {
        val (y, m, d) = yearMonthDay(epochDay)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun formatMonthYear(year: Int, month1Based: Int): String {
        val cal = GregorianCalendar(utcZone).apply {
            clear()
            set(year, month1Based - 1, 1)
        }
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.US).apply {
            timeZone = utcZone
        }
        return fmt.format(cal.time)
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Default rate"
        val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.US)
        return fmt.format(Date(millis))
    }
}
