# VutaCallGuard 4.0.1 — Security & personalization update

This update extends the supplied VutaCallGuard 4.0.0 Android Studio project. It retains the application ID `vn.vuta.callguard`, the SQLite database name `vuta_callguard.db`, and the existing VutaCallGuard logo/assets.

## Added

1. **App PIN and biometric authentication**
   - 4–12 digit PIN setup and change.
   - PIN is never stored as plaintext. A random salt and PBKDF2-HMAC-SHA256 derived verifier (150,000 iterations) are stored instead.
   - BiometricPrompt supports strong biometrics and device credential where the device supports them.

2. **Vietnamese / English language preference**
   - Language choice is persisted and applied to the main dashboard labels.
   - Some detailed dialogs and system-generated messages remain Vietnamese and need a full string-resource localization pass.

3. **Light / Dark / System theme**
   - Theme preference is persisted using AppCompat DayNight.
   - Main dashboard cards, surfaces, and text adapt to night mode. Some individual dialog/control colors may still need device-level visual QA.

4. **Encrypted backup and restore**
   - Backup is portable between installations when the same backup password is supplied.
   - PBKDF2-HMAC-SHA256 (200,000 iterations) derives an AES-256 key; AES-GCM authenticates and encrypts the backup.
   - Restore checks the file header, GCM authentication tag, schema version, collection limits, and record fields before replacing the database in a transaction.
   - The user must remember the backup password; it is not recoverable by the app.

5. **Protection schedule / night profile**
   - Configurable daily start/end window.
   - Firewall policy evaluates the time window at call/SMS screening time; it does not poll every minute or create a battery-draining repeating alarm.
   - Outside the configured window, automatic filtering is inactive; VIP allowlist remains the first policy check.

6. **Advanced history search and filters**
   - Search phone number or reason.
   - Filter calls, SMS, all records, and recent time ranges (today, 7 days, 30 days, all time).
   - Results are capped for display to keep the dialog responsive.

## Build and verification status

- Project metadata updated to `versionCode 401`, `versionName 4.0.1`.
- Added AndroidX Biometric dependency.
- Existing database schema upgrade path retained; new backup restore uses a database transaction.
- APK was **not built or device-tested** in this environment because Android SDK / Gradle build tooling is unavailable here. Open the project in Android Studio, sync Gradle, build, and test on Android 10+ before release.

## Important release QA

- Verify biometric prompt behavior on devices with and without strong biometrics.
- Test PIN lock, failed PIN, app process recreation, and accessibility.
- Test encrypted backup with correct and incorrect passwords, corrupted files, and cross-install restore.
- Test scheduled windows spanning midnight and confirm the master protection switch behavior.
- Review English translations for all dialogs and test Light/Dark mode on multiple Android versions.
- Verify CallScreeningService and SMS role behavior under Play policy and Android role restrictions.


## Owner and contact details
- Preserved the existing VutaCallGuard brand and logo assets.
- Added the complete owner identity and contact details to the in-app developer information panel: Trương Anh Vũ, `0918 369 468`, `contact@truonganhvu.com`, `https://truonganhvu.com`, and NKS - Khu 106/7 Đặng Thị Thanh, Hóc Môn, TP. HCM.
- Phone and email entries open the device dialer and email composer respectively.


### Giao diện biểu tượng
- Thay các ký tự biểu tượng trong thẻ chức năng bằng bộ vector drawable riêng, nền trong suốt.
- Đồng bộ phong cách xanh dương/xanh ngọc, giữ nguyên bố cục, nội dung và hành vi các chức năng.

## Tích hợp mở rộng Smart Call Control & Family (bản source cập nhật)
- Thêm `Smart Call Control` với 5 chế độ: Cho phép tất cả, Cảnh báo số lạ (ghi nhật ký, không chặn), Chặn số spam, Chỉ số được duyệt và Chặn số ngoài danh bạ.
- Ưu tiên số khẩn cấp và danh sách VIP; bổ sung danh sách liên hệ Family được phụ huynh duyệt.
- Thêm màn hình cấu hình `VutaCallGuard Family`: bật/tắt Family, danh sách liên hệ được duyệt, giới hạn phút/ngày và khung giờ nghỉ.
- Thêm Family Dashboard và thao tác SOS mở trình quay số cho liên hệ khẩn cấp đầu tiên đã cấu hình.
- PIN quản trị giới hạn 4–6 chữ số; tự khóa quyền quản trị khi Activity rời foreground; 5 lần sai tạm khóa 30 giây; mã khôi phục một lần 10 chữ số.
- Các màn hình thay đổi quy tắc, danh sách, lịch và Family yêu cầu xác thực PIN khi PIN đã được thiết lập.

### Giới hạn triển khai cần biết
- Android CallScreeningService được dùng để lọc cuộc gọi đến. Ứng dụng thông thường không thể tự do chặn mọi cuộc gọi đi; mục gọi đi hiện giải thích giới hạn nền tảng, chưa cưỡng chế.
- Cảnh báo số lạ hiện được ghi vào nhật ký cuộc gọi; chưa có thông báo nổi tức thời.
- Giới hạn thời gian và giờ nghỉ Family hiện là cấu hình/dashboard, chưa cưỡng chế thời gian dùng các ứng dụng khác. Muốn cưỡng chế cần quyền/cơ chế quản trị thiết bị phù hợp.
- SOS dùng ACTION_DIAL, người dùng xác nhận gọi trên trình quay số; không tự gọi âm thầm.
- Khôi phục PIN cần mã khôi phục được phụ huynh tạo và cất giữ an toàn. Không có cơ chế khôi phục từ xa.


## 4.2.0 – Smart Protection

- Added local explainable caller risk heuristics and optional high-risk call blocking (disabled by default).
- Added Vietnamese-first SMS scam pattern analysis and URL extraction; warning is the default behavior.
- Suspicious SMS remains in the inbox; the notification warns the user without silently discarding message content.
- Added point-in-time Anti-Tampering checks and Security Center UI.
- Added Smart Automation time-window rules for unknown callers.
- Added `security_events` SQLite table through a non-destructive schema v2 → v3 migration.
- Preserved application ID, database filename and existing v4.1.0 data tables.
- Full Android build and device tests remain pending because this environment does not include Android SDK or Gradle Wrapper JAR.


## Giao diện logo — cập nhật bo góc
- Bo tròn bốn góc nền logo ở màn hình chính, thêm viền xanh dương mảnh và nền sáng đồng bộ giao diện.
- Giữ nguyên biểu tượng VutaCallGuard, chỉ xử lý góc ảnh và khung hiển thị.
