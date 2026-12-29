package com.focuslauncher.app.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.util.Log

/**
 * Runs in Main process strictly after CE storage unlock (BOOT_COMPLETED / USER_UNLOCKED).
 */
class UserUnlockedBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_USER_UNLOCKED) return
        val userManager = context.getSystemService(UserManager::class.java)
        if (userManager?.isUserUnlocked != true) return
        Log.i(TAG, "User unlocked ($action): CE vault & background sync ready.")
    }

    private companion object {
        const val TAG = "UserUnlockedBootReceiver"
    }
}
