# Quy trình phát triển ứng dụng với Claude Code - 7Cam Local Camera Server

Tài liệu này mô tả quy trình phát triển ứng dụng theo mô hình thác nước rút gọn với 4 giai đoạn: `Requirement -> Design -> Implementation -> Test`.

## Tổng quan dự án

Dự án **7Cam Local Camera Server** biến điện thoại Android cũ (từ Android 6.0+) thành một local camera server, sử dụng camera sau để phát luồng (broadcast) qua địa chỉ `ip:port` nội bộ.
Các yêu cầu kỹ thuật lõi:
- **Ngôn ngữ**: Java hoặc Kotlin.
- **Hiệu năng**: Giới hạn khung hình ở 15 FPS để đảm bảo chạy mượt trên các máy đời cũ.
- **Truy cập**: Người dùng trong mạng cục bộ có thể xem camera thông qua IP và Port mà không yêu cầu username hay password.
- **Hoạt động liên tục**: Tích hợp cơ chế yêu cầu tắt tối ưu hóa pin (battery optimization) để app có thể chạy ngầm 24/24 ổn định.

Dự án dùng 3 custom agents và 1 main agent:
- `planner` (Business Analyst & System Architect): phân tích yêu cầu, thiết kế kiến trúc hệ thống và giao thức truyền phát (streaming protocol).
- `designer` (UI/UX Designer): thiết kế giao diện đơn giản và trải nghiệm (UI cho màn hình setup/trạng thái server).
- `coder` (Android Java/Kotlin Developer): triển khai code nghiệp vụ, xử lý luồng Camera API, tạo HTTP/RTSP server cục bộ.
- `main` (Main): điều phối workflow và quản lý trạng thái dự án.

---

## Giai đoạn 1: Requirement

### Mục tiêu
Thu thập và tài liệu hóa yêu cầu vào `PRD.md`.

### Quy trình
1. `main` nhận bài toán từ user.
2. `main` gọi `planner` để phân tích:
- Chi tiết yêu cầu lõi (Android 6.0+, 15fps, local broadcast, tắt battery optimization).
- Yêu cầu ngầm định và edge cases (ví dụ: mất mạng, đổi IP, quá nhiệt).
- User stories và acceptance criteria.
3. `planner` cộng tác với user để làm rõ mơ hồ, giả định, ưu tiên tính năng.
4. `planner` tạo `PRD.md` gồm:
- Executive Summary.
- Feature Table.
- Acceptance Criteria.
- Non-functional Requirements (Performance, Security).
- Assumptions & Constraints.

### Checkpoint
- User xác nhận `PRD.md`.
- `main` cập nhật trạng thái: `Requirement ✓ -> Design`.

---

## Giai đoạn 2: Design

### Mục tiêu
Thiết kế kiến trúc ứng dụng Android, giao thức streaming, luồng nghiệp vụ và mô tả screens.

### 2.1 System & Flow Design (planner)
1. Viết thiết kế kiến trúc và lưu `design/architecture.md`:
- System architecture (Camera source -> Encoder -> Broadcast Server).
- Chọn giao thức (ví dụ: HTTP MJPEG stream hay RTSP).
2. Viết activity diagrams và lưu `design/flows/[feature-number]-[short-name].md`:
- Luồng khởi động server và cấp quyền (Camera, Ignore Battery Optimizations).
- Luồng xử lý khi app vào background.
- Decision points và nhánh lỗi.

### 2.2 Screen Descriptions (designer)
1. `main` gọi `designer` với đầu vào là `PRD.md` và các luồng thiết kế.
2. `designer` tạo `design/screens.md` với từng screen gồm:
- Màn hình chính (hiển thị địa chỉ IP:Port, trạng thái server, nút bật/tắt, preview camera).
- Dialog yêu cầu cấp quyền và tắt tối ưu pin.
- Navigation vào/ra.

