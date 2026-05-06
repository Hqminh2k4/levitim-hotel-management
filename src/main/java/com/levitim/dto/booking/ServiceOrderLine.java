package com.levitim.dto.booking;

/**
 * Một dòng gọi dịch vụ (mã dịch vụ + số lượng) trước khi ghi {@code ServiceUsage}.
 */
public record ServiceOrderLine(String serviceId, int quantity) {
}
