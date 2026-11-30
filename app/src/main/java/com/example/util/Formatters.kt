package com.example.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

private val indianLocale = Locale("en", "IN")

fun formatInr(amount: Double, includeDecimals: Boolean = false): String {
    val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
        maximumFractionDigits = if (includeDecimals) 2 else 0
        minimumFractionDigits = if (includeDecimals) 2 else 0
    }
    val safeVal = if (includeDecimals) amount else amount.roundToLong().toDouble()
    return "₹${formatter.format(safeVal)}"
}

fun formatNumber(value: Int): String {
    val formatter = NumberFormat.getNumberInstance(indianLocale)
    return formatter.format(value)
}

fun formatCompactInr(amount: Double): String {
    return when {
        amount >= 100000.0 -> String.format(indianLocale, "₹%.2fL", amount / 100000.0)
        amount >= 1000.0 -> String.format(indianLocale, "₹%.1fk", amount / 1000.0)
        else -> formatInr(amount)
    }
}