### Checkpoint
- User xác nhận architecture, flows.
- User xác nhận `design/screens.md`.
- `main` cập nhật: `Design ✓ -> Implementation`.

---

## Giai đoạn 3: Implementation & Test

### Mục tiêu
Triển khai từng tính năng theo thiết kế bằng Java/Kotlin và kiểm thử trên thiết bị thật.

### Quy trình cho mỗi tính năng
1. UI/UX phase:
- `main` giao `designer` dựng UI (XML layouts hoặc Jetpack Compose).
2. Business logic phase:
- `designer` handoff cho `coder`.
- `coder` triển khai hệ thống Camera (sử dụng CameraX hoặc Camera1 API cho tương thích ngược với Android 6.0).
- `coder` triển khai Local Server, thiết lập giới hạn 15 FPS và loại bỏ xác thực (no username/password).
- `coder` triển khai logic xin quyền tắt tối ưu hóa pin (ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).
3. Refinement & Completion:
- `coder` kiểm tra memory leak và tối ưu hiệu năng chạy 24/24.
- `main` tóm tắt phạm vi, file thay đổi, hướng dẫn test.

### Checkpoint theo feature
- User test (cài file APK) và phản hồi.
- Nếu lỗi: quay lại fix.
- Nếu pass: cập nhật trạng thái.

### Checkpoint toàn dự án
- Hoàn thành toàn bộ features: `Implementation ✓ -> Complete`.

---

## Quản lý trạng thái dự án

Main agent duy trì file `PROJECT_STATUS.md`.

```markdown
# Project Status

## Current Phase: [Requirement|Design|Implementation|Complete]

## Progress
...
```

---

## Agent Communication Logging

### Mục đích
Theo dõi toàn bộ giao tiếp giữa agents để audit, debug và review collaboration.

### File log
- `AGENT_COMMUNICATION.log`

### Format log
```text
[YYYY-MM-DD HH:MM:SS] SENDER -> RECEIVER | REQUEST_BRIEF
```

### Cách append log
```bash
echo "[$(date '+%Y-%m-%d %H:%M:%S')] SENDER -> RECEIVER | REQUEST_BRIEF" >> AGENT_COMMUNICATION.log
```

---

## Vai trò và trách nhiệm

### main (Main Agent)
- Điều phối workflow giữa các agents.
- Quản lý trạng thái dự án.
- Đảm bảo checkpoint được approve trước khi qua pha tiếp theo.

### planner (Business Analyst & System Architect)
- Requirement: tạo PRD, làm rõ yêu cầu.
- Design: Architecture, streaming protocols, activity diagrams.
- Implementation: cung cấp business rules cho `coder`.

### designer (UI/UX Designer)
- Design: mô tả screens (`design/screens.md`).
- Implementation: code UI layout (XML/Compose) và interactions.

### coder (Android Java/Kotlin Developer)
- Implementation: Camera API, HTTP/RTSP Server, Battery Optimization Bypass, giới hạn FPS.
- Tối ưu bộ nhớ, bắt lỗi và đảm bảo khả năng chạy ngầm liên tục 24/24.

---

## Nguyên tắc làm việc
1. Không skip phase khi chưa có lý do rõ ràng.
2. Mỗi checkpoint cần user approval.
3. Hạn chế các thư viện nặng không cần thiết để tối ưu cho máy Android cũ.
4. Lưu đầy đủ artifacts vào file.

---

## Workflow mẫu

1. User nêu ý tưởng.
2. Requirement:
- `main -> planner`: phân tích.
- `planner`: tạo `PRD.md`.
- User approve.
3. Design:
- `main -> planner`: architecture + flows.
- User approve architecture.
- `main -> designer`: mô tả screens.
- User approve screens.
4. Implementation:
- `main -> designer`: dựng UI.
- `designer -> coder`: handoff UI.
- `coder`: triển khai Android logic.
- User test APK.
5. Complete:
- `main` cập nhật trạng thái dự án hoàn tất.
