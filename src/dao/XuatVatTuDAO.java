package dao;

import connectDB.ConnectDB;
import entity.TinhTienVAT;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import utils.SinhMaUtil;

// Xuất phần vật tư còn lại đã được khách duyệt cho một hạng mục sửa chữa.
class XuatVatTuDAO {
    private static final String SQL_CHO_CAP = """
            WITH DaCap AS (
                SELECT MaPhieuSC, MaChiTietSC, MaPhuTung, DonGia, SUM(SoLuongCap) AS SoLuong
                FROM dbo.PhuTungSuDung GROUP BY MaPhieuSC, MaChiTietSC, MaPhuTung, DonGia
            )
            SELECT sc.MaPhieuSC, p.MaPhuTung, p.TenPhuTung, d.DonGia,
                   CAST(SUM(d.SoLuong) AS decimal(18,2)) - COALESCE(CAST(dc.SoLuong AS decimal(18,2)), 0) AS SoLuongCon
            FROM dbo.PhieuSuaChua sc
            JOIN dbo.ChiTietSuaChua c ON c.MaPhieuSC = sc.MaPhieuSC
            JOIN dbo.BaoGia bg ON bg.MaBaoGia = sc.MaBaoGia
            JOIN dbo.ChiTietBaoGia d ON d.MaBaoGia = bg.MaBaoGia AND d.MaDichVu = c.MaDichVu
            JOIN dbo.PhuTung p ON p.MaPhuTung = d.MaPhuTung
            JOIN dbo.PhieuTiepNhan tn ON tn.MaPhieu = sc.MaPhieuTiepNhan
            LEFT JOIN DaCap dc ON dc.MaPhieuSC = sc.MaPhieuSC AND dc.MaChiTietSC = c.MaChiTietSC
                              AND dc.MaPhuTung = d.MaPhuTung AND dc.DonGia = d.DonGia
            WHERE bg.TrangThai IN ('DA_DUYET_TOAN_PHAN', 'DA_DUYET_MOT_PHAN')
              AND tn.TrangThaiHoSo = 'DANG_SUA_CHUA'
              AND sc.TrangThai IN ('DANG_SUA', 'CAN_SUA_LAI')
              AND c.TrangThaiSua = 'DANG_SUA' AND c.TrangThaiPhanCong = 'DA_GIAO' AND c.LaPhatSinh = 0
              AND c.MaThoThucHien = ? AND c.MaChiTietSC = ?
              AND d.DaChon = 1 AND d.LoaiHangMuc = 'PHU_TUNG'
            GROUP BY sc.MaPhieuSC, p.MaPhuTung, p.TenPhuTung, d.DonGia, dc.SoLuong
            HAVING SUM(d.SoLuong) > COALESCE(dc.SoLuong, 0)
            UNION ALL
            SELECT sc.MaPhieuSC,p.MaPhuTung,p.TenPhuTung,vt.DonGia,
                   vt.SoLuong-COALESCE(dc.SoLuong,0) AS SoLuongCon
            FROM dbo.ChiTietSuaChua c
            JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC=c.MaPhieuSC
            JOIN dbo.PhieuTiepNhan tn ON tn.MaPhieu=sc.MaPhieuTiepNhan
            JOIN dbo.DeXuatPhatSinh ps ON ps.MaPhatSinh=c.MaPhatSinh AND ps.MaPhieuSC=sc.MaPhieuSC
            JOIN dbo.ChiTietVatTuPhatSinh vt ON vt.MaPhatSinh=ps.MaPhatSinh
            JOIN dbo.PhuTung p ON p.MaPhuTung=vt.MaPhuTung
            LEFT JOIN DaCap dc ON dc.MaPhieuSC=sc.MaPhieuSC AND dc.MaChiTietSC=c.MaChiTietSC
                AND dc.MaPhuTung=vt.MaPhuTung AND dc.DonGia=vt.DonGia
            WHERE ps.LoaiPhatSinh='TRONG_SUA_CHUA' AND ps.TrangThai='DA_DONG_Y'
                AND c.LaPhatSinh=1 AND tn.TrangThaiHoSo='DANG_SUA_CHUA'
                AND sc.TrangThai IN ('DANG_SUA','CAN_SUA_LAI')
                AND c.TrangThaiSua='DANG_SUA' AND c.TrangThaiPhanCong='DA_GIAO'
                AND c.MaThoThucHien=? AND c.MaChiTietSC=? AND vt.SoLuong>COALESCE(dc.SoLuong,0)
            ORDER BY MaPhuTung, DonGia
            """;

    // Cấp phần còn lại trong giao dịch bắt đầu sửa hoặc khi mở lại việc đang sửa từ bản cũ.
    void capTheoPhieu(Connection ketNoi, String maChiTiet, String maTho) throws SQLException {
        for (VatTuChoCap dong : docChoXuat(ketNoi, maChiTiet, maTho)) {
            ghiCapVatTu(ketNoi, dong, maChiTiet, maTho);
        }
    }

