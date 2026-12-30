# Concurrency verification script against live Docker MySQL + Spring Boot app.
# Launches two simultaneous HTTP POST /reservations requests for the exact same physical table & slot.
# Expected: exactly 1 succeeds (HTTP 302 -> /reservations/{id}) and 1 is rejected (HTTP 409 Conflict).

param(
    [string]$BaseUrl = "http://127.0.0.1:8080",
    [string]$TableId = "4",
    [string]$SlotTime = "15:00",
    [int]$DaysAhead = 15
)

$ErrorActionPreference = "Stop"
$targetDate = (Get-Date).AddDays($DaysAhead).ToString("yyyy-MM-dd")
Write-Host "Testing concurrent booking on tableId=$TableId date=$targetDate startTime=$SlotTime" -ForegroundColor Cyan

$workerScript = {
    param($baseUrl, $email, $password, $tableId, $date, $time, $startAtTicks)

    Add-Type -AssemblyName System.Net.Http
    $handler = New-Object System.Net.Http.HttpClientHandler
    $handler.AllowAutoRedirect = $false
    $handler.UseCookies = $true
    $handler.CookieContainer = New-Object System.Net.CookieContainer
    $client = New-Object System.Net.Http.HttpClient($handler)

    try {
        $loginHtml = $client.GetStringAsync("$baseUrl/login").GetAwaiter().GetResult()
        if ($loginHtml -notmatch 'name="_csrf" value="([^"]+)"') {
            return [pscustomobject]@{ Email = $email; Status = 0; Location = "No CSRF on /login" }
        }
        $loginDict = New-Object "System.Collections.Generic.Dictionary[string,string]"
        $loginDict.Add("email", $email)
        $loginDict.Add("password", $password)
        $loginDict.Add("_csrf", $Matches[1])
        $loginBody = New-Object System.Net.Http.FormUrlEncodedContent($loginDict)
        $loginResp = $client.PostAsync("$baseUrl/login", $loginBody).GetAwaiter().GetResult()

        $formHtml = $client.GetStringAsync("$baseUrl/reservations/new").GetAwaiter().GetResult()
        if ($formHtml -notmatch 'name="_csrf" value="([^"]+)"') {
            return [pscustomobject]@{ Email = $email; Status = 0; Location = "No CSRF on /reservations/new (login $([int]$loginResp.StatusCode))" }
        }
        $postDict = New-Object "System.Collections.Generic.Dictionary[string,string]"
        $postDict.Add("diningTableId", $tableId)
        $postDict.Add("reservationDate", $date)
        $postDict.Add("startTime", $time)
        $postDict.Add("guestCount", "2")
        $postDict.Add("specialRequest", "MySQL concurrency test ($email)")
        $postDict.Add("_csrf", $Matches[1])
        $postBody = New-Object System.Net.Http.FormUrlEncodedContent($postDict)

        while ([DateTime]::UtcNow.Ticks -lt $startAtTicks) {
            Start-Sleep -Milliseconds 10
        }

        $resp = $client.PostAsync("$baseUrl/reservations", $postBody).GetAwaiter().GetResult()
        $location = if ($resp.Headers.Location) { $resp.Headers.Location.ToString() } else { "" }
        return [pscustomobject]@{
            Email    = $email
            Status   = [int]$resp.StatusCode
            Location = $location
        }
    } finally {
        $client.Dispose()
    }
}

$barrierTicks = [DateTime]::UtcNow.AddSeconds(3).Ticks
$job1 = Start-Job -ScriptBlock $workerScript -ArgumentList $BaseUrl, "customer@example.com", "Customer@123", $TableId, $targetDate, $SlotTime, $barrierTicks
$job2 = Start-Job -ScriptBlock $workerScript -ArgumentList $BaseUrl, "customer2@example.com", "Customer@123", $TableId, $targetDate, $SlotTime, $barrierTicks

$results = Receive-Job -Job $job1, $job2 -Wait -AutoRemoveJob
$results | Format-Table -AutoSize

$succeeded = @($results | Where-Object { $_.Status -eq 302 -and $_.Location -match '/reservations/\d+' })
$conflicted = @($results | Where-Object { $_.Status -eq 409 })

if ($succeeded.Count -eq 1 -and $conflicted.Count -eq 1) {
    Write-Host "PASS: Exactly 1 concurrent reservation succeeded (302) and 1 was safely rejected (409 Conflict)." -ForegroundColor Green
    exit 0
} else {
    Write-Host "FAIL: Unexpected concurrency outcomes (succeeded=$($succeeded.Count), conflicted=$($conflicted.Count))." -ForegroundColor Red
    exit 1
}
