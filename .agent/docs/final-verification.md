# Báo Cáo Kiểm Toán Kiến Trúc & Kiểm Chứng Cuối Cùng (V6) — Restaurant Booking System

- **Ngày kiểm chứng:** 2026-12-30
- **Workspace:** `D:\Project\Ứng dụng\restaurant-booking-system`
- **Phạm vi V6:** Kiểm toán ngược toàn hệ thống, sửa lỗi giao diện đăng nhập hiển thị email mẫu, ẩn danh hoàn toàn tên cá nhân còn sót, gia cố bảo mật/đồng thời/VNPay IPN, tối ưu các điểm nóng truy vấn JPA và cô lập giao dịch RabbitMQ Outbox, bổ sung test hồi quy và kiểm chứng đầy đủ Maven + Docker + MySQL concurrency + Playwright + trình diễn trực quan.

> Quy ước nhãn kiểm chứng:
> - **PASS**: Đã thực thi thực tế sau lần chỉnh sửa cuối và xác nhận đạt.
> - **FAIL**: Đã thực thi và thất bại.
> - **BLOCKED**: Bị chặn bởi yếu tố ngoài phạm vi cục bộ (merchant VNPay Sandbox thật / public IPN tunnel).
> - **NOT RUN**: Chưa thực thi trực tiếp.

---

## 1. Tóm tắt Kiểm toán Kiến trúc & Các Vấn đề Thực tế Đã Xử lý

| Hạng mục | Nguyên nhân gốc phát hiện | Cách khắc phục đã triển khai | Kiểm chứng |
|---|---|---|---|
| **Login UI hiển thị `customer@example.com` trong ô nhập** | `templates/auth/login.html` đặt `placeholder="customer@example.com"` trực tiếp trên `<input id="email">`. | Gỡ bỏ `placeholder` email mẫu; mở trang `/login` với cả ô email và mật khẩu hoàn toàn trống; giữ `<label>`, `autocomplete="email"`/`"current-password"` và validation chuẩn; giới hạn khối gợi ý demo theo cờ `app.demo-seed.enabled`. | **PASS** (MockMvc + Playwright context sạch + soi ảnh `21-login-clean.png`). |
| **Tên cá nhân / ký hiệu bàn cũ còn sót** | `templates/reservations/detail.html` còn fallback `Nguyễn Minh Anh`; `restaurant-booking.spec.js` đăng ký `Nguyễn V3 E2E`; `AuthService` di trú ra `"Quản trị viên (Demo)"`; `table-form.html` còn placeholder `W03, V02`. | Chuẩn hóa về `Khách hàng 01`, `Khách hàng E2E`, `Quản trị viên`, `TABLE-09, TABLE-10`; kiểm tra CSDL live xác nhận `0` tên cá nhân trong `users`/`notifications`/`outbox_events`. | **PASS** (truy vấn MySQL + E2E). |
| **Thứ tự khóa & trạng thái hủy đơn trong VNPay IPN** | `PaymentService.processVnpayIpn()` trước đây chỉ khóa `Payment` mà không khóa `FoodOrder` cha, có nguy cơ xung đột với luồng hủy đơn món (`cancelOrderByCustomer`) hoặc đánh dấu `PAID` cho đơn đã `CANCELLED`. | Áp dụng thứ tự khóa chống deadlock thống nhất **`FoodOrder → Payment`** (`findFoodOrderIdByTransactionReference` → `lockOrderById` → `findByTransactionReferenceForUpdate`); từ chối chuyển `PAID` nếu `FoodOrder` đã `CANCELLED` (chuyển giao dịch `FAILED`/`ORDER_CANCELLED`, trả `RspCode=02`, không phát `PaymentConfirmedEvent`). | **PASS** (`PaymentAndI18nTest` hồi quy mới). |
| **Bảo mật HTTP headers, đăng ký trùng đồng thời & IP VNPay** | Thiếu tường minh `Referrer-Policy`, `Permissions-Policy` và `sessionFixation().migrateSession()` trong `SecurityConfig`; `AuthService.registerCustomer()` có thể ném `DataIntegrityViolationException` (500) khi hai yêu cầu đăng ký trùng email đến đồng thời; `VnpayClient.sanitizeClientIp()` chỉ kiểm tra độ dài chưa lọc định dạng IP; `GlobalModelAdvice.currentYear()` là dead code. | Bổ sung `Referrer-Policy: strict-origin-when-cross-origin`, `Permissions-Policy: camera=(), microphone=(), geolocation=()`, `migrateSession()`; bắt `DataIntegrityViolationException` trên `saveAndFlush` trả `400 BusinessRuleException`; xác thực regex IPv4/IPv6 cho `vnp_IpAddr`; xóa `currentYear()` dư thừa. | **PASS** (`WebSecurityAndControllerIntegrationTest` + kiểm tra header thực tế `:8080/login`). |
| **Điểm nóng truy vấn JPA (N+1 & tải toàn bảng vào RAM)** | `CartService.buildCartView()` và `FoodOrderService.placeOrder()` truy vấn từng `MenuItem` trong vòng lặp (`N` query); `AdminController.dashboard()` tải toàn bộ `reservations` & `food_orders` rồi `.stream().limit(6)` cùng 10 lệnh `COUNT(*)` rời rạc; `NotificationService.markAllAsRead()` tải toàn bộ thông báo và cập nhật từng dòng. | Thêm batch `findDetailsByIdIn` (`1` query `IN` + `JOIN FETCH`); phân trang SQL thật (`Pageable`) cho 6 đặt bàn & 6 đơn món gần nhất; gộp đếm trạng thái bằng 3 truy vấn `GROUP BY` (giảm từ 18 xuống ~11 truy vấn trên `/admin`); đổi `markAllAsRead()` sang 1 câu lệnh bulk `UPDATE` dùng chỉ mục `idx_notifications_user_status`. | **PASS** (33/33 JUnit + Playwright 11 test giảm từ 2.6m xuống 1.5m). |
| **Giữ kết nối DB lâu trong RabbitMQ Outbox Relay** | `OutboxRelayService.relayPendingEvents()` bọc `@Transactional` ngoài vòng lặp 20 bản ghi, giữ kết nối HikariCP và khóa hàng trong suốt thời gian chờ broker confirm. | Gỡ `@Transactional` ngoài vòng lặp; truy vấn danh sách `ID` trước rồi chạy từng sự kiện trong `TransactionTemplate(REQUIRES_NEW)` riêng biệt; bổ sung `server.shutdown: graceful` và giới hạn HikariCP rõ ràng trong `application.yml`. | **PASS** (`NotificationAndMessagingTest` + Docker live). |
| **Lỗi mã hóa PowerShell 5.1 trên script dọn dẹp DB** | `.agent/scripts/cleanup-demo-db.ps1` bị lỗi parser trên Windows PowerShell 5.1 khi thiếu UTF-8 BOM. | Chuyển ký tự gạch ngang trong `Write-Host` về ASCII và lưu tệp chuẩn UTF-8 BOM; xác minh chạy sạch tạo backup + xóa giao dịch + 0 bản ghi mồ côi. | **PASS** (`cleanup-demo-db.ps1 -Execute`). |

