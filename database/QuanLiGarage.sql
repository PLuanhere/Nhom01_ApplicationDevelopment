-- ============================================================================
-- HE THONG QUAN LY GARAGE O TO DUC DUNG (NHOM 01 - IUH)
-- File: database/QuanLiGarage.sql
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
    CONSTRAINT CK_PhuTung_Ton       CHECK (SoLuongTon >= 0 AND SoLuongGiuCho >= 0 AND MucToiThieu >= 0),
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
