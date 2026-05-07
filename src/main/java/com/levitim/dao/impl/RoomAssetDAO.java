package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IRoomAssetDAO;
import com.levitim.entities.RoomAsset;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RoomAssetDAO implements IRoomAssetDAO {

    private static final String SELECT_COMPENSATABLE = """
            SELECT assetId, assetName, descriptionText, compensationPrice, roomId, conditionStatus, isActive
            FROM RoomAsset
            WHERE compensationPrice > 0
              AND isActive = 1
              AND conditionStatus IN ('Good', 'Damaged')
            ORDER BY assetName
            """;

    private static final String SELECT_COMPENSATABLE_BY_ROOM = """
            SELECT assetId, assetName, descriptionText, compensationPrice, roomId, conditionStatus, isActive
            FROM RoomAsset
            WHERE compensationPrice > 0
              AND isActive = 1
              AND conditionStatus IN ('Good', 'Damaged')
              AND roomId = ?
            ORDER BY assetName
            """;

    private static final String SELECT_BY_ID = """
            SELECT assetId, assetName, descriptionText, compensationPrice, roomId, conditionStatus, isActive
            FROM RoomAsset
            WHERE assetId = ?
            """;

    private static final String SELECT_ALL = """
            SELECT assetId, assetName, descriptionText, compensationPrice, roomId, conditionStatus, isActive
            FROM RoomAsset
            ORDER BY assetName
            """;

    private static final String INSERT = """
            INSERT INTO RoomAsset (assetId, assetName, descriptionText, compensationPrice, roomId, conditionStatus, isActive)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE RoomAsset
            SET assetName = ?, descriptionText = ?, compensationPrice = ?, roomId = ?, conditionStatus = ?, isActive = ?
            WHERE assetId = ?
            """;

    private static final String DELETE = "DELETE FROM RoomAsset WHERE assetId = ?";

    @Override
    public List<RoomAsset> findCompensatableActive() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_COMPENSATABLE);
             ResultSet rs = ps.executeQuery()) {
            List<RoomAsset> out = new ArrayList<>();
            while (rs.next()) {
                out.add(map(rs));
            }
            return out;
        }
    }

    @Override
    public List<RoomAsset> findCompensatableActiveByRoomId(String roomId) throws SQLException {
        if (roomId == null || roomId.isBlank()) {
            return List.of();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_COMPENSATABLE_BY_ROOM)) {
            ps.setString(1, roomId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                List<RoomAsset> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        }
    }

    @Override
    public Optional<RoomAsset> findById(String assetId) throws SQLException {
        if (assetId == null || assetId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setString(1, assetId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        }
        return Optional.empty();
    }

    private static RoomAsset map(ResultSet rs) throws SQLException {
        RoomAsset a = new RoomAsset();
        a.setAssetId(rs.getString("assetId"));
        a.setAssetName(rs.getString("assetName"));
        a.setDescriptionText(rs.getString("descriptionText"));
        BigDecimal p = rs.getBigDecimal("compensationPrice");
        a.setCompensationPrice(p != null ? p : BigDecimal.ZERO);
        a.setRoomId(rs.getString("roomId"));
        a.setConditionStatus(rs.getString("conditionStatus"));
        a.setIsActive(rs.getObject("isActive") != null ? rs.getBoolean("isActive") : Boolean.TRUE);
        return a;
    }

    @Override
    public List<RoomAsset> findAllOrdered() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            List<RoomAsset> out = new ArrayList<>();
            while (rs.next()) {
                out.add(map(rs));
            }
            return out;
        }
    }

    @Override
    public void insert(RoomAsset a) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            bind(ps, a, false);
            ps.executeUpdate();
        }
    }

    @Override
    public int update(RoomAsset a) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            bind(ps, a, true);
            return ps.executeUpdate();
        }
    }

    @Override
    public int deleteById(String assetId) throws SQLException {
        if (assetId == null || assetId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setString(1, assetId.trim());
            return ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, RoomAsset a, boolean forUpdate) throws SQLException {
        int i = 1;
        if (!forUpdate) {
            ps.setString(i++, a.getAssetId());
        }
        ps.setString(i++, a.getAssetName());
        ps.setString(i++, a.getDescriptionText());
        ps.setBigDecimal(i++, a.getCompensationPrice());
        if (a.getRoomId() != null && !a.getRoomId().isBlank()) {
            ps.setString(i++, a.getRoomId().trim());
        } else {
            ps.setNull(i++, Types.VARCHAR);
        }
        ps.setString(i++, a.getConditionStatus());
        ps.setBoolean(i++, a.getIsActive() == null || a.getIsActive());
        if (forUpdate) {
            ps.setString(i, a.getAssetId());
        }
    }
}
