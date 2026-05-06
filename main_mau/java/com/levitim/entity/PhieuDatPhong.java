package com.levitim.entity;

import java.time.LocalDateTime;

public class PhieuDatPhong {
    private String maPhieuDatPhong;
    private LocalDateTime ngayDat;
    private LocalDateTime thoiGianNhanDuKien;
    private LocalDateTime thoiGianTraDuKien;
    private String khachHangDaiDien; // maKH
    private int soNguoi;
    private String ghiChu;
    private String loaiKH; // DATTRUOC, VANGLAI
    private String trangThai; // N'DaDat', N'DaHuy', N'DaTraPhong', N'DangLuuTru'

    public PhieuDatPhong() {
    }

    public PhieuDatPhong(String maPhieuDatPhong, LocalDateTime ngayDat, LocalDateTime thoiGianNhanDuKien, LocalDateTime thoiGianTraDuKien, String khachHangDaiDien, int soNguoi, String ghiChu, String trangThai) {
        this.maPhieuDatPhong = maPhieuDatPhong;
        this.ngayDat = ngayDat;
        this.thoiGianNhanDuKien = thoiGianNhanDuKien;
        this.thoiGianTraDuKien = thoiGianTraDuKien;
        this.khachHangDaiDien = khachHangDaiDien;
        this.soNguoi = soNguoi;
        this.ghiChu = ghiChu;
        this.trangThai = trangThai;
    }

    public String getMaPhieuDatPhong() {
        return maPhieuDatPhong;
    }

    public void setMaPhieuDatPhong(String maPhieuDatPhong) {
        this.maPhieuDatPhong = maPhieuDatPhong;
    }

    public LocalDateTime getNgayDat() {
        return ngayDat;
    }

    public void setNgayDat(LocalDateTime ngayDat) {
        this.ngayDat = ngayDat;
    }

    public LocalDateTime getThoiGianNhanDuKien() {
        return thoiGianNhanDuKien;
    }

    public void setThoiGianNhanDuKien(LocalDateTime thoiGianNhanDuKien) {
        this.thoiGianNhanDuKien = thoiGianNhanDuKien;
    }

    public LocalDateTime getThoiGianTraDuKien() {
        return thoiGianTraDuKien;
    }

    public void setThoiGianTraDuKien(LocalDateTime thoiGianTraDuKien) {
        this.thoiGianTraDuKien = thoiGianTraDuKien;
    }

    public String getKhachHangDaiDien() {
        return khachHangDaiDien;
    }

    public void setKhachHangDaiDien(String khachHangDaiDien) {
        this.khachHangDaiDien = khachHangDaiDien;
    }

    // Backward-compatible alias for legacy code paths.
    public String getKhachHang() {
        return khachHangDaiDien;
    }

    public void setKhachHang(String khachHang) {
        this.khachHangDaiDien = khachHang;
    }

    public int getSoNguoi() {
        return soNguoi;
    }

    public void setSoNguoi(int soNguoi) {
        this.soNguoi = soNguoi;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public String getLoaiKH() {
        return loaiKH;
    }

    public void setLoaiKH(String loaiKH) {
        this.loaiKH = loaiKH;
    }
}
