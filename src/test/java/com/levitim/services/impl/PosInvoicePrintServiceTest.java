package com.levitim.services.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.levitim.dto.invoice.CheckoutInvoiceChargeLine;
import com.levitim.dto.invoice.CheckoutInvoiceDraft;
import com.levitim.dto.invoice.CheckoutInvoiceRoomBreakdown;
import com.levitim.dto.invoice.CheckoutInvoiceTotals;

class PosInvoicePrintServiceTest {

    @Test
    void formatReceiptPrintsProratedRoomStagesWithTimeAndWithoutNote() {
        LocalDateTime issueTime = LocalDateTime.of(2026, 5, 27, 7, 46);
        CheckoutInvoiceChargeLine stageOne = new CheckoutInvoiceChargeLine(
                "RoomCharge",
                "RD001-ROOM-1",
                "Tiền phòng 008 (giai đoạn 1)",
                new BigDecimal("0.2"),
                "Đêm",
                new BigDecimal("420000"),
                new BigDecimal("84000"),
                issueTime,
                issueTime.plusMinutes(24),
                "Tính theo tỷ lệ thời gian sử dụng trong tổng thời gian lưu trú");
        CheckoutInvoiceChargeLine stageTwo = new CheckoutInvoiceChargeLine(
                "RoomCharge",
                "RD001-ROOM-2",
                "Tiền phòng 009 (giai đoạn 2)",
                new BigDecimal("0.8"),
                "Đêm",
                new BigDecimal("680000"),
                new BigDecimal("544000"),
                issueTime.plusMinutes(24),
                issueTime.plusHours(2),
                "Tính theo tỷ lệ thời gian sử dụng trong tổng thời gian lưu trú");

        CheckoutInvoiceRoomBreakdown room = new CheckoutInvoiceRoomBreakdown(
                "RD001",
                "RM009",
                "Phòng 009",
                List.of(stageOne, stageTwo),
                List.of(),
                List.of(),
                List.of(),
                List.of());
        CheckoutInvoiceDraft draft = new CheckoutInvoiceDraft(
                "IV001",
                "RSV001",
                "PreBooked",
                "CheckedIn",
                "EMP001",
                "Lễ Hoàng Nam",
                "Demo cấp đổi suite 1",
                "0988000001",
                issueTime,
                issueTime,
                issueTime.plusHours(2),
                null,
                List.of(),
                List.of(room),
                new CheckoutInvoiceTotals(
                        new BigDecimal("628000"),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        new BigDecimal("628000"),
                        new BigDecimal("628000")));

        String receipt = new PosInvoicePrintService().formatReceipt(draft);

        assertTrue(receipt.contains("Tiền phòng 008 (giai đoạn 1-0.2):"));
        assertTrue(receipt.contains("420.000đ x 0.2"));
        assertTrue(receipt.contains("Tiền phòng 009 (giai đoạn 2-0.8):"));
        assertTrue(receipt.contains("680.000đ x 0.8"));
        assertTrue(receipt.contains("27/05/2026 07:46 - 27/05/2026 08:10"));
        assertTrue(receipt.contains("27/05/2026 08:10 - 27/05/2026 09:46"));
        assertFalse(receipt.contains("Ghi chú:"));
    }
}
