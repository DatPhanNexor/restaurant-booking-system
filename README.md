<div align="center">
  <img src="docs/assets/readme/hero-banner.gif" alt="Restaurant Booking System — Animated Modular Monolith Banner" width="100%"/>
  <a href="https://git.io/typing-svg">
    <img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=600&size=20&duration=2800&pause=900&color=38BDF8&center=true&vCenter=true&width=820&height=46&lines=Smart%20Restaurant%20Booking;Table%20Reservation%20%26%20Food%20Ordering;VNPay%20QR%20Sandbox;Asynchronous%20Messaging%20with%20RabbitMQ;Java%2021%20%C2%B7%20Spring%20Boot%20%C2%B7%20Spring%20Modulith" alt="Typing animation"/>
  </a>
  <p>
    <img src="https://img.shields.io/badge/Java-21-0EA5E9?style=flat-square&labelColor=0F172A&logo=openjdk&logoColor=38BDF8" alt="Java 21"/>
    <img src="https://img.shields.io/badge/Spring_Boot-4.0.6-0284C7?style=flat-square&labelColor=0F172A&logo=springboot&logoColor=38BDF8" alt="Spring Boot 4.0.6"/>
    <img src="https://img.shields.io/badge/Spring_Modulith-2.0.10-0369A1?style=flat-square&labelColor=0F172A&logo=spring&logoColor=38BDF8" alt="Spring Modulith 2.0.10"/>
    <img src="https://img.shields.io/badge/Thymeleaf-SSR-0EA5E9?style=flat-square&labelColor=0F172A&logo=thymeleaf&logoColor=38BDF8" alt="Thymeleaf"/>
    <img src="https://img.shields.io/badge/MySQL-8.0-0284C7?style=flat-square&labelColor=0F172A&logo=mysql&logoColor=38BDF8" alt="MySQL 8.0"/>
    <br/>
    <img src="https://img.shields.io/badge/RabbitMQ-4-0369A1?style=flat-square&labelColor=0F172A&logo=rabbitmq&logoColor=38BDF8" alt="RabbitMQ 4"/>
    <img src="https://img.shields.io/badge/Docker-Compose-0EA5E9?style=flat-square&labelColor=0F172A&logo=docker&logoColor=38BDF8" alt="Docker Compose"/>
    <img src="https://img.shields.io/badge/Three.js-0.188-0284C7?style=flat-square&labelColor=0F172A&logo=threedotjs&logoColor=38BDF8" alt="Three.js 0.188"/>
    <img src="https://img.shields.io/badge/Playwright-E2E-0369A1?style=flat-square&labelColor=0F172A&logo=playwright&logoColor=38BDF8" alt="Playwright"/>
    <img src="https://img.shields.io/badge/VNPay_QR-Sandbox-0EA5E9?style=flat-square&labelColor=0F172A" alt="VNPay Sandbox"/>
  </p>
  <p>
    <a href="#tong-quan"><strong>Tổng quan</strong></a> ·
    <a href="#tinh-nang"><strong>Tính năng</strong></a> ·
    <a href="#kien-truc"><strong>Kiến trúc</strong></a> ·
    <a href="#cong-nghe"><strong>Công nghệ</strong></a> ·
    <a href="#cau-truc"><strong>Cấu trúc</strong></a> ·
    <a href="#cai-dat"><strong>Cài đặt</strong></a> ·
    <a href="#tai-khoan-demo"><strong>Tài khoản demo</strong></a> ·
    <a href="#kiem-thu"><strong>Kiểm thử</strong></a>
  </p>
</div>

---

<a id="tong-quan"></a>
## 1. Tổng quan

