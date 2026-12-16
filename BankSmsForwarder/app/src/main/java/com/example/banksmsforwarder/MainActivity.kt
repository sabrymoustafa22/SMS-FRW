package com.example.banksmsforwarder

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var swEnabled: Switch
    private lateinit var etTarget: EditText
    private lateinit var etSenders: EditText
    private lateinit var tvPerms: TextView
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        swEnabled = findViewById(R.id.swEnabled)
        etTarget = findViewById(R.id.etTarget)
        etSenders = findViewById(R.id.etSenders)
        tvPerms = findViewById(R.id.tvPerms)
        tvLog = findViewById(R.id.tvLog)

        swEnabled.isChecked = prefs.enabled
        etTarget.setText(prefs.target)
        etSenders.setText(prefs.senders)

        swEnabled.setOnCheckedChangeListener { _, checked ->
            if (checked && etTarget.text.isBlank()) {
                Toast.makeText(this, "اكتب الرقم اللي هتتحول عليه الرسائل الأول", Toast.LENGTH_LONG).show()
                swEnabled.isChecked = false
                return@setOnCheckedChangeListener
            }
            save()
            prefs.enabled = checked
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            save()
            Toast.makeText(this, "تم الحفظ", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnPerms).setOnClickListener { requestPerms() }

        findViewById<Button>(R.id.btnBattery).setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }

        findViewById<Button>(R.id.btnTest).setOnClickListener {
            save()
            if (prefs.target.isBlank()) {
                Toast.makeText(this, "اكتب الرقم الأول", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!hasPerm(Manifest.permission.SEND_SMS)) { requestPerms(); return@setOnClickListener }
            AlertDialog.Builder(this)
                .setMessage("هيتبعت SMS تجربة على ${prefs.target}. متأكد؟")
                .setPositiveButton("إرسال") { _, _ ->
                    Forwarder.forward(this, prefs.target, "تجربة", "رسالة تجربة من تطبيق محوّل رسائل البنوك ✅", isTest = true)
                    tvLog.postDelayed({ refreshLog() }, 1500)
                    refreshLog()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage("مسح كل السجل؟")
                .setPositiveButton("مسح") { _, _ -> LogStore.clear(this); refreshLog() }
                .setNegativeButton("إلغاء", null)
                .show()
        }

        findViewById<Button>(R.id.btnRefresh).setOnClickListener { refreshLog() }

        requestPerms()
    }

    override fun onResume() {
        super.onResume()
        refreshPerms()
        refreshLog()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshPerms()
    }

    private fun save() {
        prefs.target = etTarget.text.toString()
        prefs.senders = etSenders.text.toString()
    }

    private fun neededPerms(): List<String> {
        val list = mutableListOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.SEND_SMS)
        if (Build.VERSION.SDK_INT >= 33) list.add(Manifest.permission.POST_NOTIFICATIONS)
        return list
    }

    private fun hasPerm(p: String): Boolean =
        Build.VERSION.SDK_INT < 23 || checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun requestPerms() {
        val missing = neededPerms().filter { !hasPerm(it) }
        if (missing.isNotEmpty() && Build.VERSION.SDK_INT >= 23) {
            requestPermissions(missing.toTypedArray(), 1)
        } else {
            refreshPerms()
        }
    }

    private fun refreshPerms() {
        val sb = StringBuilder()
        sb.append(if (hasPerm(Manifest.permission.RECEIVE_SMS)) "✅" else "❌").append(" استقبال الرسائل\n")
        sb.append(if (hasPerm(Manifest.permission.SEND_SMS)) "✅" else "❌").append(" إرسال الرسائل\n")
        if (Build.VERSION.SDK_INT >= 33) {
            sb.append(if (hasPerm(Manifest.permission.POST_NOTIFICATIONS)) "✅" else "⚠️").append(" الإشعارات")
        }
        tvPerms.text = sb.toString().trim()
    }

    private fun refreshLog() {
        val arr = LogStore.load(this)
        if (arr.length() == 0) {
            tvLog.text = "لسه مفيش رسائل اتحوّلت."
            return
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd  hh:mm:ss a", Locale("ar", "EG"))
        val sb = StringBuilder()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            sb.append("🕒 ").append(fmt.format(Date(o.optLong("time")))).append('\n')
            sb.append("📩 من: ").append(o.optString("sender")).append('\n')
            sb.append("📌 ").append(o.optString("status")).append('\n')
            sb.append(o.optString("body")).append('\n')
            sb.append("──────────────\n")
        }
        tvLog.text = sb.toString()
    }
}
