package com.levitim.service;

import com.levitim.config.PricingConfig;
import com.levitim.dto.ExtensionOption;
import com.levitim.dto.PricingResult;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Service xử lý các nghiệp vụ tính tiền phòng, phụ thu theo quy định.
 */
public class RoomPricingService {

    /**
     * Tính tổng số giờ làm tròn lên (ceil).
     */
    private double calculateCeiledHours(LocalDateTime start, LocalDateTime end) {
        if (end.isBefore(start)) return 0;
        Duration duration = Duration.between(start, end);
        long minutes = duration.toMinutes();
        return Math.ceil(minutes / 60.0);
    }

    /**
     * Tính tiền phụ thu nhận phòng sớm.
     * @param checkInTime Giờ khách nhận phòng thực tế.
     * @param nightlyPrice Giá 1 đêm của phòng.
     * @param isPreBooked Khách đặt trước hay khách vãng lai.
     * @return Số tiền phụ thu.
     */
    public long calculateEarlyCheckInSurcharge(LocalDateTime checkInTime, double nightlyPrice, boolean isPreBooked) {
        // Khách vãng lai KHÔNG bị phụ thu vào sớm
        if (!isPreBooked) {
            return 0;
        }

        // Khách đặt trước: tính theo % giá đêm
        LocalTime time = checkInTime.toLocalTime();
        LocalTime standardCheckIn = LocalTime.of(PricingConfig.STANDARD_CHECKIN_HOUR, PricingConfig.STANDARD_CHECKIN_MINUTE);
        
        // Nếu vào sau giờ check-in tiêu chuẩn thì không phụ thu
        if (!time.isBefore(standardCheckIn)) {
            return 0;
        }

        if (time.isBefore(LocalTime.of(6, 0))) {
            return (long) nightlyPrice; // 100%
        } else if (time.isBefore(LocalTime.of(10, 0))) {
            return (long) (nightlyPrice * 0.5); // 50%
        } else {
            return (long) (nightlyPrice * 0.3); // 30%
        }
    }

    /**
     * Tính tiền phụ thu trả phòng muộn.
     * @param expectedOut Giờ trả phòng dự kiến (hoặc tiêu chuẩn).
     * @param actualOut Giờ trả phòng thực tế.
     * @param hourlyPrice Giá 1 giờ.
     * @param nightlyPrice Giá 1 đêm.
     * @param isPreBooked Khách đặt trước hay khách vãng lai.
     * @return Số tiền phụ thu.
     */
    public long calculateLateCheckoutSurcharge(LocalDateTime expectedOut, LocalDateTime actualOut, double hourlyPrice, double nightlyPrice, boolean isPreBooked) {
        if (actualOut.isBefore(expectedOut) || actualOut.isEqual(expectedOut)) {
            return 0;
        }

        Duration delay = Duration.between(expectedOut, actualOut);
        
        // Nếu trễ <= 15 phút thì miễn phí (dành cho cả 2 loại khách)
        if (delay.toMinutes() <= PricingConfig.LATE_GRACE_MINUTES) {
            return 0;
        }

        if (!isPreBooked) {
            // Khách vãng lai: Trễ > 15 phút tính thêm 1 giờ
            return (long) hourlyPrice;
        } else {
            // Khách đặt trước: Tính theo % giá đêm dựa vào giờ trả thực tế
            LocalTime outTime = actualOut.toLocalTime();
            if (outTime.isAfter(LocalTime.of(12, 0)) && outTime.isBefore(LocalTime.of(15, 0))) {
                return (long) (nightlyPrice * 0.3);
            } else if (!outTime.isBefore(LocalTime.of(15, 0)) && outTime.isBefore(LocalTime.of(18, 0))) {
                return (long) (nightlyPrice * 0.5);
            } else if (!outTime.isBefore(LocalTime.of(18, 0))) {
                return (long) nightlyPrice;
            }
        }
        return 0;
    }

    /**
     * Tính tiền phòng theo giờ.
     */
    public long calculateHourlyTotal(LocalDateTime checkIn, LocalDateTime checkOut, double hourlyPrice) {
        double hours = calculateCeiledHours(checkIn, checkOut);
        return (long) (hours * hourlyPrice);
    }

    /**
     * Xử lý tư vấn khi khách gia hạn giờ trả phòng.
     * @param checkIn Giờ khách nhận phòng ban đầu.
     * @param newOut Giờ khách muốn trả phòng mới.
     * @param hourlyPrice Giá 1 giờ.
     * @param nightlyPrice Giá 1 đêm.
     * @param isPreBooked Khách đặt trước hay vãng lai.
     * @return ExtensionOption chứa thông tin 2 lựa chọn (A và B) nếu quá 8 tiếng.
     */
    public ExtensionOption evaluateExtension(LocalDateTime checkIn, LocalDateTime newOut, double hourlyPrice, double nightlyPrice, boolean isPreBooked) {
        double totalHours = calculateCeiledHours(checkIn, newOut);
        
        ExtensionOption option = new ExtensionOption();
        option.setTotalHours(totalHours);
        
        if (totalHours > PricingConfig.MAX_HOURLY_HOURS) {
            option.setExceedsLimit(true);
            
            // Option A: Tiếp tục tính theo giờ
            long hourlyOptionPrice = (long) (totalHours * hourlyPrice);
            option.setHourlyOptionPrice(hourlyOptionPrice);
            
            // Option B: Chuyển sang gói đêm
            long earlySurcharge = calculateEarlyCheckInSurcharge(checkIn, nightlyPrice, isPreBooked);
            long overnightOptionPrice = (long) nightlyPrice + earlySurcharge;
            option.setOvernightOptionPrice(overnightOptionPrice);
            
            option.setNote("Tổng thời gian lưu trú vượt " + PricingConfig.MAX_HOURLY_HOURS + " tiếng. Khách hàng có 2 lựa chọn.");
        } else {
            option.setExceedsLimit(false);
            option.setHourlyOptionPrice((long) (totalHours * hourlyPrice));
            option.setNote("Tổng thời gian lưu trú " + totalHours + " tiếng (Tính theo giờ).");
        }
        
        return option;
    }
}
