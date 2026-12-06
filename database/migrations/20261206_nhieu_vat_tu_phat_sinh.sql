-- Chọn database dự án hoặc database thử trong SSMS trước khi chạy.
-- Yêu cầu đã chạy migration 20261205_bao_gia_phat_sinh.sql.
-- Chỉ bổ sung bảng và sao chép giá tách đã có; không xóa hoặc định giá lại chứng từ.
SET XACT_ABORT ON;
IF OBJECT_ID('dbo.DeXuatPhatSinh', 'U') IS NULL
    OR COL_LENGTH('dbo.DeXuatPhatSinh', 'DonGiaVatTuDuKien') IS NULL
    OR COL_LENGTH('dbo.ChiTietSuaChua', 'MaPhatSinh') IS NULL
    THROW 50001, N'Chưa có cấu trúc báo giá phát sinh. Chạy migration ngày 05/12/2026 trước.', 1;

BEGIN TRY
    BEGIN TRANSACTION;
    IF OBJECT_ID('dbo.ChiTietVatTuPhatSinh', 'U') IS NULL
    BEGIN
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
    END;

    -- Bản được duyệt trước khi có giá tách vẫn tính theo giá gộp cũ, không suy diễn.
    -- Bản mới lưu sẽ xóa liên kết vật tư đơn ở bảng cha, nên chạy lại không khôi phục dòng đã bỏ.
    INSERT dbo.ChiTietVatTuPhatSinh (MaPhatSinh, MaPhuTung, SoLuong, DonGia)
    SELECT ps.MaPhatSinh, ps.MaPhuTung, ps.SoLuong, ps.DonGiaVatTuDuKien
    FROM dbo.DeXuatPhatSinh ps
    WHERE ps.LoaiPhatSinh = 'TRONG_SUA_CHUA' AND ps.MaPhuTung IS NOT NULL
      AND (ps.TrangThai IN ('CHO_KHACH_DUYET', 'TU_CHOI')
           OR EXISTS (SELECT 1 FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhatSinh = ps.MaPhatSinh))
      AND NOT EXISTS (SELECT 1 FROM dbo.ChiTietVatTuPhatSinh vt
                      WHERE vt.MaPhatSinh = ps.MaPhatSinh AND vt.MaPhuTung = ps.MaPhuTung);
    COMMIT;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
    THROW;
END CATCH;
GO
