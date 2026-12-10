# Kiến trúc Tung Player 0.2.0

`:app` gồm Activity, màn hình Compose Material 3 và ViewModel dùng StateFlow. Activity Result API mở trình chọn thư mục SAF. ViewModel tuần tự hóa thao tác, giữ trạng thái thư viện qua thay đổi cấu hình, còn giao diện lưu màn hình đang mở và mục cần cấp lại quyền qua saved state.

`:game-library` lưu danh sách hồ sơ trong Preferences DataStore. Repository tuần tự hóa các giao dịch trong tiến trình và thực hiện truy vấn SAF trên dispatcher I/O. Tên hiển thị lấy từ metadata của document. Mỗi URI có tối đa một hồ sơ. Chỉ yêu cầu quyền đọc cây do người dùng chọn.

Lần mở đầu đọc JSON của v0.1 và ghi vào DataStore khi toàn bộ danh sách hợp lệ. SharedPreferences cũ được giữ lại. Lỗi phân tích chặn cập nhật và hiện thông báo. Hồ sơ giữ các giá trị đồ họa v0.1 để dùng khi có engine.

Repository ghi nhận URI cần dọn trước khi nhận grant mới. Nếu import chưa hoàn thành thì lần tải tiếp theo sẽ thử thu hồi grant. Khi bỏ game hoặc thay URI, giao dịch DataStore lưu danh sách và URI cần thu hồi cùng nhau. Việc thu hồi SAF diễn ra sau đó và có thể thử lại. Grant từ các mục đã bị xóa bằng v0.1 chưa thể quy về hồ sơ nào từ dữ liệu di trú.

Runtime, giải nén và write access chưa thuộc module này. Màn hình gập hiện được hỗ trợ ở mức bố cục thư viện thích ứng theo chiều rộng.

`:engine-windows` có điểm vào `PackagedGlibcHost` để tạo tiến trình từ native launcher của APK. Host kiểm tra thư mục thư viện và thư mục làm việc nằm trong vùng dữ liệu riêng của ứng dụng rồi truyền đối số trực tiếp cho tiến trình. Bước thiết lập thư viện cần các ELF đã ghim và metadata kiểm chứng. Backend X11 đang tách riêng lớp JNI, kết nối cùng UID và lớp Java dựng Surface. SAF và thư viện được dùng để chọn thư mục game của phiên chơi.
