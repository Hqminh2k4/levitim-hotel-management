package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IRoomRateDAO;
import com.levitim.entities.RoomRate;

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

    private static final String SELECT_ALL = """
            SELECT rateId, roomTypeId, rentalType, basePrice, validFrom, validTo
            FROM RoomRate
            ORDER BY roomTypeId, rentalType, validFrom DESC, rateId
            """;

    private static final String INSERT = """
            INSERT INTO RoomRate (rateId, roomTypeId, rentalType, basePrice, validFrom, validTo)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE RoomRate
            SET roomTypeId = ?, rentalType = ?, basePrice = ?, validFrom = ?, validTo = ?
            WHERE rateId = ?
            """;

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
    public List<RoomRate> findAllOrdered() throws SQLException {
        List<RoomRate> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRate(rs));
            }
        }
        return list;
    }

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

    @Override
    public void insert(RoomRate rate) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, rate.getRateId());
            ps.setString(2, rate.getRoomTypeId());
            ps.setBoolean(3, Boolean.TRUE.equals(rate.getRentalType()));
            ps.setBigDecimal(4, rate.getBasePrice());
            ps.setTimestamp(5, rate.getValidFrom() == null ? null : java.sql.Timestamp.valueOf(rate.getValidFrom()));
            ps.setTimestamp(6, rate.getValidTo() == null ? null : java.sql.Timestamp.valueOf(rate.getValidTo()));
            ps.executeUpdate();
        }
    }

    @Override
    public int update(RoomRate rate) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setString(1, rate.getRoomTypeId());
            ps.setBoolean(2, Boolean.TRUE.equals(rate.getRentalType()));
            ps.setBigDecimal(3, rate.getBasePrice());
            ps.setTimestamp(4, rate.getValidFrom() == null ? null : java.sql.Timestamp.valueOf(rate.getValidFrom()));
            ps.setTimestamp(5, rate.getValidTo() == null ? null : java.sql.Timestamp.valueOf(rate.getValidTo()));
            ps.setString(6, rate.getRateId());
            return ps.executeUpdate();
        }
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

    private RoomRate mapRate(ResultSet rs) throws SQLException {
        RoomRate rate = new RoomRate();
        rate.setRateId(rs.getString("rateId"));
        rate.setRoomTypeId(rs.getString("roomTypeId"));
        rate.setRentalType(rs.getObject("rentalType") != null ? rs.getBoolean("rentalType") : null);
        rate.setBasePrice(rs.getBigDecimal("basePrice"));
        java.sql.Timestamp from = rs.getTimestamp("validFrom");
        rate.setValidFrom(from == null ? null : from.toLocalDateTime());
        java.sql.Timestamp to = rs.getTimestamp("validTo");
        rate.setValidTo(to == null ? null : to.toLocalDateTime());
        return rate;
    }
}
