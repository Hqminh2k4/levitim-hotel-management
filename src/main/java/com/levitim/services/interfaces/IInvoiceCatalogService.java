package com.levitim.services.interfaces;

import com.levitim.dto.invoice.InvoiceSummaryDto;
import com.levitim.entities.Invoice;
import com.levitim.entities.InvoiceDetail;
import com.levitim.services.ServiceException;

import java.time.LocalDate;
import java.util.List;

public interface IInvoiceCatalogService {

    List<InvoiceSummaryDto> listRecentInvoices(int limit) throws ServiceException;

    long countInvoices() throws ServiceException;

    List<InvoiceDetail> listLines(String invoiceId) throws ServiceException;

    List<InvoiceSummaryDto> searchInvoices(String keyword, LocalDate fromIssueDate, LocalDate toIssueDate, int limit)
            throws ServiceException;

    List<Invoice> searchInvoicesByPaymentDate(String invoiceId, LocalDate fromPaymentDate, LocalDate toPaymentDate, int limit)
            throws ServiceException;
}
