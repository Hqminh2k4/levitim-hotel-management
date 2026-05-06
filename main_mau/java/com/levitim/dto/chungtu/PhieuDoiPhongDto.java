package com.levitim.dto.chungtu;

import java.time.LocalDateTime;

public class PhieuDoiPhongDto {
    public String maPhieuDatPhong;
    public String phongCu;
    public String phongMoi;
    public String tenKhachHang;
    public String soDienThoai;
    public LocalDateTime thoiDiemDoi;

    public PhieuDoiPhongDto(String maPhieuDatPhong, String phongCu, String phongMoi, String tenKhachHang, String soDienThoai, LocalDateTime thoiDiemDoi) {
        this.maPhieuDatPhong = maPhieuDatPhong;
        this.phongCu = phongCu;
        this.phongMoi = phongMoi;
        this.tenKhachHang = tenKhachHang;
        this.soDienThoai = soDienThoai;
        this.thoiDiemDoi = thoiDiemDoi;
    }
}
