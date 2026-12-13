import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import javax.imageio.ImageIO;

/**
 * Thư viện xây dựng tệp Microsoft Word (.docx) chuẩn OpenXML (ECMA-376) không cần thư viện ngoài,
 * thiết kế chuyên biệt theo chuẩn báo cáo kết thúc học phần Trường ĐH Sư phạm Kỹ thuật – ĐH Đà Nẵng (UTE - UDN).
 */
public class DocxXmlBuilder {

    private static final int TWIPS_PER_CM = 567;
    private static final long EMU_PER_CM = 360_000L;

    private final StringBuilder body = new StringBuilder();
    private final List<MediaItem> mediaItems = new ArrayList<>();
    private int nextRelId = 20;
    private int nextDocPrId = 1;
    private int tableCaptionSeq = 0;
    private int figureCaptionSeq = 0;

    private static class MediaItem {
        final String relId;
        final String zipPath; // e.g. word/media/img1.png
        final String target;  // e.g. media/img1.png
        final File sourceFile;

        MediaItem(String relId, String zipPath, String target, File sourceFile) {
            this.relId = relId;
            this.zipPath = zipPath;
            this.target = target;
            this.sourceFile = sourceFile;
        }
    }

    public static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    // ==================== SECTION BREAKS ====================

    /** Kết thúc Section 1A (Trang bìa chính — khung viền kép, không đánh số trang). */
    public void endMainCoverSection() {
        body.append("<w:p><w:pPr><w:sectPr>")
                .append(pageSetupXml())
                .append("<w:pgBorders w:offsetFrom=\"page\">")
                .append("<w:top w:val=\"double\" w:sz=\"18\" w:space=\"24\" w:color=\"0F4C81\"/>")
                .append("<w:left w:val=\"double\" w:sz=\"18\" w:space=\"24\" w:color=\"0F4C81\"/>")
                .append("<w:bottom w:val=\"double\" w:sz=\"18\" w:space=\"24\" w:color=\"0F4C81\"/>")
                .append("<w:right w:val=\"double\" w:sz=\"18\" w:space=\"24\" w:color=\"0F4C81\"/>")
                .append("</w:pgBorders>")
                .append("<w:headerReference w:type=\"default\" r:id=\"rId5\"/>")
                .append("<w:footerReference w:type=\"default\" r:id=\"rId6\"/>")
                .append("</w:sectPr></w:pPr></w:p>\n");
    }

    /** Kết thúc Section 1B (Trang bìa phụ — khung viền đơn mảnh, không đánh số trang). */
    public void endSubCoverSection() {
        body.append("<w:p><w:pPr><w:sectPr>")
                .append(pageSetupXml())
                .append("<w:pgBorders w:offsetFrom=\"page\">")
                .append("<w:top w:val=\"single\" w:sz=\"12\" w:space=\"24\" w:color=\"1E293B\"/>")
                .append("<w:left w:val=\"single\" w:sz=\"12\" w:space=\"24\" w:color=\"1E293B\"/>")
                .append("<w:bottom w:val=\"single\" w:sz=\"12\" w:space=\"24\" w:color=\"1E293B\"/>")
                .append("<w:right w:val=\"single\" w:sz=\"12\" w:space=\"24\" w:color=\"1E293B\"/>")
                .append("</w:pgBorders>")
                .append("<w:headerReference w:type=\"default\" r:id=\"rId5\"/>")
                .append("<w:footerReference w:type=\"default\" r:id=\"rId6\"/>")
                .append("</w:sectPr></w:pPr></w:p>\n");
    }

    /** Kết thúc Section 2 (Phần mở đầu — số trang La Mã thường i, ii, iii..., không Header). */
    public void endFrontMatterSection() {
        body.append("<w:p><w:pPr><w:sectPr>")
                .append(pageSetupXml())
                .append("<w:pgNumType w:fmt=\"lowerRoman\" w:start=\"1\"/>")
                .append("<w:headerReference w:type=\"default\" r:id=\"rId5\"/>")
                .append("<w:footerReference w:type=\"default\" r:id=\"rId7\"/>")
                .append("</w:sectPr></w:pPr></w:p>\n");
    }

    private String mainBodyFinalSectPr() {
        return "<w:sectPr>"
                + pageSetupXml()
                + "<w:pgNumType w:fmt=\"decimal\" w:start=\"1\"/>"
                + "<w:headerReference w:type=\"default\" r:id=\"rId8\"/>"
                + "<w:footerReference w:type=\"default\" r:id=\"rId9\"/>"
                + "</w:sectPr>";
    }

    /** Khổ giấy A4, lề chuẩn UTE - ĐH Đà Nẵng: Trái 3.0cm, Phải 2.0cm, Trên 2.0cm, Dưới 2.0cm. */
    private String pageSetupXml() {
        return "<w:pgSz w:w=\"11906\" w:h=\"16838\"/>"
                + "<w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" w:left=\"1701\" "
                + "w:header=\"567\" w:footer=\"567\" w:gutter=\"0\"/>";
    }

    public void addPageBreak() {
        body.append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>\n");
    }

    public void addEmptyLine(int sizeHalfPt) {
        body.append("<w:p><w:pPr><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/><w:ind w:firstLine=\"0\"/></w:pPr>")
                .append("<w:r><w:rPr><w:sz w:val=\"").append(sizeHalfPt).append("\"/><w:szCs w:val=\"").append(sizeHalfPt)
                .append("\"/></w:rPr><w:t> </w:t></w:r></w:p>\n");
    }

    // ==================== COVER & CUSTOM PARAGRAPHS ====================

    public void addCenteredLine(String text, int fontSizePt, boolean bold, boolean italic, String hexColor, int beforePt, int afterPt) {
        int sz = fontSizePt * 2;
        body.append("<w:p><w:pPr>")
                .append("<w:jc w:val=\"center\"/>")
                .append("<w:ind w:firstLine=\"0\"/>")
                .append("<w:spacing w:before=\"").append(beforePt * 20).append("\" w:after=\"").append(afterPt * 20)
                .append("\" w:line=\"276\" w:lineRule=\"auto\"/>")
                .append("</w:pPr>")
                .append(runXml(text, sz, bold, italic, hexColor, null))
                .append("</w:p>\n");
    }

