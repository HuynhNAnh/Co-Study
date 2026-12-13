import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Sinh 5 sơ đồ kỹ thuật độ phân giải cao (PNG) cho Báo cáo dự án Co-Study (UTE - ĐH Đà Nẵng).
 */
public class DiagramGenerator {

    private static final Color BG = new Color(255, 255, 255);
    private static final Color SURFACE = new Color(248, 250, 252);
    private static final Color BORDER = new Color(203, 213, 225);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(71, 85, 105);

    private static final Color TEAL = new Color(15, 118, 110);
    private static final Color TEAL_LIGHT = new Color(230, 247, 244);
    private static final Color TEAL_BORDER = new Color(153, 213, 204);

    private static final Color AMBER = new Color(180, 83, 9);
    private static final Color AMBER_LIGHT = new Color(254, 243, 199);
    private static final Color AMBER_BORDER = new Color(251, 191, 36);

    private static final Color BLUE = new Color(29, 78, 216);
    private static final Color BLUE_LIGHT = new Color(219, 234, 254);
    private static final Color BLUE_BORDER = new Color(147, 197, 253);

    private static final Color PURPLE = new Color(109, 40, 217);
    private static final Color PURPLE_LIGHT = new Color(237, 233, 254);
    private static final Color PURPLE_BORDER = new Color(196, 181, 253);

    private static final Color RED = new Color(220, 38, 38);
    private static final Color RED_LIGHT = new Color(254, 226, 226);
    private static final Color RED_BORDER = new Color(252, 165, 165);

    private static final Color GREEN = new Color(5, 150, 105);
    private static final Color GREEN_LIGHT = new Color(220, 252, 231);
    private static final Color GREEN_BORDER = new Color(134, 239, 172);

    private static final Color SLATE = new Color(51, 65, 85);

    private static final String FONT_NAME = "Segoe UI";

    public static void main(String[] args) throws Exception {
        File outDir = new File("docs/report_generator/generated_diagrams");
        if (!outDir.exists() && !outDir.mkdirs()) {
            throw new RuntimeException("Không thể tạo thư mục: " + outDir.getAbsolutePath());
        }

        generateMvvmDiagram(new File(outDir, "fig_2_1_mvvm_architecture.png"));
        generateUseCaseDiagram(new File(outDir, "fig_2_2_usecase_diagram.png"));
        generateErdDiagram(new File(outDir, "fig_2_3_erd_12_tables.png"));
        generateStateWorkflowsDiagram(new File(outDir, "fig_2_4_state_workflows.png"));
        generateNavigationDiagram(new File(outDir, "fig_2_5_navigation_map.png"));

        System.out.println("Đã sinh thành công 5 sơ đồ kỹ thuật tại: " + outDir.getAbsolutePath());
    }

    private static Graphics2D createCanvas(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(BG);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }

    private static void drawRoundBox(Graphics2D g, int x, int y, int w, int h, int arc, Color fill, Color stroke, float strokeW) {
        g.setColor(fill);
        g.fillRoundRect(x, y, w, h, arc, arc);
        g.setColor(stroke);
        g.setStroke(new BasicStroke(strokeW));
        g.drawRoundRect(x, y, w, h, arc, arc);
    }

    private static void drawCenteredText(Graphics2D g, String text, int x, int y, int w, int h, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        int tx = x + (w - fm.stringWidth(text)) / 2;
        int ty = y + (h - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, tx, ty);
    }

    private static void drawMultilineCentered(Graphics2D g, String[] lines, int x, int y, int w, int h, Font font, Color color, int lineGap) {
        g.setFont(font);
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        int totalH = lines.length * fm.getHeight() + (lines.length - 1) * lineGap;
        int startY = y + (h - totalH) / 2 + fm.getAscent();
        for (int i = 0; i < lines.length; i++) {
            int tx = x + (w - fm.stringWidth(lines[i])) / 2;
            g.drawString(lines[i], tx, startY + i * (fm.getHeight() + lineGap));
        }
    }

