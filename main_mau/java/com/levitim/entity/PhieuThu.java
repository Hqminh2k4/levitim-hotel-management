package com.levitim.entity;

import java.time.LocalDateTime;

public class PhieuThu {
    private String maPhieuThu;
    private String maNhanVienLap;
    private String maChiTietPDP;
    private double soTienCoc;
    private LocalDateTime ngayThanhToan;
    private String phuongThucThanhToan;
    private String ghiChu;

    public PhieuThu() {
    }

    public PhieuThu(String maPhieuThu, String maNhanVienLap, String maChiTietPDP, double soTienCoc, LocalDateTime ngayThanhToan, String phuongThucThanhToan, String ghiChu) {
        this.maPhieuThu = maPhieuThu;
        this.maNhanVienLap = maNhanVienLap;
        this.maChiTietPDP = maChiTietPDP;
        this.soTienCoc = soTienCoc;
        this.ngayThanhToan = ngayThanhToan;
        this.phuongThucThanhToan = phuongThucThanhToan;
        this.ghiChu = ghiChu;
    }

    public String getMaPhieuThu() {
        return maPhieuThu;
    }

    public String layMaPhieuThu() {
        return maPhieuThu;
    }

    public void setMaPhieuThu(String maPhieuThu) {
        this.maPhieuThu = maPhieuThu;
    }

    public String getMaNhanVienLap() {
        return maNhanVienLap;
    }

    public String layMaNhanVienLap() {
        return maNhanVienLap;
    }

    public void setMaNhanVienLap(String maNhanVienLap) {
        this.maNhanVienLap = maNhanVienLap;
    }

    public String getMaChiTietPDP() {
        return maChiTietPDP;
    }

    public String layMaChiTietPDP() {
        return maChiTietPDP;
    }

    public void setMaChiTietPDP(String maChiTietPDP) {
        this.maChiTietPDP = maChiTietPDP;
    }

    public double getSoTienCoc() {
        return soTienCoc;
    }

    public double laySoTienCoc() {
        return soTienCoc;
    }

    public void setSoTienCoc(double soTienCoc) {
        this.soTienCoc = soTienCoc;
    }

    public LocalDateTime getNgayThanhToan() {
        return ngayThanhToan;
    }

    public LocalDateTime layNgayThanhToan() {
        return ngayThanhToan;
    }

    public void setNgayThanhToan(LocalDateTime ngayThanhToan) {
        this.ngayThanhToan = ngayThanhToan;
    }

    public String getPhuongThucThanhToan() {
        return phuongThucThanhToan;
    }

    public String layPhuongThucThanhToan() {
        return phuongThucThanhToan;
    }

    public void setPhuongThucThanhToan(String phuongThucThanhToan) {
        this.phuongThucThanhToan = phuongThucThanhToan;
    }

    // Backward-compatible alias for legacy code.
    public String getMaPhieuDatPhong() {
        return maChiTietPDP;
    }

    public void setMaPhieuDatPhong(String maPhieuDatPhong) {
        this.maChiTietPDP = maPhieuDatPhong;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public String layGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}
