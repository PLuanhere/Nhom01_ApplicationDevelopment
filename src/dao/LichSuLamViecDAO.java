package dao;

import connectDB.ConnectDB;
import entity.ChiTietSuaChua;
import entity.LichSuHangMuc;
import entity.LichSuHangMuc.VatTuThucDung;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.PhuTung;
import entity.Xe;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import session.SessionNguoiDung;

// Đếm và phân trang lịch sử của đúng thợ đang đăng nhập trên SQL Server.
public class LichSuLamViecDAO {

    private static final String SQL_NGUON = """
            WITH LichSu AS (
                SELECT c.MaChiTietSC, c.TenHangMuc, c.KetQuaNghiemThu, c.SoLanSuaLai, s.MaPhieuSC,
                       t.MaPhieu, x.MaXe, x.BienSo, x.HangXe, x.Model,
                       COALESCE(gh.ThoiDiem, s.ThoiDiemHoanTat, s.ThoiDiemPhatHanh) AS ThoiDiem,
                       CASE WHEN gh.ThoiDiem IS NULL AND COALESCE(s.ThoiDiemHoanTat, s.ThoiDiemPhatHanh) IS NOT NULL THEN 1 ELSE 0 END AS TheoPhieu
                FROM dbo.ChiTietSuaChua c
                JOIN dbo.PhieuSuaChua s ON s.MaPhieuSC = c.MaPhieuSC
                JOIN dbo.PhieuTiepNhan t ON t.MaPhieu = s.MaPhieuTiepNhan
                JOIN dbo.Xe x ON x.MaXe = t.MaXe
                OUTER APPLY (
                    SELECT MAX(tb.ThoiDiemTao) AS ThoiDiem
                    FROM dbo.ThongBao tb
                    WHERE tb.NguoiNhan = c.MaThoThucHien AND tb.MaLienKet = c.MaChiTietSC AND tb.Loai = 'SUA_CHUA'
                      AND tb.TieuDe = N'Kết quả thực hiện hạng mục'
                ) gh
                WHERE c.MaThoThucHien = ? AND c.TrangThaiSua IN ('HOAN_THANH', 'CAN_SUA_LAI')
            )
            """;
    private static final String DIEU_KIEN = """
            FROM LichSu
            WHERE (? = '' OR KetQuaNghiemThu = ?)
              AND (NULLIF(?, N'') IS NULL OR CHARINDEX(?, BienSo) > 0 OR CHARINDEX(?, MaPhieu) > 0
                   OR CHARINDEX(?, MaPhieuSC) > 0 OR CHARINDEX(?, MaChiTietSC) > 0 OR CHARINDEX(?, TenHangMuc) > 0)
              AND (CAST(? AS DATETIME2) IS NULL OR ThoiDiem >= ?)
            """;

    // Kết quả của một lần đọc gồm trang đã hiệu chỉnh và tổng dòng sau lọc.
    public record TrangLichSu(List<LichSuHangMuc> danhSach, int trang, int tongDong) { }

