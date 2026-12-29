package com.quietline.app.domain

import com.quietline.app.data.QuietLineSettings
import com.quietline.app.data.ScreeningReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallClassifierTest {

    private val defaultSettings = QuietLineSettings(
        protectionEnabled = true,
        blockNonContacts = true,
        blockPrivateOrHidden = true,
        repeatedCallerBypass = true,
        repeatedCallerWindowMinutes = 5
    )

    @Test
    fun pausedProtection_allowsAllCalls() {
        val decision = CallClassifier.classify(
            phoneNumber = "+15551112222",
            isHiddenOrPrivate = false,
            isInContacts = false,
            allowlist = emptySet(),
            blocklist = setOf("+15551112222"),
            lastCallTimestampMs = null,
            nowMs = 100_000L,
            settings = defaultSettings.copy(protectionEnabled = false)
        )
        assertFalse(decision.shouldBlock)
        assertEquals(ScreeningReason.PROTECTION_PAUSED, decision.reason)
    }

    @Test
    fun unknownNumber_isBlockedWhenEnabled() {
        val decision = CallClassifier.classify(
            phoneNumber = "(555) 222-3333",
            isHiddenOrPrivate = false,
            isInContacts = false,
            allowlist = emptySet(),
            blocklist = emptySet(),
            lastCallTimestampMs = null,
            nowMs = 100_000L,
            settings = defaultSettings
        )
        assertTrue(decision.shouldBlock)
        assertEquals(ScreeningReason.NOT_IN_CONTACTS, decision.reason)
    }

    @Test
    fun knownContact_isAllowed() {
        val decision = CallClassifier.classify(
            phoneNumber = "+15553334444",
            isHiddenOrPrivate = false,
            isInContacts = true,
            allowlist = emptySet(),
            blocklist = emptySet(),
            lastCallTimestampMs = null,
            nowMs = 100_000L,
            settings = defaultSettings
        )
        assertFalse(decision.shouldBlock)
        assertEquals(ScreeningReason.IN_CONTACTS, decision.reason)
    }

    @Test
    fun blocklist_overridesContacts() {
        val decision = CallClassifier.classify(
            phoneNumber = "555-333-4444",
            isHiddenOrPrivate = false,
            isInContacts = true,
            allowlist = emptySet(),
            blocklist = setOf("+15553334444"),
            lastCallTimestampMs = null,
            nowMs = 100_000L,
            settings = defaultSettings
        )
        assertTrue(decision.shouldBlock)
        assertEquals(ScreeningReason.BLOCKLIST, decision.reason)
    }

    @Test
    fun allowlist_overridesBlocklistAndUnknown() {
        val decision = CallClassifier.classify(
            phoneNumber = "555-999-0000",
            isHiddenOrPrivate = false,
            isInContacts = false,
            allowlist = setOf("+15559990000"),
            blocklist = setOf("5559990000"),
            lastCallTimestampMs = null,
            nowMs = 100_000L,
            settings = defaultSettings
        )
        assertFalse(decision.shouldBlock)
        assertEquals(ScreeningReason.ALLOWLIST, decision.reason)
    }

    @Test
    fun privateOrHiddenNumber_respectsSetting() {
        val blocked = CallClassifier.classify(
            phoneNumber = null,
            isHiddenOrPrivate = true,
            isInContacts = false,
            allowlist = emptySet(),
            blocklist = emptySet(),
            lastCallTimestampMs = null,
            nowMs = 100_000L,
            settings = defaultSettings.copy(blockPrivateOrHidden = true)
        )
        assertTrue(blocked.shouldBlock)
        assertEquals(ScreeningReason.PRIVATE_OR_HIDDEN, blocked.reason)

        val allowed = CallClassifier.classify(
            phoneNumber = "",
            isHiddenOrPrivate = true,
            isInContacts = false,
            allowlist = emptySet(),
            blocklist = emptySet(),
            lastCallTimestampMs = null,
            nowMs = 100_000L,
            settings = defaultSettings.copy(blockPrivateOrHidden = false)
        )
        assertFalse(allowed.shouldBlock)
        assertEquals(ScreeningReason.ALLOWED_BY_RULE, allowed.reason)
    }

    @Test
    fun repeatedCallerBypass_allowsWithinWindowAndBlocksAfter() {
        val now = 10 * 60_000L
        val withinWindow = CallClassifier.classify(
            phoneNumber = "+15557778888",
            isHiddenOrPrivate = false,
            isInContacts = false,
            allowlist = emptySet(),
            blocklist = emptySet(),
            lastCallTimestampMs = now - (3 * 60_000L),
            nowMs = now,
            settings = defaultSettings
        )
        assertFalse(withinWindow.shouldBlock)
        assertEquals(ScreeningReason.REPEATED_CALLER, withinWindow.reason)

        val afterWindow = CallClassifier.classify(
            phoneNumber = "+15557778888",
            isHiddenOrPrivate = false,
            isInContacts = false,
            allowlist = emptySet(),
            blocklist = emptySet(),
            lastCallTimestampMs = now - (6 * 60_000L),
            nowMs = now,
            settings = defaultSettings
        )
        assertTrue(afterWindow.shouldBlock)
        assertEquals(ScreeningReason.NOT_IN_CONTACTS, afterWindow.reason)
    }

    @Test
    fun temporaryAllow_allowsUnknownButStillBlocksBlocklist() {
        val now = 100_000L
        val tempAllowSettings = defaultSettings.copy(temporaryAllowUntilMs = now + 60_000L)

        val unknownAllowed = CallClassifier.classify(
            phoneNumber = "+15554443333",
            isHiddenOrPrivate = false,
            isInContacts = false,
            allowlist = emptySet(),
            blocklist = emptySet(),
            lastCallTimestampMs = null,
            nowMs = now,
            settings = tempAllowSettings
        )
        assertFalse(unknownAllowed.shouldBlock)
        assertEquals(ScreeningReason.TEMPORARY_ALLOW, unknownAllowed.reason)

        val blocklistedStillBlocked = CallClassifier.classify(
            phoneNumber = "+15554443333",
            isHiddenOrPrivate = false,
            isInContacts = false,
            allowlist = emptySet(),
            blocklist = setOf("+15554443333"),
            lastCallTimestampMs = null,
            nowMs = now,
            settings = tempAllowSettings
        )
        assertTrue(blocklistedStillBlocked.shouldBlock)
        assertEquals(ScreeningReason.BLOCKLIST, blocklistedStillBlocked.reason)

        val afterExpiry = CallClassifier.classify(
            phoneNumber = "+15554443333",
            isHiddenOrPrivate = false,
            isInContacts = false,
            allowlist = emptySet(),
            blocklist = emptySet(),
            lastCallTimestampMs = null,
            nowMs = now + 60_001L,
            settings = tempAllowSettings
        )
        assertTrue(afterExpiry.shouldBlock)
        assertEquals(ScreeningReason.NOT_IN_CONTACTS, afterExpiry.reason)
    }

    @Test
    fun phoneNumberUtils_normalizesAndMatches() {
        assertEquals("+15551234567", PhoneNumberUtils.normalize(" +1 (555) 123-4567 "))
        assertTrue(PhoneNumberUtils.numbersMatch("+15551234567", "(555) 123-4567"))
        assertFalse(PhoneNumberUtils.numbersMatch("+15551234567", "+15551234568"))
        assertEquals("(555) 123-4567", PhoneNumberUtils.displayLabel("5551234567", false))
        assertEquals("Private / Hidden Number", PhoneNumberUtils.displayLabel(null, true))
    }
}
