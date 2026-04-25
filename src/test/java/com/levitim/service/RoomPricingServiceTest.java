package com.levitim.service;

import com.levitim.dto.ExtensionOption;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class RoomPricingServiceTest {

    private RoomPricingService service;
    private final double HOURLY_PRICE = 100000;
    private final double NIGHTLY_PRICE = 1000000;

    @BeforeEach
    public void setUp() {
        service = new RoomPricingService();
    }

    @Test
    public void testEarlyCheckIn_WalkInGuest_NoSurcharge() {
        // Khách vãng lai nhận phòng sớm (vd: 12:00 trưa) -> Không phụ thu
        LocalDateTime checkIn = LocalDateTime.of(2023, 10, 10, 12, 0);
        long surcharge = service.calculateEarlyCheckInSurcharge(checkIn, NIGHTLY_PRICE, false);
        assertEquals(0, surcharge);
    }

    @Test
    public void testEarlyCheckIn_PreBooked_Before6AM_100Percent() {
        // Khách đặt trước nhận phòng lúc 5:00 sáng -> 100% giá đêm
        LocalDateTime checkIn = LocalDateTime.of(2023, 10, 10, 5, 0);
        long surcharge = service.calculateEarlyCheckInSurcharge(checkIn, NIGHTLY_PRICE, true);
        assertEquals(1000000, surcharge);
    }

    @Test
    public void testEarlyCheckIn_PreBooked_Between6And10AM_50Percent() {
        // Khách đặt trước nhận phòng lúc 8:00 sáng -> 50% giá đêm
        LocalDateTime checkIn = LocalDateTime.of(2023, 10, 10, 8, 0);
        long surcharge = service.calculateEarlyCheckInSurcharge(checkIn, NIGHTLY_PRICE, true);
        assertEquals(500000, surcharge);
    }

    @Test
    public void testEarlyCheckIn_PreBooked_Between10And14PM_30Percent() {
        // Khách đặt trước nhận phòng lúc 11:00 trưa -> 30% giá đêm
        LocalDateTime checkIn = LocalDateTime.of(2023, 10, 10, 11, 0);
        long surcharge = service.calculateEarlyCheckInSurcharge(checkIn, NIGHTLY_PRICE, true);
        assertEquals(300000, surcharge);
    }

    @Test
    public void testHourlyCharge_CeilCalculation() {
        // Vào 12:00, ra 14:15 -> 2 tiếng 15 phút -> tính 3 tiếng
        LocalDateTime checkIn = LocalDateTime.of(2023, 10, 10, 12, 0);
        LocalDateTime checkOut = LocalDateTime.of(2023, 10, 10, 14, 15);
        long total = service.calculateHourlyTotal(checkIn, checkOut, HOURLY_PRICE);
        assertEquals(300000, total);
    }

    @Test
    public void testLateCheckout_GracePeriod_NoCharge() {
        // Trả trễ 10 phút -> Không tính tiền
        LocalDateTime expectedOut = LocalDateTime.of(2023, 10, 11, 12, 0);
        LocalDateTime actualOut = LocalDateTime.of(2023, 10, 11, 12, 10);
        long surcharge = service.calculateLateCheckoutSurcharge(expectedOut, actualOut, HOURLY_PRICE, NIGHTLY_PRICE, false);
        assertEquals(0, surcharge);
    }

    @Test
    public void testLateCheckout_WalkInGuest_LateBy20Min_1HourCharge() {
        // Khách vãng lai trả trễ 20 phút -> Tính 1 tiếng
        LocalDateTime expectedOut = LocalDateTime.of(2023, 10, 11, 12, 0);
        LocalDateTime actualOut = LocalDateTime.of(2023, 10, 11, 12, 20);
        long surcharge = service.calculateLateCheckoutSurcharge(expectedOut, actualOut, HOURLY_PRICE, NIGHTLY_PRICE, false);
        assertEquals(100000, surcharge);
    }

    @Test
    public void testLateCheckout_PreBooked_Between15And18PM_50Percent() {
        // Khách đặt trước trả phòng lúc 16:00 -> 50% giá đêm
        LocalDateTime expectedOut = LocalDateTime.of(2023, 10, 11, 12, 0);
        LocalDateTime actualOut = LocalDateTime.of(2023, 10, 11, 16, 0);
        long surcharge = service.calculateLateCheckoutSurcharge(expectedOut, actualOut, HOURLY_PRICE, NIGHTLY_PRICE, true);
        assertEquals(500000, surcharge);
    }

    @Test
    public void testExtension_LessThan8Hours() {
        // Vào 12:00, muốn gia hạn ra lúc 19:00 -> 7 tiếng -> Option A only
        LocalDateTime checkIn = LocalDateTime.of(2023, 10, 10, 12, 0);
        LocalDateTime newOut = LocalDateTime.of(2023, 10, 10, 19, 0);
        
        ExtensionOption option = service.evaluateExtension(checkIn, newOut, HOURLY_PRICE, NIGHTLY_PRICE, false);
        
        assertFalse(option.isExceedsLimit());
        assertEquals(7, option.getTotalHours());
        assertEquals(700000, option.getHourlyOptionPrice());
    }

    @Test
    public void testExtension_MoreThan8Hours_WalkIn() {
        // Vào 12:00, muốn gia hạn ra lúc 21:00 -> 9 tiếng -> Vượt 8 tiếng -> 2 Options
        LocalDateTime checkIn = LocalDateTime.of(2023, 10, 10, 12, 0);
        LocalDateTime newOut = LocalDateTime.of(2023, 10, 10, 21, 0);
        
        // Walk-in khách (isPreBooked = false)
        ExtensionOption option = service.evaluateExtension(checkIn, newOut, HOURLY_PRICE, NIGHTLY_PRICE, false);
        
        assertTrue(option.isExceedsLimit());
        assertEquals(9, option.getTotalHours());
        // Option A: 9 tiếng * 100k
        assertEquals(900000, option.getHourlyOptionPrice());
        // Option B: Giá đêm 1tr + 0đ phụ thu (vì là khách vãng lai)
        assertEquals(1000000, option.getOvernightOptionPrice());
    }

    @Test
    public void testExtension_MoreThan8Hours_PreBooked() {
        // Vào lúc 11:00 (vào sớm 3 tiếng, 30% = 300k), ra lúc 20:00 -> 9 tiếng
        LocalDateTime checkIn = LocalDateTime.of(2023, 10, 10, 11, 0);
        LocalDateTime newOut = LocalDateTime.of(2023, 10, 10, 20, 0);
        
        // Khách đặt trước (isPreBooked = true)
        ExtensionOption option = service.evaluateExtension(checkIn, newOut, HOURLY_PRICE, NIGHTLY_PRICE, true);
        
        assertTrue(option.isExceedsLimit());
        assertEquals(9, option.getTotalHours());
        // Option A: 9 tiếng * 100k
        assertEquals(900000, option.getHourlyOptionPrice());
        // Option B: Giá đêm 1tr + Phụ thu nhận sớm 300k = 1.3tr
        assertEquals(1300000, option.getOvernightOptionPrice());
    }
}
