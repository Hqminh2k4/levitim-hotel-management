USE master;
GO

IF EXISTS (SELECT name FROM sys.databases WHERE name = N'QuanLyKhachSan')
BEGIN
    ALTER DATABASE QuanLyKhachSan SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE QuanLyKhachSan;
END
GO

CREATE DATABASE QuanLyKhachSan;
GO

USE QuanLyKhachSan;
GO


-- LoaiPhong
CREATE TABLE LoaiPhong (
    maLoaiPhong        VARCHAR(20)   PRIMARY KEY,
    tenLoaiPhong       NVARCHAR(100) NOT NULL,
    soLuongKhachToiDa  INT           NOT NULL CHECK (soLuongKhachToiDa >= 1),
    trangThaiKinhDoanh BIT           DEFAULT 1
);

-- Phong
CREATE TABLE Phong (
    maPhong   VARCHAR(10)  PRIMARY KEY,
    tenPhong  NVARCHAR(50) NOT NULL,
    loaiPhong VARCHAR(20)  NOT NULL REFERENCES LoaiPhong(maLoaiPhong),
    trangThai NVARCHAR(50) NOT NULL DEFAULT N'PhongTrong'
        CHECK (trangThai IN (
            N'PhongDaDat', N'PhongTrong', N'PhongDangSuDung',
            N'PhongChuaDon', N'PhongDangDon', N'PhongBaoTri'
        ))
);

-- BangGia
CREATE TABLE BangGia (
    maBangGia   VARCHAR(20)    PRIMARY KEY,
    maLoaiPhong VARCHAR(20)    NOT NULL REFERENCES LoaiPhong(maLoaiPhong),
    loaiThue    NVARCHAR(20)   NOT NULL CHECK (loaiThue IN (N'NghiGio', N'NghiDem', N'NghiNgay')),
    donGia      DECIMAL(18, 2) NOT NULL CHECK (donGia >= 0)
);

-- DichVu
CREATE TABLE DichVu (
    maDichVu           VARCHAR(20)    PRIMARY KEY,
    tenDichVu          NVARCHAR(100)  NOT NULL,
    donGia             DECIMAL(18, 2) NOT NULL CHECK (donGia >= 0),
    trangThai          NVARCHAR(50)   CHECK (trangThai IN (N'ConHang', N'HetHang', N'SapHetHang')),
    soLuongTonKho      INT            NOT NULL DEFAULT 0 CHECK (soLuongTonKho >= 0),
    trangThaiKinhDoanh BIT            DEFAULT 1
);

-- KhuyenMai
CREATE TABLE KhuyenMai (
    maKhuyenMai       VARCHAR(20)    PRIMARY KEY,
    tenKhuyenMai      NVARCHAR(200)  NOT NULL,
    ngayApDung        DATETIME       NOT NULL,
    ngayKetThuc       DATETIME       NOT NULL,
    phanTramGiamGia   FLOAT          NOT NULL CHECK (phanTramGiamGia >= 0 AND phanTramGiamGia <= 100),
    dieuKienApDung    NVARCHAR(MAX),
    trangThaiPhatHanh BIT            DEFAULT 1
);

-- NhanVien
CREATE TABLE NhanVien (
    maNhanVien         VARCHAR(20)   PRIMARY KEY,
    cccd               VARCHAR(12)   NOT NULL UNIQUE,
    hoTenNhanVien      NVARCHAR(100) NOT NULL,
    ngaySinh           DATETIME      NOT NULL,
    ngayBatDauLam      DATETIME      NOT NULL,
    ngayKetThucHopDong DATETIME      NULL,
    gioiTinh           BIT           NOT NULL,
    soDienThoai        VARCHAR(10)   NOT NULL UNIQUE,
    email              VARCHAR(100)  NOT NULL UNIQUE,
    chucVu             NVARCHAR(50)  NOT NULL CHECK (chucVu IN (N'QuanLy', N'LeTan', N'BaoVe', N'BuongPhong')),
    trangThaiLamViec   NVARCHAR(50)  NOT NULL DEFAULT N'DangLamViec'
        CHECK (trangThaiLamViec IN (N'ThoiViec', N'DangLamViec'))
);

-- TaiKhoan
CREATE TABLE TaiKhoan (
    maTaiKhoan  VARCHAR(20)  PRIMARY KEY,
    maNhanVien  VARCHAR(20)  NOT NULL REFERENCES NhanVien(maNhanVien),
    vaiTro      NVARCHAR(20) NOT NULL CHECK (vaiTro IN (N'QuanLy', N'LeTan')),
    tenDangNhap VARCHAR(50)  NOT NULL UNIQUE,
    matKhau     VARCHAR(255) NOT NULL,
    trangThai   BIT          DEFAULT 1
);

-- KhachHang
CREATE TABLE KhachHang (
    maKH        VARCHAR(20)   PRIMARY KEY,
    hoTenKH     NVARCHAR(100) NOT NULL,
    cccd        VARCHAR(15)   NOT NULL UNIQUE,
    soDienThoai VARCHAR(15)   NOT NULL UNIQUE,
    diaChi      NVARCHAR(255),
    gioiTinh    BIT,
    ngaySinh    DATETIME      NULL,
    quocTich    NVARCHAR(50)  DEFAULT N'Viet Nam'
);

-- PhieuDatPhong
CREATE TABLE PhieuDatPhong (
    maPhieuDatPhong         VARCHAR(20)   PRIMARY KEY,
    ngayDat                 DATETIME      NOT NULL DEFAULT GETDATE(),
    thoiGianNhanDuKien      DATETIME      NOT NULL,
    thoiGianTraDuKien       DATETIME      NOT NULL,

    khachHangDaiDien        VARCHAR(20)   NOT NULL REFERENCES KhachHang(maKH),
    soNguoi                 INT           NOT NULL DEFAULT 1 CHECK (soNguoi >= 1),
    ghiChu                  NVARCHAR(MAX),
    trangThai               NVARCHAR(20)  NOT NULL DEFAULT N'ChoNhanPhong'
        CHECK (trangThai IN (N'ChoNhanPhong', N'DaHuy', N'HoanTatNhanPhong', N'HoanTatTraPhong')),
    CONSTRAINT CK_ThoiGianDatPhong CHECK (
        thoiGianNhanDuKien < thoiGianTraDuKien)
);

-- PhuThu
CREATE TABLE PhuThu (
    maPhuThu    VARCHAR(20)    PRIMARY KEY,
    tenPhuThu   NVARCHAR(100)  NOT NULL,
    maLoaiPhong VARCHAR(20)    NOT NULL REFERENCES LoaiPhong(maLoaiPhong),
    loaiPhuThu  NVARCHAR(30)   NOT NULL CHECK (loaiPhuThu IN (N'VaoSom', N'RaMuon', N'HuHongDoDac')),
    donGia      DECIMAL(18, 2) NOT NULL CHECK (donGia >= 0),
    ghiChu      NVARCHAR(MAX)
);

-- CaLam
CREATE TABLE CaLam (
    maCaLam   VARCHAR(20) PRIMARY KEY,
    gioNhanCa DATETIME    NOT NULL,
    gioKetCa  DATETIME    NOT NULL,
    trangThai BIT         DEFAULT 1
);

-- CauHinhTienDinhMucCa
CREATE TABLE CauHinhTienDinhMucCa (
    maCauHinh     VARCHAR(20)    PRIMARY KEY,
    soTienDinhMuc DECIMAL(18, 2) NOT NULL CHECK (soTienDinhMuc >= 0),
    ngayApDung    DATETIME       NOT NULL,
    ngayKetThuc   DATETIME       NULL,
    trangThai     BIT            NOT NULL DEFAULT 1,
    ghiChu        NVARCHAR(MAX)
);

-- ChiTietCaLam
CREATE TABLE ChiTietCaLam (
    maChiTietCaLam         VARCHAR(20)    PRIMARY KEY,
    maCaLam                VARCHAR(20)    NOT NULL REFERENCES CaLam(maCaLam),
    maNhanVien             VARCHAR(20)    NOT NULL REFERENCES NhanVien(maNhanVien),
    ngayLam                DATETIME       NOT NULL,
    maCauHinhTienDinhMucCa VARCHAR(20)    NOT NULL REFERENCES CauHinhTienDinhMucCa(maCauHinh),
    thoiGianMoCaThucTe     DATETIME       NULL,
    thoiGianKetCaThucTe    DATETIME       NULL,
    soTienMoCa             DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (soTienMoCa >= 0),
    soTienMoCaThucTe       DECIMAL(18, 2) NULL CHECK (soTienMoCaThucTe >= 0),
    soTienThuTienMat       DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (soTienThuTienMat >= 0),
    soTienThuChuyenKhoan   DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (soTienThuChuyenKhoan >= 0),
    soTienChiTienMat       DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (soTienChiTienMat >= 0),
    soTienChiChuyenKhoan   DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (soTienChiChuyenKhoan >= 0),
    soTienNopKet           DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (soTienNopKet >= 0),
    soTienQuy              DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (soTienQuy >= 0),
    ---soTienQuy = soTienMoCaThucTe + soTienThuTienMat - soTienChiTienMat - soTienNopKet---
    tienDoanhThuCa       DECIMAL(18,2) NOT NULL DEFAULT 0 CHECK (tienDoanhThuCa >= 0),
    ---tienDoanhThuCa = soTienThuTienMat + soTienThuChuyenKhoan - soTienChiTienMat - soTienChiChuyenKhoan - soTienDinhMuc---
    soTienChenhLech      DECIMAL(18,2) NOT NULL DEFAULT 0,
    ---soTienChenh = soTienQuy - soTienMoCaThucTe---
    ghiChu                 NVARCHAR(MAX),
    UNIQUE (maCaLam, maNhanVien, ngayLam, maCauHinhTienDinhMucCa),
    CONSTRAINT CK_ThoiGianCaLam CHECK (
        thoiGianMoCaThucTe IS NULL
        OR thoiGianKetCaThucTe IS NULL
        OR thoiGianMoCaThucTe < thoiGianKetCaThucTe
    )
);
-- ChiTietPhieuDatPhong
CREATE TABLE ChiTietPhieuDatPhong (
    maChiTietPhieuDatPhong VARCHAR(20)    PRIMARY KEY,
    maPhieuDatPhong        VARCHAR(20)    NOT NULL REFERENCES PhieuDatPhong(maPhieuDatPhong),
    maPhong                VARCHAR(10)    NOT NULL REFERENCES Phong(maPhong),
    maKhachHang            VARCHAR(20)    NULL REFERENCES KhachHang(maKH),
    donGiaDat              DECIMAL(18, 2) NOT NULL CHECK (donGiaDat >= 0),
    trangThaiCTPDP         VARCHAR(20)    NOT NULL DEFAULT N'ChoNhanPhong'
    CHECK (trangThaiCTPDP IN (N'ChoNhanPhong',N'DaNhanPhong',N'DangLuuTru',N'DaTraPhong',N'DaHuy',N'VangMat')),
    thoiGianNhanPhongThucTe DATETIME      NULL,
    thoiGianTraPhongThucTe  DATETIME      NULL,
);
-- PhieuThu
CREATE TABLE PhieuThu (
    maPhieuThu          VARCHAR(20)    PRIMARY KEY,
    maNhanVienLap       VARCHAR(20)    NOT NULL REFERENCES NhanVien(maNhanVien),
    maChiTietPDP        VARCHAR(20)    NOT NULL REFERENCES ChiTietPhieuDatPhong(maChiTietPhieuDatPhong),
    soTienCoc           DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (soTienCoc >= 0),
    ngayThanhToan       DATETIME       NOT NULL DEFAULT GETDATE(),
    phuongThucThanhToan NVARCHAR(20)   NOT NULL CHECK (phuongThucThanhToan IN (N'TienMat', N'ChuyenKhoan')),
    ghiChu              NVARCHAR(MAX)
);

-- PhieuDoiPhong (nhật ký đổi phòng trong thời gian lưu trú/đặt phòng)
IF OBJECT_ID('dbo.PhieuDoiPhong', 'U') IS NULL
BEGIN
CREATE TABLE PhieuDoiPhong (
    maPhieuDoiPhong     VARCHAR(20)    PRIMARY KEY,
    maPhieuDatPhong     VARCHAR(20)    NOT NULL REFERENCES PhieuDatPhong(maPhieuDatPhong),
    maChiTietPDP        VARCHAR(20)    NOT NULL REFERENCES ChiTietPhieuDatPhong(maChiTietPhieuDatPhong),
    phongCu             VARCHAR(10)    NOT NULL REFERENCES Phong(maPhong),
    phongMoi            VARCHAR(10)    NOT NULL REFERENCES Phong(maPhong),
    donGiaCu            DECIMAL(18, 2) NOT NULL CHECK (donGiaCu >= 0),
    donGiaMoi           DECIMAL(18, 2) NOT NULL CHECK (donGiaMoi >= 0),
    phuongThucThanhToan NVARCHAR(20)   NULL CHECK (phuongThucThanhToan IN (N'TienMat', N'ChuyenKhoan', N'KhongThuThem')),
    ghiChu              NVARCHAR(MAX),
    thoiDiemTao         DATETIME       NOT NULL DEFAULT GETDATE(),
    maNhanVien          VARCHAR(20)    NULL REFERENCES NhanVien(maNhanVien)
);
END;

-- HoaDon
CREATE TABLE HoaDon (
    maHoaDon            VARCHAR(20)    PRIMARY KEY,
    ngayLap             DATETIME       NOT NULL DEFAULT GETDATE(),
    maChiTietCaLam      VARCHAR(20)    NOT NULL REFERENCES ChiTietCaLam(maChiTietCaLam),
    maPhieuDatPhong       VARCHAR(20)  NULL REFERENCES PhieuDatPhong(maPhieuDatPhong),
    maChiTietPDP        VARCHAR(20)    NULL REFERENCES ChiTietPhieuDatPhong(maChiTietPhieuDatPhong),
    ngayThanhToan       DATETIME       NULL,
    maKhuyenMai           VARCHAR(20)  NULL REFERENCES KhuyenMai(maKhuyenMai),
    tienPhuThu          DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (tienPhuThu >= 0),
    phuongThucThanhToan NVARCHAR(20)   CHECK (phuongThucThanhToan IN (N'TienMat', N'ChuyenKhoan')),
    ghiChu              NVARCHAR(MAX),
    tongTien            DECIMAL(18, 2) NOT NULL DEFAULT 0,
);

-- PhieuChi
CREATE TABLE PhieuChi (
    maPhieuChi     VARCHAR(20)    PRIMARY KEY,
    maChiTietCaLam VARCHAR(20)    NOT NULL REFERENCES ChiTietCaLam(maChiTietCaLam),
    maNhanVien      VARCHAR(20)    NOT NULL REFERENCES NhanVien(maNhanVien),
    soTienChi      DECIMAL(18, 2) NOT NULL CHECK (soTienChi >= 0),
    ngayChi        DATETIME       NOT NULL DEFAULT GETDATE(),
    phuongThucChi  NVARCHAR(20)   NOT NULL CHECK (phuongThucChi IN (N'TienMat', N'ChuyenKhoan')),
    ghiChu         NVARCHAR(MAX)
);


-- ChiTietDichVu
CREATE TABLE ChiTietDichVu (
    maChiTietPhieuDatPhong VARCHAR(20) NOT NULL REFERENCES ChiTietPhieuDatPhong(maChiTietPhieuDatPhong),
    maDichVu               VARCHAR(20) NOT NULL REFERENCES DichVu(maDichVu),
    soLuong                INT         NOT NULL CHECK (soLuong >= 1),
    thoiDiemSuDung         DATETIME    NOT NULL,
    ghiChu                 NVARCHAR(MAX),
    PRIMARY KEY (maChiTietPhieuDatPhong, maDichVu, thoiDiemSuDung)
);

-- ChiTietHoaDon
CREATE TABLE ChiTietHoaDon (
    maChiTietHoaDon VARCHAR(20)    PRIMARY KEY,
    maHoaDon        VARCHAR(20)    NOT NULL REFERENCES HoaDon(maHoaDon),
    hangMuc         NVARCHAR(20)   NOT NULL CHECK (hangMuc IN (N'TienPhong', N'TienDichVu', N'TienCoc')),
    moTa            NVARCHAR(255),
    donGia          DECIMAL(18, 2) NOT NULL CHECK (donGia >= 0),
    soLuong         INT            NOT NULL CHECK (soLuong >= 1),
    tienThueVAT     DECIMAL(18, 2) NOT NULL DEFAULT 0 CHECK (tienThueVAT >= 0),
    thanhTien       DECIMAL(18, 2) NOT NULL
);

-- PhieuHoanTien
CREATE TABLE PhieuHoanTien (
    maPhieuHoanTien VARCHAR(20)    PRIMARY KEY,
    maNhanVien      VARCHAR(20)    NOT NULL REFERENCES NhanVien(maNhanVien),
    maPhieuThu      VARCHAR(20)    NOT NULL REFERENCES PhieuThu(maPhieuThu),
    soTienHoan      DECIMAL(18, 2) NOT NULL CHECK (soTienHoan >= 0),
    ngayHoan        DATETIME       NOT NULL DEFAULT GETDATE(),
    phuongThucHoan  NVARCHAR(20)   NOT NULL CHECK (phuongThucHoan IN (N'TienMat', N'ChuyenKhoan')),
    ghiChu          NVARCHAR(MAX)
);

GO


--- Đổ data mẫu ---
/*
╔══════════════════════════════════════════════════════════════════════════════════╗
║          SCRIPT SINH DỮ LIỆU MẪU – HỆ THỐNG QUẢN LÝ KHÁCH SẠN LEVITIM          ║
║          Khách sạn: LeViTim  |  Database: QuanLyKhachSan                        ║
╚══════════════════════════════════════════════════════════════════════════════════╝

  Dữ liệu trải đều từ tháng 10/2023 đến tháng 06/2027

  THỐNG KÊ SỐ LƯỢNG RECORDS:
  ┌──────────────────────────┬─────────┐
  │ Bảng                     │ Records │
  ├──────────────────────────┼─────────┤
  │ LoaiPhong                │       5 │
  │ Phong                    │      30 │
  │ BangGia                  │      15 │
  │ DichVu                   │      20 │
  │ KhuyenMai                │      10 │
  │ NhanVien                 │       6 │
  │ TaiKhoan                 │       4 │
  │ KhachHang                │     100 │
  │ PhieuDatPhong            │     100 │
  │ PhuThu                   │      15 │
  │ CaLam                    │      12 │
  │ CauHinhTienDinhMucCa     │       5 │
  │ ChiTietCaLam             │      25 │
  │ HoaDon                   │     300 │
  │ PhieuChi                 │      50 │
  │ PhieuThu                 │     100 │
  │ ChiTietPhieuDatPhong     │     106 │
  │ ChiTietDichVu            │      98 │
  │ ChiTietHoaDon            │     371 │
  │ PhieuHoanTien            │       5 │
  └──────────────────────────┴─────────┘

  ══════════════════════════════════════════════════════════════════════════════
  DANH SÁCH TÀI KHOẢN ĐĂNG NHẬP
  ┌─────────┬─────────────────────────┬────────────┬──────────────┬──────────┐
  │ MaTK    │ Họ tên nhân viên        │ Vai trò    │ Tên đăng nhập│ Mật khẩu│
  ├─────────┼─────────────────────────┼────────────┼──────────────┼──────────┤
  │ TK001   │ Nguyễn Văn Quản         │ QuanLy     │ admin        │ 123456   │
  │ TK002   │ Trần Thị Lê Tân A       │ LeTan      │ letan1       │ 123456   │
  │ TK003   │ Phạm Văn Lê Tân B       │ LeTan      │ letan2       │ 123456   │
  │ TK004   │ Hoàng Thị Lê Tân C      │ LeTan      │ letan3       │ 123456   │
  └─────────┴─────────────────────────┴────────────┴──────────────┴──────────┘
  ══════════════════════════════════════════════════════════════════════════════

  MÔ HÌNH GIÁ PHÒNG (BangGia):
  ┌─────────────────┬──────────────┬─────────────┬───────────────┐
  │ Loại phòng      │ Nghỉ Giờ     │ Nghỉ Đêm    │ Nghỉ Ngày     │
  ├─────────────────┼──────────────┼─────────────┼───────────────┤
  │ Standard  (LP001)│ 150.000 đ/h │ 350.000 đ   │ 280.000 đ     │
  │ Superior  (LP002)│ 200.000 đ/h │ 450.000 đ   │ 380.000 đ     │
  │ Deluxe    (LP003)│ 280.000 đ/h │ 650.000 đ   │ 550.000 đ     │
  │ Suite     (LP004)│ 400.000 đ/h │ 950.000 đ   │ 800.000 đ     │
  │ VIP       (LP005)│ 600.000 đ/h │1.500.000 đ  │1.200.000 đ    │
  └─────────────────┴──────────────┴─────────────┴───────────────┘

  CA LÀM (12 ca – 4 khung giờ × 3 ca/khung):
    Khung 1: CA001(06:00–14:00)  CA002(14:00–22:00)  CA003(22:00–06:00)
    Khung 2: CA004(07:00–15:00)  CA005(15:00–23:00)  CA006(23:00–07:00)
    Khung 3: CA007(06:30–14:30)  CA008(14:30–22:30)  CA009(22:30–06:30)
    Khung 4: CA010(07:30–15:30)  CA011(15:30–23:30)  CA012(23:30–07:30)
*/

USE QuanLyKhachSan;
GO
SET DATEFORMAT ymd;
SET NOCOUNT ON;

-- ═══════════════════════════════════════════════════
-- 1. LoaiPhong
-- ═══════════════════════════════════════════════════
INSERT INTO LoaiPhong VALUES ('LP001', N'Phòng Standard', 2, 1);
INSERT INTO LoaiPhong VALUES ('LP002', N'Phòng Superior', 2, 1);
INSERT INTO LoaiPhong VALUES ('LP003', N'Phòng Deluxe', 3, 1);
INSERT INTO LoaiPhong VALUES ('LP004', N'Phòng Suite', 4, 1);
INSERT INTO LoaiPhong VALUES ('LP005', N'Phòng VIP', 4, 1);

