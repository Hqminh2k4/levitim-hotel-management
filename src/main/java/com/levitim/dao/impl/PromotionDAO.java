package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IPromotionDAO;
import com.levitim.entities.Promotion;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PromotionDAO implements IPromotionDAO {

    private static final String SELECT_ALL = """
            SELECT promoCode, promoName, validFrom, validTo, discountPercentage, conditions, minPrice
            FROM Promotion
            ORDER BY validFrom DESC, promoCode
            """;

    private static final String SELECT_BY_CODE = """
            SELECT promoCode, promoName, validFrom, validTo, discountPercentage, conditions, minPrice
            FROM Promotion WHERE promoCode = ?
            """;

    private static final String INSERT = """
            INSERT INTO Promotion (promoCode, promoName, validFrom, validTo, discountPercentage, conditions, minPrice)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE Promotion SET promoName = ?, validFrom = ?, validTo = ?, discountPercentage = ?,
                conditions = ?, minPrice = ?
            WHERE promoCode = ?
            """;

    private static final String DELETE = "DELETE FROM Promotion WHERE promoCode = ?";

    @Override
    public List<Promotion> findAllOrdered() throws SQLException {
        List<Promotion> out = new ArrayList<>();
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
    public Optional<Promotion> findByCode(String promoCode) throws SQLException {
        if (promoCode == null || promoCode.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_CODE)) {
            ps.setString(1, promoCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void insert(Promotion p) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, p.getPromoCode().trim());
            ps.setString(2, p.getPromoName().trim());
            ps.setTimestamp(3, Timestamp.valueOf(p.getValidFrom()));
            ps.setTimestamp(4, Timestamp.valueOf(p.getValidTo()));
            ps.setBigDecimal(5, p.getDiscountPercentage());
            if (p.getConditions() == null || p.getConditions().isBlank()) {
                ps.setNull(6, Types.NVARCHAR);
            } else {
                ps.setString(6, p.getConditions().trim());
            }
            ps.setBigDecimal(7, p.getMinPrice());
            ps.executeUpdate();
        }
    }

    @Override
    public int update(Promotion p) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setString(1, p.getPromoName().trim());
            ps.setTimestamp(2, Timestamp.valueOf(p.getValidFrom()));
            ps.setTimestamp(3, Timestamp.valueOf(p.getValidTo()));
            ps.setBigDecimal(4, p.getDiscountPercentage());
            if (p.getConditions() == null || p.getConditions().isBlank()) {
                ps.setNull(5, Types.NVARCHAR);
            } else {
                ps.setString(5, p.getConditions().trim());
            }
            ps.setBigDecimal(6, p.getMinPrice());
            ps.setString(7, p.getPromoCode().trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int deleteByCode(String promoCode) throws SQLException {
        if (promoCode == null || promoCode.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setString(1, promoCode.trim());
            return ps.executeUpdate();
        }
    }

    private static Promotion map(ResultSet rs) throws SQLException {
        Promotion p = new Promotion();
        p.setPromoCode(rs.getString("promoCode"));
        p.setPromoName(rs.getString("promoName"));
        p.setValidFrom(toLdt(rs.getTimestamp("validFrom")));
        p.setValidTo(toLdt(rs.getTimestamp("validTo")));
        p.setDiscountPercentage(rs.getBigDecimal("discountPercentage"));
        p.setConditions(rs.getString("conditions"));
        BigDecimal mp = rs.getBigDecimal("minPrice");
        p.setMinPrice(mp != null ? mp : BigDecimal.ZERO);
        return p;
    }

    private static LocalDateTime toLdt(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
