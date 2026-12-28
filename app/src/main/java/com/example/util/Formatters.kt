package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val currencyFormat: NumberFormat
        get() = NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }

    fun currency(amount: Double): String {
        val formatted = currencyFormat.format(amount)
        return if (formatted.contains(".") && formatted.substringAfter(".").length == 1) {
            "${formatted}0"
        } else {
            formatted
        }
    }

    fun currencyCompact(amount: Double): String = when {
        amount >= 1_000_000 -> String.format(Locale.US, "$%.1fM", amount / 1_000_000.0)
        amount >= 10_000 -> String.format(Locale.US, "$%.1fK", amount / 1_000.0)
        else -> currency(amount)
    }

    fun shortDate(timestamp: Long): String =
        SimpleDateFormat("MMM d", Locale.US).format(Date(timestamp))

    fun dateTime(timestamp: Long): String =
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US).format(Date(timestamp))

    fun dayLabel(timestamp: Long): String =
        SimpleDateFormat("EEE", Locale.US).format(Date(timestamp))
}
