<#
.SYNOPSIS
  Safe, transactional local-demo database cleanup & standardization tool for Restaurant Booking System.

.DESCRIPTION
  - Defaults to -DryRun (read-only audit report; makes zero modifications).
  - Always creates a logical mysqldump backup BEFORE modifying data when -Execute is passed.
  - Deletes ONLY positively identified disposable automated test/E2E records (e2e.*@example.com,
    concurrency/demo-headed test bookings) in strict foreign-key order inside a single transaction.
  - NEVER disables FOREIGN_KEY_CHECKS, NEVER truncates tables, NEVER deletes Docker volumes,
    NEVER deletes unknown user accounts.
  - With -StandardizeFixtures, normalizes the 3 core demo accounts, 8 TABLE-01..TABLE-08 codes,
    relative demonstration dates, and compact coherent demo scenarios (zero fake PAID VNPay rows).
#>
param(
    [switch]$Execute,
    [switch]$StandardizeFixtures,
    [string]$BackupDir = (Join-Path ([System.IO.Path]::GetTempPath()) "restaurant-booking-system-backups")
)

$ErrorActionPreference = "Stop"

function Invoke-DemoSql([string]$Sql) {
    $Sql | docker compose exec -T restaurant-database mysql -urestaurant_app -prestaurant_app_2026 --default-character-set=utf8mb4 restaurant_booking_db
    if ($LASTEXITCODE -ne 0) {
        throw "MySQL query execution failed with exit code $LASTEXITCODE"
    }
}

Write-Host "=== Restaurant Booking System - Safe Demo DB Audit ===" -ForegroundColor Cyan

$dryRunQuery = @"
SELECT 'DISPOSABLE_E2E_USERS' AS category, COUNT(*) AS cnt
FROM users WHERE email LIKE 'e2e.%@example.com'
UNION ALL
SELECT 'RETAINED_CORE_OR_OTHER_USERS', COUNT(*)
FROM users WHERE email NOT LIKE 'e2e.%@example.com'
UNION ALL
SELECT 'DISPOSABLE_TEST_RESERVATIONS', COUNT(*)
FROM reservations r
JOIN users u ON r.user_id = u.id
WHERE r.reservation_code NOT LIKE 'RSV-DEMO-%'
  AND (
    u.email LIKE 'e2e.%@example.com'
    OR COALESCE(r.special_request, '') LIKE '%concurrency%'
    OR COALESCE(r.special_request, '') LIKE '%Headed%'
    OR COALESCE(r.special_request, '') LIKE '%E2E%'
    OR COALESCE(r.special_request, '') LIKE '%resilience test%'
    OR COALESCE(r.special_request, '') LIKE '%(Demo)%'
  )
UNION ALL
SELECT 'RETAINED_DEMO_RESERVATIONS', COUNT(*)
FROM reservations r
WHERE r.reservation_code LIKE 'RSV-DEMO-%'
UNION ALL
SELECT 'MENU_CATEGORIES_PRESERVED', COUNT(*) FROM menu_categories
UNION ALL
SELECT 'MENU_ITEMS_PRESERVED', COUNT(*) FROM menu_items;
"@

Invoke-DemoSql $dryRunQuery

if (-not $Execute) {
    Write-Host "`n[DRY-RUN ONLY] No changes were applied. Re-run with -Execute (and optionally -StandardizeFixtures) to apply." -ForegroundColor Yellow
    exit 0
}

# 1. Mandatory pre-cleanup logical backup
New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$backupFile = Join-Path $BackupDir "backup-before-cleanup-$timestamp.sql"
Write-Host "`nCreating logical mysqldump backup -> $backupFile ..." -ForegroundColor Cyan
docker compose exec -T restaurant-database mysqldump --no-tablespaces -urestaurant_app -prestaurant_app_2026 --single-transaction --routines --triggers restaurant_booking_db | Out-File -FilePath $backupFile -Encoding utf8
if ($LASTEXITCODE -ne 0 -or -not (Test-Path $backupFile) -or (Get-Item $backupFile).Length -lt 1024) {
    throw "Backup failed or produced empty file. Aborting cleanup safely."
}
Write-Host "Backup verified ($([math]::Round((Get-Item $backupFile).Length / 1KB, 1)) KB)." -ForegroundColor Green

# 2. Transactional cleanup strictly honoring all foreign keys
$cleanupSql = @"
START TRANSACTION;

CREATE TEMPORARY TABLE tmp_disposable_users AS
SELECT id FROM users WHERE email LIKE 'e2e.%@example.com';

