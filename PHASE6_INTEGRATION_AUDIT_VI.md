# VutaCallGuard 5.2.0 – Giai đoạn 6: Kiểm kê & chuẩn hóa nhánh tích hợp

## Mục đích
Đây là baseline tích hợp được lấy từ source Phase 5 mới nhất. Chưa gọi là bản merge hoàn chỉnh/release; Phase 1 backup enhancements còn phải được ghép và kiểm tra.

## Xác nhận từ source
- Phase 2 SMS archive: có tìm kiếm, phân trang, đánh dấu quan trọng, lưu metadata risk, xóa bản sao archive; metadata được serialize/restore.
- Phase 3 call log: các màn hình nhật ký và cuộc gọi đến/đi; lọc/tìm kiếm; thao tác block/allow.
- Phase 4 Security Dashboard: có hàm dashboard và entry point trong MainActivity.
- Phase 5: hồ sơ hiển thị tên/số, chọn ảnh đại diện và lưu nội bộ; global search; xuất CSV/report có sẵn.
- DB schema hiện ở version 6, bảng sms_flags.

## Những phần Phase 1 chưa được hợp nhất vào baseline
- Backup history (30 bản ghi), restore preview và safety backup trước restore.
- Profile/avatar được đóng gói trong backup; tùy chọn include avatar.
- Restore profile/avatar.
- Backup/restore shared preferences whitelist theo Phase 1.
- Cảnh báo/history worker status từ Phase 1.

## Lưu ý profile/avatar
Baseline Phase 5 dùng preferences `vuta_profile` với `display_name`, `phone`, file `profile_avatar.jpg`. Phase 1 draft dùng `name`, `include_avatar`, `avatar_saved`, file `user_avatar.jpg`. Khi merge phải thống nhất schema/key/path, hỗ trợ migration đọc key cũ, tránh xóa/ghi đè avatar.

## Kiểm tra build
- ZIP nguồn đã được kiểm tra.
- Không tìm thấy Gradle executable, Gradle wrapper script hoặc wrapper JAR trong project; Android SDK không được xác nhận có sẵn.
- APK build và device tests: chưa chạy.

## Bước tiếp theo trong Phase 6
1. Merge các backup-history/preview/safety-backup methods từ Phase 1 vào MainActivity Phase 5, không thay thế phần SMS/call/dashboard/search.
2. Chuẩn hóa profile prefs và avatar file path; có migration.
3. Merge serialization preferences và profile/avatar vào manual + cloud backup.
4. Thêm restore transaction/rollback và kiểm tra dữ liệu; không khẳng định checksum/merge tổng quát nếu chưa implement.
5. Review schema migration, duplicate behavior, permission flows, Kotlin syntax và build.
