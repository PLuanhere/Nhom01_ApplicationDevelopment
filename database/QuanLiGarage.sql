-- ============================================================================
-- HE THONG QUAN LY GARAGE O TO DUC DUNG (NHOM 01 - IUH)
-- File: database/QuanLiGarage.sql (FILE SQL HOAN CHINH DUY NHAT)
-- Bao gom toan bo:
--   Phan 1: Tao CSDL QuanLiGarage, 30 bang (gom ChiTietVatTuPhatSinh) & 3 VIEW
--   Phan 2: Du lieu mau da kich ban (7 kich ban, 8 tai khoan 4 vai tro)
-- Chuan thiet ke moi (Figma Trang 6 - 4 vai tro: LE_TAN, NHAN_VIEN_KIEM_TRA,
-- NHAN_VIEN_SUA_CHUA, QUAN_LY).
-- Khong dung Stored Procedure / Trigger phuc tap; logic & Transaction o Java DAO.
-- DonGia/GiaBan la gia CHUA VAT. ThueSuatVAT BIGINT = phan tram * 1000 (8.25% = 8250).
-- VAT 0..100000, chia het cho 10: giao dien van chi cho toi da hai chu so le phan tram.
-- DEFAULT VAT 0 ho tro legacy, khong tu phan loai thue. Quan ly/ke toan phai xac nhan muc ap dung.
-- CANH BAO: script nay XOA DB de tao moi. DB dang dung: chay migration, khong chay script nay.
-- ============================================================================

USE master;
GO

IF DB_ID(N'QuanLiGarage') IS NOT NULL
BEGIN
    ALTER DATABASE QuanLiGarage SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE QuanLiGarage;
END
GO

CREATE DATABASE QuanLiGarage;
GO

USE QuanLiGarage;
GO

SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

-- ============================================================================
-- NHOM 1: NHAN SU, TAI KHOAN, KY NANG & THONG BAO (5 BANG - FULLTIME)
-- ============================================================================

CREATE TABLE dbo.NhanVien (
    MaNhanVien       VARCHAR(20)   PRIMARY KEY,
    HoTen            NVARCHAR(150) NOT NULL,
    NgaySinh         DATE          NOT NULL,
    SoDienThoai      VARCHAR(20)   NOT NULL,
    GioiTinh         NVARCHAR(10)  NOT NULL,
    DiaChi           NVARCHAR(300) NOT NULL DEFAULT N'',
    SoNamKinhNghiem  INT           NOT NULL DEFAULT 0,
    BoPhan           VARCHAR(30)   NOT NULL,
    TrangThai        VARCHAR(20)   NOT NULL DEFAULT 'DANG_LAM',
    CONSTRAINT CK_NhanVien_GioiTinh  CHECK (GioiTinh IN (N'Nam', N'Nữ', N'Khác')),
    CONSTRAINT CK_NhanVien_KinhNghiem CHECK (SoNamKinhNghiem >= 0),
    CONSTRAINT CK_NhanVien_BoPhan    CHECK (BoPhan IN ('LE_TAN', 'NHAN_VIEN_KIEM_TRA', 'NHAN_VIEN_SUA_CHUA', 'QUAN_LY')),
    CONSTRAINT CK_NhanVien_TrangThai CHECK (TrangThai IN ('DANG_LAM', 'DA_NGHI'))
);
GO

CREATE TABLE dbo.TaiKhoan (
    MaNhanVien      VARCHAR(20)  PRIMARY KEY,
    TenDangNhap     VARCHAR(50)  NOT NULL UNIQUE,
    MatKhauBam      VARCHAR(128) NOT NULL,
    MuoiSalt        VARCHAR(64)  NOT NULL,
    VaiTro          VARCHAR(30)  NOT NULL,
    BuocDoiMatKhau  BIT          NOT NULL DEFAULT 1,
    HoatDong        BIT          NOT NULL DEFAULT 1,
    NgayTao         DATETIME2    NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT FK_TaiKhoan_NhanVien FOREIGN KEY (MaNhanVien) REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_TaiKhoan_VaiTro   CHECK (VaiTro IN ('LE_TAN', 'NHAN_VIEN_KIEM_TRA', 'NHAN_VIEN_SUA_CHUA', 'QUAN_LY'))
);
GO

CREATE TABLE dbo.KyNang (
    MaKyNang   VARCHAR(20)   PRIMARY KEY,
    TenKyNang  NVARCHAR(100) NOT NULL UNIQUE,
    MoTa       NVARCHAR(500) NOT NULL DEFAULT N''
);
GO

CREATE TABLE dbo.NhanVienKyNang (
    MaNhanVien VARCHAR(20)  NOT NULL,
    MaKyNang   VARCHAR(20)  NOT NULL,
    CapDo      NVARCHAR(30) NOT NULL DEFAULT N'Khá',
    CONSTRAINT PK_NhanVienKyNang PRIMARY KEY (MaNhanVien, MaKyNang),
    CONSTRAINT FK_NVKN_NhanVien FOREIGN KEY (MaNhanVien) REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT FK_NVKN_KyNang   FOREIGN KEY (MaKyNang)   REFERENCES dbo.KyNang(MaKyNang),
    CONSTRAINT CK_NVKN_CapDo    CHECK (CapDo IN (N'Cơ bản', N'Khá', N'Chuyên sâu'))
);
GO

CREATE TABLE dbo.ThongBao (
    MaThongBao  VARCHAR(30)    PRIMARY KEY,
    NguoiNhan   VARCHAR(20)    NOT NULL,
    TieuDe      NVARCHAR(200)  NOT NULL,
    NoiDung     NVARCHAR(1000) NOT NULL,
    Loai        VARCHAR(30)    NOT NULL,
    MaLienKet   VARCHAR(40)    NOT NULL DEFAULT '',
    DaDoc       BIT            NOT NULL DEFAULT 0,
    ThoiDiemTao DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT FK_ThongBao_NhanVien FOREIGN KEY (NguoiNhan) REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_ThongBao_Loai     CHECK (Loai IN ('TIEP_NHAN', 'HANG_CHO', 'KIEM_TRA', 'BAO_GIA', 'SUA_CHUA', 'NGHIEM_THU', 'PHAT_SINH', 'THANH_TOAN', 'KHO', 'NGOAI_LE'))
);
GO

-- ============================================================================
-- NHOM 2: KHACH HANG, XE & TIEP NHAN (3 BANG)
-- ============================================================================

CREATE TABLE dbo.KhachHang (
    MaKH        VARCHAR(20)   PRIMARY KEY,
    HoTen       NVARCHAR(150) NOT NULL,
    SoDienThoai VARCHAR(20)   NOT NULL UNIQUE,
    DiaChi      NVARCHAR(300) NOT NULL DEFAULT N'',
    Email       NVARCHAR(150) NOT NULL DEFAULT N'',
    GhiChu      NVARCHAR(500) NOT NULL DEFAULT N'',
    HoatDong    BIT           NOT NULL DEFAULT 1,
    NgayTao     DATETIME2     NOT NULL DEFAULT SYSDATETIME()
);
GO

CREATE TABLE dbo.Xe (
    MaXe     VARCHAR(20)   PRIMARY KEY,
    BienSo   VARCHAR(20)   NOT NULL UNIQUE,
    MaKH     VARCHAR(20)   NOT NULL,
    HangXe   NVARCHAR(80)  NOT NULL,
    Model    NVARCHAR(100) NOT NULL,
    NamSX    INT           NOT NULL,
    MauXe    NVARCHAR(50)  NOT NULL DEFAULT N'',
    SoKhung  VARCHAR(60)   NOT NULL DEFAULT '',
    SoMay    VARCHAR(60)   NOT NULL DEFAULT '',
    HoatDong BIT           NOT NULL DEFAULT 1,
    CONSTRAINT FK_Xe_KhachHang FOREIGN KEY (MaKH) REFERENCES dbo.KhachHang(MaKH),
    CONSTRAINT CK_Xe_NamSX     CHECK (NamSX BETWEEN 1950 AND 2100)
);
GO

CREATE TABLE dbo.PhieuTiepNhan (
    MaPhieu             VARCHAR(30)    PRIMARY KEY,
    MaKH                VARCHAR(20)    NOT NULL,
    MaXe                VARCHAR(20)    NOT NULL,
    SoKm                BIGINT         NOT NULL DEFAULT 0,
    ThoiGianNhan        DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    TinhTrangBanDau     NVARCHAR(1000) NOT NULL DEFAULT N'',
    TaiSanGuiKem        NVARCHAR(1000) NOT NULL DEFAULT N'',
    YeuCauKhachHang     NVARCHAR(2000) NOT NULL,
    LoaiTiepNhan        VARCHAR(20)    NOT NULL DEFAULT 'MOI',
    MaPhieuGoc          VARCHAR(30)    NULL,
    NguoiTiepNhan       VARCHAR(20)    NOT NULL,
    MaNhanVienKiemTra   VARCHAR(20)    NULL,
    TrangThaiPhanCongKT VARCHAR(25)    NOT NULL DEFAULT 'CHO_PHAN_CONG',
    ThoiDiemDuKienKT    DATETIME2      NULL,
    TrangThaiHoSo       VARCHAR(30)    NOT NULL DEFAULT 'CHO_KIEM_TRA',
    CONSTRAINT FK_PTN_KhachHang    FOREIGN KEY (MaKH)              REFERENCES dbo.KhachHang(MaKH),
    CONSTRAINT FK_PTN_Xe           FOREIGN KEY (MaXe)              REFERENCES dbo.Xe(MaXe),
    CONSTRAINT FK_PTN_PhieuGoc     FOREIGN KEY (MaPhieuGoc)        REFERENCES dbo.PhieuTiepNhan(MaPhieu),
    CONSTRAINT FK_PTN_NguoiNhan    FOREIGN KEY (NguoiTiepNhan)     REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT FK_PTN_NVKiemTra    FOREIGN KEY (MaNhanVienKiemTra) REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_PTN_SoKm         CHECK (SoKm >= 0),
    CONSTRAINT CK_PTN_Loai         CHECK (LoaiTiepNhan IN ('MOI', 'QUAY_LAI')),
    CONSTRAINT CK_PTN_PhanCongKT   CHECK (TrangThaiPhanCongKT IN ('CHO_PHAN_CONG', 'HANG_CHO', 'DA_PHAN_CONG', 'DANG_KIEM_TRA', 'DA_KIEM_TRA')),
    CONSTRAINT CK_PTN_HoSo         CHECK (TrangThaiHoSo IN ('CHO_KIEM_TRA', 'DANG_KIEM_TRA', 'CHO_BAO_GIA', 'CHO_DUYET_GIA', 'DANG_SUA_CHUA', 'CHO_NGHIEM_THU', 'CHO_THANH_TOAN', 'DA_BAN_GIAO', 'DA_HUY'))
);
GO

-- ============================================================================
-- NHOM 3: DANH MUC DICH VU & KHO VAT TU CO ANH (5 BANG)
-- (Tao truoc Nhom 4 & 5 de tham chieu khoa ngoai)
-- ============================================================================

CREATE TABLE dbo.DichVu (
    MaDichVu          VARCHAR(20)    PRIMARY KEY,
    TenDichVu         NVARCHAR(200)  NOT NULL,
    NhomDichVu        NVARCHAR(100)  NOT NULL,
    MaKyNang          VARCHAR(20)    NULL,
    DonViTinh         NVARCHAR(30)   NOT NULL DEFAULT N'Lần',
    DonGia            BIGINT         NOT NULL,
    ThueSuatVAT        BIGINT         NOT NULL CONSTRAINT DF_DichVu_VAT DEFAULT 0,
    ThoiGianDuKienPhut INT           NOT NULL DEFAULT 30,
    MoTa              NVARCHAR(1000) NOT NULL DEFAULT N'',
    HoatDong          BIT            NOT NULL DEFAULT 1,
    CONSTRAINT FK_DichVu_KyNang   FOREIGN KEY (MaKyNang) REFERENCES dbo.KyNang(MaKyNang),
    CONSTRAINT CK_DichVu_DonGia   CHECK (DonGia >= 0),
    CONSTRAINT CK_DichVu_VAT      CHECK (ThueSuatVAT BETWEEN 0 AND 100000 AND ThueSuatVAT % 10 = 0),
    CONSTRAINT CK_DichVu_ThoiGian CHECK (ThoiGianDuKienPhut > 0)
);
GO

CREATE TABLE dbo.PhuTung (
    MaPhuTung     VARCHAR(20)    PRIMARY KEY,
    TenPhuTung    NVARCHAR(200)  NOT NULL,
    LoaiSanPham   NVARCHAR(60)   NOT NULL,
    HangSanXuat   NVARCHAR(80)   NOT NULL DEFAULT N'',
    DonViTinh     NVARCHAR(20)   NOT NULL,
    GiaNhap       BIGINT         NOT NULL DEFAULT 0,
    GiaBan        BIGINT         NOT NULL DEFAULT 0,
    ThueSuatVAT    BIGINT         NOT NULL CONSTRAINT DF_PhuTung_VAT DEFAULT 0,
    SoLuongTon    DECIMAL(10,2)  NOT NULL DEFAULT 0,
    SoLuongGiuCho DECIMAL(10,2)  NOT NULL DEFAULT 0,
    MucToiThieu   DECIMAL(10,2)  NOT NULL DEFAULT 0,
    DuongDanAnh   NVARCHAR(300)  NOT NULL DEFAULT N'resources/images/phutung/mac_dinh.png',
    HoatDong      BIT            NOT NULL DEFAULT 1,
    CONSTRAINT CK_PhuTung_DonVi     CHECK (DonViTinh IN (N'cái', N'bộ', N'lít', N'chai')),
    CONSTRAINT CK_PhuTung_Gia       CHECK (GiaNhap >= 0 AND GiaBan >= 0),
    CONSTRAINT CK_PhuTung_VAT       CHECK (ThueSuatVAT BETWEEN 0 AND 100000 AND ThueSuatVAT % 10 = 0),
    CONSTRAINT CK_PhuTung_Ton       CHECK (SoLuongTon >= 0 AND SoLuongGiuCho >= 0 AND SoLuongGiuCho <= SoLuongTon AND MucToiThieu >= 0),
    CONSTRAINT CK_PhuTung_SoNguyen  CHECK (DonViTinh = N'lít' OR (SoLuongTon % 1 = 0 AND SoLuongGiuCho % 1 = 0 AND MucToiThieu % 1 = 0))
);
GO

