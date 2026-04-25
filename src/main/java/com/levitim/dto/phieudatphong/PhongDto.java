package com.levitim.dto.phieudatphong;

public class PhongDto {

    public String maPhong;
    public String tenPhong;
    public String maLoaiPhong;
    public String loaiPhong;
    public String trangThaiSuDung;

    public PhongDto() {
    }

    public PhongDto(String maPhong, String tenPhong, String maLoaiPhong, String loaiPhong, String trangThaiSuDung) {
        this.maPhong = maPhong;
        this.tenPhong = tenPhong;
        this.maLoaiPhong = maLoaiPhong;
        this.loaiPhong = loaiPhong;
        this.trangThaiSuDung = trangThaiSuDung;
    }
}
