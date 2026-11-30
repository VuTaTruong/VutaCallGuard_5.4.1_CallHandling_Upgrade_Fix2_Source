package vn.vuta.callguard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Phiên bản này không xử lý MMS. Receiver được khai báo để đáp ứng bộ lọc vai trò SMS,
// nhưng MMS được để ngoài phạm vi lọc; không tự ý xóa hay thay đổi nội dung MMS.
class IncomingMmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}
