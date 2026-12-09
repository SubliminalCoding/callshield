package com.redwooddigital.callshield.screening

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.redwooddigital.callshield.MainActivity
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.redwooddigital.callshield.R

/**
 * Thin Android shell that posts a "Blocked call" alert. ALL the decision logic
 * (whether to alert and what to say) lives in the pure [BlockedCallAlertPolicy];
 * this only translates that into a Material notification.
 */
object BlockedCallNotifier {
    const val CHANNEL_ID = "blocked_call_alerts"
    private const val CHANNEL_NAME = "Blocked-call alerts"
    private const val CHANNEL_DESCRIPTION =
        "Tells you when CallShield blocks a call so you can ignore any voicemail."
    private const val TAG = "BlockedCallNotifier"

    // POST_NOTIFICATIONS is checked by hasPostPermission() before notify(); lint
    // can't see through the helper. notify() is also wrapped in runCatching.
    @SuppressLint("MissingPermission")
    fun notifyBlocked(
        context: Context,
        rawNumber: String?,
        flags: ScreeningResponseFlags,
        rule: BlockRule,
        alertsEnabled: Boolean,
        repeatCallersCanRetry: Boolean = false,
    ) {
        val alert = BlockedCallAlertPolicy.alertFor(
            rawNumber = rawNumber,
            flags = flags,
            rule = rule,
            alertsEnabled = alertsEnabled,
            repeatCallersCanRetry = repeatCallersCanRetry,
        ) ?: return

        val appContext = context.applicationContext
        if (!hasPostPermission(appContext)) return
        ensureChannel(appContext)

        val id = notificationId(rawNumber)
        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_shield)
            .setContentTitle(alert.title)
            .setContentText(alert.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.body))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(appContext))

        val number = rawNumber?.trim().orEmpty()
        BlockedCallActionPolicy.actionsFor(number, rule).forEach { action ->
            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                id xor action.ordinal,
                BlockedCallActionReceiver.intentFor(appContext, action, number, id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, action.label, pendingIntent)
        }

        runCatching {
            NotificationManagerCompat.from(appContext).notify(id, builder.build())
        }.onFailure { error ->
            Log.w(TAG, "Unable to post blocked-call alert", error)
        }
    }

    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = CHANNEL_DESCRIPTION
        }
        manager.createNotificationChannel(channel)
    }

    private fun hasPostPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * One notification per number: repeats from the same caller collapse onto a
     * single entry rather than stacking. Unknown/withheld callers share id 0.
     */
    private fun notificationId(rawNumber: String?): Int =
        (rawNumber?.trim()?.takeIf { it.isNotEmpty() }?.hashCode() ?: 0) and 0x7fffffff
}
