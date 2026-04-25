package com.levitim.dao.impl;

import com.levitim.dao.TongQuanDao;
import com.levitim.dto.tongquan.DichVuThongKeDto;
import com.levitim.dto.tongquan.KhachNhanPhongDto;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TongQuanDaoImpl implements TongQuanDao {

    @Override
    public double getTotalRevenueCurrentMonth() {
        String sql = "SELECT SUM(tongTien) FROM HoaDon WHERE MONTH(ngayLap) = MONTH(GETDATE()) AND YEAR(ngayLap) = YEAR(GETDATE())";
        return querySingleDouble(sql);
    }

    @Override
    public double getTotalRevenueByMonthYear(int month, int year) {
        String sql = "SELECT ISNULL(SUM(tongTien), 0) FROM HoaDon WHERE MONTH(ngayLap) = ? AND YEAR(ngayLap) = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, month);
            ps.setInt(2, year);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    @Override
    public int getTotalBookings() {
        String sql = "SELECT COUNT(*) FROM PhieuDatPhong";
        return (int) querySingleDouble(sql);
    }

    @Override
    public double getOccupancyRate() {
        String sql = "SELECT (CAST(SUM(CASE WHEN trangThai <> N'PhongTrong' THEN 1 ELSE 0 END) AS FLOAT) / COUNT(*)) * 100 FROM Phong";
        return querySingleDouble(sql);
    }

    @Override
    public double getFbRevenue() {
        String sql = "SELECT ISNULL(SUM(CTDV.soLuong * DV.donGia), 0) " +
                     "FROM ChiTietDichVu CTDV " +
                     "JOIN DichVu DV ON CTDV.maDichVu = DV.maDichVu";
        return querySingleDouble(sql);
    }

    @Override
    public Map<String, Double> getRevenueByYear(int year) {
        Map<String, Double> data = new LinkedHashMap<>();
        for (int i = 1; i <= 12; i++) {
            data.put(String.format("%02d/%d", i, year), 0.0);
        }

        String sql = "SELECT FORMAT(ngayLap, 'MM/yyyy') as Thang, SUM(tongTien) as DoanhThu " +
                     "FROM HoaDon " +
                     "WHERE YEAR(ngayLap) = ? " +
                     "GROUP BY FORMAT(ngayLap, 'MM/yyyy'), MONTH(ngayLap) " +
                     "ORDER BY MONTH(ngayLap) ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, year);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    data.put(rs.getString("Thang"), rs.getDouble("DoanhThu"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }

    @Override
    public Map<String, Double> getRevenueByMonth(int limitMonths) {
        Map<String, Double> data = new LinkedHashMap<>();
        String sql = "SELECT TOP (?) FORMAT(ngayLap, 'MM/yyyy') as Thang, SUM(tongTien) as DoanhThu " +
                     "FROM HoaDon " +
                     "GROUP BY FORMAT(ngayLap, 'MM/yyyy'), YEAR(ngayLap), MONTH(ngayLap) " +
                     "ORDER BY YEAR(ngayLap) DESC, MONTH(ngayLap) DESC";
                     
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limitMonths);
            try (ResultSet rs = ps.executeQuery()) {
                List<String> keys = new ArrayList<>();
                List<Double> values = new ArrayList<>();
                while (rs.next()) {
                    keys.add(0, rs.getString("Thang"));
                    values.add(0, rs.getDouble("DoanhThu"));
                }
                for(int i = 0; i < keys.size(); i++) {
                    data.put(keys.get(i), values.get(i));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }

    @Override
    public Map<String, Integer> getRoomTypeCapacity() {
        Map<String, Integer> data = new LinkedHashMap<>();
        String sql = "SELECT LP.tenLoaiPhong, COUNT(P.maPhong) as SoLuong " +
                     "FROM Phong P JOIN LoaiPhong LP ON P.loaiPhong = LP.maLoaiPhong " +
                     "GROUP BY LP.tenLoaiPhong";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
             while (rs.next()) {
                 data.put(rs.getString("tenLoaiPhong"), rs.getInt("SoLuong"));
             }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }

    @Override
    public Map<String, Integer> getRoomStatusCounts() {
        Map<String, Integer> data = new LinkedHashMap<>();
        String sql = "SELECT trangThai, COUNT(*) as SoLuong FROM Phong GROUP BY trangThai";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
             while (rs.next()) {
                 data.put(rs.getString("trangThai"), rs.getInt("SoLuong"));
             }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }

    @Override
    public List<KhachNhanPhongDto> getTodayCheckIns() {
        List<KhachNhanPhongDto> list = new ArrayList<>();
        String sql = "SELECT TOP 5 KH.hoTenKH, LP.tenLoaiPhong, PDP.thoiGianNhanDuKien " +
                     "FROM PhieuDatPhong PDP " +
                     "JOIN KhachHang KH ON PDP.khachHangDaiDien = KH.maKH " +
                     "JOIN ChiTietPhieuDatPhong CTPDP ON PDP.maPhieuDatPhong = CTPDP.maPhieuDatPhong " +
                     "JOIN Phong P ON CTPDP.maPhong = P.maPhong " +
                     "JOIN LoaiPhong LP ON P.loaiPhong = LP.maLoaiPhong " +
                     "WHERE CAST(PDP.thoiGianNhanDuKien AS DATE) = CAST(GETDATE() AS DATE) " +
                     "ORDER BY PDP.thoiGianNhanDuKien ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
             SimpleDateFormat sdf = new SimpleDateFormat("HH:mm");
             while (rs.next()) {
                 String time = rs.getTimestamp("thoiGianNhanDuKien") != null ? sdf.format(rs.getTimestamp("thoiGianNhanDuKien")) : "14:00";
                 list.add(new KhachNhanPhongDto(rs.getString("hoTenKH"), rs.getString("tenLoaiPhong"), time));
             }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public int getTodayCheckInCount() {
        String sql = "SELECT COUNT(*) FROM PhieuDatPhong WHERE CAST(thoiGianNhanDuKien AS DATE) = CAST(GETDATE() AS DATE)";
        return (int) querySingleDouble(sql);
    }

    @Override
    public List<DichVuThongKeDto> getTopProducts() {
        List<DichVuThongKeDto> list = new ArrayList<>();
        String sql = "SELECT TOP 5 tenDichVu, donGia FROM DichVu ORDER BY soLuongTonKho DESC"; 
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
             while (rs.next()) {
                 list.add(new DichVuThongKeDto(rs.getString("tenDichVu"), rs.getDouble("donGia")));
             }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private double querySingleDouble(String sql) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getDouble(1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }
}
