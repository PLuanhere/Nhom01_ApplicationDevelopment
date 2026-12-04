package dao;

import connectDB.ConnectDB;
import entity.HoSoNgoaiLeQuayLai;
import entity.HoSoXeTrongXuong;
import entity.PhuTung;
import entity.TongQuanXuong;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** DAO tổng hợp số liệu KPI, cảnh báo khẩn và doanh thu tiền mặt cho màn Tổng quan xưởng (04.1). */
public class TongQuanXuongDAO {

    private final XeTrongXuongDAO xeTrongXuongDAO = new XeTrongXuongDAO();
    private final PheDuyetNgoaiLeDAO pheDuyetNgoaiLeDAO = new PheDuyetNgoaiLeDAO();

    /** Tải toàn bộ số liệu tổng quan xưởng trên cùng một kết nối đọc ngắn hạn. */
    public TongQuanXuong taiTongQuanXuong() throws SQLException {
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int soXeTrongXuong = 0;
            int soXeTreHen = 0;
            int soChoKiemTraHangCho = 0;
            int soDangKiemTraChoDuyet = 0;
            int soDangSuaChoVatTu = 0;
            int soChoThuTienBanGiao = 0;

            String sqlXe = "SELECT "
                    + "COUNT(*) AS TongXe, "
                    + "ISNULL(SUM(CASE WHEN COALESCE(psc.HanHoanThanh, ptn.ThoiDiemDuKienKT) IS NOT NULL "
                    + " AND COALESCE(psc.HanHoanThanh, ptn.ThoiDiemDuKienKT) < SYSDATETIME() THEN 1 ELSE 0 END), 0) AS XeTre, "
                    + "ISNULL(SUM(CASE WHEN ptn.TrangThaiHoSo = 'CHO_KIEM_TRA' THEN 1 ELSE 0 END), 0) AS ChoKT, "
                    + "ISNULL(SUM(CASE WHEN ptn.TrangThaiHoSo IN ('DANG_KIEM_TRA', 'CHO_BAO_GIA', 'CHO_DUYET_GIA') THEN 1 ELSE 0 END), 0) AS DangKT, "
                    + "ISNULL(SUM(CASE WHEN ptn.TrangThaiHoSo = 'DANG_SUA_CHUA' THEN 1 ELSE 0 END), 0) AS DangSua, "
                    + "ISNULL(SUM(CASE WHEN ptn.TrangThaiHoSo IN ('CHO_NGHIEM_THU', 'CHO_THANH_TOAN') THEN 1 ELSE 0 END), 0) AS ChoGiao "
                    + "FROM dbo.PhieuTiepNhan ptn "
                    + "OUTER APPLY (SELECT TOP 1 HanHoanThanh FROM dbo.PhieuSuaChua s "
                    + " WHERE s.MaPhieuTiepNhan = ptn.MaPhieu ORDER BY s.ThoiDiemPhatHanh DESC) psc "
                    + "WHERE ptn.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY')";
            try (PreparedStatement ps = conn.prepareStatement(sqlXe);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    soXeTrongXuong = rs.getInt("TongXe");
                    soXeTreHen = rs.getInt("XeTre");
                    soChoKiemTraHangCho = rs.getInt("ChoKT");
                    soDangKiemTraChoDuyet = rs.getInt("DangKT");
                    soDangSuaChoVatTu = rs.getInt("DangSua");
                    soChoThuTienBanGiao = rs.getInt("ChoGiao");
                }
            }

            // Thống nhất mốc 30 ngày theo ngày hiện tại cho cả xe quay lại và thu tiền mặt (chỉ tiền mặt).
            LocalDate homNay = LocalDate.now();
            Timestamp dauHomNay = Timestamp.valueOf(homNay.atStartOfDay());
            Timestamp dauNgayMai = Timestamp.valueOf(homNay.plusDays(1).atStartOfDay());
            Timestamp dau30Ngay = Timestamp.valueOf(homNay.minusDays(29).atStartOfDay());

