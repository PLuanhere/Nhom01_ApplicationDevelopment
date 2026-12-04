-- ============================================================================
-- DU LIEU KIEM THU MAN HOA DON
-- Chay SAU database/QuanLiGarage.sql va database/DuLieuMau.sql.
--
-- CANH BAO: script XOA SACH du lieu nghiep vu trong cac bang ben duoi,
-- sau do tao moi 80 ho so:
--   - 20 phieu cho lap hoa don.
--   - 20 hoa don cho thanh toan.
--   - 20 hoa don da thanh toan (10 tien mat, 10 VietQR).
--   - 20 hoa don mien thu 0 dong.
--
-- Du lieu danh muc/nen (NhanVien, KhachHang, Xe, DichVu, PhuTung...) duoc giu.
-- Toan bo thao tac nam trong mot transaction va co the chay lai nhieu lan.
-- ============================================================================

USE QuanLiGarage;

SET NOCOUNT ON;
SET XACT_ABORT ON;

IF OBJECT_ID(N'dbo.PhieuSuaChua', N'U') IS NULL
    THROW 50001, N'Chưa có schema QuanLiGarage. Hãy chạy database/QuanLiGarage.sql trước.', 1;

IF NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV001')
   OR NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV002')
   OR NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV003')
   OR NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV004')
   OR NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV005')
   OR NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV006')
   OR NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV007')
   OR NOT EXISTS (SELECT 1 FROM dbo.NhanVien WHERE MaNhanVien = 'NV008')
   OR NOT EXISTS (
       SELECT 1
       FROM dbo.Xe x
       INNER JOIN dbo.KhachHang kh ON kh.MaKH = x.MaKH
       WHERE x.HoatDong = 1 AND kh.HoatDong = 1
   )
   OR NOT EXISTS (SELECT 1 FROM dbo.DichVu WHERE MaDichVu = 'DV001')
   OR NOT EXISTS (SELECT 1 FROM dbo.PhuTung WHERE MaPhuTung = 'PT001')
BEGIN
    THROW 50002, N'Thiếu dữ liệu nền. Hãy chạy database/DuLieuMau.sql trước.', 1;
END;