---

## 2. Kết quả Kiểm thử & Đo lường Thực tế

| Hạng mục | Trạng thái | Bằng chứng thực thi |
|---|---|---|
| **Maven + Spring Modulith (`.\mvnw.cmd -B clean verify`, JDK 21.0.12)** | **PASS** | **33/33 đạt** (0 fail, 0 error, 0 skip — `BUILD SUCCESS` trong `36.4s`): `ModularityTests` **2/2** (11 mô-đun không chu trình, không rò rỉ `internal/`), `DiningTableModuleTest` **1/1**, `ReservationServiceTest` **7/7**, `MenuAndFoodOrderServiceTest` **6/6**, `NotificationAndMessagingTest` **4/4**, `PaymentAndI18nTest` **5/5**, `WebSecurityAndControllerIntegrationTest` **7/7**, `RestaurantBookingSystemApplicationTests` **1/1**. |
| **Docker Compose 3 container & 3 cổng web HTTP** | **PASS** | `restaurant-web` (`127.0.0.1:8080/actuator/health` = **`UP`**), `restaurant-database` (`127.0.0.1:8081` = **`200`**), `restaurant-rabbitmq` (`127.0.0.1:15672` = **`200`**) — cả 3 ở trạng thái `Up (healthy)`. |
| **Security Headers & Login sạch trên `:8080/login`** | **PASS** | `Status=200`, `Referrer-Policy=strict-origin-when-cross-origin`, `Permissions-Policy=camera=(), microphone=(), geolocation=()`, `X-Content-Type-Options=nosniff`, `LOGIN_HAS_DEMO_PLACEHOLDER=False`. |
| **Playwright E2E Regression (`e2e`: `npm test`)** | **PASS** | **11/11 đạt** (`1.5m`, giảm so với `2.6m` trước tối ưu JPA): xác minh 3 cổng web, phpMyAdmin, RabbitMQ Management, login trống không placeholder (`21-login-clean.png`), 5 cảnh 3D, slideshow 6 ảnh, VI/EN, Light/Dark/System, VNPay QR (`vnp_BankCode=VNPAYQR`), IPN sai chữ ký `RspCode=97`, RBAC `403`. |
| **Kiểm thử tranh chấp đồng thời trên MySQL 8.0** | **PASS** | `.agent\scripts\test-mysql-concurrency.ps1 -DaysAhead 25 -SlotTime "14:00"` -> đúng **1 `302`** (`/reservations/27?created=true`) và **1 `409 Conflict`**. |
| **Trình diễn trực quan trên Desktop (`e2e`: `npm run demo:headed`)** | **PASS** | Hoàn tất đủ 11 chặng trên Chromium hiển thị trực tiếp (kiểm tra ô đăng nhập trống trước khi gõ từng ký tự bằng `pressSequentially()`, đặt bàn, gọi món, kiểm tra VNPay QR Sandbox, thông báo RabbitMQ, Admin, phpMyAdmin `:8081`, RabbitMQ `:15672`). |
| **Độ trễ trung bình cục bộ sau khởi động nóng (5 request/route)** | **PASS** | `/` = `66.0 ms` · `/menu` = `53.2 ms` · `/tables` = `29.0 ms` · `/login` = `20.2 ms` (môi trường Docker local, không phải benchmark tải production). |
| **Làm sạch & Ẩn danh CSDL MySQL (`cleanup-demo-db.ps1 -Execute`)** | **PASS** | Đã sao lưu `backup-before-cleanup-20261230-024103.sql` (`68.6 KB`); sau dọn dẹp: `users=3` (`Quản trị viên`, `Khách hàng 01`, `Khách hàng 02`), `dining_tables=8` (`TABLE-01..TABLE-08`), `menu_categories=6`, `menu_items=30`, `reservations=4`, `food_orders=3`, `food_order_items=4`, `payments=2` (`PENDING`, `0` giao dịch `PAID` giả), `notifications=1`, `outbox_events=62 PUBLISHED` (`0 PENDING`), `personal_name_users=0`, **0 vi phạm toàn vẹn khóa ngoại**. |
| **Thanh toán VNPay Sandbox thật từ Internet (live merchant & public IPN)** | **BLOCKED** | Môi trường cục bộ không có `VNPAY_TMN_CODE`/`VNPAY_HASH_SECRET` thật và không mở public IPN callback tunnel ra Internet. |
| **GitHub Actions CI từ xa & mở trực tiếp GUI IntelliJ IDEA** | **NOT RUN** | Không tự động commit/push; cấu trúc Maven chuẩn + profile `local` đã xác minh trước đó. |

