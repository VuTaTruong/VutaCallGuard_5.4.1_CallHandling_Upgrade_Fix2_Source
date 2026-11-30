package vn.vuta.callguard

import android.app.Service
import android.content.Intent
import android.os.IBinder

// Điểm tích hợp bắt buộc của một số thiết bị khi ứng dụng giữ vai trò SMS.
// Không gửi SMS tự động; thao tác gửi được thực hiện qua ứng dụng soạn tin.
class RespondViaMessageService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