            int soXeQuayLai30Ngay = 0;
            int soNgoaiLeChoDuyet = 0;
            String sqlQuayLai = "SELECT "
                    + "(SELECT COUNT(*) FROM dbo.PhieuTiepNhan "
                    + " WHERE LoaiTiepNhan = 'QUAY_LAI' AND ThoiGianNhan >= ? AND ThoiGianNhan < ?) AS QuayLai30, "
                    + "(SELECT COUNT(*) FROM dbo.PhieuTiepNhan ptn "
                    + " LEFT JOIN dbo.PheDuyetNgoaiLe pd ON pd.MaPhieuTiepNhan = ptn.MaPhieu "
                    + " WHERE pd.TrangThai = 'CHO_DUYET' "
                    + " OR (pd.MaPheDuyet IS NULL AND ptn.LoaiTiepNhan = 'QUAY_LAI' "
                    + "  AND ptn.TrangThaiHoSo NOT IN ('DA_HUY', 'DA_BAN_GIAO'))) AS ChoDuyet";
            try (PreparedStatement ps = conn.prepareStatement(sqlQuayLai)) {
                ps.setTimestamp(1, dau30Ngay);
                ps.setTimestamp(2, dauNgayMai);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        soXeQuayLai30Ngay = rs.getInt("QuayLai30");
                        soNgoaiLeChoDuyet = rs.getInt("ChoDuyet");
                    }
                }
            }

            long thuTienMatHomNay = 0;
            long thuTienMat30Ngay = 0;
            String sqlDoanhThu = "SELECT "
                    + "ISNULL(SUM(CASE WHEN ThoiDiemThanhToan >= ? AND ThoiDiemThanhToan < ? THEN SoTienPhaiThu ELSE 0 END), 0) AS HomNay, "
                    + "ISNULL(SUM(CASE WHEN ThoiDiemThanhToan >= ? AND ThoiDiemThanhToan < ? THEN SoTienPhaiThu ELSE 0 END), 0) AS BaMuoiNgay "
                    + "FROM dbo.GiaoDichThanhToan "
                    + "WHERE TrangThai = 'THANH_CONG' AND HinhThuc = 'TIEN_MAT'";
            try (PreparedStatement ps = conn.prepareStatement(sqlDoanhThu)) {
                ps.setTimestamp(1, dauHomNay);
                ps.setTimestamp(2, dauNgayMai);
                ps.setTimestamp(3, dau30Ngay);
                ps.setTimestamp(4, dauNgayMai);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        thuTienMatHomNay = rs.getLong("HomNay");
                        thuTienMat30Ngay = rs.getLong("BaMuoiNgay");
                    }
                }
            }

            int soNhanVienDangLam = 0;
            int tongNhanVien = 0;
            String sqlNV = "SELECT COUNT(*) AS Tong, "
                    + "ISNULL(SUM(CASE WHEN nv.TrangThai = 'DANG_LAM' AND ISNULL(tk.HoatDong, 0) = 1 THEN 1 ELSE 0 END), 0) AS DangLam "
                    + "FROM dbo.NhanVien nv LEFT JOIN dbo.TaiKhoan tk ON tk.MaNhanVien = nv.MaNhanVien";
            try (PreparedStatement ps = conn.prepareStatement(sqlNV);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    tongNhanVien = rs.getInt("Tong");
                    soNhanVienDangLam = rs.getInt("DangLam");
                }
            }

            List<HoSoXeTrongXuong> dsTreHen = xeTrongXuongDAO.layTopXeTreHen(conn, 3);
            List<PhuTung> dsSapHet = layTopVatTuSapHet(conn, 3);
            List<HoSoNgoaiLeQuayLai> dsChoDuyet = pheDuyetNgoaiLeDAO.layTopChoDuyet(conn, 3);

            return new TongQuanXuong(
                    soXeTrongXuong, soXeTreHen, soXeQuayLai30Ngay, soNgoaiLeChoDuyet,
                    thuTienMatHomNay, thuTienMat30Ngay,
                    soChoKiemTraHangCho, soDangKiemTraChoDuyet, soDangSuaChoVatTu, soChoThuTienBanGiao,
                    soNhanVienDangLam, tongNhanVien,
                    dsTreHen, dsSapHet, dsChoDuyet
            );
        }
    }

    private List<PhuTung> layTopVatTuSapHet(Connection conn, int gioiHan) throws SQLException {
        List<PhuTung> ds = new ArrayList<>();
        String sql = "SELECT TOP (?) MaPhuTung, TenPhuTung, LoaiSanPham, HangSanXuat, DonViTinh, "
                + "GiaNhap, GiaBan, SoLuongTon, SoLuongGiuCho, MucToiThieu, DuongDanAnh, HoatDong "
                + "FROM dbo.vw_TonKhoKhaDung "
                + "WHERE HoatDong = 1 AND SapHetHang = 1 "
                + "ORDER BY TonKhaDung ASC, MaPhuTung ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, gioiHan));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(new PhuTung(
                            rs.getString("MaPhuTung"),
                            rs.getString("TenPhuTung"),
                            rs.getString("LoaiSanPham"),
                            rs.getString("HangSanXuat"),
                            rs.getString("DonViTinh"),
                            rs.getLong("GiaNhap"),
                            rs.getLong("GiaBan"),
                            rs.getDouble("SoLuongTon"),
                            rs.getDouble("SoLuongGiuCho"),
                            rs.getDouble("MucToiThieu"),
                            rs.getString("DuongDanAnh"),
                            rs.getBoolean("HoatDong")
                    ));
                }
            }
        }
        return ds;
    }
}
