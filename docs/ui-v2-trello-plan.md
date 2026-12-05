# Co-Study — kế hoạch giao diện V2 và backend thật

Ngày chốt kế hoạch: 26/11/2026. Trạng thái: bản chuẩn bị, chưa tạo thẻ trên Trello.

## Thiết kế đã chốt

[Co-Study: Kết nối bạn học](https://chatgpt.com/library?file_id=libfile_853d241682fc81919ee32a818e9d579a&account_id=personal)

Đây là ảnh concept tham chiếu. Màu chính #0F766E, nhấn #14B8A6, cam #F97360, nền #F8FAFC, chữ #0F172A, nhãn #E0F2FE / #EDE9FE; thẻ bo góc 20–24dp. Dùng chung theme/component cho cả ba vai trò. Ảnh tham chiếu hiện là liên kết riêng của chủ tài khoản; cần đính kèm bản ảnh vào thẻ tài liệu Trello để các thành viên cùng xem.

## Phân công

| Thành viên | Phần chính | Backend phụ trách |
| --- | --- | --- |
| Huỳnh Ngọc Anh | User, bộ UI chung và Trang chủ | Ghép cặp, trao đổi, chat/gọi, lịch học, ghi nhận, đánh giá |
| Đặng Thái Nguyên | Admin, nền tảng dùng chung, triển khai | Schema/hợp đồng API, xác thực, phân quyền, hồ sơ/kho tệp, quản trị, seed |
| Bùi Tá Lanh | Kiểm duyệt viên | Báo cáo, bằng chứng, xử lý, minh chứng kỹ năng, thông báo dùng chung |

Mỗi chủ nghiệp vụ làm API, UI và tích hợp phần mình; không giao toàn bộ backend cho một người. User nhiều chức năng nhất nên Nguyên lo nền tảng dùng chung và Lanh lo báo cáo/thông báo để giảm phụ thuộc cho Anh.

## Cách đưa lên Trello

Bảng hiện có: https://trello.com/b/pCVt8mXD/

Giữ cột Tài liệu sử dụng,Link git / Nhiệm vụ / Đang làm / kiểm tra / Đã xong. Thẻ mới vào Nhiệm vụ, đặt tiền tố V2, gán đúng người. Không di chuyển hoặc ghi đè các thẻ cũ. Nhãn theo vai trò User/Admin/Kiểm duyệt và ưu tiên P0/P1/P2; chưa đặt hạn vì nhóm chưa cung cấp lịch nộp.

Tạo thêm thẻ tài liệu '[V2-REF] Thiết kế UI và quy ước nghiệm thu' trong cột tài liệu, đính kèm ảnh concept để cả nhóm truy cập được. Không dùng riêng liên kết ChatGPT cá nhân làm nguồn duy nhất cho nhóm.

## Thứ tự triển khai

1. P0: U01 và A01 bắt đầu song song; sau A01 làm A02; sau A02 bắt đầu A03 và M02. Dữ liệu seed mở rộng dần khi từng nghiệp vụ có API.
2. Chốt thành phần dùng chung/hợp đồng API trước khi tích hợp; triển khai chức năng P1 theo phụ thuộc của từng thẻ.
3. Nguyên triển khai Admin, Anh triển khai User, Lanh triển khai Kiểm duyệt trên cùng server; giao API theo từng phần.
4. P2: hoàn thiện nút gọi thoại/video đang hiện và bản chạy tích hợp; P2 vẫn thuộc phạm vi, không đánh dấu xong khi còn mô phỏng.

## Điều kiện hoàn thành chung

- UI theo concept, dùng tài nguyên chung; có trạng thái đang tải/rỗng/lỗi/thử lại; không vỡ chữ tiếng Việt, tên dài hoặc chữ lớn.
- Dữ liệu nghiệp vụ lưu trên server, còn sau khởi động lại; đăng nhập thiết bị khác vẫn truy cập đúng dữ liệu.
- Xác thực/phân quyền và điều kiện chuyển trạng thái được kiểm tra tại backend, không chỉ ẩn nút trên Android.
- Mỗi thành viên chứng minh luồng mình trên ít nhất hai tài khoản/thiết bị; gửi lặp/thử lại không tạo dữ liệu trùng.
- Bỏ đường tắt mô phỏng khỏi các luồng hoàn thiện; nếu giữ demo riêng phải tách rõ khỏi chế độ kết nối thật.
- Dữ liệu seed là dữ liệu giả có quan hệ được lưu trong backend thật; dữ liệu phát sinh từ thao tác thực được lưu cùng hệ thống. Không tự nhận đây là hồ sơ người thật.
- Không đưa mật khẩu, khóa dịch vụ và dữ liệu riêng tư vào git. Không tự phát sinh dịch vụ trả phí khi chưa được nhóm chốt.
- Không ghi đè thay đổi ứng dụng đang có trong working tree; kế hoạch này không sửa mã ứng dụng.

## Danh sách 22 task

### [V2-U01] Xây bộ giao diện chung và làm mới Trang chủ

Người phụ trách: **Huỳnh Ngọc Anh** · Ưu tiên: **P0** · Cột: **Nhiệm vụ**

Phụ thuộc: Có thể bắt đầu ngay.

- [ ] Chuẩn hóa màu: chính #0F766E, nhấn #14B8A6, cam #F97360, nền #F8FAFC, chữ #0F172A; nhãn #E0F2FE / #EDE9FE.
- [ ] Tạo theme, kiểu chữ, khoảng cách, nút, thẻ bo góc 20–24dp, ô nhập, hộp thoại và thanh điều hướng dùng chung trong res/values và res/drawable.
- [ ] Làm Trang chủ theo concept đã chốt: banner, chuỗi học tập, bạn học phù hợp, buổi học sắp tới; nối repository thật khi API sẵn sàng.
- [ ] Bàn giao mẫu thành phần cho Nguyên và Lanh; có trạng thái đang tải, rỗng, lỗi, thử lại.

**Nghiệm thu:** Ba vai trò dùng cùng bộ thành phần; bố cục không vỡ khi chữ lớn hoặc tên dài; Trang chủ hiển thị dữ liệu tài khoản đăng nhập, không cố định hồ sơ mẫu.

### [V2-U02] Hoàn thiện đăng nhập, hồ sơ, kỹ năng và nhu cầu

Người phụ trách: **Huỳnh Ngọc Anh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A02.

- [ ] Đổi UI đăng ký, đăng nhập, khôi phục mật khẩu, thiết lập/sửa hồ sơ theo theme mới.
- [ ] Tích hợp xác thực thật và API hồ sơ của A02; duy trì phiên, đăng xuất, phản hồi phiên hết hạn.
- [ ] Lưu ảnh đại diện, kỹ năng chia sẻ, kỹ năng muốn học, mục tiêu và thời gian rảnh lên backend.
- [ ] Tích hợp gửi minh chứng kỹ năng với M06; hiển thị chờ duyệt/đã duyệt/từ chối và lý do.

**Nghiệm thu:** Đăng ký tài khoản mới, nhận khôi phục qua email thật; đăng nhập máy khác vẫn thấy hồ sơ đã cập nhật; không tự chọn được quyền Admin/Kiểm duyệt.

### [V2-U03] Hoàn thiện khám phá, ghép cặp và trao đổi kỹ năng

Người phụ trách: **Huỳnh Ngọc Anh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A01, A02, A05.

- [ ] Làm mới màn khám phá, bộ lọc, hồ sơ bạn học và thẻ Có thể chia sẻ/Muốn học.
- [ ] Xây API tìm kiếm, lọc, phân trang và tính mức phù hợp từ kỹ năng/nhu cầu/thời gian rảnh; ghi rõ công thức.
- [ ] Xây luồng gửi, nhận, chấp nhận và từ chối lời mời, kèm giới hạn theo cấu hình server.
- [ ] Ngăn lời mời trùng, tự mời chính mình và kết nối với tài khoản bị khóa; đồng bộ sự kiện với M07.

**Nghiệm thu:** Hai tài khoản trên hai máy kết nối được với nhau; tỷ lệ phù hợp được tính từ dữ liệu backend; gửi lặp không tạo nhiều kết nối.

### [V2-U04] Hoàn thiện nhắn tin và tệp đính kèm giữa hai máy

Người phụ trách: **Huỳnh Ngọc Anh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A01, A02, U03.

- [ ] Làm mới danh sách tin nhắn, màn trò chuyện và thanh soạn tin; giữ nguyên các thay đổi đang làm trong working tree khi tích hợp.
- [ ] Xây lưu trữ hội thoại/tin nhắn, cơ chế cập nhật liên tục, phân trang lịch sử và trạng thái gửi/lỗi/thử lại.
- [ ] Gửi, tải và mở ảnh/tệp qua kho tệp backend; kiểm tra loại và dung lượng; chỉ thành viên hội thoại được truy cập.
- [ ] Liên kết hội thoại với hồ sơ bạn học, đề xuất lịch và thông báo M07; chống gửi trùng khi thử lại.

**Nghiệm thu:** Hai thiết bị gửi nhận thật, khởi động lại còn lịch sử; người ngoài không đọc được hội thoại hoặc tải tệp riêng tư.

### [V2-U05] Hoàn thiện toàn bộ vòng đời lịch học

Người phụ trách: **Huỳnh Ngọc Anh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A01, A02, U03.

- [ ] Thiết kế lại lịch tuần, danh sách và chi tiết buổi học theo concept.
- [ ] Xây API đề xuất, đồng ý/từ chối, đổi lịch và hủy với lý do, kiểm tra giờ hợp lệ và trùng lịch.
- [ ] Thay nút mô phỏng đồng ý/xác nhận bằng thao tác từ đúng tài khoản bạn học trên máy khác.
- [ ] Lưu lịch sử thay đổi và trạng thái trên server; đồng bộ hội thoại, lịch và thông báo.

**Nghiệm thu:** A đề xuất, B xác nhận/đổi lịch/hủy; hai máy thấy cùng trạng thái; chỉ người tham gia thực hiện được thao tác, không chấp nhận trạng thái cũ.

### [V2-U06] Hoàn thiện ghi nhận học tập, streak, huy hiệu và đánh giá

Người phụ trách: **Huỳnh Ngọc Anh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U05, A05.

- [ ] Làm mới giao diện hoàn thành buổi học, lịch sử streak, bộ sưu tập huy hiệu, uy tín và đánh giá.
- [ ] Xử lý điều kiện hợp lệ trên server: mặc định tối thiểu 25 phút, hai bên xác nhận trong 48 giờ, tối đa một ngày ghi nhận theo Asia/Ho_Chi_Minh.
- [ ] Trao huy hiệu mốc mặc định 3/7/30 ngày và 5 buổi với cùng bạn; chụp cấu hình tại thời điểm hoàn thành để giữ đúng lịch sử.
- [ ] Chỉ người tham gia buổi học đủ điều kiện được đánh giá một lần; lưu điểm/tổng hợp uy tín và huy hiệu nổi bật.

**Nghiệm thu:** Gửi lặp không cộng nhiều streak/huy hiệu/đánh giá; đổi ngày theo giờ Việt Nam đúng; thay quy tắc không làm sai lịch sử đã ghi nhận.

### [V2-U07] Hoàn thiện thông báo, báo cáo vi phạm và cài đặt User

Người phụ trách: **Huỳnh Ngọc Anh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A02, M02, M07.

- [ ] Làm mới hộp thông báo, cài đặt, hồ sơ cá nhân, biểu mẫu báo cáo và các màn kết quả.
- [ ] Tích hợp đọc/chưa đọc, mở đúng nội dung nguồn và nhận kết quả xử lý từ M07.
- [ ] Gửi báo cáo kèm minh chứng lên M02; bổ sung bằng chứng theo yêu cầu; xem trạng thái/kết quả đúng tài khoản.
- [ ] Kiểm tra toàn bộ nút User, dữ liệu tải lại, lỗi mạng, phiên hết hạn và quyền tải tệp.

**Nghiệm thu:** User gửi báo cáo trên máy A, Kiểm duyệt nhận trên máy B; yêu cầu bổ sung và kết quả quay về đúng người; không còn nút mô phỏng trong các luồng đã hoàn thiện.

### [V2-U08] Hoàn thiện nút gọi thoại và gọi video đang có trong chat

Người phụ trách: **Huỳnh Ngọc Anh** · Ưu tiên: **P2** · Cột: **Nhiệm vụ**

Phụ thuộc: U04, A02.

- [ ] Chọn giải pháp gọi phù hợp và ghi rõ yêu cầu tài khoản dịch vụ, cấu hình và chi phí trước khi triển khai dịch vụ trả phí.
- [ ] Thực hiện mời/nhận/từ chối/kết thúc cuộc gọi giữa đúng hai người; backend kiểm tra quyền tham gia và cấp phiên gọi.
- [ ] Xin quyền mic/camera đúng lúc; có tắt mic/camera và phản hồi khi từ chối quyền hoặc mất mạng.
- [ ] Đồng bộ trạng thái cuộc gọi và lưu sự kiện phù hợp trong hội thoại.

**Nghiệm thu:** Hai thiết bị gọi thoại/video được; người ngoài không tham gia được; nút gọi không chỉ hiện thông báo minh họa. Mọi chi phí dịch vụ cần được nhóm chốt riêng.

### [V2-A01] Chốt kiến trúc backend, CSDL và hợp đồng API

Người phụ trách: **Đặng Thái Nguyên** · Ưu tiên: **P0** · Cột: **Nhiệm vụ**

Phụ thuộc: Có thể bắt đầu ngay.

- [ ] Chốt công nghệ backend/CSDL/kho tệp phù hợp điều kiện nhóm; lập sơ đồ triển khai và cách chạy chung.
- [ ] Cùng Anh, Lanh chốt bảng/collection: tài khoản, hồ sơ, kỹ năng, nhu cầu, minh chứng, kết nối, hội thoại, tin nhắn, lịch, xác nhận, đánh giá, streak/huy hiệu, báo cáo, bằng chứng, lịch sử, thông báo, cấu hình, nhật ký.
- [ ] Thống nhất ID, ngày giờ server, mã trạng thái/lỗi, phân trang, phân quyền và các endpoint/sự kiện dùng chung; tạo tài liệu API.
- [ ] Phân rõ chủ backend theo nghiệp vụ: Nguyên nền tảng/xác thực/Admin, Anh ghép cặp/chat/học tập, Lanh kiểm duyệt/minh chứng/thông báo.

**Nghiệm thu:** Có schema, ràng buộc và hợp đồng API đủ để cả ba làm đồng thời; giữ Kotlin + XML Views và cấu trúc MVVM đang có.

### [V2-A02] Xây xác thực, phân quyền, API hồ sơ và kho tệp chung

Người phụ trách: **Đặng Thái Nguyên** · Ưu tiên: **P0** · Cột: **Nhiệm vụ**

Phụ thuộc: A01.

- [ ] Xây đăng ký/đăng nhập/khôi phục qua email, kiểm tra mật khẩu, phiên đăng nhập và đăng xuất; không dùng mật khẩu demo làm cơ chế thật.
- [ ] Kiểm tra quyền User/Kiểm duyệt/Admin tại backend; chỉ Admin cấp quyền; khóa tài khoản có hiệu lực với các phiên đang hoạt động.
- [ ] Xây API hồ sơ, ảnh đại diện, kỹ năng/nhu cầu và thiết lập kho tệp với quyền theo chủ sở hữu/nghiệp vụ.
- [ ] Bàn giao lớp kết nối Android, cách đính kèm phiên, xử lý lỗi/phiên hết hạn và ví dụ gọi API cho Anh/Lanh; cấu hình bí mật ngoài git.

**Nghiệm thu:** User không tự nâng quyền hoặc sửa hồ sơ người khác; người bị khóa không tiếp tục gọi API được; khôi phục email và dữ liệu hồ sơ hoạt động thật.

### [V2-A03] Triển khai server dùng chung và bộ dữ liệu có quan hệ

Người phụ trách: **Đặng Thái Nguyên** · Ưu tiên: **P0** · Cột: **Nhiệm vụ**

Phụ thuộc: A01, A02.

- [ ] Tạo môi trường phát triển/demo với backend, CSDL, kho tệp và cấu hình kết nối trên thiết bị thật; dùng HTTPS khi đưa lên mạng.
- [ ] Viết seed có thể chạy lại không nhân bản, dùng dữ liệu giả có ghi nhãn: 30 học viên, 2 kiểm duyệt, 1 Admin, 12 kỹ năng.
- [ ] Bổ sung theo API hoàn thành: tối thiểu 15 kết nối/lời mời, 10 hội thoại/80 tin, 20 buổi học đủ trạng thái, 10 đánh giá, 12 báo cáo và 6 minh chứng kỹ năng.
- [ ] Có dữ liệu cho trường hợp rỗng, chờ duyệt, cần bổ sung, chuyển Admin, tài khoản bị khóa; hướng dẫn backup/khôi phục và chạy seed.

**Nghiệm thu:** Dữ liệu thực sự lưu trong CSDL server; hai máy dùng chung, khởi động lại server không mất; có thể tạo dữ liệu mới qua app. Đây là dữ liệu mẫu giả lập trong backend thật, không phải thông tin cá nhân thu thập từ người thật.

### [V2-A04] Làm mới Admin và hoàn thiện quản lý tài khoản

Người phụ trách: **Đặng Thái Nguyên** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A02.

- [ ] Áp theme mới cho đăng nhập, tổng quan, danh sách, bộ lọc, chi tiết tài khoản, hồ sơ và cài đặt Admin.
- [ ] Nối dữ liệu server; hoàn thiện tìm kiếm, phân trang, khóa/mở khóa, phân vai trò và xem trạng thái.
- [ ] Xác nhận trước thao tác quan trọng, lưu lý do, kiểm tra quyền server và chống thao tác dựa trên dữ liệu cũ.
- [ ] Ghi nhật ký ai/thời điểm/lý do/kết quả; bảo vệ tài khoản quản trị cuối cùng khỏi tự làm mất quyền quản trị.

**Nghiệm thu:** Admin thay đổi trên máy A có hiệu lực ở User/Kiểm duyệt trên máy B; danh sách và chi tiết không dùng tài khoản cố định.

### [V2-A05] Hoàn thiện danh mục kỹ năng và cấu hình quy tắc

Người phụ trách: **Đặng Thái Nguyên** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A01, A02.

- [ ] Xây API và UI tạo/sửa/ngừng sử dụng kỹ năng; xử lý trùng tên, tham chiếu và kỹ năng đã có trong hồ sơ.
- [ ] Xây API/UI cấu hình hạn mức lời mời, thời hạn xử lý, thời lượng học, hạn xác nhận, mốc streak và huy hiệu.
- [ ] Kiểm tra dữ liệu hợp lệ ở server; lưu phiên bản cấu hình, thời điểm hiệu lực và nhật ký.
- [ ] Bàn giao API đọc cấu hình cho U03/U06/M02; không ghi đè cấu hình chụp trong lịch sử buổi học cũ.

**Nghiệm thu:** Thay đổi danh mục hiện ở User; nghiệp vụ sử dụng quy tắc server thật; dữ liệu lịch sử vẫn tra cứu đúng.

### [V2-A06] Hoàn thiện Admin xử lý báo cáo chuyển cấp

Người phụ trách: **Đặng Thái Nguyên** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A02, M02.

- [ ] Thiết kế lại danh sách chuyển cấp, chi tiết, bằng chứng, lịch sử, biểu mẫu quyết định và kết quả.
- [ ] Nhận hồ sơ từ Lanh; hoàn thiện trả lại bổ sung, quyết định xử lý và khóa tài khoản khi có căn cứ.
- [ ] Kiểm tra trạng thái/quyền ở server; lưu quyết định kèm người xử lý, thời điểm, lý do.
- [ ] Trả đúng kết quả và thông báo cho Kiểm duyệt/User qua M07; giữ đầy đủ liên kết và bằng chứng.

**Nghiệm thu:** Luồng User → Kiểm duyệt → Admin → trả bổ sung/kết quả chạy qua các tài khoản thật, không đứt lịch sử hoặc xử lý trùng.

### [V2-A07] Hoàn thiện dashboard, nhật ký và bản chạy tích hợp

Người phụ trách: **Đặng Thái Nguyên** · Ưu tiên: **P2** · Cột: **Nhiệm vụ**

Phụ thuộc: A03, A04, A05, A06.

- [ ] Làm mới dashboard và nhật ký Admin; thống kê từ CSDL thật, nêu rõ mốc thời gian và cách tính.
- [ ] Cùng Anh/Lanh đối chiếu danh sách màn hình/nút hiện có; ghi lỗi và trả đúng chủ nghiệp vụ.
- [ ] Ghép bản Android kết nối server chung; kiểm tra chuỗi đăng ký → ghép cặp → chat → học → đánh giá và báo cáo → xử lý.
- [ ] Cập nhật README, hướng dẫn chạy, biến môi trường, tài khoản demo theo vai trò, seed và bản APK demo; không ghi mật khẩu/khóa dịch vụ thật vào git.

**Nghiệm thu:** Nhóm chạy được bản APK trên ít nhất hai thiết bị với cùng server; số liệu Admin thay đổi theo thao tác thật; có hướng dẫn bàn giao và danh sách lỗi còn lại rõ ràng.

### [V2-M01] Làm mới giao diện tổng quan và hàng đợi Kiểm duyệt

Người phụ trách: **Bùi Tá Lanh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A02, M02.

- [ ] Áp theme chung cho đăng nhập, điều hướng, tổng quan, hàng đợi, bộ lọc, hồ sơ và cài đặt Kiểm duyệt.
- [ ] Làm rõ số báo cáo mới/đang xử lý/cần bổ sung/chuyển cấp; thẻ màu có nhãn, không chỉ phân biệt bằng màu.
- [ ] Tìm/lọc/phân trang theo trạng thái, thời gian và người phụ trách; mở đúng chi tiết.
- [ ] Thêm trạng thái tải/rỗng/lỗi/thử lại; thống kê từ API, không để số mẫu cố định.

**Nghiệm thu:** Báo cáo mới từ User xuất hiện trong hàng đợi; bộ lọc, chỉ số và trạng thái dùng cùng định nghĩa với Admin.

### [V2-M02] Xây backend báo cáo, phân công và chuyển trạng thái

Người phụ trách: **Bùi Tá Lanh** · Ưu tiên: **P0** · Cột: **Nhiệm vụ**

Phụ thuộc: A01, A02.

- [ ] Xây API tạo/xem/bổ sung/tiếp nhận/xử lý báo cáo và lịch sử sự kiện; kết nối dữ liệu tài khoản thật.
- [ ] Chuẩn hóa trạng thái NEW, IN_REVIEW, NEEDS_INFO, ESCALATED, RETURNED, RESOLVED, DISMISSED theo nghiệp vụ hiện có.
- [ ] Phân quyền theo chủ báo cáo, người được giao và Admin; tránh hai Kiểm duyệt tiếp nhận/xử lý cùng lúc.
- [ ] Lưu người thực hiện, thời điểm server, lý do, bằng chứng và trạng thái trước/sau; bàn giao API cho U07/A06.

**Nghiệm thu:** Hai thiết bị nhìn cùng một báo cáo; người ngoài không đọc bằng chứng; yêu cầu sai quyền/sai trạng thái bị server từ chối.

### [V2-M03] Hoàn thiện chi tiết, bằng chứng và yêu cầu bổ sung

Người phụ trách: **Bùi Tá Lanh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A02, M02.

- [ ] Làm mới chi tiết báo cáo, ảnh/tệp minh chứng, dòng lịch sử và biểu mẫu yêu cầu bổ sung.
- [ ] Lưu tệp ở backend qua cơ chế kho tệp chung; không dùng URI nội bộ của một thiết bị làm tệp chia sẻ.
- [ ] Kiểm duyệt gửi yêu cầu cụ thể, User bổ sung, giữ cả bằng chứng cũ/mới cùng người gửi và thời điểm.
- [ ] Thông báo và mở đúng báo cáo khi có bổ sung; thể hiện thời hạn xử lý theo cấu hình.

**Nghiệm thu:** User gửi ảnh trên máy A, Kiểm duyệt mở trên máy B; dữ liệu riêng tư chỉ người có quyền thấy; lịch sử bổ sung còn nguyên.

### [V2-M04] Hoàn thiện tiếp nhận và quyết định xử lý vi phạm

Người phụ trách: **Bùi Tá Lanh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: M01, M02, M03, M07.

- [ ] Hoàn thiện tiếp nhận, đề xuất phương án, cảnh báo, ẩn nội dung và bác bỏ/đóng báo cáo theo quyền được giao.
- [ ] Biểu mẫu ghi lý do, tóm tắt ảnh hưởng và bước xác nhận; kết quả có phản hồi rõ.
- [ ] Server áp dụng quyết định lên đúng nội dung/tài khoản trong phạm vi Kiểm duyệt, không chỉ đổi nhãn báo cáo.
- [ ] Đồng bộ trạng thái, lưu lịch sử và gửi kết quả về đúng User; không cho xử lý lại hồ sơ đã đóng.

**Nghiệm thu:** Quyết định có hiệu lực thật và tra được người xử lý; Kiểm duyệt không vượt quyền khóa/phân vai trò dành cho Admin.

### [V2-M05] Hoàn thiện chuyển Admin, trả bổ sung và lịch sử kiểm duyệt

Người phụ trách: **Bùi Tá Lanh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, M02, A06.

- [ ] Làm mới màn chuyển Admin, trạng thái đã chuyển, thông báo yêu cầu từ Admin và lịch sử/chi tiết xử lý.
- [ ] Chuyển hồ sơ đủ lý do, tóm tắt, bằng chứng và người phụ trách; giữ nguyên mã báo cáo.
- [ ] Nhận hồ sơ Admin trả lại, bổ sung và chuyển lại; hiển thị đúng công việc tiếp theo.
- [ ] Hoàn thiện phản ánh về kết quả ghi nhận buổi học/huy hiệu bằng dữ liệu buổi học thật; ghi rõ quyền và hướng xử lý.

**Nghiệm thu:** Một báo cáo đi và về giữa Kiểm duyệt/Admin vẫn giữ đúng lịch sử; không sinh bản sao hoặc hiển thị quyết định cũ.

### [V2-M06] Hoàn thiện duyệt minh chứng kỹ năng

Người phụ trách: **Bùi Tá Lanh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: U01, A02, A05.

- [ ] Xây API và UI hàng đợi, bộ lọc, chi tiết, tải minh chứng, duyệt/từ chối và ghi lý do.
- [ ] Liên kết minh chứng với tài khoản/kỹ năng thật và cơ chế tệp riêng tư; không nhận quyền chủ sở hữu từ client một cách tin cậy.
- [ ] Đồng bộ kết quả về hồ sơ User và thông báo; chỉ kỹ năng đã được duyệt mới có nhãn xác minh.
- [ ] Cho gửi bổ sung/nộp lại theo quy tắc rõ, giữ lịch sử quyết định; chống duyệt trùng.

**Nghiệm thu:** User tải minh chứng, Lanh mở và duyệt trên máy khác; hồ sơ cập nhật đúng; người không có quyền không xem/duyệt được.

### [V2-M07] Xây thông báo dùng chung và hoàn thiện thông báo Kiểm duyệt

Người phụ trách: **Bùi Tá Lanh** · Ưu tiên: **P1** · Cột: **Nhiệm vụ**

Phụ thuộc: A01, A02.

- [ ] Thống nhất cấu trúc thông báo với Anh/Nguyên: người nhận, loại sự kiện, nội dung nguồn, thời gian và trạng thái đọc.
- [ ] Xây API hộp thông báo/đọc/chưa đọc, cơ chế cập nhật và mở đúng màn hình theo vai trò.
- [ ] Sinh thông báo từ sự kiện thật: lời mời, tin nhắn/lịch học, xác nhận, huy hiệu, báo cáo, minh chứng, chuyển cấp và kết quả.
- [ ] Làm mới UI thông báo Kiểm duyệt; không để client tự gửi thông báo như một vai trò khác; chống tạo lặp khi thử lại.

**Nghiệm thu:** Thông báo đến đúng tài khoản/đúng vai trò trên thiết bị khác; bấm mở đúng dữ liệu, đánh dấu đọc được và không rò rỉ nội dung.