-- ═══════════════════════════════════════════════════
-- 2. Phong
-- ═══════════════════════════════════════════════════
INSERT INTO Phong VALUES ('P101', N'Phòng 101', 'LP001', N'PhongDangSuDung');
INSERT INTO Phong VALUES ('P102', N'Phòng 102', 'LP001', N'PhongDangSuDung');
INSERT INTO Phong VALUES ('P103', N'Phòng 103', 'LP001', N'PhongTrong');
INSERT INTO Phong VALUES ('P104', N'Phòng 104', 'LP001', N'PhongTrong');
INSERT INTO Phong VALUES ('P105', N'Phòng 105', 'LP001', N'PhongTrong');
INSERT INTO Phong VALUES ('P106', N'Phòng 106', 'LP001', N'PhongBaoTri');
INSERT INTO Phong VALUES ('P201', N'Phòng 201', 'LP002', N'PhongTrong');
INSERT INTO Phong VALUES ('P202', N'Phòng 202', 'LP002', N'PhongTrong');
INSERT INTO Phong VALUES ('P203', N'Phòng 203', 'LP002', N'PhongDangSuDung');
INSERT INTO Phong VALUES ('P204', N'Phòng 204', 'LP002', N'PhongDangSuDung');
INSERT INTO Phong VALUES ('P205', N'Phòng 205', 'LP002', N'PhongTrong');
INSERT INTO Phong VALUES ('P206', N'Phòng 206', 'LP002', N'PhongTrong');
INSERT INTO Phong VALUES ('P301', N'Phòng 301', 'LP003', N'PhongDangSuDung');
INSERT INTO Phong VALUES ('P302', N'Phòng 302', 'LP003', N'PhongTrong');
INSERT INTO Phong VALUES ('P303', N'Phòng 303', 'LP003', N'PhongTrong');
INSERT INTO Phong VALUES ('P304', N'Phòng 304', 'LP003', N'PhongTrong');
INSERT INTO Phong VALUES ('P305', N'Phòng 305', 'LP003', N'PhongDangSuDung');
INSERT INTO Phong VALUES ('P306', N'Phòng 306', 'LP003', N'PhongTrong');
INSERT INTO Phong VALUES ('P307', N'Phòng 307', 'LP003', N'PhongBaoTri');
INSERT INTO Phong VALUES ('P401', N'Phòng 401', 'LP004', N'PhongDangSuDung');
INSERT INTO Phong VALUES ('P402', N'Phòng 402', 'LP004', N'PhongTrong');
INSERT INTO Phong VALUES ('P403', N'Phòng 403', 'LP004', N'PhongTrong');
INSERT INTO Phong VALUES ('P404', N'Phòng 404', 'LP004', N'PhongTrong');
INSERT INTO Phong VALUES ('P405', N'Phòng 405', 'LP004', N'PhongTrong');
INSERT INTO Phong VALUES ('P406', N'Phòng 406', 'LP004', N'PhongTrong');
INSERT INTO Phong VALUES ('P501', N'Phòng 501', 'LP005', N'PhongDangSuDung');
INSERT INTO Phong VALUES ('P502', N'Phòng 502', 'LP005', N'PhongTrong');
INSERT INTO Phong VALUES ('P503', N'Phòng 503', 'LP005', N'PhongTrong');
INSERT INTO Phong VALUES ('P504', N'Phòng 504', 'LP005', N'PhongTrong');
INSERT INTO Phong VALUES ('P505', N'Phòng 505', 'LP005', N'PhongTrong');

-- ═══════════════════════════════════════════════════
-- 3. BangGia
-- ═══════════════════════════════════════════════════
INSERT INTO BangGia VALUES ('BG001', 'LP001', N'NghiGio', 150000);
INSERT INTO BangGia VALUES ('BG002', 'LP001', N'NghiDem', 350000);
INSERT INTO BangGia VALUES ('BG003', 'LP001', N'NghiNgay', 280000);
INSERT INTO BangGia VALUES ('BG004', 'LP002', N'NghiGio', 200000);
INSERT INTO BangGia VALUES ('BG005', 'LP002', N'NghiDem', 450000);
INSERT INTO BangGia VALUES ('BG006', 'LP002', N'NghiNgay', 380000);
INSERT INTO BangGia VALUES ('BG007', 'LP003', N'NghiGio', 280000);
INSERT INTO BangGia VALUES ('BG008', 'LP003', N'NghiDem', 650000);
INSERT INTO BangGia VALUES ('BG009', 'LP003', N'NghiNgay', 550000);
INSERT INTO BangGia VALUES ('BG010', 'LP004', N'NghiGio', 400000);
INSERT INTO BangGia VALUES ('BG011', 'LP004', N'NghiDem', 950000);
INSERT INTO BangGia VALUES ('BG012', 'LP004', N'NghiNgay', 800000);
INSERT INTO BangGia VALUES ('BG013', 'LP005', N'NghiGio', 600000);
INSERT INTO BangGia VALUES ('BG014', 'LP005', N'NghiDem', 1500000);
INSERT INTO BangGia VALUES ('BG015', 'LP005', N'NghiNgay', 1200000);

-- ═══════════════════════════════════════════════════
-- 4. DichVu
-- ═══════════════════════════════════════════════════
INSERT INTO DichVu VALUES ('DV001', N'Cơm chiên dương châu', 45000, N'ConHang', 80, 1);
INSERT INTO DichVu VALUES ('DV002', N'Phở bò tái chín', 50000, N'ConHang', 60, 1);
INSERT INTO DichVu VALUES ('DV003', N'Bánh mì trứng', 25000, N'ConHang', 100, 1);
INSERT INTO DichVu VALUES ('DV004', N'Cháo gà', 40000, N'ConHang', 50, 1);
INSERT INTO DichVu VALUES ('DV005', N'Mì xào hải sản', 60000, N'ConHang', 45, 1);
INSERT INTO DichVu VALUES ('DV006', N'Cơm tấm sườn bì chả', 65000, N'ConHang', 55, 1);
INSERT INTO DichVu VALUES ('DV007', N'Hủ tiếu Nam Vang', 50000, N'ConHang', 60, 1);
INSERT INTO DichVu VALUES ('DV008', N'Bánh cuốn nhân thịt', 35000, N'ConHang', 70, 1);
INSERT INTO DichVu VALUES ('DV009', N'Sandwich gà nướng', 45000, N'ConHang', 50, 1);
INSERT INTO DichVu VALUES ('DV010', N'Salad Caesar', 55000, N'SapHetHang', 15, 1);
INSERT INTO DichVu VALUES ('DV011', N'Nước cam tươi', 25000, N'ConHang', 120, 1);
INSERT INTO DichVu VALUES ('DV012', N'Sinh tố xoài', 30000, N'ConHang', 100, 1);
INSERT INTO DichVu VALUES ('DV013', N'Cà phê sữa đá', 20000, N'ConHang', 200, 1);
INSERT INTO DichVu VALUES ('DV014', N'Trà đào cam sả', 28000, N'ConHang', 150, 1);
INSERT INTO DichVu VALUES ('DV015', N'Nước suối 500ml', 10000, N'ConHang', 300, 1);
INSERT INTO DichVu VALUES ('DV016', N'Bia Tiger lon 330ml', 30000, N'ConHang', 180, 1);
INSERT INTO DichVu VALUES ('DV017', N'Coca Cola lon 330ml', 15000, N'ConHang', 200, 1);
INSERT INTO DichVu VALUES ('DV018', N'Nước ép táo 330ml', 28000, N'ConHang', 100, 1);
INSERT INTO DichVu VALUES ('DV019', N'Sinh tố bơ', 35000, N'ConHang', 80, 1);
INSERT INTO DichVu VALUES ('DV020', N'Trà sữa trân châu', 35000, N'SapHetHang', 18, 1);

-- ═══════════════════════════════════════════════════
-- 5. KhuyenMai
-- ═══════════════════════════════════════════════════
INSERT INTO KhuyenMai VALUES ('KM001', N'Ưu đãi cuối năm 2023', '2023-11-15', '2023-12-31', 15, N'Áp dụng cho tất cả loại phòng, thanh toán đặt phòng tối thiểu 2 đêm', 1);
INSERT INTO KhuyenMai VALUES ('KM002', N'Khuyến mãi Tết Nguyên Đán 2024', '2024-01-20', '2024-02-15', 20, N'Áp dụng cho phòng Deluxe, Suite và VIP', 1);
INSERT INTO KhuyenMai VALUES ('KM003', N'Ưu đãi Lễ 30/4 – 1/5/2024', '2024-04-28', '2024-05-02', 15, N'Áp dụng cho tất cả loại phòng', 1);
INSERT INTO KhuyenMai VALUES ('KM004', N'Khuyến mãi sinh nhật khách sạn', '2024-03-01', '2024-03-31', 25, N'Áp dụng khi đặt phòng từ 2 đêm trở lên', 1);
INSERT INTO KhuyenMai VALUES ('KM005', N'Ưu đãi Hè 2024', '2024-06-01', '2024-08-31', 10, N'Áp dụng cho tất cả loại phòng', 1);
INSERT INTO KhuyenMai VALUES ('KM006', N'Ưu đãi Mùa Thu 2024', '2024-09-01', '2024-11-30', 10, N'Áp dụng cho Standard và Superior', 1);
INSERT INTO KhuyenMai VALUES ('KM007', N'Khuyến mãi Tết Dương Lịch 2025', '2024-12-28', '2025-01-05', 20, N'Áp dụng cho tất cả loại phòng', 1);
INSERT INTO KhuyenMai VALUES ('KM008', N'Ưu đãi Valentine 2025', '2025-02-10', '2025-02-16', 15, N'Áp dụng cho Suite và VIP', 1);
INSERT INTO KhuyenMai VALUES ('KM009', N'Khuyến mãi Tết Ất Tỵ 2025', '2025-01-25', '2025-02-09', 20, N'Áp dụng cho phòng Deluxe, Suite và VIP', 1);
INSERT INTO KhuyenMai VALUES ('KM010', N'Ưu đãi Lễ 30/4 – 1/5/2025', '2025-04-28', '2025-05-02', 15, N'Áp dụng cho tất cả loại phòng', 1);

-- ═══════════════════════════════════════════════════
-- 6. NhanVien
-- ═══════════════════════════════════════════════════
INSERT INTO NhanVien VALUES ('NV001','001234567890',N'Nguyễn Văn Quản','1980-05-15','2018-01-01',NULL,1,'0901234567','quanly@levitim.vn',N'QuanLy',N'DangLamViec');
INSERT INTO NhanVien VALUES ('NV002','001234567891',N'Trần Thị Lê Tân A','1995-03-20','2019-06-01',NULL,0,'0901234568','letana@levitim.vn',N'LeTan',N'DangLamViec');
INSERT INTO NhanVien VALUES ('NV003','001234567892',N'Phạm Văn Lê Tân B','1997-08-10','2020-09-15',NULL,1,'0901234569','letanb@levitim.vn',N'LeTan',N'DangLamViec');
INSERT INTO NhanVien VALUES ('NV004','001234567893',N'Hoàng Thị Lê Tân C','1998-11-25','2021-02-01',NULL,0,'0901234570','letanc@levitim.vn',N'LeTan',N'DangLamViec');
INSERT INTO NhanVien VALUES ('NV005','001234567894',N'Lê Văn Bảo Vệ','1990-04-18','2019-03-01',NULL,1,'0901234571','baove@levitim.vn',N'BaoVe',N'DangLamViec');
INSERT INTO NhanVien VALUES ('NV006','001234567895',N'Vũ Thị Buồng Phòng','1993-07-22','2020-05-01',NULL,0,'0901234572','buongphong@levitim.vn',N'BuongPhong',N'DangLamViec');

-- ═══════════════════════════════════════════════════
-- 7. TaiKhoan
-- ═══════════════════════════════════════════════════
--  Danh sách tài khoản đăng nhập:
--  ┌─────────┬──────────────────────┬──────────────┬──────────────┬──────────┐
--  │ MaTK    │ Họ tên               │ Vai trò      │ Tên đăng nhập│ Mật khẩu│
--  ├─────────┼──────────────────────┼──────────────┼──────────────┼──────────┤
--  │ TK001   │ Nguyễn Văn Quản      │ QuanLy       │ admin        │ 123456   │
--  │ TK002   │ Trần Thị Lê Tân A    │ LeTan        │ letana       │ 123456   │
--  │ TK003   │ Phạm Văn Lê Tân B    │ LeTan        │ letanb       │ 123456   │
--  │ TK004   │ Hoàng Thị Lê Tân C   │ LeTan        │ letanc       │ 123456   │
--  └─────────┴──────────────────────┴──────────────┴──────────────┴──────────┘
INSERT INTO TaiKhoan VALUES ('TK001','NV001',N'QuanLy','admin','123456',1);
INSERT INTO TaiKhoan VALUES ('TK002','NV002',N'LeTan','letana','123456',1);
INSERT INTO TaiKhoan VALUES ('TK003','NV003',N'LeTan','letanb','123456',1);
INSERT INTO TaiKhoan VALUES ('TK004','NV004',N'LeTan','letanc','123456',1);

-- ═══════════════════════════════════════════════════
-- 8. PhuThu
-- ═══════════════════════════════════════════════════
INSERT INTO PhuThu VALUES ('PT001', N'Phụ thu nhận sớm Standard', 'LP001', N'VaoSom', 175000, N'Từ 06:00–trước 10:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT002', N'Phụ thu trả trễ Standard', 'LP001', N'RaMuon', 175000, N'Từ 15:00–trước 18:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT003', N'Phụ thu hư hỏng đồ đạc Standard', 'LP001', N'HuHongDoDac', 105000, N'Áp dụng khi khách làm hư hỏng tài sản phòng');
INSERT INTO PhuThu VALUES ('PT004', N'Phụ thu nhận sớm Superior', 'LP002', N'VaoSom', 225000, N'Từ 06:00–trước 10:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT005', N'Phụ thu trả trễ Superior', 'LP002', N'RaMuon', 225000, N'Từ 15:00–trước 18:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT006', N'Phụ thu hư hỏng đồ đạc Superior', 'LP002', N'HuHongDoDac', 135000, N'Áp dụng khi khách làm hư hỏng tài sản phòng');
INSERT INTO PhuThu VALUES ('PT007', N'Phụ thu nhận sớm Deluxe', 'LP003', N'VaoSom', 325000, N'Từ 06:00–trước 10:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT008', N'Phụ thu trả trễ Deluxe', 'LP003', N'RaMuon', 325000, N'Từ 15:00–trước 18:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT009', N'Phụ thu hư hỏng đồ đạc Deluxe', 'LP003', N'HuHongDoDac', 195000, N'Áp dụng khi khách làm hư hỏng tài sản phòng');
INSERT INTO PhuThu VALUES ('PT010', N'Phụ thu nhận sớm Suite', 'LP004', N'VaoSom', 475000, N'Từ 06:00–trước 10:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT011', N'Phụ thu trả trễ Suite', 'LP004', N'RaMuon', 475000, N'Từ 15:00–trước 18:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT012', N'Phụ thu hư hỏng đồ đạc Suite', 'LP004', N'HuHongDoDac', 285000, N'Áp dụng khi khách làm hư hỏng tài sản phòng');
INSERT INTO PhuThu VALUES ('PT013', N'Phụ thu nhận sớm VIP', 'LP005', N'VaoSom', 750000, N'Từ 06:00–trước 10:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT014', N'Phụ thu trả trễ VIP', 'LP005', N'RaMuon', 750000, N'Từ 15:00–trước 18:00 tính 50% giá phòng/đêm');
INSERT INTO PhuThu VALUES ('PT015', N'Phụ thu hư hỏng đồ đạc VIP', 'LP005', N'HuHongDoDac', 450000, N'Áp dụng khi khách làm hư hỏng tài sản phòng');

-- ═══════════════════════════════════════════════════
-- 9. CaLam
-- ═══════════════════════════════════════════════════
INSERT INTO CaLam VALUES ('CA001', '2023-10-01 06:00:00', '2023-10-01 14:00:00', 1);
INSERT INTO CaLam VALUES ('CA002', '2023-10-01 14:00:00', '2023-10-01 22:00:00', 1);
INSERT INTO CaLam VALUES ('CA003', '2023-10-01 22:00:00', '2023-10-02 06:00:00', 1);
INSERT INTO CaLam VALUES ('CA004', '2023-10-01 07:00:00', '2023-10-01 15:00:00', 1);
INSERT INTO CaLam VALUES ('CA005', '2023-10-01 15:00:00', '2023-10-01 23:00:00', 1);
INSERT INTO CaLam VALUES ('CA006', '2023-10-01 23:00:00', '2023-10-02 07:00:00', 1);
INSERT INTO CaLam VALUES ('CA007', '2023-10-01 06:30:00', '2023-10-01 14:30:00', 1);
INSERT INTO CaLam VALUES ('CA008', '2023-10-01 14:30:00', '2023-10-01 22:30:00', 1);
INSERT INTO CaLam VALUES ('CA009', '2023-10-01 22:30:00', '2023-10-02 06:30:00', 1);
INSERT INTO CaLam VALUES ('CA010', '2023-10-01 07:30:00', '2023-10-01 15:30:00', 1);
INSERT INTO CaLam VALUES ('CA011', '2023-10-01 15:30:00', '2023-10-01 23:30:00', 1);
INSERT INTO CaLam VALUES ('CA012', '2023-10-01 23:30:00', '2023-10-02 07:30:00', 1);

-- ═══════════════════════════════════════════════════
-- 10. CauHinhTienDinhMucCa
-- ═══════════════════════════════════════════════════
INSERT INTO CauHinhTienDinhMucCa VALUES ('CH001', 2000000, '2023-10-01', '2024-03-31', 1, N'Định mức tiền đầu ca');
INSERT INTO CauHinhTienDinhMucCa VALUES ('CH002', 2500000, '2024-04-01', '2024-09-30', 1, N'Định mức tiền đầu ca');
INSERT INTO CauHinhTienDinhMucCa VALUES ('CH003', 3000000, '2024-10-01', '2025-03-31', 1, N'Định mức tiền đầu ca');
INSERT INTO CauHinhTienDinhMucCa VALUES ('CH004', 3200000, '2025-04-01', '2025-09-30', 1, N'Định mức tiền đầu ca');
INSERT INTO CauHinhTienDinhMucCa VALUES ('CH005', 3500000, '2025-10-01', NULL, 1, N'Định mức tiền đầu ca');

