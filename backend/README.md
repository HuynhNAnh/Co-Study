# Co-Study — Node.js + SQL Server

Backend HTTP dùng **Microsoft SQL Server** trên máy, kho tệp riêng tư, xác thực bằng phiên và API cho phần User. Chạy bằng **Node.js 24+** và driver **mssql**. Mã nằm trong `server.mjs`, lớp truy cập SQL trong `sqlserver/store.mjs`, cấu trúc CSDL trong `sqlserver/schema.sql`. Android giữ nguyên hợp đồng API.

## Cấu hình SQL Server đã có trên máy

`backend/.env` là file riêng, không được commit. Người dùng đã cấu hình server và mật khẩu; giữ nguyên file này khi cập nhật project.

| Biến | Mục đích |
| --- | --- |
| `MSSQL_SERVER` | Server name trong SSMS, ví dụ `NGANH` |
| `MSSQL_PORT` | Cổng TCP, mặc định `1433` |
| `MSSQL_INSTANCE` | Tên instance nếu dùng named instance; bỏ trống với default instance |
| `MSSQL_DATABASE` | CSDL riêng `CoStudy` |
| `MSSQL_USER` | Tài khoản SQL Authentication, hiện dùng `sa` theo cấu hình của người dùng |
| `MSSQL_PASSWORD` | Điền tại máy, không đưa vào chat/git |
| `MSSQL_ENCRYPT` | Bật TLS cho kết nối SQL |
| `MSSQL_TRUST_SERVER_CERTIFICATE` | Chỉ dùng `true` cho chứng chỉ tự ký của SQL Server cục bộ |
| `MSSQL_AUTO_CREATE_DATABASE` | `true`: tạo `CoStudy` nếu chưa có; không đụng các CSDL khác |

Driver mssql dùng TCP/IP. Nếu SSMS kết nối được nhưng Node chưa kết nối được, kiểm tra SQL Server Configuration Manager: TCP/IP của instance phải được bật, cổng đúng và login SQL được cho phép. Với mô hình Tunnel, chỉ Node trên máy cần truy cập SQL Server; không mở cổng 1433 ra Internet.

Mở SSMS → kết nối server của bạn → Databases → `CoStudy`. Có thể chạy `sqlserver/create-database.sql` rồi `sqlserver/schema.sql` trực tiếp nếu muốn tạo bằng SSMS. File `sqlserver/management.sql` tạo view hồ sơ, lịch học và báo cáo dễ xem.

## Chạy nhanh trên Windows

Nếu PowerShell báo **running scripts is disabled**, dùng các launcher `.cmd` sau; không cần đổi Execution Policy:

```powershell
cd C:\HK126\LTTD\Co-Study
.\backend\install-dependencies.cmd
.\backend\start-backend.cmd
```

Launcher tìm Node trên PATH hoặc runtime đã cài cùng ChatGPT; không đổi chính sách PowerShell. Nếu Node đã có trên PATH, cũng có thể gọi trực tiếp `node backend/install-dependencies.mjs`, sau đó `node --env-file=backend/.env backend/server.mjs` từ thư mục gốc.

Từ thư mục gốc Co-Study:

```powershell
.\backend\start-backend.ps1
```

Script tạo `.env` từ `.env.example` nếu chưa có, cài driver nếu npm sẵn có, khởi tạo bảng còn thiếu rồi mở server tại `127.0.0.1:8080`. Nhấn **Ctrl+C** để dừng. Nếu máy chỉ có runtime Node mà chưa có npm, cài Node.js 24+ bản đầy đủ từ nodejs.org.

Nếu driver chưa cài, có thể chạy `backend/install-dependencies.ps1` từ PowerShell có mạng. Script dùng npm hoặc pnpm đi kèm runtime nếu có; không chạy build/test/lint.

Nếu máy chặn chạy script PowerShell, dùng trực tiếp:

```powershell
cd backend
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
npm install
node --env-file-if-exists=.env server.mjs
```

Chỉ sao chép `.env` ở lần đầu; giữ file đã cấu hình ở những lần sau. `npm run seed` tạo tài khoản/danh mục cơ bản; `npm run seed:demo` thêm lịch sử học, huy hiệu, chat, lời mời, lịch sắp tới, minh chứng và báo cáo. Seed không ghi đè hồ sơ/tài khoản đã có và không đặt lại mật khẩu.

## Chuyển dữ liệu SQLite cũ sang SQL Server

File SQLite cũ được giữ nguyên tại `backend/data/costudy.sqlite`; không tự xóa sau khi chuyển. Dùng CSDL `CoStudy` mới, chưa seed tài khoản, rồi chạy từ thư mục backend:

```powershell
npm run migrate:sqlite
```

