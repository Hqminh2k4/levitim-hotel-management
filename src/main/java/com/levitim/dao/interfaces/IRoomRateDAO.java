package com.levitim.dao.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

/**
 * Persistence for {@code RoomRate} (final.sql). {@code rentalType}: 0 = nightly, 1 = hourly.
 */
public interface IRoomRateDAO {

    record RoomRateRow(String roomTypeId, int rentalType, BigDecimal basePrice, Timestamp validFrom) {
    }

    List<RoomRateRow> findCurrentlyEffectiveRows() throws SQLException;

    Map<String, Map<Integer, BigDecimal>> findCurrentPriceMap() throws SQLException;
}
