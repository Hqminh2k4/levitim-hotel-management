package com.levitim.services.impl;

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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import javax.mail.MessagingException;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.impl.ExpenseVoucherDAO;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.reception.ActiveDepositTotals;
import com.levitim.dto.reception.ReceptionRoomCard;
import com.levitim.dto.reception.ShiftHandoverSnapshot;
import com.levitim.dto.reception.ShiftScheduleRow;
import com.levitim.entities.ExpenseVoucher;
import com.levitim.services.ServiceException;
import com.levitim.utils.EmailUtils;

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

    public String submitExpenseRequest(String staffId, BigDecimal amount, String remarks) throws MessagingException {
        if (staffId == null || staffId.isBlank()) {
            throw new ServiceException("Thiếu mã nhân viên yêu cầu.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("Số tiền yêu cầu chi phải lớn hơn 0.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            ShiftHandoverSnapshot current = findOpenShift(conn, staffId);
            if (current == null) {
                throw new ServiceException("Không tìm thấy ca làm việc đang mở của lễ tân.");
            }
            String recordId = current.recordId();
            String voucherId = "EX" + System.currentTimeMillis();

            ExpenseVoucherDAO dao = new ExpenseVoucherDAO();
            ExpenseVoucher voucher = new ExpenseVoucher(
                voucherId,
                recordId,
                amount,
                LocalDateTime.now(),
                remarks
            );
            voucher.setApprovalStatus("Pending");
            dao.insert(voucher);
            LocalNotificationServer.getInstance().pushExpenseRequest(
                    voucherId,
                    current.staffName(),
                    String.format("%,.0fđ", amount),
                    remarks);

            List<String> managerEmails = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement("""
                    SELECT email FROM Staff
                    WHERE (staffPosition = 'Manager' OR staffPosition = N'Quản lý')
                      AND email IS NOT NULL AND email <> ''
                    """)) {
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        managerEmails.add(rs.getString("email").trim());
                    }
                }
            }

            if (!managerEmails.isEmpty()) {
                String subject = "[LeViTiM Hotel] Yêu cầu phê duyệt phiếu chi mới - " + voucherId;
                String plainTextBody = String.format(
                    "Xin chào Ban Quản lý,\n\n" +
                    "Nhân viên lễ tân %s (Mã ca: %s) đã gửi một yêu cầu chi tiền mới:\n" +
                    "- Mã phiếu chi: %s\n" +
                    "- Số tiền: %,.0f VND\n" +
                    "- Nội dung/Remarks: %s\n" +
                    "- Thời gian: %s\n\n" +
                    "Vui lòng kiểm tra và phê duyệt trên hệ thống.\n\n" +
                    "Trân trọng,\nLeViTiM Hotel",
                    current.staffName(),
                    recordId,
                    voucherId,
                    amount,
                    remarks != null ? remarks : "(Trống)",
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
                );

                for (String managerEmail : managerEmails) {
                    try {
                        EmailUtils.sendPlainEmail(managerEmail, subject, plainTextBody);
                    } catch (Exception e) {
                        System.err.println("Không gửi được email phê duyệt tới manager " + managerEmail + ": " + e.getMessage());
                    }
                }
            }

            return voucherId;
        } catch (SQLException e) {
            throw new ServiceException("Lỗi cơ sở dữ liệu khi ghi phiếu chi: " + e.getMessage());
        }
    }

    public void approveExpenseVoucher(String voucherId, String managerStaffId, String approvalRemarks) {
        updateExpenseApproval(voucherId, managerStaffId, approvalRemarks, true);
    }

    public void rejectExpenseVoucher(String voucherId, String managerStaffId, String approvalRemarks) {
        updateExpenseApproval(voucherId, managerStaffId, approvalRemarks, false);
    }

    private void updateExpenseApproval(String voucherId, String managerStaffId, String approvalRemarks, boolean approve) {
        if (voucherId == null || voucherId.isBlank()) {
            throw new ServiceException("Thiếu mã phiếu chi.");
        }
        if (managerStaffId == null || managerStaffId.isBlank()) {
            throw new ServiceException("Thiếu mã nhân viên quản lý phê duyệt.");
        }
        try {
            ExpenseVoucherDAO dao = new ExpenseVoucherDAO();
            int updated = approve
                    ? dao.approve(voucherId.trim(), managerStaffId.trim(), approvalRemarks)
                    : dao.reject(voucherId.trim(), managerStaffId.trim(), approvalRemarks);
            if (updated == 0) {
                throw new ServiceException("Phiếu chi không còn ở trạng thái chờ duyệt hoặc không tồn tại.");
            }
            refreshShiftPaidOutForVoucher(voucherId.trim());
        } catch (SQLException e) {
            throw new ServiceException("Không cập nhật được trạng thái phiếu chi: " + e.getMessage());
        }
    }

    private void refreshShiftPaidOutForVoucher(String voucherId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement findShift = conn.prepareStatement("""
                     SELECT shiftRecordId
                     FROM ExpenseVoucher
                     WHERE voucherId = ?
                     """)) {
            findShift.setString(1, voucherId);
            String shiftRecordId = null;
            try (ResultSet rs = findShift.executeQuery()) {
                if (rs.next()) {
                    shiftRecordId = rs.getString("shiftRecordId");
                }
            }
            if (shiftRecordId == null || shiftRecordId.isBlank()) {
                return;
            }
            try (PreparedStatement update = conn.prepareStatement("""
                    UPDATE ShiftRecord
                    SET transferPaidOut = (
                        SELECT COALESCE(SUM(expenseAmount), 0)
                        FROM ExpenseVoucher
                        WHERE shiftRecordId = ?
                          AND approvalStatus = 'Approved'
                    )
                    WHERE recordId = ?
                    """)) {
                update.setString(1, shiftRecordId);
                update.setString(2, shiftRecordId);
                update.executeUpdate();
            }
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
            ensureShiftCanBeHandedOver(current, closeTime);
            MoneyTotals totals = calculateMoneyTotals(conn, current.recordId());

            // We load the existing snapshot from DB (which has actualCloseTime = null, etc.)
            ShiftHandoverSnapshot baseDb = findShiftByRecordId(conn, current.recordId());
            if (baseDb == null) {
                throw new ServiceException("Không tìm thấy ca đang mở.");
            }

            ActiveDepositTotals activeDeps = calculateActiveDeposits(conn);

            // Now return an in-memory snapshot with the calculated values
            return new ShiftHandoverSnapshot(
                    baseDb.recordId(),
                    baseDb.shiftId(),
                    baseDb.staffId(),
                    baseDb.staffName(),
                    baseDb.staffEmail(),
                    baseDb.workingDate(),
                    baseDb.floatConfigId(),
                    baseDb.scheduledStart(),
                    baseDb.scheduledEnd(),
                    baseDb.actualOpenTime(),
                    closeTime,
                    totals.cash(),
                    totals.transfer(),
                    totals.paidOut(),
                    totals.grossInvoiceRevenue(),
                    remarks == null || remarks.isBlank() ? null : remarks.trim(),
                    baseDb.vaulted(),
                    activeDeps.total(),
                    activeDeps.cash(),
                    activeDeps.transfer()
            );
        } catch (SQLException e) {
            throw new ServiceException("Không kết ca được: " + e.getMessage());
        }
    }

    public void sendHandoverOtpToNextShift(String currentStaffId, ShiftHandoverSnapshot snapshot) throws MessagingException {
        if (snapshot == null) {
            throw new ServiceException("Thiếu thông tin bàn giao ca.");
        }
        Optional<ShiftScheduleRow> next = nextShiftForReceptionist(currentStaffId);
        if (next.isEmpty()) {
            throw new MessagingException("Không tìm thấy lễ tân ca sau để gửi mã xác nhận.");
        }
        String email = findStaffEmail(next.get().staffId());
        if (email == null || email.isBlank()) {
            throw new MessagingException("Lễ tân ca sau chưa có thư điện tử.");
        }
        String code = String.format("%06d", OTP_RANDOM.nextInt(1_000_000));
        HANDOVER_OTPS.put(snapshot.recordId(), new OtpRecord(
                code,
                System.currentTimeMillis() + HANDOVER_OTP_TTL_MS,
                snapshot.actualCloseTime(),
                snapshot.cashCollected(),
                snapshot.transferCollected(),
                snapshot.transferPaidOut(),
                snapshot.remarks()
        ));
        EmailUtils.sendShiftHandoverOtpEmail(email, code);
    }

    public void verifyHandoverOtp(String recordId, String otp) {
        if (recordId == null || recordId.isBlank() || otp == null || otp.isBlank()) {
            throw new ServiceException("Nhập đủ mã xác nhận.");
        }
        OtpRecord record = HANDOVER_OTPS.get(recordId);
        if (record == null) {
            throw new ServiceException("Mã xác nhận không hợp lệ hoặc đã hết hạn. Gửi lại mã.");
        }
        if (System.currentTimeMillis() > record.expiresAtEpochMs()) {
            HANDOVER_OTPS.remove(recordId);
            throw new ServiceException("Mã xác nhận đã hết hạn. Gửi lại mã.");
        }
        if (!record.code().equals(otp.trim())) {
            throw new ServiceException("Mã xác nhận không chính xác.");
        }

        // OTP is correct! Now write the shift closure details to the database!
        try (Connection conn = DatabaseConnection.getConnection()) {
            ShiftHandoverSnapshot current = findShiftByRecordId(conn, recordId.trim());
            ensureShiftCanBeHandedOver(current, LocalDateTime.now());
            try (PreparedStatement ps = conn.prepareStatement("""
                     UPDATE ShiftRecord
                     SET actualCloseTime = ?,
                         cashCollected = ?,
                         transferCollected = ?,
                         transferPaidOut = ?,
                         remarks = ?
                     WHERE recordId = ?
                     """)) {
                ps.setTimestamp(1, Timestamp.valueOf(record.closeTime()));
                ps.setBigDecimal(2, record.cashCollected());
                ps.setBigDecimal(3, record.transferCollected());
                ps.setBigDecimal(4, record.transferPaidOut());
                ps.setString(5, record.remarks());
                ps.setString(6, recordId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new ServiceException("Không lưu kết ca vào CSDL: " + e.getMessage());
        }

        HANDOVER_OTPS.remove(recordId);
    }

    public ActiveDepositTotals getActiveDeposits() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return calculateActiveDeposits(conn);
        } catch (SQLException e) {
            throw new ServiceException("Không tính được tiền cọc còn hiệu lực: " + e.getMessage());
        }
    }

    private ActiveDepositTotals calculateActiveDeposits(Connection conn) throws SQLException {
        String sql = """
            WITH activeDeposits AS (
                SELECT dr.receiptId, dr.depositAmount, dr.paymentMethod
                FROM DepositReceipt dr
                INNER JOIN ReservationDetail rd ON dr.reservationDetailId = rd.detailId
                WHERE rd.statusRD NOT IN ('CheckedOut', 'Cancelled', 'NoShow')
            ),
            refunds AS (
                SELECT rr.receiptId,
                       SUM(rr.refundAmount) AS refundedAmount
                FROM RefundReceipt rr
                GROUP BY rr.receiptId
            )
            SELECT
                COALESCE(SUM(CASE WHEN ad.paymentMethod = 0
                    THEN ad.depositAmount - COALESCE(r.refundedAmount, 0) ELSE 0 END), 0) AS activeCash,
                COALESCE(SUM(CASE WHEN ad.paymentMethod = 1
                    THEN ad.depositAmount - COALESCE(r.refundedAmount, 0) ELSE 0 END), 0) AS activeTransfer,
                COALESCE(SUM(ad.depositAmount - COALESCE(r.refundedAmount, 0)), 0) AS activeTotal
            FROM activeDeposits ad
            LEFT JOIN refunds r ON r.receiptId = ad.receiptId
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                BigDecimal cash = nz(rs.getBigDecimal("activeCash"));
                BigDecimal transfer = nz(rs.getBigDecimal("activeTransfer"));
                BigDecimal total = nz(rs.getBigDecimal("activeTotal"));
                return new ActiveDepositTotals(total, cash, transfer);
            }
        }
        return new ActiveDepositTotals(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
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
            throw new ServiceException("Không đọc được thư điện tử nhân viên: " + e.getMessage());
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
                    if (containsInstant(start, end, now)
                            || containsInstant(overnightEndDateStart(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime")),
                            overnightEndDateEnd(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime")),
                            now)) {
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
                    LocalDateTime endDateStart = overnightEndDateStart(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime"));
                    LocalDateTime endDateEnd = overnightEndDateEnd(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime"));
                    if (containsInstant(start, end, now)) {
                        return Optional.of(end);
                    }
                    if (containsInstant(endDateStart, endDateEnd, now)) {
                        return Optional.of(endDateEnd);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static void ensureShiftCanBeHandedOver(ShiftHandoverSnapshot shift, LocalDateTime now) {
        if (shift == null) {
            throw new ServiceException("Không tìm thấy ca đang mở.");
        }
        LocalDateTime scheduledEnd = shift.scheduledEnd();
        if (scheduledEnd != null && now != null && now.isBefore(scheduledEnd)) {
            throw new ServiceException("Chưa đến thời điểm kết thúc ca. Ca này chỉ được bàn giao sau "
                    + scheduledEnd.format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"))
                    + ". Nếu nhân viên có việc đột xuất, vui lòng liên hệ quản lý để chuyển giao ca.");
        }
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
                LocalDateTime close = toLdt(rs.getTimestamp("actualCloseTime"));
                BigDecimal cash = nz(rs.getBigDecimal("cashCollected"));
                BigDecimal transfer = nz(rs.getBigDecimal("transferCollected"));
                BigDecimal paidOut = nz(rs.getBigDecimal("transferPaidOut"));
                MoneyTotals totals = calculateMoneyTotals(conn, recordId);
                if (close == null) {
                    cash = totals.cash();
                    transfer = totals.transfer();
                    paidOut = totals.paidOut();
                }
                ActiveDepositTotals activeDeps = calculateActiveDeposits(conn);
                LocalDateTime scheduledStart = shiftStart(rs.getTimestamp("workingDate"), rs.getTime("startTime"));
                LocalDateTime scheduledEnd = shiftEnd(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime"));
                LocalDateTime open = toLdt(rs.getTimestamp("actualOpenTime"));
                if (isOpenedOnOvernightEndDate(open, scheduledStart, rs.getTime("startTime"), rs.getTime("endTime"))) {
                    scheduledStart = overnightEndDateStart(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime"));
                    scheduledEnd = overnightEndDateEnd(rs.getTimestamp("workingDate"), rs.getTime("startTime"), rs.getTime("endTime"));
                }
                return new ShiftHandoverSnapshot(
                        rs.getString("recordId"),
                        rs.getString("shiftId"),
                        rs.getString("staffId"),
                        rs.getString("fullName"),
                        rs.getString("email"),
                        toLdt(rs.getTimestamp("workingDate")),
                        rs.getString("floatConfigId"),
                        scheduledStart,
                        scheduledEnd,
                        open,
                        close,
                        cash,
                        transfer,
                        paidOut,
                        totals.grossInvoiceRevenue(),
                        rs.getString("remarks"),
                        rs.getBoolean("isVaulted"),
                        activeDeps.total(),
                        activeDeps.cash(),
                        activeDeps.transfer()
                );
            }
        }
    }

    private MoneyTotals calculateMoneyTotals(Connection conn, String recordId) throws SQLException {
        BigDecimal cash = shiftFloatAmount(conn, recordId);
        BigDecimal transfer = BigDecimal.ZERO;
        BigDecimal grossInvoiceRevenue = BigDecimal.ZERO;
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT
                    COALESCE(SUM(CASE WHEN paymentMethod = 0 THEN netPayableAmount ELSE 0 END), 0) AS cashTotal,
                    COALESCE(SUM(CASE WHEN paymentMethod = 1 THEN netPayableAmount ELSE 0 END), 0) AS transferTotal,
                    COALESCE(SUM(totalRoomCharge + totalServiceCharge + totalSurcharge - totalDiscount), 0) AS grossTotal
                FROM Invoice
                WHERE shiftRecordId = ?
                """)) {
            ps.setString(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cash = cash.add(nz(rs.getBigDecimal("cashTotal")));
                    transfer = transfer.add(nz(rs.getBigDecimal("transferTotal")));
                    grossInvoiceRevenue = nz(rs.getBigDecimal("grossTotal"));
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT
                    COALESCE(SUM(CASE WHEN paymentMethod = 0 THEN depositAmount ELSE 0 END), 0) AS cashTotal,
                    COALESCE(SUM(CASE WHEN paymentMethod = 1 THEN depositAmount ELSE 0 END), 0) AS transferTotal
                FROM DepositReceipt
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
                    COALESCE(SUM(CASE WHEN refundMethod = 0 THEN refundAmount ELSE 0 END), 0) AS cashTotal,
                    COALESCE(SUM(CASE WHEN refundMethod = 1 THEN refundAmount ELSE 0 END), 0) AS transferTotal
                FROM RefundReceipt
                WHERE shiftRecordId = ?
                """)) {
            ps.setString(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cash = cash.subtract(nz(rs.getBigDecimal("cashTotal")));
                    transfer = transfer.subtract(nz(rs.getBigDecimal("transferTotal")));
                }
            }
        }
        BigDecimal paidOut = BigDecimal.ZERO;
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT COALESCE(SUM(expenseAmount), 0) AS paidOut
                FROM ExpenseVoucher
                WHERE shiftRecordId = ?
                  AND approvalStatus = 'Approved'
                """)) {
            ps.setString(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    paidOut = nz(rs.getBigDecimal("paidOut"));
                }
            }
        }
        return new MoneyTotals(cash, transfer, paidOut, grossInvoiceRevenue);
    }

    private BigDecimal shiftFloatAmount(Connection conn, String recordId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT COALESCE(cfc.floatAmount, 0) AS floatAmount
                FROM ShiftRecord sr
                LEFT JOIN CashFloatConfig cfc ON cfc.configId = sr.floatConfigId
                    AND cfc.validFrom <= GETDATE()
                    AND (cfc.validTo IS NULL OR cfc.validTo >= GETDATE())
                WHERE sr.recordId = ?
                """)) {
            ps.setString(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? nz(rs.getBigDecimal("floatAmount")) : BigDecimal.ZERO;
            }
        }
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

    private static LocalDateTime overnightEndDateStart(Timestamp workingDate, java.sql.Time startTime, java.sql.Time endTime) {
        if (workingDate == null || startTime == null || endTime == null) {
            return null;
        }
        LocalTime startLocalTime = startTime.toLocalTime();
        LocalTime endLocalTime = endTime.toLocalTime();
        if (endLocalTime.isAfter(startLocalTime)) {
            return null;
        }
        return LocalDateTime.of(workingDate.toLocalDateTime().toLocalDate().minusDays(1), startLocalTime);
    }

    private static LocalDateTime overnightEndDateEnd(Timestamp workingDate, java.sql.Time startTime, java.sql.Time endTime) {
        if (workingDate == null || startTime == null || endTime == null) {
            return null;
        }
        LocalTime startLocalTime = startTime.toLocalTime();
        LocalTime endLocalTime = endTime.toLocalTime();
        if (endLocalTime.isAfter(startLocalTime)) {
            return null;
        }
        return LocalDateTime.of(workingDate.toLocalDateTime().toLocalDate(), endLocalTime);
    }

    private static boolean isOpenedOnOvernightEndDate(LocalDateTime open,
                                                       LocalDateTime scheduledStart,
                                                       java.sql.Time startTime,
                                                       java.sql.Time endTime) {
        if (open == null || scheduledStart == null || startTime == null || endTime == null) {
            return false;
        }
        LocalTime startLocalTime = startTime.toLocalTime();
        LocalTime endLocalTime = endTime.toLocalTime();
        return !endLocalTime.isAfter(startLocalTime) && open.isBefore(scheduledStart);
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

    private record MoneyTotals(BigDecimal cash, BigDecimal transfer, BigDecimal paidOut, BigDecimal grossInvoiceRevenue) {
    }

    private record OtpRecord(
            String code,
            long expiresAtEpochMs,
            LocalDateTime closeTime,
            BigDecimal cashCollected,
            BigDecimal transferCollected,
            BigDecimal transferPaidOut,
            String remarks
    ) {
    }
}
