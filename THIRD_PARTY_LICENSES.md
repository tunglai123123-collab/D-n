# Thành phần bên thứ ba trong Wine Check

| Thành phần | Phiên bản và giấy phép | Bằng chứng đi kèm |
| --- | --- | --- |
| Box64 | `2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a`, MIT | `assets/BOX64-LICENSE.txt`, bản vá Bionic trong repo, SHA-256 của host trong SBOM |
| Wine Ubuntu Noble amd64 | `9.0~repack-4build3`, dự án Wine dùng LGPL 2.1 hoặc mới hơn. Đọc thông báo Ubuntu cho các tệp có giấy phép khác. | `assets/ubuntu-notices/wine64.txt`, `assets/ubuntu-notices/libwine.txt`, mã nguồn và Debian patch trong artifact `wine-check-corresponding-source` |
| Các gói Ubuntu khác | Phiên bản và mã nguồn tương ứng theo từng DEB, giấy phép theo thông báo của nhà đóng gói | `assets/wine-provenance.json`, `assets/ubuntu-notices/`, `wine-runtime.cdx.json` và artifact nguồn |

SBOM mô tả các đầu vào runtime của APK debug. Một số DEB cung cấp nhiều tệp và quy trình đóng gói chỉ lấy các đường dẫn runtime được khai báo. Dùng thông báo Ubuntu để xác định giấy phép của từng tệp. Kiểm tra lưu trữ mã nguồn tương ứng trước khi phân phối release. [Box64](https://github.com/ptitSeb/box64/blob/2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a/LICENSE) · [Workflow Wine Check](https://github.com/tunglai123123-collab/D-n/blob/main/.github/workflows/runtime-wine-arm64.yml)

## Baseline Winlator 11.2

`winlator-11.2-present-trace.patch` sửa `GLRenderer` và `PresentExtension` từ cùng commit Winlator đã ghim, với điều kiện LGPL 2.1 của cây upstream. Mã trợ giúp `PresentFrameTrace.java` nằm trong kho Tung Player và được ghép cùng bản vá khi dựng backend chẩn đoán. [Mã và bản vá](WINDOWS_RUNTIME.md#điều-tra-nhấp-nháy-ở-đường-xuất-hình)

CI dựng JNI từ `app/src/main/cpp/winlator` của `brunodev85/winlator-app` tại `c2f4ad4534f4637b543a9a3b085e28f50cf6d01c`, cùng `winlator-11.2-android-x11.patch` và `tung_x11_socket.h`. Kho nguồn kèm LGPL 2.1. Bản phân phối backend cần giữ giấy phép, thông báo bản quyền, nguồn của phần đã sửa và điều kiện liên kết tương ứng. Hai archive Winlator dùng để kiểm kê; danh mục release chưa đủ để gắn từng binary với nguồn và thông báo giấy phép tương ứng. [Giấy phép Winlator 11.2](https://github.com/brunodev85/winlator-app/blob/c2f4ad4534f4637b543a9a3b085e28f50cf6d01c/LICENSE) · [Danh mục archive](https://github.com/tunglai123123-collab/D-n/actions/runs/48453525875/artifacts/16358635619)
