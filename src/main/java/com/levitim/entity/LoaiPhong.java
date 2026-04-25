package com.levitim.entity;

public class LoaiPhong {
    private String maLoaiPhong;
    private String tenLoaiPhong;
    private int soLuongKhachToiDa;
    private boolean trangThaiKinhDoanh;

    public LoaiPhong() {
    }

    public LoaiPhong(String maLoaiPhong, String tenLoaiPhong, int soLuongKhachToiDa, boolean trangThaiKinhDoanh) {
        this.maLoaiPhong = maLoaiPhong;
        this.tenLoaiPhong = tenLoaiPhong;
        this.soLuongKhachToiDa = soLuongKhachToiDa;
        this.trangThaiKinhDoanh = trangThaiKinhDoanh;
    }

    public String getMaLoaiPhong() {
        return maLoaiPhong;
    }

    public void setMaLoaiPhong(String maLoaiPhong) {
        this.maLoaiPhong = maLoaiPhong;
    }

    public String getTenLoaiPhong() {
        return tenLoaiPhong;
    }

    public void setTenLoaiPhong(String tenLoaiPhong) {
        this.tenLoaiPhong = tenLoaiPhong;
    }

    public int getSoLuongKhachToiDa() {
        return soLuongKhachToiDa;
    }

    public void setSoLuongKhachToiDa(int soLuongKhachToiDa) {
        this.soLuongKhachToiDa = soLuongKhachToiDa;
    }

    public boolean isTrangThaiKinhDoanh() {
        return trangThaiKinhDoanh;
    }

    public void setTrangThaiKinhDoanh(boolean trangThaiKinhDoanh) {
        this.trangThaiKinhDoanh = trangThaiKinhDoanh;
    }
}
