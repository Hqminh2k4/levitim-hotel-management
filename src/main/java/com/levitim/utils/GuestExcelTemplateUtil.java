package com.levitim.utils;

import com.levitim.entities.Guest;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Excel mẫu / import: phần chào mừng, hướng dẫn ngắn, bảng ví dụ (cùng tên cột), lời chúc, rồi bảng nhập (tiêu đề xanh).
 * Import tìm dòng tiêu đề khớp cuối cùng (để không nhầm bảng ví dụ). Chỉ chấp nhận file có đúng một sheet.
 * Cột «CCCD / Hộ chiếu» và SĐT ở bảng xanh dùng định dạng Text để giữ số 0 đầu. File cũ chỉ ghi «CCCD» vẫn đọc được.
 */
public final class GuestExcelTemplateUtil {

    /** Giới hạn dung lượng file .xlsx từ khách (chống file quá lớn). */
    public static final int MAX_IMPORT_FILE_BYTES = 5 * 1024 * 1024;
    /** Giới hạn số dòng sheet (0-based last index check). */
    public static final int MAX_IMPORT_LAST_ROW_INDEX = 2000;

    private static final DateTimeFormatter[] DOB_FORMATS = new DateTimeFormatter[] {
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ISO_LOCAL_DATE
    };

    /** Tiêu đề cột trên file mẫu / bảng nhập (khớp khi import). */
    public static final String HEADER_IDENTITY = "CCCD / Hộ chiếu";
    private static final String HEADER_IDENTITY_LEGACY = "CCCD";

    /**
     * Hàng meta trên file (cột A nhãn, cột B giá trị) — import đọc để gắn {@code GuestDetail} đúng phiếu.
     */
    public static final String META_RESERVATION_LABEL = "Mã phiếu đặt phòng";

    private static final String[] DATA_HEADERS = {
            "Họ và tên",
            HEADER_IDENTITY,
            "SĐT",
            "Email",
            "Địa chỉ",
            "Giới tính",
            "Ngày sinh",
            "Quốc tịch"
    };

    private GuestExcelTemplateUtil() {
    }

    /**
     * Một dòng đọc từ Excel: {@code problem} null nghĩa là dữ liệu hợp lệ và có thể gọi lưu {@link Guest}.
     */
    public record ExcelGuestRow(int excelRow1Based, Guest guest, String problem) {
    }

    /**
     * Kết quả đọc file mẫu: mã phiếu (nếu có) và các dòng khách.
     */
    public record GuestImportBundle(String reservationIdOrNull, List<ExcelGuestRow> rows) {
    }

    public static void writeTemplateXlsx(OutputStream out) throws Exception {
        writeTemplateXlsx(out, null);
    }

    /**
     * @param reservationIdOrNull nếu có — ghi hàng meta để import tự gắn phiếu đặt phòng.
     */
    public static void writeTemplateXlsx(OutputStream out, String reservationIdOrNull) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sh = wb.createSheet("KhachHang");

            DataFormat df = wb.createDataFormat();
            XSSFCellStyle textStyle = wb.createCellStyle();
            textStyle.setDataFormat(df.getFormat("@"));

