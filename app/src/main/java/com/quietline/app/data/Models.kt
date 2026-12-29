package com.quietline.app.data

enum class ScreeningReason(val label: String) {
    ALLOWLIST("Allowlist"),
    IN_CONTACTS("In Contacts"),
    REPEATED_CALLER("Repeated Caller"),
    BLOCKLIST("Blocklist"),
    PRIVATE_OR_HIDDEN("Private / Hidden"),
    NOT_IN_CONTACTS("Not in Contacts"),
    PROTECTION_PAUSED("Protection Paused"),
    TEMPORARY_ALLOW("Temporary Allow"),
    ALLOWED_BY_RULE("Allowed by Rule")
}

enum class CallAction(val label: String) {
    ALLOWED("Allowed"),
    ALLOWED_REPEAT("Allowed (Repeat)"),
    REJECTED("Declined")
}

enum class VerificationStatus(val label: String) {
    VERIFIED("Verified"),
    FAILED("Spoofed / Failed"),
    NOT_VERIFIED("Unverified")
}

data class QuietLineSettings(
    val protectionEnabled: Boolean = true,
    val blockNonContacts: Boolean = true,
    val blockPrivateOrHidden: Boolean = true,
    val repeatedCallerBypass: Boolean = true,
    val repeatedCallerWindowMinutes: Int = 5,
    val skipCallLogOnReject: Boolean = false,
    val temporaryAllowUntilMs: Long = 0L
)

data class CallLogEntry(
    val id: String,
    val rawNumber: String,
    val displayNumber: String,
    val timestampMs: Long,
    val reason: ScreeningReason,
    val action: CallAction,
    val detail: String = "",
    val verificationStatus: VerificationStatus = VerificationStatus.NOT_VERIFIED
)

data class ScreeningDecision(
    val shouldBlock: Boolean,
    val reason: ScreeningReason
)