-- ═══════════════════════════════════════════════════
-- 11. KhachHang
-- ═══════════════════════════════════════════════════
INSERT INTO KhachHang VALUES ('KH001', N'David Johnson', '123005401501', '0946913810', N'N/A', 0, '1977-04-05', N'Đức');
INSERT INTO KhachHang VALUES ('KH002', N'Sarah Williams', '743469555623', '0989254563', N'N/A', 0, '1983-01-01', N'Mỹ');
INSERT INTO KhachHang VALUES ('KH003', N'James Brown', '254342113419', '0985329037', N'N/A', 1, '1976-12-21', N'Đức');
INSERT INTO KhachHang VALUES ('KH004', N'Emily Davis', '461902006518', '0370291817', N'N/A', 0, '1988-05-26', N'Úc');
INSERT INTO KhachHang VALUES ('KH005', N'Michael Chen', '833251567391', '0366722344', N'N/A', 1, '1980-05-05', N'Anh');
INSERT INTO KhachHang VALUES ('KH006', N'Yuki Tanaka', '841629821539', '0723718431', N'N/A', 0, '1972-07-04', N'Nhật Bản');
INSERT INTO KhachHang VALUES ('KH007', N'Park Ji-ho', '381597082643', '0715831819', N'N/A', 1, '1993-08-18', N'Mỹ');
INSERT INTO KhachHang VALUES ('KH008', N'Anna Schmidt', '087525138707', '0794374605', N'N/A', 0, '1989-06-19', N'Anh');
INSERT INTO KhachHang VALUES ('KH009', N'Lucas Martin', '076040557040', '0998753260', N'N/A', 1, '1977-05-03', N'Úc');
INSERT INTO KhachHang VALUES ('KH010', N'Sophie Dubois', '950187601656', '0961019678', N'N/A', 0, '1978-08-21', N'Úc');
INSERT INTO KhachHang VALUES ('KH011', N'Lê Xuân Khoa', '735339233454', '0796977837', N'Số 137, Đường 47, Quận 7', 1, '1977-10-21', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH012', N'Lê Hồng Nhung', '704054194082', '0353524491', N'Số 81, Đường 26, Quận 1', 0, '1999-01-08', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH013', N'Trần Minh Khải', '789742985454', '0738538251', N'Số 37, Đường 17, Đồng Nai', 1, '1995-08-13', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH014', N'Phạm Diễm Hiền', '821467220156', '0888320463', N'Số 131, Đường 32, Quận 7', 0, '1987-06-08', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH015', N'Dương Thị Hương', '687851215839', '0366661351', N'Số 153, Đường 30, Bình Dương', 0, '1994-02-13', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH016', N'Bùi Văn Dũng', '973590532631', '0796028436', N'Số 41, Đường 30, Bình Dương', 1, '1985-02-10', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH017', N'Ngô Minh Duyên', '196546131054', '0993926371', N'Số 51, Đường 10, Đà Nẵng', 0, '1984-11-17', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH018', N'Dương Anh Phúc', '858793742143', '0990388981', N'Số 93, Đường 20, Quận 3', 1, '1985-08-01', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH019', N'Nguyễn Thu Kiều', '089966462838', '0975228535', N'Số 33, Đường 43, Quận 7', 0, '1977-09-25', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH020', N'Bùi Anh Thắng', '960044048643', '0838427073', N'Số 183, Đường 20, Quận Bình Thạnh', 1, '1992-12-23', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH021', N'Hồ Xuân Tùng', '570799496139', '0826240908', N'Số 6, Đường 38, Thủ Đức', 1, '1982-04-03', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH022', N'Đỗ Thu Lan', '777693993558', '0940728046', N'Số 19, Đường 33, Thủ Đức', 0, '1977-01-28', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH023', N'Hoàng Hồng Trang', '144049912883', '0842614537', N'Số 49, Đường 7, Bình Dương', 0, '2000-08-26', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH024', N'Hồ Như Châu', '452790822417', '0817270733', N'Số 16, Đường 26, Quận 3', 0, '1996-11-21', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH025', N'Dương Đức Bình', '206981303296', '0828814949', N'Số 64, Đường 5, Đồng Nai', 1, '1988-03-09', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH026', N'Dương Tiến Dũng', '713181846360', '0922517517', N'Số 125, Đường 31, Bình Dương', 1, '1999-04-06', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH027', N'Lý Như Hoa', '417318938760', '0962401521', N'Số 179, Đường 47, Bình Dương', 0, '1983-08-10', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH028', N'Lê Minh Hải', '635906343638', '0952091325', N'Số 129, Đường 34, Đồng Nai', 1, '1976-01-19', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH029', N'Nguyễn Diễm Mai', '205519951312', '0989864260', N'Số 104, Đường 8, Quận Bình Thạnh', 0, '1977-11-28', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH030', N'Đỗ Thanh Hoa', '088559569253', '0898231132', N'Số 67, Đường 14, Thủ Đức', 0, '1993-10-17', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH031', N'Phạm Hữu Trung', '735001525541', '0771367643', N'Số 160, Đường 37, Đồng Nai', 1, '1985-02-01', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH032', N'Trần Diễm Trang', '289935567052', '0356843172', N'Số 41, Đường 29, Quận Gò Vấp', 0, '1977-04-12', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH033', N'Đỗ Tiến Minh', '900516615473', '0799038526', N'Số 28, Đường 48, Quận 3', 1, '1978-03-09', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH034', N'Hoàng Minh Lam', '786883662637', '0737326368', N'Số 130, Đường 32, Quận Gò Vấp', 0, '1996-11-28', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH035', N'Đinh Văn Hùng', '466580698915', '0715917225', N'Số 164, Đường 17, Quận 7', 1, '1975-06-25', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH036', N'Ngô Hồng Hiền', '471182253884', '0925015458', N'Số 10, Đường 24, Hà Nội', 0, '1977-12-05', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH037', N'Vũ Kim Hoa', '400755918055', '0958024342', N'Số 91, Đường 50, Quận 3', 0, '1981-11-08', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH038', N'Đỗ Anh Bình', '179807112340', '0365337219', N'Số 106, Đường 43, Thủ Đức', 1, '1975-03-24', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH039', N'Hoàng Kim Hương', '959420711194', '0973174945', N'Số 90, Đường 20, Đồng Nai', 0, '1982-04-27', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH040', N'Phạm Thị Trang', '362488651216', '0719317495', N'Số 103, Đường 44, Hà Nội', 0, '1999-05-12', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH041', N'Nguyễn Đức Thắng', '636422102747', '0715134794', N'Số 187, Đường 21, Thủ Đức', 1, '1978-10-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH042', N'Đỗ Tiến Dũng', '989496879843', '0344188276', N'Số 134, Đường 35, Quận 1', 1, '1976-12-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH043', N'Phan Như Mai', '734219825197', '0793638503', N'Số 185, Đường 20, Quận 3', 0, '1985-11-28', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH044', N'Hồ Quang Quang', '766232475190', '0784411983', N'Số 174, Đường 48, Bình Dương', 1, '1979-04-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH045', N'Đỗ Thanh Ánh', '603039501013', '0950785405', N'Số 156, Đường 42, Đà Nẵng', 0, '1984-04-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH046', N'Đặng Trung Tùng', '234830030878', '0832775593', N'Số 170, Đường 41, Hà Nội', 1, '1996-02-10', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH047', N'Trần Minh Hải', '885728087295', '0329777514', N'Số 157, Đường 50, Đồng Nai', 1, '1975-01-08', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH048', N'Đặng Như Kiều', '786814108140', '0876354180', N'Số 193, Đường 50, Quận 1', 0, '1987-04-05', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH049', N'Dương Như Phương', '881223723215', '0816740197', N'Số 117, Đường 9, Quận 3', 0, '1992-04-28', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH050', N'Hồ Tiến Phúc', '350449799205', '0892228802', N'Số 115, Đường 11, Hà Nội', 1, '1998-09-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH051', N'Đặng Hữu Bình', '703686852877', '0779967676', N'Số 113, Đường 5, Quận Gò Vấp', 1, '1990-11-08', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH052', N'Phạm Hữu Quang', '980625685604', '0928572252', N'Số 181, Đường 14, Quận 7', 1, '1979-04-13', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH053', N'Vũ Như Yến', '513431605339', '0818357162', N'Số 179, Đường 2, Đà Nẵng', 0, '1981-07-13', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH054', N'Đặng Văn Khoa', '825916252414', '0866240084', N'Số 155, Đường 15, Hà Nội', 1, '1992-12-24', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH055', N'Phạm Hữu Phong', '032150587583', '0855114543', N'Số 186, Đường 11, Bình Dương', 1, '1996-11-26', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH056', N'Đinh Anh Thịnh', '028063847324', '0889442503', N'Số 165, Đường 28, Quận 3', 1, '1993-11-01', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH057', N'Lý Hồng Linh', '283683812395', '0853936531', N'Số 195, Đường 25, Thủ Đức', 0, '1981-08-11', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH058', N'Dương Quang Thắng', '089485261008', '0812601580', N'Số 58, Đường 42, Thủ Đức', 1, '1998-09-02', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH059', N'Dương Thị Lan', '274661490981', '0312735359', N'Số 122, Đường 43, Quận 7', 0, '1994-03-08', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH060', N'Đỗ Thu Vân', '282177053424', '0732520277', N'Số 200, Đường 11, Quận 3', 0, '1994-10-24', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH061', N'Trần Công Minh', '343291956406', '0863238057', N'Số 177, Đường 41, Đà Nẵng', 1, '1997-04-03', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH062', N'Trần Minh Lam', '132308735151', '0956600900', N'Số 18, Đường 33, Thủ Đức', 0, '1992-07-22', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH063', N'Nguyễn Quang Huy', '472899688547', '0795306788', N'Số 46, Đường 47, Bình Dương', 1, '1989-12-05', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH064', N'Đỗ Tiến Huy', '478737987515', '0753258988', N'Số 63, Đường 49, Đồng Nai', 1, '1982-02-09', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH065', N'Đỗ Công Trung', '031509583569', '0853622663', N'Số 67, Đường 22, Thủ Đức', 1, '1980-08-07', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH066', N'Đinh Công Thắng', '010977038883', '0321490777', N'Số 143, Đường 49, Đồng Nai', 1, '1982-12-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH067', N'Ngô Hồng Oanh', '869508288813', '0922489409', N'Số 79, Đường 43, Quận Bình Thạnh', 0, '1984-04-13', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH068', N'Đặng Tiến Đạt', '465332894722', '0757219209', N'Số 65, Đường 15, Quận Gò Vấp', 1, '1997-08-09', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH069', N'Ngô Thu Yến', '816557269948', '0335708194', N'Số 186, Đường 38, Quận Gò Vấp', 0, '1981-12-16', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH070', N'Trần Minh Hải', '396114023998', '0350569669', N'Số 71, Đường 3, Quận 7', 1, '1975-12-18', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH071', N'Bùi Minh Thủy', '956222369014', '0823769080', N'Số 123, Đường 29, Đồng Nai', 0, '1975-10-10', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH072', N'Lê Văn Thắng', '948934642491', '0825312516', N'Số 148, Đường 41, Quận 3', 1, '1977-07-16', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH073', N'Lê Kim Kiều', '334788945402', '0943311626', N'Số 156, Đường 39, Bình Dương', 0, '1978-09-25', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH074', N'Dương Diễm Nhung', '998367357551', '0849910061', N'Số 159, Đường 4, Đà Nẵng', 0, '1993-07-10', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH075', N'Dương Thu Trang', '726986119473', '0931079846', N'Số 41, Đường 1, Quận 3', 0, '1982-03-18', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH076', N'Đặng Công Huy', '035610687504', '0348668783', N'Số 19, Đường 44, Đồng Nai', 1, '1997-05-23', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH077', N'Đinh Minh Kiều', '883308055200', '0367061186', N'Số 69, Đường 10, Quận 7', 0, '1978-09-08', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH078', N'Nguyễn Kim Ánh', '822894448206', '0768942178', N'Số 180, Đường 26, Quận Gò Vấp', 0, '1978-08-23', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH079', N'Bùi Tiến Huy', '087779505945', '0967985905', N'Số 7, Đường 6, Quận Gò Vấp', 1, '1998-06-20', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH080', N'Hồ Thanh Kiều', '025558432468', '0787342561', N'Số 167, Đường 29, Hà Nội', 0, '1976-03-16', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH081', N'Lê Công Phong', '896079577156', '0822246348', N'Số 83, Đường 43, Thủ Đức', 1, '1990-06-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH082', N'Lý Kim Yến', '761977213598', '0848683937', N'Số 10, Đường 30, Hà Nội', 0, '1996-07-27', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH083', N'Phan Minh Yến', '445699699578', '0998269682', N'Số 49, Đường 34, Quận 1', 0, '1992-08-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH084', N'Đỗ Trung Tùng', '059098709360', '0345843681', N'Số 179, Đường 32, Đồng Nai', 1, '1992-03-10', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH085', N'Nguyễn Thanh Phương', '174847185866', '0783932360', N'Số 58, Đường 8, Quận 3', 0, '1975-09-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH086', N'Trần Anh Huy', '789984729564', '0778299645', N'Số 121, Đường 16, Đồng Nai', 1, '1997-05-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH087', N'Bùi Anh Trung', '560920055648', '0319369750', N'Số 69, Đường 1, Hà Nội', 1, '1983-07-11', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH088', N'Ngô Hữu Khải', '539705335953', '0369934576', N'Số 142, Đường 49, Thủ Đức', 1, '1992-08-12', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH089', N'Đặng Xuân Nam', '768716573635', '0386745380', N'Số 12, Đường 21, Bình Dương', 1, '1987-04-28', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH090', N'Ngô Quang Trung', '730094678828', '0376481885', N'Số 85, Đường 7, Đà Nẵng', 1, '1976-03-17', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH091', N'Trần Tiến Tùng', '790339899896', '0365026398', N'Số 68, Đường 22, Đồng Nai', 1, '1995-03-03', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH092', N'Hồ Đức Quang', '742395153057', '0852501540', N'Số 139, Đường 3, Đồng Nai', 1, '1995-12-25', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH093', N'Phạm Minh Phương', '101991584928', '0823212812', N'Số 114, Đường 11, Quận 3', 0, '1999-11-23', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH094', N'Đinh Văn Tuấn', '873271539679', '0949375156', N'Số 63, Đường 34, Quận 7', 1, '1986-06-14', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH095', N'Đỗ Anh Việt', '086651263082', '0893176117', N'Số 37, Đường 15, Đà Nẵng', 1, '1996-04-16', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH096', N'Hồ Hữu Tùng', '731241060170', '0972445234', N'Số 19, Đường 29, Quận 7', 1, '1984-11-18', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH097', N'Đỗ Hữu Phong', '277842780911', '0850550084', N'Số 28, Đường 16, Đồng Nai', 1, '1981-07-28', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH098', N'Đỗ Xuân Khải', '325125927992', '0998346110', N'Số 176, Đường 50, Đà Nẵng', 1, '1987-05-01', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH099', N'Đinh Thanh Oanh', '995714461213', '0740885967', N'Số 159, Đường 17, Quận Bình Thạnh', 0, '1994-06-08', N'Việt Nam');
INSERT INTO KhachHang VALUES ('KH100', N'Hồ Ngọc Hoa', '864615283104', '0814478111', N'Số 24, Đường 19, Quận 7', 0, '1993-06-24', N'Việt Nam');

-- ═══════════════════════════════════════════════════
-- 12. PhieuDatPhong
-- ═══════════════════════════════════════════════════
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP001','2023-10-01 00:00:00','2023-10-09 14:00:00','2023-10-11 12:00:00','KH001',1,NULL,N'DaHuy');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP002','2023-10-10 00:00:00','2023-10-20 14:00:00','2023-10-23 12:00:00','KH002',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP003','2023-10-23 00:00:00','2023-10-29 14:00:00','2023-11-02 12:00:00','KH003',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP004','2023-11-04 00:00:00','2023-11-13 14:00:00','2023-11-14 12:00:00','KH004',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP005','2023-11-26 00:00:00','2023-12-04 14:00:00','2023-12-09 12:00:00','KH005',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP006','2023-11-29 00:00:00','2023-12-05 14:00:00','2023-12-10 12:00:00','KH006',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP007','2023-12-22 00:00:00','2023-12-28 14:00:00','2024-01-02 12:00:00','KH007',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP008','2023-12-26 00:00:00','2023-12-31 14:00:00','2024-01-04 12:00:00','KH008',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP009','2024-01-11 00:00:00','2024-01-16 14:00:00','2024-01-17 12:00:00','KH009',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP010','2024-01-29 00:00:00','2024-02-06 14:00:00','2024-02-07 12:00:00','KH010',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP011','2024-02-05 00:00:00','2024-02-14 14:00:00','2024-02-15 12:00:00','KH011',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP012','2024-02-16 00:00:00','2024-02-24 14:00:00','2024-02-28 12:00:00','KH012',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP013','2024-03-06 00:00:00','2024-03-14 14:00:00','2024-03-19 12:00:00','KH013',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP014','2024-03-12 00:00:00','2024-03-21 14:00:00','2024-03-26 12:00:00','KH014',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP015','2024-03-29 00:00:00','2024-04-03 14:00:00','2024-04-07 12:00:00','KH015',2,NULL,N'DaHuy');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP016','2024-04-08 00:00:00','2024-04-15 14:00:00','2024-04-16 12:00:00','KH016',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP017','2024-04-23 00:00:00','2024-04-25 14:00:00','2024-04-29 12:00:00','KH017',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP018','2024-05-08 00:00:00','2024-05-11 14:00:00','2024-05-13 12:00:00','KH018',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP019','2024-05-19 00:00:00','2024-05-24 14:00:00','2024-05-26 12:00:00','KH019',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP020','2024-06-04 00:00:00','2024-06-09 14:00:00','2024-06-14 12:00:00','KH020',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP021','2024-06-11 00:00:00','2024-06-13 14:00:00','2024-06-16 12:00:00','KH021',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP022','2024-06-26 00:00:00','2024-06-30 14:00:00','2024-07-01 12:00:00','KH022',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP023','2024-07-09 00:00:00','2024-07-14 14:00:00','2024-07-19 12:00:00','KH023',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP024','2024-07-21 00:00:00','2024-07-23 14:00:00','2024-07-25 12:00:00','KH024',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP025','2024-07-31 00:00:00','2024-08-09 14:00:00','2024-08-13 12:00:00','KH025',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP026','2024-08-13 00:00:00','2024-08-22 14:00:00','2024-08-27 12:00:00','KH026',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP027','2024-09-04 00:00:00','2024-09-14 14:00:00','2024-09-17 12:00:00','KH027',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP028','2024-09-07 00:00:00','2024-09-16 14:00:00','2024-09-20 12:00:00','KH028',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP029','2024-09-27 00:00:00','2024-10-06 14:00:00','2024-10-07 12:00:00','KH029',1,NULL,N'DaHuy');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP030','2024-10-07 00:00:00','2024-10-11 14:00:00','2024-10-12 12:00:00','KH030',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP031','2024-10-25 00:00:00','2024-11-04 14:00:00','2024-11-07 12:00:00','KH031',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP032','2024-11-01 00:00:00','2024-11-10 14:00:00','2024-11-15 12:00:00','KH032',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP033','2024-11-11 00:00:00','2024-11-21 14:00:00','2024-11-23 12:00:00','KH033',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP034','2024-11-29 00:00:00','2024-12-06 14:00:00','2024-12-10 12:00:00','KH034',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP035','2024-12-07 00:00:00','2024-12-14 14:00:00','2024-12-18 12:00:00','KH035',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP036','2024-12-24 00:00:00','2024-12-28 14:00:00','2025-01-01 12:00:00','KH036',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP037','2025-01-01 00:00:00','2025-01-09 14:00:00','2025-01-10 12:00:00','KH037',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP038','2025-01-13 00:00:00','2025-01-23 14:00:00','2025-01-28 12:00:00','KH038',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP039','2025-02-01 00:00:00','2025-02-08 14:00:00','2025-02-12 12:00:00','KH039',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP040','2025-02-12 00:00:00','2025-02-19 14:00:00','2025-02-20 12:00:00','KH040',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP041','2025-02-23 00:00:00','2025-03-04 14:00:00','2025-03-06 12:00:00','KH041',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP042','2025-03-11 00:00:00','2025-03-14 14:00:00','2025-03-17 12:00:00','KH042',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP043','2025-03-27 00:00:00','2025-04-06 14:00:00','2025-04-07 12:00:00','KH043',3,NULL,N'DaHuy');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP044','2025-04-10 00:00:00','2025-04-16 14:00:00','2025-04-17 12:00:00','KH044',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP045','2025-04-17 00:00:00','2025-04-24 14:00:00','2025-04-27 12:00:00','KH045',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP046','2025-05-05 00:00:00','2025-05-13 14:00:00','2025-05-14 12:00:00','KH046',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP047','2025-05-09 00:00:00','2025-05-12 14:00:00','2025-05-17 12:00:00','KH047',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP048','2025-05-29 00:00:00','2025-06-05 14:00:00','2025-06-07 12:00:00','KH048',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP049','2025-06-09 00:00:00','2025-06-12 14:00:00','2025-06-13 12:00:00','KH049',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP050','2025-06-17 00:00:00','2025-06-20 14:00:00','2025-06-23 12:00:00','KH050',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP051','2025-07-06 00:00:00','2025-07-15 14:00:00','2025-07-19 12:00:00','KH051',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP052','2025-07-13 00:00:00','2025-07-20 14:00:00','2025-07-24 12:00:00','KH052',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP053','2025-08-04 00:00:00','2025-08-13 14:00:00','2025-08-18 12:00:00','KH053',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP054','2025-08-13 00:00:00','2025-08-15 14:00:00','2025-08-16 12:00:00','KH054',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP055','2025-08-22 00:00:00','2025-08-28 14:00:00','2025-08-31 12:00:00','KH055',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP056','2025-09-09 00:00:00','2025-09-17 14:00:00','2025-09-19 12:00:00','KH056',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP057','2025-09-18 00:00:00','2025-09-28 14:00:00','2025-10-03 12:00:00','KH057',3,NULL,N'DaHuy');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP058','2025-10-02 00:00:00','2025-10-05 14:00:00','2025-10-09 12:00:00','KH058',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP059','2025-10-17 00:00:00','2025-10-20 14:00:00','2025-10-23 12:00:00','KH059',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP060','2025-10-29 00:00:00','2025-11-06 14:00:00','2025-11-09 12:00:00','KH060',1,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP061','2025-11-10 00:00:00','2025-11-14 14:00:00','2025-11-19 12:00:00','KH061',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP062','2025-11-19 00:00:00','2025-11-27 14:00:00','2025-11-28 12:00:00','KH062',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP063','2025-12-07 00:00:00','2025-12-17 14:00:00','2025-12-18 12:00:00','KH063',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP064','2025-12-19 00:00:00','2025-12-24 14:00:00','2025-12-27 12:00:00','KH064',3,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP065','2026-01-06 00:00:00','2026-01-09 14:00:00','2026-01-14 12:00:00','KH065',2,NULL,N'HoanTatTraPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP066','2026-04-12 14:00:00','2026-04-16 14:00:00','2026-04-23 12:00:00','KH066',3,NULL,N'HoanTatNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP067','2026-04-12 14:00:00','2026-04-15 14:00:00','2026-04-18 12:00:00','KH067',1,NULL,N'HoanTatNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP068','2026-04-11 14:00:00','2026-04-14 14:00:00','2026-04-18 12:00:00','KH068',1,NULL,N'HoanTatNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP069','2026-04-10 14:00:00','2026-04-13 14:00:00','2026-04-19 12:00:00','KH069',1,NULL,N'HoanTatNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP070','2026-04-05 14:00:00','2026-04-12 14:00:00','2026-04-14 12:00:00','KH070',1,NULL,N'HoanTatNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP071','2026-04-04 14:00:00','2026-04-11 14:00:00','2026-04-16 12:00:00','KH071',2,NULL,N'HoanTatNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP072','2026-04-04 14:00:00','2026-04-10 14:00:00','2026-04-16 12:00:00','KH072',2,NULL,N'HoanTatNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP073','2026-04-02 14:00:00','2026-04-09 14:00:00','2026-04-15 12:00:00','KH073',3,NULL,N'HoanTatNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP074','2026-04-06 00:00:00','2026-05-01 14:00:00','2026-05-04 12:00:00','KH074',3,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP075','2026-04-11 00:00:00','2026-05-08 14:00:00','2026-05-10 12:00:00','KH075',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP076','2026-04-15 00:00:00','2026-05-15 14:00:00','2026-05-19 12:00:00','KH076',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP077','2026-04-06 00:00:00','2026-05-22 14:00:00','2026-05-25 12:00:00','KH077',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP078','2026-04-07 00:00:00','2026-05-29 14:00:00','2026-05-30 12:00:00','KH078',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP079','2026-04-08 00:00:00','2026-06-05 14:00:00','2026-06-06 12:00:00','KH079',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP080','2026-04-09 00:00:00','2026-06-12 14:00:00','2026-06-16 12:00:00','KH080',1,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP081','2026-04-16 00:00:00','2026-06-19 14:00:00','2026-06-22 12:00:00','KH081',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP082','2026-04-15 00:00:00','2026-06-26 14:00:00','2026-06-27 12:00:00','KH082',3,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP083','2026-04-07 00:00:00','2026-07-03 14:00:00','2026-07-07 12:00:00','KH083',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP084','2026-04-07 00:00:00','2026-07-10 14:00:00','2026-07-11 12:00:00','KH084',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP085','2026-04-04 00:00:00','2026-07-17 14:00:00','2026-07-19 12:00:00','KH085',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP086','2026-04-07 00:00:00','2026-07-24 14:00:00','2026-07-28 12:00:00','KH086',3,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP087','2026-04-14 00:00:00','2026-07-31 14:00:00','2026-08-01 12:00:00','KH087',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP088','2026-04-15 00:00:00','2026-08-07 14:00:00','2026-08-10 12:00:00','KH088',3,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP089','2026-04-15 00:00:00','2026-08-14 14:00:00','2026-08-16 12:00:00','KH089',1,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP090','2026-04-13 00:00:00','2026-08-21 14:00:00','2026-08-25 12:00:00','KH090',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP091','2026-04-08 00:00:00','2026-08-28 14:00:00','2026-08-30 12:00:00','KH091',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP092','2026-04-11 00:00:00','2026-09-04 14:00:00','2026-09-07 12:00:00','KH092',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP093','2026-04-10 00:00:00','2026-09-11 14:00:00','2026-09-14 12:00:00','KH093',3,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP094','2026-04-07 00:00:00','2026-09-18 14:00:00','2026-09-19 12:00:00','KH094',3,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP095','2026-04-06 00:00:00','2026-09-25 14:00:00','2026-09-28 12:00:00','KH095',1,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP096','2026-04-11 00:00:00','2026-10-02 14:00:00','2026-10-03 12:00:00','KH096',3,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP097','2026-04-06 00:00:00','2026-10-09 14:00:00','2026-10-13 12:00:00','KH097',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP098','2026-04-12 00:00:00','2026-10-16 14:00:00','2026-10-18 12:00:00','KH098',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP099','2026-04-15 00:00:00','2026-10-23 14:00:00','2026-10-25 12:00:00','KH099',2,NULL,N'ChoNhanPhong');
INSERT INTO PhieuDatPhong (maPhieuDatPhong,ngayDat,thoiGianNhanDuKien,thoiGianTraDuKien,khachHangDaiDien,soNguoi,ghiChu,trangThai) VALUES ('PDP100','2026-04-12 00:00:00','2026-10-30 14:00:00','2026-11-03 12:00:00','KH100',1,NULL,N'ChoNhanPhong');

