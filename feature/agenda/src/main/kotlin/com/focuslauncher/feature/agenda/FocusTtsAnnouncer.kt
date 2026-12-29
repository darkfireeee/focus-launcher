package com.focuslauncher.feature.agenda

import android.content.Context
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import java.time.LocalTime
import java.util.Locale

/**
 * Context-aware French TextToSpeech announcer respecting Schedule-Based Quiet Hours
 * (zero mandatory background location permission).
 */
class FocusTtsAnnouncer(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingUtterance: String? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                tts?.language = Locale.FRENCH
                pendingUtterance?.let { text ->
                    pendingUtterance = null
                    speakInternal(text)
                }
            }
        }
    }

    fun isInQuietHours(
        now: LocalTime = LocalTime.now(),
        quietStartMinutes: Int = 22 * 60,
        quietEndMinutes: Int = 7 * 60
    ): Boolean {
        val cur = now.hour * 60 + now.minute
        return if (quietStartMinutes > quietEndMinutes) {
            cur >= quietStartMinutes || cur < quietEndMinutes
        } else {
            cur in quietStartMinutes until quietEndMinutes
        }
    }

    fun announceIfAllowed(
        message: String,
        forceOverrideQuietHours: Boolean = false,
        quietStartMinutes: Int = 22 * 60,
        quietEndMinutes: Int = 7 * 60
    ): Boolean {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (!forceOverrideQuietHours) {
            if (isInQuietHours(quietStartMinutes = quietStartMinutes, quietEndMinutes = quietEndMinutes)) {
                return false
            }
            if (audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT) {
                return false
            }
        }
        if (isReady) {
            speakInternal(message)
        } else {
            pendingUtterance = message
        }
        return true
    }

    private fun speakInternal(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "focus_tts_${System.currentTimeMillis()}")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
