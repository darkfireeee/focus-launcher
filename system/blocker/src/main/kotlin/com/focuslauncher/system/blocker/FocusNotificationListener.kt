package com.focuslauncher.system.blocker

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.focuslauncher.core.domain.model.FocusPriority
import java.util.concurrent.CopyOnWriteArrayList

data class BatchedNotificationPreview(
    val packageName: String,
    val title: String,
    val text: String,
    val postedAtMs: Long
)

/**
 * Intercepts & batches push notifications from blocked distraction apps during active Focus periods
 * so FCM pushes cannot lure the user back into distracting apps.
 */
class FocusNotificationListener : NotificationListenerService() {

    private lateinit var bridge: BlockerRuntimeBridge

    override fun onListenerConnected() {
        super.onListenerConnected()
        bridge = BlockerRuntimeBridge(this)
        isConnected = true
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        if (!::bridge.isInitialized) bridge = BlockerRuntimeBridge(this)

        if (!bridge.isNotificationBatchingEnabled()) return
        val priority = bridge.getActivePriority()
        if (priority == FocusPriority.P4_FREE_TIME) return

        val category = sbn.notification?.category
        if (category == Notification.CATEGORY_CALL || category == Notification.CATEGORY_ALARM) return

        if (pkg in bridge.getBlockedPackages()) {
            val extras = sbn.notification?.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            batchedDigest.add(
                0,
                BatchedNotificationPreview(
                    packageName = pkg,
                    title = title.ifBlank { pkg },
                    text = text.take(140),
                    postedAtMs = sbn.postTime
                )
            )
            while (batchedDigest.size > 100) batchedDigest.removeAt(batchedDigest.lastIndex)
            runCatching { cancelNotification(sbn.key) }
        }
    }

    override fun onListenerDisconnected() {
        isConnected = false
        super.onListenerDisconnected()
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set

        val batchedDigest = CopyOnWriteArrayList<BatchedNotificationPreview>()
    }
}
