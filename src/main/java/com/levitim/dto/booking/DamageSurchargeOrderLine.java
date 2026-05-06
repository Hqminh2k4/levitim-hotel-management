package com.levitim.dto.booking;

/**
 * Một dòng đền bù tài sản trước khi ghi {@code DamageSurchargeDetail}.
 */
public record DamageSurchargeOrderLine(String assetId, int quantity) {
}