CREATE TEMPORARY TABLE tmp_disposable_reservations AS
SELECT r.id
FROM reservations r
LEFT JOIN tmp_disposable_users du ON r.user_id = du.id
WHERE r.reservation_code NOT LIKE 'RSV-DEMO-%'
  AND (
    du.id IS NOT NULL
    OR COALESCE(r.special_request, '') LIKE '%concurrency%'
    OR COALESCE(r.special_request, '') LIKE '%Headed%'
    OR COALESCE(r.special_request, '') LIKE '%E2E%'
    OR COALESCE(r.special_request, '') LIKE '%resilience test%'
    OR COALESCE(r.special_request, '') LIKE '%(Demo)%'
  );

CREATE TEMPORARY TABLE tmp_disposable_orders AS
SELECT o.id
FROM food_orders o
JOIN tmp_disposable_reservations dr ON o.reservation_id = dr.id;

-- Delete strictly in child -> parent FK order
DELETE p FROM payments p
JOIN tmp_disposable_orders dord ON p.food_order_id = dord.id;

DELETE oi FROM food_order_items oi
JOIN tmp_disposable_orders dord ON oi.food_order_id = dord.id;

DELETE o FROM food_orders o
JOIN tmp_disposable_orders dord ON o.id = dord.id;

DELETE n FROM notifications n
WHERE n.user_id IN (SELECT id FROM tmp_disposable_users)
   OR n.reservation_id IN (SELECT id FROM tmp_disposable_reservations)
   OR n.order_id IN (SELECT id FROM tmp_disposable_orders);

DELETE r FROM reservations r
JOIN tmp_disposable_reservations dr ON r.id = dr.id;

DELETE u FROM users u
JOIN tmp_disposable_users du ON u.id = du.id;

DROP TEMPORARY TABLE tmp_disposable_orders;
DROP TEMPORARY TABLE tmp_disposable_reservations;
DROP TEMPORARY TABLE tmp_disposable_users;

COMMIT;
"@

Write-Host "Executing transactional disposable-artifact cleanup..." -ForegroundColor Cyan
Invoke-DemoSql $cleanupSql

