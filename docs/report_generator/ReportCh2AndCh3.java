import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Chương 2 (Phân tích & Thiết kế hệ thống Co-Study) và Chương 3 (Cài đặt & Xây dựng ứng dụng).
 */
public class ReportCh2AndCh3 {

    private static File diag(String name) {
        return new File("docs/report_generator/generated_diagrams/" + name);
    }

    private static File figma(String relPath) {
        return new File("figma/" + relPath);
    }

    public static void writeChapter2(DocxXmlBuilder doc) throws IOException {
        doc.addHeading1("CHƯƠNG 2: PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG CO-STUDY", true);

        // 2.1
        doc.addHeading2("2.1. Phân tích yêu cầu hệ thống");
        doc.addHeading3("2.1.1. Yêu cầu chức năng theo 3 vai trò");
        doc.addParagraph("Hệ thống Co-Study được thiết kế theo mô hình kiểm soát truy cập dựa trên vai trò (**RBAC — Role-Based Access Control**), phân tách rõ rệt trách nhiệm và giao diện làm việc của ba nhóm tác nhân chính cùng phân hệ xác thực dùng chung:");

        doc.addBullet("**Phân hệ Xác thực & Phân quyền chung:** Đăng nhập bằng email và mật khẩu lưu trong Room Database; kiểm tra và từ chối đăng nhập đối với tài khoản đang bị khóa (`blocked = true`, ví dụ tài khoản mẫu `tuan@costudy.local`); đăng ký tài khoản Học viên mới kèm kiểm tra hợp lệ định dạng email và độ dài mật khẩu tối thiểu 6 ký tự; hỗ trợ chọn nhanh 4 tài khoản mẫu theo vai trò; đăng xuất an toàn xóa sạch ngăn xếp Activity.");
        doc.addBullet("**Vai trò Học viên (`LEARNER`):**");
        doc.addSubBullet("Quản lý hồ sơ cá nhân: cập nhật họ tên, tiểu sử, danh sách kỹ năng **Chia sẻ** và **Muốn học** bằng ComboBox gợi ý không phân biệt dấu tiếng Việt kèm gắn/gỡ chip nhanh; chọn và lưu bền vững ảnh đại diện vào Bộ nhớ trong (`filesDir`).");
        doc.addSubBullet("Khám phá & Ghép cặp bạn học: tìm kiếm theo tên/kỹ năng, lọc theo chip (*Tất cả*, *Lời mời & Kết nối*, danh mục 15 kỹ năng); hiển thị `% phù hợp` kỹ năng hai chiều và điểm đánh giá trung bình; gửi, chấp nhận hoặc từ chối lời mời kết nối; gửi email nhanh qua Implicit Intent (`ACTION_SENDTO`); gửi báo cáo vi phạm.");
        doc.addSubBullet("Trò chuyện & Lên lịch học: nhắn tin 1–1 trực tiếp sau khi hai bên đã chấp nhận kết nối (`ACCEPTED`); đề xuất lịch học (`DatePickerDialog` + `TimePickerDialog`, thời lượng `15–480` phút), xác nhận, hủy, đánh dấu hoàn thành sau giờ kết thúc và đánh giá 1–5 sao bằng `RatingBar` (mỗi người tối đa 1 đánh giá cho mỗi buổi).");
        doc.addSubBullet("Động lực học tập: hiển thị thẻ **Chuỗi học tập 7 ngày** tiến hóa qua 5 cấp độ ngọn lửa theo nhiệt độ, hệ thống **Cấp độ (`Lv. X`) & tiến trình XP (%)**, chỉ số **Hoàn thiện hồ sơ (%)**, lưới thống kê Bento và 4 huy hiệu thành tích.");
        doc.addBullet("**Vai trò Kiểm duyệt viên (`MODERATOR`):**");
        doc.addSubBullet("Tổng quan KPI nhanh: thống kê báo cáo mới, hồ sơ Admin yêu cầu bổ sung, minh chứng kỹ năng chờ duyệt và truy cập nhanh các công cụ kiểm duyệt.");
        doc.addSubBullet("Hàng đợi báo cáo vi phạm phân trang: tìm kiếm, lọc theo 7 trạng thái, xem chi tiết bằng chứng và toàn bộ lịch sử xử lý đa bước (`ReportHistory`); thực hiện tiếp nhận (`IN_REVIEW`), yêu cầu học viên bổ sung (`NEED_INFO`), xử lý vi phạm (`WARNING`, `HIDE_CONTENT`, `WARNING_AND_HIDE`), bác bỏ (`DISMISSED`) hoặc chuyển cấp/bổ sung lại cho Quản trị viên (`ESCALATED`).");
        doc.addSubBullet("Duyệt minh chứng kỹ năng (`SkillProof`): xem mô tả bằng chứng, phê duyệt (tự động cộng kỹ năng tương ứng vào `share_skills` của học viên) hoặc từ chối kèm lý do.");
        doc.addSubBullet("Tra cứu buổi học & huy hiệu: đối chiếu danh sách buổi học đã hoàn thành, giải thích quy tắc gộp nhiều buổi trùng ngày theo giờ Việt Nam (UTC+7) và tình trạng mở khóa huy hiệu.");
        doc.addSubBullet("Thông báo & Hồ sơ: lọc thông báo chưa đọc, đánh dấu đã đọc từng mục hoặc toàn bộ, bật/tắt hộp thoại xác nhận thao tác kiểm duyệt (`ModeratorSettings`).");
        doc.addBullet("**Vai trò Quản trị viên (`ADMIN`):**");
        doc.addSubBullet("Tổng quan hệ thống: tổng hợp số liệu tài khoản, danh mục kỹ năng, báo cáo chuyển cấp cần ưu tiên và nhật ký thao tác quản trị gần đây.");
        doc.addSubBullet("Quản lý tài khoản: tìm kiếm, lọc theo vai trò/trạng thái trên toàn bộ danh sách 30+ tài khoản; xem chi tiết hồ sơ, khóa/mở khóa tài khoản bắt buộc ghi lý do (`lock_reason`) và phân quyền chuyển đổi giữa `LEARNER ↔ MODERATOR`.");
        doc.addSubBullet("Quản lý danh mục kỹ năng & Xử lý báo cáo chuyển cấp: thêm/sửa/xóa kỹ năng hệ thống (`SkillDialogFragment`); xử lý dứt điểm báo cáo chuyển cấp (`RESOLVED` kèm khóa tài khoản vi phạm hoặc `DISMISSED`) hoặc trả về Kiểm duyệt viên bổ sung hồ sơ (`ADMIN_NEED_INFO`).");
        doc.addSubBullet("Cấu hình quy tắc hệ thống & Nhật ký quản trị: điều chỉnh các tham số vận hành trong `SystemConfig` (hạn mức lời mời/ngày, thời lượng học tối thiểu, hạn xác nhận, mốc streak 1/2/3, số buổi mở huy hiệu bạn học, hạn xử lý báo cáo) có kiểm tra biên giá trị; mọi thao tác quản trị đều tự động lưu dấu vết vào bảng `audit_logs`.");

        doc.addHeading3("2.1.2. Yêu cầu phi chức năng");
        doc.addBullet("**Hoạt động ngoại tuyến toàn diện (Offline-first):** 100% thao tác đọc/ghi dữ liệu và ảnh đại diện vận hành trực tiếp trên thiết bị qua Room SQLite và `filesDir`, không yêu cầu kết nối Internet hay máy chủ từ xa.");
        doc.addBullet("**Toàn vẹn dữ liệu và phân quyền chặt chẽ:** Mọi ràng buộc khóa ngoại (`ON DELETE CASCADE`), chỉ mục duy nhất (`email`, `skills.name`, `(sender_id, recipient_id)`, `(session_id, author_id)`) và kiểm tra quyền vai trò đều được thực thi đồng thời ở tầng SQLite và tầng `CoStudyRepository`.");
        doc.addBullet("**Hiệu năng và trải nghiệm người dùng:** Truy vấn bất đồng bộ trên `Dispatchers.IO` không gây treo luồng giao diện chính (Main Thread); danh sách lớn dùng `ListAdapter + DiffUtil` và phân trang; thanh tiêu đề thu gọn (`52 dp`) cùng cơ chế tự cuộn ẩn bộ lọc/KPI (`CoordinatorLayout + AppBarLayout`) giúp tối ưu không gian hiển thị trên màn hình điện thoại nhỏ.");
        doc.addBullet("**Khả năng bảo trì và kiểm thử:** Tách riêng thuật toán tính toán thuần (`LearningProgress.kt`) và tầng dữ liệu (`CoStudyRepository`) giúp chạy kiểm thử đơn vị (JUnit) và kiểm thử CSDL trong bộ nhớ (Room In-Memory) hoàn toàn tự động.");

        // 2.2 Use Case
        doc.addHeading2("2.2. Biểu đồ Use Case tổng quát và đặc tả chức năng");
        doc.addParagraph("Hình 1 thể hiện sơ đồ Use Case tổng quát của hệ thống Co-Study với ba nhóm tác nhân tương tác trên 19 cụm chức năng nghiệp vụ theo vai trò kết hợp cụm Xác thực phân quyền chung (tổng 20 Use Case), trong đó toàn bộ các thao tác nghiệp vụ đều yêu cầu đi qua bước đăng nhập phân quyền (`<<include>>`).");
        doc.addSingleImage(diag("fig_2_2_usecase_diagram.png"), 15.6, 11.2,
                "Sơ đồ Use Case tổng quát hệ thống Co-Study theo 3 vai trò");

        doc.addParagraph("Bảng 4 đặc tả chi tiết các Use Case trọng tâm cùng điều kiện tiên quyết và kết quả đầu ra trên cơ sở dữ liệu Room.");
        doc.addTableCaption("Đặc tả các Use Case cốt lõi của hệ thống Co-Study");
        doc.addTable(
                new String[]{"Mã UC", "Tên Use Case", "Tác nhân", "Tiền điều kiện & Luồng xử lý chính"},
                Arrays.asList(
                        new String[]{"UC01", "Đăng nhập & Phân quyền", "Cả 3 vai trò", "Nhập email, mật khẩu hợp lệ; tài khoản không bị khóa (`blocked = false`). Điều hướng bằng Explicit Intent vào `LearnerActivity`, `ModeratorActivity` hoặc `AdminActivity`."},
                        new String[]{"UC02", "Cập nhật hồ sơ & kỹ năng", "Học viên", "Đã đăng nhập. Mở `EditProfileBottomSheetFragment`, tìm kỹ năng qua ComboBox bỏ dấu tiếng Việt, gắn/gỡ chip, đổi ảnh đại diện lưu vào `filesDir`, cập nhật bảng `accounts`."},
                        new String[]{"UC03", "Ghép cặp & Kết nối", "Học viên", "Hai tài khoản đều có vai trò `LEARNER` và chưa tồn tại kết nối. Người gửi tạo bản ghi `connections (PENDING)`; người nhận chấp nhận (`ACCEPTED`) hoặc từ chối (`DECLINED`)."},
                        new String[]{"UC04", "Nhắn tin & Đặt lịch học", "Học viên", "Hai học viên đã ở trạng thái kết nối `ACCEPTED`. Gửi tin nhắn (`messages`), đề xuất lịch học tương lai (`15–480` phút), bạn học xác nhận (`CONFIRMED`), hoàn thành sau giờ kết thúc (`COMPLETED`)."},
                        new String[]{"UC05", "Tích lũy Streak & Đánh giá", "Học viên", "Buổi học ở trạng thái `COMPLETED`. Tự động gộp ngày theo UTC+7 tính chuỗi, nâng cấp ngọn lửa (5 cấp), tính XP/Level, mở 4 huy hiệu và cho phép gửi đánh giá 1–5 sao duy nhất mỗi buổi."},
                        new String[]{"UC06", "Xử lý & Chuyển cấp báo cáo", "Kiểm duyệt viên", "Báo cáo chưa đóng. Cập nhật trạng thái (`IN_REVIEW`, `NEED_INFO`, `RESOLVED`, `DISMISSED`, `ESCALATED`), chọn biện pháp xử lý, lưu bắt buộc ghi chú vào `report_history`."},
                        new String[]{"UC07", "Duyệt minh chứng kỹ năng", "Kiểm duyệt viên", "Hồ sơ minh chứng đang `PENDING`. Phê duyệt sẽ chuyển `APPROVED` và tự động nối tên kỹ năng vào `share_skills` của học viên nếu chưa có; từ chối chuyển `REJECTED` kèm lý do."},
                        new String[]{"UC08", "Quản trị tài khoản & Hệ thống", "Quản trị viên", "Quyền `ADMIN`. Khóa/mở khóa kèm lý do, chuyển vai trò `LEARNER ↔ MODERATOR`, CRUD kỹ năng, xử lý báo cáo chuyển cấp, cập nhật `system_config` và tự động ghi `audit_logs`."}
                ),
                new int[]{9, 23, 16, 52},
                11
        );

        // 2.3 Kiến trúc hệ thống
        doc.addHeading2("2.3. Thiết kế kiến trúc hệ thống (MVVM + UDF)");
        doc.addParagraph("Hệ thống được phân tầng rõ ràng theo kiến trúc **MVVM kết hợp Luồng dữ liệu một chiều (UDF)** như minh họa tại Hình 2. Cơ sở dữ liệu Room đóng vai trò **Nguồn chân lý duy nhất (SSOT)**: mọi thay đổi từ bất kỳ màn hình nào (ví dụ Admin khóa tài khoản hoặc Mod duyệt minh chứng kỹ năng) đều ghi xuống SQLite, từ đó Room tự động phát danh sách mới qua `Flow` → `LiveData` để toàn bộ giao diện đang quan sát tự làm mới tức thì.");
        doc.addSingleImage(diag("fig_2_1_mvvm_architecture.png"), 15.6, 10.6,
                "Sơ đồ kiến trúc tổng thể MVVM + UDF + Room Database của ứng dụng Co-Study");

        // 2.4 Thiết kế cơ sở dữ liệu Room
        doc.addHeading2("2.4. Thiết kế cơ sở dữ liệu Room (`costudy_database.db`, version = 4)");
        doc.addHeading3("2.4.1. Sơ đồ quan hệ thực thể (ERD)");
        doc.addParagraph("Cơ sở dữ liệu cục bộ `costudy_database.db` bao gồm **12 bảng quan hệ** được thiết kế chuẩn hóa xoay quanh bảng trung tâm `accounts`, tách biệt rõ 3 nhóm nghiệp vụ: tương tác học tập (`connections`, `messages`, `sessions`, `reviews`), kiểm duyệt nội dung (`reports`, `report_history`, `skill_proofs`, `moderation_notifications`) và quản trị hệ thống (`skills`, `system_config`, `audit_logs`). Sơ đồ ERD đầy đủ được trình bày tại Hình 3.");
        doc.addSingleImage(diag("fig_2_3_erd_12_tables.png"), 15.6, 11.4,
                "Sơ đồ quan hệ thực thể (ERD) 12 bảng của cơ sở dữ liệu Room Co-Study (version = 4)");

        doc.addHeading3("2.4.2. Đặc tả chi tiết 12 bảng dữ liệu");
        doc.addParagraph("Bảng 5 tóm tắt cấu trúc cột, khóa chính, khóa ngoại, chỉ mục duy nhất và vai trò lưu trữ của toàn bộ 12 bảng thực thể được ánh xạ trong tệp `model/Entities.kt`.");
        doc.addTableCaption("Đặc tả lược đồ 12 bảng trong cơ sở dữ liệu Room costudy_database.db (version = 4)");
        doc.addTable(
                new String[]{"STT", "Tên bảng (@Entity)", "Các cột chính & Kiểu dữ liệu", "Ràng buộc PK / FK / Index & Mục đích"},
                Arrays.asList(
                        new String[]{"1", "`accounts`", "`id`, `email`, `password`, `full_name`, `role`, `bio`, `share_skills`, `learn_skills`, `blocked`, `lock_reason`, `avatar_path`", "**PK:** `id` · **Unique Index:** `email`. Lưu hồ sơ, quyền hạn (`LEARNER`/`MODERATOR`/`ADMIN`), trạng thái & lý do khóa, đường dẫn ảnh `filesDir`."},
                        new String[]{"2", "`skills`", "`id`, `name`", "**PK:** `id` · **Unique Index:** `name`. Danh mục kỹ năng hệ thống (nạp sẵn 15 kỹ năng mẫu, Admin có quyền CRUD)."},
                        new String[]{"3", "`connections`", "`id`, `sender_id`, `recipient_id`, `status`", "**PK:** `id` · **FK:** `sender_id`, `recipient_id → accounts.id` (`CASCADE`) · **Unique:** `(sender_id, recipient_id)`. Quản lý lời mời ghép cặp (`PENDING`/`ACCEPTED`/`DECLINED`)."},
                        new String[]{"4", "`sessions`", "`id`, `owner_id`, `partner_id`, `subject`, `start_at`, `minutes`, `place`, `status`", "**PK:** `id` · **FK:** `owner_id`, `partner_id → accounts.id` (`CASCADE`). Lưu lịch học (`PENDING` / `CONFIRMED` / `COMPLETED` / `CANCELED`)."},
                        new String[]{"5", "`messages`", "`id`, `sender_id`, `recipient_id`, `content`, `created_at`", "**PK:** `id` · **FK:** `sender_id`, `recipient_id → accounts.id` (`CASCADE`) · **Index:** `sender_id`, `recipient_id`. Tin nhắn 1–1 sắp theo thời gian."},
                        new String[]{"6", "`reviews`", "`id`, `session_id`, `author_id`, `stars`, `comment`", "**PK:** `id` · **FK:** `session_id → sessions.id`, `author_id → accounts.id` (`CASCADE`) · **Unique:** `(session_id, author_id)`. Đánh giá 1–5 sao mỗi buổi."},
                        new String[]{"7", "`reports`", "`id`, `author_id`, `target_id`, `reason`, `status`, `decision`, `category`, `evidence`, `action_taken`, `created_at`", "**PK:** `id` · **FK:** `author_id`, `target_id → accounts.id` (`CASCADE`). Báo cáo vi phạm gồm 7 trạng thái đa cấp và biện pháp xử lý."},
                        new String[]{"8", "`report_history`", "`id`, `report_id`, `actor_id`, `actor_name`, `actor_role`, `status`, `action_taken`, `note`, `created_at`", "**PK:** `id` · **FK:** `report_id → reports.id`, `actor_id → accounts.id` (`CASCADE`). Nhật ký từng bước xử lý báo cáo của Mod & Admin."},
                        new String[]{"9", "`skill_proofs`", "`id`, `learner_id`, `skill_name`, `title`, `evidence_detail`, `attachment_path`, `status`, `review_note`, `reviewed_by`, `created_at`", "**PK:** `id` · **FK:** `learner_id → accounts.id` (`CASCADE`). Minh chứng kỹ năng chia sẻ kèm ảnh `filesDir` (`PENDING`/`APPROVED`/`REJECTED`)."},
                        new String[]{"10", "`moderation_notifications`", "`id`, `title`, `message`, `target_type`, `target_id`, `is_read`, `created_at`", "**PK:** `id`. Thông báo tới Kiểm duyệt viên (báo cáo mới, Admin trả bổ sung, minh chứng mới, phản ánh tiến độ)."},
                        new String[]{"11", "`system_config`", "`id (=1)`, `daily_invite_limit`, `min_study_minutes`, `confirm_hours`, `streak_milestone_1/2/3`, `partner_session_badge_count`, `report_deadline_hours`", "**PK:** `id` (bản ghi đơn `id = 1`). Lưu 8 tham số quy tắc vận hành toàn hệ thống do Quản trị viên cấu hình."},
                        new String[]{"12", "`audit_logs`", "`id`, `actor_id`, `actor_name`, `action`, `target_label`, `reason`, `created_at`", "**PK:** `id`. Lưu vết bất biến mọi thao tác quản trị (khóa/mở tài khoản, phân quyền, CRUD kỹ năng, xử lý báo cáo, đổi cấu hình)."}
                ),
                new int[]{6, 26, 31, 37},
                10
        );

        doc.addHeading3("2.4.3. Chiến lược Migration (1→2→3→4) và nạp dữ liệu mẫu");
        doc.addParagraph("Trong quá trình mở rộng dần từ phân hệ Học viên sang Kiểm duyệt viên, Quản trị viên và luồng đính kèm ảnh minh chứng, nhóm thiết kế ba trình nâng cấp lược đồ tường minh trong `CoStudyDatabase.kt` để không làm mất dữ liệu người dùng khi nâng phiên bản ứng dụng:");
        doc.addBullet("**`MIGRATION_1_2` (Phiên bản 1 → 2 — Mở rộng phân hệ Kiểm duyệt viên):** Bổ sung 4 cột `category`, `evidence`, `action_taken`, `created_at` vào bảng `reports` và tạo mới 3 bảng `report_history`, `skill_proofs`, `moderation_notifications` cùng đầy đủ khóa ngoại và chỉ mục.");
        doc.addBullet("**`MIGRATION_2_3` (Phiên bản 2 → 3 — Mở rộng phân hệ Quản trị viên):** Bổ sung cột `lock_reason` vào bảng `accounts` để lưu lý do khóa tài khoản và tạo mới 2 bảng `system_config`, `audit_logs`.");
        doc.addBullet("**`MIGRATION_3_4` (Phiên bản 3 → 4 — Đính kèm ảnh minh chứng kỹ năng):** Bổ sung cột `attachment_path` vào bảng `skill_proofs` để lưu đường dẫn ảnh minh chứng trong `filesDir` phục vụ kiểm duyệt trực quan.");
        doc.addBullet("**Cơ chế nạp dữ liệu mẫu idempotent (`seedMutex`):** Hàm `ensureSampleCatalogData()` và `ensureModeratorDemoData()` trong `CoStudyRepository` được bảo vệ bằng khóa bất đồng bộ `kotlinx.coroutines.sync.Mutex`, chỉ bổ sung bản ghi khi thiếu (dựa trên kiểm tra email/đếm bản ghi), không bao giờ ghi đè dữ liệu người dùng đã chỉnh sửa. Kho dữ liệu mẫu bao gồm **30 tài khoản** (25 Học viên hoạt động, 1 Học viên bị khóa `tuan@costudy.local`, 2 Kiểm duyệt viên, 2 Quản trị viên), **15 kỹ năng**, các kết nối, tin nhắn, chuỗi học tập 4 ngày liên tiếp cho `anh@costudy.local`, hơn 20 báo cáo đa trạng thái và 12 hồ sơ minh chứng kỹ năng.");

        // 2.5 Thuật toán & Máy trạng thái
        doc.addHeading2("2.5. Thiết kế thuật toán và máy trạng thái nghiệp vụ");
        doc.addHeading3("2.5.1. Các thuật toán tính toán cốt lõi");
        doc.addBullet("**Tính chuỗi ngày học tập theo giờ Việt Nam (`calculateLearningProgress` — UTC+7):** Mỗi buổi học ở trạng thái `COMPLETED` mà học viên tham gia (`ownerId` hoặc `partnerId`) được quy đổi mốc giờ kết thúc (`startAt + minutes * 60_000`) sang số thứ tự ngày theo UTC+7 bằng công thức `dayNumber = (timestamp + 7 * 3_600_000) / 86_400_000`. Hệ thống lọc bỏ các buổi tương lai (`day <= today`), loại trùng ngày (`distinct()`) và sắp tăng dần (`sorted()`), do đó học nhiều buổi trong cùng một ngày vẫn chỉ tính **1 ngày chuỗi** (chống gian lận chuỗi). Chuỗi hiện tại (`currentStreak`) được bảo toàn nếu ngày học gần nhất là hôm nay hoặc hôm qua; chuỗi dài nhất (`longestStreak`) quyết định việc mở khóa 3 huy hiệu mốc (`Chuỗi 3 ngày`, `Chuỗi 7 ngày`, `Chuỗi 30 ngày`), còn huy hiệu `5 buổi cùng bạn` mở khóa khi số buổi hoàn thành cùng một bạn học đạt tối thiểu 5.");
        doc.addBullet("**Hệ thống tiến hóa 5 cấp độ ngọn lửa (`StreakUiHelper`):** Dựa trên `currentStreak`, màu nền thẻ Streak và biểu tượng VectorDrawable ngọn lửa tiến hóa cả về **kích thước (`22 dp → 38 dp`)** lẫn **phổ nhiệt độ màu**: Cấp 0 (`0 ngày`: *Đốm lửa nhỏ*, cam vàng nhạt `#D97706`) → Cấp 1 (`1–2 ngày`: *Lửa vàng ấm*, cam `#EA580C`) → Cấp 2 (`3–6 ngày`: *Lửa đỏ rực*, đỏ `#DC2626`) → Cấp 3 (`7–29 ngày`: *Lửa xanh siêu nhiệt*, xanh lam `#2563EB`) → Cấp 4 (`30+ ngày`: *Lửa tím cực đại*, tím `#7C3AED`).");
        doc.addBullet("**Tính Cấp độ học tập (`calculateLevelInfo`) và Hoàn thiện hồ sơ (`calculateProfileCompletionPercent`):** Điểm kinh nghiệm tổng hợp được tính theo công thức: `totalXp = completedSessions × 40 + longestStreak × 25 + badges.size × 60 + (totalStudyMinutes / 10) × 3`, với ngưỡng mỗi cấp `xpPerLevel = 180` (`level = totalXp / 180 + 1`). Mức độ hoàn thiện hồ sơ tính trên 5 trường cốt lõi (Họ tên, Tiểu sử, Kỹ năng chia sẻ, Kỹ năng muốn học, Ảnh đại diện), mỗi trường đạt `20%` (tối đa `100%`).");
        doc.addBullet("**Tính tỷ lệ `% phù hợp` kỹ năng hai chiều (`computeSkillMatchPercent`):** Đối chiếu giao thoa giữa tập kỹ năng *Tôi muốn học* với *Bạn học chia sẻ* và ngược lại (*Bạn học muốn học* với *Tôi chia sẻ*), chuẩn hóa kết quả trong khoảng `[50%, 99%]` khi có ít nhất 1 cặp kỹ năng tương khớp.");
        doc.addBullet("**Tìm kiếm gợi ý kỹ năng không phân biệt dấu tiếng Việt (`SkillSuggestionAdapter`):** Chuẩn hóa chuỗi đầu vào bằng `Normalizer.normalize(raw, Normalizer.Form.NFD)`, loại bỏ toàn bộ dấu tổ hợp bằng biểu thức chính quy `\\p{InCombiningDiacriticalMarks}+` và ánh xạ ký tự `đ → d`, giúp học viên gõ `tieng anh` vẫn gợi ý chính xác `Tiếng Anh` hoặc `thiet ke` gợi ý `Thiết kế UI`.");

        doc.addHeading3("2.5.2. Sơ đồ máy trạng thái Buổi học và Quy trình Kiểm duyệt báo cáo");
        doc.addParagraph("Hình 4 mô tả chặt chẽ tập trạng thái và điều kiện chuyển tiếp hợp lệ của hai thực thể nghiệp vụ quan trọng nhất là `StudySession` và `Report`, được thực thi trực tiếp qua các mệnh đề `require(...)` trong `CoStudyRepository.kt`.");
        doc.addSingleImage(diag("fig_2_4_state_workflows.png"), 15.6, 10.6,
                "Sơ đồ máy trạng thái vòng đời Buổi học (A) và Quy trình Kiểm duyệt – Chuyển cấp Báo cáo đa bước (B)");

        // 2.6 Điều hướng & Giao diện
        doc.addHeading2("2.6. Thiết kế điều hướng màn hình và hệ thống nhận diện giao diện");
        doc.addParagraph("Ứng dụng tổ chức luồng màn hình theo mô hình **Multi-Host Activity + Single-Container Fragment**: màn hình `LoginActivity` phân luồng Explicit Intent vào đúng một trong 3 Host Activity (`LearnerActivity`, `ModeratorActivity`, `AdminActivity`). Mỗi Host Activity quản lý 5 tab chính trong `FragmentContainerView`, tự động ẩn thanh điều hướng đáy khi đi vào màn hình phụ (`addToBackStack`) nhằm tối đa hóa không gian hiển thị (đặc biệt trên màn trò chuyện `ChatFragment` và màn chi tiết hồ sơ). Sơ đồ điều hướng chi tiết được trình bày tại Hình 5.");
        doc.addSingleImage(diag("fig_2_5_navigation_map.png"), 13.2, 7.9,
                "Sơ đồ điều hướng 5 Activity và 3 giao diện 5 Tab theo vai trò trong Co-Study");

        doc.addParagraph("Để người dùng dễ dàng nhận biết phân hệ đang thao tác và tránh nhầm lẫn vai trò khi chuyển đổi tài khoản, hệ thống định nghĩa bảng màu chủ đạo tách biệt trong `res/values/colors.xml` như Bảng 6:");
        doc.addTableCaption("Hệ thống màu sắc nhận diện vai trò và trạng thái trong res/values/colors.xml");
        doc.addTable(
                new String[]{"Phạm vi áp dụng", "Tên tài nguyên màu", "Mã Hex", "Ý nghĩa thị giác"},
                Arrays.asList(
                        new String[]{"Học viên (`LEARNER`)", "`primary_green` / `primary_light`", "`#0F766E` / `#E6F7F4`", "Xanh ngọc dịu mắt tạo cảm giác tập trung học tập"},
                        new String[]{"Kiểm duyệt viên (`MODERATOR`)", "`role_moderator` / `role_moderator_light`", "`#B45309` / `#FEF3C7`", "Hổ phách cảnh báo, phân biệt khu vực kiểm duyệt"},
                        new String[]{"Quản trị viên (`ADMIN`)", "`role_admin` / `primary_green`", "`#1D4ED8` / `#0F766E`", "Xanh dương quản trị & xanh ngọc thống nhất thanh điều hướng"},
                        new String[]{"Ngọn lửa Streak (5 cấp)", "`flame_t0` → `flame_t4`", "`#D97706` → `#EA580C` → `#DC2626` → `#2563EB` → `#7C3AED`", "Thang nhiệt độ lửa trực quan thúc đẩy giữ chuỗi ngày học"},
                        new String[]{"Trạng thái hệ thống", "`status_success` / `warning` / `danger`", "`#059669` / `#D97706` / `#DC2626`", "Xác nhận hoàn thành, cảnh báo chờ xử lý và khóa/hủy bỏ"}
                ),
                new int[]{22, 26, 25, 27},
                10,
                true
        );
    }