CREATE TABLE dbo.PhieuNhapKho (
    MaPhieuNhap VARCHAR(30)   PRIMARY KEY,
    NgayNhap    DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    NhaCungCap  NVARCHAR(200) NOT NULL,
    SoChungTu   NVARCHAR(100) NOT NULL DEFAULT N'',
    NguoiNhap   VARCHAR(20)   NOT NULL,
    GhiChu      NVARCHAR(500) NOT NULL DEFAULT N'',
    CONSTRAINT FK_PNK_NhanVien FOREIGN KEY (NguoiNhap) REFERENCES dbo.NhanVien(MaNhanVien)
);
GO

CREATE TABLE dbo.ChiTietNhapKho (
    MaPhieuNhap VARCHAR(30)   NOT NULL,
    MaPhuTung   VARCHAR(20)   NOT NULL,
    SoLuong     DECIMAL(10,2) NOT NULL,
    DonGiaNhap  BIGINT        NOT NULL,
    CONSTRAINT PK_ChiTietNhapKho PRIMARY KEY (MaPhieuNhap, MaPhuTung),
    CONSTRAINT FK_CTNK_PNK       FOREIGN KEY (MaPhieuNhap) REFERENCES dbo.PhieuNhapKho(MaPhieuNhap),
    CONSTRAINT FK_CTNK_PhuTung   FOREIGN KEY (MaPhuTung)   REFERENCES dbo.PhuTung(MaPhuTung),
    CONSTRAINT CK_CTNK_HopLe     CHECK (SoLuong > 0 AND DonGiaNhap >= 0)
);
GO

CREATE TABLE dbo.BienDongKho (
    MaBienDong     VARCHAR(30)   PRIMARY KEY,
    MaPhuTung      VARCHAR(20)   NOT NULL,
    LoaiBienDong   VARCHAR(20)   NOT NULL,
    SoLuongThayDoi DECIMAL(10,2) NOT NULL,
    TonTruoc       DECIMAL(10,2) NOT NULL,
    TonSau         DECIMAL(10,2) NOT NULL,
    MaChungTu      VARCHAR(40)   NOT NULL,
    NguoiThucHien  VARCHAR(20)   NOT NULL,
    ThoiDiem       DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    LyDo           NVARCHAR(500) NOT NULL DEFAULT N'',
    CONSTRAINT FK_BDK_PhuTung  FOREIGN KEY (MaPhuTung)     REFERENCES dbo.PhuTung(MaPhuTung),
    CONSTRAINT FK_BDK_NhanVien FOREIGN KEY (NguoiThucHien) REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_BDK_Loai     CHECK (LoaiBienDong IN ('NHAP_KHO', 'CAP_SUA_CHUA', 'HOAN_KHO')),
    CONSTRAINT CK_BDK_Ton      CHECK (TonTruoc >= 0 AND TonSau >= 0)
);
GO

-- ============================================================================
-- NHOM 4: KIEM TRA XE & BAO GIA DA PHIEN BAN (4 BANG)
-- ============================================================================

CREATE TABLE dbo.BaoCaoKiemTra (
    MaBaoCao        VARCHAR(30)    PRIMARY KEY,
    MaPhieuTiepNhan VARCHAR(30)    NOT NULL UNIQUE,
    NguoiKiemTra    VARCHAR(20)    NOT NULL,
    ThoiDiemBatDau  DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    ThoiDiemHoanTat DATETIME2      NULL,
    KetLuanChung    NVARCHAR(1000) NOT NULL DEFAULT N'',
    TrangThai       VARCHAR(20)    NOT NULL DEFAULT 'DANG_KIEM_TRA',
    CONSTRAINT FK_BKT_PTN       FOREIGN KEY (MaPhieuTiepNhan) REFERENCES dbo.PhieuTiepNhan(MaPhieu),
    CONSTRAINT FK_BKT_NhanVien  FOREIGN KEY (NguoiKiemTra)    REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_BKT_TrangThai CHECK (TrangThai IN ('DANG_KIEM_TRA', 'HOAN_TAT'))
);
GO

CREATE TABLE dbo.ChiTietKiemTra (
    MaChiTietKT      VARCHAR(30)    PRIMARY KEY,
    MaBaoCao         VARCHAR(30)    NOT NULL,
    NhomKhuVuc       NVARCHAR(100)  NOT NULL,
    TenHangMuc       NVARCHAR(200)  NOT NULL,
    LaYeuCauKhach    BIT            NOT NULL DEFAULT 0,
    TrangThaiKiemTra VARCHAR(20)    NOT NULL DEFAULT 'CHUA_KIEM_TRA',
    MucDo            NVARCHAR(30)   NOT NULL DEFAULT N'Trung bình',
    GhiChuDeXuat     NVARCHAR(1000) NOT NULL DEFAULT N'',
    CONSTRAINT FK_CTKT_BKT       FOREIGN KEY (MaBaoCao) REFERENCES dbo.BaoCaoKiemTra(MaBaoCao),
    CONSTRAINT CK_CTKT_TrangThai CHECK (TrangThaiKiemTra IN ('CHUA_KIEM_TRA', 'BINH_THUONG', 'CAN_SUA', 'CAN_THAY')),
    CONSTRAINT CK_CTKT_MucDo     CHECK (MucDo IN (N'Thấp', N'Trung bình', N'Cao', N'Khẩn cấp'))
);
GO

CREATE TABLE dbo.BaoGia (
    MaBaoGia           VARCHAR(35)    PRIMARY KEY,
    MaBaoGiaGoc        VARCHAR(30)    NOT NULL,
    PhienBan           INT            NOT NULL DEFAULT 1,
    MaBaoCao           VARCHAR(30)    NOT NULL,
    MaPhieuTiepNhan    VARCHAR(30)    NOT NULL,
    NguoiLap           VARCHAR(20)    NOT NULL,
    ThoiGianDuKienPhut INT            NOT NULL DEFAULT 60,
    NgayLap            DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    TrangThai          VARCHAR(30)    NOT NULL DEFAULT 'NHAP',
    ThoiDiemChot       DATETIME2      NULL,
    GhiChuKhach        NVARCHAR(1000) NOT NULL DEFAULT N'',
    CONSTRAINT FK_BG_BKT        FOREIGN KEY (MaBaoCao)        REFERENCES dbo.BaoCaoKiemTra(MaBaoCao),
    CONSTRAINT FK_BG_PTN        FOREIGN KEY (MaPhieuTiepNhan) REFERENCES dbo.PhieuTiepNhan(MaPhieu),
    CONSTRAINT FK_BG_NhanVien   FOREIGN KEY (NguoiLap)        REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT UQ_BG_PhienBan   UNIQUE (MaBaoGiaGoc, PhienBan),
    CONSTRAINT CK_BG_PhienBan   CHECK (PhienBan > 0),
    CONSTRAINT CK_BG_ThoiGian   CHECK (ThoiGianDuKienPhut >= 0),
    CONSTRAINT CK_BG_TrangThai  CHECK (TrangThai IN ('NHAP', 'CHO_KHACH_DUYET', 'DA_DUYET_TOAN_PHAN', 'DA_DUYET_MOT_PHAN', 'YEU_CAU_SUA', 'TU_CHOI'))
);
GO

CREATE TABLE dbo.ChiTietBaoGia (
    MaChiTietBG    VARCHAR(30)   PRIMARY KEY,
    MaBaoGia       VARCHAR(35)   NOT NULL,
    LoaiHangMuc    VARCHAR(20)   NOT NULL,
    MaDichVu       VARCHAR(20)   NULL,
    MaPhuTung      VARCHAR(20)   NULL,
    MaKyNangYeuCau VARCHAR(20)   NULL,
    TenHangMuc     NVARCHAR(200) NOT NULL,
    DonViTinh      NVARCHAR(30)  NOT NULL,
    SoLuong        DECIMAL(10,2) NOT NULL,
    DonGia         BIGINT        NOT NULL,
    DaChon         BIT           NOT NULL DEFAULT 1,
    ThueSuatVAT     BIGINT        NOT NULL CONSTRAINT DF_CTBG_VAT DEFAULT 0,
    GhiChu         NVARCHAR(500) NOT NULL DEFAULT N'',
    CONSTRAINT FK_CTBG_BaoGia   FOREIGN KEY (MaBaoGia)       REFERENCES dbo.BaoGia(MaBaoGia),
    CONSTRAINT FK_CTBG_DichVu   FOREIGN KEY (MaDichVu)       REFERENCES dbo.DichVu(MaDichVu),
    CONSTRAINT FK_CTBG_PhuTung  FOREIGN KEY (MaPhuTung)      REFERENCES dbo.PhuTung(MaPhuTung),
    CONSTRAINT FK_CTBG_KyNang   FOREIGN KEY (MaKyNangYeuCau) REFERENCES dbo.KyNang(MaKyNang),
    CONSTRAINT CK_CTBG_Loai     CHECK (LoaiHangMuc IN ('DICH_VU', 'PHU_TUNG')),
    CONSTRAINT CK_CTBG_VAT      CHECK (ThueSuatVAT BETWEEN 0 AND 100000 AND ThueSuatVAT % 10 = 0),
    CONSTRAINT CK_CTBG_HopLe    CHECK (SoLuong > 0 AND DonGia >= 0)
);
GO

-- ============================================================================
-- NHOM 5: SUA CHUA, TU PHAN THO, VAT TU LE, PHAT SINH & NGHIEM THU (5 BANG)
-- ============================================================================

CREATE TABLE dbo.PhieuSuaChua (
    MaPhieuSC       VARCHAR(30) PRIMARY KEY,
    MaPhieuTiepNhan VARCHAR(30) NOT NULL,
    MaBaoGia        VARCHAR(35) NOT NULL,
    HanHoanThanh    DATETIME2   NOT NULL,
    TrangThai       VARCHAR(30) NOT NULL DEFAULT 'CHO_SUA',
    ThoiDiemPhatHanh DATETIME2  NOT NULL DEFAULT SYSDATETIME(),
    ThoiDiemHoanTat DATETIME2   NULL,
    CONSTRAINT FK_PSC_PTN       FOREIGN KEY (MaPhieuTiepNhan) REFERENCES dbo.PhieuTiepNhan(MaPhieu),
    CONSTRAINT FK_PSC_BaoGia    FOREIGN KEY (MaBaoGia)        REFERENCES dbo.BaoGia(MaBaoGia),
    CONSTRAINT CK_PSC_TrangThai CHECK (TrangThai IN ('CHO_SUA', 'DANG_SUA', 'CHO_NGHIEM_THU', 'CAN_SUA_LAI', 'DA_NGHIEM_THU', 'DA_THANH_TOAN', 'DA_BAN_GIAO'))
);
GO

CREATE TABLE dbo.ChiTietSuaChua (
    MaChiTietSC        VARCHAR(30)    PRIMARY KEY,
    MaPhieuSC          VARCHAR(30)    NOT NULL,
    MaDichVu           VARCHAR(20)    NULL,
    MaKyNangYeuCau     VARCHAR(20)    NULL,
    TenHangMuc         NVARCHAR(200)  NOT NULL,
    DonGiaCong         BIGINT         NOT NULL DEFAULT 0,
    ThoiGianDuKienPhut INT            NOT NULL DEFAULT 30,
    MaThoThucHien      VARCHAR(20)    NULL,
    TrangThaiPhanCong  VARCHAR(20)    NOT NULL DEFAULT 'DA_GIAO',
    ThoiDiemDuKienBatDau DATETIME2    NULL,
    ThoiDiemDuKienXong DATETIME2      NULL,
    TrangThaiSua       VARCHAR(25)    NOT NULL DEFAULT 'CHO_SUA',
    KetQuaNghiemThu    VARCHAR(20)    NOT NULL DEFAULT 'CHUA_NGHIEM_THU',
    LyDoChuaDat        NVARCHAR(1000) NOT NULL DEFAULT N'',
    SoLanSuaLai        INT            NOT NULL DEFAULT 0,
    LaPhatSinh         BIT            NOT NULL DEFAULT 0,
    MaPhatSinh         VARCHAR(30)    NULL,
    CONSTRAINT FK_CTSC_PSC        FOREIGN KEY (MaPhieuSC)      REFERENCES dbo.PhieuSuaChua(MaPhieuSC),
    CONSTRAINT FK_CTSC_DichVu     FOREIGN KEY (MaDichVu)       REFERENCES dbo.DichVu(MaDichVu),
    CONSTRAINT FK_CTSC_KyNang     FOREIGN KEY (MaKyNangYeuCau) REFERENCES dbo.KyNang(MaKyNang),
    CONSTRAINT FK_CTSC_Tho        FOREIGN KEY (MaThoThucHien)  REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_CTSC_PhanCong   CHECK (TrangThaiPhanCong IN ('DA_GIAO', 'HANG_CHO')),
    CONSTRAINT CK_CTSC_TrangThai  CHECK (TrangThaiSua IN ('CHO_SUA', 'DANG_SUA', 'HOAN_THANH', 'CAN_SUA_LAI')),
    CONSTRAINT CK_CTSC_NghiemThu  CHECK (KetQuaNghiemThu IN ('CHUA_NGHIEM_THU', 'DAT', 'CHUA_DAT')),
    CONSTRAINT CK_CTSC_Gia        CHECK (DonGiaCong >= 0 AND SoLanSuaLai >= 0)
);
GO

