package com.levitim.entity;

import java.time.LocalDateTime;

public class CauHinhTienDinhMucCa {
    private String maCauHinh;
    private double soTienDinhMuc;
    private LocalDateTime ngayApDung;
    private LocalDateTime ngayKetThuc; // Nullable
    private boolean trangThai;
    private String ghiChu;

    public CauHinhTienDinhMucCa() {
    }

    public CauHinhTienDinhMucCa(String maCauHinh, double soTienDinhMuc, LocalDateTime ngayApDung, LocalDateTime ngayKetThuc, boolean trangThai, String ghiChu) {
        this.maCauHinh = maCauHinh;
        this.soTienDinhMuc = soTienDinhMuc;
        this.ngayApDung = ngayApDung;
        this.ngayKetThuc = ngayKetThuc;
        this.trangThai = trangThai;
        this.ghiChu = ghiChu;
    }

    public String getMaCauHinh() {
        return maCauHinh;
    }

    public void setMaCauHinh(String maCauHinh) {
        this.maCauHinh = maCauHinh;
    }

    public double getSoTienDinhMuc() {
        return soTienDinhMuc;
    }

    public void setSoTienDinhMuc(double soTienDinhMuc) {
        this.soTienDinhMuc = soTienDinhMuc;
    }

    public LocalDateTime getNgayApDung() {
        return ngayApDung;
    }

    public void setNgayApDung(LocalDateTime ngayApDung) {
        this.ngayApDung = ngayApDung;
    }

    public LocalDateTime getNgayKetThuc() {
        return ngayKetThuc;
    }

    public void setNgayKetThuc(LocalDateTime ngayKetThuc) {
        this.ngayKetThuc = ngayKetThuc;
    }

    public boolean isTrangThai() {
        return trangThai;
    }

    public void setTrangThai(boolean trangThai) {
        this.trangThai = trangThai;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}
