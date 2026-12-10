# Tung Player · Giai đoạn 2

## Điều tra nhấp nháy ở đường xuất hình

Hướng kiểm tra từ 10/12/2026 dùng hai điểm đo cho cùng một khung hình. Điểm thứ nhất nằm ở pixmap X11 sau khi bên sản xuất hoàn tất. Điểm thứ hai nằm ở đích render Android trước khi đưa khung hình vào Surface. Ghi số thứ tự khung, thời gian và giá trị của vài điểm màu mẫu. Dùng cảnh thử tự viết có mẫu màu dự đoán được. Nếu ảnh tiền Surface đã sai, điều tra việc sao chép và đồng bộ vùng nhớ. Nếu ảnh tiền Surface đúng, kiểm tra vòng đời Surface và thời điểm trình bày. Chỉ đọc lại pixel khi chẩn đoán để phép đo ít tác động đến nhịp khung hình.

Trong nguồn Winlator đã ghim, `PresentExtension.presentPixmap` bỏ qua trường `wait-fence` giữa trường CRTC và `idle-fence`. Mã sao chép pixmap rồi báo `IdleNotify` từ cùng lời gọi. `GLRenderer.onDrawFrame` chạy riêng khi Android vẽ. Đây là điểm cần xác minh khi có luồng thực tế của CIRCLEMATE. Chưa có bằng chứng game gửi `wait-fence` khác 0 hoặc lỗi bắt đầu ở XServer. [PresentExtension](https://github.com/brunodev85/winlator-app/blob/c2f4ad4534f4637b543a9a3b085e28f50cf6d01c/app/src/main/java/com/winlator/xserver/extensions/PresentExtension.java#L105-L132) · [GLRenderer](https://github.com/brunodev85/winlator-app/blob/c2f4ad4534f4637b543a9a3b085e28f50cf6d01c/app/src/main/java/com/winlator/renderer/GLRenderer.java#L98-L120)

Ca tham chiếu trên Xvfb đặt một pixmap xanh sau hàng rào chưa kích hoạt. Nó đòi vùng hiển thị vẫn đỏ và pixmap chưa được báo rảnh trước khi kích hoạt. Sau khi kích hoạt, nó đòi vùng hiển thị chuyển xanh và hàng rào rảnh được báo. Ca dùng X11 Present COPY và không cần DLL, game, DXVK hay driver mới. Khi sửa backend Android, dùng cùng kỳ vọng cho nhánh Present có hàng rào. Hàng đợi chờ phải trả quyền điều khiển socket cho các yêu cầu kích hoạt, và dọn yêu cầu khi cửa sổ hoặc phiên biến mất. Kiểm tra nhánh không dùng `wait-fence` riêng bằng luồng thực tế. [Ca tham chiếu](engine-windows/fixtures/present_wait_fence.py)

## Đường tích hợp bắt đầu từ Winlator 11.2

Ca đối chứng trên Find N3 dùng APK Winlator phát hành chính thức. Kiểm kê APK đã xác minh checksum và thấy Turnip 26.2.0, Box64 0.4.4, trong khi mã nguồn ghim theo tag đặt các phiên bản mặc định khác. Chỉ dùng phiên bản đọc trên thiết bị để ghi cấu hình có hiệu lực. Khi chọn thành phần cho Tung Player, xác minh mã nguồn tương ứng với từng bản dựng trước khi phân phối. [Ca đối chứng và bằng chứng CI](TEST_REPORT.md#ca-đối-chứng-circlemate-trên-find-n3)

Ảnh Wine Check 0.1.4 trên Find N3 xác nhận kết nối X11, ca glibc/x86-64 và trình nạp Wine 9.0. Chương trình Windows thoát mã 134 kèm lỗi thẻ con trỏ của Bionic. Dự án chuyển sang kiến trúc có Box64 chạy cùng glibc và đối chiếu XServer với Winlator 11.2 tại `c2f4ad4534f4637b543a9a3b085e28f50cf6d01c`. [Winlator 11.2](https://github.com/brunodev85/winlator/releases/tag/v11.2.0)

Trình khởi động `glibc_launcher.c` chạy GNU loader bằng danh sách đối số, đặt `--argv0` về đường dẫn trình khởi động để Box64 dùng cùng điểm vào khi tạo wineserver và tiến trình guest. Hai ELF host là file cùng thư mục với launcher. Trên Android, thiết kế đặt ELF thực thi vào vùng native do trình cài APK quản lý. Thư mục tìm thư viện được đặt riêng trong môi trường phiên. CI xác minh luồng tạo tiến trình trên Linux ARM64 và biên dịch launcher với Android NDK. Việc chạy loader trong sandbox của APK `targetSdk 35` còn cần xác minh trên Android.

Cây nguồn X11 JNI của Winlator được dựng riêng, giữ tên JNI để sau này có thể ghép với các lớp XServer. Bản vá chọn socket Unix abstract qua địa chỉ `@/tmp/.X11-unix/X<display>` và kiểm tra UID trước khi giao socket cho handler của Winlator. ABI native Linux kiểm tra việc chấp nhận client cùng UID, truyền byte và đóng descriptor khi `exec`. Phần Java cần tách `XServer` khỏi `XServerDisplayActivity`, rồi gắn renderer và input vào phiên Tung Player.

Audit đúng release đọc `rootfs.tzst` và `rootfs_patches.tzst` theo luồng. Kết quả không có thông tin phân phối hoặc thông báo giấy phép theo các đường dẫn được kiểm kê. Cả hai archive được giữ ở vai trò đối chứng. Nguồn glibc, Wine, Box64 và driver dùng để phát hành cần có hồ sơ riêng. [Bảng kiểm kê release](https://github.com/tunglai123123-collab/D-n/actions/runs/48453525875/artifacts/16358635619)

## Đối chiếu upstream

- Winlator chính có submodule `app`. Mẫu đọc là cây gốc `30aafbdb9eea47b92669201621e03cd2cf04540d` và cây ứng dụng `f8a211ce7fd776de9a2642b45d166016876eaa86` trên nhánh main. Đây là hai mốc khảo sát, chưa xác nhận trùng với cấu hình của APK Winlator 11.2. GitHub công bố SHA-256 cho cả APK Winlator ở trang release. Giá trị đó không xác minh riêng Wine, Box64, DXVK hay Turnip bên trong. [Nguồn gốc submodule](https://github.com/brunodev85/winlator/blob/30aafbdb9eea47b92669201621e03cd2cf04540d/.gitmodules) · [Winlator 11.2](https://github.com/brunodev85/winlator/releases/tag/v11.2.0)
- Winlator có thành phần launcher cấu hình môi trường Box64 và theo dõi tiến trình guest. Activity hiển thị liên kết XServer, renderer, thành phần âm thanh và input. Renderer Android được đọc dùng GLSurfaceView để trình bày các cửa sổ XServer. Đây là tầng hiển thị riêng với D3D11 → DXVK → Vulkan/Turnip ở guest. Cần đo cả hai tầng khi điều tra nhấp nháy. [Launcher](https://github.com/brunodev85/winlator-app/blob/f8a211ce7fd776de9a2642b45d166016876eaa86/app/src/main/java/com/winlator/xenvironment/components/GuestProgramLauncherComponent.java) · [Activity](https://github.com/brunodev85/winlator-app/blob/f8a211ce7fd776de9a2642b45d166016876eaa86/app/src/main/java/com/winlator/XServerDisplayActivity.java)
- Chỉ mục gói Winlator có Box64 0.3.5/0.3.7/0.4.5, DXVK tối đa 2.6.1 trong danh mục được đọc và Turnip 24.1.0/25.0.0/26.0.3. Các số liệu cho thấy lựa chọn có trong danh mục, chưa xác nhận một tổ hợp tương thích. Hướng ưu tiên là Wine x86-64 và Box64 với DXVK cho D3D11, sau đó thử một phiên bản Turnip tương thích Adreno 740. Xác minh PE của CIRCLEMATE trước để biết cần x64 hay thêm đường WoW64 x86. WineD3D là lựa chọn thử nghiệm sau khi có baseline, vkd3d chỉ cần khi D3D12 có yêu cầu. [Danh mục upstream](https://github.com/brunodev85/winlator/tree/30aafbdb9eea47b92669201621e03cd2cf04540d/installable_components)
- Tệp giấy phép Winlator và submodule dùng văn bản LGPL 2.1. Wine khai báo LGPL 2.1 hoặc mới hơn, Box64 MIT, DXVK zlib/libpng. Mesa dùng nhiều giấy phép theo tệp hoặc thành phần. Rà component native, patch, mã nguồn tương ứng, thông báo và nghĩa vụ phân phối theo artifact chốt. Manifest Winlator khai báo quyền mạng, bộ nhớ, âm thanh và dịch vụ. Tung Player chỉ bổ sung quyền khi có nhu cầu đã kiểm chứng. [Winlator LGPL](https://github.com/brunodev85/winlator-app/blob/f8a211ce7fd776de9a2642b45d166016876eaa86/LICENSE) · [Wine](https://github.com/wine-mirror/wine/blob/master/LICENSE) · [Box64](https://github.com/ptitSeb/box64/blob/main/LICENSE) · [DXVK](https://github.com/doitsujin/dxvk/blob/master/LICENSE) · [Mesa](https://docs.mesa3d.org/license.html)

## Phần đã triển khai

Module `:engine-windows` đọc cây SAF ở cấp thư mục đang chọn. Giới hạn 512 mục, tối đa 24 tệp .exe và khoảng 64 KiB phần đầu mỗi tệp. Dùng DOS/PE signature, cờ executable và magic để phân loại x86, x64, ARM64 hoặc kiến trúc chưa nhận diện. Thư mục có hậu tố `_Data` khớp tên tệp là dấu hiệu bố cục Unity. Nút **Tìm tệp chạy Windows** hiển thị kết quả thật và báo khi danh sách có thể thiếu. Quá trình đọc không gọi tiến trình con, không lưu hoặc gửi nội dung game, không cần quyền Android mới. Các tệp ở thư mục con chưa được quét.

## Điều kiện để chạy bản mẫu Windows

1. Chốt nguồn, tag/commit, kiến trúc, checksum của từng gói, giấy phép và mã nguồn/bản vá tương ứng cho Wine, Box64, lớp glibc, XServer, Turnip và DXVK. Chọn artifact có thể kiểm chứng hoặc dựng từ nguồn upstream, rồi trình bày kế hoạch tải và chạy để phê duyệt. Chưa tải APK, gói runtime hoặc binary.
2. Dựng đường hiển thị với ứng dụng Windows nhỏ tự viết, dùng staging riêng từng game và prefix riêng, định dạng đối số có cấu trúc, không dùng chuỗi shell từ dữ liệu game. Xác minh native có thể chạy theo giới hạn Android của Find N3. Tách quyền của guest với dữ liệu thư viện và dữ liệu nhạy cảm. Xác minh IPC, thời gian dừng, cleanup và Surface khi Activity đổi cấu hình.
3. Khi chương trình thử đã hiển thị và nhận chạm, mới chạy game Unity có quyền kiểm thử. Ghim hồ sơ game và kiểm tra hai tầng present theo quy trình một biến mỗi lần. Chỉ hiện điều khiển khi runtime báo có hỗ trợ.

## Xác minh

Đã đọc giấy phép và mã nguồn upstream qua GitHub. Hai ca test PE có mã nguồn, chưa chạy Gradle hoặc kiểm thử Android cho thay đổi này. Bản 0.2.0 đã build công khai trước đó không có tính năng quét PE. Mã Giai đoạn 2 đang ở workspace, chưa được đưa lên GitHub hoặc đóng gói APK.

## Phiếu xác minh gói ứng viên

Cây Winlator `30aafbdb9eea47b92669201621e03cd2cf04540d` ghim submodule app tại `a030f552f452158a2db64fdb32b490fa19c0b48d`, khác mốc main dùng để đọc luồng hiển thị ở trên. Tại commit được ghim, app khai báo Wine custom 10.10, Box64 mặc định 0.4.4 và Turnip mặc định 26.2.0. Cây gói tùy chọn có phiên bản khác. Không suy ra rằng Wine upstream 10.10 có cùng bản vá với Wine custom hoặc các ứng viên dưới đây đã chạy cùng nhau. [WineInfo](https://github.com/brunodev85/winlator-app/blob/a030f552f452158a2db64fdb32b490fa19c0b48d/app/src/main/java/com/winlator/core/WineInfo.java) · [DefaultVersion](https://github.com/brunodev85/winlator-app/blob/a030f552f452158a2db64fdb32b490fa19c0b48d/app/src/main/java/com/winlator/core/DefaultVersion.java)

| Gói ứng viên | Dung lượng metadata | Git blob SHA-1 từ cây Winlator |
| --- | ---: | --- |
| `installable_components/box64/box64-0.4.5.tzst` | 4.589.488 byte | `a0e7e320cee418c9c0c66300c48e915e09d20a2d` |
| `installable_components/dxvk/dxvk-2.6.1.tzst` | 4.659.590 byte | `4b45c10af3af7d8234315d792b0d611afe4305d3` |
| `installable_components/turnip/turnip-26.0.3.tzst` | 2.427.686 byte | `8655a105d2140ee63526f03346db4a74db1e4a52` |

Git blob SHA-1 nhận diện đối tượng Git gồm cả header blob. SHA-256 của nội dung ba gói sẽ được tính riêng nếu được phép tải. GitHub Releases của DXVK v2.6.1 hiện trả trường digest rỗng cho tarball upstream. Hỏi release theo tag Box64 v0.4.5 trả HTTP 404, nên cần đối chiếu commit và nguồn dựng của gói Winlator trước khi quyết định phân phối. [Kho gói Winlator đã ghim](https://github.com/brunodev85/winlator/tree/30aafbdb9eea47b92669201621e03cd2cf04540d/installable_components) · [DXVK v2.6.1](https://github.com/doitsujin/dxvk/releases/tag/v2.6.1)

Phạm vi xin duyệt tiếp theo là tải đúng ba gói từ commit trên về workspace Cloud để so dung lượng, xác minh Git blob, tính SHA-256 và kiểm tra danh mục/giấy phép bằng công cụ sẵn có. Tổng dung lượng theo metadata khoảng 11,7 MB. Rủi ro chính là archive chứa đường dẫn hoặc liên kết bất thường và binary thiếu mã nguồn tương ứng. Việc đọc danh mục cần giới hạn kích thước và số mục, không thực thi binary. Gói Wine custom, cài APK, chạy runtime và phân phối chưa thuộc bước này.

## Kết quả kiểm tra ba gói đã được phê duyệt

Cả ba gói lấy qua kết nối GitHub ở commit `30aafbdb9eea47b92669201621e03cd2cf04540d`. Dung lượng và Git blob SHA-1 tính lại từ nội dung khớp bảng trên. Lưu tệp kiểm toán trong `runtime-audit/downloads/` của workspace Cloud. Các tệp này không thuộc mã nguồn phát hành hay APK.

| Gói | SHA-256 tính từ nội dung | Kết quả đọc danh mục |
| --- | --- | --- |
| Box64 0.4.5 | `ba9e8acb06b9d8a33b8c8fadda6b2790b313ee38659232b59c0752ae00209911` | 4 thư mục, 1 ELF ARM64. Luồng TAR 31.006.720 byte. |
| DXVK 2.6.1 | `29a198dbc4a9e58519d4942a3725850ed23ccac36ee92d73415d5c0528a3e4b8` | 3 thư mục, 5 DLL x64 trong `system32` và 5 DLL x86 trong `syswow64`. Luồng TAR 28.139.520 byte. |
| Turnip 26.0.3 | `085e05496ccf5056249d96f59f51d1ec3521fe52106e7926ad08c00dbe75c9c1` | 6 thư mục, 1 ELF ARM64 và 1 ICD JSON khai báo Vulkan 1.4.318. Luồng TAR 15.237.120 byte. |

Đọc TAR theo luồng với giới hạn 128 MiB giải nén và 4.096 mục mỗi gói. Zstandard đọc hết ba frame thành công. Không thấy đường dẫn tuyệt đối hoặc thoát gốc trong **tên mục TAR**, mục trùng sau chuẩn hóa, symlink, hardlink, tệp đặc biệt hay bit quyền đặc biệt. Các kiểm tra này đánh giá cấu trúc archive. Chưa chạy binary, cài APK hay kiểm thử driver.

**Ràng buộc tích hợp phát hiện từ dữ liệu:** ELF Box64 khai báo trình nạp `/data/data/com.winlator/files/rootfs/lib/ld-linux-aarch64.so.1` cùng các thư viện glibc. ICD Turnip trỏ tới `/data/data/com.winlator/files/rootfs/lib/libvulkan_freedreno.so`. ELF Turnip cần thêm các thư viện trong môi trường Linux, gồm libdrm, XCB và glibc. Tung Player có application ID `vn.tung.player` và không có rootfs đó. Vì vậy các gói này chưa thể ghép vào APK rồi chạy độc lập. Cần chọn bản dựng phù hợp namespace, trình nạp và rootfs của Tung Player, hoặc tự dựng từ mã nguồn và bản vá đã xác minh.

**Giấy phép:** Không thấy tệp LICENSE, COPYING, COPYRIGHT hoặc NOTICE trong cả ba danh mục archive. Giấy phép dự án upstream đã ghi trong phần đối chiếu. Cần xác định mã nguồn, bản vá và điều khoản cụ thể của bản dựng, kèm thông báo và nghĩa vụ phân phối trước khi đóng gói. Git blob khớp xác nhận tệp giống đối tượng ở commit đã ghim. SHA-256 tính tại chỗ dùng để ghim lại những byte đã kiểm tra.

**Bước tiếp theo:** Xác định nguồn và cấu hình dựng của Wine custom 10.10, glibc/rootfs và Box64/Turnip. Chốt một đường tích hợp có thể tái lập, kiểm tra giấy phép, rồi xin duyệt riêng công cụ và artifact cần để dựng hoặc chạy chương trình Windows mẫu trên thiết bị thử nghiệm.

## Nguồn Wine custom và tiêu chí tích hợp

Đã tìm thấy [Wine 10.10 custom của Winlator](https://github.com/brunodev85/wine-10.10-custom/tree/2b9afc38d9531d384f038bbaaf3f637e515fb297). Commit khảo sát `2b9afc38d9531d384f038bbaaf3f637e515fb297` có sửa đổi X11 liên quan sự kiện nút chuột. Kho công bố mã nguồn theo LGPL 2.1 hoặc mới hơn. Chưa tìm được mối liên hệ có thể xác minh từ commit này đến binary Wine cụ thể trong rootfs Winlator. Wine upstream 10.10 tham chiếu commit `885446556ce443b496e368b8f2c68807dcc7df0f`. Hai kho cần được ghi riêng trong hồ sơ nguồn. [Wine upstream 10.10](https://github.com/wine-mirror/wine/tree/885446556ce443b496e368b8f2c68807dcc7df0f)

Cây ứng dụng Winlator đã ghim công bố `rootfs.tzst` 65.254.618 byte, Git blob `3276da2f280707ccfded5dd76181e7bf7a53ec6e`, và `rootfs_patches.tzst` 4.174.031 byte, Git blob `5d2ce398eb79f425da09a31e5cd47550df9b8884`. Đây là dữ liệu metadata. Hai archive không thuộc ba gói đã kiểm tra. Trình cài upstream đặt Wine ở `/opt/wine` và có xử lý DLL x64/x86 riêng. Launcher thiết lập thư viện Linux và socket nội bộ cho dịch vụ bộ nhớ dùng chung. Không thể thay thế rootfs bằng ba archive đồ họa và Box64. [RootFSInstaller](https://github.com/brunodev85/winlator-app/blob/a030f552f452158a2db64fdb32b490fa19c0b48d/app/src/main/java/com/winlator/xenvironment/RootFSInstaller.java) · [Launcher](https://github.com/brunodev85/winlator-app/blob/a030f552f452158a2db64fdb32b490fa19c0b48d/app/src/main/java/com/winlator/xenvironment/components/GuestProgramLauncherComponent.java)

Có [fork Box64 của Winlator](https://github.com/brunodev85/box64/tree/e354b32f31324624310a88b26617228256a8d8a2), nhưng tag 0.4.5 không được tìm thấy ở cả fork lẫn upstream khi kiểm tra. Đường tái lập khả thi hơn là ghim nguồn 0.4.4 có tag, commit `2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a`, sau đó chốt rõ patch cần thiết và dựng trong môi trường cô lập. Build candidate DXVK upstream `2b1a284f8453baa2bd193709b67e5183074c74ba` và Mesa 26.0.3 `3f173c02d169ccc38c88fea9d58ce46ee1cf8d55` chỉ là các mốc nguồn. Chúng chưa chứng minh tương đương binary Winlator. [Box64 0.4.4](https://github.com/ptitSeb/box64/tree/2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a) · [DXVK](https://github.com/doitsujin/dxvk/tree/2b1a284f8453baa2bd193709b67e5183074c74ba) · [Mesa](https://gitlab.freedesktop.org/mesa/mesa/-/tags/mesa-26.0.3)

Winlator 11.2 khai báo target SDK 28. Tung Player giữ target SDK 35. Tích hợp cần thiết kế launcher native hợp lệ với giới hạn Android về thực thi tệp trong vùng dữ liệu ghi được, thay vì dựa vào hành vi chạy binary giải nén của bản target cũ. Bản mẫu đầu tiên chỉ cần Wine x64, một host engine ARM64, đường hiển thị và input. DXVK/Turnip được thêm sau khi chương trình Windows thử hiển thị và nhận chạm. Dùng folder URI và ID tài liệu SAF để giữ lựa chọn EXE, xác minh lại quyền và header trước khi staging. Các phiên chơi chỉ được báo sẵn sàng khi engine, gói runtime, kiến trúc và thiết bị đều được xác minh. [Android 10: chạy tệp trong thư mục ứng dụng](https://developer.android.com/about/versions/10/behavior-changes-10#execute-permission)

## Chương trình kiểm tra hiển thị và thao tác chạm

Đã tự dựng chương trình Win64 GUI tối thiểu từ `engine-windows/fixtures/display-smoke-x64.S` bằng GNU assembler và linker sẵn có trên Cloud. Chương trình hiển thị hộp thoại Windows và thoát với mã 0 khi nhận nút OK, mã 1 nếu không nhận được IDOK. Bản kiểm tra chỉ import `USER32.dll!MessageBoxA` và `KERNEL32.dll!ExitProcess`. Không tải EXE từ Internet và không thực thi chương trình trong bước này.

```sh
mkdir -p build/windows-smoke
as --64 engine-windows/fixtures/display-smoke-x64.S -o build/windows-smoke/display-smoke-x64.o
ld -mi386pep --subsystem windows --image-base 0x140000000 --entry tung_smoke_start \
  --no-insert-timestamp --disable-reloc-section \
  -o build/windows-smoke/display-smoke-x64.exe build/windows-smoke/display-smoke-x64.o
```

`file` và `objdump` xác nhận định dạng PE32+ GUI x86-64, entry point và hai import dự kiến. Hai lần dựng tạo cùng byte, SHA-256 `6b87de3afc1132256247acfc9161a03d401420267750ce2a24a15214ee7d75b9`. Khi có runtime ARM64, chạy mẫu trong phiên test riêng. Quan sát hộp thoại xuất hiện, chạm OK và xác nhận tiến trình kết thúc mã 0. Ca này kiểm tra cửa sổ và input, chưa đo Direct3D hoặc Vulkan.

## Kiểm tra Box64 0.4.4 trên ARM64

Workflow `runtime-arm64.yml` dùng mã nguồn Box64 tại commit `2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a`, Android NDK 28.2.13676358, CMake 3.22.1 và đích arm64-v8a/API 26. Lần dựng upstream nguyên bản biên dịch đến `src/libtools/threads.c` và dừng do thiếu `pthread_attr_getinheritsched`, `pthread_attr_setinheritsched`, `pthread_mutexattr_getprotocol` và `pthread_mutexattr_setprotocol` trên Bionic. Bản vá của Tung Player xử lý riêng Android không có Termux, trả `ENOTSUP` ở bốn hàm này và giữ nguyên đường glibc/Termux. Cấu hình giữ địa chỉ tải linh hoạt. Workflow kiểm tra ELF AArch64 kiểu DYN, Android linker64, phụ thuộc phiên bản glibc, RPATH/RUNPATH và căn trang 16 KiB. [Log lần chưa vá](https://github.com/tunglai123123-collab/D-n/actions/runs/48351998951)

Workflow `runtime-linux-arm64.yml` dựng cùng commit Box64 trên runner ARM64 có glibc. Fixture ELF Linux x86-64 tự viết chỉ ghi chuỗi bằng syscall `write` rồi `exit`. Đã kiểm tra file và chạy fixture trực tiếp trên máy x86-64 để xác minh đầu ra và mã thoát. Đối chứng trên ARM64 cần kiểm tra cùng đầu ra khi chạy qua Box64. Ca này tách lỗi dịch lệnh khỏi sự khác biệt Bionic/glibc. Nó không dùng Wine, Windows, XServer, thiết bị Android hay file game.

### Kết quả đối chứng và bản kiểm tra Android

- Đối chứng Linux ARM64 đã **đạt**. CI dựng Box64 từ commit đã ghim, kiểm tra SHA-256 của ELF guest tự viết, chạy guest qua Box64 với dynarec bật ở cấu hình và so đầu ra theo từng byte. Tiến trình thoát 0. Báo cáo ghi kết quả ca dịch lệnh cơ bản trên glibc, chưa chứng minh tương thích Wine. [Run Linux ARM64](https://github.com/tunglai123123-collab/D-n/actions/runs/48352630677) · [Báo cáo ELF](https://github.com/tunglai123123-collab/D-n/actions/runs/48352630677/artifacts/16309532140)
- Lần Android sau bản vá pthread đi tiếp đến `src/steam.c` và dừng vì API 26 không có khai báo `glob` / `globfree`. Bionic ghi hai API này bắt đầu từ 28. Chỉ nâng mức tối thiểu của probe Android lên 28. Preview vẫn min SDK 26 và cả hai giữ target SDK 35. [Header Bionic](https://github.com/aosp-mirror/platform_bionic/blob/android-15.0.0_r1/libc/include/glob.h) · [Log Android API 26 sau bản vá pthread](https://github.com/tunglai123123-collab/D-n/actions/runs/48352862006)
- Module `:runtime-probe` chỉ được thêm khi chạy với `-Pbox64Probe=true`. Bản kiểm tra dùng mã gói `vn.tung.player.runtimeprobe`. Box64 được dựng từ nguồn và đặt trong thư mục native do trình cài APK quản lý. Ứng dụng mở đúng binary đó với tham số là fixture x86-64 do dự án dựng, lưu tạm trong cache riêng. Chạy interpreter và dynarec ở hai lượt riêng, giới hạn thời gian ở 10 giây mỗi lượt và đầu ra ở 4 KiB. Không nhận tệp EXE hay tham số ngoài và không xin quyền mạng hoặc quyền thư mục game.
- Android API 28 đã **build đạt**. Kiểm tra ELF xác nhận AArch64 DYN, trình nạp `/system/bin/linker64`, căn các segment LOAD ở 16 KiB, không có RPATH/RUNPATH hoặc phụ thuộc phiên bản `GLIBC_`. CI đóng gói riêng APK debug `vn.tung.player.runtimeprobe`, kiểm chữ ký, ABI arm64-v8a và đối chiếu từng tệp host, guest và giấy phép với đầu vào dựng. Chưa chạy APK trên Find N3. [Lần dựng đã đạt](https://github.com/tunglai123123-collab/D-n/actions/runs/48353729657) · [APK kiểm tra và checksum](https://github.com/tunglai123123-collab/D-n/actions/runs/48353729657/artifacts/16309950819) · [Báo cáo ELF Android](https://github.com/tunglai123123-collab/D-n/actions/runs/48353729657/artifacts/16309985699)

### Kết quả Box64 từ Find N3

Bản Runtime Check 0.1.0 đã chạy fixture Linux x86-64 với cả hai cấu hình trên điện thoại do người dùng kiểm tra. Dựa trên nhánh hiển thị của app, hai lượt đã thoát mã 0 và có marker của fixture. Cảnh báo Box64 gọi `lscpu` làm app báo nhầm vì bản này gộp hai luồng đầu ra. Bản 0.1.1 tách stdout/stderr và vẫn giữ điều kiện marker chính xác cùng mã thoát 0. Thử nghiệm này không xác định liệu tất cả lệnh ở lượt bật dynarec có được dịch động hay có đoạn chạy interpreter. Cần xác minh bước chạy Wine và hiển thị Windows riêng. [Nguồn gọi lscpu](https://github.com/ptitSeb/box64/blob/2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a/src/os/sysinfo.c)

## Kiểm toán rootfs và ca Windows trên Linux ARM64

Archive rootfs Winlator chính thức đã được đọc theo luồng trong runner CI. Dung lượng nén 65.254.618 byte khớp Git blob đã ghim. SHA-256 là `aeea2938cc63b0708cb2da999b5a0e3915229b6ab4eac13de061c87f34ffc1dc`. Danh mục có 2.899 tệp thường, 158 thư mục, 252 symlink và 1.662 tệp trong `opt/wine`. Không thấy thông báo giấy phép theo tên kiểm tra, metadata hệ điều hành hoặc cơ sở dữ liệu dpkg trong các đường dẫn đã dò. CI không giải nén nội dung ra cây tệp hay khởi chạy binary. Chỉ JSON danh mục được công bố. Rootfs này chưa đủ dữ liệu để xác định các thành phần và mã nguồn tương ứng cho bản phát hành Tung Player. [Báo cáo rootfs](https://github.com/tunglai123123-collab/D-n/actions/runs/48357600558/artifacts/16309018894)

CI đối chứng Windows chạy trên runner Linux ARM64. Wine x86-64 đến từ kho gói Ubuntu Noble đã xác thực chữ ký và được giải gói riêng trong workspace runner. Box64 dựng từ commit đã ghim. Fixture PE32+ là chương trình do dự án viết. Xvfb tạo màn hình riêng chỉ nghe kết nối cục bộ. Ca thử yêu cầu quan sát đúng tiêu đề cửa sổ, gửi Return bằng XTest và chờ Wine thoát mã 0. Kết quả của ca này chỉ đánh giá Windows qua Wine/Box64 trên ARM64 Linux, riêng với kiểm tra launcher và dựng Surface trên Android. [Workflow đối chứng Wine](https://github.com/tunglai123123-collab/D-n/actions/workflows/runtime-wine-arm64.yml)

### Windows mẫu đã chạy qua Wine và Box64 trên Linux ARM64

[Run 48363804474](https://github.com/tunglai123123-collab/D-n/actions/runs/48363804474) đạt ở cả hai nhánh. Nhánh Linux ARM64 dùng Box64 commit `2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a` ở chế độ interpreter (`BOX64_DYNAREC=0`) và Wine Ubuntu `9.0~repack-4build3` x86-64. Runner tạo prefix, quan sát đúng cửa sổ của chương trình Windows x64 tự viết, gửi Return qua XTest và nhận mã thoát 0. Lượt bật dynarec trước đó dừng mã 137 ở giai đoạn khởi tạo Wine. Mã đó chưa đủ xác định nguyên nhân. [Bằng chứng ARM64](https://github.com/tunglai123123-collab/D-n/actions/runs/48363804474/artifacts/16313122859)

Đây là bằng chứng Wine có thể chạy ứng dụng Windows có cửa sổ qua Box64 trên ARM64 dùng glibc. CI hiển thị bằng Xvfb trên Linux. Đường Wine, quản lý socket X11, Surface và input trên Android vẫn chưa được tích hợp hay xác minh. Preview Android hiện tại không đóng gói các gói Wine/Ubuntu hoặc Winlator rootfs đã kiểm tra. CIRCLEMATE và Direct3D chưa nằm trong ca thử này.

## Wine Check Android: thử Win64 dòng lệnh

`:wine-probe` chỉ có khi truyền `-PwineProbe=true`. Mã gói riêng là `vn.tung.player.wineprobe`. App chỉ mở Box64 trong native library directory do trình cài APK quản lý, rồi đưa đường dẫn Wine và fixture PE32+ do dự án viết vào danh sách đối số cố định. Fixture gọi `GetStdHandle`, `WriteFile` và `ExitProcess`, không yêu cầu màn hình X11, tệp game hoặc Internet. App kiểm tra phiên bản Wine trước khi chạy mẫu, bắt stdout/stderr riêng, giới hạn thời gian và khởi tạo một prefix riêng cho mỗi lượt. Khởi chạy interpreter theo kết quả Linux ARM64 đã đạt.

CI dùng bộ Ubuntu Wine 9.0 amd64 từ kho ký số đã qua ca Wine Linux. Mã nguồn tương ứng được lấy từ chỉ mục nguồn Ubuntu vào artifact riêng trước khi xuất APK. APK đính kèm danh mục package, SHA-256 của các DEB, thông báo giấy phép, giấy phép Box64 và liên kết artifact nguồn. Host Box64 được lấy từ APK Runtime Check đã ký và kiểm tra lại ARM64/linker64. ZIP runtime đã chuẩn hóa về tệp thường. Đọc asset trên Android đặt giới hạn 768 MiB và 25.000 mục, từ chối đường dẫn thoát gốc và tệp trùng, đổi tên thư mục staging sau khi giải gói đủ. Có khả năng lưu runtime đã chuẩn bị trong không gian riêng của app.

[Run 48367530945](https://github.com/tunglai123123-collab/D-n/actions/runs/48367530945) đã chạy cả mẫu cửa sổ và mẫu dòng lệnh Windows x64 qua Wine/Box64 trên Linux ARM64. `tung-player-wine-win64-ok` xuất hiện và lệnh thoát mã 0. Ca này chứng minh fixture và bộ gói Linux, chưa xác nhận Wine chạy qua Box64 Bionic trên Find N3.

[Wine Check Android 0.1.0 đã build và ký debug thành công](https://github.com/tunglai123123-collab/D-n/actions/runs/48369545347/artifacts/16315739614). [Mã nguồn tương ứng Ubuntu](https://github.com/tunglai123123-collab/D-n/actions/runs/48369545347/artifacts/16315109313) được xuất cùng workflow. Job đã kiểm tra checksum, nội dung APK và unit test bộ giải gói. Trên Find N3, mở **Tung Player Wine Check** và chọn **Chạy mẫu Windows**. Nếu chạy thành công, app cần ghi nhận kết quả console Win64 và mã thoát 0. Chưa có kết quả vật lý cho bản này.

### Sửa linker sau ca Find N3 đầu tiên

Ảnh Wine Check 0.1.0 xác định lỗi thiếu `my___libc_start_main` ở relocation của `wine64`, trước khi nạp mẫu Windows. Box64 target Android cần hỗ trợ hai ABI khởi động guest, vì có cả ELF Bionic và ELF glibc x86-64. Bản vá `box64-bionic-glibc-entrypoint.patch` giữ triển khai `my___libc_init` và biên dịch cả triển khai `my___libc_start_main` đã có sẵn upstream. Native host được dựng trong cùng run đóng gói, với gate cho dynamic symbol table, ABI và checksum. Launcher Android vẫn dùng `/system/bin/linker64` cho native host; riêng Wine x86-64 do Box64 xử lý. Chưa xác nhận giai đoạn sau linker trên thiết bị.

### Sửa ABI `errno` cho guest glibc trên Android

Box64 nguyên bản khai báo `GO(__errno_location, pFv)` nên tìm tên đó ở libc của host. Với Bionic, `errno` là `(*__errno())` và mỗi luồng có một giá trị riêng. Bản vá mới dùng `GOM` dưới `ANDROID` để đưa lời gọi của guest vào hàm `my___errno_location`, trả về `&errno` của luồng hiện tại. Linux glibc tiếp tục dùng ký hiệu gốc. Dữ liệu `readelf` xác nhận chính `libunwind.so.8` Ubuntu cần `__errno_location@GLIBC_2.2.5`. [Khai báo Box64](https://github.com/ptitSeb/box64/blob/2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a/src/wrapped/wrappedlibc_private.h#L318) · [Triển khai Bionic](https://github.com/aosp-mirror/platform_bionic/blob/android-15.0.0_r1/libc/bionic/__errno.cpp)

`wrappedlzma` của Box64 thử `dlopen` tên native đi kèm tên ABI Linux. Wine Check đặt `BOX64_EMULATED_LIBS=liblzma.so.5`, cho phép loader chọn bản amd64 trong chính bundle Ubuntu. App chạy fixture Linux trước để phân biệt lỗi TLS, lỗi nạp liblzma/libunwind và lỗi khởi động Wine. Kết quả đạt yêu cầu marker nguyên dòng trên stdout cùng exit 0. [Wrapper liblzma](https://github.com/ptitSeb/box64/blob/2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a/src/wrapped/wrappedlzma.c) · [Cấu hình Box64](https://github.com/ptitSeb/box64/blob/2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a/docs/USAGE.md)

ELF từ gói Ubuntu cho thấy `wine64` cần `libc.so.6`. `ntdll.so` cần `libunwind.so.8` và `libc.so.6`. `libunwind.so.8` khai báo `libc.so.6`, `ld-linux-x86-64.so.2` và `liblzma.so.5`. Box64 phân giải ký hiệu libc cho guest. Bản `liblzma.so.5` x86-64 thực hiện phần giải nén và cũng cần `libc.so.6`. [Báo cáo ELF guest](https://github.com/tunglai123123-collab/D-n/actions/runs/48386247132/artifacts/16323664941)

### Điều kiện cho ca cửa sổ Android

Submodule được Winlator ghim tại `a030f552f452158a2db64fdb32b490fa19c0b48d` dùng `XServerComponent` lắng nghe socket Unix qua JNI/epoll, rồi đưa nội dung cửa sổ sang `XServerView` và `GLRenderer`. Launcher upstream cấu hình `DISPLAY=:0` cùng thư viện và socket của rootfs. Tung Player đang dùng Wine Ubuntu và Box64 Bionic, vì vậy cần kiểm thử riêng việc client X11 tìm đúng socket trong thư mục phiên và đường truyền dữ liệu vẽ từ XServer đến Surface Android. Dùng socket cục bộ và tránh cấp quyền Internet cho ca mẫu. [Socket X11](https://github.com/brunodev85/winlator-app/blob/a030f552f452158a2db64fdb32b490fa19c0b48d/app/src/main/java/com/winlator/xconnector/UnixSocketConfig.java) · [Native XServer](https://github.com/brunodev85/winlator-app/blob/a030f552f452158a2db64fdb32b490fa19c0b48d/app/src/main/cpp/winlator/CMakeLists.txt) · [XServerView](https://github.com/brunodev85/winlator-app/blob/a030f552f452158a2db64fdb32b490fa19c0b48d/app/src/main/java/com/winlator/widget/XServerView.java)

Thứ tự kiểm tra là client X11 kết nối socket riêng, Wine tạo cửa sổ mẫu, Surface hiển thị pixel của mẫu, input đóng đúng cửa sổ và tiến trình phiên được dọn. Gắn thử nghiệm gập/mở sau khi màn hình mẫu hoạt động, giữ tiến trình guest khi Surface được tạo lại. Nếu dùng nguồn XServer từ Winlator, ghi các phần JNI/render được lấy, giấy phép theo tệp và mã nguồn tương ứng. Sau khi ca cửa sổ đạt trên Find N3 mới dùng cấu hình DXVK và Turnip có phiên bản ghim cho CIRCLEMATE.

### Socket X11 trên Android

Wine Check 0.1.3 cấp tên `@/tmp/.X11-unix/X<display>` ngẫu nhiên cho từng ca kiểm tra qua `LocalServerSocket`. Dấu `@` biểu thị namespace abstract của Linux. Android trả credential UID của peer để app chỉ nhận chương trình cùng UID. Fixture ELF x86-64 kết nối qua Box64, gửi 12 byte mở phiên X11 và kiểm tra phản hồi `SetupFailed` với lý do dành riêng cho phép thử. App kiểm tra đồng thời marker, mã thoát 0 và việc hoàn tất handshake phía Android. Giao thức cố ý dừng ở phản hồi mở phiên.

CI chạy cùng ELF qua một socket abstract trung gian đến Xvfb chỉ nghe Unix. Kết nối này cho phép kiểm thử cửa sổ Wine, lấy pixel và gửi Enter qua đúng loại địa chỉ đã chọn cho Android. Trình chuyển tiếp CI dùng luồng byte và không chuyển descriptor DRI3. Bước nối XServer Android thật cần giữ credential theo UID và triển khai việc truyền buffer, đồng bộ vòng đời Surface cùng input của backend được chọn. Connector upstream Winlator đang dùng đường dẫn filesystem và cần thay đổi cơ chế bind/accept nếu chọn namespace abstract. [LocalServerSocket AOSP](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-15.0.0_r1/core/java/android/net/LocalServerSocket.java) · [Connector Winlator](https://github.com/brunodev85/winlator-app/blob/a030f552f452158a2db64fdb32b490fa19c0b48d/app/src/main/cpp/winlator/src/xconnector_epoll.c)

### Hai import của `ntdll.so` trên Bionic

`__assert_fail(assertion, file, line, function)` của glibc kết thúc tiến trình khi điều kiện assertion sai. Bản vá Android dùng wrapper `my___assert_fail` gọi `__assert2(file, line, function, assertion)` của Bionic, giữ hành vi kết thúc và thứ tự trường chẩn đoán. `__getdelim` của guest cần giao diện POSIX hiện có dưới tên `getdelim` của Bionic. Box64 đăng ký alias giữ signature `lFppiS` cùng cơ chế chuyển đổi `FILE*` sẵn có. [Assertion Bionic](https://github.com/aosp-mirror/platform_bionic/blob/android-15.0.0_r1/libc/include/assert.h) · [Stdio Bionic](https://github.com/aosp-mirror/platform_bionic/blob/android-15.0.0_r1/libc/include/stdio.h) · [Bộ phân giải alias của Box64](https://github.com/ptitSeb/box64/blob/2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a/src/librarian/library.c#L1076)

CI so các import `GLIBC_*` của `wine64`, `ntdll.so`, `libunwind`, `liblzma` và `wineserver64` với export thật của host Box64, đăng ký libc sau tiền xử lý và stub Bionic API 28/35. Bảng `android-libc-audit.tsv` ghi ánh xạ tìm được, mục dùng đường khác ngoài bảng libc (`other`) và ứng viên cần kiểm tra thêm (`review`). Phép thử trên Find N3 xác minh loader và hành vi thực của các ánh xạ trong sandbox Android.

Bản đồ đầu phát hiện `wineserver64` còn dùng `__ctype_b_loc` và `__ctype_tolower_loc`. Bản Android tạo bảng 384 mục với định dạng glibc từ phân loại ký tự theo byte của Bionic. Bảng giữ EOF, hỗ trợ chỉ số `signed char` âm và mã hóa bit phân loại theo thứ tự byte mạng. `secure_getenv` được nối rõ vào Box64, dùng `AT_SECURE` và so UID/GID thực với hiệu lực trước khi đọc biến môi trường. Nếu trạng thái AT_SECURE không đọc được, wrapper trả `NULL`. [Ctype Bionic](https://github.com/aosp-mirror/platform_bionic/blob/android-15.0.0_r1/libc/include/ctype.h) · [Auxiliary vector Bionic](https://github.com/aosp-mirror/platform_bionic/blob/android-15.0.0_r1/libc/bionic/getauxval.cpp)

### Thư mục socket của Wine Ubuntu

Wine Ubuntu Noble `9.0~repack-4build3` chứa `TMPDIR`, `%s/wine-XXXXXX` và `%s/wineserver` trong cả `ntdll.so` và `wineserver64`. Đường `/tmp/.wine-<uid>` của Wine upstream thuộc một cách dựng khác. Wine Check cấp `TMPDIR` riêng cho mỗi phiên bằng `ProcessBuilder`. Nó để gói Ubuntu tạo thư mục và tệp chỉ vị trí trong prefix theo cơ chế sẵn có. Bản thử nghiệm chuyển hướng đường dẫn của upstream đã được gỡ sau khi kiểm tra binary Ubuntu. [Bằng chứng ELF Ubuntu](https://github.com/tunglai123123-collab/D-n/actions/runs/48449365213/artifacts/16355632715) · [Mã nguồn Wine upstream](https://github.com/wine-mirror/wine/blob/wine-9.0/dlls/ntdll/unix/server.c#L1244)
