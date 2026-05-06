package com.levitim.service;

import com.levitim.dto.chungtu.PhieuChiDanhSachDto;
import com.levitim.dto.chungtu.PhieuHoanTienDanhSachDto;
import com.levitim.dto.chungtu.PhieuThuDanhSachDto;

import java.util.List;

public interface ChungTuThuChiService {
    List<PhieuThuDanhSachDto> layDanhSachPhieuThu(int gioiHan);

    List<PhieuHoanTienDanhSachDto> layDanhSachPhieuHoan(int gioiHan);

    List<PhieuChiDanhSachDto> layDanhSachPhieuChi(int gioiHan);
}
