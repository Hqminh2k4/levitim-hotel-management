package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class InvoiceDetail {
    private String lineItemId;
    private String invoiceId;
    private String reservationDetailId;
    private String lineType;
    private String referenceId;
    private String descriptionText;
    private BigDecimal quantity;
    private String unitOfMeasure;
    private BigDecimal unitPrice;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private LocalDateTime chargeStartTime;
    private LocalDateTime chargeEndTime;
    private String remarks;
    private String roomId;
    private String roomName;

    public InvoiceDetail() {
    }

    public InvoiceDetail(String lineItemId, String invoiceId, String reservationDetailId, String lineType, String referenceId, String descriptionText, BigDecimal quantity, String unitOfMeasure, BigDecimal unitPrice, BigDecimal taxAmount, BigDecimal totalAmount, LocalDateTime chargeStartTime, LocalDateTime chargeEndTime, String remarks) {
        this.lineItemId = lineItemId;
        this.invoiceId = invoiceId;
        this.reservationDetailId = reservationDetailId;
        this.lineType = lineType;
        this.referenceId = referenceId;
        this.descriptionText = descriptionText;
        this.quantity = quantity;
        this.unitOfMeasure = unitOfMeasure;
        this.unitPrice = unitPrice;
        this.taxAmount = taxAmount;
        this.totalAmount = totalAmount;
        this.chargeStartTime = chargeStartTime;
        this.chargeEndTime = chargeEndTime;
        this.remarks = remarks;
    }

    public String getLineItemId() {
        return lineItemId;
    }

    public void setLineItemId(String lineItemId) {
        this.lineItemId = lineItemId;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(String invoiceId) {
        this.invoiceId = invoiceId;
    }

    public String getReservationDetailId() {
        return reservationDetailId;
    }

    public void setReservationDetailId(String reservationDetailId) {
        this.reservationDetailId = reservationDetailId;
    }

    public String getLineType() {
        return lineType;
    }

    public void setLineType(String lineType) {
        this.lineType = lineType;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public String getDescriptionText() {
        return descriptionText;
    }

    public void setDescriptionText(String descriptionText) {
        this.descriptionText = descriptionText;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public String getUnitOfMeasure() {
        return unitOfMeasure;
    }

    public void setUnitOfMeasure(String unitOfMeasure) {
        this.unitOfMeasure = unitOfMeasure;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public void setTaxAmount(BigDecimal taxAmount) {
        this.taxAmount = taxAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public LocalDateTime getChargeStartTime() {
        return chargeStartTime;
    }

    public void setChargeStartTime(LocalDateTime chargeStartTime) {
        this.chargeStartTime = chargeStartTime;
    }

    public LocalDateTime getChargeEndTime() {
        return chargeEndTime;
    }

    public void setChargeEndTime(LocalDateTime chargeEndTime) {
        this.chargeEndTime = chargeEndTime;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public String getRoomName() {
        return roomName;
    }

    public void setRoomName(String roomName) {
        this.roomName = roomName;
    }
}
