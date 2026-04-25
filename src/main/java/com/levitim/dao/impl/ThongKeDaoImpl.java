package com.levitim.dao.impl;

import com.levitim.dao.ThongKeDao;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ThongKeDaoImpl implements ThongKeDao {

    @Override
    public double getDoanhThuTheoCa(String maCaLam) {
        String sql = "SELECT ISNULL(SUM(tongTien), 0) FROM HoaDon H " +
                     "LEFT JOIN ChiTietCaLam C ON H.maChiTietCaLam = C.maChiTietCaLam " +
                     "WHERE C.maCaLam = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maCaLam);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    @Override
    public double getDoanhThuTheoNgay(String yyyyMMdd) {
        String sql = "SELECT ISNULL(SUM(tongTien), 0) FROM HoaDon WHERE CAST(ngayLap AS DATE) = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, yyyyMMdd);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    @Override
    public Map<String, Double> getDoanhThuTheoThoiGian(String fromDate, String toDate) {
        Map<String, Double> data = new LinkedHashMap<>();
        String sql = "SELECT CAST(ngayLap AS DATE) as Ngay, SUM(tongTien) as DoanhThu " +
                     "FROM HoaDon " +
                     "WHERE CAST(ngayLap AS DATE) BETWEEN ? AND ? " +
                     "GROUP BY CAST(ngayLap AS DATE) " +
                     "ORDER BY Ngay ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fromDate);
            ps.setString(2, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String title = rs.getString("Ngay");
                    data.put(title != null ? title : "Không xác định", rs.getDouble("DoanhThu"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }

    @Override
    public Map<String, Double> getDoanhThuTheoNhanVien(String fromDate, String toDate) {
        Map<String, Double> data = new LinkedHashMap<>();
        String sql = "SELECT NV.hoTenNhanVien, ISNULL(SUM(H.tongTien), 0) as DoanhThu " +
                     "FROM HoaDon H " +
                     "LEFT JOIN ChiTietCaLam C ON H.maChiTietCaLam = C.maChiTietCaLam " +
                     "LEFT JOIN NhanVien NV ON C.maNhanVien = NV.maNhanVien " +
                     "WHERE CAST(H.ngayLap AS DATE) BETWEEN ? AND ? " +
                     "GROUP BY NV.hoTenNhanVien";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fromDate);
            ps.setString(2, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String title = rs.getString("hoTenNhanVien");
                    data.put(title != null ? title : "Không lưu tên", rs.getDouble("DoanhThu"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }

    @Override
    public Map<String, Double> getDoanhThuTheoLoaiPhong(String fromDate, String toDate) {
        Map<String, Double> data = new LinkedHashMap<>();
        String sql = "WITH RoomCount AS ( " +
                     "    SELECT maPhieuDatPhong, COUNT(*) AS soPhong " +
                     "    FROM ChiTietPhieuDatPhong " +
                     "    GROUP BY maPhieuDatPhong " +
                     "), RoomRevenue AS ( " +
                     "    SELECT H.maHoaDon, LP.tenLoaiPhong, " +
                     "           (CASE WHEN RC.soPhong > 0 THEN CTHD.thanhTien / RC.soPhong ELSE 0 END) AS doanhThuLoaiPhong " +
                     "    FROM HoaDon H " +
                     "    JOIN ChiTietHoaDon CTHD ON CTHD.maHoaDon = H.maHoaDon AND CTHD.hangMuc = 'TienPhong' " +
                     "    JOIN PhieuDatPhong PDP ON H.maPhieuDatPhong = PDP.maPhieuDatPhong " +
                     "    JOIN RoomCount RC ON RC.maPhieuDatPhong = PDP.maPhieuDatPhong " +
                     "    JOIN ChiTietPhieuDatPhong CTPDP ON CTPDP.maPhieuDatPhong = PDP.maPhieuDatPhong " +
                     "    JOIN Phong P ON P.maPhong = CTPDP.maPhong " +
                     "    JOIN LoaiPhong LP ON LP.maLoaiPhong = P.loaiPhong " +
                     "    WHERE CAST(H.ngayLap AS DATE) BETWEEN ? AND ? " +
                     ") " +
                     "SELECT tenLoaiPhong, ISNULL(SUM(doanhThuLoaiPhong), 0) AS DoanhThu " +
                     "FROM RoomRevenue " +
                     "GROUP BY tenLoaiPhong";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fromDate);
            ps.setString(2, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String title = rs.getString("tenLoaiPhong");
                    data.put(title != null ? title : "Không xác định", rs.getDouble("DoanhThu"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }

    @Override
    public Map<String, Double> getDoanhThuTheoDichVu(String fromDate, String toDate) {
        Map<String, Double> data = new LinkedHashMap<>();
        String sql = "SELECT DV.tenDichVu, ISNULL(SUM(CT.soLuong * DV.donGia), 0) as DoanhThu " +
                     "FROM ChiTietDichVu CT " +
                     "LEFT JOIN DichVu DV ON CT.maDichVu = DV.maDichVu " +
                     "LEFT JOIN ChiTietPhieuDatPhong CTPDP ON CT.maChiTietPhieuDatPhong = CTPDP.maChiTietPhieuDatPhong " +
                     "LEFT JOIN PhieuDatPhong PDP ON CTPDP.maPhieuDatPhong = PDP.maPhieuDatPhong " +
                     "LEFT JOIN HoaDon H ON PDP.maPhieuDatPhong = H.maPhieuDatPhong " +
                     "WHERE H.ngayLap IS NOT NULL AND CAST(H.ngayLap AS DATE) BETWEEN ? AND ? " +
                     "GROUP BY DV.tenDichVu";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fromDate);
            ps.setString(2, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String title = rs.getString("tenDichVu");
                    data.put(title != null ? title : "Dịch vụ khác", rs.getDouble("DoanhThu"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }
}
