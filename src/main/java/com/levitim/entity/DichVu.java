package com.levitim.entity;

public class DichVu {
    private String maDichVu;
    private String tenDichVu;
    private double donGia;
    private String trangThai; // ConHang, HetHang, SapHetHang
    private int soLuongTonKho;
    private boolean trangThaiKinhDoanh;

    public DichVu() {
    }

    public DichVu(String maDichVu, String tenDichVu, double donGia, String trangThai, int soLuongTonKho, boolean trangThaiKinhDoanh) {
        this.maDichVu = maDichVu;
        this.tenDichVu = tenDichVu;
        this.donGia = donGia;
        this.trangThai = trangThai;
        this.soLuongTonKho = soLuongTonKho;
        this.trangThaiKinhDoanh = trangThaiKinhDoanh;
    }

    public String getMaDichVu() {
        return maDichVu;
    }

    public void setMaDichVu(String maDichVu) {
        this.maDichVu = maDichVu;
    }

    public String getTenDichVu() {
        return tenDichVu;
    }

    public void setTenDichVu(String tenDichVu) {
        this.tenDichVu = tenDichVu;
    }

    public double getDonGia() {
        return donGia;
    }

    public void setDonGia(double donGia) {
        this.donGia = donGia;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public int getSoLuongTonKho() {
        return soLuongTonKho;
    }

    public void setSoLuongTonKho(int soLuongTonKho) {
        this.soLuongTonKho = soLuongTonKho;
    }

    public boolean isTrangThaiKinhDoanh() {
        return trangThaiKinhDoanh;
    }

    public void setTrangThaiKinhDoanh(boolean trangThaiKinhDoanh) {
        this.trangThaiKinhDoanh = trangThaiKinhDoanh;
    }
}
