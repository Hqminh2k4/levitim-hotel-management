package com.levitim.dto.phieudatphong;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TaoPhieuDatPhongRequestDto {

    public String maPhieuDatPhong;
    public List<String> dsPhong = new ArrayList<>(); // Danh sách mã phòng đã chọn
    public String maKH;
    public LocalDateTime thoiGianNhan;
    public LocalDateTime thoiGianTra;
    public int soNguoi;
    public String ghiChu;
    public String loaiThue; // NghiGio, NghiDem, NghiNgay
    public double donGiaDaChot; // Tổng giá tất cả phòng
    public double tienCoc;

    // Legacy single-room field (kept for backward compat with receipt modal)
    public String maPhong;

    public TaoPhieuDatPhongRequestDto() {
    }
}
