package com.levitim.dto.phieudatphong;

import java.time.LocalDate;

public class LichDatPhongDto {

    public String maDatPhong;
    public String maPhong;
    public LocalDate ngayNhan;
    public LocalDate ngayTra;
    public int durationDays;
    public String tenKhachHang;
    public String soDienThoai;
    public String trangThai;

    public LichDatPhongDto() {
    }

    public LichDatPhongDto(String maDatPhong, String maPhong, LocalDate ngayNhan, LocalDate ngayTra,
                           int durationDays, String tenKhachHang, String soDienThoai, String trangThai) {
        this.maDatPhong = maDatPhong;
        this.maPhong = maPhong;
        this.ngayNhan = ngayNhan;
        this.ngayTra = ngayTra;
        this.durationDays = durationDays;
        this.tenKhachHang = tenKhachHang;
        this.soDienThoai = soDienThoai;
        this.trangThai = trangThai;
    }
}