-- ═══════════════════════════════════════════════════
-- 13. ChiTietCaLam
-- ═══════════════════════════════════════════════════
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL001','CA001','NV002','2023-10-01','CH001','2023-10-01 06:00:00','2023-10-01 14:00:00',2000000,2095019,10587931,5361028,879261,435864,8470345,3333344,12633834,1238325,N'Ca làm 1');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL002','CA004','NV003','2023-11-08','CH001','2023-11-08 07:00:00','2023-11-08 15:00:00',2000000,1873580,15342941,4366518,1361632,190997,12274353,3580536,16156830,1706956,N'Ca làm 2');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL003','CA007','NV004','2023-12-16','CH001','2023-12-16 06:30:00','2023-12-16 14:30:00',2000000,1949068,15452417,9122045,1097537,394469,12361934,3942014,21082456,1992946,N'Ca làm 3');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL004','CA010','NV002','2024-01-21','CH001','2024-01-21 07:30:00','2024-01-21 15:30:00',2000000,2170735,11925917,8479610,1001572,162250,9540734,3554346,17241705,1383611,N'Ca làm 4');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL005','CA002','NV003','2024-02-25','CH001','2024-02-25 14:00:00','2024-02-25 22:00:00',2000000,2191798,11255051,7085673,1922512,496568,9004041,2520296,13921644,328498,N'Ca làm 5');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL006','CA005','NV004','2024-04-01','CH002','2024-04-01 15:00:00','2024-04-01 23:00:00',2500000,2798128,15391997,7872852,2113629,147729,12313598,3762898,18503491,964770,N'Ca làm 6');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL007','CA008','NV002','2024-05-11','CH002','2024-05-11 14:30:00','2024-05-11 22:30:00',2500000,2600422,16437374,8424653,1377995,84965,13149899,4509902,20899067,1909480,N'Ca làm 7');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL008','CA011','NV003','2024-06-15','CH002','2024-06-15 15:30:00','2024-06-15 23:30:00',2500000,2409398,18144569,5160971,2330817,131073,14515655,3707495,18343650,1298097,N'Ca làm 8');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL009','CA003','NV002','2024-07-20','CH002','2024-07-20 22:00:00','2024-07-21 06:00:00',2500000,2254714,18757199,8031486,2333156,194622,15005759,3672998,21760907,1418284,N'Ca làm 9');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL010','CA006','NV003','2024-08-28','CH002','2024-08-28 23:00:00','2024-08-29 07:00:00',2500000,2781478,9721170,9967663,2273964,270485,7776936,2451748,14644384,-329730,N'Ca làm 10');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL011','CA009','NV004','2024-10-04','CH003','2024-10-04 22:30:00','2024-10-05 06:30:00',3000000,2830734,12782563,4703595,2100371,84049,10226050,3286876,12301738,456142,N'Ca làm 11');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL012','CA012','NV002','2024-11-08','CH003','2024-11-08 23:30:00','2024-11-09 07:30:00',3000000,2986042,15538325,11594258,1576578,77253,12430660,4517129,22478752,1531087,N'Ca làm 12');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL013','CA001','NV003','2024-12-15','CH003','2024-12-15 06:00:00','2024-12-15 14:00:00',3000000,3158723,9538698,11939089,2409467,116411,7630958,2656996,15951909,-501727,N'Ca làm 13');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL014','CA004','NV004','2025-01-22','CH003','2025-01-22 07:00:00','2025-01-22 15:00:00',3000000,3173041,13865064,11805364,555931,217525,11092051,5390123,21896972,2217082,N'Ca làm 14');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL015','CA007','NV002','2025-02-28','CH003','2025-02-28 06:30:00','2025-02-28 14:30:00',3000000,2755843,14651393,8211140,1284254,123615,11721114,4401868,18454664,1646025,N'Ca làm 15');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL016','CA010','NV003','2025-04-04','CH004','2025-04-04 07:30:00','2025-04-04 15:30:00',3200000,3304924,9369112,7144995,970891,14778,7495290,4207855,12328438,902931,N'Ca làm 16');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL017','CA002','NV002','2025-05-11','CH004','2025-05-11 14:00:00','2025-05-11 22:00:00',3200000,3234165,9662338,11039520,1998843,340766,7729870,3167790,15162249,-66375,N'Ca làm 17');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL018','CA005','NV003','2025-06-17','CH004','2025-06-17 15:00:00','2025-06-17 23:00:00',3200000,3251577,10450300,5154269,580327,150407,8360240,4761310,11673835,1509733,N'Ca làm 18');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL019','CA008','NV004','2025-07-23','CH004','2025-07-23 14:30:00','2025-07-23 22:30:00',3200000,3395404,19678150,10971860,791069,397851,15742520,6539965,26261090,3144561,N'Ca làm 19');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL020','CA011','NV002','2025-08-28','CH004','2025-08-28 15:30:00','2025-08-28 23:30:00',3200000,3391897,15526283,9161915,511012,474930,12421026,5986142,20502256,2594245,N'Ca làm 20');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL021','CA003','NV003','2025-10-06','CH005','2025-10-06 22:00:00','2025-10-07 06:00:00',3500000,3283074,8318832,6146845,952260,437761,6655066,3994580,9575656,711506,N'Ca làm 21');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL022','CA006','NV004','2025-11-09','CH005','2025-11-09 23:00:00','2025-11-10 07:00:00',3500000,3356782,17207407,11887186,2025121,319228,13765926,4773142,23250244,1416360,N'Ca làm 22');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL023','CA009','NV002','2025-12-16','CH005','2025-12-16 22:30:00','2025-12-17 06:30:00',3500000,3753408,15101036,4932702,2127751,151048,12080829,4645864,14254939,892456,N'Ca làm 23');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL024','CA012','NV003','2026-01-24','CH005','2026-01-24 23:30:00','2026-01-25 07:30:00',3500000,3449183,13052478,5022138,600137,125010,10441982,5459542,13849469,2010359,N'Ca làm 24');
INSERT INTO ChiTietCaLam (maChiTietCaLam,maCaLam,maNhanVien,ngayLam,maCauHinhTienDinhMucCa,thoiGianMoCaThucTe,thoiGianKetCaThucTe,soTienMoCa,soTienMoCaThucTe,soTienThuTienMat,soTienThuChuyenKhoan,soTienChiTienMat,soTienChiChuyenKhoan,soTienNopKet,soTienQuy,tienDoanhThuCa,soTienChenhLech,ghiChu) VALUES ('CTCL025','CA001','NV002','2026-03-01','CH005','2026-03-01 06:00:00','2026-03-01 14:00:00',3500000,3640218,18719831,10659708,1806128,239659,14975865,5578056,23833752,1937838,N'Ca làm 25');

-- ═══════════════════════════════════════════════════
-- 14. PhieuThu + ChiTietPhieuDatPhong
-- ═══════════════════════════════════════════════════
-- 14. ChiTietPhieuDatPhong
-- ═══════════════════════════════════════════════════
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP001','PDP001','P101',NULL,350000,N'DaHuy',NULL,NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP002','PDP002','P102','KH002',350000,N'DaTraPhong','2023-10-20 17:00:00','2023-10-23 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP003','PDP003','P103','KH003',350000,N'DaTraPhong','2023-10-29 15:00:00','2023-11-02 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP004','PDP004','P201','KH004',750000,N'DaTraPhong','2023-11-13 14:00:00','2023-11-14 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP005','PDP005','P202','KH005',750000,N'DaTraPhong','2023-12-04 15:00:00','2023-12-09 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP006','PDP006','P203','KH006',750000,N'DaTraPhong','2023-12-05 13:00:00','2023-12-10 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP007','PDP007','P301','KH007',1200000,N'DaTraPhong','2023-12-28 16:00:00','2024-01-02 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP008','PDP008','P302','KH008',1200000,N'DaTraPhong','2023-12-31 13:00:00','2024-01-04 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP009','PDP009','P303','KH009',1200000,N'DaTraPhong','2024-01-16 16:00:00','2024-01-17 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP010','PDP010','P401','KH010',1950000,N'DaTraPhong','2024-02-06 14:00:00','2024-02-07 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP011','PDP011','P402','KH011',1950000,N'DaTraPhong','2024-02-14 13:00:00','2024-02-15 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP012','PDP012','P403','KH012',1950000,N'DaTraPhong','2024-02-24 15:00:00','2024-02-28 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP013','PDP013','P101','KH013',350000,N'DaTraPhong','2024-03-14 14:00:00','2024-03-19 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP014','PDP014','P102','KH014',350000,N'DaTraPhong','2024-03-21 16:00:00','2024-03-26 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP015','PDP015','P103',NULL,350000,N'DaHuy',NULL,NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP016','PDP016','P201','KH016',750000,N'DaTraPhong','2024-04-15 15:00:00','2024-04-16 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP017','PDP017','P202','KH017',750000,N'DaTraPhong','2024-04-25 15:00:00','2024-04-29 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP018','PDP018','P203','KH018',750000,N'DaTraPhong','2024-05-11 17:00:00','2024-05-13 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP019','PDP019','P301','KH019',1200000,N'DaTraPhong','2024-05-24 17:00:00','2024-05-26 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP020','PDP020','P302','KH020',1200000,N'DaTraPhong','2024-06-09 14:00:00','2024-06-14 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP021','PDP021','P303','KH021',1200000,N'DaTraPhong','2024-06-13 14:00:00','2024-06-16 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP022','PDP022','P401','KH022',1950000,N'DaTraPhong','2024-06-30 13:00:00','2024-07-01 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP023','PDP023','P402','KH023',1950000,N'DaTraPhong','2024-07-14 15:00:00','2024-07-19 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP024','PDP024','P403','KH024',1950000,N'DaTraPhong','2024-07-23 16:00:00','2024-07-25 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP025','PDP025','P101','KH025',350000,N'DaTraPhong','2024-08-09 15:00:00','2024-08-13 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP026','PDP026','P102','KH026',350000,N'DaTraPhong','2024-08-22 14:00:00','2024-08-27 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP027','PDP027','P103','KH027',350000,N'DaTraPhong','2024-09-14 16:00:00','2024-09-17 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP028','PDP028','P201','KH028',750000,N'DaTraPhong','2024-09-16 16:00:00','2024-09-20 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP029','PDP029','P202',NULL,750000,N'DaHuy',NULL,NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP030','PDP030','P203','KH030',750000,N'DaTraPhong','2024-10-11 14:00:00','2024-10-12 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP031','PDP031','P301','KH031',1200000,N'DaTraPhong','2024-11-04 16:00:00','2024-11-07 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP032','PDP032','P302','KH032',1200000,N'DaTraPhong','2024-11-10 17:00:00','2024-11-15 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP033','PDP033','P303','KH033',1200000,N'DaTraPhong','2024-11-21 16:00:00','2024-11-23 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP034','PDP034','P401','KH034',1950000,N'DaTraPhong','2024-12-06 16:00:00','2024-12-10 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP035','PDP035','P402','KH035',1950000,N'DaTraPhong','2024-12-14 15:00:00','2024-12-18 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP036','PDP036','P403','KH036',1950000,N'DaTraPhong','2024-12-28 13:00:00','2025-01-01 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP037','PDP037','P101','KH037',350000,N'DaTraPhong','2025-01-09 15:00:00','2025-01-10 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP038','PDP038','P102','KH038',350000,N'DaTraPhong','2025-01-23 15:00:00','2025-01-28 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP039','PDP039','P103','KH039',350000,N'DaTraPhong','2025-02-08 13:00:00','2025-02-12 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP040','PDP040','P201','KH040',750000,N'DaTraPhong','2025-02-19 17:00:00','2025-02-20 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP041','PDP041','P202','KH041',750000,N'DaTraPhong','2025-03-04 13:00:00','2025-03-06 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP042','PDP042','P203','KH042',750000,N'DaTraPhong','2025-03-14 17:00:00','2025-03-17 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP043','PDP043','P301',NULL,1200000,N'DaHuy',NULL,NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP044','PDP044','P302','KH044',1200000,N'DaTraPhong','2025-04-16 14:00:00','2025-04-17 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP045','PDP045','P303','KH045',1200000,N'DaTraPhong','2025-04-24 13:00:00','2025-04-27 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP046','PDP046','P401','KH046',1950000,N'DaTraPhong','2025-05-13 14:00:00','2025-05-14 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP047','PDP047','P402','KH047',1950000,N'DaTraPhong','2025-05-12 14:00:00','2025-05-17 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP048','PDP048','P403','KH048',1950000,N'DaTraPhong','2025-06-05 15:00:00','2025-06-07 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP049','PDP049','P101','KH049',350000,N'DaTraPhong','2025-06-12 14:00:00','2025-06-13 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP050','PDP050','P102','KH050',350000,N'DaTraPhong','2025-06-20 16:00:00','2025-06-23 16:00:00');

INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP051','PDP051','P103','KH051',350000,N'DaTraPhong','2025-07-06 14:00:00','2025-07-08 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP052','PDP052','P201','KH052',750000,N'DaTraPhong','2025-07-13 13:00:00','2025-07-15 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP053','PDP052','P202','KH052',750000,N'DaTraPhong','2025-07-13 13:00:00','2025-07-15 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP054','PDP053','P203','KH053',750000,N'DaTraPhong','2025-08-04 15:00:00','2025-08-07 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP055','PDP054','P301','KH054',1200000,N'DaTraPhong','2025-08-13 15:00:00','2025-08-14 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP056','PDP055','P302','KH055',1200000,N'DaTraPhong','2025-08-22 17:00:00','2025-08-23 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP057','PDP056','P303','KH056',1200000,N'DaTraPhong','2025-09-09 15:00:00','2025-09-12 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP058','PDP057','P401','KH057',1950000,N'DaTraPhong','2025-09-18 16:00:00','2025-09-21 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP059','PDP058','P402','KH058',1950000,N'DaTraPhong','2025-10-02 13:00:00','2025-10-06 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP060','PDP059','P403','KH059',1950000,N'DaTraPhong','2025-10-17 14:00:00','2025-10-21 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP061','PDP059','P101','KH059',350000,N'DaTraPhong','2025-10-17 14:00:00','2025-10-21 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP062','PDP060','P102','KH060',350000,N'DaTraPhong','2025-10-29 15:00:00','2025-10-31 16:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP063','PDP061','P103','KH061',350000,N'DaTraPhong','2025-11-10 14:00:00','2025-11-14 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP064','PDP062','P201','KH062',750000,N'DaTraPhong','2025-11-19 15:00:00','2025-11-20 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP065','PDP063','P202','KH063',750000,N'DaTraPhong','2025-12-07 15:00:00','2025-12-08 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP066','PDP064','P203','KH064',750000,N'DaTraPhong','2025-12-19 16:00:00','2025-12-21 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP067','PDP065','P301','KH065',1200000,N'DaTraPhong','2026-01-06 16:00:00','2026-01-08 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP068','PDP066','P302','KH066',1200000,N'DaTraPhong','2026-04-12 16:00:00','2026-04-14 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP069','PDP066','P303','KH066',1200000,N'DaTraPhong','2026-04-12 16:00:00','2026-04-14 11:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP070','PDP067','P401','KH067',1950000,N'DaTraPhong','2026-04-12 16:00:00','2026-04-13 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP071','PDP068','P402','KH068',1950000,N'DaTraPhong','2026-04-11 18:00:00','2026-04-13 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP072','PDP069','P403','KH069',1950000,N'DaTraPhong','2026-04-10 16:00:00','2026-04-13 12:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP073','PDP070','P101','KH070',350000,N'DaTraPhong','2026-04-05 17:00:00','2026-04-08 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP074','PDP071','P102','KH071',350000,N'DaTraPhong','2026-04-04 17:00:00','2026-04-07 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP075','PDP072','P103','KH072',350000,N'DaTraPhong','2026-04-04 17:00:00','2026-04-07 15:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP076','PDP073','P201','KH073',750000,N'DaTraPhong','2026-04-02 16:00:00','2026-04-05 14:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP077','PDP074','P202','KH074',750000,N'DaTraPhong','2026-04-06 09:00:00','2026-04-09 13:00:00');
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP078','PDP075','P203','KH075',750000,N'DangLuuTru', '2026-04-19 14:00:00', NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP079','PDP076','P301','KH076',1200000,N'DangLuuTru', '2026-04-19 15:00:00', NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP080','PDP077','P302','KH077',1200000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP081','PDP078','P303','KH078',1200000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP082','PDP079','P401','KH079',1950000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP083','PDP080','P402','KH080',1950000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP084','PDP081','P403','KH081',1950000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP085','PDP082','P101','KH082',350000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP086','PDP083','P102','KH083',350000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP087','PDP084','P103','KH084',350000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP088','PDP085','P201','KH085',750000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP089','PDP086','P202','KH086',750000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP090','PDP087','P203','KH087',750000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP091','PDP088','P301','KH088',1200000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP092','PDP089','P302','KH089',1200000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP093','PDP090','P303','KH090',1200000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP094','PDP091','P401','KH091',1950000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP095','PDP092','P402','KH092',1950000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP096','PDP093','P403','KH093',1950000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP097','PDP094','P101','KH094',350000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP098','PDP095','P102','KH095',350000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP099','PDP096','P103','KH096',350000,N'ChoNhanPhong', NULL, NULL);
INSERT INTO ChiTietPhieuDatPhong (maChiTietPhieuDatPhong,maPhieuDatPhong,maPhong,maKhachHang,donGiaDat,trangThaiCTPDP,thoiGianNhanPhongThucTe,thoiGianTraPhongThucTe) VALUES ('CTPDP100','PDP097','P201','KH097',750000,N'ChoNhanPhong', NULL, NULL);

-- ═══════════════════════════════════════════════════
-- 15. PhieuThu
-- ═══════════════════════════════════════════════════
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT001','NV001','CTPDP001',350000,'2023-10-01 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT002','NV004','CTPDP002',350000,'2023-10-10 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT003','NV004','CTPDP003',350000,'2023-10-23 02:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT004','NV001','CTPDP004',750000,'2023-11-04 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT005','NV003','CTPDP005',750000,'2023-11-26 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT006','NV001','CTPDP006',750000,'2023-11-29 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT007','NV003','CTPDP007',1200000,'2023-12-22 02:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT008','NV002','CTPDP008',1200000,'2023-12-26 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT009','NV001','CTPDP009',1200000,'2024-01-11 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT010','NV002','CTPDP010',1950000,'2024-01-29 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT011','NV003','CTPDP011',1950000,'2024-02-05 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT012','NV001','CTPDP012',1950000,'2024-02-16 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT013','NV004','CTPDP013',350000,'2024-03-06 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT014','NV003','CTPDP014',350000,'2024-03-12 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT015','NV001','CTPDP015',350000,'2024-03-29 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT016','NV001','CTPDP016',750000,'2024-04-08 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT017','NV004','CTPDP017',750000,'2024-04-23 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT018','NV004','CTPDP018',750000,'2024-05-08 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT019','NV004','CTPDP019',1200000,'2024-05-19 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT020','NV001','CTPDP020',1200000,'2024-06-04 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT021','NV001','CTPDP021',1200000,'2024-06-11 02:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT022','NV002','CTPDP022',1950000,'2024-06-26 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT023','NV003','CTPDP023',1950000,'2024-07-09 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT024','NV004','CTPDP024',1950000,'2024-07-21 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT025','NV002','CTPDP025',350000,'2024-07-31 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT026','NV001','CTPDP026',350000,'2024-08-13 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT027','NV004','CTPDP027',350000,'2024-09-04 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT028','NV002','CTPDP028',750000,'2024-09-07 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT029','NV002','CTPDP029',750000,'2024-09-27 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT030','NV003','CTPDP030',750000,'2024-10-07 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT031','NV002','CTPDP031',1200000,'2024-10-25 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT032','NV002','CTPDP032',1200000,'2024-11-01 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT033','NV004','CTPDP033',1200000,'2024-11-11 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT034','NV004','CTPDP034',1950000,'2024-11-29 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT035','NV002','CTPDP035',1950000,'2024-12-07 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT036','NV004','CTPDP036',1950000,'2024-12-24 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT037','NV004','CTPDP037',350000,'2025-01-01 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT038','NV002','CTPDP038',350000,'2025-01-13 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT039','NV003','CTPDP039',350000,'2025-02-01 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT040','NV003','CTPDP040',750000,'2025-02-12 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT041','NV002','CTPDP041',750000,'2025-02-23 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT042','NV001','CTPDP042',750000,'2025-03-11 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT043','NV001','CTPDP043',1200000,'2025-03-27 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT044','NV002','CTPDP044',1200000,'2025-04-10 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT045','NV002','CTPDP045',1200000,'2025-04-17 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT046','NV003','CTPDP046',1950000,'2025-05-05 02:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT047','NV004','CTPDP047',1950000,'2025-05-09 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT048','NV003','CTPDP048',1950000,'2025-05-29 02:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT049','NV001','CTPDP049',350000,'2025-06-09 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT050','NV002','CTPDP050',350000,'2025-06-17 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT051','NV002','CTPDP051',350000,'2025-07-06 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT052','NV004','CTPDP052',750000,'2025-07-13 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT053','NV003','CTPDP053',750000,'2025-08-04 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT054','NV003','CTPDP054',1200000,'2025-08-13 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT055','NV003','CTPDP055',1200000,'2025-08-22 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT056','NV004','CTPDP056',1200000,'2025-09-09 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT057','NV001','CTPDP057',1950000,'2025-09-18 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT058','NV002','CTPDP058',1950000,'2025-10-02 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT059','NV003','CTPDP059',1950000,'2025-10-17 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT060','NV002','CTPDP060',350000,'2025-10-29 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT061','NV002','CTPDP061',350000,'2025-11-10 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT062','NV004','CTPDP062',350000,'2025-11-19 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT063','NV001','CTPDP063',750000,'2025-12-07 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT064','NV001','CTPDP064',750000,'2025-12-19 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT065','NV001','CTPDP065',750000,'2026-01-06 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT066','NV002','CTPDP066',1200000,'2026-04-12 16:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT067','NV004','CTPDP067',1200000,'2026-04-12 16:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT068','NV004','CTPDP068',1950000,'2026-04-11 18:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT069','NV002','CTPDP069',1950000,'2026-04-10 16:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT070','NV004','CTPDP070',1950000,'2026-04-05 17:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT071','NV003','CTPDP071',350000,'2026-04-04 17:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT072','NV002','CTPDP072',350000,'2026-04-04 17:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT073','NV003','CTPDP073',350000,'2026-04-02 16:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT074','NV003','CTPDP074',750000,'2026-04-06 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT075','NV004','CTPDP075',750000,'2026-04-11 03:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT076','NV003','CTPDP076',750000,'2026-04-15 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT077','NV004','CTPDP077',1200000,'2026-04-06 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT078','NV002','CTPDP078',1200000,'2026-04-07 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT079','NV001','CTPDP079',1200000,'2026-04-08 02:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT080','NV001','CTPDP080',1950000,'2026-04-09 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT081','NV001','CTPDP081',1950000,'2026-04-16 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT082','NV004','CTPDP082',1950000,'2026-04-15 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT083','NV001','CTPDP083',350000,'2026-04-07 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT084','NV002','CTPDP084',350000,'2026-04-07 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT085','NV004','CTPDP085',350000,'2026-04-04 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT086','NV003','CTPDP086',750000,'2026-04-07 01:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT087','NV002','CTPDP087',750000,'2026-04-14 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT088','NV003','CTPDP088',750000,'2026-04-15 02:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT089','NV001','CTPDP089',1200000,'2026-04-15 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT090','NV002','CTPDP090',1200000,'2026-04-13 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT091','NV001','CTPDP091',1200000,'2026-04-08 04:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT092','NV002','CTPDP092',1950000,'2026-04-11 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT093','NV003','CTPDP093',1950000,'2026-04-10 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT094','NV003','CTPDP094',1950000,'2026-04-07 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT095','NV003','CTPDP095',350000,'2026-04-06 01:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT096','NV002','CTPDP096',350000,'2026-04-11 04:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT097','NV002','CTPDP097',350000,'2026-04-06 02:00:00',N'ChuyenKhoan',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT098','NV004','CTPDP098',750000,'2026-04-12 03:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT099','NV001','CTPDP099',750000,'2026-04-15 02:00:00',N'TienMat',NULL);
INSERT INTO PhieuThu (maPhieuThu,maNhanVienLap,maChiTietPDP,soTienCoc,ngayThanhToan,phuongThucThanhToan,ghiChu) VALUES ('PHT100','NV002','CTPDP100',750000,'2026-04-12 03:00:00',N'TienMat',NULL);


