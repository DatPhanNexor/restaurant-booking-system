# Tổng quan kiến trúc hệ thống — Restaurant Booking System

Tài liệu bổ trợ cho `README.md`, tóm tắt cấu trúc 12 gói tính năng theo kiến trúc **Spring Boot Modular Monolith** và các ranh giới bảo mật/giao dịch.

## Cấu trúc gói nguồn (`com.restaurant.booking`)

- `config/`: `SecurityConfig` (Spring Security 7, CSRF toàn cục, RBAC), `RabbitMqConfig` (1 exchange, 1 queue, 4 routing keys + DLX/DLQ, `JacksonJsonMessageConverter`), `I18nConfig` (`CookieLocaleResolver` `RBS_LANG`, mặc định `vi`, hỗ trợ `en`), `TimeConfig` (`Asia/Ho_Chi_Minh`), `DemoDataInitializer` (di trú an toàn + seed idempotent 8 bàn, 6 danh mục & 30 món song ngữ VI/EN).
- `auth/`: `User`, `UserRole`, `UserRepository`, `CustomUserDetails`, `CustomUserDetailsService`, `AuthService`, `AuthController`.
- `restaurant/`: `Restaurant`, `RestaurantRepository`, `RestaurantService`, `HomeController`.
- `diningtable/`: `DiningTable`, `SeatingZone` (VI/EN), `DiningTableRepository` (`PESSIMISTIC_WRITE`), `DiningTableService`, `DiningTableController`.
- `reservation/`: `Reservation`, `ReservationStatus` (VI/EN), `ReservationRepository` (`PESSIMISTIC_WRITE`), `ReservationService`, `ReservationController`.
- `menu/`: `MenuCategory` (VI/EN), `MenuItem` (VI/EN, `BigDecimal(12,2)`), `MenuCategoryRepository`, `MenuItemRepository` (tìm kiếm cả VI/EN), `MenuService`, `MenuController`.
- `order/`: `FoodOrder`, `FoodOrderItem` (snapshot tên & giá), `FoodOrderStatus` (VI/EN), `FoodOrderRepository` (`PESSIMISTIC_WRITE`), `CartService`, `FoodOrderService`, `CartController`, `FoodOrderController`.
- `payment/`: `Payment`, `PaymentStatus` (VI/EN, không hạ cấp `PAID`), `PaymentMethod` (VI/EN), `PaymentRepository` (`PESSIMISTIC_WRITE`), `VnpayProperties` (ẩn `hashSecret`), `VnpayClient` (v2.1.0, HMAC-SHA512 constant-time), `PaymentService`, `PaymentController` (tách biệt Return URL hiển thị và IPN xác thực máy chủ), `dto/`.
- `messaging/`: `OutboxEvent`, `OutboxStatus`, `OutboxEventRepository` (`PESSIMISTIC_WRITE`), `ReservationConfirmedEvent`, `FoodOrderPlacedEvent`, `FoodOrderStatusChangedEvent`, `PaymentConfirmedEvent`, `ReservationEventPublisher`, `OutboxRelayService` (correlated publisher confirms + mandatory returns), `ReservationNotificationListener` (`@RabbitHandler`).
- `notification/`: `Notification` (`reservationId`, `orderId`, `paymentId`, `UNIQUE eventId`), `NotificationStatus`, `NotificationRepository`, `NotificationService`, `NotificationController`.
- `admin/`: `AdminDashboardStats` (10+ chỉ số trực tiếp MySQL bao gồm giao dịch thanh toán), `AdminController` (dashboard, đặt bàn, bàn ăn, thực đơn, đơn món, kiểm tra thanh toán `/admin/payments`).
- `common/`: `LocaleSwitchController` (chống open redirect), `FormatHelper` (VNĐ không quy đổi tỷ giá, định dạng ngày giờ VI/EN), `GlobalModelAdvice` (eager CSRF, `currentLang`, `currentReturnUrl`, `currentYear`), `DomainException`, `GlobalExceptionHandler`, `ErrorPageController` (400/403/404/409/500).
