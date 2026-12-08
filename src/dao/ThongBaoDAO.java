package dao;

import connectDB.ConnectDB;
import entity.ThongBao;
import entity.NhanVien;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import utils.SinhMaUtil;

/**
 * DAO quan ly thong bao cham do (dbo.ThongBao).
 * Cac ham doc nen dung moKetNoiDocNganHan() (tu dong dong) de khong xung dot Transaction chinh.
 */
public class ThongBaoDAO {

    public int demChuaDoc(String maNhanVien) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.ThongBao WHERE NguoiNhan = ? AND DaDoc = 0";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    /**
     * Dem so thong bao chua doc gom theo tung Loai de hien cham do chinh xac tren tung muc Sidebar.
     */
    public Map<String, Integer> demChuaDocTheoLoai(String maNhanVien) throws SQLException {
        Map<String, Integer> ketQua = new HashMap<>();
        String sql = "SELECT Loai, COUNT(*) AS SoLuong "
                + "FROM dbo.ThongBao "
                + "WHERE NguoiNhan = ? AND DaDoc = 0 "
                + "GROUP BY Loai";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ketQua.put(rs.getString("Loai"), rs.getInt("SoLuong"));
                }
            }
        }
        return ketQua;
    }

    /** Cùng đích mở với Lễ tân: ngoại lệ PTN thuộc hồ sơ, không phải hóa đơn. */
    public Map<String, Integer> demChuaDocTheoManHinhLeTan(String maNhanVien) throws SQLException {
        Map<String, Integer> ketQua = new HashMap<>();
        String sql = "SELECT CASE WHEN Loai = 'THANH_TOAN' "
                + "OR (Loai = 'NGOAI_LE' AND ISNULL(MaLienKet, '') NOT LIKE 'PTN-%') "
                + "THEN 'LT_HOA_DON' ELSE 'LT_HO_SO' END AS ManHinh, COUNT(*) AS SoLuong "
                + "FROM dbo.ThongBao WHERE NguoiNhan = ? AND DaDoc = 0 "
                + "GROUP BY CASE WHEN Loai = 'THANH_TOAN' "
                + "OR (Loai = 'NGOAI_LE' AND ISNULL(MaLienKet, '') NOT LIKE 'PTN-%') "
                + "THEN 'LT_HOA_DON' ELSE 'LT_HO_SO' END";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ketQua.put(rs.getString("ManHinh"), rs.getInt("SoLuong"));
                }
            }
        }
        return ketQua;
    }

    /**
     * Lay danh sach thong bao gan day (chua doc xep truoc, kem da doc gan day giong Figma 05.4).
     */
    public List<ThongBao> layDanhSachGanDay(String maNhanVien) throws SQLException {
        String sql = "SELECT TOP 10 MaThongBao, NguoiNhan, TieuDe, NoiDung, Loai, MaLienKet, DaDoc, ThoiDiemTao "
                + "FROM dbo.ThongBao WHERE NguoiNhan = ? "
                + "AND TieuDe <> N'Kết quả thực hiện hạng mục' "
                + "ORDER BY DaDoc ASC, ThoiDiemTao DESC, MaThongBao DESC";
        return docDanhSach(maNhanVien, sql);
    }

    // Màn tổng quan chỉ đọc ba mục xem trước hoặc toàn bộ mục chưa đọc khi người dùng mở rộng.
    public List<ThongBao> layDanhSachChuaDoc(String maNhanVien, boolean xemTatCa) throws SQLException {
        String sql = "SELECT " + (xemTatCa ? "" : "TOP 3 ")
                + "MaThongBao, NguoiNhan, TieuDe, NoiDung, Loai, MaLienKet, DaDoc, ThoiDiemTao "
                + "FROM dbo.ThongBao WHERE NguoiNhan = ? AND DaDoc = 0 "
                + "ORDER BY ThoiDiemTao DESC, MaThongBao DESC";
        return docDanhSach(maNhanVien, sql);
    }

    private List<ThongBao> docDanhSach(String maNhanVien, String sql) throws SQLException {
        List<ThongBao> danhSach = new ArrayList<>();
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("ThoiDiemTao");
                    ThongBao tb = new ThongBao(
                            rs.getString("MaThongBao"),
                            new NhanVien(rs.getString("NguoiNhan"), rs.getString("NguoiNhan")),
                            rs.getString("TieuDe"),
                            rs.getString("NoiDung"),
                            rs.getString("Loai"),
                            rs.getString("MaLienKet"),
                            rs.getBoolean("DaDoc"),
                            ts == null ? null : ts.toLocalDateTime()
                    );
                    danhSach.add(tb);
                }
            }
        }
        return danhSach;
    }

    /**
     * Hop dong dung chung (6 tham so): tu sinh ma TB-xxxx bang SinhMaUtil ben trong cung JDBC Transaction.
     *
     * @param conn ket noi dang mo Transaction
     * @param nguoiNhan ma nhan vien nhan thong bao
     * @param tieuDe tieu de thong bao
     * @param noiDung noi dung chi tiet
     * @param loai loai thong bao theo rang buoc CK_ThongBao_Loai
     * @param maLienKet ma chung tu/ho so lien ket
     * @return ma thong bao vua sinh
     * @throws SQLException neu truy van ghi DB that bai
     */
    public String taoThongBao(Connection conn, String nguoiNhan, String tieuDe,
                              String noiDung, String loai, String maLienKet) throws SQLException {
        String maThongBao = SinhMaUtil.sinhMaMoi(conn, "ThongBao", "MaThongBao", "TB-", 4);
        taoThongBao(conn, maThongBao, nguoiNhan, tieuDe, noiDung, loai, maLienKet);
        return maThongBao;
    }

    /**
     * Hop dong dung chung: tao thong bao cham do ben trong cung JDBC Transaction cua nghiep vu.
     */
    public void taoThongBao(Connection conn, String maThongBao, String nguoiNhan, String tieuDe,
                            String noiDung, String loai, String maLienKet) throws SQLException {
        String sql = "INSERT INTO dbo.ThongBao (MaThongBao, NguoiNhan, TieuDe, NoiDung, Loai, MaLienKet, DaDoc) "
                + "VALUES (?, ?, ?, ?, ?, ?, 0)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maThongBao);
            ps.setString(2, nguoiNhan);
            ps.setString(3, tieuDe);
            ps.setString(4, noiDung);
            ps.setString(5, loai);
            ps.setString(6, maLienKet == null ? "" : maLienKet);
            ps.executeUpdate();
        }
    }

    public void danhDauDaDoc(String maThongBao) throws SQLException {
        String sql = "UPDATE dbo.ThongBao SET DaDoc = 1 WHERE MaThongBao = ?";
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maThongBao);
                ps.executeUpdate();
            }
        }
    }

    /** Đánh dấu một thông báo chỉ trong hộp thư của người nhận đang mở. */
    public void danhDauDaDoc(String maThongBao, String maNhanVien) throws SQLException {
        String sql = "UPDATE dbo.ThongBao SET DaDoc = 1 "
                + "WHERE MaThongBao = ? AND NguoiNhan = ? AND DaDoc = 0";
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maThongBao);
                ps.setString(2, maNhanVien);
                ps.executeUpdate();
            }
        }
    }

    public void danhDauTatCaDaDoc(String maNhanVien) throws SQLException {
        String sql = "UPDATE dbo.ThongBao SET DaDoc = 1 WHERE NguoiNhan = ? AND DaDoc = 0";
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maNhanVien);
                ps.executeUpdate();
            }
        }
    }
}
