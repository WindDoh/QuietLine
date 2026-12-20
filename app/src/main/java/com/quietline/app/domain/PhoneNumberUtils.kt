package com.quietline.app.domain

object PhoneNumberUtils {

    /**
     * Extracts digits only (preserving a leading '+' if present).
     */
    fun normalize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val trimmed = raw.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return if (hasPlus) "+$digits" else digits
    }

    /**
     * Matches two phone numbers leniently: exact normalized match or matching last 10 digits
     * when both numbers have at least 10 digits (handles +1/country code formatting differences).
     */
    fun numbersMatch(a: String?, b: String?): Boolean {
        val normA = normalize(a)
        val normB = normalize(b)
        if (normA.isEmpty() || normB.isEmpty()) return false
        if (normA == normB) return true

        val digitsA = normA.trimStart('+')
        val digitsB = normB.trimStart('+')
        if (digitsA == digitsB) return true

        if (digitsA.length >= 10 && digitsB.length >= 10) {
            return digitsA.takeLast(10) == digitsB.takeLast(10)
        }
        return false
    }

    /**
     * Formats a normalized or raw number into a readable label for the UI log.
     */
    fun displayLabel(raw: String?, isHiddenOrPrivate: Boolean): String {
        if (isHiddenOrPrivate || raw.isNullOrBlank()) {
            return "Private / Hidden Number"
        }
        val digits = raw.filter { it.isDigit() }
        if (digits.length == 10) {
            return "(${digits.substring(0, 3)}) ${digits.substring(3, 6)}-${digits.substring(6)}"
        }
        if (digits.length == 11 && digits.startsWith("1")) {
            return "+1 (${digits.substring(1, 4)}) ${digits.substring(4, 7)}-${digits.substring(7)}"
        }
        return raw.trim()
    }
}
