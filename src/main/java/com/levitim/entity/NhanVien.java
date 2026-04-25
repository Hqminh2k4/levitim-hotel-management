package com.levitim.entity;

import java.time.LocalDateTime;

public class NhanVien {
    private String maNhanVien;
    private String cccd;
    private String hoTenNhanVien;
    private LocalDateTime ngaySinh;
    private LocalDateTime ngayBatDauLam;
    private LocalDateTime ngayKetThucHopDong;
    private boolean gioiTinh;
    private String soDienThoai;
    private String email;
    private String chucVu;
    private String trangThaiLamViec;

    public NhanVien() {
    }

    public NhanVien(String maNhanVien, String cccd, String hoTenNhanVien, LocalDateTime ngaySinh, LocalDateTime ngayBatDauLam, LocalDateTime ngayKetThucHopDong, boolean gioiTinh, String soDienThoai, String email, String chucVu, String trangThaiLamViec) {
        this.maNhanVien = maNhanVien;
        this.cccd = cccd;
        this.hoTenNhanVien = hoTenNhanVien;
        this.ngaySinh = ngaySinh;
        this.ngayBatDauLam = ngayBatDauLam;
        this.ngayKetThucHopDong = ngayKetThucHopDong;
        this.gioiTinh = gioiTinh;
        this.soDienThoai = soDienThoai;
        this.email = email;
        this.chucVu = chucVu;
        this.trangThaiLamViec = trangThaiLamViec;
    }

    public String getMaNhanVien() {
        return maNhanVien;
    }

    public void setMaNhanVien(String maNhanVien) {
        this.maNhanVien = maNhanVien;
    }

    public String getCccd() {
        return cccd;
    }

    public void setCccd(String cccd) {
        this.cccd = cccd;
    }

    public String getHoTenNhanVien() {
        return hoTenNhanVien;
    }

    public void setHoTenNhanVien(String hoTenNhanVien) {
        this.hoTenNhanVien = hoTenNhanVien;
    }

    public LocalDateTime getNgaySinh() {
        return ngaySinh;
    }

    public void setNgaySinh(LocalDateTime ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    public LocalDateTime getNgayBatDauLam() {
        return ngayBatDauLam;
    }

    public void setNgayBatDauLam(LocalDateTime ngayBatDauLam) {
        this.ngayBatDauLam = ngayBatDauLam;
    }

    public LocalDateTime getNgayKetThucHopDong() {
        return ngayKetThucHopDong;
    }

    public void setNgayKetThucHopDong(LocalDateTime ngayKetThucHopDong) {
        this.ngayKetThucHopDong = ngayKetThucHopDong;
    }

    public boolean isGioiTinh() {
        return gioiTinh;
    }

    public void setGioiTinh(boolean gioiTinh) {
        this.gioiTinh = gioiTinh;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getChucVu() {
        return chucVu;
    }

    public void setChucVu(String chucVu) {
        this.chucVu = chucVu;
    }

    public String getTrangThaiLamViec() {
        return trangThaiLamViec;
    }

    public void setTrangThaiLamViec(String trangThaiLamViec) {
        this.trangThaiLamViec = trangThaiLamViec;
    }

    @Override
    public String toString() {
        return hoTenNhanVien;
    }
}
