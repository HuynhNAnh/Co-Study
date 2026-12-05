$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
    $npmCommand=Get-Command npm.cmd,npm -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($npmCommand) {
        & $npmCommand.Source install --ignore-scripts
    } else {
        $nodeCommand=Get-Command node -ErrorAction SilentlyContinue
        if (-not $nodeCommand) { throw 'Cài Node.js 24+ bản đầy đủ từ https://nodejs.org/ rồi chạy lại script.' }
        $nodeRoot=Split-Path (Split-Path $nodeCommand.Source)
        $pnpmCli=Join-Path $nodeRoot 'node_modules/pnpm/bin/pnpm.cjs'
        if (-not (Test-Path -LiteralPath $pnpmCli)) { throw 'Chưa có npm/pnpm. Cài Node.js 24+ bản đầy đủ rồi mở lại terminal.' }
        & $nodeCommand.Source $pnpmCli install --ignore-scripts --store-dir .pnpm-store
    }
    if ($LASTEXITCODE -ne 0) { throw 'Chưa cài được mssql. Kiểm tra kết nối registry.npmjs.org rồi chạy lại.' }
    Write-Host 'Đã cài driver SQL Server. Có thể chạy start-backend.ps1.'
} finally { Pop-Location }