-- ═══════════════════════════════════════════════════
-- 15. ChiTietDichVu
-- ═══════════════════════════════════════════════════
INSERT INTO ChiTietDichVu (maChiTietPhieuDatPhong, maDichVu, soLuong, thoiDiemSuDung, ghiChu) VALUES 
('CTPDP051', 'DV001', 2, '2023-10-15 15:30:00', NULL),
('CTPDP051', 'DV002', 1, '2023-10-15 16:00:00', NULL),
('CTPDP052', 'DV005', 2, '2023-10-23 19:00:00', NULL),
('CTPDP052', 'DV007', 3, '2023-10-23 20:30:00', NULL),
('CTPDP053', 'DV010', 1, '2023-11-02 09:00:00', NULL),
('CTPDP054', 'DV001', 5, '2023-11-13 15:00:00', NULL),
('CTPDP054', 'DV003', 2, '2023-11-13 16:30:00', NULL),
('CTPDP055', 'DV015', 1, '2023-12-06 08:00:00', NULL),
('CTPDP056', 'DV016', 1, '2023-12-09 10:00:00', NULL),
('CTPDP057', 'DV001', 3, '2024-01-01 19:00:00', NULL),
('CTPDP058', 'DV004', 1, '2024-01-02 21:00:00', NULL),
('CTPDP059', 'DV010', 2, '2024-01-17 08:30:00', NULL),
('CTPDP060', 'DV008', 3, '2024-02-06 18:00:00', NULL),
('CTPDP061', 'DV001', 2, '2024-02-14 15:00:00', NULL),
('CTPDP062', 'DV002', 2, '2024-02-26 16:30:00', NULL),
('CTPDP063', 'DV015', 1, '2024-03-16 09:00:00', NULL),
('CTPDP064', 'DV018', 1, '2024-03-22 22:00:00', NULL),
('CTPDP065', 'DV001', 4, '2024-04-16 10:00:00', NULL),
('CTPDP066', 'DV003', 2, '2024-04-26 19:00:00', NULL),
('CTPDP067', 'DV011', 1, '2024-05-11 23:00:00', NULL),
('CTPDP068', 'DV005', 2, '2024-05-25 15:30:00', NULL),
('CTPDP069', 'DV007', 1, '2024-06-10 20:00:00', NULL),
('CTPDP070', 'DV001', 2, '2024-06-14 16:30:00', NULL),
('CTPDP071', 'DV002', 1, '2024-06-30 21:00:00', NULL),
('CTPDP072', 'DV010', 1, '2024-07-16 22:00:00', NULL),
('CTPDP073', 'DV001', 3, '2024-07-23 20:00:00', NULL),
('CTPDP074', 'DV008', 2, '2024-08-11 15:30:00', NULL),
('CTPDP075', 'DV001', 5, '2024-08-23 20:30:00', NULL),
('CTPDP076', 'DV003', 2, '2024-09-15 22:00:00', NULL),
('CTPDP077', 'DV015', 1, '2024-09-17 21:00:00', NULL),
('CTPDP078', 'DV016', 1, '2024-10-12 00:30:00', NULL),
('CTPDP079', 'DV001', 2, '2024-11-06 23:30:00', NULL),
('CTPDP080', 'DV002', 1, '2024-11-12 06:30:00', NULL),
('CTPDP081', 'DV010', 2, '2024-11-22 21:00:00', NULL),
('CTPDP082', 'DV005', 3, '2024-12-07 00:30:00', NULL),
('CTPDP083', 'DV001', 4, '2024-12-16 08:00:00', NULL),
('CTPDP084', 'DV003', 2, '2024-12-29 13:00:00', NULL),
('CTPDP085', 'DV011', 1, '2025-01-09 18:00:00', NULL),
('CTPDP086', 'DV001', 3, '2025-01-24 04:00:00', NULL),
('CTPDP087', 'DV002', 1, '2025-02-09 10:00:00', NULL),
('CTPDP088', 'DV015', 1, '2025-02-19 23:00:00', NULL),
('CTPDP089', 'DV001', 2, '2025-03-04 23:00:00', NULL),
('CTPDP090', 'DV003', 1, '2025-03-15 08:30:00', NULL),
('CTPDP091', 'DV011', 1, '2025-04-16 19:30:00', NULL),
('CTPDP092', 'DV001', 5, '2025-04-25 15:00:00', NULL),
('CTPDP093', 'DV005', 2, '2025-05-13 18:00:00', NULL),
('CTPDP094', 'DV001', 2, '2025-05-13 03:00:00', NULL),
('CTPDP095', 'DV002', 1, '2025-06-05 22:30:00', NULL),
('CTPDP096', 'DV015', 1, '2025-06-12 17:00:00', NULL),
('CTPDP097', 'DV001', 3, '2025-06-21 02:00:00', NULL),
('CTPDP098', 'DV003', 2, '2025-07-17 16:30:00', NULL),
('CTPDP099', 'DV010', 1, '2025-07-20 19:30:00', NULL),
('CTPDP100', 'DV001', 2, '2025-08-13 23:00:00', NULL);
-- Tổng ChiTietDichVu: 98 records

