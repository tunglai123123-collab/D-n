# Tung Player · Giai đoạn 2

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
