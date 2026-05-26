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
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.levitim.config.EnvReader;
import com.levitim.entities.Invoice;
import com.levitim.entities.InvoiceDetail;
import com.levitim.services.ServiceException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class InvoicePdfExportService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat MONEY = new DecimalFormat("#,##0");

    public void export(Invoice invoice, List<InvoiceDetail> lines, File targetFile) {
        if (invoice == null) {
            throw new ServiceException("Chưa chọn hóa đơn để xuất PDF.");
        }
        if (targetFile == null) {
            throw new ServiceException("Chưa chọn nơi lưu file PDF.");
        }
        File parent = targetFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new ServiceException("Không tạo được thư mục lưu PDF.");
        }
        Document document = new Document(PageSize.A4, 36, 36, 32, 32);
        try (OutputStream out = new FileOutputStream(targetFile)) {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPdfVersion(PdfWriter.PDF_VERSION_1_7);
            document.addAuthor("LeViTiM Hotel");
            document.addTitle("Hóa đơn " + str(invoice.getInvoiceId()));
            document.open();
            FontSet fonts = loadFonts();
            addHeader(document, fonts, invoice);
            addInvoiceInfo(document, fonts, invoice);
            addLineTable(document, fonts, lines == null ? List.of() : lines);
            addTotals(document, fonts, invoice, lines == null ? List.of() : lines);
            addFooter(document, fonts);
            document.close();
        } catch (DocumentException | IOException e) {
            throw new ServiceException("Không xuất được PDF hóa đơn: " + e.getMessage());
        }
    }

    private void addHeader(Document document, FontSet fonts, Invoice invoice) throws DocumentException {
        Paragraph brand = new Paragraph("LEVITIM HOTEL", fonts.brand());
        brand.setAlignment(Element.ALIGN_CENTER);
        document.add(brand);
        Paragraph slogan = new Paragraph("Đẳng cấp - Thời thượng - Sang trọng", fonts.italic());
        slogan.setAlignment(Element.ALIGN_CENTER);
        slogan.setSpacingAfter(8);
        document.add(slogan);
        Paragraph subtitle = new Paragraph("HÓA ĐƠN THANH TOÁN", fonts.title());
        subtitle.setAlignment(Element.ALIGN_CENTER);
        subtitle.setSpacingAfter(6);
        document.add(subtitle);
        Paragraph code = new Paragraph("Mã hóa đơn: " + str(invoice.getInvoiceId()), fonts.bold());
        code.setAlignment(Element.ALIGN_CENTER);
        code.setSpacingAfter(16);
        document.add(code);
    }

    private void addInvoiceInfo(Document document, FontSet fonts, Invoice invoice) throws DocumentException {
        Paragraph section = new Paragraph("PHẦN I - THÔNG TIN CHUNG", fonts.section());
        section.setSpacingAfter(8);
        document.add(section);
        PdfPTable table = new PdfPTable(new float[]{1.3f, 2.1f, 1.3f, 2.1f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(14);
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
        l.setBorder(Rectangle.NO_BORDER);
        l.setPaddingBottom(6f);
        table.addCell(l);
        PdfPCell v = new PdfPCell(new Phrase(value, fonts.normalSmall()));
        v.setBorder(Rectangle.NO_BORDER);
        v.setPaddingBottom(6f);
        table.addCell(v);
    }

    private void addLineTable(Document document, FontSet fonts, List<InvoiceDetail> lines) throws DocumentException {
        Paragraph title = new Paragraph("PHẦN II - CHI TIẾT HÓA ĐƠN", fonts.section());
        title.setSpacingAfter(8);
        document.add(title);

        PdfPTable table = new PdfPTable(new float[]{1.2f, 3.2f, 0.7f, 0.75f, 1.15f, 1.25f});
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
            empty.setBorder(Rectangle.BOTTOM);
            empty.setBorderWidthBottom(0.5f);
            empty.setPadding(8f);
            empty.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(empty);
        } else {
            String currentRoom = null;
            for (InvoiceDetail line : lines) {
                String roomLabel = roomLabel(line);
                if (!Objects.equals(currentRoom, roomLabel)) {
                    currentRoom = roomLabel;
                    if (!currentRoom.isBlank()) {
                        addRoomGroupCell(table, fonts, currentRoom);
                    }
                }
                addBodyCell(table, fonts, lineTypeVi(line.getLineType()));
                addBodyCell(table, fonts, detailText(line));
                addBodyCell(table, fonts, displayQuantity(line), Element.ALIGN_RIGHT);
                addBodyCell(table, fonts, displayUnit(line));
                addBodyCell(table, fonts, fmtMoney(displayUnitPrice(line)), Element.ALIGN_RIGHT);
                addBodyCell(table, fonts, fmtMoney(line.getTotalAmount()), Element.ALIGN_RIGHT);
            }
        }
        table.setSpacingAfter(16);
        document.add(table);
    }

    private String detailText(InvoiceDetail line) {
        StringBuilder sb = new StringBuilder(descriptionVi(line));
        if (isRoomChangeNote(line)) {
            sb.append("\n").append(remarksVi(line.getRemarks()));
        }
        if (line.getChargeStartTime() != null || line.getChargeEndTime() != null) {
            sb.append("\n").append(fmtDt(line.getChargeStartTime())).append(" - ").append(fmtDt(line.getChargeEndTime()));
        }
        if (!isRoomChangeNote(line) && !isProratedRoomChangeLine(line) && line.getRemarks() != null && !line.getRemarks().isBlank()) {
            sb.append("\nGhi chú: ").append(remarksVi(line.getRemarks()));
        }
        return sb.toString();
    }

    private static boolean isRoomChangeNote(InvoiceDetail line) {
        return line != null
                && "RoomCharge".equalsIgnoreCase(line.getLineType())
                && line.getRemarks() != null
                && line.getRemarks().trim().startsWith("Đổi phòng ");
    }

    private static String descriptionVi(InvoiceDetail line) {
        String text = str(line.getDescriptionText());
        String lineType = str(line.getLineType());
        if ("TimeSurcharge".equals(lineType)) {
            if (text.contains("EarlyCheckIn")) {
                return "Phụ thu thời gian nhận phòng sớm";
            }
            if (text.contains("LateCheckOutByHour")) {
                return "Phụ thu thời gian trả phòng trễ theo giờ";
            }
            if (text.contains("LateCheckOutByNight")) {
                return "Phụ thu thời gian trả phòng trễ theo đêm";
            }
            return repairVietnameseText(text).replace("Ph? thu th?i gian", "Phụ thu thời gian");
        }
        if ("RoomCharge".equals(lineType)) {
            String repaired = repairVietnameseText(text).replace("Ti?n phòng", "Tiền phòng")
                    .replace("Ti?n ph?ng", "Tiền phòng");
            if (isProratedRoomChangeLine(line) && !repaired.contains(" đêm") && !repaired.contains(" giờ")) {
                repaired += " (" + quantityText(line) + " " + proratedUnitName(line) + ")";
            }
            return repaired;
        }
        if ("DamageCharge".equals(lineType) || "DamageSurcharge".equals(lineType)) {
            return repairVietnameseText(text).replace("Ph? thu h? h?i", "Phụ thu hư hại")
                    .replace("Ph? thu hư hỏng", "Phụ thu hư hỏng")
                    .replace("Tài s?n", "Tài sản");
        }
        return repairVietnameseText(text);
    }

    private static String remarksVi(String value) {
        String text = value == null ? "" : value.trim();
        return repairVietnameseText(text).replace("Base ", "Cơ sở ");
    }

    private static boolean isProratedRoomChangeLine(InvoiceDetail line) {
        if (line == null || !"RoomCharge".equalsIgnoreCase(line.getLineType())) {
            return false;
        }
        String unit = str(line.getUnitOfMeasure());
        String desc = str(line.getDescriptionText()).toLowerCase(Locale.ROOT);
        String remarks = str(line.getRemarks()).toLowerCase(Locale.ROOT);
        return "Stage".equalsIgnoreCase(unit)
                || desc.contains("giai đoạn")
                || remarks.contains("tỷ lệ thời gian");
    }

    private static String displayQuantity(InvoiceDetail line) {
        return isProratedRoomChangeLine(line) ? "1" : quantityText(line);
    }

    private static String quantityText(InvoiceDetail line) {
        return line == null || line.getQuantity() == null ? "—" : line.getQuantity().stripTrailingZeros().toPlainString();
    }

    private static String displayUnit(InvoiceDetail line) {
        return isProratedRoomChangeLine(line) ? "Giai đoạn" : unitVi(line.getUnitOfMeasure());
    }

    private static BigDecimal displayUnitPrice(InvoiceDetail line) {
        if (isProratedRoomChangeLine(line)) {
            return line.getTotalAmount();
        }
        return line == null ? BigDecimal.ZERO : line.getUnitPrice();
    }

    private static String proratedUnitName(InvoiceDetail line) {
        String unit = line == null ? "" : str(line.getUnitOfMeasure()).toLowerCase(Locale.ROOT);
        return unit.contains("hour") || unit.contains("giờ") ? "giờ" : "đêm";
    }

    private static String roomLabel(InvoiceDetail line) {
        if (line == null) {
            return "";
        }
        String name = line.getRoomName();
        if (name != null && !name.isBlank()) {
            String trimmed = name.trim();
            return trimmed.regionMatches(true, 0, "Phòng", 0, "Phòng".length())
                    ? trimmed
                    : "Phòng " + trimmed;
        }
        String id = line.getRoomId();
        return id == null || id.isBlank() ? "" : "Phòng " + id.trim();
    }

    private static String repairVietnameseText(String value) {
        if (value == null || value.isBlank()) {
            return str(value);
        }
        return value.trim()
                .replace("t? l?", "tỷ lệ")
                .replace("T? l?", "Tỷ lệ")
                .replace("Ph? thu th?i gian", "Phụ thu thời gian")
                .replace("Ph? thu tài s?n", "Phụ thu tài sản")
                .replace("Ph? thu h? h?i", "Phụ thu hư hại")
                .replace("Tài s?n", "Tài sản")
                .replace("Ti?n phòng", "Tiền phòng")
                .replace("Ti?n ph?ng", "Tiền phòng")
                .replaceAll("(?<=\\d)\\?", "đ");
    }

    private static String lineTypeVi(String value) {
        return switch (str(value)) {
            case "RoomCharge" -> "Tiền phòng";
            case "ServiceCharge" -> "Dịch vụ";
            case "DamageCharge" -> "Phụ thu tài sản";
            case "TimeSurcharge" -> "Phụ thu thời gian";
            case "RoomChangeCharge" -> "Đổi phòng";
            case "StayExtensionCharge" -> "Gia hạn lưu trú";
            case "DamageSurcharge" -> "Phụ thu hư hỏng";
            case "Discount" -> "Giảm giá";
            case "NoShowCharge", "NoShow" -> "Vắng mặt";
            case "Refund" -> "Hoàn tiền";
            case "Deposit" -> "Tiền cọc";
            default -> str(value);
        };
    }

    private static String unitVi(String value) {
        return switch (str(value).toLowerCase()) {
            case "night", "nights" -> "Đêm";
            case "hour", "hours" -> "Giờ";
            case "stage", "period", "segment" -> "Giai đoạn";
            case "day", "days" -> "Ngày";
            case "item", "items", "pcs", "piece", "pieces" -> "Món";
            case "room" -> "Phòng";
            case "ticket", "receipt", "voucher" -> "Phiếu";
            default -> str(value);
        };
    }

    private void addHeaderCell(PdfPTable table, FontSet fonts, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, fonts.boldSmall()));
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderWidthBottom(0.8f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPaddingTop(5f);
        cell.setPaddingBottom(5f);
        table.addCell(cell);
    }

    private void addRoomGroupCell(PdfPTable table, FontSet fonts, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, fonts.boldSmall()));
        cell.setColspan(6);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderWidthBottom(0.6f);
        cell.setPaddingTop(7f);
        cell.setPaddingBottom(5f);
        cell.setBackgroundColor(new BaseColor(245, 248, 255));
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, FontSet fonts, String text) {
        addBodyCell(table, fonts, text, Element.ALIGN_LEFT);
    }

    private void addBodyCell(PdfPTable table, FontSet fonts, String text, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, fonts.normalSmall()));
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderWidthBottom(0.5f);
        cell.setHorizontalAlignment(align);
        cell.setPaddingTop(5f);
        cell.setPaddingBottom(5f);
        table.addCell(cell);
    }

    private void addTotals(Document document, FontSet fonts, Invoice invoice, List<InvoiceDetail> lines) throws DocumentException {
        Paragraph title = new Paragraph("PHẦN III - TỔNG KẾT THANH TOÁN", fonts.section());
        title.setSpacingAfter(8);
        document.add(title);
        PdfPTable table = new PdfPTable(new float[]{2.4f, 1.2f});
        table.setWidthPercentage(100);
        addTotalRow(table, fonts, "Tổng tiền phòng", invoice.getTotalRoomCharge(), false);
        addTotalRow(table, fonts, "Tổng tiền dịch vụ", invoice.getTotalServiceCharge(), false);
        addTotalRow(table, fonts, "Tổng tiền phụ thu", invoice.getTotalSurcharge(), false);
        addTotalRow(table, fonts, "Giảm giá", negate(invoice.getTotalDiscount()), false);
        BigDecimal vat = totalVat(lines);
        if (vat.compareTo(BigDecimal.ZERO) > 0) {
            addTotalRow(table, fonts, "VAT đã bao gồm", vat, false);
        }
        addTotalRow(table, fonts, "Cọc đã thu", negate(invoice.getTotalDepositCollected()), false);
        addTotalRow(table, fonts, "TỔNG THANH TOÁN", invoice.getNetPayableAmount(), true);
        table.setSpacingAfter(12);
        document.add(table);

        if (invoice.getRemarks() != null && !invoice.getRemarks().isBlank()) {
            Paragraph remarks = new Paragraph("Ghi chú: " + invoice.getRemarks().trim(), fonts.normalSmall());
            remarks.setSpacingAfter(12);
            document.add(remarks);
        }
    }

    private void addTotalRow(PdfPTable table, FontSet fonts, String label, BigDecimal amount, boolean emphasis) {
        PdfPCell l = new PdfPCell(new Phrase(label, emphasis ? fonts.bold() : fonts.normalSmall()));
        l.setBorder(Rectangle.BOTTOM);
        l.setBorderWidthBottom(0.5f);
        l.setPaddingTop(5f);
        l.setPaddingBottom(5f);
        table.addCell(l);
        PdfPCell v = new PdfPCell(new Phrase(fmtMoney(amount), emphasis ? fonts.bold() : fonts.normalSmall()));
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        v.setBorder(Rectangle.BOTTOM);
        v.setBorderWidthBottom(0.5f);
        v.setPaddingTop(5f);
        v.setPaddingBottom(5f);
        table.addCell(v);
    }

    private static BigDecimal totalVat(List<InvoiceDetail> lines) {
        if (lines == null) {
            return BigDecimal.ZERO;
        }
        return lines.stream()
                .map(line -> line != null && line.getTaxAmount() != null ? line.getTaxAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(0, RoundingMode.HALF_UP);
    }

    private void addFooter(Document document, FontSet fonts) throws DocumentException {
        document.add(Chunk.NEWLINE);
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        LocalDate today = LocalDate.now();
        PdfPCell left = new PdfPCell(new Phrase("Khách hàng\n\n(Ký, ghi rõ họ tên)", fonts.boldSmall()));
        left.setHorizontalAlignment(Element.ALIGN_CENTER);
        left.setBorder(PdfPCell.NO_BORDER);
        left.setPaddingTop(10);
        PdfPCell right = new PdfPCell(new Phrase("Ngày " + today.getDayOfMonth()
                + " tháng " + today.getMonthValue()
                + " năm " + today.getYear()
                + "\nNgười lập hóa đơn\n\n(Ký, ghi rõ họ tên)", fonts.boldSmall()));
        right.setHorizontalAlignment(Element.ALIGN_CENTER);
        right.setBorder(PdfPCell.NO_BORDER);
        right.setPaddingTop(10);
        table.addCell(left);
        table.addCell(right);
        document.add(table);
    }

    private FontSet loadFonts() throws DocumentException, IOException {
        String configuredFont = EnvReader.get("pdf.font.path", "").trim();
        String[] candidates = {
                configuredFont,
                "C:/Windows/Fonts/arial.ttf",
                "C:/Windows/Fonts/tahoma.ttf",
                "C:/Windows/Fonts/segoeui.ttf",
                "C:/Windows/Fonts/calibri.ttf",
                "C:/Windows/Fonts/NotoSans-Regular.ttf",
                "C:/Windows/Fonts/arialuni.ttf",
                "C:/Windows/Fonts/times.ttf"
        };
        for (String path : candidates) {
            if (path == null || path.isBlank()) {
                continue;
            }
            File fontFile = new File(path);
            if (fontFile.exists()) {
                BaseFont base = BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, null, null);
                return new FontSet(
                        new Font(base, 28, Font.BOLD, new BaseColor(0, 163, 224)),
                        new Font(base, 18, Font.BOLD, BaseColor.BLACK),
                        new Font(base, 12, Font.ITALIC, BaseColor.DARK_GRAY),
                        new Font(base, 11, Font.BOLD, BaseColor.BLACK),
                        new Font(base, 10, Font.NORMAL, BaseColor.BLACK),
                        new Font(base, 10, Font.BOLD, BaseColor.BLACK),
                        new Font(base, 12, Font.BOLD, BaseColor.BLACK)
                );
            }
        }
        throw new IOException("Không tìm thấy font Unicode để xuất PDF. Đặt pdf.font.path trỏ tới Arial/NotoSans/Segoe UI trong .env.");
    }

    private static String fmtDt(LocalDateTime t) {
        return t == null ? "—" : t.format(DT);
    }

    private static String fmtMoney(BigDecimal value) {
        return MONEY.format(value == null ? BigDecimal.ZERO : value) + " VNĐ";
    }

    private static BigDecimal negate(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.negate();
    }

    private static String str(String value) {
        return value == null || value.isBlank() ? "—" : value.trim();
    }

    private record FontSet(Font brand, Font title, Font italic, Font bold, Font normalSmall, Font boldSmall, Font section) {
    }
}