            XSSFFont titleFont = wb.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 18);
            titleFont.setFontName("Arial");
            XSSFCellStyle titleStyle = wb.createCellStyle();
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            titleStyle.setWrapText(true);

            XSSFFont subFont = wb.createFont();
            subFont.setFontName("Arial");
            subFont.setFontHeightInPoints((short) 11);
            XSSFCellStyle wrapStyle = wb.createCellStyle();
            wrapStyle.setFont(subFont);
            wrapStyle.setWrapText(true);
            wrapStyle.setVerticalAlignment(VerticalAlignment.TOP);

            XSSFFont boldFont = wb.createFont();
            boldFont.setBold(true);
            boldFont.setFontName("Arial");
            boldFont.setFontHeightInPoints((short) 12);
            XSSFCellStyle boldWrap = wb.createCellStyle();
            boldWrap.setFont(boldFont);
            boldWrap.setWrapText(true);

            XSSFFont tableHeadFont = wb.createFont();
            tableHeadFont.setBold(true);
            tableHeadFont.setFontName("Arial");
            tableHeadFont.setFontHeightInPoints((short) 11);
            tableHeadFont.setColor(IndexedColors.WHITE.getIndex());
            XSSFCellStyle tableHeadStyle = wb.createCellStyle();
            tableHeadStyle.setFont(tableHeadFont);
            tableHeadStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            tableHeadStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            tableHeadStyle.setAlignment(HorizontalAlignment.CENTER);
            tableHeadStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            tableHeadStyle.setWrapText(true);

            XSSFCellStyle exampleHeadStyle = wb.createCellStyle();
            exampleHeadStyle.cloneStyleFrom(tableHeadStyle);
            exampleHeadStyle.setFillForegroundColor(IndexedColors.GREY_50_PERCENT.getIndex());
            exampleHeadStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            exampleHeadStyle.setBorderTop(BorderStyle.THIN);
            exampleHeadStyle.setBorderBottom(BorderStyle.THIN);
            exampleHeadStyle.setBorderLeft(BorderStyle.THIN);
            exampleHeadStyle.setBorderRight(BorderStyle.THIN);
            exampleHeadStyle.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            exampleHeadStyle.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            exampleHeadStyle.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            exampleHeadStyle.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());

            XSSFCellStyle exampleDataStyle = wb.createCellStyle();
            exampleDataStyle.setFont(subFont);
            exampleDataStyle.setWrapText(true);
            exampleDataStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            exampleDataStyle.setBorderTop(BorderStyle.THIN);
            exampleDataStyle.setBorderBottom(BorderStyle.THIN);
            exampleDataStyle.setBorderLeft(BorderStyle.THIN);
            exampleDataStyle.setBorderRight(BorderStyle.THIN);
            exampleDataStyle.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            exampleDataStyle.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            exampleDataStyle.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            exampleDataStyle.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());

            XSSFCellStyle exampleDataTextStyle = wb.createCellStyle();
            exampleDataTextStyle.cloneStyleFrom(exampleDataStyle);
            exampleDataTextStyle.setDataFormat(df.getFormat("@"));

            XSSFFont wishFont = wb.createFont();
            wishFont.setFontName("Arial");
            wishFont.setFontHeightInPoints((short) 12);
            wishFont.setBold(true);
            wishFont.setItalic(true);
            wishFont.setColor(IndexedColors.DARK_BLUE.getIndex());
            XSSFCellStyle wishStyle = wb.createCellStyle();
            wishStyle.setFont(wishFont);
            wishStyle.setAlignment(HorizontalAlignment.CENTER);
            wishStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            wishStyle.setWrapText(true);

            int r = 0;
            sh.addMergedRegion(new CellRangeAddress(r, r, 0, 6));
            Row titleRow = sh.createRow(r);
            titleRow.setHeightInPoints(42);
            Cell tc = titleRow.createCell(0);
            tc.setCellValue("Chào mừng Quý khách đến Khách sạn LeViTiM");
            tc.setCellStyle(titleStyle);
            r++;

            if (reservationIdOrNull != null && !reservationIdOrNull.isBlank()) {
                Row metaRow = sh.createRow(r);
                metaRow.setHeightInPoints(22);
                Cell cMetaL = metaRow.createCell(0);
                cMetaL.setCellValue(META_RESERVATION_LABEL);
                cMetaL.setCellStyle(wrapStyle);
                Cell cMetaV = metaRow.createCell(1);
                cMetaV.setCellValue(reservationIdOrNull.trim());
                cMetaV.setCellStyle(wrapStyle);
                for (int c = 2; c <= 6; c++) {
                    metaRow.createCell(c).setCellStyle(wrapStyle);
                }
                sh.addMergedRegion(new CellRangeAddress(r, r, 1, 6));
                r++;
            }

            sh.createRow(r++);
            sh.addMergedRegion(new CellRangeAddress(r, r, 0, 6));
            Row ins = sh.createRow(r);
            ins.setHeightInPoints(72);
            Cell ic = ins.createCell(0);
            ic.setCellValue(
                    "HƯỚNG DẪN (ngắn gọn)\n"
                            + "• Nếu có hàng «Mã phiếu đặt phòng» phía trên: không xóa — hệ thống dùng để nhập danh sách đúng phiếu.\n"
                            + "• Cột «CCCD / Hộ chiếu» và SĐT ở bảng xanh: ô đã đặt dạng Văn bản để giữ số 0 đầu (vd. 0909…). "
                            + "Khách nước ngoài: ghi số hộ chiếu vào cột đó (tối đa 15 ký tự).\n"
                            + "• Ngày sinh: dd/MM/yyyy. Giới tính: bắt buộc, chỉ ghi Nam hoặc Nữ (không để trống).\n"
                            + "• Chỉ điền khách vào các dòng dưới tiêu đề màu xanh — không xóa dòng tiêu đề đó."
            );
            ic.setCellStyle(wrapStyle);
            r++;

            sh.addMergedRegion(new CellRangeAddress(r, r, 0, 6));
            Row exLabel = sh.createRow(r);
            exLabel.setHeightInPoints(20);
            Cell el = exLabel.createCell(0);
            el.setCellValue("VÍ DỤ MINH HỌA (tham khảo — không nhập vào đây)");
            el.setCellStyle(boldWrap);
            r++;

            Row exHeader = sh.createRow(r);
            exHeader.setHeightInPoints(22);
            for (int c = 0; c < DATA_HEADERS.length; c++) {
                Cell cell = exHeader.createCell(c);
                cell.setCellValue(DATA_HEADERS[c]);
                cell.setCellStyle(exampleHeadStyle);
            }
            r++;

            Row exData = sh.createRow(r);
            exData.setHeightInPoints(26);
            String[] sample = {
                    "Nguyễn Văn A",
                    "079123456789",
                    "0909123456",
                    "nguyenvana@example.com",
                    "123 Đường ABC, TP.HCM",
                    "Nam",
                    "15/08/1990",
                    "Việt Nam"
            };
            for (int c = 0; c < DATA_HEADERS.length; c++) {
                Cell cell = exData.createCell(c);
                cell.setCellValue(sample[c]);
                cell.setCellStyle((c == 1 || c == 2) ? exampleDataTextStyle : exampleDataStyle);
            }
            r++;

            sh.createRow(r++);

            sh.addMergedRegion(new CellRangeAddress(r, r, 0, 6));
            Row wishRow = sh.createRow(r);
            wishRow.setHeightInPoints(36);
            Cell wcell = wishRow.createCell(0);
            wcell.setCellValue(
                    "Chúc Quý khách có trải nghiệm tốt nhất tại Khách sạn LeViTiM "
                            + "cùng các dịch vụ chúng tôi mang đến."
            );
            wcell.setCellStyle(wishStyle);
            r++;

            sh.createRow(r++);

            sh.addMergedRegion(new CellRangeAddress(r, r, 0, 6));
            Row banner = sh.createRow(r);
            banner.setHeightInPoints(24);
            Cell bc = banner.createCell(0);
            bc.setCellValue("▼ BẢNG NHẬP LIỆU — Mỗi khách một dòng ngay dưới tiêu đề xanh (giữ nguyên dòng tiêu đề).");
            bc.setCellStyle(boldWrap);
            r++;

            Row header = sh.createRow(r);
            header.setHeightInPoints(24);
            for (int c = 0; c < DATA_HEADERS.length; c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(DATA_HEADERS[c]);
                cell.setCellStyle(tableHeadStyle);
            }
            int dataHeaderRowIndex = r;
            r++;

            final int prefillRows = 120;
            for (int i = 0; i < prefillRows; i++) {
                Row dataRow = sh.createRow(r + i);
                for (int c = 0; c < DATA_HEADERS.length; c++) {
                    Cell cell = dataRow.createCell(c);
                    cell.setCellValue("");
                    if (c == 1 || c == 2) {
                        cell.setCellStyle(textStyle);
                    }
                }
            }

            for (int c = 0; c < DATA_HEADERS.length; c++) {
                sh.setColumnWidth(c, c == 0 ? 22 * 256 : c == 3 ? 28 * 256 : 16 * 256);
            }

            sh.createFreezePane(0, dataHeaderRowIndex + 1);

            wb.write(out);
        }
    }

    /**
     * Mẫu gửi khách: chỉ hàng meta mã phiếu (nếu có) + bảng nhập liệu — không có ví dụ / lời chào (Word .docx chứa hướng dẫn).
     */
    public static void writeDataOnlyTemplateXlsx(OutputStream out, String reservationIdOrNull) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sh = wb.createSheet("KhachHang");

            DataFormat df = wb.createDataFormat();
            XSSFCellStyle textStyle = wb.createCellStyle();
            textStyle.setDataFormat(df.getFormat("@"));

            XSSFFont subFont = wb.createFont();
            subFont.setFontName("Arial");
            subFont.setFontHeightInPoints((short) 11);
            XSSFCellStyle wrapStyle = wb.createCellStyle();
            wrapStyle.setFont(subFont);
            wrapStyle.setWrapText(true);
            wrapStyle.setVerticalAlignment(VerticalAlignment.TOP);

            XSSFFont tableHeadFont = wb.createFont();
            tableHeadFont.setBold(true);
            tableHeadFont.setFontName("Arial");
            tableHeadFont.setFontHeightInPoints((short) 11);
            tableHeadFont.setColor(IndexedColors.WHITE.getIndex());
            XSSFCellStyle tableHeadStyle = wb.createCellStyle();
            tableHeadStyle.setFont(tableHeadFont);
            tableHeadStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            tableHeadStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            tableHeadStyle.setAlignment(HorizontalAlignment.CENTER);
            tableHeadStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            tableHeadStyle.setWrapText(true);

            int r = 0;
            if (reservationIdOrNull != null && !reservationIdOrNull.isBlank()) {
                Row metaRow = sh.createRow(r);
                metaRow.setHeightInPoints(22);
                Cell cMetaL = metaRow.createCell(0);
                cMetaL.setCellValue(META_RESERVATION_LABEL);
                cMetaL.setCellStyle(wrapStyle);
                Cell cMetaV = metaRow.createCell(1);
                cMetaV.setCellValue(reservationIdOrNull.trim());
                cMetaV.setCellStyle(wrapStyle);
                for (int c = 2; c <= 7; c++) {
                    metaRow.createCell(c).setCellStyle(wrapStyle);
                }
                sh.addMergedRegion(new CellRangeAddress(r, r, 1, 7));
                r++;
                sh.createRow(r++);
            }

            Row header = sh.createRow(r);
            header.setHeightInPoints(24);
            for (int c = 0; c < DATA_HEADERS.length; c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(DATA_HEADERS[c]);
                cell.setCellStyle(tableHeadStyle);
            }
            int dataHeaderRowIndex = r;
            r++;

            final int prefillRows = 120;
            for (int i = 0; i < prefillRows; i++) {
                Row dataRow = sh.createRow(r + i);
                for (int c = 0; c < DATA_HEADERS.length; c++) {
                    Cell cell = dataRow.createCell(c);
                    cell.setCellValue("");
                    if (c == 1 || c == 2) {
                        cell.setCellStyle(textStyle);
                    }
                }
            }

            for (int c = 0; c < DATA_HEADERS.length; c++) {
                sh.setColumnWidth(c, c == 0 ? 22 * 256 : c == 3 ? 28 * 256 : 16 * 256);
            }

            sh.createFreezePane(0, dataHeaderRowIndex + 1);

            wb.write(out);
        }
    }

    /**
     * Đọc từng dòng khách kèm số dòng Excel (1-based) và lỗi kiểm tra (nếu có). Chỉ dòng có dữ liệu mới trả về.
     */
    public static List<ExcelGuestRow> readGuestRowsForImport(Path path) throws Exception {
        return readGuestImportBundle(path).rows();
    }

    /**
     * Đọc mã phiếu (hàng meta) và các dòng khách dưới tiêu đề xanh.
     */
    public static GuestImportBundle readGuestImportBundle(Path path) throws Exception {
        validateImportFile(path);
        try (InputStream in = Files.newInputStream(path);
             XSSFWorkbook wb = new XSSFWorkbook(in)) {
            int sheetCount = wb.getNumberOfSheets();
            if (sheetCount != 1) {
                if (sheetCount < 1) {
                    throw new IllegalArgumentException("File không có sheet dữ liệu. Hãy dùng file .xlsx từ mẫu của khách sạn.");
                }
                throw new IllegalArgumentException(
                        "File chỉ được có đúng 1 sheet (một trang tính). Hiện có "
                                + sheetCount
                                + " sheet. Hãy xóa sheet thừa, chỉ giữ trang khách hàng, rồi lưu lại."
                );
            }
            Sheet sh = wb.getSheetAt(0);
            if (sh == null) {
                return new GuestImportBundle(null, List.of());
            }
            if (sh.getLastRowNum() > MAX_IMPORT_LAST_ROW_INDEX) {
                throw new IllegalArgumentException(
                        "File có quá nhiều dòng (vượt quá " + (MAX_IMPORT_LAST_ROW_INDEX + 1) + " dòng). "
                                + "Hãy tách nhỏ file hoặc xóa dòng trống thừa."
                );
            }
            String rid = readEmbeddedReservationId(sh);
            List<ExcelGuestRow> rows = readGuestRowsFromSheet(sh);
            return new GuestImportBundle(rid, rows);
        }
    }

    private static List<ExcelGuestRow> readGuestRowsFromSheet(Sheet sh) throws IllegalArgumentException {
        List<ExcelGuestRow> out = new ArrayList<>();
        int headerIdx = findDataHeaderRowIndex(sh);
        Row header = sh.getRow(headerIdx);
        if (header == null) {
            throw new IllegalArgumentException("Không đọc được dòng tiêu đề bảng khách.");
        }
        Map<String, Integer> col = mapHeader(header);
        aliasIdentityColumnHeader(col);
        require(col, "Họ và tên");
        require(col, HEADER_IDENTITY);
        require(col, "SĐT");
        DataFormatter fmt = new DataFormatter(Locale.forLanguageTag("vi-VN"));
        for (int r = headerIdx + 1; r <= sh.getLastRowNum(); r++) {
            Row row = sh.getRow(r);
            if (row == null) {
                continue;
            }
            int excelRow = r + 1;
            String nameRaw = text(row, col, "Họ và tên", fmt);
            String cccdRaw = text(row, col, HEADER_IDENTITY, fmt);
            String phoneRaw = text(row, col, "SĐT", fmt);
            String emailRaw = text(row, col, "Email", fmt);
            if (nameRaw.isBlank() && cccdRaw.isBlank() && phoneRaw.isBlank() && emailRaw.isBlank()) {
                continue;
            }
            String addrRaw = text(row, col, "Địa chỉ", fmt);
            String natRaw = text(row, col, "Quốc tịch", fmt);
            String genderRaw = text(row, col, "Giới tính", fmt);
            String dobRaw = text(row, col, "Ngày sinh", fmt);

            List<String> issues = new ArrayList<>();
            checkCellSafety(nameRaw, "Họ và tên", issues);
            checkCellSafety(cccdRaw, HEADER_IDENTITY, issues);
            checkCellSafety(phoneRaw, "SĐT", issues);
            checkCellSafety(emailRaw, "Email", issues);
            checkCellSafety(addrRaw, "Địa chỉ", issues);
            checkCellSafety(natRaw, "Quốc tịch", issues);
            checkCellSafety(genderRaw, "Giới tính", issues);
            checkCellSafety(dobRaw, "Ngày sinh", issues);

            String name = ExcelCellGuards.trimToMax(nameRaw, 100);
            String cccd = ExcelCellGuards.trimToMax(cccdRaw, 15);
            String phone = ExcelCellGuards.trimToMax(phoneRaw.replaceAll("\\s+", ""), 15);
            String email = trimOrNull(ExcelCellGuards.trimToMax(emailRaw, 100));
            String addr = trimOrNull(ExcelCellGuards.trimToMax(addrRaw, 255));
            String nat = trimOrNull(ExcelCellGuards.trimToMax(natRaw, 50));

            addIfNonNull(issues, validateRequiredName(name));
            addIfNonNull(issues, validateCccd(cccd));
            addIfNonNull(issues, validatePhone(phone));
            addIfNonNull(issues, validateEmail(email));
            String gErr = strictGenderFeedback(genderRaw);
            addIfNonNull(issues, gErr);
            String dobErr = dobFeedback(dobRaw, row, col, fmt);
            addIfNonNull(issues, dobErr);

            if (!issues.isEmpty()) {
                out.add(new ExcelGuestRow(excelRow, null, joinIssues(issues)));
                continue;
            }
            Guest g = new Guest();
            g.setFullName(name);
            g.setIdentityCard(cccd);
            g.setPhone(phone);
            g.setEmail(email);
            g.setGuestAddress(addr);
            g.setNationality(nat != null ? nat : "Vietnam");
            g.setGender(parseGender(genderRaw));
            g.setDateOfBirth(parseDob(row, col, fmt));
            out.add(new ExcelGuestRow(excelRow, g, null));
        }
        return out;
    }

    /**
     * Quét vài dòng đầu: ô A là nhãn «Mã phiếu đặt phòng», ô B là mã.
     */
    private static String readEmbeddedReservationId(Sheet sh) {
        DataFormatter fmt = new DataFormatter(Locale.forLanguageTag("vi-VN"));
        String want = normalizeHeader(META_RESERVATION_LABEL);
        int last = Math.min(sh.getLastRowNum(), 45);
        for (int r = 0; r <= last; r++) {
            Row row = sh.getRow(r);
            if (row == null) {
                continue;
            }
            Cell a = row.getCell(0);
            if (a == null) {
                continue;
            }
            String label = normalizeHeader(fmt.formatCellValue(a));
            if (!want.equals(label)) {
                continue;
            }
            Cell b = row.getCell(1);
            if (b == null) {
                return null;
            }
            String v = fmt.formatCellValue(b).trim();
            return v.isBlank() ? null : v;
        }
        return null;
    }

    /**
     * Chỉ trả về các khách đọc được và qua kiểm tra (tương thích code cũ).
     */
    public static List<Guest> readGuestsFromXlsx(Path path) throws Exception {
        List<Guest> list = new ArrayList<>();
        for (ExcelGuestRow er : readGuestRowsForImport(path)) {
            if (er.problem() == null && er.guest() != null) {
                list.add(er.guest());
            }
        }
        return list;
    }

    private static void validateImportFile(Path path) throws IOException {
        if (path == null || !Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Không tìm thấy file. Vui lòng chọn lại file .xlsx.");
        }
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".xlsx")) {
            throw new IllegalArgumentException("Chỉ chấp nhận file đuôi .xlsx.");
        }
        long sz = Files.size(path);
        if (sz <= 0 || sz > MAX_IMPORT_FILE_BYTES) {
            throw new IllegalArgumentException(
                    "File không hợp lệ hoặc quá lớn (tối đa " + (MAX_IMPORT_FILE_BYTES / (1024 * 1024)) + " MB). "
                            + "Hãy dùng mẫu Excel của khách sạn."
            );
        }
    }

    private static void checkCellSafety(String value, String columnLabel, List<String> issues) {
        if (value == null || value.isBlank()) {
            return;
        }
        if (ExcelCellGuards.hasNullByte(value)) {
            issues.add("Cột «" + columnLabel + "» chứa ký tự không hợp lệ.");
            return;
        }
        if (ExcelCellGuards.hasFormulaInjectionPrefix(value)) {
            issues.add(
                    "Cột «" + columnLabel + "» không được bắt đầu bằng =, +, - hoặc @ "
                            + "(Excel có thể coi là công thức). Hãy xóa ký tự đó và nhập lại."
            );
        }
    }

    private static void addIfNonNull(List<String> issues, String msg) {
        if (msg != null && !msg.isBlank()) {
            issues.add(msg);
        }
    }

    private static String joinIssues(List<String> issues) {
        StringBuilder sb = new StringBuilder();
        for (String s : issues) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(s);
            if (sb.length() > 400) {
                break;
            }
        }
        return sb.toString();
    }

    private static String validateRequiredName(String name) {
        if (name == null || name.isBlank()) {
            return "Thiếu họ và tên.";
        }
        return null;
    }

    private static String validateCccd(String c) {
        if (c == null || c.isBlank()) {
            return "Thiếu số CCCD hoặc số hộ chiếu.";
        }
        if (c.length() > 15) {
            return "CCCD / hộ chiếu quá dài (tối đa 15 ký tự).";
        }
        if (!c.matches("[\\dA-Za-z]+")) {
            return "CCCD / hộ chiếu chỉ gồm chữ và số (không dấu cách).";
        }
        return null;
    }

    private static String validatePhone(String p) {
        if (p == null || p.isBlank()) {
            return "Thiếu số điện thoại.";
        }
        if (p.length() > 15) {
            return "Số điện thoại quá dài (tối đa 15 ký tự).";
        }
        if (!p.matches("0\\d{7,14}")) {
            return "Số điện thoại chỉ gồm chữ số, bắt đầu bằng số 0, độ dài 8-15 ký tự.";
        }
        return null;
    }

    private static String validateEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        if (email.length() > 100) {
            return "Email quá dài (tối đa 100 ký tự).";
        }
        if (!email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            return "Email không đúng định dạng.";
        }
        return null;
    }

    private static String strictGenderFeedback(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Cột «Giới tính» bắt buộc ghi Nam hoặc Nữ.";
        }
        if (parseGender(raw) != null) {
            return null;
        }
        return "Cột «Giới tính» bắt buộc ghi Nam hoặc Nữ.";
    }

    private static String dobFeedback(String dobRaw, Row row, Map<String, Integer> col, DataFormatter fmt) {
        if (dobRaw == null || dobRaw.isBlank()) {
            return null;
        }
        if (parseDob(row, col, fmt) == null) {
            return "Cột «Ngày sinh» không đúng định dạng (dùng dd/MM/yyyy) hoặc để trống.";
        }
        return null;
    }

    /** File cũ chỉ có cột «CCCD» — map sang key của «CCCD / Hộ chiếu» để đọc thống nhất. */
    private static void aliasIdentityColumnHeader(Map<String, Integer> col) {
        String kNew = normalizeHeader(HEADER_IDENTITY);
        String kOld = normalizeHeader(HEADER_IDENTITY_LEGACY);
        if (col.containsKey(kOld) && !col.containsKey(kNew)) {
            col.put(kNew, col.get(kOld));
        }
    }

    /**
     * Tìm dòng tiêu đề bảng nhập (đủ cột Họ và tên, CCCD hoặc CCCD/Hộ chiếu, SĐT): lấy dòng khớp cuối cùng trong sheet,
     * để bảng ví dụ phía trên (cùng tên cột) không bị đọc nhầm là bảng chính.
     */
    private static int findDataHeaderRowIndex(Sheet sh) {
        int last = sh.getLastRowNum();
        int found = -1;
        for (int r = 0; r <= last; r++) {
            Row row = sh.getRow(r);
            if (row == null) {
                continue;
            }
            if (isDataHeaderRow(row)) {
                found = r;
            }
        }
        if (found < 0) {
            throw new IllegalArgumentException(
                    "Không tìm thấy dòng tiêu đề bảng (cần các cột: Họ và tên, CCCD / Hộ chiếu (hoặc CCCD ở file cũ), SĐT, …). "
                            + "Vui lòng dùng file mẫu từ phần mềm hoặc giữ nguyên dòng tiêu đề màu xanh."
            );
        }
        return found;
    }

    private static boolean isDataHeaderRow(Row row) {
        Map<String, Integer> m = mapHeader(row);
        boolean hasId = m.containsKey(normalizeHeader(HEADER_IDENTITY))
                || m.containsKey(normalizeHeader(HEADER_IDENTITY_LEGACY));
        return m.containsKey(normalizeHeader("Họ và tên"))
                && hasId
                && m.containsKey(normalizeHeader("SĐT"));
    }

    private static void require(Map<String, Integer> col, String name) throws IllegalArgumentException {
        if (!col.containsKey(normalizeHeader(name))) {
            throw new IllegalArgumentException("Thiếu cột bắt buộc trong file: \"" + name + "\".");
        }
    }

    private static Map<String, Integer> mapHeader(Row header) {
        Map<String, Integer> m = new HashMap<>();
        DataFormatter fmt = new DataFormatter(Locale.forLanguageTag("vi-VN"));
        for (int c = 0; c < header.getLastCellNum(); c++) {
            Cell cell = header.getCell(c);
            if (cell == null) {
                continue;
            }
            String raw = fmt.formatCellValue(cell);
            String key = normalizeHeader(raw);
            if (!key.isEmpty()) {
                m.putIfAbsent(key, c);
            }
        }
        return m;
    }

    private static String normalizeHeader(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace('\u00A0', ' ').trim().toLowerCase(Locale.ROOT);
    }

    private static String text(Row row, Map<String, Integer> col, String header, DataFormatter fmt) {
        Integer idx = col.get(normalizeHeader(header));
        if (idx == null) {
            return "";
        }
        Cell cell = row.getCell(idx);
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return "";
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            try {
                LocalDateTime ldt = DateUtil.getLocalDateTime(cell.getNumericCellValue());
                return ldt.toLocalDate().format(DOB_FORMATS[0]);
            } catch (Exception e) {
                return fmt.formatCellValue(cell);
            }
        }
        return fmt.formatCellValue(cell).trim();
    }

    private static String trimOrNull(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        return s.trim();
    }

    private static Boolean parseGender(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("nam")) {
            return true;
        }
        if (s.startsWith("nữ") || s.startsWith("nu")) {
            return false;
        }
        return null;
    }

    private static LocalDateTime parseDob(Row row, Map<String, Integer> col, DataFormatter fmt) {
        String t = text(row, col, "Ngày sinh", fmt);
        if (t.isBlank()) {
            return null;
        }
        Integer idx = col.get(normalizeHeader("Ngày sinh"));
        if (idx != null) {
            Cell cell = row.getCell(idx);
            if (cell != null && cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
                try {
                    return DateUtil.getLocalDateTime(cell.getNumericCellValue()).toLocalDate().atStartOfDay();
                } catch (Exception ignored) {
                }
            }
        }
        for (DateTimeFormatter f : DOB_FORMATS) {
            try {
                return LocalDate.parse(t, f).atStartOfDay();
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }
}
