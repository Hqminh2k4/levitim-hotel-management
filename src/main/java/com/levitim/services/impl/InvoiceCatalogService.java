package com.levitim.services.impl;

import com.levitim.dao.impl.InvoiceDAO;
import com.levitim.dao.impl.InvoiceDetailDAO;
import com.levitim.dao.interfaces.IInvoiceDAO;
import com.levitim.dao.interfaces.IInvoiceDetailDAO;
import com.levitim.dto.invoice.InvoiceSummaryDto;
import com.levitim.entities.Invoice;
import com.levitim.entities.InvoiceDetail;
import com.levitim.services.ServiceException;
import com.levitim.services.interfaces.IInvoiceCatalogService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class InvoiceCatalogService implements IInvoiceCatalogService {

    private final IInvoiceDAO invoiceDAO;
    private final IInvoiceDetailDAO invoiceDetailDAO;

    public InvoiceCatalogService() {
        this(new InvoiceDAO(), new InvoiceDetailDAO());
    }

    public InvoiceCatalogService(IInvoiceDAO invoiceDAO, IInvoiceDetailDAO invoiceDetailDAO) {
        this.invoiceDAO = invoiceDAO;
        this.invoiceDetailDAO = invoiceDetailDAO;
    }

    @Override
    public List<InvoiceSummaryDto> listRecentInvoices(int limit) throws ServiceException {
        try {
            List<Invoice> rows = invoiceDAO.findRecent(limit);
            List<InvoiceSummaryDto> out = new ArrayList<>(rows.size());
            for (Invoice inv : rows) {
                out.add(InvoiceSummaryDto.fromEntity(inv));
            }
            return out;
        } catch (SQLException e) {
            throw new ServiceException("Không tải được hóa đơn: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw invoiceError("Không tải được hóa đơn", e);
        }
    }

    @Override
    public long countInvoices() throws ServiceException {
        try {
            return invoiceDAO.countAll();
        } catch (SQLException e) {
            throw new ServiceException("Không đếm được hóa đơn: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw invoiceError("Không đếm được hóa đơn", e);
        }
    }

    @Override
    public List<InvoiceDetail> listLines(String invoiceId) throws ServiceException {
        try {
            return invoiceDetailDAO.findByInvoiceId(invoiceId);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được chi tiết hóa đơn: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw invoiceError("Không tải được chi tiết hóa đơn", e);
        }
    }

    @Override
    public List<Invoice> searchInvoicesByPaymentDate(String invoiceId, LocalDate fromPaymentDate, LocalDate toPaymentDate, int limit) throws ServiceException {
        try {
            return invoiceDAO.searchInvoicesByPaymentDate(invoiceId, fromPaymentDate, toPaymentDate, limit);
        } catch (SQLException e) {
            throw new ServiceException("Tra cứu hóa đơn thất bại: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw invoiceError("Tra cứu hóa đơn thất bại", e);
        }
    }

    @Override
    public List<InvoiceSummaryDto> searchInvoices(String keyword,
                                                  LocalDate fromIssueDate,
                                                  LocalDate toIssueDate,
                                                  int limit) throws ServiceException {
        try {
            List<Invoice> rows = invoiceDAO.searchInvoices(keyword, fromIssueDate, toIssueDate, limit);
            List<InvoiceSummaryDto> out = new ArrayList<>(rows.size());
            for (Invoice inv : rows) {
                out.add(InvoiceSummaryDto.fromEntity(inv));
            }
            return out;
        } catch (SQLException e) {
            throw new ServiceException("Tra cứu hóa đơn thất bại: " + e.getMessage());
        } catch (RuntimeException | LinkageError e) {
            throw invoiceError("Tra cứu hóa đơn thất bại", e);
        }
    }

    private ServiceException invoiceError(String prefix, Throwable e) {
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
