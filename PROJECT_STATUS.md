# Trạng thái Tung Player

| Mốc | Kết quả |
| --- | --- |
| Preview và thư viện SAF | Dựng APK debug và chạy unit test nhận dạng PE, thư viện. Chưa tích hợp đường chạy game Windows. |
| Box64 trên OPPO Find N3 | Mẫu ELF Linux x86-64 đã chạy. |
| Wine Check 0.1.1 trên Find N3 | Trình nạp Wine đã tiến qua lỗi entrypoint cũ và dừng khi phân giải `__errno_location` trong `libunwind.so.8`. Mẫu Windows chưa bắt đầu. |
| Wine Check 0.1.2 | Bản vá Bionic nối `__errno_location` vào TLS của luồng hiện tại. CI đạt unit test, lint, build debug và kiểm tra ELF, chữ ký, mã gói, ABI, checksum. Cần kết quả trên Find N3. |
| Wine Check 0.1.3 trên Find N3 | Đạt handshake X11, `errno` theo luồng, `liblzma` và `libunwind`. Trình nạp thoát mã 1 tại hai relocation của `ntdll.so`. Mẫu Windows chưa bắt đầu. |
| Wine Check 0.1.4 | Box64 ánh xạ `__assert_fail` và `__getdelim` từ guest sang Bionic, bổ sung bảng `ctype` và `secure_getenv`. APK ký debug và đạt ca Win64 trên Linux ARM64. Cần kết quả trên Find N3. |
| Win64 mẫu trên Linux ARM64 | Đã chạy console và cửa sổ có pixel, nhận Enter qua Wine Ubuntu Noble và Box64 interpreter. X11 đi qua socket abstract. Kiểm tra `wineserver -w` đạt. |
| Tung Player chơi được CIRCLEMATE | Chưa xác minh. Còn mốc Wine console trên Android, XServer/Surface/input, sau đó mới đo DXVK/Turnip và gập/mở màn hình. |

Thay đổi mã tập trung ở `engine-windows/patches`, `engine-windows/fixtures`, `engine-windows/wine-probe`, `engine-windows/tools` và workflow runtime. Phiên bản Wine và Box64 vẫn theo baseline. Hai thư viện Ubuntu đã có trong bộ gói được kiểm tra thêm khi dựng APK. Xem kết quả theo run và giới hạn của từng phép thử trong [TEST_REPORT.md](TEST_REPORT.md). Tài liệu [WINDOWS_RUNTIME.md](WINDOWS_RUNTIME.md) ghi phương án hiển thị và [BUILD_GUIDE.md](BUILD_GUIDE.md) ghi cách lấy APK cùng mã nguồn tương ứng.

Wine Check chỉ mở fixture đi kèm APK. Trước khi nhận EXE của người dùng, cần xác minh guest chỉ truy cập vùng staging của phiên, quyền SAF cần thiết và prefix riêng. Cần kiểm tra mapping ổ đĩa mặc định của Wine, quyền của tiến trình guest và khả năng kết thúc wineserver khi đóng phiên.

[Tải Wine Check 0.1.4, checksum, bảng ABI và SBOM runtime](https://github.com/tunglai123123-collab/D-n/actions/runs/48446485597/artifacts/16355656061).