    private static void drawArrow(Graphics2D g, int x1, int y1, int x2, int y2, Color color, float strokeW, boolean dashed) {
        g.setColor(color);
        if (dashed) {
            g.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{8f, 6f}, 0f));
        } else {
            g.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }
        g.drawLine(x1, y1, x2, y2);

        double angle = Math.atan2(y2 - y1, x2 - x1);
        int len = 12;
        int ax1 = (int) (x2 - len * Math.cos(angle - Math.PI / 6));
        int ay1 = (int) (y2 - len * Math.sin(angle - Math.PI / 6));
        int ax2 = (int) (x2 - len * Math.cos(angle + Math.PI / 6));
        int ay2 = (int) (y2 - len * Math.sin(angle + Math.PI / 6));

        Polygon head = new Polygon(new int[]{x2, ax1, ax2}, new int[]{y2, ay1, ay2}, 3);
        g.fillPolygon(head);
    }

    private static void drawBanner(Graphics2D g, int w, String title, String subtitle) {
        drawRoundBox(g, 24, 18, w - 48, 72, 16, TEAL, TEAL, 1f);
        drawCenteredText(g, title, 24, 22, w - 48, 36, new Font(FONT_NAME, Font.BOLD, 24), Color.WHITE);
        drawCenteredText(g, subtitle, 24, 56, w - 48, 28, new Font(FONT_NAME, Font.PLAIN, 15), new Color(204, 251, 241));
    }

    // ==================== 1. SƠ ĐỒ KIẾN TRÚC MVVM + UDF + ROOM ====================
    private static void generateMvvmDiagram(File file) throws Exception {
        int W = 1800, H = 1120;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = createCanvas(img);

        drawBanner(g, W,
                "KIẾN TRÚC TỔNG THỂ MVVM + LUỒNG DỮ LIỆU MỘT CHIỀU (UDF) — ỨNG DỤNG CO-STUDY",
                "Ngoại tuyến hoàn toàn (Offline-first) trên Android Kotlin + XML Views + Room Database (version = 4)");

        // Layer 1: UI Layer
        int lx = 40, lw = W - 80;
        drawRoundBox(g, lx, 114, lw, 245, 18, SURFACE, TEAL_BORDER, 2.5f);
        drawRoundBox(g, lx + 16, 126, 480, 34, 10, TEAL, TEAL, 1f);
        drawCenteredText(g, "TẦNG GIAO DIỆN (UI LAYER — XML VIEWS & VIEWBINDING)", lx + 16, 126, 480, 34,
                new Font(FONT_NAME, Font.BOLD, 14), Color.WHITE);

        // 4 UI boxes
        int boxY = 172, boxH = 118, gap = 20;
        int boxW = (lw - 32 - 3 * gap) / 4;
        drawUiCard(g, lx + 16, boxY, boxW, boxH, SLATE, new Color(241, 245, 249),
                "Phân hệ Xác thực (ui/auth)",
                new String[]{"LoginActivity · RegisterActivity", "Explicit Intent phân quyền vai trò", "Activity Result API & Chọn nhanh mẫu"});
        drawUiCard(g, lx + 16 + (boxW + gap), boxY, boxW, boxH, TEAL, TEAL_LIGHT,
                "Học viên — LearnerActivity (5 Tab)",
                new String[]{"Trang chủ · Ghép cặp · Tin nhắn · Lịch · Cá nhân", "PartnerDetail · Chat · EditProfile · SkillProof", "StreakUiHelper (5 cấp lửa) · RatingBar"});
        drawUiCard(g, lx + 16 + 2 * (boxW + gap), boxY, boxW, boxH, AMBER, AMBER_LIGHT,
                "Kiểm duyệt — ModeratorActivity (5 Tab)",
                new String[]{"Tổng quan · Báo cáo · Minh chứng · TB · Hồ sơ", "ReportDetail · SkillProofDetail · ProgressLookup", "Phân trang · Lịch sử xử lý · Cài đặt"});
        drawUiCard(g, lx + 16 + 3 * (boxW + gap), boxY, boxW, boxH, BLUE, BLUE_LIGHT,
                "Quản trị — AdminActivity (5 Tab)",
                new String[]{"Tổng quan · Tài khoản · Kỹ năng · Báo cáo · Cá nhân", "AccountDetail · SkillDialog · AdminConfig", "AdminJournal (AuditLog) · Khóa/Phân quyền"});

        // Common UI strip
        drawRoundBox(g, lx + 16, 302, lw - 32, 42, 10, Color.WHITE, BORDER, 1.5f);
        drawCenteredText(g,
                "Thành phần dùng chung: 8 ListAdapter + DiffUtil (CourseAdapters: 6, ModeratorAdapters: 2)  |  ViewExtensions.kt  |  Fragment Result API  |  CoordinatorLayout + AppBarLayout",
                lx + 16, 302, lw - 32, 42, new Font(FONT_NAME, Font.BOLD, 13), TEXT_DARK);

        // Arrows UI <-> ViewModel
        drawArrow(g, 610, 359, 610, 425, TEAL, 3f, false);
        drawRoundBox(g, 270, 374, 325, 34, 8, TEAL_LIGHT, TEAL_BORDER, 1.2f);
        drawCenteredText(g, "Sự kiện người dùng (User Actions / Events)", 270, 374, 325, 34, new Font(FONT_NAME, Font.BOLD, 13), TEAL);

        drawArrow(g, 1190, 425, 1190, 359, PURPLE, 3f, false);
        drawRoundBox(g, 1205, 374, 385, 34, 8, PURPLE_LIGHT, PURPLE_BORDER, 1.2f);
        drawCenteredText(g, "Trạng thái quan sát: LiveData.observe(viewLifecycleOwner)", 1205, 374, 385, 34, new Font(FONT_NAME, Font.BOLD, 13), PURPLE);

        // Layer 2: ViewModel Layer
        drawRoundBox(g, lx, 428, lw, 145, 18, PURPLE_LIGHT, PURPLE_BORDER, 2.5f);
        drawRoundBox(g, lx + 16, 440, 440, 34, 10, PURPLE, PURPLE, 1f);
        drawCenteredText(g, "TẦNG QUẢN LÝ TRẠNG THÁI (VIEWMODEL LAYER)", lx + 16, 440, 440, 34,
                new Font(FONT_NAME, Font.BOLD, 14), Color.WHITE);

        int vmW = (lw - 52) / 2;
        drawRoundBox(g, lx + 16, 484, vmW, 74, 12, Color.WHITE, PURPLE_BORDER, 1.5f);
        drawMultilineCentered(g, new String[]{
                "CoStudyViewModel & CoStudyViewModelFactory (chia sẻ qua activityViewModels())",
                "11 luồng LiveData chuyển từ Room Flow bằng .asLiveData(Dispatchers.IO) — Single Source of Truth"
        }, lx + 16, 484, vmW, 74, new Font(FONT_NAME, Font.PLAIN, 14), TEXT_DARK, 6);

        drawRoundBox(g, lx + 36 + vmW, 484, vmW, 74, 12, Color.WHITE, PURPLE_BORDER, 1.5f);
        drawMultilineCentered(g, new String[]{
                "Điều phối bất đồng bộ với viewModelScope.launch(Dispatchers.IO)",
                "Quản lý currentUserId, loggedInAccount, registeredEmail, thông báo phản hồi (notice) & bắt SQLiteConstraintException"
        }, lx + 36 + vmW, 484, vmW, 74, new Font(FONT_NAME, Font.PLAIN, 14), TEXT_DARK, 6);

        // Arrows ViewModel <-> Repository
        drawArrow(g, 610, 573, 610, 639, BLUE, 3f, false);
        drawRoundBox(g, 290, 588, 305, 34, 8, BLUE_LIGHT, BLUE_BORDER, 1.2f);
        drawCenteredText(g, "Gọi hàm nghiệp vụ (suspend functions)", 290, 588, 305, 34, new Font(FONT_NAME, Font.BOLD, 13), BLUE);

        drawArrow(g, 1190, 639, 1190, 573, BLUE, 3f, false);
        drawRoundBox(g, 1205, 588, 360, 34, 8, BLUE_LIGHT, BLUE_BORDER, 1.2f);
        drawCenteredText(g, "Phát dữ liệu tự động (Kotlin Coroutines Flow)", 1205, 588, 360, 34, new Font(FONT_NAME, Font.BOLD, 13), BLUE);

        // Layer 3: Repository & Domain Layer
        drawRoundBox(g, lx, 642, lw, 148, 18, BLUE_LIGHT, BLUE_BORDER, 2.5f);
        drawRoundBox(g, lx + 16, 654, 470, 34, 10, BLUE, BLUE, 1f);
        drawCenteredText(g, "TẦNG NGHIỆP VỤ & KHO DỮ LIỆU (REPOSITORY & MODEL)", lx + 16, 654, 470, 34,
                new Font(FONT_NAME, Font.BOLD, 14), Color.WHITE);

        int rW = (lw - 72) / 3;
        drawRoundBox(g, lx + 16, 698, rW, 76, 12, Color.WHITE, BLUE_BORDER, 1.5f);
        drawMultilineCentered(g, new String[]{
                "CoStudyRepository (RBAC & Quy tắc)",
                "Xác thực, khóa tài khoản, kết nối, buổi học,",
                "chuyển cấp báo cáo đa bước, duyệt minh chứng"
        }, lx + 16, 698, rW, 76, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK, 4);

        drawRoundBox(g, lx + 36 + rW, 698, rW, 76, 12, Color.WHITE, BLUE_BORDER, 1.5f);
        drawMultilineCentered(g, new String[]{
                "Nạp dữ liệu mẫu Idempotent (seedMutex)",
                "30 tài khoản mẫu · 15 kỹ năng · kết nối · lịch học",
                "chuỗi 4 ngày · 20+ báo cáo · 12 minh chứng kỹ năng"
        }, lx + 36 + rW, 698, rW, 76, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK, 4);

        drawRoundBox(g, lx + 56 + 2 * rW, 698, rW, 76, 12, Color.WHITE, BLUE_BORDER, 1.5f);
        drawMultilineCentered(g, new String[]{
                "Model & Thuật toán thuần (LearningProgress.kt)",
                "Tính Streak UTC+7 (gộp trùng ngày), Cấp độ XP,",
                "4 huy hiệu, % hoàn thiện hồ sơ & % phù hợp kỹ năng"
        }, lx + 56 + 2 * rW, 698, rW, 76, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK, 4);

        // Arrows Repository <-> Data/Storage Layer
        drawArrow(g, 520, 790, 520, 856, GREEN, 3f, false);
        drawArrow(g, 760, 856, 760, 790, GREEN, 3f, false);
        drawRoundBox(g, 540, 805, 200, 34, 8, GREEN_LIGHT, GREEN_BORDER, 1.2f);
        drawCenteredText(g, "CRUD / Flow / SQLite", 540, 805, 200, 34, new Font(FONT_NAME, Font.BOLD, 13), GREEN);

        // Layer 4 dimensions
        int roomW = (int) (lw * 0.68);
        int storW = lw - roomW - 24;
        int sx = lx + roomW + 24;

        // Dashed line from UI Layer around the right margin to Internal Storage (no crossing through text)
        g.setColor(AMBER);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{8f, 6f}, 0f));
        int rightGutterX = W - 18;
        g.drawLine(lx + lw, 232, rightGutterX, 232);
        g.drawLine(rightGutterX, 232, rightGutterX, 974);
        drawArrow(g, rightGutterX, 974, sx + storW, 974, AMBER, 2.4f, true);
        drawRoundBox(g, sx + 100, 805, 340, 34, 8, AMBER_LIGHT, AMBER_BORDER, 1.2f);
        drawCenteredText(g, "UI đọc/ghi trực tiếp tệp ảnh & cài đặt cục bộ", sx + 100, 805, 340, 34, new Font(FONT_NAME, Font.BOLD, 12), AMBER);

        // Layer 4: Persistence Layer (Room + Internal Storage)
        drawRoundBox(g, lx, 858, roomW, 232, 18, GREEN_LIGHT, GREEN_BORDER, 2.5f);
        drawRoundBox(g, lx + 16, 870, 560, 34, 10, GREEN, GREEN, 1f);
        drawCenteredText(g, "TẦNG LƯU TRỮ ROOM DATABASE (SQLITE + KSP COMPILER)", lx + 16, 870, 560, 34,
                new Font(FONT_NAME, Font.BOLD, 14), Color.WHITE);

        drawRoundBox(g, lx + 16, 916, 376, 158, 12, Color.WHITE, GREEN_BORDER, 1.5f);
        drawMultilineCentered(g, new String[]{
                "CoStudyDao (@Dao — 53 phương thức)",
                "• 13 truy vấn @Query trả về Flow (12 List + Config)",
                "• 21 truy vấn suspend (@Query đọc & cập nhật)",
                "• 19 thao tác @Insert / @Update / @Delete",
                "• Xử lý xung đột OnConflictStrategy.ABORT/REPLACE"
        }, lx + 16, 916, 376, 158, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK, 6);

        drawArrow(g, lx + 392, 995, lx + 432, 995, GREEN, 3f, false);

        drawRoundBox(g, lx + 434, 916, roomW - 452, 158, 12, Color.WHITE, GREEN_BORDER, 1.5f);
        drawMultilineCentered(g, new String[]{
                "CoStudyDatabase (@Database · Singleton · version = 4)",
                "Tệp SQLite: costudy_database.db  |  Nâng cấp: MIGRATION_1_2, 2_3 & 3_4",
                "12 Bảng @Entity (FK + ON DELETE CASCADE + Unique Index):",
                "accounts · skills · connections · sessions · messages · reviews",
                "reports · report_history · skill_proofs · moderation_notifications · system_config · audit_logs"
        }, lx + 434, 916, roomW - 452, 158, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK, 6);

        // Storage right box
        drawRoundBox(g, sx, 858, storW, 232, 18, AMBER_LIGHT, AMBER_BORDER, 2.5f);
        drawRoundBox(g, sx + 16, 870, storW - 32, 34, 10, AMBER, AMBER, 1f);
        drawCenteredText(g, "BỘ NHỚ TRONG & CẤU HÌNH CỤC BỘ", sx + 16, 870, storW - 32, 34,
                new Font(FONT_NAME, Font.BOLD, 14), Color.WHITE);

        drawRoundBox(g, sx + 16, 916, storW - 32, 74, 12, Color.WHITE, AMBER_BORDER, 1.5f);
        drawMultilineCentered(g, new String[]{
                "Internal Storage (context.filesDir)",
                "Lưu ảnh đại diện avatar_user_{id}.jpg & ảnh minh chứng",
                "chọn từ thiết bị qua ActivityResultContracts.GetContent()"
        }, sx + 16, 916, storW - 32, 74, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK, 4);

        drawRoundBox(g, sx + 16, 1000, storW - 32, 74, 12, Color.WHITE, AMBER_BORDER, 1.5f);
        drawMultilineCentered(g, new String[]{
                "SharedPreferences (ModeratorSettings)",
                "Lưu tùy chọn bật/tắt hộp thoại xác nhận trước khi",
                "thực thi thao tác kiểm duyệt quan trọng"
        }, sx + 16, 1000, storW - 32, 74, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK, 4);

        g.dispose();
        ImageIO.write(img, "PNG", file);
    }

    private static void drawUiCard(Graphics2D g, int x, int y, int w, int h, Color headerColor, Color bodyBg, String title, String[] lines) {
        drawRoundBox(g, x, y, w, h, 12, bodyBg, headerColor, 1.6f);
        drawRoundBox(g, x, y, w, 34, 12, headerColor, headerColor, 1f);
        g.fillRect(x, y + 20, w, 14);
        drawCenteredText(g, title, x + 6, y, w - 12, 34, new Font(FONT_NAME, Font.BOLD, 14), Color.WHITE);
        drawMultilineCentered(g, lines, x + 8, y + 36, w - 16, h - 40, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK, 4);
    }

    // ==================== 2. SƠ ĐỒ USE CASE TỔNG QUÁT ====================
    private static void generateUseCaseDiagram(File file) throws Exception {
        int W = 1920, H = 1280;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = createCanvas(img);

        drawBanner(g, W,
                "SƠ ĐỒ USE CASE TỔNG QUÁT HỆ THỐNG CO-STUDY",
                "Phân quyền 3 vai trò: Học viên (LEARNER) · Kiểm duyệt viên (MODERATOR) · Quản trị viên (ADMIN)");

        // System boundary
        int bx = 310, by = 114, bw = W - 620, bh = H - 144;
        drawRoundBox(g, bx, by, bw, bh, 20, SURFACE, SLATE, 2.5f);
        drawCenteredText(g, "Hệ thống Ứng dụng Di động Co-Study (Android Offline)", bx, by + 10, bw, 32,
                new Font(FONT_NAME, Font.BOLD, 18), SLATE);

        // Shared auth cluster at top center
        int authX = bx + bw / 2 - 220;
        drawUseCaseOval(g, authX, 162, 440, 62, SLATE, new Color(241, 245, 249),
                "Đăng nhập phân quyền (RBAC) & Đăng xuất");
        drawUseCaseOval(g, bx + 42, 236, 300, 56, TEAL, TEAL_LIGHT,
                "Đăng ký tài khoản Học viên");

        // Learner Use Cases (left column inside system boundary)
        String[] learnerUcs = {
                "Quản lý hồ sơ, ảnh đại diện & kỹ năng (ComboBox)",
                "Khám phá, lọc & tìm kiếm bạn học (% phù hợp)",
                "Gửi / Chấp nhận / Từ chối lời mời kết nối",
                "Nhắn tin 1–1 & Gửi email (Implicit Intent)",
                "Đề xuất, xác nhận, hủy & hoàn thành buổi học",
                "Theo dõi Chuỗi học tập (5 cấp lửa), XP & Huy hiệu",
                "Đánh giá buổi học hoàn thành (1–5 sao)",
                "Gửi báo cáo vi phạm về bạn học"
        };
        int lx = bx + 42, lw = 540, lh = 66, lGap = 24;
        int lStartY = 330;
        int actorLearnerX = 145, actorLearnerY = 620;
        drawActor(g, actorLearnerX, actorLearnerY, TEAL, "Học viên", "(LEARNER)");

        // Connect Learner to Auth & Register cleanly
        g.setColor(TEAL);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(actorLearnerX + 46, actorLearnerY - 50, authX, 193);
        g.drawLine(actorLearnerX + 46, actorLearnerY - 30, bx + 42, 264);

        for (int i = 0; i < learnerUcs.length; i++) {
            int uy = lStartY + i * (lh + lGap);
            drawUseCaseOval(g, lx, uy, lw, lh, TEAL, TEAL_LIGHT, learnerUcs[i]);
            g.setColor(TEAL);
            g.setStroke(new BasicStroke(2f));
            g.drawLine(actorLearnerX + 46, actorLearnerY + (i - 3) * 14, lx, uy + lh / 2);
        }

        // Moderator Use Cases (top right column inside boundary)
        String[] modUcs = {
                "Xem bảng KPI tổng quan & Thông báo kiểm duyệt",
                "Tiếp nhận, lọc & xử lý báo cáo (Cảnh báo/Ẩn/Bác bỏ)",
                "Chuyển cấp báo cáo lên Admin & Bổ sung hồ sơ",
                "Duyệt / Từ chối minh chứng kỹ năng học viên",
                "Tra cứu buổi học, gộp trùng ngày & huy hiệu (UTC+7)"
        };
        int rx = bx + bw - 582, rw = 540, rh = 66, rGap = 22;
        int mStartY = 330;
        int actorModX = W - 145, actorModY = 475;
        drawActor(g, actorModX, actorModY, AMBER, "Kiểm duyệt viên", "(MODERATOR)");

        g.setColor(AMBER);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(actorModX - 46, actorModY - 45, authX + 440, 193);

        for (int i = 0; i < modUcs.length; i++) {
            int uy = mStartY + i * (rh + rGap);
            drawUseCaseOval(g, rx, uy, rw, rh, AMBER, AMBER_LIGHT, modUcs[i]);
            g.setColor(AMBER);
            g.setStroke(new BasicStroke(2f));
            g.drawLine(actorModX - 46, actorModY + (i - 2) * 16, rx + rw, uy + rh / 2);
        }

        // Admin Use Cases (bottom right column inside boundary)
        String[] adminUcs = {
                "Xem tổng quan hệ thống & Báo cáo chuyển cấp",
                "Quản lý tài khoản (Khóa/Mở khóa, Phân quyền)",
                "Quản lý danh mục kỹ năng hệ thống (CRUD)",
                "Xử lý báo cáo chuyển cấp / Trả về Kiểm duyệt",
                "Thiết lập cấu hình (SystemConfig) & Xem AuditLog"
        };
        int aStartY = 810;
        int actorAdminX = W - 145, actorAdminY = 980;
        drawActor(g, actorAdminX, actorAdminY, BLUE, "Quản trị viên", "(ADMIN)");

        // Route Admin -> Auth cleanly along the outer right margin so it never crosses Moderator ovals
        g.setColor(BLUE);
        g.setStroke(new BasicStroke(2f));
        int outerRightX = W - 36;
        g.drawLine(actorAdminX + 38, actorAdminY - 22, outerRightX, actorAdminY - 22);
        g.drawLine(outerRightX, actorAdminY - 22, outerRightX, 193);
        g.drawLine(outerRightX, 193, authX + 440, 193);

        for (int i = 0; i < adminUcs.length; i++) {
            int uy = aStartY + i * (rh + rGap - 4);
            drawUseCaseOval(g, rx, uy, rw, rh, BLUE, BLUE_LIGHT, adminUcs[i]);
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(2f));
            g.drawLine(actorAdminX - 46, actorAdminY + (i - 2) * 16, rx + rw, uy + rh / 2);
        }

        // Dashed include arrows from clusters to Auth in clear central corridor (pill masks dashed line cleanly)
        drawArrow(g, lx + lw - 40, lStartY, authX + 115, 224, SLATE, 1.6f, true);
        int inc1X = (lx + lw - 40 + authX + 115) / 2 - 52;
        drawRoundBox(g, inc1X, 264, 104, 24, 8, SURFACE, SURFACE, 1f);
        drawCenteredText(g, "<<include>>", inc1X, 264, 104, 24, new Font(FONT_NAME, Font.ITALIC, 13), SLATE);

        drawArrow(g, rx + 90, mStartY, authX + 325, 224, SLATE, 1.6f, true);
        int inc2X = (rx + 90 + authX + 325) / 2 - 52;
        drawRoundBox(g, inc2X, 264, 104, 24, 8, SURFACE, SURFACE, 1f);
        drawCenteredText(g, "<<include>>", inc2X, 264, 104, 24, new Font(FONT_NAME, Font.ITALIC, 13), SLATE);

        // Separator line between Mod & Admin inside boundary
        g.setColor(BORDER);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 6f}, 0f));
        g.drawLine(rx - 10, 778, rx + rw + 10, 778);

        // Legend box at bottom left
        drawRoundBox(g, 34, H - 150, 245, 120, 12, Color.WHITE, BORDER, 1.5f);
        drawCenteredText(g, "CHÚ THÍCH VAI TRÒ", 34, H - 144, 245, 24, new Font(FONT_NAME, Font.BOLD, 13), TEXT_DARK);
        drawLegendDot(g, 52, H - 110, TEAL, "Học viên (26 tài khoản mẫu)");
        drawLegendDot(g, 52, H - 84, AMBER, "Kiểm duyệt viên (2 tài khoản)");
        drawLegendDot(g, 52, H - 58, BLUE, "Quản trị viên (2 tài khoản)");

        g.dispose();
        ImageIO.write(img, "PNG", file);
    }

    private static void drawLegendDot(Graphics2D g, int x, int y, Color c, String label) {
        g.setColor(c);
        g.fillOval(x, y, 14, 14);
        g.setColor(TEXT_DARK);
        g.setFont(new Font(FONT_NAME, Font.PLAIN, 13));
        g.drawString(label, x + 22, y + 12);
    }

    private static void drawUseCaseOval(Graphics2D g, int x, int y, int w, int h, Color stroke, Color fill, String label) {
        g.setColor(fill);
        g.fillOval(x, y, w, h);
        g.setColor(stroke);
        g.setStroke(new BasicStroke(2.2f));
        g.drawOval(x, y, w, h);
        drawCenteredText(g, label, x + 18, y, w - 36, h, new Font(FONT_NAME, Font.BOLD, 14), TEXT_DARK);
    }

    private static void drawActor(Graphics2D g, int cx, int cy, Color color, String name, String roleCode) {
        g.setColor(color);
        g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // Head
        g.drawOval(cx - 22, cy - 82, 44, 44);
        // Body
        g.drawLine(cx, cy - 38, cx, cy + 20);
        // Arms
        g.drawLine(cx - 34, cy - 18, cx + 34, cy - 18);
        // Legs
        g.drawLine(cx, cy + 20, cx - 28, cy + 64);
        g.drawLine(cx, cy + 20, cx + 28, cy + 64);
        drawCenteredText(g, name, cx - 100, cy + 72, 200, 26, new Font(FONT_NAME, Font.BOLD, 16), color);
        drawCenteredText(g, roleCode, cx - 100, cy + 96, 200, 22, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_MUTED);
    }

    // ==================== 3. SƠ ĐỒ ERD 12 BẢNG ROOM DATABASE ====================
    private static void generateErdDiagram(File file) throws Exception {
        int W = 2240, H = 1520;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = createCanvas(img);

        drawBanner(g, W,
                "SƠ ĐỒ QUAN HỆ THỰC THỂ (ERD) — CƠ SỞ DỮ LIỆU ROOM (costudy_database.db · v4)",
                "12 bảng chuẩn hóa với Khóa chính (PK), Khóa ngoại (FK · ON DELETE CASCADE) và Unique Index");

        // Layout coordinates (well-spaced to avoid overlap)
        // Center table: accounts
        Rectangle rAccounts = new Rectangle(855, 480, 490, 355);

        // Top row (left -> right)
        Rectangle rConnections = new Rectangle(55, 130, 450, 195);
        Rectangle rMessages = new Rectangle(580, 130, 460, 225);
        Rectangle rSessions = new Rectangle(1135, 130, 480, 280);
        Rectangle rReviews = new Rectangle(1705, 130, 475, 225);

        // Middle left & right
        Rectangle rSkillProofs = new Rectangle(55, 495, 485, 295);
        Rectangle rReports = new Rectangle(1690, 455, 490, 325);

        // Bottom row
        Rectangle rSkills = new Rectangle(55, 1020, 405, 155);
        Rectangle rSystemConfig = new Rectangle(510, 995, 485, 315);
        Rectangle rAuditLogs = new Rectangle(1045, 1020, 485, 255);
        Rectangle rReportHistory = new Rectangle(1690, 880, 490, 305);
        Rectangle rModNotifs = new Rectangle(1690, 1230, 490, 235);

        // Draw relation lines FIRST so boxes sit cleanly on top
        // accounts -> connections (sender_id, recipient_id)
        drawErdConnector(g, rAccounts.x, rAccounts.y + 45, rConnections.x + rConnections.width / 2, rConnections.y + rConnections.height,
                TEAL, "1 : N (sender_id / recipient_id)");
        // accounts -> messages (sender_id, recipient_id)
        drawErdConnector(g, rAccounts.x + 110, rAccounts.y, rMessages.x + rMessages.width / 2, rMessages.y + rMessages.height,
                TEAL, "1 : N");
        // accounts -> sessions (owner_id, partner_id)
        drawErdConnector(g, rAccounts.x + 360, rAccounts.y, rSessions.x + rSessions.width / 2, rSessions.y + rSessions.height,
                TEAL, "1 : N (owner / partner)");
        // sessions -> reviews (session_id)
        drawErdHorizontal(g, rSessions.x + rSessions.width, rSessions.y + 110, rReviews.x, rReviews.y + 110,
                GREEN, "1 : N");
        // accounts -> reviews (author_id)
        drawErdPolyline(g, new int[]{rAccounts.x + rAccounts.width, 1580, 1580, rReviews.x + 80, rReviews.x + 80},
                new int[]{rAccounts.y + 30, rAccounts.y + 30, 415, 415, rReviews.y + rReviews.height},
                GREEN, "1 : N (author_id)", 1620, 405);
        // accounts -> skill_proofs (learner_id)
        drawErdHorizontal(g, rAccounts.x, rAccounts.y + 165, rSkillProofs.x + rSkillProofs.width, rSkillProofs.y + 150,
                AMBER, "1 : N (learner_id)");
        // accounts -> reports (author_id, target_id)
        drawErdHorizontal(g, rAccounts.x + rAccounts.width, rAccounts.y + 135, rReports.x, rReports.y + 160,
                RED, "1 : N (author / target)");
        // reports -> report_history (report_id)
        drawErdVertical(g, rReports.x + rReports.width / 2, rReports.y + rReports.height, rReportHistory.y,
                RED, "1 : N (report_id)");
        // accounts -> report_history (actor_id)
        drawErdPolyline(g, new int[]{rAccounts.x + rAccounts.width, 1585, 1585, rReportHistory.x},
                new int[]{rAccounts.y + 275, rAccounts.y + 275, rReportHistory.y + 130, rReportHistory.y + 130},
                AMBER, "1 : N (actor_id)", 1465, 845);
        // Logical reference accounts -> audit_logs (actor_id)
        drawErdPolylineDashed(g, new int[]{rAccounts.x + 310, rAccounts.x + 310, rAuditLogs.x + 120, rAuditLogs.x + 120},
                new int[]{rAccounts.y + rAccounts.height, 930, 930, rAuditLogs.y},
                BLUE, "tham chiếu actor_id", 1180, 916);

        // Draw all 12 entity cards
        drawEntityCard(g, rAccounts, TEAL, "accounts (Trung tâm — 30 bản ghi mẫu)", new String[]{
                "PK  id : INTEGER (AutoGenerate)",
                "UQ  email : TEXT (Unique Index)",
                "    password : TEXT",
                "    full_name : TEXT",
                "    role : TEXT ('LEARNER'|'MODERATOR'|'ADMIN')",
                "    bio : TEXT",
                "    share_skills : TEXT",
                "    learn_skills : TEXT",
                "    blocked : INTEGER (Boolean)",
                "    lock_reason : TEXT  [Migration v2→v3]",
                "    avatar_path : TEXT (filesDir)"
        });

        drawEntityCard(g, rConnections, TEAL, "connections (Kết nối ghép cặp)", new String[]{
                "PK  id : INTEGER",
                "FK  sender_id : INTEGER → accounts.id (CASCADE)",
                "FK  recipient_id : INTEGER → accounts.id (CASCADE)",
                "    status : TEXT ('PENDING'|'ACCEPTED'|'DECLINED')",
                "UQ  Index(sender_id, recipient_id)"
        });

        drawEntityCard(g, rMessages, TEAL, "messages (Tin nhắn 1–1)", new String[]{
                "PK  id : INTEGER",
                "FK  sender_id : INTEGER → accounts.id (CASCADE)",
                "FK  recipient_id : INTEGER → accounts.id (CASCADE)",
                "    content : TEXT",
                "    created_at : INTEGER (Timestamp ms)",
                "    Index(sender_id), Index(recipient_id)"
        });

        drawEntityCard(g, rSessions, GREEN, "sessions (Lịch buổi học)", new String[]{
                "PK  id : INTEGER",
                "FK  owner_id : INTEGER → accounts.id (CASCADE)",
                "FK  partner_id : INTEGER → accounts.id (CASCADE)",
                "    subject : TEXT",
                "    start_at : INTEGER (Timestamp ms)",
                "    minutes : INTEGER (15..480)",
                "    place : TEXT",
                "    status : TEXT ('PENDING'|'CONFIRMED'|'COMPLETED'|'CANCELED')"
        });

        drawEntityCard(g, rReviews, GREEN, "reviews (Đánh giá buổi học)", new String[]{
                "PK  id : INTEGER",
                "FK  session_id : INTEGER → sessions.id (CASCADE)",
                "FK  author_id : INTEGER → accounts.id (CASCADE)",
                "    stars : INTEGER (1..5)",
                "    comment : TEXT",
                "UQ  Index(session_id, author_id)"
        });

        drawEntityCard(g, rSkillProofs, AMBER, "skill_proofs [Migration v1→v2, v3→v4]", new String[]{
                "PK  id : INTEGER",
                "FK  learner_id : INTEGER → accounts.id (CASCADE)",
                "    skill_name : TEXT · title : TEXT",
                "    evidence_detail : TEXT",
                "    attachment_path : TEXT [FilesDir · v3→v4]",
                "    status : TEXT ('PENDING'|'APPROVED'|'REJECTED')",
                "    review_note : TEXT · reviewed_by : TEXT",
                "    created_at : INTEGER"
        });

        drawEntityCard(g, rReports, RED, "reports (Báo cáo vi phạm)", new String[]{
                "PK  id : INTEGER",
                "FK  author_id : INTEGER → accounts.id (CASCADE)",
                "FK  target_id : INTEGER → accounts.id (CASCADE)",
                "    reason : TEXT",
                "    status : TEXT (7 trạng thái đa cấp)",
                "    decision : TEXT",
                "    category : TEXT  [Migration v1→v2]",
                "    evidence : TEXT  [Migration v1→v2]",
                "    action_taken : TEXT ('NONE'|'WARNING'|'HIDE'...)",
                "    created_at : INTEGER"
        });

        drawEntityCard(g, rReportHistory, RED, "report_history [Migration v1→v2]", new String[]{
                "PK  id : INTEGER",
                "FK  report_id : INTEGER → reports.id (CASCADE)",
                "FK  actor_id : INTEGER → accounts.id (CASCADE)",
                "    actor_name : TEXT",
                "    actor_role : TEXT",
                "    status : TEXT",
                "    action_taken : TEXT",
                "    note : TEXT",
                "    created_at : INTEGER"
        });

        drawEntityCard(g, rModNotifs, AMBER, "moderation_notifications [v1→v2]", new String[]{
                "PK  id : INTEGER",
                "    title : TEXT",
                "    message : TEXT",
                "    target_type : TEXT ('REPORT'|'SKILL_PROOF'|'PROGRESS')",
                "    target_id : INTEGER",
                "    is_read : INTEGER (Boolean)",
                "    created_at : INTEGER"
        });

        drawEntityCard(g, rSkills, BLUE, "skills (Danh mục 15+ kỹ năng)", new String[]{
                "PK  id : INTEGER",
                "UQ  name : TEXT (Unique Index)"
        });

        drawEntityCard(g, rSystemConfig, BLUE, "system_config [Migration v2→v3]", new String[]{
                "PK  id : INTEGER (Singleton id = 1)",
                "    daily_invite_limit : INTEGER (= 10)",
                "    min_study_minutes : INTEGER (= 25)",
                "    confirm_hours : INTEGER (= 48)",
                "    streak_milestone_1 : INTEGER (= 3)",
                "    streak_milestone_2 : INTEGER (= 7)",
                "    streak_milestone_3 : INTEGER (= 30)",
                "    partner_session_badge_count : INTEGER (= 5)",
                "    report_deadline_hours : INTEGER (= 168)"
        });

        drawEntityCard(g, rAuditLogs, BLUE, "audit_logs [Migration v2→v3]", new String[]{
                "PK  id : INTEGER",
                "    actor_id : INTEGER (Admin ID)",
                "    actor_name : TEXT",
                "    action : TEXT (Khóa/Phân quyền/Kỹ năng/Cấu hình)",
                "    target_label : TEXT",
                "    reason : TEXT",
                "    created_at : INTEGER"
        });

        // Legend bar at bottom left
        drawRoundBox(g, 55, 1345, 1475, 120, 14, SURFACE, BORDER, 1.5f);
        g.setFont(new Font(FONT_NAME, Font.BOLD, 15));
        g.setColor(TEXT_DARK);
        g.drawString("CHÚ THÍCH LƯỢC ĐỒ & LỊCH SỬ MIGRATION:", 80, 1380);
        g.setFont(new Font(FONT_NAME, Font.PLAIN, 14));
        g.drawString("• PK: Khóa chính (Primary Key)   |   FK: Khóa ngoại (ForeignKey · ON DELETE CASCADE)   |   UQ: Chỉ mục duy nhất (Unique Index)", 80, 1412);
        g.drawString("• Nét liền: Quan hệ khóa ngoại vật lý được SQLite thực thi   |   Nét đứt: Tham chiếu logic (actor_id, target_id) phục vụ tra cứu nhật ký & thông báo", 80, 1442);

        g.dispose();
        ImageIO.write(img, "PNG", file);
    }

    private static void drawEntityCard(Graphics2D g, Rectangle r, Color headerColor, String title, String[] rows) {
        drawRoundBox(g, r.x, r.y, r.width, r.height, 12, Color.WHITE, headerColor, 2.2f);
        drawRoundBox(g, r.x, r.y, r.width, 38, 12, headerColor, headerColor, 1f);
        g.fillRect(r.x, r.y + 22, r.width, 16);
        drawCenteredText(g, title, r.x + 8, r.y, r.width - 16, 38, new Font(FONT_NAME, Font.BOLD, 15), Color.WHITE);

        int y = r.y + 62;
        for (String row : rows) {
            boolean isPk = row.startsWith("PK");
            boolean isFk = row.startsWith("FK");
            boolean isUq = row.startsWith("UQ");
            if (isPk) {
                g.setFont(new Font("Consolas", Font.BOLD, 13));
                g.setColor(TEAL);
            } else if (isFk) {
                g.setFont(new Font("Consolas", Font.BOLD, 13));
                g.setColor(BLUE);
            } else if (isUq) {
                g.setFont(new Font("Consolas", Font.BOLD, 13));
                g.setColor(PURPLE);
            } else {
                g.setFont(new Font("Consolas", Font.PLAIN, 13));
                g.setColor(TEXT_DARK);
            }
            g.drawString(row, r.x + 14, y);
            y += 27;
        }
    }

    private static void drawErdConnector(Graphics2D g, int x1, int y1, int x2, int y2, Color c, String label) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2.4f));
        int midY = (y1 + y2) / 2;
        g.drawLine(x1, y1, x1, midY);
        g.drawLine(x1, midY, x2, midY);
        drawArrow(g, x2, midY, x2, y2, c, 2.4f, false);
        g.setFont(new Font(FONT_NAME, Font.BOLD, 13));
        g.drawString(label, Math.min(x1, x2) + 12, midY - 8);
    }

    private static void drawErdHorizontal(Graphics2D g, int x1, int y1, int x2, int y2, Color c, String label) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2.4f));
        int midX = (x1 + x2) / 2;
        g.drawLine(x1, y1, midX, y1);
        g.drawLine(midX, y1, midX, y2);
        drawArrow(g, midX, y2, x2, y2, c, 2.4f, false);
        g.setFont(new Font(FONT_NAME, Font.BOLD, 13));
        g.drawString(label, Math.min(x1, x2) + 10, Math.min(y1, y2) - 8);
    }

    private static void drawErdVertical(Graphics2D g, int x, int y1, int y2, Color c, String label) {
        drawArrow(g, x, y1, x, y2, c, 2.4f, false);
        g.setColor(c);
        g.setFont(new Font(FONT_NAME, Font.BOLD, 13));
        g.drawString(label, x + 10, (y1 + y2) / 2 + 5);
    }

    private static void drawErdPolyline(Graphics2D g, int[] xs, int[] ys, Color c, String label, int lx, int ly) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2.2f));
        for (int i = 0; i < xs.length - 2; i++) {
            g.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        }
        int n = xs.length;
        drawArrow(g, xs[n - 2], ys[n - 2], xs[n - 1], ys[n - 1], c, 2.2f, false);
        g.setFont(new Font(FONT_NAME, Font.BOLD, 13));
        g.drawString(label, lx, ly);
    }

    private static void drawErdPolylineDashed(Graphics2D g, int[] xs, int[] ys, Color c, String label, int lx, int ly) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{8f, 6f}, 0f));
        for (int i = 0; i < xs.length - 2; i++) {
            g.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        }
        int n = xs.length;
        drawArrow(g, xs[n - 2], ys[n - 2], xs[n - 1], ys[n - 1], c, 2.2f, true);
        g.setFont(new Font(FONT_NAME, Font.ITALIC, 13));
        g.drawString(label, lx, ly);
    }

    // ==================== 4. SƠ ĐỒ MÁY TRẠNG THÁI (SESSION & REPORT) ====================
    private static void generateStateWorkflowsDiagram(File file) throws Exception {
        int W = 1920, H = 1180;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = createCanvas(img);

        drawBanner(g, W,
                "SƠ ĐỒ MÁY TRẠNG THÁI NGHIỆP VỤ CỐT LÕI TRONG CO-STUDY",
                "(A) Vòng đời Buổi học & Tích lũy Chuỗi (UTC+7)   |   (B) Quy trình Kiểm duyệt & Chuyển cấp Báo cáo Đa bước");

        // ===== PART A: StudySession lifecycle =====
        drawRoundBox(g, 40, 114, W - 80, 390, 18, SURFACE, TEAL_BORDER, 2.2f);
        drawRoundBox(g, 58, 128, 630, 34, 10, TEAL, TEAL, 1f);
        drawCenteredText(g, "(A) VÒNG ĐỜI BUỔI HỌC (StudySession) & CẬP NHẬT CHUỖI HỌC TẬP (STREAK)", 58, 128, 630, 34,
                new Font(FONT_NAME, Font.BOLD, 14), Color.WHITE);

        // Start circle
        g.setColor(TEXT_DARK);
        g.fillOval(82, 232, 28, 28);
        drawArrow(g, 110, 246, 200, 246, TEXT_DARK, 2.4f, false);
        drawCenteredText(g, "Đề xuất lịch", 112, 214, 88, 24, new Font(FONT_NAME, Font.BOLD, 12), TEXT_MUTED);

        // PENDING
        drawStateBox(g, 202, 200, 260, 92, PURPLE, PURPLE_LIGHT, "PENDING", "Chờ bạn học xác nhận\n(startAt > now, 15..480p)");

        // PENDING -> CONFIRMED
        drawArrow(g, 462, 246, 630, 246, TEAL, 2.6f, false);
        drawCenteredText(g, "Bạn học được mời", 468, 202, 156, 20, new Font(FONT_NAME, Font.BOLD, 12), TEAL);
        drawCenteredText(g, "chấp nhận (accept)", 468, 222, 156, 20, new Font(FONT_NAME, Font.PLAIN, 12), TEAL);

        // CONFIRMED
        drawStateBox(g, 632, 200, 260, 92, TEAL, TEAL_LIGHT, "CONFIRMED", "Đã xác nhận lịch học\n(Hiển thị trên Timeline)");

        // CONFIRMED -> COMPLETED
        drawArrow(g, 892, 246, 1095, 246, GREEN, 2.6f, false);
        drawCenteredText(g, "Sau giờ kết thúc", 900, 202, 188, 20, new Font(FONT_NAME, Font.BOLD, 12), GREEN);
        drawCenteredText(g, "(now >= startAt + minutes)", 900, 222, 188, 20, new Font(FONT_NAME, Font.PLAIN, 12), GREEN);

        // COMPLETED
        drawStateBox(g, 1097, 200, 285, 92, GREEN, GREEN_LIGHT, "COMPLETED", "Hoàn thành buổi học\n(Mở khóa Đánh giá 1–5 sao)");

        // COMPLETED -> Streak box
        drawArrow(g, 1382, 246, 1475, 246, AMBER, 2.6f, false);
        drawRoundBox(g, 1477, 186, 370, 120, 14, AMBER_LIGHT, AMBER, 2.2f);
        drawMultilineCentered(g, new String[]{
                "TỰ ĐỘNG TÍNH TIẾN ĐỘ (UTC+7)",
                "• Gộp nhiều buổi trùng ngày = 1 ngày chuỗi",
                "• Tiến hóa ngọn lửa 5 cấp (0 · 1–2 · 3–6 · 7–29 · 30+)",
                "• Tính Cấp độ XP & mở 4 Huy hiệu"
        }, 1485, 192, 354, 108, new Font(FONT_NAME, Font.BOLD, 13), TEXT_DARK, 5);

        // CANCELED branch below
        drawStateBox(g, 420, 382, 270, 88, RED, RED_LIGHT, "CANCELED", "Buổi học đã hủy\n(Không tính Streak/Đánh giá)");
        // Arrows to CANCELED
        drawArrow(g, 332, 292, 470, 382, RED, 2.2f, false);
        drawCenteredText(g, "1 trong 2 bên hủy", 268, 336, 140, 22, new Font(FONT_NAME, Font.BOLD, 12), RED);
        drawArrow(g, 762, 292, 620, 382, RED, 2.2f, false);
        drawCenteredText(g, "Hủy trước hoàn thành", 698, 336, 155, 22, new Font(FONT_NAME, Font.BOLD, 12), RED);

        // End marker for CANCELED
        drawArrow(g, 690, 426, 775, 426, TEXT_DARK, 2.2f, false);
        drawEndNode(g, 795, 426);

        // ===== PART B: Report Multi-step Moderation Workflow =====
        drawRoundBox(g, 40, 532, W - 80, 615, 18, SURFACE, AMBER_BORDER, 2.2f);
        drawRoundBox(g, 58, 546, 700, 34, 10, AMBER, AMBER, 1f);
        drawCenteredText(g, "(B) QUY TRÌNH KIỂM DUYỆT & CHUYỂN CẤP BÁO CÁO VI PHẠM ĐA BƯỚC (Report + ReportHistory)", 58, 546, 700, 34,
                new Font(FONT_NAME, Font.BOLD, 14), Color.WHITE);

        // Start -> NEW
        g.setColor(TEXT_DARK);
        g.fillOval(78, 692, 28, 28);
        drawArrow(g, 106, 706, 178, 706, TEXT_DARK, 2.4f, false);
        drawCenteredText(g, "Learner gửi", 104, 676, 76, 22, new Font(FONT_NAME, Font.BOLD, 12), TEXT_MUTED);

        drawStateBox(g, 180, 660, 225, 92, AMBER, AMBER_LIGHT, "NEW", "Mới tiếp nhận\n(+ Thông báo Mod)");

        // NEW -> IN_REVIEW
        drawArrow(g, 405, 706, 515, 706, AMBER, 2.5f, false);
        drawCenteredText(g, "Mod tiếp nhận", 408, 676, 104, 22, new Font(FONT_NAME, Font.BOLD, 12), AMBER);

        drawStateBox(g, 517, 660, 240, 92, AMBER, AMBER_LIGHT, "IN_REVIEW", "Đang kiểm tra\n(+ ReportHistory)");

        // IN_REVIEW <-> NEED_INFO (below)
        drawStateBox(g, 517, 895, 240, 92, PURPLE, PURPLE_LIGHT, "NEED_INFO", "Chờ User bổ sung\nbằng chứng chi tiết");
        drawArrow(g, 600, 752, 600, 895, PURPLE, 2.2f, false);
        drawCenteredText(g, "Mod yêu cầu", 488, 814, 106, 22, new Font(FONT_NAME, Font.BOLD, 12), PURPLE);
        drawArrow(g, 675, 895, 675, 752, PURPLE, 2.2f, true);
        drawCenteredText(g, "Xử lý tiếp", 682, 814, 80, 22, new Font(FONT_NAME, Font.PLAIN, 12), PURPLE);

        // IN_REVIEW -> ESCALATED
        drawArrow(g, 757, 706, 940, 706, RED, 2.6f, false);
        drawCenteredText(g, "Vi phạm nghiêm trọng", 765, 662, 170, 20, new Font(FONT_NAME, Font.BOLD, 12), RED);
        drawCenteredText(g, "(Chuyển cấp Admin)", 765, 682, 170, 20, new Font(FONT_NAME, Font.PLAIN, 12), RED);

        drawStateBox(g, 942, 660, 275, 92, BLUE, BLUE_LIGHT, "ESCALATED", "Chuyển Quản trị viên\n(Chỉ Admin được đóng)");

        // ESCALATED <-> ADMIN_NEED_INFO (below)
        drawStateBox(g, 942, 895, 275, 92, RED, RED_LIGHT, "ADMIN_NEED_INFO", "Admin yêu cầu Mod\nbổ sung hồ sơ (+ TB)");
        drawArrow(g, 1030, 752, 1030, 895, RED, 2.4f, false);
        drawCenteredText(g, "Admin trả về", 922, 814, 102, 22, new Font(FONT_NAME, Font.BOLD, 12), RED);
        drawArrow(g, 1130, 895, 1130, 752, BLUE, 2.4f, false);
        drawCenteredText(g, "Mod bổ sung & gửi lại", 1138, 814, 155, 22, new Font(FONT_NAME, Font.BOLD, 12), BLUE);

        // RESOLVED & DISMISSED on the right
        drawStateBox(g, 1455, 622, 345, 105, GREEN, GREEN_LIGHT, "RESOLVED (Đã xử lý)",
                "Mod: Cảnh báo / Ẩn nội dung\nAdmin: Xử lý & Khóa tài khoản (+ AuditLog)");
        drawStateBox(g, 1455, 860, 345, 96, SLATE, new Color(241, 245, 249), "DISMISSED (Đã bác bỏ)",
                "Không đủ căn cứ / Báo cáo nhầm\n(Đóng hồ sơ & lưu ReportHistory)");

        // Arrows from ESCALATED to RESOLVED / DISMISSED
        drawArrow(g, 1217, 688, 1455, 675, GREEN, 2.6f, false);
        drawCenteredText(g, "Admin quyết định xử lý", 1230, 646, 210, 22, new Font(FONT_NAME, Font.BOLD, 12), GREEN);

        drawArrow(g, 1217, 730, 1455, 890, SLATE, 2.4f, false);
        drawCenteredText(g, "Admin bác bỏ", 1326, 782, 120, 22, new Font(FONT_NAME, Font.BOLD, 12), SLATE);

        // Direct path from IN_REVIEW to RESOLVED (Mod handles directly) via top arch
        g.setColor(GREEN);
        g.setStroke(new BasicStroke(2.2f));
        g.drawLine(637, 660, 637, 598);
        g.drawLine(637, 598, 1627, 598);
        drawArrow(g, 1627, 598, 1627, 622, GREEN, 2.2f, false);
        drawCenteredText(g, "Mod xử lý trực tiếp (WARNING / HIDE_CONTENT / WARNING_AND_HIDE)", 810, 574, 590, 22,
                new Font(FONT_NAME, Font.BOLD, 13), GREEN);

        // Direct path from IN_REVIEW to DISMISSED via bottom arch
        g.setColor(SLATE);
        g.setStroke(new BasicStroke(2.0f));
        g.drawLine(300, 752, 300, 1045);
        g.drawLine(300, 1045, 1627, 1045);
        drawArrow(g, 1627, 1045, 1627, 956, SLATE, 2.0f, false);
        drawCenteredText(g, "Mod bác bỏ trực tiếp từ NEW / IN_REVIEW / NEED_INFO", 780, 1052, 480, 24,
                new Font(FONT_NAME, Font.BOLD, 13), SLATE);

        // End nodes
        drawArrow(g, 1800, 675, 1834, 675, TEXT_DARK, 2.2f, false);
        drawEndNode(g, 1850, 675);
        drawArrow(g, 1800, 908, 1834, 908, TEXT_DARK, 2.2f, false);
        drawEndNode(g, 1850, 908);

        // Bottom note
        drawCenteredText(g, "Lưu ý toàn vẹn: Mọi thao tác chuyển trạng thái đều yêu cầu ghi chú bắt buộc và ghi nhận dấu vết bất biến vào bảng report_history (và audit_logs nếu do Admin thực hiện).",
                55, 1098, W - 110, 32, new Font(FONT_NAME, Font.ITALIC, 14), TEXT_MUTED);

        g.dispose();
        ImageIO.write(img, "PNG", file);
    }

    private static void drawStateBox(Graphics2D g, int x, int y, int w, int h, Color border, Color fill, String title, String sub) {
        drawRoundBox(g, x, y, w, h, 16, fill, border, 2.4f);
        drawCenteredText(g, title, x + 8, y + 8, w - 16, 28, new Font(FONT_NAME, Font.BOLD, 16), border);
        String[] lines = sub.split("\n");
        drawMultilineCentered(g, lines, x + 10, y + 36, w - 20, h - 42, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK, 4);
    }

    private static void drawEndNode(Graphics2D g, int cx, int cy) {
        g.setColor(TEXT_DARK);
        g.setStroke(new BasicStroke(2.4f));
        g.drawOval(cx - 14, cy - 14, 28, 28);
        g.fillOval(cx - 8, cy - 8, 16, 16);
    }

    // ==================== 5. SƠ ĐỒ ĐIỀU HƯỚNG 5 ACTIVITY & 15 TAB ====================
    private static void generateNavigationDiagram(File file) throws Exception {
        int W = 1920, H = 1140;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = createCanvas(img);

        drawBanner(g, W,
                "SƠ ĐỒ ĐIỀU HƯỚNG 5 ACTIVITY & 3 GIAO DIỆN 5 TAB THEO VAI TRÒ",
                "Explicit Intent phân quyền · Activity Result API · FragmentContainerView + Fragment Result API");

        // Top Auth row
        drawRoundBox(g, 520, 120, 410, 104, 16, new Color(241, 245, 249), SLATE, 2.6f);
        drawMultilineCentered(g, new String[]{
                "LoginActivity (LAUNCHER · exported=true)",
                "• Xác thực email, mật khẩu & trạng thái khóa",
                "• RadioGroup chọn nhanh 4 tài khoản mẫu"
        }, 530, 126, 390, 92, new Font(FONT_NAME, Font.BOLD, 14), TEXT_DARK, 5);

        drawRoundBox(g, 1185, 120, 415, 104, 16, TEAL_LIGHT, TEAL, 2.4f);
        drawMultilineCentered(g, new String[]{
                "RegisterActivity (exported=false)",
                "• Tạo tài khoản mới với role = LEARNER",
                "• Trả email về qua setResult(RESULT_OK)"
        }, 1195, 126, 395, 92, new Font(FONT_NAME, Font.BOLD, 14), TEXT_DARK, 5);

        drawArrow(g, 930, 158, 1185, 158, TEAL, 2.4f, false);
        drawCenteredText(g, "StartActivityForResult()", 940, 130, 235, 24, new Font(FONT_NAME, Font.BOLD, 13), TEAL);
        drawArrow(g, 1185, 192, 930, 192, SLATE, 2.2f, true);
        drawCenteredText(g, "EXTRA_REGISTERED_EMAIL", 940, 196, 235, 24, new Font(FONT_NAME, Font.ITALIC, 12), SLATE);

        // Routing line from LoginActivity down to 3 host Activities
        int midY = 278;
        g.setColor(SLATE);
        g.setStroke(new BasicStroke(2.6f));
        g.drawLine(725, 224, 725, midY);
        g.drawLine(330, midY, 1590, midY);

        drawArrow(g, 330, midY, 330, 326, TEAL, 2.8f, false);
        drawArrow(g, 960, midY, 960, 326, AMBER, 2.8f, false);
        drawArrow(g, 1590, midY, 1590, 326, BLUE, 2.8f, false);

        drawRoundBox(g, 195, 248, 270, 26, 8, TEAL_LIGHT, TEAL_BORDER, 1f);
        drawCenteredText(g, "Explicit Intent: role == LEARNER", 195, 248, 270, 26, new Font(FONT_NAME, Font.BOLD, 12), TEAL);
        drawRoundBox(g, 815, 248, 290, 26, 8, AMBER_LIGHT, AMBER_BORDER, 1f);
        drawCenteredText(g, "Explicit Intent: role == MODERATOR", 815, 248, 290, 26, new Font(FONT_NAME, Font.BOLD, 12), AMBER);
        drawRoundBox(g, 1460, 248, 260, 26, 8, BLUE_LIGHT, BLUE_BORDER, 1f);
        drawCenteredText(g, "Explicit Intent: role == ADMIN", 1460, 248, 260, 26, new Font(FONT_NAME, Font.BOLD, 12), BLUE);

        // 3 Columns
        drawRoleColumn(g, 45, 328, 570, 740, TEAL, TEAL_LIGHT, TEAL_BORDER,
                "LearnerActivity (Chủ đề Xanh ngọc #0F766E)",
                new String[]{
                        "Tab 1: Trang chủ (LearnerHomeFragment)",
                        "Tab 2: Ghép cặp (PartnerListFragment)",
                        "Tab 3: Tin nhắn (ChatListFragment)",
                        "Tab 4: Lịch học (SessionListFragment)",
                        "Tab 5: Cá nhân (LearnerProfileFragment)"
                },
                new String[]{
                        "PartnerDetailFragment (Fragment Result API + Email Intent)",
                        "ChatFragment (Tự ẩn thanh tab đáy tối ưu chiều cao)",
                        "EditProfile & SubmitSkillProofBottomSheet (Minh chứng ảnh)",
                        "LearnerDialogs (Đề xuất lịch · Đánh giá 1–5 sao · Báo cáo)",
                        "ActivityResultContracts.GetContent() (Ảnh đại diện & Minh chứng)"
                });

        drawRoleColumn(g, 675, 328, 570, 740, AMBER, AMBER_LIGHT, AMBER_BORDER,
                "ModeratorActivity (Chủ đề Hổ phách #B45309)",
                new String[]{
                        "Tab 1: Tổng quan (ModeratorHomeFragment)",
                        "Tab 2: Báo cáo (ModerationListFragment)",
                        "Tab 3: Minh chứng (ModeratorSkillProofListFragment)",
                        "Tab 4: Thông báo (ModeratorNotificationsFragment)",
                        "Tab 5: Hồ sơ (ModeratorProfileFragment)"
                },
                new String[]{
                        "ReportDetailFragment (Xem bằng chứng · Lịch sử đa bước)",
                        "SkillProofDetailFragment (Duyệt/Từ chối · Cập nhật kỹ năng)",
                        "ModeratorProgressLookupFragment (Tra cứu Streak UTC+7)",
                        "ModeratorDialogs (Cảnh báo · Bác bỏ · Chuyển cấp Admin)",
                        "ModeratorSettings (SharedPreferences bật/tắt xác nhận)"
                });

        drawRoleColumn(g, 1305, 328, 570, 740, BLUE, BLUE_LIGHT, BLUE_BORDER,
                "AdminActivity (Chủ đề Quản trị #0F766E / #1D4ED8)",
                new String[]{
                        "Tab 1: Tổng quan (AdminHomeFragment)",
                        "Tab 2: Tài khoản (AdminAccountsFragment)",
                        "Tab 3: Kỹ năng (AdminSkillsFragment)",
                        "Tab 4: Báo cáo (ModerationListFragment - Chế độ Admin)",
                        "Tab 5: Cá nhân (AdminProfileFragment)"
                },
                new String[]{
                        "AdminAccountDetailFragment (Khóa theo lý do · Phân quyền)",
                        "SkillDialogFragment (Thêm / Sửa danh mục kỹ năng)",
                        "ReportDetailFragment (Xử lý & Khóa · Trả về Kiểm duyệt)",
                        "AdminConfigFragment (Chỉnh sửa quy tắc SystemConfig)",
                        "AdminJournalFragment (Tra cứu nhật ký AuditLog)"
                });

        // Bottom logout return banner
        drawRoundBox(g, 45, 1084, W - 90, 38, 10, RED_LIGHT, RED_BORDER, 1.5f);
        drawCenteredText(g,
                "Đăng xuất (AuthIntentKeys.createLogoutIntent): Quay về LoginActivity với FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK xóa sạch Back Stack",
                45, 1084, W - 90, 38, new Font(FONT_NAME, Font.BOLD, 14), RED);

        g.dispose();
        ImageIO.write(img, "PNG", file);
    }

    private static void drawRoleColumn(Graphics2D g, int x, int y, int w, int h,
                                       Color main, Color light, Color border,
                                       String title, String[] tabs, String[] subs) {
        drawRoundBox(g, x, y, w, h, 16, SURFACE, border, 2.4f);
        drawRoundBox(g, x, y, w, 46, 16, main, main, 1f);
        g.fillRect(x, y + 26, w, 20);
        drawCenteredText(g, title, x + 10, y, w - 20, 46, new Font(FONT_NAME, Font.BOLD, 16), Color.WHITE);

        // Tabs section
        drawCenteredText(g, "5 TAB CHÍNH TRONG FRAGMENTCONTAINERVIEW", x + 16, y + 58, w - 32, 24,
                new Font(FONT_NAME, Font.BOLD, 13), main);
        int ty = y + 90;
        for (String t : tabs) {
            drawRoundBox(g, x + 20, ty, w - 40, 48, 10, light, border, 1.4f);
            drawCenteredText(g, t, x + 28, ty, w - 56, 48, new Font(FONT_NAME, Font.BOLD, 14), TEXT_DARK);
            ty += 58;
        }

        // Divider + arrow
        int sepY = ty + 6;
        drawArrow(g, x + w / 2, sepY, x + w / 2, sepY + 30, main, 2.2f, false);
        drawCenteredText(g, "MÀN HÌNH PHỤ (addToBackStack) & DIALOG / BOTTOMSHEET", x + 16, sepY + 34, w - 32, 24,
                new Font(FONT_NAME, Font.BOLD, 13), TEXT_MUTED);

        int sy = sepY + 64;
        for (String s : subs) {
            drawRoundBox(g, x + 20, sy, w - 40, 46, 10, Color.WHITE, BORDER, 1.3f);
            drawCenteredText(g, s, x + 28, sy, w - 56, 46, new Font(FONT_NAME, Font.PLAIN, 13), TEXT_DARK);
            sy += 54;
        }
    }
}
