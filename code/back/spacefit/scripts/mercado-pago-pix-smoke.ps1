param(
    [switch]$TestCredentialsConfirmed,
    [string]$IdempotencyKey
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
if (-not $TestCredentialsConfirmed) {
    throw 'Confirm that the Access Token comes from Testes > Credenciais de teste, then pass -TestCredentialsConfirmed.'
}

$envPath = Join-Path $PSScriptRoot '..\.env'
if (-not (Test-Path -LiteralPath $envPath)) {
    throw 'Backend .env file was not found.'
}

$entry = Get-Content -LiteralPath $envPath | Where-Object {
    $_ -match '^MERCADO_PAGO_ACCESS_TOKEN='
} | Select-Object -Last 1
if (-not $entry) {
    throw 'MERCADO_PAGO_ACCESS_TOKEN is missing from backend .env.'
}
$accessToken = $entry.Substring($entry.IndexOf('=') + 1).Trim().Trim('"', "'")
if ($accessToken -notmatch '^APP_USR-' -or $accessToken.Contains('...')) {
    throw 'The Access Token does not match the documented Mercado Pago credential format.'
}

if ($IdempotencyKey) {
    $parsedKey = [guid]::Empty
    if (-not [guid]::TryParse($IdempotencyKey, [ref]$parsedKey)) {
        throw 'IdempotencyKey must be a GUID.'
    }
    $idempotencyKey = $parsedKey.ToString()
} else {
    $idempotencyKey = [guid]::NewGuid().ToString()
}
$body = @{
    type = 'online'
    processing_mode = 'automatic'
    external_reference = "spacefit-pix-smoke-$idempotencyKey"
    total_amount = '50.00'
    payer = @{ email = 'test_user_br@testuser.com'; first_name = 'APRO' }
    transactions = @{ payments = @(@{
        amount = '50.00'
        payment_method = @{ id = 'pix'; type = 'bank_transfer' }
    }) }
} | ConvertTo-Json -Depth 8 -Compress

$client = [System.Net.Http.HttpClient]::new()
$client.Timeout = [TimeSpan]::FromSeconds(20)
$client.DefaultRequestHeaders.Authorization =
    [System.Net.Http.Headers.AuthenticationHeaderValue]::new('Bearer', $accessToken)
$client.DefaultRequestHeaders.Add('X-Idempotency-Key', $idempotencyKey)

try {
    Write-Output "Idempotency key (reuse when retrying this test): $idempotencyKey"
    $content = [System.Net.Http.StringContent]::new($body, [Text.Encoding]::UTF8, 'application/json')
    $response = $client.PostAsync('https://api.mercadopago.com/v1/orders', $content).GetAwaiter().GetResult()
    if (-not $response.IsSuccessStatusCode) {
        throw "Mercado Pago rejected the test order with HTTP $([int]$response.StatusCode)."
    }
    $order = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult() | ConvertFrom-Json
    if ($order.id -notmatch '^ORD[A-Za-z0-9]+$') {
        throw 'Mercado Pago response did not contain a valid order ID.'
    }
    Write-Output "Order ID: $($order.id)"
    Write-Output "Initial status: $($order.status)"

    for ($attempt = 1; $attempt -le 6; $attempt++) {
        Start-Sleep -Seconds 5
        $result = $client.GetAsync("https://api.mercadopago.com/v1/orders/$($order.id)").GetAwaiter().GetResult()
        if (-not $result.IsSuccessStatusCode) {
            throw "Mercado Pago order lookup failed with HTTP $([int]$result.StatusCode)."
        }
        $current = $result.Content.ReadAsStringAsync().GetAwaiter().GetResult() | ConvertFrom-Json
        Write-Output "Status after $($attempt * 5)s: $($current.status)"
        if ($current.status -in @('processed', 'failed', 'canceled', 'expired')) { break }
    }
} finally {
    $client.Dispose()
    $accessToken = $null
}
