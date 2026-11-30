# VutaCallGuard 5.4.1 — Nâng cấp xử lý cuộc gọi

- Giữ hai chế độ cơ bản: **Từ chối** và **Im lặng**.
- Bổ sung **Từ chối thông minh**: từ chối cuộc gọi bị chặn, đếm số lần gọi theo số điện thoại, ghi nhật ký và phát thông báo trên thiết bị.
- Bổ sung các lựa chọn **VoIP**, **Chuyển tiếp A → B** và **Chuyển ngược về A** ở phần cấu hình. Ứng dụng ghi nhận nhật ký và thông báo rõ điều kiện tích hợp.
- Ghi nhật ký số gọi, thời điểm, phương thức và số lần gọi.
- Tăng versionCode lên 541, versionName lên 5.4.1.

## Giới hạn nền tảng

Android `CallScreeningService` có thể từ chối hoặc im lặng cuộc gọi, nhưng không thể tự kết nối cuộc gọi SIM sang số khác, thực hiện cuộc gọi VoIP, hoặc phát lời thông báo vào luồng âm thanh của người gọi. Chuyển tiếp SIM cần dịch vụ/cấu hình của nhà mạng; VoIP và thông báo nghe được ở phía người gọi cần máy chủ VoIP/tổng đài. Vì vậy các lựa chọn này hiện là chế độ ghi nhận và thông báo trên thiết bị, không giả lập chuyển tiếp thành công.

## Kiểm thử

Chưa chạy được Gradle build trong môi trường tạo gói vì dự án không có `gradlew` và môi trường hiện tại không có lệnh `gradle`. Cần build lại bằng Android Studio/Gradle có cài Android SDK trước khi phát hành APK.
