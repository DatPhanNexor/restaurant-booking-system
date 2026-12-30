# Kế hoạch kiểm thử — Restaurant Booking System

## 1. Kiểm thử đơn vị & tích hợp (Maven / JUnit 5)
- `RestaurantBookingSystemApplicationTests`: Nạp ngữ cảnh Spring Boot 4.0.6 thành công.
- `ReservationServiceTest`:
  - Đặt bàn hợp lệ -> `CONFIRMED`, tính `endTime = startTime + 90m`, tạo `OutboxEvent`.
  - Từ chối thời gian quá khứ, ngoài giờ mở cửa (`10:00–22:00`), số khách `< 1` hoặc `> capacity`, bàn tạm ngưng (`active = false`).
  - Từ chối khung giờ chồng lấn (`18:00–19:30` vs `18:30–20:00`) nhưng cho phép khung giờ nối tiếp (`19:30–21:00`).
  - Từ chối hủy đơn của người khác (`AccessDeniedException`), giải phóng bàn sau khi hủy hợp lệ.
  - Kiểm tra máy trạng thái quản trị (`PENDING -> CONFIRMED -> COMPLETED`, chặn hủy sau khi hoàn thành).
- `NotificationAndMessagingTest`:
  - Xử lý idempotent khi RabbitMQ gửi trùng `eventId`.
  - Báo lỗi khi thiếu người dùng (kích hoạt cơ chế retry 3 lần và chuyển DLQ).
  - Outbox giữ trạng thái `PENDING` khi RabbitMQ gián đoạn và phát lại thành công khi broker phục hồi.
- `WebSecurityAndControllerIntegrationTest`:
  - Kiểm tra tuyến công khai, chuyển hướng đăng nhập, chặn khách hàng truy cập `/admin` (403) và đơn của khách khác (403), chặn thiếu CSRF (403), và xác nhận quyền truy cập của `ADMIN`.

## 2. Kiểm thử đồng thời trên MySQL thực
- Script `.agent/scripts/test-mysql-concurrency.ps1` gửi 2 yêu cầu đặt bàn song song vào cùng bàn/khung giờ trên Docker MySQL 8.0 và xác nhận chỉ 1 đơn thành công (`302`), 1 đơn nhận `409 Conflict`.

## 3. Kiểm thử đầu-cuối (Playwright Chromium — `e2e/`)
- 11 kịch bản phủ đầy đủ luồng trang chủ, tìm bàn + empty state, đăng ký/đăng nhập, đặt bàn, đồng nhất lịch sử, nhận thông báo RabbitMQ, hủy bàn, từ chối đặt bàn không hợp lệ, phân quyền 403, quản trị Admin, và giao diện di động `390x844`.
