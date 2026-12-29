package com.quietline.app.domain

import com.quietline.app.data.QuietLineSettings
import com.quietline.app.data.ScreeningDecision
import com.quietline.app.data.ScreeningReason

/**
 * Pure decision engine for incoming call screening.
 * Kept free of Android framework dependencies so it is fast and straightforward to unit test.
 */
object CallClassifier {

    fun classify(
        phoneNumber: String?,
        isHiddenOrPrivate: Boolean,
        isInContacts: Boolean,
        allowlist: Set<String>,
        blocklist: Set<String>,
        lastCallTimestampMs: Long?,
        nowMs: Long,
        settings: QuietLineSettings
    ): ScreeningDecision {
        if (!settings.protectionEnabled) {
            return ScreeningDecision(shouldBlock = false, reason = ScreeningReason.PROTECTION_PAUSED)
        }

        val normalized = PhoneNumberUtils.normalize(phoneNumber)

        // 1. Explicit Allowlist always wins (even if not in Contacts)
        if (normalized.isNotEmpty() && allowlist.any { PhoneNumberUtils.numbersMatch(it, normalized) }) {
            return ScreeningDecision(shouldBlock = false, reason = ScreeningReason.ALLOWLIST)
        }

        // 2. Explicit Blocklist overrides Contacts and temporary allow
        if (normalized.isNotEmpty() && blocklist.any { PhoneNumberUtils.numbersMatch(it, normalized) }) {
            return ScreeningDecision(shouldBlock = true, reason = ScreeningReason.BLOCKLIST)
        }

        // 2b. Temporary Allow ("Expecting a call" timer)
        if (settings.temporaryAllowUntilMs > nowMs) {
            return ScreeningDecision(shouldBlock = false, reason = ScreeningReason.TEMPORARY_ALLOW)
        }

        // 3. Private / Hidden / Restricted / Unknown caller ID
        val effectivelyHidden = isHiddenOrPrivate || normalized.isEmpty()
        if (effectivelyHidden) {
            return if (settings.blockPrivateOrHidden) {
                ScreeningDecision(shouldBlock = true, reason = ScreeningReason.PRIVATE_OR_HIDDEN)
            } else {
                ScreeningDecision(shouldBlock = false, reason = ScreeningReason.ALLOWED_BY_RULE)
            }
        }

        // 4. Known Contact
        if (isInContacts) {
            return ScreeningDecision(shouldBlock = false, reason = ScreeningReason.IN_CONTACTS)
        }

        // 5. Repeated caller bypass (e.g., urgent callback within configured window)
        if (settings.repeatedCallerBypass && lastCallTimestampMs != null) {
            val windowMs = settings.repeatedCallerWindowMinutes.coerceAtLeast(1) * 60_000L
            val elapsed = nowMs - lastCallTimestampMs
            if (elapsed in 0..windowMs) {
                return ScreeningDecision(shouldBlock = false, reason = ScreeningReason.REPEATED_CALLER)
            }
        }

        // 6. Unknown number (not in Contacts)
        return if (settings.blockNonContacts) {
            ScreeningDecision(shouldBlock = true, reason = ScreeningReason.NOT_IN_CONTACTS)
        } else {
            ScreeningDecision(shouldBlock = false, reason = ScreeningReason.ALLOWED_BY_RULE)
        }
    }
}
