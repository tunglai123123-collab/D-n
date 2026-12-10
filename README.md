# Tung Player

Tung Player 0.2.1 quản lý thư viện game Android từ các thư mục người dùng chọn. Mở thẻ game để xem trạng thái thư mục, đổi tên, cấp lại quyền hoặc bỏ khỏi thư viện. Nút **Hướng dẫn** giải thích các thao tác đang có.

## Build

Đường cơ sở dự kiến dùng JDK 17, SDK 35 và Gradle 8.9. Mã nguồn chưa kèm Gradle Wrapper. Khi đã có bộ công cụ và dependency được phê duyệt, dùng Gradle 8.9 để chạy `gradle --offline :app:assembleDebug :app:lintDebug :game-library:testDebugUnitTest`. Chế độ offline cần các artifact đã có sẵn. Kiểm tra phiên bản SDK và dependency trước lần phân giải đầu tiên.

Bản debug mang tên **Tung Player Preview** và dùng gói `vn.tung.player.preview`. Có thể cài song song với 0.2.0. Preview có thư viện và quyền thư mục riêng. Trong chi tiết game, chọn **Tìm tệp chạy Windows** để nhận diện và lưu lựa chọn tệp chạy. Runtime Windows chưa được tích hợp.

GitHub Actions chạy unit test của engine Windows và thư viện trước khi công bố APK debug. Báo cáo runtime ghi các điều kiện còn thiếu để chạy game.

- [Kiến trúc và mô hình lưu trữ](ARCHITECTURE.md)
- [Hướng dẫn dựng và kiểm tra runtime](BUILD_GUIDE.md)
- [Nguồn gốc và giấy phép runtime](THIRD_PARTY_LICENSES.md)
- [Kết quả và ma trận kiểm thử](TEST_REPORT.md)
- [Trạng thái và công việc tiếp theo](PROJECT_STATUS.md)