**Restaurant Booking System** (Hệ thống đặt bàn nhà hàng) là ứng dụng web xây dựng theo kiến trúc **Spring Boot Modular Monolith** trên **Java 21 LTS**, kiểm chứng ranh giới mô-đun tự động bằng **Spring Modulith**. Hệ thống hỗ trợ đặt bàn trực tuyến có khóa chống trùng lịch đồng thời, duyệt thực đơn và gọi món gắn lịch hẹn, quản trị vận hành nhà hàng, thanh toán **VNPay QR Sandbox** và thông báo bất đồng bộ qua **RabbitMQ** kết hợp **Transactional Outbox**. Giao diện hỗ trợ song ngữ **VI / EN** cùng chế độ **Light / Dark / System**.

---

<a id="tinh-nang"></a>
## 2. Tính năng

| Nhóm người dùng | Chức năng chính |
|---|---|
| **Khách vãng lai** | Xem thông tin nhà hàng, chính sách đặt/hủy bàn, 4 khu vực bàn ăn (`TABLE-01`–`TABLE-08`), tìm bàn trống theo ngày/giờ/số khách, khám phá thực đơn 6 danh mục (30 món Việt song ngữ VI/EN), tìm kiếm món, chuyển **VI / EN** và **Light / Dark / System**. |
| **Khách hàng (`ROLE_CUSTOMER`)** | Đăng ký, đăng nhập, cập nhật hồ sơ, đặt bàn chống trùng lịch (`RSV-...`), hủy bàn hợp lệ, quản lý giỏ món phiên, gửi đơn gọi món gắn lịch đặt bàn (`ORD-...`), thanh toán **Tại nhà hàng** hoặc **VNPay QR Sandbox** (`PAY...`), xem lịch sử và nhận thông báo RabbitMQ. |
| **Quản trị viên (`ROLE_ADMIN`)** | Quản lý bàn ăn (bật/tắt kèm bảo vệ lịch đang hoạt động), duyệt và cập nhật đặt bàn, quản lý danh mục & món ăn thực đơn, điều phối trạng thái bếp (`PENDING → CONFIRMED → PREPARING → SERVED`), theo dõi thanh toán và thống kê vận hành. |

---

<a id="kien-truc"></a>
## 3. Kiến trúc hệ thống

Dự án áp dụng kiến trúc **Modular Monolith** (không phải Microservices), gồm **11 mô-đun** (`shared`, `auth`, `restaurant`, `diningtable`, `menu`, `reservation`, `order`, `payment`, `notification`, `messaging`, `admin`) tổ chức theo gói tính năng và kiểm chứng không chu trình bằng `ApplicationModules.verify()` trong **Spring Modulith 2.0.10**.

```mermaid
flowchart TB
    Browser["Web Browser"]
    App["Spring Boot 4.0.6 + Thymeleaf<br/>(Spring Modulith 2.0.10)"]
    DB["MySQL 8.0 + phpMyAdmin 5.2.2"]
    MQ["RabbitMQ 4<br/>(Transactional Outbox)"]
    VNPay["VNPay QR Sandbox<br/>(HMAC-SHA512)"]

    Browser --> App
    App --> DB
    App --> MQ
    App --> VNPay

    style Browser fill:#F0F9FF,stroke:#0EA5E9,color:#0F172A
    style App fill:#0EA5E9,stroke:#0369A1,color:#FFFFFF
    style DB fill:#F0F9FF,stroke:#0284C7,color:#0F172A
    style MQ fill:#F0F9FF,stroke:#0284C7,color:#0F172A
    style VNPay fill:#F0F9FF,stroke:#0284C7,color:#0F172A
```

- **Controller** tiếp nhận yêu cầu HTTP, kiểm tra dữ liệu đầu vào (`Bean Validation`) và trả về giao diện Thymeleaf.
- **Service** xử lý toàn bộ nghiệp vụ, phân quyền phía máy chủ và khóa bi quan (`PESSIMISTIC_WRITE`) chống đặt trùng bàn.
- **Repository** đóng gói trong gói `internal/` của từng mô-đun, ngăn truy cập chéo không hợp lệ.
- **Transactional Outbox & RabbitMQ** ghi sự kiện cùng giao dịch MySQL rồi chuyển tiếp bất đồng bộ tới consumer idempotent kèm retry và DLQ.

