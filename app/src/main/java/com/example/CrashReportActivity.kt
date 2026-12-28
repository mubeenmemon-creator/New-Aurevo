package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Pure Android View crash screen running in an isolated process (:crash).
 * Uses zero Compose, custom fonts, or Firebase so it can reliably display startup errors.
 */
class CrashReportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val report = intent.getStringExtra(EXTRA_REPORT)
            ?: getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAST_REPORT, "No crash details recorded.")
            ?: "No crash details recorded."

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0C0D0F"))
            setPadding(48, 96, 48, 64)
        }

        val title = TextView(this).apply {
            text = "AUREVO — Startup Error"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#D98C64"))
        }

        val subtitle = TextView(this).apply {
            text = "Copy the details below and share them so this crash can be fixed immediately."
            textSize = 14f
            setTextColor(Color.parseColor("#D4D4D8"))
            setPadding(0, 16, 0, 24)
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 24)
        }

        val copyBtn = Button(this).apply {
            text = "Copy Error"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Aurevo Crash Report", report))
                Toast.makeText(this@CrashReportActivity, "Error copied!", Toast.LENGTH_SHORT).show()
            }
        }

        val retryBtn = Button(this).apply {
            text = "Retry Launch"
            setOnClickListener {
                getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
                val launch = Intent(this@CrashReportActivity, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(launch)
                finish()
            }
        }

        btnRow.addView(copyBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = 16
        })
        btnRow.addView(retryBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val details = TextView(this).apply {
            text = report
            textSize = 11.5f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#F4F4F5"))
            setBackgroundColor(Color.parseColor("#181A1F"))
            setPadding(28, 28, 28, 28)
            setTextIsSelectable(true)
        }

        val scroll = ScrollView(this).apply {
            addView(details)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(btnRow)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    companion object {
        const val EXTRA_REPORT = "extra_crash_report"
        const val PREFS_NAME = "aurevo_crash_prefs"
        const val KEY_LAST_REPORT = "last_crash_report"

        fun formatReport(throwable: Throwable): String = buildString {
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Error: ${throwable.javaClass.name}: ${throwable.message}")
            appendLine()
            appendLine(throwable.stackTraceToString().take(8000))
        }
    }
}