CREATE TABLE dbo.PhuTungSuDung (
    MaCapVatTu      VARCHAR(30)   PRIMARY KEY,
    MaPhieuSC       VARCHAR(30)   NOT NULL,
    MaChiTietSC     VARCHAR(30)   NOT NULL,
    MaPhuTung       VARCHAR(20)   NOT NULL,
    SoLuongCap      DECIMAL(10,2) NOT NULL,
    SoLuongThucDung DECIMAL(10,2) NOT NULL,
    DonGia          BIGINT        NOT NULL,
    NguoiThucHien   VARCHAR(20)   NOT NULL,
    ThoiDiem        DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    GhiChu          NVARCHAR(500) NOT NULL DEFAULT N'',
    CONSTRAINT FK_PTSD_PSC      FOREIGN KEY (MaPhieuSC)     REFERENCES dbo.PhieuSuaChua(MaPhieuSC),
    CONSTRAINT FK_PTSD_CTSC     FOREIGN KEY (MaChiTietSC)   REFERENCES dbo.ChiTietSuaChua(MaChiTietSC),
    CONSTRAINT FK_PTSD_PhuTung  FOREIGN KEY (MaPhuTung)     REFERENCES dbo.PhuTung(MaPhuTung),
    CONSTRAINT FK_PTSD_NhanVien FOREIGN KEY (NguoiThucHien) REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_PTSD_SoLuong  CHECK (SoLuongCap > 0 AND SoLuongThucDung >= 0 AND SoLuongThucDung <= SoLuongCap AND DonGia >= 0)
);
GO

CREATE TABLE dbo.PhieuHoanVatTu (
    MaPhieuHoan  VARCHAR(30)   PRIMARY KEY,
    MaCapVatTu   VARCHAR(30)   NOT NULL,
    MaPhuTung    VARCHAR(20)   NOT NULL,
    SoLuongHoan  DECIMAL(10,2) NOT NULL,
    LyDo         NVARCHAR(500) NOT NULL,
    NguoiHoan    VARCHAR(20)   NOT NULL,
    ThoiDiemHoan DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT FK_PHVT_CapVatTu FOREIGN KEY (MaCapVatTu) REFERENCES dbo.PhuTungSuDung(MaCapVatTu),
    CONSTRAINT FK_PHVT_PhuTung  FOREIGN KEY (MaPhuTung)  REFERENCES dbo.PhuTung(MaPhuTung),
    CONSTRAINT FK_PHVT_NhanVien FOREIGN KEY (NguoiHoan)  REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_PHVT_SoLuong  CHECK (SoLuongHoan > 0)
);
GO

CREATE TABLE dbo.DeXuatPhatSinh (
    MaPhatSinh       VARCHAR(30)    PRIMARY KEY,
    MaPhieuSC        VARCHAR(30)    NOT NULL,
    LoaiPhatSinh     VARCHAR(25)    NOT NULL DEFAULT 'TRONG_SUA_CHUA',
    MoTaHuHong       NVARCHAR(1000) NOT NULL,
    DeXuatXuLy       NVARCHAR(1000) NOT NULL,
    MaDichVu         VARCHAR(20)    NULL,
    MaPhuTung        VARCHAR(20)    NULL,
    SoLuong          DECIMAL(10,2)  NOT NULL DEFAULT 1,
    DonGiaDuKien     BIGINT         NOT NULL DEFAULT 0,
    GiaCongDuKien    BIGINT         NOT NULL DEFAULT 0,
    DonGiaVatTuDuKien BIGINT        NOT NULL DEFAULT 0,
    ThoiGianThemPhut INT            NOT NULL DEFAULT 0,
    TrangThai        VARCHAR(25)    NOT NULL DEFAULT 'CHO_KHACH_DUYET',
    NguoiBao         VARCHAR(20)    NOT NULL,
    ThoiDiemBao      DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    ThoiDiemXacNhan  DATETIME2      NULL,
    CONSTRAINT FK_PS_PSC       FOREIGN KEY (MaPhieuSC) REFERENCES dbo.PhieuSuaChua(MaPhieuSC),
    CONSTRAINT FK_PS_DichVu    FOREIGN KEY (MaDichVu)  REFERENCES dbo.DichVu(MaDichVu),
    CONSTRAINT FK_PS_PhuTung   FOREIGN KEY (MaPhuTung) REFERENCES dbo.PhuTung(MaPhuTung),
    CONSTRAINT FK_PS_NguoiBao  FOREIGN KEY (NguoiBao)  REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_PS_Loai      CHECK (LoaiPhatSinh IN ('TRONG_SUA_CHUA', 'SUA_THEM_TRUOC_GIAO')),
    CONSTRAINT CK_PS_TrangThai CHECK (TrangThai IN ('CHO_KHACH_DUYET', 'DA_DONG_Y', 'TU_CHOI')),
    CONSTRAINT CK_PS_HopLe     CHECK (SoLuong > 0 AND DonGiaDuKien >= 0 AND ThoiGianThemPhut >= 0),
    CONSTRAINT CK_PS_GiaTach   CHECK (GiaCongDuKien >= 0 AND DonGiaVatTuDuKien >= 0)
);
GO

ALTER TABLE dbo.ChiTietSuaChua ADD CONSTRAINT FK_CTSC_PhatSinh
    FOREIGN KEY (MaPhatSinh) REFERENCES dbo.DeXuatPhatSinh(MaPhatSinh);
CREATE UNIQUE INDEX UX_CTSC_PhatSinh ON dbo.ChiTietSuaChua(MaPhatSinh) WHERE MaPhatSinh IS NOT NULL;
GO

-- Một dịch vụ phát sinh có thể cần nhiều vật tư; giá được giữ riêng theo từng món.
CREATE TABLE dbo.ChiTietVatTuPhatSinh (
    MaPhatSinh VARCHAR(30)   NOT NULL,
    MaPhuTung  VARCHAR(20)   NOT NULL,
    SoLuong    DECIMAL(10,2) NOT NULL,
    DonGia     BIGINT        NOT NULL,
    CONSTRAINT PK_ChiTietVatTuPhatSinh PRIMARY KEY (MaPhatSinh, MaPhuTung),
    CONSTRAINT FK_CTVTPS_PhatSinh FOREIGN KEY (MaPhatSinh) REFERENCES dbo.DeXuatPhatSinh(MaPhatSinh),
    CONSTRAINT FK_CTVTPS_PhuTung FOREIGN KEY (MaPhuTung) REFERENCES dbo.PhuTung(MaPhuTung),
    CONSTRAINT CK_CTVTPS_HopLe CHECK (SoLuong > 0 AND DonGia >= 0)
);
GO

-- ============================================================================
-- NHOM 6: HOA DON BAT BIEN/BO SUNG, THANH TOAN, BAN GIAO & BAO CAO (7 BANG)
-- ============================================================================

CREATE TABLE dbo.HoaDon (
    MaHoaDon    VARCHAR(40)   PRIMARY KEY,
    MaPhieuSC   VARCHAR(30)   NOT NULL,
    MaHoaDonGoc VARCHAR(40)   NULL,
    MaKH        VARCHAR(20)   NOT NULL,
    MaXe        VARCHAR(20)   NOT NULL,
    LoaiHoaDon  VARCHAR(20)   NOT NULL DEFAULT 'CHINH',
    TrangThai   VARCHAR(25)   NOT NULL DEFAULT 'CHO_THANH_TOAN',
    NguoiLap    VARCHAR(20)   NOT NULL,
    ThoiDiemLap DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    GhiChu      NVARCHAR(500) NOT NULL DEFAULT N'',
    CONSTRAINT FK_HD_PSC       FOREIGN KEY (MaPhieuSC)   REFERENCES dbo.PhieuSuaChua(MaPhieuSC),
    CONSTRAINT FK_HD_HDGoc     FOREIGN KEY (MaHoaDonGoc) REFERENCES dbo.HoaDon(MaHoaDon),
    CONSTRAINT FK_HD_KhachHang FOREIGN KEY (MaKH)        REFERENCES dbo.KhachHang(MaKH),
    CONSTRAINT FK_HD_Xe        FOREIGN KEY (MaXe)        REFERENCES dbo.Xe(MaXe),
    CONSTRAINT FK_HD_NguoiLap  FOREIGN KEY (NguoiLap)    REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_HD_Loai      CHECK (LoaiHoaDon IN ('CHINH', 'BO_SUNG', 'MIEN_THU')),
    CONSTRAINT CK_HD_TrangThai CHECK (TrangThai IN ('CHO_THANH_TOAN', 'DA_THANH_TOAN', 'MIEN_THU_0D'))
);
GO

CREATE TABLE dbo.ChiTietHoaDon (
    MaChiTietHD VARCHAR(30)   PRIMARY KEY,
    MaHoaDon    VARCHAR(40)   NOT NULL,
    LoaiDong    VARCHAR(20)   NOT NULL,
    TenHangMuc  NVARCHAR(250) NOT NULL,
    DonViTinh   NVARCHAR(30)  NOT NULL,
    SoLuong     DECIMAL(10,2) NOT NULL,
    DonGia      BIGINT        NOT NULL,
    ThueSuatVAT  BIGINT        NOT NULL CONSTRAINT DF_CTHD_VAT DEFAULT 0,
    CONSTRAINT FK_CTHD_HoaDon FOREIGN KEY (MaHoaDon) REFERENCES dbo.HoaDon(MaHoaDon),
    CONSTRAINT CK_CTHD_Loai   CHECK (LoaiDong IN ('CONG_SUA_CHUA', 'PHU_TUNG', 'PHAT_SINH')),
    CONSTRAINT CK_CTHD_VAT    CHECK (ThueSuatVAT BETWEEN 0 AND 100000 AND ThueSuatVAT % 10 = 0),
    CONSTRAINT CK_CTHD_HopLe  CHECK (SoLuong > 0 AND DonGia >= 0)
);
GO

CREATE TABLE dbo.GiaoDichThanhToan (
    MaGiaoDich         VARCHAR(30)   PRIMARY KEY,
    MaHoaDon           VARCHAR(40)   NOT NULL,
    HinhThuc           VARCHAR(25)   NOT NULL,
    SoTienPhaiThu      BIGINT        NOT NULL,
    SoTienKhachDua     BIGINT        NOT NULL DEFAULT 0,
    TienThua           BIGINT        NOT NULL DEFAULT 0,
    TrangThai          VARCHAR(25)   NOT NULL DEFAULT 'CHO_XAC_NHAN',
    NguoiThucHien      VARCHAR(20)   NOT NULL,
    ThoiDiemThanhToan  DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT FK_GD_HoaDon    FOREIGN KEY (MaHoaDon)      REFERENCES dbo.HoaDon(MaHoaDon),
    CONSTRAINT FK_GD_NhanVien  FOREIGN KEY (NguoiThucHien) REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_GD_HinhThuc  CHECK (HinhThuc IN ('TIEN_MAT', 'MIEN_THU')),
    CONSTRAINT CK_GD_TrangThai CHECK (TrangThai IN ('CHO_XAC_NHAN', 'THANH_CONG', 'THAT_BAI')),
    CONSTRAINT CK_GD_Tien      CHECK (SoTienPhaiThu >= 0 AND SoTienKhachDua >= 0 AND TienThua >= 0),
    CONSTRAINT CK_GD_TienMat   CHECK (HinhThuc <> 'TIEN_MAT' OR SoTienKhachDua >= SoTienPhaiThu)
);
GO

CREATE TABLE dbo.BanGiaoXe (
    MaBanGiao       VARCHAR(30)    PRIMARY KEY,
    MaPhieuSC       VARCHAR(30)    NOT NULL UNIQUE,
    MaHoaDon        VARCHAR(40)    NOT NULL,
    NguoiGiao       VARCHAR(20)    NOT NULL,
    NguoiNhan       NVARCHAR(150)  NOT NULL,
    SoDienThoaiNguoiNhan VARCHAR(20) NOT NULL,
    TinhTrangLucGiao NVARCHAR(1000) NOT NULL DEFAULT N'',
    TaiSanDaTra     NVARCHAR(1000) NOT NULL DEFAULT N'',
    ThoiDiemGiao    DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    GhiChu          NVARCHAR(500)  NOT NULL DEFAULT N'',
    CONSTRAINT FK_BGX_PSC      FOREIGN KEY (MaPhieuSC) REFERENCES dbo.PhieuSuaChua(MaPhieuSC),
    CONSTRAINT FK_BGX_HoaDon   FOREIGN KEY (MaHoaDon)  REFERENCES dbo.HoaDon(MaHoaDon),
    CONSTRAINT FK_BGX_NhanVien FOREIGN KEY (NguoiGiao) REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_BGX_NguoiNhan CHECK (LEN(LTRIM(RTRIM(NguoiNhan))) BETWEEN 2 AND 150),
    CONSTRAINT CK_BGX_SDTNguoiNhan CHECK (
        LEN(SoDienThoaiNguoiNhan) = 10
        AND SoDienThoaiNguoiNhan LIKE '0%'
        AND SoDienThoaiNguoiNhan NOT LIKE '%[^0-9]%'
    )
);
GO

