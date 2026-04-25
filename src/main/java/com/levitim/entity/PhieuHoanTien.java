package com.levitim.entity;

import java.time.LocalDateTime;

public class PhieuHoanTien {
    private String maPhieuHoanTien;
    private String maNhanVien;
    private String maPhieuThu;
    private double soTienHoan;
    private LocalDateTime ngayHoan;
    private String phuongThucHoan; // TienMat, ChuyenKhoan
    private String ghiChu;

    public PhieuHoanTien() {
    }

    public PhieuHoanTien(String maPhieuHoanTien, String maNhanVien, String maPhieuThu, double soTienHoan, LocalDateTime ngayHoan, String phuongThucHoan, String ghiChu) {
        this.maPhieuHoanTien = maPhieuHoanTien;
        this.maNhanVien = maNhanVien;
        this.maPhieuThu = maPhieuThu;
        this.soTienHoan = soTienHoan;
        this.ngayHoan = ngayHoan;
        this.phuongThucHoan = phuongThucHoan;
        this.ghiChu = ghiChu;
    }

    public String getMaPhieuHoanTien() {
        return maPhieuHoanTien;
    }

    public void setMaPhieuHoanTien(String maPhieuHoanTien) {
        this.maPhieuHoanTien = maPhieuHoanTien;
    }

    public String getMaNhanVien() {
        return maNhanVien;
    }

    public void setMaNhanVien(String maNhanVien) {
        this.maNhanVien = maNhanVien;
    }

    public String getMaPhieuThu() {
        return maPhieuThu;
    }

    public void setMaPhieuThu(String maPhieuThu) {
        this.maPhieuThu = maPhieuThu;
    }

    public double getSoTienHoan() {
        return soTienHoan;
    }

    public void setSoTienHoan(double soTienHoan) {
        this.soTienHoan = soTienHoan;
    }

    public LocalDateTime getNgayHoan() {
        return ngayHoan;
    }

    public void setNgayHoan(LocalDateTime ngayHoan) {
        this.ngayHoan = ngayHoan;
    }

    public String getPhuongThucHoan() {
        return phuongThucHoan;
    }

    public void setPhuongThucHoan(String phuongThucHoan) {
        this.phuongThucHoan = phuongThucHoan;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}
