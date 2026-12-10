package com.example.ui.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object FormatUtils {
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    private val dateTimeFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)

    fun formatCurrency(amount: Double, symbol: String): String {
        val safeAmount = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount.coerceAtLeast(0.0)
        val rounded = safeAmount.roundToLong()
        val formattedNumber = if (symbol == "৳") {
            formatSouthAsianGrouping(rounded)
        } else {
            DecimalFormat("#,##0").format(rounded)
        }
        return "$symbol $formattedNumber"
    }

    private fun formatSouthAsianGrouping(value: Long): String {
        val str = value.toString()
        if (str.length <= 3) return str
        val lastThree = str.takeLast(3)
        val rest = str.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree"
    }

    fun formatDate(millis: Long?): String {
        if (millis == null || millis <= 0L) return "Not Set"
        return dateFormatter.format(Date(millis))
    }

    fun formatDateTime(millis: Long?): String {
        if (millis == null || millis <= 0L) return "Not Set"
        return dateTimeFormatter.format(Date(millis))
    }
}
