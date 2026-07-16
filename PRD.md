# Product Requirements Document (PRD) - 7Cam Local Camera Server

## 1. Executive Summary
**7Cam Local Camera Server** là một ứng dụng Android tối giản giúp tận dụng các điện thoại thông minh cũ (chạy Android 6.0 trở lên) thành một Camera Server cục bộ (Local). Ứng dụng sẽ sử dụng camera sau của thiết bị để thu hình và phát trực tiếp (broadcast) qua mạng Wi-Fi/LAN nội bộ bằng địa chỉ `IP:Port`. 
Điểm cốt lõi của ứng dụng là **sự đơn giản**, **hiệu năng tối ưu cho máy cũ** (giới hạn 15 FPS) và **khả năng hoạt động bền bỉ 24/24** (yêu cầu tắt hệ thống tối ưu hóa pin của Android).

## 2. Feature Table

| ID | Feature Name | Description | Priority | Dependencies |
|---|---|---|---|---|
| F1 | Broadcast Server | Khởi tạo local HTTP/RTSP server tại 1 port cố định (VD: 8080) phát luồng video (stream). | Must | |
| F2 | Camera Capture | Sử dụng camera sau, giới hạn khung hình ở 15 FPS để đảm bảo thiết bị cũ không bị quá nhiệt. | Must | F1 |
| F3 | No Authentication | Bỏ qua toàn bộ cơ chế xác thực. Người dùng trong cùng mạng nội bộ chỉ cần gõ `IP:Port` vào trình duyệt hoặc VLC để xem. | Must | F1 |
| F4 | Disable Battery Optimization | Hiển thị Dialog yêu cầu người dùng cấp quyền loại trừ ứng dụng khỏi danh sách tối ưu pin (Ignore Battery Optimizations) để app chạy ngầm 24/24. | Must | |
| F5 | UI Dashboard & Camera Preview | Ứng dụng chỉ có 1 màn hình duy nhất. Nửa trên hiển thị toàn bộ màn hình xem trước (preview) của camera. Nửa dưới hiển thị rõ ràng địa chỉ `IP:Port` đang phát, trạng thái Server (Đang chạy/Đã dừng), và nút Bật/Tắt server. | Must | F1, F2 |
| F6 | Real-time Web Server | Tích hợp sẵn Web Server gọn nhẹ chạy trực tiếp trên app để xử lý kết nối HTTP và broadcast luồng camera theo thời gian thực. | Must | F1 |
| F8 | Auto-rotate Camera | Sử dụng cảm biến nghiêng (Tilt sensor/Accelerometer) để tự động nhận diện thiết bị đang đặt dọc (Portrait) hay ngang (Landscape) và xoay luồng stream/camera theo góc tương ứng. | Must | F2 |
| F7 | Auto-restart on Boot | Tự động khởi chạy server khi điện thoại khởi động lại (nếu server đang bật trước khi tắt máy). | Could | |

## 3. Acceptance Criteria

- **F1 & F2 & F3 (Core Streaming)**:
  - Khi ứng dụng bật, người dùng từ thiết bị khác trong cùng mạng Wi-Fi nhập IP và Port vào trình duyệt web (hoặc ứng dụng hỗ trợ stream) phải xem được luồng video trực tiếp.
  - Tốc độ khung hình (FPS) đo được không được vượt quá 15 FPS.
  - Video stream phải từ camera sau của thiết bị.
  - Truy cập không bị chặn bởi form đăng nhập hoặc HTTP Basic Auth.
- **F4 (Battery Optimization)**:
  - Khi mở app lần đầu, nếu app chưa được cấp quyền `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, hệ thống phải hiện hệ thống xin quyền.
  - Ứng dụng phải duy trì kết nối stream liên tục > 24 giờ kể cả khi thiết bị tắt màn hình (doze mode).
- **F5 & F6 (UI/UX & Web Server)**:
  - Ứng dụng chỉ có 1 màn hình hiển thị duy nhất.
  - Phía trên là khung hiển thị preview từ camera theo thời gian thực.
  - Phía dưới có text lớn hiển thị chính xác IP local của thiết bị và Port, kèm theo nút Toggle rõ ràng để Start/Stop server.
  - Tích hợp Web server nội bộ xử lý mượt mà kết nối và broadcast luồng xem camera trên trình duyệt.
- **F8 (Auto-rotate Camera)**:
  - Khi xoay điện thoại dọc hoặc ngang, camera preview và luồng stream phải tự động xoay đúng chiều theo trọng lực dựa trên cảm biến nghiêng.

## 4. Non-functional Requirements
- **Performance**: Tiêu thụ CPU và RAM ở mức tối thiểu. Sử dụng các API cũ hoặc tương thích ngược (Camera1 API hoặc CameraX) để đảm bảo chạy mượt trên Android 6.0 (Marshmallow, API 23).
- **Platform**: Hỗ trợ tối thiểu Android 6.0 (API Level 23).
- **Language**: Phát triển hoàn toàn bằng **Java** hoặc **Kotlin** (Native Android) để tối ưu hiệu suất, không dùng framework lai (React Native, Flutter) vì lý do quá khổ (overhead) trên máy cũ.
- **Network**: Xử lý mượt mà khi mạng bị rớt và tự động bind lại IP mới nếu thiết bị được cấp lại IP bởi DHCP.

## 5. Assumptions & Constraints
- Người dùng có hiểu biết cơ bản về IP nội bộ và cách kết nối điện thoại và máy khách vào cùng mạng Wi-Fi/LAN.
- Không hỗ trợ truyền âm thanh (Audio) trong phiên bản này để tiết kiệm băng thông và tài nguyên.
- Không hỗ trợ truy cập qua Internet (NAT Traversal/Port Forwarding) trừ khi người dùng tự cấu hình trên Router của họ.
