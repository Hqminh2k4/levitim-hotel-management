package com.levitim.services.impl;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;

import com.levitim.config.EnvReader;
import com.levitim.dto.invoice.CheckoutInvoiceChargeLine;
import com.levitim.dto.invoice.CheckoutInvoiceDraft;
import com.levitim.dto.invoice.CheckoutInvoiceRoomBreakdown;
import com.levitim.services.ServiceException;

public class PosInvoicePrintService {

    private static final int WIDTH = 40;
    private static final String EQ = "=".repeat(WIDTH);
    private static final String DASH = "-".repeat(WIDTH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal DEFAULT_REDUCED_VAT_RATE = new BigDecimal("8");
    private static final BigDecimal DEFAULT_STANDARD_VAT_RATE = new BigDecimal("10");
    private static final LocalDate DEFAULT_REDUCED_VAT_UNTIL = LocalDate.of(2026, 12, 31);
    private final NumberFormat vnd = NumberFormat.getNumberInstance(new Locale("vi", "VN"));

    public String formatReceipt(CheckoutInvoiceDraft draft) {
        if (draft == null) {
            throw new ServiceException("Chưa có hóa đơn để in POS.");
        }
        StringBuilder out = new StringBuilder();
        out.append(center("LeViTiM Hotel")).append("\n");
        out.append(center(isWalkIn(draft) ? "PHIẾU TẠM TÍNH VÃNG LAI" : "PHIẾU TẠM TÍNH ĐẶT TRƯỚC")).append("\n");
        out.append(EQ).append("\n");
        appendKeyValue(out, "Khách", draft.representativeGuestName());
        appendKeyValue(out, "SĐT", draft.representativeGuestPhone());
        appendKeyValue(out, "Nhân viên lập", staffLabel(draft));
        appendKeyValue(out, "Thời gian lập", draft.issueTime() != null ? draft.issueTime().format(DATE_TIME) : "");
        out.append(DASH).append("\n");

        for (CheckoutInvoiceRoomBreakdown room : draft.roomBreakdowns()) {
            out.append(wrap(roomHeading(room)));
            if (isCancelledRoom(room)) {
                appendCancelledRoom(out, room);
            } else {
                appendLines(out, room.roomCharges());
                appendLines(out, room.adjustmentCharges());
                appendLines(out, room.serviceCharges());
                appendLines(out, room.surchargeCharges());
                if (!isWalkIn(draft)) {
                    appendLines(out, room.depositReceipts());
                }
            }
            out.append(DASH).append("\n");
        }

        var totals = draft.totals();
        if (isWalkIn(draft)) {
            appendMoney(out, "Tổng tiền phòng", totals.totalRoom());
            appendMoney(out, "Tổng tiền dịch vụ", totals.totalService());
            appendMoney(out, "Tổng phụ thu", totals.totalSurcharge());
            BigDecimal bill = safeAmount(totals.totalRoom()).add(safeAmount(totals.totalService())).add(safeAmount(totals.totalSurcharge()));
            appendMoney(out, "Tổng phát sinh", bill);
            appendMoney(out, "Giảm giá", totals.totalDiscount());
            appendVatIncluded(out, bill.subtract(safeAmount(totals.totalDiscount())), draft.issueTime() != null ? draft.issueTime().toLocalDate() : null);
        } else {
            BigDecimal bill = safeAmount(totals.totalRoom())
                    .add(safeAmount(totals.totalService()))
                    .add(safeAmount(totals.totalSurcharge()));
            appendMoney(out, "Tổng tiền phòng thực tế", totals.totalRoom());
            appendMoney(out, "Tổng tiền dịch vụ", totals.totalService());
            appendMoney(out, "Tổng tiền phụ thu", totals.totalSurcharge());
            appendMoney(out, "Tổng phát sinh", bill);
            appendMoney(out, "Tiền giảm giá", totals.totalDiscount());
            appendVatIncluded(out, bill.subtract(safeAmount(totals.totalDiscount())), draft.issueTime() != null ? draft.issueTime().toLocalDate() : null);
            appendMoney(out, "Tổng tiền cọc đã thu", totals.totalDeposit());
        }
        out.append(EQ).append("\n");
        appendMoney(out, "TỔNG THANH TOÁN", totals.netPayable());
        out.append(EQ).append("\n\n");
        out.append(center("(QR CHUYỂN KHOẢN)")).append("\n\n");
        out.append(EQ).append("\n");
        return out.toString();
    }

    public String printEstimate(CheckoutInvoiceDraft draft) {
        String text = formatEstimateReceipt(draft);
        return printText(text, "phiếu tạm tính");
    }

    public String printPaidInvoice(CheckoutInvoiceDraft draft, boolean bankTransfer) {
        String text = formatPaidReceipt(draft, bankTransfer);
        return printText(text, "hóa đơn POS");
    }

    private String printText(String text, String documentName) {
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            PrintService service = resolvePrintService();
            if (service == null) {
                throw new ServiceException("Không tìm thấy máy in Windows nào để in " + documentName + ".");
            }
            job.setPrintService(service);
            PageFormat format = thermal80PageFormat(job);
            job.setPrintable(new ReceiptPrintable(text), format);
            job.print();
            return service.getName();
        } catch (PrinterException ex) {
            throw new ServiceException("Không in được " + documentName + " qua driver Windows: " + ex.getMessage());
        }
    }

