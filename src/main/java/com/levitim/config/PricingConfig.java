package com.levitim.config;

/**
 * Cấu hình các hằng số quy tắc tính tiền khách sạn.
 */
public class PricingConfig {
    public static final int STANDARD_CHECKIN_HOUR = 14;
    public static final int STANDARD_CHECKIN_MINUTE = 0;
    
    public static final int STANDARD_CHECKOUT_HOUR = 12;
    public static final int STANDARD_CHECKOUT_MINUTE = 0;
    
    public static final int MAX_HOURLY_HOURS = 8;
    public static final int LATE_GRACE_MINUTES = 15;

    private PricingConfig() {
        // Prevent instantiation
    }
}
