package com.levitim.entity;

import java.time.LocalDateTime;

public class ChiTietCaLam {
    private String maChiTietCaLam;
    private String caLam; // maCaLam
    private String nhanVien; // maNhanVien
    private LocalDateTime ngayLam; 
    private String maCauHinhTienDinhMucCa; // Nullable
    private LocalDateTime thoiGianMoCaThucTe; // Nullable
    private LocalDateTime thoiGianKetCaThucTe; // Nullable
    private double soTienMoCa;
    private Double soTienMoCaThucTe; // Nullable
    private double soTienThuTienMat;
    private double soTienThuChuyenKhoan;
    private double soTienChiTienMat;
    private double soTienChiChuyenKhoan;
    private double soTienNopKet;
    private double soTienQuy;
    private double tienDoanhThuCa;
    private double soTienChenhLech;
    private String ghiChu;

    public ChiTietCaLam() {
    }

    public ChiTietCaLam(String maChiTietCaLam, String caLam, String nhanVien, LocalDateTime ngayLam, String maCauHinhTienDinhMucCa, LocalDateTime thoiGianMoCaThucTe, LocalDateTime thoiGianKetCaThucTe, double soTienMoCa, Double soTienMoCaThucTe, double soTienThuTienMat, double soTienThuChuyenKhoan, double soTienChiTienMat, double soTienChiChuyenKhoan, double soTienNopKet, double soTienQuy, double tienDoanhThuCa, double soTienChenhLech, String ghiChu) {
        this.maChiTietCaLam = maChiTietCaLam;
        this.caLam = caLam;
        this.nhanVien = nhanVien;
        this.ngayLam = ngayLam;
        this.maCauHinhTienDinhMucCa = maCauHinhTienDinhMucCa;
        this.thoiGianMoCaThucTe = thoiGianMoCaThucTe;
        this.thoiGianKetCaThucTe = thoiGianKetCaThucTe;
        this.soTienMoCa = soTienMoCa;
        this.soTienMoCaThucTe = soTienMoCaThucTe;
        this.soTienThuTienMat = soTienThuTienMat;
        this.soTienThuChuyenKhoan = soTienThuChuyenKhoan;
        this.soTienChiTienMat = soTienChiTienMat;
        this.soTienChiChuyenKhoan = soTienChiChuyenKhoan;
        this.soTienNopKet = soTienNopKet;
        this.soTienQuy = soTienQuy;
        this.tienDoanhThuCa = tienDoanhThuCa;
        this.soTienChenhLech = soTienChenhLech;
        this.ghiChu = ghiChu;
    }

    public String getMaChiTietCaLam() {
        return maChiTietCaLam;
    }

    public void setMaChiTietCaLam(String maChiTietCaLam) {
        this.maChiTietCaLam = maChiTietCaLam;
    }

    public String getCaLam() {
        return caLam;
    }

    public void setCaLam(String caLam) {
        this.caLam = caLam;
    }

    public String getNhanVien() {
        return nhanVien;
    }

    public void setNhanVien(String nhanVien) {
        this.nhanVien = nhanVien;
    }

    public LocalDateTime getNgayLam() {
        return ngayLam;
    }

    public void setNgayLam(LocalDateTime ngayLam) {
        this.ngayLam = ngayLam;
    }

    public String getMaCauHinhTienDinhMucCa() {
        return maCauHinhTienDinhMucCa;
    }

    public void setMaCauHinhTienDinhMucCa(String maCauHinhTienDinhMucCa) {
        this.maCauHinhTienDinhMucCa = maCauHinhTienDinhMucCa;
    }

    public LocalDateTime getThoiGianMoCaThucTe() {
        return thoiGianMoCaThucTe;
    }

    public void setThoiGianMoCaThucTe(LocalDateTime thoiGianMoCaThucTe) {
        this.thoiGianMoCaThucTe = thoiGianMoCaThucTe;
    }

    public LocalDateTime getThoiGianKetCaThucTe() {
        return thoiGianKetCaThucTe;
    }

    public void setThoiGianKetCaThucTe(LocalDateTime thoiGianKetCaThucTe) {
        this.thoiGianKetCaThucTe = thoiGianKetCaThucTe;
    }

    public double getSoTienMoCa() {
        return soTienMoCa;
    }

    public void setSoTienMoCa(double soTienMoCa) {
        this.soTienMoCa = soTienMoCa;
    }

    public Double getSoTienMoCaThucTe() {
        return soTienMoCaThucTe;
    }

    public void setSoTienMoCaThucTe(Double soTienMoCaThucTe) {
        this.soTienMoCaThucTe = soTienMoCaThucTe;
    }

    public double getSoTienThuTienMat() {
        return soTienThuTienMat;
    }

    public void setSoTienThuTienMat(double soTienThuTienMat) {
        this.soTienThuTienMat = soTienThuTienMat;
    }

    public double getSoTienThuChuyenKhoan() {
        return soTienThuChuyenKhoan;
    }

    public void setSoTienThuChuyenKhoan(double soTienThuChuyenKhoan) {
        this.soTienThuChuyenKhoan = soTienThuChuyenKhoan;
    }

    public double getSoTienChiTienMat() {
        return soTienChiTienMat;
    }

    public void setSoTienChiTienMat(double soTienChiTienMat) {
        this.soTienChiTienMat = soTienChiTienMat;
    }

    public double getSoTienChiChuyenKhoan() {
        return soTienChiChuyenKhoan;
    }

    public void setSoTienChiChuyenKhoan(double soTienChiChuyenKhoan) {
        this.soTienChiChuyenKhoan = soTienChiChuyenKhoan;
    }

    public double getSoTienNopKet() {
        return soTienNopKet;
    }

    public void setSoTienNopKet(double soTienNopKet) {
        this.soTienNopKet = soTienNopKet;
    }

    public double getSoTienQuy() {
        return soTienQuy;
    }

    public void setSoTienQuy(double soTienQuy) {
        this.soTienQuy = soTienQuy;
    }

    public double getTienDoanhThuCa() {
        return tienDoanhThuCa;
    }

    public void setTienDoanhThuCa(double tienDoanhThuCa) {
        this.tienDoanhThuCa = tienDoanhThuCa;
    }

    public double getSoTienChenhLech() {
        return soTienChenhLech;
    }

    public void setSoTienChenhLech(double soTienChenhLech) {
        this.soTienChenhLech = soTienChenhLech;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}