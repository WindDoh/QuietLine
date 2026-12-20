package com.quietline.app.data

enum class BlockingMode(val displayName: String, val subtitle: String) {
    ANSWER_AND_HANG_UP(
        displayName = "Answer & Hang Up",
        subtitle = "Briefly picks up and disconnects so most carriers do not send the caller to voicemail."
    ),
    REJECT_ONLY(
        displayName = "Reject Only",
        subtitle = "Declines without answering. Silent, but most carriers route rejected calls to voicemail."
    )
}

enum class ScreeningReason(val label: String) {
    ALLOWLIST("Allowlist"),
    IN_CONTACTS("In Contacts"),
    REPEATED_CALLER("Repeated Caller"),
    BLOCKLIST("Blocklist"),
    PRIVATE_OR_HIDDEN("Private / Hidden"),
    NOT_IN_CONTACTS("Not in Contacts"),
    PROTECTION_PAUSED("Protection Paused"),
    ALLOWED_BY_RULE("Allowed by Rule")
}

enum class CallAction(val label: String) {
    ALLOWED("Allowed"),
    ALLOWED_REPEAT("Allowed (Repeat)"),
    ANSWERED_AND_HUNG_UP("Stopped Voicemail"),
    REJECTED("Rejected"),
    SILENCED("Silenced"),
    FALLBACK_REJECTED("Fallback Rejected")
}

data class QuietLineSettings(
    val protectionEnabled: Boolean = true,
    val blockingMode: BlockingMode = BlockingMode.ANSWER_AND_HANG_UP,
    val hangupDelayMs: Int = 450,
    val blockNonContacts: Boolean = true,
    val blockPrivateOrHidden: Boolean = true,
    val repeatedCallerBypass: Boolean = true,
    val repeatedCallerWindowMinutes: Int = 5,
    val skipCallLogOnReject: Boolean = false,
    val notifyOnBlock: Boolean = true
)

data class CallLogEntry(
    val id: String,
    val rawNumber: String,
    val displayNumber: String,
    val timestampMs: Long,
    val reason: ScreeningReason,
    val action: CallAction,
    val detail: String = ""
)

data class ScreeningDecision(
    val shouldBlock: Boolean,
    val reason: ScreeningReason
)
