package com.levitim.dao.impl;

import com.levitim.dao.PhieuDoiPhongDao;
import com.levitim.entity.PhieuDoiPhong;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class PhieuDoiPhongDaoImpl implements PhieuDoiPhongDao {

    @Override
    public boolean create(PhieuDoiPhong phieuDoiPhong) {
        String sql = "INSERT INTO PhieuDoiPhong (maPhieuDoiPhong, maPhieuDatPhong, maChiTietPDP, phongCu, phongMoi, donGiaCu, donGiaMoi, phuongThucThanhToan, thoiDiemTao, maNhanVien, ghiChu) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phieuDoiPhong.getMaPhieuDoiPhong());
            ps.setString(2, phieuDoiPhong.getMaPhieuDatPhong());
            ps.setString(3, phieuDoiPhong.getMaChiTietPDP());
            ps.setString(4, phieuDoiPhong.getPhongCu());
            ps.setString(5, phieuDoiPhong.getPhongMoi());
            ps.setDouble(6, phieuDoiPhong.getDonGiaCu());
            ps.setDouble(7, phieuDoiPhong.getDonGiaMoi());
            ps.setString(8, phieuDoiPhong.getPhuongThucThanhToan());
            ps.setTimestamp(9, phieuDoiPhong.getThoiDiemTao() == null ? new Timestamp(System.currentTimeMillis()) : Timestamp.valueOf(phieuDoiPhong.getThoiDiemTao()));
            ps.setString(10, phieuDoiPhong.getMaNhanVien());
            ps.setString(11, phieuDoiPhong.getGhiChu());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public List<PhieuDoiPhong> findByMaPhieuDatPhong(String maPhieuDatPhong) {
        List<PhieuDoiPhong> list = new ArrayList<>();
        String sql = "SELECT * FROM PhieuDoiPhong WHERE maPhieuDatPhong = ? ORDER BY thoiDiemTao DESC, maPhieuDoiPhong DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuDatPhong);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhieuDoiPhong p = new PhieuDoiPhong();
                    p.setMaPhieuDoiPhong(rs.getString("maPhieuDoiPhong"));
                    p.setMaPhieuDatPhong(rs.getString("maPhieuDatPhong"));
                    p.setMaChiTietPDP(rs.getString("maChiTietPDP"));
                    p.setPhongCu(rs.getString("phongCu"));
                    p.setPhongMoi(rs.getString("phongMoi"));
                    p.setDonGiaCu(rs.getDouble("donGiaCu"));
                    p.setDonGiaMoi(rs.getDouble("donGiaMoi"));
                    p.setPhuongThucThanhToan(rs.getString("phuongThucThanhToan"));
                    Timestamp ts = rs.getTimestamp("thoiDiemTao");
                    if (ts != null) p.setThoiDiemTao(ts.toLocalDateTime());
                    p.setMaNhanVien(rs.getString("maNhanVien"));
                    p.setGhiChu(rs.getString("ghiChu"));
                    list.add(p);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
