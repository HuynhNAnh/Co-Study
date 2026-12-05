param([switch]$Lan, [switch]$DemoData, [switch]$MigrateSqlite)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    if (-not (Test-Path -LiteralPath '.env')) {
        Copy-Item -LiteralPath '.env.example' -Destination '.env'
    }
    if ($Lan) { $env:HOST = '0.0.0.0' }
    if (-not (Test-Path -LiteralPath 'node_modules/mssql/package.json')) {
        & (Join-Path $PSScriptRoot 'install-dependencies.ps1')
    }
    if ($MigrateSqlite) {
        & node --env-file-if-exists=.env sqlserver/migrate-sqlite.mjs
        if ($LASTEXITCODE -ne 0) { throw 'Chưa chuyển được dữ liệu SQLite. Giữ nguyên CSDL nguồn và kiểm tra cấu hình SQL Server.' }
    }
    if ($DemoData) {
        & node --env-file-if-exists=.env server.mjs --seed-demo
        if ($LASTEXITCODE -ne 0) { throw 'Không tạo được dữ liệu mẫu.' }
    }
    & node --env-file-if-exists=.env server.mjs
    if ($LASTEXITCODE -ne 0) { throw 'Không khởi động được backend. Kiểm tra phiên bản Node.js và cổng 8080.' }
} finally {
    Pop-Location
}
