# VutaCallGuard 5.3.0 – Rà soát song ngữ lượt 2

## Phạm vi đã chỉnh

1. `AntiTampering.snapshot()` không còn trả về nhãn/trạng thái cố định bằng tiếng Việt. Tên mục và chi tiết quyền được lấy từ `VutaLocale.wrap(context)` và tài nguyên `strings.xml`.
2. `CallerIntelligence.evaluate()` dùng tài nguyên theo ngôn ngữ đã chọn cho các lý do đánh giá rủi ro số gọi (số ẩn, số khẩn cấp, liên hệ ưu tiên, danh sách chặn, quy tắc đầu số, định dạng bất thường và không có tín hiệu rủi ro).
3. `SmsScamAnalyzer.analyze()` nhận thêm `Context?` tùy chọn. Luồng SMS đến truyền context để các lý do phát hiện dấu hiệu OTP, chuyển tiền, xác minh tài khoản, nhận thưởng, giả danh cơ quan, APK và URL hiển thị theo ngôn ngữ ứng dụng. Chữ ký có tham số mặc định nên các unit test/caller cũ gọi `analyze(body)` vẫn tương thích.
4. Xuất báo cáo CSV thống kê có overload nhận `Context`, dùng tài nguyên song ngữ cho tiêu đề/cột và đơn vị thời lượng. Giữ overload cũ `csv(report)` để tương thích mã gọi hiện có.
5. Bổ sung cùng bộ khóa vào `values/strings.xml` và `values-en/strings.xml`.

## Kiểm tra tĩnh

- Tất cả XML trong `app/src/main/res`: parse thành công.
- Resource key parity: 66 khóa tiếng Việt và 66 khóa tiếng Anh; không thiếu khóa ở hai chiều.
- Không có giá trị resource rỗng trong hai tệp strings.
- 56 resource ID được tham chiếu từ các tệp Kotlin chỉnh sửa đều tồn tại.
- Unit test SMS hiện có vẫn gọi được `SmsScamAnalyzer.analyze(body)` nhờ tham số context mặc định.

## Giới hạn / việc còn lại

- Chưa chạy `assembleDebug` hoặc unit test vì môi trường không có Android SDK/Gradle CLI; source archive cũng không chứa `gradlew` và `gradle-wrapper.jar`.
- Chưa chạy UI/instrumentation test trên thiết bị Android thật.
- Engine phân tích SMS vẫn là bộ quy tắc Vietnamese-first; thay đổi lượt này chỉ bản địa hóa phần giải thích, không mở rộng nhận diện mẫu lừa đảo tiếng Anh.
- `MainActivity.tx()` vẫn còn cơ chế map nội tuyến và một số chuỗi giao diện có thể chưa được chuyển hoàn toàn sang Android resources. Đây vẫn là hạng mục lớn cần làm tiếp.
- Một số chuỗi lưu lịch sử cũ trong cơ sở dữ liệu giữ nguyên ngôn ngữ tại thời điểm ghi; bản vá không tự sửa dữ liệu lịch sử của người dùng.

## Trạng thái

Đây là bản source đã cập nhật và kiểm tra tĩnh, không phải APK đã build hoặc bản phát hành production.
