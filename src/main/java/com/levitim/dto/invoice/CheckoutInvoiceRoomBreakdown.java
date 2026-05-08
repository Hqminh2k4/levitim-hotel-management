package com.levitim.dto.invoice;

import java.util.List;

public record CheckoutInvoiceRoomBreakdown(
        String reservationDetailId,
        String roomId,
        String roomName,
        List<CheckoutInvoiceChargeLine> roomCharges,
        List<CheckoutInvoiceChargeLine> serviceCharges,
        List<CheckoutInvoiceChargeLine> depositReceipts,
        List<CheckoutInvoiceChargeLine> surchargeCharges,
        List<CheckoutInvoiceChargeLine> adjustmentCharges) {
}
