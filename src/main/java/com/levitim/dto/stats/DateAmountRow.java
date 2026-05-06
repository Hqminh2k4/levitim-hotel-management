package com.levitim.dto.stats;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DateAmountRow(LocalDate day, BigDecimal amount) {
}
