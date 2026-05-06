package com.levitim.dao.impl;

import com.levitim.dao.ChiTietPhieuDatPhongDao;
import com.levitim.entity.ChiTietPhieuDatPhong;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ChiTietPhieuDatPhongDaoImpl implements ChiTietPhieuDatPhongDao {

    @Override
    public List<ChiTietPhieuDatPhong> findByMaPhieuDatPhong(String maPhieuDatPhong) {
        List<ChiTietPhieuDatPhong> list = new ArrayList<>();
        String sql = "SELECT * FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuDatPhong);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChiTietPhieuDatPhong ct = new ChiTietPhieuDatPhong();
                    ct.setMaChiTietPhieuDatPhong(rs.getString("maChiTietPhieuDatPhong"));
                    ct.setMaPhieuDatPhong(rs.getString("maPhieuDatPhong"));
                    ct.setMaPhong(rs.getString("maPhong"));
                    ct.setMaKhachHang(rs.getString("maKhachHang"));
                    ct.setDonGiaDat(rs.getDouble("donGiaDat"));
                    ct.setTrangThaiCTPDP(rs.getString("trangThaiCTPDP"));
                    Timestamp nhan = rs.getTimestamp("thoiGianNhanPhongThucTe");
                    if (nhan != null) {
                        ct.setThoiGianNhanPhongThucTe(nhan.toLocalDateTime());
                    }
                    Timestamp tra = rs.getTimestamp("thoiGianTraPhongThucTe");
                    if (tra != null) {
                        ct.setThoiGianTraPhongThucTe(tra.toLocalDateTime());
                    }
                    list.add(ct);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public String findIdByMaPhieuDatPhongAndMaPhong(String maPhieuDatPhong, String maPhong) {
        String sql = "SELECT maChiTietPhieuDatPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ? AND maPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuDatPhong);
            ps.setString(2, maPhong);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("maChiTietPhieuDatPhong");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean create(ChiTietPhieuDatPhong ct) {
        String sql = "INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong, maPhieuDatPhong, maPhong, maKhachHang, donGiaDat, trangThaiCTPDP, thoiGianNhanPhongThucTe, thoiGianTraPhongThucTe) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ct.getMaChiTietPhieuDatPhong());
            ps.setString(2, ct.getMaPhieuDatPhong());
            ps.setString(3, ct.getMaPhong());
            if (ct.getMaKhachHang() != null) ps.setString(4, ct.getMaKhachHang());
            else ps.setNull(4, Types.VARCHAR);
            ps.setDouble(5, ct.getDonGiaDat());
            ps.setString(6, ct.getTrangThaiCTPDP() == null ? "ChoNhanPhong" : ct.getTrangThaiCTPDP());
            if (ct.getThoiGianNhanPhongThucTe() != null) ps.setTimestamp(7, Timestamp.valueOf(ct.getThoiGianNhanPhongThucTe()));
            else ps.setNull(7, Types.TIMESTAMP);
            if (ct.getThoiGianTraPhongThucTe() != null) ps.setTimestamp(8, Timestamp.valueOf(ct.getThoiGianTraPhongThucTe()));
            else ps.setNull(8, Types.TIMESTAMP);
            
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean update(ChiTietPhieuDatPhong ct) {
        String sql = "UPDATE ChiTietPhieuDatPhong SET maKhachHang=?, donGiaDat=?, trangThaiCTPDP=?, thoiGianNhanPhongThucTe=?, thoiGianTraPhongThucTe=? WHERE maChiTietPhieuDatPhong=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (ct.getMaKhachHang() != null) ps.setString(1, ct.getMaKhachHang());
            else ps.setNull(1, Types.VARCHAR);
            ps.setDouble(2, ct.getDonGiaDat());
            ps.setString(3, ct.getTrangThaiCTPDP());
            if (ct.getThoiGianNhanPhongThucTe() != null) ps.setTimestamp(4, Timestamp.valueOf(ct.getThoiGianNhanPhongThucTe()));
            else ps.setNull(4, Types.TIMESTAMP);
            if (ct.getThoiGianTraPhongThucTe() != null) ps.setTimestamp(5, Timestamp.valueOf(ct.getThoiGianTraPhongThucTe()));
            else ps.setNull(5, Types.TIMESTAMP);
            ps.setString(6, ct.getMaChiTietPhieuDatPhong());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
