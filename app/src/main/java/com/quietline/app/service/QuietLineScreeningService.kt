package com.quietline.app.service

import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.TelecomManager
import com.quietline.app.data.BlockingMode
import com.quietline.app.data.CallAction
import com.quietline.app.data.CallLogEntry
import com.quietline.app.data.QuietLineStore
import com.quietline.app.data.ScreeningReason
import com.quietline.app.domain.CallClassifier
import com.quietline.app.domain.PhoneNumberUtils
import java.util.UUID
import java.util.concurrent.Executors

class QuietLineScreeningService : CallScreeningService() {

    private val executor = Executors.newSingleThreadExecutor()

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

        when (settings.blockingMode) {
            BlockingMode.ANSWER_AND_HANG_UP -> {
                // Silence the call so it doesn't ring while we immediately answer & hang up.
                // Do NOT call setDisallowCall(true), setRejectCall(true), or setSkipNotification(true):
                // - setDisallowCall/setRejectCall tells the carrier to send the caller to voicemail.
                // - Android throws IllegalStateException if setSkipNotification(true) is set
                //   without setDisallowCall(true).
                val response = CallResponse.Builder()
                    .setSilenceCall(true)
                    .build()
                respondToCall(callDetails, response)

                val appContext = applicationContext
                executor.execute {
                    val result = AnswerHangupController.answerAndHangUp(
                        context = appContext,
                        hangupDelayMs = settings.hangupDelayMs
                    )
                    val action = if (result.succeeded) {
                        CallAction.ANSWERED_AND_HUNG_UP
                    } else {
                        // Fall back to ending the call so it doesn't sit ringing silently
                        AnswerHangupController.tryEndCallOnly(appContext)
                        CallAction.FALLBACK_REJECTED
                    }
                    store.appendLog(
                        CallLogEntry(
                            id = UUID.randomUUID().toString(),
                            rawNumber = rawNumber.orEmpty(),
                            displayNumber = displayNumber,
                            timestampMs = nowMs,
                            reason = decision.reason,
                            action = action,
                            detail = result.detail
                        )
                    )
                    if (settings.notifyOnBlock) {
                        NotificationHelper.notifyBlockedCall(
                            context = appContext,
                            displayNumber = displayNumber,
                            action = action,
                            reason = decision.reason.label
                        )
                    }
                }
            }

            BlockingMode.REJECT_ONLY -> {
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
                        detail = "Rejected via CallScreeningService (carrier may route to voicemail)"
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
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
