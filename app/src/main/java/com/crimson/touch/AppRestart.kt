package com.crimson.touch

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Process

internal object AppRestart {
    fun restart(context: Context) {
        val appContext = context.applicationContext
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName) ?: return
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

        val restartPendingIntent = PendingIntent.getActivity(
            appContext,
            RESTART_REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.set(
            AlarmManager.RTC,
            System.currentTimeMillis() + RESTART_DELAY_MILLIS,
            restartPendingIntent,
        )
        Process.killProcess(Process.myPid())
    }

    private const val RESTART_REQUEST_CODE = 74021
    private const val RESTART_DELAY_MILLIS = 500L
}
