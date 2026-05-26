package com.levitim.services.impl;

import com.levitim.dao.impl.DocumentLookupDAO;
import com.levitim.dao.interfaces.IDocumentLookupDAO;
import com.levitim.dto.document.DocumentDepositReceiptRow;
import com.levitim.dto.document.DocumentExpenseVoucherRow;
import com.levitim.dto.document.DocumentRefundReceiptRow;
import com.levitim.dto.document.DocumentReservationLookupRow;
import com.levitim.dto.document.DocumentRoomChangeRow;
import com.levitim.dto.document.DocumentStayExtensionRow;
import com.levitim.dto.document.DocumentSurchargeRow;
import com.levitim.services.ServiceException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class DocumentLookupService {

    private final IDocumentLookupDAO dao;

    public DocumentLookupService() {
        this(new DocumentLookupDAO());
    }

    public DocumentLookupService(IDocumentLookupDAO dao) {
        this.dao = dao;
    }

    public List<DocumentReservationLookupRow> searchReservations(
            String reservationIdContains,
            String bookingTypeOrBlank,
            String statusOrBlank,
            LocalDate fromOrNull,
            LocalDate toOrNull
    ) throws ServiceException {
        try {
            return dao.searchReservations(reservationIdContains, bookingTypeOrBlank, statusOrBlank, fromOrNull, toOrNull);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh sách phiếu đặt phòng: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw documentLoadError("Không tải được danh sách phiếu đặt phòng", e);
        }
    }

    public List<DocumentDepositReceiptRow> searchDepositReceipts(
            String anyCodeContains,
            LocalDate fromOrNull,
            LocalDate toOrNull
    ) throws ServiceException {
        try {
            return dao.searchDepositReceipts(anyCodeContains, fromOrNull, toOrNull);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được phiếu thu cọc: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw documentLoadError("Không tải được phiếu thu cọc", e);
        }
    }

    public List<DocumentRoomChangeRow> searchRoomChanges(
            String anyCodeContains,
            LocalDate fromOrNull,
            LocalDate toOrNull
    ) throws ServiceException {
        try {
            return dao.searchRoomChanges(anyCodeContains, fromOrNull, toOrNull);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được phiếu đổi phòng: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw documentLoadError("Không tải được phiếu đổi phòng", e);
        }
    }

    public List<DocumentStayExtensionRow> searchStayExtensions(
            String anyCodeContains,
            LocalDate fromOrNull,
            LocalDate toOrNull
    ) throws ServiceException {
        try {
            return dao.searchStayExtensions(anyCodeContains, fromOrNull, toOrNull);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được phiếu gia hạn: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw documentLoadError("Không tải được phiếu gia hạn", e);
        }
    }

    public List<DocumentRefundReceiptRow> searchRefundReceipts(
            String anyCodeContains,
            LocalDate fromOrNull,
            LocalDate toOrNull
    ) throws ServiceException {
        try {
            return dao.searchRefundReceipts(anyCodeContains, fromOrNull, toOrNull);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được phiếu hoàn tiền: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw documentLoadError("Không tải được phiếu hoàn tiền", e);
        }
    }

    public List<DocumentSurchargeRow> searchSurcharges(
            String anyCodeContains,
            LocalDate fromOrNull,
            LocalDate toOrNull
    ) throws ServiceException {
        try {
            return dao.searchSurcharges(anyCodeContains, fromOrNull, toOrNull);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được phiếu phụ thu: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw documentLoadError("Không tải được phiếu phụ thu", e);
        }
    }

    public List<DocumentExpenseVoucherRow> searchExpenseVouchers(
            String anyCodeContains,
            String approvalStatusOrBlank,
            LocalDate fromOrNull,
            LocalDate toOrNull
    ) throws ServiceException {
        try {
            return dao.searchExpenseVouchers(anyCodeContains, approvalStatusOrBlank, fromOrNull, toOrNull);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được phiếu chi: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw documentLoadError("Không tải được phiếu chi", e);
        }
    }

    private ServiceException documentLoadError(String prefix, Throwable e) {
        Throwable root = e;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        String message = root.getMessage();
        if (message == null || message.isBlank()) {
            message = e.getMessage();
        }
        return new ServiceException(prefix + ": " + (message == null || message.isBlank() ? e.getClass().getSimpleName() : message));
    }
}
