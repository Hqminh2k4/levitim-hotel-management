package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IRoomAssetDAO;
import com.levitim.entities.RoomAsset;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RoomAssetDAO implements IRoomAssetDAO {

    private static final String SELECT_COMPENSATABLE = """
            SELECT assetId, assetName, descriptionText, compensationPrice,
                   CAST(NULL AS VARCHAR(10)) AS roomId,
                   CAST(NULL AS NVARCHAR(100)) AS roomName,
                   CAST(NULL AS INT) AS amount,
                   CAST(NULL AS INT) AS roomCount,
                   conditionStatus, isActive
            FROM RoomAsset
            WHERE compensationPrice > 0
              AND isActive = 1
              AND conditionStatus IN ('Good', 'Damaged')
            ORDER BY assetName
            """;

    private static final String SELECT_COMPENSATABLE_BY_ROOM = """
            SELECT ra.assetId, ra.assetName, ra.descriptionText, ra.compensationPrice,
                   rad.roomId, r.roomName, rad.amount,
                   CAST(NULL AS INT) AS roomCount,
                   ra.conditionStatus, ra.isActive
            FROM RoomAsset ra
            INNER JOIN RoomAssetDetail rad ON rad.assetId = ra.assetId
            INNER JOIN Room r ON r.roomId = rad.roomId
            WHERE ra.compensationPrice > 0
              AND ra.isActive = 1
              AND ra.conditionStatus IN ('Good', 'Damaged')
              AND rad.roomId = ?
              AND rad.amount > 0
            ORDER BY ra.assetName
            """;

    private static final String SELECT_ROOM_DETAILS_BY_ASSET = """
            SELECT ra.assetId, ra.assetName, ra.descriptionText, ra.compensationPrice,
                   rad.roomId, r.roomName, rad.amount,
                   CAST(NULL AS INT) AS roomCount,
                   ra.conditionStatus, ra.isActive
            FROM RoomAsset ra
            INNER JOIN RoomAssetDetail rad ON rad.assetId = ra.assetId
            INNER JOIN Room r ON r.roomId = rad.roomId
            WHERE ra.assetId = ?
            ORDER BY r.roomId
            """;

    private static final String SELECT_BY_ID = """
            SELECT assetId, assetName, descriptionText, compensationPrice,
                   CAST(NULL AS VARCHAR(10)) AS roomId,
                   CAST(NULL AS NVARCHAR(100)) AS roomName,
                   CAST(NULL AS INT) AS amount,
                   CAST(NULL AS INT) AS roomCount,
                   conditionStatus, isActive
            FROM RoomAsset
            WHERE assetId = ?
            """;

    private static final String SELECT_ALL = """
            SELECT ra.assetId, ra.assetName, ra.descriptionText, ra.compensationPrice,
                   CAST(NULL AS VARCHAR(10)) AS roomId,
                   CAST(NULL AS NVARCHAR(100)) AS roomName,
                   COALESCE(SUM(rad.amount), 0) AS amount,
                   COUNT(rad.roomId) AS roomCount,
                   ra.conditionStatus, ra.isActive
            FROM RoomAsset ra
            LEFT JOIN RoomAssetDetail rad ON rad.assetId = ra.assetId
            GROUP BY ra.assetId, ra.assetName, ra.descriptionText, ra.compensationPrice, ra.conditionStatus, ra.isActive
            ORDER BY ra.assetName
            """;

    private static final String INSERT = """
            INSERT INTO RoomAsset (assetId, assetName, descriptionText, compensationPrice, conditionStatus, isActive)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE RoomAsset
            SET assetName = ?, descriptionText = ?, compensationPrice = ?, conditionStatus = ?, isActive = ?
            WHERE assetId = ?
            """;

    private static final String DELETE = "DELETE FROM RoomAsset WHERE assetId = ?";
    private static final String DELETE_DETAILS = "DELETE FROM RoomAssetDetail WHERE assetId = ?";
    private static final String INSERT_DETAIL = "INSERT INTO RoomAssetDetail (roomId, assetId, amount) VALUES (?, ?, ?)";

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
    public List<RoomAsset> findRoomDetailsByAssetId(String assetId) throws SQLException {
        if (assetId == null || assetId.isBlank()) {
            return List.of();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ROOM_DETAILS_BY_ASSET)) {
            ps.setString(1, assetId.trim());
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
        a.setRoomName(rs.getString("roomName"));
        Object amount = rs.getObject("amount");
        a.setAmount(amount != null ? rs.getInt("amount") : null);
        Object roomCount = rs.getObject("roomCount");
        a.setRoomCount(roomCount != null ? rs.getInt("roomCount") : null);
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
    public void replaceRoomDetails(String assetId, Map<String, Integer> roomAmounts) throws SQLException {
        if (assetId == null || assetId.isBlank()) {
            return;
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (PreparedStatement del = conn.prepareStatement(DELETE_DETAILS);
                 PreparedStatement ins = conn.prepareStatement(INSERT_DETAIL)) {
                del.setString(1, assetId.trim());
                del.executeUpdate();
                if (roomAmounts != null) {
                    for (Map.Entry<String, Integer> e : roomAmounts.entrySet()) {
                        String roomId = e.getKey();
                        Integer amount = e.getValue();
                        if (roomId == null || roomId.isBlank() || amount == null || amount <= 0) {
                            continue;
                        }
                        ins.setString(1, roomId.trim());
                        ins.setString(2, assetId.trim());
                        ins.setInt(3, amount);
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(oldAutoCommit);
            }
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
        ps.setString(i++, a.getConditionStatus());
        ps.setBoolean(i++, a.getIsActive() == null || a.getIsActive());
        if (forUpdate) {
            ps.setString(i, a.getAssetId());
        }
    }
}
