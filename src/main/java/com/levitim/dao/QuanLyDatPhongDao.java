package com.levitim.dao;

import com.levitim.dto.phieudatphong.LichDatPhongDto;
import com.levitim.dto.phieudatphong.PhongDoiDto;
import com.levitim.dto.phieudatphong.PhongDto;
import com.levitim.dto.phieudatphong.TaoPhieuDatPhongRequestDto;
import com.levitim.dto.chungtu.PhieuDoiPhongDto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface QuanLyDatPhongDao {

    List<PhongDto> getAllRooms();

    /**
     * Tìm phòng trống trong khoảng thời gian, lọc theo loại phòng (nullable = tất cả).
     */
    List<PhongDto> getAvailableRooms(java.time.LocalDateTime checkin, java.time.LocalDateTime checkout, String maLoaiPhong);

    List<LichDatPhongDto> getBookingsBetweenDates(LocalDate start, LocalDate end);
    List<LichDatPhongDto> getBookingDocuments(LocalDate start, LocalDate end);
    List<PhieuDoiPhongDto> getRoomChangeDocuments(LocalDate start, LocalDate end);

    Map<String, Integer> getRoomStatusOverview();

    boolean createNewBooking(TaoPhieuDatPhongRequestDto req);

    boolean checkIn(String maPhieuDatPhong, String maPhong, String maKhachHang);
    boolean cancelPendingRoom(String maPhieuDatPhong, String maPhong, String maChiTietCaLam, String maNhanVien);
    boolean markNoShow(String maPhieuDatPhong, String maPhong, boolean allRooms);

    List<PhongDoiDto> getAvailableUpgradeRooms(String maPhieuDatPhong, String maPhongCu);
    boolean changeRoom(String maPhieuDatPhong, String maPhongCu, String maPhongMoi, String phuongThucThanhToan, String maNhanVien, String ghiChu);
}
