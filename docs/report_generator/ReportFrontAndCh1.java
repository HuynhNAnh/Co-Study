import java.util.*;

/**
 * Phần mở đầu (Trang bìa chính, Bìa phụ, Nhận xét GVHD, Lời cảm ơn, Lời cam đoan, Phân công,
 * Mục lục, Danh mục từ viết tắt / bảng / hình), Lời mở đầu và Chương 1.
 */
public class ReportFrontAndCh1 {

    public static void writeCoverPages(DocxXmlBuilder doc) {
        // ==================== SECTION 1A: TRANG BÌA CHÍNH ====================
        doc.addCenteredLine("ĐẠI HỌC ĐÀ NẴNG", 14, true, false, "0F4C81", 8, 2);
        doc.addCenteredLine("TRƯỜNG ĐẠI HỌC SƯ PHẠM KỸ THUẬT", 14, true, false, "0F4C81", 0, 2);
        doc.addCenteredLine("KHOA CÔNG NGHỆ SỐ", 14, true, false, "0F4C81", 0, 4);
        doc.addCoverDivider();

        doc.addEmptyLine(20);
        doc.addPlaceholderBox(
                "[VỊ TRÍ CHÈN LOGO TRƯỜNG ĐH SƯ PHẠM KỸ THUẬT – ĐH ĐÀ NẴNG]",
                "Gợi ý: Xóa hộp nét đứt này và chèn ảnh Logo chính thức của UTE (chiều cao ~3.0 cm, căn giữa)."
        );
        doc.addEmptyLine(16);

        doc.addCenteredLine("BÁO CÁO KẾT THÚC HỌC PHẦN", 22, true, false, "0F4C81", 10, 6);
        doc.addCenteredLine("HỌC PHẦN: LẬP TRÌNH THIẾT BỊ DI ĐỘNG", 15, true, false, "0F766E", 0, 16);

        doc.addCenteredLine("ĐỀ TÀI:", 14, true, false, "000000", 8, 6);
        doc.addCenteredLine("XÂY DỰNG ỨNG DỤNG DI ĐỘNG GHÉP CẶP HỌC TẬP", 16, true, false, "000000", 2, 4);
        doc.addCenteredLine("CHO SINH VIÊN (CO-STUDY) TRÊN NỀN TẢNG ANDROID", 16, true, false, "000000", 0, 18);

        doc.addEmptyLine(24);

        List<String[]> coverMeta = Arrays.asList(
                new String[]{"**Giảng viên hướng dẫn:**", "[[Điền học vị, họ tên GVHD]]"},
                new String[]{"**Lớp học phần:**", "126LTDD01"},
                new String[]{"**Sinh viên thực hiện:**", "1. **Huỳnh Ngọc Anh** — MSSV: [[Điền MSSV]]"},
                new String[]{"", "2. **Bùi Tá Lanh** — MSSV: [[Điền MSSV]]"},
                new String[]{"", "3. **Đặng Thái Nguyên** — MSSV: [[Điền MSSV]]"},
                new String[]{"**Lớp sinh hoạt:**", "[[Điền lớp sinh hoạt]]"}
        );
        doc.addBorderlessKeyValueTable(coverMeta, 36, 13, 680);

        doc.addEmptyLine(36);
        doc.addEmptyLine(36);
        doc.addCenteredLine("Đà Nẵng, tháng 12 năm 2026", 13, true, true, "000000", 12, 0);

        doc.endMainCoverSection();

        // ==================== SECTION 1B: TRANG BÌA PHỤ ====================
        doc.addCenteredLine("ĐẠI HỌC ĐÀ NẴNG", 14, true, false, "000000", 8, 2);
        doc.addCenteredLine("TRƯỜNG ĐẠI HỌC SƯ PHẠM KỸ THUẬT", 14, true, false, "000000", 0, 2);
        doc.addCenteredLine("KHOA CÔNG NGHỆ SỐ", 14, true, false, "000000", 0, 4);
        doc.addCoverDivider();

        doc.addEmptyLine(36);
        doc.addCenteredLine("BÁO CÁO KẾT THÚC HỌC PHẦN", 20, true, false, "000000", 16, 6);
        doc.addCenteredLine("HỌC PHẦN: LẬP TRÌNH THIẾT BỊ DI ĐỘNG", 14, true, false, "000000", 0, 18);

        doc.addCenteredLine("ĐỀ TÀI:", 14, true, false, "000000", 10, 6);
        doc.addCenteredLine("XÂY DỰNG ỨNG DỤNG DI ĐỘNG GHÉP CẶP HỌC TẬP", 15, true, false, "000000", 2, 4);
        doc.addCenteredLine("CHO SINH VIÊN (CO-STUDY) TRÊN NỀN TẢNG ANDROID", 15, true, false, "000000", 0, 20);

        doc.addEmptyLine(30);
        List<String[]> subMeta = Arrays.asList(
                new String[]{"**Giảng viên hướng dẫn:**", "[[Điền học vị, họ tên GVHD]]"},
                new String[]{"**Mã lớp học phần:**", "126LTDD01"},
                new String[]{"**Nhóm thực hiện:**", "Nhóm dự án Co-Study (03 sinh viên)"},
                new String[]{"**Thành viên 1 (Nhóm trưởng):**", "Huỳnh Ngọc Anh — MSSV: [[Điền MSSV]]"},
                new String[]{"**Thành viên 2:**", "Bùi Tá Lanh — MSSV: [[Điền MSSV]]"},
                new String[]{"**Thành viên 3:**", "Đặng Thái Nguyên — MSSV: [[Điền MSSV]]"},
                new String[]{"**Kho lưu trữ mã nguồn:**", "https://github.com/HuynhNAnh/Co-Study"}
        );
        doc.addBorderlessKeyValueTable(subMeta, 42, 13, 520);

        doc.addEmptyLine(36);
        doc.addEmptyLine(36);
        doc.addCenteredLine("Đà Nẵng, tháng 12 năm 2026", 13, false, true, "000000", 20, 0);

        doc.endSubCoverSection();
    }