CREATE TABLE dbo.PheDuyetNgoaiLe (
    MaPheDuyet      VARCHAR(30)    PRIMARY KEY,
    MaPhieuTiepNhan VARCHAR(30)    NOT NULL,
    MaPhieuSC       VARCHAR(30)    NULL,
    LoaiNgoaiLe     VARCHAR(30)    NOT NULL,
    LyDo            NVARCHAR(1000) NOT NULL,
    TrangThai       VARCHAR(20)    NOT NULL DEFAULT 'CHO_DUYET',
    NguoiDeNghi     VARCHAR(20)    NOT NULL,
    NguoiDuyet      VARCHAR(20)    NULL,
    ThoiDiemDeNghi  DATETIME2      NOT NULL DEFAULT SYSDATETIME(),
    ThoiDiemDuyet   DATETIME2      NULL,
    CONSTRAINT FK_PDNL_PTN       FOREIGN KEY (MaPhieuTiepNhan) REFERENCES dbo.PhieuTiepNhan(MaPhieu),
    CONSTRAINT FK_PDNL_PSC       FOREIGN KEY (MaPhieuSC)       REFERENCES dbo.PhieuSuaChua(MaPhieuSC),
    CONSTRAINT FK_PDNL_DeNghi    FOREIGN KEY (NguoiDeNghi)     REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT FK_PDNL_Duyet     FOREIGN KEY (NguoiDuyet)      REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_PDNL_Loai      CHECK (LoaiNgoaiLe IN ('BAO_HANH_MIEN_THU', 'UU_TIEN_QUAY_LAI')),
    CONSTRAINT CK_PDNL_TrangThai CHECK (TrangThai IN ('CHO_DUYET', 'DA_DUYET', 'TU_CHOI'))
);
GO

CREATE TABLE dbo.BaoCaoLuu (
    MaBaoCao         VARCHAR(30)   PRIMARY KEY,
    TieuDe           NVARCHAR(200) NOT NULL,
    TuNgay           DATE          NOT NULL,
    DenNgay          DATE          NOT NULL,
    TongDoanhThu     BIGINT        NOT NULL DEFAULT 0,
    DoanhThuTienMat  BIGINT        NOT NULL DEFAULT 0,
    SoHoaDon         INT           NOT NULL DEFAULT 0,
    SoXeHoanThanh    INT           NOT NULL DEFAULT 0,
    DuLieuChiTiet    NVARCHAR(MAX) NOT NULL DEFAULT N'',
    NguoiLap         VARCHAR(20)   NOT NULL,
    ThoiDiemLap      DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT FK_BCL_NhanVien FOREIGN KEY (NguoiLap) REFERENCES dbo.NhanVien(MaNhanVien),
    CONSTRAINT CK_BCL_Ngay     CHECK (TuNgay <= DenNgay)
);
GO

CREATE TABLE dbo.ThongTinGarage (
    MaCauHinh    TINYINT       PRIMARY KEY,
    TenGarage    NVARCHAR(200) NOT NULL,
    DiaChi       NVARCHAR(300) NOT NULL,
    SoDienThoai  VARCHAR(20)   NOT NULL
);
GO

-- ============================================================================
-- 3 VIEW DOC DU LIEU CO BAN
-- ============================================================================

CREATE VIEW dbo.vw_TonKhoKhaDung AS
SELECT
    MaPhuTung,
    TenPhuTung,
    LoaiSanPham,
    HangSanXuat,
    DonViTinh,
    GiaNhap,
    GiaBan,
    ThueSuatVAT,
    SoLuongTon,
    SoLuongGiuCho,
    CAST(SoLuongTon - SoLuongGiuCho AS DECIMAL(10,2)) AS TonKhaDung,
    MucToiThieu,
    CASE WHEN (SoLuongTon - SoLuongGiuCho) <= MucToiThieu THEN 1 ELSE 0 END AS SapHetHang,
    DuongDanAnh,
    HoatDong
FROM dbo.PhuTung;
GO

-- HALF_UP tung dong (du lieu khong am), VAT tinh tren base da tron.
-- SoLuong(10,2) * DonGia(19,0) -> DECIMAL(30,2), chinh xac truoc ROUND.
-- Base(19,0) * VAT(6,0) / divisor(6,0) -> DECIMAL(33,7): khong bi giam scale,
-- khong nhan BIGINT gay overflow trung gian. SUM decimal(38,0), chi cast BIGINT o dau ra.
-- Neu tien dong/tong vuot long thi truy van bao loi, khong cat/cap/tra NULL am tham.
CREATE VIEW dbo.vw_TongTienHoaDon AS
SELECT
    hd.MaHoaDon,
    hd.MaPhieuSC,
    hd.MaHoaDonGoc,
    hd.MaKH,
    hd.MaXe,
    hd.LoaiHoaDon,
    hd.TrangThai,
    hd.NguoiLap,
    hd.ThoiDiemLap,
    CAST(ISNULL(SUM(b.TienTruocThue), 0) AS BIGINT) AS TongTienTruocThue,
    CAST(ISNULL(SUM(v.TienVAT), 0) AS BIGINT) AS TongTienVAT,
    CAST(ISNULL(SUM(b.TienTruocThue + v.TienVAT), 0) AS BIGINT) AS TongTien
FROM dbo.HoaDon hd
LEFT JOIN dbo.ChiTietHoaDon ct ON ct.MaHoaDon = hd.MaHoaDon
CROSS APPLY (SELECT CAST(ROUND(ct.SoLuong * CAST(ct.DonGia AS DECIMAL(19,0)), 0)
    AS DECIMAL(19,0)) AS TienTruocThue) b
CROSS APPLY (SELECT CAST(ROUND(b.TienTruocThue * CAST(ct.ThueSuatVAT AS DECIMAL(6,0))
    / CAST(100000 AS DECIMAL(6,0)), 0) AS DECIMAL(19,0)) AS TienVAT) v
GROUP BY
    hd.MaHoaDon, hd.MaPhieuSC, hd.MaHoaDonGoc, hd.MaKH, hd.MaXe,
    hd.LoaiHoaDon, hd.TrangThai, hd.NguoiLap, hd.ThoiDiemLap;
GO

CREATE VIEW dbo.vw_DoanhThuDaThu AS
SELECT
    CAST(gd.ThoiDiemThanhToan AS DATE) AS NgayThanhToan,
    gd.HinhThuc,
    COUNT(DISTINCT gd.MaHoaDon)        AS SoHoaDon,
    SUM(gd.SoTienPhaiThu)              AS TongThu
FROM dbo.GiaoDichThanhToan gd
WHERE gd.TrangThai = 'THANH_CONG'
  AND gd.HinhThuc = 'TIEN_MAT'
GROUP BY CAST(gd.ThoiDiemThanhToan AS DATE), gd.HinhThuc;
GO


-- ============================================================================
-- PHAN 2: DU LIEU MAU DA KICH BAN - GARAGE O TO DUC DUNG (NHOM 01)
-- TAI KHOAN DEMO (Dang nhap bang MaNhanVien; Mat khau mac dinh: 123456; BuocDoiMatKhau = 1):
--   NV001 (QUAN_LY)            | NV002, NV003 (LE_TAN)
--   NV004, NV005 (NHAN_VIEN_KIEM_TRA)
--   NV006, NV007, NV008 (NHAN_VIEN_SUA_CHUA)
-- ============================================================================

SET QUOTED_IDENTIFIER ON;
GO

-- 1. Thong tin Garage
INSERT INTO dbo.ThongTinGarage (MaCauHinh, TenGarage, DiaChi, SoDienThoai)
VALUES (
    1,
    N'Garage Ô Tô Đức Dũng',
    N'12 Nguyễn Văn Bảo, Phường 4, Quận Gò Vấp, TP. Hồ Chí Minh',
    '02838940390'
);
GO

-- 2. Nhan vien (8 nguoi du 4 vai tro)
INSERT INTO dbo.NhanVien (MaNhanVien, HoTen, NgaySinh, SoDienThoai, GioiTinh, DiaChi, SoNamKinhNghiem, BoPhan, TrangThai) VALUES
('NV001', N'Phan Hoàng Luân',      '1995-03-12', '0901000001', N'Nam', N'Gò Vấp, TP.HCM',       8, 'QUAN_LY',            'DANG_LAM'),
('NV002', N'Chung Ngô Minh Hoàng', '1999-07-18', '0901000002', N'Nam', N'Bình Thạnh, TP.HCM',   4, 'LE_TAN',             'DANG_LAM'),
('NV003', N'Nguyễn Minh Vũ',       '2000-01-25', '0901000003', N'Nam', N'Tân Bình, TP.HCM',     3, 'LE_TAN',             'DANG_LAM'),
('NV004', N'Nguyễn Trung Hậu',     '1996-09-04', '0901000004', N'Nam', N'Thủ Đức, TP.HCM',      6, 'NHAN_VIEN_KIEM_TRA', 'DANG_LAM'),
('NV005', N'Trần Quốc Bảo',        '1997-11-22', '0901000005', N'Nam', N'Quận 12, TP.HCM',      5, 'NHAN_VIEN_KIEM_TRA', 'DANG_LAM'),
('NV006', N'Lê Thanh Phong',       '1994-05-14', '0901000006', N'Nam', N'Gò Vấp, TP.HCM',       7, 'NHAN_VIEN_SUA_CHUA', 'DANG_LAM'),
('NV007', N'Phạm Minh Trí',        '1998-08-30', '0901000007', N'Nam', N'Phú Nhuận, TP.HCM',    4, 'NHAN_VIEN_SUA_CHUA', 'DANG_LAM'),
('NV008', N'Võ Văn Đạt',           '1996-12-09', '0901000008', N'Nam', N'Tân Phú, TP.HCM',      5, 'NHAN_VIEN_SUA_CHUA', 'DANG_LAM');
GO

-- 3. Tai khoan (TenDangNhap = MaNhanVien; Mat khau mac dinh: 123456 -> SHA-256(salt + ":123456"); BuocDoiMatKhau = 1)
INSERT INTO dbo.TaiKhoan (MaNhanVien, TenDangNhap, MatKhauBam, MuoiSalt, VaiTro, BuocDoiMatKhau, HoatDong) VALUES
('NV001', 'NV001', '645cd689ff90c08d899d5979a49171b63647d5e84a8b226fd550161013adcf8d', 'garage2026salt01', 'QUAN_LY',            1, 1),
('NV002', 'NV002', '741eaf3df8c3fe8fb713685cb3fd08eed852629acc63425bac671ad6dd6627ce', 'garage2026salt02', 'LE_TAN',             1, 1),
('NV003', 'NV003', 'a7ae75a13a621a04f787139872514d3fbd0a057e7b21e3d04baf090d35fc16a0', 'garage2026salt03', 'LE_TAN',             1, 1),
('NV004', 'NV004', '414c99c29ce0dd9ad15192a05a9939ca0845bb5918bb7ca2cc972914dd029c4b', 'garage2026salt04', 'NHAN_VIEN_KIEM_TRA', 1, 1),
('NV005', 'NV005', '349288f69719ec0ba3343b6dacd56d28fad40b35c88bac7a3838905d0679ef0a', 'garage2026salt05', 'NHAN_VIEN_KIEM_TRA', 1, 1),
('NV006', 'NV006', 'a0209969352604f227266b0a67417a939d497e2f417c137946714fe1601a69bb', 'garage2026salt06', 'NHAN_VIEN_SUA_CHUA', 1, 1),
('NV007', 'NV007', '48599dd3499132b7b3f9b9a979f6efd1cacd801e83e3fdbcb5f3a24590c83752', 'garage2026salt07', 'NHAN_VIEN_SUA_CHUA', 1, 1),
('NV008', 'NV008', 'c8e55cafe171ac54985e4a8c449a471000a5cb316729789426732fb69c80d744', 'garage2026salt08', 'NHAN_VIEN_SUA_CHUA', 1, 1);
GO

-- 4. Ky nang & NhanVienKyNang (Nhan vien Fulltime, khong chia ca)
INSERT INTO dbo.KyNang (MaKyNang, TenKyNang, MoTa) VALUES
('KN001', N'Động cơ',          N'Chẩn đoán, đại tu và bảo dưỡng động cơ xăng/dầu'),
('KN002', N'Gầm & Phanh',      N'Hệ thống treo, thước lái, má phanh, đĩa phanh'),
('KN003', N'Điện - Điều hòa',  N'Hệ thống điện thân xe, ắc quy, điều hòa cabin'),
('KN004', N'Đồng sơn',         N'Gò hàn thân vỏ, thay cản, sơn dặm/sơn nguyên xe'),
('KN005', N'Bảo dưỡng nhanh',  N'Thay nhớt, lọc gió, nước làm mát, kiểm tra nhanh');
GO

INSERT INTO dbo.NhanVienKyNang (MaNhanVien, MaKyNang, CapDo) VALUES
('NV004', 'KN001', N'Chuyên sâu'),
('NV004', 'KN002', N'Chuyên sâu'),
('NV005', 'KN003', N'Chuyên sâu'),
('NV005', 'KN005', N'Khá'),
('NV006', 'KN001', N'Chuyên sâu'),
('NV006', 'KN002', N'Chuyên sâu'),
('NV006', 'KN005', N'Chuyên sâu'),
('NV007', 'KN003', N'Chuyên sâu'),
('NV007', 'KN005', N'Khá'),
('NV008', 'KN004', N'Chuyên sâu'),
('NV008', 'KN002', N'Khá');
GO