-- ═══════════════════════════════════════════════════
-- 16. HoaDon (300 records)
-- ═══════════════════════════════════════════════════
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD001','2023-10-23 15:00:00','CTCL002','PDP002','2023-10-23 15:46:00',NULL,0,N'TienMat',NULL,1950000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD002','2023-10-22 04:00:00','CTCL002','PDP002','2023-10-22 04:00:00',NULL,0,N'TienMat',NULL,409302);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD003','2023-10-21 19:00:00','CTCL002','PDP002','2023-10-21 19:00:00',NULL,0,N'TienMat',NULL,122792);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD004','2023-11-02 16:00:00','CTCL002','PDP003','2023-11-02 16:19:00',NULL,0,N'ChuyenKhoan',NULL,2600000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD005','2023-10-30 01:00:00','CTCL002','PDP003','2023-10-30 01:00:00',NULL,0,N'ChuyenKhoan',NULL,277895);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD006','2023-10-31 04:00:00','CTCL002','PDP003','2023-10-31 05:00:00',NULL,0,N'ChuyenKhoan',NULL,207156);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD007','2023-11-01 06:00:00','CTCL002','PDP003','2023-11-01 06:00:00',NULL,0,N'ChuyenKhoan',NULL,239333);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD008','2023-11-14 12:00:00','CTCL002','PDP004','2023-11-14 12:48:00',NULL,0,N'ChuyenKhoan',NULL,550000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD009','2023-11-13 22:00:00','CTCL002','PDP004','2023-11-13 23:00:00',NULL,0,N'ChuyenKhoan',NULL,106084);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD010','2023-11-13 20:00:00','CTCL002','PDP004','2023-11-13 21:00:00',NULL,0,N'ChuyenKhoan',NULL,53548);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD011','2023-11-14 04:00:00','CTCL002','PDP004','2023-11-14 05:00:00',NULL,0,N'ChuyenKhoan',NULL,491247);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD012','2023-12-09 11:00:00','CTCL003','PDP005','2023-12-09 11:38:00','KM001',0,N'ChuyenKhoan',NULL,1487500);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD013','2023-12-06 11:00:00','CTCL003','PDP005','2023-12-06 12:00:00',NULL,0,N'ChuyenKhoan',NULL,477544);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD014','2023-12-08 04:00:00','CTCL003','PDP005','2023-12-08 06:00:00',NULL,0,N'ChuyenKhoan',NULL,121368);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD015','2023-12-06 07:00:00','CTCL003','PDP005','2023-12-06 08:00:00',NULL,0,N'ChuyenKhoan',NULL,366256);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD016','2023-12-08 09:00:00','CTCL003','PDP005','2023-12-08 09:00:00',NULL,0,N'ChuyenKhoan',NULL,301139);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD017','2023-12-10 14:00:00','CTCL003','PDP006','2023-12-10 14:57:00','KM001',325000,N'ChuyenKhoan',NULL,3087500);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD018','2023-12-09 07:00:00','CTCL003','PDP006','2023-12-09 09:00:00',NULL,0,N'ChuyenKhoan',NULL,307429);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD019','2023-12-08 16:00:00','CTCL003','PDP006','2023-12-08 16:00:00',NULL,0,N'ChuyenKhoan',NULL,220858);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD020','2023-12-07 15:00:00','CTCL003','PDP006','2023-12-07 16:00:00',NULL,0,N'ChuyenKhoan',NULL,478078);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD021','2024-01-02 16:00:00','CTCL003','PDP007','2024-01-02 16:47:00','KM001',0,N'TienMat',NULL,1487500);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD022','2023-12-31 15:00:00','CTCL003','PDP007','2023-12-31 15:00:00',NULL,0,N'TienMat',NULL,407413);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD023','2023-12-31 16:00:00','CTCL003','PDP007','2023-12-31 16:00:00',NULL,0,N'TienMat',NULL,431269);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD024','2023-12-31 05:00:00','CTCL003','PDP007','2023-12-31 07:00:00',NULL,0,N'TienMat',NULL,159916);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD025','2024-01-04 15:00:00','CTCL004','PDP008','2024-01-04 16:00:00','KM001',0,N'TienMat',NULL,2210000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD026','2024-01-02 19:00:00','CTCL004','PDP008','2024-01-02 21:00:00',NULL,0,N'TienMat',NULL,311778);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD027','2024-01-01 08:00:00','CTCL004','PDP008','2024-01-01 10:00:00',NULL,0,N'TienMat',NULL,208771);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD028','2024-01-01 21:00:00','CTCL004','PDP008','2024-01-01 22:00:00',NULL,0,N'TienMat',NULL,395329);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD029','2024-01-17 16:00:00','CTCL004','PDP009','2024-01-17 16:14:00',NULL,0,N'ChuyenKhoan',NULL,450000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD030','2024-01-17 08:00:00','CTCL004','PDP009','2024-01-17 10:00:00',NULL,0,N'ChuyenKhoan',NULL,301257);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD031','2024-01-17 12:00:00','CTCL004','PDP009','2024-01-17 13:00:00',NULL,0,N'ChuyenKhoan',NULL,330162);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD032','2024-02-07 11:00:00','CTCL004','PDP010','2024-02-07 11:44:00','KM002',0,N'ChuyenKhoan',NULL,280000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD033','2024-02-06 17:00:00','CTCL004','PDP010','2024-02-06 18:00:00',NULL,0,N'ChuyenKhoan',NULL,417858);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD034','2024-02-07 09:00:00','CTCL004','PDP010','2024-02-07 11:00:00',NULL,0,N'ChuyenKhoan',NULL,384590);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD035','2024-02-06 18:00:00','CTCL004','PDP010','2024-02-06 18:00:00',NULL,0,N'ChuyenKhoan',NULL,453153);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD036','2024-02-06 23:00:00','CTCL004','PDP010','2024-02-07 01:00:00',NULL,0,N'ChuyenKhoan',NULL,398491);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD037','2024-02-15 12:00:00','CTCL005','PDP011','2024-02-15 12:58:00','KM002',475000,N'ChuyenKhoan',NULL,1115000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD038','2024-02-15 01:00:00','CTCL005','PDP011','2024-02-15 02:00:00',NULL,0,N'ChuyenKhoan',NULL,105545);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD039','2024-02-14 15:00:00','CTCL005','PDP011','2024-02-14 15:00:00',NULL,0,N'ChuyenKhoan',NULL,185653);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD040','2024-02-14 22:00:00','CTCL005','PDP011','2024-02-15 00:00:00',NULL,0,N'ChuyenKhoan',NULL,441566);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD041','2024-02-28 16:00:00','CTCL005','PDP012','2024-02-28 16:38:00',NULL,0,N'TienMat',NULL,2600000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD042','2024-02-26 16:00:00','CTCL005','PDP012','2024-02-26 17:00:00',NULL,0,N'TienMat',NULL,292778);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD043','2024-02-27 09:00:00','CTCL005','PDP012','2024-02-27 09:00:00',NULL,0,N'TienMat',NULL,230862);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD044','2024-02-24 20:00:00','CTCL005','PDP012','2024-02-24 21:00:00',NULL,0,N'TienMat',NULL,104813);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD045','2024-02-26 06:00:00','CTCL005','PDP012','2024-02-26 07:00:00',NULL,0,N'TienMat',NULL,95012);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD046','2024-03-19 14:00:00','CTCL006','PDP013','2024-03-19 14:32:00','KM004',0,N'TienMat',NULL,3562500);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD047','2024-03-16 07:00:00','CTCL006','PDP013','2024-03-16 08:00:00',NULL,0,N'TienMat',NULL,288725);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD048','2024-03-15 18:00:00','CTCL006','PDP013','2024-03-15 20:00:00',NULL,0,N'TienMat',NULL,303192);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD049','2024-03-26 13:00:00','CTCL006','PDP014','2024-03-26 13:56:00','KM004',0,N'ChuyenKhoan',NULL,1312500);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD050','2024-03-25 11:00:00','CTCL006','PDP014','2024-03-25 12:00:00',NULL,0,N'ChuyenKhoan',NULL,217200);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD051','2024-03-22 02:00:00','CTCL006','PDP014','2024-03-22 03:00:00',NULL,0,N'ChuyenKhoan',NULL,73426);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD052','2024-03-25 12:00:00','CTCL006','PDP014','2024-03-25 12:00:00',NULL,0,N'ChuyenKhoan',NULL,61841);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD053','2024-04-16 15:00:00','CTCL006','PDP016','2024-04-16 15:57:00',NULL,0,N'TienMat',NULL,550000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD054','2024-04-16 00:00:00','CTCL006','PDP016','2024-04-16 02:00:00',NULL,0,N'TienMat',NULL,141463);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD055','2024-04-16 10:00:00','CTCL006','PDP016','2024-04-16 10:00:00',NULL,0,N'TienMat',NULL,223533);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD056','2024-04-16 10:00:00','CTCL006','PDP016','2024-04-16 11:00:00',NULL,0,N'TienMat',NULL,292249);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD057','2024-04-29 12:00:00','CTCL007','PDP017','2024-04-29 12:21:00',NULL,0,N'TienMat',NULL,1800000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD058','2024-04-28 00:00:00','CTCL007','PDP017','2024-04-28 01:00:00',NULL,0,N'TienMat',NULL,65305);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD059','2024-04-26 18:00:00','CTCL007','PDP017','2024-04-26 19:00:00',NULL,0,N'TienMat',NULL,360485);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD060','2024-05-13 11:00:00','CTCL007','PDP018','2024-05-13 11:23:00',NULL,0,N'TienMat',NULL,1300000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD061','2024-05-12 12:00:00','CTCL007','PDP018','2024-05-12 14:00:00',NULL,0,N'TienMat',NULL,474007);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD062','2024-05-11 23:00:00','CTCL007','PDP018','2024-05-12 01:00:00',NULL,0,N'TienMat',NULL,103347);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD063','2024-05-13 05:00:00','CTCL007','PDP018','2024-05-13 05:00:00',NULL,0,N'TienMat',NULL,241780);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD064','2024-05-26 12:00:00','CTCL007','PDP019','2024-05-26 12:43:00',NULL,325000,N'ChuyenKhoan',NULL,1625000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD065','2024-05-25 15:00:00','CTCL007','PDP019','2024-05-25 17:00:00',NULL,0,N'ChuyenKhoan',NULL,253758);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD066','2024-05-25 20:00:00','CTCL007','PDP019','2024-05-25 22:00:00',NULL,0,N'ChuyenKhoan',NULL,109890);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD067','2024-05-25 17:00:00','CTCL007','PDP019','2024-05-25 18:00:00',NULL,0,N'ChuyenKhoan',NULL,493294);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD068','2024-06-14 12:00:00','CTCL008','PDP020','2024-06-14 12:49:00','KM005',0,N'ChuyenKhoan',NULL,2925000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD069','2024-06-12 19:00:00','CTCL008','PDP020','2024-06-12 19:00:00',NULL,0,N'ChuyenKhoan',NULL,402379);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD070','2024-06-10 09:00:00','CTCL008','PDP020','2024-06-10 10:00:00',NULL,0,N'ChuyenKhoan',NULL,111793);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD071','2024-06-10 22:00:00','CTCL008','PDP020','2024-06-10 23:00:00',NULL,0,N'ChuyenKhoan',NULL,111314);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD072','2024-06-16 12:00:00','CTCL008','PDP021','2024-06-16 12:42:00','KM005',0,N'TienMat',NULL,2565000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD073','2024-06-14 16:00:00','CTCL008','PDP021','2024-06-14 17:00:00',NULL,0,N'TienMat',NULL,362698);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD074','2024-06-14 00:00:00','CTCL008','PDP021','2024-06-14 02:00:00',NULL,0,N'TienMat',NULL,251174);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD075','2024-07-01 12:00:00','CTCL008','PDP022','2024-07-01 12:45:00','KM005',195000,N'TienMat',NULL,690000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD076','2024-06-30 20:00:00','CTCL008','PDP022','2024-06-30 21:00:00',NULL,0,N'TienMat',NULL,201432);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD077','2024-06-30 19:00:00','CTCL008','PDP022','2024-06-30 19:00:00',NULL,0,N'TienMat',NULL,214930);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD078','2024-07-01 05:00:00','CTCL008','PDP022','2024-07-01 07:00:00',NULL,0,N'TienMat',NULL,78107);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD079','2024-07-19 11:00:00','CTCL009','PDP023','2024-07-19 11:18:00','KM005',0,N'ChuyenKhoan',NULL,1575000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD080','2024-07-15 17:00:00','CTCL009','PDP023','2024-07-15 18:00:00',NULL,0,N'ChuyenKhoan',NULL,344430);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD081','2024-07-17 09:00:00','CTCL009','PDP023','2024-07-17 11:00:00',NULL,0,N'ChuyenKhoan',NULL,309506);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD082','2024-07-16 21:00:00','CTCL009','PDP023','2024-07-16 23:00:00',NULL,0,N'ChuyenKhoan',NULL,307805);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD083','2024-07-25 15:00:00','CTCL009','PDP024','2024-07-25 15:41:00','KM005',0,N'ChuyenKhoan',NULL,1170000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD084','2024-07-24 04:00:00','CTCL009','PDP024','2024-07-24 04:00:00',NULL,0,N'ChuyenKhoan',NULL,346431);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD085','2024-07-23 19:00:00','CTCL009','PDP024','2024-07-23 19:00:00',NULL,0,N'ChuyenKhoan',NULL,203139);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD086','2024-07-23 20:00:00','CTCL009','PDP024','2024-07-23 21:00:00',NULL,0,N'ChuyenKhoan',NULL,167882);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD087','2024-08-13 15:00:00','CTCL010','PDP025','2024-08-13 15:46:00','KM005',0,N'ChuyenKhoan',NULL,3420000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD088','2024-08-12 08:00:00','CTCL010','PDP025','2024-08-12 10:00:00',NULL,0,N'ChuyenKhoan',NULL,317809);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD089','2024-08-10 07:00:00','CTCL010','PDP025','2024-08-10 09:00:00',NULL,0,N'ChuyenKhoan',NULL,109877);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD090','2024-08-11 03:00:00','CTCL010','PDP025','2024-08-11 05:00:00',NULL,0,N'ChuyenKhoan',NULL,481637);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD091','2024-08-11 15:00:00','CTCL010','PDP025','2024-08-11 17:00:00',NULL,0,N'ChuyenKhoan',NULL,481285);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD092','2024-08-27 15:00:00','CTCL010','PDP026','2024-08-27 15:44:00','KM005',0,N'ChuyenKhoan',NULL,2925000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD093','2024-08-23 19:00:00','CTCL010','PDP026','2024-08-23 20:00:00',NULL,0,N'ChuyenKhoan',NULL,103695);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD094','2024-08-26 03:00:00','CTCL010','PDP026','2024-08-26 03:00:00',NULL,0,N'ChuyenKhoan',NULL,206085);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD095','2024-09-17 16:00:00','CTCL011','PDP027','2024-09-17 16:15:00','KM006',0,N'ChuyenKhoan',NULL,1755000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD096','2024-09-15 22:00:00','CTCL011','PDP027','2024-09-15 22:00:00',NULL,0,N'ChuyenKhoan',NULL,456654);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD097','2024-09-16 21:00:00','CTCL011','PDP027','2024-09-16 21:00:00',NULL,0,N'ChuyenKhoan',NULL,160036);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD098','2024-09-20 16:00:00','CTCL011','PDP028','2024-09-20 16:55:00','KM006',0,N'ChuyenKhoan',NULL,1620000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD099','2024-09-19 00:00:00','CTCL011','PDP028','2024-09-19 00:00:00',NULL,0,N'ChuyenKhoan',NULL,373040);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD100','2024-09-17 11:00:00','CTCL011','PDP028','2024-09-17 11:00:00',NULL,0,N'ChuyenKhoan',NULL,476523);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD101','2024-09-17 20:00:00','CTCL011','PDP028','2024-09-17 20:00:00',NULL,0,N'ChuyenKhoan',NULL,348883);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD102','2024-09-18 14:00:00','CTCL011','PDP028','2024-09-18 16:00:00',NULL,0,N'ChuyenKhoan',NULL,197369);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD103','2024-10-12 13:00:00','CTCL011','PDP030','2024-10-12 13:55:00','KM006',0,N'ChuyenKhoan',NULL,720000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD104','2024-10-12 01:00:00','CTCL011','PDP030','2024-10-12 02:00:00',NULL,0,N'ChuyenKhoan',NULL,350278);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD105','2024-10-12 00:00:00','CTCL011','PDP030','2024-10-12 02:00:00',NULL,0,N'ChuyenKhoan',NULL,406148);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD106','2024-10-11 19:00:00','CTCL011','PDP030','2024-10-11 19:00:00',NULL,0,N'ChuyenKhoan',NULL,443265);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD107','2024-10-12 05:00:00','CTCL011','PDP030','2024-10-12 05:00:00',NULL,0,N'ChuyenKhoan',NULL,195397);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD108','2024-11-07 15:00:00','CTCL012','PDP031','2024-11-07 15:55:00','KM006',475000,N'TienMat',NULL,3040000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD109','2024-11-05 14:00:00','CTCL012','PDP031','2024-11-05 14:00:00',NULL,0,N'TienMat',NULL,449231);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD110','2024-11-06 23:00:00','CTCL012','PDP031','2024-11-07 01:00:00',NULL,0,N'TienMat',NULL,255888);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD111','2024-11-06 01:00:00','CTCL012','PDP031','2024-11-06 01:00:00',NULL,0,N'TienMat',NULL,352737);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD112','2024-11-06 10:00:00','CTCL012','PDP031','2024-11-06 11:00:00',NULL,0,N'TienMat',NULL,379154);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD113','2024-11-15 14:00:00','CTCL012','PDP032','2024-11-15 14:50:00','KM006',0,N'TienMat',NULL,1575000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD114','2024-11-11 06:00:00','CTCL012','PDP032','2024-11-11 07:00:00',NULL,0,N'TienMat',NULL,320329);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD115','2024-11-12 06:00:00','CTCL012','PDP032','2024-11-12 08:00:00',NULL,0,N'TienMat',NULL,243499);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD116','2024-11-13 05:00:00','CTCL012','PDP032','2024-11-13 06:00:00',NULL,0,N'TienMat',NULL,221593);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD117','2024-11-23 14:00:00','CTCL012','PDP033','2024-11-23 14:50:00','KM006',175000,N'ChuyenKhoan',NULL,805000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD118','2024-11-22 16:00:00','CTCL012','PDP033','2024-11-22 16:00:00',NULL,0,N'ChuyenKhoan',NULL,467164);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD119','2024-11-23 04:00:00','CTCL012','PDP033','2024-11-23 05:00:00',NULL,0,N'ChuyenKhoan',NULL,164205);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD120','2024-11-22 21:00:00','CTCL012','PDP033','2024-11-22 21:00:00',NULL,0,N'ChuyenKhoan',NULL,309373);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD121','2024-11-22 11:00:00','CTCL012','PDP033','2024-11-22 12:00:00',NULL,0,N'ChuyenKhoan',NULL,484290);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD122','2024-12-10 14:00:00','CTCL013','PDP034','2024-12-10 14:46:00','KM006',0,N'TienMat',NULL,2340000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD123','2024-12-09 08:00:00','CTCL013','PDP034','2024-12-09 09:00:00',NULL,0,N'TienMat',NULL,407853);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD124','2024-12-07 00:00:00','CTCL013','PDP034','2024-12-07 00:00:00',NULL,0,N'TienMat',NULL,102205);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD125','2024-12-09 04:00:00','CTCL013','PDP034','2024-12-09 04:00:00',NULL,0,N'TienMat',NULL,115136);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD126','2024-12-18 16:00:00','CTCL013','PDP035','2024-12-18 16:37:00',NULL,0,N'TienMat',NULL,1800000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD127','2024-12-15 18:00:00','CTCL013','PDP035','2024-12-15 20:00:00',NULL,0,N'TienMat',NULL,119160);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD128','2024-12-16 07:00:00','CTCL013','PDP035','2024-12-16 07:00:00',NULL,0,N'TienMat',NULL,193665);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD129','2025-01-01 11:00:00','CTCL013','PDP036','2025-01-01 11:15:00',NULL,0,N'ChuyenKhoan',NULL,2600000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD130','2024-12-30 14:00:00','CTCL013','PDP036','2024-12-30 16:00:00',NULL,0,N'ChuyenKhoan',NULL,390216);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD131','2024-12-29 12:00:00','CTCL013','PDP036','2024-12-29 12:00:00',NULL,0,N'ChuyenKhoan',NULL,257797);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD132','2025-01-10 12:00:00','CTCL014','PDP037','2025-01-10 12:37:00','KM007',0,N'TienMat',NULL,520000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD133','2025-01-09 19:00:00','CTCL014','PDP037','2025-01-09 21:00:00',NULL,0,N'TienMat',NULL,99903);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD134','2025-01-09 17:00:00','CTCL014','PDP037','2025-01-09 17:00:00',NULL,0,N'TienMat',NULL,299984);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD135','2025-01-09 19:00:00','CTCL014','PDP037','2025-01-09 19:00:00',NULL,0,N'TienMat',NULL,361259);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD136','2025-01-10 00:00:00','CTCL014','PDP037','2025-01-10 02:00:00',NULL,0,N'TienMat',NULL,406506);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD137','2025-01-28 16:00:00','CTCL014','PDP038','2025-01-28 16:37:00',NULL,325000,N'TienMat',NULL,3575000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD138','2025-01-27 09:00:00','CTCL014','PDP038','2025-01-27 09:00:00',NULL,0,N'TienMat',NULL,300452);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD139','2025-01-24 02:00:00','CTCL014','PDP038','2025-01-24 02:00:00',NULL,0,N'TienMat',NULL,250838);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD140','2025-01-24 04:00:00','CTCL014','PDP038','2025-01-24 06:00:00',NULL,0,N'TienMat',NULL,472553);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD141','2025-02-12 13:00:00','CTCL015','PDP039','2025-02-12 13:34:00','KM009',475000,N'TienMat',NULL,3515000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD142','2025-02-09 08:00:00','CTCL015','PDP039','2025-02-09 10:00:00',NULL,0,N'TienMat',NULL,405014);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD143','2025-02-09 09:00:00','CTCL015','PDP039','2025-02-09 09:00:00',NULL,0,N'TienMat',NULL,328139);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD144','2025-02-20 15:00:00','CTCL015','PDP040','2025-02-20 15:32:00','KM008',225000,N'ChuyenKhoan',NULL,548000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD145','2025-02-20 01:00:00','CTCL015','PDP040','2025-02-20 03:00:00',NULL,0,N'ChuyenKhoan',NULL,442308);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD146','2025-02-19 23:00:00','CTCL015','PDP040','2025-02-20 00:00:00',NULL,0,N'ChuyenKhoan',NULL,373001);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD147','2025-02-20 09:00:00','CTCL015','PDP040','2025-02-20 09:00:00',NULL,0,N'ChuyenKhoan',NULL,95449);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD148','2025-02-19 22:00:00','CTCL015','PDP040','2025-02-19 22:00:00',NULL,0,N'ChuyenKhoan',NULL,444498);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD149','2025-03-06 13:00:00','CTCL015','PDP041','2025-03-06 13:32:00',NULL,0,N'ChuyenKhoan',NULL,1300000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD150','2025-03-05 18:00:00','CTCL015','PDP041','2025-03-05 19:00:00',NULL,0,N'ChuyenKhoan',NULL,464752);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD151','2025-03-04 23:00:00','CTCL015','PDP041','2025-03-04 23:00:00',NULL,0,N'ChuyenKhoan',NULL,195210);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD152','2025-03-17 12:00:00','CTCL015','PDP042','2025-03-17 12:59:00',NULL,195000,N'ChuyenKhoan',NULL,2145000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD153','2025-03-16 15:00:00','CTCL015','PDP042','2025-03-16 15:00:00',NULL,0,N'ChuyenKhoan',NULL,494539);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD154','2025-03-17 01:00:00','CTCL015','PDP042','2025-03-17 03:00:00',NULL,0,N'ChuyenKhoan',NULL,208151);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD155','2025-03-15 08:00:00','CTCL015','PDP042','2025-03-15 10:00:00',NULL,0,N'ChuyenKhoan',NULL,368204);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD156','2025-03-16 03:00:00','CTCL015','PDP042','2025-03-16 03:00:00',NULL,0,N'ChuyenKhoan',NULL,442085);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD157','2025-04-17 13:00:00','CTCL016','PDP044','2025-04-17 14:00:00',NULL,0,N'TienMat',NULL,800000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD158','2025-04-16 23:00:00','CTCL016','PDP044','2025-04-17 00:00:00',NULL,0,N'TienMat',NULL,252315);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD159','2025-04-16 19:00:00','CTCL016','PDP044','2025-04-16 19:00:00',NULL,0,N'TienMat',NULL,311925);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD160','2025-04-16 18:00:00','CTCL016','PDP044','2025-04-16 20:00:00',NULL,0,N'TienMat',NULL,56326);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD161','2025-04-27 12:00:00','CTCL017','PDP045','2025-04-27 12:34:00',NULL,0,N'TienMat',NULL,1050000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD162','2025-04-26 20:00:00','CTCL017','PDP045','2025-04-26 22:00:00',NULL,0,N'TienMat',NULL,270653);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD163','2025-04-25 14:00:00','CTCL017','PDP045','2025-04-25 16:00:00',NULL,0,N'TienMat',NULL,408058);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD164','2025-04-25 02:00:00','CTCL017','PDP045','2025-04-25 03:00:00',NULL,0,N'TienMat',NULL,453894);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD165','2025-05-14 16:00:00','CTCL017','PDP046','2025-05-14 16:23:00',NULL,475000,N'ChuyenKhoan',NULL,1275000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD166','2025-05-13 17:00:00','CTCL017','PDP046','2025-05-13 17:00:00',NULL,0,N'ChuyenKhoan',NULL,463815);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD167','2025-05-14 04:00:00','CTCL017','PDP046','2025-05-14 06:00:00',NULL,0,N'ChuyenKhoan',NULL,200202);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD168','2025-05-14 08:00:00','CTCL017','PDP046','2025-05-14 09:00:00',NULL,0,N'ChuyenKhoan',NULL,272075);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD169','2025-05-17 14:00:00','CTCL017','PDP047','2025-05-17 14:27:00',NULL,0,N'TienMat',NULL,3250000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD170','2025-05-13 02:00:00','CTCL017','PDP047','2025-05-13 03:00:00',NULL,0,N'TienMat',NULL,91430);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD171','2025-05-15 09:00:00','CTCL017','PDP047','2025-05-15 09:00:00',NULL,0,N'TienMat',NULL,473656);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD172','2025-05-13 11:00:00','CTCL017','PDP047','2025-05-13 13:00:00',NULL,0,N'TienMat',NULL,221311);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD173','2025-05-14 18:00:00','CTCL017','PDP047','2025-05-14 20:00:00',NULL,0,N'TienMat',NULL,382552);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD174','2025-05-16 03:00:00','CTCL017','PDP047','2025-05-16 05:00:00',NULL,0,N'TienMat',NULL,387198);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD175','2025-06-07 13:00:00','CTCL018','PDP048','2025-06-07 13:56:00',NULL,0,N'ChuyenKhoan',NULL,1900000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD176','2025-06-06 08:00:00','CTCL018','PDP048','2025-06-06 08:00:00',NULL,0,N'ChuyenKhoan',NULL,178177);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD177','2025-06-05 22:00:00','CTCL018','PDP048','2025-06-05 23:00:00',NULL,0,N'ChuyenKhoan',NULL,110810);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD178','2025-06-06 22:00:00','CTCL018','PDP048','2025-06-07 00:00:00',NULL,0,N'ChuyenKhoan',NULL,369203);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD179','2025-06-13 12:00:00','CTCL018','PDP049','2025-06-13 12:17:00',NULL,0,N'TienMat',NULL,950000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD180','2025-06-12 16:00:00','CTCL018','PDP049','2025-06-12 18:00:00',NULL,0,N'TienMat',NULL,121938);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD181','2025-06-12 16:00:00','CTCL018','PDP049','2025-06-12 16:00:00',NULL,0,N'TienMat',NULL,310263);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD182','2025-06-13 03:00:00','CTCL018','PDP049','2025-06-13 05:00:00',NULL,0,N'TienMat',NULL,321173);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD183','2025-06-23 16:00:00','CTCL018','PDP050','2025-06-23 16:18:00',NULL,0,N'ChuyenKhoan',NULL,1350000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD184','2025-06-22 17:00:00','CTCL018','PDP050','2025-06-22 18:00:00',NULL,0,N'ChuyenKhoan',NULL,434269);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD185','2025-06-21 01:00:00','CTCL018','PDP050','2025-06-21 01:00:00',NULL,0,N'ChuyenKhoan',NULL,225642);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD186','2025-06-22 21:00:00','CTCL018','PDP050','2025-06-22 22:00:00',NULL,0,N'ChuyenKhoan',NULL,192596);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD187','2025-06-22 03:00:00','CTCL018','PDP050','2025-06-22 03:00:00',NULL,0,N'ChuyenKhoan',NULL,187861);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD188','2025-06-22 15:00:00','CTCL018','PDP050','2025-06-22 17:00:00',NULL,0,N'ChuyenKhoan',NULL,379007);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD189','2025-07-19 12:00:00','CTCL019','PDP051','2025-07-19 12:13:00',NULL,0,N'ChuyenKhoan',NULL,3800000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD190','2025-07-18 08:00:00','CTCL019','PDP051','2025-07-18 10:00:00',NULL,0,N'ChuyenKhoan',NULL,137493);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD191','2025-07-17 16:00:00','CTCL019','PDP051','2025-07-17 16:00:00',NULL,0,N'ChuyenKhoan',NULL,183754);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD192','2025-07-16 06:00:00','CTCL019','PDP051','2025-07-16 08:00:00',NULL,0,N'ChuyenKhoan',NULL,403433);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD193','2025-07-24 13:00:00','CTCL019','PDP052','2025-07-24 13:12:00',NULL,285000,N'TienMat',NULL,7885000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD194','2025-07-20 16:00:00','CTCL019','PDP052','2025-07-20 16:00:00',NULL,0,N'TienMat',NULL,74107);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD195','2025-07-23 03:00:00','CTCL019','PDP052','2025-07-23 04:00:00',NULL,0,N'TienMat',NULL,250791);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD196','2025-07-21 10:00:00','CTCL019','PDP052','2025-07-21 10:00:00',NULL,0,N'TienMat',NULL,499569);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD197','2025-07-20 19:00:00','CTCL019','PDP052','2025-07-20 21:00:00',NULL,0,N'TienMat',NULL,471063);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD198','2025-07-22 20:00:00','CTCL019','PDP052','2025-07-22 20:00:00',NULL,0,N'TienMat',NULL,218716);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD199','2025-08-18 11:00:00','CTCL020','PDP053','2025-08-18 11:27:00',NULL,0,N'ChuyenKhoan',NULL,2250000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD200','2025-08-14 02:00:00','CTCL020','PDP053','2025-08-14 04:00:00',NULL,0,N'ChuyenKhoan',NULL,245458);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD201','2025-08-14 08:00:00','CTCL020','PDP053','2025-08-14 10:00:00',NULL,0,N'ChuyenKhoan',NULL,403016);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD202','2025-08-13 23:00:00','CTCL020','PDP053','2025-08-13 23:00:00',NULL,0,N'ChuyenKhoan',NULL,167013);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD203','2025-08-16 13:00:00','CTCL020','PDP054','2025-08-16 13:14:00',NULL,0,N'ChuyenKhoan',NULL,280000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD204','2025-08-16 06:00:00','CTCL020','PDP054','2025-08-16 07:00:00',NULL,0,N'ChuyenKhoan',NULL,455551);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD205','2025-08-16 01:00:00','CTCL020','PDP054','2025-08-16 02:00:00',NULL,0,N'ChuyenKhoan',NULL,95290);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD206','2025-08-16 09:00:00','CTCL020','PDP054','2025-08-16 10:00:00',NULL,0,N'ChuyenKhoan',NULL,54178);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD207','2025-08-16 03:00:00','CTCL020','PDP054','2025-08-16 03:00:00',NULL,0,N'ChuyenKhoan',NULL,202879);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD208','2025-08-16 10:00:00','CTCL020','PDP054','2025-08-16 11:00:00',NULL,0,N'ChuyenKhoan',NULL,437750);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD209','2025-08-31 11:00:00','CTCL020','PDP055','2025-08-31 11:47:00',NULL,0,N'ChuyenKhoan',NULL,1050000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD210','2025-08-30 00:00:00','CTCL020','PDP055','2025-08-30 00:00:00',NULL,0,N'ChuyenKhoan',NULL,434021);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD211','2025-08-30 03:00:00','CTCL020','PDP055','2025-08-30 03:00:00',NULL,0,N'ChuyenKhoan',NULL,128940);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD212','2025-08-28 17:00:00','CTCL020','PDP055','2025-08-28 18:00:00',NULL,0,N'ChuyenKhoan',NULL,62535);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD213','2025-08-29 07:00:00','CTCL020','PDP055','2025-08-29 09:00:00',NULL,0,N'ChuyenKhoan',NULL,231625);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD214','2025-08-30 09:00:00','CTCL020','PDP055','2025-08-30 11:00:00',NULL,0,N'ChuyenKhoan',NULL,55030);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD215','2025-09-19 14:00:00','CTCL021','PDP056','2025-09-19 14:16:00',NULL,475000,N'ChuyenKhoan',NULL,2375000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD216','2025-09-18 05:00:00','CTCL021','PDP056','2025-09-18 07:00:00',NULL,0,N'ChuyenKhoan',NULL,174868);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD217','2025-09-18 18:00:00','CTCL021','PDP056','2025-09-18 19:00:00',NULL,0,N'ChuyenKhoan',NULL,81402);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD218','2025-09-18 01:00:00','CTCL021','PDP056','2025-09-18 03:00:00',NULL,0,N'ChuyenKhoan',NULL,196709);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD219','2025-09-17 21:00:00','CTCL021','PDP056','2025-09-17 21:00:00',NULL,0,N'ChuyenKhoan',NULL,171358);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD220','2025-10-09 14:00:00','CTCL021','PDP058','2025-10-09 14:39:00',NULL,0,N'ChuyenKhoan',NULL,2600000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD221','2025-10-06 01:00:00','CTCL021','PDP058','2025-10-06 03:00:00',NULL,0,N'ChuyenKhoan',NULL,100109);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD222','2025-10-08 07:00:00','CTCL021','PDP058','2025-10-08 07:00:00',NULL,0,N'ChuyenKhoan',NULL,384084);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD223','2025-10-07 17:00:00','CTCL021','PDP058','2025-10-07 17:00:00',NULL,0,N'ChuyenKhoan',NULL,360323);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD224','2025-10-08 15:00:00','CTCL021','PDP058','2025-10-08 15:00:00',NULL,0,N'ChuyenKhoan',NULL,278056);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD225','2025-10-06 07:00:00','CTCL021','PDP058','2025-10-06 07:00:00',NULL,0,N'ChuyenKhoan',NULL,202922);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD226','2025-10-23 14:00:00','CTCL021','PDP059','2025-10-23 14:54:00',NULL,0,N'ChuyenKhoan',NULL,5700000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD227','2025-10-23 00:00:00','CTCL021','PDP059','2025-10-23 02:00:00',NULL,0,N'ChuyenKhoan',NULL,221049);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD228','2025-10-21 15:00:00','CTCL021','PDP059','2025-10-21 16:00:00',NULL,0,N'ChuyenKhoan',NULL,192583);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD229','2025-10-21 09:00:00','CTCL021','PDP059','2025-10-21 09:00:00',NULL,0,N'ChuyenKhoan',NULL,156279);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD230','2025-11-09 14:00:00','CTCL022','PDP060','2025-11-09 14:19:00',NULL,0,N'TienMat',NULL,1050000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD231','2025-11-06 21:00:00','CTCL022','PDP060','2025-11-06 21:00:00',NULL,0,N'TienMat',NULL,285702);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD232','2025-11-07 20:00:00','CTCL022','PDP060','2025-11-07 21:00:00',NULL,0,N'TienMat',NULL,263129);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD233','2025-11-06 22:00:00','CTCL022','PDP060','2025-11-07 00:00:00',NULL,0,N'TienMat',NULL,237845);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD234','2025-11-19 16:00:00','CTCL022','PDP061','2025-11-19 16:26:00',NULL,0,N'ChuyenKhoan',NULL,2250000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD235','2025-11-15 09:00:00','CTCL022','PDP061','2025-11-15 09:00:00',NULL,0,N'ChuyenKhoan',NULL,132635);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD236','2025-11-18 09:00:00','CTCL022','PDP061','2025-11-18 10:00:00',NULL,0,N'ChuyenKhoan',NULL,483264);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD237','2025-11-18 12:00:00','CTCL022','PDP061','2025-11-18 14:00:00',NULL,0,N'ChuyenKhoan',NULL,366304);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD238','2025-11-28 14:00:00','CTCL023','PDP062','2025-11-28 14:19:00',NULL,0,N'ChuyenKhoan',NULL,800000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD239','2025-11-27 18:00:00','CTCL023','PDP062','2025-11-27 20:00:00',NULL,0,N'ChuyenKhoan',NULL,180138);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD240','2025-11-28 03:00:00','CTCL023','PDP062','2025-11-28 04:00:00',NULL,0,N'ChuyenKhoan',NULL,319200);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD241','2025-11-27 17:00:00','CTCL023','PDP062','2025-11-27 19:00:00',NULL,0,N'ChuyenKhoan',NULL,206678);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD242','2025-12-18 13:00:00','CTCL023','PDP063','2025-12-18 13:11:00',NULL,0,N'TienMat',NULL,800000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD243','2025-12-18 06:00:00','CTCL023','PDP063','2025-12-18 07:00:00',NULL,0,N'TienMat',NULL,341479);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD244','2025-12-18 11:00:00','CTCL023','PDP063','2025-12-18 11:00:00',NULL,0,N'TienMat',NULL,99663);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD245','2025-12-18 08:00:00','CTCL023','PDP063','2025-12-18 08:00:00',NULL,0,N'TienMat',NULL,471473);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD246','2025-12-17 22:00:00','CTCL023','PDP063','2025-12-17 22:00:00',NULL,0,N'TienMat',NULL,56268);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD247','2025-12-27 11:00:00','CTCL023','PDP064','2025-12-27 11:18:00',NULL,0,N'TienMat',NULL,1950000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD248','2025-12-25 04:00:00','CTCL023','PDP064','2025-12-25 05:00:00',NULL,0,N'TienMat',NULL,245160);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD249','2025-12-26 11:00:00','CTCL023','PDP064','2025-12-26 13:00:00',NULL,0,N'TienMat',NULL,388000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD250','2025-12-24 21:00:00','CTCL023','PDP064','2025-12-24 23:00:00',NULL,0,N'TienMat',NULL,357295);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD251','2026-01-14 12:00:00','CTCL024','PDP065','2026-01-14 12:11:00',NULL,0,N'TienMat',NULL,3250000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD252','2026-01-10 03:00:00','CTCL024','PDP065','2026-01-10 03:00:00',NULL,0,N'TienMat',NULL,388683);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD253','2026-01-12 03:00:00','CTCL024','PDP065','2026-01-12 03:00:00',NULL,0,N'TienMat',NULL,98223);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD254','2026-01-11 13:00:00','CTCL024','PDP065','2026-01-11 13:00:00',NULL,0,N'TienMat',NULL,72385);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD255','2026-01-12 06:00:00','CTCL024','PDP065','2026-01-12 06:00:00',NULL,0,N'TienMat',NULL,138074);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD256','2026-04-23 12:00:00','CTCL025','PDP066',NULL,NULL,0,NULL,NULL,9100000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD257','2026-04-19 07:00:00','CTCL025','PDP066',NULL,NULL,0,NULL,NULL,65457);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD258','2026-04-18 16:00:00','CTCL025','PDP066',NULL,NULL,0,NULL,NULL,408200);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD259','2026-04-18 22:00:00','CTCL025','PDP066',NULL,NULL,0,NULL,NULL,140600);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD260','2026-04-18 13:00:00','CTCL025','PDP066',NULL,NULL,0,NULL,NULL,162573);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD261','2026-04-21 12:00:00','CTCL025','PDP066',NULL,NULL,0,NULL,NULL,148121);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD262','2026-04-18 12:00:00','CTCL025','PDP067',NULL,NULL,0,NULL,NULL,1050000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD263','2026-04-15 18:00:00','CTCL025','PDP067',NULL,NULL,0,NULL,NULL,371968);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD264','2026-04-17 07:00:00','CTCL025','PDP067',NULL,NULL,0,NULL,NULL,373473);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD265','2026-04-16 07:00:00','CTCL025','PDP067',NULL,NULL,0,NULL,NULL,389360);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD266','2026-04-16 10:00:00','CTCL025','PDP067',NULL,NULL,0,NULL,NULL,311562);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD267','2026-04-18 12:00:00','CTCL025','PDP068',NULL,NULL,0,NULL,NULL,1800000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD268','2026-04-14 23:00:00','CTCL025','PDP068',NULL,NULL,0,NULL,NULL,95991);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD269','2026-04-16 03:00:00','CTCL025','PDP068',NULL,NULL,0,NULL,NULL,250810);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD270','2026-04-15 09:00:00','CTCL025','PDP068',NULL,NULL,0,NULL,NULL,269799);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD271','2026-04-15 17:00:00','CTCL025','PDP068',NULL,NULL,0,NULL,NULL,386935);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD272','2026-04-19 12:00:00','CTCL025','PDP069',NULL,NULL,0,NULL,NULL,3900000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD273','2026-04-15 16:00:00','CTCL025','PDP069',NULL,NULL,0,NULL,NULL,459949);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD274','2026-04-17 11:00:00','CTCL025','PDP069',NULL,NULL,0,NULL,NULL,238278);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD275','2026-04-16 05:00:00','CTCL025','PDP069',NULL,NULL,0,NULL,NULL,335484);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD276','2026-04-17 20:00:00','CTCL025','PDP069',NULL,NULL,0,NULL,NULL,304111);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD277','2026-04-15 12:00:00','CTCL025','PDP069',NULL,NULL,0,NULL,NULL,346564);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD278','2026-04-14 12:00:00','CTCL025','PDP070',NULL,NULL,0,NULL,NULL,1300000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD279','2026-04-13 03:00:00','CTCL025','PDP070',NULL,NULL,0,NULL,NULL,63664);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD280','2026-04-13 12:00:00','CTCL025','PDP070',NULL,NULL,0,NULL,NULL,363060);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD281','2026-04-13 06:00:00','CTCL025','PDP070',NULL,NULL,0,NULL,NULL,65363);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD282','2026-04-13 09:00:00','CTCL025','PDP070',NULL,NULL,0,NULL,NULL,80718);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD283','2026-04-13 22:00:00','CTCL025','PDP070',NULL,NULL,0,NULL,NULL,327574);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD284','2026-04-16 12:00:00','CTCL025','PDP071',NULL,NULL,0,NULL,NULL,1750000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD285','2026-04-12 12:00:00','CTCL025','PDP071',NULL,NULL,0,NULL,NULL,102499);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD286','2026-04-12 23:00:00','CTCL025','PDP071',NULL,NULL,0,NULL,NULL,394386);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD287','2026-04-12 22:00:00','CTCL025','PDP071',NULL,NULL,0,NULL,NULL,189736);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD288','2026-04-14 12:00:00','CTCL025','PDP071',NULL,NULL,0,NULL,NULL,477968);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD289','2026-04-16 12:00:00','CTCL025','PDP072',NULL,NULL,195000,NULL,NULL,4095000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD290','2026-04-12 13:00:00','CTCL025','PDP072',NULL,NULL,0,NULL,NULL,489994);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD291','2026-04-15 04:00:00','CTCL025','PDP072',NULL,NULL,0,NULL,NULL,141075);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD292','2026-04-11 14:00:00','CTCL025','PDP072',NULL,NULL,0,NULL,NULL,174020);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD293','2026-04-13 19:00:00','CTCL025','PDP072',NULL,NULL,0,NULL,NULL,216725);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD294','2026-04-14 23:00:00','CTCL025','PDP072',NULL,NULL,0,NULL,NULL,436979);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD295','2026-04-15 12:00:00','CTCL025','PDP073',NULL,NULL,0,NULL,NULL,5700000);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD296','2026-04-13 10:00:00','CTCL025','PDP073',NULL,NULL,0,NULL,NULL,417295);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD297','2026-04-11 13:00:00','CTCL025','PDP073',NULL,NULL,0,NULL,NULL,347612);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD298','2026-04-12 16:00:00','CTCL025','PDP073',NULL,NULL,0,NULL,NULL,124502);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD299','2026-04-12 16:00:00','CTCL025','PDP073',NULL,NULL,0,NULL,NULL,148688);
INSERT INTO HoaDon (maHoaDon,ngayLap,maChiTietCaLam,maPhieuDatPhong,ngayThanhToan,maKhuyenMai,tienPhuThu,phuongThucThanhToan,ghiChu,tongTien) VALUES ('HD300','2026-04-14 03:00:00','CTCL025','PDP073',NULL,NULL,0,NULL,NULL,474883);
-- Total HoaDon generated: 300

