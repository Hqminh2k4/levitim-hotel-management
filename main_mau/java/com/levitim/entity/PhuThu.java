package com.levitim.entity;

public class PhuThu {
    private String maPhuThu;
    private String tenPhuThu;
    private String maLoaiPhong;
    private String loaiPhuThu; // VaoSom, RaMuon, HuHongDoDac
    private double donGia;
    private String ghiChu;

    public PhuThu() {
    }

    public PhuThu(String maPhuThu, String tenPhuThu, String maLoaiPhong, String loaiPhuThu, double donGia, String ghiChu) {
        this.maPhuThu = maPhuThu;
        this.tenPhuThu = tenPhuThu;
        this.maLoaiPhong = maLoaiPhong;
        this.loaiPhuThu = loaiPhuThu;
        this.donGia = donGia;
        this.ghiChu = ghiChu;
    }

    public String getMaPhuThu() {
        return maPhuThu;
    }

    public void setMaPhuThu(String maPhuThu) {
        this.maPhuThu = maPhuThu;
    }

    public String getTenPhuThu() {
        return tenPhuThu;
    }

    public void setTenPhuThu(String tenPhuThu) {
        this.tenPhuThu = tenPhuThu;
    }

    public String getMaLoaiPhong() {
        return maLoaiPhong;
    }

    public void setMaLoaiPhong(String maLoaiPhong) {
        this.maLoaiPhong = maLoaiPhong;
    }

    public String getLoaiPhuThu() {
        return loaiPhuThu;
    }

    public void setLoaiPhuThu(String loaiPhuThu) {
        this.loaiPhuThu = loaiPhuThu;
    }

    public double getDonGia() {
        return donGia;
    }

    public void setDonGia(double donGia) {
        this.donGia = donGia;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}
