package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlin.system.exitProcess

class AurevoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val report = CrashReportActivity.formatReport(throwable)
                Log.e("AurevoCrash", report)
                getSharedPreferences(CrashReportActivity.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(CrashReportActivity.KEY_LAST_REPORT, report)
                    .commit()
                val intent = Intent(this, CrashReportActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
                    putExtra(CrashReportActivity.EXTRA_REPORT, report)
                }
                startActivity(intent)
                android.os.Process.killProcess(android.os.Process.myPid())
                exitProcess(10)
            } catch (handlerError: Throwable) {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }
}
