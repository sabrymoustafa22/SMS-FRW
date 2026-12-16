package com.example.banksmsforwarder

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager

/** Updates the log with whether the forwarded SMS actually left the phone. */
class SentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(Forwarder.EXTRA_ID, -1L)
        if (id < 0) return
        if (resultCode == Activity.RESULT_OK) {
            LogStore.updateStatus(context, id, LogStore.STATUS_SENT, onlyIfNotFailed = true)
        } else {
            val reason = when (resultCode) {
                SmsManager.RESULT_ERROR_NO_SERVICE -> "لا توجد شبكة"
                SmsManager.RESULT_ERROR_RADIO_OFF -> "وضع الطيران / الشبكة مقفولة"
                SmsManager.RESULT_ERROR_NULL_PDU -> "خطأ في الرسالة"
                else -> "رصيد غير كافٍ أو خطأ في الشبكة (كود $resultCode)"
            }
            LogStore.updateStatus(context, id, "${LogStore.STATUS_FAILED_PREFIX} $reason")
        }
    }
}