    public static void writeChapter3(DocxXmlBuilder doc) throws IOException {
        doc.addHeading1("CHƯƠNG 3: CÀI ĐẶT VÀ XÂY DỰNG ỨNG DỤNG", true);

        // 3.1 Cấu trúc mã nguồn
        doc.addHeading2("3.1. Tổ chức cấu trúc mã nguồn dự án");
        doc.addParagraph("Toàn bộ mã nguồn ứng dụng được tổ chức theo cấu trúc gói chức năng rõ ràng dưới namespace `com.ute.co_study`, bao gồm **46 tệp mã nguồn Kotlin** (trong `app/src/main/java/com/ute/co_study/`), **44 tệp giao diện XML** (trong `app/src/main/res/layout/`) cùng đầy đủ tài nguyên `drawable` (VectorDrawable ngọn lửa 5 cấp, bong bóng chat, nền gradient pastel), `values` và 4 tệp kiểm thử tự động.");

        doc.addTableCaption("Cấu trúc các gói mã nguồn chính trong ứng dụng Co-Study");
        doc.addTable(
                new String[]{"Gói / Thư mục", "Số tệp", "Các lớp tiêu biểu & Vai trò"},
                Arrays.asList(
                        new String[]{"`model/`", "3", "`Role.kt` (hằng số vai trò/trạng thái), `Entities.kt` (12 bảng Room), `LearningProgress.kt` (Streak UTC+7, XP, Huy hiệu, Hoàn thiện hồ sơ)."},
                        new String[]{"`data/`", "2", "`CoStudyDao.kt` (53 phương thức `@Query` Flow & CRUD), `CoStudyDatabase.kt` (Singleton Room v4 + `MIGRATION_1_2`, `2_3` & `3_4`)."},
                        new String[]{"`repository/`", "1", "`CoStudyRepository.kt` (~2.200 dòng: nghiệp vụ RBAC, kiểm tra biên, gửi/duyệt minh chứng, nạp 30 tài khoản & 15 kỹ năng mẫu idempotent)."},
                        new String[]{"`viewmodel/`", "2", "`CoStudyViewModel.kt` (11 luồng LiveData + Coroutines IO), `CoStudyViewModelFactory.kt`."},
                        new String[]{"`utils/`", "1", "`ViewExtensions.kt` (Extension Functions, định dạng thời gian, `computeSkillMatchPercent`, `bindAvatar`, `saveAvatarToInternalStorage`, `saveSkillProofImageToInternalStorage`)."},
                        new String[]{"`ui/auth/`", "3", "`LoginActivity.kt`, `RegisterActivity.kt`, `AuthIntentKeys.kt`."},
                        new String[]{"`ui/learner/`", "12", "`LearnerActivity`, 5 Fragment tab chính, `PartnerDetailFragment`, `ChatFragment`, `EditProfileBottomSheetFragment`, `SubmitSkillProofBottomSheetFragment`, `StreakUiHelper`, `LearnerDialogs`."},
                        new String[]{"`ui/moderator/`", "12", "`ModeratorActivity`, 5 Fragment tab chính, `ReportDetailFragment`, `SkillProofDetailFragment`, `ModeratorProgressLookupFragment`, `ModeratorSettings`, `ModeratorAdapters` (2 `ListAdapter`), `ModeratorDialogs`."},
                        new String[]{"`ui/admin/`", "9", "`AdminActivity`, 5 Fragment tab chính, `AdminAccountDetailFragment`, `SkillDialogFragment`, `AdminConfigFragment`, `AdminJournalFragment`."},
                        new String[]{"`ui/adapter/`", "1", "`CourseAdapters.kt` (6 lớp `ListAdapter` + `DiffUtil`: Partner, Conversation, Card, AdminAccount, Session, ChatMessage — tổng toàn dự án 8 `ListAdapter`)."}
                ),
                new int[]{20, 10, 70},
                11
        );

        // 3.2 Ánh xạ kiến thức học phần
        doc.addHeading2("3.2. Ánh xạ kiến thức học phần Lập trình thiết bị di động đã áp dụng");
        doc.addParagraph("Dự án Co-Study vận dụng đồng bộ các chủ đề lý thuyết và thực hành cốt lõi của học phần Lập trình thiết bị di động (từ Bài 2 đến Bài 9). Do ứng dụng được định hướng chạy ngoại tuyến hoàn toàn bằng Room Database, nhóm chủ động không khai báo dư thừa thư viện mạng Retrofit 2. Bảng 8 tổng hợp chi tiết ánh xạ kiến thức áp dụng.");

        doc.addTableCaption("Ánh xạ nội dung bài giảng học phần vào cài đặt thực tế dự án Co-Study");
        doc.addTable(
                new String[]{"Chủ đề học phần", "Kỹ thuật cụ thể đã triển khai trong mã nguồn Co-Study"},
                Arrays.asList(
                        new String[]{"**Bài 2 — Kotlin & ViewBinding**", "`data class` + `copy()`, Null Safety (`?.`, `?:`), `lateinit var`, `by lazy`, Scope Functions (`apply`, `let`, `with`, `run`), Extension & Higher-Order Functions (`toast`, `visibleIf`, `trimmedText`, `showConfirmDialog`, `bindAvatar`), bật `viewBinding = true`."},
                        new String[]{"**Bài 3 — Activity & Intent**", "Khai báo 5 Activity kèm cờ `exported` và `<queries>` cho `mailto:` (Android 11+), lưu tab bằng `onSaveInstanceState`, Explicit Intent phân quyền 3 vai trò, `FLAG_ACTIVITY_NEW_TASK | CLEAR_TASK` khi đăng xuất, Implicit Intent `ACTION_SENDTO` gửi email (kiểm tra `resolveActivity`), Activity Result API (`StartActivityForResult` & `GetContent`)."},
                        new String[]{"**Bài 4 — Views & Layouts**", "`ConstraintLayout`, `CoordinatorLayout` + `AppBarLayout` cuộn ẩn, `LinearLayout` (`layout_weight`), Material 3 (`TextInputLayout`, `ExposedDropdownMenu`, `BottomSheetDialogFragment`, `LinearProgressIndicator`, `CircularProgressIndicator`, `ShapeableImageView`, `ChipGroup`, `RatingBar`), VectorDrawable đa lớp."},
                        new String[]{"**Bài 5 — Tương tác người dùng**", "Tìm kiếm tức thời (`doAfterTextChanged`), lọc gợi ý bỏ dấu tiếng Việt, lọc `ChipGroup`, kiểm tra hợp lệ dữ liệu trước khi đóng Dialog/BottomSheet, `Toast`, `AlertDialog`, `DatePickerDialog`, `TimePickerDialog`."},
                        new String[]{"**Bài 7 — Fragment & MVVM**", "`FragmentContainerView`, chỉ nạp Fragment gốc khi `savedInstanceState == null`, `setReorderingAllowed(true)`, `addToBackStack(null)`, Backing Property `_binding = null` ở `onDestroyView()`, Fragment Result API, không tạo constructor có tham số, chia sẻ ViewModel qua `activityViewModels()`."},
                        new String[]{"**Bài 8 — RecyclerView & ListAdapter**", "`RecyclerView` + `ViewHolder` (ViewBinding) + `LinearLayoutManager`, `ListAdapter` + `DiffUtil.ItemCallback` + `submitList()`, Lambda Callback, xử lý trạng thái rỗng/lỗi, FAB, tuyệt đối không lồng `RecyclerView` trong `ScrollView` dọc."},
                        new String[]{"**Bài 9 — Room Database & Lưu trữ**", "Đủ 3 trụ cột Room (`@Entity` 12 bảng có FK/Index, `@Dao` `Flow` & `suspend fun`, `@Database` Singleton + `MIGRATION_1_2`, `2_3` & `3_4`), KSP Compiler, Internal Storage (`filesDir`) lưu ảnh đại diện & ảnh minh chứng, `asLiveData(Dispatchers.IO)` & `viewModelScope.launch(Dispatchers.IO)`."}
                ),
                new int[]{28, 72},
                11
        );

        // 3.3 Cài đặt tầng dữ liệu & nghiệp vụ
        doc.addHeading2("3.3. Cài đặt tầng Dữ liệu, Nghiệp vụ và ViewModel");
        doc.addParagraph("Dưới đây là các đoạn mã nguồn cốt lõi minh họa cách nhóm tổ chức định nghĩa bảng Room có ràng buộc khóa ngoại và chỉ mục duy nhất, chuyển đổi luồng `Flow` sang `LiveData` trong `CoStudyViewModel` và cài đặt thuật toán tính chuỗi ngày học tập theo múi giờ Việt Nam (UTC+7).");

        doc.addCodeBlock("Trích đoạn 1 — Khai báo bảng Review có Khóa ngoại CASCADE & Unique Index (Entities.kt)",
                "@Entity(\n"
                        + "    tableName = \"reviews\",\n"
                        + "    foreignKeys = [\n"
                        + "        ForeignKey(entity = StudySession::class, parentColumns = [\"id\"],\n"
                        + "            childColumns = [\"session_id\"], onDelete = ForeignKey.CASCADE),\n"
                        + "        ForeignKey(entity = Account::class, parentColumns = [\"id\"],\n"
                        + "            childColumns = [\"author_id\"], onDelete = ForeignKey.CASCADE)\n"
                        + "    ],\n"
                        + "    indices = [Index(\"session_id\"), Index(\"author_id\"),\n"
                        + "               Index(value = [\"session_id\", \"author_id\"], unique = true)]\n"
                        + ")\n"
                        + "data class Review(\n"
                        + "    @PrimaryKey(autoGenerate = true) val id: Long = 0,\n"
                        + "    @ColumnInfo(name = \"session_id\") val sessionId: Long,\n"
                        + "    @ColumnInfo(name = \"author_id\") val authorId: Long,\n"
                        + "    @ColumnInfo(name = \"stars\") val stars: Int,\n"
                        + "    @ColumnInfo(name = \"comment\") val comment: String\n"
                        + ")");

        doc.addCodeBlock("Trích đoạn 2 — Luồng dữ liệu một chiều LiveData & Coroutines IO (CoStudyViewModel.kt)",
                "class CoStudyViewModel(private val repository: CoStudyRepository) : ViewModel() {\n"
                        + "    val allAccounts: LiveData<List<Account>> = repository.allAccounts.asLiveData(Dispatchers.IO)\n"
                        + "    val allSessions: LiveData<List<StudySession>> = repository.allSessions.asLiveData(Dispatchers.IO)\n"
                        + "    val allReports: LiveData<List<Report>> = repository.allReports.asLiveData(Dispatchers.IO)\n"
                        + "    // ... tổng cộng 11 luồng LiveData phản ứng từ Room Flow (SSOT)\n\n"
                        + "    private fun runAction(successMessage: String, block: suspend () -> Unit) {\n"
                        + "        viewModelScope.launch(Dispatchers.IO) {\n"
                        + "            try {\n"
                        + "                block()\n"
                        + "                if (successMessage.isNotEmpty()) _notice.postValue(successMessage)\n"
                        + "            } catch (e: Exception) {\n"
                        + "                _notice.postValue(formatError(e))\n"
                        + "            }\n"
                        + "        }\n"
                        + "    }\n"
                        + "}");

        doc.addCodeBlock("Trích đoạn 3 — Thuật toán gộp trùng ngày theo UTC+7 & tính Streak (LearningProgress.kt)",
                "private fun toVietnamDayNumber(timestamp: Long): Long =\n"
                        + "    (timestamp + 7 * 3_600_000L) / 86_400_000L\n\n"
                        + "val today = toVietnamDayNumber(now)\n"
                        + "val studyDays = completed\n"
                        + "    .map { toVietnamDayNumber(it.startAt + it.minutes * 60_000L) }\n"
                        + "    .filter { it <= today }\n"
                        + "    .distinct()\n"
                        + "    .sorted()\n"
                        + "// Duyệt tính longestStreak và duyệt ngược từ today/today-1 tính currentStreak");

        // 3.4 Phân hệ Xác thực
        doc.addHeading2("3.4. Xây dựng phân hệ Xác thực và Phân quyền");
        doc.addParagraph("Màn hình `LoginActivity` sử dụng biểu mẫu Material 3 (`TextInputLayout`) có nhãn nổi, nút ẩn/hiện mật khẩu và báo lỗi trực tiếp trên từng trường nhập liệu. Ngay khi khởi động, Activity gọi `viewModel.ensureSampleCatalogData()` để nạp idempotent kho 30 tài khoản mẫu vào Room. Để thuận tiện trình diễn và kiểm thử phân quyền, màn Đăng nhập tích hợp `RadioGroup` chọn nhanh 4 tài khoản tiêu biểu (`anh@costudy.local`, `binh@costudy.local`, `mod@costudy.local`, `admin@costudy.local` dùng mật khẩu `123456`). Khi xác thực thành công, hàm `routeByRole()` điều hướng bằng Explicit Intent kèm `EXTRA_USER_ID` vào đúng Host Activity theo vai trò; ngược lại nếu tài khoản đang khóa (`tuan@costudy.local`), hệ thống chặn đăng nhập và hiển thị thông báo rõ ràng.");
        doc.addParagraph("Màn hình `RegisterActivity` được mở bằng **Activity Result API (`StartActivityForResult`)**, kiểm tra hợp lệ họ tên, email (`EMAIL_REGEX`), mật khẩu tối thiểu 6 ký tự và tạo tài khoản mới với vai trò mặc định `LEARNER`. Khi đăng ký thành công, email mới được trả về `LoginActivity` và tự động điền sẵn vào ô email.");

        doc.addMobileScreenGrid(
                new File[]{figma("01_Nguoi_dung/U01_Dang_nhap.png"), figma("01_Nguoi_dung/U02_Dang_ky.png")},
                new String[]{"(a) Màn hình Đăng nhập (LoginActivity)", "(b) Màn hình Đăng ký Học viên (RegisterActivity)"},
                9.2,
                "Giao diện phân hệ Xác thực — Đăng nhập phân quyền và Đăng ký tài khoản Học viên (Figma tham chiếu)",
                true
        );
        doc.addNoteBox("Cập nhật trên bản cài đặt Android thực tế:",
                "So với thiết kế Figma tham chiếu ở Hình 6, màn hình LoginActivity trên bản cài đặt Android đã bổ sung thêm cụm RadioGroup chọn nhanh 4 tài khoản mẫu theo vai trò (Học viên Anh, Học viên Bình, Kiểm duyệt viên, Quản trị viên) cùng kiểm tra trạng thái khóa tài khoản trong Room để thuận tiện trình diễn ngoại tuyến.");

        // 3.5 Phân hệ Học viên
        doc.addHeading2("3.5. Xây dựng phân hệ Học viên (`LearnerActivity` — 5 Tab)");
        doc.addParagraph("`LearnerActivity` sử dụng tông màu xanh ngọc chủ đạo (`#0F766E`), tổ chức 5 tab chính phía đáy gồm: **Trang chủ**, **Ghép cặp**, **Tin nhắn**, **Lịch học** và **Cá nhân**. Toàn bộ thanh lọc/tìm kiếm ở các tab danh sách đều bọc trong `CoordinatorLayout` + `AppBarLayout` với cờ `scroll|enterAlways` để tự thu gọn khi người dùng cuộn xuống.");

        doc.addHeading3("3.5.1. Trang chủ, Chuỗi học tập 5 cấp lửa và Ghép cặp bạn học");
        doc.addParagraph("**Tab Trang chủ (`LearnerHomeFragment`)** hiển thị hàng lời chào gọn gàng kèm nút *Tìm bạn học* nhanh, nổi bật ở trung tâm là **Thẻ Chuỗi học tập 7 ngày (`T2–CN`)** sử dụng `StreakUiHelper` để đổi màu nền gradient và kích thước ngọn lửa qua 5 cấp nhiệt độ (tài khoản mẫu `anh@costudy.local` có sẵn chuỗi 4 ngày hiển thị ngọn lửa đỏ rực cấp 2), theo sau là thẻ gợi ý bạn học có `% phù hợp` cao nhất và buổi học sắp tới gần nhất.");
        doc.addParagraph("**Tab Ghép cặp (`PartnerListFragment` & `PartnerDetailFragment`)** cho phép tìm kiếm tức thời theo tên/kỹ năng (`doAfterTextChanged`), lọc nhanh theo dải `ChipGroup` (*Tất cả*, *Lời mời & Kết nối*, 15 kỹ năng). Mỗi thẻ bạn học hiển thị ảnh đại diện tròn, danh sách chip kỹ năng *Chia sẻ* / *Muốn học*, chỉ số `% phù hợp` và điểm sao trung bình. Khi chạm vào bạn học, ứng dụng mở `PartnerDetailFragment` thông qua **Fragment Result API**, cho phép gửi/chấp nhận/từ chối kết nối, mở email bằng **Implicit Intent (`ACTION_SENDTO`)** hoặc gửi báo cáo vi phạm.");

        doc.addMobileScreenGrid(
                new File[]{
                        figma("01_Nguoi_dung/U06_Trang_chu_nguoi_dung.png"),
                        figma("01_Nguoi_dung/U07_Kham_pha_ban_hoc.png"),
                        figma("01_Nguoi_dung/U09_Ho_so_Minh_Anh.png")
                },
                new String[]{"(a) Trang chủ & Chuỗi học tập", "(b) Khám phá & Lọc bạn học", "(c) Chi tiết bạn học & Kết nối"},
                8.4,
                "Giao diện Học viên — Trang chủ, Khám phá ghép cặp và Chi tiết hồ sơ bạn học (Figma tham chiếu)",
                true
        );
        doc.addNoteBox("Cập nhật trên bản cài đặt Android thực tế (Tab Trang chủ & Ghép cặp):",
                "Trên bản cài đặt Android thực tế, LearnerHomeFragment bổ sung Thẻ Chuỗi học tập 7 ngày nổi bật tiến hóa 5 cấp ngọn lửa theo nhiệt độ màu, còn PartnerListFragment tích hợp thanh tìm kiếm và dải chip tự cuộn ẩn (CoordinatorLayout + AppBarLayout) giúp tối ưu không gian danh sách.");

        doc.addHeading3("3.5.2. Nhắn tin 1–1, Lịch học Timeline và Đánh giá buổi học");
        doc.addParagraph("**Tab Tin nhắn (`ChatListFragment` & `ChatFragment`)** chỉ cho phép trao đổi giữa các cặp đã kết nối `ACCEPTED`. Màn danh sách hội thoại có thanh tìm kiếm tự cuộn ẩn, hiển thị tin nhắn gần nhất và mốc thời gian. Khi mở `ChatFragment`, `LearnerActivity.syncTopAndBottomChrome()` tự động ẩn thanh tab đáy để tối ưu toàn bộ chiều cao hiển thị bong bóng trò chuyện trái/phải và khung soạn tin nhắn.");
        doc.addParagraph("**Tab Lịch học (`SessionListFragment`)** trang bị thanh điều hướng tháng gọn 1 dòng kèm nút **Thu gọn / Lịch tuần**; dải 7 ngày (`T2–CN`) căn đều có chấm đánh dấu ngày có lịch và tự cuộn ẩn khi lướt danh sách; bộ lọc chuyển giữa *Sắp tới* và *Đã hoàn thành*. Học viên đề xuất buổi học qua `DatePickerDialog` + `TimePickerDialog`, bạn học xác nhận, hoàn thành sau giờ kết thúc và chấm điểm `1–5` sao kèm nhận xét qua `RatingBar`.");

        doc.addMobileScreenGrid(
                new File[]{
                        figma("01_Nguoi_dung/Chat_01_Tin_nhan.png"),
                        figma("01_Nguoi_dung/Chat_02_Tro_chuyen_Minh_Anh.png"),
                        figma("01_Nguoi_dung/U18_Bao_cao_vi_pham.png")
                },
                new String[]{"(a) Danh sách tin nhắn", "(b) Màn hình trò chuyện 1–1", "(c) Gửi báo cáo vi phạm"},
                9.5,
                "Giao diện Học viên — Danh sách hội thoại, Trò chuyện 1–1 và Báo cáo vi phạm (Figma tham chiếu)"
        );

        doc.addMobileScreenGrid(
                new File[]{
                        figma("01_Nguoi_dung/U13_Lich_hoc_cua_toi.png"),
                        figma("01_Nguoi_dung/Chat_03_De_xuat_lich_hoc.png"),
                        figma("01_Nguoi_dung/Chat_09_Danh_gia_ban_hoc.png")
                },
                new String[]{"(a) Lịch học theo tuần/Timeline", "(b) Đề xuất buổi học mới", "(c) Đánh giá bạn học 1–5 sao"},
                9.5,
                "Giao diện Học viên — Quản lý lịch học, Đề xuất lịch và Đánh giá sau buổi học (Figma tham chiếu)"
        );

        doc.addHeading3("3.5.3. Hồ sơ Pastel Hero, Lưu ảnh nội bộ và ComboBox kỹ năng");
        doc.addParagraph("**Tab Cá nhân (`LearnerProfileFragment`, `EditProfileBottomSheetFragment` & `SubmitSkillProofBottomSheetFragment`)** là điểm nhấn thẩm mỹ của ứng dụng: phần đầu dùng nền Hero pastel bo cong (`#CBEFEA → #E9FAF7`) kèm hai nút tròn nổi (chỉnh sửa hồ sơ, đăng xuất) và avatar trung tâm chạm đổi ảnh ngay bằng `ActivityResultContracts.GetContent()` rồi lưu vào `filesDir/avatar_user_{id}.jpg`. Bên dưới là thẻ nổi **Cấp độ (`Lv. X`) & thanh tiến trình XP**, **Thẻ Chuỗi học tập 5 cấp lửa**, thẻ vòng tròn **Hoàn thiện hồ sơ (`%`) & Kỹ năng trao đổi**, thẻ **Minh chứng kỹ năng chia sẻ** (hiển thị đầy đủ trạng thái *Chờ duyệt / Đã duyệt / Đã từ chối*, phản hồi từ Kiểm duyệt viên và nút gửi lại), lưới thống kê Bento 1 + 2 và lưới 2 cột **4 Huy hiệu thành tích**.");
        doc.addParagraph("Khi mở **BottomSheet chỉnh sửa hồ sơ**, kỹ năng muốn học được chọn tự do qua **ComboBox (`ExposedDropdownMenu`)** bỏ dấu tiếng Việt (`SkillSuggestionAdapter`) kèm chip gỡ nhanh; còn khi muốn thêm **kỹ năng chia sẻ mới**, học viên mở **`SubmitSkillProofBottomSheetFragment`** để chọn kỹ năng, nhập mô tả bằng chứng, tùy chọn tải ảnh minh chứng lưu vào `filesDir` và gửi sang hàng đợi chờ Kiểm duyệt viên xác nhận.");

        doc.addMobileScreenGrid(
                new File[]{figma("01_Nguoi_dung/U15_Ho_so_ca_nhan.png"), figma("01_Nguoi_dung/U16_Chinh_sua_ho_so.png")},
                new String[]{"(a) Hồ sơ cá nhân & Thống kê", "(b) Chỉnh sửa hồ sơ & Kỹ năng"},
                9.0,
                "Giao diện Học viên — Hồ sơ cá nhân và Chỉnh sửa hồ sơ/kỹ năng (Figma tham chiếu)",
                true
        );
        doc.addNoteBox("Cập nhật trên bản cài đặt Android thực tế (Tab Cá nhân):",
                "So với nguyên mẫu Figma ở Hình 10, phiên bản cài đặt thực tế (LearnerProfileFragment & EditProfileBottomSheetFragment) đã được nâng cấp toàn diện với nền Pastel Hero bo cong, thẻ Cấp độ XP, lưới Bento 1+2, 4 huy hiệu ngọn lửa tiến hóa và BottomSheet chọn kỹ năng bằng ComboBox bỏ dấu tiếng Việt kèm Chip gỡ nhanh.");

        // 3.6 Phân hệ Kiểm duyệt viên
        doc.addHeading2("3.6. Xây dựng phân hệ Kiểm duyệt viên (`ModeratorActivity` — 5 Tab)");
        doc.addParagraph("`ModeratorActivity` sử dụng màu hổ phách đặc trưng (`#B45309`) cùng huy hiệu số lượng thông báo chưa đọc ngay trên thanh tiêu đề. Năm tab nghiệp vụ gồm: **Tổng quan**, **Báo cáo**, **Minh chứng**, **Thông báo** và **Hồ sơ**, đảm bảo Kiểm duyệt viên nắm bắt tức thì các hồ sơ cần xử lý ưu tiên.");
        doc.addBullet("**Tổng quan & Hàng đợi báo cáo (`ModeratorHomeFragment`, `ModerationListFragment`, `ReportDetailFragment`):** Hiển thị 3 thẻ KPI tự cuộn ẩn, ô tìm kiếm, dải chip lọc trạng thái và phân trang. Màn chi tiết báo cáo hiển thị rõ người gửi, đối tượng bị báo cáo, phân loại, bằng chứng đính kèm và dòng thời gian **Lịch sử xử lý đa bước (`ReportHistory`)**. Kiểm duyệt viên có thể tiếp nhận (`IN_REVIEW`), yêu cầu User bổ sung (`NEED_INFO`), chọn biện pháp xử lý (`WARNING`, `HIDE_CONTENT`, `WARNING_AND_HIDE`), bác bỏ (`DISMISSED`) hoặc chuyển cấp lên Quản trị viên (`ESCALATED`). Khi Quản trị viên trả về trạng thái `ADMIN_NEED_INFO`, hệ thống khóa quyền tự đóng và chỉ cho phép Kiểm duyệt viên bổ sung hồ sơ rồi chuyển lại Admin.");
        doc.addBullet("**Duyệt minh chứng kỹ năng (`ModeratorSkillProofListFragment`, `SkillProofDetailFragment`):** Danh sách hồ sơ minh chứng phân trang lọc theo trạng thái (`Chờ duyệt`, `Đã duyệt`, `Đã từ chối`), hiển thị và phóng to ảnh minh chứng do học viên đính kèm từ `filesDir`. Khi phê duyệt (`APPROVED`), `CoStudyRepository.reviewSkillProof()` tự động kiểm tra và nối tên kỹ năng vào cột `share_skills` của học viên tương ứng.");
        doc.addBullet("**Tra cứu buổi học & huy hiệu (`ModeratorProgressLookupFragment`):** Công cụ hỗ trợ Kiểm duyệt viên chọn bất kỳ học viên nào để đối chiếu toàn bộ buổi học `COMPLETED`, kiểm tra các buổi trùng ngày theo UTC+7, chuỗi hiện tại/dài nhất và giải thích lý do mở khóa hoặc chưa mở khóa từng huy hiệu.");
        doc.addBullet("**Thông báo & Hồ sơ (`ModeratorNotificationsFragment`, `ModeratorProfileFragment`, `ModeratorSettings`):** Hỗ trợ lọc thông báo chưa đọc, chạm mở thẳng đối tượng đích (Báo cáo / Minh chứng / Tra cứu tiến độ), đánh dấu đã đọc tất cả và công tắc `SwitchMaterial` lưu bằng `SharedPreferences` để bật/tắt hộp thoại xác nhận trước khi xử lý.");

        doc.addMobileScreenGrid(
                new File[]{
                        figma("02_Kiem_duyet_vien/M01_Tong_quan_kiem_duyet.png"),
                        figma("02_Kiem_duyet_vien/M02_Danh_sach_bao_cao.png"),
                        figma("02_Kiem_duyet_vien/M03_Chi_tiet_bao_cao_001.png")
                },
                new String[]{"(a) Tổng quan Kiểm duyệt", "(b) Danh sách báo cáo vi phạm", "(c) Chi tiết báo cáo & Bằng chứng"},
                9.5,
                "Giao diện Kiểm duyệt viên — Tổng quan KPI, Hàng đợi báo cáo và Chi tiết hồ sơ (Figma tham chiếu)"
        );

        doc.addMobileScreenGrid(
                new File[]{
                        figma("02_Kiem_duyet_vien/M10_Phuong_an_xu_ly.png"),
                        figma("02_Kiem_duyet_vien/M13_Chuyen_Admin.png"),
                        figma("02_Kiem_duyet_vien/M17_Thong_bao_kiem_duyet.png")
                },
                new String[]{"(a) Chọn phương án xử lý", "(b) Chuyển cấp Quản trị viên", "(c) Thông báo kiểm duyệt"},
                9.5,
                "Giao diện Kiểm duyệt viên — Phương án xử lý, Chuyển cấp Admin và Thông báo (Figma tham chiếu)"
        );

        doc.addPlaceholderBox(
                "[KHUNG CHỜ BỔ SUNG ẢNH CHỤP THỰC TẾ — 2 MÀN HÌNH MỞ RỘNG CỦA KIỂM DUYỆT VIÊN]",
                "Chèn ảnh chụp từ máy ảo cho 2 màn hình xây dựng mới trên app (không có trong bộ Figma ban đầu):\n"
                        + "(1) Tab Minh chứng kỹ năng (ModeratorSkillProofListFragment & SkillProofDetailFragment)\n"
                        + "(2) Màn Tra cứu buổi học & Huy hiệu UTC+7 (ModeratorProgressLookupFragment)"
        );

        // 3.7 Phân hệ Quản trị viên
        doc.addHeading2("3.7. Xây dựng phân hệ Quản trị viên (`AdminActivity` — 5 Tab)");
        doc.addParagraph("`AdminActivity` cung cấp quyền kiểm soát toàn diện hệ thống thông qua 5 tab: **Tổng quan**, **Tài khoản**, **Kỹ năng**, **Báo cáo** và **Cá nhân** (tích hợp lối vào **Cấu hình hệ thống** và **Nhật ký quản trị**). Mọi thao tác làm thay đổi trạng thái hệ thống đều được tầng `CoStudyRepository` tự động ghi vết vào bảng `audit_logs` kèm tên Quản trị viên, hành động, đối tượng và lý do.");
        doc.addBullet("**Tổng quan & Quản lý tài khoản (`AdminHomeFragment`, `AdminAccountsFragment`, `AdminAccountDetailFragment`):** Hiển thị số liệu toàn hệ thống, danh sách báo cáo chuyển cấp đang chờ ưu tiên; lọc toàn bộ 30+ tài khoản theo vai trò (`LEARNER`/`MODERATOR`/`ADMIN`) và trạng thái (*Hoạt động* / *Đang khóa*); xem hồ sơ chi tiết, khóa/mở khóa tài khoản bắt buộc nhập lý do (`lock_reason`) và chuyển đổi vai trò giữa Học viên và Kiểm duyệt viên (ngăn tự khóa hoặc hạ quyền tài khoản Admin).");
        doc.addBullet("**Danh mục kỹ năng & Báo cáo chuyển cấp (`AdminSkillsFragment`, `SkillDialogFragment`, `ModerationListFragment`, `ReportDetailFragment`):** Thêm, đổi tên, xóa kỹ năng trong danh mục hệ thống (tự động đồng bộ sang ComboBox Học viên và chip lọc Ghép cặp); xử lý các báo cáo ở trạng thái `ESCALATED` với 3 lựa chọn thống nhất: *Xử lý & Khóa tài khoản vi phạm* (`resolveReportAndLock`, đồng thời ghi cả `report_history` và `audit_logs`), *Bác bỏ* hoặc *Yêu cầu Kiểm duyệt viên bổ sung hồ sơ* (`ADMIN_NEED_INFO`, tự động ghi lịch sử và phát thông báo tới Moderator).");
        doc.addBullet("**Cấu hình quy tắc hệ thống & Nhật ký quản trị (`AdminConfigFragment`, `AdminJournalFragment`, `AdminProfileFragment`):** Cho phép tùy chỉnh 8 tham số vận hành trong bảng `system_config` (kiểm tra biên chặt chẽ: hạn mức lời mời `1–100`, thời lượng tối thiểu `5–240` phút áp dụng trực tiếp khi đề xuất lịch học, hạn xác nhận `1–168` giờ, hạn xử lý báo cáo `1–720` giờ, 3 mốc streak tăng dần `1–365` ngày và số buổi mở huy hiệu bạn học áp dụng trực tiếp khi tính tiến độ) và tra cứu toàn bộ nhật ký quản trị `audit_logs` sắp xếp mới nhất trước.");

        doc.addMobileScreenGrid(
                new File[]{
                        figma("03_Admin/A01_Tong_quan_he_thong.png"),
                        figma("03_Admin/A02_Quan_ly_tai_khoan.png"),
                        figma("03_Admin/A03_Chi_tiet_tai_khoan.png")
                },
                new String[]{"(a) Tổng quan hệ thống", "(b) Quản lý 30+ tài khoản", "(c) Chi tiết tài khoản"},
                9.5,
                "Giao diện Quản trị viên — Tổng quan hệ thống và Quản lý tài khoản (Figma tham chiếu)"
        );

        doc.addMobileScreenGrid(
                new File[]{
                        figma("03_Admin/A04_Ly_do_khoa_tai_khoan.png"),
                        figma("03_Admin/A09_Phan_quyen_thanh_vien.png"),
                        figma("03_Admin/A12_Bao_cao_chuyen_cap.png")
                },
                new String[]{"(a) Khóa tài khoản kèm lý do", "(b) Phân quyền thành viên", "(c) Xử lý báo cáo chuyển cấp"},
                9.5,
                "Giao diện Quản trị viên — Khóa tài khoản, Phân quyền và Báo cáo chuyển cấp (Figma tham chiếu)"
        );

        doc.addMobileScreenGrid(
                new File[]{
                        figma("03_Admin/A16_Danh_muc_ky_nang.png"),
                        figma("03_Admin/A20_Cau_hinh_he_thong.png"),
                        figma("03_Admin/A22_Nhat_ky_quan_tri.png")
                },
                new String[]{"(a) Quản lý danh mục kỹ năng", "(b) Cấu hình quy tắc hệ thống", "(c) Nhật ký quản trị (AuditLog)"},
                9.5,
                "Giao diện Quản trị viên — Danh mục kỹ năng, Cấu hình SystemConfig và Nhật ký AuditLog (Figma tham chiếu)"
        );
    }
}
