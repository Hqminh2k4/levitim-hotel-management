package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Promotion {
    private String promoCode;
    private String promoName;
    private LocalDateTime validFrom;
    private LocalDateTime validTo;
    private BigDecimal discountPercentage;
    private String conditions;
    private BigDecimal minPrice;

    public Promotion() {
    }

    public Promotion(String promoCode, String promoName, LocalDateTime validFrom, LocalDateTime validTo, BigDecimal discountPercentage, String conditions, BigDecimal minPrice) {
        this.promoCode = promoCode;
        this.promoName = promoName;
        this.validFrom = validFrom;
        this.validTo = validTo;
        this.discountPercentage = discountPercentage;
        this.conditions = conditions;
        this.minPrice = minPrice;
    }

    public String getPromoCode() {
        return promoCode;
    }

    public void setPromoCode(String promoCode) {
        this.promoCode = promoCode;
    }

    public String getPromoName() {
        return promoName;
    }

    public void setPromoName(String promoName) {
        this.promoName = promoName;
    }

    public LocalDateTime getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDateTime validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDateTime getValidTo() {
        return validTo;
    }

    public void setValidTo(LocalDateTime validTo) {
        this.validTo = validTo;
    }

    public BigDecimal getDiscountPercentage() {
        return discountPercentage;
    }

    public void setDiscountPercentage(BigDecimal discountPercentage) {
        this.discountPercentage = discountPercentage;
    }

    public String getConditions() {
        return conditions;
    }

    public void setConditions(String conditions) {
        this.conditions = conditions;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }
}
