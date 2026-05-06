package com.levitim.entities;

import java.math.BigDecimal;

public class ExtraService {
    private String serviceId;
    private String serviceName;
    private BigDecimal price;
    private String stockStatus;
    private Integer inventoryQty;
    private Boolean isActive;

    public ExtraService() {
    }

    public ExtraService(String serviceId, String serviceName, BigDecimal price, String stockStatus, Integer inventoryQty, Boolean isActive) {
        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.price = price;
        this.stockStatus = stockStatus;
        this.inventoryQty = inventoryQty;
        this.isActive = isActive;
    }

    public String getServiceId() {
        return serviceId;
    }

    public void setServiceId(String serviceId) {
        this.serviceId = serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getStockStatus() {
        return stockStatus;
    }

    public void setStockStatus(String stockStatus) {
        this.stockStatus = stockStatus;
    }

    public Integer getInventoryQty() {
        return inventoryQty;
    }

    public void setInventoryQty(Integer inventoryQty) {
        this.inventoryQty = inventoryQty;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
