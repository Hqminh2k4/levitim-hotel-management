package com.levitim.service;

import com.levitim.dao.ChiTietPhieuDatPhongDao;
import com.levitim.dao.DichVuDao;
import com.levitim.config.AppDependencies;
import com.levitim.entity.DichVu;
import java.util.List;

public class DatPhongDichVuService {
    private final DichVuDao dichVuDao;
    private final ChiTietPhieuDatPhongDao chiTietPhieuDatPhongDao;

    public DatPhongDichVuService() {
        this(AppDependencies.dichVuDao(), AppDependencies.chiTietPhieuDatPhongDao());
    }

    public DatPhongDichVuService(DichVuDao dichVuDao, ChiTietPhieuDatPhongDao chiTietPhieuDatPhongDao) {
        this.dichVuDao = dichVuDao;
        this.chiTietPhieuDatPhongDao = chiTietPhieuDatPhongDao;
    }

    public List<DichVu> getAllActiveServices() {
        return dichVuDao.findActiveServices();
    }

    public String getMaChiTietPhieuDatPhong(String maPhieuDatPhong, String maPhong) {
        return chiTietPhieuDatPhongDao.findIdByMaPhieuDatPhongAndMaPhong(maPhieuDatPhong, maPhong);
    }
}
