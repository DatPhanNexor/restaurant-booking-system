# Safe validation script for Restaurant Booking System (Windows PowerShell 5.1)
$ErrorActionPreference = "Stop"

Write-Host "=== 1. Checking Java 21 ===" -ForegroundColor Cyan
java -version

Write-Host "`n=== 2. Running Maven clean verify ===" -ForegroundColor Cyan
.\mvnw.cmd -B clean verify
if ($LASTEXITCODE -ne 0) { throw "Maven verify failed." }

Write-Host "`n=== 3. Validating Docker Compose configuration ===" -ForegroundColor Cyan
docker compose config --quiet
if ($LASTEXITCODE -ne 0) { throw "docker compose config failed." }

Write-Host "`n=== 4. Checking Docker service status (3 core containers) ===" -ForegroundColor Cyan
docker compose ps

Write-Host "`n=== 5. Checking all 3 published HTTP web ports (8080, 8081, 15672) ===" -ForegroundColor Cyan
$health = Invoke-RestMethod -Uri "http://127.0.0.1:8080/actuator/health" -TimeoutSec 10
Write-Host ("restaurant-web (8080) health: " + $health.status)
$pma = Invoke-WebRequest -Uri "http://127.0.0.1:8081" -UseBasicParsing -TimeoutSec 10
Write-Host ("restaurant-database phpMyAdmin (8081) HTTP: " + $pma.StatusCode)
$rmq = Invoke-WebRequest -Uri "http://127.0.0.1:15672" -UseBasicParsing -TimeoutSec 10
Write-Host ("restaurant-rabbitmq Management (15672) HTTP: " + $rmq.StatusCode)

Write-Host "`nValidation complete." -ForegroundColor Green