BEGIN TRY
    BEGIN TRANSACTION;

    -- Xoa bang con truoc, bang cha sau de khong vi pham khoa ngoai.
    -- Cac bang nay duoc xoa sach, khong chi xoa rieng ma LHD.
    DELETE FROM dbo.BanGiaoXe;
    DELETE FROM dbo.GiaoDichThanhToan;
    DELETE FROM dbo.ChiTietHoaDon;
    DELETE FROM dbo.HoaDon;
    DELETE FROM dbo.PheDuyetNgoaiLe;
    DELETE FROM dbo.PhieuHoanVatTu;
    DELETE FROM dbo.DeXuatPhatSinh;
    DELETE FROM dbo.PhuTungSuDung;
    DELETE FROM dbo.ChiTietSuaChua;
    DELETE FROM dbo.PhieuSuaChua;
    DELETE FROM dbo.ChiTietBaoGia;
    DELETE FROM dbo.BaoGia;
    DELETE FROM dbo.ChiTietKiemTra;
    DELETE FROM dbo.BaoCaoKiemTra;
    DELETE FROM dbo.PhieuTiepNhan;

    CREATE TABLE #CapKhachXe (
        STT  INT         NOT NULL PRIMARY KEY,
        MaKH VARCHAR(20) NOT NULL,
        MaXe VARCHAR(20) NOT NULL
    );

    INSERT INTO #CapKhachXe (STT, MaKH, MaXe)
    SELECT ROW_NUMBER() OVER (ORDER BY x.MaXe), x.MaKH, x.MaXe
    FROM dbo.Xe x
    INNER JOIN dbo.KhachHang kh ON kh.MaKH = x.MaKH
    WHERE x.HoatDong = 1 AND kh.HoatDong = 1;

    DECLARE @SoCapKhachXe INT = (SELECT COUNT(*) FROM #CapKhachXe);
    DECLARE @Nhom INT = 1;
    DECLARE @STT INT;

    WHILE @Nhom <= 4
    BEGIN
        SET @STT = 1;

        WHILE @STT <= 20
        BEGIN
            DECLARE @MaNhom VARCHAR(2) =
                CASE @Nhom WHEN 1 THEN 'CL' WHEN 2 THEN 'CT' WHEN 3 THEN 'TT' ELSE 'MT' END;
            DECLARE @SoThuTu VARCHAR(2) = RIGHT('00' + CAST(@STT AS VARCHAR(2)), 2);
            DECLARE @MaKH VARCHAR(20);
            DECLARE @MaXe VARCHAR(20);
            DECLARE @TenKhachHang NVARCHAR(150);
            DECLARE @MaPhieu VARCHAR(30) = CONCAT('PTN-LHD-', @MaNhom, '-', @SoThuTu);
            DECLARE @MaBaoCao VARCHAR(30) = CONCAT('BKT-LHD-', @MaNhom, '-', @SoThuTu);
            DECLARE @MaBaoGiaGoc VARCHAR(30) = CONCAT('BG-LHD-', @MaNhom, '-', @SoThuTu);
            DECLARE @MaBaoGia VARCHAR(35) = CONCAT(@MaBaoGiaGoc, '-V1');
            DECLARE @MaPhieuSC VARCHAR(30) = CONCAT('SC-LHD-', @MaNhom, '-', @SoThuTu);
            DECLARE @MaChiTietSC VARCHAR(30) = CONCAT('CTSC-LHD-', @MaNhom, '-', @SoThuTu);
            DECLARE @MaCapVatTu VARCHAR(30) = CONCAT('CVT-LHD-', @MaNhom, '-', @SoThuTu);
            DECLARE @MaHoaDon VARCHAR(40) = CONCAT('HD-LHD-', @MaNhom, '-', @SoThuTu);
            DECLARE @MocThoiGian DATETIME2 = DATEADD(
                HOUR,
                -((@Nhom - 1) * 160 + @STT * 7),
                SYSDATETIME()
            );
            DECLARE @NguoiTiepNhan VARCHAR(20) = CASE WHEN @STT % 2 = 0 THEN 'NV002' ELSE 'NV003' END;
            DECLARE @NguoiKiemTra VARCHAR(20) = CASE WHEN @STT % 2 = 0 THEN 'NV004' ELSE 'NV005' END;
            DECLARE @Tho VARCHAR(20) = CASE @STT % 3 WHEN 0 THEN 'NV006' WHEN 1 THEN 'NV007' ELSE 'NV008' END;
            DECLARE @MaDichVu VARCHAR(20) = CASE @STT % 8
                WHEN 0 THEN 'DV012' WHEN 1 THEN 'DV001' WHEN 2 THEN 'DV010'
                WHEN 3 THEN 'DV002' WHEN 4 THEN 'DV005' WHEN 5 THEN 'DV003'
                WHEN 6 THEN 'DV004' ELSE 'DV007' END;
            DECLARE @MaPhuTung VARCHAR(20) = CASE @STT % 8
                WHEN 0 THEN 'PT012' WHEN 1 THEN 'PT001' WHEN 2 THEN 'PT009'
                WHEN 3 THEN 'PT005' WHEN 4 THEN 'PT008' WHEN 5 THEN 'PT003'
                WHEN 6 THEN 'PT006' ELSE 'PT011' END;
            DECLARE @TenCong NVARCHAR(200) = CASE @STT % 8
                WHEN 0 THEN N'Kiểm tra tổng quát gầm và thước lái'
                WHEN 1 THEN N'Thay dầu nhớt động cơ và lọc nhớt'
                WHEN 2 THEN N'Thay bugi đánh lửa'
                WHEN 3 THEN N'Bảo dưỡng cụm phanh trước'
                WHEN 4 THEN N'Bảo dưỡng hệ thống điều hòa'
                WHEN 5 THEN N'Súc rửa két nước và thay nước làm mát'
                WHEN 6 THEN N'Vệ sinh kim phun và họng ga'
                ELSE N'Gò và sơn dặm thân vỏ' END;
            DECLARE @TenPhuTung NVARCHAR(200) = CASE @STT % 8
                WHEN 0 THEN N'Dung dịch vệ sinh chuyên dụng'
                WHEN 1 THEN N'Dầu nhớt động cơ tổng hợp'
                WHEN 2 THEN N'Bugi Iridium'
                WHEN 3 THEN N'Bộ má phanh trước'
                WHEN 4 THEN N'Lọc gió điều hòa than hoạt tính'
                WHEN 5 THEN N'Nước làm mát chính hãng'
                WHEN 6 THEN N'Lọc nhớt động cơ'
                ELSE N'Phụ tùng thân vỏ OEM' END;
            DECLARE @GiaCong BIGINT = CASE WHEN @Nhom = 4 THEN 0 ELSE 180000 + @STT * 25000 END;
            DECLARE @GiaPhuTung BIGINT = CASE WHEN @Nhom = 4 THEN 0 ELSE 90000 + @STT * 18000 END;
            DECLARE @SoLuongCap DECIMAL(10,2) = CAST(1.50 + (@STT % 4) * 0.50 AS DECIMAL(10,2));
            DECLARE @SoLuongDung DECIMAL(10,2) = CAST(1.00 + (@STT % 4) * 0.50 AS DECIMAL(10,2));

            SELECT @MaKH = MaKH, @MaXe = MaXe
            FROM #CapKhachXe
            WHERE STT = (((@STT - 1) + (@Nhom - 1) * 3) % @SoCapKhachXe) + 1;

            SELECT @TenKhachHang = HoTen
            FROM dbo.KhachHang
            WHERE MaKH = @MaKH;

            INSERT INTO dbo.PhieuTiepNhan
                (MaPhieu, MaKH, MaXe, SoKm, ThoiGianNhan, TinhTrangBanDau,
                 TaiSanGuiKem, YeuCauKhachHang, LoaiTiepNhan, MaPhieuGoc,
                 NguoiTiepNhan, MaNhanVienKiemTra, TrangThaiPhanCongKT,
                 ThoiDiemDuKienKT, TrangThaiHoSo)
            VALUES
                (@MaPhieu, @MaKH, @MaXe,
                 12000 + @STT * 2350 + @Nhom * 500,
                 @MocThoiGian,
                 CASE @STT % 10
                     WHEN 0 THEN N'Đèn cảnh báo động cơ sáng ngắt quãng'
                     WHEN 1 THEN N'Xe đến kỳ bảo dưỡng định kỳ'
                     WHEN 2 THEN N'Động cơ rung nhẹ khi chạy không tải'
                     WHEN 3 THEN N'Phanh có tiếng kêu khi rà chậm'
                     WHEN 4 THEN N'Điều hòa cabin làm lạnh yếu'
                     WHEN 5 THEN N'Nước làm mát xuống dưới mức MIN'
                     WHEN 6 THEN N'Vô lăng lệch nhẹ khi chạy thẳng'
                     WHEN 7 THEN N'Có tiếng rít dây curoa khi đề nguội'
                     WHEN 8 THEN N'Nhớt máy sẫm màu và hao nhẹ'
                     ELSE N'Ngoại thất trầy xước, cần kiểm tra tổng quát' END,
                 CASE @STT % 4 WHEN 0 THEN N'Camera hành trình' WHEN 1 THEN N'1 thẻ giữ xe'
                                      WHEN 2 THEN N'Bộ sạc điện thoại' ELSE N'' END,
                 @TenCong, 'MOI', NULL, @NguoiTiepNhan, @NguoiKiemTra,
                 'DA_KIEM_TRA', DATEADD(HOUR, 1, @MocThoiGian), 'CHO_THANH_TOAN');

            INSERT INTO dbo.BaoCaoKiemTra
                (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra, ThoiDiemBatDau,
                 ThoiDiemHoanTat, KetLuanChung, TrangThai)
            VALUES
                (@MaBaoCao, @MaPhieu, @NguoiKiemTra,
                 DATEADD(MINUTE, 20, @MocThoiGian), DATEADD(HOUR, 1, @MocThoiGian),
                 CONCAT(N'Đã kiểm tra đủ hạng mục; mức ưu tiên ',
                        CASE @STT % 3 WHEN 0 THEN N'cao' WHEN 1 THEN N'trung bình' ELSE N'thấp' END),
                 'HOAN_TAT');

            INSERT INTO dbo.ChiTietKiemTra
                (MaChiTietKT, MaBaoCao, NhomKhuVuc, TenHangMuc, LaYeuCauKhach,
                 TrangThaiKiemTra, MucDo, GhiChuDeXuat)
            VALUES
                (CONCAT('CTKT-LHD-', @MaNhom, '-', @SoThuTu), @MaBaoCao,
                 CASE @STT % 4 WHEN 0 THEN N'Động cơ' WHEN 1 THEN N'Gầm - phanh'
                                      WHEN 2 THEN N'Điện - điều hòa' ELSE N'Thân vỏ' END,
                 @TenCong, CASE WHEN @STT % 5 = 0 THEN 1 ELSE 0 END,
                 CASE WHEN @STT % 3 = 0 THEN 'CAN_THAY' ELSE 'CAN_SUA' END,
                 CASE @STT % 4 WHEN 0 THEN N'Khẩn cấp' WHEN 1 THEN N'Cao'
                                      WHEN 2 THEN N'Trung bình' ELSE N'Thấp' END,
                 N'Đề nghị xử lý trong đợt sửa chữa hiện tại.');

            INSERT INTO dbo.BaoGia
                (MaBaoGia, MaBaoGiaGoc, PhienBan, MaBaoCao, MaPhieuTiepNhan,
                 NguoiLap, ThoiGianDuKienPhut, NgayLap, TrangThai,
                 ThoiDiemChot, GhiChuKhach)
            VALUES
                (@MaBaoGia, @MaBaoGiaGoc, 1, @MaBaoCao, @MaPhieu,
                 @NguoiKiemTra, 30 + (@STT % 6) * 30,
                 DATEADD(HOUR, 1, @MocThoiGian), 'DA_DUYET_TOAN_PHAN',
                 DATEADD(HOUR, 2, @MocThoiGian),
                 CASE @STT % 3 WHEN 0 THEN N'Khách duyệt trực tiếp tại quầy'
                                      WHEN 1 THEN N'Khách duyệt qua điện thoại'
                                      ELSE N'Khách xác nhận toàn bộ báo giá' END);

            INSERT INTO dbo.ChiTietBaoGia
                (MaChiTietBG, MaBaoGia, LoaiHangMuc, MaDichVu, MaPhuTung,
                 MaKyNangYeuCau, TenHangMuc, DonViTinh, SoLuong, DonGia, DaChon, GhiChu)
            VALUES
                (CONCAT('CTBG-', @MaNhom, '-', @SoThuTu, '-A'), @MaBaoGia,
                 'DICH_VU', @MaDichVu, NULL, NULL, @TenCong, N'Lần', 1, @GiaCong, 1,
                 N'Hạng mục công sửa chữa đã duyệt.'),
                (CONCAT('CTBG-', @MaNhom, '-', @SoThuTu, '-B'), @MaBaoGia,
                 'PHU_TUNG', NULL, @MaPhuTung, NULL, @TenPhuTung,
                 CASE WHEN @STT % 4 IN (1, 3) THEN N'lít' ELSE N'cái' END,
                 @SoLuongDung, @GiaPhuTung, 1, N'Vật tư đã duyệt theo báo giá.');

            INSERT INTO dbo.PhieuSuaChua
                (MaPhieuSC, MaPhieuTiepNhan, MaBaoGia, HanHoanThanh,
                 TrangThai, ThoiDiemPhatHanh, ThoiDiemHoanTat)
            VALUES
                (@MaPhieuSC, @MaPhieu, @MaBaoGia,
                 DATEADD(HOUR, 8, @MocThoiGian),
                 CASE WHEN @Nhom IN (3, 4) THEN 'DA_THANH_TOAN' ELSE 'DA_NGHIEM_THU' END,
                 DATEADD(HOUR, 2, @MocThoiGian), DATEADD(HOUR, 7, @MocThoiGian));

            INSERT INTO dbo.ChiTietSuaChua
                (MaChiTietSC, MaPhieuSC, MaDichVu, MaKyNangYeuCau, TenHangMuc,
                 DonGiaCong, ThoiGianDuKienPhut, MaThoThucHien, TrangThaiPhanCong,
                 ThoiDiemDuKienBatDau, ThoiDiemDuKienXong, TrangThaiSua,
                 KetQuaNghiemThu, LyDoChuaDat, SoLanSuaLai, LaPhatSinh)
            VALUES
                (@MaChiTietSC, @MaPhieuSC, @MaDichVu, NULL, @TenCong,
                 @GiaCong, 30 + (@STT % 6) * 15, @Tho, 'DA_GIAO',
                 DATEADD(HOUR, 3, @MocThoiGian), DATEADD(HOUR, 6, @MocThoiGian),
                 'HOAN_THANH', 'DAT', N'', CASE WHEN @STT % 7 = 0 THEN 1 ELSE 0 END, 0);

            INSERT INTO dbo.PhuTungSuDung
                (MaCapVatTu, MaPhieuSC, MaChiTietSC, MaPhuTung, SoLuongCap,
                 SoLuongThucDung, DonGia, NguoiThucHien, ThoiDiem, GhiChu)
            VALUES
                (@MaCapVatTu, @MaPhieuSC, @MaChiTietSC, @MaPhuTung,
                 @SoLuongCap, @SoLuongDung, @GiaPhuTung, @Tho,
                 DATEADD(HOUR, 5, @MocThoiGian),
                 CONCAT(N'Cấp ', @SoLuongCap, N'; dùng thực tế ', @SoLuongDung, N'.'));

            -- Moi nhom co 4 phat sinh: STT 5, 10, 15, 20.
            IF @STT % 5 = 0
            BEGIN
                INSERT INTO dbo.DeXuatPhatSinh
                    (MaPhatSinh, MaPhieuSC, LoaiPhatSinh, MoTaHuHong, DeXuatXuLy,
                     MaDichVu, MaPhuTung, SoLuong, DonGiaDuKien, ThoiGianThemPhut,
                     TrangThai, NguoiBao, ThoiDiemBao, ThoiDiemXacNhan)
                VALUES
                    (CONCAT('PS-LHD-', @MaNhom, '-', @SoThuTu), @MaPhieuSC,
                     CASE WHEN @STT % 10 = 0 THEN 'SUA_THEM_TRUOC_GIAO' ELSE 'TRONG_SUA_CHUA' END,
                     N'Phát hiện dây curoa phụ có dấu hiệu nứt chân trong lúc sửa chữa.',
                     N'Thay dây curoa phụ và căn chỉnh độ căng.', NULL, NULL, 1,
                     CASE WHEN @Nhom = 4 THEN 0 ELSE 320000 + @STT * 10000 END,
                     30, 'DA_DONG_Y', @Tho,
                     DATEADD(HOUR, 4, @MocThoiGian), DATEADD(HOUR, 5, @MocThoiGian));
            END;

            -- Nhom 1 chi co phieu sua chua, khong co hoa don.
            IF @Nhom >= 2
            BEGIN
                DECLARE @TrangThaiHoaDon VARCHAR(25) = CASE @Nhom
                    WHEN 2 THEN 'CHO_THANH_TOAN'
                    WHEN 3 THEN 'DA_THANH_TOAN'
                    ELSE 'MIEN_THU_0D' END;

                INSERT INTO dbo.HoaDon
                    (MaHoaDon, MaPhieuSC, MaHoaDonGoc, MaKH, MaXe, LoaiHoaDon,
                     TrangThai, NguoiLap, ThoiDiemLap, GhiChu)
                VALUES
                    (@MaHoaDon, @MaPhieuSC, NULL, @MaKH, @MaXe,
                     CASE WHEN @Nhom = 4 THEN 'MIEN_THU' ELSE 'CHINH' END,
                     @TrangThaiHoaDon, @NguoiTiepNhan, DATEADD(HOUR, 8, @MocThoiGian),
                     CASE @Nhom WHEN 2 THEN N'Hóa đơn chờ thu; kiểm thử tiền mặt hoặc VietQR.'
                                    WHEN 3 THEN N'Hóa đơn đã thanh toán thành công.'
                                    ELSE N'Hóa đơn bảo hành/ngoại lệ miễn thu 0 đồng.' END);

                INSERT INTO dbo.ChiTietHoaDon
                    (MaChiTietHD, MaHoaDon, LoaiDong, TenHangMuc, DonViTinh, SoLuong, DonGia)
                VALUES
                    (CONCAT('CTHD-', @MaNhom, '-', @SoThuTu, '-A'), @MaHoaDon,
                     'CONG_SUA_CHUA', @TenCong, N'Lần', 1, @GiaCong),
                    (CONCAT('CTHD-', @MaNhom, '-', @SoThuTu, '-B'), @MaHoaDon,
                     'PHU_TUNG', @TenPhuTung,
                     CASE WHEN @STT % 4 IN (1, 3) THEN N'lít' ELSE N'cái' END,
                     @SoLuongDung, @GiaPhuTung);

                IF @Nhom = 3
                BEGIN
                    DECLARE @TongTien BIGINT = CAST(ROUND(@GiaCong + @SoLuongDung * @GiaPhuTung, 0) AS BIGINT);
                    DECLARE @TienKhachDua BIGINT = CASE WHEN @STT % 2 = 0
                        THEN CAST(CEILING(@TongTien / 100000.0) * 100000 AS BIGINT)
                        ELSE @TongTien END;

                    INSERT INTO dbo.GiaoDichThanhToan
                        (MaGiaoDich, MaHoaDon, HinhThuc, SoTienPhaiThu, SoTienKhachDua,
                         TienThua, NoiDungVietQR, MaThamChieuGateway, TrangThai,
                         NguoiThucHien, ThoiDiemThanhToan)
                    VALUES
                        (CONCAT('GD-LHD-TT-', @SoThuTu), @MaHoaDon,
                         CASE WHEN @STT % 2 = 0 THEN 'TIEN_MAT' ELSE 'CHUYEN_KHOAN_VIETQR' END,
                         @TongTien, @TienKhachDua, @TienKhachDua - @TongTien,
                         CASE WHEN @STT % 2 = 0 THEN N'' ELSE CONCAT(N'GARAGE THANH TOAN ', @MaHoaDon) END,
                         CASE WHEN @STT % 2 = 0 THEN N'' ELSE CONCAT(N'VQR-LHD-', @SoThuTu) END,
                         'THANH_CONG', @NguoiTiepNhan, DATEADD(HOUR, 9, @MocThoiGian));
                END;

                IF @Nhom = 4
                BEGIN
                    INSERT INTO dbo.GiaoDichThanhToan
                        (MaGiaoDich, MaHoaDon, HinhThuc, SoTienPhaiThu, SoTienKhachDua,
                         TienThua, NoiDungVietQR, MaThamChieuGateway, TrangThai,
                         NguoiThucHien, ThoiDiemThanhToan)
                    VALUES
                        (CONCAT('GD-LHD-MT-', @SoThuTu), @MaHoaDon, 'MIEN_THU',
                         0, 0, 0, N'', N'', 'THANH_CONG', @NguoiTiepNhan,
                         DATEADD(HOUR, 9, @MocThoiGian));

                    INSERT INTO dbo.PheDuyetNgoaiLe
                        (MaPheDuyet, MaPhieuTiepNhan, MaPhieuSC, LoaiNgoaiLe, LyDo,
                         TrangThai, NguoiDeNghi, NguoiDuyet, ThoiDiemDeNghi, ThoiDiemDuyet)
                    VALUES
                        (CONCAT('PD-LHD-MT-', @SoThuTu), @MaPhieu, @MaPhieuSC,
                         'BAO_HANH_MIEN_THU',
                         CASE @STT % 3 WHEN 0 THEN N'Bảo hành hạng mục sửa chữa trước đó.'
                                            WHEN 1 THEN N'Miễn thu do xử lý lại lỗi kỹ thuật.'
                                            ELSE N'Quản lý phê duyệt hỗ trợ khách hàng.' END,
                         'DA_DUYET', @NguoiTiepNhan, 'NV001',
                         DATEADD(HOUR, 7, @MocThoiGian), DATEADD(HOUR, 8, @MocThoiGian));
                END;

                -- Moi nhom da hoan tat co 10 ho so lich su ban giao va 10 ho so cho ban giao.
                IF @Nhom IN (3, 4) AND @STT <= 10
                BEGIN
                    INSERT INTO dbo.BanGiaoXe
                        (MaBanGiao, MaPhieuSC, MaHoaDon, NguoiGiao, NguoiNhan,
                         SoDienThoaiNguoiNhan, TinhTrangLucGiao, TaiSanDaTra, ThoiDiemGiao, GhiChu)
                    VALUES
                        (CONCAT('BGX-LHD-', @MaNhom, '-', @SoThuTu), @MaPhieuSC, @MaHoaDon,
                         @NguoiTiepNhan, @TenKhachHang,
                         (SELECT SoDienThoai FROM dbo.KhachHang WHERE MaKH = @MaKH),
                         CASE @STT % 3 WHEN 0 THEN N'Xe vận hành ổn định, ngoại thất nguyên vẹn.'
                                            WHEN 1 THEN N'Đã chạy thử, các hạng mục sửa chữa hoạt động bình thường.'
                                            ELSE N'Xe sạch sẽ, không phát sinh cảnh báo sau nghiệm thu.' END,
                         CASE @STT % 4 WHEN 0 THEN N'Đã trả chìa khóa, giấy đăng kiểm và camera hành trình.'
                                            WHEN 1 THEN N'Đã trả chìa khóa và thẻ giữ xe.'
                                            WHEN 2 THEN N'Đã trả chìa khóa và bộ sạc điện thoại.'
                                            ELSE N'Đã trả chìa khóa, không có tài sản gửi kèm.' END,
                         DATEADD(HOUR, 10, @MocThoiGian),
                         CASE WHEN @Nhom = 4 THEN N'Bàn giao hồ sơ miễn thu đã được quản lý phê duyệt.'
                                                   ELSE N'Khách đã đối chiếu và nhận xe.' END);

                    UPDATE dbo.PhieuSuaChua
                    SET TrangThai = 'DA_BAN_GIAO'
                    WHERE MaPhieuSC = @MaPhieuSC;

                    UPDATE dbo.PhieuTiepNhan
                    SET TrangThaiHoSo = 'DA_BAN_GIAO'
                    WHERE MaPhieu = @MaPhieu;
                END;
            END;

            SET @STT += 1;
        END;

        SET @Nhom += 1;
    END;

    COMMIT TRANSACTION;
    PRINT N'Đã tạo 80 hồ sơ Hóa đơn, gồm 20 lịch sử bàn giao và 20 hồ sơ chờ bàn giao.';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;
    THROW;
END CATCH;

-- Moi nhom phai tra ve dung 20 ban ghi.
SELECT N'CHO_LAP_HOA_DON' AS NhomDuLieu, COUNT(*) AS SoLuong
FROM dbo.PhieuSuaChua sc
WHERE sc.MaPhieuSC LIKE 'SC-LHD-CL-%'
  AND sc.TrangThai = 'DA_NGHIEM_THU'
  AND NOT EXISTS (
      SELECT 1 FROM dbo.HoaDon hd
      WHERE hd.MaPhieuSC = sc.MaPhieuSC
        AND hd.LoaiHoaDon IN ('CHINH', 'MIEN_THU')
  )
UNION ALL
SELECT N'CHO_THANH_TOAN', COUNT(*)
FROM dbo.HoaDon
WHERE MaHoaDon LIKE 'HD-LHD-CT-%' AND TrangThai = 'CHO_THANH_TOAN'
UNION ALL
SELECT N'DA_THANH_TOAN', COUNT(*)
FROM dbo.HoaDon
WHERE MaHoaDon LIKE 'HD-LHD-TT-%' AND TrangThai = 'DA_THANH_TOAN'
UNION ALL
SELECT N'MIEN_THU_0D', COUNT(*)
FROM dbo.HoaDon
WHERE MaHoaDon LIKE 'HD-LHD-MT-%' AND TrangThai = 'MIEN_THU_0D'
UNION ALL
SELECT N'CHO_BAN_GIAO', COUNT(*)
FROM dbo.PhieuSuaChua sc
WHERE sc.TrangThai IN ('DA_NGHIEM_THU', 'DA_THANH_TOAN')
  AND sc.MaPhieuSC LIKE 'SC-LHD-%'
  AND NOT EXISTS (SELECT 1 FROM dbo.BanGiaoXe bg WHERE bg.MaPhieuSC = sc.MaPhieuSC)
  AND EXISTS (SELECT 1 FROM dbo.HoaDon hd WHERE hd.MaPhieuSC = sc.MaPhieuSC)
  AND NOT EXISTS (
      SELECT 1 FROM dbo.HoaDon hd
      WHERE hd.MaPhieuSC = sc.MaPhieuSC
        AND hd.TrangThai NOT IN ('DA_THANH_TOAN', 'MIEN_THU_0D')
  )
  AND NOT EXISTS (
      SELECT 1 FROM dbo.HoaDon hd
      WHERE hd.MaPhieuSC = sc.MaPhieuSC
        AND NOT EXISTS (
            SELECT 1 FROM dbo.GiaoDichThanhToan gd
            WHERE gd.MaHoaDon = hd.MaHoaDon
              AND gd.TrangThai = 'THANH_CONG'
        )
  )
UNION ALL
SELECT N'DA_BAN_GIAO', COUNT(*)
FROM dbo.BanGiaoXe
WHERE MaBanGiao LIKE 'BGX-LHD-%';

SELECT
    (SELECT COUNT(*) FROM dbo.PhieuTiepNhan)     AS TongPhieuTiepNhan,
    (SELECT COUNT(*) FROM dbo.PhieuSuaChua)      AS TongPhieuSuaChua,
    (SELECT COUNT(*) FROM dbo.HoaDon)            AS TongHoaDon,
    (SELECT COUNT(*) FROM dbo.GiaoDichThanhToan) AS TongGiaoDichThanhToan,
    (SELECT COUNT(*) FROM dbo.BanGiaoXe)          AS TongBanGiaoXe;