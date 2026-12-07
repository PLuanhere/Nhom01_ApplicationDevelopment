-- Kiem thu tren database THU da chay migration VAT, khong dung database san xuat.
-- Khong tao/sua chung tu that. Chi dung table variable va metadata.
SET NOCOUNT ON;
SET XACT_ABORT ON;

IF COL_LENGTH('dbo.DichVu', 'ThueSuatVAT') IS NULL
    OR COL_LENGTH('dbo.PhuTung', 'ThueSuatVAT') IS NULL
    OR COL_LENGTH('dbo.ChiTietBaoGia', 'ThueSuatVAT') IS NULL
    OR COL_LENGTH('dbo.ChiTietHoaDon', 'ThueSuatVAT') IS NULL
    OR COL_LENGTH('dbo.vw_TongTienHoaDon', 'TongTienVAT') IS NULL
    THROW 50001, N'Thiếu schema VAT; chạy migration trước.', 1;

IF (SELECT COUNT(*) FROM sys.columns c
    WHERE c.object_id IN (OBJECT_ID('dbo.DichVu'), OBJECT_ID('dbo.PhuTung'),
        OBJECT_ID('dbo.ChiTietBaoGia'), OBJECT_ID('dbo.ChiTietHoaDon'))
      AND c.name = N'ThueSuatVAT' AND TYPE_NAME(c.system_type_id) = N'bigint' AND c.is_nullable = 0) <> 4
    THROW 50001, N'VAT phải là BIGINT NOT NULL trên cả bốn bảng.', 1;

IF (SELECT COUNT(*) FROM sys.check_constraints
    WHERE name IN (N'CK_DichVu_VAT', N'CK_PhuTung_VAT', N'CK_CTBG_VAT', N'CK_CTHD_VAT')
      AND is_disabled = 0 AND is_not_trusted = 0) <> 4
    THROW 50001, N'Thiếu CHECK VAT enabled/trusted.', 1;

-- Fixed point: percent*1000; khong thay doi quantity DECIMAL(10,2).
DECLARE @Dong TABLE (SoLuong DECIMAL(10,2), DonGia BIGINT, ThueSuatVAT BIGINT
    CHECK (ThueSuatVAT BETWEEN 0 AND 100000 AND ThueSuatVAT % 10 = 0),
    MongDoiTruoc BIGINT, MongDoiVAT BIGINT, MongDoiTong BIGINT);
INSERT @Dong VALUES
    (3.50, 180000, 8000, 630000, 50400, 680400),
    (1.00, 350000, 10000, 350000, 35000, 385000),
    (0.50, 1, 50000, 1, 1, 2),
    (1.00, 5, 10000, 5, 1, 6),
    (1.25, 100001, 8250, 125001, 10313, 135314),
    (1.00, 9007199254740993, 0, 9007199254740993, 0, 9007199254740993),
    (1.00, 0, 100000, 0, 0, 0),
    (1.00, 9223372036854775807, 0, 9223372036854775807, 0, 9223372036854775807),
    (0.01, 9223372036854775807, 0, 92233720368547758, 0, 92233720368547758),
    (1.00, 4611686018427387903, 100000, 4611686018427387903, 4611686018427387903, 9223372036854775806),
    (1.00, 4611686018427387903, 8250, 4611686018427387903, 380464096520259502, 4992150114947647405),
    (99999999.99, 92233720368, 0, 9223372035877662796, 0, 9223372035877662796);

IF EXISTS (
    SELECT 1 FROM @Dong d
    CROSS APPLY (SELECT CAST(ROUND(d.SoLuong * CAST(d.DonGia AS DECIMAL(19,0)), 0)
        AS DECIMAL(19,0)) AS Truoc) b
    CROSS APPLY (SELECT CAST(ROUND(b.Truoc * CAST(d.ThueSuatVAT AS DECIMAL(6,0))
        / CAST(100000 AS DECIMAL(6,0)), 0) AS DECIMAL(19,0)) AS VAT) v
    WHERE b.Truoc <> d.MongDoiTruoc OR v.VAT <> d.MongDoiVAT
       OR b.Truoc + v.VAT <> d.MongDoiTong
)
    THROW 50002, N'FAIL: Công thức SQL VAT sai với bộ ví dụ làm tròn chuẩn.', 1;

IF EXISTS (
    SELECT 1 FROM dbo.vw_TongTienHoaDon
    WHERE TongTien <> TongTienTruocThue + TongTienVAT
)
    THROW 50003, N'FAIL: Tổng tiền view không bằng trước thuế cộng VAT.', 1;

-- Tong 2 dong 5 dong, VAT 10%: moi dong tron 0.5 len 1 => VAT=2, khong phai 1.
DECLARE @TongVAT BIGINT;
SELECT @TongVAT = CAST(SUM(CAST(ROUND(CAST(5 AS DECIMAL(19,0)) * CAST(10000 AS DECIMAL(6,0))
    / CAST(100000 AS DECIMAL(6,0)), 0) AS DECIMAL(19,0))) AS BIGINT)
FROM (VALUES (1), (2)) d(STT);
IF @TongVAT <> 2 THROW 50005, N'FAIL: Không làm tròn VAT từng dòng.', 1;

-- Ket qua long khong hop le phai bao overflow 8115, khong silent wrap/cap/NULL.
-- Dynamic SQL giu phep cast o runtime de TRY/CATCH bat ca bien dich hang so.
BEGIN TRY
    EXEC(N'DECLARE @Tong BIGINT = CAST(CAST(4611686018427387904 AS DECIMAL(19,0))
        + CAST(4611686018427387904 AS DECIMAL(19,0)) AS BIGINT);');
    THROW 50006, N'FAIL: Tổng vượt long không báo lỗi.', 1;
END TRY
BEGIN CATCH
    IF ERROR_NUMBER() <> 8115 THROW;
END CATCH;

PRINT N'PASS: Metadata VAT, 12 ca làm tròn/biên long, tổng từng dòng và overflow. Chưa test migration hai lần/rollback hoặc JDBC/UI.';
GO