    // Đọc số dòng, trang yêu cầu rồi gộp vật tư cho đúng các dòng trên trang.
    public TrangLichSu taiLichSu(String tuKhoa, String ketQua, LocalDate tuNgay, int trang, int gioiHan)
            throws SQLException {
        if (!SessionNguoiDung.daDangNhap() || !"NHAN_VIEN_SUA_CHUA".equals(SessionNguoiDung.getVaiTro())) {
            throw new SQLException("Chỉ nhân viên sửa chữa được xem lịch sử công việc của mình.");
        }
        String maTho = SessionNguoiDung.getMaNhanVien();
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tong = demDong(ketNoi, maTho, tuKhoa, ketQua, tuNgay);
            int trangCuoi = Math.max(1, (tong + gioiHan - 1) / gioiHan);
            int trangHienTai = Math.max(1, Math.min(trang, trangCuoi));
            Map<String, LichSuHangMuc> danhSach = docTrang(ketNoi, maTho, tuKhoa, ketQua, tuNgay, trangHienTai, gioiHan);
            docVatTu(ketNoi, danhSach);
            return new TrangLichSu(List.copyOf(danhSach.values()), trangHienTai, tong);
        }
    }

    // Dùng chung điều kiện với truy vấn dữ liệu để phân trang theo kết quả lọc.
    private int demDong(Connection ketNoi, String maTho, String tuKhoa, String ketQua, LocalDate tuNgay)
            throws SQLException {
        try (PreparedStatement lenh = ketNoi.prepareStatement(SQL_NGUON + "SELECT COUNT(*) " + DIEU_KIEN)) {
            ganDieuKien(lenh, maTho, tuKhoa, ketQua, tuNgay);
            try (ResultSet dong = lenh.executeQuery()) {
                dong.next();
                return dong.getInt(1);
            }
        }
    }

    // Phân trang tại SQL, sắp xếp ổn định khi hai mục có cùng thời điểm.
    private Map<String, LichSuHangMuc> docTrang(Connection ketNoi, String maTho, String tuKhoa, String ketQua,
            LocalDate tuNgay, int trang, int gioiHan) throws SQLException {
        String sql = SQL_NGUON + "SELECT * " + DIEU_KIEN
                + " ORDER BY ThoiDiem DESC, MaChiTietSC DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        Map<String, LichSuHangMuc> danhSach = new LinkedHashMap<>();
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            ganDieuKien(lenh, maTho, tuKhoa, ketQua, tuNgay);
            lenh.setInt(12, (trang - 1) * gioiHan);
            lenh.setInt(13, gioiHan);
            try (ResultSet dong = lenh.executeQuery()) {
                while (dong.next()) {
                    LichSuHangMuc muc = docHangMuc(dong);
                    danhSach.put(muc.hangMuc().getMaChiTietSC(), muc);
                }
            }
        }
        return danhSach;
    }

    // Đọc quan hệ hạng mục, phiếu và xe theo cùng thực thể với màn Việc của tôi.
    private LichSuHangMuc docHangMuc(ResultSet dong) throws SQLException {
        Xe xe = new Xe(dong.getString("MaXe"), null, dong.getString("BienSo"),
                dong.getNString("HangXe"), dong.getNString("Model"));
        PhieuTiepNhan tiepNhan = new PhieuTiepNhan(dong.getString("MaPhieu"), null, xe, "",
                null, null, null, false, true, false);
        PhieuSuaChua phieu = new PhieuSuaChua();
        phieu.setMaPhieuSC(dong.getString("MaPhieuSC"));
        phieu.setPhieuTiepNhan(tiepNhan);
        ChiTietSuaChua muc = new ChiTietSuaChua();
        muc.setMaChiTietSC(dong.getString("MaChiTietSC"));
        muc.setPhieuSuaChua(phieu);
        muc.setTenHangMuc(dong.getNString("TenHangMuc"));
        muc.setKetQuaNghiemThu(dong.getString("KetQuaNghiemThu"));
        muc.setSoLanSuaLai(dong.getInt("SoLanSuaLai"));
        Timestamp luc = dong.getTimestamp("ThoiDiem");
        return new LichSuHangMuc(muc, new ArrayList<>(), luc == null ? null : luc.toLocalDateTime(),
                dong.getBoolean("TheoPhieu"));
    }

    // Gộp các lần cấp theo mã phụ tùng, dùng số lượng thực dùng đã ghi sau hoàn kho.
    private void docVatTu(Connection ketNoi, Map<String, LichSuHangMuc> danhSach) throws SQLException {
        if (danhSach.isEmpty()) {
            return;
        }
        String thamSo = String.join(", ", java.util.Collections.nCopies(danhSach.size(), "?"));
        String sql = """
                SELECT v.MaChiTietSC, p.MaPhuTung, p.TenPhuTung, p.DonViTinh,
                       SUM(v.SoLuongThucDung) AS ThucDung
                FROM dbo.PhuTungSuDung v JOIN dbo.PhuTung p ON p.MaPhuTung = v.MaPhuTung
                WHERE v.MaChiTietSC IN (%s) AND v.SoLuongThucDung > 0
                GROUP BY v.MaChiTietSC, p.MaPhuTung, p.TenPhuTung, p.DonViTinh
                ORDER BY p.MaPhuTung
                """.formatted(thamSo);
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            int i = 1;
            for (String ma : danhSach.keySet()) {
                lenh.setString(i++, ma);
            }
            try (ResultSet dong = lenh.executeQuery()) {
                while (dong.next()) {
                    PhuTung phuTung = new PhuTung();
                    phuTung.setMaPhuTung(dong.getString("MaPhuTung"));
                    phuTung.setTenPhuTung(dong.getNString("TenPhuTung"));
                    phuTung.setDonViTinh(dong.getNString("DonViTinh"));
                    danhSach.get(dong.getString("MaChiTietSC")).vatTu()
                            .add(new VatTuThucDung(phuTung, dong.getDouble("ThucDung")));
                }
            }
        }
    }

    // Gắn toàn bộ điều kiện qua PreparedStatement, kể cả khi chọn tất cả thời gian.
    private void ganDieuKien(PreparedStatement lenh, String maTho, String tuKhoa, String ketQua, LocalDate tuNgay)
            throws SQLException {
        lenh.setString(1, maTho);
        lenh.setString(2, ketQua);
        lenh.setString(3, ketQua);
        for (int i = 4; i <= 9; i++) {
            lenh.setNString(i, tuKhoa.trim());
        }
        for (int i = 10; i <= 11; i++) {
            if (tuNgay == null) {
                lenh.setNull(i, Types.TIMESTAMP);
            } else {
                lenh.setTimestamp(i, Timestamp.valueOf(tuNgay.atStartOfDay()));
            }
        }
    }
}
