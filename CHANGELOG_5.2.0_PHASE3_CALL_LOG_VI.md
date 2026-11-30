# VutaCallGuard 5.2.0 – Giai đoạn 3: Nhật ký & quản lý cuộc gọi

## Bổ sung trong giai đoạn 3
- Bộ lọc nhật ký theo loại: tất cả, đến, đi, nhỡ, từ chối, bị chặn.
- Kết hợp bộ lọc loại với tìm kiếm nhanh trên số điện thoại, tên và nhãn loại cuộc gọi.
- Giữ phân trang 50 bản ghi/trang, cập nhật trạng thái trang khi lọc.
- Nhấn giữ một bản ghi để thao tác danh sách: chặn, cho phép, bỏ chặn hoặc bỏ khỏi danh sách cho phép.
- Các thay đổi danh sách yêu cầu xác thực quản trị hiện có; danh sách chặn/cho phép dùng kho dữ liệu hiện tại.

## Giới hạn / kiểm thử cần làm
- Nhật ký lấy từ Android Call Log và cần quyền READ_CALL_LOG; tính năng/quyền có thể bị giới hạn theo phiên bản Android hoặc chính sách phân phối.
- Đây là thao tác quản lý danh sách; không xóa bản ghi cuộc gọi gốc của hệ thống.
- Source chưa được build APK hoặc kiểm thử trên thiết bị. Hãy thử tìm kiếm, đổi bộ lọc, phân trang, long-press và xác nhận danh sách chặn/cho phép được cập nhật.
