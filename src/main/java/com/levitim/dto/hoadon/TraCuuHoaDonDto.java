package com.levitim.dto.hoadon;

import java.sql.Timestamp;

public class TraCuuHoaDonDto {
    private String maHoaDon;
    private String tenKhachHang;
    private String sdt;
    private Timestamp ngayLap;
    private double tongTien;
    private String hinhThucThanhToan;
    private String nguoiLap;

    public TraCuuHoaDonDto() {}

    public TraCuuHoaDonDto(String maHoaDon, String tenKhachHang, String sdt, Timestamp ngayLap, double tongTien, String hinhThucThanhToan, String nguoiLap) {
        this.maHoaDon = maHoaDon;
        this.tenKhachHang = tenKhachHang;
        this.sdt = sdt;
        this.ngayLap = ngayLap;
        this.tongTien = tongTien;
        this.hinhThucThanhToan = hinhThucThanhToan;
        this.nguoiLap = nguoiLap;
    }

    public String getMaHoaDon() { return maHoaDon; }
    public String getTenKhachHang() { return tenKhachHang; }
    public String getSdt() { return sdt; }
    public Timestamp getNgayLap() { return ngayLap; }
    public double getTongTien() { return tongTien; }
    public String getHinhThucThanhToan() { return hinhThucThanhToan; }
    public String getNguoiLap() { return nguoiLap; }
}
