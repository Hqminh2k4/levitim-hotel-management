package com.levitim.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class ServiceUsageDTO {
    /**
     * Một dòng gọi dịch vụ (mã dịch vụ + số lượng) trước khi ghi {@code ServiceUsage}.
     */
    public record ServiceOrderLine(String serviceId, int quantity) {
    }

    public record ServiceUsageSummary(
            String serviceName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal totalAmount,
            LocalDateTime usageTime) {
    }
}