-- 5. Khach hang (12 nguoi de test phan trang 10 dong/trang ngay lap tuc)
INSERT INTO dbo.KhachHang (MaKH, HoTen, SoDienThoai, DiaChi, Email, GhiChu) VALUES
('KH001', N'Nguyễn Văn An',     '0912000001', N'123 Phan Văn Trị, Gò Vấp',        'an.nv@gmail.com',    N'Khách thân thiết'),
('KH002', N'Trần Thị Bích',     '0912000002', N'45 Quang Trung, Gò Vấp',          'bich.tt@gmail.com',  N'Thường bảo dưỡng định kỳ'),
('KH003', N'Lê Hoàng Nam',      '0912000003', N'88 Lê Văn Sỹ, Phú Nhuận',         'nam.lh@gmail.com',   N'Yêu cầu gọi báo giá trước'),
('KH004', N'Phạm Quốc Khánh',   '0912000004', N'200 Cộng Hòa, Tân Bình',          'khanh.pq@gmail.com', N''),
('KH005', N'Đỗ Minh Quân',      '0912000005', N'19 Điện Biên Phủ, Bình Thạnh',    'quan.dm@gmail.com',  N''),
('KH006', N'Hoàng Thị Lan',     '0912000006', N'72 Võ Văn Ngân, Thủ Đức',         'lan.ht@gmail.com',   N''),
('KH007', N'Bùi Tuấn Kiệt',     '0912000007', N'15 Nguyễn Oanh, Gò Vấp',          'kiet.bt@gmail.com',  N''),
('KH008', N'Vũ Ngọc Hân',       '0912000008', N'310 Trường Chinh, Tân Phú',       'han.vn@gmail.com',   N''),
('KH009', N'Đặng Thành Long',   '0912000009', N'56 Hoàng Văn Thụ, Phú Nhuận',     'long.dt@gmail.com',  N''),
('KH010', N'Ngô Thị Mai',       '0912000010', N'102 Phạm Văn Đồng, Thủ Đức',      'mai.nt@gmail.com',   N''),
('KH011', N'Lý Gia Huy',        '0912000011', N'91 Lê Đức Thọ, Gò Vấp',           'huy.lg@gmail.com',   N''),
('KH012', N'Trương Mỹ Linh',    '0912000012', N'144 Xô Viết Nghệ Tĩnh, Bình Thạnh','linh.tm@gmail.com', N'');
GO

-- 6. Xe (12 xe tuong ung 12 khach)
INSERT INTO dbo.Xe (MaXe, BienSo, MaKH, HangXe, Model, NamSX, MauXe, SoKhung, SoMay) VALUES
('XE001', '51H-123.45', 'KH001', N'Toyota',  N'Vios 1.5G',       2021, N'Trắng', 'RL4BW9F31M1000001', '2NR-FE-100001'),
('XE002', '51K-456.78', 'KH002', N'Honda',   N'City RS',         2022, N'Đỏ',    'RLHGN2680N1000002', 'L15Z-100002'),
('XE003', '51G-789.10', 'KH003', N'Mazda',   N'CX-5 2.0',        2020, N'Xanh',  'RN2KE5970L1000003', 'PE-100003'),
('XE004', '51H-246.80', 'KH004', N'Hyundai', N'Accent AT',       2021, N'Bạc',   'RLUC241B0M1000004', 'G4LC-100004'),
('XE005', '51L-135.79', 'KH005', N'Kia',     N'Seltos 1.4T',     2023, N'Cam',   'RNYEA51B0P1000005', 'G4LD-100005'),
('XE006', '51F-888.66', 'KH006', N'Ford',    N'Ranger Wildtrak', 2022, N'Vàng',  'MNBUMFF60N1000006', 'YN2Q-100006'),
('XE007', '51H-555.22', 'KH007', N'Toyota',  N'Innova 2.0E',     2019, N'Bạc',   'RL4JW8EM0K1000007', '1TR-FE-100007'),
('XE008', '51K-999.01', 'KH008', N'VinFast', N'VF8 Plus',        2023, N'Xám',   'RLLV1A2B0P1000008', 'EV-100008'),
('XE009', '51G-321.54', 'KH009', N'Mitsubishi', N'Xpander',      2021, N'Đen',   'MK2NCWPARM1000009', '4A91-100009'),
('XE010', '51H-654.32', 'KH010', N'Honda',   N'CR-V L',          2022, N'Trắng', 'RLHRW1880N1000010', 'L15B-100010'),
('XE011', '51K-741.85', 'KH011', N'Mazda',   N'Mazda 3 Luxury',  2021, N'Đỏ',    'RN2BP59A0M1000011', 'P5-100011'),
('XE012', '51L-852.96', 'KH012', N'Hyundai', N'Tucson 2.0',      2023, N'Trắng', 'RLUJ381C0P1000012', 'G4NA-100012');
GO

-- 7. Danh muc Dich vu (12 dich vu)
INSERT INTO dbo.DichVu (MaDichVu, TenDichVu, NhomDichVu, MaKyNang, DonViTinh, DonGia, ThoiGianDuKienPhut, MoTa) VALUES
('DV001', N'Thay dầu nhớt động cơ & lọc nhớt',  N'Bảo dưỡng nhanh', 'KN005', N'Lần', 250000,  30,  N'Xả nhớt cũ, thay lọc, châm nhớt đúng định mức'),
('DV002', N'Thay má phanh trước & vệ sinh cụm phanh', N'Gầm & Phanh', 'KN002', N'Bộ', 350000,  45,  N'Thay má phanh, vệ sinh piston và bảo dưỡng ắc phanh'),
('DV003', N'Súc rửa két nước & thay nước làm mát', N'Động cơ',      'KN001', N'Lần', 300000,  40,  N'Xả sạch cặn két nước, châm nước làm mát chính hãng'),
('DV004', N'Vệ sinh kim phun & họng ga điện tử', N'Động cơ',        'KN001', N'Lần', 450000,  60,  N'Làm sạch buồng đốt, tối ưu mức tiêu hao nhiên liệu'),
('DV005', N'Kiểm tra & nạp gas điều hòa cabin', N'Điện - Điều hòa', 'KN003', N'Lần', 400000,  50,  N'Hút chân không, kiểm tra rò rỉ và nạp gas R134a'),
('DV006', N'Thay ắc quy & kiểm tra máy phát',   N'Điện - Điều hòa', 'KN003', N'Lần', 150000,  25,  N'Đo dòng sạc máy phát và thay bình ắc quy mới'),
('DV007', N'Gò & sơn dặm cản trước',            N'Đồng sơn',        'KN004', N'Lần', 1200000, 180, N'Xử lý móp méo, bả matit và sơn hấp phòng tiêu chuẩn'),
('DV008', N'Thay vè chắn bùn & căn chỉnh khe hở', N'Đồng sơn',      'KN004', N'Lần', 500000,  90,  N'Thay thế vè bể nứt và chỉnh khớp thân xe'),
('DV009', N'Cân bằng động & đảo 4 bánh xe',     N'Gầm & Phanh',     'KN002', N'Lần', 280000,  35,  N'Cân bằng chì, đảo lốp đều mòn'),
('DV010', N'Thay bugi đánh lửa (4 máy)',        N'Động cơ',         'KN001', N'Lần', 200000,  30,  N'Tháo lắp bugi chuẩn lực siết'),
('DV011', N'Thay lọc gió động cơ & lọc điều hòa', N'Bảo dưỡng nhanh','KN005', N'Lần', 120000,  20,  N'Vệ sinh hộp gió và thay lọc mới'),
('DV012', N'Kiểm tra tổng quát gầm & thước lái', N'Gầm & Phanh',    'KN002', N'Lần', 300000,  45,  N'Kiểm tra rotuyn, cao su càng A và độ rơ thước lái');
GO

-- 8. Kho Phu tung, Dau nhot, Nuoc lam mat co duong dan anh (12 mat hang; 2 mat hang sap het ton!)
INSERT INTO dbo.PhuTung (MaPhuTung, TenPhuTung, LoaiSanPham, HangSanXuat, DonViTinh, GiaNhap, GiaBan, SoLuongTon, SoLuongGiuCho, MucToiThieu, DuongDanAnh) VALUES
('PT001', N'Dầu nhớt Castrol Magnatec 5W-30',    N'Dầu nhớt',       N'Castrol',  N'lít', 135000, 180000, 48.50, 4.00, 15.00, N'resources/images/phutung/mac_dinh.png'),
('PT002', N'Dầu nhớt Mobil 1 0W-20 Tổng hợp',    N'Dầu nhớt',       N'Mobil',    N'lít', 210000, 270000, 32.00, 0.00, 10.00, N'resources/images/phutung/mac_dinh.png'),
('PT003', N'Nước làm mát Toyota Super Long Life',N'Nước làm mát',   N'Toyota',   N'lít', 95000,  140000, 18.00, 2.00, 10.00, N'resources/images/phutung/mac_dinh.png'),
('PT004', N'Nước làm mát Prestone Xanh 50/50',   N'Nước làm mát',   N'Prestone', N'lít', 75000,  115000, 25.00, 0.00, 10.00, N'resources/images/phutung/mac_dinh.png'),
('PT005', N'Bộ má phanh trước Bosch chính hãng', N'Phụ tùng',       N'Bosch',    N'bộ',  620000, 850000, 12.00, 1.00, 5.00,  N'resources/images/phutung/mac_dinh.png'),
('PT006', N'Lọc nhớt Toyota Denso chính hãng',   N'Phụ tùng',       N'Denso',    N'cái', 95000,  150000, 30.00, 1.00, 8.00,  N'resources/images/phutung/mac_dinh.png'),
('PT007', N'Lọc gió động cơ Sakamoto',           N'Phụ tùng',       N'Sakamoto', N'cái', 140000, 220000, 4.00,  1.00, 5.00,  N'resources/images/phutung/mac_dinh.png'),
('PT008', N'Lọc gió điều hòa than hoạt tính',    N'Phụ tùng',       N'Denso',    N'cái', 160000, 250000, 16.00, 0.00, 5.00,  N'resources/images/phutung/mac_dinh.png'),
('PT009', N'Bugi Iridium Denso IK20TT',          N'Phụ tùng',       N'Denso',    N'cái', 180000, 260000, 24.00, 0.00, 8.00,  N'resources/images/phutung/mac_dinh.png'),
('PT010', N'Ắc quy GS MF 55D23L 12V-60Ah',       N'Phụ tùng',       N'GS',       N'cái', 1350000,1750000,3.00,  1.00, 4.00,  N'resources/images/phutung/mac_dinh.png'),
('PT011', N'Vè chắn bùn trước bên phụ (OEM)',    N'Phụ tùng',       N'OEM',      N'cái', 550000, 780000, 6.00,  1.00, 2.00,  N'resources/images/phutung/mac_dinh.png'),
('PT012', N'Dung dịch vệ sinh kim phun 3M',      N'Vật tư tiêu hao',N'3M',       N'chai',160000, 240000, 20.00, 0.00, 6.00,  N'resources/images/phutung/mac_dinh.png');
GO

-- Phieu nhap kho mau & Nhat ky kho
INSERT INTO dbo.PhieuNhapKho (MaPhieuNhap, NgayNhap, NhaCungCap, SoChungTu, NguoiNhap, GhiChu) VALUES
('PNK-0001', DATEADD(DAY, -5, SYSDATETIME()), N'Công ty Phụ tùng Minh Phát', N'HDN-2026-0118', 'NV001', N'Nhập đợt định kỳ đầu tháng');
GO

INSERT INTO dbo.ChiTietNhapKho (MaPhieuNhap, MaPhuTung, SoLuong, DonGiaNhap) VALUES
('PNK-0001', 'PT001', 50.00, 135000),
('PNK-0001', 'PT005', 10.00, 620000),
('PNK-0001', 'PT006', 25.00, 95000);
GO

INSERT INTO dbo.BienDongKho (MaBienDong, MaPhuTung, LoaiBienDong, SoLuongThayDoi, TonTruoc, TonSau, MaChungTu, NguoiThucHien, ThoiDiem, LyDo) VALUES
('BDK-0001', 'PT001', 'NHAP_KHO', 50.00, 2.00, 52.00, 'PNK-0001', 'NV001', DATEADD(DAY, -5, SYSDATETIME()), N'Nhập kho theo hóa đơn HDN-2026-0118'),
('BDK-0002', 'PT005', 'NHAP_KHO', 10.00, 3.00, 13.00, 'PNK-0001', 'NV001', DATEADD(DAY, -5, SYSDATETIME()), N'Nhập bổ sung má phanh Bosch');
GO

-- ============================================================================
-- KICH BAN 1: HOAN TAT TOAN TRINH + HOAN VAT TU SO LE (3.5 LIT) + HOA DON
--             HOA DON CHINH + HOA DON BO SUNG DEU THU TIEN MAT
-- ============================================================================
INSERT INTO dbo.PhieuTiepNhan (MaPhieu, MaKH, MaXe, SoKm, ThoiGianNhan, TinhTrangBanDau, TaiSanGuiKem, YeuCauKhachHang, LoaiTiepNhan, NguoiTiepNhan, MaNhanVienKiemTra, TrangThaiPhanCongKT, TrangThaiHoSo)
VALUES ('PTN-0001', 'KH001', 'XE001', 42500, DATEADD(DAY, -2, SYSDATETIME()), N'Phanh trước kêu rít, đến kỳ thay nhớt 40.000km', N'1 giấy đăng kiểm, 1 camera hành trình', N'Thay nhớt và kiểm tra phanh trước', 'MOI', 'NV002', 'NV004', 'DA_KIEM_TRA', 'DA_BAN_GIAO');

INSERT INTO dbo.BaoCaoKiemTra (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra, ThoiDiemBatDau, ThoiDiemHoanTat, KetLuanChung, TrangThai)
VALUES ('BKT-0001', 'PTN-0001', 'NV004', DATEADD(DAY, -2, SYSDATETIME()), DATEADD(HOUR, -46, SYSDATETIME()), N'Má phanh trước mòn sát, nhớt động cơ đen đặc cần thay ngay', 'HOAN_TAT');

INSERT INTO dbo.ChiTietKiemTra (MaChiTietKT, MaBaoCao, NhomKhuVuc, TenHangMuc, LaYeuCauKhach, TrangThaiKiemTra, MucDo, GhiChuDeXuat) VALUES
('CTKT-0001', 'BKT-0001', N'Gầm & Phanh',     N'Má phanh trước',       1, 'CAN_THAY',    N'Cao',        N'Mòn còn 2mm, đề xuất thay bộ Bosch'),
('CTKT-0002', 'BKT-0001', N'Động cơ',         N'Dầu nhớt & lọc nhớt',  1, 'CAN_THAY',    N'Trung bình', N'Nhớt đen, cần thay 3.5 lít Castrol 5W-30 + lọc Denso'),
('CTKT-0003', 'BKT-0001', N'Điện - Điều hòa', N'Hệ thống đèn & ắc quy',0, 'BINH_THUONG', N'Thấp',       N'Điện áp 12.6V ổn định');

