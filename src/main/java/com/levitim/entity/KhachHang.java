package com.levitim.entity;

import java.time.LocalDateTime;

public class KhachHang {
    private String maKH;
    private String hoTenKH;
    private String cccd;
    private String soDienThoai;
    private String diaChi;
    private Boolean gioiTinh; // Nullable in SQL
    private LocalDateTime ngaySinh; // Nullable in SQL
    private String quocTich;

    public KhachHang() {
    }

    public KhachHang(String maKH, String hoTenKH, String cccd, String soDienThoai, String diaChi, Boolean gioiTinh, LocalDateTime ngaySinh, String quocTich) {
        this.maKH = maKH;
        this.hoTenKH = hoTenKH;
        this.cccd = cccd;
        this.soDienThoai = soDienThoai;
        this.diaChi = diaChi;
        this.gioiTinh = gioiTinh;
        this.ngaySinh = ngaySinh;
        this.quocTich = quocTich;
    }

    public String getMaKH() {
        return maKH;
    }

    public void setMaKH(String maKH) {
        this.maKH = maKH;
    }

    public String getHoTenKH() {
        return hoTenKH;
    }

    public void setHoTenKH(String hoTenKH) {
        this.hoTenKH = hoTenKH;
    }

    public String getCccd() {
        return cccd;
    }

    public void setCccd(String cccd) {
        this.cccd = cccd;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public String getDiaChi() {
        return diaChi;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    public Boolean getGioiTinh() {
        return gioiTinh;
    }

    public void setGioiTinh(Boolean gioiTinh) {
        this.gioiTinh = gioiTinh;
    }

    public LocalDateTime getNgaySinh() {
        return ngaySinh;
    }

    public void setNgaySinh(LocalDateTime ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    public String getQuocTich() {
        return quocTich;
    }

    public void setQuocTich(String quocTich) {
        this.quocTich = quocTich;
    }

    @Override
    public String toString() {
        return hoTenKH;
    }
}