-- ═══════════════════════════════════════════════════
-- 17. ChiTietHoaDon
-- ═══════════════════════════════════════════════════
INSERT INTO ChiTietHoaDon (maChiTietHoaDon, maHoaDon, hangMuc, moTa, donGia, soLuong, tienThueVAT, thanhTien) VALUES ('CTHD0001','HD001',N'TienPhong',N'Tien phong P302',650000,3,97500,2047500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0002','HD001',N'TienCoc',N'Khấu trụ tiền cọc',975000,1,0,-975000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0003','HD002',N'TienDichVu',N'Bia Tiger lon 330ml',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0004','HD003',N'TienDichVu',N'Salad Caesar',55000,1,4400,59400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0005','HD004',N'TienPhong',N'Tien phong P303',650000,4,130000,2730000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0006','HD004',N'TienCoc',N'Khấu trụ tiền cọc',1300000,1,0,-1300000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0007','HD005',N'TienDichVu',N'Bia Tiger lon 330ml',30000,1,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0008','HD006',N'TienDichVu',N'Bánh mì trứng',25000,1,2000,27000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0009','HD007',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0010','HD008',N'TienPhong',N'Tien phong P305',550000,1,27500,577500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0011','HD008',N'TienCoc',N'Khấu trụ tiền cọc',275000,1,0,-275000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0012','HD009',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0013','HD010',N'TienDichVu',N'Coca Cola lon 330ml',15000,2,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0014','HD011',N'TienDichVu',N'Cơm chiên dương châu',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0015','HD012',N'TienPhong',N'Tien phong P106',350000,5,87500,1837500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0016','HD012',N'TienCoc',N'Khấu trụ tiền cọc',875000,1,0,-875000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0017','HD013',N'TienDichVu',N'Trà sữa trân châu',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0018','HD014',N'TienDichVu',N'Mì xào hải sản',60000,2,9600,129600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0019','HD015',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,2,10400,140400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0020','HD016',N'TienDichVu',N'Phở bò tái chín',50000,1,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0021','HD017',N'TienPhong',N'Tien phong P301',650000,5,162500,3412500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0022','HD017',N'TienCoc',N'Khấu trụ tiền cọc',1625000,1,0,-1625000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0023','HD018',N'TienDichVu',N'Mì xào hải sản',60000,3,14400,194400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0024','HD019',N'TienDichVu',N'Mì xào hải sản',60000,1,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0025','HD020',N'TienDichVu',N'Coca Cola lon 330ml',15000,2,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0026','HD021',N'TienPhong',N'Tien phong P106',350000,5,87500,1837500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0027','HD021',N'TienCoc',N'Khấu trụ tiền cọc',875000,1,0,-875000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0028','HD022',N'TienDichVu',N'Bánh mì trứng',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0029','HD023',N'TienDichVu',N'Cà phê sữa đá',20000,3,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0030','HD024',N'TienDichVu',N'Cháo gà',40000,2,6400,86400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0031','HD025',N'TienPhong',N'Tien phong P303',650000,4,130000,2730000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0032','HD025',N'TienCoc',N'Khấu trụ tiền cọc',1300000,1,0,-1300000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0033','HD026',N'TienDichVu',N'Salad Caesar',55000,2,8800,118800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0034','HD027',N'TienDichVu',N'Mì xào hải sản',60000,1,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0035','HD028',N'TienDichVu',N'Trà đào cam sả',28000,3,6720,90720);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0036','HD029',N'TienPhong',N'Tien phong P206',450000,1,22500,472500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0037','HD029',N'TienCoc',N'Khấu trụ tiền cọc',225000,1,0,-225000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0038','HD030',N'TienDichVu',N'Bia Tiger lon 330ml',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0039','HD031',N'TienDichVu',N'Nước cam tươi',25000,1,2000,27000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0040','HD032',N'TienPhong',N'Tien phong P103',350000,1,17500,367500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0041','HD032',N'TienCoc',N'Khấu trụ tiền cọc',175000,1,0,-175000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0042','HD033',N'TienDichVu',N'Nước ép táo 330ml',28000,3,6720,90720);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0043','HD034',N'TienDichVu',N'Trà sữa trân châu',35000,2,5600,75600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0044','HD035',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0045','HD036',N'TienDichVu',N'Sinh tố bơ',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0046','HD037',N'TienPhong',N'Tien phong P403',800000,1,40000,840000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0047','HD037',N'TienCoc',N'Khấu trụ tiền cọc',400000,1,0,-400000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0048','HD038',N'TienDichVu',N'Cà phê sữa đá',20000,2,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0049','HD039',N'TienDichVu',N'Salad Caesar',55000,1,4400,59400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0050','HD040',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,3,15600,210600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0051','HD041',N'TienPhong',N'Tien phong P303',650000,4,130000,2730000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0052','HD041',N'TienCoc',N'Khấu trụ tiền cọc',1300000,1,0,-1300000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0053','HD042',N'TienDichVu',N'Cơm chiên dương châu',45000,3,10800,145800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0054','HD043',N'TienDichVu',N'Sinh tố bơ',35000,2,5600,75600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0055','HD044',N'TienDichVu',N'Sinh tố bơ',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0056','HD045',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,3,15600,210600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0057','HD046',N'TienPhong',N'Tien phong P404',950000,5,237500,4987500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0058','HD046',N'TienCoc',N'Khấu trụ tiền cọc',2375000,1,0,-2375000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0059','HD047',N'TienDichVu',N'Nước cam tươi',25000,3,6000,81000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0060','HD048',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0061','HD049',N'TienPhong',N'Tien phong P104',350000,5,87500,1837500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0062','HD049',N'TienCoc',N'Khấu trụ tiền cọc',875000,1,0,-875000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0063','HD050',N'TienDichVu',N'Sinh tố bơ',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0064','HD051',N'TienDichVu',N'Bia Tiger lon 330ml',30000,1,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0065','HD052',N'TienDichVu',N'Nước cam tươi',25000,3,6000,81000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0066','HD053',N'TienPhong',N'Tien phong P305',550000,1,27500,577500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0067','HD053',N'TienCoc',N'Khấu trụ tiền cọc',275000,1,0,-275000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0068','HD054',N'TienDichVu',N'Bánh mì trứng',25000,1,2000,27000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0069','HD055',N'TienDichVu',N'Sinh tố xoài',30000,2,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0070','HD056',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,3,15600,210600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0071','HD057',N'TienPhong',N'Tien phong P203',450000,4,90000,1890000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0072','HD057',N'TienCoc',N'Khấu trụ tiền cọc',900000,1,0,-900000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0073','HD058',N'TienDichVu',N'Bánh mì trứng',25000,3,6000,81000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0074','HD059',N'TienDichVu',N'Nước cam tươi',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0075','HD060',N'TienPhong',N'Tien phong P304',650000,2,65000,1365000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0076','HD060',N'TienCoc',N'Khấu trụ tiền cọc',650000,1,0,-650000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0077','HD061',N'TienDichVu',N'Cơm chiên dương châu',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0078','HD062',N'TienDichVu',N'Hủ tiếu Nam Vang',50000,1,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0079','HD063',N'TienDichVu',N'Bánh mì trứng',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0080','HD064',N'TienPhong',N'Tien phong P307',650000,2,65000,1365000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0081','HD064',N'TienCoc',N'Khấu trụ tiền cọc',650000,1,0,-650000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0082','HD065',N'TienDichVu',N'Sandwich gà nướng',45000,1,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0083','HD066',N'TienDichVu',N'Cơm chiên dương châu',45000,1,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0084','HD067',N'TienDichVu',N'Cà phê sữa đá',20000,2,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0085','HD068',N'TienPhong',N'Tien phong P307',650000,5,162500,3412500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0086','HD068',N'TienCoc',N'Khấu trụ tiền cọc',1625000,1,0,-1625000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0087','HD069',N'TienDichVu',N'Trà đào cam sả',28000,1,2240,30240);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0088','HD070',N'TienDichVu',N'Trà đào cam sả',28000,2,4480,60480);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0089','HD071',N'TienDichVu',N'Cà phê sữa đá',20000,2,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0090','HD072',N'TienPhong',N'Tien phong P405',950000,3,142500,2992500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0091','HD072',N'TienCoc',N'Khấu trụ tiền cọc',1425000,1,0,-1425000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0092','HD073',N'TienDichVu',N'Nước ép táo 330ml',28000,2,4480,60480);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0093','HD074',N'TienDichVu',N'Cháo gà',40000,2,6400,86400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0094','HD075',N'TienPhong',N'Tien phong P307',550000,1,27500,577500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0095','HD075',N'TienCoc',N'Khấu trụ tiền cọc',275000,1,0,-275000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0096','HD076',N'TienDichVu',N'Sinh tố bơ',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0097','HD077',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0098','HD078',N'TienDichVu',N'Nước suối 500ml',10000,1,800,10800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0099','HD079',N'TienPhong',N'Tien phong P106',350000,5,87500,1837500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0100','HD079',N'TienCoc',N'Khấu trụ tiền cọc',875000,1,0,-875000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0101','HD080',N'TienDichVu',N'Phở bò tái chín',50000,2,8000,108000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0102','HD081',N'TienDichVu',N'Cơm chiên dương châu',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0103','HD082',N'TienDichVu',N'Sandwich gà nướng',45000,1,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0104','HD083',N'TienPhong',N'Tien phong P301',650000,2,65000,1365000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0105','HD083',N'TienCoc',N'Khấu trụ tiền cọc',650000,1,0,-650000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0106','HD084',N'TienDichVu',N'Bánh mì trứng',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0107','HD085',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,2,10400,140400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0108','HD086',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,3,15600,210600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0109','HD087',N'TienPhong',N'Tien phong P404',950000,4,190000,3990000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0110','HD087',N'TienCoc',N'Khấu trụ tiền cọc',1900000,1,0,-1900000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0111','HD088',N'TienDichVu',N'Bánh mì trứng',25000,3,6000,81000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0112','HD089',N'TienDichVu',N'Bánh mì trứng',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0113','HD090',N'TienDichVu',N'Trà sữa trân châu',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0114','HD091',N'TienDichVu',N'Bia Tiger lon 330ml',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0115','HD092',N'TienPhong',N'Tien phong P303',650000,5,162500,3412500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0116','HD092',N'TienCoc',N'Khấu trụ tiền cọc',1625000,1,0,-1625000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0117','HD093',N'TienDichVu',N'Cơm chiên dương châu',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0118','HD094',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,3,15600,210600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0119','HD095',N'TienPhong',N'Tien phong P302',650000,3,97500,2047500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0120','HD095',N'TienCoc',N'Khấu trụ tiền cọc',975000,1,0,-975000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0121','HD096',N'TienDichVu',N'Trà đào cam sả',28000,1,2240,30240);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0122','HD097',N'TienDichVu',N'Phở bò tái chín',50000,1,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0123','HD098',N'TienPhong',N'Tien phong P203',450000,4,90000,1890000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0124','HD098',N'TienCoc',N'Khấu trụ tiền cọc',900000,1,0,-900000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0125','HD099',N'TienDichVu',N'Nước cam tươi',25000,1,2000,27000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0126','HD100',N'TienDichVu',N'Hủ tiếu Nam Vang',50000,2,8000,108000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0127','HD101',N'TienDichVu',N'Nước ép táo 330ml',28000,3,6720,90720);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0128','HD102',N'TienDichVu',N'Nước ép táo 330ml',28000,2,4480,60480);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0129','HD103',N'TienPhong',N'Tien phong P402',800000,1,40000,840000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0130','HD103',N'TienCoc',N'Khấu trụ tiền cọc',400000,1,0,-400000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0131','HD104',N'TienDichVu',N'Salad Caesar',55000,2,8800,118800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0132','HD105',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0133','HD106',N'TienDichVu',N'Phở bò tái chín',50000,2,8000,108000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0134','HD107',N'TienDichVu',N'Sinh tố bơ',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0135','HD108',N'TienPhong',N'Tien phong P403',950000,3,142500,2992500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0136','HD108',N'TienCoc',N'Khấu trụ tiền cọc',1425000,1,0,-1425000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0137','HD109',N'TienDichVu',N'Bia Tiger lon 330ml',30000,1,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0138','HD110',N'TienDichVu',N'Phở bò tái chín',50000,2,8000,108000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0139','HD111',N'TienDichVu',N'Cơm chiên dương châu',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0140','HD112',N'TienDichVu',N'Bánh mì trứng',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0141','HD113',N'TienPhong',N'Tien phong P102',350000,5,87500,1837500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0142','HD113',N'TienCoc',N'Khấu trụ tiền cọc',875000,1,0,-875000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0143','HD114',N'TienDichVu',N'Trà sữa trân châu',35000,2,5600,75600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0144','HD115',N'TienDichVu',N'Hủ tiếu Nam Vang',50000,1,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0145','HD116',N'TienDichVu',N'Cơm chiên dương châu',45000,1,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0146','HD117',N'TienPhong',N'Tien phong P103',350000,2,35000,735000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0147','HD117',N'TienCoc',N'Khấu trụ tiền cọc',350000,1,0,-350000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0148','HD118',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,3,15600,210600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0149','HD119',N'TienDichVu',N'Salad Caesar',55000,1,4400,59400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0150','HD120',N'TienDichVu',N'Bia Tiger lon 330ml',30000,1,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0151','HD121',N'TienDichVu',N'Salad Caesar',55000,2,8800,118800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0152','HD122',N'TienPhong',N'Tien phong P301',650000,4,130000,2730000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0153','HD122',N'TienCoc',N'Khấu trụ tiền cọc',1300000,1,0,-1300000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0154','HD123',N'TienDichVu',N'Bia Tiger lon 330ml',30000,2,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0155','HD124',N'TienDichVu',N'Sandwich gà nướng',45000,1,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0156','HD125',N'TienDichVu',N'Nước ép táo 330ml',28000,2,4480,60480);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0157','HD126',N'TienPhong',N'Tien phong P205',450000,4,90000,1890000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0158','HD126',N'TienCoc',N'Khấu trụ tiền cọc',900000,1,0,-900000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0159','HD127',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,2,10400,140400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0160','HD128',N'TienDichVu',N'Cà phê sữa đá',20000,2,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0161','HD129',N'TienPhong',N'Tien phong P301',650000,4,130000,2730000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0162','HD129',N'TienCoc',N'Khấu trụ tiền cọc',1300000,1,0,-1300000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0163','HD130',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,2,10400,140400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0164','HD131',N'TienDichVu',N'Phở bò tái chín',50000,2,8000,108000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0165','HD132',N'TienPhong',N'Tien phong P307',650000,1,32500,682500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0166','HD132',N'TienCoc',N'Khấu trụ tiền cọc',325000,1,0,-325000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0167','HD133',N'TienDichVu',N'Nước suối 500ml',10000,2,1600,21600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0168','HD134',N'TienDichVu',N'Sandwich gà nướng',45000,1,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0169','HD135',N'TienDichVu',N'Sandwich gà nướng',45000,3,10800,145800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0170','HD136',N'TienDichVu',N'Phở bò tái chín',50000,1,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0171','HD137',N'TienPhong',N'Tien phong P302',650000,5,162500,3412500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0172','HD137',N'TienCoc',N'Khấu trụ tiền cọc',1625000,1,0,-1625000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0173','HD138',N'TienDichVu',N'Cháo gà',40000,1,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0174','HD139',N'TienDichVu',N'Sinh tố xoài',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0175','HD140',N'TienDichVu',N'Trà đào cam sả',28000,3,6720,90720);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0176','HD141',N'TienPhong',N'Tien phong P406',950000,4,190000,3990000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0177','HD141',N'TienCoc',N'Khấu trụ tiền cọc',1900000,1,0,-1900000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0178','HD142',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0179','HD143',N'TienDichVu',N'Phở bò tái chín',50000,2,8000,108000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0180','HD144',N'TienPhong',N'Tien phong P202',380000,1,19000,399000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0181','HD144',N'TienCoc',N'Khấu trụ tiền cọc',190000,1,0,-190000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0182','HD145',N'TienDichVu',N'Coca Cola lon 330ml',15000,2,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0183','HD146',N'TienDichVu',N'Nước ép táo 330ml',28000,3,6720,90720);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0184','HD147',N'TienDichVu',N'Bia Tiger lon 330ml',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0185','HD148',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,2,5600,75600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0186','HD149',N'TienPhong',N'Tien phong P305',650000,2,65000,1365000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0187','HD149',N'TienCoc',N'Khấu trụ tiền cọc',650000,1,0,-650000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0188','HD150',N'TienDichVu',N'Salad Caesar',55000,1,4400,59400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0189','HD151',N'TienDichVu',N'Cà phê sữa đá',20000,3,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0190','HD152',N'TienPhong',N'Tien phong P301',650000,3,97500,2047500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0191','HD152',N'TienCoc',N'Khấu trụ tiền cọc',975000,1,0,-975000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0192','HD153',N'TienDichVu',N'Phở bò tái chín',50000,3,12000,162000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0193','HD154',N'TienDichVu',N'Sinh tố bơ',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0194','HD155',N'TienDichVu',N'Sinh tố bơ',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0195','HD156',N'TienDichVu',N'Trà sữa trân châu',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0196','HD157',N'TienPhong',N'Tien phong P406',800000,1,40000,840000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0197','HD157',N'TienCoc',N'Khấu trụ tiền cọc',400000,1,0,-400000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0198','HD158',N'TienDichVu',N'Cháo gà',40000,2,6400,86400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0199','HD159',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,1,5200,70200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0200','HD160',N'TienDichVu',N'Hủ tiếu Nam Vang',50000,1,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0201','HD161',N'TienPhong',N'Tien phong P106',350000,3,52500,1102500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0202','HD161',N'TienCoc',N'Khấu trụ tiền cọc',525000,1,0,-525000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0203','HD162',N'TienDichVu',N'Mì xào hải sản',60000,1,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0204','HD163',N'TienDichVu',N'Trà đào cam sả',28000,1,2240,30240);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0205','HD164',N'TienDichVu',N'Trà đào cam sả',28000,1,2240,30240);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0206','HD165',N'TienPhong',N'Tien phong P404',800000,1,40000,840000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0207','HD165',N'TienCoc',N'Khấu trụ tiền cọc',400000,1,0,-400000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0208','HD166',N'TienDichVu',N'Mì xào hải sản',60000,3,14400,194400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0209','HD167',N'TienDichVu',N'Sandwich gà nướng',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0210','HD168',N'TienDichVu',N'Bánh mì trứng',25000,1,2000,27000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0211','HD169',N'TienPhong',N'Tien phong P303',650000,5,162500,3412500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0212','HD169',N'TienCoc',N'Khấu trụ tiền cọc',1625000,1,0,-1625000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0213','HD170',N'TienDichVu',N'Cà phê sữa đá',20000,3,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0214','HD171',N'TienDichVu',N'Cà phê sữa đá',20000,3,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0215','HD172',N'TienDichVu',N'Nước cam tươi',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0216','HD173',N'TienDichVu',N'Coca Cola lon 330ml',15000,2,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0217','HD174',N'TienDichVu',N'Cơm chiên dương châu',45000,3,10800,145800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0218','HD175',N'TienPhong',N'Tien phong P405',950000,2,95000,1995000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0219','HD175',N'TienCoc',N'Khấu trụ tiền cọc',950000,1,0,-950000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0220','HD176',N'TienDichVu',N'Trà sữa trân châu',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0221','HD177',N'TienDichVu',N'Coca Cola lon 330ml',15000,2,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0222','HD178',N'TienDichVu',N'Cháo gà',40000,2,6400,86400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0223','HD179',N'TienPhong',N'Tien phong P404',950000,1,47500,997500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0224','HD179',N'TienCoc',N'Khấu trụ tiền cọc',475000,1,0,-475000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0225','HD180',N'TienDichVu',N'Mì xào hải sản',60000,1,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0226','HD181',N'TienDichVu',N'Sinh tố bơ',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0227','HD182',N'TienDichVu',N'Sinh tố bơ',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0228','HD183',N'TienPhong',N'Tien phong P205',450000,3,67500,1417500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0229','HD183',N'TienCoc',N'Khấu trụ tiền cọc',675000,1,0,-675000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0230','HD184',N'TienDichVu',N'Cháo gà',40000,3,9600,129600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0231','HD185',N'TienDichVu',N'Cháo gà',40000,2,6400,86400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0232','HD186',N'TienDichVu',N'Nước ép táo 330ml',28000,2,4480,60480);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0233','HD187',N'TienDichVu',N'Trà đào cam sả',28000,2,4480,60480);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0234','HD188',N'TienDichVu',N'Cà phê sữa đá',20000,3,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0235','HD189',N'TienPhong',N'Tien phong P405',950000,4,190000,3990000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0236','HD189',N'TienCoc',N'Khấu trụ tiền cọc',1900000,1,0,-1900000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0237','HD190',N'TienDichVu',N'Bia Tiger lon 330ml',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0238','HD191',N'TienDichVu',N'Trà sữa trân châu',35000,2,5600,75600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0239','HD192',N'TienDichVu',N'Phở bò tái chín',50000,1,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0240','HD193',N'TienPhong',N'Tien phong P404',950000,4,190000,3990000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0241','HD193',N'TienPhong',N'Tien phong P406',950000,4,190000,3990000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0242','HD193',N'TienCoc',N'Khấu trụ tiền cọc',1900000,1,0,-1900000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0243','HD194',N'TienDichVu',N'Sandwich gà nướng',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0244','HD195',N'TienDichVu',N'Mì xào hải sản',60000,3,14400,194400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0245','HD196',N'TienDichVu',N'Trà sữa trân châu',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0246','HD197',N'TienDichVu',N'Cà phê sữa đá',20000,1,1600,21600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0247','HD198',N'TienDichVu',N'Cà phê sữa đá',20000,2,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0248','HD199',N'TienPhong',N'Tien phong P202',450000,5,112500,2362500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0249','HD199',N'TienCoc',N'Khấu trụ tiền cọc',1125000,1,0,-1125000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0250','HD200',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0251','HD201',N'TienDichVu',N'Bia Tiger lon 330ml',30000,2,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0252','HD202',N'TienDichVu',N'Sinh tố xoài',30000,1,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0253','HD203',N'TienPhong',N'Tien phong P103',280000,1,14000,294000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0254','HD203',N'TienCoc',N'Khấu trụ tiền cọc',140000,1,0,-140000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0255','HD204',N'TienDichVu',N'Nước cam tươi',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0256','HD205',N'TienDichVu',N'Salad Caesar',55000,2,8800,118800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0257','HD206',N'TienDichVu',N'Bia Tiger lon 330ml',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0258','HD207',N'TienDichVu',N'Cháo gà',40000,1,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0259','HD208',N'TienDichVu',N'Mì xào hải sản',60000,2,9600,129600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0260','HD209',N'TienPhong',N'Tien phong P104',350000,3,52500,1102500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0261','HD209',N'TienCoc',N'Khấu trụ tiền cọc',525000,1,0,-525000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0262','HD210',N'TienDichVu',N'Nước suối 500ml',10000,2,1600,21600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0263','HD211',N'TienDichVu',N'Sandwich gà nướng',45000,3,10800,145800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0264','HD212',N'TienDichVu',N'Trà đào cam sả',28000,3,6720,90720);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0265','HD213',N'TienDichVu',N'Bánh mì trứng',25000,1,2000,27000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0266','HD214',N'TienDichVu',N'Nước suối 500ml',10000,1,800,10800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0267','HD215',N'TienPhong',N'Tien phong P403',950000,2,95000,1995000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0268','HD215',N'TienCoc',N'Khấu trụ tiền cọc',950000,1,0,-950000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0269','HD216',N'TienDichVu',N'Trà đào cam sả',28000,3,6720,90720);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0270','HD217',N'TienDichVu',N'Bia Tiger lon 330ml',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0271','HD218',N'TienDichVu',N'Sinh tố xoài',30000,1,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0272','HD219',N'TienDichVu',N'Coca Cola lon 330ml',15000,1,1200,16200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0273','HD220',N'TienPhong',N'Tien phong P303',650000,4,130000,2730000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0274','HD220',N'TienCoc',N'Khấu trụ tiền cọc',1300000,1,0,-1300000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0275','HD221',N'TienDichVu',N'Bánh mì trứng',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0276','HD222',N'TienDichVu',N'Coca Cola lon 330ml',15000,2,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0277','HD223',N'TienDichVu',N'Mì xào hải sản',60000,3,14400,194400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0278','HD224',N'TienDichVu',N'Sinh tố bơ',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0279','HD225',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,1,5200,70200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0280','HD226',N'TienPhong',N'Tien phong P403',950000,3,142500,2992500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0281','HD226',N'TienPhong',N'Tien phong P406',950000,3,142500,2992500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0282','HD226',N'TienCoc',N'Khấu trụ tiền cọc',1425000,1,0,-1425000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0283','HD227',N'TienDichVu',N'Hủ tiếu Nam Vang',50000,1,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0284','HD228',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0285','HD229',N'TienDichVu',N'Nước suối 500ml',10000,1,800,10800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0286','HD230',N'TienPhong',N'Tien phong P101',350000,3,52500,1102500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0287','HD230',N'TienCoc',N'Khấu trụ tiền cọc',525000,1,0,-525000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0288','HD231',N'TienDichVu',N'Sinh tố xoài',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0289','HD232',N'TienDichVu',N'Hủ tiếu Nam Vang',50000,2,8000,108000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0290','HD233',N'TienDichVu',N'Sinh tố xoài',30000,2,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0291','HD234',N'TienPhong',N'Tien phong P205',450000,5,112500,2362500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0292','HD234',N'TienCoc',N'Khấu trụ tiền cọc',1125000,1,0,-1125000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0293','HD235',N'TienDichVu',N'Coca Cola lon 330ml',15000,2,2400,32400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0294','HD236',N'TienDichVu',N'Cháo gà',40000,3,9600,129600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0295','HD237',N'TienDichVu',N'Cơm chiên dương châu',45000,1,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0296','HD238',N'TienPhong',N'Tien phong P405',800000,1,40000,840000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0297','HD238',N'TienCoc',N'Khấu trụ tiền cọc',400000,1,0,-400000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0298','HD239',N'TienDichVu',N'Sinh tố xoài',30000,2,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0299','HD240',N'TienDichVu',N'Trà sữa trân châu',35000,2,5600,75600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0300','HD241',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,2,10400,140400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0301','HD242',N'TienPhong',N'Tien phong P406',800000,1,40000,840000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0302','HD242',N'TienCoc',N'Khấu trụ tiền cọc',400000,1,0,-400000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0303','HD243',N'TienDichVu',N'Sinh tố bơ',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0304','HD244',N'TienDichVu',N'Sinh tố xoài',30000,2,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0305','HD245',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,2,10400,140400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0306','HD246',N'TienDichVu',N'Bánh mì trứng',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0307','HD247',N'TienPhong',N'Tien phong P304',650000,3,97500,2047500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0308','HD247',N'TienCoc',N'Khấu trụ tiền cọc',975000,1,0,-975000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0309','HD248',N'TienDichVu',N'Cơm chiên dương châu',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0310','HD249',N'TienDichVu',N'Phở bò tái chín',50000,1,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0311','HD250',N'TienDichVu',N'Sinh tố bơ',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0312','HD251',N'TienPhong',N'Tien phong P307',650000,5,162500,3412500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0313','HD251',N'TienCoc',N'Khấu trụ tiền cọc',1625000,1,0,-1625000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0314','HD252',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0315','HD253',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0316','HD254',N'TienDichVu',N'Hủ tiếu Nam Vang',50000,2,8000,108000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0317','HD255',N'TienDichVu',N'Trà đào cam sả',28000,3,6720,90720);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0318','HD256',N'TienPhong',N'Tien phong P305',650000,7,227500,4777500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0319','HD256',N'TienPhong',N'Tien phong P302',650000,7,227500,4777500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0320','HD256',N'TienCoc',N'Khấu trụ tiền cọc',2275000,1,0,-2275000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0321','HD257',N'TienDichVu',N'Cơm chiên dương châu',45000,3,10800,145800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0322','HD258',N'TienDichVu',N'Cơm chiên dương châu',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0323','HD259',N'TienDichVu',N'Mì xào hải sản',60000,3,14400,194400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0324','HD260',N'TienDichVu',N'Cơm tấm sườn bì chả',65000,3,15600,210600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0325','HD261',N'TienDichVu',N'Cơm chiên dương châu',45000,1,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0326','HD262',N'TienPhong',N'Tien phong P104',350000,3,52500,1102500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0327','HD262',N'TienCoc',N'Khấu trụ tiền cọc',525000,1,0,-525000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0328','HD263',N'TienDichVu',N'Sandwich gà nướng',45000,3,10800,145800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0329','HD264',N'TienDichVu',N'Salad Caesar',55000,3,13200,178200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0330','HD265',N'TienDichVu',N'Sandwich gà nướng',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0331','HD266',N'TienDichVu',N'Cà phê sữa đá',20000,2,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0332','HD267',N'TienPhong',N'Tien phong P206',450000,4,90000,1890000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0333','HD267',N'TienCoc',N'Khấu trụ tiền cọc',900000,1,0,-900000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0334','HD268',N'TienDichVu',N'Nước suối 500ml',10000,2,1600,21600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0335','HD269',N'TienDichVu',N'Hủ tiếu Nam Vang',50000,2,8000,108000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0336','HD270',N'TienDichVu',N'Salad Caesar',55000,3,13200,178200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0337','HD271',N'TienDichVu',N'Coca Cola lon 330ml',15000,3,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0338','HD272',N'TienPhong',N'Tien phong P306',650000,6,195000,4095000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0339','HD272',N'TienCoc',N'Khấu trụ tiền cọc',1950000,1,0,-1950000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0340','HD273',N'TienDichVu',N'Cà phê sữa đá',20000,3,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0341','HD274',N'TienDichVu',N'Cháo gà',40000,1,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0342','HD275',N'TienDichVu',N'Coca Cola lon 330ml',15000,3,3600,48600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0343','HD276',N'TienDichVu',N'Sinh tố xoài',30000,3,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0344','HD277',N'TienDichVu',N'Trà sữa trân châu',35000,3,8400,113400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0345','HD278',N'TienPhong',N'Tien phong P303',650000,2,65000,1365000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0346','HD278',N'TienCoc',N'Khấu trụ tiền cọc',650000,1,0,-650000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0347','HD279',N'TienDichVu',N'Salad Caesar',55000,2,8800,118800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0348','HD280',N'TienDichVu',N'Cháo gà',40000,2,6400,86400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0349','HD281',N'TienDichVu',N'Bánh mì trứng',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0350','HD282',N'TienDichVu',N'Sandwich gà nướng',45000,3,10800,145800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0351','HD283',N'TienDichVu',N'Nước cam tươi',25000,2,4000,54000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0352','HD284',N'TienPhong',N'Tien phong P104',350000,5,87500,1837500);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0353','HD284',N'TienCoc',N'Khấu trụ tiền cọc',875000,1,0,-875000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0354','HD285',N'TienDichVu',N'Sandwich gà nướng',45000,3,10800,145800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0355','HD286',N'TienDichVu',N'Salad Caesar',55000,1,4400,59400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0356','HD287',N'TienDichVu',N'Mì xào hải sản',60000,3,14400,194400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0357','HD288',N'TienDichVu',N'Bánh cuốn nhân thịt',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0358','HD289',N'TienPhong',N'Tien phong P304',650000,6,195000,4095000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0359','HD289',N'TienCoc',N'Khấu trụ tiền cọc',1950000,1,0,-1950000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0360','HD290',N'TienDichVu',N'Trà sữa trân châu',35000,2,5600,75600);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0361','HD291',N'TienDichVu',N'Nước cam tươi',25000,3,6000,81000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0362','HD292',N'TienDichVu',N'Mì xào hải sản',60000,3,14400,194400);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0363','HD293',N'TienDichVu',N'Cơm chiên dương châu',45000,3,10800,145800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0364','HD294',N'TienDichVu',N'Bia Tiger lon 330ml',30000,2,4800,64800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0365','HD295',N'TienPhong',N'Tien phong P402',950000,6,285000,5985000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0366','HD295',N'TienCoc',N'Khấu trụ tiền cọc',2850000,1,0,-2850000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0367','HD296',N'TienDichVu',N'Sandwich gà nướng',45000,2,7200,97200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0368','HD297',N'TienDichVu',N'Cà phê sữa đá',20000,2,3200,43200);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0369','HD298',N'TienDichVu',N'Phở bò tái chín',50000,3,12000,162000);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0370','HD299',N'TienDichVu',N'Sinh tố bơ',35000,1,2800,37800);
INSERT INTO ChiTietHoaDon VALUES ('CTHD0371','HD300',N'TienDichVu',N'Nước cam tươi',25000,3,6000,81000);