INSERT INTO dbo.BaoGia (MaBaoGia, MaBaoGiaGoc, PhienBan, MaBaoCao, MaPhieuTiepNhan, NguoiLap, ThoiGianDuKienPhut, NgayLap, TrangThai, ThoiDiemChot, GhiChuKhach)
VALUES ('BG-0001-V1', 'BG-0001', 1, 'BKT-0001', 'PTN-0001', 'NV004', 75, DATEADD(HOUR, -45, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -44, SYSDATETIME()), N'Khách đồng ý làm trọn gói');

INSERT INTO dbo.ChiTietBaoGia (MaChiTietBG, MaBaoGia, LoaiHangMuc, MaDichVu, MaPhuTung, MaKyNangYeuCau, TenHangMuc, DonViTinh, SoLuong, DonGia, DaChon) VALUES
('CTBG-0001', 'BG-0001-V1', 'DICH_VU',  'DV001', NULL,    'KN005', N'Thay dầu nhớt động cơ & lọc nhớt',       N'Lần', 1.00, 250000, 1),
('CTBG-0002', 'BG-0001-V1', 'PHU_TUNG', 'DV001', 'PT001', NULL,    N'Dầu nhớt Castrol Magnatec 5W-30',        N'lít', 4.00, 180000, 1),
('CTBG-0003', 'BG-0001-V1', 'PHU_TUNG', 'DV001', 'PT006', NULL,    N'Lọc nhớt Toyota Denso chính hãng',       N'cái', 1.00, 150000, 1),
('CTBG-0004', 'BG-0001-V1', 'DICH_VU',  'DV002', NULL,    'KN002', N'Thay má phanh trước & vệ sinh cụm phanh',N'Bộ',  1.00, 350000, 1),
('CTBG-0005', 'BG-0001-V1', 'PHU_TUNG', 'DV002', 'PT005', NULL,    N'Bộ má phanh trước Bosch chính hãng',     N'bộ',  1.00, 850000, 1);

INSERT INTO dbo.PhieuSuaChua (MaPhieuSC, MaPhieuTiepNhan, MaBaoGia, HanHoanThanh, TrangThai, ThoiDiemPhatHanh, ThoiDiemHoanTat)
VALUES ('SC-0001', 'PTN-0001', 'BG-0001-V1', DATEADD(HOUR, -42, SYSDATETIME()), 'DA_BAN_GIAO', DATEADD(HOUR, -44, SYSDATETIME()), DATEADD(HOUR, -42, SYSDATETIME()));

