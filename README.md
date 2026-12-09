# Tung Player

Tung Player 0.2.0 quản lý thư viện game Android từ các thư mục người dùng chọn. Mở thẻ game để xem trạng thái thư mục, đổi tên, cấp lại quyền hoặc bỏ khỏi thư viện. Nút **Hướng dẫn** giải thích các thao tác đang có.

## Build

Đường cơ sở dự kiến dùng JDK 17, SDK 35 và Gradle 8.9. Mã nguồn chưa kèm Gradle Wrapper. Khi đã có bộ công cụ và dependency được phê duyệt, dùng Gradle 8.9 để chạy `gradle --offline :app:assembleDebug :app:lintDebug :game-library:testDebugUnitTest`. Chế độ offline cần các artifact đã có sẵn. Kiểm tra phiên bản SDK và dependency trước lần phân giải đầu tiên.

Phiên bản này chưa được build hoặc kiểm thử trên Android. Khả năng chạy Windows, đọc file nén và giữ phiên game qua gập/mở thuộc các giai đoạn sau.

- [Kiến trúc và mô hình lưu trữ](ARCHITECTURE.md)
- [Kết quả và ma trận kiểm thử](TEST_REPORT.md)
