# VutaCallGuard 5.2.0 – Giai đoạn 8: Build APK & nghiệm thu

Ngày kiểm tra: 26/11/2026  
Nguồn kiểm tra: gói Phase 7 Quality Audit do người dùng cung cấp.

## 1. Kết quả preflight

| Kiểm tra | Kết quả | Ghi chú |
|---|---|---|
| Cấu trúc ZIP nguồn | Đạt | Đã giải nén và kiểm tra gói đầu vào |
| AndroidManifest.xml | Đạt tĩnh | XML parse hợp lệ; chưa xác minh hành vi runtime |
| Gradle build script | Chưa chạy | Không có Gradle executable trong môi trường |
| Gradle Wrapper | Không đạt | Có `gradle-wrapper.properties`, thiếu `gradlew`, `gradlew.bat`, `gradle-wrapper.jar` |
| Android SDK | Chưa có | `ANDROID_HOME` và `ANDROID_SDK_ROOT` không được thiết lập; không tìm thấy SDK trong đường dẫn kiểm tra |
| Unit tests | Chưa chạy | Có test `SmsScamAnalyzerTest.kt`, nhưng chưa có môi trường Gradle/Android để chạy |
| APK | Chưa tạo | Không được tuyên bố build thành công |
| Thiết bị thật | Chưa kiểm thử | Cần thiết bị Android và cài đặt thủ công |

## 2. Các điều kiện chặn nghiệm thu

1. Khôi phục Gradle Wrapper đầy đủ và có thể tải/cài Gradle 8.9 theo cấu hình dự án.
2. Cài Android SDK phù hợp với `compileSdk = 35` và cấu hình `ANDROID_HOME`.
3. Sửa các vấn đề Backup/Restore đã được ghi ở Phase 7: safety backup, restore preview, avatar/profile trong backup và đồng bộ SQLite/SharedPreferences có rollback.
4. Chạy `./gradlew test` và `./gradlew assembleDebug`; xử lý toàn bộ lỗi compile/test.
5. Chỉ chuyển metadata sang 5.2.0 khi nhánh phát hành đã được xác minh; hiện cấu hình vẫn là `versionCode = 513`, `versionName = "5.1.3"`.
6. Cài APK trên thiết bị thật, kiểm thử quyền SMS/cuộc gọi, CallScreeningService, PIN/sinh trắc học, backup/restore, nâng cấp từ bản 5.1.3 và giữ nguyên dữ liệu.

## 3. Lệnh build sau khi chuẩn bị môi trường

```bash
./gradlew --version
./gradlew clean test
./gradlew assembleDebug
```

APK debug dự kiến nếu build thành công:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Đường dẫn trên chỉ là đường dẫn Gradle dự kiến, hiện chưa có APK tại đó.

## 4. Kết luận

Giai đoạn 8 hiện mới hoàn thành **kiểm tra tiền điều kiện phát hành (release preflight)**. Chưa thể nghiệm thu, chưa tạo APK và chưa xác nhận ứng dụng chạy trên thiết bị. Không nên phát hành hoặc gọi đây là VutaCallGuard 5.2.0 hoàn chỉnh cho đến khi tất cả điều kiện chặn được xử lý và có bằng chứng build + device test.
