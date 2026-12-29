package com.quietline.app.domain

import com.quietline.app.data.CallAction
import com.quietline.app.data.CallLogEntry
import com.quietline.app.data.VerificationStatus

data class RepeatOffender(
    val key: String,
    val rawNumber: String,
    val displayNumber: String,
    val count: Int,
    val lastTimestampMs: Long,
    val lastVerification: VerificationStatus
)

object CallLogAnalytics {

    fun filterLogs(logs: List<CallLogEntry>, query: String): List<CallLogEntry> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return logs
        val lower = trimmed.lowercase()
        val queryDigits = trimmed.filter { it.isDigit() }

        return logs.filter { entry ->
            entry.displayNumber.lowercase().contains(lower) ||
                entry.rawNumber.lowercase().contains(lower) ||
                entry.reason.label.lowercase().contains(lower) ||
                entry.action.label.lowercase().contains(lower) ||
                entry.verificationStatus.label.lowercase().contains(lower) ||
                entry.detail.lowercase().contains(lower) ||
                (queryDigits.isNotEmpty() && entry.rawNumber.filter { it.isDigit() }.contains(queryDigits))
        }
    }

    fun groupRepeatOffenders(logs: List<CallLogEntry>): List<RepeatOffender> {
        val declined = logs.filter { it.action == CallAction.REJECTED }
        if (declined.isEmpty()) return emptyList()

        return declined
            .groupBy { entry ->
                val norm = PhoneNumberUtils.normalize(entry.rawNumber).trimStart('+')
                if (norm.length >= 10) {
                    norm.takeLast(10)
                } else if (norm.isNotEmpty()) {
                    norm
                } else {
                    "private"
                }
            }
            .mapNotNull { (key, entries) ->
                if (entries.size < 2) return@mapNotNull null
                val latest = entries.maxBy { it.timestampMs }
                RepeatOffender(
                    key = key,
                    rawNumber = latest.rawNumber,
                    displayNumber = latest.displayNumber,
                    count = entries.size,
                    lastTimestampMs = latest.timestampMs,
                    lastVerification = latest.verificationStatus
                )
            }
            .sortedWith(
                compareByDescending<RepeatOffender> { it.count }
                    .thenByDescending { it.lastTimestampMs }
            )
    }
}