---

## 3. Khoảng trống Cần Hoàn thiện Trước Khi Lên Production Thực tế
- **Di trú lược đồ CSDL (Flyway):** Hiện giữ Hibernate `ddl-auto=update` + `DemoDataInitializer` nhằm bảo toàn tuyệt đối volume MySQL hiện có (chi tiết tại `docs/adr/ADR-003-database-migration-strategy.md`); môi trường production nên chuyển sang Flyway versioned migrations + `ddl-auto=validate` và tắt `DEMO_SEED_ENABLED=false`.
- **Tách container CSDL và quản trị:** `restaurant-database` kết hợp MySQL 8.0 và phpMyAdmin 5.2.2 để giữ đúng 3 container demo cục bộ (`docs/adr/ADR-004-docker-three-container-demo.md`); production nên chạy MySQL quản lý riêng và không phơi bày phpMyAdmin công khai.
- **Khả năng mở rộng phiên & phân trang danh sách quản trị:** Giỏ hàng đang lưu trong HTTP Session cục bộ (phù hợp 1 node modular monolith; khi chạy nhiều replica cần session store phân tán hoặc bảng giỏ hàng DB); các màn hình danh sách `/admin/reservations`, `/admin/orders`, `/admin/payments` hiện trả toàn bộ kết quả lọc — cần bổ sung phân trang UI khi lượng đơn tăng lên hàng nghìn bản ghi.
- **Hoàn tiền & hết hạn tự động VNPay:** Hiện chặn hủy đơn đã `PAID` (chưa tích hợp quy trình hoàn tiền đối soát ngân hàng) và chưa có tác vụ định kỳ chuyển các giao dịch `PENDING` quá `expireMinutes` sang `EXPIRED`.
- **Trạng thái Git:** Toàn bộ thay đổi nằm an toàn trong working tree cục bộ trên nhánh `main` (không tự động commit, không push).
