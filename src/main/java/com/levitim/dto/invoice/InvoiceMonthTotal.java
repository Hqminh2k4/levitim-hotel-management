package com.levitim.dto.invoice;

import java.math.BigDecimal;

/** Tổng netPayable theo tháng (một năm) — truy vấn từ bảng Invoice. */
public record InvoiceMonthTotal(int month1To12, BigDecimal totalNet) {
}
