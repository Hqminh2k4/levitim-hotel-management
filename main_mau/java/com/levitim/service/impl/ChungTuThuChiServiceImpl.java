package com.levitim.service.impl;

import com.levitim.config.AppDependencies;
import com.levitim.dao.PhieuChiDao;
import com.levitim.dao.PhieuHoanTienDao;
import com.levitim.dao.PhieuThuDao;
import com.levitim.dto.chungtu.PhieuChiDanhSachDto;
import com.levitim.dto.chungtu.PhieuHoanTienDanhSachDto;
import com.levitim.dto.chungtu.PhieuThuDanhSachDto;
import com.levitim.entity.PhieuChi;
import com.levitim.entity.PhieuHoanTien;
import com.levitim.entity.PhieuThu;
import com.levitim.service.ChungTuThuChiService;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ChungTuThuChiServiceImpl implements ChungTuThuChiService {
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PhieuThuDao phieuThuDao;
    private final PhieuHoanTienDao phieuHoanTienDao;
    private final PhieuChiDao phieuChiDao;

    public ChungTuThuChiServiceImpl() {
        this(AppDependencies.phieuThuDao(), AppDependencies.phieuHoanTienDao(), AppDependencies.phieuChiDao());
    }

    public ChungTuThuChiServiceImpl(PhieuThuDao phieuThuDao, PhieuHoanTienDao phieuHoanTienDao, PhieuChiDao phieuChiDao) {
        this.phieuThuDao = phieuThuDao;
        this.phieuHoanTienDao = phieuHoanTienDao;
        this.phieuChiDao = phieuChiDao;
    }

    @Override
    public List<PhieuThuDanhSachDto> layDanhSachPhieuThu(int gioiHan) {
        List<PhieuThuDanhSachDto> ketQua = new ArrayList<>();
        List<PhieuThu> duLieu = phieuThuDao.findRecent(gioiHan);
        for (PhieuThu phieuThu : duLieu) {
            ketQua.add(new PhieuThuDanhSachDto(
                    phieuThu.layMaPhieuThu(),
                    phieuThu.layMaChiTietPDP(),
                    phieuThu.layMaNhanVienLap(),
                    phieuThu.laySoTienCoc(),
                    phieuThu.layNgayThanhToan() == null ? "---" : phieuThu.layNgayThanhToan().format(DINH_DANG_NGAY_GIO),
                    phieuThu.layGhiChu()
            ));
        }
        return ketQua;
    }

    @Override
    public List<PhieuHoanTienDanhSachDto> layDanhSachPhieuHoan(int gioiHan) {
        List<PhieuHoanTienDanhSachDto> ketQua = new ArrayList<>();
        List<PhieuHoanTien> duLieu = phieuHoanTienDao.findRecent(gioiHan);
        for (PhieuHoanTien phieuHoanTien : duLieu) {
            ketQua.add(new PhieuHoanTienDanhSachDto(
                    phieuHoanTien.layMaPhieuHoanTien(),
                    phieuHoanTien.layMaPhieuThu(),
                    phieuHoanTien.layMaNhanVien(),
                    phieuHoanTien.laySoTienHoan(),
                    phieuHoanTien.layNgayHoan() == null ? "---" : phieuHoanTien.layNgayHoan().format(DINH_DANG_NGAY_GIO),
                    phieuHoanTien.layGhiChu()
            ));
        }
        return ketQua;
    }

    @Override
    public List<PhieuChiDanhSachDto> layDanhSachPhieuChi(int gioiHan) {
        List<PhieuChiDanhSachDto> ketQua = new ArrayList<>();
        List<PhieuChi> duLieu = phieuChiDao.findRecent(gioiHan);
        for (PhieuChi phieuChi : duLieu) {
            ketQua.add(new PhieuChiDanhSachDto(
                    phieuChi.layMaPhieuChi(),
                    phieuChi.layMaChiTietCaLam(),
                    phieuChi.layMaNhanVien(),
                    phieuChi.laySoTienChi(),
                    phieuChi.layNgayChi() == null ? "---" : phieuChi.layNgayChi().format(DINH_DANG_NGAY_GIO),
                    phieuChi.layGhiChu()
            ));
        }
        return ketQua;
    }
}
