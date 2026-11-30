package vn.vuta.callguard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class IncomingSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isEmpty()) return

        val sender = messages.firstOrNull()?.originatingAddress
        val body = messages.joinToString(separator = "") { it.messageBody ?: "" }
        val analysis = SmsScamAnalyzer.analyze(body, context)
        val store = SpamStore(context)
        if (analysis.score >= 30) {
            store.addSecurityEvent("SMS_SCAM_SIGNAL", analysis.level, "LOCAL_RULE_ENGINE", "WARN")
        }
        val timestamp = messages.first().timestampMillis
        // Lưu bản sao riêng trong VutaCallGuard; không ghi/xóa/chỉnh sửa SMS của ứng dụng mặc định.
        val copyKey = "IN:${timestamp}:${sender.orEmpty()}:${body.hashCode()}"
        store.saveSms(copyKey, sender ?: "", body, "IN", timestamp)
        store.setSmsRisk(copyKey, analysis.score, analysis.level, analysis.reasons.joinToString(" • "))
        val smsFilter = SpamPolicy.shouldFilterSms(context, sender, body)
        if (smsFilter.first) {
            store.addHistory(sender, "SMS", smsFilter.second)
            store.addSecurityEvent("SMS_FILTERED", "INFO", sender ?: "Ẩn danh", smsFilter.second)
            store.setSmsRisk(copyKey, analysis.score, analysis.level, smsFilter.second)
            return // Chỉ lọc trong VutaCallGuard; không thể chặn provider của app SMS chính nếu không là SMS mặc định.
        }
        notifyNewSms(context, sender ?: "Tin nhắn mới", body, analysis.level, analysis.score)
    }

    private fun notifyNewSms(context: Context, sender: String, body: String, riskLevel: String, riskScore: Int) {
        val channelId = "incoming_sms"
        val localized = VutaLocale.wrap(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, localized.getString(R.string.notification_incoming_sms_channel), NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.sym_action_email)
            .setContentTitle(if (riskScore >= 30) localized.getString(R.string.notification_sms_risk_title, riskLevel, sender) else sender)
            .setContentText(if (riskScore >= 30) localized.getString(R.string.notification_sms_risk_short, riskScore) else body.take(120))
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (riskScore >= 30) localized.getString(R.string.notification_sms_risk_big, riskScore) else body))
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        } catch (_: SecurityException) {
            // Android 13+: thông báo có thể bị tắt nếu người dùng chưa cấp quyền.
        }
    }
}
