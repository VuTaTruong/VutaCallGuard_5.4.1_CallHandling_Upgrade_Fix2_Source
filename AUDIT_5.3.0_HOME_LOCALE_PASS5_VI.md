# Báo cáo bản địa hóa màn hình chính – Pass 5

## Phạm vi

Rà soát `MainActivity.buildScreen()` để tìm nhãn/tiêu đề/mô tả mục tính năng đang đi qua helper `tx()` nhưng chưa có resource tương ứng ở cả `values/` và `values-en/`.

## Kết quả

- Thêm cặp resource hash ổn định cho 30 chuỗi tĩnh: mô tả tìm kiếm, quản lý cuộc gọi, quyền SMS/Call Screening, danh sách, hộp thư, nhật ký, khóa thiết bị, ghi âm, thống kê và thao tác lưu/xóa.
- Thay ba subtitle có số lượng động bằng resource có placeholder `%1$d`: danh sách liên hệ gia đình, danh sách chặn và danh sách cho phép.
- Không đổi tên hàm, điều kiện quyền, callback hoặc logic nghiệp vụ của các action.
- Đối chiếu XML: 729 key mỗi locale, tập key bằng nhau, không key rỗng/trùng, placeholder parity đạt.
- Đối chiếu tham chiếu `R.string` trong MainActivity: không có tham chiếu thiếu.

## Rủi ro còn lại

- Cần mở ứng dụng ở cả tiếng Việt và English để xác nhận layout không tràn ở màn hình nhỏ, font lớn và chế độ tối.
- Một số nội dung hiển thị là dữ liệu động hoặc nội dung lịch sử được ghi tại thời điểm phát sinh; cần thiết kế mapping theo mã sự kiện thay vì dịch mù chuỗi đã lưu.
- Không thể xác nhận compile/build APK trong môi trường hiện tại do thiếu Gradle Wrapper JAR, Gradle CLI và Android SDK.
