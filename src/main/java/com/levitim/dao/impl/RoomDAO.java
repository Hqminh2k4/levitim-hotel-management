package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IRoomDAO;
import com.levitim.entities.Room;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RoomDAO implements IRoomDAO {

    private static final String SELECT_ACTIVE_ROOM_IDS = """
            SELECT roomId
            FROM Room
            WHERE isActive = 1
            ORDER BY roomId
            """;

    private static final String COUNT_BY_TYPE = """
            SELECT roomTypeId,
                   COUNT(*) AS totalRooms,
                   SUM(CASE WHEN statusRoom = 'Vacant' THEN 1 ELSE 0 END) AS vacantCount
            FROM Room
            WHERE isActive = 1
            GROUP BY roomTypeId
            """;

    private static final String SELECT_BY_ROOM_ID = """
            SELECT roomId, roomName, roomTypeId, statusRoom, isActive
            FROM Room
            WHERE roomId = ?
            """;

    private static final String SELECT_ALL_ACTIVE = """
            SELECT roomId, roomName, roomTypeId, statusRoom, isActive
            FROM Room
            WHERE isActive = 1
            ORDER BY roomId
            """;

    private static final String SELECT_ALL_ORDERED = """
            SELECT roomId, roomName, roomTypeId, statusRoom, isActive
            FROM Room
            ORDER BY roomId
            """;

    private static final String INSERT_ROOM = """
            INSERT INTO Room (roomId, roomName, roomTypeId, statusRoom, isActive)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_ROOM = """
            UPDATE Room SET roomName = ?, roomTypeId = ?, statusRoom = ?, isActive = ?
            WHERE roomId = ?
            """;

    private static final String UPDATE_ACTIVE = """
            UPDATE Room SET isActive = ? WHERE roomId = ?
            """;

    private static final String UPDATE_STATUS = """
            UPDATE Room SET statusRoom = ? WHERE roomId = ?
            """;

    @Override
    public List<String> findActiveRoomIds() throws SQLException {
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ACTIVE_ROOM_IDS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("roomId"));
            }
        }
        return list;
    }

    @Override
    public Map<String, RoomCountRow> countByRoomType() throws SQLException {
        Map<String, RoomCountRow> map = new HashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_BY_TYPE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString("roomTypeId");
                map.put(id, new RoomCountRow(
                        id,
                        rs.getInt("totalRooms"),
                        rs.getInt("vacantCount")
                ));
            }
        }
        return map;
    }

    @Override
    public Optional<Room> findByRoomId(String roomId) throws SQLException {
        if (roomId == null || roomId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ROOM_ID)) {
            ps.setString(1, roomId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Room r = new Room();
                r.setRoomId(rs.getString("roomId"));
                r.setRoomName(rs.getString("roomName"));
                r.setRoomTypeId(rs.getString("roomTypeId"));
                r.setStatusRoom(rs.getString("statusRoom"));
                r.setIsActive(rs.getObject("isActive") != null ? rs.getBoolean("isActive") : null);
                return Optional.of(r);
            }
        }
    }

    @Override
    public int updateStatusRoom(String roomId, String statusRoom) throws SQLException {
        if (roomId == null || roomId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_STATUS)) {
            ps.setString(1, statusRoom);
            ps.setString(2, roomId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public Map<String, String> findStatusRoomByRoomIds(List<String> roomIds) throws SQLException {
        if (roomIds == null || roomIds.isEmpty()) {
            return Map.of();
        }
        List<String> ids = roomIds.stream()
                .filter(id -> id != null && !id.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        String sql = "SELECT roomId, statusRoom FROM Room WHERE roomId IN (" + placeholders + ")";
        Map<String, String> out = new HashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < ids.size(); i++) {
                ps.setString(i + 1, ids.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.put(rs.getString("roomId"), rs.getString("statusRoom"));
                }
            }
        }
        return out;
    }

    @Override
    public List<Room> findRoomsOrdered(boolean onlyActive) throws SQLException {
        String sql = onlyActive ? SELECT_ALL_ACTIVE : SELECT_ALL_ORDERED;
        List<Room> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRoomRow(rs));
            }
        }
        return list;
    }

    private static Room mapRoomRow(ResultSet rs) throws SQLException {
        Room r = new Room();
        r.setRoomId(rs.getString("roomId"));
        r.setRoomName(rs.getString("roomName"));
        r.setRoomTypeId(rs.getString("roomTypeId"));
        r.setStatusRoom(rs.getString("statusRoom"));
        r.setIsActive(rs.getObject("isActive") != null ? rs.getBoolean("isActive") : null);
        return r;
    }

    @Override
    public int insertRoom(String roomId, String roomName, String roomTypeId, String statusRoom, boolean isActive) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_ROOM)) {
            ps.setString(1, roomId.trim());
            ps.setString(2, roomName != null ? roomName.trim() : "");
            ps.setString(3, roomTypeId.trim());
            ps.setString(4, statusRoom != null && !statusRoom.isBlank() ? statusRoom.trim() : "Vacant");
            ps.setBoolean(5, isActive);
            return ps.executeUpdate();
        }
    }

    @Override
    public int updateRoom(String roomId, String roomName, String roomTypeId, String statusRoom, boolean isActive) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_ROOM)) {
            ps.setString(1, roomName != null ? roomName.trim() : "");
            ps.setString(2, roomTypeId.trim());
            ps.setString(3, statusRoom != null ? statusRoom.trim() : "Vacant");
            ps.setBoolean(4, isActive);
            ps.setString(5, roomId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int updateRoomActive(String roomId, boolean isActive) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_ACTIVE)) {
            ps.setBoolean(1, isActive);
            ps.setString(2, roomId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int updateRoomsActiveByType(String roomTypeId, boolean isActive) throws SQLException {
        String sql = "UPDATE Room SET isActive = ? WHERE roomTypeId = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, isActive);
            ps.setString(2, roomTypeId.trim());
            return ps.executeUpdate();
        }
    }
}
