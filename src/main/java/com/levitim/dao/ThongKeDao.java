package com.levitim.dao;

import java.util.Map;

public interface ThongKeDao {

    // Lễ tân & Quản lý
    double getDoanhThuTheoCa(String maCaLam);
    double getDoanhThuTheoNgay(String yyyyMMdd);

    // Quản lý
    Map<String, Double> getDoanhThuTheoThoiGian(String fromDate, String toDate); // Trả về Doanh Thu từng ngày
    Map<String, Double> getDoanhThuTheoNhanVien(String fromDate, String toDate); // Tên nhân viên - Doanh thu
    Map<String, Double> getDoanhThuTheoLoaiPhong(String fromDate, String toDate); // Loại phòng - Doanh thu
    Map<String, Double> getDoanhThuTheoDichVu(String fromDate, String toDate); // Tên dịch vụ - Doanh thu
}
