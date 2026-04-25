package com.levitim.dao.impl;

import com.levitim.dao.HoaDonDao;
import com.levitim.dto.hoadon.ChiTietHoaDonDto;
import com.levitim.dto.hoadon.DichVuTheoPhongDto;
import com.levitim.dto.hoadon.TienPhongTheoPhongDto;
import com.levitim.dto.hoadon.TongHopHoaDonDto;
import com.levitim.entity.KhuyenMai;
import com.levitim.service.TinhPhiKhachSanService;
import com.levitim.utils.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class HoaDonDaoImpl implements HoaDonDao {

    private TinhPhiKhachSanService feeService = new TinhPhiKhachSanService();

    @Override
    public TongHopHoaDonDto getInvoiceSummary(String maPhieuDatPhong) {
        return getInvoiceSummary(maPhieuDatPhong, null);
    }

    @Override
    public TongHopHoaDonDto getInvoiceSummary(String maPhieuDatPhong, String maKhuyenMaiNhap) {
        TongHopHoaDonDto summary = new TongHopHoaDonDto();
        summary.maDatPhong = maPhieuDatPhong;
        summary.details = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection()) {

            // 1. Tiền phòng (từ ChiTietPhieuDatPhong)
            String sqlRoom =
                "SELECT P.maPhong, P.tenPhong, CTPDP.donGiaDat, PDP.khachHangDaiDien, " +
                "PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien, " +
                "CTPDP.thoiGianNhanPhongThucTe, " +
                "DATEDIFF(DAY, PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien) AS soNgay " +
                "FROM ChiTietPhieuDatPhong CTPDP " +
                "JOIN Phong P ON CTPDP.maPhong = P.maPhong " +
                "JOIN PhieuDatPhong PDP ON PDP.maPhieuDatPhong = CTPDP.maPhieuDatPhong " +
                "WHERE CTPDP.maPhieuDatPhong = ?";
            
            Timestamp expectedCheckout = null;
            double lastRoomUnitPrice = 0;

            try (PreparedStatement ps = conn.prepareStatement(sqlRoom)) {
                ps.setString(1, maPhieuDatPhong);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    int soNgay = Math.max(1, rs.getInt("soNgay"));
                    double donGia = rs.getDouble("donGiaDat");
                    double thanhTien = donGia * soNgay;
                    summary.tienPhong += thanhTien;
                    lastRoomUnitPrice = donGia;

                    Timestamp actualCheckin = rs.getTimestamp("thoiGianNhanPhongThucTe");
                    Timestamp expectedCheckin = rs.getTimestamp("thoiGianNhanDuKien");
                    expectedCheckout = rs.getTimestamp("thoiGianTraDuKien");

                    ChiTietHoaDonDto d = new ChiTietHoaDonDto();
                    d.hangMuc = "TienPhong";
                    d.moTa = "Tiền phòng " + rs.getString("tenPhong") + " x " + soNgay + " đêm";
                    d.soLuong = soNgay;
                    d.donGia = donGia;
                    d.thanhTien = thanhTien;
                    summary.details.add(d);

                    // Tính phụ thu nhận phòng sớm theo từng phòng dựa trên giờ nhận thực tế.
                    if (expectedCheckin != null && actualCheckin != null) {
                        double earlyFee = feeService.calculateSurcharge(
                                expectedCheckin.toLocalDateTime(),
                                actualCheckin.toLocalDateTime(),
                                donGia,
                                false
                        );
                        if (earlyFee > 0) {
                            summary.tienPhuThu += earlyFee;
                            ChiTietHoaDonDto surcharge = new ChiTietHoaDonDto();
                            surcharge.hangMuc = "TienPhuThu";
                            surcharge.moTa = "Phụ thu nhận phòng sớm (" + rs.getString("tenPhong") + ")";
                            surcharge.soLuong = 1;
                            surcharge.donGia = earlyFee;
                            surcharge.thanhTien = earlyFee;
                            summary.details.add(surcharge);
                        }
                    }
                }
            }
            
            if (expectedCheckout != null) {
                double lateFee = feeService.calculateSurcharge(expectedCheckout.toLocalDateTime(), LocalDateTime.now(), lastRoomUnitPrice, true);
                if (lateFee > 0) {
                    summary.tienPhuThu += lateFee;
                    ChiTietHoaDonDto d = new ChiTietHoaDonDto();
                    d.hangMuc = "TienPhuThu";
                    d.moTa = "Phụ thu trả phòng muộn";
                    d.soLuong = 1;
                    d.donGia = lateFee;
                    d.thanhTien = lateFee;
                    summary.details.add(d);
                }
            }

            // 3. Tiền dịch vụ (từ ChiTietDichVu)
            String sqlSvc =
                "SELECT DVU.tenDichVu, DVU.donGia, CTDV.soLuong, " +
                "(DVU.donGia * CTDV.soLuong) AS thanhTien " +
                "FROM ChiTietDichVu CTDV " +
                "JOIN DichVu DVU ON CTDV.maDichVu = DVU.maDichVu " +
                "JOIN ChiTietPhieuDatPhong CTPDP ON CTDV.maChiTietPhieuDatPhong = CTPDP.maChiTietPhieuDatPhong " +
                "WHERE CTPDP.maPhieuDatPhong = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlSvc)) {
                ps.setString(1, maPhieuDatPhong);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    double thanhTien = rs.getDouble("thanhTien");
                    summary.tienDichVu += thanhTien;

                    ChiTietHoaDonDto d = new ChiTietHoaDonDto();
                    d.hangMuc = "TienDichVu";
                    d.moTa = rs.getString("tenDichVu");
                    d.soLuong = rs.getInt("soLuong");
                    d.donGia = rs.getDouble("donGia");
                    d.thanhTien = thanhTien;
                    summary.details.add(d);
                }
            }

            // 4. Áp dụng Khuyến mãi
            String sqlKM;
            boolean isManualPromo = maKhuyenMaiNhap != null && !maKhuyenMaiNhap.isBlank();
            if (isManualPromo) {
                sqlKM = "SELECT TOP 1 * FROM KhuyenMai WHERE maKhuyenMai = ? AND ngayApDung <= GETDATE() AND ngayKetThuc >= GETDATE() AND trangThaiPhatHanh = 1";
            } else {
                sqlKM = "SELECT TOP 1 * FROM KhuyenMai WHERE ngayApDung <= GETDATE() AND ngayKetThuc >= GETDATE() AND trangThaiPhatHanh = 1 ORDER BY phanTramGiamGia DESC";
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlKM)) {
                if (isManualPromo) {
                    ps.setString(1, maKhuyenMaiNhap.trim());
                }
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    KhuyenMai km = new KhuyenMai();
                    km.setMaKhuyenMai(rs.getString("maKhuyenMai"));
                    km.setPhanTramGiamGia(rs.getDouble("phanTramGiamGia"));
                    
                    summary.maKhuyenMai = km.getMaKhuyenMai();
                    double subTotal = summary.tienPhong + summary.tienDichVu + summary.tienPhuThu;
                    summary.tienKhuyenMai = feeService.calculateDiscount(subTotal, km);
                    
                    if (summary.tienKhuyenMai > 0) {
                        ChiTietHoaDonDto d = new ChiTietHoaDonDto();
                        d.hangMuc = "TienKhuyenMai";
                        d.moTa = "Khuyến mãi: " + rs.getString("tenKhuyenMai") + " (-" + (km.getPhanTramGiamGia() > 1 ? (int)km.getPhanTramGiamGia() : (int)(km.getPhanTramGiamGia() * 100)) + "%)";
                        d.soLuong = 1;
                        d.donGia = -summary.tienKhuyenMai;
                        d.thanhTien = -summary.tienKhuyenMai;
                        summary.details.add(d);
                    }
                }
            }

            // 5. Tiền cọc (PhieuThu)
            String sqlDeposit =
                "SELECT ISNULL(SUM(PT.soTienCoc), 0) AS tongCoc FROM PhieuThu PT " +
                "WHERE PT.maChiTietPDP IN (SELECT maChiTietPhieuDatPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ?)";
            try (PreparedStatement ps = conn.prepareStatement(sqlDeposit)) {
                ps.setString(1, maPhieuDatPhong);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    summary.tienCoc = rs.getDouble("tongCoc");
                    if (summary.tienCoc > 0) {
                        ChiTietHoaDonDto d = new ChiTietHoaDonDto();
                        d.hangMuc = "TienCoc";
                        d.moTa = "Tiền cọc đã thanh toán (trừ)";
                        d.soLuong = 1;
                        d.donGia = -summary.tienCoc;
                        d.thanhTien = -summary.tienCoc;
                        summary.details.add(d);
                    }
                }
            }

            summary.tongPhaiThanhToan = summary.tienPhong + summary.tienDichVu + summary.tienPhuThu - summary.tienKhuyenMai - summary.tienCoc;
            if (summary.tongPhaiThanhToan < 0) summary.tongPhaiThanhToan = 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return summary;
    }

    @Override
    public boolean saveFinalInvoice(String maPhieuDatPhong, String hinhThucThanhToan,
                                    String maChiTietCaLam, double totalAmountCashed) {
        return saveFinalInvoice(maPhieuDatPhong, hinhThucThanhToan, maChiTietCaLam, totalAmountCashed, null);
    }

    @Override
    public boolean saveFinalInvoice(String maPhieuDatPhong, String hinhThucThanhToan,
                                    String maChiTietCaLam, double totalAmountCashed, String maKhuyenMaiNhap) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            // Nghiệp vụ: không lập hóa đơn ở bước thu cọc (trạng thái đặt chỗ/chờ nhận phòng).
            // Hóa đơn cuối chỉ được phép tạo khi booking đã đi vào lưu trú và đang làm thủ tục trả phòng.
            if (!isEligibleForFinalInvoice(conn, maPhieuDatPhong)) {
                conn.rollback();
                return false;
            }

            String maHoaDon = "HD" + System.currentTimeMillis();
            TongHopHoaDonDto summary = getInvoiceSummary(maPhieuDatPhong, maKhuyenMaiNhap);

            String sqlHD =
                "INSERT INTO HoaDon (maHoaDon, ngayLap, maChiTietCaLam, maPhieuDatPhong, maChiTietPDP, " +
                "ngayThanhToan, maKhuyenMai, tienPhuThu, phuongThucThanhToan, tongTien) " +
                "VALUES (?, GETDATE(), ?, ?, (SELECT TOP 1 maChiTietPhieuDatPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ? ORDER BY maChiTietPhieuDatPhong), GETDATE(), ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sqlHD)) {
                ps.setString(1, maHoaDon);
                ps.setString(2, maChiTietCaLam);
                ps.setString(3, maPhieuDatPhong);
                ps.setString(4, maPhieuDatPhong);
                if (summary.maKhuyenMai != null) ps.setString(5, summary.maKhuyenMai);
                else ps.setNull(5, Types.VARCHAR);
                ps.setDouble(6, summary.tienPhuThu);
                ps.setString(7, hinhThucThanhToan);
                ps.setDouble(8, totalAmountCashed);
                ps.executeUpdate();
            }

            String sqlCT =
                "INSERT INTO ChiTietHoaDon (maChiTietHoaDon, maHoaDon, hangMuc, moTa, donGia, soLuong, tienThueVAT, thanhTien) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            int idx = 1;
            for (ChiTietHoaDonDto d : summary.details) {
                String persistedHangMuc = normalizePersistedHangMuc(d.hangMuc);
                if (persistedHangMuc == null) {
                    // ChiTietHoaDon chỉ lưu 3 nhóm theo schema hiện tại.
                    continue;
                }
                try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
                    double thueVAT = "TienPhong".equals(persistedHangMuc) || "TienDichVu".equals(persistedHangMuc)
                        ? Math.max(0, d.thanhTien) * 0.1
                        : 0;
                    ps.setString(1, "CTHD" + System.currentTimeMillis() + "" + idx++);
                    ps.setString(2, maHoaDon);
                    ps.setString(3, persistedHangMuc);
                    ps.setString(4, d.moTa);
                    ps.setDouble(5, Math.abs(d.donGia));
                    ps.setInt(6, d.soLuong);
                    ps.setDouble(7, thueVAT);
                    ps.setDouble(8, d.thanhTien); // keep positive/negative logic
                    ps.executeUpdate();
                }
            }

            String sqlCheckout =
                "UPDATE PhieuDatPhong SET trangThai = N'HoanTatTraPhong' " +
                "WHERE maPhieuDatPhong = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlCheckout)) {
                ps.setString(1, maPhieuDatPhong);
                ps.executeUpdate();
            }

            String sqlFreeRoom =
                "UPDATE Phong SET trangThai = N'PhongDangDon' " +
                "WHERE maPhong IN (SELECT maPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ?)";
            String sqlCheckoutDetail =
                "UPDATE ChiTietPhieuDatPhong SET thoiGianTraPhongThucTe = GETDATE(), trangThaiCTPDP = N'DaTraPhong' " +
                "WHERE maPhieuDatPhong = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlCheckoutDetail)) {
                ps.setString(1, maPhieuDatPhong);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlFreeRoom)) {
                ps.setString(1, maPhieuDatPhong);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
        } finally {
            try { if (conn != null) { conn.setAutoCommit(true); conn.close(); } } catch (SQLException e) { e.printStackTrace(); }
        }
        return false;
    }

    private boolean isEligibleForFinalInvoice(Connection conn, String maPhieuDatPhong) throws SQLException {
        String sql =
            "SELECT COUNT(*) AS soPhongDangLuuTru " +
            "FROM ChiTietPhieuDatPhong " +
            "WHERE maPhieuDatPhong = ? AND trangThaiCTPDP IN (N'DangLuuTru', N'DaNhanPhong')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuDatPhong);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("soPhongDangLuuTru") > 0;
                }
            }
        }
        return false;
    }

    @Override
    public java.util.List<com.levitim.dto.hoadon.TraCuuHoaDonDto> searchHoaDon(String keyword, String fromDate, String toDate) {
        System.out.println("DEBUG: searchHoaDon called with keyword=" + keyword + ", from=" + fromDate + ", to=" + toDate);
        java.util.List<com.levitim.dto.hoadon.TraCuuHoaDonDto> list = new java.util.ArrayList<>();
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT H.maHoaDon, KH.hoTenKH, KH.soDienThoai, H.ngayLap, H.tongTien, H.phuongThucThanhToan, NV.hoTenNhanVien AS NguoiLap ");
        sql.append("FROM HoaDon H ");
        sql.append("LEFT JOIN PhieuDatPhong PDP ON H.maPhieuDatPhong = PDP.maPhieuDatPhong ");
        sql.append("LEFT JOIN KhachHang KH ON PDP.khachHangDaiDien = KH.maKH ");
        sql.append("LEFT JOIN ChiTietCaLam C ON H.maChiTietCaLam = C.maChiTietCaLam ");
        sql.append("LEFT JOIN NhanVien NV ON C.maNhanVien = NV.maNhanVien ");
        sql.append("WHERE 1=1 ");

        if (keyword != null && !keyword.isEmpty()) {
            sql.append("AND (H.maHoaDon LIKE ? OR KH.hoTenKH LIKE ? OR KH.soDienThoai LIKE ?) ");
        }
        if (fromDate != null && !fromDate.isEmpty()) {
            sql.append("AND CAST(H.ngayLap AS DATE) >= ? ");
        }
        if (toDate != null && !toDate.isEmpty()) {
            sql.append("AND CAST(H.ngayLap AS DATE) <= ? ");
        }
        sql.append("ORDER BY H.ngayLap DESC");

        try (java.sql.Connection conn = com.levitim.utils.DBConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int paramIndex = 1;
            if (keyword != null && !keyword.isEmpty()) {
                String kw = "%" + keyword + "%";
                ps.setString(paramIndex++, kw);
                ps.setString(paramIndex++, kw);
                ps.setString(paramIndex++, kw);
            }
            if (fromDate != null && !fromDate.isEmpty()) {
                ps.setString(paramIndex++, fromDate);
            }
            if (toDate != null && !toDate.isEmpty()) {
                ps.setString(paramIndex++, toDate);
            }

            try (java.sql.ResultSet rs = ps.executeQuery()) {
                int count = 0;
                while (rs.next()) {
                    count++;
                    list.add(new com.levitim.dto.hoadon.TraCuuHoaDonDto(
                            rs.getString("maHoaDon"),
                            rs.getString("hoTenKH"),
                            rs.getString("soDienThoai"),
                            rs.getTimestamp("ngayLap"),
                            rs.getDouble("tongTien"),
                            rs.getString("phuongThucThanhToan"),
                            rs.getString("NguoiLap")
                    ));
                }
                System.out.println("DEBUG: searchHoaDon returned " + count + " records");
            }
        } catch (java.sql.SQLException e) {
            e.printStackTrace();
            System.err.println("DEBUG: SQLException in searchHoaDon: " + e.getMessage());
        }
        return list;
    }

    @Override
    public List<DichVuTheoPhongDto> getDichVuTheoPhong(String maPhieuDatPhong) {
        List<DichVuTheoPhongDto> list = new ArrayList<>();
        String sql =
            "SELECT CTPDP.maPhong, DV.tenDichVu, CTDV.soLuong, DV.donGia, " +
            "(CTDV.soLuong * DV.donGia) AS thanhTien, CTDV.thoiDiemSuDung " +
            "FROM ChiTietDichVu CTDV " +
            "JOIN ChiTietPhieuDatPhong CTPDP ON CTDV.maChiTietPhieuDatPhong = CTPDP.maChiTietPhieuDatPhong " +
            "JOIN DichVu DV ON CTDV.maDichVu = DV.maDichVu " +
            "WHERE CTPDP.maPhieuDatPhong = ? " +
            "ORDER BY CTPDP.maPhong, CTDV.thoiDiemSuDung";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuDatPhong);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DichVuTheoPhongDto d = new DichVuTheoPhongDto();
                    d.maPhong = rs.getString("maPhong");
                    d.tenDichVu = rs.getString("tenDichVu");
                    d.soLuong = rs.getInt("soLuong");
                    d.donGia = rs.getDouble("donGia");
                    d.thanhTien = rs.getDouble("thanhTien");
                    Timestamp ts = rs.getTimestamp("thoiDiemSuDung");
                    d.thoiDiemSuDung = ts != null ? ts.toLocalDateTime() : null;
                    list.add(d);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<TienPhongTheoPhongDto> getTienPhongTheoPhong(String maPhieuDatPhong) {
        List<TienPhongTheoPhongDto> list = new ArrayList<>();
        String sql =
            "SELECT CTPDP.maPhong, CTPDP.donGiaDat, CTPDP.trangThaiCTPDP, " +
            "PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien, CTPDP.thoiGianNhanPhongThucTe, CTPDP.thoiGianTraPhongThucTe, " +
            "DATEDIFF(DAY, " +
            "COALESCE(CTPDP.thoiGianNhanPhongThucTe, PDP.thoiGianNhanDuKien), " +
            "COALESCE(CTPDP.thoiGianTraPhongThucTe, PDP.thoiGianTraDuKien)) AS soDem, " +
            "DATEDIFF(HOUR, " +
            "COALESCE(CTPDP.thoiGianNhanPhongThucTe, PDP.thoiGianNhanDuKien), " +
            "COALESCE(CTPDP.thoiGianTraPhongThucTe, PDP.thoiGianTraDuKien)) AS soGio " +
            "FROM ChiTietPhieuDatPhong CTPDP " +
            "JOIN PhieuDatPhong PDP ON CTPDP.maPhieuDatPhong = PDP.maPhieuDatPhong " +
            "WHERE CTPDP.maPhieuDatPhong = ? " +
            "ORDER BY CTPDP.maPhong";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuDatPhong);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int soDem = rs.getInt("soDem");
                    int soGio = rs.getInt("soGio");
                    double donGia = rs.getDouble("donGiaDat");

                    TienPhongTheoPhongDto d = new TienPhongTheoPhongDto();
                    d.maPhong = rs.getString("maPhong");
                    d.donGia = donGia;
                    String trangThai = rs.getString("trangThaiCTPDP");

                    if ("DaHuy".equalsIgnoreCase(trangThai)) {
                        d.loaiTinh = "Đêm";
                        d.soLuong = 0;
                        d.thanhTien = 0;
                        d.thoiGianSuDungText = "0 đêm";
                        d.trangThaiTinhTien = "Hủy phòng - không tính";
                    } else if (soDem >= 1) {
                        d.loaiTinh = "Đêm";
                        d.soLuong = Math.max(1, soDem);
                        d.thanhTien = d.donGia * d.soLuong;
                        d.thoiGianSuDungText = d.soLuong + " đêm";
                        d.trangThaiTinhTien = "Tính đủ";
                    } else {
                        d.loaiTinh = "Giờ";
                        d.soLuong = Math.max(1, soGio);
                        d.thanhTien = d.donGia * d.soLuong;
                        d.thoiGianSuDungText = d.soLuong + " giờ";
                        d.trangThaiTinhTien = "Tính giờ";
                    }
                    Timestamp expectedOut = rs.getTimestamp("thoiGianTraDuKien");
                    Timestamp actualOut = rs.getTimestamp("thoiGianTraPhongThucTe");
                    if (actualOut != null && expectedOut != null && actualOut.before(expectedOut) && !"DaHuy".equalsIgnoreCase(trangThai)) {
                        d.trangThaiTinhTien = "Trả sớm - tính thực tế";
                    }
                    list.add(d);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private String normalizePersistedHangMuc(String hangMuc) {
        if ("TienPhong".equals(hangMuc) || "TienDichVu".equals(hangMuc) || "TienCoc".equals(hangMuc)) {
            return hangMuc;
        }
        return null;
    }

    @Override
    public boolean saveNoShowInvoice(String maPhieuDatPhong, String maPhong, String maChiTietCaLam, boolean allRooms) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String maHoaDon = "HDNS" + System.currentTimeMillis();
            double tongCoc = 0;
            String sqlCoc;
            if (allRooms) {
                sqlCoc = "SELECT ISNULL(SUM(PT.soTienCoc),0) AS tongCoc " +
                        "FROM PhieuThu PT WHERE PT.maChiTietPDP IN (" +
                        "SELECT maChiTietPhieuDatPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ?)";
            } else {
                sqlCoc = "SELECT ISNULL(SUM(PT.soTienCoc),0) AS tongCoc " +
                        "FROM PhieuThu PT WHERE PT.maChiTietPDP = (" +
                        "SELECT TOP 1 maChiTietPhieuDatPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ? AND maPhong = ?)";
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlCoc)) {
                ps.setString(1, maPhieuDatPhong);
                if (!allRooms) {
                    ps.setString(2, maPhong);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) tongCoc = rs.getDouble("tongCoc");
                }
            }
            if (tongCoc <= 0) {
                conn.rollback();
                return false;
            }

            String sqlHD = "INSERT INTO HoaDon (maHoaDon, ngayLap, maChiTietCaLam, maPhieuDatPhong, maChiTietPDP, ngayThanhToan, tienPhuThu, phuongThucThanhToan, ghiChu, tongTien) " +
                    "VALUES (?, GETDATE(), ?, ?, (SELECT TOP 1 maChiTietPhieuDatPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ? ORDER BY maChiTietPhieuDatPhong), GETDATE(), 0, N'TienMat', ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sqlHD)) {
                ps.setString(1, maHoaDon);
                ps.setString(2, maChiTietCaLam);
                ps.setString(3, maPhieuDatPhong);
                ps.setString(4, maPhieuDatPhong);
                ps.setString(5, allRooms
                        ? "Doanh thu cọc do khách vắng mặt (toàn bộ phòng)."
                        : "Doanh thu cọc do khách vắng mặt (phòng " + maPhong + ").");
                ps.setDouble(6, tongCoc);
                ps.executeUpdate();
            }

            String sqlCT = "INSERT INTO ChiTietHoaDon (maChiTietHoaDon, maHoaDon, hangMuc, moTa, donGia, soLuong, tienThueVAT, thanhTien) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
                ps.setString(1, "CTHD" + System.currentTimeMillis());
                ps.setString(2, maHoaDon);
                ps.setString(3, "TienCoc");
                ps.setString(4, allRooms ? "Giữ cọc no-show toàn bộ phòng" : "Giữ cọc no-show phòng " + maPhong);
                ps.setDouble(5, tongCoc);
                ps.setInt(6, 1);
                ps.setDouble(7, 0);
                ps.setDouble(8, tongCoc);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
        } finally {
            try { if (conn != null) { conn.setAutoCommit(true); conn.close(); } } catch (SQLException e) { e.printStackTrace(); }
        }
        return false;
    }
}
