package dao;

import connectDB.ConnectDB;
import entity.ThongBao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ThongBaoDAO {

    public int demChuaDoc(String maNhanVien) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.ThongBao WHERE NguoiNhan = ? AND DaDoc = 0";
        Connection conn = ConnectDB.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    // Đếm riêng thông báo của một nghiệp vụ cho chấm đỏ trên Sidebar.
    public int demChuaDocTheoLoai(String maNhanVien, String loai) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.ThongBao WHERE NguoiNhan = ? AND DaDoc = 0 AND Loai = ?";
        Connection conn = ConnectDB.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            ps.setString(2, loai);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public List<ThongBao> layDanhSachChuaDoc(String maNhanVien) throws SQLException {
        List<ThongBao> danhSach = new ArrayList<>();
        String sql = "SELECT TOP 10 MaThongBao, NguoiNhan, TieuDe, NoiDung, Loai, MaLienKet, DaDoc, ThoiDiemTao "
                + "FROM dbo.ThongBao "
                + "WHERE NguoiNhan = ? AND DaDoc = 0 "
                + "ORDER BY ThoiDiemTao DESC";

        Connection conn = ConnectDB.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("ThoiDiemTao");
                    ThongBao tb = new ThongBao(
                            rs.getString("MaThongBao"),
                            rs.getString("NguoiNhan"),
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

    public void danhDauDaDoc(String maThongBao) throws SQLException {
        String sql = "UPDATE dbo.ThongBao SET DaDoc = 1 WHERE MaThongBao = ?";
        Connection conn = ConnectDB.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maThongBao);
            ps.executeUpdate();
        }
    }

    public void danhDauTatCaDaDoc(String maNhanVien) throws SQLException {
        String sql = "UPDATE dbo.ThongBao SET DaDoc = 1 WHERE NguoiNhan = ? AND DaDoc = 0";
        Connection conn = ConnectDB.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            ps.executeUpdate();
        }
    }
}
