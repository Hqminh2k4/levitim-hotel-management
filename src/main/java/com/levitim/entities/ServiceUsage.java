package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ServiceUsage {
    private String usageId;
    private String reservationDetailId;
    private String serviceId;
    private Integer quantity;
    private BigDecimal unitPrice;
    private LocalDateTime usageTime;
    private String remarks;

    public ServiceUsage() {
    }

    public ServiceUsage(String usageId, String reservationDetailId, String serviceId, Integer quantity, BigDecimal unitPrice, LocalDateTime usageTime, String remarks) {
        this.usageId = usageId;
        this.reservationDetailId = reservationDetailId;
        this.serviceId = serviceId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.usageTime = usageTime;
        this.remarks = remarks;
    }

    public String getUsageId() {
        return usageId;
    }

    public void setUsageId(String usageId) {
        this.usageId = usageId;
    }

    public String getReservationDetailId() {
        return reservationDetailId;
    }

    public void setReservationDetailId(String reservationDetailId) {
        this.reservationDetailId = reservationDetailId;
    }

    public String getServiceId() {
        return serviceId;
    }

    public void setServiceId(String serviceId) {
        this.serviceId = serviceId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public LocalDateTime getUsageTime() {
        return usageTime;
    }

    public void setUsageTime(LocalDateTime usageTime) {
        this.usageTime = usageTime;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
