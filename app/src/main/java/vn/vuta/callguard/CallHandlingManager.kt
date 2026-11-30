package vn.vuta.callguard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.security.MessageDigest

/** Local audit and notification support for blocked-call handling. */
object CallHandlingManager {
    data class Result(val attempts: Int, val message: String)

    fun recordBlockedCall(context: Context, number: String?, mode: String, reason: String, risk: Int): Result {
        val safeNumber = number?.takeIf { it.isNotBlank() } ?: "Không xác định"
        val prefs = context.getSharedPreferences("vuta_call_attempts", Context.MODE_PRIVATE)
        val key = "n_" + MessageDigest.getInstance("SHA-256").digest(safeNumber.toByteArray())
            .take(12).joinToString("") { "%02x".format(it) }
        val attempts = prefs.getInt(key, 0) + 1
        prefs.edit().putInt(key, attempts).putLong(key + "_last", System.currentTimeMillis()).apply()
        val modeLabel = when (mode) {
            "SMART_REJECT" -> "TỪ CHỐI THÔNG MINH"
            "VOIP" -> "VOIP (CHƯA KẾT NỐI HỆ THỐNG)"
            "FORWARD" -> "CHUYỂN TIẾP (CẦN NHÀ MẠNG)"
            "REVERSE" -> "CHUYỂN NGƯỢC (GHI NHẬT KÝ)"
            "SILENCE" -> "IM LẶNG"
            else -> "TỪ CHỐI"
        }
        val forwardTarget = if (mode == "FORWARD") context.getSharedPreferences(SpamPolicy.PREFS, Context.MODE_PRIVATE)
            .getString("forward_number_b", null)?.takeIf { it.isNotBlank() } else null
        val detail = "$modeLabel" + (forwardTarget?.let { " → B: $it" } ?: "") + " • lần gọi bị chặn: $attempts • Risk $risk/100 • $reason"
        SpamStore(context).addHistory(safeNumber, "CUỘC GỌI", detail)
        SpamStore(context).addSecurityEvent("BLOCKED_CALL_HANDLING", "RISK_$risk", safeNumber, "$modeLabel; attempt=$attempts")
        val message = when (mode) {
            "SMART_REJECT" -> "Đã từ chối cuộc gọi và ghi nhận lần gọi thứ $attempts."
            "VOIP" -> "Đã ghi nhận yêu cầu VoIP. Cần cấu hình máy chủ/tài khoản VoIP; cuộc gọi SIM vẫn bị từ chối."
            "FORWARD" -> if (forwardTarget != null) "Đã lưu số B: $forwardTarget. Cần đăng ký chuyển tiếp với nhà mạng; ứng dụng chưa chuyển cuộc gọi SIM tự động và không gửi SMS." else "Chưa cấu hình số B. Cần nhập số B và đăng ký chuyển tiếp với nhà mạng."
            "REVERSE" -> "Đã ghi nhận yêu cầu chuyển ngược. Chưa thể phát thông báo vào cuộc gọi của A nếu không có VoIP/tổng đài."
            else -> "Đã xử lý cuộc gọi bị chặn."
        }
        return Result(attempts, message)
    }

    fun notifyBlockedCall(context: Context, number: String?, mode: String, attempts: Int, message: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "blocked_call_alerts"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(channelId) == null) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Cảnh báo cuộc gọi bị chặn", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Thông báo về các cuộc gọi bị chặn và số lần gọi lại"
                enableVibration(true)
            })
        }
        val title = when (mode) {
            "SMART_REJECT" -> "Cảnh báo: số gọi lại nhiều lần"
            "VOIP" -> "Yêu cầu xử lý VoIP"
            "FORWARD" -> "Yêu cầu chuyển tiếp cuộc gọi"
            else -> "Yêu cầu chuyển ngược cuộc gọi"
        }
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_call)
            .setContentTitle(title)
            .setContentText("${number ?: "Số ẩn danh"} • lần $attempts")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify((number ?: "unknown").hashCode(), notification) }
        catch (_: SecurityException) { /* Android 13+: notification permission may not have been granted. */ }
    }
}
