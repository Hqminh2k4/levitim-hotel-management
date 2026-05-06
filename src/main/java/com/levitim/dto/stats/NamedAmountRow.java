package com.levitim.dto.stats;

import java.math.BigDecimal;

/** Một dòng tổng hợp (nhãn + số tiền) từ bảng gốc qua truy vấn hợp lệ. */
public record NamedAmountRow(String label, BigDecimal amount) {
}
