# Kiểm thử Tung Player 0.2.0

Rà soát Giai đoạn 1 thực hiện trong workspace ngoại tuyến. Gradle, Android Lint, unit test và APK chưa được chạy hoặc tạo. Bộ test `GameCodecTest` kiểm tra giữ hồ sơ cũ, giá trị mặc định, lỗi trường bắt buộc, dữ liệu dư và URI trùng.

## Ma trận cần chạy trên Android

| Ca | Kỳ vọng |
| --- | --- |
| Nâng từ v0.1 có game và tùy chọn đồ họa | Giữ nguyên tên, URI và cấu hình sau khi mở lại. |
| JSON v0.1 hỏng | Có thông báo, dữ liệu cũ còn và thao tác ghi bị chặn. |
| Chọn thư mục, hủy picker, chọn trùng | Chỉ thêm khi chọn thành công. URI trùng chỉ có một thẻ. |
| Khởi động lại ứng dụng và thiết bị | Hồ sơ và quyền đọc còn hiệu lực. |
| Thư mục mất hoặc quyền bị thu hồi | Có trạng thái phù hợp. Chọn lại giữ tên và hồ sơ đồ họa. |
| Bỏ mục sau khi xác nhận | Mục biến mất và grant đọc được thu hồi. Tệp game còn nguyên. |
| Tắt tiến trình khi thêm, thay hoặc bỏ mục | Sau mở lại, hồ sơ hợp lệ và quyền dọn dở được xử lý. |
| Xoay hoặc gập/mở khi picker đang mở | Cập nhật đúng mục sau khi picker trả kết quả. |
| Màn hình ngoài và trong, sáng/tối, cỡ chữ lớn | Lưới và thao tác chi tiết bố trí đúng, chạm được, không đè insets. |

## Kiểm thử tích hợp lưu trữ

`GameRepositoryTest` dùng DataStore thật trong cache của APK kiểm thử, với URI mẫu và dữ liệu v0.1 mô phỏng. Ca đầu xác minh di trú, trạng thái thiếu quyền, đổi tên, đóng và mở lại DataStore, sau đó bỏ mục. Ca thứ hai xác minh lỗi dữ liệu cũ chặn cả đọc lẫn cập nhật và dữ liệu hợp lệ vẫn được nhập sau khi phục hồi.

Sau khi được phép build và có thiết bị thử nghiệm, chạy `gradle --offline :game-library:connectedDebugAndroidTest`. Các ca này chưa kiểm tra grant do DocumentsUI cấp và chưa thay thế ma trận SAF trên thiết bị thật. Chưa chạy suite.

## Lần xác minh build sau khi được phê duyệt

Cloud có OpenJDK 21.0.13. Gradle, adb và sdkmanager không có trong PATH. Dự án không có Gradle Wrapper hoặc bản phân phối Gradle cục bộ. Hai yêu cầu HTTPS đọc metadata tới Gradle Distributions và Google Android SDK đều dừng ở lỗi kết nối proxy (curl 7), trước khi tải artifact. Chưa có JDK 17 được xác minh cho toolchain dự án. Không chạy build, lint hoặc test và chưa tạo APK. Rà soát XML của cả hai manifest thành công. Hai ca kiểm thử tích hợp đã có mã nguồn và cấu hình AndroidJUnitRunner.
