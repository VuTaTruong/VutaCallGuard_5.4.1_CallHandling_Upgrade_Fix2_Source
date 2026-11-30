# VutaCallGuard 5.3.0 – Locale Pass 3

## Phạm vi thay đổi

1. Chuyển toàn bộ 5 bảng dịch nội tuyến cũ trong `MainActivity.tx()` sang `app/src/main/res/values/strings.xml` và `values-en/strings.xml`.
   - 431 khóa nguồn từ các bảng dịch cũ được chuyển sang tài nguyên Android.
   - Giữ nguyên thứ tự ưu tiên dịch cũ; đối chiếu tự động cho kết quả 0 sai khác.
   - `tx()` hiện tra cứu tài nguyên theo khóa băm SHA-256 ổn định, có cache theo chuỗi và giữ nguyên văn bản làm fallback nếu chưa có bản dịch.
   - Không còn các `mapOf()` dịch nội tuyến cũ trong `MainActivity.kt`.
2. Bổ sung tài nguyên cho các câu có tham số động như tiêu đề báo cáo, phân trang, số lượng danh bạ, kết quả chặn/bỏ chặn, thông báo lỗi sao lưu và xác thực.
3. Chuẩn hóa thêm các màn hình thông tin trạng thái:
   - Trạng thái bảo vệ chính và quyền SMS/cuộc gọi/danh bạ.
   - Security Dashboard.
   - Family Dashboard.
   - Trạng thái sao lưu Drive và các lựa chọn bảo mật/sao lưu.
4. Chuyển nội dung báo cáo sử dụng và PDF sang tài nguyên ngôn ngữ; đơn vị thời lượng giờ/phút dùng bản dịch theo ngôn ngữ đã chọn thay cho hậu tố tiếng Việt `g/p`.
5. Bổ sung cache cho `tx()` để tránh băm SHA-256 và tra cứu resource lặp lại cho cùng một nhãn.

## Kiểm tra đã chạy

- 29 tệp XML trong `app/src/main/res`: parse thành công.
- `values/strings.xml`: 696 khóa; `values-en/strings.xml`: 696 khóa; không lệch khóa.
- Không có resource string rỗng.
- 162 tham chiếu `R.string` trong Kotlin: không có tham chiếu thiếu.
- Đối chiếu placeholder định dạng `%s/%d/%i/%f` giữa hai ngôn ngữ: không có sai khác.
- 210/210 chuỗi literal gọi `tx()` có tài nguyên song ngữ.
- 22/24 chuỗi literal đưa vào `label()` có tài nguyên; 2 mục còn lại là chuỗi rỗng và ký tự điều hướng `›`, không cần dịch.
- Đối chiếu các bảng dịch cũ với tài nguyên mới: 0 sai khác.
- Chạy Kotlin compiler parser trên `MainActivity.kt` và `UsageAnalytics.kt`: không xuất hiện chẩn đoán cú pháp kiểu `expecting` / `unexpected tokens`. Compiler không thể type-check hoàn chỉnh vì thiếu Android/AndroidX classpath.

## Giới hạn chưa xác nhận

- Chưa build APK, chưa chạy unit test Android/Gradle và chưa kiểm thử trên thiết bị thật.
- Gói source không có `gradlew` và `gradle-wrapper.jar`; môi trường cũng không có Gradle CLI hoặc Android SDK.
- Một số nội dung động còn phụ thuộc dữ liệu lịch sử đã lưu, thông báo lỗi hệ thống, hoặc chuỗi ở service/worker chưa được chuyển hoàn toàn sang tài nguyên. Những nội dung này cần rà soát tiếp theo từng luồng.
- Khóa tài nguyên được tạo từ bảng dịch cũ đang dùng tên `tx_<hash>` để giữ nguyên call-site và bảo toàn bản dịch; có thể đổi dần sang tên ngữ nghĩa dễ bảo trì hơn ở một đợt refactor riêng.

## Trạng thái

Đây là gói source đã chỉnh sửa và kiểm tra tĩnh ở mức tài nguyên/cú pháp. **Không phải APK đã build và không phải bản phát hành production.**
