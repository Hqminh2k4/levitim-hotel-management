package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IDepositReceiptDraftDAO;
import com.levitim.dto.booking.DepositDraftLine;
import com.levitim.utils.BookingIds;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

public class DepositReceiptDraftDAO implements IDepositReceiptDraftDAO {

    private static final String DELETE_BY_RESERVATION = """
            DELETE FROM DepositReceiptDraft WHERE reservationId = ?
            """;

    private static final String INSERT = """
            INSERT INTO DepositReceiptDraft (draftId, reservationId, reservationDetailId, expectedAmount)
            VALUES (?, ?, ?, ?)
            """;

    @Override
    public void replaceDraftsForReservation(String reservationId, List<DepositDraftLine> lines) throws SQLException {
        if (reservationId == null || reservationId.isBlank()) {
            throw new SQLException("Thiếu reservationId.");
        }
        if (lines == null || lines.isEmpty()) {
            throw new SQLException("Danh sách dòng cọc dự kiến rỗng.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement del = conn.prepareStatement(DELETE_BY_RESERVATION)) {
                    del.setString(1, reservationId.trim());
                    del.executeUpdate();
                }
                try (PreparedStatement ins = conn.prepareStatement(INSERT)) {
                    for (DepositDraftLine line : lines) {
                        if (line.reservationDetailId() == null || line.reservationDetailId().isBlank()) {
                            throw new SQLException("Thiếu reservationDetailId trong dòng draft.");
                        }
                        BigDecimal amt = line.expectedAmount();
                        if (amt == null || amt.compareTo(BigDecimal.ZERO) <= 0) {
                            throw new SQLException("Số tiền cọc dự kiến phải > 0.");
                        }
                        String draftId = BookingIds.prefixed("DDR");
                        if (draftId.length() > 20) {
                            draftId = draftId.substring(0, 20);
                        }
                        ins.setString(1, draftId);
                        ins.setString(2, reservationId.trim());
                        ins.setString(3, line.reservationDetailId().trim());
                        ins.setBigDecimal(4, amt);
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    @Override
    public void deleteByReservationId(String reservationId) throws SQLException {
        if (reservationId == null || reservationId.isBlank()) {
            return;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement del = conn.prepareStatement(DELETE_BY_RESERVATION)) {
            del.setString(1, reservationId.trim());
            del.executeUpdate();
        }
    }
}
