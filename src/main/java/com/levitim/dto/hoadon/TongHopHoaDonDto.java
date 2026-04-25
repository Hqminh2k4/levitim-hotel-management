package com.levitim.dto.hoadon;

import java.util.ArrayList;
import java.util.List;

public class TongHopHoaDonDto {

    public String maDatPhong;
    public double tienPhong;
    public double tienDichVu;
    public double tienPhuThu;
    public double tienKhuyenMai;
    public String maKhuyenMai;
    public double tienCoc;
    public double tongPhaiThanhToan;
    public List<ChiTietHoaDonDto> details = new ArrayList<>();

    public TongHopHoaDonDto() {
    }
}
