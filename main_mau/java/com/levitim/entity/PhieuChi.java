package com.levitim.entity;

import java.time.LocalDateTime;

public class PhieuChi {
    private String maPhieuChi;
    private String maChiTietCaLam;
    private String maNhanVien;
    private double soTienChi;
    private LocalDateTime ngayChi;
    private String phuongThucChi; // N'TienMat', N'ChuyenKhoan'
    private String ghiChu;

    public PhieuChi() {
    }

    public PhieuChi(String maPhieuChi, String maChiTietCaLam, String maNhanVien, double soTienChi, LocalDateTime ngayChi, String phuongThucChi, String ghiChu) {
        this.maPhieuChi = maPhieuChi;
        this.maChiTietCaLam = maChiTietCaLam;
        this.maNhanVien = maNhanVien;
        this.soTienChi = soTienChi;
        this.ngayChi = ngayChi;
        this.phuongThucChi = phuongThucChi;
        this.ghiChu = ghiChu;
    }

    public String getMaPhieuChi() {
        return maPhieuChi;
    }

    public String layMaPhieuChi() {
        return maPhieuChi;
    }

    public void setMaPhieuChi(String maPhieuChi) {
        this.maPhieuChi = maPhieuChi;
    }

    public String getMaChiTietCaLam() {
        return maChiTietCaLam;
    }

    public String layMaChiTietCaLam() {
        return maChiTietCaLam;
    }

    public void setMaChiTietCaLam(String maChiTietCaLam) {
        this.maChiTietCaLam = maChiTietCaLam;
    }

    public String getMaNhanVien() {
        return maNhanVien;
    }

    public String layMaNhanVien() {
        return maNhanVien;
    }

    public void setMaNhanVien(String maNhanVien) {
        this.maNhanVien = maNhanVien;
    }

    public double getSoTienChi() {
        return soTienChi;
    }

    public double laySoTienChi() {
        return soTienChi;
    }

    public void setSoTienChi(double soTienChi) {
        this.soTienChi = soTienChi;
    }

    public LocalDateTime getNgayChi() {
        return ngayChi;
    }

    public LocalDateTime layNgayChi() {
        return ngayChi;
    }

    public void setNgayChi(LocalDateTime ngayChi) {
        this.ngayChi = ngayChi;
    }

    public String getPhuongThucChi() {
        return phuongThucChi;
    }

    public String layPhuongThucChi() {
        return phuongThucChi;
    }

    public void setPhuongThucChi(String phuongThucChi) {
        this.phuongThucChi = phuongThucChi;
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
