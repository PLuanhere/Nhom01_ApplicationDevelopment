-- Chon database du an (hoac database thu) trong SSMS truoc khi chay.
-- Chay sau cac migration 20261205 va 20261206. Khong DROP/DELETE chung tu hay reprice lich su.
-- VAT BIGINT = phan tram * 1000: 8.25% = 8250; 0..100000, chia het cho 10.
-- DEFAULT 0 chi bao toan legacy chua VAT; KHONG khang dinh muc thue phap ly 0%.
-- Sao luu va DUNG ung dung truoc khi chay: ALTER/WITH CHECK can khoa schema.
-- Ho tro schema repo: cot chua ton tai, DECIMAL/NUMERIC phan tram, hoac BIGINT da scale.
-- Kieu khac / CHECK VAT tuy bien / dependency schema-bound, index, computed column ngoai repo:
-- dung va ra soat thu cong, khong tu xoa dependency hay doan don vi. Loi se rollback tat ca.
-- Chay doc lap, khong boc transaction ben ngoai; SQL Server 2016 SP1+ (CREATE OR ALTER VIEW).
SET XACT_ABORT ON;
SET QUOTED_IDENTIFIER ON;

IF @@TRANCOUNT <> 0
    THROW 50001, N'Migration phải chạy độc lập, ngoài transaction của bên gọi.', 1;
IF OBJECT_ID('dbo.DichVu', 'U') IS NULL OR OBJECT_ID('dbo.PhuTung', 'U') IS NULL
    OR OBJECT_ID('dbo.ChiTietBaoGia', 'U') IS NULL OR OBJECT_ID('dbo.ChiTietHoaDon', 'U') IS NULL
    THROW 50001, N'Chưa có các bảng danh mục và chứng từ của garage. Hãy chọn đúng database.', 1;

