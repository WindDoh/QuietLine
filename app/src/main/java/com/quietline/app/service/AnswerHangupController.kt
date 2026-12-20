package com.quietline.app.service

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat

data class AnswerHangupResult(
    val succeeded: Boolean,
    val detail: String
)

/**
 * Answers an incoming ringing call and disconnects it after a brief delay so the carrier
 * treats the call as answered/ended rather than forwarding it to voicemail.
 *
 * Requires ANSWER_PHONE_CALLS runtime permission. On certain OEM Android builds,
 * acceptRingingCall() may be restricted when not the default Dialer app; callers should
 * handle failure cleanly and log the outcome.
 */
object AnswerHangupController {

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun answerAndHangUp(context: Context, hangupDelayMs: Int): AnswerHangupResult {
        val hasAnswerPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasAnswerPermission) {
            return AnswerHangupResult(
                succeeded = false,
                detail = "Missing ANSWER_PHONE_CALLS permission"
            )
        }

        val telecomManager = context.getSystemService(TelecomManager::class.java)
            ?: return AnswerHangupResult(
                succeeded = false,
                detail = "TelecomManager unavailable"
            )

        val audioManager = context.getSystemService(AudioManager::class.java)
        val previousMicMute = runCatching { audioManager?.isMicrophoneMute }.getOrNull()
        val previousCallVolume = runCatching {
            audioManager?.getStreamVolume(AudioManager.STREAM_VOICE_CALL)
        }.getOrNull()

        return try {
            // Mute microphone and earpiece audio so neither side hears a blip during the brief answer
            runCatching { audioManager?.isMicrophoneMute = true }
            runCatching {
                audioManager?.setStreamVolume(AudioManager.STREAM_VOICE_CALL, 0, 0)
            }

            // Brief wait so telecom finishes attaching the ringing call after screening response
            Thread.sleep(150L)
            telecomManager.acceptRingingCall()

            // Hold the answered state briefly so the carrier registers it as answered
            // before hanging up (450ms default works well on Verizon VoLTE/5G).
            Thread.sleep(hangupDelayMs.coerceIn(100, 1000).toLong())

            val ended = telecomManager.endCall()
            if (ended) {
                AnswerHangupResult(
                    succeeded = true,
                    detail = "Answered & hung up after ${hangupDelayMs}ms (muted)"
                )
            } else {
                AnswerHangupResult(
                    succeeded = false,
                    detail = "acceptRingingCall() called, but endCall() returned false"
                )
            }
        } catch (se: SecurityException) {
            AnswerHangupResult(
                succeeded = false,
                detail = "OS denied call control: ${se.message ?: "SecurityException"}"
            )
        } catch (t: Throwable) {
            AnswerHangupResult(
                succeeded = false,
                detail = "Error: ${t.javaClass.simpleName}: ${t.message.orEmpty()}"
            )
        } finally {
            // Restore original audio state immediately after disconnect
            if (previousMicMute != null) {
                runCatching { audioManager?.isMicrophoneMute = previousMicMute }
            }
            if (previousCallVolume != null) {
                runCatching {
                    audioManager?.setStreamVolume(
                        AudioManager.STREAM_VOICE_CALL,
                        previousCallVolume,
                        0
                    )
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun tryEndCallOnly(context: Context): Boolean {
        val hasAnswerPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasAnswerPermission) return false
        val telecomManager = context.getSystemService(TelecomManager::class.java) ?: return false
        return runCatching { telecomManager.endCall() }.getOrDefault(false)
    }
}
