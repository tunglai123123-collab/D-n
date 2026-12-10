# Dựng Tung Player trên GitHub Actions

## Preview

Workflow `android-debug.yml` dựng ứng dụng thư viện Android. Dùng JDK 17, Gradle 8.9 và Android SDK 35. Bản debug dùng mã gói `vn.tung.player.preview`.

## Wine Check

Mở workflow **Wine Windows dialog on Linux ARM64** và xem run của commit cần kiểm tra. Job Android dựng Box64 ARM64 bằng Android NDK `28.2.13676358`, CMake `3.22.1` và API 28. Box64 được lấy từ commit `2f130fab1d6e1a4ee8a71dc60cfdfcc839ad192a` rồi áp dụng các bản vá Bionic trong `engine-windows/patches`. Workflow phân giải gói amd64 từ kho Ubuntu Noble đã xác thực chữ ký và ghi phiên bản cùng SHA-256 của DEB vào provenance. CI dựng lại các fixture PE và ELF từ nguồn trong repo. [Workflow](https://github.com/tunglai123123-collab/D-n/actions/workflows/runtime-wine-arm64.yml)

Trong phần **Artifacts**, mở `tung-player-wine-check-android`. Tệp ZIP gồm APK debug, SHA-256, thông tin package, quyền Android và SBOM của runtime. Sau khi giải nén, có thể chạy `sha256sum -c tung-player-wine-check.apk.sha256` từ cùng thư mục. APK 0.1.3 dùng mã gói `vn.tung.player.wineprobe.v4`, chạy trên Android ARM64 từ API 28. Artifact `wine-check-corresponding-source` chứa mã nguồn tương ứng của các gói Ubuntu và SHA-256 của archive.

Trên điện thoại, mở **Tung Player Wine Check 4** và chọn **Chạy mẫu Windows**. Kết quả hiển thị riêng socket X11, các thư viện glibc và mẫu Win64. Mẫu X11 ở bản này chỉ xác minh kết nối cục bộ giữa Box64 và ứng dụng Android. Lượt chạy đầu giải gói bộ Wine trong bộ nhớ riêng của app.

Đọc `TEST_REPORT.md` để biết phiên bản nào đã chạy trên thiết bị và phần nào chỉ chạy trong CI. Kho GitHub lưu artifact Wine Check trong 7 ngày. Đối với bản phân phối lâu dài, giữ APK và mã nguồn tương ứng ở nơi có cùng thời hạn truy cập.
