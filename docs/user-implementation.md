# Bàn giao phần Huỳnh Ngọc Anh — User

Phần User kết nối server nằm trong `app/src/main/java/com/ute/co_study/feature/learner/online/`. Màn chọn vai trò đã dẫn Học viên và nút tài khoản học viên vào luồng này. Các thay đổi chat cũ trong working tree được giữ lại. Màn nhân sự của Nguyên/Lanh chưa bị thay nghiệp vụ sang backend mới.

## Thẻ 1 — Giao diện và màn hình User

Đã viết mã cho:

- Bộ màu dùng chung: xanh ngọc `#0F766E`, nhấn `#14B8A6`, cam `#F97360`, nền `#F8FAFC`, chữ `#0F172A`, kỹ năng xanh/tím nhạt; thẻ bo góc 22dp.
- Trang chủ lấy tên, kỹ năng, streak, gợi ý bạn học và lịch sắp tới từ API.
- Đăng ký/đăng nhập/khôi phục, kết nối máy chủ, phiên mã hóa trong Keystore và đăng xuất.
- Hồ sơ, ảnh, kỹ năng chia sẻ/muốn học, mục tiêu, lịch rảnh, minh chứng và trạng thái xác minh.
- Khám phá có tìm kiếm, lọc kỹ năng, phân trang; hồ sơ bạn học và lời mời hai phía.
- Chat hai phía, phân trang lịch sử, ô soạn cố định, giữ nháp/con trỏ khi cập nhật và ảnh/tệp.
- Lịch có chọn ngày trong tuần, lọc sắp tới/hoàn thành/tất cả và đầy đủ biểu mẫu chuyển trạng thái.
- Lịch sử streak, huy hiệu đạt, chọn huy hiệu nổi bật, đánh giá và điểm uy tín.
- Thông báo, báo cáo, bằng chứng, bổ sung theo yêu cầu và xem kết quả.
- Các trạng thái tải, rỗng, lỗi và thử lại; hỗ trợ insets bàn phím/thanh hệ thống.

`activity_user_online.xml` là khung XML; các view được dựng theo route bằng Android Views trong `OnlineLearnerActivity`. Dữ liệu/tác vụ nền do `UserViewModel` xử lý, HTTP và phiên do `UserApi` xử lý. Thư mục luồng cũ vẫn còn để nhóm tham chiếu; dữ liệu demo cục bộ của luồng cũ không được coi là dữ liệu server.

## Thẻ 2 — Backend và nghiệp vụ User

Cập nhật theo yêu cầu dùng CSDL có sẵn trên máy: server chính đã chuyển sang driver SQL Server bất đồng bộ, cấu hình ở `.env`; mã SQLite cũ giữ riêng để bảo toàn nguồn dữ liệu. Việc cài driver, khởi tạo/nhập dữ liệu SQL Server và Tunnel chỉ được coi là hoàn tất khi có kết quả chạy thật. Xem `backend/sqlserver/` và `backend/cloudflare/`.

Đã khởi tạo và nhập dữ liệu vào CSDL SQL Server `CoStudy` bằng SQLCMD: 33 tài khoản, 12 kỹ năng, 8 tin nhắn, 9 buổi học, 14 xác nhận tham gia, 7 đánh giá, 6 huy hiệu và dữ liệu báo cáo/minh chứng. Đã tạo ba view quản lý `v_AccountProfiles`, `v_StudySchedule`, `v_ReportTracking`. SQLite gốc được giữ nguyên; phiên cũ không chuyển. API Node còn cần driver mssql; Tunnel chưa được tạo/công khai.

Đã viết mã cho:

- API tìm kiếm/ghép cặp, điểm phù hợp, giới hạn lời mời theo ngày Việt Nam, kiểm soát người phản hồi và chống trùng.
- Hội thoại giữa người đã kết nối, lịch sử lưu SQL Server, tin nhắn có khóa thử lại, tệp giới hạn dung lượng và quyền tải.
- Signaling cuộc gọi và WebRTC trong WebView với origin nội bộ, xin quyền, tắt mic/camera, nhận/từ chối/kết thúc; quản lý tài nguyên khi rời cuộc gọi.
- Đề xuất, đồng ý/từ chối, đổi, hủy lịch; kiểm tra lịch trùng, phiên bản và quyền chuyển bước tại server.
- Bắt đầu/hoàn thành theo thời gian server, xác nhận hai tài khoản, hạn xác nhận, snapshot quy tắc, streak/huy hiệu và đánh giá một lần.
- Báo cáo/minh chứng/thông báo và endpoint nhân sự để Lanh/Nguyên tích hợp. Không còn nút tự mô phỏng bạn học đồng ý trong luồng User kết nối thật.
- Dữ liệu seed cơ bản và seed demo có quan hệ; giữ dữ liệu sau khởi động lại server, hướng dẫn chạy trên LAN và cấu hình email/TURN.

## Phần cần môi trường vận hành và thao tác thực

Chưa đánh dấu nghiệm thu hoàn tất các việc sau:

- [ ] Chạy bản Android trên hai thiết bị và đối chiếu trực quan với concept.
- [ ] Chạy chat/tệp/lịch học/xác nhận hai phía qua mạng thực.
- [ ] Cấu hình SMTP bằng tài khoản dịch vụ thật và nhận thư khôi phục tại email thật.
- [ ] Cấu hình STUN/TURN nếu cần gọi khác mạng; kiểm tra mic/camera, quyền và media trên thiết bị thật.
- [ ] Nối màn Admin/Kiểm duyệt của hai thành viên vào API nhân sự dùng chung.
- [ ] Đặt backend ở máy chủ HTTPS chung nếu nhóm cần dùng ngoài LAN.

Thông báo và lời gọi hiện cập nhật khi app User đang mở; chưa có push nền khi app đóng. Điểm ghép cặp hiện dùng quan hệ kỹ năng hai chiều; lịch rảnh dạng văn bản dùng để hai bên trao đổi, chưa tự tính giao nhau.

Theo yêu cầu tiếp tục ngày 05/12/2026, không chạy thêm build, unit test hoặc lint. Không tự commit/push. Trạng thái trước đó: nhánh `main`, có thay đổi chat chưa commit; môi trường chặn ghi `.git` và không truy cập được GitHub bằng Git. Không coi các refs `origin/*` cục bộ là xác nhận nhánh mới nhất trên GitHub.

## Bàn giao cho nhóm

- **Nguyên:** bộ màu/theme dùng chung, CSDL `backend/sqlserver/schema.sql`, biến môi trường và xác thực/phiên; chuẩn triển khai HTTPS và cấu hình quy tắc trong bảng `config`.
- **Nguyên và Lanh:** tham chiếu [bộ thành phần giao diện](ui-components.md) khi đổi màn của vai trò mình.
- **Lanh:** các endpoint `/api/staff/reports`, `/api/staff/evidence`, luồng bổ sung/trả kết quả và cấu trúc thông báo trong [hợp đồng API](user-backend-api.md).
- **Anh:** hướng dẫn thao tác hai tài khoản trong [backend/README.md](../backend/README.md). Hai thẻ chỉ nên chuyển hoàn tất sau khi các mục nghiệm thu thực tế ở trên được xử lý.
