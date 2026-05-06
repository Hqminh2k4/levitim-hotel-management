package com.levitim.entity;

import java.time.LocalDateTime;

public class ChiTietDichVu {
    private String maChiTietPhieuDatPhong;
    private String maDichVu;
    private int soLuong;
    private LocalDateTime thoiDiemSuDung;
    private String ghiChu;

    public ChiTietDichVu() {
    }

    public ChiTietDichVu(String maChiTietPhieuDatPhong, String maDichVu, int soLuong, LocalDateTime thoiDiemSuDung, String ghiChu) {
        this.maChiTietPhieuDatPhong = maChiTietPhieuDatPhong;
        this.maDichVu = maDichVu;
        this.soLuong = soLuong;
        this.thoiDiemSuDung = thoiDiemSuDung;
        this.ghiChu = ghiChu;
    }

    public String getMaChiTietPhieuDatPhong() {
        return maChiTietPhieuDatPhong;
    }

    public void setMaChiTietPhieuDatPhong(String maChiTietPhieuDatPhong) {
        this.maChiTietPhieuDatPhong = maChiTietPhieuDatPhong;
    }

    public String getMaDichVu() {
        return maDichVu;
    }

    public void setMaDichVu(String maDichVu) {
        this.maDichVu = maDichVu;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        this.soLuong = soLuong;
    }

    public LocalDateTime getThoiDiemSuDung() {
        return thoiDiemSuDung;
    }

    public void setThoiDiemSuDung(LocalDateTime thoiDiemSuDung) {
        this.thoiDiemSuDung = thoiDiemSuDung;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}