BEGIN TRY
    BEGIN TRANSACTION;
    DECLARE @Bang TABLE (STT INT PRIMARY KEY, Ten SYSNAME, MacDinh SYSNAME, KiemTra SYSNAME);
    INSERT @Bang VALUES
        (1, N'DichVu', N'DF_DichVu_VAT', N'CK_DichVu_VAT'),
        (2, N'PhuTung', N'DF_PhuTung_VAT', N'CK_PhuTung_VAT'),
        (3, N'ChiTietBaoGia', N'DF_CTBG_VAT', N'CK_CTBG_VAT'),
        (4, N'ChiTietHoaDon', N'DF_CTHD_VAT', N'CK_CTHD_VAT');
    DECLARE @i INT = 1, @Ten SYSNAME, @MacDinh SYSNAME, @KiemTra SYSNAME,
        @DoiTuong INT, @Cot INT, @Kieu SYSNAME, @DayDu NVARCHAR(260),
        @Sql NVARCHAR(MAX), @DefaultCu SYSNAME;

    WHILE @i <= 4
    BEGIN
        SELECT @Ten = Ten, @MacDinh = MacDinh, @KiemTra = KiemTra FROM @Bang WHERE STT = @i;
        SET @DayDu = N'dbo.' + QUOTENAME(@Ten);
        SET @DoiTuong = OBJECT_ID(@DayDu, 'U');
        IF COL_LENGTH(@DayDu, 'ThueSuatVAT') IS NULL
        BEGIN
            -- Cot moi BIGINT tu dau, tat ca dong legacy co VAT=0, khong JOIN danh muc.
            SET @Sql = N'ALTER TABLE ' + @DayDu + N' ADD ThueSuatVAT BIGINT NOT NULL CONSTRAINT '
                + QUOTENAME(@MacDinh) + N' DEFAULT 0 WITH VALUES;';
            EXEC sys.sp_executesql @Sql;
        END;

        SELECT @Cot = c.column_id, @Kieu = TYPE_NAME(c.system_type_id)
        FROM sys.columns c WHERE c.object_id = @DoiTuong AND c.name = N'ThueSuatVAT';
        IF @Kieu NOT IN (N'decimal', N'numeric', N'bigint')
            THROW 50002, N'Kiểu VAT không hỗ trợ. Không tự suy đoán đơn vị dữ liệu.', 1;

        -- Khong xoa CHECK tuy bien vi co the rang buoc ca cac cot khac.
        IF EXISTS (SELECT 1 FROM sys.check_constraints cc
            WHERE cc.parent_object_id = @DoiTuong AND cc.name <> @KiemTra
              AND (cc.parent_column_id = @Cot OR EXISTS (
                SELECT 1 FROM sys.sql_expression_dependencies dep
                WHERE dep.referencing_id = cc.object_id AND dep.referenced_id = @DoiTuong
                  AND dep.referenced_minor_id = @Cot)))
            THROW 50003, N'Có CHECK VAT tùy biến; cần rà soát trước khi chuyển đổi.', 1;

        -- Validate goc TRUOC ALTER scale: khong lam tron/cat le de che du lieu sai.
        -- TABLOCKX/HOLDLOCK giu du lieu on dinh den COMMIT/ROLLBACK.
        IF @Kieu IN (N'decimal', N'numeric')
            SET @Sql = N'IF EXISTS (SELECT 1 FROM ' + @DayDu + N' WITH (TABLOCKX, HOLDLOCK)
                WHERE ThueSuatVAT IS NULL OR ThueSuatVAT < 0 OR ThueSuatVAT > 100
                   OR ThueSuatVAT <> ROUND(ThueSuatVAT, 2, 1))
                THROW 50004, N''VAT DECIMAL phải trong 0..100 và tối đa hai số lẻ.'', 1;';
        ELSE
            SET @Sql = N'IF EXISTS (SELECT 1 FROM ' + @DayDu + N' WITH (TABLOCKX, HOLDLOCK)
                WHERE ThueSuatVAT IS NULL OR ThueSuatVAT < 0 OR ThueSuatVAT > 100000
                   OR ThueSuatVAT % 10 <> 0)
                THROW 50004, N''VAT BIGINT phải trong 0..100000 và chia hết cho 10.'', 1;';
        EXEC sys.sp_executesql @Sql;

        -- BAT BUOC bo CHECK/default cu TRUOC UPDATE *1000: CHECK 0..100 se chan 8250.
        -- Default co the do SQL Server tu dat ten, nen tra metadata thay vi doan ten.
        IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id = @DoiTuong AND name = @KiemTra)
        BEGIN
            SET @Sql = N'ALTER TABLE ' + @DayDu + N' DROP CONSTRAINT ' + QUOTENAME(@KiemTra) + N';';
            EXEC sys.sp_executesql @Sql;
        END;
        SET @DefaultCu = NULL;
        SELECT @DefaultCu = dc.name FROM sys.default_constraints dc
            WHERE dc.parent_object_id = @DoiTuong AND dc.parent_column_id = @Cot;
        IF @DefaultCu IS NOT NULL
        BEGIN
            SET @Sql = N'ALTER TABLE ' + @DayDu + N' DROP CONSTRAINT ' + QUOTENAME(@DefaultCu) + N';';
            EXEC sys.sp_executesql @Sql;
        END;

        IF @Kieu IN (N'decimal', N'numeric')
        BEGIN
            -- Mo rong truoc, giu nguyen 8.25; KHONG ALTER BIGINT truc tiep (se mat .25).
            SET @Sql = N'ALTER TABLE ' + @DayDu + N' ALTER COLUMN ThueSuatVAT DECIMAL(9,2) NOT NULL;';
            EXEC sys.sp_executesql @Sql;
            SET @Sql = N'UPDATE ' + @DayDu + N' SET ThueSuatVAT = ThueSuatVAT * 1000;';
            EXEC sys.sp_executesql @Sql;
        END;
        -- BIGINT la marker don vi: chay lai KHONG nhan 1000 lan nua.
        SET @Sql = N'ALTER TABLE ' + @DayDu + N' ALTER COLUMN ThueSuatVAT BIGINT NOT NULL;
            ALTER TABLE ' + @DayDu + N' ADD CONSTRAINT ' + QUOTENAME(@MacDinh) + N' DEFAULT 0 FOR ThueSuatVAT;
            ALTER TABLE ' + @DayDu + N' WITH CHECK ADD CONSTRAINT ' + QUOTENAME(@KiemTra) + N'
                CHECK (ThueSuatVAT BETWEEN 0 AND 100000 AND ThueSuatVAT % 10 = 0);';
        EXEC sys.sp_executesql @Sql;
        SET @i += 1;
    END;

    -- Dynamic SQL bien dich sau khi cac cot da co kieu moi trong cung transaction.
    EXEC(N'CREATE OR ALTER VIEW dbo.vw_TonKhoKhaDung AS
        SELECT MaPhuTung, TenPhuTung, LoaiSanPham, HangSanXuat, DonViTinh, GiaNhap, GiaBan, ThueSuatVAT,
            SoLuongTon, SoLuongGiuCho, CAST(SoLuongTon - SoLuongGiuCho AS DECIMAL(10,2)) AS TonKhaDung,
            MucToiThieu, CASE WHEN SoLuongTon - SoLuongGiuCho <= MucToiThieu THEN 1 ELSE 0 END AS SapHetHang,
            DuongDanAnh, HoatDong FROM dbo.PhuTung');
    -- Base product DECIMAL(30,2); VAT product/division -> DECIMAL(33,7), exact .00001 dong.
    -- SUM decimal(38,0), cast BIGINT o dau ra: khong overflow trung gian neu ket qua long hop le.
    EXEC(N'CREATE OR ALTER VIEW dbo.vw_TongTienHoaDon AS
        SELECT hd.MaHoaDon, hd.MaPhieuSC, hd.MaHoaDonGoc, hd.MaKH, hd.MaXe,
            hd.LoaiHoaDon, hd.TrangThai, hd.NguoiLap, hd.ThoiDiemLap,
            CAST(ISNULL(SUM(b.TienTruocThue), 0) AS BIGINT) AS TongTienTruocThue,
            CAST(ISNULL(SUM(v.TienVAT), 0) AS BIGINT) AS TongTienVAT,
            CAST(ISNULL(SUM(b.TienTruocThue + v.TienVAT), 0) AS BIGINT) AS TongTien
        FROM dbo.HoaDon hd LEFT JOIN dbo.ChiTietHoaDon ct ON ct.MaHoaDon = hd.MaHoaDon
        CROSS APPLY (SELECT CAST(ROUND(ct.SoLuong * CAST(ct.DonGia AS DECIMAL(19,0)), 0)
            AS DECIMAL(19,0)) AS TienTruocThue) b
        CROSS APPLY (SELECT CAST(ROUND(b.TienTruocThue * CAST(ct.ThueSuatVAT AS DECIMAL(6,0))
            / CAST(100000 AS DECIMAL(6,0)), 0) AS DECIMAL(19,0)) AS TienVAT) v
        GROUP BY hd.MaHoaDon, hd.MaPhieuSC, hd.MaHoaDonGoc, hd.MaKH, hd.MaXe,
            hd.LoaiHoaDon, hd.TrangThai, hd.NguoiLap, hd.ThoiDiemLap');
    COMMIT;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    THROW;
END CATCH;
GO