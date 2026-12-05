$ErrorActionPreference = 'Stop'
$api = 'http://localhost:8080/api'
$timestamp = Get-Date -Format 'yyyyMMddHHmmss'
$email1 = "e2e_${timestamp}_1@moc.vn"
$email2 = "e2e_${timestamp}_2@moc.vn"
$testPassword = 'Test1234'
$rows = New-Object System.Collections.Generic.List[object]
$user1Token = $null
$user2Token = $null
$orderId = $null
$productId = $null
$originalName = "E2E User $timestamp"
$updatedName = "E2E Updated $timestamp"

function Invoke-Api {
    param(
        [Parameter(Mandatory = $true)][string]$Method,
        [Parameter(Mandatory = $true)][string]$Path,
        [object]$Body = $null,
        [string]$Token = $null
    )

    $headers = @{}
    if ($Token) { $headers.Authorization = "Bearer $Token" }
    $request = @{
        Uri = "$api$Path"
        Method = $Method
        Headers = $headers
        UseBasicParsing = $true
        ErrorAction = 'Stop'
    }
    if ($null -ne $Body) {
        $request.ContentType = 'application/json; charset=utf-8'
        $request.Body = ConvertTo-Json -InputObject $Body -Depth 10 -Compress
    }

    try {
        $response = Invoke-WebRequest @request
        return [pscustomobject]@{ Status = [int]$response.StatusCode; Body = [string]$response.Content }
    } catch {
        $response = $_.Exception.Response
        if ($null -eq $response) {
            return [pscustomobject]@{ Status = 0; Body = $_.Exception.Message }
        }
        $status = [int]$response.StatusCode
        $bodyText = ''
        try {
            $reader = New-Object System.IO.StreamReader($response.GetResponseStream())
            $bodyText = $reader.ReadToEnd()
            $reader.Dispose()
        } catch { }
        return [pscustomobject]@{ Status = $status; Body = $bodyText }
    }
}

function Convert-BodyToJson {
    param([string]$Body)
    try { return ($Body | ConvertFrom-Json -ErrorAction Stop) } catch { return $null }
}

function Normalize-Message {
    param([string]$Value)
    if ($null -eq $Value) { return '' }
    $normalized = $Value.Normalize([Text.NormalizationForm]::FormD)
    $normalized = [regex]::Replace($normalized, '\p{Mn}+', '')
    return $normalized.Replace('đ', 'd').Replace('Đ', 'D').ToLowerInvariant()
}

function Get-Message {
    param([string]$Body)
    $json = Convert-BodyToJson $Body
    if ($null -ne $json -and $json.PSObject.Properties['message']) { return [string]$json.message }
    return $Body
}

function Add-Result {
    param([string]$Code, [string]$Description, [string]$Expected, [string]$Actual, [object]$Passed)
    $result = if ($null -eq $Passed) { 'BỎ QUA – cần admin' } elseif ([bool]$Passed) { 'PASS' } else { 'FAIL' }
    $rows.Add([pscustomobject]@{
        'Mã' = $Code
        'Mô tả' = $Description
        'Mong đợi' = $Expected
        'Thực tế' = $Actual
        'PASS/FAIL' = $result
    })
}

Write-Host "API smoke users: $email1 and $email2"

$register1 = Invoke-Api -Method Post -Path '/auth/register' -Body @{ name = $originalName; email = $email1; password = $testPassword }
$register1Json = Convert-BodyToJson $register1.Body
Add-Result 'API-01' 'Register user 1' 'HTTP 200' "HTTP $($register1.Status)" ($register1.Status -eq 200)

$duplicate = Invoke-Api -Method Post -Path '/auth/register' -Body @{ name = $originalName; email = $email1; password = $testPassword }
$duplicateMessage = Normalize-Message (Get-Message $duplicate.Body)
$duplicateOk = ($duplicate.Status -eq 400) -and $duplicateMessage.Contains('email da ton tai')
Add-Result 'API-02' 'Duplicate registration' 'HTTP 400, Email da ton tai' "HTTP $($duplicate.Status), message matched=$($duplicateMessage.Contains('email da ton tai'))" $duplicateOk

$register2 = Invoke-Api -Method Post -Path '/auth/register' -Body @{ name = "E2E User 2 $timestamp"; email = $email2; password = $testPassword }
Add-Result 'API-03' 'Register user 2' 'HTTP 200' "HTTP $($register2.Status)" ($register2.Status -eq 200)

$login1 = Invoke-Api -Method Post -Path '/auth/login' -Body @{ email = $email1; password = $testPassword }
$login1Json = Convert-BodyToJson $login1.Body
if ($login1Json -and $login1Json.token) { $user1Token = [string]$login1Json.token }
Add-Result 'API-04' 'Login user 1' 'HTTP 200 and token present' "HTTP $($login1.Status), token present=$([bool]$user1Token)" (($login1.Status -eq 200) -and [bool]$user1Token)

$loginWrong = Invoke-Api -Method Post -Path '/auth/login' -Body @{ email = $email1; password = 'Wrong1234' }
Add-Result 'API-05' 'Login with wrong password' 'HTTP 401' "HTTP $($loginWrong.Status)" ($loginWrong.Status -eq 401)