INSERT INTO dbo.ChiTietSuaChua (MaChiTietSC, MaPhieuSC, MaDichVu, MaKyNangYeuCau, TenHangMuc, DonGiaCong, ThoiGianDuKienPhut, MaThoThucHien, TrangThaiPhanCong, TrangThaiSua, KetQuaNghiemThu) VALUES
('CTSC-0001', 'SC-0001', 'DV001', 'KN005', N'Thay dầu nhớt động cơ & lọc nhớt',       250000, 30, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT'),
('CTSC-0002', 'SC-0001', 'DV002', 'KN002', N'Thay má phanh trước & vệ sinh cụm phanh',350000, 45, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT');

-- Cap 4.00 lit, dung thuc te 3.50 lit -> Hoan kho 0.50 lit so le!
INSERT INTO dbo.PhuTungSuDung (MaCapVatTu, MaPhieuSC, MaChiTietSC, MaPhuTung, SoLuongCap, SoLuongThucDung, DonGia, NguoiThucHien, ThoiDiem, GhiChu) VALUES
('CVT-0001', 'SC-0001', 'CTSC-0001', 'PT001', 4.00, 3.50, 180000, 'NV006', DATEADD(HOUR, -43, SYSDATETIME()), N'Thực châm đủ vạch max 3.5 lít, dư 0.5 lít hoàn kho'),
('CVT-0002', 'SC-0001', 'CTSC-0001', 'PT006', 1.00, 1.00, 150000, 'NV006', DATEADD(HOUR, -43, SYSDATETIME()), N''),
('CVT-0003', 'SC-0001', 'CTSC-0002', 'PT005', 1.00, 1.00, 850000, 'NV006', DATEADD(HOUR, -43, SYSDATETIME()), N'');

INSERT INTO dbo.PhieuHoanVatTu (MaPhieuHoan, MaCapVatTu, MaPhuTung, SoLuongHoan, LyDo, NguoiHoan, ThoiDiemHoan)
VALUES ('HVT-0001', 'CVT-0001', 'PT001', 0.50, N'Xe Vios châm đủ 3.5 lít, hoàn lại 0.5 lít nhớt Castrol', 'NV006', DATEADD(HOUR, -42, SYSDATETIME()));

INSERT INTO dbo.BienDongKho (MaBienDong, MaPhuTung, LoaiBienDong, SoLuongThayDoi, TonTruoc, TonSau, MaChungTu, NguoiThucHien, ThoiDiem, LyDo) VALUES
('BDK-0003', 'PT001', 'CAP_SUA_CHUA', -4.00, 52.00, 48.00, 'SC-0001',  'NV006', DATEADD(HOUR, -43, SYSDATETIME()), N'Cấp vật tư cho lệnh SC-0001'),
('BDK-0004', 'PT001', 'HOAN_KHO',      0.50, 48.00, 48.50, 'HVT-0001', 'NV006', DATEADD(HOUR, -42, SYSDATETIME()), N'Hoàn 0.5 lít nhớt thừa từ lệnh SC-0001');

-- Hoa don chinh HD-0248 (tong thuc te = 2.230.000 d) thu tien mat 100%
INSERT INTO dbo.HoaDon (MaHoaDon, MaPhieuSC, MaHoaDonGoc, MaKH, MaXe, LoaiHoaDon, TrangThai, NguoiLap, ThoiDiemLap, GhiChu)
VALUES ('HD-0248', 'SC-0001', NULL, 'KH001', 'XE001', 'CHINH', 'DA_THANH_TOAN', 'NV002', DATEADD(HOUR, -41, SYSDATETIME()), N'Hóa đơn chính bất biến');

INSERT INTO dbo.ChiTietHoaDon (MaChiTietHD, MaHoaDon, LoaiDong, TenHangMuc, DonViTinh, SoLuong, DonGia) VALUES
('CTHD-0001', 'HD-0248', 'CONG_SUA_CHUA', N'Thay dầu nhớt động cơ & lọc nhớt',       N'Lần', 1.00, 250000),
('CTHD-0002', 'HD-0248', 'PHU_TUNG',      N'Dầu nhớt Castrol Magnatec 5W-30 (ròng)', N'lít', 3.50, 180000),
('CTHD-0003', 'HD-0248', 'PHU_TUNG',      N'Lọc nhớt Toyota Denso chính hãng',       N'cái', 1.00, 150000),
('CTHD-0004', 'HD-0248', 'CONG_SUA_CHUA', N'Thay má phanh trước & vệ sinh cụm phanh',N'Bộ',  1.00, 350000),
('CTHD-0005', 'HD-0248', 'PHU_TUNG',      N'Bộ má phanh trước Bosch chính hãng',     N'bộ',  1.00, 850000);

INSERT INTO dbo.GiaoDichThanhToan (MaGiaoDich, MaHoaDon, HinhThuc, SoTienPhaiThu, SoTienKhachDua, TienThua, TrangThai, NguoiThucHien, ThoiDiemThanhToan)
VALUES ('GD-0001', 'HD-0248', 'TIEN_MAT', 2230000, 2300000, 70000, 'THANH_CONG', 'NV002', DATEADD(HOUR, -41, SYSDATETIME()));

-- Khach yeu cau thay them loc gio truoc ban giao -> Sinh Hoa don bo sung HD-0248-BS01 (340.000 d) thu Tien mat 100%
INSERT INTO dbo.DeXuatPhatSinh (MaPhatSinh, MaPhieuSC, LoaiPhatSinh, MoTaHuHong, DeXuatXuLy, MaDichVu, MaPhuTung, SoLuong, DonGiaDuKien, GiaCongDuKien, DonGiaVatTuDuKien, ThoiGianThemPhut, TrangThai, NguoiBao, ThoiDiemBao, ThoiDiemXacNhan)
VALUES ('PS-0001', 'SC-0001', 'SUA_THEM_TRUOC_GIAO', N'Khách yêu cầu thay thêm lọc gió động cơ trước khi nhận xe', N'Thay lọc gió động cơ Sakamoto', 'DV011', 'PT007', 1.00, 340000, 120000, 220000, 20, 'DA_DONG_Y', 'NV002', DATEADD(HOUR, -40, SYSDATETIME()), DATEADD(HOUR, -40, SYSDATETIME()));

INSERT INTO dbo.HoaDon (MaHoaDon, MaPhieuSC, MaHoaDonGoc, MaKH, MaXe, LoaiHoaDon, TrangThai, NguoiLap, ThoiDiemLap, GhiChu)
VALUES ('HD-0248-BS01', 'SC-0001', 'HD-0248', 'KH001', 'XE001', 'BO_SUNG', 'DA_THANH_TOAN', 'NV002', DATEADD(HOUR, -39, SYSDATETIME()), N'Hóa đơn bổ sung sửa thêm trước bàn giao');

INSERT INTO dbo.ChiTietHoaDon (MaChiTietHD, MaHoaDon, LoaiDong, TenHangMuc, DonViTinh, SoLuong, DonGia) VALUES
('CTHD-0006', 'HD-0248-BS01', 'PHAT_SINH', N'Công thay lọc gió động cơ',      N'Lần', 1.00, 120000),
('CTHD-0007', 'HD-0248-BS01', 'PHAT_SINH', N'Lọc gió động cơ Sakamoto',       N'cái', 1.00, 220000);

INSERT INTO dbo.GiaoDichThanhToan (MaGiaoDich, MaHoaDon, HinhThuc, SoTienPhaiThu, SoTienKhachDua, TienThua, TrangThai, NguoiThucHien, ThoiDiemThanhToan)
VALUES ('GD-0002', 'HD-0248-BS01', 'TIEN_MAT', 340000, 500000, 160000, 'THANH_CONG', 'NV002', DATEADD(HOUR, -39, SYSDATETIME()));

INSERT INTO dbo.BanGiaoXe (MaBanGiao, MaPhieuSC, MaHoaDon, NguoiGiao, NguoiNhan, SoDienThoaiNguoiNhan, TinhTrangLucGiao, TaiSanDaTra, ThoiDiemGiao, GhiChu)
VALUES ('BGX-0001', 'SC-0001', 'HD-0248-BS01', 'NV002', N'Nguyễn Văn An', '0901234567', N'Xe vận hành êm, phanh ăn chuẩn, ngoại thất nguyên vẹn', N'Đã trả đủ đăng kiểm và camera hành trình', DATEADD(HOUR, -38, SYSDATETIME()), N'Khách hài lòng');
GO

-- ============================================================================
-- KICH BAN 2: NGHIEM THU CHUA DAT (TRA DUNG 1 MUC VE THO) + BAO PHAT SINH
-- ============================================================================
INSERT INTO dbo.PhieuTiepNhan (MaPhieu, MaKH, MaXe, SoKm, ThoiGianNhan, TinhTrangBanDau, TaiSanGuiKem, YeuCauKhachHang, LoaiTiepNhan, NguoiTiepNhan, MaNhanVienKiemTra, TrangThaiPhanCongKT, TrangThaiHoSo)
VALUES ('PTN-0002', 'KH002', 'XE002', 31200, DATEADD(HOUR, -6, SYSDATETIME()), N'Điều hòa mát yếu, đi qua gờ giảm tốc có tiếng lộc cộc', N'1 thẻ giữ xe chung cư', N'Kiểm tra điều hòa và gầm trước', 'MOI', 'NV002', 'NV004', 'DA_KIEM_TRA', 'DANG_SUA_CHUA');

INSERT INTO dbo.BaoCaoKiemTra (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra, ThoiDiemBatDau, ThoiDiemHoanTat, KetLuanChung, TrangThai)
VALUES ('BKT-0002', 'PTN-0002', 'NV004', DATEADD(HOUR, -6, SYSDATETIME()), DATEADD(HOUR, -5, SYSDATETIME()), N'Thiếu gas điều hòa, rotuyn cân bằng lỏng, lọc gió điều hòa bẩn', 'HOAN_TAT');

INSERT INTO dbo.BaoGia (MaBaoGia, MaBaoGiaGoc, PhienBan, MaBaoCao, MaPhieuTiepNhan, NguoiLap, ThoiGianDuKienPhut, NgayLap, TrangThai, ThoiDiemChot)
VALUES ('BG-0002-V1', 'BG-0002', 1, 'BKT-0002', 'PTN-0002', 'NV004', 115, DATEADD(HOUR, -5, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -4, SYSDATETIME()));

INSERT INTO dbo.PhieuSuaChua (MaPhieuSC, MaPhieuTiepNhan, MaBaoGia, HanHoanThanh, TrangThai, ThoiDiemPhatHanh)
VALUES ('SC-0002', 'PTN-0002', 'BG-0002-V1', DATEADD(HOUR, -1, SYSDATETIME()), 'CAN_SUA_LAI', DATEADD(HOUR, -4, SYSDATETIME()));

INSERT INTO dbo.ChiTietSuaChua (MaChiTietSC, MaPhieuSC, MaDichVu, MaKyNangYeuCau, TenHangMuc, DonGiaCong, ThoiGianDuKienPhut, MaThoThucHien, TrangThaiPhanCong, ThoiDiemDuKienBatDau, ThoiDiemDuKienXong, TrangThaiSua, KetQuaNghiemThu, LyDoChuaDat, SoLanSuaLai) VALUES
('CTSC-0003', 'SC-0002', 'DV005', 'KN003', N'Kiểm tra & nạp gas điều hòa cabin',    400000, 50, 'NV007', 'DA_GIAO', DATEADD(HOUR, -4, SYSDATETIME()), DATEADD(HOUR, -3, SYSDATETIME()), 'HOAN_THANH',  'DAT',      N'', 0),
('CTSC-0004', 'SC-0002', 'DV011', 'KN005', N'Thay lọc gió điều hòa than hoạt tính', 120000, 20, 'NV007', 'DA_GIAO', DATEADD(HOUR, -3, SYSDATETIME()), DATEADD(HOUR, -2, SYSDATETIME()), 'HOAN_THANH',  'DAT',      N'', 0),
('CTSC-0005', 'SC-0002', 'DV012', 'KN002', N'Kiểm tra tổng quát gầm & thước lái',   300000, 45, 'NV006', 'DA_GIAO', DATEADD(HOUR, -2, SYSDATETIME()), DATEADD(HOUR,  1, SYSDATETIME()), 'CAN_SUA_LAI', 'CHUA_DAT', N'Chạy thử vẫn còn tiếng kêu nhẹ bên phụ, cần siết lại khớp rotuyn', 1);

INSERT INTO dbo.DeXuatPhatSinh (MaPhatSinh, MaPhieuSC, LoaiPhatSinh, MoTaHuHong, DeXuatXuLy, MaDichVu, MaPhuTung, SoLuong, DonGiaDuKien, GiaCongDuKien, DonGiaVatTuDuKien, ThoiGianThemPhut, TrangThai, NguoiBao)
VALUES ('PS-0002', 'SC-0002', 'TRONG_SUA_CHUA', N'Phát hiện ắc quy yếu chỉ còn 11.4V khi nổ máy thử', N'Đề xuất thay bình ắc quy GS 12V-60Ah', 'DV006', 'PT010', 1.00, 1900000, 150000, 1750000, 25, 'CHO_KHACH_DUYET', 'NV006');
GO

-- ============================================================================
-- KICH BAN 3: BAO GIA DA PHIEN BAN + DUYET 1 PHAN + HANG CHO SUA CHUA
-- ============================================================================
INSERT INTO dbo.PhieuTiepNhan (MaPhieu, MaKH, MaXe, SoKm, ThoiGianNhan, TinhTrangBanDau, TaiSanGuiKem, YeuCauKhachHang, LoaiTiepNhan, NguoiTiepNhan, MaNhanVienKiemTra, TrangThaiPhanCongKT, TrangThaiHoSo)
VALUES ('PTN-0003', 'KH003', 'XE003', 58000, DATEADD(HOUR, -3, SYSDATETIME()), N'Vè trước bên phụ bị nứt nhẹ, máy hơi rung khi dừng đèn đỏ', N'', N'Thay vè chắn bùn và kiểm tra máy rung', 'MOI', 'NV003', 'NV005', 'DA_KIEM_TRA', 'DANG_SUA_CHUA');

INSERT INTO dbo.BaoCaoKiemTra (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra, ThoiDiemBatDau, ThoiDiemHoanTat, KetLuanChung, TrangThai)
VALUES ('BKT-0003', 'PTN-0003', 'NV005', DATEADD(HOUR, -3, SYSDATETIME()), DATEADD(HOUR, -2, SYSDATETIME()), N'Vè chắn bùn bể ngàm, bugi mòn và kim phun dơ', 'HOAN_TAT');

INSERT INTO dbo.BaoGia (MaBaoGia, MaBaoGiaGoc, PhienBan, MaBaoCao, MaPhieuTiepNhan, NguoiLap, ThoiGianDuKienPhut, NgayLap, TrangThai, ThoiDiemChot, GhiChuKhach) VALUES
('BG-0003-V1', 'BG-0003', 1, 'BKT-0003', 'PTN-0003', 'NV005', 180, DATEADD(HOUR, -2, SYSDATETIME()), 'YEU_CAU_SUA',      DATEADD(MINUTE, -100, SYSDATETIME()), N'Khách muốn bỏ mục vệ sinh kim phun làm sau'),
('BG-0003-V2', 'BG-0003', 2, 'BKT-0003', 'PTN-0003', 'NV005', 120, DATEADD(MINUTE, -95, SYSDATETIME()), 'DA_DUYET_MOT_PHAN', DATEADD(MINUTE, -90, SYSDATETIME()), N'Duyệt thay vè và bugi, chưa làm kim phun');

INSERT INTO dbo.ChiTietBaoGia (MaChiTietBG, MaBaoGia, LoaiHangMuc, MaDichVu, MaPhuTung, MaKyNangYeuCau, TenHangMuc, DonViTinh, SoLuong, DonGia, DaChon) VALUES
('CTBG-0006', 'BG-0003-V2', 'DICH_VU',  'DV008', NULL,    'KN004', N'Thay vè chắn bùn & căn chỉnh khe hở', N'Lần', 1.00, 500000, 1),
('CTBG-0007', 'BG-0003-V2', 'PHU_TUNG', 'DV008', 'PT011', NULL,    N'Vè chắn bùn trước bên phụ (OEM)',     N'cái', 1.00, 780000, 1),
('CTBG-0008', 'BG-0003-V2', 'DICH_VU',  'DV010', NULL,    'KN001', N'Thay bugi đánh lửa (4 máy)',          N'Lần', 1.00, 200000, 1),
('CTBG-0009', 'BG-0003-V2', 'DICH_VU',  'DV004', NULL,    'KN001', N'Vệ sinh kim phun & họng ga điện tử',  N'Lần', 1.00, 450000, 0);

INSERT INTO dbo.PhieuSuaChua (MaPhieuSC, MaPhieuTiepNhan, MaBaoGia, HanHoanThanh, TrangThai, ThoiDiemPhatHanh)
VALUES ('SC-0003', 'PTN-0003', 'BG-0003-V2', DATEADD(HOUR, 3, SYSDATETIME()), 'DANG_SUA', DATEADD(MINUTE, -85, SYSDATETIME()));

INSERT INTO dbo.ChiTietSuaChua (MaChiTietSC, MaPhieuSC, MaDichVu, MaKyNangYeuCau, TenHangMuc, DonGiaCong, ThoiGianDuKienPhut, MaThoThucHien, TrangThaiPhanCong, ThoiDiemDuKienBatDau, ThoiDiemDuKienXong, TrangThaiSua, KetQuaNghiemThu) VALUES
('CTSC-0006', 'SC-0003', 'DV008', 'KN004', N'Thay vè chắn bùn & căn chỉnh khe hở', 500000, 90, 'NV008', 'DA_GIAO',  DATEADD(MINUTE, -80, SYSDATETIME()), DATEADD(MINUTE, 10, SYSDATETIME()), 'DANG_SUA', 'CHUA_NGHIEM_THU'),
('CTSC-0007', 'SC-0003', 'DV010', 'KN001', N'Thay bugi đánh lửa (4 máy)',          200000, 30, 'NV006', 'HANG_CHO', DATEADD(HOUR, 1, SYSDATETIME()),     DATEADD(MINUTE, 90, SYSDATETIME()), 'CHO_SUA',  'CHUA_NGHIEM_THU');
GO

-- ============================================================================
-- KICH BAN 4 & 5: DANG KIEM TRA DA HANG MUC & HANG CHO KIEM TRA
-- ============================================================================
INSERT INTO dbo.PhieuTiepNhan (MaPhieu, MaKH, MaXe, SoKm, ThoiGianNhan, TinhTrangBanDau, TaiSanGuiKem, YeuCauKhachHang, LoaiTiepNhan, NguoiTiepNhan, MaNhanVienKiemTra, TrangThaiPhanCongKT, ThoiDiemDuKienKT, TrangThaiHoSo) VALUES
('PTN-0004', 'KH004', 'XE004', 28000, DATEADD(MINUTE, -40, SYSDATETIME()), N'Nước làm mát hao nhanh, có mùi khét nhẹ', N'1 kính mát', N'Kiểm tra két nước làm mát và động cơ', 'MOI', 'NV002', 'NV004', 'DANG_KIEM_TRA', SYSDATETIME(), 'DANG_KIEM_TRA'),
('PTN-0005', 'KH005', 'XE005', 15500, DATEADD(MINUTE, -15, SYSDATETIME()), N'Bảo dưỡng mốc 15.000km, trầy cản trước',  N'',           N'Bảo dưỡng định kỳ và xem vết trầy cản', 'MOI', 'NV003', NULL,    'HANG_CHO',      DATEADD(MINUTE, 25, SYSDATETIME()), 'CHO_KIEM_TRA');

INSERT INTO dbo.BaoCaoKiemTra (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra, ThoiDiemBatDau, TrangThai)
VALUES ('BKT-0004', 'PTN-0004', 'NV004', DATEADD(MINUTE, -35, SYSDATETIME()), 'DANG_KIEM_TRA');

INSERT INTO dbo.ChiTietKiemTra (MaChiTietKT, MaBaoCao, NhomKhuVuc, TenHangMuc, LaYeuCauKhach, TrangThaiKiemTra, MucDo, GhiChuDeXuat) VALUES
('CTKT-0004', 'BKT-0004', N'Động cơ',         N'Két nước & ống dẫn làm mát', 1, 'CAN_SUA',       N'Cao',        N'Rò rỉ nhẹ cổ dê ống trên'),
('CTKT-0005', 'BKT-0004', N'Động cơ',         N'Mức dầu nhớt & rò rỉ nắp máy',1,'CHUA_KIEM_TRA', N'Trung bình', N''),
('CTKT-0006', 'BKT-0004', N'Gầm & Phanh',     N'Độ mòn má phanh & lốp xe',   0, 'CHUA_KIEM_TRA', N'Thấp',       N''),
('CTKT-0007', 'BKT-0004', N'Điện - Điều hòa', N'Quạt giải nhiệt két nước',   0, 'BINH_THUONG',   N'Thấp',       N'Quạt chạy đúng ngưỡng nhiệt');
GO

-- ============================================================================
-- KICH BAN 6: XE QUAY LAI BAO HANH + DUYET NGOAI LE + MIEN THU 0 DONG
-- ============================================================================
INSERT INTO dbo.PhieuTiepNhan (MaPhieu, MaKH, MaXe, SoKm, ThoiGianNhan, TinhTrangBanDau, TaiSanGuiKem, YeuCauKhachHang, LoaiTiepNhan, MaPhieuGoc, NguoiTiepNhan, MaNhanVienKiemTra, TrangThaiPhanCongKT, TrangThaiHoSo)
VALUES ('PTN-0006', 'KH001', 'XE001', 42620, DATEADD(HOUR, -10, SYSDATETIME()), N'Phanh trước hơi kêu nhẹ khi lùi sau 2 ngày thay má phanh', N'', N'Kiểm tra bảo hành phanh trước', 'QUAY_LAI', 'PTN-0001', 'NV002', 'NV005', 'DA_KIEM_TRA', 'CHO_THANH_TOAN');

INSERT INTO dbo.BaoCaoKiemTra (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra, ThoiDiemBatDau, ThoiDiemHoanTat, KetLuanChung, TrangThai)
VALUES ('BKT-0006', 'PTN-0006', 'NV005', DATEADD(HOUR, -10, SYSDATETIME()), DATEADD(HOUR, -9, SYSDATETIME()), N'Lệch nhẹ tấm chống ồn má phanh lắp ở lần sửa PTN-0001 -> bảo hành miễn phí', 'HOAN_TAT');

INSERT INTO dbo.BaoGia (MaBaoGia, MaBaoGiaGoc, PhienBan, MaBaoCao, MaPhieuTiepNhan, NguoiLap, ThoiGianDuKienPhut, NgayLap, TrangThai, ThoiDiemChot, GhiChuKhach)
VALUES ('BG-0006-V1', 'BG-0006', 1, 'BKT-0006', 'PTN-0006', 'NV005', 30, DATEADD(HOUR, -9, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -9, SYSDATETIME()), N'Bảo hành miễn phí 0 đ');

INSERT INTO dbo.PhieuSuaChua (MaPhieuSC, MaPhieuTiepNhan, MaBaoGia, HanHoanThanh, TrangThai, ThoiDiemPhatHanh, ThoiDiemHoanTat)
VALUES ('SC-0006', 'PTN-0006', 'BG-0006-V1', DATEADD(HOUR, -8, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -9, SYSDATETIME()), DATEADD(HOUR, -8, SYSDATETIME()));

INSERT INTO dbo.ChiTietSuaChua (MaChiTietSC, MaPhieuSC, MaDichVu, MaKyNangYeuCau, TenHangMuc, DonGiaCong, ThoiGianDuKienPhut, MaThoThucHien, TrangThaiPhanCong, TrangThaiSua, KetQuaNghiemThu)
VALUES ('CTSC-0008', 'SC-0006', 'DV002', 'KN002', N'Căn chỉnh lại tấm chống ồn má phanh trước (Bảo hành)', 0, 30, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT');

INSERT INTO dbo.PheDuyetNgoaiLe (MaPheDuyet, MaPhieuTiepNhan, MaPhieuSC, LoaiNgoaiLe, LyDo, TrangThai, NguoiDeNghi, NguoiDuyet, ThoiDiemDeNghi, ThoiDiemDuyet)
VALUES ('PD-0001', 'PTN-0006', 'SC-0006', 'BAO_HANH_MIEN_THU', N'Lỗi căn chỉnh tấm chống ồn từ lượt sửa PTN-0001 trong hạn bảo hành', 'DA_DUYET', 'NV005', 'NV001', DATEADD(HOUR, -9, SYSDATETIME()), DATEADD(HOUR, -8, SYSDATETIME()));

INSERT INTO dbo.HoaDon (MaHoaDon, MaPhieuSC, MaHoaDonGoc, MaKH, MaXe, LoaiHoaDon, TrangThai, NguoiLap, ThoiDiemLap, GhiChu)
VALUES ('HD-0249', 'SC-0006', NULL, 'KH001', 'XE001', 'MIEN_THU', 'MIEN_THU_0D', 'NV002', DATEADD(HOUR, -7, SYSDATETIME()), N'Miễn thu 0 đ theo duyệt bảo hành PD-0001');

INSERT INTO dbo.GiaoDichThanhToan (MaGiaoDich, MaHoaDon, HinhThuc, SoTienPhaiThu, SoTienKhachDua, TienThua, TrangThai, NguoiThucHien, ThoiDiemThanhToan)
VALUES ('GD-0003', 'HD-0249', 'MIEN_THU', 0, 0, 0, 'THANH_CONG', 'NV002', DATEADD(HOUR, -7, SYSDATETIME()));
GO

-- ============================================================================
-- KICH BAN 7: DU LIEU DOANH THU NHIEU NGAY + BAO CAO DA LUU + THONG BAO CHAM DO
-- ============================================================================
INSERT INTO dbo.PhieuTiepNhan (MaPhieu, MaKH, MaXe, SoKm, ThoiGianNhan, TinhTrangBanDau, YeuCauKhachHang, LoaiTiepNhan, NguoiTiepNhan, MaNhanVienKiemTra, TrangThaiPhanCongKT, TrangThaiHoSo) VALUES
('PTN-0007', 'KH006', 'XE006', 61000, DATEADD(DAY, -4, SYSDATETIME()), N'Gò sơn cản trước', N'Làm đồng sơn cản trước', 'MOI', 'NV002', 'NV004', 'DA_KIEM_TRA', 'DA_BAN_GIAO'),
('PTN-0008', 'KH007', 'XE007', 74000, DATEADD(DAY, -3, SYSDATETIME()), N'Thay ắc quy & bảo dưỡng', N'Thay ắc quy và nhớt', 'MOI', 'NV003', 'NV005', 'DA_KIEM_TRA', 'DA_BAN_GIAO'),
('PTN-0009', 'KH008', 'XE008', 12000, DATEADD(DAY, -1, SYSDATETIME()), N'Đảo lốp cân bằng động', N'Cân bằng động 4 bánh', 'MOI', 'NV002', 'NV004', 'DA_KIEM_TRA', 'DA_BAN_GIAO');

INSERT INTO dbo.BaoCaoKiemTra (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra, ThoiDiemBatDau, ThoiDiemHoanTat, KetLuanChung, TrangThai) VALUES
('BKT-0007', 'PTN-0007', 'NV004', DATEADD(DAY, -4, SYSDATETIME()), DATEADD(DAY, -4, SYSDATETIME()), N'Cản trước móp góc trái', 'HOAN_TAT'),
('BKT-0008', 'PTN-0008', 'NV005', DATEADD(DAY, -3, SYSDATETIME()), DATEADD(DAY, -3, SYSDATETIME()), N'Ắc quy hư hoàn toàn', 'HOAN_TAT'),
('BKT-0009', 'PTN-0009', 'NV004', DATEADD(DAY, -1, SYSDATETIME()), DATEADD(DAY, -1, SYSDATETIME()), N'Độ chụm bánh trước lệch nhẹ', 'HOAN_TAT');

INSERT INTO dbo.BaoGia (MaBaoGia, MaBaoGiaGoc, PhienBan, MaBaoCao, MaPhieuTiepNhan, NguoiLap, ThoiGianDuKienPhut, NgayLap, TrangThai, ThoiDiemChot) VALUES
('BG-0007-V1', 'BG-0007', 1, 'BKT-0007', 'PTN-0007', 'NV004', 180, DATEADD(DAY, -4, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(DAY, -4, SYSDATETIME())),
('BG-0008-V1', 'BG-0008', 1, 'BKT-0008', 'PTN-0008', 'NV005', 55,  DATEADD(DAY, -3, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(DAY, -3, SYSDATETIME())),
('BG-0009-V1', 'BG-0009', 1, 'BKT-0009', 'PTN-0009', 'NV004', 35,  DATEADD(DAY, -1, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(DAY, -1, SYSDATETIME()));

INSERT INTO dbo.PhieuSuaChua (MaPhieuSC, MaPhieuTiepNhan, MaBaoGia, HanHoanThanh, TrangThai, ThoiDiemPhatHanh, ThoiDiemHoanTat) VALUES
('SC-0007', 'PTN-0007', 'BG-0007-V1', DATEADD(DAY, -4, SYSDATETIME()), 'DA_BAN_GIAO', DATEADD(DAY, -4, SYSDATETIME()), DATEADD(DAY, -4, SYSDATETIME())),
('SC-0008', 'PTN-0008', 'BG-0008-V1', DATEADD(DAY, -3, SYSDATETIME()), 'DA_BAN_GIAO', DATEADD(DAY, -3, SYSDATETIME()), DATEADD(DAY, -3, SYSDATETIME())),
('SC-0009', 'PTN-0009', 'BG-0009-V1', DATEADD(DAY, -1, SYSDATETIME()), 'DA_BAN_GIAO', DATEADD(DAY, -1, SYSDATETIME()), DATEADD(DAY, -1, SYSDATETIME()));

INSERT INTO dbo.HoaDon (MaHoaDon, MaPhieuSC, MaKH, MaXe, LoaiHoaDon, TrangThai, NguoiLap, ThoiDiemLap) VALUES
('HD-0245', 'SC-0007', 'KH006', 'XE006', 'CHINH', 'DA_THANH_TOAN', 'NV002', DATEADD(DAY, -4, SYSDATETIME())),
('HD-0246', 'SC-0008', 'KH007', 'XE007', 'CHINH', 'DA_THANH_TOAN', 'NV003', DATEADD(DAY, -3, SYSDATETIME())),
('HD-0247', 'SC-0009', 'KH008', 'XE008', 'CHINH', 'DA_THANH_TOAN', 'NV002', DATEADD(DAY, -1, SYSDATETIME()));

INSERT INTO dbo.ChiTietHoaDon (MaChiTietHD, MaHoaDon, LoaiDong, TenHangMuc, DonViTinh, SoLuong, DonGia) VALUES
('CTHD-0008', 'HD-0245', 'CONG_SUA_CHUA', N'Gò & sơn dặm cản trước',          N'Lần', 1.00, 1200000),
('CTHD-0009', 'HD-0246', 'CONG_SUA_CHUA', N'Thay ắc quy & kiểm tra máy phát', N'Lần', 1.00, 150000),
('CTHD-0010', 'HD-0246', 'PHU_TUNG',      N'Ắc quy GS MF 55D23L 12V-60Ah',    N'cái', 1.00, 1750000),
('CTHD-0011', 'HD-0247', 'CONG_SUA_CHUA', N'Cân bằng động & đảo 4 bánh xe',   N'Lần', 1.00, 280000);

INSERT INTO dbo.GiaoDichThanhToan (MaGiaoDich, MaHoaDon, HinhThuc, SoTienPhaiThu, SoTienKhachDua, TienThua, TrangThai, NguoiThucHien, ThoiDiemThanhToan) VALUES
('GD-0004', 'HD-0245', 'TIEN_MAT', 1200000, 1200000, 0,      'THANH_CONG', 'NV002', DATEADD(DAY, -4, SYSDATETIME())),
('GD-0005', 'HD-0246', 'TIEN_MAT', 1900000, 2000000, 100000, 'THANH_CONG', 'NV003', DATEADD(DAY, -3, SYSDATETIME())),
('GD-0006', 'HD-0247', 'TIEN_MAT',  280000,  300000, 20000,  'THANH_CONG', 'NV002', DATEADD(DAY, -1, SYSDATETIME()));

INSERT INTO dbo.BanGiaoXe (MaBanGiao, MaPhieuSC, MaHoaDon, NguoiGiao, NguoiNhan, SoDienThoaiNguoiNhan, TinhTrangLucGiao, TaiSanDaTra, ThoiDiemGiao, GhiChu) VALUES
('BGX-0002', 'SC-0007', 'HD-0245', 'NV002', N'Hoàng Thị Lan', '0912000006', N'Cản trước đã gò sơn hoàn chỉnh', N'', DATEADD(DAY, -4, SYSDATETIME()), N''),
('BGX-0003', 'SC-0008', 'HD-0246', 'NV003', N'Bùi Tuấn Kiệt', '0912000007', N'Ắc quy mới khởi động tốt', N'', DATEADD(DAY, -3, SYSDATETIME()), N''),
('BGX-0004', 'SC-0009', 'HD-0247', 'NV002', N'Vũ Ngọc Hân',   '0912000008', N'4 bánh cân bằng ổn định', N'', DATEADD(DAY, -1, SYSDATETIME()), N'');

INSERT INTO dbo.BaoCaoLuu (MaBaoCao, TieuDe, TuNgay, DenNgay, TongDoanhThu, DoanhThuTienMat, SoHoaDon, SoXeHoanThanh, DuLieuChiTiet, NguoiLap)
VALUES ('BC-0001', N'Báo cáo doanh thu tiền mặt 7 ngày gần nhất', DATEADD(DAY, -7, CAST(SYSDATETIME() AS DATE)), CAST(SYSDATETIME() AS DATE), 5950000, 5950000, 5, 4, N'HD-0245, HD-0246, HD-0247, HD-0248, HD-0248-BS01', 'NV001');

-- Thong bao cham do chua doc cho ca 4 vai tro
INSERT INTO dbo.ThongBao (MaThongBao, NguoiNhan, TieuDe, NoiDung, Loai, MaLienKet, DaDoc) VALUES
('TB-0001', 'NV001', N'Cảnh báo 2 vật tư sắp hết tồn',       N'Lọc gió Sakamoto (còn 3) và Ắc quy GS (còn 2) dưới định mức tối thiểu.',  'KHO',       'PT007',    0),
('TB-0002', 'NV001', N'Lệnh SC-0002 đang trễ hạn hoàn thành', N'Xe 51K-456.78 quá hạn 1 giờ do có hạng mục phải sửa lại sau nghiệm thu.', 'SUA_CHUA',  'SC-0002',  0),
('TB-0003', 'NV002', N'Xe 51L-135.79 đang ở hàng chờ kiểm tra', N'Phiếu PTN-0005 đang xếp hàng chờ NV kiểm tra, dự kiến sau 25 phút.',    'HANG_CHO',  'PTN-0005', 0),
('TB-0004', 'NV002', N'Hóa đơn miễn thu HD-0249 sẵn sàng giao', N'Xe quay lại 51H-123.45 đã được duyệt miễn thu 0 đ, có thể bàn giao.',   'THANH_TOAN','HD-0249',  0),
('TB-0005', 'NV004', N'Phiếu kiểm tra mới PTN-0004',          N'Bạn được phân công kiểm tra xe 51H-246.80 (hao nước làm mát).',           'KIEM_TRA',  'PTN-0004', 0),
('TB-0006', 'NV004', N'Có phát sinh PS-0002 cần báo giá',     N'Thợ báo ắc quy xe 51K-456.78 yếu (11.4V), cần tư vấn khách.',             'PHAT_SINH', 'PS-0002',  0),
('TB-0007', 'NV006', N'Hạng mục gầm SC-0002 cần sửa lại',     N'Nghiệm thu chưa đạt: chạy thử còn tiếng kêu nhẹ bên phụ.',                'NGHIEM_THU','CTSC-0005',0),
('TB-0008', 'NV006', N'Việc mới xếp hàng chờ SC-0003',        N'Hạng mục Thay bugi 4 máy (51G-789.10) đã xếp hàng chờ cho bạn.',          'HANG_CHO',  'CTSC-0007',0);

-- Dong bo chi tiet nhieu vat tu phat sinh (uu tien gia tach, fallback gia ban phu tung de khong bao gio 0d)
INSERT INTO dbo.ChiTietVatTuPhatSinh (MaPhatSinh, MaPhuTung, SoLuong, DonGia)
SELECT
    ps.MaPhatSinh,
    ps.MaPhuTung,
    ps.SoLuong,
    COALESCE(NULLIF(ps.DonGiaVatTuDuKien, 0), pt.GiaBan)
FROM dbo.DeXuatPhatSinh ps
JOIN dbo.PhuTung pt ON pt.MaPhuTung = ps.MaPhuTung
WHERE ps.LoaiPhatSinh = 'TRONG_SUA_CHUA'
  AND ps.MaPhuTung IS NOT NULL
  AND (
      ps.TrangThai IN ('CHO_KHACH_DUYET', 'TU_CHOI')
      OR EXISTS (SELECT 1 FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhatSinh = ps.MaPhatSinh)
  )
  AND NOT EXISTS (
      SELECT 1 FROM dbo.ChiTietVatTuPhatSinh vt
      WHERE vt.MaPhatSinh = ps.MaPhatSinh AND vt.MaPhuTung = ps.MaPhuTung
  );
GO

-- VAT danh muc DEMO (khong phai phan loai thue theo phap luat).
-- Fixed point BIGINT: 8% = 8000, 10% = 10000; khong ghi so phan tram truc tiep.
-- Danh muc thay doi khong dinh gia lai BaoGia/ChiTietHoaDon da tao o tren.
-- Quan ly/ke toan can xac nhan tung muc truoc khi su dung ngoai moi truong kiem thu.
UPDATE dbo.DichVu SET ThueSuatVAT = 8000 WHERE MaDichVu IN ('DV001', 'DV002', 'DV003');
UPDATE dbo.DichVu SET ThueSuatVAT = 10000 WHERE MaDichVu NOT IN ('DV001', 'DV002', 'DV003');
UPDATE dbo.PhuTung SET ThueSuatVAT = 8000 WHERE MaPhuTung IN ('PT001', 'PT002', 'PT003');
UPDATE dbo.PhuTung SET ThueSuatVAT = 10000 WHERE MaPhuTung NOT IN ('PT001', 'PT002', 'PT003');
GO
