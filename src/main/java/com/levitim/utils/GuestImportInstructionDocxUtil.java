package com.levitim.utils;

import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.apache.poi.util.Units;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Word (.docx) hướng dẫn nhập danh sách khách — bổ sung cho file Excel chỉ có bảng nhập liệu.
 */
public final class GuestImportInstructionDocxUtil {

    /** Gợi ý tiêu đề thư khi khách gửi lại (lọc Gmail / nhận diện). */
    public static final String REPLY_SUBJECT_PREFIX = "LeViTiM-KH-";

    private GuestImportInstructionDocxUtil() {
    }

    public static String replySubjectLine(String reservationId) {
        String rid = reservationId == null ? "" : reservationId.trim();
        return rid.isEmpty() ? REPLY_SUBJECT_PREFIX : REPLY_SUBJECT_PREFIX + rid;
    }

    public static void writeInstructionDocx(OutputStream out, String reservationId) throws IOException {
        String rid = reservationId == null ? "" : reservationId.trim();
        String subjectLine = replySubjectLine(rid);

        try (XWPFDocument doc = new XWPFDocument()) {
            renderBrandHeader(doc);
            paraCenter(doc, "HƯỚNG DẪN NHẬP DANH SÁCH KHÁCH", 13, "334155", true);
            blank(doc);

            if (!rid.isEmpty()) {
                XWPFParagraph p = doc.createParagraph();
                p.setSpacingAfter(120);
                XWPFRun r1 = p.createRun();
                r1.setText("Mã phiếu đặt phòng: ");
                r1.setBold(true);
                r1.setFontSize(11);
                r1.setFontFamily("Calibri");
                XWPFRun r2 = p.createRun();
                r2.setText(rid);
                r2.setFontSize(11);
                r2.setFontFamily("Calibri");
                r2.setColor("0369A1");
            }

            blank(doc);
            para(doc, "Chào quý khách,", 12, "0F172A", true);
            para(doc, "Khách sạn LeViTiM gửi quý khách bộ file để khai báo danh sách khách lưu trú. "
                    + "Vui lòng đọc nhanh hướng dẫn dưới đây trước khi điền file Excel.", 11, "334155", false);
            blank(doc);
            subjectCopyBox(doc, subjectLine);
            blank(doc);

            sectionHeading(doc, "1. Hai file trong cùng một email");
            bullet(doc, "File Word (.docx): quy ước cột, tiêu đề thư cần dùng, lưu ý — nên đọc trước khi mở Excel.");
            bullet(doc, "File Excel (.xlsx): chỉ gồm dòng «"
                    + GuestExcelTemplateUtil.META_RESERVATION_LABEL
                    + "» và bảng nhập — mỗi khách một dòng dưới tiêu đề màu xanh; không xóa dòng tiêu đề, không thêm/xóa cột.");

            blank(doc);
            sectionHeading(doc, "2. Quy ước cột trên Excel");
            bullet(doc, "Họ và tên: bắt buộc, đúng như giấy tờ.");
            bullet(doc, GuestExcelTemplateUtil.HEADER_IDENTITY
                    + ": bắt buộc — CCCD hoặc hộ chiếu (tối đa 15 ký tự, chỉ chữ và số). Cột CCCD và SĐT là dạng văn bản để giữ số 0 đầu.");
            bullet(doc, "SĐT: bắt buộc, chỉ chữ số, bắt đầu bằng số 0.");
            bullet(doc, "Email, địa chỉ, quốc tịch: điền nếu có.");
            bullet(doc, "Giới tính: bắt buộc, chỉ nhận «Nam» hoặc «Nữ», không để trống.");
            bullet(doc, "Ngày sinh: dd/MM/yyyy.");

            blank(doc);
            sectionHeading(doc, "3. Gửi lại danh sách cho khách sạn");
            bullet(doc, "Đính kèm file .xlsx đã điền.");
            bullet(doc, "BẮT BUỘC dán đúng mã tiêu đề trong khung «Sao chép tiêu đề thư» vào ô Subject khi gửi lại.");
            bullet(doc, "Nếu sai tiêu đề, hệ thống không thể nhận diện đúng phiếu đặt phòng.");

            blank(doc);
            sectionHeading(doc, "4. Lưu ý");
            bullet(doc, "Một phiếu có thể có nhiều khách: mỗi người một dòng.");
            bullet(doc, "Trùng CCCD/hộ chiếu với hồ sơ cũ có thể được cập nhật theo dữ liệu mới trên file.");
            blank(doc);
            para(doc, "Kính chúc quý khách có trải nghiệm nghỉ dưỡng tuyệt vời tại LeViTiM.", 11, "334155", true);

            XWPFParagraph foot = doc.createParagraph();
            foot.setAlignment(ParagraphAlignment.RIGHT);
            foot.setSpacingBefore(360);
            XWPFRun fr = foot.createRun();
            fr.setText("Khách sạn LeViTiM");
            fr.setBold(true);
            fr.setFontSize(11);
            fr.setColor("1E3A8A");
            fr.setFontFamily("Calibri");

            doc.write(out);
        }
    }

