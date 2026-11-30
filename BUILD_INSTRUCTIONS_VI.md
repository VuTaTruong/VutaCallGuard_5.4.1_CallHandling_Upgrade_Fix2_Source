# Hướng dẫn build VutaCallGuard 4.3.0

## Môi trường
- Android Studio phiên bản hỗ trợ Android Gradle Plugin 8.7.3
- JDK 17
- Android SDK Platform 35 và Build Tools tương thích
- Gradle 8.9

## Khôi phục Gradle Wrapper
Gói source gốc không có `gradle-wrapper.jar`. Trên máy đã cài Gradle 8.9, mở terminal tại thư mục dự án và chạy:

```bash
gradle wrapper --gradle-version 8.9 --distribution-type bin
```

Lệnh trên tạo `gradlew`, `gradlew.bat` và `gradle/wrapper/gradle-wrapper.jar`. Sau đó mở dự án bằng Android Studio hoặc chạy:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Trên Windows dùng `gradlew.bat` thay cho `./gradlew`.

## Nâng cấp từ 4.1.0
1. Cài đè APK có cùng applicationId và chữ ký ký tương thích.
2. Không gỡ cài đặt trước khi nâng cấp, vì gỡ ứng dụng có thể xóa dữ liệu cục bộ.
3. Khi mở 4.2.0, SQLiteOpenHelper tự chạy migration schema 2 → 3 và tạo bảng `security_events`; các bảng hiện có được giữ nguyên.
4. Trước khi phát hành rộng, hãy thử trên bản sao thiết bị và backup dữ liệu 4.1.0.

## Kiểm thử bắt buộc
- `:app:assembleDebug` và `:app:testDebugUnitTest`.
- Call Screening role trên thiết bị thật.
- SMS Role và SMS_DELIVER trên thiết bị thật; kiểm tra chính sách Google Play nếu phát hành qua Play Store.
- Quyền Contacts bị từ chối phải hoạt động theo nguyên tắc fail-open, không tự coi mọi số là số lạ.
- Test Smart Automation qua nửa đêm, VIP và số khẩn cấp.
- Test migration từ database 4.1.0 thật và xác nhận VIP/blacklist/history còn nguyên.

## Giới hạn tính năng 4.2.0
Caller Intelligence và SMS Scam Detection hiện là heuristic cục bộ, không phải mô hình AI huấn luyện. Anti-Tampering chỉ kiểm tra và cảnh báo. Smart Automation áp dụng quy tắc thời gian cho cuộc gọi đến; không cưỡng chế giới hạn sử dụng ứng dụng hoặc cuộc gọi đi.


## Ghi chú nâng cấp 4.3.0
Xem `UPGRADE_4.3.0_NOTES_VI.md` để biết phạm vi đã triển khai và các giới hạn Android đối với ghi âm cuộc gọi, Call Log hệ thống, khóa thiết bị và khóa ứng dụng khác.


## VutaCallGuard 5.1.0 — Thống kê sử dụng
- Cần bật **Cài đặt Android → Quyền truy cập đặc biệt → Truy cập dữ liệu sử dụng → VutaCallGuard** để xem thời gian dùng từng ứng dụng, số lần vào ứng dụng và sự kiện mở khóa.
- Cần cấp quyền **Nhật ký cuộc gọi** để thống kê cuộc gọi và thời lượng.
- Cảnh báo quá thời gian dùng cần bật quyền Usage Access và quyền thông báo; ngưỡng được kiểm tra định kỳ bằng WorkManager.
- Xuất Excel ở định dạng CSV UTF-8 có BOM, tương thích Excel; PDF được tạo bằng Android PdfDocument.
- Migration SQLite 4 → 5 chỉ thêm bảng `usage_daily`, không xóa bảng/dữ liệu cũ.
- Sau khi cấp quyền Usage Access, quay lại ứng dụng và mở lại mục **Thống kê sử dụng**.
- Kiểm tra trên thiết bị thật vì nhà sản xuất Android có thể giới hạn/điều chỉnh UsageStats và sự kiện Keyguard.