-- ═══════════════════════════════════════════════════
-- 18. PhieuChi
-- ═══════════════════════════════════════════════════
INSERT INTO PhieuChi VALUES ('PC001','CTCL001','NV001',1132658,'2023-10-01 06:00:00',N'ChuyenKhoan',N'Mua hóa chất tẩy rửa');
INSERT INTO PhieuChi VALUES ('PC002','CTCL002','NV001',2327832,'2023-11-08 03:00:00',N'TienMat',N'Chi phí bảo dưỡng thang máy');
INSERT INTO PhieuChi VALUES ('PC003','CTCL003','NV001',959738,'2023-12-16 03:00:00',N'TienMat',N'Thay ga gối phòng');
INSERT INTO PhieuChi VALUES ('PC004','CTCL004','NV001',736636,'2024-01-21 06:00:00',N'ChuyenKhoan',N'Chi phí bảo dưỡng thang máy');
INSERT INTO PhieuChi VALUES ('PC005','CTCL005','NV001',967844,'2024-02-25 06:00:00',N'ChuyenKhoan',N'Tiền điện nước');
INSERT INTO PhieuChi VALUES ('PC006','CTCL006','NV001',1132198,'2024-04-01 03:00:00',N'TienMat',N'Chi phí dọn vệ sinh');
INSERT INTO PhieuChi VALUES ('PC007','CTCL007','NV001',1963589,'2024-05-11 03:00:00',N'ChuyenKhoan',N'Chi phí dọn vệ sinh');
INSERT INTO PhieuChi VALUES ('PC008','CTCL008','NV001',2656061,'2024-06-15 03:00:00',N'ChuyenKhoan',N'Tiền điện nước');
INSERT INTO PhieuChi VALUES ('PC009','CTCL009','NV001',2173573,'2024-07-20 01:00:00',N'TienMat',N'Thay ga gối phòng');
INSERT INTO PhieuChi VALUES ('PC010','CTCL010','NV001',1015975,'2024-08-28 05:00:00',N'TienMat',N'Sửa điều hòa phòng');
INSERT INTO PhieuChi VALUES ('PC011','CTCL011','NV001',2422303,'2024-10-04 03:00:00',N'ChuyenKhoan',N'Mua vật tư vệ sinh phòng');
INSERT INTO PhieuChi VALUES ('PC012','CTCL012','NV001',832410,'2024-11-08 02:00:00',N'TienMat',N'Mua hóa chất tẩy rửa');
INSERT INTO PhieuChi VALUES ('PC013','CTCL013','NV001',1916274,'2024-12-15 05:00:00',N'ChuyenKhoan',N'Sửa chữa thiết bị phòng');
INSERT INTO PhieuChi VALUES ('PC014','CTCL014','NV001',1527008,'2025-01-22 06:00:00',N'TienMat',N'Tiền điện nước');
INSERT INTO PhieuChi VALUES ('PC015','CTCL015','NV001',2245062,'2025-02-28 03:00:00',N'TienMat',N'Mua hóa chất tẩy rửa');
INSERT INTO PhieuChi VALUES ('PC016','CTCL016','NV001',2861281,'2025-04-04 01:00:00',N'TienMat',N'Thay ga gối phòng');
INSERT INTO PhieuChi VALUES ('PC017','CTCL017','NV001',1347259,'2025-05-11 02:00:00',N'TienMat',N'Mua dụng cụ bảo vệ');
INSERT INTO PhieuChi VALUES ('PC018','CTCL018','NV001',864525,'2025-06-17 04:00:00',N'TienMat',N'Sửa chữa thiết bị phòng');
INSERT INTO PhieuChi VALUES ('PC019','CTCL019','NV001',2777314,'2025-07-23 04:00:00',N'ChuyenKhoan',N'Sửa điều hòa phòng');
INSERT INTO PhieuChi VALUES ('PC020','CTCL020','NV001',1999463,'2025-08-28 04:00:00',N'ChuyenKhoan',N'Mua vật tư vệ sinh phòng');
INSERT INTO PhieuChi VALUES ('PC021','CTCL021','NV001',358231,'2025-10-06 05:00:00',N'TienMat',N'Mua hóa chất tẩy rửa');
INSERT INTO PhieuChi VALUES ('PC022','CTCL022','NV001',259043,'2025-11-09 03:00:00',N'TienMat',N'Mua vật tư vệ sinh phòng');
INSERT INTO PhieuChi VALUES ('PC023','CTCL023','NV001',217296,'2025-12-16 06:00:00',N'TienMat',N'Mua đồ dùng nhà bếp');
INSERT INTO PhieuChi VALUES ('PC024','CTCL024','NV001',1644307,'2026-01-24 03:00:00',N'TienMat',N'Tiền điện nước');
INSERT INTO PhieuChi VALUES ('PC025','CTCL025','NV001',1808727,'2026-03-01 05:00:00',N'ChuyenKhoan',N'Sửa chữa thiết bị phòng');
INSERT INTO PhieuChi VALUES ('PC026','CTCL001','NV001',473833,'2023-10-01 01:00:00',N'ChuyenKhoan',N'Chi phí dọn vệ sinh');
INSERT INTO PhieuChi VALUES ('PC027','CTCL002','NV001',2112293,'2023-11-08 06:00:00',N'ChuyenKhoan',N'Sửa điều hòa phòng');
INSERT INTO PhieuChi VALUES ('PC028','CTCL003','NV001',761153,'2023-12-16 03:00:00',N'ChuyenKhoan',N'Mua hóa chất tẩy rửa');
INSERT INTO PhieuChi VALUES ('PC029','CTCL004','NV001',990316,'2024-01-21 02:00:00',N'ChuyenKhoan',N'Mua vật tư vệ sinh phòng');
INSERT INTO PhieuChi VALUES ('PC030','CTCL005','NV001',1158055,'2024-02-25 02:00:00',N'TienMat',N'Mua đồ dùng nhà bếp');
INSERT INTO PhieuChi VALUES ('PC031','CTCL006','NV001',291910,'2024-04-01 05:00:00',N'TienMat',N'Tiền điện nước');
INSERT INTO PhieuChi VALUES ('PC032','CTCL007','NV001',1737595,'2024-05-11 06:00:00',N'TienMat',N'Sửa điều hòa phòng');
INSERT INTO PhieuChi VALUES ('PC033','CTCL008','NV001',2885701,'2024-06-15 03:00:00',N'TienMat',N'Mua dụng cụ bảo vệ');
INSERT INTO PhieuChi VALUES ('PC034','CTCL009','NV001',401160,'2024-07-20 06:00:00',N'TienMat',N'Mua vật tư vệ sinh phòng');
INSERT INTO PhieuChi VALUES ('PC035','CTCL010','NV001',402312,'2024-08-28 06:00:00',N'TienMat',N'Sửa điều hòa phòng');
INSERT INTO PhieuChi VALUES ('PC036','CTCL011','NV001',2063589,'2024-10-04 04:00:00',N'TienMat',N'Chi phí bảo dưỡng thang máy');
INSERT INTO PhieuChi VALUES ('PC037','CTCL012','NV001',1260061,'2024-11-08 04:00:00',N'TienMat',N'Mua đồ dùng nhà bếp');
INSERT INTO PhieuChi VALUES ('PC038','CTCL013','NV001',2843717,'2024-12-15 01:00:00',N'ChuyenKhoan',N'Sửa điều hòa phòng');
INSERT INTO PhieuChi VALUES ('PC039','CTCL014','NV001',2975222,'2025-01-22 01:00:00',N'ChuyenKhoan',N'Mua dụng cụ bảo vệ');
INSERT INTO PhieuChi VALUES ('PC040','CTCL015','NV001',2740214,'2025-02-28 06:00:00',N'TienMat',N'Sửa điều hòa phòng');
INSERT INTO PhieuChi VALUES ('PC041','CTCL016','NV001',640042,'2025-04-04 05:00:00',N'TienMat',N'Chi phí dọn vệ sinh');
INSERT INTO PhieuChi VALUES ('PC042','CTCL017','NV001',678203,'2025-05-11 01:00:00',N'ChuyenKhoan',N'Mua đồ dùng nhà bếp');
INSERT INTO PhieuChi VALUES ('PC043','CTCL018','NV001',2754338,'2025-06-17 02:00:00',N'ChuyenKhoan',N'Chi phí bảo dưỡng thang máy');
INSERT INTO PhieuChi VALUES ('PC044','CTCL019','NV001',1045878,'2025-07-23 03:00:00',N'ChuyenKhoan',N'Chi phí dọn vệ sinh');
INSERT INTO PhieuChi VALUES ('PC045','CTCL020','NV001',872655,'2025-08-28 01:00:00',N'ChuyenKhoan',N'Mua đồ dùng nhà bếp');
INSERT INTO PhieuChi VALUES ('PC046','CTCL021','NV001',2216050,'2025-10-06 03:00:00',N'TienMat',N'Mua vật tư vệ sinh phòng');
INSERT INTO PhieuChi VALUES ('PC047','CTCL022','NV001',253474,'2025-11-09 06:00:00',N'TienMat',N'Tiền điện nước');
INSERT INTO PhieuChi VALUES ('PC048','CTCL023','NV001',2608171,'2025-12-16 06:00:00',N'ChuyenKhoan',N'Sửa chữa thiết bị phòng');
INSERT INTO PhieuChi VALUES ('PC049','CTCL024','NV001',577834,'2026-01-24 05:00:00',N'TienMat',N'Tiền điện nước');
INSERT INTO PhieuChi VALUES ('PC050','CTCL025','NV001',1273289,'2026-03-01 06:00:00',N'TienMat',N'Thay ga gối phòng');

-- ═══════════════════════════════════════════════════
-- 19. PhieuHoanTien
-- ═══════════════════════════════════════════════════
INSERT INTO PhieuHoanTien VALUES ('PH001','NV001','PHT001',350000,'2023-10-02 00:00:00',N'ChuyenKhoan',N'Hủy trước 72 giờ - hoàn 100% tiền cọc');
INSERT INTO PhieuHoanTien VALUES ('PH002','NV001','PHT015',700000,'2024-03-30 00:00:00',N'ChuyenKhoan',N'Hủy trước 72 giờ - hoàn 100% tiền cọc');
INSERT INTO PhieuHoanTien VALUES ('PH003','NV001','PHT029',325000,'2024-09-28 00:00:00',N'ChuyenKhoan',N'Hủy trước 72 giờ - hoàn 100% tiền cọc');
INSERT INTO PhieuHoanTien VALUES ('PH004','NV001','PHT043',475000,'2025-03-28 00:00:00',N'TienMat',N'Hủy trước 72 giờ - hoàn 100% tiền cọc');
INSERT INTO PhieuHoanTien VALUES ('PH005','NV001','PHT057',1625000,'2025-09-19 00:00:00',N'TienMat',N'Hủy trước 72 giờ - hoàn 100% tiền cọc');

-- ══════════════════════════════════════════════
-- ✓ Hoàn thành sinh dữ liệu mẫu cho QuanLyKhachSan
-- ══════════════════════════════════════════════