if ($StandardizeFixtures) {
    Write-Host "Standardizing core demo accounts, TABLE-01..TABLE-08 codes, and coherent demo scenarios..." -ForegroundColor Cyan
    $standardizeSql = @"
START TRANSACTION;

-- 1. Standardize canonical generic demo account names (preserving IDs 1, 2, 3 and passwords)
UPDATE users SET full_name = 'Quản trị viên' WHERE LOWER(email) = 'admin@example.com';
UPDATE users SET full_name = 'Khách hàng 01' WHERE LOWER(email) = 'customer@example.com';
UPDATE users SET full_name = 'Khách hàng 02' WHERE LOWER(email) = 'customer2@example.com';

-- 2. Standardize seeded dining table codes to TABLE-01..TABLE-08 (preserving IDs 1..8)
UPDATE dining_tables SET table_code = 'TABLE-01' WHERE table_code = 'W01';
UPDATE dining_tables SET table_code = 'TABLE-02' WHERE table_code = 'W02';
UPDATE dining_tables SET table_code = 'TABLE-03' WHERE table_code = 'M01';
UPDATE dining_tables SET table_code = 'TABLE-04' WHERE table_code = 'M02';
UPDATE dining_tables SET table_code = 'TABLE-05' WHERE table_code = 'M03';
UPDATE dining_tables SET table_code = 'TABLE-06', name = 'Bàn Sân Vườn 01' WHERE table_code = 'G01';
UPDATE dining_tables SET table_code = 'TABLE-07', name = 'Bàn Sân Vườn 02' WHERE table_code = 'G02';
UPDATE dining_tables SET table_code = 'TABLE-08' WHERE table_code = 'V01';

-- 3. Keep demo reservation dates fresh & relative to CURDATE() (no hardcoded past/far-future years)
UPDATE reservations SET reservation_date = DATE_ADD(CURDATE(), INTERVAL 2 DAY) WHERE reservation_code = 'RSV-DEMO-CONF01';
UPDATE reservations SET reservation_date = DATE_ADD(CURDATE(), INTERVAL 3 DAY) WHERE reservation_code = 'RSV-DEMO-PEND01';
UPDATE reservations SET reservation_date = DATE_SUB(CURDATE(), INTERVAL 2 DAY) WHERE reservation_code = 'RSV-DEMO-DONE01';

-- Ensure 4th demo reservation scenario: CANCELLED (idempotent insert)
INSERT INTO reservations (reservation_code, user_id, dining_table_id, reservation_date, start_time, end_time, guest_count, status, special_request, cancellation_reason, created_at, updated_at)
SELECT 'RSV-DEMO-CANC01', u.id, t.id, DATE_ADD(CURDATE(), INTERVAL 4 DAY), '19:00:00', '20:30:00', 4, 'CANCELLED',
       'Đặt bàn tối cuối tuần (dữ liệu minh họa).', 'Khách hàng thay đổi kế hoạch (dữ liệu minh họa).', NOW(), NOW()
FROM users u
JOIN dining_tables t ON t.table_code = 'TABLE-04'
WHERE LOWER(u.email) = 'customer2@example.com'
  AND NOT EXISTS (SELECT 1 FROM reservations WHERE reservation_code = 'RSV-DEMO-CANC01');

-- 4. Seed 3 coherent demo food orders (PENDING, PREPARING, SERVED) idempotently
INSERT INTO food_orders (order_code, reservation_id, status, total_amount, note, idempotency_key, created_at, updated_at)
SELECT 'ORD-DEMO-PEND01', r.id, 'PENDING', 260000.00, 'Phục vụ khi khách đến bàn (dữ liệu minh họa).', 'demo-ord-pend-01', NOW(), NOW()
FROM reservations r
WHERE r.reservation_code = 'RSV-DEMO-CONF01'
  AND NOT EXISTS (SELECT 1 FROM food_orders WHERE order_code = 'ORD-DEMO-PEND01');

INSERT INTO food_order_items (food_order_id, menu_item_id, item_name_snapshot, unit_price_snapshot, quantity, line_total)
SELECT o.id, m.id, m.name, m.price, 1, m.price
FROM food_orders o
JOIN menu_items m ON m.name = 'Gỏi cuốn tôm'
WHERE o.order_code = 'ORD-DEMO-PEND01'
  AND NOT EXISTS (SELECT 1 FROM food_order_items WHERE food_order_id = o.id AND menu_item_id = m.id);

INSERT INTO food_order_items (food_order_id, menu_item_id, item_name_snapshot, unit_price_snapshot, quantity, line_total)
SELECT o.id, m.id, m.name, m.price, 1, m.price
FROM food_orders o
JOIN menu_items m ON m.name = 'Bò nướng sốt tiêu'
WHERE o.order_code = 'ORD-DEMO-PEND01'
  AND NOT EXISTS (SELECT 1 FROM food_order_items WHERE food_order_id = o.id AND menu_item_id = m.id);

INSERT INTO food_orders (order_code, reservation_id, status, total_amount, note, idempotency_key, created_at, updated_at)
SELECT 'ORD-DEMO-PREP01', r.id, 'PREPARING', 215000.00, 'Ít cay (dữ liệu minh họa).', 'demo-ord-prep-01', NOW(), NOW()
FROM reservations r
WHERE r.reservation_code = 'RSV-DEMO-CONF01'
  AND NOT EXISTS (SELECT 1 FROM food_orders WHERE order_code = 'ORD-DEMO-PREP01');

INSERT INTO food_order_items (food_order_id, menu_item_id, item_name_snapshot, unit_price_snapshot, quantity, line_total)
SELECT o.id, m.id, m.name, m.price, 1, m.price
FROM food_orders o
JOIN menu_items m ON m.name = 'Cá hồi áp chảo'
WHERE o.order_code = 'ORD-DEMO-PREP01'
  AND NOT EXISTS (SELECT 1 FROM food_order_items WHERE food_order_id = o.id AND menu_item_id = m.id);

INSERT INTO food_orders (order_code, reservation_id, status, total_amount, note, idempotency_key, created_at, updated_at)
SELECT 'ORD-DEMO-SERV01', r.id, 'SERVED', 320000.00, 'Bữa trưa hoàn tất (dữ liệu minh họa).', 'demo-ord-serv-01', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM reservations r
WHERE r.reservation_code = 'RSV-DEMO-DONE01'
  AND NOT EXISTS (SELECT 1 FROM food_orders WHERE order_code = 'ORD-DEMO-SERV01');

INSERT INTO food_order_items (food_order_id, menu_item_id, item_name_snapshot, unit_price_snapshot, quantity, line_total)
SELECT o.id, m.id, m.name, m.price, 1, m.price
FROM food_orders o
JOIN menu_items m ON m.name = 'Lẩu hải sản'
WHERE o.order_code = 'ORD-DEMO-SERV01'
  AND NOT EXISTS (SELECT 1 FROM food_order_items WHERE food_order_id = o.id AND menu_item_id = m.id);

-- 5. Seed clearly labeled PENDING sandbox/demo payment fixtures (ZERO invented fake PAID VNPay transactions!)
INSERT INTO payments (food_order_id, transaction_reference, amount, currency, payment_method, status, created_at, updated_at)
SELECT o.id, 'PAYDEMO001VNPAYQR', o.total_amount, 'VND', 'VNPAY_SANDBOX', 'PENDING', NOW(), NOW()
FROM food_orders o
WHERE o.order_code = 'ORD-DEMO-PEND01'
  AND NOT EXISTS (SELECT 1 FROM payments WHERE transaction_reference = 'PAYDEMO001VNPAYQR');

INSERT INTO payments (food_order_id, transaction_reference, amount, currency, payment_method, status, created_at, updated_at)
SELECT o.id, 'PAYDEMO002COUNTER', o.total_amount, 'VND', 'PAY_AT_RESTAURANT', 'PENDING', NOW(), NOW()
FROM food_orders o
WHERE o.order_code = 'ORD-DEMO-PREP01'
  AND NOT EXISTS (SELECT 1 FROM payments WHERE transaction_reference = 'PAYDEMO002COUNTER');

-- Re-sync order totals strictly from persisted food_order_items
UPDATE food_orders o
SET o.total_amount = (SELECT COALESCE(SUM(oi.line_total), 0.00) FROM food_order_items oi WHERE oi.food_order_id = o.id)
WHERE o.order_code LIKE 'ORD-DEMO-%';

UPDATE payments p
JOIN food_orders o ON p.food_order_id = o.id
SET p.amount = o.total_amount
WHERE p.transaction_reference LIKE 'PAYDEMO%';

COMMIT;
"@
    Invoke-DemoSql $standardizeSql
}

