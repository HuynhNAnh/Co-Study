# Cloudflare cho Co-Study + SQL Server trên máy

## Cách triển khai được chuẩn bị

App Android gọi địa chỉ HTTPS của Cloudflare Tunnel. Tunnel chuyển HTTP vào Node.js ở `127.0.0.1:8080`; Node kết nối SQL Server trên máy qua tài khoản cấu hình trong `backend/.env`.

Cloudflare không chạy thay tiến trình Node hoặc SQL Server trong cách này. Máy chủ của nhóm cần bật và có mạng khi app hoạt động. Không đưa SQL Server/cổng 1433 qua public hostname; app chỉ giao tiếp với API có xác thực.

## Dùng URL tạm để trình diễn

1. Chuẩn bị CSDL và chạy `backend/start-backend.ps1`.
2. Cài `cloudflared` từ trang tải chính thức của Cloudflare.
3. Từ thư mục project, mở terminal thứ hai và chạy:

```powershell
.\backend\cloudflare\start-tunnel.ps1
```

Hoặc chạy trực tiếp:

```powershell
cloudflared tunnel --url http://127.0.0.1:8080
```

Điền URL `https://....trycloudflare.com` được in trong terminal vào **Học viên → Kết nối máy chủ** trên cả hai điện thoại. URL đổi khi khởi động tunnel mới; dừng tunnel thì URL hết hoạt động. Không cần mở cổng router cho Node hoặc SQL Server.

Không bật đăng nhập email tương tác `--allowed-mail` cho API Android hiện tại: Quick Tunnel yêu cầu trình duyệt cho cơ chế đó. API của app đã có token đăng nhập riêng. Nếu nhóm triển khai thêm Cloudflare Access, cần thiết kế luồng xác thực tương thích client Android.

## Dùng tên miền ổn định

Tạo Cloudflare Tunnel trong tài khoản của nhóm, thêm published application route:

| Trường | Giá trị |
| --- | --- |
| Hostname | Ví dụ `api.ten-mien-cua-nhom.vn` |
| Service URL | `http://127.0.0.1:8080` |
| Backend | Tiến trình Node chạy trên máy lưu SQL Server |

Đặt `PUBLIC_URL=https://api.ten-mien-cua-nhom.vn` trong `.env`, khởi động lại backend để liên kết email khôi phục dùng đúng địa chỉ. Mẫu tunnel quản lý cục bộ có tại `tunnel.example.yml`; với tunnel quản lý từ dashboard, dùng lệnh kết nối mà Cloudflare cung cấp, không commit token/credentials vào git.

Trước khi dùng ngoài nhóm, đổi mật khẩu các tài khoản demo hoặc triển khai trên CSDL riêng không chứa tài khoản mẫu có mật khẩu mặc định. Chưa có tunnel nào được đăng nhập, tạo hoặc công khai tự động bởi thay đổi mã này.

## Nếu muốn backend chạy hẳn trên Cloudflare

Cloudflare Workers là môi trường chạy khác với tiến trình Node trên Windows. Hyperdrive hiện hỗ trợ PostgreSQL/MySQL, chưa hỗ trợ SQL Server. Vì mục tiêu đang là quản lý bằng SQL Server có sẵn trên máy, phương án được chuẩn bị là Tunnel. Nếu sau này cần chạy độc lập khi tắt máy cá nhân, nhóm có thể chuyển Node + SQL Server sang máy chủ luôn bật hoặc thiết kế lại cho Workers và dịch vụ CSDL tương thích.

Tunnel chỉ đưa API/signaling ra HTTPS. Gọi thoại/video qua mạng khác nhau vẫn cần STUN/TURN phù hợp; Tunnel HTTP không thay TURN.

Tài liệu chính thức:

- https://developers.cloudflare.com/tunnel/get-started/quick-tunnels/
- https://developers.cloudflare.com/tunnel/get-started/
- https://developers.cloudflare.com/hyperdrive/reference/supported-databases-and-features/
