package com.ashishranjan.spendlens.notif

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.ashishranjan.spendlens.SpendLensApp
import com.ashishranjan.spendlens.data.SpendLensRepository
import com.ashishranjan.spendlens.engine.NotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Reads payment notifications from Google Pay / PhonePe / Paytm etc. (only while the user has
 * granted notification access). Notification text normally has cleaner merchant names than SMS.
 */
class PaymentNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg !in NotificationParser.PAYMENT_APPS) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val combined = listOf(bigText, text).filter { !it.isNullOrBlank() }.distinct().joinToString(" ")

        val parsed = NotificationParser.parse(pkg, title, combined, sbn.postTime) ?: return
        val app = applicationContext as? SpendLensApp ?: return
        scope.launch {
            try {
                val outcome = app.repository.ingest(parsed)
                if (outcome != SpendLensRepository.IngestOutcome.DUPLICATE) app.repository.notifyChanged()
            } catch (_: Exception) {
                // Never let a bad notification take down the listener.
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
