package com.levitim.dto.reception;

import java.math.BigDecimal;

public record ActiveDepositTotals(
        BigDecimal total,
        BigDecimal cash,
        BigDecimal transfer
) {
}
