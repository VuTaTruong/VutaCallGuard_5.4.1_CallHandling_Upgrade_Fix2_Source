# VutaCallGuard 5.1.0 — Android Studio / Kotlin

Bản mở rộng từ mã nguồn VutaCallGuard 4.0.1. Giữ nguyên `applicationId` / namespace `vn.vuta.callguard`, logo Vuta và database `vuta_callguard.db`.

## Chức năng hiện có
- Dashboard bảo vệ và thống kê số cuộc gọi/SMS bị lọc.
- Whitelist VIP được xét trước mọi quy tắc chặn.
- Công tắc riêng cho chặn số ngoài danh bạ (mặc định TẮT) và chặn số ẩn danh (mặc định TẮT).
- Blacklist và quy tắc chặn theo đầu số.
- Chọn từ chối cuộc gọi hoặc chỉ im lặng chuông.
- Thống kê nhật ký theo hôm nay / 7 ngày / 30 ngày / toàn bộ; xuất nhật ký CSV.
- SQLite schema version 2; giữ nguyên dữ liệu cũ và bổ sung bảng đầu số.

## Bổ sung 4.0.1
- **PIN:** PIN 4–12 chữ số; chỉ lưu verifier PBKDF2-HMAC-SHA256 với salt ngẫu nhiên, không lưu PIN gốc.
- **Sinh trắc học:** AndroidX BiometricPrompt, hỗ trợ BIOMETRIC_STRONG / DEVICE_CREDENTIAL tùy khả năng thiết bị.
- **Ngôn ngữ:** lựa chọn Việt/Anh được lưu. Bản dịch hiện áp dụng cho phần lớn nhãn dashboard; một số hộp thoại, thông báo và trạng thái chi tiết vẫn còn tiếng Việt, cần hoàn thiện trước khi phát hành song ngữ chính thức.
- **Giao diện:** Light / Dark / System qua AppCompat DayNight; bề mặt và văn bản dashboard tự điều chỉnh. Cần QA màu sắc một số điều khiển/hộp thoại trên thiết bị thực.
- **Backup/restore:** tệp `.vgb` dùng PBKDF2-HMAC-SHA256 (200.000 vòng) + AES-256-GCM; có mật khẩu riêng, xác thực tag, schema/giới hạn dữ liệu và restore trong transaction. Có thể chuyển giữa thiết bị nếu giữ đúng mật khẩu.
- **Lịch bảo vệ:** cấu hình giờ bắt đầu/kết thúc, kể cả khoảng qua nửa đêm. Chính sách thời gian được đánh giá khi có sự kiện sàng lọc cuộc gọi/SMS, không polling liên tục.
- **Nhật ký:** tìm theo số/lý do, lọc cuộc gọi/SMS và khoảng thời gian hôm nay / 7 ngày / 30 ngày / toàn bộ.

## Quyền và giới hạn Android
- Lọc cuộc gọi cần vai trò Call Screening được người dùng cấp.
- Lọc SMS cần đặt ứng dụng làm SMS mặc định; khả năng đọc/ghi SMS chịu chính sách Android và quyền tương ứng.
- Ứng dụng không tuyên bố dùng AI hoặc nguồn dữ liệu nhận diện spam từ xa.
- Chế độ lịch chỉ điều khiển trạng thái bảo vệ tự động theo thời gian; không thay đổi chế độ DND/Do Not Disturb của hệ điều hành.
- **Thông tin chủ sở hữu / liên hệ:** Trương Anh Vũ.
  - Điện thoại: `0918 369 468`
  - Email: `contact@truonganhvu.com`
  - Website: `https://truonganhvu.com`
  - Địa chỉ: NKS - Khu 106/7 Đặng Thị Thanh, Hóc Môn, TP. HCM.
- Logo Vuta hiện có và thương hiệu **VutaCallGuard** được giữ nguyên.

## Build
Mở thư mục dự án bằng Android Studio với JDK 17 và Android SDK Platform 35. Chạy Gradle Sync, sau đó Build > Build Bundle(s) / APK(s) > Build APK(s). APK debug dự kiến: `app/build/outputs/apk/debug/app-debug.apk`.

## Trạng thái xác minh
XML đã được kiểm tra cú pháp và Kotlin parser không báo lỗi cú pháp. Tuy nhiên mã nguồn **chưa được Gradle build, APK chưa được tạo và chưa được kiểm thử trên thiết bị** vì môi trường hiện tại không có Android SDK / Gradle toolchain. Cần build và kiểm thử thực tế, đặc biệt luồng PIN/sinh trắc học, backup sai mật khẩu, restore hỏng, lịch qua nửa đêm, Call Screening, SMS role và Light/Dark.

## Mở rộng Smart Call Control & Family
- Smart Call Control có 5 chế độ cuộc gọi đến; VIP và số khẩn cấp được ưu tiên. `Cảnh báo số lạ` ghi sự kiện vào nhật ký nhưng không chặn.
- Family mode có danh sách liên hệ được duyệt, cấu hình giới hạn phút/ngày, khung giờ nghỉ, dashboard và SOS mở trình quay số.
- PIN quản trị 4–6 chữ số, tự khóa khi ứng dụng rời foreground, giới hạn 5 lần sai (tạm khóa 30 giây) và mã khôi phục dùng một lần.
- Cuộc gọi đi không bị ứng dụng thông thường tự do chặn; thời gian dùng ứng dụng khác chưa được cưỡng chế trong bản này. Xem `CHANGELOG_4.0.1.md` để biết giới hạn triển khai.

