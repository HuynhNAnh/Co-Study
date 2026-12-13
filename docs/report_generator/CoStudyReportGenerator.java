import java.io.File;

/**
 * Chương trình chính tạo tệp Word (.docx) Báo cáo kết thúc học phần Lập trình thiết bị di động
 * cho dự án Co-Study theo chuẩn Trường Đại học Sư phạm Kỹ thuật – Đại học Đà Nẵng (UTE - UDN).
 */
public class CoStudyReportGenerator {

    public static void main(String[] args) throws Exception {
        DocxXmlBuilder doc = new DocxXmlBuilder();

        // Section 1A & 1B: Bìa chính (viền kép) & Bìa phụ (viền đơn) — không đánh số trang
        ReportFrontAndCh1.writeCoverPages(doc);

        // Section 2: Phần mở đầu (Nhận xét GVHD, Lời cảm ơn, Cam đoan, Phân công, Mục lục, Danh mục) — số trang La Mã
        ReportFrontAndCh1.writeFrontMatter(doc);

        // Section 3: Nội dung chính — số trang Ả Rập bắt đầu từ 1, có Header
        ReportFrontAndCh1.writeIntroductionAndChapter1(doc);
        ReportCh2AndCh3.writeChapter2(doc);
        ReportCh2AndCh3.writeChapter3(doc);
        ReportCh4AndBack.writeChapter4AndBackMatter(doc);

        File output = new File("docs/Bao_cao_Co_Study_UTE_UDN.docx");
        doc.save(output);
        System.out.println("Đã tạo thành công tệp báo cáo Word thô tại: " + output.getAbsolutePath());
        System.out.println("Kích thước tệp: " + output.length() + " bytes");
    }
}
