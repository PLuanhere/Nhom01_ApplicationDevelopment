package dao;

import connectDB.ConnectDB;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Dữ liệu điều kiện phục vụ màn bàn giao xe. */
public class BanGiaoXeDAO {
    public static final int SO_DONG_MOI_TRANG = 10;

    public record HoSoBanGiao(String maPhieuSC, String maPhieuTiepNhan, String tenKhachHang,
            String soDienThoai, String bienSo, String tenXe, int tongHoaDon,
            int hoaDonChuaHoanTat, boolean daBanGiao, boolean duDieuKien) {
    }

    public record TrangBanGiao(int trang, int tongBanGhi, List<HoSoBanGiao> danhSach) {
    }

    public TrangBanGiao layTrangChoBanGiao(String tuKhoa, boolean chiDuDieuKien, int trang) throws SQLException {
        String mauTim = "%" + (tuKhoa == null ? "" : tuKhoa.trim()) + "%";
        String nguon = """
                WITH HoSo AS (
                    SELECT sc.MaPhieuSC, p.MaPhieu, k.HoTen, k.SoDienThoai, x.BienSo, x.HangXe, x.Model,
                           COUNT(hd.MaHoaDon) AS TongHoaDon,
                           SUM(CASE WHEN hd.TrangThai NOT IN ('DA_THANH_TOAN', 'MIEN_THU_0D') THEN 1 ELSE 0 END) AS ChuaHoanTat,
                           CASE WHEN bg.MaBanGiao IS NULL THEN 0 ELSE 1 END AS DaBanGiao
                    FROM dbo.PhieuSuaChua sc
                    JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = sc.MaPhieuTiepNhan
                    JOIN dbo.KhachHang k ON k.MaKH = p.MaKH JOIN dbo.Xe x ON x.MaXe = p.MaXe
                    LEFT JOIN dbo.HoaDon hd ON hd.MaPhieuSC = sc.MaPhieuSC
                    LEFT JOIN dbo.BanGiaoXe bg ON bg.MaPhieuSC = sc.MaPhieuSC
                    WHERE sc.TrangThai IN ('DA_NGHIEM_THU', 'DA_THANH_TOAN')
                      AND (sc.MaPhieuSC LIKE ? OR p.MaPhieu LIKE ? OR k.HoTen LIKE ? OR x.BienSo LIKE ?)
                    GROUP BY sc.MaPhieuSC, p.MaPhieu, k.HoTen, k.SoDienThoai, x.BienSo, x.HangXe, x.Model, bg.MaBanGiao
                ), PhanLoai AS (
                    SELECT *, CASE WHEN TongHoaDon > 0 AND ChuaHoanTat = 0 AND DaBanGiao = 0 THEN 1 ELSE 0 END AS DuDieuKien
                    FROM HoSo
                )
                """;
        String dieuKien = chiDuDieuKien ? " WHERE DuDieuKien = 1 " : "";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongBanGhi;
            try (PreparedStatement ps = conn.prepareStatement(nguon + "SELECT COUNT(*) FROM PhanLoai" + dieuKien)) {
                ganMauTim(ps, mauTim);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    tongBanGhi = rs.getInt(1);
                }
            }
            int tongTrang = Math.max(1, (tongBanGhi + SO_DONG_MOI_TRANG - 1) / SO_DONG_MOI_TRANG);
            int trangHopLe = Math.max(1, Math.min(trang, tongTrang));
            String sql = nguon + "SELECT * FROM PhanLoai" + dieuKien
                    + " ORDER BY DuDieuKien DESC, MaPhieuSC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            List<HoSoBanGiao> danhSach = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ganMauTim(ps, mauTim);
                ps.setInt(5, (trangHopLe - 1) * SO_DONG_MOI_TRANG);
                ps.setInt(6, SO_DONG_MOI_TRANG);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        danhSach.add(new HoSoBanGiao(rs.getString("MaPhieuSC"), rs.getString("MaPhieu"),
                                rs.getString("HoTen"), rs.getString("SoDienThoai"), rs.getString("BienSo"),
                                (rs.getString("HangXe") + " " + rs.getString("Model")).trim(),
                                rs.getInt("TongHoaDon"), rs.getInt("ChuaHoanTat"),
                                rs.getBoolean("DaBanGiao"), rs.getBoolean("DuDieuKien")));
                    }
                }
            }
            return new TrangBanGiao(trangHopLe, tongBanGhi, List.copyOf(danhSach));
        }
    }

    private void ganMauTim(PreparedStatement ps, String mauTim) throws SQLException {
        for (int i = 1; i <= 4; i++) {
            ps.setNString(i, mauTim);
        }
    }
}