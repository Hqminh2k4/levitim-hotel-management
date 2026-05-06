package com.levitim.services.impl;

import com.levitim.dao.impl.InvoiceDAO;
import com.levitim.dao.impl.InvoiceDetailDAO;
import com.levitim.dao.interfaces.IInvoiceDAO;
import com.levitim.dao.interfaces.IInvoiceDetailDAO;
import com.levitim.dto.stats.DateAmountRow;
import com.levitim.dto.stats.NamedAmountRow;
import com.levitim.services.ServiceException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Thống kê từ {@code Invoice} / {@code InvoiceDetail} (không bảng tổng hợp riêng).
 */
public class StatisticsService {

    private final IInvoiceDAO invoiceDAO;
    private final IInvoiceDetailDAO invoiceDetailDAO;

    public StatisticsService() {
        this(new InvoiceDAO(), new InvoiceDetailDAO());
    }

    public StatisticsService(IInvoiceDAO invoiceDAO, IInvoiceDetailDAO invoiceDetailDAO) {
        this.invoiceDAO = invoiceDAO;
        this.invoiceDetailDAO = invoiceDetailDAO;
    }

    public List<DateAmountRow> revenueByInvoiceDay(LocalDate from, LocalDate to) {
        validateRange(from, to);
        try {
            return invoiceDAO.sumNetPayableByIssueDate(from, to);
        } catch (SQLException e) {
            throw new ServiceException("Lỗi thống kê doanh thu theo ngày: " + e.getMessage(), e);
        }
    }

    public List<NamedAmountRow> revenueByStaff(LocalDate from, LocalDate to) {
        validateRange(from, to);
        try {
            return invoiceDAO.sumNetPayableByStaff(from, to);
        } catch (SQLException e) {
            throw new ServiceException("Lỗi thống kê theo nhân viên: " + e.getMessage(), e);
        }
    }

    public List<NamedAmountRow> revenueByStaffShift(LocalDate from, LocalDate to) {
        validateRange(from, to);
        try {
            return invoiceDAO.sumNetPayableByStaffShift(from, to);
        } catch (SQLException e) {
            throw new ServiceException("Lỗi thống kê theo nhân viên + ca: " + e.getMessage(), e);
        }
    }

    public List<NamedAmountRow> serviceTotals(LocalDate from, LocalDate to) {
        validateRange(from, to);
        try {
            return invoiceDetailDAO.sumServiceChargeByDescription(from, to);
        } catch (SQLException e) {
            throw new ServiceException("Lỗi thống kê dịch vụ: " + e.getMessage(), e);
        }
    }

    public List<NamedAmountRow> roomTypeTotals(LocalDate from, LocalDate to) {
        validateRange(from, to);
        try {
            return invoiceDetailDAO.sumRoomChargeByRoomType(from, to);
        } catch (SQLException e) {
            throw new ServiceException("Lỗi thống kê loại phòng: " + e.getMessage(), e);
        }
    }

    private static void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new ServiceException("Chọn khoảng thời gian.");
        }
        if (to.isBefore(from)) {
            throw new ServiceException("Ngày kết thúc phải sau ngày bắt đầu.");
        }
    }
}
