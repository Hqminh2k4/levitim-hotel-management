package com.levitim.dto.phieudatphong;

public class PhongDoiDto {
    public String maPhong;
    public String tenPhong;
    public String loaiPhong;
    public double donGiaMoi;
    public double chenhLech;

    public PhongDoiDto() {
    }

    public PhongDoiDto(String maPhong, String tenPhong, String loaiPhong, double donGiaMoi, double chenhLech) {
        this.maPhong = maPhong;
        this.tenPhong = tenPhong;
        this.loaiPhong = loaiPhong;
        this.donGiaMoi = donGiaMoi;
        this.chenhLech = chenhLech;
    }
}

