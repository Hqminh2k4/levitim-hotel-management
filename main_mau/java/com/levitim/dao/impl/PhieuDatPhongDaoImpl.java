package com.levitim.dao.impl;

import com.levitim.dao.PhieuDatPhongDao;
import com.levitim.entity.ChiTietPhieuDatPhong;
import com.levitim.entity.PhieuDatPhong;
import com.levitim.entity.PhieuThu;
import com.levitim.entity.TaiKhoan;
import com.levitim.utils.DBConnection;
import com.levitim.mapper.PhieuDatPhongMapper;
import com.levitim.utils.SessionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.Duration;

public class PhieuDatPhongDaoImpl implements PhieuDatPhongDao {

    @Override
    public boolean saveBooking(PhieuDatPhong phieuDatPhong, ChiTietPhieuDatPhong chiTietPhieuDatPhong, double tienCoc) {
        Connection conn = null;
        try {
            if (phieuDatPhong == null || chiTietPhieuDatPhong == null) {
                return false;
            }
            if (phieuDatPhong.getMaPhieuDatPhong() == null || phieuDatPhong.getMaPhieuDatPhong().isBlank()) {
                phieuDatPhong.setMaPhieuDatPhong(generateCode("PDP"));
            }
            if (phieuDatPhong.getNgayDat() == null) {
                phieuDatPhong.setNgayDat(LocalDateTime.now());
            }
            if (chiTietPhieuDatPhong.getMaChiTietPhieuDatPhong() == null || chiTietPhieuDatPhong.getMaChiTietPhieuDatPhong().isBlank()) {
                chiTietPhieuDatPhong.setMaChiTietPhieuDatPhong(generateCode("CTP"));
            }
            if (chiTietPhieuDatPhong.getMaPhieuDatPhong() == null || chiTietPhieuDatPhong.getMaPhieuDatPhong().isBlank()) {
                chiTietPhieuDatPhong.setMaPhieuDatPhong(phieuDatPhong.getMaPhieuDatPhong());
            }

            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String loaiKhach = (phieuDatPhong.getLoaiKH() == null || phieuDatPhong.getLoaiKH().isBlank())
                    ? "DATTRUOC"
                    : phieuDatPhong.getLoaiKH();
            String sql1 = "INSERT INTO PhieuDatPhong (maPhieuDatPhong, ngayDat, thoiGianNhanDuKien, thoiGianTraDuKien, khachHangDaiDien, soNguoi, ghiChu, loaiKH, trangThai) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps1 = conn.prepareStatement(sql1)) {
                ps1.setString(1, phieuDatPhong.getMaPhieuDatPhong());
                ps1.setTimestamp(2, Timestamp.valueOf(phieuDatPhong.getNgayDat()));
                ps1.setTimestamp(3, Timestamp.valueOf(phieuDatPhong.getThoiGianNhanDuKien()));
                ps1.setTimestamp(4, Timestamp.valueOf(phieuDatPhong.getThoiGianTraDuKien()));
                ps1.setString(5, phieuDatPhong.getKhachHangDaiDien());
                ps1.setInt(6, Math.max(1, phieuDatPhong.getSoNguoi()));
                ps1.setString(7, phieuDatPhong.getGhiChu());
                ps1.setString(8, loaiKhach);
                ps1.setString(9, "ChoNhanPhong");
                ps1.executeUpdate();
            }

            String sql2 = "INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong, maPhieuDatPhong, maPhong, maKhachHang, donGiaDat, trangThaiCTPDP) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps2 = conn.prepareStatement(sql2)) {
                ps2.setString(1, chiTietPhieuDatPhong.getMaChiTietPhieuDatPhong());
                ps2.setString(2, chiTietPhieuDatPhong.getMaPhieuDatPhong());
                ps2.setString(3, chiTietPhieuDatPhong.getMaPhong());
                ps2.setString(4, phieuDatPhong.getKhachHangDaiDien());
                ps2.setDouble(5, chiTietPhieuDatPhong.getDonGiaDat());
                ps2.setString(6, "ChoNhanPhong");
                ps2.executeUpdate();
            }

