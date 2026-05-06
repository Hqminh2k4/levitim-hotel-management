package com.levitim.dto.dashboard;

import java.math.BigDecimal;

/** Gộp dòng ServiceCharge trên HĐ (theo mô tả): đơn giá TB có trọng số theo số lượng, doanh thu = tổng tiền dòng. */
public record DashboardTopServiceRow(String descriptionText, BigDecimal unitPrice, BigDecimal totalAmount) {
}
