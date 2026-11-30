package vn.vuta.callguard

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.provider.CallLog
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Read-only analytics. No raw usage/call records are copied to the app database. */
class UsageAnalytics(private val context: Context) {
    data class AppUsage(val packageName: String, val label: String, val millis: Long, val launches: Int)
    data class CallSummary(val incoming: Int=0, val outgoing: Int=0, val missed: Int=0, val blocked: Int=0,
                           val totalSeconds: Long=0, val averageSeconds: Long=0)
    data class ContactCall(val number: String, val name: String, val count: Int, val seconds: Long)
    data class Report(val from: Long, val to: Long, val totalUsage: Long, val nightUsage: Long,
                      val unlocks: Int, val apps: List<AppUsage>, val calls: CallSummary,
                      val contacts: List<ContactCall>, val daily: List<Pair<String,Long>>)

    fun hasUsageAccess(): Boolean {
        val ops=context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        val mode=ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode==AppOpsManager.MODE_ALLOWED
    }

    fun report(period: String): Report {
        val end=System.currentTimeMillis()
        val cal=Calendar.getInstance().apply { timeInMillis=end; set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0) }
        val start=when(period){
            "Hôm nay" -> cal.timeInMillis
            "7 ngày" -> cal.apply { add(Calendar.DAY_OF_YEAR,-6) }.timeInMillis
            "30 ngày" -> cal.apply { add(Calendar.DAY_OF_YEAR,-29) }.timeInMillis
            else -> cal.timeInMillis
        }
        val usm=context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val stats=try { usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,start,end) ?: emptyList() } catch (_:Exception){ emptyList() }
        val appMap=linkedMapOf<String,Long>()
        stats.forEach { s -> appMap[s.packageName]=(appMap[s.packageName]?:0L)+s.totalTimeInForeground }
        val launches=hashMapOf<String,Int>();var unlocks=0;var night=0L
        try {
            val events=usm.queryEvents(start,end);val e=UsageEvents.Event();var foregroundPkg:String?=null;var foregroundAt=0L;var lastForegroundPackage:String?=null
            while(events.hasNextEvent()) {
                events.getNextEvent(e)
                when(e.eventType){
                    UsageEvents.Event.ACTIVITY_RESUMED -> { if(lastForegroundPackage!=e.packageName){launches[e.packageName]=(launches[e.packageName]?:0)+1;lastForegroundPackage=e.packageName}; if(foregroundPkg==null){foregroundPkg=e.packageName;foregroundAt=e.timeStamp} }
                    UsageEvents.Event.ACTIVITY_PAUSED -> {
                        if(foregroundPkg!=null && e.timeStamp>=foregroundAt) night += overlapNight(foregroundAt,e.timeStamp)
                        foregroundPkg=null;foregroundAt=0L
                    }
                    UsageEvents.Event.KEYGUARD_HIDDEN -> unlocks++
                }
            }
            if(foregroundPkg!=null && end>=foregroundAt) night+=overlapNight(foregroundAt,end)
        } catch (_:Exception) { }
        val pm=context.packageManager
        val apps=appMap.map { (pkg,ms)->
            val label=try{pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString()}catch(_:Exception){pkg}
            AppUsage(pkg,label,ms,launches[pkg]?:0)
        }.filter{it.millis>0}.sortedByDescending{it.millis}.take(30)
        val calls=readCalls(start,end)
        val contacts=calls.second.entries.map{ContactCall(it.key,it.value.first,it.value.second.first,it.value.second.second)}.sortedByDescending{it.seconds}.take(30)
        val daily=buildDaily(start,end)
        val totalUsage=appMap.values.sum()
        val dayStart=Calendar.getInstance().apply{timeInMillis=end;set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis
        try{SpamStore(context).saveUsageSnapshot(dayStart,totalUsage,night,unlocks,calls.first.incoming,calls.first.outgoing,calls.first.missed,calls.first.blocked,calls.first.totalSeconds)}catch(_:Exception){}
        return Report(start,end,totalUsage,night,unlocks,apps,calls.first,contacts,daily)
    }

    private fun overlapNight(from:Long,to:Long):Long {
        if(to<=from)return 0
        var total=0L;val c=Calendar.getInstance().apply{timeInMillis=from;set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
        while(c.timeInMillis<to){
            val day=c.timeInMillis
            val n1=Calendar.getInstance().apply{timeInMillis=day;set(Calendar.HOUR_OF_DAY,22)}.timeInMillis
            val n2=Calendar.getInstance().apply{timeInMillis=day;add(Calendar.DAY_OF_YEAR,1);set(Calendar.HOUR_OF_DAY,6)}.timeInMillis
            total+=maxOf(0L,minOf(to,n2)-maxOf(from,n1))
            c.add(Calendar.DAY_OF_YEAR,1)
        }
        return total
    }

    private fun readCalls(from:Long,to:Long):Pair<CallSummary,Map<String,Pair<String,Pair<Int,Long>>>> {
        if(context.checkSelfPermission(android.Manifest.permission.READ_CALL_LOG)!=PackageManager.PERMISSION_GRANTED) return CallSummary() to emptyMap()
        var incoming=0;var outgoing=0;var missed=0;var blocked=0;var total=0L;var connected=0
        val groups=linkedMapOf<String,Pair<String,Pair<Int,Long>>>()
        val projection=arrayOf(CallLog.Calls.NUMBER,CallLog.Calls.CACHED_NAME,CallLog.Calls.TYPE,CallLog.Calls.DATE,CallLog.Calls.DURATION)
        try {
            context.contentResolver.query(CallLog.Calls.CONTENT_URI,projection,"${CallLog.Calls.DATE}>=? AND ${CallLog.Calls.DATE}<=?", arrayOf(from.toString(),to.toString()),"${CallLog.Calls.DATE} DESC")?.use{c->
                val ni=c.getColumnIndexOrThrow(CallLog.Calls.NUMBER);val nn=c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME);val nt=c.getColumnIndexOrThrow(CallLog.Calls.TYPE);val nd=c.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                while(c.moveToNext()){
                    val number=c.getString(ni)?:"Không rõ";val cached=c.getString(nn)?.takeIf{it.isNotBlank()};val name=cached?:lookupContactName(number)?:number;val type=c.getInt(nt);val sec=c.getLong(nd).coerceAtLeast(0)
                    when(type){CallLog.Calls.INCOMING_TYPE->incoming++;CallLog.Calls.OUTGOING_TYPE->outgoing++;CallLog.Calls.MISSED_TYPE->missed++;CallLog.Calls.BLOCKED_TYPE->blocked++}
                    if(sec>0){total+=sec;connected++}
                    val old=groups[number];groups[number]=name to ((old?.second?.first?:0)+1 to (old?.second?.second?:0L)+sec)
                }
            }
        }catch(_:SecurityException){}
        return CallSummary(incoming,outgoing,missed,blocked,total,if(connected==0)0 else total/connected) to groups
    }

    private fun lookupContactName(number:String):String? {
        if(context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED)return null
        return try {
            val uri=android.net.Uri.withAppendedPath(android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI,android.net.Uri.encode(number))
            context.contentResolver.query(uri,arrayOf(android.provider.ContactsContract.PhoneLookup.DISPLAY_NAME),null,null,null)?.use{c->if(c.moveToFirst())c.getString(0) else null}
        }catch(_:Exception){null}
    }

    private fun buildDaily(start:Long,end:Long):List<Pair<String,Long>> {
        val usm=context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val result=mutableListOf<Pair<String,Long>>();val c=Calendar.getInstance().apply{timeInMillis=start}
        while(c.timeInMillis<=end){val a=c.timeInMillis;val b=Calendar.getInstance().apply{timeInMillis=a;add(Calendar.DAY_OF_YEAR,1)}.timeInMillis.coerceAtMost(end)
            val sum=try{(usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,a,b)?:emptyList()).sumOf{it.totalTimeInForeground}}catch(_:Exception){0L}
            result+=DateFormat.getDateInstance(DateFormat.SHORT).format(Date(a)) to sum;c.add(Calendar.DAY_OF_YEAR,1)
        };return result
    }

    companion object {
        fun duration(ms:Long):String { val m=(ms/60000);val h=m/60;return if(h>0)"${h}g ${m%60}p" else "${m}p" }
        fun duration(ms: Long, context: Context): String {
            val localized = VutaLocale.wrap(context)
            val minutes = ms / 60000
            val hours = minutes / 60
            return if (hours > 0) localized.getString(R.string.usage_duration_hours_minutes, hours, minutes % 60)
            else localized.getString(R.string.usage_duration_minutes, minutes)
        }
        fun csv(r:Report):String = csv(null, r)
        fun csv(context: Context?, r: Report):String {
            val localized = context?.let { VutaLocale.wrap(it) }
            fun label(id: Int, fallback: String) = localized?.getString(id) ?: fallback
            fun time(ms: Long) = if (context != null) duration(ms, context) else duration(ms)
            return buildString {
                append("\uFEFFVutaCallGuard 5.3.0 - ${label(R.string.usage_report_title, "Báo cáo thống kê")}\r\n")
                append("${label(R.string.usage_from, "Từ")};${Date(r.from)}\r\n${label(R.string.usage_to, "Đến")};${Date(r.to)}\r\n")
                append("${label(R.string.usage_total, "Tổng thời gian dùng")};${time(r.totalUsage)}\r\n${label(R.string.usage_night, "Thời gian ban đêm")};${time(r.nightUsage)}\r\n${label(R.string.usage_unlocks, "Số lần mở khóa")};${r.unlocks}\r\n")
                append("${label(R.string.usage_incoming, "Cuộc gọi đến")};${r.calls.incoming}\r\n${label(R.string.usage_outgoing, "Cuộc gọi đi")};${r.calls.outgoing}\r\n${label(R.string.usage_missed, "Cuộc gọi nhỡ")};${r.calls.missed}\r\n${label(R.string.usage_blocked, "Cuộc gọi bị chặn")};${r.calls.blocked}\r\n${label(R.string.usage_call_total_seconds, "Tổng thời gian gọi (giây)")};${r.calls.totalSeconds}\r\n${label(R.string.usage_call_average_seconds, "Thời lượng TB (giây)")};${r.calls.averageSeconds}\r\n\r\n")
                append("${label(R.string.usage_apps, "Ứng dụng")};${label(R.string.usage_time, "Thời gian")};${label(R.string.usage_launches, "Số lần mở")}\r\n")
                r.apps.forEach { append("${it.label.replace(";", ",")};${time(it.millis)};${it.launches}\r\n") }
                append("\r\n${label(R.string.usage_day, "Ngày")};${label(R.string.usage_daily_time, "Thời gian sử dụng")}\r\n")
                r.daily.forEach { append("${it.first};${time(it.second)}\r\n") }
                append("\r\n${label(R.string.usage_phone, "Số điện thoại")};${label(R.string.usage_name, "Tên")};${label(R.string.usage_call_count, "Số cuộc")};${label(R.string.usage_duration_seconds, "Thời lượng (giây)")}\r\n")
                r.contacts.forEach { append("${it.number};${it.name.replace(";", ",")};${it.count};${it.seconds}\r\n") }
            }
        }
    }
}
