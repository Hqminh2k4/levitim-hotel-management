package com.levitim.services.impl;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.levitim.entities.Invoice;
import com.levitim.entities.InvoiceDetail;
import com.levitim.services.ServiceException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class InvoicePdfExportService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat MONEY = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));

    public void export(Invoice invoice, List<InvoiceDetail> lines, File targetFile) {
        if (invoice == null) {
            throw new ServiceException("Chưa chọn hóa đơn để xuất PDF.");
        }
        if (targetFile == null) {
            throw new ServiceException("Chưa chọn nơi lưu file PDF.");
        }
        Document document = new Document(PageSize.A4, 32, 32, 28, 28);
        try (FileOutputStream out = new FileOutputStream(targetFile)) {
            PdfWriter.getInstance(document, out);
            document.open();
            FontSet fonts = loadFonts();
            addHeader(document, fonts, invoice);
            addInvoiceInfo(document, fonts, invoice);
            addLineTable(document, fonts, lines == null ? List.of() : lines);
            addTotals(document, fonts, invoice);
            addFooter(document, fonts);
        } catch (DocumentException | IOException e) {
            throw new ServiceException("Không xuất được PDF hóa đơn: " + e.getMessage());
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    private void addHeader(Document document, FontSet fonts, Invoice invoice) throws DocumentException {
        Paragraph brand = new Paragraph("LEVITIM HOTEL", fonts.title());
        brand.setAlignment(Element.ALIGN_CENTER);
        document.add(brand);
        Paragraph subtitle = new Paragraph("HÓA ĐƠN THANH TOÁN", fonts.subtitle());
        subtitle.setAlignment(Element.ALIGN_CENTER);
        subtitle.setSpacingAfter(10);
        document.add(subtitle);
        Paragraph code = new Paragraph("Mã hóa đơn: " + str(invoice.getInvoiceId()), fonts.bold());
        code.setAlignment(Element.ALIGN_CENTER);
        code.setSpacingAfter(14);
        document.add(code);
    }

    private void addInvoiceInfo(Document document, FontSet fonts, Invoice invoice) throws DocumentException {
        PdfPTable table = new PdfPTable(new float[]{1.4f, 2.2f, 1.4f, 2.2f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(12);
        addInfoCell(table, fonts, "Ngày lập", fmtDt(invoice.getIssueDate()));
        addInfoCell(table, fonts, "Ngày thanh toán", fmtDt(invoice.getPaymentDate()));
        addInfoCell(table, fonts, "Mã phiếu đặt", str(invoice.getReservationId()));
        addInfoCell(table, fonts, "Mã ca", str(invoice.getShiftRecordId()));
        addInfoCell(table, fonts, "Khuyến mãi", str(invoice.getPromoCode()));
        addInfoCell(table, fonts, "Phương thức", Boolean.TRUE.equals(invoice.getPaymentMethod()) ? "Chuyển khoản" : "Tiền mặt");
        document.add(table);
    }

    private void addInfoCell(PdfPTable table, FontSet fonts, String label, String value) {
        PdfPCell l = new PdfPCell(new Phrase(label, fonts.boldSmall()));
        l.setBorderColor(new BaseColor(226, 232, 240));
        l.setBackgroundColor(new BaseColor(248, 250, 252));
        l.setPadding(7);
        table.addCell(l);
        PdfPCell v = new PdfPCell(new Phrase(value, fonts.normalSmall()));
        v.setBorderColor(new BaseColor(226, 232, 240));
        v.setPadding(7);
        table.addCell(v);
    }

    private void addLineTable(Document document, FontSet fonts, List<InvoiceDetail> lines) throws DocumentException {
        Paragraph title = new Paragraph("Chi tiết hóa đơn", fonts.section());
        title.setSpacingAfter(6);
        document.add(title);

        PdfPTable table = new PdfPTable(new float[]{1.1f, 2.9f, 0.75f, 0.9f, 1.2f, 1.2f});
        table.setWidthPercentage(100);
        addHeaderCell(table, fonts, "Loại");
        addHeaderCell(table, fonts, "Nội dung");
        addHeaderCell(table, fonts, "SL");
        addHeaderCell(table, fonts, "ĐVT");
        addHeaderCell(table, fonts, "Đơn giá");
        addHeaderCell(table, fonts, "Thành tiền");
        if (lines.isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase("Không có dòng chi tiết hóa đơn.", fonts.normalSmall()));
            empty.setColspan(6);
            empty.setPadding(8);
            empty.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(empty);
        } else {
            for (InvoiceDetail line : lines) {
                addBodyCell(table, fonts, str(line.getLineType()));
                addBodyCell(table, fonts, detailText(line));
                addBodyCell(table, fonts, line.getQuantity() == null ? "—" : line.getQuantity().stripTrailingZeros().toPlainString(), Element.ALIGN_RIGHT);
                addBodyCell(table, fonts, str(line.getUnitOfMeasure()));
                addBodyCell(table, fonts, fmtMoney(line.getUnitPrice()), Element.ALIGN_RIGHT);
                addBodyCell(table, fonts, fmtMoney(line.getTotalAmount()), Element.ALIGN_RIGHT);
            }
        }
        table.setSpacingAfter(12);
        document.add(table);
    }

    private String detailText(InvoiceDetail line) {
        StringBuilder sb = new StringBuilder(str(line.getDescriptionText()));
        if (line.getChargeStartTime() != null || line.getChargeEndTime() != null) {
            sb.append("\n").append(fmtDt(line.getChargeStartTime())).append(" - ").append(fmtDt(line.getChargeEndTime()));
        }
        if (line.getRemarks() != null && !line.getRemarks().isBlank()) {
            sb.append("\n").append(line.getRemarks().trim());
        }
        return sb.toString();
    }

    private void addHeaderCell(PdfPTable table, FontSet fonts, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, fonts.boldSmall()));
        cell.setBackgroundColor(new BaseColor(79, 70, 229));
        cell.setBorderColor(new BaseColor(79, 70, 229));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(7);
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, FontSet fonts, String text) {
        addBodyCell(table, fonts, text, Element.ALIGN_LEFT);
    }

    private void addBodyCell(PdfPTable table, FontSet fonts, String text, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, fonts.normalSmall()));
        cell.setBorderColor(new BaseColor(226, 232, 240));
        cell.setHorizontalAlignment(align);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addTotals(Document document, FontSet fonts, Invoice invoice) throws DocumentException {
        PdfPTable table = new PdfPTable(new float[]{2.4f, 1.2f});
        table.setWidthPercentage(54);
        table.setHorizontalAlignment(Element.ALIGN_RIGHT);
        addTotalRow(table, fonts, "Tổng tiền phòng", invoice.getTotalRoomCharge(), false);
        addTotalRow(table, fonts, "Tổng tiền dịch vụ", invoice.getTotalServiceCharge(), false);
        addTotalRow(table, fonts, "Tổng tiền phụ thu", invoice.getTotalSurcharge(), false);
        addTotalRow(table, fonts, "Tổng giảm giá", invoice.getTotalDiscount(), false);
        addTotalRow(table, fonts, "Tổng cọc đã thu", invoice.getTotalDepositCollected(), false);
        addTotalRow(table, fonts, "Tổng đã hoàn", invoice.getTotalRefunded(), false);
        addTotalRow(table, fonts, "Cần thanh toán", invoice.getNetPayableAmount(), true);
        table.setSpacingAfter(10);
        document.add(table);

        if (invoice.getRemarks() != null && !invoice.getRemarks().isBlank()) {
            Paragraph remarks = new Paragraph("Ghi chú: " + invoice.getRemarks().trim(), fonts.normalSmall());
            remarks.setSpacingAfter(12);
            document.add(remarks);
        }
    }

    private void addTotalRow(PdfPTable table, FontSet fonts, String label, BigDecimal amount, boolean emphasis) {
        PdfPCell l = new PdfPCell(new Phrase(label, emphasis ? fonts.bold() : fonts.normalSmall()));
        l.setBorderColor(new BaseColor(226, 232, 240));
        l.setPadding(7);
        table.addCell(l);
        PdfPCell v = new PdfPCell(new Phrase(fmtMoney(amount), emphasis ? fonts.bold() : fonts.normalSmall()));
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        v.setBorderColor(new BaseColor(226, 232, 240));
        v.setPadding(7);
        table.addCell(v);
    }

    private void addFooter(Document document, FontSet fonts) throws DocumentException {
        document.add(Chunk.NEWLINE);
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        PdfPCell left = new PdfPCell(new Phrase("Người lập hóa đơn", fonts.boldSmall()));
        left.setHorizontalAlignment(Element.ALIGN_CENTER);
        left.setBorder(PdfPCell.NO_BORDER);
        left.setPaddingTop(12);
        PdfPCell right = new PdfPCell(new Phrase("Khách hàng", fonts.boldSmall()));
        right.setHorizontalAlignment(Element.ALIGN_CENTER);
        right.setBorder(PdfPCell.NO_BORDER);
        right.setPaddingTop(12);
        table.addCell(left);
        table.addCell(right);
        document.add(table);
    }

    private FontSet loadFonts() throws DocumentException, IOException {
        String[] candidates = {
                "C:/Windows/Fonts/arial.ttf",
                "C:/Windows/Fonts/segoeui.ttf",
                "C:/Windows/Fonts/tahoma.ttf"
        };
        for (String path : candidates) {
            File fontFile = new File(path);
            if (fontFile.exists()) {
                BaseFont base = BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                return new FontSet(
                        new Font(base, 19, Font.BOLD, new BaseColor(15, 23, 42)),
                        new Font(base, 13, Font.BOLD, new BaseColor(79, 70, 229)),
                        new Font(base, 11, Font.NORMAL, BaseColor.BLACK),
                        new Font(base, 11, Font.BOLD, BaseColor.BLACK),
                        new Font(base, 10, Font.NORMAL, BaseColor.BLACK),
                        new Font(base, 10, Font.BOLD, BaseColor.WHITE),
                        new Font(base, 12, Font.BOLD, new BaseColor(15, 23, 42))
                );
            }
        }
        FontFactory.registerDirectories();
        return new FontSet(
                FontFactory.getFont(FontFactory.HELVETICA, 19, Font.BOLD),
                FontFactory.getFont(FontFactory.HELVETICA, 13, Font.BOLD),
                FontFactory.getFont(FontFactory.HELVETICA, 11),
                FontFactory.getFont(FontFactory.HELVETICA, 11, Font.BOLD),
                FontFactory.getFont(FontFactory.HELVETICA, 10),
                FontFactory.getFont(FontFactory.HELVETICA, 10, Font.BOLD, BaseColor.WHITE),
                FontFactory.getFont(FontFactory.HELVETICA, 12, Font.BOLD)
        );
    }

    private static String fmtDt(LocalDateTime t) {
        return t == null ? "—" : t.format(DT);
    }

    private static String fmtMoney(BigDecimal value) {
        return MONEY.format(value == null ? BigDecimal.ZERO : value);
    }

    private static String str(String value) {
        return value == null || value.isBlank() ? "—" : value.trim();
    }

    private record FontSet(Font title, Font subtitle, Font normal, Font bold, Font normalSmall, Font boldSmall, Font section) {
    }
}
