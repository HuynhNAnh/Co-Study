param([string]$TunnelName)
$ErrorActionPreference='Stop'
if (-not (Get-Command cloudflared -ErrorAction SilentlyContinue)) {
    throw 'Chưa có cloudflared. Cài từ https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/downloads/ rồi mở lại terminal.'
}
if ($TunnelName) {
    & cloudflared tunnel run $TunnelName
} else {
    Write-Host 'Đang đưa API localhost:8080 ra URL HTTPS tạm thời. Backend và SQL Server phải đang chạy.'
    Write-Host 'Dùng dữ liệu demo trong phạm vi nhóm; đổi mật khẩu demo trước khi công khai.'
    & cloudflared tunnel --url http://127.0.0.1:8080
}
