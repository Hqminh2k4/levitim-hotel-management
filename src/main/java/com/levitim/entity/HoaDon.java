package com.levitim.entity;

import java.time.LocalDateTime;

public class HoaDon {
    private String maHoaDon;
    private LocalDateTime ngayLap;
    private String maChiTietCaLam;
    private String maPhieuDatPhong;
    private String maChiTietPDP;
    private LocalDateTime ngayThanhToan; // Nullable
    private String maKhuyenMai; // Nullable
    private double tienPhuThu;
    private String phuongThucThanhToan; // TienMat, ChuyenKhoan
    private String ghiChu;
    private double tongTien;

    public HoaDon() {
    }

    public HoaDon(String maHoaDon, LocalDateTime ngayLap, String maChiTietCaLam, String maPhieuDatPhong, String maChiTietPDP, LocalDateTime ngayThanhToan, String maKhuyenMai, double tienPhuThu, String phuongThucThanhToan, String ghiChu, double tongTien) {
        this.maHoaDon = maHoaDon;
        this.ngayLap = ngayLap;
        this.maChiTietCaLam = maChiTietCaLam;
        this.maPhieuDatPhong = maPhieuDatPhong;
        this.maChiTietPDP = maChiTietPDP;
        this.ngayThanhToan = ngayThanhToan;
        this.maKhuyenMai = maKhuyenMai;
        this.tienPhuThu = tienPhuThu;
        this.phuongThucThanhToan = phuongThucThanhToan;
        this.ghiChu = ghiChu;
        this.tongTien = tongTien;
    }

    public String getMaHoaDon() {
        return maHoaDon;
    }

    public void setMaHoaDon(String maHoaDon) {
        this.maHoaDon = maHoaDon;
    }

    public LocalDateTime getNgayLap() {
        return ngayLap;
    }

    public void setNgayLap(LocalDateTime ngayLap) {
        this.ngayLap = ngayLap;
    }

    public String getMaChiTietCaLam() {
        return maChiTietCaLam;
    }

    public void setMaChiTietCaLam(String maChiTietCaLam) {
        this.maChiTietCaLam = maChiTietCaLam;
    }

    public String getMaPhieuDatPhong() {
        return maPhieuDatPhong;
    }

    public void setMaPhieuDatPhong(String maPhieuDatPhong) {
        this.maPhieuDatPhong = maPhieuDatPhong;
    }

    public String getMaChiTietPDP() {
        return maChiTietPDP;
    }

    public void setMaChiTietPDP(String maChiTietPDP) {
        this.maChiTietPDP = maChiTietPDP;
    }

    public LocalDateTime getNgayThanhToan() {
        return ngayThanhToan;
    }

    public void setNgayThanhToan(LocalDateTime ngayThanhToan) {
        this.ngayThanhToan = ngayThanhToan;
    }

    public String getMaKhuyenMai() {
        return maKhuyenMai;
    }

    public void setMaKhuyenMai(String maKhuyenMai) {
        this.maKhuyenMai = maKhuyenMai;
    }

    public double getTienPhuThu() {
        return tienPhuThu;
    }

    public void setTienPhuThu(double tienPhuThu) {
        this.tienPhuThu = tienPhuThu;
    }

    public String getPhuongThucThanhToan() {
        return phuongThucThanhToan;
    }

    public void setPhuongThucThanhToan(String phuongThucThanhToan) {
        this.phuongThucThanhToan = phuongThucThanhToan;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public double getTongTien() {
        return tongTien;
    }

    public void setTongTien(double tongTien) {
        this.tongTien = tongTien;
    }
}