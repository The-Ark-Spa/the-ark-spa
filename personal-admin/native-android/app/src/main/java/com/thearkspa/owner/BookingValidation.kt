package com.thearkspa.owner

import java.time.LocalDate
import java.time.LocalTime

internal fun isValidIndianMobile(value: String): Boolean {
    val digits = value.filter { it.isDigit() }
    return digits.length == 10 || (digits.length == 12 && digits.startsWith("91"))
}

internal fun isValidBookingDate(value: String): Boolean =
    try { LocalDate.parse(value); true } catch (_: Exception) { false }

internal fun isValidBookingTime(value: String): Boolean =
    try { LocalTime.parse(value); true } catch (_: Exception) { false }

internal fun isPositiveAmount(value: String): Boolean =
    value.replace(",", "").replace("%", "").toDoubleOrNull()?.let { it > 0.0 } == true

internal fun isValidDiscountValue(value: String, discountType: String): Boolean {
    val amount = value.replace(",", "").replace("%", "").toDoubleOrNull() ?: return false
    if (amount <= 0.0) return false
    return if (discountType.contains("percent", true) || discountType.contains("%")) amount <= 100.0 else true
}

internal fun isValidOptionalIsoDate(value: String): Boolean =
    value.isBlank() || isValidBookingDate(value)

internal fun isValidTimeRange(opening: String, closing: String): Boolean {
    val start = try { LocalTime.parse(opening) } catch (_: Exception) { return false }
    val end = try { LocalTime.parse(closing) } catch (_: Exception) { return false }
    return end.isAfter(start)
}

internal fun isValidOfferDateRange(from: String, until: String): Boolean {
    if (!isValidOptionalIsoDate(from) || !isValidOptionalIsoDate(until)) return false
    if (from.isBlank() || until.isBlank()) return true
    return try { !LocalDate.parse(from).isAfter(LocalDate.parse(until)) } catch (_: Exception) { false }
}

internal fun isValidOptionalPositiveAmount(value: String): Boolean =
    value.isBlank() || isPositiveAmount(value)
