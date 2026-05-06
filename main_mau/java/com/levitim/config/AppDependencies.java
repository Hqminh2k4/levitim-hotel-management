package com.levitim.config;

import com.levitim.dao.BangGiaDao;
import com.levitim.dao.CaLamDao;
import com.levitim.dao.ChiTietCaLamDao;
import com.levitim.dao.ChiTietDichVuDao;
import com.levitim.dao.ChiTietPhieuDatPhongDao;
import com.levitim.dao.DichVuDao;
import com.levitim.dao.HoaDonDao;
import com.levitim.dao.KhachHangDao;
import com.levitim.dao.KhuyenMaiDao;
import com.levitim.dao.LoaiPhongDao;
import com.levitim.dao.NhanVienDao;
import com.levitim.dao.PhieuDatPhongDao;
import com.levitim.dao.PhieuChiDao;
import com.levitim.dao.PhieuDoiPhongDao;
import com.levitim.dao.PhieuHoanTienDao;
import com.levitim.dao.PhieuThuDao;
import com.levitim.dao.PhongDao;
import com.levitim.dao.PhuThuDao;
import com.levitim.dao.QuanLyDatPhongDao;
import com.levitim.dao.TaiKhoanDao;
import com.levitim.dao.ThongKeDao;
import com.levitim.dao.TongQuanDao;
import com.levitim.dao.impl.BangGiaDaoImpl;
import com.levitim.dao.impl.CaLamDaoImpl;
import com.levitim.dao.impl.ChiTietCaLamDaoImpl;
import com.levitim.dao.impl.ChiTietDichVuDaoImpl;
import com.levitim.dao.impl.ChiTietPhieuDatPhongDaoImpl;
import com.levitim.dao.impl.DichVuDaoImpl;
import com.levitim.dao.impl.HoaDonDaoImpl;
import com.levitim.dao.impl.KhachHangDaoImpl;
import com.levitim.dao.impl.KhuyenMaiDaoImpl;
import com.levitim.dao.impl.LoaiPhongDaoImpl;
import com.levitim.dao.impl.NhanVienDaoImpl;
import com.levitim.dao.impl.PhieuDatPhongDaoImpl;
import com.levitim.dao.impl.PhieuChiDaoImpl;
import com.levitim.dao.impl.PhieuDoiPhongDaoImpl;
import com.levitim.dao.impl.PhieuHoanTienDaoImpl;
import com.levitim.dao.impl.PhieuThuDaoImpl;
import com.levitim.dao.impl.PhongDaoImpl;
import com.levitim.dao.impl.PhuThuDaoImpl;
import com.levitim.dao.impl.QuanLyDatPhongDaoImpl;
import com.levitim.dao.impl.TaiKhoanDaoImpl;
import com.levitim.dao.impl.ThongKeDaoImpl;
import com.levitim.dao.impl.TongQuanDaoImpl;

public final class AppDependencies {
    private static final TaiKhoanDao TAI_KHOAN_DAO = new TaiKhoanDaoImpl();
    private static final KhachHangDao KHACH_HANG_DAO = new KhachHangDaoImpl();
    private static final NhanVienDao NHAN_VIEN_DAO = new NhanVienDaoImpl();
    private static final HoaDonDao HOA_DON_DAO = new HoaDonDaoImpl();
    private static final BangGiaDao BANG_GIA_DAO = new BangGiaDaoImpl();
    private static final KhuyenMaiDao KHUYEN_MAI_DAO = new KhuyenMaiDaoImpl();
    private static final LoaiPhongDao LOAI_PHONG_DAO = new LoaiPhongDaoImpl();
    private static final PhongDao PHONG_DAO = new PhongDaoImpl();
    private static final PhuThuDao PHU_THU_DAO = new PhuThuDaoImpl();
    private static final TongQuanDao TONG_QUAN_DAO = new TongQuanDaoImpl();
    private static final ChiTietCaLamDao CHI_TIET_CA_LAM_DAO = new ChiTietCaLamDaoImpl();
    private static final ChiTietDichVuDao CHI_TIET_DICH_VU_DAO = new ChiTietDichVuDaoImpl();
    private static final CaLamDao CA_LAM_DAO = new CaLamDaoImpl();
    private static final ThongKeDao THONG_KE_DAO = new ThongKeDaoImpl();
    private static final PhieuDatPhongDao PHIEU_DAT_PHONG_DAO = new PhieuDatPhongDaoImpl();
    private static final PhieuDoiPhongDao PHIEU_DOI_PHONG_DAO = new PhieuDoiPhongDaoImpl();
    private static final PhieuThuDao PHIEU_THU_DAO = new PhieuThuDaoImpl();
    private static final PhieuHoanTienDao PHIEU_HOAN_TIEN_DAO = new PhieuHoanTienDaoImpl();
    private static final PhieuChiDao PHIEU_CHI_DAO = new PhieuChiDaoImpl();
    private static final ChiTietPhieuDatPhongDao CHI_TIET_PHIEU_DAT_PHONG_DAO = new ChiTietPhieuDatPhongDaoImpl();
    private static final DichVuDao DICH_VU_DAO = new DichVuDaoImpl();
    private static final QuanLyDatPhongDao QUAN_LY_DAT_PHONG_DAO =
            new QuanLyDatPhongDaoImpl(PHIEU_DAT_PHONG_DAO, CHI_TIET_PHIEU_DAT_PHONG_DAO);

    private AppDependencies() {
    }

    public static TaiKhoanDao taiKhoanDao() { return TAI_KHOAN_DAO; }
    public static KhachHangDao khachHangDao() { return KHACH_HANG_DAO; }
    public static NhanVienDao nhanVienDao() { return NHAN_VIEN_DAO; }
    public static QuanLyDatPhongDao quanLyDatPhongDao() { return QUAN_LY_DAT_PHONG_DAO; }
    public static HoaDonDao hoaDonDao() { return HOA_DON_DAO; }
    public static BangGiaDao bangGiaDao() { return BANG_GIA_DAO; }
    public static KhuyenMaiDao khuyenMaiDao() { return KHUYEN_MAI_DAO; }
    public static LoaiPhongDao loaiPhongDao() { return LOAI_PHONG_DAO; }
    public static PhongDao phongDao() { return PHONG_DAO; }
    public static PhuThuDao phuThuDao() { return PHU_THU_DAO; }
    public static TongQuanDao tongQuanDao() { return TONG_QUAN_DAO; }
    public static ChiTietCaLamDao chiTietCaLamDao() { return CHI_TIET_CA_LAM_DAO; }
    public static ChiTietDichVuDao chiTietDichVuDao() { return CHI_TIET_DICH_VU_DAO; }
    public static ChiTietPhieuDatPhongDao chiTietPhieuDatPhongDao() { return CHI_TIET_PHIEU_DAT_PHONG_DAO; }
    public static CaLamDao caLamDao() { return CA_LAM_DAO; }
    public static DichVuDao dichVuDao() { return DICH_VU_DAO; }
    public static ThongKeDao thongKeDao() { return THONG_KE_DAO; }
    public static PhieuDoiPhongDao phieuDoiPhongDao() { return PHIEU_DOI_PHONG_DAO; }
    public static PhieuThuDao phieuThuDao() { return PHIEU_THU_DAO; }
    public static PhieuHoanTienDao phieuHoanTienDao() { return PHIEU_HOAN_TIEN_DAO; }
    public static PhieuChiDao phieuChiDao() { return PHIEU_CHI_DAO; }
}
