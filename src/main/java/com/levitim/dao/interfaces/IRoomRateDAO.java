package com.levitim.dao.interfaces;

import com.levitim.entities.RoomRate;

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

    List<RoomRate> findAllOrdered() throws SQLException;

    List<RoomRateRow> findCurrentlyEffectiveRows() throws SQLException;

    Map<String, Map<Integer, BigDecimal>> findCurrentPriceMap() throws SQLException;

    void insert(RoomRate rate) throws SQLException;

    int update(RoomRate rate) throws SQLException;
}
