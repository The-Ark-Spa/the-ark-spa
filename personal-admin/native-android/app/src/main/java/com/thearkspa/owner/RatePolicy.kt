package com.thearkspa.owner

/**
 * Keeps the permanent price separate from a temporary manual override.
 * Switching back to Default removes the override so a later Manual switch
 * cannot silently reactivate an old temporary value.
 */
internal fun effectiveRate(permanentDefault: String, manualRate: String, rateMode: String): String =
    if (rateMode.equals("Manual", ignoreCase = true) && manualRate.isNotBlank()) manualRate
    else permanentDefault

internal fun updateRateMode(fields: MutableMap<String, String>, enabled: Boolean) {
    fields["Rate Mode"] = if (enabled) "Manual" else "Default"
    if (!enabled) fields.remove("Manual Rate (₹)")
}
