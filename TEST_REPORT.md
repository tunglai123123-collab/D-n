# Kiểm thử Tung Player 0.2.0

## Ca đối chứng CIRCLEMATE trên Find N3

**Lượt A, 10/12/2026:** sau hướng dẫn thử trên Winlator 11.2 chính thức, người dùng báo CIRCLEMATE vẫn nhấp nháy. Phiên bản và cấu hình thực tế, cảnh xuất hiện lỗi và kết quả chạm chưa được báo lại. Ghi nhận hiện tượng để so sánh trên cùng container.

1. Dùng Winlator 11.2 chính thức. Tạo container riêng với màn hình ảo `1280 × 720`. Dùng `Turnip 26.2.0`, `DXVK 2.4.1` và `Box64 0.4.4` nếu các phiên bản này hiện trong ứng dụng. Giữ preset Box64 và các tùy chọn khác ở mặc định. Nếu ứng dụng hiển thị phiên bản khác, ghi giá trị thực tế. [Bản phát hành](https://github.com/brunodev85/winlator/releases/tag/v11.2.0)
2. Trong **Drives**, chỉ ánh xạ thư mục chứa bản CIRCLEMATE dùng để thử. Mở **Containers → Run**, rồi mở tệp EXE của game từ ổ đã ánh xạ. Dùng cùng bản game và màn hình vật lý qua các lượt so sánh.
3. Vào cảnh chơi đầu tiên có thao tác, chạm một lần và quan sát trong 60 giây. Ghi tên cảnh, kết quả chạm và nhấp nháy. Nếu dừng ở logo, menu hoặc lỗi, ghi đúng điểm dừng. Báo `không đo được` cho mục chưa tới.

Mẫu kết quả một dòng

> Android … | Wine … | Turnip … | DXVK … | Box64 … | màn hình ngoài/trong … | tới … | chạm được/không/không đo được | nhấp nháy có/không/không đo được

**Lượt B, giới hạn khung hình:** thoát game. Trong container của lượt A, mở **Edit → DX Wrapper → DXVK configuration → Frame Rate** và đổi sang `30`. Nếu lượt A đã đặt `30`, dùng `60` cho lượt B. Giữ phiên bản DXVK, Turnip, kích thước màn hình ảo và màn hình vật lý như lượt A. Lưu, chạy lại và quan sát cùng cảnh trong 60 giây. Ghi `hết`, `giảm`, `vẫn như cũ` hoặc `tăng`. Nếu game dừng trước cảnh, ghi điểm dừng. Winlator ghi tùy chọn này thành `dxgi.maxFrameRate` cho DXGI, gồm Direct3D 11. Mức nhấp nháy thay đổi là dấu hiệu để tiếp tục kiểm tra nhịp khung hình. [Cấu hình Winlator](https://github.com/brunodev85/winlator-app/blob/c2f4ad4534f4637b543a9a3b085e28f50cf6d01c/app/src/main/java/com/winlator/contentdialog/DXVKConfigDialog.java#L86-L101) · [Cấu hình DXVK 2.4.1](https://github.com/doitsujin/dxvk/blob/v2.4.1/dxvk.conf)

**Kết quả lượt B:** người dùng xác nhận vẫn nhấp nháy khi đặt `30 FPS`. Mức độ thay đổi và tốc độ khung hình thực tế chưa được đo.

**Lượt C, phiên bản DXVK:** ghi phiên bản hiện tại. Trong cùng hộp **DXVK Configuration**, đổi riêng **Version** giữa `2.4.1` và `1.10.3`. Cả hai có trong APK Winlator 11.2 đã kiểm kê. Giữ `30 FPS`, driver Turnip, Box64, độ phân giải và màn hình vật lý. Mở lại cùng cảnh và ghi `hết`, `giảm`, `vẫn nhấp nháy` hoặc `game không mở`. Nếu config thay thế không chạy, khôi phục phiên bản ban đầu. Lượt này kiểm tra ảnh hưởng của phiên bản DXVK trên cấu hình đang dùng.

**Kết quả lượt C:** người dùng báo vẫn nhấp nháy sau khi được hướng dẫn đổi phiên bản DXVK. Chưa có xác nhận phiên bản cụ thể đã kích hoạt và mức độ nhấp nháy ở cùng cảnh.

**Lượt D, trình điều khiển Vulkan:** trong **Containers → Edit → Graphics Driver**, đổi **Vulkan** từ `Turnip` sang `Vortek`. Mở lại **DXVK Configuration** và kiểm tra phiên bản DXVK vẫn chọn đúng giá trị của lượt C, không để mặc định tự chọn. Giữ `30 FPS`, Box64 và độ phân giải như lượt C. Mở cùng cảnh. Nếu vẫn nhấp nháy, dùng đoạn ghi màn hình ngắn của cảnh lỗi để phân biệt cả khung chớp hoặc đen với vùng hình ảnh hay vật thể chớp. [Các lựa chọn Vulkan trong Winlator](https://github.com/brunodev85/winlator-app/blob/c2f4ad4534f4637b543a9a3b085e28f50cf6d01c/app/src/main/java/com/winlator/container/GraphicsDrivers.java#L29-L43)

CI ngày 10/12/2026 xác minh SHA-256 của APK chính thức và thấy các asset mang tên Turnip 26.2.0, Box64 0.4.4, DXVK 2.4.1 và DXVK 1.10.3. Mã nguồn được ghim theo tag đặt mặc định Turnip 26.1.0 và Box64 0.4.0. Vì vậy bản ghi đối chứng dùng phiên bản trên thiết bị. Báo cáo CI chỉ kiểm tra danh mục nội dung đóng gói. [Danh mục APK](https://github.com/tunglai123123-collab/D-n/actions/runs/48459882372/artifacts/16360232678) · [Phiên bản trong mã nguồn](https://github.com/brunodev85/winlator-app/blob/c2f4ad4534f4637b543a9a3b085e28f50cf6d01c/app/src/main/java/com/winlator/core/DefaultVersion.java)

### Kiểm tra đồng bộ X11 Present

Ngày 10/12/2026, GitHub Actions xác minh trên Xvfb 24 bit rằng điểm ảnh hiển thị vẫn đỏ trong 250 ms và pixmap chưa được báo rảnh khi hàng rào chờ chưa kích hoạt. Sau khi kích hoạt, điểm ảnh chuyển xanh và hàng rào rảnh được báo. Ca trả mã thoát 0 với marker `tung-player-x11-present-wait-fence-ok`. Các ca Wine x64 trên Linux x86-64 và ARM64 trong cùng run cũng đạt. Kết quả Present chỉ áp dụng cho Xvfb. Chưa chạy phép đo này trên Android, Winlator hay CIRCLEMATE. [Log kiểm tra Present](https://github.com/tunglai123123-collab/D-n/actions/runs/48468407901/artifacts/16364566985)

### Ghép mẫu pixel XServer và bộ vẽ Android

Ngày 10/12/2026, GitHub Actions áp dụng sạch bản vá Java lên hai tệp của Winlator đã ghim và chạy bộ kiểm tra `PresentFrameTraceTest` với marker `tung-player-present-frame-trace-ok`. Các ca kiểm tra xác minh thứ tự byte BGRA, stride có phần đệm, mẫu hết hạn, mẫu bị ghi đè hoặc đổi màu, giới hạn lấy mẫu và đổi tọa độ X11 sang GL khi viewport có viền. Cùng job dựng launcher và JNI X11 ARM64. Bộ kiểm tra Java chạy lớp ghép mẫu trên JVM. Hai điểm gọi trong renderer Android chưa được build thành APK và chưa đo tại Surface thật trên Find N3. [Bằng chứng dựng và kiểm thử](https://github.com/tunglai123123-collab/D-n/actions/runs/48469814050/artifacts/16364857992)

## Kiểm tra giai đoạn 1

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

## Tung Player Preview 0.2.1

- GitHub Actions run 4 đã biên dịch mã Kotlin và chạy hai bộ unit test, nhưng bước gộp dex của D8 hết Java heap. Tăng giới hạn heap Gradle lên 2 GiB.
- Run 5 thành công với `:engine-windows:testDebugUnitTest :game-library:testDebugUnitTest :app:assembleDebug`. CI kiểm tra chữ ký debug và mã gói `vn.tung.player.preview`. APK mang nhãn Tung Player Preview, cài song song với 0.2.0 và có kho dữ liệu SAF riêng.
- Đã dựng fixture PE32+ x86-64 từ mã assembly tự viết, lặp lại cho checksum giống nhau. Chưa chạy fixture, chưa chạy instrumentation trên thiết bị, chưa xác minh thao tác SAF thực tế của Preview. Chưa tích hợp runtime.
- [GitHub Actions run 5](https://github.com/tunglai123123-collab/D-n/actions/runs/48350847842) · [APK debug và checksum, giữ đến 16/12/2026](https://github.com/tunglai123123-collab/D-n/actions/runs/48350847842/artifacts/16306733858)

## Box64 ARM64 và Runtime Check

- Lần CI Android API 26 nguyên bản dừng tại bốn API pthread thiếu trong Bionic. Sau bản vá báo `ENOTSUP`, lần API 26 tiếp theo dừng ở `glob` / `globfree`. Bionic bổ sung hai hàm từ API 28. Bản kiểm tra độc lập dùng API 28 và giữ target SDK 35.
- [Linux ARM64, run 48352630677](https://github.com/tunglai123123-collab/D-n/actions/runs/48352630677) đã dựng Box64 và chạy fixture Linux x86-64 từ mã tự viết. SHA-256 của fixture khớp, mã thoát 0 và đầu ra đúng theo từng byte.
- [Android ARM64, run 48353729657](https://github.com/tunglai123123-collab/D-n/actions/runs/48353729657) đã build Box64 API 28. Kiểm tra ELF, chữ ký APK debug, mã gói, min SDK, ABI và từng tệp trong APK đạt. [Tải Runtime Check](https://github.com/tunglai123123-collab/D-n/actions/runs/48353729657/artifacts/16309950819)
- Chưa chạy APK Runtime Check trên điện thoại, Wine, game Unity hay mẫu Win64 trong Tung Player.

## Kết quả Runtime Check trên OPPO Find N3

Ảnh người dùng cung cấp cho thấy cả cấu hình interpreter lẫn cấu hình yêu cầu dynarec đều trả về dòng `tung-player-box64-smoke-ok`. Giao diện 0.1.0 đi vào nhánh “Đầu ra bất thường” sau khi tiến trình đã thoát với mã 0. Cả hai lượt còn có dòng `sh: lscpu: inaccessible or not found`. Mã nguồn Box64 đã ghim gọi `lscpu` qua `popen` khi thiếu thông tin CPU. Probe 0.1.0 gộp stderr vào stdout, nên cảnh báo làm sai phép so đầu ra.

Runtime Check 0.1.1 giữ stdout và stderr riêng. Điều kiện đạt là mã thoát 0 và stdout đúng từng byte với dòng kết quả của fixture. Chẩn đoán stderr vẫn được hiển thị. Các ca hồi quy bao gồm cảnh báo lscpu đi kèm kết quả đúng, mã thoát khác 0 và marker sai luồng. Mã gói debug `vn.tung.player.runtimeprobe.v2` cho phép cài song song với probe 0.1.0. Hai lượt thử trên thiết bị là ca Linux x86-64, chưa kiểm tra Wine, Windows hoặc đường hiển thị game.

Kiểm tra cục bộ đã tái tạo dòng cảnh báo ở stderr và chạy fixture x86-64 tự viết để sinh marker ở stdout. Trình phân loại báo “Đạt” và vẫn hiện cảnh báo. Cùng phép thử xác nhận mã thoát khác 0, marker chỉ xuất hiện ở stderr hoặc stdout dư dòng đều bị từ chối.

[GitHub Actions run 48355335107](https://github.com/tunglai123123-collab/D-n/actions/runs/48355335107) đã chạy test hồi quy, build APK 0.1.1 và xác minh chữ ký, mã gói cùng nội dung ARM64. [Tải APK Runtime Check 2 và SHA-256](https://github.com/tunglai123123-collab/D-n/actions/runs/48355335107/artifacts/16311420904). Bằng chứng trên Find N3 là từ bản 0.1.0, bản sửa giao diện chưa chạy lại trên thiết bị.

## Thử nghiệm Wine x64 trên Linux ARM64

- [Run 48357284635](https://github.com/tunglai123123-collab/D-n/actions/runs/48357284635) đã dựng Box64 ARM64, tải các gói Wine Ubuntu Noble qua chỉ mục có chữ ký, kiểm tra checksum của chương trình Windows do dự án dựng và mở Xvfb cục bộ. Wine dừng khi nạp `ntdll.so`.
- [Run 48358890927](https://github.com/tunglai123123-collab/D-n/actions/runs/48358890927) bổ sung thư viện x86-64. `readelf` xác nhận `ntdll.so` cần `libunwind.so.8` và `libc.so.6`. Log Box64 xác nhận Wine đã mở `ntdll.so`, mở `libunwind.so.8` và tạo Wine prefix. Lỗi chuyển sang tiến trình `wineserver`.
- [Run 48359727044](https://github.com/tunglai123123-collab/D-n/actions/runs/48359727044) xác minh ELF `wineserver64` thuộc amd64. Dù biến `WINESERVER` trỏ tới ELF, Wine gọi script `wineserver` ở cạnh loader trước. Script của bản phân phối tìm ở thư mục hệ thống, nơi workflow không cài package.
- Bản sửa tiếp theo giữ script gốc trong vùng CI và ánh xạ tên `wineserver` ở cây đã giải gói tới ELF `wineserver64` cùng thư mục. Việc này chỉ áp dụng cho bản chạy đối chứng và không thay đổi tệp hệ thống.
- [Run 48360459478](https://github.com/tunglai123123-collab/D-n/actions/runs/48360459478) xác nhận mapping sang ELF `wineserver64` có tác dụng. Wineserver chạy và Wine khởi động `services.exe` cùng `rundll32.exe`, nhưng prefix chưa hoàn thành.
- [Nhánh x86-64 của run 48361963165](https://github.com/tunglai123123-collab/D-n/actions/runs/48361963165) gặp lỗi khởi tạo tương tự khi chạy Wine trực tiếp. Trace cho thấy kernel32 nạp được ở tiến trình khởi tạo. Lỗi bổ sung xác định `user32.dll` không tìm được `zlib1.dll`. Bổ sung gói `libz-mingw-w64` có checksum từ cùng kho Ubuntu và xác nhận DLL PE32+ đúng kiến trúc trước khi đưa vào cây thử.
- [Đối chứng Wine x86-64 ở run 48362631414](https://github.com/tunglai123123-collab/D-n/actions/runs/48362631414) đã đạt khi đặt DLL MinGW zlib vào `system32` của prefix CI trước khi chạy wineboot. Runner quan sát đúng cửa sổ của fixture PE32+, gửi Return bằng XTest và tiến trình Wine thoát mã 0. Chạy từ gói Ubuntu đã giải riêng, không cài Wine vào runner. Bằng chứng chưa áp dụng cho Android.
- [Run 48362631414, nhánh ARM64](https://github.com/tunglai123123-collab/D-n/actions/runs/48362631414) để dynarec bật và bị dừng mã 137 trong `wineboot`. Log đã tới `winedevice.exe`, nhưng không đủ xác định nguyên nhân bị dừng.
- [Run 48363804474](https://github.com/tunglai123123-collab/D-n/actions/runs/48363804474) xác minh ca Windows x64 trên Linux ARM64 với Box64 interpreter, cùng đối chứng x86-64 chạy Wine trực tiếp. Báo cáo ARM64 chứa `window=observed`, `input=return`, `exit=0`. Đã đọc báo cáo ZIP, đối chiếu kết quả với log nhìn thấy hộp thoại và gửi Return. [Bằng chứng CI](https://github.com/tunglai123123-collab/D-n/actions/runs/48363804474/artifacts/16313122859)
- Wine và hiển thị trên Android chưa chạy. Bản Runtime Check đã được người dùng chạy trên Find N3 chỉ xác nhận ca guest Linux x86-64. Chưa có APK chơi CIRCLEMATE.

## Wine Check Android và chương trình Windows dòng lệnh

- `wine-console-smoke-x64.S` tạo PE32+ x86-64, phân hệ Console. `objdump` xác minh import `KERNEL32.dll!GetStdHandle`, `WriteFile` và `ExitProcess`. SHA-256 của bản dựng cục bộ là `08dbe32435a4efce77aa66b1c2f8e3f6e609139b434d55a9cfd5a8db77c2b84c`.
- [GitHub Actions run 48367530945](https://github.com/tunglai123123-collab/D-n/actions/runs/48367530945) chạy mẫu dòng lệnh qua Wine và Box64 trên Linux ARM64, ghi đúng `tung-player-wine-win64-ok` và thoát mã 0. Ca hộp thoại và Return cũng đạt. [Bằng chứng runner ARM64](https://github.com/tunglai123123-collab/D-n/actions/runs/48367530945/artifacts/16316385096)
- Mã giải gói APK được kiểm tra cục bộ với ZIP chứa tệp thường, đường dẫn thoát staging, đường dẫn không chuẩn và lặp tệp. Mã nguồn tương ứng với các gói Wine Ubuntu có tại [artifact tương ứng](https://github.com/tunglai123123-collab/D-n/actions/runs/48367530945/artifacts/16314179931).

### Kết quả dựng Wine Check Android 0.1.0

[Run 48369545347](https://github.com/tunglai123123-collab/D-n/actions/runs/48369545347) đạt ở cả nhánh x86-64 đối chứng và ARM64 Box64 interpreter. Job Android đã chạy `:wine-probe:testDebugUnitTest`, build debug, kiểm tra chữ ký và package `vn.tung.player.wineprobe`, cùng SHA-256 của các asset đóng vào APK. Gói Wine chứa 1.161 tệp thường, 707.764.998 byte sau giải gói. [APK kiểm tra và checksum](https://github.com/tunglai123123-collab/D-n/actions/runs/48369545347/artifacts/16315739614) · [Mã nguồn tương ứng của các gói Ubuntu](https://github.com/tunglai123123-collab/D-n/actions/runs/48369545347/artifacts/16315109313) · [Bằng chứng Wine ARM64 Linux](https://github.com/tunglai123123-collab/D-n/actions/runs/48369545347/artifacts/16317400767)

Lượt CI trước dừng vì HTTP 429 từ Maven Central. Lượt này hoàn tất khi dùng bản sao Maven Central của Google, chỉ bật riêng cho Wine Check CI. Build Preview thường ở cùng commit cũng đã đạt. Chưa cài và chạy Wine Check trên OPPO Find N3. Build thành công và kết quả Linux ARM64 không xác nhận Wine chạy được trong sandbox Android.

## Wine Check trên Find N3: lỗi khởi động glibc

Ảnh Wine Check 0.1.0 trên Find N3 cho thấy app đã giải gói và chạy được Box64. Giai đoạn `wine64 --version` dừng mã 134. Box64 báo không tìm thấy `my___libc_start_main`, không áp dụng được relocation `R_X86_64_GLOB_DAT` cho `__libc_start_main` trong Wine, rồi nhận SIGSEGV. Lỗi này xảy ra trước khi fixture Windows bắt đầu.

Đã lấy Box64 từ APK Runtime Check cũ mà Wine Check 0.1.0 sử dụng, đối chiếu checksum APK và đọc dynamic symbol table. ELF cũ có `my___libc_init` nhưng thiếu `my___libc_start_main`. Mã upstream Box64 có cả hai triển khai, nhưng nhánh `#ifdef ANDROID` loại bản glibc khỏi bản dựng Android. Bản vá giữ nguyên ABI host Bionic và cả hai điểm khởi động x86-64 guest. Đã kiểm tra patch áp dụng sạch vào đúng file upstream. CI yêu cầu cả hai symbol là export trước khi truyền native host sang job Wine Check cùng workflow. [Nguồn entrypoint Box64 đã ghim](https://github.com/ptitSeb/box64/blob/2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a/src/emu/entrypoint.c)

Wine Check 0.1.1 dùng package `vn.tung.player.wineprobe.v2` để cài song song do chữ ký debug của runner có thể khác. Bộ gói Wine Ubuntu giữ nguyên để so đúng một thay đổi runtime. Giao diện lọc mã màu ANSI trong stderr, còn nội dung chẩn đoán tiếp tục hiển thị. Chưa có kết quả thiết bị cho bản sửa.

Đã đối chiếu SHA-256 của artifact binary Box64 đã vá và đọc lại ELF bằng `readelf` trong workspace. Cả `my___libc_start_main` lẫn `my___libc_init` đều là `FUNC GLOBAL DEFAULT`, với trình nạp native vẫn là `/system/bin/linker64`. [Job dựng native host và artifact](https://github.com/tunglai123123-collab/D-n/actions/runs/48379474843/artifacts/16320844139)

[Run 48379474843](https://github.com/tunglai123123-collab/D-n/actions/runs/48379474843) đã build Wine Check 0.1.1 thành công, chạy `:wine-probe:testDebugUnitTest`, xác minh chữ ký, mã gói và checksum của native host bên trong APK. Hai ca Wine Linux đối chứng cũng đạt. [APK Wine Check 2](https://github.com/tunglai123123-collab/D-n/actions/runs/48379474843/artifacts/16321764269) · [Mã nguồn tương ứng Wine Ubuntu](https://github.com/tunglai123123-collab/D-n/actions/runs/48379474843/artifacts/16323193768). Chưa xác minh bản sửa trên Find N3.

## Wine Check 0.1.2 và `__errno_location`

Ảnh bản 0.1.1 trên Find N3 cho thấy `wine64 --version` thoát mã 1. Log ghi lỗi nạp wrapper native `liblzma.so.5` và lỗi relocation của `__errno_location@GLIBC_2.2.5` trong `libunwind.so.8`. CI xác nhận chính gói libunwind được dựng có relocation `R_X86_64_JUMP_SLOT` đó. Mẫu PE x64 chưa chạy trong lượt trên Find N3.

ELF Android từ run 48386247132 khớp SHA-256 của artifact. Đối chiếu bằng `readelf` xác nhận AArch64, linker `/system/bin/linker64`, ba export `my___libc_init`, `my___libc_start_main`, `my___errno_location` và import `__errno@LIBC` của Bionic. Trên Linux x86-64 và Linux ARM64, fixture xác nhận hai luồng có vị trí `errno` riêng, `close(-1)` đặt `EBADF`, gọi được `lzma_version_number` và nạp `libunwind.so.8`. Cả hai runner thấy marker `tung-player-glibc-errno-lzma-ok`. Ca Win64 console và cửa sổ Linux ARM64 cũng thoát mã 0. [Run và log](https://github.com/tunglai123123-collab/D-n/actions/runs/48386247132) · [ELF ARM64](https://github.com/tunglai123123-collab/D-n/actions/runs/48386247132/artifacts/16325013860)

Run 48386937378 bổ sung lấy mẫu pixel của vùng cửa sổ trên framebuffer Xvfb trước khi gửi Enter. Linux ARM64 ghi cửa sổ 289 × 63, 218 màu từ các pixel lấy mẫu, rồi fixture thoát mã 0 và ca console đạt. Ca này xác minh nội dung có vẽ trên Linux. [Run kiểm tra hình ảnh](https://github.com/tunglai123123-collab/D-n/actions/runs/48386937378)

Run 48386937378 cũng đạt `:wine-probe:testDebugUnitTest`, `:wine-probe:lintDebug` và `:wine-probe:assembleDebug`. `apksigner` xác nhận chữ ký debug v2. `aapt` xác nhận `vn.tung.player.wineprobe.v3`, phiên bản 0.1.2 và `arm64-v8a`. CI đối chiếu checksum của Box64, runtime ZIP, fixture và provenance bên trong APK với dữ liệu staging. SHA-256 của APK là `a493df7cbbd5b18cd616228c63fbde05071d27103e2896b24fd7e114f8a1984f`. Artifact kèm SBOM runtime CycloneDX. [APK và SHA-256](https://github.com/tunglai123123-collab/D-n/actions/runs/48386937378/artifacts/16325004982) · [Mã nguồn tương ứng Ubuntu](https://github.com/tunglai123123-collab/D-n/actions/runs/48386937378/artifacts/16325869682)

Trên điện thoại, Wine Check 0.1.2 hiển thị riêng kết quả glibc/x86-64, `wine64 --version` và mẫu PE. Bản này cần một lượt kiểm tra vật lý trên Find N3. Việc dựng cửa sổ, thu nhận input trong Tung Player và chạy CIRCLEMATE còn chờ runtime Android hoạt động.

## Wine Check 0.1.3 và kết nối X11

CI chạy fixture ELF x86-64 đến socket Unix abstract mới và chuyển phiên sang Xvfb. Ở nhánh Linux ARM64 với Box64 interpreter, chương trình xác nhận handshake với marker `tung-player-x11-abstract-ok`. Wine qua cùng socket hiển thị hộp thoại 289 × 63, nhận phím Enter, thoát mã 0. Mẫu dòng lệnh vẫn trả marker và `wineserver -w` hoàn tất. Log chuyển tiếp xác nhận các kết nối cùng UID. [Kết quả Linux ARM64](https://github.com/tunglai123123-collab/D-n/actions/runs/48441918777/artifacts/16351248691)

Run cuối 48442463903 xác nhận cả Linux x86-64 và ARM64 đọc đủ 2.588 byte payload mở phiên X11, hiển thị hộp thoại và chạy mẫu Win64 console. CI đạt unit test, Android Lint và build APK debug. `apksigner` xác nhận chữ ký v2. `aapt` xác nhận gói `vn.tung.player.wineprobe.v4`, ABI `arm64-v8a` và manifest không có quyền `INTERNET`. CI đối chiếu checksum của Box64 và fixture trong APK. SHA-256 của APK là `badc16574fd47cb13277ffffc6555ea40717b215287fa86bd7a438f73856f54a`. Build Preview cùng commit cũng đạt. [APK và SBOM](https://github.com/tunglai123123-collab/D-n/actions/runs/48442463903/artifacts/16353386645) · [Kết quả Linux ARM64](https://github.com/tunglai123123-collab/D-n/actions/runs/48442463903/artifacts/16351833654) · [Nguồn tương ứng Ubuntu](https://github.com/tunglai123123-collab/D-n/actions/runs/48442463903/artifacts/16350854678)

Workspace Cloud biên dịch ELF x86-64 và kiểm tra cú pháp workflow. Sandbox của workspace từ chối bind socket abstract. Ca kết nối và cửa sổ trên chạy trong runner GitHub Actions. Giao diện Android 0.1.3 kiểm tra đường kết nối vào endpoint xác minh handshake của app, sau đó báo riêng kết quả thư viện glibc và mẫu PE.

### Kết quả Wine Check 0.1.3 trên Find N3

Thiết bị đạt phép thử socket X11 và phép thử `errno` theo luồng, `liblzma`, `libunwind`. Trình nạp Wine tiến vào `ntdll.so`, dừng khi phân giải `__assert_fail` và `__getdelim` ở ABI `GLIBC_2.2.5` rồi thoát mã 1. Mẫu PE chưa bắt đầu. Bằng chứng socket xác nhận handshake X11 trong ứng dụng Android. Surface, input và CIRCLEMATE còn cần xác minh.

## Wine Check 0.1.4 và ABI `ntdll.so`

Fixture Linux x86-64 có relocation `R_X86_64_JUMP_SLOT` cho `__assert_fail`, `__getdelim` và `__errno_location` ở ABI `GLIBC_2.2.5`. Trên đối chứng x86-64 cục bộ, `__getdelim` trả đủ byte đến delimiter, giữ byte NUL nằm giữa dữ liệu và đặt byte NUL kết thúc. Fixture cũng chạy được các kiểm tra TLS và thư viện Linux cũ. Lượt đối chứng assertion riêng in đúng biểu thức và thoát mã 134. Ứng dụng Android chỉ chạy mode kiểm tra binding, không gọi assertion cố ý.

Audit đầu tiên đối chiếu 428 dòng import phiên bản glibc. Các mục cần xử lý tiếp là `secure_getenv` của `ntdll.so` và `wineserver64`, cùng `__ctype_b_loc` và `__ctype_tolower_loc` của `wineserver64`. Cả 39 tên duy nhất ngoài bảng libc có đăng ký upstream của Box64 trong libpthread, libdl hoặc ld-linux. Các target tương ứng có export trong host đã dựng hoặc stub Bionic API 28 và 35. [Audit trước khi bổ sung](https://github.com/tunglai123123-collab/D-n/actions/runs/48445199820/artifacts/16354081537)

Đối chứng cục bộ so đủ 384 mục của ba bảng `ctype` mới với glibc ở locale C. Ca `secure_getenv` giả lập trạng thái thường, cờ kernel `AT_SECURE`, lỗi đọc cờ và UID lệch. Mã trả dữ liệu ở trạng thái thường, trả `NULL` ở ba trường hợp còn lại và giữ giá trị `errno`. Fixture guest cũng kiểm tra các binding `ctype` cùng việc đọc biến môi trường do chính fixture tạo.

Audit lặp sau bản vá `ctype` xác nhận 428 import gồm 278 ánh xạ Bionic, 95 ánh xạ Box64 và 55 dòng đi qua các map Box64 bên ngoài libc. Hai phiên bản API đều có 0 mục `review`. [Bảng đối chiếu](https://github.com/tunglai123123-collab/D-n/actions/runs/48446485597/artifacts/16354262816)

Run 48446485597 đạt unit test, Android Lint, build APK debug và ca Win64 console, cửa sổ, input trên Linux ARM64. `apksigner` xác nhận chữ ký v2. APK dùng mã gói `vn.tung.player.wineprobe.v5`, phiên bản 0.1.4, ABI `arm64-v8a`. Manifest không yêu cầu Internet. SHA-256 là `bdc9f729d3a31607ea700a2c8cf5f1c61976d4998229e1542759ca2bd17cfe64`. CI đối chiếu checksum Box64 và fixture bên trong APK. [Tải APK và tài liệu kèm theo](https://github.com/tunglai123123-collab/D-n/actions/runs/48446485597/artifacts/16355656061) · [Run kiểm thử và nguồn tương ứng](https://github.com/tunglai123123-collab/D-n/actions/runs/48446485597)

Lượt thử chuyển đường dẫn IPC upstream đã chạy xong `wineboot` nhưng trượt xác nhận vị trí tệp khóa. Đối chiếu đúng binary Ubuntu cho thấy package đã dùng `TMPDIR` và tệp `wineserver` trong prefix. Thay đổi chuyển hướng thử nghiệm đã được gỡ. APK ký ở run 48446485597 cấp `TMPDIR` riêng theo cơ chế này. [Bằng chứng từ hai ELF Ubuntu](https://github.com/tunglai123123-collab/D-n/actions/runs/48449365213/artifacts/16355632715)

Lượt 48449750879 xác minh các chuỗi `TMPDIR` và `wine-XXXXXX` trong binary Ubuntu, rồi chạy `wineboot` thành công. Phép kiểm tra bổ sung chưa xác lập được vị trí tệp khóa theo giả định của test. Workflow trở lại ca CI đã đạt ở run 48446485597. Vị trí socket khi chạy trong sandbox Find N3 vẫn cần xác minh cùng ca Win64 trên thiết bị. [Log phép kiểm tra bổ sung](https://github.com/tunglai123123-collab/D-n/actions/runs/48449750879)

## Baseline runtime glibc và Winlator 11.2

`PackagedGlibcHost` đã được biên dịch trong vòng dựng Preview và được dùng trong gói instrumentation `targetSdk 35`. Runner CI thiếu quyền dùng KVM. Emulator ở chế độ phần mềm TCG đã khởi động tiến trình nhưng chưa báo `sys.boot_completed` trong lượt thử, nên instrumentation chưa chạy. Ca này được giữ dưới workflow chạy thủ công cùng giới hạn chờ khởi động và giới hạn cho từng lệnh `adb`. [Log dựng gói và emulator](https://github.com/tunglai123123-collab/D-n/actions/runs/48456396988/artifacts/16360480812) · [Preview CI](https://github.com/tunglai123123-collab/D-n/actions/runs/48456397398)

JNI X11 đã dựng từ nguồn ARM64 bằng NDK 28.2, sau khi thêm các header C cần thiết và adapter socket. ELF của JNI và launcher có segment `LOAD` căn 16 KiB. Kiểm tra thấy export JNI của XConnector, GPUImage và linker `/system/bin/linker64` của launcher. Ca Linux riêng xác minh socket abstract, client cùng UID và cờ `FD_CLOEXEC`. Đây là ca dựng native và kết nối, trước bước tích hợp lớp Java XServer và dựng khung hình Android. [Báo cáo ELF và socket](https://github.com/tunglai123123-collab/D-n/actions/runs/48454495678/artifacts/16358696783)

Ca cục bộ x86-64 kiểm tra chạy chương trình qua GNU loader, giữ `argv[0]` khi re-exec và bảo toàn đối số chứa khoảng trắng. CI ARM64 Linux chạy Wine Ubuntu và Box64 với GNU loader được gọi trực tiếp. `wineboot` ghi 18 lượt khởi động qua launcher, hộp thoại Win64 có pixel và nhận Enter, fixture console trả marker và thoát mã 0. `wineserver -w` kết thúc. [Run Linux ARM64](https://github.com/tunglai123123-collab/D-n/actions/runs/48453525875)

Hai archive gắn với Winlator 11.2 khớp Git blob đã ghim. `rootfs.tzst` SHA-256 `27c12533323e0cc0e5f4ddf141a0d567e340cf2740e5aebaefc63b039fd19613` chứa 2.899 tệp thường và 252 symlink. `rootfs_patches.tzst` SHA-256 `70c25edcbafb71d8d3855faf39e582ed5c6709f3afcfb2f21c675d5feb65e02c` có 54 tệp thường. Báo cáo ghi cấu trúc archive, các tệp metadata được dò và checksum. CI đọc archive như dữ liệu. [Báo cáo danh mục](https://github.com/tunglai123123-collab/D-n/actions/runs/48453525875/artifacts/16358635619)