$login2 = Invoke-Api -Method Post -Path '/auth/login' -Body @{ email = $email2; password = $testPassword }
$login2Json = Convert-BodyToJson $login2.Body
if ($login2Json -and $login2Json.token) { $user2Token = [string]$login2Json.token }
Add-Result 'API-06' 'Login user 2' 'HTTP 200 and token present' "HTTP $($login2.Status), token present=$([bool]$user2Token)" (($login2.Status -eq 200) -and [bool]$user2Token)

$productsResponse = Invoke-Api -Method Get -Path '/products'
$products = Convert-BodyToJson $productsResponse.Body
$availableProducts = @($products | Where-Object { $_.available -eq $true })
if ($availableProducts.Count -gt 0) { $productId = [long]$availableProducts[0].id }
Add-Result 'API-07' 'GET products' 'HTTP 200 and at least one available product' "HTTP $($productsResponse.Status), available count=$($availableProducts.Count)" (($productsResponse.Status -eq 200) -and ($availableProducts.Count -gt 0))

if ($user1Token -and $productId) {
    $createOrder = Invoke-Api -Method Post -Path '/orders' -Token $user1Token -Body @{ items = @(@{ productId = $productId; quantity = 1 }) }
    $orderJson = Convert-BodyToJson $createOrder.Body
    if ($orderJson -and $orderJson.id) { $orderId = [long]$orderJson.id }
    $orderPending = ($createOrder.Status -eq 201) -and ($orderJson.status -eq 'PENDING')
    Add-Result 'API-08' 'Create one-item order' 'HTTP 201 and status PENDING' "HTTP $($createOrder.Status), status=$($orderJson.status)" $orderPending

    $duplicateProductOrder = Invoke-Api -Method Post -Path '/orders' -Token $user1Token -Body @{ items = @(@{ productId = $productId; quantity = 1 }, @{ productId = $productId; quantity = 1 }) }
    Add-Result 'API-09' 'Reject duplicate productId lines' 'HTTP 400' "HTTP $($duplicateProductOrder.Status)" ($duplicateProductOrder.Status -eq 400)

    $quantityLimitOrder = Invoke-Api -Method Post -Path '/orders' -Token $user1Token -Body @{ items = @(@{ productId = $productId; quantity = 101 }) }
    Add-Result 'API-10' 'Reject quantity 101' 'HTTP 400' "HTTP $($quantityLimitOrder.Status)" ($quantityLimitOrder.Status -eq 400)
} else {
    Add-Result 'API-08' 'Create one-item order' 'HTTP 201 and status PENDING' 'SKIPPED: user1 login or available product unavailable' $false
    Add-Result 'API-09' 'Reject duplicate productId lines' 'HTTP 400' 'SKIPPED: prerequisite failed' $false
    Add-Result 'API-10' 'Reject quantity 101' 'HTTP 400' 'SKIPPED: prerequisite failed' $false
}

if ($user1Token) {
    $myOrders1Response = Invoke-Api -Method Get -Path '/orders/my' -Token $user1Token
    $myOrders1 = Convert-BodyToJson $myOrders1Response.Body
    $user1HasOrder = ($myOrders1Response.Status -eq 200) -and @($myOrders1 | Where-Object { [long]$_.id -eq $orderId }).Count -gt 0
    Add-Result 'API-11' 'User 1 sees own order' 'HTTP 200 and order is present' "HTTP $($myOrders1Response.Status), order present=$user1HasOrder" $user1HasOrder
} else {
    Add-Result 'API-11' 'User 1 sees own order' 'HTTP 200 and order is present' 'SKIPPED: login unavailable' $false
}

if ($user2Token -and $orderId) {
    $myOrders2Response = Invoke-Api -Method Get -Path '/orders/my' -Token $user2Token
    $myOrders2 = Convert-BodyToJson $myOrders2Response.Body
    $user2CannotSeeOrder = ($myOrders2Response.Status -eq 200) -and (@($myOrders2 | Where-Object { [long]$_.id -eq $orderId }).Count -eq 0)
    Add-Result 'API-12' 'User 2 cannot see user 1 order' 'HTTP 200 and order is absent' "HTTP $($myOrders2Response.Status), order absent=$user2CannotSeeOrder" $user2CannotSeeOrder

    $historyOwner = Invoke-Api -Method Get -Path "/orders/$orderId/history" -Token $user1Token
    $historyJson = Convert-BodyToJson $historyOwner.Body
    Add-Result 'API-13' 'Owner reads order history' 'HTTP 200 and initial history exists' "HTTP $($historyOwner.Status), entries=$(@($historyJson).Count)" (($historyOwner.Status -eq 200) -and (@($historyJson).Count -gt 0))

    $historyOther = Invoke-Api -Method Get -Path "/orders/$orderId/history" -Token $user2Token
    Add-Result 'API-14' 'Other user cannot read order history' 'HTTP 403' "HTTP $($historyOther.Status)" ($historyOther.Status -eq 403)

    $userStatusUpdate = Invoke-Api -Method Put -Path "/orders/$orderId/status" -Token $user1Token -Body @{ status = 'PREPARING' }
    Add-Result 'API-15' 'USER cannot change order status' 'HTTP 403' "HTTP $($userStatusUpdate.Status)" ($userStatusUpdate.Status -eq 403)
} else {
    Add-Result 'API-12' 'User 2 cannot see user 1 order' 'HTTP 200 and order is absent' 'SKIPPED: login/order unavailable' $false
    Add-Result 'API-13' 'Owner reads order history' 'HTTP 200 and initial history exists' 'SKIPPED: login/order unavailable' $false
    Add-Result 'API-14' 'Other user cannot read order history' 'HTTP 403' 'SKIPPED: login/order unavailable' $false
    Add-Result 'API-15' 'USER cannot change order status' 'HTTP 403' 'SKIPPED: login/order unavailable' $false
}