            String sql3 = "UPDATE Phong SET trangThai = N'PhongDaDat' WHERE maPhong = ?";
            try (PreparedStatement ps3 = conn.prepareStatement(sql3)) {
                ps3.setString(1, chiTietPhieuDatPhong.getMaPhong());
                ps3.executeUpdate();
            }

            if (tienCoc > 0) {
                PhieuThu phieuThu = new PhieuThu();
                phieuThu.setMaPhieuThu(generateCode("PTH"));
                phieuThu.setMaNhanVienLap(resolveCurrentMaNhanVien());
                phieuThu.setMaChiTietPDP(chiTietPhieuDatPhong.getMaChiTietPhieuDatPhong());
                phieuThu.setSoTienCoc(tienCoc);
                phieuThu.setNgayThanhToan(LocalDateTime.now());
                phieuThu.setPhuongThucThanhToan("ChuyenKhoan");
                phieuThu.setGhiChu("Tiền cọc đặt phòng");

                String sql4 = "INSERT INTO PhieuThu (maPhieuThu, maNhanVienLap, maChiTietPDP, soTienCoc, ngayThanhToan, phuongThucThanhToan, ghiChu) VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps4 = conn.prepareStatement(sql4)) {
                    ps4.setString(1, phieuThu.getMaPhieuThu());
                    ps4.setString(2, phieuThu.getMaNhanVienLap());
                    ps4.setString(3, phieuThu.getMaChiTietPDP());
                    ps4.setDouble(4, phieuThu.getSoTienCoc());
                    ps4.setTimestamp(5, Timestamp.valueOf(phieuThu.getNgayThanhToan()));
                    ps4.setString(6, phieuThu.getPhuongThucThanhToan());
                    ps4.setString(7, phieuThu.getGhiChu());
                    ps4.executeUpdate();
                }
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    @Override
    public boolean checkIn(String maPhieuDatPhong, String maPhong, String maKhachHang) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String maKhachDaiDien = null;
            String maChiTietPDP = null;
            String sqlFind = "SELECT PDP.khachHangDaiDien, CTPDP.maChiTietPhieuDatPhong " +
                    "FROM PhieuDatPhong PDP JOIN ChiTietPhieuDatPhong CTPDP ON PDP.maPhieuDatPhong = CTPDP.maPhieuDatPhong " +
                    "WHERE PDP.maPhieuDatPhong = ? AND CTPDP.maPhong = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlFind)) {
                ps.setString(1, maPhieuDatPhong);
                ps.setString(2, maPhong);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        maKhachDaiDien = rs.getString("khachHangDaiDien");
                        maChiTietPDP = rs.getString("maChiTietPhieuDatPhong");
                    }
                }
            }
            if (maChiTietPDP == null) {
                conn.rollback();
                return false;
            }

            String sql1 = "UPDATE PhieuDatPhong SET trangThai = N'HoanTatNhanPhong' WHERE maPhieuDatPhong = ?";
            try (PreparedStatement ps1 = conn.prepareStatement(sql1)) {
                ps1.setString(1, maPhieuDatPhong);
                ps1.executeUpdate();
            }

            String maKhachSuDung = (maKhachHang != null && !maKhachHang.isBlank()) ? maKhachHang : maKhachDaiDien;

            String sql2 = "UPDATE ChiTietPhieuDatPhong SET maKhachHang = ?, thoiGianNhanPhongThucTe = GETDATE(), trangThaiCTPDP = N'DangLuuTru' WHERE maPhieuDatPhong = ? AND maPhong = ?";
            try (PreparedStatement ps2 = conn.prepareStatement(sql2)) {
                ps2.setString(1, maKhachSuDung);
                ps2.setString(2, maPhieuDatPhong);
                ps2.setString(3, maPhong);
                ps2.executeUpdate();
            }

            // Mỗi phòng check-in phải có hồ sơ phiếu thu riêng.
            String sqlCount = "SELECT COUNT(*) AS total FROM PhieuThu WHERE maChiTietPDP = ?";
            int receiptCount = 0;
            try (PreparedStatement ps = conn.prepareStatement(sqlCount)) {
                ps.setString(1, maChiTietPDP);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) receiptCount = rs.getInt("total");
                }
            }
            if (receiptCount == 0) {
                String sqlCreateReceipt = "INSERT INTO PhieuThu (maPhieuThu, maNhanVienLap, maChiTietPDP, soTienCoc, ngayThanhToan, phuongThucThanhToan, ghiChu) " +
                        "VALUES (?, ?, ?, ?, GETDATE(), ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlCreateReceipt)) {
                    ps.setString(1, generateCode("PTH"));
                    ps.setString(2, resolveCurrentMaNhanVien());
                    ps.setString(3, maChiTietPDP);
                    ps.setDouble(4, 0);
                    ps.setString(5, "TienMat");
                    ps.setString(6, "Tạo tự động khi check-in cho phòng " + maPhong);
                    ps.executeUpdate();
                }
            }

            String sql3 = "UPDATE Phong SET trangThai = N'PhongDangSuDung' WHERE maPhong = ?";
            try (PreparedStatement ps3 = conn.prepareStatement(sql3)) {
                ps3.setString(1, maPhong);
                ps3.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    @Override
    public boolean cancelPendingRoom(String maPhieuDatPhong, String maPhong, String maChiTietCaLam, String maNhanVien) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String maChiTietPDP = null;
            Timestamp thoiGianNhanDuKien = null;
            String sqlFind = "SELECT TOP 1 CTPDP.maChiTietPhieuDatPhong, PDP.thoiGianNhanDuKien " +
                    "FROM ChiTietPhieuDatPhong CTPDP " +
                    "JOIN PhieuDatPhong PDP ON PDP.maPhieuDatPhong = CTPDP.maPhieuDatPhong " +
                    "WHERE CTPDP.maPhieuDatPhong = ? AND CTPDP.maPhong = ? AND CTPDP.trangThaiCTPDP = N'ChoNhanPhong'";
            try (PreparedStatement ps = conn.prepareStatement(sqlFind)) {
                ps.setString(1, maPhieuDatPhong);
                ps.setString(2, maPhong);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        maChiTietPDP = rs.getString("maChiTietPhieuDatPhong");
                        thoiGianNhanDuKien = rs.getTimestamp("thoiGianNhanDuKien");
                    }
                }
            }
            if (maChiTietPDP == null || thoiGianNhanDuKien == null) {
                conn.rollback();
                return false;
            }

            double tongCoc = 0;
            int soPhieuThuChiTiet = 0;
            String sqlDeposit = "SELECT ISNULL(SUM(soTienCoc),0) AS tongCoc, COUNT(*) AS soPhieu FROM PhieuThu WHERE maChiTietPDP = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlDeposit)) {
                ps.setString(1, maChiTietPDP);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        tongCoc = rs.getDouble("tongCoc");
                        soPhieuThuChiTiet = rs.getInt("soPhieu");
                    }
                }
            }

            // Fallback cho case cọc chỉ nằm ở phòng đầu tiên: phân bổ cọc về phòng đang hủy để tạo đủ chứng từ hoàn.
            if (tongCoc <= 0) {
                double tongCocBooking = 0;
                int soPhongConHieuLuc = 0;
                String sqlTongCocBooking = "SELECT ISNULL(SUM(PT.soTienCoc),0) AS tongCocBooking " +
                        "FROM PhieuThu PT WHERE PT.maChiTietPDP IN (" +
                        "SELECT maChiTietPhieuDatPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlTongCocBooking)) {
                    ps.setString(1, maPhieuDatPhong);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) tongCocBooking = rs.getDouble("tongCocBooking");
                    }
                }

                String sqlCountRooms = "SELECT COUNT(*) AS soPhong FROM ChiTietPhieuDatPhong " +
                        "WHERE maPhieuDatPhong = ? AND trangThaiCTPDP IN (N'ChoNhanPhong', N'DaNhanPhong', N'DangLuuTru')";
                try (PreparedStatement ps = conn.prepareStatement(sqlCountRooms)) {
                    ps.setString(1, maPhieuDatPhong);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) soPhongConHieuLuc = rs.getInt("soPhong");
                    }
                }

                if (tongCocBooking > 0 && soPhongConHieuLuc > 0) {
                    tongCoc = tongCocBooking / soPhongConHieuLuc;
                    String sqlCreateAllocatedReceipt = "INSERT INTO PhieuThu (maPhieuThu, maNhanVienLap, maChiTietPDP, soTienCoc, ngayThanhToan, phuongThucThanhToan, ghiChu) " +
                            "VALUES (?, ?, ?, ?, GETDATE(), N'TienMat', ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sqlCreateAllocatedReceipt)) {
                        ps.setString(1, generateCode("PTH"));
                        ps.setString(2, (maNhanVien != null && !maNhanVien.isBlank()) ? maNhanVien : resolveCurrentMaNhanVien());
                        ps.setString(3, maChiTietPDP);
                        ps.setDouble(4, tongCoc);
                        ps.setString(5, "Tự động phân bổ cọc để xử lý hủy phòng " + maPhong);
                        ps.executeUpdate();
                    }
                    soPhieuThuChiTiet = 1;
                }
            }

            long gioConLai = Duration.between(LocalDateTime.now(), thoiGianNhanDuKien.toLocalDateTime()).toHours();
            double tyLeHoan;
            String lyDo;
            if (gioConLai >= 72) {
                tyLeHoan = 1.0;
                lyDo = "Hủy trước 72 giờ: hoàn 100% tiền cọc";
            } else if (gioConLai >= 48) {
                tyLeHoan = 0.5;
                lyDo = "Hủy từ 48 giờ đến dưới 72 giờ: hoàn 50% tiền cọc";
            } else {
                tyLeHoan = 0.0;
                lyDo = "Hủy dưới 48 giờ: không hoàn tiền cọc";
            }

            double soTienHoan = tongCoc * tyLeHoan;
            double soTienGiuLai = tongCoc - soTienHoan;

            String sqlUpdateCT = "UPDATE ChiTietPhieuDatPhong SET trangThaiCTPDP = N'DaHuy', thoiGianTraPhongThucTe = GETDATE() " +
                    "WHERE maChiTietPhieuDatPhong = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlUpdateCT)) {
                ps.setString(1, maChiTietPDP);
                ps.executeUpdate();
            }

            String sqlUpdateRoom = "UPDATE Phong SET trangThai = N'PhongTrong' WHERE maPhong = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlUpdateRoom)) {
                ps.setString(1, maPhong);
                ps.executeUpdate();
            }

            String sqlRemain = "SELECT COUNT(*) AS conLai FROM ChiTietPhieuDatPhong " +
                    "WHERE maPhieuDatPhong = ? AND trangThaiCTPDP IN (N'ChoNhanPhong', N'DaNhanPhong', N'DangLuuTru')";
            int conLai = 0;
            try (PreparedStatement ps = conn.prepareStatement(sqlRemain)) {
                ps.setString(1, maPhieuDatPhong);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) conLai = rs.getInt("conLai");
                }
            }
            if (conLai == 0) {
                String sqlUpdatePDP = "UPDATE PhieuDatPhong SET trangThai = N'DaHuy' WHERE maPhieuDatPhong = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlUpdatePDP)) {
                    ps.setString(1, maPhieuDatPhong);
                    ps.executeUpdate();
                }
            }

            if (soTienHoan > 0) {
                String sqlPhieuThu = "SELECT maPhieuThu, soTienCoc FROM PhieuThu WHERE maChiTietPDP = ?";
                boolean daTaoPhieuHoan = false;
                try (PreparedStatement ps = conn.prepareStatement(sqlPhieuThu)) {
                    ps.setString(1, maChiTietPDP);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            double cocPhieuThu = rs.getDouble("soTienCoc");
                            double hoanTheoPhieu = cocPhieuThu * tyLeHoan;
                            if (hoanTheoPhieu <= 0) continue;

                            String sqlPHT = "INSERT INTO PhieuHoanTien (maPhieuHoanTien, maNhanVien, maPhieuThu, soTienHoan, ngayHoan, phuongThucHoan, ghiChu) " +
                                    "VALUES (?, ?, ?, ?, GETDATE(), N'TienMat', ?)";
                            try (PreparedStatement pht = conn.prepareStatement(sqlPHT)) {
                                pht.setString(1, generateCode("PHT"));
                                pht.setString(2, maNhanVien);
                                pht.setString(3, rs.getString("maPhieuThu"));
                                pht.setDouble(4, hoanTheoPhieu);
                                pht.setString(5, "Hoàn cọc khi hủy phòng " + maPhong + " - " + lyDo);
                                pht.executeUpdate();
                                daTaoPhieuHoan = true;
                            }
                        }
                    }
                }

                // Fallback cuối cùng: nếu vẫn chưa có phiếu hoàn (do lệch dữ liệu cũ), neo vào 1 phiếu thu bất kỳ trong booking.
                if (!daTaoPhieuHoan && soPhieuThuChiTiet == 0) {
                    String maPhieuThuBatKy = null;
                    String sqlAnyReceipt = "SELECT TOP 1 maPhieuThu FROM PhieuThu WHERE maChiTietPDP IN (" +
                            "SELECT maChiTietPhieuDatPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ?)";
                    try (PreparedStatement ps = conn.prepareStatement(sqlAnyReceipt)) {
                        ps.setString(1, maPhieuDatPhong);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) maPhieuThuBatKy = rs.getString("maPhieuThu");
                        }
                    }
                    if (maPhieuThuBatKy != null) {
                        String sqlPHT = "INSERT INTO PhieuHoanTien (maPhieuHoanTien, maNhanVien, maPhieuThu, soTienHoan, ngayHoan, phuongThucHoan, ghiChu) " +
                                "VALUES (?, ?, ?, ?, GETDATE(), N'TienMat', ?)";
                        try (PreparedStatement pht = conn.prepareStatement(sqlPHT)) {
                            pht.setString(1, generateCode("PHT"));
                            pht.setString(2, maNhanVien);
                            pht.setString(3, maPhieuThuBatKy);
                            pht.setDouble(4, soTienHoan);
                            pht.setString(5, "Hoàn cọc khi hủy phòng " + maPhong + " - " + lyDo);
                            pht.executeUpdate();
                        }
                    }
                }
            }

            if (soTienGiuLai > 0) {
                String maHoaDon = generateCode("HDH");
                String sqlHD = "INSERT INTO HoaDon (maHoaDon, ngayLap, maChiTietCaLam, maPhieuDatPhong, maChiTietPDP, ngayThanhToan, tienPhuThu, phuongThucThanhToan, ghiChu, tongTien) " +
                        "VALUES (?, GETDATE(), ?, ?, ?, GETDATE(), 0, N'TienMat', ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlHD)) {
                    ps.setString(1, maHoaDon);
                    ps.setString(2, maChiTietCaLam);
                    ps.setString(3, maPhieuDatPhong);
                    ps.setString(4, maChiTietPDP);
                    ps.setString(5, "Doanh thu giữ cọc do hủy phòng " + maPhong + " - " + lyDo);
                    ps.setDouble(6, soTienGiuLai);
                    ps.executeUpdate();
                }

                String sqlCT = "INSERT INTO ChiTietHoaDon (maChiTietHoaDon, maHoaDon, hangMuc, moTa, donGia, soLuong, tienThueVAT, thanhTien) " +
                        "VALUES (?, ?, N'TienCoc', ?, ?, 1, 0, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
                    ps.setString(1, generateCode("CTH"));
                    ps.setString(2, maHoaDon);
                    ps.setString(3, "Giữ cọc theo chính sách hủy phòng (" + lyDo + ")");
                    ps.setDouble(4, soTienGiuLai);
                    ps.setDouble(5, soTienGiuLai);
                    ps.executeUpdate();
                }
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    @Override
    public boolean markNoShow(String maPhieuDatPhong, String maPhong, boolean allRooms) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            if (allRooms) {
                String sql1 = "UPDATE ChiTietPhieuDatPhong SET trangThaiCTPDP = N'VangMat', thoiGianTraPhongThucTe = GETDATE() WHERE maPhieuDatPhong = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql1)) {
                    ps.setString(1, maPhieuDatPhong);
                    ps.executeUpdate();
                }
                String sqlPdp = "UPDATE PhieuDatPhong SET trangThai = N'DaHuy' WHERE maPhieuDatPhong = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlPdp)) {
                    ps.setString(1, maPhieuDatPhong);
                    ps.executeUpdate();
                }
                String sqlRoom = "UPDATE Phong SET trangThai = N'PhongDangDon' WHERE maPhong IN (SELECT maPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlRoom)) {
                    ps.setString(1, maPhieuDatPhong);
                    ps.executeUpdate();
                }
            } else {
                String sql1 = "UPDATE ChiTietPhieuDatPhong SET trangThaiCTPDP = N'VangMat', thoiGianTraPhongThucTe = GETDATE() WHERE maPhieuDatPhong = ? AND maPhong = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql1)) {
                    ps.setString(1, maPhieuDatPhong);
                    ps.setString(2, maPhong);
                    ps.executeUpdate();
                }
                String sqlRoom = "UPDATE Phong SET trangThai = N'PhongDangDon' WHERE maPhong = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlRoom)) {
                    ps.setString(1, maPhong);
                    ps.executeUpdate();
                }
                // Nếu tất cả chi tiết đều đã vắng mặt/đã trả thì đóng luôn phiếu đặt phòng.
                String sqlCheck = "SELECT COUNT(*) AS conLai FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ? AND trangThaiCTPDP IN (N'ChoNhanPhong', N'DangLuuTru', N'DaNhanPhong')";
                int remaining = 0;
                try (PreparedStatement ps = conn.prepareStatement(sqlCheck)) {
                    ps.setString(1, maPhieuDatPhong);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) remaining = rs.getInt("conLai");
                    }
                }
                if (remaining == 0) {
                    String sqlPdp = "UPDATE PhieuDatPhong SET trangThai = N'DaHuy' WHERE maPhieuDatPhong = ?";
                    try (PreparedStatement ps = conn.prepareStatement(sqlPdp)) {
                        ps.setString(1, maPhieuDatPhong);
                        ps.executeUpdate();
                    }
                }
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
        } finally {
            try { if (conn != null) { conn.setAutoCommit(true); conn.close(); } } catch (SQLException e) { e.printStackTrace(); }
        }
        return false;
    }

    @Override
    public PhieuDatPhong findById(String maPhieuDatPhong) {
        String sql = "SELECT * FROM PhieuDatPhong WHERE maPhieuDatPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuDatPhong);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSet(rs);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private PhieuDatPhong mapResultSet(ResultSet rs) throws SQLException {
        return PhieuDatPhongMapper.fromResultSet(rs);
    }

    private String resolveCurrentMaNhanVien() {
        TaiKhoan currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser != null && currentUser.getMaNhanVien() != null && !currentUser.getMaNhanVien().isBlank()) {
            return currentUser.getMaNhanVien();
        }
        return "NV001";
    }

    private String generateCode(String prefix) {
        return prefix + System.currentTimeMillis();
    }
}
