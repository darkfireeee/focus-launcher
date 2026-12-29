package com.focuslauncher.system.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Real Task Alarm Ringing Foreground Service (:alarm, directBootAware="true"):
 * - Plays system ALARM audio stream (USAGE_ALARM) with 30s smooth volume ramp (0 -> 85%)
 * - Posts high-priority FullScreenIntent notification launching HardAlarmActivity
 * - Enforces hard 180s ring timeout -> MISSED to guarantee zero infinite ringing / deadlock
 */
class HardAlarmRingingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var rampAndTimeoutJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == AlarmScheduler.ACTION_STOP_HARD_ALARM) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val blockId = intent?.getStringExtra(AlarmScheduler.EXTRA_BLOCK_ID) ?: "manual"
        val title = intent?.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Session Focus"
        val goalTitle = intent?.getStringExtra(AlarmScheduler.EXTRA_GOAL_TITLE) ?: "Objectif prioritaire"
        val endEpochMs = intent?.getLongExtra(AlarmScheduler.EXTRA_END_EPOCH_MS, System.currentTimeMillis() + 45 * 60_000L)
            ?: (System.currentTimeMillis() + 45 * 60_000L)
        val launchPkg = intent?.getStringExtra(AlarmScheduler.EXTRA_LAUNCH_PKG)

        ensureAlarmChannel()
        val notification = buildFullScreenNotification(blockId, title, goalTitle, endEpochMs, launchPkg)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        startAlarmAudioWithRamp()
        startVibration()
        return START_NOT_STICKY
    }

    private fun ensureAlarmChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Alarmes de tâches Focus",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Vraies alarmes plein écran pour démarrer vos créneaux d'objectifs."
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null) // Audio managed directly via USAGE_ALARM MediaPlayer ramp
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildFullScreenNotification(
        blockId: String,
        title: String,
        goalTitle: String,
        endEpochMs: Long,
        launchPkg: String?
    ): Notification {
        val fullScreenIntent = Intent(this, HardAlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(AlarmScheduler.EXTRA_BLOCK_ID, blockId)
            putExtra(AlarmScheduler.EXTRA_TITLE, title)
            putExtra(AlarmScheduler.EXTRA_GOAL_TITLE, goalTitle)
            putExtra(AlarmScheduler.EXTRA_END_EPOCH_MS, endEpochMs)
            putExtra(AlarmScheduler.EXTRA_LAUNCH_PKG, launchPkg)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            blockId.hashCode(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, HardAlarmRingingService::class.java).apply {
            action = AlarmScheduler.ACTION_STOP_HARD_ALARM
        }
        val stopPi = PendingIntent.getService(
            this,
            9001,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Alarme Focus : $title")
            .setContentText("Objectif : $goalTitle — Touchez pour démarrer")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Arrêter", stopPi)
            .build()
    }

    private fun startAlarmAudioWithRamp() {
        stopAudioOnly()
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@HardAlarmRingingService, uri)
                isLooping = true
                setVolume(0.10f, 0.10f)
                prepare()
                start()
            }
            mediaPlayer = mp
        }

        rampAndTimeoutJob?.cancel()
        rampAndTimeoutJob = serviceScope.launch {
            val rampSteps = 30
            for (step in 1..rampSteps) {
                delay(1_000L)
                val vol = (0.10f + (0.75f * step / rampSteps)).coerceAtMost(0.85f)
                runCatching { mediaPlayer?.setVolume(vol, vol) }
            }
            // Enforce deterministic 180s total timeout -> MISSED
            delay(150_000L)
            stopAlarmAndSelf()
        }
    }

    private fun startVibration() {
        runCatching {
            val pattern = longArrayOf(0L, 500L, 400L, 500L, 600L)
            val effect = VibrationEffect.createWaveform(pattern, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(effect)
            }
        }
    }

    private fun stopVibration() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.cancel()
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.cancel()
            }
        }
    }

    private fun stopAudioOnly() {
        rampAndTimeoutJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun stopAlarmAndSelf() {
        stopAudioOnly()
        stopVibration()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAudioOnly()
        stopVibration()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "focus_hard_alarm_channel_v1"
        const val NOTIFICATION_ID = 4101
    }
}
