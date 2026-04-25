package com.levitim.dao;

import com.levitim.dto.hoadon.TongHopHoaDonDto;
import com.levitim.dto.hoadon.DichVuTheoPhongDto;
import com.levitim.dto.hoadon.TienPhongTheoPhongDto;

public interface HoaDonDao {

    TongHopHoaDonDto getInvoiceSummary(String maPhieuDatPhong);
    TongHopHoaDonDto getInvoiceSummary(String maPhieuDatPhong, String maKhuyenMaiNhap);

    boolean saveFinalInvoice(String maPhieuDatPhong, String hinhThucThanhToan, String maChiTietCaLam, double totalAmountCashed);
    boolean saveFinalInvoice(String maPhieuDatPhong, String hinhThucThanhToan, String maChiTietCaLam, double totalAmountCashed, String maKhuyenMaiNhap);
    boolean saveNoShowInvoice(String maPhieuDatPhong, String maPhong, String maChiTietCaLam, boolean allRooms);

    java.util.List<com.levitim.dto.hoadon.TraCuuHoaDonDto> searchHoaDon(String keyword, String fromDate, String toDate);

    java.util.List<DichVuTheoPhongDto> getDichVuTheoPhong(String maPhieuDatPhong);
    java.util.List<TienPhongTheoPhongDto> getTienPhongTheoPhong(String maPhieuDatPhong);
}
