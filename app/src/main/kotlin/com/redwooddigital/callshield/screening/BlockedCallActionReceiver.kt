package com.redwooddigital.callshield.screening

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import com.redwooddigital.callshield.data.StoredNumberRepositories
import java.util.concurrent.Executors

/**
 * Handles the "Allow" / "Always block" buttons on a blocked-call notification.
 * Not exported: only CallShield's own PendingIntents can reach it.
 */
class BlockedCallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = BlockedCallQuickAction.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_ACTION) }
            ?: return
        val number = intent.getStringExtra(EXTRA_NUMBER)?.takeIf { it.isNotBlank() } ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val appContext = context.applicationContext
        val pending = goAsync()

        executor.execute {
            val saved = runCatching {
                val repo = StoredNumberRepositories.forContext(appContext)
                when (action) {
                    BlockedCallQuickAction.ALLOW -> {
                        repo.deleteBlockedNumber(number)
                        repo.upsertAllowedNumber(number)
                    }
                    BlockedCallQuickAction.ALWAYS_BLOCK -> {
                        repo.deleteAllowedNumber(number)
                        repo.upsertBlockedNumber(number)
                    }
                }.also { ScreeningRulesRefresher.refreshBlocking(appContext) }
            }.onFailure { error ->
                Log.w(TAG, "Unable to apply $action from notification", error)
            }.getOrDefault(false)

            NotificationManagerCompat.from(appContext).cancel(notificationId)
            val message = if (saved) action.doneMessage else "CallShield couldn't save that change."
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BlockedCallAction"
        const val EXTRA_ACTION = "com.redwooddigital.callshield.extra.ACTION"
        const val EXTRA_NUMBER = "com.redwooddigital.callshield.extra.NUMBER"
        const val EXTRA_NOTIFICATION_ID = "com.redwooddigital.callshield.extra.NOTIFICATION_ID"

        private val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "callshield-notification-action").apply { isDaemon = true }
        }

        fun intentFor(
            context: Context,
            action: BlockedCallQuickAction,
            rawNumber: String,
            notificationId: Int,
        ): Intent =
            Intent(context, BlockedCallActionReceiver::class.java)
                // Unique data so each number/action pair gets its own PendingIntent.
                .setData(android.net.Uri.fromParts("callshield", "${action.name}:$notificationId", null))
                .putExtra(EXTRA_ACTION, action.name)
                .putExtra(EXTRA_NUMBER, rawNumber)
                .putExtra(EXTRA_NOTIFICATION_ID, notificationId)
    }
}
