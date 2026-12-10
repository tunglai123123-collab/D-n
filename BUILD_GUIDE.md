# Dựng Tung Player trên GitHub Actions

## Preview

Workflow `android-debug.yml` dựng ứng dụng thư viện Android. Dùng JDK 17, Gradle 8.9 và Android SDK 35. Bản debug dùng mã gói `vn.tung.player.preview`.

## Wine Check

Mở workflow **Wine Windows dialog on Linux ARM64** và xem run của commit cần kiểm tra. Job Android dựng Box64 ARM64 bằng Android NDK `28.2.13676358`, CMake `3.22.1` và API 28. Box64 được lấy từ commit `2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a` rồi áp dụng các bản vá Bionic trong `engine-windows/patches`. Workflow phân giải gói amd64 từ kho Ubuntu Noble đã xác thực chữ ký và ghi phiên bản cùng SHA-256 của DEB vào provenance. CI dựng lại các fixture PE và ELF từ nguồn trong repo. [Workflow](https://github.com/tunglai123123-collab/D-n/actions/workflows/runtime-wine-arm64.yml)

Trong phần **Artifacts**, mở `tung-player-wine-check-android`. Tệp ZIP gồm APK debug, SHA-256, thông tin package, quyền Android, bảng đối chiếu ABI và SBOM của runtime. Sau khi giải nén, có thể chạy `sha256sum -c tung-player-wine-check.apk.sha256` từ cùng thư mục. APK 0.1.4 dùng mã gói `vn.tung.player.wineprobe.v5`, chạy trên Android ARM64 từ API 28. Artifact `wine-check-corresponding-source` chứa mã nguồn tương ứng của các gói Ubuntu và SHA-256 của archive.

Trên điện thoại, mở **Tung Player Wine Check 5** và chọn **Chạy mẫu Windows**. Kết quả hiển thị riêng socket X11, ABI glibc và mẫu Win64. Mẫu X11 xác minh kết nối cục bộ giữa Box64 và ứng dụng Android. Lượt chạy đầu giải gói bộ Wine trong bộ nhớ riêng của app.

Đọc `TEST_REPORT.md` để biết phiên bản nào đã chạy trên thiết bị và phần nào chỉ chạy trong CI. Kho GitHub lưu artifact Wine Check trong 7 ngày. Đối với bản phân phối lâu dài, giữ APK và mã nguồn tương ứng ở nơi có cùng thời hạn truy cập.

## Baseline Winlator 11.2

Workflow **Winlator runtime integration baseline** kiểm kê hai archive của release, dựng JNI X11 từ nguồn đã ghim bằng NDK 28.2 và chạy bộ ca Win64 qua launcher glibc trên Linux ARM64. Job Android ghi thông tin ELF của launcher và thư viện native. Báo cáo được xuất từ CI để kiểm tra tích hợp. Kho Wine Check trước đây có thể dựng khi cần đối chứng bằng chạy workflow thủ công. [Workflow baseline](https://github.com/tunglai123123-collab/D-n/actions/workflows/runtime-winlator-baseline.yml)

Workflow chạy thủ công **Android 35 packaged glibc launcher** tạo gói instrumentation dùng một lần trong CI. Nó dùng `PackagedGlibcHost` từ `:engine-windows`, APK đặt target 35, native launcher đóng cùng glibc và fixture tự viết. Ca thử cần emulator API 35 với SELinux Enforcing và runner boot được image. Artifacts lưu phiên bản emulator, system image, checksum ELF và nhật ký kiểm thử. [Workflow Android 35](https://github.com/tunglai123123-collab/D-n/actions/workflows/runtime-android-glibc.yml)
