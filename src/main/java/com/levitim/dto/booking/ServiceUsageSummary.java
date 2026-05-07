package com.levitim.dto.booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ServiceUsageSummary(
        String serviceName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        LocalDateTime usageTime) {
}
