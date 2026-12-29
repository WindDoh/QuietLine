package com.quietline.app.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection
import android.telecom.TelecomManager
import com.quietline.app.data.CallAction
import com.quietline.app.data.CallLogEntry
import com.quietline.app.data.QuietLineStore
import com.quietline.app.data.ScreeningReason
import com.quietline.app.data.VerificationStatus
import com.quietline.app.domain.CallClassifier
import com.quietline.app.domain.PhoneNumberUtils
import java.util.UUID

class QuietLineScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val store = QuietLineStore(applicationContext)
        val settings = store.loadSettings()
        val nowMs = System.currentTimeMillis()

        val rawNumber = callDetails.handle?.schemeSpecificPart
        val presentation = callDetails.handlePresentation
        val isHiddenOrPrivate = presentation != TelecomManager.PRESENTATION_ALLOWED ||
            rawNumber.isNullOrBlank()

        val isInContacts = if (!isHiddenOrPrivate) {
            ContactLookup.isNumberInContacts(applicationContext, rawNumber)
        } else {
            false
        }

        val allowlist = store.loadAllowlist()
        val blocklist = store.loadBlocklist()
        val lastCallMs = store.getLastCallTimestamp(rawNumber)

        val decision = CallClassifier.classify(
            phoneNumber = rawNumber,
            isHiddenOrPrivate = isHiddenOrPrivate,
            isInContacts = isInContacts,
            allowlist = allowlist,
            blocklist = blocklist,
            lastCallTimestampMs = lastCallMs,
            nowMs = nowMs,
            settings = settings
        )

        // Track call timestamp for repeated-caller bypass (only for identifiable numbers)
        if (!isHiddenOrPrivate && !rawNumber.isNullOrBlank()) {
            store.recordCallTimestamp(rawNumber, nowMs)
        }

        val displayNumber = PhoneNumberUtils.displayLabel(rawNumber, isHiddenOrPrivate)
        val verificationStatus = readVerificationStatus(callDetails)

        if (!decision.shouldBlock) {
            respondToCall(callDetails, CallResponse.Builder().build())
            if (decision.reason == ScreeningReason.REPEATED_CALLER) {
                store.appendLog(
                    CallLogEntry(
                        id = UUID.randomUUID().toString(),
                        rawNumber = rawNumber.orEmpty(),
                        displayNumber = displayNumber,
                        timestampMs = nowMs,
                        reason = decision.reason,
                        action = CallAction.ALLOWED_REPEAT,
                        detail = "Called again within ${settings.repeatedCallerWindowMinutes} min",
                        verificationStatus = verificationStatus
                    )
                )
            }
            return
        }

        // Cleanly decline unknown/blocked calls without answering, so active calls
        // and VoIP meetings (Teams, Zoom, etc.) are never interrupted.
        val response = CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSkipCallLog(settings.skipCallLogOnReject)
            .setSkipNotification(true)
            .build()
        respondToCall(callDetails, response)

        store.appendLog(
            CallLogEntry(
                id = UUID.randomUUID().toString(),
                rawNumber = rawNumber.orEmpty(),
                displayNumber = displayNumber,
                timestampMs = nowMs,
                reason = decision.reason,
                action = CallAction.REJECTED,
                detail = "Declined silently before ringing",
                verificationStatus = verificationStatus
            )
        )
    }

    private fun readVerificationStatus(callDetails: Call.Details): VerificationStatus {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return VerificationStatus.NOT_VERIFIED
        }
        return when (callDetails.callerNumberVerificationStatus) {
            Connection.VERIFICATION_STATUS_PASSED -> VerificationStatus.VERIFIED
            Connection.VERIFICATION_STATUS_FAILED -> VerificationStatus.FAILED
            else -> VerificationStatus.NOT_VERIFIED
        }
    }
}
