package com.ashishranjan.spendlens.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.ashishranjan.spendlens.SpendLensApp
import com.ashishranjan.spendlens.data.SpendLensRepository
import com.ashishranjan.spendlens.engine.SmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Receives bank SMS alerts in real time and stores recognised payments on-device. */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = try {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)
        } catch (_: Exception) {
            null
        } ?: return
        if (messages.isEmpty()) return

        val sender = messages.first().displayOriginatingAddress ?: messages.first().originatingAddress
        val body = messages.joinToString("") { it.messageBody.orEmpty() }
        val ts = messages.first().timestampMillis
        if (body.isBlank()) return

        val app = context.applicationContext as? SpendLensApp ?: return
        val pending = goAsync()
        scope.launch {
            try {
                val parsed = SmsParser.parse(body, sender, ts)
                if (parsed != null) {
                    val outcome = app.repository.ingest(parsed)
                    if (outcome != SpendLensRepository.IngestOutcome.DUPLICATE) app.repository.notifyChanged()
                }
            } catch (_: Exception) {
                // A malformed alert must never crash the receiver.
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
