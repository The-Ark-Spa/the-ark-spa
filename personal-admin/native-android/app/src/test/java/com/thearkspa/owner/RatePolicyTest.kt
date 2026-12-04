package com.thearkspa.owner

import org.junit.Assert.assertEquals
import org.junit.Test

class RatePolicyTest {
    @Test
    fun defaultModeUsesPermanentRate() {
        assertEquals("1200", effectiveRate("1200", "900", "Default"))
    }

    @Test
    fun manualModeUsesTemporaryOverride() {
        assertEquals("900", effectiveRate("1200", "900", "Manual"))
    }

    @Test
    fun emptyManualOverrideNeverHidesPermanentRate() {
        assertEquals("1200", effectiveRate("1200", "", "Manual"))
    }

    @Test
    fun disablingManualModeClearsOverrideButKeepsPermanentRate() {
        val fields = mutableMapOf(
            "Permanent Default Rate (₹)" to "1200",
            "Manual Rate (₹)" to "900",
            "Rate Mode" to "Manual"
        )
        updateRateMode(fields, false)
        assertEquals("1200", fields["Permanent Default Rate (₹)"])
        assertEquals("Default", fields["Rate Mode"])
        assertEquals(null, fields["Manual Rate (₹)"])
    }

    @Test
    fun enablingManualModeDoesNotChangePermanentRate() {
        val fields = mutableMapOf(
            "Permanent Default Rate (₹)" to "1200",
            "Manual Rate (₹)" to "900"
        )
        updateRateMode(fields, true)
        assertEquals("1200", fields["Permanent Default Rate (₹)"])
        assertEquals("900", fields["Manual Rate (₹)"])
        assertEquals("Manual", fields["Rate Mode"])
    }
    @Test
    fun acceptsTenDigitIndianMobileNumber() {
        assertEquals(true, isValidIndianMobile("9876543210"))
    }

    @Test
    fun acceptsIndianCountryCodeMobileNumber() {
        assertEquals(true, isValidIndianMobile("+91 98765 43210"))
    }

    @Test
    fun rejectsInvalidMobileNumber() {
        assertEquals(false, isValidIndianMobile("12345"))
    }

    @Test
    fun validatesIsoBookingDate() {
        assertEquals(true, isValidBookingDate("2026-12-04"))
        assertEquals(false, isValidBookingDate("04-12-2026"))
    }

    @Test
    fun validatesBookingTime() {
        assertEquals(true, isValidBookingTime("14:30"))
        assertEquals(false, isValidBookingTime("25:90"))
    }

    @Test
    fun validatesPositiveAmounts() {
        assertEquals(true, isPositiveAmount("1,200"))
        assertEquals(false, isPositiveAmount("0"))
        assertEquals(false, isPositiveAmount("-10"))
    }

    @Test
    fun validatesPercentageDiscountRange() {
        assertEquals(true, isValidDiscountValue("25", "Percentage"))
        assertEquals(false, isValidDiscountValue("101", "Percentage"))
        assertEquals(false, isValidDiscountValue("-5", "Fixed"))
    }

    @Test
    fun validatesOfferDateRange() {
        assertEquals(true, isValidOfferDateRange("2026-12-01", "2026-12-31"))
        assertEquals(false, isValidOfferDateRange("2026-12-31", "2026-12-01"))
        assertEquals(false, isValidOfferDateRange("01-12-2026", "31-12-2026"))
    }

    @Test
    fun validatesBusinessHoursOrder() {
        assertEquals(true, isValidTimeRange("09:00", "21:00"))
        assertEquals(false, isValidTimeRange("21:00", "09:00"))
    }

}
