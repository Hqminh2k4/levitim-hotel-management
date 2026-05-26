package com.levitim.dto;

public final class DamageSurchargeDetailDTO {
    /**
     * Một dòng đền bù tài sản trước khi ghi {@code DamageSurchargeDetail}.
     */
    public record DamageSurchargeOrderLine(String assetId, int quantity) {
    }
}
