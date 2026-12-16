package com.example.banksmsforwarder

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Keeps the last [MAX] forwarded messages (newest first) in a private file on the phone. */
object LogStore {
    private const val FILE = "forward_log.json"
    private const val MAX = 300

    const val STATUS_SENDING = "جاري الإرسال"
    const val STATUS_SENT = "تم الإرسال ✅"
    const val STATUS_FAILED_PREFIX = "فشل ❌"

    @Synchronized
    fun add(ctx: Context, id: Long, sender: String, body: String, status: String) {
        val old = load(ctx)
        val out = JSONArray()
        out.put(
            JSONObject()
                .put("id", id)
                .put("time", System.currentTimeMillis())
                .put("sender", sender)
                .put("body", body)
                .put("status", status)
        )
        for (i in 0 until minOf(old.length(), MAX - 1)) out.put(old.get(i))
        save(ctx, out)
    }

    @Synchronized
    fun updateStatus(ctx: Context, id: Long, status: String, onlyIfNotFailed: Boolean = false) {
        val arr = load(ctx)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optLong("id") == id) {
                if (onlyIfNotFailed && o.optString("status").startsWith(STATUS_FAILED_PREFIX)) return
                o.put("status", status)
                save(ctx, arr)
                return
            }
        }
    }

    @Synchronized
    fun load(ctx: Context): JSONArray {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) return JSONArray()
        return try { JSONArray(f.readText()) } catch (e: Exception) { JSONArray() }
    }

    @Synchronized
    fun clear(ctx: Context) {
        File(ctx.filesDir, FILE).delete()
    }

    private fun save(ctx: Context, arr: JSONArray) {
        File(ctx.filesDir, FILE).writeText(arr.toString())
    }
}
