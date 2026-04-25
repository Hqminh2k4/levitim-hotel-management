package com.levitim.service;

import com.levitim.entity.KhuyenMai;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class TinhPhiKhachSanService {

    /**
     * Tính tiền phụ thu dựa trên chênh lệch thời gian dự kiến và thực tế.
     * Quy tắc mẫu: 
     * Late Check-out: 12h-15h (30%), 15h-18h (50%), >18h (100% đơn giá đêm)
     * Early Check-in: 9h-14h (30%), 6h-9h (50%), <6h (100% đơn giá đêm)
     */
    public double calculateSurcharge(LocalDateTime expected, LocalDateTime actual, double basePrice, boolean isCheckOut) {
        if (isCheckOut) {
            if (actual.isBefore(expected) || actual.isEqual(expected)) return 0;
            
            LocalTime actualTime = actual.toLocalTime();
            if (actualTime.isAfter(LocalTime.of(12, 0)) && actualTime.isBefore(LocalTime.of(15, 0))) {
                return basePrice * 0.3;
            } else if (actualTime.isAfter(LocalTime.of(15, 0)) && actualTime.isBefore(LocalTime.of(18, 0))) {
                return basePrice * 0.5;
            } else if (actualTime.isAfter(LocalTime.of(18, 0))) {
                return basePrice;
            }
        } else {
            // Check-in sớm
            if (actual.isAfter(expected) || actual.isEqual(expected)) return 0;
            
            LocalTime actualTime = actual.toLocalTime();
            // Theo nghiệp vụ:
            // - Trước 06:00 => 100%
            // - Từ 06:00 đến trước 10:00 => 50%
            // - Từ 10:00 đến trước 14:00 => 30%
            if (actualTime.isBefore(LocalTime.of(6, 0))) {
                return basePrice;
            } else if (!actualTime.isBefore(LocalTime.of(6, 0)) && actualTime.isBefore(LocalTime.of(10, 0))) {
                return basePrice * 0.5;
            } else if (!actualTime.isBefore(LocalTime.of(10, 0)) && actualTime.isBefore(LocalTime.of(14, 0))) {
                return basePrice * 0.3;
            }
        }
        return 0;
    }

    /**
     * Tính số tiền giảm giá từ chương trình khuyến mãi.
     */
    public double calculateDiscount(double subTotal, KhuyenMai km) {
        if (km == null) return 0;
        // Giả sử phanTramGiamGia lưu dưới dạng số thực (ví dụ 0.1 cho 10%)
        // Nếu lưu dạng 10 cho 10% thì cần chia 100.
        double rate = km.getPhanTramGiamGia();
        if (rate > 1) rate = rate / 100.0;
        
        return subTotal * rate;
    }
}
