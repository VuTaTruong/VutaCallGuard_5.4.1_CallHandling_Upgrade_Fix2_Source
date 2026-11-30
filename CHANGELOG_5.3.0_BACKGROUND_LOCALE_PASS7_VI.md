# VutaCallGuard 5.3.0 — Background Locale Pass 7

- Rà soát `IncomingSmsReceiver`, `SpamCallScreeningService`, `CloudBackupWorker`, `UsageLimitWorker`, `IncomingMmsReceiver` và `RespondViaMessageService`.
- Xác nhận thông báo SMS và giới hạn sử dụng đã lấy chuỗi từ tài nguyên qua `VutaLocale.wrap`; không cần thay đổi phần này.
- Bản địa hóa lý do Caller Intelligence trong lịch sử cuộc gọi (LOW/MEDIUM/HIGH/CRITICAL), vẫn giữ nguyên chuỗi đã lưu và chỉ chuyển đổi khi render.
- Không thay đổi chính sách chặn/cho phép cuộc gọi, SMS, quyền, lịch chạy worker, dữ liệu backup hoặc schema cơ sở dữ liệu.
