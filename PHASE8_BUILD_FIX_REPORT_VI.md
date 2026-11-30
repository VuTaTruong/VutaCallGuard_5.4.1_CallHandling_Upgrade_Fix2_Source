# VutaCallGuard 5.2.0 – Báo cáo sửa lỗi build đợt 1

## Nguồn đầu vào

`VutaCallGuard_5.2.0_Phase8_Release_Preflight_Source(1).zip` do người dùng tải lên. Các chỉnh sửa dưới đây được áp dụng trên source trong thư mục `VutaCallGuard_5.2.0_Phase6_Integration`.

## Lỗi đã xử lý theo log GitHub Actions

1. `CloudBackupWorker.kt`: đổi `doWork()` từ expression body sang block body; giữ luồng mã hóa AES-GCM, tạo tài liệu, ghi tệp, cập nhật trạng thái và trả `Result`.
2. `SpamStore.kt`: đổi tham số constructor `context` thành `private val context` để các hàm export/restore có thể truy cập SharedPreferences.
3. `MainActivity.kt`: bổ sung hàm `section()` và `action()` còn thiếu để dựng các mục giao diện đang được gọi trong `buildScreen()`.
4. `MainActivity.kt`: bổ sung `requestNeededPermissions()`; chỉ xin `READ_CONTACTS` và `POST_NOTIFICATIONS` (Android 13+). Không tự động xin quyền SMS hoặc nhật ký cuộc gọi khi mở ứng dụng; các quyền đó vẫn được yêu cầu từ màn hình chức năng tương ứng.
5. Thêm `.github/workflows/android-build.yml`: dùng JDK 17, Android SDK 35 và Gradle 8.9 để tương thích với Android Gradle Plugin 8.7.3 trong dự án; tạo artifact APK debug khi build thành công.

## Kiểm tra đã thực hiện trong môi trường chỉnh sửa

- Kiểm tra vị trí các hàm bị thiếu và thêm định nghĩa tương ứng.
- Kiểm tra source có các thay đổi nêu trên.
- Kiểm tra cấu trúc ZIP sau khi đóng gói.

## Chưa xác nhận

Môi trường hiện tại không có Android SDK/Gradle cài đặt phù hợp, vì vậy chưa chạy được `assembleDebug` tại đây. Cần push source lên GitHub và chạy workflow mới. Các lỗi Kotlin tiếp theo (nếu có) sẽ chỉ được xác định sau lần build đó. Chưa có APK được tạo hoặc nghiệm thu trên thiết bị.


## BuildFix2 – lỗi updatePage (26/11/2026)
- Đã chuyển khai báo hàm cục bộ `updatePage()` lên trước `applyFilters()` trong `MainActivity.kt`.
- Nguyên nhân: Kotlin không cho hàm cục bộ tham chiếu hàm cục bộ được khai báo phía sau trong cùng phạm vi.
- Chưa chạy được Gradle/Android SDK trong môi trường tạo ZIP; cần GitHub Actions xác nhận biên dịch.
