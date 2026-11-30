# VutaCallGuard 5.2.0 – Giai đoạn 7: Rà soát chất lượng source

Ngày rà soát: 26/11/2026
Nguồn: ZIP `VutaCallGuard_5.2.0_Phase6_Integration_Audit_Source(1).zip` do người dùng cung cấp.

## 1. Phạm vi đã kiểm tra
- Kiểm tra cấu trúc ZIP và các tệp Gradle/Manifest.
- Đọc trực tiếp `MainActivity.kt`, `SpamStore.kt`, `AndroidManifest.xml`, cấu hình Gradle và ghi chú Phase 6.
- Đối chiếu các chức năng Backup/Restore, hồ sơ/avatar, SMS archive, call log và trạng thái build.
- Kiểm tra sự hiện diện của TODO/FIXME/NotImplementedError trong source Java/Kotlin.

## 2. Kết quả kiểm tra

### Q7-01 – Restore chưa có safety backup trước khi ghi đè (Cao)
`MainActivity.readBackup()` giải mã và hiển thị hộp thoại xác nhận, sau đó gọi trực tiếp `store.restoreJson(root)`. Không thấy bước tạo bản sao dữ liệu hiện tại trước khi restore.

### Q7-02 – Restore chưa bao gồm hồ sơ/avatar (Cao)
`SpamStore.exportJson()` chỉ đưa vào danh sách SharedPreferences: `protection`, `vuta_schedule`, `vuta_automation`, `vuta_family`, `vuta_ui`, `vuta_sms_filter`, `vuta_archive_clear`. Không có `vuta_profile`; tệp `profile_avatar.jpg` cũng không được đóng gói. Vì vậy tên, số điện thoại hồ sơ và avatar không được backup/restore theo implementation hiện tại.

### Q7-03 – SharedPreferences được ghi trước khi SQLite transaction commit (Cao)
Trong `SpamStore.restoreJson()`, các SharedPreferences được cập nhật bằng `Editor.apply()` trước `db.setTransactionSuccessful()`. Nếu phần transaction DB gặp lỗi sau khi preferences đã được cập nhật, SQLite có thể rollback trong khi preferences đã đổi, dẫn tới trạng thái không đồng bộ. Cần tách/điều phối restore theo quy trình có rollback hoặc lưu snapshot preferences trước khi áp dụng.

### Q7-04 – Preview restore chưa có (Trung bình)
UI chỉ thông báo tệp đã giải mã và cấu trúc hợp lệ; chưa hiển thị số lượng số chặn/cho phép, nhật ký, SMS, cuộc gọi và thời điểm backup trước khi người dùng xác nhận.

### Q7-05 – Lịch sử nhiều phiên bản backup chưa có (Trung bình)
Trong source được kiểm tra chưa thấy kho lịch sử backup 30 phiên bản hoặc cơ chế quản lý/xóa phiên bản cũ theo chính sách.

### Q7-06 – Metadata phát hành chưa chuyển sang 5.2.0 (Trung bình)
`app/build.gradle.kts` hiện vẫn khai báo `versionCode = 513`, `versionName = "5.1.3"`. Chưa thay đổi thành 5.2.0 vì đây chưa phải bản release đã nghiệm thu.

### Q7-07 – Build chưa thể xác minh (Chặn nghiệm thu)
Có `gradle/wrapper/gradle-wrapper.properties`, nhưng thiếu `gradlew`, `gradlew.bat` và `gradle-wrapper.jar`; không tìm thấy Gradle executable trong môi trường rà soát. Chưa xác nhận Android SDK. Do đó chưa thể chạy compile/test hoặc xác nhận APK.

### Q7-08 – Chưa có kiểm thử thiết bị (Chặn nghiệm thu)
Không có bằng chứng kiểm thử trên thiết bị Android thật cho luồng cấp quyền, SMS receiver, CallScreeningService, PIN/sinh trắc học và backup/restore.

## 3. Các phần source xác nhận có mặt
- SMS archive: bảng `saved_sms`, `sms_flags`, tìm kiếm/phân trang/đánh dấu quan trọng và metadata risk trong backup JSON.
- Call archive: bảng `saved_calls` và hàm lưu/truy xuất dữ liệu cuộc gọi.
- Dashboard/analytics và global search có entry point trong `MainActivity.kt`.
- Hồ sơ dùng SharedPreferences `vuta_profile` với `display_name`, `phone`; avatar lưu nội bộ ở `profile_avatar.jpg`.
- Database hiện ở version 6; có migration tạo bảng `sms_flags` khi nâng từ version cũ.

## 4. Đề xuất xử lý theo thứ tự
1. Thiết kế safety backup trước Restore, kiểm tra tệp backup có thể giải mã/đọc được trước khi cho phép thay thế dữ liệu.
2. Làm Restore preview với metadata và số lượng từng nhóm dữ liệu.
3. Tích hợp `vuta_profile` và avatar vào định dạng backup; hỗ trợ tệp cũ không có profile/avatar.
4. Sửa quy trình restore để SQLite và SharedPreferences không rơi vào trạng thái lệch nhau khi lỗi; có snapshot/rollback rõ ràng.
5. Thêm lịch sử backup, giới hạn số phiên bản và cảnh báo lỗi.
6. Khôi phục Gradle Wrapper đầy đủ, xác nhận Android SDK, chạy compile/test; sau đó kiểm thử thiết bị.
7. Chỉ cập nhật versionCode/versionName 5.2.0 sau khi xác nhận quy trình phát hành.

## 5. Giới hạn và kết luận
Đây là rà soát source tĩnh, không phải kiểm thử runtime. Chưa sửa code chức năng trong gói này vì môi trường hiện không có Gradle/Android SDK được xác nhận để kiểm tra thay đổi Kotlin. ZIP nguồn đầu vào qua kiểm tra cấu trúc và không có lỗi nén. Giai đoạn 7 CHƯA hoàn thành; các mục Q7-01 đến Q7-08 cần được xử lý/xác minh trước nghiệm thu.
