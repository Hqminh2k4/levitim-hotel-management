package com.levitim.dao.impl;

import com.levitim.dao.QuanLyDatPhongDao;
import com.levitim.dao.ChiTietPhieuDatPhongDao;
import com.levitim.dao.PhieuDatPhongDao;
import com.levitim.dto.phieudatphong.LichDatPhongDto;
import com.levitim.dto.phieudatphong.PhongDoiDto;
import com.levitim.dto.phieudatphong.PhongDto;
import com.levitim.dto.phieudatphong.TaoPhieuDatPhongRequestDto;
import com.levitim.dto.chungtu.PhieuDoiPhongDto;
import com.levitim.entity.ChiTietPhieuDatPhong;
import com.levitim.entity.PhieuDatPhong;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class QuanLyDatPhongDaoImpl implements QuanLyDatPhongDao {

    private final PhieuDatPhongDao phieuDatPhongDao;
    private final ChiTietPhieuDatPhongDao chiTietPhieuDatPhongDao;

    public QuanLyDatPhongDaoImpl(PhieuDatPhongDao phieuDatPhongDao, ChiTietPhieuDatPhongDao chiTietPhieuDatPhongDao) {
        this.phieuDatPhongDao = phieuDatPhongDao;
        this.chiTietPhieuDatPhongDao = chiTietPhieuDatPhongDao;
    }

    private String generateChiTietPhieuDatPhongCode(int roomIndex) {
        // maChiTietPhieuDatPhong trong DB là VARCHAR(20), nên mã phải luôn <= 20 ký tự.
        long shortTs = System.currentTimeMillis() % 1_000_000_000L; // tối đa 9 chữ số
        return "CTP" + shortTs + roomIndex; // ví dụ: CTP12345678910
    }

    @Override
    public List<PhongDto> getAllRooms() {
        List<PhongDto> list = new ArrayList<>();
        String sql = "SELECT P.maPhong, P.tenPhong, P.loaiPhong, LP.tenLoaiPhong, P.trangThai " +
                     "FROM Phong P " +
                     "JOIN LoaiPhong LP ON P.loaiPhong = LP.maLoaiPhong";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new PhongDto(
                    rs.getString("maPhong"), 
                    rs.getString("tenPhong"), 
                    rs.getString("loaiPhong"),
                    rs.getString("tenLoaiPhong"), 
                    rs.getString("trangThai")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<PhongDto> getAvailableRooms(LocalDateTime checkin, LocalDateTime checkout, String maLoaiPhong) {
        List<PhongDto> list = new ArrayList<>();
        // Tìm phòng trống theo khoảng thời gian:
        // - Chỉ loại phòng đang bảo trì.
        // - Loại các phòng có ChiTietPhieuDatPhong còn hiệu lực bị trùng thời gian.
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT P.maPhong, P.tenPhong, P.loaiPhong, LP.tenLoaiPhong, P.trangThai ");
        sql.append("FROM Phong P ");
        sql.append("JOIN LoaiPhong LP ON P.loaiPhong = LP.maLoaiPhong ");
        sql.append("WHERE P.trangThai <> N'PhongBaoTri' ");
        // Loại bỏ phòng đã có booking trùng thời gian cho đúng khoảng checkin-checkout cần tra cứu
        // Chỉ chặn các CTPDP còn hiệu lực (chờ nhận/đã nhận/đang lưu trú).
        sql.append("AND P.maPhong NOT IN ( ");
        sql.append("  SELECT CTPDP.maPhong FROM ChiTietPhieuDatPhong CTPDP ");
        sql.append("  JOIN PhieuDatPhong PDP ON CTPDP.maPhieuDatPhong = PDP.maPhieuDatPhong ");
        sql.append("  WHERE CTPDP.trangThaiCTPDP IN (N'ChoNhanPhong', N'DaNhanPhong', N'DangLuuTru') ");
        sql.append("  AND PDP.thoiGianNhanDuKien < ? AND PDP.thoiGianTraDuKien > ? ");
        sql.append(") ");
        if (maLoaiPhong != null && !maLoaiPhong.isEmpty()) {
            sql.append("AND P.loaiPhong = ? ");
        }
        sql.append("ORDER BY P.tenPhong");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setTimestamp(1, Timestamp.valueOf(checkout));
            ps.setTimestamp(2, Timestamp.valueOf(checkin));
            int paramIdx = 3;
            if (maLoaiPhong != null && !maLoaiPhong.isEmpty()) {
                ps.setString(paramIdx, maLoaiPhong);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PhongDto(
                        rs.getString("maPhong"),
                        rs.getString("tenPhong"),
                        rs.getString("loaiPhong"),
                        rs.getString("tenLoaiPhong"),
                        rs.getString("trangThai")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<LichDatPhongDto> getBookingsBetweenDates(LocalDate start, LocalDate end) {
        List<LichDatPhongDto> list = new ArrayList<>();
        String sql = "SELECT PDP.maPhieuDatPhong, CTPDP.maPhong, PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien, " +
                     "COALESCE(KHCT.hoTenKH, KHDD.hoTenKH) AS hoTenKH, " +
                     "COALESCE(KHCT.soDienThoai, KHDD.soDienThoai) AS soDienThoai, " +
                     "CTPDP.thoiGianNhanPhongThucTe " +
                     "FROM PhieuDatPhong PDP " +
                     "JOIN ChiTietPhieuDatPhong CTPDP ON PDP.maPhieuDatPhong = CTPDP.maPhieuDatPhong " +
                     "LEFT JOIN KhachHang KHCT ON CTPDP.maKhachHang = KHCT.maKH " +
                     "LEFT JOIN KhachHang KHDD ON PDP.khachHangDaiDien = KHDD.maKH " +
                     "WHERE PDP.trangThai IN (N'ChoNhanPhong', N'HoanTatNhanPhong') " +
                     "AND CTPDP.trangThaiCTPDP IN (N'ChoNhanPhong', N'DaNhanPhong', N'DangLuuTru') " +
                     "AND CAST(PDP.thoiGianNhanDuKien AS DATE) <= ? AND CAST(PDP.thoiGianTraDuKien AS DATE) >= ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(end));
            ps.setDate(2, java.sql.Date.valueOf(start));
            
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String status = rs.getTimestamp("thoiGianNhanPhongThucTe") != null ? "DANG_O" : "DAT_TRUOC";
                    
                    LocalDate nn = rs.getTimestamp("thoiGianNhanDuKien").toLocalDateTime().toLocalDate();
                    LocalDate nt = rs.getTimestamp("thoiGianTraDuKien").toLocalDateTime().toLocalDate();
                    int dur = (int) java.time.temporal.ChronoUnit.DAYS.between(nn, nt);
                    if (dur < 1) dur = 1; 
                    
                    list.add(new LichDatPhongDto(
                            rs.getString("maPhieuDatPhong"),
                            rs.getString("maPhong"),
                            nn,
                            nt,
                            dur,
                            rs.getString("hoTenKH"),
                            rs.getString("soDienThoai"),
                            status
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<LichDatPhongDto> getBookingDocuments(LocalDate start, LocalDate end) {
        List<LichDatPhongDto> list = new ArrayList<>();
        String sql = "SELECT PDP.maPhieuDatPhong, CTPDP.maPhong, PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien, " +
                "COALESCE(KHCT.hoTenKH, KHDD.hoTenKH) AS hoTenKH, " +
                "COALESCE(KHCT.soDienThoai, KHDD.soDienThoai) AS soDienThoai, " +
                "COALESCE(CTPDP.trangThaiCTPDP, PDP.trangThai) AS trangThai " +
                "FROM PhieuDatPhong PDP " +
                "JOIN ChiTietPhieuDatPhong CTPDP ON PDP.maPhieuDatPhong = CTPDP.maPhieuDatPhong " +
                "LEFT JOIN KhachHang KHCT ON CTPDP.maKhachHang = KHCT.maKH " +
                "LEFT JOIN KhachHang KHDD ON PDP.khachHangDaiDien = KHDD.maKH " +
                "ORDER BY COALESCE(PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien) DESC, PDP.maPhieuDatPhong DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp tsNhan = rs.getTimestamp("thoiGianNhanDuKien");
                    Timestamp tsTra = rs.getTimestamp("thoiGianTraDuKien");
                    if (tsNhan == null && tsTra == null) {
                        continue;
                    }
                    LocalDate nn = (tsNhan != null ? tsNhan : tsTra).toLocalDateTime().toLocalDate();
                    LocalDate nt = (tsTra != null ? tsTra : tsNhan).toLocalDateTime().toLocalDate();
                    int dur = (int) java.time.temporal.ChronoUnit.DAYS.between(nn, nt);
                    if (dur < 1) dur = 1;

                    list.add(new LichDatPhongDto(
                            rs.getString("maPhieuDatPhong"),
                            rs.getString("maPhong"),
                            nn,
                            nt,
                            dur,
                            rs.getString("hoTenKH"),
                            rs.getString("soDienThoai"),
                            rs.getString("trangThai")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<PhieuDoiPhongDto> getRoomChangeDocuments(LocalDate start, LocalDate end) {
        List<PhieuDoiPhongDto> list = new ArrayList<>();
        String checkTableSql = "SELECT 1 FROM sys.objects WHERE object_id = OBJECT_ID(N'dbo.PhieuDoiPhong') AND type = 'U'";
        String sql =
                "SELECT PDPD.maPhieuDatPhong, PDPD.phongCu, PDPD.phongMoi, " +
                "       COALESCE(KHCT.hoTenKH, KHDD.hoTenKH) AS hoTenKH, " +
                "       COALESCE(KHCT.soDienThoai, KHDD.soDienThoai) AS soDienThoai, " +
                "       PDPD.thoiDiemTao AS thoiDiemDoi " +
                "FROM PhieuDoiPhong PDPD " +
                "LEFT JOIN PhieuDatPhong PDP ON PDP.maPhieuDatPhong = PDPD.maPhieuDatPhong " +
                "LEFT JOIN ChiTietPhieuDatPhong CTPDP ON CTPDP.maChiTietPhieuDatPhong = PDPD.maChiTietPDP " +
                "LEFT JOIN KhachHang KHCT ON KHCT.maKH = CTPDP.maKhachHang " +
                "LEFT JOIN KhachHang KHDD ON KHDD.maKH = PDP.khachHangDaiDien " +
                "WHERE CAST(PDPD.thoiDiemTao AS DATE) BETWEEN ? AND ? " +
                "ORDER BY PDPD.thoiDiemTao DESC, PDPD.maPhieuDoiPhong DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkPs = conn.prepareStatement(checkTableSql)) {
            try (ResultSet rsCheck = checkPs.executeQuery()) {
                if (!rsCheck.next()) {
                    // DB chưa migrate bảng PhieuDoiPhong: trả list rỗng để UI vẫn chạy bình thường.
                    return list;
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(start));
            ps.setDate(2, java.sql.Date.valueOf(end));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("thoiDiemDoi");
                    list.add(new PhieuDoiPhongDto(
                            rs.getString("maPhieuDatPhong"),
                            rs.getString("phongCu"),
                            rs.getString("phongMoi"),
                            rs.getString("hoTenKH"),
                            rs.getString("soDienThoai"),
                            ts == null ? null : ts.toLocalDateTime()
                    ));
                }
            }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public Map<String, Integer> getRoomStatusOverview() {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("PhongDangSuDung", 0);
        map.put("PhongDaDat", 0);
        map.put("PhongDangDon", 0);
        map.put("PhongTrong", 0);
        
        String sql = "SELECT trangThai, COUNT(*) as SoLuong FROM Phong GROUP BY trangThai";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("trangThai"), rs.getInt("SoLuong"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    @Override
    public boolean createNewBooking(TaoPhieuDatPhongRequestDto req) {
        PhieuDatPhong phieu = new PhieuDatPhong();
        phieu.setMaPhieuDatPhong(req.maPhieuDatPhong);
        phieu.setThoiGianNhanDuKien(req.thoiGianNhan);
        phieu.setThoiGianTraDuKien(req.thoiGianTra);
        phieu.setKhachHangDaiDien(req.maKH);
        phieu.setSoNguoi(req.soNguoi);
        phieu.setGhiChu(req.ghiChu);

        // Xử lý multi-room: nếu dsPhong có dữ liệu thì dùng, nếu không fallback maPhong (legacy)
        List<String> rooms = (req.dsPhong != null && !req.dsPhong.isEmpty()) ? req.dsPhong : new ArrayList<>();
        if (rooms.isEmpty() && req.maPhong != null && !req.maPhong.isEmpty()) {
            rooms.add(req.maPhong);
        }

        if (rooms.isEmpty()) {
            System.err.println("Không có phòng nào được chọn!");
            return false;
        }

        // Tính đơn giá cho mỗi phòng = tổng chia đều
        double donGiaMoiPhong = req.donGiaDaChot / rooms.size();
        // Tạo ChiTietPhieuDatPhong cho phòng đầu tiên
        ChiTietPhieuDatPhong chiTietFirst = new ChiTietPhieuDatPhong();
        chiTietFirst.setMaPhieuDatPhong(req.maPhieuDatPhong);
        chiTietFirst.setMaPhong(rooms.get(0));
        chiTietFirst.setMaKhachHang(req.maKH);
        chiTietFirst.setDonGiaDat(donGiaMoiPhong);
        chiTietFirst.setTrangThaiCTPDP("ChoNhanPhong");

        // Không dồn toàn bộ tiền cọc vào 1 chi tiết PDP: cọc sẽ được phân bổ sau cho từng chi tiết.
        boolean ok = phieuDatPhongDao.saveBooking(phieu, chiTietFirst, 0);
        if (!ok) return false;

        // Tạo thêm ChiTietPhieuDatPhong cho các phòng còn lại (nếu multi-room)
        if (rooms.size() > 1) {
            for (int i = 1; i < rooms.size(); i++) {
                ChiTietPhieuDatPhong ct = new ChiTietPhieuDatPhong();
                ct.setMaChiTietPhieuDatPhong(generateChiTietPhieuDatPhongCode(i));
                ct.setMaPhieuDatPhong(req.maPhieuDatPhong);
                ct.setMaPhong(rooms.get(i));
                ct.setMaKhachHang(req.maKH);
                ct.setDonGiaDat(donGiaMoiPhong);
                ct.setTrangThaiCTPDP("ChoNhanPhong");
                boolean created = chiTietPhieuDatPhongDao.create(ct);
                if (!created) {
                    System.err.println("Không thể tạo ChiTietPhieuDatPhong cho phòng: " + rooms.get(i));
                    return false;
                }
                // Đồng bộ trạng thái phòng để Gantt/filter "Chờ nhận" hiển thị đầy đủ tất cả phòng đã đặt.
                try (Connection conn = DBConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement("UPDATE Phong SET trangThai = N'PhongDaDat' WHERE maPhong = ?")) {
                    ps.setString(1, rooms.get(i));
                    ps.executeUpdate();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
        }

        // Phân bổ tiền cọc theo từng chi tiết phiếu đặt phòng (đúng nghiệp vụ tổng cọc = tổng các phiếu thu theo CTPDP).
        if (req.tienCoc > 0) {
            List<String> maChiTietList = new ArrayList<>();
            String sqlGetDetails = "SELECT maChiTietPhieuDatPhong FROM ChiTietPhieuDatPhong WHERE maPhieuDatPhong = ? ORDER BY maChiTietPhieuDatPhong";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sqlGetDetails)) {
                ps.setString(1, req.maPhieuDatPhong);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        maChiTietList.add(rs.getString("maChiTietPhieuDatPhong"));
                    }
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
                return false;
            }
            if (maChiTietList.isEmpty()) {
                return false;
            }

            java.math.BigDecimal total = java.math.BigDecimal.valueOf(req.tienCoc).setScale(2, java.math.RoundingMode.HALF_UP);
            java.math.BigDecimal count = java.math.BigDecimal.valueOf(maChiTietList.size());
            java.math.BigDecimal base = total.divide(count, 2, java.math.RoundingMode.DOWN);
            java.math.BigDecimal used = base.multiply(count);
            java.math.BigDecimal remainder = total.subtract(used);

            String maNhanVienLap = "NV001";
            try {
                var u = com.levitim.utils.SessionManager.getInstance().getCurrentUser();
                if (u != null && u.getMaNhanVien() != null && !u.getMaNhanVien().isBlank()) {
                    maNhanVienLap = u.getMaNhanVien();
                }
            } catch (Exception ignored) {
            }

            String sqlInsertReceipt = "INSERT INTO PhieuThu (maPhieuThu, maNhanVienLap, maChiTietPDP, soTienCoc, ngayThanhToan, phuongThucThanhToan, ghiChu) " +
                    "VALUES (?, ?, ?, ?, GETDATE(), ?, ?)";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sqlInsertReceipt)) {
                for (int i = 0; i < maChiTietList.size(); i++) {
                    java.math.BigDecimal amount = base;
                    if (i == 0) {
                        amount = amount.add(remainder);
                    }
                    ps.setString(1, "PTH" + System.currentTimeMillis() + i);
                    ps.setString(2, maNhanVienLap);
                    ps.setString(3, maChiTietList.get(i));
                    ps.setDouble(4, amount.doubleValue());
                    ps.setString(5, "ChuyenKhoan");
                    ps.setString(6, "Tiền cọc đặt phòng (phân bổ theo chi tiết PDP)");
                    ps.executeUpdate();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
                return false;
            }
        }

        return true;
    }

    @Override
    public boolean checkIn(String maPhieuDatPhong, String maPhong, String maKhachHang) {
        return phieuDatPhongDao.checkIn(maPhieuDatPhong, maPhong, maKhachHang);
    }

    @Override
    public boolean cancelPendingRoom(String maPhieuDatPhong, String maPhong, String maChiTietCaLam, String maNhanVien) {
        return phieuDatPhongDao.cancelPendingRoom(maPhieuDatPhong, maPhong, maChiTietCaLam, maNhanVien);
    }

    @Override
    public boolean markNoShow(String maPhieuDatPhong, String maPhong, boolean allRooms) {
        return phieuDatPhongDao.markNoShow(maPhieuDatPhong, maPhong, allRooms);
    }

    @Override
    public List<PhongDoiDto> getAvailableUpgradeRooms(String maPhieuDatPhong, String maPhongCu) {
        List<PhongDoiDto> list = new ArrayList<>();
        String sql =
                "WITH old_room AS ( " +
                "    SELECT TOP 1 CTPDP.donGiaDat AS donGiaCu, PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien " +
                "    FROM ChiTietPhieuDatPhong CTPDP " +
                "    JOIN PhieuDatPhong PDP ON PDP.maPhieuDatPhong = CTPDP.maPhieuDatPhong " +
                "    WHERE CTPDP.maPhieuDatPhong = ? AND CTPDP.maPhong = ? " +
                "      AND CTPDP.trangThaiCTPDP IN (N'ChoNhanPhong', N'DaNhanPhong', N'DangLuuTru') " +
                "), candidate AS ( " +
                "    SELECT P.maPhong, P.tenPhong, LP.tenLoaiPhong, " +
                "           ISNULL((SELECT MAX(BG.donGia) FROM BangGia BG WHERE BG.maLoaiPhong = P.loaiPhong), 0) AS donGiaMoi " +
                "    FROM Phong P " +
                "    JOIN LoaiPhong LP ON LP.maLoaiPhong = P.loaiPhong " +
                "    CROSS JOIN old_room O " +
                "    WHERE P.maPhong <> ? " +
                "      AND P.trangThai IN (N'PhongTrong', N'PhongDangDon') " +
                "      AND ISNULL((SELECT MAX(BG.donGia) FROM BangGia BG WHERE BG.maLoaiPhong = P.loaiPhong), 0) >= O.donGiaCu " +
                "      AND NOT EXISTS ( " +
                "          SELECT 1 FROM ChiTietPhieuDatPhong C " +
                "          JOIN PhieuDatPhong P2 ON P2.maPhieuDatPhong = C.maPhieuDatPhong " +
                "          CROSS JOIN old_room O2 " +
                "          WHERE C.maPhong = P.maPhong " +
                "            AND C.trangThaiCTPDP IN (N'ChoNhanPhong', N'DaNhanPhong', N'DangLuuTru') " +
                "            AND C.maPhieuDatPhong <> ? " +
                "            AND P2.thoiGianNhanDuKien < O2.thoiGianTraDuKien " +
                "            AND P2.thoiGianTraDuKien > O2.thoiGianNhanDuKien " +
                "      ) " +
                ") " +
                "SELECT C.maPhong, C.tenPhong, C.tenLoaiPhong, C.donGiaMoi, (C.donGiaMoi - O.donGiaCu) AS chenhLech " +
                "FROM candidate C CROSS JOIN old_room O " +
                "ORDER BY C.donGiaMoi, C.tenPhong";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuDatPhong);
            ps.setString(2, maPhongCu);
            ps.setString(3, maPhongCu);
            ps.setString(4, maPhieuDatPhong);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PhongDoiDto(
                            rs.getString("maPhong"),
                            rs.getString("tenPhong"),
                            rs.getString("tenLoaiPhong"),
                            rs.getDouble("donGiaMoi"),
                            rs.getDouble("chenhLech")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean changeRoom(String maPhieuDatPhong, String maPhongCu, String maPhongMoi, String phuongThucThanhToan, String maNhanVien, String ghiChu) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String maChiTietPDP = null;
            String trangThaiCT = null;
            double donGiaCu = 0;
            Timestamp nhanDuKien = null;
            Timestamp traDuKien = null;
            String sqlOld =
                    "SELECT TOP 1 CTPDP.maChiTietPhieuDatPhong, CTPDP.trangThaiCTPDP, CTPDP.donGiaDat, PDP.thoiGianNhanDuKien, PDP.thoiGianTraDuKien " +
                    "FROM ChiTietPhieuDatPhong CTPDP " +
                    "JOIN PhieuDatPhong PDP ON PDP.maPhieuDatPhong = CTPDP.maPhieuDatPhong " +
                    "WHERE CTPDP.maPhieuDatPhong = ? AND CTPDP.maPhong = ? " +
                    "  AND CTPDP.trangThaiCTPDP IN (N'ChoNhanPhong', N'DaNhanPhong', N'DangLuuTru')";
            try (PreparedStatement ps = conn.prepareStatement(sqlOld)) {
                ps.setString(1, maPhieuDatPhong);
                ps.setString(2, maPhongCu);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        maChiTietPDP = rs.getString("maChiTietPhieuDatPhong");
                        trangThaiCT = rs.getString("trangThaiCTPDP");
                        donGiaCu = rs.getDouble("donGiaDat");
                        nhanDuKien = rs.getTimestamp("thoiGianNhanDuKien");
                        traDuKien = rs.getTimestamp("thoiGianTraDuKien");
                    }
                }
            }
            if (maChiTietPDP == null || nhanDuKien == null || traDuKien == null) {
                conn.rollback();
                return false;
            }

            double donGiaMoi = 0;
            String sqlNewPrice = "SELECT ISNULL((SELECT MAX(BG.donGia) FROM BangGia BG WHERE BG.maLoaiPhong = P.loaiPhong),0) AS donGiaMoi " +
                    "FROM Phong P WHERE P.maPhong = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlNewPrice)) {
                ps.setString(1, maPhongMoi);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        donGiaMoi = rs.getDouble("donGiaMoi");
                    }
                }
            }
            if (donGiaMoi < donGiaCu) {
                conn.rollback();
                return false;
            }

            String sqlCheckOccupied =
                    "SELECT COUNT(*) AS total " +
                    "FROM ChiTietPhieuDatPhong C " +
                    "JOIN PhieuDatPhong P ON P.maPhieuDatPhong = C.maPhieuDatPhong " +
                    "WHERE C.maPhong = ? " +
                    "  AND C.maPhieuDatPhong <> ? " +
                    "  AND C.trangThaiCTPDP IN (N'ChoNhanPhong', N'DaNhanPhong', N'DangLuuTru') " +
                    "  AND P.thoiGianNhanDuKien < ? " +
                    "  AND P.thoiGianTraDuKien > ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlCheckOccupied)) {
                ps.setString(1, maPhongMoi);
                ps.setString(2, maPhieuDatPhong);
                ps.setTimestamp(3, traDuKien);
                ps.setTimestamp(4, nhanDuKien);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt("total") > 0) {
                        conn.rollback();
                        return false;
                    }
                }
            }

            String sqlRoomState = "SELECT trangThai FROM Phong WHERE maPhong = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlRoomState)) {
                ps.setString(1, maPhongMoi);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    String state = rs.getString("trangThai");
                    if (!(state != null && (state.equalsIgnoreCase("PhongTrong") || state.equalsIgnoreCase("PhongDangDon")))) {
                        conn.rollback();
                        return false;
                    }
                }
            }

            String sqlUpdateCT = "UPDATE ChiTietPhieuDatPhong SET maPhong = ?, donGiaDat = ? WHERE maChiTietPhieuDatPhong = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlUpdateCT)) {
                ps.setString(1, maPhongMoi);
                ps.setDouble(2, donGiaMoi);
                ps.setString(3, maChiTietPDP);
                ps.executeUpdate();
            }

            String oldRoomState = "ChoNhanPhong".equalsIgnoreCase(trangThaiCT) ? "PhongTrong" : "PhongDangDon";
            String newRoomState = "ChoNhanPhong".equalsIgnoreCase(trangThaiCT) ? "PhongDaDat" : "PhongDangSuDung";
            try (PreparedStatement ps = conn.prepareStatement("UPDATE Phong SET trangThai = ? WHERE maPhong = ?")) {
                ps.setString(1, oldRoomState);
                ps.setString(2, maPhongCu);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("UPDATE Phong SET trangThai = ? WHERE maPhong = ?")) {
                ps.setString(1, newRoomState);
                ps.setString(2, maPhongMoi);
                ps.executeUpdate();
            }

            // Nghiệp vụ chốt:
            // - Mỗi ChiTietPDP chỉ 1 phiếu thu cọc đang hiệu lực.
            // - Đổi phòng chỉ cập nhật tiền cọc theo 50% đơn giá phòng mới vào phiếu thu đó.
            // - Không tạo phiếu thu chênh lệch riêng.
            double tienCocMoi = Math.round((donGiaMoi * 0.5) * 100.0) / 100.0;
            String sqlFindReceipt = "SELECT TOP 1 maPhieuThu FROM PhieuThu WHERE maChiTietPDP = ? ORDER BY ngayThanhToan DESC, maPhieuThu DESC";
            String maPhieuThu = null;
            try (PreparedStatement ps = conn.prepareStatement(sqlFindReceipt)) {
                ps.setString(1, maChiTietPDP);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        maPhieuThu = rs.getString("maPhieuThu");
                    }
                }
            }

            String note = "Cập nhật cọc 50% sau đổi phòng " + maPhongCu + " -> " + maPhongMoi
                    + (ghiChu != null && !ghiChu.isBlank() ? " | " + ghiChu : "");
            if (maPhieuThu != null) {
                String sqlUpdateReceipt = "UPDATE PhieuThu SET soTienCoc = ?, phuongThucThanhToan = ?, ghiChu = ?, ngayThanhToan = GETDATE() WHERE maPhieuThu = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlUpdateReceipt)) {
                    ps.setDouble(1, tienCocMoi);
                    ps.setString(2, phuongThucThanhToan);
                    ps.setString(3, note);
                    ps.setString(4, maPhieuThu);
                    ps.executeUpdate();
                }
            }

            // Ghi nhật ký đổi phòng nếu bảng tồn tại trong DB.
            String sqlAudit =
                    "IF OBJECT_ID('dbo.PhieuDoiPhong', 'U') IS NOT NULL " +
                    "BEGIN " +
                    "  INSERT INTO PhieuDoiPhong (maPhieuDoiPhong, maPhieuDatPhong, maChiTietPDP, phongCu, phongMoi, donGiaCu, donGiaMoi, phuongThucThanhToan, ghiChu, thoiDiemTao, maNhanVien) " +
                    "  VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, GETDATE(), ?) " +
                    "END";
            try (PreparedStatement ps = conn.prepareStatement(sqlAudit)) {
                ps.setString(1, "PDPD" + System.currentTimeMillis());
                ps.setString(2, maPhieuDatPhong);
                ps.setString(3, maChiTietPDP);
                ps.setString(4, maPhongCu);
                ps.setString(5, maPhongMoi);
                ps.setDouble(6, donGiaCu);
                ps.setDouble(7, donGiaMoi);
                ps.setString(8, phuongThucThanhToan);
                ps.setString(9, ghiChu != null ? ghiChu : "");
                ps.setString(10, (maNhanVien != null && !maNhanVien.isBlank()) ? maNhanVien : "NV001");
                ps.executeUpdate();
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
            return false;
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
    }
}