    // Đối chiếu theo bản giá đã chốt, đúng dịch vụ, hạng mục và thợ được giao.
    private List<VatTuChoCap> docChoXuat(Connection ketNoi, String maChiTiet, String maTho) throws SQLException {
        List<VatTuChoCap> danhSach = new ArrayList<>();
        try (PreparedStatement lenh = ketNoi.prepareStatement(SQL_CHO_CAP)) {
            lenh.setString(1, maTho);
            lenh.setString(2, maChiTiet);
            lenh.setString(3, maTho);
            lenh.setString(4, maChiTiet);
            try (ResultSet dong = lenh.executeQuery()) {
                while (dong.next()) {
                    danhSach.add(new VatTuChoCap(dong.getString("MaPhieuSC"), dong.getString("MaPhuTung"),
                            dong.getNString("TenPhuTung"), dong.getLong("DonGia"),
                            TinhTienVAT.soLuongPhanTram(dong.getDouble("SoLuongCon"))));
                }
            }
        }
        return danhSach;
    }

    // Trừ tồn và giữ chỗ, lưu chứng từ cấp và ghi biến động kho.
    private void ghiCapVatTu(Connection ketNoi, VatTuChoCap dong, String maChiTiet, String nguoiLay)
            throws SQLException {
        String sql = """
                UPDATE dbo.PhuTung
                SET SoLuongTon = SoLuongTon - CAST(? AS DECIMAL(18,2)) / 100,
                    SoLuongGiuCho = SoLuongGiuCho - CAST(? AS DECIMAL(18,2)) / 100
                OUTPUT deleted.SoLuongTon, inserted.SoLuongTon
                WHERE MaPhuTung = ? AND SoLuongTon >= CAST(? AS DECIMAL(18,2)) / 100
                    AND SoLuongGiuCho >= CAST(? AS DECIMAL(18,2)) / 100
                """;
        double tonTruoc;
        double tonSau;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setLong(1, dong.soLuongPhanTram());
            lenh.setLong(2, dong.soLuongPhanTram());
            lenh.setString(3, dong.maPhuTung());
            lenh.setLong(4, dong.soLuongPhanTram());
            lenh.setLong(5, dong.soLuongPhanTram());
            try (ResultSet ton = lenh.executeQuery()) {
                if (!ton.next()) {
                    throw new SQLException("Tồn hoặc lượng giữ chỗ không đủ cho " + dong.tenPhuTung() + ".");
                }
                tonTruoc = ton.getDouble(1);
                tonSau = ton.getDouble(2);
            }
        }
        String maCap = SinhMaUtil.sinhMaMoi(ketNoi, "PhuTungSuDung", "MaCapVatTu", "CVT-", 4);
        try (PreparedStatement lenh = ketNoi.prepareStatement("""
                INSERT dbo.PhuTungSuDung (MaCapVatTu, MaPhieuSC, MaChiTietSC, MaPhuTung, SoLuongCap,
                    SoLuongThucDung, DonGia, NguoiThucHien)
                    VALUES (?, ?, ?, ?, CAST(? AS DECIMAL(18,2)) / 100, 0, ?, ?)
                """)) {
            lenh.setString(1, maCap);
            lenh.setString(2, dong.maPhieu());
            lenh.setString(3, maChiTiet);
            lenh.setString(4, dong.maPhuTung());
            lenh.setLong(5, dong.soLuongPhanTram());
            lenh.setLong(6, dong.donGia());
            lenh.setString(7, nguoiLay);
            lenh.executeUpdate();
        }
        String maBienDong = SinhMaUtil.sinhMaMoi(ketNoi, "BienDongKho", "MaBienDong", "BDK-", 4);
        try (PreparedStatement lenh = ketNoi.prepareStatement("""
                INSERT dbo.BienDongKho (MaBienDong, MaPhuTung, LoaiBienDong, SoLuongThayDoi, TonTruoc,
                    TonSau, MaChungTu, NguoiThucHien, LyDo)
                    VALUES (?, ?, 'CAP_SUA_CHUA', CAST(? AS DECIMAL(18,2)) / 100, ?, ?, ?, ?, ?)
                """)) {
            lenh.setString(1, maBienDong);
            lenh.setString(2, dong.maPhuTung());
            lenh.setLong(3, -dong.soLuongPhanTram());
            lenh.setDouble(4, tonTruoc);
            lenh.setDouble(5, tonSau);
            lenh.setString(6, maCap);
            lenh.setString(7, nguoiLay);
            lenh.setNString(8, "Cấp theo báo giá cho " + dong.maPhieu() + " · " + maChiTiet);
            lenh.executeUpdate();
        }
    }
    // Thông tin phần vật tư chưa cấp theo giá đã duyệt.
    private record VatTuChoCap(String maPhieu, String maPhuTung, String tenPhuTung, long donGia, long soLuongPhanTram) {
    }
}
