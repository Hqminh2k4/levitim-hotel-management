package com.levitim.dao.interfaces;

import com.levitim.entities.ExpenseVoucher;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface IExpenseVoucherDAO {

    Optional<ExpenseVoucher> findById(String voucherId) throws SQLException;

    List<ExpenseVoucher> findPendingApproval() throws SQLException;

    void insert(ExpenseVoucher voucher) throws SQLException;

    int approve(String voucherId, String approvedByStaffId, String approvalRemarks) throws SQLException;

    int reject(String voucherId, String approvedByStaffId, String approvalRemarks) throws SQLException;
}