    private static void renderBrandHeader(XWPFDocument doc) {
        XWPFParagraph p = doc.createParagraph();
        p.setAlignment(ParagraphAlignment.LEFT);
        p.setSpacingAfter(120);
        try (InputStream in = GuestImportInstructionDocxUtil.class.getResourceAsStream("/images/logo.png")) {
            if (in != null) {
                XWPFRun run = p.createRun();
                run.addPicture(in, XWPFDocument.PICTURE_TYPE_PNG, "logo.png", Units.toEMU(42), Units.toEMU(42));
            } else {
                XWPFRun fallback = p.createRun();
                fallback.setText("LeViTiM");
                fallback.setBold(true);
                fallback.setFontSize(12);
                fallback.setColor("1E3A8A");
            }
        } catch (Exception ignored) {
            XWPFRun fallback = p.createRun();
            fallback.setText("LeViTiM");
            fallback.setBold(true);
            fallback.setFontSize(12);
            fallback.setColor("1E3A8A");
        }

        XWPFParagraph title = doc.createParagraph();
        title.setAlignment(ParagraphAlignment.CENTER);
        title.setSpacingAfter(60);
        XWPFRun t = title.createRun();
        t.setText("LEVITIM HOTEL");
        t.setBold(true);
        t.setFontSize(32);
        t.setFontFamily("Times New Roman");
        t.setColor("1696D2");

        XWPFParagraph slogan = doc.createParagraph();
        slogan.setAlignment(ParagraphAlignment.CENTER);
        slogan.setSpacingAfter(220);
        XWPFRun s = slogan.createRun();
        s.setText("Đẳng cấp - Thời thượng - Sang trọng");
        s.setItalic(true);
        s.setFontSize(15);
        s.setFontFamily("Times New Roman");
        s.setColor("1E293B");
    }

    private static void paraCenter(XWPFDocument doc, String text, int fontPt, String colorHex, boolean bold) {
        XWPFParagraph p = doc.createParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        p.setSpacingAfter(200);
        XWPFRun r = p.createRun();
        r.setText(text);
        r.setFontSize(fontPt);
        r.setBold(bold);
        r.setFontFamily("Calibri");
        if (colorHex != null && !colorHex.isBlank()) {
            r.setColor(colorHex);
        }
    }

    private static void para(XWPFDocument doc, String text, int fontPt, String colorHex, boolean bold) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingAfter(120);
        XWPFRun r = p.createRun();
        r.setText(text);
        r.setFontSize(fontPt);
        r.setBold(bold);
        r.setFontFamily("Calibri");
        if (colorHex != null && !colorHex.isBlank()) {
            r.setColor(colorHex);
        }
    }

    private static void sectionHeading(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(160);
        p.setSpacingAfter(80);
        XWPFRun r = p.createRun();
        r.setText(text);
        r.setBold(true);
        r.setFontSize(12);
        r.setFontFamily("Calibri");
        r.setColor("0F172A");
    }

    private static void bullet(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingAfter(60);
        p.setIndentationLeft(360);
        XWPFRun r = p.createRun();
        r.setText("• " + text);
        r.setFontSize(11);
        r.setFontFamily("Calibri");
        r.setColor("1E293B");
    }

    private static void blank(XWPFDocument doc) {
        doc.createParagraph();
    }

    private static void subjectCopyBox(XWPFDocument doc, String subjectLine) {
        XWPFTable t = doc.createTable(2, 1);
        t.setWidth("100%");

        XWPFTableRow row0 = t.getRow(0);
        XWPFTableCell c0 = row0.getCell(0);
        c0.setColor("E2E8F0");
        fillCellCenter(c0, "SAO CHÉP TIÊU ĐỀ THƯ — dán vào ô Subject / Tiêu đề khi gửi lại file Excel",
                true, 10, "475569", "Calibri");

        XWPFTableRow row1 = t.getRow(1);
        XWPFTableCell c1 = row1.getCell(0);
        c1.setColor("F8FAFC");
        fillCellCenter(c1, subjectLine, true, 15, "0C4A6E", "Courier New");
    }

    private static void fillCellCenter(XWPFTableCell cell, String text, boolean bold, int fontPt, String colorHex, String fontFamily) {
        XWPFParagraph p = cell.getParagraphs().get(0);
        p.setAlignment(ParagraphAlignment.CENTER);
        for (int i = p.getRuns().size() - 1; i >= 0; i--) {
            p.removeRun(i);
        }
        XWPFRun r = p.createRun();
        r.setText(text);
        r.setBold(bold);
        r.setFontSize(fontPt);
        r.setFontFamily(fontFamily);
        if (colorHex != null && !colorHex.isBlank()) {
            r.setColor(colorHex);
        }
    }
}
