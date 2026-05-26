package com.levitim.dao.impl;

import com.levitim.dao.interfaces.IExpenseVoucherDAO;
import com.levitim.entities.ExpenseVoucher;
import com.levitim.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ExpenseVoucherDAO implements IExpenseVoucherDAO {

    @Override
    public Optional<ExpenseVoucher> findById(String voucherId) throws SQLException {
        if (voucherId == null || voucherId.isBlank()) {
            return Optional.empty();
        }
        ensureApprovalColumns();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     SELECT voucherId, shiftRecordId, expenseAmount, expenseDate, remarks,
                            approvalStatus, approvedByStaffId, approvedAt, approvalRemarks
                     FROM ExpenseVoucher
                     WHERE voucherId = ?
                     """)) {
            ps.setString(1, voucherId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<ExpenseVoucher> findPendingApproval() throws SQLException {
        ensureApprovalColumns();
        List<ExpenseVoucher> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     SELECT voucherId, shiftRecordId, expenseAmount, expenseDate, remarks,
                            approvalStatus, approvedByStaffId, approvedAt, approvalRemarks
                     FROM ExpenseVoucher
                     WHERE approvalStatus = 'Pending'
                     ORDER BY expenseDate DESC, voucherId DESC
                     """);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(map(rs));
            }
        }
        return out;
    }

    @Override
    public void insert(ExpenseVoucher voucher) throws SQLException {
        ensureApprovalColumns();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     INSERT INTO ExpenseVoucher (voucherId, shiftRecordId, expenseAmount, expenseDate, remarks, approvalStatus)
                     VALUES (?, ?, ?, ?, ?, ?)
                     """)) {
            ps.setString(1, voucher.getVoucherId());
            ps.setString(2, voucher.getShiftRecordId());
            ps.setBigDecimal(3, voucher.getExpenseAmount());
            ps.setTimestamp(4, Timestamp.valueOf(voucher.getExpenseDate()));
            ps.setString(5, voucher.getRemarks());
            ps.setString(6, voucher.getApprovalStatus() == null || voucher.getApprovalStatus().isBlank()
                    ? "Pending"
                    : voucher.getApprovalStatus());
            ps.executeUpdate();
        }
    }

    @Override
    public int approve(String voucherId, String approvedByStaffId, String approvalRemarks) throws SQLException {
        return updateApproval(voucherId, approvedByStaffId, approvalRemarks, "Approved");
    }

    @Override
    public int reject(String voucherId, String approvedByStaffId, String approvalRemarks) throws SQLException {
        return updateApproval(voucherId, approvedByStaffId, approvalRemarks, "Rejected");
    }

    private int updateApproval(String voucherId, String approvedByStaffId, String approvalRemarks, String status) throws SQLException {
        ensureApprovalColumns();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     UPDATE ExpenseVoucher
                     SET approvalStatus = ?, approvedByStaffId = ?, approvedAt = GETDATE(), approvalRemarks = ?
                     WHERE voucherId = ? AND approvalStatus = 'Pending'
                     """)) {
            ps.setString(1, status);
            ps.setString(2, approvedByStaffId);
            ps.setString(3, approvalRemarks);
            ps.setString(4, voucherId);
            return ps.executeUpdate();
        }
    }

    private static ExpenseVoucher map(ResultSet rs) throws SQLException {
        ExpenseVoucher v = new ExpenseVoucher();
        v.setVoucherId(rs.getString("voucherId"));
        v.setShiftRecordId(rs.getString("shiftRecordId"));
        v.setExpenseAmount(rs.getBigDecimal("expenseAmount"));
        Timestamp ts = rs.getTimestamp("expenseDate");
        v.setExpenseDate(ts == null ? null : ts.toLocalDateTime());
        v.setRemarks(rs.getString("remarks"));
        v.setApprovalStatus(rs.getString("approvalStatus"));
        v.setApprovedByStaffId(rs.getString("approvedByStaffId"));
        Timestamp approvedAt = rs.getTimestamp("approvedAt");
        v.setApprovedAt(approvedAt == null ? null : approvedAt.toLocalDateTime());
        v.setApprovalRemarks(rs.getString("approvalRemarks"));
        return v;
    }

    private static void ensureApprovalColumns() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                     IF COL_LENGTH('ExpenseVoucher', 'approvalStatus') IS NULL
                     BEGIN
                         ALTER TABLE ExpenseVoucher ADD approvalStatus NVARCHAR(20) NOT NULL CONSTRAINT DF_ExpenseVoucher_approvalStatus DEFAULT 'Pending';
                     END;
                     IF COL_LENGTH('ExpenseVoucher', 'approvedByStaffId') IS NULL
                     BEGIN
                         ALTER TABLE ExpenseVoucher ADD approvedByStaffId VARCHAR(20) NULL;
                     END;
                     IF COL_LENGTH('ExpenseVoucher', 'approvedAt') IS NULL
                     BEGIN
                         ALTER TABLE ExpenseVoucher ADD approvedAt DATETIME NULL;
                     END;
                     IF COL_LENGTH('ExpenseVoucher', 'approvalRemarks') IS NULL
                     BEGIN
                         ALTER TABLE ExpenseVoucher ADD approvalRemarks NVARCHAR(MAX) NULL;
                     END;
                     """)) {
            ps.execute();
        }
    }
}
