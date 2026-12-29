$ErrorActionPreference = "Stop"

$envFile = Join-Path $PSScriptRoot "..\.env"
if (-not (Test-Path $envFile)) {
  throw "Falta $envFile"
}

Get-Content $envFile | ForEach-Object {
  $line = $_.Trim()
  if ($line -and -not $line.StartsWith('#') -and $line -match '^([^=]+)=(.*)$') {
    $k = $matches[1].Trim()
    $v = $matches[2].Trim().Trim('"').Trim("'")
    [System.Environment]::SetEnvironmentVariable($k, $v, 'Process')
  }
}

if (-not $env:DB_HOST) { $env:DB_HOST = "localhost" }
if (-not $env:DB_PORT) { $env:DB_PORT = "1433" }

foreach ($name in @("DB_HOST", "DB_PORT", "DB_NAME", "DB_USERNAME", "DB_PASSWORD", "DB_SA_PASSWORD", "STRIPE_SECRET_KEY", "STRIPE_WEBHOOK_SECRET")) {
  if ([string]::IsNullOrWhiteSpace([System.Environment]::GetEnvironmentVariable($name, 'Process'))) {
    throw "Falta la variable obligatoria: $name"
  }
}

$saPass = $env:DB_SA_PASSWORD
$db = $env:DB_NAME
$user = $env:DB_USERNAME
$pass = $env:DB_PASSWORD

$provisionServer = "IF DB_ID('$db') IS NULL CREATE DATABASE [$db]; IF SUSER_ID('$user') IS NULL CREATE LOGIN [$user] WITH PASSWORD = '$pass', CHECK_POLICY = OFF; ELSE ALTER LOGIN [$user] WITH PASSWORD = '$pass';"
$provisionDb = "IF USER_ID('$user') IS NULL CREATE USER [$user] FOR LOGIN [$user]; ALTER ROLE db_owner ADD MEMBER [$user];"

docker exec -i bookstore-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "$saPass" -C -Q "$provisionServer"
docker exec -i bookstore-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P "$saPass" -C -d "$db" -Q "$provisionDb"

Write-Host "Cargando env desde: $envFile"
Write-Host "STRIPE_WEBHOOK_SECRET=$($env:STRIPE_WEBHOOK_SECRET)"

$stripeProc = $null
if (Get-Command stripe -ErrorAction SilentlyContinue) {
  $stripeArgs = "listen --events checkout.session.completed --forward-to http://localhost:8080/webhooks/payments/stripe"
  $stripeProc = Start-Process -FilePath "powershell.exe" -ArgumentList "-NoExit", "-Command", "stripe $stripeArgs" -PassThru
  Write-Host "Stripe CLI iniciado en nueva ventana (PID: $($stripeProc.Id))"
} else {
  Write-Warning "No se encontró 'stripe' en PATH; levántalo manualmente si necesitas webhooks locales."
}

try {
  .\gradlew.bat bootRun
}
finally {
  if ($stripeProc -and -not $stripeProc.HasExited) {
    Stop-Process -Id $stripeProc.Id -Force -ErrorAction SilentlyContinue
  }
}