package com.levitim.dto.invoice;

import com.levitim.entities.Invoice;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Dòng tóm tắt hóa đơn cho bảng UI (không thay thế entity {@link Invoice} khi ghi DB).
 */
public record InvoiceSummaryDto(
        String invoiceId,
        String reservationId,
        LocalDateTime issueDate,
        LocalDateTime paymentDate,
        BigDecimal netPayableAmount,
        boolean bankTransfer
) {
    public static InvoiceSummaryDto fromEntity(Invoice inv) {
        return new InvoiceSummaryDto(
                inv.getInvoiceId(),
                inv.getReservationId(),
                inv.getIssueDate(),
                inv.getPaymentDate(),
                Objects.requireNonNullElse(inv.getNetPayableAmount(), BigDecimal.ZERO),
                Boolean.TRUE.equals(inv.getPaymentMethod())
        );
    }
}
