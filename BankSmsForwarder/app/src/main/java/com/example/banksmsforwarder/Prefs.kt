package com.example.banksmsforwarder

import android.content.Context

/** App settings: on/off, the number to forward to, and which senders count as banks. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = sp.getBoolean("enabled", false)
        set(v) = sp.edit().putBoolean("enabled", v).apply()

    var target: String
        get() = sp.getString("target", DEFAULT_TARGET) ?: DEFAULT_TARGET
        set(v) = sp.edit().putString("target", v.trim()).apply()

    /** Sender names / numbers, one per line or comma separated. */
    var senders: String
        get() = sp.getString("senders", DEFAULT_SENDERS) ?: DEFAULT_SENDERS
        set(v) = sp.edit().putString("senders", v).apply()

    fun senderList(): List<String> =
        senders.split(',', '\n', '،')
            .map { normalize(it) }
            .filter { it.isNotEmpty() }

    /** True when the SMS sender matches one of the bank names in the list. */
    fun matches(sender: String): Boolean {
        val s = normalize(sender)
        if (s.isEmpty()) return false
        // Never forward messages that come from the target number itself (avoids loops).
        val t = normalize(target)
        if (t.isNotEmpty() && (s.endsWith(t.takeLast(9)) || t.endsWith(s.takeLast(9))) && s.any { it.isDigit() }) {
            return false
        }
        return senderList().any { s.contains(it) }
    }

    companion object {
        /** Number the bank messages are forwarded to (can be changed inside the app). */
        const val DEFAULT_TARGET = "0558942381"

        // Saudi banks. Matching is "contains", ignoring case and spaces,
        // so "Rajhi" matches "AlRajhiBank", "Al Rajhi", etc.
        const val DEFAULT_SENDERS =
            "Rajhi\nSNB\nAlAhli\nRiyad\nSAB\nAlinma\nBilad\nJazira\nANB\nArabNational\nBSF\nFransi\nSAIB\nGIB\nSTCBank\nD360"

        fun normalize(x: String): String =
            x.lowercase().replace(" ", "").replace("-", "").replace("_", "").trim()
    }
}
