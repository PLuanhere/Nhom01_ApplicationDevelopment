-- ============================================================================
-- BO SUNG DATA KIEM THU MAN HOA DON & THANH TOAN
-- File: database/BoSungDataLapHoaDon.sql
-- Chay SAU database/QuanLiGarage.sql va database/DuLieuMau.sql.
--
-- Tao 14 ho so de kiem thu:
--   - 10 ho so DA_NGHIEM_THU, chua co hoa don -> nut "Lap hoa don".
--   - 02 hoa don CHO_THANH_TOAN          -> trang thai "Cho thanh toan".
--   - 02 hoa don DA_THANH_TOAN           -> nut "Xem hoa don".
--   - Tong cong 14 dong, du de kiem tra phan trang SQL 10 dong/trang.
--
-- Cac ma bo sung dung tien to LHD de khong lam tang day ma tu dong HD-xxxx,
-- CTHD-xxxx, PTN-xxxx... cua ung dung.
-- Script co the chay lai an toan: neu PTN-LHD-001 da ton tai thi se bo qua.
-- ============================================================================

USE QuanLiGarage;

SET NOCOUNT ON;
SET XACT_ABORT ON;

IF OBJECT_ID(N'dbo.PhieuSuaChua', N'U') IS NULL
    THROW 50001, N'Chưa có schema QuanLiGarage. Hãy chạy database/QuanLiGarage.sql trước.', 1;

IF EXISTS (SELECT 1 FROM dbo.PhieuTiepNhan WHERE MaPhieu = 'PTN-LHD-001')
BEGIN
    PRINT N'Dữ liệu bổ sung lập hóa đơn đã tồn tại. Không chèn lại.';
    RETURN;
END;