    public static void writeFrontMatter(DocxXmlBuilder doc) {
        // ==================== SECTION 2: PHẦN ĐẦU (LA MÃ i, ii, iii...) ====================

        // 1. Phiếu nhận xét của GVHD
        doc.addFrontMatterTitle("NHẬN XÉT CỦA GIẢNG VIÊN HƯỚNG DẪN", false, false);
        doc.addParagraphNoIndent("...........................................................................................................................................", "left");
        doc.addParagraphNoIndent("...........................................................................................................................................", "left");
        doc.addParagraphNoIndent("...........................................................................................................................................", "left");
        doc.addParagraphNoIndent("...........................................................................................................................................", "left");
        doc.addParagraphNoIndent("...........................................................................................................................................", "left");
        doc.addParagraphNoIndent("...........................................................................................................................................", "left");
        doc.addParagraphNoIndent("...........................................................................................................................................", "left");
        doc.addParagraphNoIndent("...........................................................................................................................................", "left");
        doc.addEmptyLine(16);

        doc.addTable(
                new String[]{"STT", "Họ và tên sinh viên", "MSSV", "Điểm quá trình", "Điểm báo cáo"},
                Arrays.asList(
                        new String[]{"1", "Huỳnh Ngọc Anh", "[[Điền MSSV]]", "", ""},
                        new String[]{"2", "Bùi Tá Lanh", "[[Điền MSSV]]", "", ""},
                        new String[]{"3", "Đặng Thái Nguyên", "[[Điền MSSV]]", "", ""}
                ),
                new int[]{8, 34, 20, 19, 19},
                12
        );

        doc.addEmptyLine(16);
        doc.addBorderlessKeyValueTable(Arrays.asList(
                new String[]{"", "Đà Nẵng, ngày ...... tháng ...... năm 2026"},
                new String[]{"", "**GIẢNG VIÊN HƯỚNG DẪN**"},
                new String[]{"", "(Ký và ghi rõ họ tên)"}
        ), 48, 13, 0);

        // 2. Lời cảm ơn & Lời cam đoan
        doc.addFrontMatterTitle("LỜI CẢM ƠN", true, true);
        doc.addParagraph("Trong suốt quá trình học tập học phần **Lập trình thiết bị di động** tại Khoa Công nghệ Số – Trường Đại học Sư phạm Kỹ thuật – Đại học Đà Nẵng và thực hiện đề tài **\"Xây dựng ứng dụng di động ghép cặp học tập cho sinh viên (Co-Study) trên nền tảng Android\"**, nhóm chúng em đã tiếp thu được nhiều kiến thức nền tảng và kinh nghiệm phát triển phần mềm thực tiễn hết sức quý báu.");
        doc.addParagraph("Trước hết, nhóm chúng em xin gửi lời cảm ơn chân thành và sâu sắc nhất tới [[Điền học vị, họ tên GVHD]] – Giảng viên phụ trách học phần, người đã tận tình truyền đạt kiến thức chuyên môn về lập trình Android Kotlin, kiến trúc MVVM, Room Database cũng như luôn định hướng, góp ý kịp thời giúp nhóm hoàn thiện sản phẩm và báo cáo đúng tiến độ.");
        doc.addParagraph("Nhóm cũng xin cảm ơn quý Thầy, Cô Khoa Công nghệ Số – Trường Đại học Sư phạm Kỹ thuật – Đại học Đà Nẵng đã tạo điều kiện cơ sở vật chất, giáo trình và môi trường học thuật thuận lợi trong suốt quá trình học tập. Cảm ơn các bạn trong lớp học phần `126LTDD01` đã trao đổi, góp ý trải nghiệm giao diện và hỗ trợ kiểm thử ứng dụng.");
        doc.addParagraph("Mặc dù nhóm đã nỗ lực nghiên cứu, thiết kế và hoàn thiện sản phẩm một cách nghiêm túc nhất, song do thời gian và kinh nghiệm thực tế còn hạn chế, báo cáo và ứng dụng khó tránh khỏi những thiếu sót nhất định. Nhóm rất mong nhận được những ý kiến đóng góp quý báu từ quý Thầy, Cô để tiếp tục nâng cao chất lượng ứng dụng trong tương lai.");
        doc.addParagraphNoIndent("Xin chân thành cảm ơn!", "right");

        // Đặt Lời cam đoan sang 1 trang riêng gọn đẹp và đưa vào Mục lục (trang iii) để số trang liên tục
        doc.addFrontMatterTitle("LỜI CAM ĐOAN", true, true);
        doc.addParagraph("Nhóm sinh viên thực hiện gồm **Huỳnh Ngọc Anh**, **Bùi Tá Lanh** và **Đặng Thái Nguyên** xin cam đoan rằng toàn bộ nội dung báo cáo và mã nguồn ứng dụng di động **Co-Study** là kết quả nghiên cứu, thiết kế và lập trình trực tiếp của các thành viên trong nhóm dưới sự hướng dẫn của Giảng viên bộ môn.");
        doc.addParagraph("Các tài liệu lý thuyết, thư viện Android Jetpack và công cụ tham khảo đều được trích dẫn đầy đủ, rõ ràng trong mục Tài liệu tham khảo. Nhóm hoàn toàn chịu trách nhiệm trước Khoa Công nghệ Số và Nhà trường về tính trung thực của đề tài.");
        doc.addEmptyLine(14);
        doc.addBorderlessKeyValueTable(Arrays.asList(
                new String[]{"", "Đà Nẵng, tháng 12 năm 2026"},
                new String[]{"", "**Đại diện nhóm thực hiện**"},
                new String[]{"", "Huỳnh Ngọc Anh"}
        ), 52, 13, 0);

        // 3. Bảng phân công công việc nhóm
        doc.addFrontMatterTitle("PHÂN CÔNG NHIỆM VỤ THÀNH VIÊN", true, true);
        doc.addParagraph("Để đảm bảo tiến độ và tính độc lập trong quá trình phát triển, nhóm áp dụng quy trình làm việc cộng tác qua bảng **Trello** (`126LTDD01 - Co-Study`), thiết kế giao diện thống nhất trên **Figma** và quản lý mã nguồn phân nhánh trên **GitHub** (`HNgAnh`, `Lanh`, `ThaiNguyen`) với quy trình Pull Request hợp nhất vào nhánh `main`. Phân công chi tiết từng thành viên được trình bày tại Bảng 1 dưới đây.");

        doc.addTableCaption("Phân công công việc và mức độ đóng góp của các thành viên nhóm Co-Study");
        doc.addTable(
                new String[]{"STT", "Thành viên & MSSV", "Vai trò & Nhánh Git", "Nhiệm vụ và đóng góp chính", "Tỷ lệ"},
                Arrays.asList(
                        new String[]{
                                "1",
                                "**Huỳnh Ngọc Anh**\nMSSV: [[Điền MSSV]]",
                                "Nhóm trưởng · Học viên (`LEARNER`)\nNhánh: `HNgAnh`",
                                "• Lập kế hoạch, điều phối Trello và hợp nhất kiến trúc MVVM + Room Database.\n"
                                        + "• Xây dựng phân hệ Xác thực (`LoginActivity`, `RegisterActivity`) & toàn bộ 5 tab Học viên (`LearnerActivity`).\n"
                                        + "• Thiết kế hệ thống Chuỗi học tập 5 cấp tiến hóa ngọn lửa (`StreakUiHelper`), Cấp độ XP, hồ sơ Pastel Hero, ComboBox chọn kỹ năng bỏ dấu tiếng Việt.\n"
                                        + "• Xây dựng kho dữ liệu mẫu 30 tài khoản, 15 kỹ năng và tối ưu tự cuộn ẩn bộ lọc toàn ứng dụng.",
                                "[[34%]]"
                        },
                        new String[]{
                                "2",
                                "**Bùi Tá Lanh**\nMSSV: [[Điền MSSV]]",
                                "Kiểm duyệt viên (`MODERATOR`)\nNhánh: `Lanh`",
                                "• Xây dựng trọn bộ 5 tab Kiểm duyệt viên (`ModeratorActivity`).\n"
                                        + "• Triển khai hàng đợi báo cáo phân trang, chi tiết bằng chứng & lịch sử xử lý đa bước (`ReportHistory`), quy trình yêu cầu bổ sung và chuyển cấp Admin.\n"
                                        + "• Xây dựng luồng duyệt minh chứng kỹ năng (`SkillProof`) tự động cập nhật hồ sơ, màn Tra cứu buổi học/huy hiệu UTC+7, Thông báo & Cài đặt kiểm duyệt.\n"
                                        + "• Viết bộ kiểm thử `ModeratorLogicTest` và `ModeratorRoomTest`.",
                                "[[33%]]"
                        },
                        new String[]{
                                "3",
                                "**Đặng Thái Nguyên**\nMSSV: [[Điền MSSV]]",
                                "Quản trị viên (`ADMIN`)\nNhánh: `ThaiNguyen`",
                                "• Xây dựng trọn bộ 5 tab Quản trị viên (`AdminActivity`).\n"
                                        + "• Triển khai màn Tổng quan hệ thống, Quản lý 30 tài khoản kèm chi tiết, khóa/mở khóa có lý do và phân quyền Học viên ↔ Kiểm duyệt viên.\n"
                                        + "• Xây dựng CRUD danh mục kỹ năng (`SkillDialogFragment`), xử lý báo cáo chuyển cấp/trả về Kiểm duyệt.\n"
                                        + "• Cài đặt cấu hình quy tắc hệ thống (`SystemConfig`), Nhật ký quản trị (`AuditLog`) và `MIGRATION_2_3`.",
                                "[[33%]]"
                        }
                ),
                new int[]{7, 20, 18, 46, 9},
                11
        );

        // 4. Mục lục tự động
        doc.addFrontMatterTitle("MỤC LỤC", false, true);
        doc.addTocField();

        // 5. Danh mục ký hiệu và chữ viết tắt
        doc.addFrontMatterTitle("DANH MỤC CÁC KÝ HIỆU VÀ CHỮ VIẾT TẮT", true, true);
        doc.addTableCaption("Danh mục các thuật ngữ và chữ viết tắt sử dụng trong báo cáo");
        doc.addTable(
                new String[]{"STT", "Viết tắt", "Thuật ngữ tiếng Anh", "Nghĩa tiếng Việt / Giải thích"},
                Arrays.asList(
                        new String[]{"1", "AGP", "Android Gradle Plugin", "Trình cắm Gradle xây dựng ứng dụng Android"},
                        new String[]{"2", "APK", "Android Package Kit", "Tệp đóng gói cài đặt ứng dụng trên hệ điều hành Android"},
                        new String[]{"3", "CRUD", "Create, Read, Update, Delete", "Bốn thao tác cơ bản: Thêm, Đọc, Cập nhật, Xóa dữ liệu"},
                        new String[]{"4", "CSDL", "Database", "Cơ sở dữ liệu"},
                        new String[]{"5", "DAO", "Data Access Object", "Đối tượng truy cập dữ liệu (tầng giao tiếp Room SQLite)"},
                        new String[]{"6", "DiffUtil", "Difference Utility", "Tiện ích tính khác biệt danh sách tối ưu cho RecyclerView"},
                        new String[]{"7", "ERD", "Entity Relationship Diagram", "Sơ đồ quan hệ thực thể cơ sở dữ liệu"},
                        new String[]{"8", "FAB", "Floating Action Button", "Nút hành động nổi chuẩn Material Design"},
                        new String[]{"9", "FK", "Foreign Key", "Khóa ngoại ràng buộc tham chiếu giữa các bảng"},
                        new String[]{"10", "IDE", "Integrated Development Environment", "Môi trường phát triển tích hợp (Android Studio)"},
                        new String[]{"11", "KPI", "Key Performance Indicator", "Chỉ số đo lường hiệu suất / thống kê nhanh trên bảng điều khiển"},
                        new String[]{"12", "KSP", "Kotlin Symbol Processing", "Trình xử lý chú thích biên dịch mã nguồn nhanh cho Kotlin/Room"},
                        new String[]{"13", "MVVM", "Model – View – ViewModel", "Mẫu kiến trúc tách biệt giao diện và logic trạng thái"},
                        new String[]{"14", "ORM", "Object-Relational Mapping", "Ánh xạ giữa đối tượng lập trình và bảng quan hệ SQLite"},
                        new String[]{"15", "PK", "Primary Key", "Khóa chính định danh duy nhất bản ghi trong bảng"},
                        new String[]{"16", "RBAC", "Role-Based Access Control", "Kiểm soát truy cập và phân quyền dựa trên vai trò"},
                        new String[]{"17", "SDK", "Software Development Kit", "Bộ công cụ phát triển phần mềm Android"},
                        new String[]{"18", "SSOT", "Single Source of Truth", "Nguồn chân lý duy nhất cho dữ liệu trong kiến trúc ứng dụng"},
                        new String[]{"19", "UDF", "Unidirectional Data Flow", "Luồng dữ liệu một chiều (trạng thái đi xuống, sự kiện đi lên)"},
                        new String[]{"20", "UI / UX", "User Interface / User Experience", "Giao diện người dùng và Trải nghiệm người dùng"},
                        new String[]{"21", "UTC+7", "Coordinated Universal Time +7", "Múi giờ chuẩn Việt Nam dùng chuẩn hóa mốc ngày chuỗi học tập"},
                        new String[]{"22", "XML", "Extensible Markup Language", "Ngôn ngữ đánh dấu mở rộng dùng khai báo giao diện Android"}
                ),
                new int[]{7, 13, 35, 45},
                10
        );

        // 6. Danh mục bảng biểu
        doc.addFrontMatterTitle("DANH MỤC BẢNG BIỂU", true, true);
        doc.addListOfTablesField();

        // 7. Danh mục hình ảnh
        doc.addFrontMatterTitle("DANH MỤC HÌNH ẢNH", true, true);
        doc.addListOfFiguresField();

        // Kết thúc Section 2 -> Bắt đầu Section 3 (đánh số Ả Rập từ 1)
        doc.endFrontMatterSection();
    }

