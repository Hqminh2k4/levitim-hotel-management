package com.levitim.services.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.reception.ReceptionRoomCard;
import com.levitim.dto.reception.ShiftHandoverSnapshot;
import com.levitim.dto.reception.ShiftScheduleRow;
import com.levitim.services.ServiceException;
import com.levitim.utils.EmailUtils;

import javax.mail.MessagingException;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ReceptionistService {

    private static final long HANDOVER_OTP_TTL_MS = 60_000L;
    private static final SecureRandom OTP_RANDOM = new SecureRandom();
    private static final ConcurrentHashMap<String, OtpRecord> HANDOVER_OTPS = new ConcurrentHashMap<>();

    private final BookingService bookingService = new BookingService();

    public Optional<ShiftHandoverSnapshot> markOpenShiftOnLogin(String staffId) {
        if (staffId == null || staffId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            ShiftHandoverSnapshot open = findOpenShift(conn, staffId);
            if (open != null) {
                return Optional.of(open);
            }
            LocalDateTime now = LocalDateTime.now();
            String recordId = findAssignedRecordContaining(conn, staffId, now);
            if (recordId == null) {
                return Optional.empty();
            }
            try (PreparedStatement ps = conn.prepareStatement("""
                    UPDATE ShiftRecord
                    SET actualOpenTime = COALESCE(actualOpenTime, ?)
                    WHERE recordId = ?
                    """)) {
                ps.setTimestamp(1, Timestamp.valueOf(now));
                ps.setString(2, recordId);
                ps.executeUpdate();
            }
            return Optional.ofNullable(findShiftByRecordId(conn, recordId));
        } catch (SQLException e) {
            throw new ServiceException("Không ghi nhận được giờ mở ca: " + e.getMessage());
        }
    }

    public Optional<ShiftHandoverSnapshot> currentShift(String staffId) {
        if (staffId == null || staffId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            return Optional.ofNullable(findOpenShift(conn, staffId));
        } catch (SQLException e) {
            throw new ServiceException("Không tải được ca hiện tại: " + e.getMessage());
        }
    }

    public Optional<ShiftHandoverSnapshot> previousClosedShift(String staffId) {
        if (staffId == null || staffId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     SELECT TOP 1 sr.recordId
                     FROM ShiftRecord sr
                     INNER JOIN Shift sh ON sh.shiftId = sr.shiftId
                     WHERE sr.actualCloseTime IS NOT NULL
                       AND sr.staffId <> ?
                     ORDER BY sr.workingDate DESC, sh.startTime DESC, sr.recordId DESC
                     """)) {
            ps.setString(1, staffId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.ofNullable(findShiftByRecordId(conn, rs.getString("recordId")));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new ServiceException("Không tải được ca trước: " + e.getMessage());
        }
    }

    public Optional<ShiftScheduleRow> nextShiftForReceptionist(String currentStaffId) {
        LocalDateTime now = LocalDateTime.now();
        String excludedStaffId = currentStaffId == null ? "" : currentStaffId.trim();
        try (Connection conn = DatabaseConnection.getConnection()) {
            LocalDateTime currentShiftEnd = findCurrentShiftEnd(conn, now).orElse(now);
            return findNextReceptionistShift(conn, excludedStaffId, currentShiftEnd);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được ca sau: " + e.getMessage());
        }
    }

    public ShiftHandoverSnapshot prepareCloseShift(String staffId, String remarks) {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu nhân viên đăng nhập.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            ShiftHandoverSnapshot current = findOpenShift(conn, staffId);
            if (current == null) {
                throw new ServiceException("Không tìm thấy ca đang mở của lễ tân hiện tại.");
            }
            LocalDateTime closeTime = LocalDateTime.now();
            MoneyTotals totals = calculateMoneyTotals(conn, current.recordId(), staffId, current.actualOpenTime(), closeTime);
            try (PreparedStatement ps = conn.prepareStatement("""
                    UPDATE ShiftRecord
                    SET actualCloseTime = ?,
                        cashCollected = ?,
                        transferCollected = ?,
                        transferPaidOut = ?,
                        remarks = ?
                    WHERE recordId = ?
                    """)) {
                ps.setTimestamp(1, Timestamp.valueOf(closeTime));
                ps.setBigDecimal(2, totals.cash());
                ps.setBigDecimal(3, totals.transfer());
                ps.setBigDecimal(4, totals.paidOut());
                ps.setString(5, remarks == null || remarks.isBlank() ? null : remarks.trim());
                ps.setString(6, current.recordId());
                ps.executeUpdate();
            }
            return findShiftByRecordId(conn, current.recordId());
        } catch (SQLException e) {
            throw new ServiceException("Không kết ca được: " + e.getMessage());
        }
    }

    public void sendHandoverOtpToNextShift(String currentStaffId, String recordId) throws MessagingException {
        Optional<ShiftScheduleRow> next = nextShiftForReceptionist(currentStaffId);
        if (next.isEmpty()) {
            throw new MessagingException("Không tìm thấy lễ tân ca sau để gửi OTP.");
        }
        String email = findStaffEmail(next.get().staffId());
        if (email == null || email.isBlank()) {
            throw new MessagingException("Lễ tân ca sau chưa có email.");
        }
        String code = String.format("%06d", OTP_RANDOM.nextInt(1_000_000));
        HANDOVER_OTPS.put(recordId, new OtpRecord(code, System.currentTimeMillis() + HANDOVER_OTP_TTL_MS));
        EmailUtils.sendShiftHandoverOtpEmail(email, code);
    }

    public void updateShiftRemarks(String recordId, String remarks) {
        if (recordId == null || recordId.isBlank()) {
            return;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE ShiftRecord SET remarks = ? WHERE recordId = ?")) {
            ps.setString(1, remarks == null || remarks.isBlank() ? null : remarks.trim());
            ps.setString(2, recordId.trim());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ServiceException("Không lưu được ghi chú bàn giao: " + e.getMessage());
        }
    }

    public void verifyHandoverOtp(String recordId, String otp) {
        if (recordId == null || recordId.isBlank() || otp == null || otp.isBlank()) {
            throw new ServiceException("Nhập đủ mã OTP.");
        }
        OtpRecord record = HANDOVER_OTPS.get(recordId);
        if (record == null) {
            throw new ServiceException("Mã OTP không hợp lệ hoặc đã hết hạn. Gửi lại mã.");
        }
        if (System.currentTimeMillis() > record.expiresAtEpochMs()) {
            HANDOVER_OTPS.remove(recordId);
            throw new ServiceException("Mã OTP đã hết hạn. Gửi lại mã.");
        }
        if (!record.code().equals(otp.trim())) {
            throw new ServiceException("Mã OTP không chính xác.");
        }
        HANDOVER_OTPS.remove(recordId);
    }

    public List<ShiftScheduleRow> scheduleForStaff(String staffId, LocalDate from, LocalDate to) {
        if (staffId == null || staffId.isBlank() || from == null || to == null) {
            return List.of();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     SELECT sr.recordId, sr.shiftId, sr.staffId, s.fullName, sr.workingDate,
                            sh.startTime, sh.endTime, sr.actualOpenTime, sr.actualCloseTime,
                            sr.cashCollected, sr.transferCollected, sr.transferPaidOut, sr.remarks
                     FROM ShiftRecord sr
                     INNER JOIN Shift sh ON sh.shiftId = sr.shiftId
                     INNER JOIN Staff s ON s.staffId = sr.staffId
                     WHERE sr.staffId = ?
                       AND CAST(sr.workingDate AS date) >= ?
                       AND CAST(sr.workingDate AS date) <= ?
                     ORDER BY CAST(sr.workingDate AS date), sh.startTime
                     """)) {
            ps.setString(1, staffId.trim());
            ps.setDate(2, java.sql.Date.valueOf(from));
            ps.setDate(3, java.sql.Date.valueOf(to));
            List<ShiftScheduleRow> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(mapScheduleRow(rs));
                }
            }
            return out;
        } catch (SQLException e) {
            throw new ServiceException("Không tải được lịch ca: " + e.getMessage());
        }
    }

    public List<ReceptionRoomCard> listRoomCards() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     SELECT r.roomId, r.roomName, r.roomTypeId, rt.typeName, r.statusRoom, r.isActive,
                            rrHourly.basePrice AS hourlyPrice, rrNight.basePrice AS nightlyPrice
                     FROM Room r
                     INNER JOIN RoomType rt ON rt.roomTypeId = r.roomTypeId
                     OUTER APPLY (
                         SELECT TOP 1 basePrice
                         FROM RoomRate
                         WHERE roomTypeId = r.roomTypeId AND rentalType = 1
                           AND validFrom <= GETDATE()
                           AND (validTo IS NULL OR validTo >= GETDATE())
                         ORDER BY validFrom DESC
                     ) rrHourly
                     OUTER APPLY (
                         SELECT TOP 1 basePrice
                         FROM RoomRate
                         WHERE roomTypeId = r.roomTypeId AND rentalType = 0
                           AND validFrom <= GETDATE()
                           AND (validTo IS NULL OR validTo >= GETDATE())
                         ORDER BY validFrom DESC
                     ) rrNight
                     ORDER BY r.roomId
                     """)) {
            List<ReceptionRoomCard> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new ReceptionRoomCard(
                            rs.getString("roomId"),
                            rs.getString("roomName"),
                            rs.getString("roomTypeId"),
                            rs.getString("typeName"),
                            rs.getString("statusRoom"),
                            rs.getBoolean("isActive"),
                            nz(rs.getBigDecimal("hourlyPrice")),
                            nz(rs.getBigDecimal("nightlyPrice"))
                    ));
                }
            }
            return out;
        } catch (SQLException e) {
            throw new ServiceException("Không tải được phòng: " + e.getMessage());
        }
    }

    public List<PendingDepositRowDto> todayCheckIns() {
        LocalDate today = LocalDate.now();
        return bookingService.getPendingDepositRows().stream()
                .filter(r -> r.getExpectedCheckIn() != null && r.getExpectedCheckIn().toLocalDate().equals(today))
                .toList();
    }

    public List<PendingDepositRowDto> todayCheckOuts() {
        LocalDate today = LocalDate.now();
        return bookingService.getPendingDepositRows().stream()
                .filter(r -> r.getExpectedCheckOut() != null && r.getExpectedCheckOut().toLocalDate().equals(today))
                .toList();
    }

    private String findStaffEmail(String staffId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT email FROM Staff WHERE staffId = ?")) {
            ps.setString(1, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("email") : null;
            }
        } catch (SQLException e) {
            throw new ServiceException("Không đọc được email nhân viên: " + e.getMessage());
        }
    }

    private ShiftHandoverSnapshot findOpenShift(Connection conn, String staffId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT TOP 1 sr.recordId
                FROM ShiftRecord sr
                WHERE sr.staffId = ?
                  AND sr.actualOpenTime IS NOT NULL
                  AND sr.actualCloseTime IS NULL
                ORDER BY sr.workingDate DESC, sr.recordId DESC
                """)) {
            ps.setString(1, staffId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return findShiftByRecordId(conn, rs.getString("recordId"));
                }
            }
        }
        return null;
    }

    private String findAssignedRecordContaining(Connection conn, String staffId, LocalDateTime now) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT sr.recordId, sr.workingDate, sh.startTime, sh.endTime
                FROM ShiftRecord sr
                INNER JOIN Shift sh ON sh.shiftId = sr.shiftId
                WHERE sr.staffId = ?
                  AND sr.actualOpenTime IS NULL
                  AND sr.actualCloseTime IS NULL
                  AND CAST(sr.workingDate AS date) BETWEEN ? AND ?
                ORDER BY CAST(sr.workingDate AS date), sh.startTime, sr.recordId
                """)) {
            ps.setString(1, staffId.trim());
            ps.setDate(2, java.sql.Date.valueOf(now.toLocalDate().minusDays(1)));
            ps.setDate(3, java.sql.Date.valueOf(now.toLocalDate().plusDays(1)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDateTime start = shiftStart(rs.getTimestamp("workingDate"), rs.getTime("startTime"));
                    LocalDateTime end = shiftEnd(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime"));
                    if (containsInstant(start, end, now)) {
                        return rs.getString("recordId");
                    }
                }
            }
        }
        return null;
    }

    private Optional<LocalDateTime> findCurrentShiftEnd(Connection conn, LocalDateTime now) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT sr.workingDate, sh.startTime, sh.endTime
                FROM ShiftRecord sr
                INNER JOIN Shift sh ON sh.shiftId = sr.shiftId
                WHERE CAST(sr.workingDate AS date) BETWEEN ? AND ?
                ORDER BY CAST(sr.workingDate AS date), sh.startTime, sr.recordId
                """)) {
            ps.setDate(1, java.sql.Date.valueOf(now.toLocalDate().minusDays(1)));
            ps.setDate(2, java.sql.Date.valueOf(now.toLocalDate().plusDays(1)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDateTime start = shiftStart(rs.getTimestamp("workingDate"), rs.getTime("startTime"));
                    LocalDateTime end = shiftEnd(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime"));
                    if (containsInstant(start, end, now)) {
                        return Optional.of(end);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private Optional<ShiftScheduleRow> findNextReceptionistShift(Connection conn, String excludedStaffId, LocalDateTime currentShiftEnd) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT TOP 200 sr.recordId, sr.shiftId, sr.staffId, s.fullName, sr.workingDate,
                       sh.startTime, sh.endTime, sr.actualOpenTime, sr.actualCloseTime,
                       sr.cashCollected, sr.transferCollected, sr.transferPaidOut, sr.remarks
                FROM ShiftRecord sr
                INNER JOIN Shift sh ON sh.shiftId = sr.shiftId
                INNER JOIN Staff s ON s.staffId = sr.staffId
                WHERE (s.staffPosition = 'Receptionist' OR s.staffPosition = N'Lễ tân')
                  AND sr.staffId <> ?
                  AND sr.actualCloseTime IS NULL
                  AND CAST(sr.workingDate AS date) >= ?
                ORDER BY CAST(sr.workingDate AS date), sh.startTime, sr.staffId, sr.recordId
                """)) {
            ps.setString(1, excludedStaffId == null ? "" : excludedStaffId);
            ps.setDate(2, java.sql.Date.valueOf(currentShiftEnd.toLocalDate().minusDays(1)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDateTime start = shiftStart(rs.getTimestamp("workingDate"), rs.getTime("startTime"));
                    if (start != null && !start.isBefore(currentShiftEnd)) {
                        return Optional.of(mapScheduleRow(rs));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private ShiftHandoverSnapshot findShiftByRecordId(Connection conn, String recordId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT sr.recordId, sr.shiftId, sr.staffId, s.fullName, s.email, sr.workingDate,
                       sr.floatConfigId, sh.startTime, sh.endTime, sr.actualOpenTime, sr.actualCloseTime,
                       sr.cashCollected, sr.transferCollected, sr.transferPaidOut, sr.remarks, sr.isVaulted
                FROM ShiftRecord sr
                INNER JOIN Shift sh ON sh.shiftId = sr.shiftId
                INNER JOIN Staff s ON s.staffId = sr.staffId
                WHERE sr.recordId = ?
                """)) {
            ps.setString(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                BigDecimal cash = nz(rs.getBigDecimal("cashCollected"));
                BigDecimal transfer = nz(rs.getBigDecimal("transferCollected"));
                BigDecimal paidOut = nz(rs.getBigDecimal("transferPaidOut"));
                return new ShiftHandoverSnapshot(
                        rs.getString("recordId"),
                        rs.getString("shiftId"),
                        rs.getString("staffId"),
                        rs.getString("fullName"),
                        rs.getString("email"),
                        toLdt(rs.getTimestamp("workingDate")),
                        rs.getString("floatConfigId"),
                        shiftStart(rs.getTimestamp("workingDate"), rs.getTime("startTime")),
                        shiftEnd(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime")),
                        toLdt(rs.getTimestamp("actualOpenTime")),
                        toLdt(rs.getTimestamp("actualCloseTime")),
                        cash,
                        transfer,
                        paidOut,
                        cash.add(transfer).subtract(paidOut),
                        rs.getString("remarks"),
                        rs.getBoolean("isVaulted")
                );
            }
        }
    }

    private MoneyTotals calculateMoneyTotals(Connection conn, String recordId, String staffId, LocalDateTime openTime, LocalDateTime closeTime) throws SQLException {
        BigDecimal cash = BigDecimal.ZERO;
        BigDecimal transfer = BigDecimal.ZERO;
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT
                    COALESCE(SUM(CASE WHEN paymentMethod = 0 THEN netPayableAmount ELSE 0 END), 0) AS cashTotal,
                    COALESCE(SUM(CASE WHEN paymentMethod = 1 THEN netPayableAmount ELSE 0 END), 0) AS transferTotal
                FROM Invoice
                WHERE shiftRecordId = ?
                """)) {
            ps.setString(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cash = cash.add(nz(rs.getBigDecimal("cashTotal")));
                    transfer = transfer.add(nz(rs.getBigDecimal("transferTotal")));
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT
                    COALESCE(SUM(CASE WHEN paymentMethod = 0 THEN depositAmount ELSE 0 END), 0) AS cashTotal,
                    COALESCE(SUM(CASE WHEN paymentMethod = 1 THEN depositAmount ELSE 0 END), 0) AS transferTotal
                FROM DepositReceipt
                WHERE staffId = ?
                  AND paymentTime >= ?
                  AND paymentTime <= ?
                """)) {
            ps.setString(1, staffId);
            ps.setTimestamp(2, Timestamp.valueOf(openTime != null ? openTime : closeTime.toLocalDate().atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(closeTime));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cash = cash.add(nz(rs.getBigDecimal("cashTotal")));
                    transfer = transfer.add(nz(rs.getBigDecimal("transferTotal")));
                }
            }
        }
        BigDecimal paidOut = BigDecimal.ZERO;
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT COALESCE(SUM(expenseAmount), 0) AS paidOut
                FROM ExpenseVoucher
                WHERE shiftRecordId = ?
                """)) {
            ps.setString(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    paidOut = nz(rs.getBigDecimal("paidOut"));
                }
            }
        }
        return new MoneyTotals(cash, transfer, paidOut);
    }

    private static ShiftScheduleRow mapScheduleRow(ResultSet rs) throws SQLException {
        LocalDateTime workingDate = toLdt(rs.getTimestamp("workingDate"));
        LocalDateTime open = toLdt(rs.getTimestamp("actualOpenTime"));
        LocalDateTime close = toLdt(rs.getTimestamp("actualCloseTime"));
        String status = close != null ? "Đã kết ca" : (open != null ? "Đang mở" : "Chưa mở");
        BigDecimal revenue = nz(rs.getBigDecimal("cashCollected"))
                .add(nz(rs.getBigDecimal("transferCollected")))
                .subtract(nz(rs.getBigDecimal("transferPaidOut")));
        return new ShiftScheduleRow(
                rs.getString("recordId"),
                rs.getString("shiftId"),
                rs.getString("staffId"),
                rs.getString("fullName"),
                workingDate,
                shiftStart(rs.getTimestamp("workingDate"), rs.getTime("startTime")),
                shiftEnd(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime")),
                open,
                close,
                revenue,
                status,
                rs.getString("remarks")
        );
    }

    private static LocalDateTime shiftStart(Timestamp workingDate, java.sql.Time startTime) {
        if (workingDate == null || startTime == null) {
            return null;
        }
        return LocalDateTime.of(workingDate.toLocalDateTime().toLocalDate(), startTime.toLocalTime());
    }

    private static LocalDateTime shiftEnd(Timestamp workingDate, java.sql.Time startTime, java.sql.Time endTime) {
        LocalDateTime start = shiftStart(workingDate, startTime);
        if (start == null || endTime == null) {
            return null;
        }
        LocalDate endDate = start.toLocalDate();
        LocalTime startLocalTime = startTime.toLocalTime();
        LocalTime endLocalTime = endTime.toLocalTime();
        if (!endLocalTime.isAfter(startLocalTime)) {
            endDate = endDate.plusDays(1);
        }
        return LocalDateTime.of(endDate, endLocalTime);
    }

    private static boolean containsInstant(LocalDateTime start, LocalDateTime end, LocalDateTime instant) {
        return start != null && end != null && instant != null && !instant.isBefore(start) && instant.isBefore(end);
    }

    private static LocalDateTime toLdt(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    public static String normalizeStatus(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private record MoneyTotals(BigDecimal cash, BigDecimal transfer, BigDecimal paidOut) {
    }

    private record OtpRecord(String code, long expiresAtEpochMs) {
    }
}