Hoặc từ thư mục gốc dùng `start-backend.ps1 -MigrateSqlite` ở **lần đầu chuyển dữ liệu**. Công cụ nhập trong transaction, giữ ID, quan hệ và IDENTITY; không chuyển phiên đăng nhập/mã reset cũ. Kho tệp uploads dùng lại tại vị trí cũ. Công cụ từ chối nhập khi SQL Server đã có tài khoản để tránh trộn dữ liệu. Nếu trước đó đã chạy seed, chọn CSDL đích mới riêng và sửa `MSSQL_DATABASE`, không xóa dữ liệu để chạy lại.

Từ sau khi chuyển, app đọc/ghi SQL Server. `server-sqlite.mjs` và `schema.sql` chỉ giữ mã cũ phục vụ tham chiếu/đường kiểm tra cũ; server chính không tự chuyển về SQLite khi SQL Server lỗi.

Máy có sẵn SQLCMD nhưng chưa có driver Node vẫn có thể nhập dữ liệu bằng:

```powershell
node --env-file=.env sqlserver/migrate-via-sqlcmd.mjs
```

Công cụ này dùng mật khẩu qua biến môi trường của tiến trình, không đặt mật khẩu trên dòng lệnh. File SQL trung gian riêng tư tạo trong `data/` được xóa sau khi chạy. Nếu đã thấy tài khoản/lịch học trong CSDL `CoStudy` sau khi chuyển thành công, **không chạy lại migration**; chỉ khởi động backend bình thường. Driver `mssql` vẫn cần cài để API Node hoạt động.

## Kết nối Android và hai thiết bị

1. Mở app, chọn **Học viên → Kết nối máy chủ**.
2. Trình giả lập Android Studio trên máy chạy backend dùng `http://10.0.2.2:8080`.
3. Hai điện thoại/máy khác trên cùng LAN: chạy `start-backend.ps1 -Lan -DemoData`, dùng `http://<IPv4-máy-chạy-backend>:8080` trên cả hai thiết bị. Các thiết bị phải truy cập được cùng địa chỉ/cổng; chỉ mở cổng cần dùng trong mạng của nhóm nếu máy chủ đang chặn kết nối.
4. Bản **debug** cho phép HTTP phục vụ LAN. Bản **release** yêu cầu HTTPS và không có địa chỉ máy chủ cố định; đặt reverse proxy HTTPS trước dịch vụ Node khi triển khai.
5. Đăng nhập hai tài khoản khác nhau hoặc đăng ký tài khoản mới để trao đổi thực. Không dùng cùng một tài khoản để xác nhận cả hai bên.

Server mặc định chỉ nhận kết nối từ máy hiện tại. `-Lan` chủ động mở dịch vụ trong mạng của nhóm. Không đưa tài khoản demo hoặc endpoint HTTP ra Internet.

## Tài khoản và dữ liệu minh họa

Mật khẩu ban đầu cho các tài khoản được seed: `StudyDemo!2026`. Có thể đổi `SEED_PASSWORD` trong `.env` **trước lần seed đầu tiên**. Các địa chỉ `.example` là tài khoản hư cấu; không nhận được email thật.

| Email | Vai trò |
| --- | --- |
| `anh@costudy.example` | Học viên Ngọc Anh |
| `minhanh@costudy.example` | Học viên Minh Anh |
| `huy@costudy.example` | Học viên Quang Huy |
| `student4@costudy.example` … `student30@costudy.example` | Học viên |
| `moderator@costudy.example`, `reviewer@costudy.example` | Kiểm duyệt viên |
| `admin@costudy.example` | Admin |

`--seed-demo` tạo hai kết nối với chat hai chiều, bảy buổi học hoàn thành có xác nhận/đánh giá, streak và huy hiệu, lịch xác nhận/chờ xác nhận, lời mời đến, minh chứng đã duyệt và báo cáo cần bổ sung. Đây là các bản ghi mẫu trong CSDL server, không phải hồ sơ người thật hay thành tích do nhóm thực hiện. Dữ liệu mới phát sinh từ thao tác app cũng được lưu bền trong cùng CSDL.

## Email khôi phục thật

Điền `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, `SMTP_FROM` trong `.env`. Dịch vụ hỗ trợ **SMTP qua TLS trực tiếp**, thường ở cổng **465**. Không cấu hình cổng STARTTLS 587 cho trình gửi hiện tại.

Đặt `PUBLIC_URL` bằng địa chỉ mà người nhận mở được, ví dụ `https://api.ten-mien-nhom.vn`. Liên kết email mở trang `/reset`, hết hạn sau 30 phút, chỉ dùng một lần và thu hồi các phiên cũ khi đổi mật khẩu. Đăng ký bằng địa chỉ email thật của người dùng nếu muốn nhận thư. Khi thiếu SMTP, API báo chưa cấu hình; không giả lập gửi thành công.

## Gọi thoại/video

