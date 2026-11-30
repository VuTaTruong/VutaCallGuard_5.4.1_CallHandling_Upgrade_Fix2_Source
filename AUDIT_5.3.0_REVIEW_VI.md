# VutaCallGuard 5.3.0 — Rà soát tiếp UI, ngôn ngữ và theme

## Phạm vi đã kiểm tra
- `MainActivity.kt`: cơ chế `tx()`, cấu hình locale, lựa chọn Light/Dark, hồ sơ/avatar, các dialog và thông báo.
- `values/styles.xml`, `values-night/styles.xml`, `drawable/bg_dialog_surface.xml`, `drawable-night/bg_dialog_surface.xml`.
- `AndroidManifest.xml`, `app/build.gradle.kts`, `UsageAnalytics.kt`.

## Các điểm đã sửa trong gói rà soát này
1. `AppTheme` trong `values-night/styles.xml` được khai báo cùng parent MaterialComponents với theme sáng; bổ sung `colorSurface` và `colorOnSurface` tường minh cho cả hai chế độ.
2. Tên ứng dụng và nhãn Device Admin chuyển sang Android string resources; thêm `values-en/strings.xml` để các nhãn hệ thống này đổi theo locale.
3. Sửa tiêu đề CSV trong `UsageAnalytics.kt` còn ghi phiên bản 5.1.0 thành 5.3.0.

## Phát hiện còn tồn tại — chưa được xem là hoàn tất
1. `tx()` vẫn là map từ khóa, không phải hệ thống resource đầy đủ. Các chuỗi chỉ được dịch khi được gọi qua `tx()`/`label()`; nhiều `setTitle`, `setMessage`, nút, hint, Toast và nội dung động trong `MainActivity.kt` vẫn viết trực tiếp.
2. Có ít nhất các nhóm màn hình còn cần chuyển chuỗi sang resource: tìm kiếm toàn ứng dụng, bảo mật/PIN/sinh trắc học, sao lưu Google Drive, Family, lịch bảo vệ, lọc SMS, nhật ký, hộp thư, báo cáo và xác nhận xóa.
3. Một số nhãn tiếng Anh cũ ở các màn hình phụ chưa có bản dịch Việt tương ứng; các thông báo có nội dung động cần dùng string format resource thay vì nối chuỗi.
4. Màu chữ của nhiều `TextView` đã được cải thiện qua `primaryTextColor()`/`secondaryTextColor()` hoặc `label()`, nhưng vẫn còn chỗ dùng màu trực tiếp. Cần kiểm tra tương phản theo từng bề mặt và trạng thái disabled/selected; không thể kết luận đã chuẩn hóa toàn bộ chỉ từ static review.
5. `README.md` và một số changelog/status cũ vẫn mô tả phiên bản 5.1.x/5.2.0 vì là lịch sử dự án; cần phân biệt tài liệu lịch sử với thông tin phát hành hiện tại khi chuẩn bị release.

## Kiểm tra kỹ thuật
- `gradle-wrapper.jar` không có trong ZIP; môi trường rà soát không có Gradle/Android SDK.
- Vì vậy chưa chạy được `assembleDebug`, unit tests, lint hoặc kiểm thử thiết bị.
- Không được coi gói này là APK đã build hoặc bản phát hành đã nghiệm thu.

## Việc cần làm tiếp trước phát hành
1. Chuyển toàn bộ chuỗi UI sang `strings.xml` và `values-en/strings.xml`, bao gồm plural/format string.
2. Loại bỏ map `tx()` sau khi migration hoàn tất; kiểm tra không còn text literal trong UI.
3. Chuẩn hóa màu theo semantic tokens (surface/onSurface/secondary/error/outline) và kiểm thử Light/Dark, disabled, selected, dialog, input, list.
4. Build bằng JDK 17, Gradle 8.9, Android SDK 35; chạy unit tests/lint và cài thử trên ít nhất một thiết bị Android thật.
