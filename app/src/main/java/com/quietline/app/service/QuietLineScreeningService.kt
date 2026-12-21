package com.quietline.app.service

import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.TelecomManager
import com.quietline.app.data.CallAction
import com.quietline.app.data.CallLogEntry
import com.quietline.app.data.QuietLineStore
import com.quietline.app.data.ScreeningReason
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
                        detail = "Called again within ${settings.repeatedCallerWindowMinutes} min"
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
                detail = "Declined silently before ringing"
            )
        )

        if (settings.notifyOnBlock) {
            NotificationHelper.notifyBlockedCall(
                context = applicationContext,
                displayNumber = displayNumber,
                action = CallAction.REJECTED,
                reason = decision.reason.label
            )
        }
    }
}
