package com.example.core.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Formatters {
    private val dhakaTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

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

    fun formatDhakaMonthYear(epochMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).apply {
            timeZone = dhakaTimeZone
        }
        return sdf.format(Date(epochMillis))
    }
}