    public void addCoverDivider() {
        body.append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/>")
                .append("<w:spacing w:before=\"40\" w:after=\"120\" w:line=\"240\" w:lineRule=\"auto\"/>")
                .append("</w:pPr>")
                .append(runXml("───────────────", 26, true, false, "0F4C81", null))
                .append("</w:p>\n");
    }

    public void addPlaceholderBox(String title, String hint) {
        body.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"9071\" w:type=\"dxa\"/>")
                .append("<w:jc w:val=\"center\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"dashed\" w:sz=\"8\" w:space=\"0\" w:color=\"B45309\"/>")
                .append("<w:left w:val=\"dashed\" w:sz=\"8\" w:space=\"0\" w:color=\"B45309\"/>")
                .append("<w:bottom w:val=\"dashed\" w:sz=\"8\" w:space=\"0\" w:color=\"B45309\"/>")
                .append("<w:right w:val=\"dashed\" w:sz=\"8\" w:space=\"0\" w:color=\"B45309\"/>")
                .append("</w:tblBorders>")
                .append("<w:tblCellMar><w:top w:w=\"140\" w:type=\"dxa\"/><w:bottom w:w=\"140\" w:type=\"dxa\"/>")
                .append("<w:left w:w=\"180\" w:type=\"dxa\"/><w:right w:w=\"180\" w:type=\"dxa\"/></w:tblCellMar>")
                .append("</w:tblPr><w:tblGrid><w:gridCol w:w=\"9071\"/></w:tblGrid>")
                .append("<w:tr><w:trPr><w:cantSplit/></w:trPr><w:tc><w:tcPr><w:tcW w:w=\"9071\" w:type=\"dxa\"/>")
                .append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"FFFBEB\"/></w:tcPr>")
                .append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/><w:spacing w:before=\"0\" w:after=\"60\" w:line=\"260\" w:lineRule=\"auto\"/></w:pPr>")
                .append(runXml(title, 24, true, false, "92400E", null)).append("</w:p>")
                .append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"260\" w:lineRule=\"auto\"/></w:pPr>")
                .append(runXml(hint, 22, false, true, "78350F", null)).append("</w:p>")
                .append("</w:tc></w:tr></w:tbl>\n");
        addEmptyLine(12);
    }

    /** Hộp ghi chú thanh lịch (Callout box màu xanh ngọc nhạt). */
    public void addNoteBox(String label, String content) {
        body.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"9071\" w:type=\"dxa\"/>")
                .append("<w:jc w:val=\"center\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"99D5CC\"/>")
                .append("<w:left w:val=\"single\" w:sz=\"24\" w:space=\"0\" w:color=\"0F766E\"/>")
                .append("<w:bottom w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"99D5CC\"/>")
                .append("<w:right w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"99D5CC\"/>")
                .append("</w:tblBorders>")
                .append("<w:tblCellMar><w:top w:w=\"110\" w:type=\"dxa\"/><w:bottom w:w=\"110\" w:type=\"dxa\"/>")
                .append("<w:left w:w=\"160\" w:type=\"dxa\"/><w:right w:w=\"140\" w:type=\"dxa\"/></w:tblCellMar>")
                .append("</w:tblPr><w:tblGrid><w:gridCol w:w=\"9071\"/></w:tblGrid>")
                .append("<w:tr><w:trPr><w:cantSplit/></w:trPr><w:tc><w:tcPr><w:tcW w:w=\"9071\" w:type=\"dxa\"/>")
                .append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"F0FDFA\"/></w:tcPr>")
                .append("<w:p><w:pPr><w:jc w:val=\"both\"/><w:ind w:firstLine=\"0\"/><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"288\" w:lineRule=\"auto\"/></w:pPr>")
                .append(runXml(label + " ", 24, true, false, "0F766E", null))
                .append(runXml(content, 24, false, true, "1E293B", null))
                .append("</w:p></w:tc></w:tr></w:tbl>\n");
        addEmptyLine(10);
    }

    // ==================== HEADINGS & BODY TEXT ====================

    /** Tiêu đề chương/phần lớn (Heading 1 — tự động xuất hiện trong Mục lục cấp 1). */
    public void addHeading1(String text, boolean pageBreakBefore) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/>");
        if (pageBreakBefore) {
            body.append("<w:pageBreakBefore/>");
        } else {
            body.append("<w:pageBreakBefore w:val=\"0\"/>");
        }
        body.append("</w:pPr>")
                .append(runXml(text, 28, true, false, "000000", null))
                .append("</w:p>\n");
    }

    /** Tiêu đề phần mở đầu không đưa vào TOC hoặc có đưa vào TOC (mặc định dùng Heading1 không ngắt trang kép). */
    public void addFrontMatterTitle(String text, boolean includeInToc, boolean pageBreakBefore) {
        if (includeInToc) {
            addHeading1(text, pageBreakBefore);
        } else {
            body.append("<w:p><w:pPr>");
            if (pageBreakBefore) body.append("<w:pageBreakBefore/>");
            body.append("<w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/>")
                    .append("<w:spacing w:before=\"120\" w:after=\"240\" w:line=\"288\" w:lineRule=\"auto\"/>")
                    .append("</w:pPr>")
                    .append(runXml(text, 28, true, false, "000000", null))
                    .append("</w:p>\n");
        }
    }

    /** Tiểu mục cấp 1 (Heading 2 — e.g. 1.1. Đặt vấn đề). */
    public void addHeading2(String text) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading2\"/></w:pPr>")
                .append(runXml(text.replace("`", ""), 26, true, false, "000000", null))
                .append("</w:p>\n");
    }

    /** Tiểu mục cấp 2 (Heading 3 — e.g. 2.4.1. Sơ đồ ERD). */
    public void addHeading3(String text) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading3\"/></w:pPr>")
                .append(runXml(text.replace("`", ""), 26, true, true, "000000", null))
                .append("</w:p>\n");
    }

    /** Đoạn văn bản chuẩn: Times New Roman 13pt, căn đều hai bên, thụt đầu dòng 1.0cm, giãn dòng 1.3. */
    public void addParagraph(String text) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Normal\"/></w:pPr>")
                .append(renderRichTextRuns(text, 26, "000000"))
                .append("</w:p>\n");
    }

    /** Đoạn văn không thụt đầu dòng (dùng cho ghi chú, chữ ký, hoặc dẫn nhập bảng). */
    public void addParagraphNoIndent(String text, String align) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Normal\"/><w:jc w:val=\"").append(align)
                .append("\"/><w:ind w:firstLine=\"0\"/></w:pPr>")
                .append(renderRichTextRuns(text, 26, "000000"))
                .append("</w:p>\n");
    }

    /** Mục danh sách gạch đầu dòng (hỗ trợ **in đậm** và `code` inline). */
    public void addBullet(String text) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Normal\"/>")
                .append("<w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"1\"/></w:numPr>")
                .append("<w:spacing w:before=\"0\" w:after=\"80\" w:line=\"312\" w:lineRule=\"auto\"/>")
                .append("</w:pPr>")
                .append(renderRichTextRuns(text, 26, "000000"))
                .append("</w:p>\n");
    }

    /** Mục danh sách con cấp 2. */
    public void addSubBullet(String text) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Normal\"/>")
                .append("<w:numPr><w:ilvl w:val=\"1\"/><w:numId w:val=\"1\"/></w:numPr>")
                .append("<w:spacing w:before=\"0\" w:after=\"60\" w:line=\"312\" w:lineRule=\"auto\"/>")
                .append("</w:pPr>")
                .append(renderRichTextRuns(text, 26, "000000"))
                .append("</w:p>\n");
    }

    /** Mục danh sách đánh số ([1], [2]...) dùng cho Tài liệu tham khảo — căn trái tránh giãn chữ trước URL dài. */
    public void addReferenceItem(String indexTag, String text) {
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Normal\"/><w:jc w:val=\"left\"/>")
                .append("<w:ind w:left=\"567\" w:hanging=\"567\"/>")
                .append("<w:spacing w:before=\"0\" w:after=\"100\" w:line=\"300\" w:lineRule=\"auto\"/>")
                .append("</w:pPr>")
                .append(runXml(indexTag + " ", 26, true, false, "000000", null))
                .append(renderRichTextRuns(text, 26, "000000"))
                .append("</w:p>\n");
    }

    /**
     * Phân tích cú pháp nhẹ trong đoạn văn (hỗ trợ cả `code` lồng bên trong **bold**):
     * - **text** -> in đậm
     * - *text* -> in nghiêng
     * - `code` -> font Consolas màu xanh đậm #0F4C81
     * - [[placeholder]] -> in đậm nghiêng màu đỏ đậm #B91C1C
     */
    private String renderRichTextRuns(String text, int baseSz, String baseColor) {
        return renderRichTextRuns(text, baseSz, baseColor, false);
    }

    private String renderRichTextRuns(String text, int baseSz, String baseColor, boolean forceBold) {
        StringBuilder sb = new StringBuilder();
        int i = 0, n = text.length();
        while (i < n) {
            if (text.startsWith("[[", i)) {
                int end = text.indexOf("]]", i + 2);
                if (end > i) {
                    sb.append(runXml("[" + text.substring(i + 2, end) + "]", baseSz, true, true, "B91C1C", null));
                    i = end + 2;
                    continue;
                }
            }
            if (!forceBold && text.startsWith("**", i)) {
                int end = text.indexOf("**", i + 2);
                if (end > i) {
                    sb.append(renderRichTextRuns(text.substring(i + 2, end), baseSz, baseColor, true));
                    i = end + 2;
                    continue;
                }
            }
            if (text.charAt(i) == '*' && !text.startsWith("**", i)) {
                int end = text.indexOf('*', i + 1);
                if (end > i + 1) {
                    sb.append(runXml(text.substring(i + 1, end), baseSz, forceBold, true, baseColor, null));
                    i = end + 1;
                    continue;
                }
            }
            if (text.charAt(i) == '`') {
                int end = text.indexOf('`', i + 1);
                if (end > i) {
                    sb.append(runXml(text.substring(i + 1, end), Math.max(16, baseSz - 4), forceBold, false, "0F4C81", "Consolas"));
                    i = end + 1;
                    continue;
                }
            }
            int nextSpecial = n;
            int p1 = text.indexOf('*', i);
            int p2 = text.indexOf('`', i);
            int p3 = text.indexOf("[[", i);
            if (p1 >= 0 && p1 < nextSpecial) nextSpecial = p1;
            if (p2 >= 0 && p2 < nextSpecial) nextSpecial = p2;
            if (p3 >= 0 && p3 < nextSpecial) nextSpecial = p3;
            if (nextSpecial == i) nextSpecial = i + 1;
            sb.append(runXml(text.substring(i, nextSpecial), baseSz, forceBold, false, baseColor, null));
            i = nextSpecial;
        }
        return sb.toString();
    }

    private String runXml(String text, int szHalfPt, boolean bold, boolean italic, String colorHex, String fontOverride) {
        StringBuilder r = new StringBuilder("<w:r><w:rPr>");
        if (fontOverride != null) {
            r.append("<w:rFonts w:ascii=\"").append(fontOverride).append("\" w:hAnsi=\"").append(fontOverride)
                    .append("\" w:cs=\"").append(fontOverride).append("\"/>");
        }
        if (bold) r.append("<w:b/><w:bCs/>");
        if (italic) r.append("<w:i/><w:iCs/>");
        if (colorHex != null) r.append("<w:color w:val=\"").append(colorHex).append("\"/>");
        r.append("<w:sz w:val=\"").append(szHalfPt).append("\"/><w:szCs w:val=\"").append(szHalfPt).append("\"/>");
        r.append("</w:rPr><w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r>");
        return r.toString();
    }

    // ==================== TOC & LIST OF TABLES / FIGURES FIELDS ====================

    public void addTocField() {
        addWordFieldParagraph("TOC \\o \"1-3\" \\h \\z \\u",
                "[Mục lục tự động — sẽ được Microsoft Word cập nhật số trang thực tế]");
    }

    public void addListOfTablesField() {
        addWordFieldParagraph("TOC \\h \\z \\c \"Bang\"",
                "[Danh mục bảng biểu tự động — sẽ được Microsoft Word cập nhật số trang thực tế]");
    }

    public void addListOfFiguresField() {
        addWordFieldParagraph("TOC \\h \\z \\c \"Hinh\"",
                "[Danh mục hình ảnh tự động — sẽ được Microsoft Word cập nhật số trang thực tế]");
    }

    private void addWordFieldParagraph(String instruction, String placeholder) {
        body.append("<w:p><w:pPr><w:ind w:firstLine=\"0\"/><w:spacing w:before=\"0\" w:after=\"120\"/></w:pPr>")
                .append("<w:r><w:fldChar w:fldCharType=\"begin\" w:dirty=\"true\"/></w:r>")
                .append("<w:r><w:instrText xml:space=\"preserve\"> ").append(esc(instruction)).append(" </w:instrText></w:r>")
                .append("<w:r><w:fldChar w:fldCharType=\"separate\"/></w:r>")
                .append(runXml(placeholder, 24, false, true, "64748B", null))
                .append("<w:r><w:fldChar w:fldCharType=\"end\"/></w:r>")
                .append("</w:p>\n");
    }

    // ==================== CAPTIONS (SEQ Bang / SEQ Hinh) ====================

    /** Tên bảng đặt phía trên bảng (in đậm, căn giữa, dùng SEQ Bang cho Danh mục bảng biểu tự động). */
    public void addTableCaption(String title) {
        tableCaptionSeq++;
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Caption\"/><w:jc w:val=\"center\"/><w:keepNext/>")
                .append("<w:spacing w:before=\"140\" w:after=\"80\" w:line=\"260\" w:lineRule=\"auto\"/></w:pPr>")
                .append(runXml("Bảng ", 24, true, false, "000000", null))
                .append("<w:r><w:rPr><w:b/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:fldChar w:fldCharType=\"begin\"/></w:r>")
                .append("<w:r><w:rPr><w:b/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:instrText xml:space=\"preserve\"> SEQ Bang \\* ARABIC </w:instrText></w:r>")
                .append("<w:r><w:rPr><w:b/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:fldChar w:fldCharType=\"separate\"/></w:r>")
                .append(runXml(String.valueOf(tableCaptionSeq), 24, true, false, "000000", null))
                .append("<w:r><w:rPr><w:b/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:fldChar w:fldCharType=\"end\"/></w:r>")
                .append(runXml(": " + title, 24, true, false, "000000", null))
                .append("</w:p>\n");
    }

    /** Tên hình đặt phía dưới hình (in nghiêng, căn giữa, dùng SEQ Hinh cho Danh mục hình ảnh tự động). */
    public void addFigureCaption(String title) {
        addFigureCaption(title, false);
    }

    public void addFigureCaption(String title, boolean keepWithNext) {
        figureCaptionSeq++;
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Caption\"/><w:jc w:val=\"center\"/>");
        if (keepWithNext) {
            body.append("<w:keepNext/>");
        }
        body.append("<w:spacing w:before=\"60\" w:after=\"").append(keepWithNext ? "80" : "160")
                .append("\" w:line=\"260\" w:lineRule=\"auto\"/></w:pPr>")
                .append(runXml("Hình ", 24, true, true, "000000", null))
                .append("<w:r><w:rPr><w:b/><w:i/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:fldChar w:fldCharType=\"begin\"/></w:r>")
                .append("<w:r><w:rPr><w:b/><w:i/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:instrText xml:space=\"preserve\"> SEQ Hinh \\* ARABIC </w:instrText></w:r>")
                .append("<w:r><w:rPr><w:b/><w:i/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:fldChar w:fldCharType=\"separate\"/></w:r>")
                .append(runXml(String.valueOf(figureCaptionSeq), 24, true, true, "000000", null))
                .append("<w:r><w:rPr><w:b/><w:i/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:fldChar w:fldCharType=\"end\"/></w:r>")
                .append(runXml(": " + title, 24, false, true, "000000", null))
                .append("</w:p>\n");
    }

    // ==================== TABLES ====================

    /**
     * Bảng học thuật tiêu chuẩn: lặp tiêu đề khi sang trang (tblHeader), không tách đôi dòng (cantSplit),
     * độ rộng chuẩn 16.0 cm (9071 twips).
     */
    public void addTable(String[] headers, List<String[]> rows, int[] colWidthPercents, int fontSizePt) {
        addTable(headers, rows, colWidthPercents, fontSizePt, false);
    }

    public void addTable(String[] headers, List<String[]> rows, int[] colWidthPercents, int fontSizePt, boolean keepAllRowsTogether) {
        int totalTwips = 9071; // 16.0 cm
        int[] colTwips = new int[headers.length];
        int sum = 0;
        for (int i = 0; i < headers.length; i++) {
            colTwips[i] = (i == headers.length - 1) ? (totalTwips - sum) : (totalTwips * colWidthPercents[i] / 100);
            sum += colTwips[i];
        }

        body.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"").append(totalTwips).append("\" w:type=\"dxa\"/>")
                .append("<w:jc w:val=\"center\"/>")
                .append("<w:tblLayout w:type=\"fixed\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"single\" w:sz=\"8\" w:space=\"0\" w:color=\"0F766E\"/>")
                .append("<w:bottom w:val=\"single\" w:sz=\"8\" w:space=\"0\" w:color=\"0F766E\"/>")
                .append("<w:left w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("<w:right w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("<w:insideH w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("<w:insideV w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("</w:tblBorders>")
                .append("<w:tblCellMar><w:top w:w=\"55\" w:type=\"dxa\"/><w:bottom w:w=\"55\" w:type=\"dxa\"/>")
                .append("<w:left w:w=\"75\" w:type=\"dxa\"/><w:right w:w=\"75\" w:type=\"dxa\"/></w:tblCellMar>")
                .append("</w:tblPr><w:tblGrid>");
        for (int w : colTwips) body.append("<w:gridCol w:w=\"").append(w).append("\"/>");
        body.append("</w:tblGrid>");

        // Header row (luôn dính kèm dòng dữ liệu đầu tiên bằng keepNext để không bị trơ trọi cuối trang)
        int sz = fontSizePt * 2;
        body.append("<w:tr><w:trPr><w:tblHeader/><w:cantSplit/></w:trPr>");
        for (int i = 0; i < headers.length; i++) {
            body.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(colTwips[i]).append("\" w:type=\"dxa\"/>")
                    .append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"0F766E\"/>")
                    .append("<w:vAlign w:val=\"center\"/></w:tcPr>")
                    .append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/><w:keepNext/><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr>")
                    .append(runXml(headers[i], sz, true, false, "FFFFFF", null))
                    .append("</w:p></w:tc>");
        }
        body.append("</w:tr>");

        // Data rows
        for (int rIdx = 0; rIdx < rows.size(); rIdx++) {
            String[] row = rows.get(rIdx);
            String fill = (rIdx % 2 == 1) ? "F8FAFC" : "FFFFFF";
            body.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
            for (int c = 0; c < headers.length; c++) {
                String val = (c < row.length && row[c] != null) ? row[c] : "";
                String jc = (c == 0 && val.length() <= 6) ? "center" : "left";
                body.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(colTwips[c]).append("\" w:type=\"dxa\"/>")
                        .append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"").append(fill).append("\"/>")
                        .append("<w:vAlign w:val=\"center\"/></w:tcPr>");
                String[] lines = val.split("\n");
                boolean keepRowNext = keepAllRowsTogether && rIdx < rows.size() - 1;
                for (int li = 0; li < lines.length; li++) {
                    body.append("<w:p><w:pPr><w:jc w:val=\"").append(jc)
                            .append("\"/><w:ind w:firstLine=\"0\"/>");
                    if (keepRowNext) {
                        body.append("<w:keepNext/>");
                    }
                    body.append("<w:spacing w:before=\"0\" w:after=\"")
                            .append(li == lines.length - 1 ? "0" : "40")
                            .append("\" w:line=\"250\" w:lineRule=\"auto\"/></w:pPr>")
                            .append(renderRichTextRuns(lines[li], sz, "0F172A"))
                            .append("</w:p>");
                }
                body.append("</w:tc>");
            }
            body.append("</w:tr>");
        }

        body.append("</w:tbl>\n");
        addEmptyLine(10);
    }

    /** Bảng không viền 2 cột cho thông tin trang bìa hoặc khối chữ ký. */
    public void addBorderlessKeyValueTable(List<String[]> pairs, int leftPct, int fontSizePt, int indentLeftTwips) {
        int totalTwips = 9071 - indentLeftTwips;
        int w1 = totalTwips * leftPct / 100;
        int w2 = totalTwips - w1;
        int sz = fontSizePt * 2;
        body.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"").append(totalTwips).append("\" w:type=\"dxa\"/>")
                .append("<w:tblInd w:w=\"").append(indentLeftTwips).append("\" w:type=\"dxa\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"none\"/><w:left w:val=\"none\"/><w:bottom w:val=\"none\"/>")
                .append("<w:right w:val=\"none\"/><w:insideH w:val=\"none\"/><w:insideV w:val=\"none\"/>")
                .append("</w:tblBorders>")
                .append("<w:tblCellMar><w:top w:w=\"45\" w:type=\"dxa\"/><w:bottom w:w=\"45\" w:type=\"dxa\"/>")
                .append("<w:left w:w=\"60\" w:type=\"dxa\"/><w:right w:w=\"60\" w:type=\"dxa\"/></w:tblCellMar>")
                .append("</w:tblPr><w:tblGrid><w:gridCol w:w=\"").append(w1).append("\"/><w:gridCol w:w=\"").append(w2).append("\"/></w:tblGrid>");
        for (String[] pair : pairs) {
            body.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>")
                    .append("<w:tc><w:tcPr><w:tcW w:w=\"").append(w1).append("\" w:type=\"dxa\"/></w:tcPr>")
                    .append("<w:p><w:pPr><w:jc w:val=\"left\"/><w:ind w:firstLine=\"0\"/><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"276\" w:lineRule=\"auto\"/></w:pPr>")
                    .append(renderRichTextRuns(pair[0], sz, "000000")).append("</w:p></w:tc>")
                    .append("<w:tc><w:tcPr><w:tcW w:w=\"").append(w2).append("\" w:type=\"dxa\"/></w:tcPr>")
                    .append("<w:p><w:pPr><w:jc w:val=\"left\"/><w:ind w:firstLine=\"0\"/><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"276\" w:lineRule=\"auto\"/></w:pPr>")
                    .append(renderRichTextRuns(pair[1], sz, "000000")).append("</w:p></w:tc>")
                    .append("</w:tr>");
        }
        body.append("</w:tbl>\n");
    }

    // ==================== CODE BLOCK ====================

    public void addCodeBlock(String title, String code) {
        body.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"9071\" w:type=\"dxa\"/>")
                .append("<w:jc w:val=\"center\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("<w:left w:val=\"single\" w:sz=\"18\" w:space=\"0\" w:color=\"334155\"/>")
                .append("<w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("<w:right w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("</w:tblBorders>")
                .append("<w:tblCellMar><w:top w:w=\"80\" w:type=\"dxa\"/><w:bottom w:w=\"80\" w:type=\"dxa\"/>")
                .append("<w:left w:w=\"140\" w:type=\"dxa\"/><w:right w:w=\"120\" w:type=\"dxa\"/></w:tblCellMar>")
                .append("</w:tblPr><w:tblGrid><w:gridCol w:w=\"9071\"/></w:tblGrid>");

        if (title != null && !title.isEmpty()) {
            body.append("<w:tr><w:trPr><w:cantSplit/></w:trPr><w:tc><w:tcPr><w:tcW w:w=\"9071\" w:type=\"dxa\"/>")
                    .append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"E2E8F0\"/></w:tcPr>")
                    .append("<w:p><w:pPr><w:keepNext/><w:ind w:firstLine=\"0\"/><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"220\" w:lineRule=\"auto\"/></w:pPr>")
                    .append(runXml(title, 20, true, false, "1E293B", "Consolas"))
                    .append("</w:p></w:tc></w:tr>");
        }

        body.append("<w:tr><w:trPr><w:cantSplit/></w:trPr><w:tc><w:tcPr><w:tcW w:w=\"9071\" w:type=\"dxa\"/>")
                .append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"F8FAFC\"/></w:tcPr>");
        String[] lines = code.replace("\r\n", "\n").split("\n", -1);
        for (String line : lines) {
            body.append("<w:p><w:pPr><w:jc w:val=\"left\"/><w:ind w:firstLine=\"0\"/>")
                    .append("<w:spacing w:before=\"0\" w:after=\"0\" w:line=\"220\" w:lineRule=\"auto\"/></w:pPr>")
                    .append(runXml(line.isEmpty() ? " " : line, 19, false, false, "0F172A", "Consolas"))
                    .append("</w:p>");
        }
        body.append("</w:tc></w:tr></w:tbl>\n");
        addEmptyLine(10);
    }

    // ==================== IMAGES & SCREENSHOT GRIDS ====================

    private String registerImage(File imageFile) throws IOException {
        if (!imageFile.exists()) {
            throw new FileNotFoundException("Không tìm thấy tệp ảnh: " + imageFile.getAbsolutePath());
        }
        String relId = "rId" + (nextRelId++);
        String ext = imageFile.getName().toLowerCase().endsWith(".jpg") ? "jpg" : "png";
        String target = "media/img" + (mediaItems.size() + 1) + "." + ext;
        mediaItems.add(new MediaItem(relId, "word/" + target, target, imageFile));
        return relId;
    }

    /** Chèn 1 ảnh duy nhất căn giữa (dùng cho Sơ đồ kỹ thuật độ phân giải cao), tự giữ đúng tỷ lệ khung hình. */
    public void addSingleImage(File imageFile, double maxWidthCm, double maxHeightCm, String captionTitle) throws IOException {
        BufferedImage bi = ImageIO.read(imageFile);
        if (bi == null) throw new IOException("Không đọc được ảnh: " + imageFile.getAbsolutePath());
        String relId = registerImage(imageFile);

        double ratio = (double) bi.getWidth() / (double) bi.getHeight();
        double wCm = maxWidthCm;
        double hCm = wCm / ratio;
        if (hCm > maxHeightCm) {
            hCm = maxHeightCm;
            wCm = hCm * ratio;
        }

        body.append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/><w:keepNext/>")
                .append("<w:spacing w:before=\"120\" w:after=\"60\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr>")
                .append(drawingRunXml(relId, imageFile.getName(), (long) (wCm * EMU_PER_CM), (long) (hCm * EMU_PER_CM)))
                .append("</w:p>\n");
        if (captionTitle != null && !captionTitle.isEmpty()) {
            addFigureCaption(captionTitle);
        }
    }

    /**
     * Chèn lưới 2 hoặc 3 ảnh giao diện điện thoại đứng cạnh nhau trong bảng không viền cân đối,
     * kèm nhãn phụ bên dưới từng màn hình và 1 Caption chuẩn chung cho cả cụm.
     */
    public void addMobileScreenGrid(File[] files, String[] subLabels, double maxImgHeightCm, String captionTitle) throws IOException {
        addMobileScreenGrid(files, subLabels, maxImgHeightCm, captionTitle, false);
    }

    public void addMobileScreenGrid(File[] files, String[] subLabels, double maxImgHeightCm, String captionTitle, boolean keepCaptionWithNext) throws IOException {
        int cols = files.length;
        int totalTwips = 9071;
        int colTwips = totalTwips / cols;
        double maxImgWidthCm = (15.6 / cols) - 0.55;

        body.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"").append(totalTwips).append("\" w:type=\"dxa\"/>")
                .append("<w:jc w:val=\"center\"/>")
                .append("<w:tblLayout w:type=\"fixed\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"none\"/><w:left w:val=\"none\"/><w:bottom w:val=\"none\"/>")
                .append("<w:right w:val=\"none\"/><w:insideH w:val=\"none\"/><w:insideV w:val=\"none\"/>")
                .append("</w:tblBorders>")
                .append("<w:tblCellMar><w:top w:w=\"60\" w:type=\"dxa\"/><w:bottom w:w=\"40\" w:type=\"dxa\"/>")
                .append("<w:left w:w=\"60\" w:type=\"dxa\"/><w:right w:w=\"60\" w:type=\"dxa\"/></w:tblCellMar>")
                .append("</w:tblPr><w:tblGrid>");
        for (int i = 0; i < cols; i++) body.append("<w:gridCol w:w=\"").append(colTwips).append("\"/>");
        body.append("</w:tblGrid>");

        // Row 1: Images
        body.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
        for (int i = 0; i < cols; i++) {
            BufferedImage bi = ImageIO.read(files[i]);
            String relId = registerImage(files[i]);
            double ratio = (double) bi.getWidth() / (double) bi.getHeight();
            double hCm = maxImgHeightCm;
            double wCm = hCm * ratio;
            if (wCm > maxImgWidthCm) {
                wCm = maxImgWidthCm;
                hCm = wCm / ratio;
            }
            body.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(colTwips).append("\" w:type=\"dxa\"/><w:vAlign w:val=\"bottom\"/></w:tcPr>")
                    .append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/><w:keepNext/>")
                    .append("<w:spacing w:before=\"0\" w:after=\"40\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr>")
                    .append(drawingRunXml(relId, files[i].getName(), (long) (wCm * EMU_PER_CM), (long) (hCm * EMU_PER_CM)))
                    .append("</w:p></w:tc>");
        }
        body.append("</w:tr>");

        // Row 2: Sub-labels
        body.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
        for (int i = 0; i < cols; i++) {
            String lbl = (subLabels != null && i < subLabels.length) ? subLabels[i] : "";
            body.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(colTwips).append("\" w:type=\"dxa\"/></w:tcPr>")
                    .append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/><w:keepNext/>")
                    .append("<w:spacing w:before=\"0\" w:after=\"40\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr>")
                    .append(runXml(lbl, 22, false, true, "334155", null))
                    .append("</w:p></w:tc>");
        }
        body.append("</w:tr></w:tbl>\n");

        if (captionTitle != null && !captionTitle.isEmpty()) {
            addFigureCaption(captionTitle, keepCaptionWithNext);
        }
    }

    private String drawingRunXml(String relId, String imgName, long cx, long cy) {
        int id = nextDocPrId++;
        return "<w:r><w:drawing>"
                + "<wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\" "
                + "xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\">"
                + "<wp:extent cx=\"" + cx + "\" cy=\"" + cy + "\"/>"
                + "<wp:effectExtent l=\"0\" t=\"0\" r=\"0\" b=\"0\"/>"
                + "<wp:docPr id=\"" + id + "\" name=\"Picture " + id + "\" descr=\"" + esc(imgName) + "\"/>"
                + "<wp:cNvGraphicFramePr><a:graphicFrameLocks xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>"
                + "<a:graphic xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\">"
                + "<a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">"
                + "<pic:pic xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">"
                + "<pic:nvPicPr><pic:cNvPr id=\"" + id + "\" name=\"" + esc(imgName) + "\"/><pic:cNvPicPr/></pic:nvPicPr>"
                + "<pic:blipFill><a:blip r:embed=\"" + relId + "\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"/>"
                + "<a:stretch><a:fillRect/></a:stretch></pic:blipFill>"
                + "<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"" + cx + "\" cy=\"" + cy + "\"/></a:xfrm>"
                + "<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom>"
                + "<a:ln w=\"6350\"><a:solidFill><a:srgbClr val=\"CBD5E1\"/></a:solidFill></a:ln>"
                + "</pic:spPr>"
                + "</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r>";
    }

    // ==================== PACKAGE ASSEMBLY (.docx ZIP) ====================

    public void save(File outFile) throws IOException {
        if (outFile.getParentFile() != null && !outFile.getParentFile().exists()) {
            outFile.getParentFile().mkdirs();
        }
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outFile))) {
            writeXml(zos, "[Content_Types].xml", buildContentTypes());
            writeXml(zos, "_rels/.rels", buildRootRels());
            writeXml(zos, "word/_rels/document.xml.rels", buildDocumentRels());
            writeXml(zos, "word/styles.xml", buildStylesXml());
            writeXml(zos, "word/numbering.xml", buildNumberingXml());
            writeXml(zos, "word/settings.xml", buildSettingsXml());
            writeXml(zos, "word/header_empty.xml", buildEmptyHeaderFooterXml("hdr"));
            writeXml(zos, "word/footer_empty.xml", buildEmptyHeaderFooterXml("ftr"));
            writeXml(zos, "word/footer_roman.xml", buildPageNumberFooterXml(false));
            writeXml(zos, "word/header_main.xml", buildMainHeaderXml());
            writeXml(zos, "word/footer_main.xml", buildPageNumberFooterXml(true));
            writeXml(zos, "word/document.xml", buildDocumentXml());

            for (MediaItem item : mediaItems) {
                ZipEntry entry = new ZipEntry(item.zipPath);
                zos.putNextEntry(entry);
                Files.copy(item.sourceFile.toPath(), zos);
                zos.closeEntry();
            }
        }
    }

    private void writeXml(ZipOutputStream zos, String path, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(path));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private String buildContentTypes() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Default Extension=\"png\" ContentType=\"image/png\"/>"
                + "<Default Extension=\"jpg\" ContentType=\"image/jpeg\"/>"
                + "<Default Extension=\"jpeg\" ContentType=\"image/jpeg\"/>"
                + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
                + "<Override PartName=\"/word/numbering.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml\"/>"
                + "<Override PartName=\"/word/settings.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml\"/>"
                + "<Override PartName=\"/word/header_empty.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml\"/>"
                + "<Override PartName=\"/word/footer_empty.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml\"/>"
                + "<Override PartName=\"/word/footer_roman.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml\"/>"
                + "<Override PartName=\"/word/header_main.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml\"/>"
                + "<Override PartName=\"/word/footer_main.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml\"/>"
                + "</Types>";
    }

    private String buildRootRels() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>"
                + "</Relationships>";
    }

    private String buildDocumentRels() {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
                .append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
                .append("<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
                .append("<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering\" Target=\"numbering.xml\"/>")
                .append("<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/settings\" Target=\"settings.xml\"/>")
                .append("<Relationship Id=\"rId5\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/header\" Target=\"header_empty.xml\"/>")
                .append("<Relationship Id=\"rId6\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer\" Target=\"footer_empty.xml\"/>")
                .append("<Relationship Id=\"rId7\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer\" Target=\"footer_roman.xml\"/>")
                .append("<Relationship Id=\"rId8\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/header\" Target=\"header_main.xml\"/>")
                .append("<Relationship Id=\"rId9\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer\" Target=\"footer_main.xml\"/>");
        for (MediaItem item : mediaItems) {
            sb.append("<Relationship Id=\"").append(item.relId)
                    .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"")
                    .append(item.target).append("\"/>");
        }
        sb.append("</Relationships>");
        return sb.toString();
    }

    private String buildDocumentXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" "
                + "xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\">"
                + "<w:body>\n"
                + body
                + mainBodyFinalSectPr()
                + "</w:body></w:document>";
    }

    private String buildSettingsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<w:settings xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:updateFields w:val=\"true\"/>"
                + "<w:defaultTabStop w:val=\"720\"/>"
                + "<w:characterSpacingControl w:val=\"doNotCompress\"/>"
                + "</w:settings>";
    }

    private String buildStylesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:docDefaults>"
                + "<w:rPrDefault><w:rPr>"
                + "<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:cs=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>"
                + "<w:sz w:val=\"26\"/><w:szCs w:val=\"26\"/>"
                + "<w:lang w:val=\"vi-VN\" w:eastAsia=\"vi-VN\" w:bidi=\"ar-SA\"/>"
                + "</w:rPr></w:rPrDefault>"
                + "<w:pPrDefault><w:pPr><w:spacing w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr></w:pPrDefault>"
                + "</w:docDefaults>"
                + "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\">"
                + "<w:name w:val=\"Normal\"/><w:qFormat/>"
                + "<w:pPr><w:jc w:val=\"both\"/><w:ind w:firstLine=\"567\"/><w:spacing w:before=\"0\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>"
                + "<w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:cs=\"Times New Roman\"/><w:sz w:val=\"26\"/><w:szCs w:val=\"26\"/></w:rPr>"
                + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\">"
                + "<w:name w:val=\"heading 1\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"Normal\"/><w:qFormat/>"
                + "<w:pPr><w:keepNext/><w:keepLines/><w:pageBreakBefore/><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/>"
                + "<w:spacing w:before=\"120\" w:after=\"240\" w:line=\"288\" w:lineRule=\"auto\"/><w:outlineLvl w:val=\"0\"/></w:pPr>"
                + "<w:rPr><w:b/><w:bCs/><w:sz w:val=\"28\"/><w:szCs w:val=\"28\"/></w:rPr>"
                + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Heading2\">"
                + "<w:name w:val=\"heading 2\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"Normal\"/><w:qFormat/>"
                + "<w:pPr><w:keepNext/><w:keepLines/><w:jc w:val=\"left\"/><w:ind w:firstLine=\"0\"/>"
                + "<w:spacing w:before=\"200\" w:after=\"100\" w:line=\"288\" w:lineRule=\"auto\"/><w:outlineLvl w:val=\"1\"/></w:pPr>"
                + "<w:rPr><w:b/><w:bCs/><w:sz w:val=\"26\"/><w:szCs w:val=\"26\"/></w:rPr>"
                + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Heading3\">"
                + "<w:name w:val=\"heading 3\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"Normal\"/><w:qFormat/>"
                + "<w:pPr><w:keepNext/><w:keepLines/><w:jc w:val=\"left\"/><w:ind w:firstLine=\"0\"/>"
                + "<w:spacing w:before=\"140\" w:after=\"80\" w:line=\"288\" w:lineRule=\"auto\"/><w:outlineLvl w:val=\"2\"/></w:pPr>"
                + "<w:rPr><w:b/><w:bCs/><w:i/><w:iCs/><w:sz w:val=\"26\"/><w:szCs w:val=\"26\"/></w:rPr>"
                + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Caption\">"
                + "<w:name w:val=\"caption\"/><w:basedOn w:val=\"Normal\"/><w:qFormat/>"
                + "<w:pPr><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/><w:spacing w:before=\"80\" w:after=\"120\" w:line=\"260\" w:lineRule=\"auto\"/></w:pPr>"
                + "<w:rPr><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr>"
                + "</w:style>"
                + tocStyle("TOC1", "toc 1", 0, true)
                + tocStyle("TOC2", "toc 2", 340, false)
                + tocStyle("TOC3", "toc 3", 680, false)
                + tocStyle("TableofFigures", "table of figures", 0, false)
                + "</w:styles>";
    }

    private String tocStyle(String id, String name, int leftIndent, boolean bold) {
        return "<w:style w:type=\"paragraph\" w:styleId=\"" + id + "\">"
                + "<w:name w:val=\"" + name + "\"/><w:basedOn w:val=\"Normal\"/>"
                + "<w:pPr><w:jc w:val=\"left\"/><w:ind w:left=\"" + leftIndent + "\" w:firstLine=\"0\"/>"
                + "<w:spacing w:before=\"" + (bold ? "80" : "20") + "\" w:after=\"40\" w:line=\"276\" w:lineRule=\"auto\"/></w:pPr>"
                + "<w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:cs=\"Times New Roman\"/>"
                + (bold ? "<w:b/><w:bCs/>" : "")
                + "<w:sz w:val=\"26\"/><w:szCs w:val=\"26\"/></w:rPr>"
                + "</w:style>";
    }

    private String buildNumberingXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<w:numbering xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:abstractNum w:abstractNumId=\"0\">"
                + "<w:multiLevelType w:val=\"hybridMultilevel\"/>"
                + "<w:lvl w:ilvl=\"0\"><w:start w:val=\"1\"/><w:numFmt w:val=\"bullet\"/><w:lvlText w:val=\"•\"/><w:lvlJc w:val=\"left\"/>"
                + "<w:pPr><w:ind w:left=\"720\" w:hanging=\"300\"/></w:pPr>"
                + "<w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:hint=\"default\"/></w:rPr></w:lvl>"
                + "<w:lvl w:ilvl=\"1\"><w:start w:val=\"1\"/><w:numFmt w:val=\"bullet\"/><w:lvlText w:val=\"–\"/><w:lvlJc w:val=\"left\"/>"
                + "<w:pPr><w:ind w:left=\"1120\" w:hanging=\"280\"/></w:pPr>"
                + "<w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:hint=\"default\"/></w:rPr></w:lvl>"
                + "</w:abstractNum>"
                + "<w:num w:numId=\"1\"><w:abstractNumId w:val=\"0\"/></w:num>"
                + "</w:numbering>";
    }

    private String buildEmptyHeaderFooterXml(String tag) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<w:" + tag + " xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:p><w:pPr><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr></w:p>"
                + "</w:" + tag + ">";
    }

    private String buildMainHeaderXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<w:hdr xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:p><w:pPr><w:jc w:val=\"right\"/><w:ind w:firstLine=\"0\"/>"
                + "<w:pBdr><w:bottom w:val=\"single\" w:sz=\"4\" w:space=\"4\" w:color=\"CBD5E1\"/></w:pBdr>"
                + "<w:spacing w:before=\"0\" w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr>"
                + runXml("Báo cáo kết thúc học phần: Lập trình thiết bị di động — Ứng dụng Co-Study", 20, false, true, "475569", null)
                + "</w:p></w:hdr>";
    }

    private String buildPageNumberFooterXml(boolean topBorder) {
        String bdr = topBorder
                ? "<w:pBdr><w:top w:val=\"single\" w:sz=\"4\" w:space=\"4\" w:color=\"CBD5E1\"/></w:pBdr>"
                : "";
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
                + "<w:ftr xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:p><w:pPr><w:jc w:val=\"center\"/><w:ind w:firstLine=\"0\"/>" + bdr
                + "<w:spacing w:before=\"0\" w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr>"
                + "<w:r><w:rPr><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:fldChar w:fldCharType=\"begin\"/></w:r>"
                + "<w:r><w:rPr><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:instrText xml:space=\"preserve\"> PAGE </w:instrText></w:r>"
                + "<w:r><w:rPr><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:fldChar w:fldCharType=\"separate\"/></w:r>"
                + "<w:r><w:rPr><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:t>1</w:t></w:r>"
                + "<w:r><w:rPr><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:fldChar w:fldCharType=\"end\"/></w:r>"
                + "</w:p></w:ftr>";
    }
}
