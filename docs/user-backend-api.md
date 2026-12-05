# Hợp đồng API User — Co-Study

Base URL do nhóm triển khai, ví dụ `http://<IP-LAN>:8080` ở bản debug hoặc `https://api.example.com` ở bản release.

Backend hiện dùng Microsoft SQL Server và truy vấn bất đồng bộ. Schema ở `backend/sqlserver/schema.sql`. Việc đổi CSDL giữ nguyên endpoint, trường JSON và quy tắc API bên dưới; Android không cần biết mật khẩu SQL Server.

Các request có phiên gửi `Authorization: Bearer <token>`. JSON dùng `Content-Type: application/json; charset=utf-8`. ID là chuỗi; thời gian là Unix milliseconds. Không nhận `role`, `owner`, `sender` của client làm căn cứ xác định quyền.

## Phản hồi và lỗi

Danh sách trả `{ "items": [...] }`. Tìm kiếm trả thêm `total`, `page`, `size`. Lỗi trả `{ "error": "Nội dung tiếng Việt", "code": "mã_lỗi" }`.

| HTTP | Ý nghĩa |
| --- | --- |
| 400 | Dữ liệu không hợp lệ |
| 401 | Cần đăng nhập lại |
| 403 | Không có quyền hoặc tài khoản bị khóa |
| 404 | Không có dữ liệu thuộc quyền truy cập |
| 409 | Trùng dữ liệu, trạng thái hoặc `version` đã đổi |
| 413 / 415 | Tệp quá lớn / loại tệp chưa hỗ trợ |
| 429 | Hết lượt theo ngày hoặc thao tác quá nhanh |
| 503 | Email khôi phục chưa được cấu hình SMTP |

## Xác thực và hồ sơ

| Method | Endpoint | Body / kết quả |
| --- | --- | --- |
| GET | `/health` | Không cần phiên; `{ok, service, schema}` |
| POST | `/api/auth/register` | `{name,email,password}` → `{token,user}`; quyền luôn là `learner` |
| POST | `/api/auth/login` | `{email,password}` → `{token,user}` |
| POST | `/api/auth/forgot` | `{email}` → thông báo chung; có SMTP mới gửi email thật |
| POST | `/api/auth/reset` | `{token,password}`; mã một lần từ liên kết email |
| POST | `/api/logout` | `{}`; thu hồi phiên đang dùng |
| GET | `/api/me` | `{user,rules,progress}` |
| PUT | `/api/me` | `{name,bio,goal,availability,share,learn,avatar,featuredBadge}` |
| GET | `/api/skills` | Danh mục kỹ năng đang hoạt động |

`share`, `learn` là mảng ID kỹ năng; `avatar` là ID tệp đã tải lên hoặc `null`. `featuredBadge` chỉ nhận huy hiệu người dùng đã đạt. `verifiedSkills`, điểm đánh giá, quyền và trạng thái khóa do server tính/kiểm soát.

## Ghép cặp và lời mời

| Method | Endpoint | Body / query |
| --- | --- | --- |
| GET | `/api/partners` | `q`, `skill`, `page` (từ 1), `size` (tối đa 30) |
| GET | `/api/partners/:id` | `{user,reviews}` |
| GET | `/api/invitations` | Lời mời đã gửi và đã nhận |
| POST | `/api/invitations` | `{recipient,note}` |
| POST | `/api/invitations/:id/accept` | `{}` → `{thread}`; chỉ người nhận |
| POST | `/api/invitations/:id/decline` | `{}`; chỉ người nhận |

`score` là số 0–100: 65% mức bạn học đáp ứng kỹ năng mình muốn học, 35% mức mình đáp ứng kỹ năng bạn học muốn học. Chưa chấm lịch rảnh dạng văn bản vào điểm. Lời mời chỉ tạo một bản chờ giữa một cặp và giới hạn theo ngày Việt Nam.

## Chat và tệp

| Method | Endpoint | Body / query |
| --- | --- | --- |
| GET | `/api/threads` | Hội thoại của tài khoản; gồm `peer` và `last` |
| GET | `/api/threads/:id/messages` | `before`, `after`; tối đa 50 tin, trả theo thời gian tăng dần |
| POST | `/api/threads/:id/messages` | `{text,attachment,clientId}` |
| POST | `/api/uploads?name=<tên đã URL-encode>` | Body là bytes của tệp; `Content-Type` đúng loại tệp |
| GET | `/api/uploads/:id` | Bytes; chỉ tải khi có quyền với tệp |

Upload trả `{id,name,mime,size}`. Chỉ gắn ID tệp thuộc tài khoản gửi; `attachment` có thể `null`. Giới hạn 8 MB; hỗ trợ JPG/PNG/WebP, PDF/TXT/ZIP/DOCX và octet-stream. Tin nhắn cần nội dung hoặc tệp. Giữ nguyên `clientId` khi thử lại cùng một tin; tạo ID mới cho tin khác.

Không gửi token qua URL hoặc đưa URL download riêng tư trực tiếp cho ứng dụng khác. Android tải qua API rồi mở bằng `FileProvider` với quyền đọc tạm.

## Lịch học và thành tích

