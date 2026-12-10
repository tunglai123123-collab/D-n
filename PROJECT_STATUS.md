# Trạng thái Tung Player

**Mốc đang làm:** điều tra nhấp nháy CIRCLEMATE ở đường X11 Present và Surface sau khi thử giới hạn FPS và phiên bản DXVK. Ca Present trên Xvfb xác lập hành vi tham chiếu. Cần đo khung hình tại XServer và Surface để khoanh vùng lỗi trên Android. [Thiết kế kiểm tra](WINDOWS_RUNTIME.md#điều-tra-nhấp-nháy-ở-đường-xuất-hình)

| Mốc | Kết quả |
| --- | --- |
| Preview và thư viện SAF | Dựng APK debug và chạy unit test nhận dạng PE, thư viện. Chưa tích hợp đường chạy game Windows. |
| Box64 trên OPPO Find N3 | Mẫu ELF Linux x86-64 đã chạy. |
| Wine Check 0.1.1 trên Find N3 | Trình nạp Wine đã tiến qua lỗi entrypoint cũ và dừng khi phân giải `__errno_location` trong `libunwind.so.8`. Mẫu Windows chưa bắt đầu. |
| Wine Check 0.1.2 | Bản vá Bionic nối `__errno_location` vào TLS của luồng hiện tại. CI đạt unit test, lint, build debug và kiểm tra ELF, chữ ký, mã gói, ABI, checksum. Cần kết quả trên Find N3. |
| Wine Check 0.1.3 trên Find N3 | Đạt handshake X11, `errno` theo luồng, `liblzma` và `libunwind`. Trình nạp thoát mã 1 tại hai relocation của `ntdll.so`. Mẫu Windows chưa bắt đầu. |
| Wine Check 0.1.4 trên Find N3 | Wine báo phiên bản 9.0 sau khi các ca ABI và X11 đạt. Mẫu Windows thoát mã 134 với lỗi thẻ con trỏ. |
| Runtime mới dựa trên kiến trúc Winlator | Ghim Winlator 11.2 theo tag phát hành. Launcher glibc chạy Wine, tiến trình con, cửa sổ và mẫu Win64 dòng lệnh trên Linux ARM64. JNI X11 và launcher Android đã dựng được cho ARM64. |
| Khởi chạy dưới target SDK 35 | Đã dựng gói instrumentation dùng `PackagedGlibcHost`. Runner không có KVM và emulator phần mềm chưa hoàn tất khởi động. Chưa có kết quả chạy launcher trong Android. |
| Win64 mẫu trên Linux ARM64 | Đã chạy console và cửa sổ có pixel, nhận Enter qua Wine Ubuntu Noble và Box64 interpreter. X11 đi qua socket abstract. Kiểm tra `wineserver -w` đạt. |
| Tung Player chơi được CIRCLEMATE | Chưa có kết quả. Chờ cấu hình đối chứng trên Find N3 để tích hợp và thử cùng cảnh qua SAF, runtime, Surface và thao tác chạm. |

Thay đổi của runtime mới nằm ở `engine-windows/src/main/cpp`, `PackagedGlibcHost.java`, bản vá X11, fixture và workflow. CI dùng Wine Ubuntu và Box64 đã ghim cho ca Linux. Xem kết quả theo run và giới hạn của từng phép thử trong [TEST_REPORT.md](TEST_REPORT.md). Tài liệu [WINDOWS_RUNTIME.md](WINDOWS_RUNTIME.md) ghi phương án hiển thị và [BUILD_GUIDE.md](BUILD_GUIDE.md) ghi cách dùng workflow.

Wine Check chỉ mở fixture đi kèm APK. Trước khi nhận EXE của người dùng, cần xác minh guest chỉ truy cập vùng staging của phiên, quyền SAF cần thiết và prefix riêng. Cần kiểm tra mapping ổ đĩa mặc định của Wine, quyền của tiến trình guest và khả năng kết thúc wineserver khi đóng phiên.

[Tải Wine Check 0.1.4, checksum, bảng ABI và SBOM runtime](https://github.com/tunglai123123-collab/D-n/actions/runs/48446485597/artifacts/16355656061).

Ảnh Wine Check 0.1.4 trên Find N3 cho thấy Wine báo phiên bản 9.0 rồi mẫu Windows thoát mã 134 kèm lỗi thẻ con trỏ. Quy trình phát triển chuyển sang runtime có host glibc và backend X11 từ nguồn đã ghim. Workflow Wine Check trước đây dùng khi cần đối chứng. Mốc nghiệm thu mới là CIRCLEMATE trên Find N3 vào cảnh chơi, hiển thị và nhận chạm.