BEGIN TRY
    BEGIN TRANSACTION;

    IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV002')
       OR NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV004')
       OR NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV006')
       OR NOT EXISTS (SELECT 1 FROM dbo.KhachHang WHERE MaKH = 'KH002')
       OR NOT EXISTS (SELECT 1 FROM dbo.Xe WHERE MaXe = 'XE002')
       OR NOT EXISTS (SELECT 1 FROM dbo.DichVu WHERE MaDichVu = 'DV001')
       OR NOT EXISTS (SELECT 1 FROM dbo.PhuTung WHERE MaPhuTung = 'PT001')
    BEGIN
        THROW 50002, N'Thiếu dữ liệu nền. Hãy chạy database/DuLieuMau.sql trước.', 1;
    END;

    -- ------------------------------------------------------------------------
    -- 1. PHIEU TIEP NHAN: 14 XE DA HOAN TAT NGHIEM THU / CHO THANH TOAN
    -- ------------------------------------------------------------------------
    INSERT INTO dbo.PhieuTiepNhan
        (MaPhieu, MaKH, MaXe, SoKm, ThoiGianNhan, TinhTrangBanDau, TaiSanGuiKem,
         YeuCauKhachHang, LoaiTiepNhan, NguoiTiepNhan, MaNhanVienKiemTra,
         TrangThaiPhanCongKT, TrangThaiHoSo)
    VALUES
        ('PTN-LHD-001', 'KH002', 'XE002', 32600, DATEADD(DAY, -2, SYSDATETIME()), N'Xe đến kỳ bảo dưỡng nhanh', N'1 thẻ giữ xe', N'Thay nhớt và kiểm tra tổng quát', 'MOI', 'NV002', 'NV004', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-002', 'KH003', 'XE003', 59400, DATEADD(DAY, -2, SYSDATETIME()), N'Nhớt máy đen, máy hơi ồn', N'', N'Thay nhớt và lọc nhớt', 'MOI', 'NV003', 'NV004', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-003', 'KH004', 'XE004', 29100, DATEADD(DAY, -2, SYSDATETIME()), N'Nước làm mát xuống dưới mức MIN', N'1 kính mát', N'Súc két nước và thay nước làm mát', 'MOI', 'NV002', 'NV005', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-004', 'KH005', 'XE005', 16800, DATEADD(DAY, -2, SYSDATETIME()), N'Phanh trước kêu khi rà nhẹ', N'', N'Kiểm tra và thay má phanh trước', 'MOI', 'NV003', 'NV004', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-005', 'KH006', 'XE006', 63200, DATEADD(DAY, -2, SYSDATETIME()), N'Điều hòa cabin mát yếu', N'1 bộ sạc điện thoại', N'Kiểm tra, nạp gas và thay lọc điều hòa', 'MOI', 'NV002', 'NV005', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-006', 'KH007', 'XE007', 75600, DATEADD(DAY, -1, SYSDATETIME()), N'Máy rung nhẹ khi chạy không tải', N'', N'Thay bugi đánh lửa', 'MOI', 'NV003', 'NV004', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-007', 'KH008', 'XE008', 13700, DATEADD(DAY, -1, SYSDATETIME()), N'Vè chắn bùn bên phụ nứt ngàm', N'', N'Thay vè và căn chỉnh khe hở', 'MOI', 'NV002', 'NV005', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-008', 'KH009', 'XE009', 44700, DATEADD(DAY, -1, SYSDATETIME()), N'Đến kỳ bảo dưỡng 45.000 km', N'1 camera hành trình', N'Bảo dưỡng nhớt, lọc và vệ sinh kim phun', 'MOI', 'NV003', 'NV004', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-009', 'KH010', 'XE010', 38300, DATEADD(HOUR, -18, SYSDATETIME()), N'Nhớt thấp hơn vạch giữa', N'', N'Thay nhớt đúng định mức thực tế', 'MOI', 'NV002', 'NV005', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-010', 'KH011', 'XE011', 41200, DATEADD(HOUR, -16, SYSDATETIME()), N'Có tiếng rít dây curoa khi đề nguội', N'', N'Kiểm tra và xử lý phát sinh được duyệt', 'MOI', 'NV003', 'NV004', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-011', 'KH012', 'XE012', 22800, DATEADD(HOUR, -14, SYSDATETIME()), N'Lọc điều hòa có mùi', N'', N'Vệ sinh điều hòa và thay lọc', 'MOI', 'NV002', 'NV005', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-012', 'KH002', 'XE002', 32950, DATEADD(HOUR, -12, SYSDATETIME()), N'Nước làm mát đục màu', N'', N'Súc két nước, thay nước làm mát', 'MOI', 'NV003', 'NV004', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-013', 'KH003', 'XE003', 60100, DATEADD(HOUR, -10, SYSDATETIME()), N'Bugi đã sử dụng quá định kỳ', N'', N'Thay bộ bugi mới', 'MOI', 'NV002', 'NV005', 'DA_KIEM_TRA', 'CHO_THANH_TOAN'),
        ('PTN-LHD-014', 'KH004', 'XE004', 29800, DATEADD(HOUR, -8, SYSDATETIME()), N'Cản trước móp và trầy sơn', N'', N'Gò và sơn dặm cản trước', 'MOI', 'NV003', 'NV004', 'DA_KIEM_TRA', 'CHO_THANH_TOAN');

    -- ------------------------------------------------------------------------
    -- 2. BAO CAO KIEM TRA & BAO GIA DA DUYET
    -- ------------------------------------------------------------------------
    INSERT INTO dbo.BaoCaoKiemTra
        (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra, ThoiDiemBatDau,
         ThoiDiemHoanTat, KetLuanChung, TrangThai)
    VALUES
        ('BKT-LHD-001', 'PTN-LHD-001', 'NV004', DATEADD(DAY, -2, SYSDATETIME()), DATEADD(HOUR, -45, SYSDATETIME()), N'Đủ điều kiện bảo dưỡng nhanh', 'HOAN_TAT'),
        ('BKT-LHD-002', 'PTN-LHD-002', 'NV004', DATEADD(DAY, -2, SYSDATETIME()), DATEADD(HOUR, -43, SYSDATETIME()), N'Cần thay nhớt và lọc nhớt', 'HOAN_TAT'),
        ('BKT-LHD-003', 'PTN-LHD-003', 'NV005', DATEADD(DAY, -2, SYSDATETIME()), DATEADD(HOUR, -40, SYSDATETIME()), N'Nước làm mát xuống cấp', 'HOAN_TAT'),
        ('BKT-LHD-004', 'PTN-LHD-004', 'NV004', DATEADD(DAY, -2, SYSDATETIME()), DATEADD(HOUR, -37, SYSDATETIME()), N'Má phanh trước mòn', 'HOAN_TAT'),
        ('BKT-LHD-005', 'PTN-LHD-005', 'NV005', DATEADD(DAY, -2, SYSDATETIME()), DATEADD(HOUR, -34, SYSDATETIME()), N'Thiếu gas và lọc điều hòa bẩn', 'HOAN_TAT'),
        ('BKT-LHD-006', 'PTN-LHD-006', 'NV004', DATEADD(DAY, -1, SYSDATETIME()), DATEADD(HOUR, -28, SYSDATETIME()), N'Bugi mòn điện cực', 'HOAN_TAT'),
        ('BKT-LHD-007', 'PTN-LHD-007', 'NV005', DATEADD(DAY, -1, SYSDATETIME()), DATEADD(HOUR, -25, SYSDATETIME()), N'Vè chắn bùn nứt ngàm', 'HOAN_TAT'),
        ('BKT-LHD-008', 'PTN-LHD-008', 'NV004', DATEADD(DAY, -1, SYSDATETIME()), DATEADD(HOUR, -22, SYSDATETIME()), N'Bảo dưỡng đầy đủ theo mốc km', 'HOAN_TAT'),
        ('BKT-LHD-009', 'PTN-LHD-009', 'NV005', DATEADD(HOUR, -18, SYSDATETIME()), DATEADD(HOUR, -17, SYSDATETIME()), N'Thay nhớt theo lượng thực dùng', 'HOAN_TAT'),
        ('BKT-LHD-010', 'PTN-LHD-010', 'NV004', DATEADD(HOUR, -16, SYSDATETIME()), DATEADD(HOUR, -15, SYSDATETIME()), N'Có phát sinh dây curoa đã được khách duyệt', 'HOAN_TAT'),
        ('BKT-LHD-011', 'PTN-LHD-011', 'NV005', DATEADD(HOUR, -14, SYSDATETIME()), DATEADD(HOUR, -13, SYSDATETIME()), N'Lọc điều hòa bẩn nặng', 'HOAN_TAT'),
        ('BKT-LHD-012', 'PTN-LHD-012', 'NV004', DATEADD(HOUR, -12, SYSDATETIME()), DATEADD(HOUR, -11, SYSDATETIME()), N'Nước làm mát cần thay mới', 'HOAN_TAT'),
        ('BKT-LHD-013', 'PTN-LHD-013', 'NV005', DATEADD(HOUR, -10, SYSDATETIME()), DATEADD(HOUR, -9, SYSDATETIME()), N'Bugi cần thay đủ bốn chiếc', 'HOAN_TAT'),
        ('BKT-LHD-014', 'PTN-LHD-014', 'NV004', DATEADD(HOUR, -8, SYSDATETIME()), DATEADD(HOUR, -7, SYSDATETIME()), N'Cản trước cần gò và sơn dặm', 'HOAN_TAT');

    INSERT INTO dbo.BaoGia
        (MaBaoGia, MaBaoGiaGoc, PhienBan, MaBaoCao, MaPhieuTiepNhan, NguoiLap,
         ThoiGianDuKienPhut, NgayLap, TrangThai, ThoiDiemChot, GhiChuKhach)
    VALUES
        ('BG-LHD-001-V1', 'BG-LHD-001', 1, 'BKT-LHD-001', 'PTN-LHD-001', 'NV004', 30, DATEADD(HOUR, -45, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -44, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-002-V1', 'BG-LHD-002', 1, 'BKT-LHD-002', 'PTN-LHD-002', 'NV004', 45, DATEADD(HOUR, -43, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -42, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-003-V1', 'BG-LHD-003', 1, 'BKT-LHD-003', 'PTN-LHD-003', 'NV005', 50, DATEADD(HOUR, -40, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -39, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-004-V1', 'BG-LHD-004', 1, 'BKT-LHD-004', 'PTN-LHD-004', 'NV004', 60, DATEADD(HOUR, -37, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -36, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-005-V1', 'BG-LHD-005', 1, 'BKT-LHD-005', 'PTN-LHD-005', 'NV005', 70, DATEADD(HOUR, -34, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -33, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-006-V1', 'BG-LHD-006', 1, 'BKT-LHD-006', 'PTN-LHD-006', 'NV004', 40, DATEADD(HOUR, -28, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -27, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-007-V1', 'BG-LHD-007', 1, 'BKT-LHD-007', 'PTN-LHD-007', 'NV005', 100, DATEADD(HOUR, -25, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -24, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-008-V1', 'BG-LHD-008', 1, 'BKT-LHD-008', 'PTN-LHD-008', 'NV004', 100, DATEADD(HOUR, -22, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -21, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-009-V1', 'BG-LHD-009', 1, 'BKT-LHD-009', 'PTN-LHD-009', 'NV005', 35, DATEADD(HOUR, -17, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -16, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-010-V1', 'BG-LHD-010', 1, 'BKT-LHD-010', 'PTN-LHD-010', 'NV004', 60, DATEADD(HOUR, -15, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -14, SYSDATETIME()), N'Khách đồng ý phát sinh'),
        ('BG-LHD-011-V1', 'BG-LHD-011', 1, 'BKT-LHD-011', 'PTN-LHD-011', 'NV005', 50, DATEADD(HOUR, -13, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -12, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-012-V1', 'BG-LHD-012', 1, 'BKT-LHD-012', 'PTN-LHD-012', 'NV004', 50, DATEADD(HOUR, -11, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -10, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-013-V1', 'BG-LHD-013', 1, 'BKT-LHD-013', 'PTN-LHD-013', 'NV005', 40, DATEADD(HOUR, -9, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -8, SYSDATETIME()), N'Khách đồng ý'),
        ('BG-LHD-014-V1', 'BG-LHD-014', 1, 'BKT-LHD-014', 'PTN-LHD-014', 'NV004', 180, DATEADD(HOUR, -7, SYSDATETIME()), 'DA_DUYET_TOAN_PHAN', DATEADD(HOUR, -6, SYSDATETIME()), N'Khách đồng ý');

    -- ------------------------------------------------------------------------
    -- 3. LENH SUA CHUA DA NGHIEM THU / DA THANH TOAN
    -- ------------------------------------------------------------------------
    INSERT INTO dbo.PhieuSuaChua
        (MaPhieuSC, MaPhieuTiepNhan, MaBaoGia, HanHoanThanh, TrangThai,
         ThoiDiemPhatHanh, ThoiDiemHoanTat)
    VALUES
        ('SC-LHD-001', 'PTN-LHD-001', 'BG-LHD-001-V1', DATEADD(HOUR, -42, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -44, SYSDATETIME()), DATEADD(HOUR, -42, SYSDATETIME())),
        ('SC-LHD-002', 'PTN-LHD-002', 'BG-LHD-002-V1', DATEADD(HOUR, -39, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -42, SYSDATETIME()), DATEADD(HOUR, -39, SYSDATETIME())),
        ('SC-LHD-003', 'PTN-LHD-003', 'BG-LHD-003-V1', DATEADD(HOUR, -36, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -39, SYSDATETIME()), DATEADD(HOUR, -36, SYSDATETIME())),
        ('SC-LHD-004', 'PTN-LHD-004', 'BG-LHD-004-V1', DATEADD(HOUR, -33, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -36, SYSDATETIME()), DATEADD(HOUR, -33, SYSDATETIME())),
        ('SC-LHD-005', 'PTN-LHD-005', 'BG-LHD-005-V1', DATEADD(HOUR, -30, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -33, SYSDATETIME()), DATEADD(HOUR, -30, SYSDATETIME())),
        ('SC-LHD-006', 'PTN-LHD-006', 'BG-LHD-006-V1', DATEADD(HOUR, -24, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -27, SYSDATETIME()), DATEADD(HOUR, -24, SYSDATETIME())),
        ('SC-LHD-007', 'PTN-LHD-007', 'BG-LHD-007-V1', DATEADD(HOUR, -21, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -24, SYSDATETIME()), DATEADD(HOUR, -21, SYSDATETIME())),
        ('SC-LHD-008', 'PTN-LHD-008', 'BG-LHD-008-V1', DATEADD(HOUR, -18, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -21, SYSDATETIME()), DATEADD(HOUR, -18, SYSDATETIME())),
        ('SC-LHD-009', 'PTN-LHD-009', 'BG-LHD-009-V1', DATEADD(HOUR, -14, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -16, SYSDATETIME()), DATEADD(HOUR, -14, SYSDATETIME())),
        ('SC-LHD-010', 'PTN-LHD-010', 'BG-LHD-010-V1', DATEADD(HOUR, -12, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -14, SYSDATETIME()), DATEADD(HOUR, -12, SYSDATETIME())),
        ('SC-LHD-011', 'PTN-LHD-011', 'BG-LHD-011-V1', DATEADD(HOUR, -10, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -12, SYSDATETIME()), DATEADD(HOUR, -10, SYSDATETIME())),
        ('SC-LHD-012', 'PTN-LHD-012', 'BG-LHD-012-V1', DATEADD(HOUR, -8, SYSDATETIME()), 'DA_NGHIEM_THU', DATEADD(HOUR, -10, SYSDATETIME()), DATEADD(HOUR, -8, SYSDATETIME())),
        ('SC-LHD-013', 'PTN-LHD-013', 'BG-LHD-013-V1', DATEADD(HOUR, -6, SYSDATETIME()), 'DA_THANH_TOAN', DATEADD(HOUR, -8, SYSDATETIME()), DATEADD(HOUR, -6, SYSDATETIME())),
        ('SC-LHD-014', 'PTN-LHD-014', 'BG-LHD-014-V1', DATEADD(HOUR, -4, SYSDATETIME()), 'DA_THANH_TOAN', DATEADD(HOUR, -6, SYSDATETIME()), DATEADD(HOUR, -4, SYSDATETIME()));

    INSERT INTO dbo.ChiTietSuaChua
        (MaChiTietSC, MaPhieuSC, MaDichVu, MaKyNangYeuCau, TenHangMuc,
         DonGiaCong, ThoiGianDuKienPhut, MaThoThucHien, TrangThaiPhanCong,
         TrangThaiSua, KetQuaNghiemThu, LaPhatSinh)
    VALUES
        ('CTSC-LHD-001', 'SC-LHD-001', 'DV001', 'KN005', N'Thay dầu nhớt động cơ & lọc nhớt', 250000, 30, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-002', 'SC-LHD-002', 'DV001', 'KN005', N'Thay dầu nhớt động cơ & lọc nhớt', 250000, 30, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-003', 'SC-LHD-003', 'DV003', 'KN001', N'Súc rửa két nước & thay nước làm mát', 300000, 40, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-004', 'SC-LHD-004', 'DV002', 'KN002', N'Thay má phanh trước & vệ sinh cụm phanh', 350000, 45, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-005', 'SC-LHD-005', 'DV005', 'KN003', N'Kiểm tra & nạp gas điều hòa cabin', 400000, 50, 'NV007', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-006', 'SC-LHD-006', 'DV010', 'KN001', N'Thay bugi đánh lửa (4 máy)', 200000, 30, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-007', 'SC-LHD-007', 'DV008', 'KN004', N'Thay vè chắn bùn & căn chỉnh khe hở', 500000, 90, 'NV008', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-008', 'SC-LHD-008', 'DV001', 'KN005', N'Thay dầu nhớt động cơ & lọc nhớt', 250000, 30, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-009', 'SC-LHD-008', 'DV004', 'KN001', N'Vệ sinh kim phun & họng ga điện tử', 450000, 60, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-010', 'SC-LHD-009', 'DV001', 'KN005', N'Thay dầu nhớt theo lượng thực dùng', 250000, 30, 'NV007', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-011', 'SC-LHD-010', 'DV012', 'KN002', N'Kiểm tra tổng quát gầm & thước lái', 300000, 45, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-012', 'SC-LHD-011', 'DV005', 'KN003', N'Vệ sinh hệ thống điều hòa cabin', 400000, 50, 'NV007', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-013', 'SC-LHD-012', 'DV003', 'KN001', N'Súc rửa két nước & thay nước làm mát', 300000, 40, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-014', 'SC-LHD-013', 'DV010', 'KN001', N'Thay bugi đánh lửa (4 máy)', 200000, 30, 'NV006', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0),
        ('CTSC-LHD-015', 'SC-LHD-014', 'DV007', 'KN004', N'Gò & sơn dặm cản trước', 1200000, 180, 'NV008', 'DA_GIAO', 'HOAN_THANH', 'DAT', 0);

    -- ------------------------------------------------------------------------
    -- 4. VAT TU THUC DUNG: CO SO LUONG LE DE KIEM TRA TONG TIEN
    -- ------------------------------------------------------------------------
    INSERT INTO dbo.PhuTungSuDung
        (MaCapVatTu, MaPhieuSC, MaChiTietSC, MaPhuTung, SoLuongCap,
         SoLuongThucDung, DonGia, NguoiThucHien, ThoiDiem, GhiChu)
    VALUES
        ('CVT-LHD-001', 'SC-LHD-002', 'CTSC-LHD-002', 'PT001', 4.00, 3.60, 180000, 'NV006', DATEADD(HOUR, -40, SYSDATETIME()), N'Dùng ròng 3.60 lít'),
        ('CVT-LHD-002', 'SC-LHD-002', 'CTSC-LHD-002', 'PT006', 1.00, 1.00, 150000, 'NV006', DATEADD(HOUR, -40, SYSDATETIME()), N'Thay lọc nhớt'),
        ('CVT-LHD-003', 'SC-LHD-003', 'CTSC-LHD-003', 'PT003', 3.00, 2.50, 140000, 'NV006', DATEADD(HOUR, -37, SYSDATETIME()), N'Dùng ròng 2.50 lít'),
        ('CVT-LHD-004', 'SC-LHD-004', 'CTSC-LHD-004', 'PT005', 1.00, 1.00, 850000, 'NV006', DATEADD(HOUR, -34, SYSDATETIME()), N'Thay một bộ má phanh'),
        ('CVT-LHD-005', 'SC-LHD-005', 'CTSC-LHD-005', 'PT008', 1.00, 1.00, 250000, 'NV007', DATEADD(HOUR, -31, SYSDATETIME()), N'Thay lọc điều hòa'),
        ('CVT-LHD-006', 'SC-LHD-006', 'CTSC-LHD-006', 'PT009', 4.00, 4.00, 260000, 'NV006', DATEADD(HOUR, -25, SYSDATETIME()), N'Thay đủ bốn bugi'),
        ('CVT-LHD-007', 'SC-LHD-007', 'CTSC-LHD-007', 'PT011', 1.00, 1.00, 780000, 'NV008', DATEADD(HOUR, -22, SYSDATETIME()), N'Thay vè OEM'),
        ('CVT-LHD-008', 'SC-LHD-008', 'CTSC-LHD-008', 'PT002', 5.00, 4.50, 270000, 'NV006', DATEADD(HOUR, -19, SYSDATETIME()), N'Dùng ròng 4.50 lít Mobil 1'),
        ('CVT-LHD-009', 'SC-LHD-008', 'CTSC-LHD-008', 'PT006', 1.00, 1.00, 150000, 'NV006', DATEADD(HOUR, -19, SYSDATETIME()), N'Thay lọc nhớt'),
        ('CVT-LHD-010', 'SC-LHD-008', 'CTSC-LHD-009', 'PT012', 1.00, 1.00, 240000, 'NV006', DATEADD(HOUR, -19, SYSDATETIME()), N'Dùng dung dịch vệ sinh kim phun'),
        ('CVT-LHD-011', 'SC-LHD-009', 'CTSC-LHD-010', 'PT001', 4.00, 3.70, 180000, 'NV007', DATEADD(HOUR, -15, SYSDATETIME()), N'Dùng ròng 3.70 lít'),
        ('CVT-LHD-012', 'SC-LHD-011', 'CTSC-LHD-012', 'PT008', 1.00, 1.00, 250000, 'NV007', DATEADD(HOUR, -11, SYSDATETIME()), N'Thay lọc điều hòa'),
        ('CVT-LHD-013', 'SC-LHD-012', 'CTSC-LHD-013', 'PT003', 3.00, 2.50, 140000, 'NV006', DATEADD(HOUR, -9, SYSDATETIME()), N'Dùng ròng 2.50 lít'),
        ('CVT-LHD-014', 'SC-LHD-013', 'CTSC-LHD-014', 'PT009', 4.00, 4.00, 260000, 'NV006', DATEADD(HOUR, -7, SYSDATETIME()), N'Thay đủ bốn bugi'),
        ('CVT-LHD-015', 'SC-LHD-014', 'CTSC-LHD-015', 'PT011', 1.00, 1.00, 780000, 'NV008', DATEADD(HOUR, -5, SYSDATETIME()), N'Thay vè chắn bùn OEM');

    -- Phat sinh da duoc khach dong y, duoc tinh vao hoa don SC-LHD-010.
    INSERT INTO dbo.DeXuatPhatSinh
        (MaPhatSinh, MaPhieuSC, LoaiPhatSinh, MoTaHuHong, DeXuatXuLy,
         MaDichVu, MaPhuTung, SoLuong, DonGiaDuKien, ThoiGianThemPhut,
         TrangThai, NguoiBao, ThoiDiemBao, ThoiDiemXacNhan)
    VALUES
        ('PS-LHD-001', 'SC-LHD-010', 'TRONG_SUA_CHUA',
         N'Phát hiện dây curoa phụ nứt chân trong lúc kiểm tra',
         N'Thay dây curoa phụ và căn chỉnh độ căng', NULL, NULL, 1.00, 480000, 30,
         'DA_DONG_Y', 'NV006', DATEADD(HOUR, -13, SYSDATETIME()), DATEADD(HOUR, -13, SYSDATETIME()));

    -- ------------------------------------------------------------------------
    -- 5. HAI HOA DON CHO THANH TOAN
    -- ------------------------------------------------------------------------
    INSERT INTO dbo.HoaDon
        (MaHoaDon, MaPhieuSC, MaHoaDonGoc, MaKH, MaXe, LoaiHoaDon,
         TrangThai, NguoiLap, ThoiDiemLap, GhiChu)
    VALUES
        ('HD-LHD-01', 'SC-LHD-011', NULL, 'KH012', 'XE012', 'CHINH', 'CHO_THANH_TOAN', 'NV002', DATEADD(HOUR, -9, SYSDATETIME()), N'Hóa đơn mẫu chờ thanh toán tiền mặt'),
        ('HD-LHD-02', 'SC-LHD-012', NULL, 'KH002', 'XE002', 'CHINH', 'CHO_THANH_TOAN', 'NV003', DATEADD(HOUR, -7, SYSDATETIME()), N'Hóa đơn mẫu chờ thanh toán chuyển khoản');

    INSERT INTO dbo.ChiTietHoaDon
        (MaChiTietHD, MaHoaDon, LoaiDong, TenHangMuc, DonViTinh, SoLuong, DonGia)
    VALUES
        ('CTHD-LHD-001', 'HD-LHD-01', 'CONG_SUA_CHUA', N'Vệ sinh hệ thống điều hòa cabin', N'Lần', 1.00, 400000),
        ('CTHD-LHD-002', 'HD-LHD-01', 'PHU_TUNG', N'Lọc gió điều hòa than hoạt tính', N'cái', 1.00, 250000),
        ('CTHD-LHD-003', 'HD-LHD-02', 'CONG_SUA_CHUA', N'Súc rửa két nước & thay nước làm mát', N'Lần', 1.00, 300000),
        ('CTHD-LHD-004', 'HD-LHD-02', 'PHU_TUNG', N'Nước làm mát Toyota Super Long Life', N'lít', 2.50, 140000);

    -- ------------------------------------------------------------------------
    -- 6. HAI HOA DON DA THANH TOAN DE KIEM TRA "XEM HOA DON"
    -- ------------------------------------------------------------------------
    INSERT INTO dbo.HoaDon
        (MaHoaDon, MaPhieuSC, MaHoaDonGoc, MaKH, MaXe, LoaiHoaDon,
         TrangThai, NguoiLap, ThoiDiemLap, GhiChu)
    VALUES
        ('HD-LHD-03', 'SC-LHD-013', NULL, 'KH003', 'XE003', 'CHINH', 'DA_THANH_TOAN', 'NV002', DATEADD(HOUR, -5, SYSDATETIME()), N'Hóa đơn mẫu đã thanh toán tiền mặt'),
        ('HD-LHD-04', 'SC-LHD-014', NULL, 'KH004', 'XE004', 'CHINH', 'DA_THANH_TOAN', 'NV003', DATEADD(HOUR, -3, SYSDATETIME()), N'Hóa đơn mẫu đã thanh toán VietQR');

    INSERT INTO dbo.ChiTietHoaDon
        (MaChiTietHD, MaHoaDon, LoaiDong, TenHangMuc, DonViTinh, SoLuong, DonGia)
    VALUES
        ('CTHD-LHD-005', 'HD-LHD-03', 'CONG_SUA_CHUA', N'Thay bugi đánh lửa (4 máy)', N'Lần', 1.00, 200000),
        ('CTHD-LHD-006', 'HD-LHD-03', 'PHU_TUNG', N'Bugi Iridium Denso IK20TT', N'cái', 4.00, 260000),
        ('CTHD-LHD-007', 'HD-LHD-04', 'CONG_SUA_CHUA', N'Gò & sơn dặm cản trước', N'Lần', 1.00, 1200000),
        ('CTHD-LHD-008', 'HD-LHD-04', 'PHU_TUNG', N'Vè chắn bùn trước bên phụ (OEM)', N'cái', 1.00, 780000);

    INSERT INTO dbo.GiaoDichThanhToan
        (MaGiaoDich, MaHoaDon, HinhThuc, SoTienPhaiThu, SoTienKhachDua,
         TienThua, NoiDungVietQR, MaThamChieuGateway, TrangThai,
         NguoiThucHien, ThoiDiemThanhToan)
    VALUES
        ('GD-LHD-01', 'HD-LHD-03', 'TIEN_MAT', 1240000, 1300000, 60000,
         N'', N'', 'THANH_CONG', 'NV002', DATEADD(HOUR, -4, SYSDATETIME())),
        ('GD-LHD-02', 'HD-LHD-04', 'CHUYEN_KHOAN_VIETQR', 1980000, 1980000, 0,
         N'GARAGE DD HD-LHD-04 51H24680', N'VQR-LHD-04', 'THANH_CONG', 'NV003', DATEADD(HOUR, -2, SYSDATETIME()));

    COMMIT TRANSACTION;

    PRINT N'Đã bổ sung 14 hồ sơ kiểm thử màn Hóa đơn & thanh toán.';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;
    THROW;
END CATCH;

-- Ket qua nhanh sau khi chay.
SELECT
    COUNT(*) AS TongHoSoBoSung,
    SUM(CASE WHEN hd.MaHoaDon IS NULL THEN 1 ELSE 0 END) AS ChoLapHoaDon,
    SUM(CASE WHEN hd.TrangThai = 'CHO_THANH_TOAN' THEN 1 ELSE 0 END) AS ChoThanhToan,
    SUM(CASE WHEN hd.TrangThai = 'DA_THANH_TOAN' THEN 1 ELSE 0 END) AS DaThanhToan
FROM dbo.PhieuSuaChua sc
LEFT JOIN dbo.HoaDon hd
       ON hd.MaPhieuSC = sc.MaPhieuSC
      AND hd.LoaiHoaDon IN ('CHINH', 'MIEN_THU')
WHERE sc.MaPhieuSC LIKE 'SC-LHD-%';