> Sơ đồ thành phần sinh từ bytecode: [`docs/architecture/modulith/components.puml`](docs/architecture/modulith/components.puml) · Các quyết định kiến trúc: [`docs/adr/`](docs/adr/).

---

<a id="cong-nghe"></a>
## 4. Công nghệ sử dụng

| Thành phần | Công nghệ & Phiên bản |
|---|---|
| **Backend** | Java 21 LTS, Spring Boot `4.0.6`, Spring MVC, Spring Security, Spring Data JPA |
| **Architecture** | Spring Modulith `2.0.10` (Modular Monolith) |
| **Frontend** | Thymeleaf, Layout Dialect, HTML5, CSS3, Vanilla JavaScript |
| **3D & Animation** | Three.js `0.188.0`, GSAP `3.15.1` (cục bộ, không phụ thuộc CDN) |
| **Database** | MySQL `8.0`, phpMyAdmin `5.2.2` |
| **Messaging** | RabbitMQ `4` (`rabbitmq:4-management`), Spring AMQP |
| **Payment** | VNPay QR Sandbox `v2.1.0` (`vnp_BankCode=VNPAYQR`, HMAC-SHA512) |
| **Testing** | JUnit 5, Mockito, MockMvc, Spring Modulith Test, Playwright (`^1.52.0`) |
| **Deployment** | Docker Compose, Multi-stage Dockerfiles |

---

<a id="cau-truc"></a>
## 5. Cấu trúc dự án

```text
restaurant-booking-system/
├── .agent/                         # Kịch bản kiểm thử concurrency & dọn dẹp DB demo
├── .github/                        # Cấu hình GitHub Actions CI
├── .mvn/                           # Maven Wrapper metadata
├── docker/
│   ├── web/                        # Multi-stage Dockerfile Spring Boot (Java 21)
│   └── database/                   # Custom local-demo Dockerfile (MySQL 8.0 + phpMyAdmin 5.2.2)
├── docs/                           # ADR, sơ đồ Spring Modulith & tài nguyên tài liệu
├── e2e/                            # Kiểm thử Playwright E2E và demo trực quan
├── src/
│   ├── main/                       # 11 mô-đun Java, cấu hình YAML, i18n, templates, static
│   └── test/                       # Unit, integration, ModularityTests & module test
├── .env.example                    # Mẫu biến môi trường cục bộ và VNPay Sandbox
├── compose.yaml                    # Kiến trúc mặc định 3 container & 3 cổng web
├── compose.external-ports.yaml     # Override mở cổng MySQL (3307) & AMQP (5672) khi chạy local
├── pom.xml                         # Maven, Spring Boot 4.0.6 & Spring Modulith 2.0.10
├── mvnw / mvnw.cmd                 # Maven Wrapper
└── README.md
```

---

<a id="cai-dat"></a>
## 6. Cài đặt và khởi chạy

### Khởi chạy bằng Docker Compose (Khuyến nghị)

- **Yêu cầu:** Docker Desktop hỗ trợ Docker Compose v2.
- **Biến môi trường (tùy chọn):** `compose.yaml` đã có sẵn giá trị demo mặc định; chỉ cần sao chép `.env.example` thành `.env` (không commit) nếu muốn tùy chỉnh cổng hoặc cấu hình merchant **VNPay Sandbox**.

```powershell
docker compose up -d --build
docker compose ps
```

Ba container được khởi chạy trong project `restaurant-booking-system`:

```text
restaurant-booking-system
├── restaurant-web
├── restaurant-database
└── restaurant-rabbitmq
```

| Dịch vụ | Địa chỉ |
|---|---|
| **Restaurant Booking System** | http://localhost:8080 |
| **phpMyAdmin** | http://localhost:8081 |
| **RabbitMQ Management** | http://localhost:15672 |

