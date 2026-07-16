# 7Cam - Local Camera Server

<p align="center">
  <img src="app_screenshot.jpg" alt="7Cam App Interface" width="300"/>
  &nbsp;&nbsp;&nbsp;&nbsp;
  <img src="frame.jpg" alt="7Cam Stream Demo" width="300"/>
</p>

**7Cam** là một ứng dụng Android tối giản giúp tận dụng các điện thoại thông minh cũ (chạy Android 6.0 trở lên) thành một Camera Server cục bộ (Local). Ứng dụng sử dụng camera sau của thiết bị để thu hình và phát trực tiếp (broadcast) qua mạng Wi-Fi/LAN nội bộ.

Điểm nổi bật của ứng dụng là **sự đơn giản**, **hiệu năng tối ưu cho máy cũ** (giới hạn 15 FPS) và **khả năng hoạt động bền bỉ 24/24** nhờ cơ chế bỏ qua hệ thống tối ưu hóa pin của Android.

## 🌟 Tính năng chính

- **📺 Local Broadcast Server**: Phát luồng stream (MJPEG) qua HTTP server nội bộ.
- **🔋 Tối ưu cho thiết bị cũ**: Giới hạn khung hình ở 15 FPS giúp tiết kiệm CPU và tránh quá nhiệt. Hỗ trợ thiết bị đời cũ từ Android 6.0 (API 23).
- **🚀 Xem ngay không cần đăng nhập**: Bỏ qua cơ chế xác thực. Chỉ cần truy cập `IP:Port` trên trình duyệt hoặc các phần mềm hỗ trợ stream (VLC) để xem trực tiếp.
- **🕒 Hoạt động liên tục 24/24**: Yêu cầu quyền tắt tối ưu hóa pin (Ignore Battery Optimizations) giúp ứng dụng chạy ngầm liên tục mà không bị hệ thống tự động tắt.
- **🔄 Auto-rotate**: Luồng camera tự động xoay ngang/dọc theo cảm biến xoay của thiết bị.
- **📱 Picture-in-Picture (PiP)**: Hỗ trợ chế độ cửa sổ thu nhỏ.
- **🌿 Eco Mode**: Chế độ màn hình đen bảo vệ màn hình AMOLED và tiết kiệm pin tối đa khi stream thời gian dài.

## 🛠 Yêu cầu hệ thống
- Android 6.0 (Marshmallow - API Level 23) trở lên.
- Thiết bị có camera sau hoạt động bình thường.
- Cùng chung mạng Wi-Fi/LAN với thiết bị khách (client).

## 🚀 Hướng dẫn sử dụng
1. Mở ứng dụng và cấp quyền Camera.
2. Cho phép ứng dụng bỏ qua tối ưu hoá pin để duy trì chạy ngầm.
3. Ứng dụng sẽ hiển thị địa chỉ IP (ví dụ: `http://192.168.1.X:8080`) trên màn hình.
4. Nhấn nút **Bật Server**.
5. Mở trình duyệt web trên máy tính/điện thoại khác trong cùng mạng nội bộ, nhập địa chỉ IP trên để xem luồng stream trực tiếp.

## 👨‍💻 Công nghệ sử dụng
- **Ngôn ngữ**: Kotlin / Java (Native Android)
- **Camera API**: CameraX / Camera1 API (tương thích máy cũ)
- **Streaming**: HTTP Web Server (MJPEG)
