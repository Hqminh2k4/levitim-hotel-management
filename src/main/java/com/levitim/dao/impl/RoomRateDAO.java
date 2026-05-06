package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IRoomRateDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RoomRateDAO implements IRoomRateDAO {

    private static final String SELECT_EFFECTIVE = """
            SELECT roomTypeId, rentalType, basePrice, validFrom, validTo
            FROM RoomRate
            WHERE validFrom <= GETDATE()
              AND (validTo IS NULL OR validTo >= GETDATE())
            """;

    private static final String SELECT_LATEST_ANY = """
            SELECT roomTypeId, rentalType, basePrice, validFrom
            FROM RoomRate
            WHERE validFrom IS NOT NULL
            ORDER BY validFrom DESC
            """;

    @Override
    public List<RoomRateRow> findCurrentlyEffectiveRows() throws SQLException {
        List<RoomRateRow> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_EFFECTIVE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new RoomRateRow(
                        rs.getString("roomTypeId"),
                        rs.getInt("rentalType"),
                        rs.getBigDecimal("basePrice"),
                        rs.getTimestamp("validFrom")
                ));
            }
        }
        return list;
    }

    /**
     * For each (roomTypeId, rentalType), keep the row with the latest {@code validFrom}.
     */
    @Override
    public Map<String, Map<Integer, BigDecimal>> findCurrentPriceMap() throws SQLException {
        List<RoomRateRow> rows = findCurrentlyEffectiveRows();
        if (rows.isEmpty()) {
            rows = findLatestRowsAnyPeriod();
        }
        Map<String, Map<Integer, RoomRateRow>> best = new HashMap<>();
        for (RoomRateRow r : rows) {
            best.computeIfAbsent(r.roomTypeId(), k -> new HashMap<>())
                    .merge(r.rentalType(), r, (a, b) ->
                            a.validFrom().after(b.validFrom()) ? a : b);
        }
        Map<String, Map<Integer, BigDecimal>> prices = new HashMap<>();
        for (Map.Entry<String, Map<Integer, RoomRateRow>> e : best.entrySet()) {
            Map<Integer, BigDecimal> inner = new HashMap<>();
            for (Map.Entry<Integer, RoomRateRow> e2 : e.getValue().entrySet()) {
                inner.put(e2.getKey(), e2.getValue().basePrice());
            }
            prices.put(e.getKey(), inner);
        }
        return prices;
    }

    private List<RoomRateRow> findLatestRowsAnyPeriod() throws SQLException {
        List<RoomRateRow> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_LATEST_ANY);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new RoomRateRow(
                        rs.getString("roomTypeId"),
                        rs.getInt("rentalType"),
                        rs.getBigDecimal("basePrice"),
                        rs.getTimestamp("validFrom")
                ));
            }
        }
        return list;
    }
}
