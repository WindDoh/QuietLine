package com.quietline.app.domain

import com.quietline.app.data.CallAction
import com.quietline.app.data.CallLogEntry
import com.quietline.app.data.ScreeningReason
import com.quietline.app.data.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallLogAnalyticsTest {

    private val sampleLogs = listOf(
        CallLogEntry(
            id = "1",
            rawNumber = "+18448800538",
            displayNumber = "+1 (844) 880-0538",
            timestampMs = 5000L,
            reason = ScreeningReason.NOT_IN_CONTACTS,
            action = CallAction.REJECTED,
            verificationStatus = VerificationStatus.FAILED
        ),
        CallLogEntry(
            id = "2",
            rawNumber = "844-880-0538",
            displayNumber = "(844) 880-0538",
            timestampMs = 3000L,
            reason = ScreeningReason.NOT_IN_CONTACTS,
            action = CallAction.REJECTED,
            verificationStatus = VerificationStatus.NOT_VERIFIED
        ),
        CallLogEntry(
            id = "3",
            rawNumber = "+18015551234",
            displayNumber = "+1 (801) 555-1234",
            timestampMs = 4000L,
            reason = ScreeningReason.NOT_IN_CONTACTS,
            action = CallAction.REJECTED,
            verificationStatus = VerificationStatus.VERIFIED
        ),
        CallLogEntry(
            id = "4",
            rawNumber = "+18015551234",
            displayNumber = "+1 (801) 555-1234",
            timestampMs = 2000L,
            reason = ScreeningReason.REPEATED_CALLER,
            action = CallAction.ALLOWED_REPEAT,
            verificationStatus = VerificationStatus.VERIFIED
        ),
        CallLogEntry(
            id = "5",
            rawNumber = "",
            displayNumber = "Private / Hidden Number",
            timestampMs = 6000L,
            reason = ScreeningReason.PRIVATE_OR_HIDDEN,
            action = CallAction.REJECTED,
            verificationStatus = VerificationStatus.NOT_VERIFIED
        ),
        CallLogEntry(
            id = "6",
            rawNumber = "",
            displayNumber = "Private / Hidden Number",
            timestampMs = 7000L,
            reason = ScreeningReason.PRIVATE_OR_HIDDEN,
            action = CallAction.REJECTED,
            verificationStatus = VerificationStatus.NOT_VERIFIED
        ),
        CallLogEntry(
            id = "7",
            rawNumber = "",
            displayNumber = "Private / Hidden Number",
            timestampMs = 8000L,
            reason = ScreeningReason.PRIVATE_OR_HIDDEN,
            action = CallAction.REJECTED,
            verificationStatus = VerificationStatus.NOT_VERIFIED
        )
    )

    @Test
    fun filterLogs_matchesDigitsFormattingAndVerificationLabel() {
        assertEquals(sampleLogs.size, CallLogAnalytics.filterLogs(sampleLogs, "   ").size)

        val byDigits = CallLogAnalytics.filterLogs(sampleLogs, "844880")
        assertEquals(2, byDigits.size)

        val bySpoofed = CallLogAnalytics.filterLogs(sampleLogs, "spoofed")
        assertEquals(1, bySpoofed.size)
        assertEquals("1", bySpoofed.first().id)

        val byVerified = CallLogAnalytics.filterLogs(sampleLogs, "verified")
        assertTrue(byVerified.any { it.id == "3" })
    }

    @Test
    fun groupRepeatOffenders_groupsByLast10DigitsAndSortsByCountThenTime() {
        val offenders = CallLogAnalytics.groupRepeatOffenders(sampleLogs)
        assertEquals(2, offenders.size)

        // Private / Hidden has 3 declined calls -> ranked #1
        assertEquals("private", offenders[0].key)
        assertEquals(3, offenders[0].count)
        assertEquals(8000L, offenders[0].lastTimestampMs)

        // +18448800538 and 844-880-0538 normalize to the same 10 digits -> 2 declined calls
        assertEquals("8448800538", offenders[1].key)
        assertEquals(2, offenders[1].count)
        assertEquals(5000L, offenders[1].lastTimestampMs)
        assertEquals(VerificationStatus.FAILED, offenders[1].lastVerification)
    }
}
