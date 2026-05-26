package com.levitim.services.impl;

import com.levitim.dao.impl.InvoiceDAO;
import com.levitim.dao.impl.InvoiceDetailDAO;
import com.levitim.dao.interfaces.IInvoiceDAO;
import com.levitim.dao.interfaces.IInvoiceDetailDAO;
import com.levitim.entities.Invoice;
import com.levitim.entities.InvoiceDetail;
import com.levitim.services.ServiceException;
import com.levitim.utils.EmailUtils;

import javax.mail.MessagingException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

public class CheckoutInvoiceEmailService {

    private final IInvoiceDAO invoiceDAO;
    private final IInvoiceDetailDAO invoiceDetailDAO;
    private final InvoicePdfExportService pdfExportService;

    public CheckoutInvoiceEmailService() {
        this(new InvoiceDAO(), new InvoiceDetailDAO(), new InvoicePdfExportService());
    }

    public CheckoutInvoiceEmailService(IInvoiceDAO invoiceDAO,
                                       IInvoiceDetailDAO invoiceDetailDAO,
                                       InvoicePdfExportService pdfExportService) {
        this.invoiceDAO = invoiceDAO;
        this.invoiceDetailDAO = invoiceDetailDAO;
        this.pdfExportService = pdfExportService;
    }

    public void sendInvoicePdf(String invoiceId, String recipientEmail) {
        if (invoiceId == null || invoiceId.isBlank()) {
            throw new ServiceException("Thiếu mã hóa đơn để gửi thư.");
        }
        if (recipientEmail == null || recipientEmail.isBlank()) {
            throw new ServiceException("Khách đại diện chưa có thư điện tử, không thể gửi hóa đơn PDF.");
        }
        Path temp = null;
        try {
            Invoice invoice = loadInvoice(invoiceId.trim());
            List<InvoiceDetail> lines = invoiceDetailDAO.findByInvoiceId(invoice.getInvoiceId());
            temp = Files.createTempFile("LeViTiM_HoaDon_" + safeFileName(invoice.getInvoiceId()) + "_", ".pdf");
            pdfExportService.export(invoice, lines, temp.toFile());
            EmailUtils.sendEmailWithAttachment(
                    recipientEmail.trim(),
                    "Hóa đơn LeViTiM Hotel " + invoice.getInvoiceId(),
                    "Kính gửi quý khách,\n\nLeViTiM Hotel gửi kèm hóa đơn thanh toán của phiếu "
                            + invoice.getReservationId()
                            + ".\n\nTrân trọng,\nLeViTiM Hotel",
                    temp,
                    "HoaDon_" + safeFileName(invoice.getInvoiceId()) + ".pdf");
        } catch (SQLException e) {
            throw new ServiceException("Không tải được hóa đơn để gửi thư: " + e.getMessage());
        } catch (MessagingException | IOException e) {
            throw new ServiceException("Không gửi được thư hóa đơn: " + e.getMessage());
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                }
            }
        }
    }

    private Invoice loadInvoice(String invoiceId) throws SQLException {
        return invoiceDAO.searchInvoices(invoiceId, null, null, 10).stream()
                .filter(inv -> inv.getInvoiceId() != null && inv.getInvoiceId().equalsIgnoreCase(invoiceId))
                .findFirst()
                .orElseThrow(() -> new ServiceException("Không tìm thấy hóa đơn " + invoiceId + "."));
    }

    private static String safeFileName(String value) {
        String s = value == null || value.isBlank() ? "Invoice" : value.trim();
        return s.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