WebRTC dùng trang HTML đóng gói trong app qua một origin HTTPS nội bộ; không nạp trang bên thứ ba vào cầu nối Android. API chỉ chuyển tín hiệu giữa hai thành viên hội thoại. Ứng dụng xin quyền mic/camera khi tham gia gọi, hỗ trợ tắt mic/camera, nhận/từ chối/kết thúc.

`ICE_SERVERS=[]` phù hợp để bắt đầu với hai thiết bị trong mạng cho phép kết nối trực tiếp. Gọi khác mạng/NAT cần cấu hình STUN/TURN của nhóm, ví dụ:

```dotenv
ICE_SERVERS=[{"urls":"stun:stun.example.com:3478"},{"urls":"turn:turn.example.com:3478","username":"user","credential":"secret"}]
```

Thay bằng máy chủ thật. Không có TURN công cộng hoặc dịch vụ trả phí được tự tạo trong repo này. Thông báo/cuộc gọi được cập nhật khi khu vực User đang mở; nhận cuộc gọi khi app bị tắt cần nhóm bổ sung push notification và cơ chế chạy nền.

## Nghiệp vụ và quyền

- Đăng ký luôn cấp quyền `learner`; quyền nhân sự không nhận từ dữ liệu đăng ký của client.
- Phiên ngẫu nhiên lưu dạng băm ở server, hết hạn sau 30 ngày; mật khẩu dùng scrypt. Android mã hóa phiên bằng Android Keystore, loại khỏi backup/di chuyển thiết bị.
- Tìm kiếm hỗ trợ tên/kỹ năng, lọc kỹ năng và phân trang. Điểm phù hợp = 65% mức đáp ứng kỹ năng muốn học của mình + 35% mức mình đáp ứng nhu cầu bạn học. Lịch rảnh hiện là thông tin hồ sơ để hai bên xem, chưa được chấm tự động vào điểm.
- Lời mời chỉ được người nhận đồng ý/từ chối; giới hạn gửi theo ngày Việt Nam, ngăn mời bản thân và mời trùng/cùng lúc.
- Hội thoại/tệp đính kèm chỉ cho thành viên liên quan; tệp tối đa 8 MB. Ảnh đại diện được hiển thị trong hồ sơ. Kho tệp không cung cấp đường dẫn công khai. Truy vấn SQL tham số hóa; transaction dùng cùng kết nối SQL Server và mức cô lập SERIALIZABLE.
- Tin nhắn có `clientId` để thử lại không tạo bản sao; lịch sử lấy từng trang 50 tin.
- Đề xuất/đổi lịch cần người còn lại phản hồi, không trùng lịch đã xác nhận. Mọi thao tác lịch yêu cầu `version` hiện tại để tránh ghi đè cập nhật từ máy khác.
- Chỉ bắt đầu trong khung giờ đã xác nhận. Mặc định cần học tối thiểu 25 phút tính bằng giờ server kể từ khi bắt đầu. Hoàn thành ghi nhận cấu hình tại thời điểm đó; người còn lại phải xác nhận trong 48 giờ.
- Hai phía xác nhận mới thành buổi học hợp lệ. Mỗi ngày Việt Nam chỉ tính một lần vào streak; huy hiệu đã đạt được giữ lại. Đánh giá một lần/người/buổi hợp lệ.
- Báo cáo, minh chứng, thông báo có API thật để các màn của Lanh/Nguyên nối vào. Các màn Admin/Kiểm duyệt cũ trong app vẫn sử dụng kho dữ liệu cục bộ đến khi hai thành viên di chuyển sang các endpoint này.

## Dữ liệu, cấu hình và sao lưu

Mặc định: CSDL `CoStudy` trong SQL Server và tệp tại `backend/data/uploads/`. Đổi kết nối bằng các biến `MSSQL_*`, đổi kho tệp bằng `UPLOAD_DIR`. Không commit `.env`, dữ liệu cá nhân hoặc thư mục `data/`.

Sao lưu CSDL bằng chức năng Tasks → Back Up trong SSMS hoặc lệnh BACKUP DATABASE; sao lưu thêm thư mục uploads tương ứng. Khôi phục cả hai về cùng bộ. Không sao chép trực tiếp MDF/LDF khi dịch vụ SQL Server đang ghi. Các quy tắc hiện nằm ở `dbo.config`, khóa `rules`; giao diện cấu hình thuộc phần Admin.

## Đưa API qua Cloudflare

Đã chuẩn bị [Cloudflare Tunnel](cloudflare/README.md). Tunnel đưa API HTTPS vào Node trên máy, không chuyển SQL Server lên Cloudflare và không thay TURN cho cuộc gọi. Đây là cách sử dụng Cloudflare phù hợp với việc giữ CSDL tại máy để quản lý bằng SSMS.

## Tài liệu tích hợp

Xem [hợp đồng API](../docs/user-backend-api.md) và [bàn giao hai thẻ User](../docs/user-implementation.md). Tất cả thời điểm trên API là Unix milliseconds, chuỗi tiếng Việt là UTF-8.