Kiểm tra nhanh trạng thái ứng dụng và dừng an toàn (bảo toàn dữ liệu):

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
docker compose stop
```

### Chạy bằng IntelliJ IDEA

1. Chọn **File → Open** và mở tệp `pom.xml` ở thư mục gốc (`Open as Project`).
2. Chọn **Project SDK** là **JDK 21** và chờ import Maven dependencies.
3. Dừng container web để giải phóng cổng `8080` và bật MySQL (`127.0.0.1:3307`) + RabbitMQ (`127.0.0.1:5672`):
   ```powershell
   docker compose stop restaurant-web
   docker compose -f compose.yaml -f compose.external-ports.yaml up -d restaurant-database restaurant-rabbitmq
   ```
4. Cấu hình **Active profile** = `local` (hoặc `-Dspring.profiles.active=local`) và chạy `com.restaurant.booking.RestaurantBookingSystemApplication`.
5. Lệnh chạy tương đương từ terminal:
   ```powershell
   .\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local
   ```

> Để quay lại chế độ chạy 3 container Docker mặc định (đóng lại cổng `3307` và `5672`), chạy `docker compose up -d --build`.

---

<a id="tai-khoan-demo"></a>
## 7. Tài khoản demo

Dành riêng cho môi trường demo cục bộ (không sử dụng cho triển khai thực tế):

| Dịch vụ | Vai trò / Phạm vi | Tài khoản | Mật khẩu demo |
|---|---|---|---|
| **Ứng dụng (`:8080`)** | Quản trị viên (`ADMIN`) | `admin@example.com` | `Admin@123` |
| **Ứng dụng (`:8080`)** | Khách hàng 01 (`CUSTOMER`) | `customer@example.com` | `Customer@123` |
| **Ứng dụng (`:8080`)** | Khách hàng 02 (`CUSTOMER`) | `customer2@example.com` | `Customer@123` |
| **phpMyAdmin (`:8081`)** | MySQL (`restaurant_booking_db`) | `restaurant_app` | `restaurant_app_2026` |
| **RabbitMQ (`:15672`)** | Management UI | `restaurant_mq` | `restaurant_mq_2026` |

---

<a id="kiem-thu"></a>
## 8. Kiểm thử

### Maven (Backend & Spring Modulith)

```powershell
.\mvnw.cmd -B clean verify
```

Kết quả kiểm chứng gần nhất: **33/33** bài test đạt (`ModularityTests`, `DiningTableModuleTest`, đặt bàn, thực đơn/đơn món, thanh toán VNPay QR/IPN & i18n, RabbitMQ/Outbox và bảo mật/header Web MVC).

### Playwright (E2E & Trình diễn trực quan)

```powershell
cd e2e
npm ci
npx playwright install chromium
npm test
npm run demo:headed
```

- Kết quả kiểm chứng gần nhất: **11/11** bài test đạt (`npm run test:app` cho ứng dụng và `npm run test:infra` cho 3 cổng web, phpMyAdmin, RabbitMQ Management).
- Kiểm thử tranh chấp đặt bàn đồng thời trực tiếp trên MySQL 8.0: `.\.agent\scripts\test-mysql-concurrency.ps1`.
- Dọn dẹp bản ghi kiểm thử tự động an toàn (mặc định dry-run, sao lưu trước khi xóa với `-Execute`): `.\.agent\scripts\cleanup-demo-db.ps1`.

---

> **Ghi chú:** VNPay vận hành trên môi trường **Sandbox** (`vnp_BankCode=VNPAYQR`, cần merchant credentials trong `.env` cục bộ khi gọi cổng ngoài); `restaurant-database` kết hợp MySQL 8.0 và phpMyAdmin 5.2.2 trong custom image dành riêng cho **local demo** (môi trường production nên tách riêng); toàn bộ địa điểm, liên hệ, giá món và giao dịch đều là dữ liệu minh họa.
