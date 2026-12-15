package com.example.core.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Formatters {
    val dhakaTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    fun normalizeBangladeshMobile(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        return when {
            digitsOnly.startsWith("880") && digitsOnly.length == 13 -> "0${digitsOnly.drop(3)}"
            digitsOnly.startsWith("01") && digitsOnly.length == 11 -> digitsOnly
            else -> digitsOnly
        }
    }

    fun isValidBangladeshMobile(raw: String): Boolean {
        val normalized = normalizeBangladeshMobile(raw)
        return Regex("^01[3-9]\\d{8}$").matches(normalized)
    }

    fun formatTaka(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "BD")).apply {
            maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            minimumFractionDigits = 0
        }
        return "৳${formatter.format(amount)}"
    }

    fun formatDhakaDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply {
            timeZone = dhakaTimeZone
        }
        return sdf.format(Date(epochMillis))
    }

    fun formatDhakaDateTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).apply {
            timeZone = dhakaTimeZone
        }
        return sdf.format(Date(epochMillis))
    }

    fun formatDhakaMonthYear(epochMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).apply {
            timeZone = dhakaTimeZone
        }
        return sdf.format(Date(epochMillis))
    }

    fun currentDhakaYearMonth(epochMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.ENGLISH).apply {
            timeZone = dhakaTimeZone
        }
        return sdf.format(Date(epochMillis))
    }

    fun currentDhakaDateKey(epochMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply {
            timeZone = dhakaTimeZone
        }
        return sdf.format(Date(epochMillis))
    }

    fun formatYearMonthDisplay(yearMonth: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM", Locale.ENGLISH).apply { timeZone = dhakaTimeZone }
            val date = parser.parse(yearMonth) ?: return yearMonth
            val fmt = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).apply { timeZone = dhakaTimeZone }
            fmt.format(date)
        } catch (_: Exception) {
            yearMonth
        }
    }

    fun previousYearMonth(yearMonth: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM", Locale.ENGLISH).apply { timeZone = dhakaTimeZone }
            val date = parser.parse(yearMonth) ?: return yearMonth
            val cal = Calendar.getInstance(dhakaTimeZone).apply {
                time = date
                add(Calendar.MONTH, -1)
            }
            parser.format(cal.time)
        } catch (_: Exception) {
            yearMonth
        }
    }

    fun isDhakaFriday(epochMillis: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance(dhakaTimeZone).apply { timeInMillis = epochMillis }
        return cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    }

    fun isCustomerDownloadExpired(memoYearMonth: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val parser = SimpleDateFormat("yyyy-MM", Locale.ENGLISH).apply { timeZone = dhakaTimeZone }
        val monthDate = parser.parse(memoYearMonth) ?: return false
        val expiryCal = Calendar.getInstance(dhakaTimeZone).apply {
            time = monthDate
            add(Calendar.MONTH, 1)
            set(Calendar.DAY_OF_MONTH, 3)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return nowMillis >= expiryCal.timeInMillis
    }

    fun isNearMonthEnd(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance(dhakaTimeZone).apply { timeInMillis = nowMillis }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return (maxDay - day) <= 2
    }
}