## VutaCallGuard 4.2.0 – Smart Protection upgrade

This source update builds on the supplied 4.1.0 project and keeps the same application ID and existing SQLite database file.

### Added source modules
- `CallerIntelligence.kt`: explainable local caller risk heuristics. This is not a trained AI model, caller identity verification, or a network reputation service.
- `SmsScamAnalyzer.kt`: offline Vietnamese-first pattern analysis for OTP, money-transfer pressure, impersonation, APK prompts and URLs. It is a warning heuristic, not proof of fraud.
- `AntiTampering.kt`: point-in-time checks for Call Screening role, SMS role, Contacts permission, notifications, automatic protection and Admin PIN.
- `SmartAutomation.kt`: time-window rule evaluation integrated into the call policy path. It does not depend on a background worker to decide an incoming call.

### UI additions
- Security Center / Anti-Tampering status dialog.
- Caller Intelligence settings, with high-risk auto-block disabled by default.
- SMS Scam Detection warning settings; suspicious SMS remains in the inbox to avoid accidental message loss.
- Smart Automation schedule editor for restricting unknown callers during a selected time window.

### Data migration
- SQLite schema upgraded from version 2 to version 3.
- Adds `security_events` table without deleting existing `numbers`, `history` or `prefixes` data.
- Existing database file name `vuta_callguard.db` is unchanged.

### Important platform and product limitations
- The caller and SMS analysis in this increment is deterministic local rules, not machine-learning AI. No SMS body or phone number is uploaded to a server.
- Call Screening still requires the user to grant Android's Call Screening role.
- SMS delivery analysis requires this app to be the default SMS app. The existing SMS permission policy must be reviewed before Google Play release.
- Anti-Tampering is detection and notification only. An ordinary app cannot prevent uninstall or force the user to retain Android permissions.
- Smart Automation applies the selected time rule in the call policy. It does not enforce app usage limits or outgoing-call restrictions.

### Build and validation
- Version: `4.2.0` (`versionCode=420`), application ID remains `vn.vuta.callguard`.
- JDK target: 17; compile/target SDK remain 35; min SDK remains 29.
- The supplied archive did not contain `gradle-wrapper.jar`, and this build environment has no Android SDK / Gradle installation. A full Android Gradle build, APK/AAB generation and physical-device test have therefore NOT been completed here.
- Open the project in Android Studio, restore/regenerate the Gradle Wrapper, sync dependencies, then run `:app:assembleDebug` and the device test checklist before release.

## Version 5.0.0
See `UPGRADE_5.0.0_NOTES_VI.md` for new system call-log access, optional Device Admin screen locking, platform limitations, and build/test requirements.


## VutaCallGuard 5.0.2 – Call Log & Admin Security update
- Nhật ký cuộc gọi và cuộc gọi đến hiển thị riêng tối đa 50 mục mới nhất; tìm kiếm theo tên liên hệ, số điện thoại, ngày giờ, loại cuộc gọi và thời lượng.
- Đồng bộ hai tập dữ liệu độc lập: 50 cuộc gọi gần nhất và 50 cuộc gọi đến gần nhất; xử lý lỗi quyền/provider để tránh làm ứng dụng thoát khi truy vấn nhật ký.
- Chặn số ngoài danh bạ và chặn số ẩn danh yêu cầu xác thực quản trị PIN hoặc sinh trắc học mỗi lần bật/tắt.
- Bộ chọn liên hệ chặn có hộp thoại dạng thẻ, tìm kiếm theo tên/số, chọn nhiều và chặn toàn bộ.
- Các màn hình thay đổi thiết lập quản trị được đưa qua lớp xác thực quản trị hiện có.
- Version: 5.0.2 (`versionCode=502`); giữ nguyên applicationId, namespace và database hiện có.

### Xác minh bản 5.0.2
Mã nguồn đã được cập nhật và kiểm tra cấu trúc gói. Môi trường xử lý không có Android SDK/Gradle và gói nguồn không kèm `gradle-wrapper.jar`, vì vậy chưa thể xác nhận biên dịch APK hoặc kiểm thử trên thiết bị. Cần chạy `:app:assembleDebug`, `:app:testDebugUnitTest` và kiểm tra quyền READ_CALL_LOG / READ_CONTACTS, PIN và sinh trắc học trên thiết bị Android thực tế.

## Latest follow-up

See `CHANGELOG_5.3.0_NOTIFICATION_LOCALE_VI.md` and `AUDIT_5.3.0_NOTIFICATION_LOCALE_VI.md` for the notification-language follow-up. This source has not been built into an APK.

## 5.3.0 Locale Pass 2

This source snapshot includes a second localization pass for anti-tampering status, caller-risk explanations, incoming SMS risk explanations, and exported usage CSV labels. See `AUDIT_5.3.0_LOCALE_PASS2_VI.md` for static validation results and remaining limitations. No APK build is claimed for this snapshot.


## Call handling 5.4.1

The blocked-call handling screen now offers Reject, Silence, Smart Reject, VoIP integration, carrier forwarding, and reverse-handling audit modes. Smart Reject counts repeat attempts and posts a local alert. VoIP, carrier forwarding, and caller-side reverse announcements require external services; the app records these requests and clearly reports that they are not executed by Android CallScreeningService alone. See `CHANGELOG_5.4.1_CALL_HANDLING_VI.md`.
