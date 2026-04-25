package com.levitim.entity;

public class ChiTietHoaDon {
    private String maChiTietHoaDon;
    private String maHoaDon;
    private String hangMuc; // N'TienPhong', N'TienDichVu', N'TienCoc'
    private String moTa; // Nullable
    private double donGia;
    private int soLuong;
    private double tienThueVAT;
    private double thanhTien;

    public ChiTietHoaDon() {
    }

    public ChiTietHoaDon(String maChiTietHoaDon, String maHoaDon, String hangMuc, String moTa, double donGia, int soLuong, double tienThueVAT, double thanhTien) {
        this.maChiTietHoaDon = maChiTietHoaDon;
        this.maHoaDon = maHoaDon;
        this.hangMuc = hangMuc;
        this.moTa = moTa;
        this.donGia = donGia;
        this.soLuong = soLuong;
        this.tienThueVAT = tienThueVAT;
        this.thanhTien = thanhTien;
    }

    public String getMaChiTietHoaDon() {
        return maChiTietHoaDon;
    }

    public void setMaChiTietHoaDon(String maChiTietHoaDon) {
        this.maChiTietHoaDon = maChiTietHoaDon;
    }

    public String getMaHoaDon() {
        return maHoaDon;
    }

    public void setMaHoaDon(String maHoaDon) {
        this.maHoaDon = maHoaDon;
    }

    // Backward-compatible alias for legacy code.
    public String getHoaDon() {
        return maHoaDon;
    }

    public void setHoaDon(String hoaDon) {
        this.maHoaDon = hoaDon;
    }

    public String getHangMuc() {
        return hangMuc;
    }

    public void setHangMuc(String hangMuc) {
        this.hangMuc = hangMuc;
    }

    public String getMoTa() {
        return moTa;
    }

    public void setMoTa(String moTa) {
        this.moTa = moTa;
    }

    public double getDonGia() {
        return donGia;
    }

    public void setDonGia(double donGia) {
        this.donGia = donGia;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        this.soLuong = soLuong;
    }

    public double getTienThueVAT() {
        return tienThueVAT;
    }

    public void setTienThueVAT(double tienThueVAT) {
        this.tienThueVAT = tienThueVAT;
    }

    public double getThanhTien() {
        return thanhTien;
    }

    public void setThanhTien(double thanhTien) {
        this.thanhTien = thanhTien;
    }
}
