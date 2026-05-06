package com.levitim.entity;

public class BangGia {
    private String maBangGia;
    private String maLoaiPhong;
    private String loaiThue; // NghiGio, NghiDem
    private double donGia;

    public BangGia() {
    }

    public BangGia(String maBangGia, String maLoaiPhong, String loaiThue, double donGia) {
        this.maBangGia = maBangGia;
        this.maLoaiPhong = maLoaiPhong;
        this.loaiThue = loaiThue;
        this.donGia = donGia;
    }

    public String getMaBangGia() {
        return maBangGia;
    }

    public void setMaBangGia(String maBangGia) {
        this.maBangGia = maBangGia;
    }

    public String getMaLoaiPhong() {
        return maLoaiPhong;
    }

    public void setMaLoaiPhong(String maLoaiPhong) {
        this.maLoaiPhong = maLoaiPhong;
    }

    public String getLoaiThue() {
        return loaiThue;
    }

    public void setLoaiThue(String loaiThue) {
        this.loaiThue = loaiThue;
    }

    public double getDonGia() {
        return donGia;
    }

    public void setDonGia(double donGia) {
        this.donGia = donGia;
    }
}
