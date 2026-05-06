package com.levitim.dto.booking;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Ước tính tiền phòng cho form đặt (đọc giá theo loại phòng / RoomRate), không ghi DB.
 * Cọc 50% chỉ khi service truyền {@code applyDepositRulePreBooked} (xem {@code main.md} B; Walk-in không cọc — mục J).
 */
public record BookingStayEstimate(
        BigDecimal subtotal,
        BigDecimal depositRecommended,
        long unitCount,
        String unitLabelVi,
        List<BookingStayEstimateLine> lines
) {
    public static BookingStayEstimate empty() {
        return new BookingStayEstimate(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                0,
                "đêm",
                Collections.emptyList()
        );
    }
}
