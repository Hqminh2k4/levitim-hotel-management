package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IRoomTypeDAO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RoomTypeDAO implements IRoomTypeDAO {

    private static final String SELECT_ACTIVE = """
            SELECT roomTypeId, typeName, maxOccupancy, isActive
            FROM RoomType
            WHERE isActive = 1
            ORDER BY roomTypeId
            """;
    private static final String SELECT_ALL = """
            SELECT roomTypeId, typeName, maxOccupancy, isActive
            FROM RoomType
            ORDER BY roomTypeId
            """;
    private static final String UPDATE = """
            UPDATE RoomType
            SET typeName = ?, maxOccupancy = ?, isActive = ?
            WHERE roomTypeId = ?
            """;
    private static final String INSERT = """
            INSERT INTO RoomType (roomTypeId, typeName, maxOccupancy, isActive)
            VALUES (?, ?, ?, ?)
            """;

    @Override
    public List<RoomTypeRow> findAllActive() throws SQLException {
        return queryRows(SELECT_ACTIVE);
    }

    @Override
    public List<RoomTypeRow> findAllOrdered() throws SQLException {
        return queryRows(SELECT_ALL);
    }

    @Override
    public int updateRoomType(String roomTypeId, String typeName, int maxOccupancy, boolean isActive) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setString(1, typeName);
            ps.setInt(2, maxOccupancy);
            ps.setBoolean(3, isActive);
            ps.setString(4, roomTypeId);
            return ps.executeUpdate();
        }
    }

    @Override
    public int insertRoomType(String roomTypeId, String typeName, int maxOccupancy, boolean isActive) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, roomTypeId.trim());
            ps.setString(2, typeName.trim());
            ps.setInt(3, maxOccupancy);
            ps.setBoolean(4, isActive);
            return ps.executeUpdate();
        }
    }

    private List<RoomTypeRow> queryRows(String sql) throws SQLException {
        List<RoomTypeRow> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new RoomTypeRow(
                        rs.getString("roomTypeId"),
                        rs.getString("typeName"),
                        rs.getInt("maxOccupancy"),
                        rs.getObject("isActive") != null ? rs.getBoolean("isActive") : null
                ));
            }
        }
        return list;
    }
}
