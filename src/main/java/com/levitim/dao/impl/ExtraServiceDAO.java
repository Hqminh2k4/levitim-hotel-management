package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IExtraServiceDAO;
import com.levitim.entities.ExtraService;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ExtraServiceDAO implements IExtraServiceDAO {

    private static final String SELECT_ACTIVE_BILLABLE = """
            SELECT serviceId, serviceName, price, stockStatus, inventoryQty, isActive
            FROM ExtraService
            WHERE (isActive = 1 OR isActive IS NULL)
              AND price > 0
            ORDER BY serviceName
            """;

    private static final String SELECT_BY_ID = """
            SELECT serviceId, serviceName, price, stockStatus, inventoryQty, isActive
            FROM ExtraService
            WHERE serviceId = ?
            """;

    private static final String SELECT_ALL = """
            SELECT serviceId, serviceName, price, stockStatus, inventoryQty, isActive
            FROM ExtraService
            ORDER BY serviceName
            """;

    private static final String INSERT = """
            INSERT INTO ExtraService (serviceId, serviceName, price, stockStatus, inventoryQty, isActive)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE ExtraService SET serviceName = ?, price = ?, stockStatus = ?, inventoryQty = ?, isActive = ?
            WHERE serviceId = ?
            """;

    private static final String DELETE = "DELETE FROM ExtraService WHERE serviceId = ?";

    @Override
    public List<ExtraService> findActiveBillable() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ACTIVE_BILLABLE);
             ResultSet rs = ps.executeQuery()) {
            List<ExtraService> out = new ArrayList<>();
            while (rs.next()) {
                out.add(mapRow(rs));
            }
            return out;
        }
    }

    @Override
    public List<ExtraService> findAllOrdered() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            List<ExtraService> out = new ArrayList<>();
            while (rs.next()) {
                out.add(mapRow(rs));
            }
            return out;
        }
    }

    @Override
    public Optional<ExtraService> findById(String serviceId) throws SQLException {
        if (serviceId == null || serviceId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setString(1, serviceId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void insert(ExtraService e) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, e.getServiceId().trim());
            ps.setString(2, e.getServiceName().trim());
            ps.setBigDecimal(3, e.getPrice());
            ps.setString(4, e.getStockStatus() != null ? e.getStockStatus().trim() : "InStock");
            ps.setInt(5, e.getInventoryQty() != null ? e.getInventoryQty() : 0);
            ps.setBoolean(6, e.getIsActive() == null || e.getIsActive());
            ps.executeUpdate();
        }
    }

    @Override
    public int update(ExtraService e) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setString(1, e.getServiceName().trim());
            ps.setBigDecimal(2, e.getPrice());
            ps.setString(3, e.getStockStatus() != null ? e.getStockStatus().trim() : "InStock");
            ps.setInt(4, e.getInventoryQty() != null ? e.getInventoryQty() : 0);
            ps.setBoolean(5, e.getIsActive() == null || e.getIsActive());
            ps.setString(6, e.getServiceId().trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int deleteById(String serviceId) throws SQLException {
        if (serviceId == null || serviceId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setString(1, serviceId.trim());
            return ps.executeUpdate();
        }
    }

    private static ExtraService mapRow(ResultSet rs) throws SQLException {
        ExtraService e = new ExtraService();
        e.setServiceId(rs.getString("serviceId"));
        e.setServiceName(rs.getString("serviceName"));
        BigDecimal price = rs.getBigDecimal("price");
        e.setPrice(price != null ? price : BigDecimal.ZERO);
        e.setStockStatus(rs.getString("stockStatus"));
        int q = rs.getInt("inventoryQty");
        if (rs.wasNull()) {
            e.setInventoryQty(null);
        } else {
            e.setInventoryQty(q);
        }
        Object bit = rs.getObject("isActive");
        if (bit == null) {
            e.setIsActive(null);
        } else {
            e.setIsActive(rs.getBoolean("isActive"));
        }
        return e;
    }
}
