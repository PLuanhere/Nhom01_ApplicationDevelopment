-- Chạy trên QuanLiGarage hiện có; không xóa hoặc tự định giá lại dữ liệu cũ.
USE QuanLiGarage;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF COL_LENGTH('dbo.DeXuatPhatSinh', 'GiaCongDuKien') IS NULL
    ALTER TABLE dbo.DeXuatPhatSinh ADD GiaCongDuKien BIGINT NOT NULL CONSTRAINT DF_PS_GiaCong DEFAULT 0 WITH VALUES;
IF COL_LENGTH('dbo.DeXuatPhatSinh', 'DonGiaVatTuDuKien') IS NULL
    ALTER TABLE dbo.DeXuatPhatSinh ADD DonGiaVatTuDuKien BIGINT NOT NULL CONSTRAINT DF_PS_GiaVatTu DEFAULT 0 WITH VALUES;
IF COL_LENGTH('dbo.ChiTietSuaChua', 'MaPhatSinh') IS NULL
    ALTER TABLE dbo.ChiTietSuaChua ADD MaPhatSinh VARCHAR(30) NULL;
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name='CK_PS_GiaTach')
    EXEC(N'ALTER TABLE dbo.DeXuatPhatSinh ADD CONSTRAINT CK_PS_GiaTach CHECK (GiaCongDuKien >= 0 AND DonGiaVatTuDuKien >= 0)');
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='FK_CTSC_PhatSinh')
    EXEC(N'ALTER TABLE dbo.ChiTietSuaChua ADD CONSTRAINT FK_CTSC_PhatSinh FOREIGN KEY (MaPhatSinh) REFERENCES dbo.DeXuatPhatSinh(MaPhatSinh)');
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.ChiTietSuaChua') AND name='UX_CTSC_PhatSinh')
    EXEC(N'CREATE UNIQUE INDEX UX_CTSC_PhatSinh ON dbo.ChiTietSuaChua(MaPhatSinh) WHERE MaPhatSinh IS NOT NULL');
COMMIT;
GO