    private String formatEstimateReceipt(CheckoutInvoiceDraft draft) {
        String text = formatReceipt(draft);
        return text.replace("(QR CHUYỂN KHOẢN)", "(CHƯA THANH TOÁN)");
    }

    private String formatPaidReceipt(CheckoutInvoiceDraft draft, boolean bankTransfer) {
        String text = formatReceipt(draft);
        String paymentLine = appendPaymentMethodLine(bankTransfer);
        text = insertLineAfterPrefix(text, "Thời gian lập", paymentLine);
        return text
                .replace("PHIẾU TẠM TÍNH VÃNG LAI", "HÓA ĐƠN THANH TOÁN VÃNG LAI")
                .replace("PHIẾU TẠM TÍNH ĐẶT TRƯỚC", "HÓA ĐƠN THANH TOÁN ĐẶT TRƯỚC")
                .replace("(QR CHUYỂN KHOẢN)", "(ĐÃ THANH TOÁN)");
    }

    private String appendPaymentMethodLine(boolean bankTransfer) {
        return keyValueLine("Phương thức", bankTransfer ? "Chuyển khoản" : "Tiền mặt");
    }

    private String insertLineAfterPrefix(String text, String prefix, String lineToInsert) {
        if (text == null || text.isBlank() || prefix == null || prefix.isBlank() || lineToInsert == null || lineToInsert.isBlank()) {
            return text;
        }
        String[] lines = text.split("\\R", -1);
        StringBuilder out = new StringBuilder();
        boolean inserted = false;
        for (String line : lines) {
            out.append(line).append("\n");
            if (!inserted && line.trim().startsWith(prefix)) {
                out.append(lineToInsert).append("\n");
                inserted = true;
            }
        }
        return out.toString();
    }

    private PrintService resolvePrintService() {
        String configured = EnvReader.get("pos.printer.name", "").trim();
        PrintService[] services = PrintServiceLookup.lookupPrintServices(null, null);
        if (!configured.isBlank()) {
            for (PrintService service : services) {
                if (service.getName() != null
                        && service.getName().toLowerCase(Locale.ROOT).contains(configured.toLowerCase(Locale.ROOT))) {
                    return service;
                }
            }
            throw new ServiceException("Không tìm thấy máy in Windows có tên chứa: " + configured);
        }
        for (String preferred : new String[]{"XP-80C", "Xprinter", "XP-80", "XPrinter"}) {
            for (PrintService service : services) {
                if (service.getName() != null
                        && service.getName().toLowerCase(Locale.ROOT).contains(preferred.toLowerCase(Locale.ROOT))) {
                    return service;
                }
            }
        }
        PrintService defaultService = PrintServiceLookup.lookupDefaultPrintService();
        if (defaultService != null) {
            return defaultService;
        }
        return services.length > 0 ? services[0] : null;
    }

