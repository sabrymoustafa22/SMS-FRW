package com.example.banksmsforwarder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/** Called by Android for every incoming SMS; forwards only the ones from the bank list. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val prefs = Prefs(context)
        if (!prefs.enabled || prefs.target.isBlank()) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return

        // A long SMS arrives in several parts: join them per sender.
        val bySender = LinkedHashMap<String, StringBuilder>()
        for (m in parts) {
            val sender = m.displayOriginatingAddress ?: m.originatingAddress ?: continue
            bySender.getOrPut(sender) { StringBuilder() }.append(m.displayMessageBody ?: "")
        }

        for ((sender, body) in bySender) {
            if (prefs.matches(sender)) {
                Forwarder.forward(context, prefs.target, sender, body.toString())
            }
        }
    }
}
