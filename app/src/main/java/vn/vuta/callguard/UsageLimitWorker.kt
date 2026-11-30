package vn.vuta.callguard

import android.app.AppOpsManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Process
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar

class UsageLimitWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs=applicationContext.getSharedPreferences("vuta_usage_monitor",Context.MODE_PRIVATE)
        if(!prefs.getBoolean("enabled",false)) return Result.success()
        val ops=applicationContext.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        if(ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),applicationContext.packageName)!=AppOpsManager.MODE_ALLOWED) return Result.success()
        val now=System.currentTimeMillis();val start=Calendar.getInstance().apply{timeInMillis=now;set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis
        val manager=applicationContext.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
        val used=try{(manager.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY,start,now)?:emptyList()).sumOf{it.totalTimeInForeground}}catch(_:Exception){return Result.retry()}
        val limit=prefs.getInt("limit_hours",5).coerceIn(1,24)*60L*60L*1000L
        val day=start/86400000L
        if(used>=limit && prefs.getLong("last_alert_day",-1L)!=day){
            val nm=applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val localized = VutaLocale.wrap(applicationContext)
            if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(NotificationChannel("vuta_usage_limit",localized.getString(R.string.notification_usage_channel),NotificationManager.IMPORTANCE_DEFAULT))
            val notification=NotificationCompat.Builder(localized,"vuta_usage_limit")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(localized.getString(R.string.notification_usage_title))
                .setContentText(localized.getString(R.string.notification_usage_text, prefs.getInt("limit_hours",5)))
                .setAutoCancel(true).build()
            try{nm.notify(5101,notification);prefs.edit().putLong("last_alert_day",day).apply()}catch(_:SecurityException){}
        }
        return Result.success()
    }
}