    private PageFormat thermal80PageFormat(PrinterJob job) {
        PageFormat format = job.defaultPage();
        Paper paper = new Paper();
        double width = 80.0 / 25.4 * 72.0;
        double height = 900.0 / 25.4 * 72.0;
        paper.setSize(width, height);
        paper.setImageableArea(3, 3, width - 6, height - 6);
        format.setPaper(paper);
        return format;
    }

    public void printInvoice(CheckoutInvoiceDraft draft) {
        String text = formatReceipt(draft);
        try {
            Class<?> printerClass = Class.forName("jpos.POSPrinter");
            Class<?> constClass = Class.forName("jpos.POSPrinterConst");
            Object printer = printerClass.getConstructor().newInstance();
            printerClass.getMethod("open", String.class).invoke(printer, "Xprinter");
            printerClass.getMethod("claim", int.class).invoke(printer, 5000);
            printerClass.getMethod("setDeviceEnabled", boolean.class).invoke(printer, true);
            Method printNormal = printerClass.getMethod("printNormal", int.class, String.class);
            int receiptStation = constClass.getField("PTR_S_RECEIPT").getInt(null);
            printNormal.invoke(printer, receiptStation, text);
            printerClass.getMethod("cutPaper", int.class).invoke(printer, 90);
            printerClass.getMethod("setDeviceEnabled", boolean.class).invoke(printer, false);
            printerClass.getMethod("release").invoke(printer);
            printerClass.getMethod("close").invoke(printer);
        } catch (ClassNotFoundException ex) {
            throw new ServiceException("Chưa cài JavaPOS/Xprinter runtime trên máy này.");
        } catch (ReflectiveOperationException ex) {
            throw new ServiceException("Không in được hóa đơn POS: " + ex.getMessage());
        }
    }

    private static final class ReceiptPrintable implements Printable {
        private final String[] lines;

