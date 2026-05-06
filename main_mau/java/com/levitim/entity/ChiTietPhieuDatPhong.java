package com.levitim.entity;

public class ChiTietPhieuDatPhong {
    private String maChiTietPhieuDatPhong;
    private String maPhieuDatPhong;
    private String maPhong;
    private String maKhachHang;
    private double donGiaDat;
    private String trangThaiCTPDP;
    private java.time.LocalDateTime thoiGianNhanPhongThucTe;
    private java.time.LocalDateTime thoiGianTraPhongThucTe;

    public ChiTietPhieuDatPhong() {
    }

    public ChiTietPhieuDatPhong(String maChiTietPhieuDatPhong, String maPhieuDatPhong, String maPhong, String maKhachHang, double donGiaDat, String trangThaiCTPDP, java.time.LocalDateTime thoiGianNhanPhongThucTe, java.time.LocalDateTime thoiGianTraPhongThucTe) {
        this.maChiTietPhieuDatPhong = maChiTietPhieuDatPhong;
        this.maPhieuDatPhong = maPhieuDatPhong;
        this.maPhong = maPhong;
        this.maKhachHang = maKhachHang;
        this.donGiaDat = donGiaDat;
        this.trangThaiCTPDP = trangThaiCTPDP;
        this.thoiGianNhanPhongThucTe = thoiGianNhanPhongThucTe;
        this.thoiGianTraPhongThucTe = thoiGianTraPhongThucTe;
    }

    public String getMaChiTietPhieuDatPhong() {
        return maChiTietPhieuDatPhong;
    }

    public void setMaChiTietPhieuDatPhong(String maChiTietPhieuDatPhong) {
        this.maChiTietPhieuDatPhong = maChiTietPhieuDatPhong;
    }

    public String getMaPhieuDatPhong() {
        return maPhieuDatPhong;
    }

    public void setMaPhieuDatPhong(String maPhieuDatPhong) {
        this.maPhieuDatPhong = maPhieuDatPhong;
    }

    public String getMaPhong() {
        return maPhong;
    }

    public void setMaPhong(String maPhong) {
        this.maPhong = maPhong;
    }

    public String getMaKhachHang() {
        return maKhachHang;
    }

    public void setMaKhachHang(String maKhachHang) {
        this.maKhachHang = maKhachHang;
    }

    public double getDonGiaDat() {
        return donGiaDat;
    }

    public void setDonGiaDat(double donGiaDat) {
        this.donGiaDat = donGiaDat;
    }

    public String getTrangThaiCTPDP() {
        return trangThaiCTPDP;
    }

    public void setTrangThaiCTPDP(String trangThaiCTPDP) {
        this.trangThaiCTPDP = trangThaiCTPDP;
    }

    public java.time.LocalDateTime getThoiGianNhanPhongThucTe() {
        return thoiGianNhanPhongThucTe;
    }

    public void setThoiGianNhanPhongThucTe(java.time.LocalDateTime thoiGianNhanPhongThucTe) {
        this.thoiGianNhanPhongThucTe = thoiGianNhanPhongThucTe;
    }

    public java.time.LocalDateTime getThoiGianTraPhongThucTe() {
        return thoiGianTraPhongThucTe;
    }

    public void setThoiGianTraPhongThucTe(java.time.LocalDateTime thoiGianTraPhongThucTe) {
        this.thoiGianTraPhongThucTe = thoiGianTraPhongThucTe;
    }
}
