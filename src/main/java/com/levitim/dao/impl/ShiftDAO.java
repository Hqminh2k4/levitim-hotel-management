package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IShiftDAO;
import com.levitim.entities.Shift;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ShiftDAO implements IShiftDAO {

    private static final String SELECT_ALL = """
            SELECT shiftId, startTime, endTime, isActive FROM Shift ORDER BY startTime, shiftId
            """;

    private static final String SELECT_BY_ID = """
            SELECT shiftId, startTime, endTime, isActive FROM Shift WHERE shiftId = ?
            """;

    private static final String INSERT = """
            INSERT INTO Shift (shiftId, startTime, endTime, isActive) VALUES (?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE Shift SET startTime = ?, endTime = ?, isActive = ? WHERE shiftId = ?
            """;

    private static final String DEACTIVATE = "UPDATE Shift SET isActive = 0 WHERE shiftId = ?";

    @Override
    public List<Shift> findAllOrdered() throws SQLException {
        List<Shift> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(map(rs));
            }
        }
        return out;
    }

    @Override
    public Optional<Shift> findById(String shiftId) throws SQLException {
        if (shiftId == null || shiftId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setString(1, shiftId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void insert(Shift s) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, s.getShiftId().trim());
            ps.setTime(2, Time.valueOf(s.getStartTime()));
            ps.setTime(3, Time.valueOf(s.getEndTime()));
            ps.setBoolean(4, s.getIsActive() == null || s.getIsActive());
            ps.executeUpdate();
        }
    }

    @Override
    public int update(Shift s) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setTime(1, Time.valueOf(s.getStartTime()));
            ps.setTime(2, Time.valueOf(s.getEndTime()));
            ps.setBoolean(3, s.getIsActive() == null || s.getIsActive());
            ps.setString(4, s.getShiftId().trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int deactivateById(String shiftId) throws SQLException {
        if (shiftId == null || shiftId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DEACTIVATE)) {
            ps.setString(1, shiftId.trim());
            return ps.executeUpdate();
        }
    }

    private static Shift map(ResultSet rs) throws SQLException {
        Shift s = new Shift();
        s.setShiftId(rs.getString("shiftId"));
        Time st = rs.getTime("startTime");
        Time en = rs.getTime("endTime");
        s.setStartTime(st != null ? st.toLocalTime() : null);
        s.setEndTime(en != null ? en.toLocalTime() : null);
        s.setIsActive(rs.getBoolean("isActive"));
        return s;
    }
}