        private ReceiptPrintable(String text) {
            this.lines = (text == null ? "" : text).split("\\R", -1);
        }

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) {
            if (pageIndex > 0) {
                return NO_SUCH_PAGE;
            }
            Graphics2D g = (Graphics2D) graphics;
            g.setFont(new Font("Consolas", Font.PLAIN, 9));
            int x = (int) pageFormat.getImageableX();
            int y = (int) pageFormat.getImageableY() + 12;
            int lineHeight = 10;
            for (String line : lines) {
                if (y > pageFormat.getImageableY() + pageFormat.getImageableHeight() - lineHeight) {
                    break;
                }
                if (line != null && !line.isEmpty()) {
                    g.drawString(line, x, y);
                }
                y += lineHeight;
            }
            return PAGE_EXISTS;
        }
    }

    private void appendLines(StringBuilder out, java.util.List<CheckoutInvoiceChargeLine> lines) {
        if (lines == null) {
            return;
        }
        for (CheckoutInvoiceChargeLine line : lines) {
            appendChargeLine(out, line);
        }
    }

    private String roomHeading(CheckoutInvoiceRoomBreakdown room) {
        String roomName = normalizeRoomName(room != null ? room.roomName() : "");
        return roomName.isBlank() ? "Phòng" : roomName;
    }

    private void appendChargeLine(StringBuilder out, CheckoutInvoiceChargeLine line) {
        if (line == null) {
            return;
        }
        if (isProratedRoomStage(line)) {
            appendProratedRoomStage(out, line);
            return;
        }
        if (isNightlyRoomChangeLine(line)) {
            appendNightlyRoomChangeLine(out, line);
            return;
        }
        String description = receiptLineDescription(line);
        appendWrappedMoney(out, description, line.amount());
        if (shouldPrintRoomChangeNote(line)) {
            appendWrapped(out, normalizeVietnameseReceiptText(line.note()), "");
        }
        if (shouldPrintTimeRange(line) && (line.startTime() != null || line.endTime() != null)) {
            String time = formatDateTime(line.startTime()) + " - " + formatDateTime(line.endTime());
            appendWrapped(out, time.trim(), "  ");
        }
        if (shouldPrintNote(line)) {
            appendWrapped(out, "Ghi chú: " + normalizeVietnameseReceiptText(line.note()), "  ");
        }
    }

    private void appendNightlyRoomChangeLine(StringBuilder out, CheckoutInvoiceChargeLine line) {
        appendWrapped(out, receiptLineDescription(line), "");
        appendWrappedMoneyText(out, nightlyQuantityPriceText(line), money(line.amount()));
        if (line.startTime() != null || line.endTime() != null) {
            String time = formatDateTime(line.startTime()) + " - " + formatDateTime(line.endTime());
            appendWrapped(out, time.trim(), "  ");
        }
    }

    private void appendProratedRoomStage(StringBuilder out, CheckoutInvoiceChargeLine line) {
        appendWrapped(out, proratedStageTitle(line.description(), line.quantity()) + ":", "");
        appendWrappedMoneyText(out, money(line.unitPrice()) + " x " + proratedRatio(line.quantity()), money(line.amount()));
        if (line.startTime() != null || line.endTime() != null) {
            String time = formatDateTime(line.startTime()) + " - " + formatDateTime(line.endTime());
            appendWrapped(out, time.trim(), "  ");
        }
    }

    private void appendCancelledRoom(StringBuilder out, CheckoutInvoiceRoomBreakdown room) {
        BigDecimal deposit = sum(room.depositReceipts());
        BigDecimal penalty = deposit.multiply(new BigDecimal("0.30")).setScale(0, RoundingMode.HALF_UP);
        BigDecimal refund = deposit.subtract(penalty);
        appendMoney(out, "Tiền cọc ban đầu", deposit);
        appendMoney(out, "Tiền phạt hủy 30%", penalty);
        appendMoney(out, "Tiền hoàn 70%", refund.negate());
    }

    private boolean isCancelledRoom(CheckoutInvoiceRoomBreakdown room) {
        if (room == null || room.roomCharges() == null) {
            return false;
        }
        return room.roomCharges().stream().anyMatch(line ->
                line != null && line.note() != null && "Cancelled".equalsIgnoreCase(line.note()));
    }

    private BigDecimal cancellationPenalty(CheckoutInvoiceDraft draft) {
        if (draft == null || draft.roomBreakdowns() == null) {
            return BigDecimal.ZERO;
        }
        return draft.roomBreakdowns().stream()
                .filter(this::isCancelledRoom)
                .map(room -> sum(room.depositReceipts()).multiply(new BigDecimal("0.30")).setScale(0, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sum(List<CheckoutInvoiceChargeLine> lines) {
        if (lines == null) {
            return BigDecimal.ZERO;
        }
        return lines.stream()
                .map(line -> line != null ? safeAmount(line.amount()) : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void appendKeyValue(StringBuilder out, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        out.append(keyValueLine(key, value.trim())).append("\n");
    }

    private String keyValueLine(String key, String value) {
        return line(safe(key), safe(value));
    }

    private void appendMoney(StringBuilder out, String label, BigDecimal amount) {
        appendWrappedMoney(out, label, amount);
    }

    private void appendVatIncluded(StringBuilder out, BigDecimal taxableGross, LocalDate atDate) {
        BigDecimal rate = vatRate(atDate);
        BigDecimal tax = includedVat(taxableGross, rate);
        if (rate.compareTo(BigDecimal.ZERO) <= 0 || tax.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        appendWrappedMoney(out, "VAT " + rate.stripTrailingZeros().toPlainString() + "% đã gồm", tax);
    }

    private BigDecimal includedVat(BigDecimal grossAmount, BigDecimal rate) {
        BigDecimal gross = safeAmount(grossAmount);
        if (gross.compareTo(BigDecimal.ZERO) <= 0 || rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return gross.multiply(rate).divide(HUNDRED.add(rate), 0, RoundingMode.HALF_UP);
    }

    private BigDecimal vatRate(LocalDate atDate) {
        String override = EnvReader.get("HOTEL_VAT_RATE", "").trim();
        if (!override.isBlank()) {
            try {
                return new BigDecimal(override.replace(",", "."));
            } catch (NumberFormatException ignored) {
                // Use date-based default below.
            }
        }
        LocalDate date = atDate != null ? atDate : LocalDate.now();
        return !date.isAfter(DEFAULT_REDUCED_VAT_UNTIL)
                ? DEFAULT_REDUCED_VAT_RATE
                : DEFAULT_STANDARD_VAT_RATE;
    }

    private void appendWrappedMoney(StringBuilder out, String label, BigDecimal amount) {
        appendWrappedMoneyText(out, label, money(amount));
    }

    private void appendWrappedMoneyText(StringBuilder out, String label, String right) {
        String left = safe(label);
        String value = safe(right);
        int firstWidth = Math.max(8, WIDTH - value.length() - 1);
        List<String> parts = wrapParts(left, firstWidth);
        if (parts.isEmpty()) {
            out.append(line("", value)).append("\n");
            return;
        }
        out.append(line(parts.get(0), value)).append("\n");
        for (int i = 1; i < parts.size(); i++) {
            out.append(parts.get(i)).append("\n");
        }
    }

    private void appendWrapped(StringBuilder out, String text, String prefix) {
        for (String part : wrapParts(safe(prefix) + safe(text), WIDTH)) {
            out.append(part).append("\n");
        }
    }

    private String wrap(String text) {
        String s = text == null ? "" : text.trim();
        if (s.length() <= WIDTH) {
            return s + "\n";
        }
        StringBuilder out = new StringBuilder();
        while (s.length() > WIDTH) {
            int cut = Math.max(1, s.lastIndexOf(' ', WIDTH));
            out.append(s, 0, cut).append("\n");
            s = s.substring(cut).trim();
        }
        return out.append(s).append("\n").toString();
    }

    private List<String> wrapParts(String text, int width) {
        String s = text == null ? "" : text.trim();
        List<String> out = new ArrayList<>();
        if (s.isEmpty()) {
            return out;
        }
        int max = Math.max(1, width);
        while (s.length() > max) {
            int cut = s.lastIndexOf(' ', max);
            if (cut <= 0) {
                cut = max;
            }
            out.add(s.substring(0, cut).trim());
            s = s.substring(cut).trim();
        }
        if (!s.isEmpty()) {
            out.add(s);
        }
        return out;
    }

    private String line(String left, String right) {
        String l = left == null ? "" : left;
        String r = right == null ? "" : right;
        int spaces = Math.max(1, WIDTH - l.length() - r.length());
        return l + " ".repeat(spaces) + r;
    }

    private String center(String text) {
        String s = text == null ? "" : text;
        int pad = Math.max(0, (WIDTH - s.length()) / 2);
        return " ".repeat(pad) + s;
    }

    private String money(BigDecimal amount) {
        BigDecimal safe = safeAmount(amount);
        String sign = safe.compareTo(BigDecimal.ZERO) < 0 ? "-" : "";
        return sign + vnd.format(safe.abs().setScale(0, RoundingMode.HALF_UP)) + "đ";
    }

    private static BigDecimal safeAmount(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private static String safe(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("→", "->")
                .replace("–", "-")
                .replace("—", "-");
    }

    private static String normalizeVietnameseReceiptText(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return safe(value)
                .replace("WalkIn", "khách vãng lai")
                .replace("PreBooked", "khách đặt trước")
                .replace("NoShow", "vắng mặt")
                .replace("CheckinOut", "đã trả phòng")
                .replace("CheckedOut", "đã trả phòng")
                .replace("CheckedIn", "đang lưu trú")
                .replace("Cancelled", "đã hủy")
                .replace("RoomCharge", "tiền phòng")
                .replace("ServiceCharge", "dịch vụ")
                .replace("DamageCharge", "phụ thu tài sản")
                .replace("TimeSurcharge", "phụ thu thời gian")
                .replace("Deposit", "tiền cọc")
                .replace("Cash", "tiền mặt")
                .replace("BankTransfer", "chuyển khoản")
                .replace("Room", "phòng")
                .replace("Night", "đêm")
                .replace("Hour", "giờ")
                .replace("Phòng Phòng", "Phòng");
    }

    private static String receiptLineDescription(CheckoutInvoiceChargeLine line) {
        String type = safe(line.type()).trim();
        String description = stripInternalCodes(normalizeVietnameseReceiptText(line.description()));
        if ("ServiceCharge".equalsIgnoreCase(type)) {
            description = stripLeadingWords(description, "Dịch vụ", "dịch vụ");
            return appendQuantityX(description, line.quantity());
        }
        if ("Deposit".equalsIgnoreCase(type)) {
            return "Tiền cọc đã thu";
        }
        if ("DamageCharge".equalsIgnoreCase(type)) {
            description = description.replace("Phụ thu hư hại", "Phụ thu tài sản");
            description = description.replace("Phụ thu tài sản Tài sản", "Phụ thu tài sản");
            return appendQuantityX(description, line.quantity());
        }
        if ("TimeSurcharge".equalsIgnoreCase(type)) {
            if (line.unit() != null && "Giờ".equalsIgnoreCase(line.unit().trim())) {
                return appendQuantityX(description, line.quantity());
            }
            return description;
        }
        if (line.quantity() != null && line.unit() != null && !line.unit().isBlank()) {
            description = description + " (" + line.quantity().stripTrailingZeros().toPlainString()
                    + " " + normalizeVietnameseReceiptText(line.unit()) + ")";
        }
        return description;
    }

    private static String stripLeadingWords(String value, String... prefixes) {
        String out = safe(value).trim();
        for (String prefix : prefixes) {
            String p = safe(prefix).trim();
            if (!p.isBlank() && out.regionMatches(true, 0, p, 0, p.length())) {
                out = out.substring(p.length()).trim();
            }
        }
        return out;
    }

    private static String appendQuantityX(String description, BigDecimal quantity) {
        BigDecimal q = quantity != null ? quantity : BigDecimal.ONE;
        return safe(description).trim() + " x " + q.stripTrailingZeros().toPlainString();
    }

    private static String proratedStageTitle(String description, BigDecimal quantity) {
        String ratio = proratedRatio(quantity);
        String text = safe(description).trim();
        int end = text.lastIndexOf(')');
        if (end >= 0) {
            return text.substring(0, end).trim() + "-" + ratio + text.substring(end);
        }
        return text + " (" + ratio + ")";
    }

    private static String proratedRatio(BigDecimal quantity) {
        BigDecimal q = quantity != null ? quantity : BigDecimal.ONE;
        return q.stripTrailingZeros().toPlainString();
    }

    private String nightlyQuantityPriceText(CheckoutInvoiceChargeLine line) {
        BigDecimal q = line.quantity() != null ? line.quantity() : BigDecimal.ONE;
        return q.stripTrailingZeros().toPlainString() + " đêm x " + money(line.unitPrice());
    }

    private static String stripInternalCodes(String value) {
        String out = safe(value).trim();
        if (out.isBlank()) {
            return "";
        }
        out = out.replaceAll("\\s*\\(([A-Z]{2,}\\d[A-Z0-9]*)\\)", "");
        out = out.replaceAll("\\b(?:INV|RSV|RSVD|DR|DRE|DRC|RDD|RDA|RR|RM|ST|LI)[A-Z0-9]+\\b", "");
        out = out.replaceAll("\\s{2,}", " ").trim();
        out = out.replace("Phiếu thu cọc (Tiền mặt)", "Tiền cọc đã thu");
        out = out.replace("Phiếu thu cọc (Chuyển khoản)", "Tiền cọc đã thu");
        return out;
    }

    private static String normalizeRoomName(String value) {
        String roomName = safe(value).trim();
        if (roomName.isBlank()) {
            return "";
        }
        return roomName.regionMatches(true, 0, "Phòng", 0, "Phòng".length())
                ? roomName
                : "Phòng " + roomName;
    }

    private static String formatDateTime(java.time.LocalDateTime value) {
        return value != null ? value.format(DATE_TIME) : "";
    }

    private static boolean isWalkIn(CheckoutInvoiceDraft draft) {
        return draft != null && "WalkIn".equalsIgnoreCase(draft.bookingType());
    }

    private static String staffLabel(CheckoutInvoiceDraft draft) {
        if (draft == null) {
            return "";
        }
        String name = safe(draft.staffName()).trim();
        return !name.isBlank() ? stripInternalCodes(name) : "";
    }

    private static boolean shouldPrintTimeRange(CheckoutInvoiceChargeLine line) {
        return line != null && !isProratedRoomStage(line) && ("RoomCharge".equalsIgnoreCase(line.type())
                || "RoomChangeCharge".equalsIgnoreCase(line.type()));
    }

    private static boolean shouldPrintNote(CheckoutInvoiceChargeLine line) {
        if (line == null || isCompactChargeLine(line)) {
            return false;
        }
        if ("RoomCharge".equalsIgnoreCase(line.type()) || "RoomChangeCharge".equalsIgnoreCase(line.type())) {
            return false;
        }
        String note = line.note();
        if (note == null || note.isBlank()) {
            return false;
        }
        String normalized = note.trim();
        return !"CheckinOut".equalsIgnoreCase(normalized)
                && !"CheckingOut".equalsIgnoreCase(normalized)
                && !"CheckedOut".equalsIgnoreCase(normalized)
                && !"CheckedIn".equalsIgnoreCase(normalized)
                && !"Khoản đã thu, được trừ khi thanh toán".equalsIgnoreCase(normalized)
                && !"Cọc khách vắng mặt đã chuyển doanh thu, không trừ ở thanh toán cuối".equalsIgnoreCase(normalized);
    }

    private static boolean shouldPrintRoomChangeNote(CheckoutInvoiceChargeLine line) {
        return line != null
                && "RoomCharge".equalsIgnoreCase(line.type())
                && line.note() != null
                && line.note().trim().startsWith("Đổi phòng ");
    }

    private static boolean isNightlyRoomChangeLine(CheckoutInvoiceChargeLine line) {
        if (line == null || !"RoomCharge".equalsIgnoreCase(line.type())) {
            return false;
        }
        String description = safe(line.description()).toLowerCase(Locale.ROOT);
        return description.contains("trước đổi phòng") || description.contains("sau đổi phòng");
    }

    private static boolean isCompactChargeLine(CheckoutInvoiceChargeLine line) {
        String type = line.type();
        return "DamageCharge".equalsIgnoreCase(type)
                || "TimeSurcharge".equalsIgnoreCase(type)
                || "ServiceCharge".equalsIgnoreCase(type)
                || "Deposit".equalsIgnoreCase(type);
    }

    private static boolean isProratedRoomStage(CheckoutInvoiceChargeLine line) {
        if (line == null || !"RoomCharge".equalsIgnoreCase(line.type())) {
            return false;
        }
        return safe(line.description()).toLowerCase(Locale.ROOT).contains("giai đoạn");
    }
}