| Method | Endpoint | Body / kết quả |
| --- | --- | --- |
| GET | `/api/sessions` | Buổi học của tài khoản, xác nhận, đánh giá và sự kiện |
| POST | `/api/sessions` | `{partner,subject,startAt,minutes,mode}` |
| POST | `/api/sessions/:id/accept` | `{version}` |
| POST | `/api/sessions/:id/decline` | `{version}` |
| POST | `/api/sessions/:id/reschedule` | `{version,startAt,minutes,reason}` |
| POST | `/api/sessions/:id/cancel` | `{version,reason}` |
| POST | `/api/sessions/:id/start` | `{version}` |
| POST | `/api/sessions/:id/complete` | `{version}`; người hoàn thành xác nhận lần thứ nhất |
| POST | `/api/sessions/:id/attendance` | `{version}`; người còn lại xác nhận |
| POST | `/api/sessions/:id/review` | `{version,stars,text}`; mỗi người một lần |
| GET | `/api/progress` | `{current,longest,days,sessions,badges}` |

Các thao tác trả lại buổi học mới với `version` tăng lên. Khi nhận 409, tải lại dữ liệu rồi để người dùng xem thay đổi; không tự ghi đè bằng phiên bản mới.

Luồng: `pending → confirmed → in_progress → awaiting_attendance → completed`. Các nhánh khác: `declined`, `canceled`, `rescheduling`. Người đưa ra đề xuất không được tự đồng ý đề xuất của mình. Lịch hủy/từ chối không được hoàn thành. Server kiểm tra giờ bắt đầu, trùng lịch, thời lượng đã học và thời hạn xác nhận.

`days` là chỉ số ngày tính với UTC+7; Android hiển thị theo `Asia/Ho_Chi_Minh`. Mỗi ngày tính một lần. `policy` trong buổi học là cấu hình chụp lúc hoàn thành, giữ đúng lịch sử khi Admin thay quy tắc sau này.

## Minh chứng, báo cáo và thông báo

| Method | Endpoint | Body / kết quả |
| --- | --- | --- |
| GET / POST | `/api/evidence` | POST `{skills:[id],detail,attachment}` |
| GET / POST | `/api/reports` | POST `{subject:<ID người bị báo cáo>,detail,attachment}` |
| POST | `/api/reports/:id/supplement` | `{detail,attachment}`; chỉ chủ báo cáo khi `NEEDS_INFO` |
| GET | `/api/notifications` | 100 thông báo gần nhất thuộc tài khoản |
| POST | `/api/notifications/:id/read` | `{}` |

Thông báo có `kind` và `target` để mở màn nguồn. `invitation` → lời mời, `message` → hội thoại, `session` → chi tiết lịch, `evidence` → minh chứng, `report` → báo cáo, `call` → cuộc gọi, `progress` → thành tích. Dùng API đổi trạng thái nghiệp vụ để server tạo thông báo; không có endpoint để User giả thông báo dưới tên nhân sự.

### Điểm tích hợp dành cho Lanh và Nguyên

Các endpoint sau yêu cầu token của **Kiểm duyệt/Admin**, dùng cùng URL và CSDL với User. Màn nhân sự cũ chưa được chuyển tự động sang các endpoint này.

| Method | Endpoint | Body |
| --- | --- | --- |
| GET | `/api/staff/reports` | Danh sách báo cáo cho nhân sự |
| GET | `/api/staff/evidence` | Danh sách minh chứng cho nhân sự |
| POST | `/api/staff/reports/:id` | `{expectedStatus,status,detail}` |
| POST | `/api/staff/evidence/:id` | `{status:"approved" hoặc "rejected",note}` |

Trạng thái báo cáo: `NEW → IN_REVIEW → NEEDS_INFO / ESCALATED / RESOLVED / DISMISSED`. User bổ sung thì `NEEDS_INFO → IN_REVIEW`. Báo cáo `ESCALATED` chỉ Admin trả `RETURNED` hoặc quyết định `RESOLVED`; Kiểm duyệt nhận `RETURNED` để bổ sung và chuyển tiếp. Mọi thay đổi lưu người xử lý, lý do và thời gian. Backend trả 409 nếu `expectedStatus` đã cũ.

Các điểm này là phần giao tiếp tối thiểu phục vụ User; phân công cá nhân, ẩn nội dung, khóa tài khoản bằng giao diện nhân sự và nhật ký Admin đầy đủ tiếp tục thuộc phần việc của Lanh/Nguyên.

## Gọi thoại và video

| Method | Endpoint | Body / query |
| --- | --- | --- |
| GET | `/api/calls` | Cuộc gọi đang chờ/đang hoạt động của tài khoản |
| POST | `/api/calls` | `{thread,video:true/false}` |
| GET | `/api/calls/:id` | Chi tiết và danh sách `iceServers` |
| POST | `/api/calls/:id/accept` | `{}`; chỉ người nhận lời gọi đang chờ |
| POST | `/api/calls/:id/decline` | `{}`; chỉ người nhận |
| POST | `/api/calls/:id/end` | `{}`; một trong hai bên |
| POST | `/api/calls/:id/signals` | `{payload:{type:"offer"/"answer"/"candidate",...}}` |
| GET | `/api/calls/:id/signals?after=<id>` | Tín hiệu từ người còn lại, kèm `status` |

Offer do người gọi gửi, answer do người nhận gửi. Client giữ ID tín hiệu cuối đã xử lý. Poll tín hiệu cũng cập nhật heartbeat; quá 60 giây không nhận thì lời gọi chuyển `missed`, mất heartbeat một bên quá 90 giây thì cuộc gọi kết thúc. Trang gọi và signaling đều kiểm tra đúng hai người của hội thoại. Media WebRTC chạy trực tiếp hoặc qua TURN; server HTTP không truyền video thay cho WebRTC.
