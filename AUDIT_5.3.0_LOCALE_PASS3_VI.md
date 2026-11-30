# Báo cáo rà soát VutaCallGuard 5.3.0 – Locale Pass 3

## Phát hiện từ source đầu vào

- `MainActivity.kt` chứa 5 bảng `mapOf()` dịch nội tuyến (`map`, `viMap`, `extraEn`, `extraVi`, `moreVi`).
- Cách dịch dựa trên so khớp toàn chuỗi khiến các câu động và một số nhãn màn hình không đổi ngôn ngữ đồng bộ.
- `UsageAnalytics.duration(ms)` dùng hậu tố `g/p` cố định, khiến báo cáo có thể hiển thị đơn vị tiếng Việt trong chế độ English.
- Một số bảng trạng thái và danh sách lựa chọn được ghép trực tiếp bằng tiếng Việt.

## Sửa đổi đã xác minh

- Đã loại bỏ 5 bảng dịch nội tuyến khỏi `MainActivity.kt`; các bản dịch cũ được đưa vào `strings.xml` / `values-en/strings.xml`.
- Đã thêm các resource có placeholder cho chuỗi động; đồng bộ báo cáo sử dụng/PDF, trạng thái quyền, Security Dashboard, Family Dashboard và trạng thái sao lưu.
- Đã cập nhật cách định dạng thời lượng để nhận `Context` và dùng tài nguyên đúng locale.
- Đã thêm cache tra cứu cho `tx()`.

## Kết quả kiểm tra tĩnh

| Kiểm tra | Kết quả |
|---|---:|
| XML tài nguyên parse | 29/29 |
| Khóa strings VI / EN | 696 / 696 |
| Resource rỗng | 0 |
| Tham chiếu `R.string` bị thiếu | 0 / 162 |
| Sai khác placeholder VI/EN | 0 |
| Literal `tx()` có resource | 210/210 |
| Literal `label()` có resource | 22/24 (2 ký tự rỗng/điều hướng không cần dịch) |
| Sai khác so với bảng dịch cũ | 0 |

Kotlin compiler parser không báo lỗi cú pháp; tuy nhiên, do không có Android/AndroidX SDK classpath, đây không phải xác nhận biên dịch Kotlin/Android hoàn chỉnh.

## Việc còn lại

1. Chuyển tiếp chuỗi động trong service, worker, receiver và dữ liệu lịch sử sang tài nguyên locale.
2. Rà soát toàn bộ giao diện bằng cả bốn tổ hợp Việt/Anh và sáng/tối trên thiết bị thật.
3. Cấp Gradle Wrapper đầy đủ và Android SDK 35 để chạy `:app:assembleDebug` và `:app:testDebugUnitTest`.
4. Cài APK Debug trên thiết bị thật để kiểm tra quyền, PIN/sinh trắc học, chặn cuộc gọi/SMS, sao lưu và khôi phục.

**Kết luận:** source đã có cải thiện đáng kể về đồng bộ song ngữ trong MainActivity và báo cáo, nhưng chưa đủ cơ sở gọi là bản phát hành hoàn chỉnh vì chưa build APK và chưa kiểm thử thiết bị.
