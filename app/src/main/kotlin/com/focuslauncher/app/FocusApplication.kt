package com.focuslauncher.app

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.UserManager
import androidx.work.Configuration
import androidx.work.WorkManager
import com.focuslauncher.app.recovery.EmergencyRecoveryActivity

/**
 * Multi-process aware Focus Launcher Application:
 * - Pre-init Crash-Loop Watchdog runs at line 1 of attachBaseContext() in DE storage.
 * - Direct Boot processes (:alarm, :recovery) never initialize CE Room/SQLCipher or WorkManager.
 */
class FocusApplication : Application(), Configuration.Provider {

    val container: FocusAppContainer by lazy { FocusAppContainer(this) }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun attachBaseContext(base: Context) {
        installPreInitCrashLoopWatchdog(base)
        super.attachBaseContext(base)
    }

    override fun onCreate() {
        super.onCreate()
        val processName = getProcessName()
        if (processName.endsWith(":recovery") || processName.endsWith(":alarm") || processName.endsWith(":vpn")) {
            return
        }

        val userManager = getSystemService(UserManager::class.java)
        if (userManager?.isUserUnlocked == true) {
            runCatching {
                WorkManager.initialize(this, workManagerConfiguration)
            }
        }
    }

    private fun installPreInitCrashLoopWatchdog(base: Context) {
        val processName = runCatching { getProcessName() }.getOrDefault("")
        if (processName.endsWith(":recovery")) return

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val deContext = base.createDeviceProtectedStorageContext()
                val prefs = deContext.getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val windowStart = prefs.getLong(KEY_WINDOW_START, 0L)
                val count = if (now - windowStart <= CRASH_WINDOW_MS) {
                    prefs.getInt(KEY_CRASH_COUNT, 0) + 1
                } else {
                    1
                }
                prefs.edit()
                    .putLong(KEY_WINDOW_START, if (count == 1) now else windowStart)
                    .putInt(KEY_CRASH_COUNT, count)
                    .commit()

                if (count >= CRASH_THRESHOLD) {
                    prefs.edit().putInt(KEY_CRASH_COUNT, 0).commit()
                    val recoveryIntent = Intent(base, EmergencyRecoveryActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        putExtra(EmergencyRecoveryActivity.EXTRA_REASON, throwable.javaClass.simpleName)
                    }
                    base.startActivity(recoveryIntent)
                }
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    private companion object {
        const val CRASH_PREFS = "focus_crash_loop_watchdog_de"
        const val KEY_WINDOW_START = "window_start_ms"
        const val KEY_CRASH_COUNT = "crash_count"
        const val CRASH_WINDOW_MS = 60_000L
        const val CRASH_THRESHOLD = 3
    }
}
