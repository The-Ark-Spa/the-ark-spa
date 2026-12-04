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