    public static void writeIntroductionAndChapter1(DocxXmlBuilder doc) {
        // ==================== LỜI MỞ ĐẦU (TRANG 1) ====================
        doc.addHeading1("LỜI MỞ ĐẦU", false);

        doc.addHeading2("1. Lý do chọn đề tài");
        doc.addParagraph("Trong môi trường đại học hiện nay, tự học và học nhóm đóng vai trò quyết định đến hiệu quả tiếp thu kiến thức của sinh viên, đặc biệt ở các ngành kỹ thuật và công nghệ thông tin. Tuy nhiên, thực tế cho thấy nhiều sinh viên gặp khó khăn khi tìm kiếm bạn đồng hành có cùng mục tiêu học tập hoặc có kỹ năng bổ trợ chéo cho nhau (ví dụ: sinh viên giỏi lập trình Kotlin muốn rèn luyện Tiếng Anh giao tiếp, trong khi sinh viên giỏi Tiếng Anh lại cần hỗ trợ về Android hoặc SQL).");
        doc.addParagraph("Các kênh kết nối phổ biến hiện nay như nhóm mạng xã hội hay ứng dụng nhắn tin tổng quát thiếu cơ chế ghép cặp theo kỹ năng, không hỗ trợ quản lý lịch học theo trạng thái, khó duy trì thói quen học tập đều đặn và thiếu công cụ kiểm duyệt nội dung vi phạm. Xuất phát từ nhu cầu thực tiễn đó, nhóm lựa chọn đề tài **\"Xây dựng ứng dụng di động ghép cặp học tập cho sinh viên (Co-Study) trên nền tảng Android\"** nhằm mang lại một công cụ học tập trực quan, kỷ luật và an toàn cho cộng đồng sinh viên.");

        doc.addHeading2("2. Mục tiêu của đề tài");
        doc.addBullet("Thiết kế và xây dựng hoàn chỉnh ứng dụng di động Android bằng ngôn ngữ **Kotlin** kết hợp **XML Views (Material Design 3)** chạy mượt mà trên các thiết bị từ Android 7.0 (`minSdk 24`) đến Android mới nhất (`targetSdk 37`).");
        doc.addBullet("Áp dụng bài bản kiến trúc **MVVM + Luồng dữ liệu một chiều (UDF)** cùng **Room Database** (`costudy_database.db`, `12` bảng, hỗ trợ Migration `1→2→3→4`) vận hành hoàn toàn ngoại tuyến (*offline-first*), đảm bảo dữ liệu lưu trữ bền vững trên thiết bị.");
        doc.addBullet("Xây dựng hệ thống phân quyền 3 vai trò khép kín: **Học viên (`LEARNER`)**, **Kiểm duyệt viên (`MODERATOR`)** và **Quản trị viên (`ADMIN`)**, mỗi vai trò sở hữu giao diện Host 5 tab chuyên biệt.");
        doc.addBullet("Tích hợp các cơ chế tạo động lực học tập hiện đại: tính `% phù hợp` kỹ năng hai chiều, quản lý lịch học theo vòng đời, **Chuỗi học tập 7 ngày (Streak UTC+7) với 5 cấp tiến hóa ngọn lửa**, hệ thống cấp độ XP, 4 huy hiệu thành tích và tìm kiếm gợi ý kỹ năng không phân biệt dấu tiếng Việt.");
        doc.addBullet("Kiểm chứng chất lượng phần mềm thông qua bộ kiểm thử tự động (Unit Test + Android Room Instrumented Test) và kịch bản kiểm thử thủ công toàn diện.");

        doc.addHeading2("3. Đối tượng và phạm vi nghiên cứu");
        doc.addBullet("**Đối tượng nghiên cứu:** Quy trình kết nối trao đổi kỹ năng giữa sinh viên, kiến trúc phát triển ứng dụng Android hiện đại (Jetpack Lifecycle, Room, ViewBinding, RecyclerView ListAdapter, Coroutines/Flow) và quy trình kiểm duyệt – quản trị cộng đồng học tập.");
        doc.addBullet("**Phạm vi triển khai:** Ứng dụng chạy hoàn toàn cục bộ trên thiết bị Android sử dụng SQLite thông qua Room Persistence Library và bộ nhớ trong (`filesDir`) để lưu ảnh đại diện. Hệ thống nạp sẵn kho dữ liệu mẫu idempotent gồm **30 tài khoản** (26 Học viên, 2 Kiểm duyệt viên, 2 Quản trị viên), **15 kỹ năng** và đầy đủ dữ liệu giao dịch mẫu phục vụ trình diễn và kiểm thử ngay khi cài đặt (không phụ thuộc máy chủ REST API bên ngoài).");

        doc.addHeading2("4. Phương pháp thực hiện và bố cục báo cáo");
        doc.addParagraph("Nhóm áp dụng quy trình phát triển lặp tăng trưởng theo từng phân hệ: khảo sát yêu cầu → thiết kế giao diện nguyên mẫu trên **Figma** (`82` màn hình) → phân rã công việc trên **Trello** → thiết kế CSDL & kiến trúc MVVM chung → phát triển song song 3 phân hệ trên **GitHub** → hợp nhất mã nguồn, tối ưu UI/UX và kiểm thử tự động.");
        doc.addParagraph("Ngoài Phần mở đầu, Kết luận, Tài liệu tham khảo và Phụ lục, nội dung chính của báo cáo được tổ chức thành **04 chương**:");
        doc.addBullet("**Chương 1 — Tổng quan về đề tài và cơ sở lý thuyết:** Trình bày bài toán thực tiễn và nền tảng công nghệ Android Kotlin, XML Views, Material 3, MVVM, Coroutines/Flow và Room Database.");
        doc.addBullet("**Chương 2 — Phân tích và thiết kế hệ thống Co-Study:** Đặc tả yêu cầu, biểu đồ Use Case, kiến trúc tổng thể, lược đồ ERD 12 bảng, chiến lược Migration, thuật toán cốt lõi, máy trạng thái nghiệp vụ và bản đồ điều hướng.");
        doc.addBullet("**Chương 3 — Cài đặt và xây dựng ứng dụng:** Trình bày cấu trúc mã nguồn, bảng ánh xạ kiến thức học phần (Bài 2–9), cài đặt chi tiết các tầng kỹ thuật và giao diện thực tế của cả 3 vai trò.");
        doc.addBullet("**Chương 4 — Kiểm thử và đánh giá kết quả:** Báo cáo kết quả chạy Unit Test, Room Instrumented Test, 15 kịch bản kiểm thử thủ công và đánh giá ưu nhược điểm của ứng dụng.");

        // ==================== CHƯƠNG 1 ====================
        doc.addHeading1("CHƯƠNG 1: TỔNG QUAN VỀ ĐỀ TÀI VÀ CƠ SỞ LÝ THUYẾT", true);

        doc.addHeading2("1.1. Khảo sát thực trạng và đặt bài toán ghép cặp học tập");
        doc.addParagraph("Học tập đồng đẳng (*Peer Learning*) là phương pháp giáo dục đã được chứng minh giúp tăng khả năng ghi nhớ và duy trì kỷ luật tự học cao hơn nhiều so với việc tự học đơn độc. Khi hai sinh viên có thế mạnh kỹ năng bù trừ cho nhau cùng lên lịch ôn tập định kỳ, cả hai bên đều củng cố kiến thức nền tảng thông qua việc giảng giải lại cho bạn học và đồng thời tiếp nhận kỹ năng mới một cách thực tế.");
        doc.addParagraph("Tuy nhiên, khảo sát nhu cầu học nhóm tại môi trường đại học chỉ ra bốn rào cản phổ biến: **(1)** Sinh viên khó tìm đúng bạn có kỹ năng muốn trao đổi và trùng khung giờ rảnh; **(2)** Thiếu quy trình đề xuất – xác nhận – hoàn thành buổi học rõ ràng dẫn đến dễ quên lịch hoặc hủy đột ngột; **(3)** Thiếu cơ chế phản hồi uy tín (đánh giá sao) và động lực trực quan (chuỗi ngày học liên tiếp) để duy trì thói quen lâu dài; **(4)** Thiếu lớp kiểm duyệt và quản trị tài khoản khi phát sinh hành vi quảng cáo rác, ứng xử thiếu chuẩn mực hoặc giả mạo hồ sơ.");
        doc.addParagraph("Ứng dụng **Co-Study** được xây dựng nhằm giải quyết trọn vẹn bốn rào cản trên thông qua mô hình ghép cặp học tập khép kín với 3 vai trò phối hợp chặt chẽ: **Học viên** (tìm bạn, kết nối, nhắn tin, đặt lịch, tích lũy chuỗi lửa & đánh giá), **Kiểm duyệt viên** (xử lý báo cáo đa bước, duyệt minh chứng kỹ năng, tra cứu buổi học/huy hiệu) và **Quản trị viên** (quản lý tài khoản, danh mục kỹ năng, xử lý báo cáo chuyển cấp, cấu hình quy tắc và lưu vết nhật ký quản trị).");

        doc.addHeading2("1.2. Tổng quan nền tảng Android và ngôn ngữ lập trình Kotlin");
        doc.addParagraph("Android là hệ điều hành di động mã nguồn mở phổ biến nhất thế giới, cung cấp bộ khung phát triển ứng dụng phong phú xoay quanh các thành phần vòng đời chuẩn hóa (`Activity`, `Fragment`, `Service`, `BroadcastReceiver`, `ContentProvider`). Từ năm 2019, Google chính thức định hướng **Kotlin** là ngôn ngữ ưu tiên hàng đầu cho phát triển ứng dụng Android nhờ tính an toàn kiểu dữ liệu, cú pháp cô đọng và khả năng tương thích hoàn toàn với máy ảo JVM.");
        doc.addParagraph("Trong dự án Co-Study (sử dụng **Kotlin `2.3.20`**), các đặc trưng hiện đại của ngôn ngữ Kotlin được vận dụng triệt để nhằm giảm mã lặp và hạn chế tối đa lỗi `NullPointerException` tại thời điểm chạy:");
        doc.addBullet("**Null Safety (`?`, `?.`, `?:`, `orEmpty()`):** Kiểm soát chặt chẽ giá trị rỗng khi truy vấn CSDL hoặc đọc dữ liệu từ `Bundle`/`Intent`.");
        doc.addBullet("**Data Class & `copy()`:** Định nghĩa 12 lớp thực thể bất biến (*immutable*) trong `Entities.kt` và các mô hình tiến độ học tập (`LearningProgress`, `LearnerLevelInfo`, `WeekDayProgress`), đảm bảo cập nhật trạng thái an toàn bằng bản sao bất biến.");
        doc.addBullet("**Scope Functions (`apply`, `let`, `with`, `run`):** Khởi tạo cấu hình View, Intent và Dialog ngắn gọn, dễ đọc.");
        doc.addBullet("**Extension Functions & Higher-Order Functions:** Mở rộng tiện ích dùng chung trên `Context`, `View`, `EditText`, `String` trong `ViewExtensions.kt` (như `toast()`, `visibleIf()`, `trimmedText()`, `showConfirmDialog()`, `bindAvatar()`).");
        doc.addBullet("**Khởi tạo trì hoãn (`by lazy`, `lateinit var`):** Tối ưu thời điểm cấp phát `CoStudyDatabase`, `CoStudyRepository` và `ViewBinding`.");

        doc.addHeading2("1.3. Giao diện XML Views, ViewBinding và Material Design 3");
        doc.addParagraph("Dự án sử dụng hệ thống **Android XML Views** kết hợp bộ thư viện **Material Components for Android (`1.14.0`)** theo chuẩn **Material Design 3**. Toàn bộ tệp tài nguyên được quản lý tập trung và tách biệt rõ ràng tại thư mục `app/src/main/res/` (`strings.xml`, `colors.xml`, `dimens.xml`, `styles.xml`, `drawable/`, `layout/`), hỗ trợ bảo trì và đồng bộ phong cách thị giác xuyên suốt 3 phân hệ.");
        doc.addBullet("**ViewBinding (`buildFeatures { viewBinding = true }`):** Thay thế hoàn toàn `findViewById()`, tự sinh lớp binding tương ứng cho từng tệp XML (`ActivityLoginBinding`, `FragmentLearnerProfileBinding`...), đảm bảo an toàn kiểu (*type-safe*) và an toàn rỗng (*null-safe*). Trong mọi Fragment, nhóm áp dụng chuẩn Backing Property `_binding` và giải phóng `_binding = null` tại `onDestroyView()` để phòng ngừa rò rỉ bộ nhớ (*memory leak*).");
        doc.addBullet("**Hệ thống bố cục linh hoạt:** Kết hợp `ConstraintLayout` (làm phẳng cây phân cấp View), `CoordinatorLayout` + `AppBarLayout` (hỗ trợ tự cuộn ẩn khối tìm kiếm/lọc/KPI khi người dùng lướt danh sách), và `LinearLayout` phân bổ tỷ lệ bằng `layout_weight`.");
        doc.addBullet("**Thành phần Material 3 phong phú:** `TextInputLayout` (nhãn nổi, nút ẩn/hiện mật khẩu, báo lỗi trực tiếp), `MaterialAutoCompleteTextView` (`ExposedDropdownMenu`), `BottomSheetDialogFragment`, `MaterialCardView`, `ShapeableImageView`, `ChipGroup`, `LinearProgressIndicator`, `CircularProgressIndicator`, `RatingBar` và các biểu tượng `VectorDrawable` đa lớp sắc nét ở mọi mật độ điểm ảnh.");

        doc.addHeading2("1.4. Các thành phần cốt lõi: Activity, Intent, Fragment và RecyclerView");
        doc.addParagraph("Ứng dụng tuân thủ chặt chẽ vòng đời thành phần Android và kiến trúc đa Host Activity theo từng vai trò:");
        doc.addBullet("**Activity & Quản lý vòng đời:** Khai báo 5 Activity trong `AndroidManifest.xml` với cờ `exported` chặt chẽ (chỉ `LoginActivity` có `exported=\"true\"` làm màn khởi chạy). Các Activity lưu trạng thái tab đang chọn qua `onSaveInstanceState()` để bảo toàn giao diện khi xoay màn hình hoặc thay đổi cấu hình.");
        doc.addBullet("**Explicit Intent, Implicit Intent & Activity Result API:** Dùng **Explicit Intent** kèm `EXTRA_USER_ID` để chuyển vào đúng giao diện theo vai trò (`LearnerActivity`, `ModeratorActivity`, `AdminActivity`), và dùng cờ `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK` khi đăng xuất nhằm xóa sạch ngăn xếp Activity. Dùng **Implicit Intent** (`ACTION_SENDTO` với lược đồ `mailto:`) kết hợp khai báo `<queries>` (Package Visibility từ Android 11+) và kiểm tra `resolveActivity()` để gửi email tới bạn học. Dùng **Activity Result API** hiện đại (`StartActivityForResult` cho màn Đăng ký trả email về, `GetContent` chọn ảnh đại diện từ bộ nhớ máy).");
        doc.addBullet("**Fragment & Fragment Result API:** Mỗi Host Activity chứa một `FragmentContainerView`, chỉ khởi tạo Fragment mặc định khi `savedInstanceState == null`, luôn bật `setReorderingAllowed(true)` và quản lý điều hướng con bằng `addToBackStack(null)`. Không dùng constructor có tham số cho Fragment; dữ liệu giữa màn danh sách và màn chi tiết được truyền qua **Fragment Result API** (`setFragmentResult` / `setFragmentResultListener`) và trạng thái chung được chia sẻ qua `activityViewModels()`.");
        doc.addBullet("**RecyclerView, ListAdapter & DiffUtil:** Toàn bộ danh sách động (bạn học, cuộc trò chuyện, tin nhắn, buổi học, báo cáo, minh chứng, tài khoản, kỹ năng, nhật ký) đều triển khai bằng `RecyclerView` + `ListAdapter` + `DiffUtil.ItemCallback` + `submitList()`, tính toán chênh lệch cục bộ giúp cập nhật mượt mà và tránh tuyệt đối việc lồng `RecyclerView` trong `ScrollView` dọc.");

        doc.addHeading2("1.5. Kiến trúc MVVM, Luồng dữ liệu một chiều (UDF) và Jetpack Lifecycle");
        doc.addParagraph("Để tách biệt rạch ròi tầng hiển thị giao diện khỏi tầng xử lý nghiệp vụ và bảo toàn dữ liệu xuyên suốt các thay đổi cấu hình (như xoay màn hình), Co-Study áp dụng mẫu kiến trúc **MVVM (Model – View – ViewModel)** chuẩn khuyến nghị của Google Android kết hợp nguyên lý **Luồng dữ liệu một chiều (Unidirectional Data Flow — UDF)** và **Nguồn chân lý duy nhất (Single Source of Truth — SSOT)**:");
        doc.addBullet("**View (Activity / Fragment):** Chỉ chịu trách nhiệm hiển thị trạng thái quan sát được từ `LiveData` (`observe(viewLifecycleOwner)`) và chuyển tiếp hành động người dùng xuống `CoStudyViewModel`, hoàn toàn không truy vấn trực tiếp CSDL.");
        doc.addBullet("**ViewModel (`CoStudyViewModel` & `CoStudyViewModelFactory`):** Chuyển đổi 11 luồng phản ứng `Flow` từ Room thành `LiveData` thông qua `.asLiveData(Dispatchers.IO)` và thực thi mọi thao tác ghi bất đồng bộ trong `viewModelScope.launch(Dispatchers.IO)`, tự động hủy coroutine khi ViewModel bị dọn dẹp.");
        doc.addBullet("**Model & Repository (`CoStudyRepository`, `Entities.kt`, `LearningProgress.kt`):** Tập trung toàn bộ quy tắc nghiệp vụ, kiểm tra quyền theo vai trò (RBAC) và các hàm tính toán thuần (dễ kiểm thử bằng JUnit độc lập với Android Framework).");

        doc.addHeading2("1.6. Lưu trữ dữ liệu ngoại tuyến với Room Database, KSP và Internal Storage");
        doc.addParagraph("**Room Persistence Library** là lớp trừu tượng hóa ORM chính thức trên SQLite của Android Jetpack, giúp kiểm tra cú pháp câu lệnh SQL ngay tại thời điểm biên dịch (compile-time) và kết hợp mượt mà với Kotlin Coroutines/Flow. Trong dự án Co-Study, Room (`version 2.8.4`) được biên dịch bằng **KSP (`2.3.6`)** thay cho KAPT cũ để rút ngắn thời gian build và hỗ trợ đầy đủ 3 trụ cột:");
        doc.addBullet("**`@Entity`:** Ánh xạ 12 lớp `data class` thành 12 bảng quan hệ có đầy đủ khóa chính (`@PrimaryKey`), khóa ngoại (`@ForeignKey` với `ForeignKey.CASCADE`) và chỉ mục (`@Index`, bao gồm chỉ mục duy nhất `unique = true`).");
        doc.addBullet("**`@Dao`:** Khai báo tập hợp truy vấn đọc phản ứng trả về `Flow<List<T>>` (tự động đẩy dữ liệu mới tới UI mỗi khi bảng thay đổi) cùng các thao tác đọc/ghi `suspend fun` chạy trên luồng nền `Dispatchers.IO`.");
        doc.addBullet("**`@Database`:** Triển khai mẫu **Singleton** an toàn đa luồng (`@Volatile` + `synchronized`) cho tệp `costudy_database.db` (`version = 4`), đính kèm 3 bộ nâng cấp lược đồ tường minh `MIGRATION_1_2`, `MIGRATION_2_3` và `MIGRATION_3_4`.");
        doc.addParagraph("Bên cạnh dữ liệu có cấu trúc trong Room, các tệp nhị phân ảnh đại diện và ảnh minh chứng kỹ năng do học viên chọn từ thiết bị được sao chép bền vững vào **Bộ nhớ trong ứng dụng (`Internal Storage` — `context.filesDir`)** (`avatar_user_{id}.jpg`, `skill_proof_{id}_{ts}.jpg`), còn đường dẫn tuyệt đối được lưu ở cột `avatar_path` (`accounts`) và `attachment_path` (`skill_proofs`). Cách tiếp cận này tránh làm phình dung lượng SQLite và đảm bảo ảnh vẫn hiển thị ổn định sau khi khởi động lại ứng dụng mà không cần xin quyền đọc bộ nhớ ngoài.");

        doc.addHeading2("1.7. Công cụ và môi trường phát triển sử dụng trong dự án");
        doc.addParagraph("Bảng 3 tổng hợp đầy đủ các công cụ, phiên bản SDK và thư viện cốt lõi được khai báo trong tệp cấu hình `app/build.gradle.kts` và `gradle/libs.versions.toml` của dự án Co-Study.");

        doc.addTableCaption("Tổng hợp công nghệ, thư viện và công cụ phát triển sử dụng trong dự án Co-Study");
        doc.addTable(
                new String[]{"STT", "Thành phần / Công cụ", "Phiên bản", "Vai trò trong dự án"},
                Arrays.asList(
                        new String[]{"1", "Android Studio & Gradle", "Gradle `9.5.0` · AGP `9.3.3`", "Môi trường lập trình, biên dịch APK và chạy kiểm thử tự động"},
                        new String[]{"2", "Ngôn ngữ Kotlin & Java Target", "Kotlin `2.3.20` · Java `11`", "Ngôn ngữ lập trình chính của toàn bộ 46 tệp mã nguồn"},
                        new String[]{"3", "Android SDK", "`minSdk 24` · `compileSdk / targetSdk 37`", "Hỗ trợ thiết bị từ Android 7.0 trở lên, chuẩn API mới nhất"},
                        new String[]{"4", "Room Persistence & KSP", "Room `2.8.4` · KSP `2.3.6`", "CSDL SQLite cục bộ 12 bảng, Flow phản ứng và Migration `1→2→3→4`"},
                        new String[]{"5", "AndroidX Lifecycle", "`2.10.0` (ViewModel + LiveData KTX)", "Triển khai kiến trúc MVVM, `asLiveData()`, `viewModelScope`"},
                        new String[]{"6", "AndroidX Fragment & Activity", "Fragment `1.8.9` · Activity `1.13.0`", "Quản lý FragmentContainerView, Fragment Result API, Activity Result API"},
                        new String[]{"7", "Material Components & Layouts", "Material `1.14.0` · ConstraintLayout `2.2.2`", "Hệ thống giao diện Material 3, BottomSheet, ChipGroup, CoordinatorLayout"},
                        new String[]{"8", "RecyclerView & Core KTX", "RecyclerView `1.4.0` · Core KTX `1.19.1`", "Hiển thị danh sách hiệu năng cao với `ListAdapter` & `DiffUtil`"},
                        new String[]{"9", "Bộ khung kiểm thử", "JUnit `4.13.2` · Room Testing `2.8.4` · Espresso `3.7.0`", "Kiểm thử đơn vị thuật toán và kiểm thử tích hợp Room trên thiết bị"},
                        new String[]{"10", "Công cụ thiết kế & quản lý", "Figma · Git / GitHub · Trello", "Thiết kế 82 màn hình UI, quản lý phiên bản theo nhánh và theo dõi tiến độ"}
                ),
                new int[]{7, 27, 25, 41},
                11
        );
    }
}
