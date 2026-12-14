import java.util.*;

/**
 * Chương 4 (Kiểm thử & Đánh giá kết quả), Kết luận & Hướng phát triển, Tài liệu tham khảo và Phụ lục.
 */
public class ReportCh4AndBack {

    public static void writeChapter4AndBackMatter(DocxXmlBuilder doc) {
        // ==================== CHƯƠNG 4 ====================
        doc.addHeading1("CHƯƠNG 4: KIỂM THỬ VÀ ĐÁNH GIÁ KẾT QUẢ", true);

        doc.addHeading2("4.1. Chiến lược và môi trường kiểm thử");
        doc.addParagraph("Nhằm đảm bảo ứng dụng Co-Study vận hành ổn định, đúng quy tắc nghiệp vụ phân quyền và bảo toàn dữ liệu trên Room SQLite, nhóm xây dựng chiến lược kiểm thử 3 lớp kết hợp giữa kiểm thử tự động và kiểm thử thủ công theo vai trò:");
        doc.addBullet("**Lớp 1 — Kiểm thử đơn vị (Local Unit Test — JUnit 4):** Kiểm chứng các hàm thuật toán thuần độc lập với Android Framework (tính chuỗi UTC+7, gộp buổi trùng ngày, bỏ qua buổi tương lai/đã hủy, ánh xạ nhãn trạng thái và biện pháp kiểm duyệt) chạy trực tiếp trên JVM qua lệnh `.\\gradlew.bat :app:testDebugUnitTest`.");
        doc.addBullet("**Lớp 2 — Kiểm thử tích hợp CSDL Room (Instrumented Test — AndroidJUnit4 + Room In-Memory):** Kiểm chứng toàn diện tương tác giữa `CoStudyRepository`, `CoStudyDao` và SQLite trong bộ nhớ (`Room.inMemoryDatabaseBuilder`) cho các kịch bản xác thực, ràng buộc khóa ngoại/Unique Index, vòng đời buổi học, chuyển cấp báo cáo đa bước và duyệt minh chứng kỹ năng qua lệnh `.\\gradlew.bat :app:connectedDebugAndroidTest`.");
        doc.addBullet("**Lớp 3 — Kiểm thử thủ công đầu cuối (Manual End-to-End Testing):** Kiểm thử toàn bộ giao diện, luồng chuyển màn hình, xoay màn hình, chọn ảnh bộ nhớ trong và cuộn ẩn bộ lọc trên máy ảo/thiết bị Android với kho dữ liệu mẫu 30 tài khoản.");

        doc.addHeading2("4.2. Kết quả kiểm thử tự động");
        doc.addHeading3("4.2.1. Kết quả chạy thực tế Unit Tests (JVM — JUnit 4)");
        doc.addParagraph("Kết quả thực thi lệnh biên dịch và kiểm thử `.\\gradlew.bat :app:testDebugUnitTest --rerun-tasks --console=plain` đạt trạng thái **BUILD SUCCESSFUL** với **6/6 ca kiểm thử ĐẠT (`100% PASS`, `0` thất bại, `0` lỗi, `0` bỏ qua)** như tổng hợp tại Bảng 9.");

        doc.addTableCaption("Kết quả thực thi bộ kiểm thử đơn vị (Unit Tests) của dự án Co-Study");
        doc.addTable(
                new String[]{"STT", "Lớp kiểm thử", "Tên ca kiểm thử", "Mục tiêu xác minh", "Thời gian", "Kết quả"},
                Arrays.asList(
                        new String[]{"1", "`LearningProgressTest`", "`duplicateDayDoesNotIncreaseStreak`", "2 buổi hoàn thành cùng 1 ngày không làm tăng chuỗi quá 1 ngày/ngày; vẫn cộng tổng số buổi (= 4) và mở huy hiệu `Chuỗi 3 ngày`.", "0.001s", "**PASS**"},
                        new String[]{"2", "`LearningProgressTest`", "`missingDayBreaksCurrentStreakButKeepsLongest`", "Bỏ trống ngày học khiến `currentStreak` về 0 nhưng vẫn bảo toàn kỷ lục `longestStreak = 3`.", "0.101s", "**PASS**"},
                        new String[]{"3", "`LearningProgressTest`", "`unrelatedAndCanceledSessionsDoNotCount`", "Buổi học của người khác hoặc trạng thái `CANCELED` không được tính vào tiến độ và chuỗi.", "0.011s", "**PASS**"},
                        new String[]{"4", "`LearningProgressTest`", "`customSystemConfigMilestonesAreApplied`", "Áp dụng linh hoạt mốc chuỗi và số buổi cùng bạn tùy chỉnh từ bảng cấu hình `SystemConfig`.", "0.005s", "**PASS**"},
                        new String[]{"5", "`ModeratorLogicTest`", "`moderationStatusAndActionLabelsAreMapped`", "Ánh xạ chính xác nhãn tiếng Việt cho trạng thái báo cáo (`NEED_INFO`, `ADMIN_NEED_INFO`), biện pháp xử lý và trạng thái minh chứng.", "0.011s", "**PASS**"},
                        new String[]{"6", "`ModeratorLogicTest`", "`futureCompletedSessionIsIgnoredInStreakLookup`", "Buổi học có thời gian ở tương lai bị loại khỏi phép tính chuỗi ngày hiện tại trong công cụ tra cứu của Kiểm duyệt viên.", "<0.001s", "**PASS**"}
                ),
                new int[]{6, 22, 27, 27, 9, 9},
                10
        );

        doc.addHeading3("4.2.2. Bộ kiểm thử tích hợp Room Database (Android Instrumented Tests)");
        doc.addParagraph("Bảng 10 liệt kê 11 ca kiểm thử tích hợp CSDL Room (`RoomWorkflowTest.kt` và `ModeratorRoomTest.kt`) sử dụng `Room.inMemoryDatabaseBuilder` nhằm xác minh ràng buộc RBAC và toàn vẹn dữ liệu ở tầng `CoStudyRepository` + `CoStudyDao`.");

        doc.addTableCaption("Danh mục 11 ca kiểm thử tích hợp Room Database (Android Instrumented Tests)");
        doc.addTable(
                new String[]{"STT", "Lớp kiểm thử", "Tên ca kiểm thử", "Kịch bản và ràng buộc xác minh trên Room SQLite"},
                Arrays.asList(
                        new String[]{"1", "`RoomWorkflowTest`", "`roleBasedLoginReturnsCorrectRoles`", "Đăng nhập 3 tài khoản `anh`, `mod`, `admin` trả về đúng vai trò `LEARNER`, `MODERATOR`, `ADMIN`."},
                        new String[]{"2", "`RoomWorkflowTest`", "`connectionAndChatAreEnforcedAndShared`", "Chặn gửi tin nhắn khi chưa kết nối `ACCEPTED`; chặn người gửi tự chấp nhận lời mời; cho phép chat 2 chiều sau khi đối tác chấp nhận."},
                        new String[]{"3", "`RoomWorkflowTest`", "`adminPermissionsBlockAndSkillCrudWork`", "Chặn Học viên gọi `addSkill()`; chặn đăng ký trùng email (`SQLiteConstraintException`); Admin khóa/mở khóa tài khoản và CRUD kỹ năng thành công."},
                        new String[]{"4", "`RoomWorkflowTest`", "`studySessionLifecycleAndUniqueReview`", "Chặn người đề xuất tự xác nhận lịch; chặn hoàn thành trước giờ kết thúc; chỉ cho đánh giá sau `COMPLETED` và chặn đánh giá trùng nhờ Unique Index `(session_id, author_id)`."},
                        new String[]{"5", "`RoomWorkflowTest`", "`reportEscalationOnlyAdminCanResolve`", "Chặn Học viên tự xử lý báo cáo; sau khi Mod chuyển `ESCALATED`, chặn Mod tự đóng, chỉ cho phép Admin xử lý `RESOLVED`."},
                        new String[]{"6", "`RoomWorkflowTest`", "`adminCannotLockAnotherAdminAndResolveAndLockWritesHistory`", "Chặn Admin khóa tài khoản Admin khác; xác minh `proposeSession` áp dụng `SystemConfig.minStudyMinutes` và `resolveReportAndLock` ghi đầy đủ bản ghi vào `report_history`."},
                        new String[]{"7", "`ModeratorRoomTest`", "`reportNeedInfoAndMultiStepHistoryPreserved`", "Xử lý đa bước `IN_REVIEW → NEED_INFO → RESOLVED (WARNING_AND_HIDE)` lưu đủ 3 bản ghi bất biến trong `report_history`."},
                        new String[]{"8", "`ModeratorRoomTest`", "`escalateReturnByAdminAndResubmitFlow`", "Luồng khép kín `ESCALATED → ADMIN_NEED_INFO` (phát thông báo chưa đọc) → chặn Mod tự đóng → Mod bổ sung gửi lại `ESCALATED` → Admin đóng `RESOLVED`."},
                        new String[]{"9", "`ModeratorRoomTest`", "`skillProofApproveUpdatesLearnerShareSkillsAndRejectWorks`", "Duyệt minh chứng `APPROVED` tự động cộng kỹ năng vào `accounts.share_skills`; chặn duyệt lại hồ sơ đã xử lý; kiểm thử từ chối `REJECTED`."},
                        new String[]{"10", "`ModeratorRoomTest`", "`notificationsMarkReadAndMarkAllRead`", "Kiểm chứng đánh dấu đã đọc 1 thông báo (giảm số chưa đọc đi 1) và đánh dấu đọc toàn bộ (số chưa đọc về 0)."},
                        new String[]{"11", "`ModeratorRoomTest`", "`learnerSubmitSkillProofRequiresApprovalAndSyncsToModerator`", "Chặn Học viên chèn thẳng kỹ năng chia sẻ mới khi sửa hồ sơ; gửi minh chứng kèm đường dẫn ảnh tạo bản ghi `PENDING` + thông báo Mod; chặn nộp trùng và tự động cộng vào `share_skills` sau khi Mod duyệt."}
                ),
                new int[]{6, 21, 30, 43},
                10
        );

        // 4.3 Kiểm thử thủ công
        doc.addHeading2("4.3. Kịch bản và kết quả kiểm thử thủ công theo 3 vai trò");
        doc.addParagraph("Bên cạnh kiểm thử tự động, nhóm thực hiện kiểm thử thủ công đầy đủ 15 kịch bản sử dụng (`TC01–TC15`) bao phủ toàn bộ 5 Activity và 15 tab giao diện như trình bày tại Bảng 11.");

        doc.addTableCaption("Bảng tổng hợp 15 kịch bản kiểm thử thủ công đầu cuối trên ứng dụng Co-Study");
        doc.addTable(
                new String[]{"Mã", "Phân hệ", "Kịch bản kiểm thử", "Kết quả mong đợi & Xác nhận", "Trạng thái"},
                Arrays.asList(
                        new String[]{"TC01", "Xác thực", "Chọn nhanh 4 tài khoản mẫu trên `LoginActivity` và đăng nhập từng vai trò.", "Điều hướng chính xác vào `LearnerActivity`, `ModeratorActivity`, `AdminActivity` với màu chủ đề tương ứng.", "**Đạt**"},
                        new String[]{"TC02", "Xác thực", "Đăng nhập tài khoản bị khóa `tuan@costudy.local` (`123456`).", "Từ chối đăng nhập, hiển thị thông báo tài khoản đã bị Quản trị viên khóa.", "**Đạt**"},
                        new String[]{"TC03", "Xác thực", "Đăng ký tài khoản mới qua `RegisterActivity` với email hợp lệ và mật khẩu >= 6 ký tự.", "Tạo tài khoản `LEARNER` mới trong Room, quay về `LoginActivity` tự điền sẵn email vừa đăng ký.", "**Đạt**"},
                        new String[]{"TC04", "Học viên", "Đăng nhập `anh@costudy.local`, kiểm tra Thẻ Chuỗi học tập 7 ngày ở Trang chủ & Cá nhân.", "Hiển thị chuỗi 4 ngày, ngọn lửa đỏ rực cấp 2, đánh dấu đủ các ngày đã học trong tuần `T2–CN`.", "**Đạt**"},
                        new String[]{"TC05", "Học viên", "Mở `EditProfileBottomSheetFragment` chọn kỹ năng muốn học (`tieng anh`), sau đó gửi minh chứng thêm kỹ năng chia sẻ kèm ảnh qua `SubmitSkillProofBottomSheetFragment`.", "ComboBox gợi ý không dấu chính xác; minh chứng mới hiển thị trạng thái `Chờ duyệt` kèm ảnh thu nhỏ ở Tab Cá nhân và phát thông báo tới Kiểm duyệt viên.", "**Đạt**"},
                        new String[]{"TC06", "Học viên", "Chạm ảnh đại diện ở Tab Cá nhân chọn ảnh từ thư viện, sau đó tắt hẳn app mở lại.", "Ảnh lưu bền vững trong `filesDir/avatar_user_{id}.jpg`, hiển thị tròn chuẩn xác sau khi khởi động lại.", "**Đạt**"},
                        new String[]{"TC07", "Học viên", "Tìm kiếm, lọc theo chip ở Tab Ghép cặp; cuộn danh sách xuống dưới; gửi lời mời cho `binh@costudy.local`.", "Khối tìm kiếm/chip tự cuộn ẩn mượt; gửi lời mời tạo trạng thái `Đang chờ xác nhận`; nút gửi Email mở ứng dụng Mail.", "**Đạt**"},
                        new String[]{"TC08", "Học viên", "Đăng nhập `binh@costudy.local`, chấp nhận lời mời của Anh, nhắn tin 1–1 và đề xuất lịch học.", "Thanh tab đáy tự ẩn trong `ChatFragment`; tin nhắn đồng bộ 2 chiều; lịch học mới xuất hiện ở mục Sắp tới.", "**Đạt**"},
                        new String[]{"TC09", "Học viên", "Thu gọn lịch tuần ở Tab Lịch học; xác nhận, hoàn thành buổi học quá giờ và đánh giá 5 sao.", "Dải lịch thu gọn gọn gàng; sau `COMPLETED` cho phép đánh giá 1 lần duy nhất và cập nhật điểm trung bình.", "**Đạt**"},
                        new String[]{"TC10", "Kiểm duyệt", "Đăng nhập `mod@costudy.local`, kiểm tra 3 KPI Tổng quan, lọc và phân trang hàng đợi báo cáo.", "Hiển thị đúng số liệu KPI, tìm kiếm/lọc 7 trạng thái phản hồi tức thì, phân trang hoạt động ổn định.", "**Đạt**"},
                        new String[]{"TC11", "Kiểm duyệt", "Mở chi tiết báo cáo, thực hiện `NEED_INFO`, xử lý `WARNING_AND_HIDE` và chuyển cấp `ESCALATED`.", "Cập nhật trạng thái thành công, ghi nhận đầy đủ mốc lịch sử trong `ReportHistory`.", "**Đạt**"},
                        new String[]{"TC12", "Kiểm duyệt", "Duyệt 1 hồ sơ minh chứng kỹ năng ở Tab Minh chứng và kiểm tra lại hồ sơ Học viên.", "Chuyển trạng thái `Đã duyệt`, tự động thêm tên kỹ năng vào `share_skills` của học viên.", "**Đạt**"},
                        new String[]{"TC13", "Kiểm duyệt", "Mở công cụ Tra cứu buổi học & huy hiệu cho `dung@costudy.local` (có 2 buổi trùng ngày).", "Hiển thị rõ giải thích quy tắc gộp trùng ngày theo UTC+7 và đúng số ngày chuỗi.", "**Đạt**"},
                        new String[]{"TC14", "Quản trị", "Đăng nhập `admin@costudy.local`, khóa tài khoản có lý do, đổi vai trò Học viên ↔ Mod và CRUD kỹ năng.", "Lưu lý do khóa, chặn tài khoản vừa khóa đăng nhập, danh mục kỹ năng đồng bộ tức thì sang màn Học viên.", "**Đạt**"},
                        new String[]{"TC15", "Quản trị", "Xử lý báo cáo chuyển cấp, cập nhật `SystemConfig` và mở Tab Nhật ký quản trị (`AuditLog`).", "Cấu hình kiểm tra biên hợp lệ, mọi thao tác quản trị xuất hiện đầy đủ trong danh sách Nhật ký.", "**Đạt**"}
                ),
                new int[]{7, 11, 35, 39, 8},
                10
        );

        // 4.4 Đánh giá tổng thể
        doc.addHeading2("4.4. Đánh giá tổng thể sản phẩm");
        doc.addHeading3("4.4.1. Những ưu điểm và kết quả đạt được");
        doc.addBullet("**Hoàn thiện trọn vẹn 3 phân hệ khép kín (15 Tab):** Đáp ứng toàn bộ chu trình từ tìm bạn – ghép cặp – nhắn tin – lên lịch – tích lũy chuỗi/huy hiệu của Học viên đến kiểm duyệt đa bước của Kiểm duyệt viên và giám sát/cấu hình của Quản trị viên.");
        doc.addBullet("**Kiến trúc sạch và tuân thủ chuẩn hiện đại Android:** Áp dụng đồng bộ MVVM + UDF + Room Database (`12` bảng, `Migration 1→2→3→4`, KSP) + ViewBinding + `ListAdapter/DiffUtil` + Fragment Result API + Activity Result API; không xuất hiện lỗi truy vấn trên Main Thread hay rò rỉ `ViewBinding`.");
        doc.addBullet("**Trải nghiệm người dùng (UI/UX) đầu tư kỹ lưỡng:** Hệ thống màu sắc phân biệt 3 vai trò rõ ràng, thẻ Chuỗi học tập 5 cấp tiến hóa ngọn lửa sinh động, hồ sơ Pastel Hero & lưới Bento hiện đại, ComboBox tìm kỹ năng không dấu tiếng Việt thân thiện và tối ưu không gian hiển thị bằng `CoordinatorLayout + AppBarLayout` tự cuộn ẩn.");
        doc.addBullet("**Độ tin cậy và khả năng trình diễn cao:** Dữ liệu mẫu 30 tài khoản & 15 kỹ năng nạp idempotent cho phép trải nghiệm ngay không cần cài đặt máy chủ; đạt 100% kết quả vượt qua trên bộ Unit Test và có đầy đủ Instrumented Room Tests.");

        doc.addHeading3("4.4.2. Một số hạn chế còn tồn tại");
        doc.addBullet("**Phạm vi dữ liệu cục bộ trên một thiết bị:** Vì chạy hoàn toàn ngoại tuyến bằng SQLite/Room, hai sinh viên sử dụng hai điện thoại khác nhau hiện chưa thể đồng bộ tin nhắn hay lời mời theo thời gian thực qua Internet.");
        doc.addBullet("**Chưa tích hợp thông báo đẩy (Push Notification) & nhắc lịch nền:** Các nhắc nhở buổi học sắp tới hoặc báo cáo mới hiện chỉ hiển thị khi mở ứng dụng, chưa sử dụng `WorkManager` / `AlarmManager` hay Firebase Cloud Messaging (FCM).");
        doc.addBullet("**Bảo mật mật khẩu ở mức dữ liệu học tập cục bộ:** Tài khoản mẫu cục bộ đang lưu chuỗi mật khẩu thuần phục vụ kiểm thử nhanh; khi triển khai thực tế cần bổ sung băm mật khẩu (BCrypt/PBKDF2) hoặc xác thực qua Firebase Auth / OAuth 2.0.");

        // ==================== KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN ====================
        doc.addHeading1("KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN", true);

        doc.addHeading2("1. Kết luận");
        doc.addParagraph("Sau quá trình nghiên cứu, phân tích, thiết kế và lập trình nghiêm túc, nhóm đã hoàn thành xây dựng ứng dụng di động **Co-Study — Ứng dụng Ghép cặp Học tập cho Sinh viên trên nền tảng Android** đúng mục tiêu và tiến độ học phần Lập trình thiết bị di động.");
        doc.addParagraph("Sản phẩm không chỉ giải quyết bài toán thực tiễn giúp sinh viên tìm bạn đồng hành trao đổi kỹ năng và duy trì kỷ luật học tập, mà còn minh chứng rõ nét việc áp dụng tổng hợp các kiến thức trọng tâm của môn học: Kotlin hiện đại, Material Design 3, Activity/Intent, Fragment, RecyclerView/ListAdapter, kiến trúc MVVM + UDF và lưu trữ bền vững Room Database + Internal Storage. Quá trình làm việc nhóm qua Figma, Trello và GitHub Pull Request cũng giúp các thành viên rèn luyện tác phong phát triển phần mềm chuyên nghiệp.");

        doc.addHeading2("2. Hướng phát triển trong tương lai");
        doc.addParagraph("Để đưa Co-Study tiến gần hơn tới một sản phẩm triển khai thực tế cho sinh viên toàn Trường Đại học Sư phạm Kỹ thuật – Đại học Đà Nẵng, nhóm đề xuất các hướng mở rộng tiếp theo:");
        doc.addBullet("**Đồng bộ dữ liệu đám mây & Trò chuyện thời gian thực:** Tích hợp dịch vụ Backend (REST API qua Retrofit 2 hoặc Firebase Firestore / Authentication) kết hợp chiến lược *Offline-first Sync* dùng Room làm bộ đệm cục bộ.");
        doc.addBullet("**Nhắc lịch tự động & Thông báo đẩy:** Triển khai `WorkManager` / `AlarmManager` nhắc trước buổi học 15 phút và tích hợp Firebase Cloud Messaging (FCM) thông báo tức thì khi có lời mời kết nối, tin nhắn mới hoặc quyết định kiểm duyệt.");
        doc.addBullet("**Nâng cao thuật toán gợi ý bạn học & Học nhóm đa người:** Mở rộng mô hình ghép cặp từ 1–1 sang nhóm học tập 3–5 sinh viên; bổ sung trọng số khung giờ rảnh, ngành học và lịch sử đánh giá sao vào thuật toán gợi ý.");
        doc.addBullet("**Mở rộng trải nghiệm người dùng:** Hỗ trợ chế độ giao diện tối (*Dark Mode*), đa ngôn ngữ (Tiếng Việt / Tiếng Anh), đính kèm tệp tài liệu PDF trong phòng chat và nâng cấp dần các màn hình phức tạp sang **Jetpack Compose**.");

        // ==================== TÀI LIỆU THAM KHẢO ====================
        doc.addHeading1("TÀI LIỆU THAM KHẢO", true);

        doc.addReferenceItem("[1]", "Khoa Công nghệ Số – Trường Đại học Sư phạm Kỹ thuật – Đại học Đà Nẵng, *Bài giảng và Tài liệu thực hành học phần Lập trình thiết bị di động (Bài 1 – Bài 9)*, Đà Nẵng, 2026–2027.");
        doc.addReferenceItem("[2]", "Google Android Developers, *Guide to App Architecture (MVVM & Unidirectional Data Flow)*, truy cập tại: https://developer.android.com/topic/architecture");
        doc.addReferenceItem("[3]", "Google Android Developers, *Save data in a local database using Room (Entities, DAOs, Migrations)*, truy cập tại: https://developer.android.com/training/data-storage/room");
        doc.addReferenceItem("[4]", "Google Android Developers, *Kotlin Coroutines and Flow on Android*, truy cập tại: https://developer.android.com/kotlin/coroutines");
        doc.addReferenceItem("[5]", "Google Android Developers, *View Binding, Fragments & Fragment Result API*, truy cập tại: https://developer.android.com/guide/fragments/communicate");
        doc.addReferenceItem("[6]", "Google Android Developers, *Create dynamic lists with RecyclerView, ListAdapter & DiffUtil*, truy cập tại: https://developer.android.com/develop/ui/views/layout/recyclerview");
        doc.addReferenceItem("[7]", "Google Android Developers, *Getting a result from an activity (Activity Result API)*, truy cập tại: https://developer.android.com/training/basics/intents/result");
        doc.addReferenceItem("[8]", "Google Material Design, *Material Design 3 Components for Android (MDC-Android 1.14)*, truy cập tại: https://m3.material.io/");
        doc.addReferenceItem("[9]", "JetBrains, *Kotlin Programming Language Official Documentation (Kotlin 2.x)*, truy cập tại: https://kotlinlang.org/docs/home.html");
        doc.addReferenceItem("[10]", "Google Android Developers, *Kotlin Symbol Processing (KSP) API*, truy cập tại: https://kotlinlang.org/docs/ksp-overview.html");
        doc.addReferenceItem("[11]", "Google Android Developers, *App-specific storage (Internal Storage — filesDir)*, truy cập tại: https://developer.android.com/training/data-storage/app-specific");
        doc.addReferenceItem("[12]", "Google Android Developers, *Test your Room database & Local Unit Tests with JUnit 4*, truy cập tại: https://developer.android.com/training/data-storage/room/testing-db");

        // ==================== PHỤ LỤC ====================
        doc.addHeading1("PHỤ LỤC", true);

        doc.addHeading2("Phụ lục A: Danh sách tài khoản mẫu kiểm thử cục bộ & Hướng dẫn chạy ứng dụng");
        doc.addParagraph("Ứng dụng Co-Study tự động nạp kho dữ liệu mẫu gồm **30 tài khoản cục bộ** (`@costudy.local`) và **15 kỹ năng** ngay lần khởi chạy đầu tiên. Toàn bộ tài khoản mẫu sử dụng chung mật khẩu **`123456`** phục vụ trình diễn và kiểm thử ngoại tuyến trên thiết bị.");

        doc.addTableCaption("Danh sách các tài khoản mẫu tiêu biểu nạp sẵn trong Room costudy_database.db");
        doc.addTable(
                new String[]{"STT", "Email đăng nhập", "Mật khẩu", "Vai trò", "Trạng thái & Ghi chú trình diễn"},
                Arrays.asList(
                        new String[]{"1", "`anh@costudy.local`", "`123456`", "`LEARNER`", "Hoạt động — Huỳnh Ngọc Anh, có sẵn chuỗi học tập 4 ngày liên tiếp (ngọn lửa đỏ cấp 2) và lịch sử đánh giá."},
                        new String[]{"2", "`binh@costudy.local`", "`123456`", "`LEARNER`", "Hoạt động — Dùng kiểm thử ghép cặp, chấp nhận lời mời, chat 1–1 và đặt lịch với tài khoản Anh."},
                        new String[]{"3", "`chi@costudy.local`, `dung@costudy.local`, `hanh@costudy.local`", "`123456`", "`LEARNER`", "Hoạt động — Dữ liệu gắn kết với báo cáo kiểm duyệt, 2 buổi học trùng ngày (Dũng) và minh chứng kỹ năng."},
                        new String[]{"4", "20 tài khoản Học viên khác (`khoa`, `linh`, `minh`, `ngoc`, `phuc`, `quynh`, `son`, `thao`, `trung`, `uyen`, `vy`, `dat`, `giang`, `hieu`, `khanh`, `lan`, `nam`, `oanh`, `phong`, `trang`)", "`123456`", "`LEARNER`", "Hoạt động — Phục vụ tìm kiếm, lọc theo 15 kỹ năng và kiểm thử quản lý danh sách tài khoản lớn."},
                        new String[]{"5", "`tuan@costudy.local`", "`123456`", "`LEARNER`", "**Đang bị khóa** (`blocked = true`) — Dùng kiểm thử chặn đăng nhập tài khoản vi phạm và mở khóa bởi Admin."},
                        new String[]{"6", "`mod@costudy.local`, `mod2@costudy.local`", "`123456`", "`MODERATOR`", "Hoạt động — Bùi Tá Lanh (`mod`) và Lê Thảo Nguyên (`mod2`), mở giao diện `ModeratorActivity` 5 tab."},
                        new String[]{"7", "`admin@costudy.local`, `admin2@costudy.local`", "`123456`", "`ADMIN`", "Hoạt động — Phạm Quản Trị Viên (`admin`) và Đặng Thái Nguyên (`admin2`), mở giao diện `AdminActivity` 5 tab."}
                ),
                new int[]{7, 28, 10, 14, 41},
                10
        );

        doc.addParagraph("**Hướng dẫn biên dịch và chạy nhanh ứng dụng:**");
        doc.addBullet("Bước 1: Mở thư mục dự án `Co-Study` bằng **Android Studio** (hỗ trợ AGP `9.3.3` / Gradle `9.5.0`), chờ quá trình *Gradle Sync* hoàn tất.");
        doc.addBullet("Bước 2: Chọn module `app` và nhấn **Run** trên máy ảo AVD hoặc điện thoại Android thật (Android 7.0 / API 24 trở lên).");
        doc.addBullet("Bước 3: Để chạy biên dịch APK Debug và bộ kiểm thử tự động từ dòng lệnh Windows PowerShell:");
        doc.addCodeBlock("Lệnh biên dịch APK và chạy kiểm thử tự động",
                "# Biên dịch APK Debug và chạy toàn bộ Unit Tests (JUnit 4)\n"
                        + ".\\gradlew.bat :app:assembleDebug :app:testDebugUnitTest\n\n"
                        + "# Chạy bộ kiểm thử tích hợp Room trên máy ảo / thiết bị Android đã kết nối\n"
                        + ".\\gradlew.bat :app:connectedDebugAndroidTest");

        doc.addHeading2("Phụ lục B: Liên kết tài nguyên trực tuyến của dự án");
        doc.addTableCaption("Danh mục liên kết mã nguồn, thiết kế và quản lý dự án Co-Study");
        doc.addTable(
                new String[]{"STT", "Tài nguyên dự án", "Đường dẫn truy cập"},
                Arrays.asList(
                        new String[]{"1", "Kho mã nguồn GitHub (`Co-Study`)", "https://github.com/HuynhNAnh/Co-Study"},
                        new String[]{"2", "Thiết kế giao diện & Prototype trên Figma (`82` màn hình)", "https://www.figma.com/design/iTZkd0nWiIRL7BymVElCja/Co-Study"},
                        new String[]{"3", "Bảng phân công công việc Trello (`126LTDD01 - Co-Study`)", "https://trello.com/b/pCVt8mXD"},
                        new String[]{"4", "Tài liệu tham khảo nhóm trên Google Docs", "https://docs.google.com/document/d/1Ab1jf46Tx87avLxAyYE_pUHTrtohG1Lg/edit"}
                ),
                new int[]{7, 36, 57},
                10
        );
    }
}
