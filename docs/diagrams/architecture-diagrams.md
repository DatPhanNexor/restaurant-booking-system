# Sơ đồ kỹ thuật bổ trợ — Restaurant Booking System

## 1. Luồng đồng thời hai khách đặt cùng bàn (MySQL `PESSIMISTIC_WRITE`)

```mermaid
sequenceDiagram
    participant T1 as Transaction 1 (Khách A)
    participant DB as MySQL InnoDB (dining_tables + reservations)
    participant T2 as Transaction 2 (Khách B)

    par Gửi đồng thời
        T1->>DB: BEGIN (READ COMMITTED) + SELECT ... FOR UPDATE (table M01)
        T2->>DB: BEGIN (READ COMMITTED) + SELECT ... FOR UPDATE (table M01)
    end
    Note over T2,DB: T2 chờ khóa hàng M01 từ T1
    T1->>DB: Kiểm tra trùng (0 dòng) -> INSERT RSV-... CONFIRMED + outbox
    T1->>DB: COMMIT (nhả khóa M01)
    DB-->>T2: Cấp khóa hàng M01 cho T2
    T2->>DB: Kiểm tra trùng -> thấy đơn đã COMMIT của T1
    T2->>DB: ROLLBACK & trả HTTP 409 Conflict
```

## 2. Khóa đồng thời giữa Hủy bàn và Đặt món (`ReservationRepository.findByIdForUpdate`)

```mermaid
sequenceDiagram
    participant Cancel as Transaction Hủy bàn
    participant DB as MySQL InnoDB (reservations + food_orders + payments)
    participant Order as Transaction Đặt món

    par Gửi gần như cùng lúc
        Cancel->>DB: SELECT ... FROM reservations WHERE id=? FOR UPDATE
        Order->>DB: SELECT ... FROM reservations WHERE id=? FOR UPDATE
    end
    Cancel->>DB: Kiểm tra không có đơn món PREPARING/SERVED và không có Payment PAID
    Cancel->>DB: Hủy bàn & hủy đơn món PENDING/CONFIRMED + COMMIT
    DB-->>Order: Cấp khóa hàng Reservation
    Order->>DB: Đọc thấy status = CANCELLED -> ném BusinessRuleException
```

## 3. Luồng xác thực IPN VNPay Sandbox và phát sự kiện RabbitMQ

```mermaid
sequenceDiagram
    participant V as VNPay Sandbox Server
    participant C as PaymentController (/payments/vnpay/ipn)
    participant S as PaymentService
    participant DB as MySQL (payments + outbox_events)
    participant MQ as RabbitMQ (restaurant-rabbitmq)

    V->>C: GET /payments/vnpay/ipn?vnp_TxnRef=...&vnp_Amount=...&vnp_SecureHash=...
    C->>S: processVnpayIpn(params)
    S->>S: Xác thực HMAC-SHA512 (constant-time) + vnp_TmnCode
    S->>DB: SELECT payments WHERE transaction_reference=? FOR UPDATE
    S->>S: Kiểm tra vnp_Amount == payment.amount * 100 & idempotency
    alt Đã PAID hoặc đã xử lý trước đó
        S-->>V: {"RspCode":"02","Message":"Order already confirmed"} (không hạ cấp PAID)
    else Hợp lệ & vnp_ResponseCode == 00
        S->>DB: UPDATE payments SET status='PAID', paid_at=NOW() + INSERT outbox_events (PAYMENT_CONFIRMED)
        S->>DB: COMMIT
        S->>MQ: afterCommit -> publish PaymentConfirmedEvent (Publisher Confirm ACK)
        S-->>V: {"RspCode":"00","Message":"Confirm Success"}
    end
```
