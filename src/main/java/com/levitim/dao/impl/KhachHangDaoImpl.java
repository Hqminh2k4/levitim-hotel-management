package com.levitim.dao.impl;

import com.levitim.dao.KhachHangDao;
import com.levitim.entity.KhachHang;
import com.levitim.utils.DBConnection;
import com.levitim.mapper.KhachHangMapper;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class KhachHangDaoImpl implements KhachHangDao {

    @Override
    public KhachHang findByPhone(String phone) {
        String sql = "SELECT * FROM KhachHang WHERE soDienThoai = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapResultSet(rs);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public KhachHang findByCitizenId(String citizenId) {
        String sql = "SELECT * FROM KhachHang WHERE cccd = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, citizenId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapResultSet(rs);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public List<KhachHang> findAll() {
        List<KhachHang> list = new ArrayList<>();
        String sql = "SELECT * FROM KhachHang ORDER BY maKH DESC";
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapResultSet(rs));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean add(KhachHang kh) {
        String sql = "INSERT INTO KhachHang (maKH, hoTenKH, cccd, soDienThoai, diaChi, gioiTinh, ngaySinh, quocTich) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kh.getMaKH());
            ps.setString(2, kh.getHoTenKH());
            ps.setString(3, kh.getCccd());
            ps.setString(4, kh.getSoDienThoai());
            ps.setString(5, kh.getDiaChi());
            if (kh.getGioiTinh() != null) ps.setBoolean(6, kh.getGioiTinh()); else ps.setNull(6, Types.BIT);
            if (kh.getNgaySinh() != null) ps.setTimestamp(7, java.sql.Timestamp.valueOf(kh.getNgaySinh())); else ps.setNull(7, Types.TIMESTAMP);
            ps.setString(8, kh.getQuocTich());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean update(KhachHang kh) {
        String sql = "UPDATE KhachHang SET hoTenKH=?, cccd=?, soDienThoai=?, diaChi=?, gioiTinh=?, ngaySinh=?, quocTich=? WHERE maKH=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kh.getHoTenKH());
            ps.setString(2, kh.getCccd());
            ps.setString(3, kh.getSoDienThoai());
            ps.setString(4, kh.getDiaChi());
            if (kh.getGioiTinh() != null) ps.setBoolean(5, kh.getGioiTinh()); else ps.setNull(5, Types.BIT);
            if (kh.getNgaySinh() != null) ps.setTimestamp(6, java.sql.Timestamp.valueOf(kh.getNgaySinh())); else ps.setNull(6, Types.TIMESTAMP);
            ps.setString(7, kh.getQuocTich());
            ps.setString(8, kh.getMaKH());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public String generateNextMaKH() {
        String sql = "SELECT TOP 1 maKH FROM KhachHang ORDER BY LEN(maKH) DESC, maKH DESC";
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                String lastMa = rs.getString("maKH");
                if (lastMa.startsWith("KH")) {
                    int num = Integer.parseInt(lastMa.substring(2));
                    return String.format("KH%03d", num + 1);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "KH001";
    }

    @Override
    public KhachHang getLatestCustomer() {
        String sql = "SELECT TOP 1 * FROM KhachHang ORDER BY maKH DESC";
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                return mapResultSet(rs);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private KhachHang mapResultSet(ResultSet rs) throws SQLException {
        return KhachHangMapper.fromResultSet(rs);
    }
}