$invalidToken = Invoke-Api -Method Get -Path '/orders/my' -Token 'invalid.token.value'
Add-Result 'API-16' 'Invalid token is unauthorized' 'HTTP 401' "HTTP $($invalidToken.Status)" ($invalidToken.Status -eq 401)

if ($user1Token) {
    $profileBefore = Invoke-Api -Method Get -Path '/users/me' -Token $user1Token
    $profileBeforeJson = Convert-BodyToJson $profileBefore.Body
    $profileReadOk = ($profileBefore.Status -eq 200) -and ($profileBeforeJson.email -eq $email1)
    Add-Result 'API-17' 'GET users/me' 'HTTP 200 and matching email' "HTTP $($profileBefore.Status), matching email=$($profileBeforeJson.email -eq $email1)" $profileReadOk

    $profileUpdate = Invoke-Api -Method Put -Path '/users/me' -Token $user1Token -Body @{ name = $updatedName }
    $profileAfter = Invoke-Api -Method Get -Path '/users/me' -Token $user1Token
    $profileAfterJson = Convert-BodyToJson $profileAfter.Body
    $profileUpdateOk = ($profileUpdate.Status -eq 200) -and ($profileAfter.Status -eq 200) -and ($profileAfterJson.name -eq $updatedName)
    Add-Result 'API-18' 'PUT users/me updates name' 'HTTP 200 and new name persists' "PUT HTTP $($profileUpdate.Status), persisted=$($profileAfterJson.name -eq $updatedName)" $profileUpdateOk
} else {
    Add-Result 'API-17' 'GET users/me' 'HTTP 200 and matching email' 'SKIPPED: login unavailable' $false
    Add-Result 'API-18' 'PUT users/me updates name' 'HTTP 200 and new name persists' 'SKIPPED: login unavailable' $false
}

if ($env:E2E_ADMIN_EMAIL -and $env:E2E_ADMIN_PASSWORD) {
    $adminLogin = Invoke-Api -Method Post -Path '/auth/login' -Body @{ email = $env:E2E_ADMIN_EMAIL; password = $env:E2E_ADMIN_PASSWORD }
    $adminJson = Convert-BodyToJson $adminLogin.Body
    $adminToken = if ($adminJson) { [string]$adminJson.token } else { $null }
    Add-Result 'API-ADMIN-01' 'Admin login' 'HTTP 200 and ADMIN role' "HTTP $($adminLogin.Status), role=$($adminJson.role)" (($adminLogin.Status -eq 200) -and ($adminJson.role -eq 'ADMIN') -and $adminToken)
    if ($adminToken -and $orderId) {
        $preparing = Invoke-Api -Method Put -Path "/orders/$orderId/status" -Token $adminToken -Body @{ status = 'PREPARING' }
        Add-Result 'API-ADMIN-02' 'Admin changes status to PREPARING' 'HTTP 200' "HTTP $($preparing.Status)" ($preparing.Status -eq 200)
        $completed = Invoke-Api -Method Put -Path "/orders/$orderId/status" -Token $adminToken -Body @{ status = 'COMPLETED' }
        Add-Result 'API-ADMIN-03' 'Admin changes status to COMPLETED' 'HTTP 200' "HTTP $($completed.Status)" ($completed.Status -eq 200)
    } else {
        Add-Result 'API-ADMIN-02' 'Admin status transitions' 'PREPARING then COMPLETED' 'SKIPPED: admin login/order unavailable' $false
    }
} else {
    Add-Result 'API-ADMIN-01' 'Admin status transitions' 'Admin changes PREPARING then COMPLETED' 'BỎ QUA – cần admin' $null
}

$rows | Format-Table -AutoSize | Out-String -Width 240 | Write-Host
$failed = @($rows | Where-Object { $_.'PASS/FAIL' -eq 'FAIL' })
$passedCount = @($rows | Where-Object { $_.'PASS/FAIL' -eq 'PASS' }).Count
$skippedCount = @($rows | Where-Object { $_.'PASS/FAIL' -like 'BỎ QUA*' }).Count
Write-Host "Summary: $passedCount PASS, $($failed.Count) FAIL, $skippedCount SKIPPED"
Write-Host "Test users: $email1, $email2"
if ($failed.Count -gt 0) { exit 1 }