# 3. Referential integrity & final state verification
Write-Host "`nVerifying referential integrity and final row counts..." -ForegroundColor Cyan
$verifySql = @"
SELECT 'users' AS tbl, COUNT(*) AS cnt FROM users
UNION ALL SELECT 'dining_tables', COUNT(*) FROM dining_tables
UNION ALL SELECT 'menu_categories', COUNT(*) FROM menu_categories
UNION ALL SELECT 'menu_items', COUNT(*) FROM menu_items
UNION ALL SELECT 'reservations', COUNT(*) FROM reservations
UNION ALL SELECT 'food_orders', COUNT(*) FROM food_orders
UNION ALL SELECT 'food_order_items', COUNT(*) FROM food_order_items
UNION ALL SELECT 'payments', COUNT(*) FROM payments
UNION ALL SELECT 'notifications', COUNT(*) FROM notifications;

SELECT 'ORPHAN_RESERVATIONS' AS integrity_check, COUNT(*) AS violations FROM reservations r LEFT JOIN users u ON r.user_id = u.id LEFT JOIN dining_tables t ON r.dining_table_id = t.id WHERE u.id IS NULL OR t.id IS NULL
UNION ALL
SELECT 'ORPHAN_ORDERS', COUNT(*) FROM food_orders o LEFT JOIN reservations r ON o.reservation_id = r.id WHERE r.id IS NULL
UNION ALL
SELECT 'ORPHAN_ORDER_ITEMS', COUNT(*) FROM food_order_items oi LEFT JOIN food_orders o ON oi.food_order_id = o.id WHERE o.id IS NULL
UNION ALL
SELECT 'ORPHAN_PAYMENTS', COUNT(*) FROM payments p LEFT JOIN food_orders o ON p.food_order_id = o.id WHERE o.id IS NULL
UNION ALL
SELECT 'ORPHAN_NOTIFICATIONS', COUNT(*) FROM notifications n LEFT JOIN users u ON n.user_id = u.id WHERE u.id IS NULL;

SELECT id, full_name, email, role FROM users ORDER BY id;
SELECT id, table_code, name, seating_zone, capacity FROM dining_tables ORDER BY id;
SELECT id, reservation_code, user_id, dining_table_id, reservation_date, status FROM reservations ORDER BY id;
SELECT id, order_code, reservation_id, status, total_amount FROM food_orders ORDER BY id;
SELECT id, transaction_reference, food_order_id, payment_method, status, amount FROM payments ORDER BY id;
"@

Invoke-DemoSql $verifySql
Write-Host "`nSafe demo database cleanup completed successfully!" -ForegroundColor Green
