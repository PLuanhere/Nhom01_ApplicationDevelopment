package dao;

import connectDB.ConnectDB;
import entity.TaiKhoan;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import utils.MatKhauUtil;

public class TaiKhoanDAO {

    public TaiKhoan dangNhap(String tenDangNhap, String matKhau) throws SQLException {
        String sql = "SELECT tk.MaNhanVien, tk.TenDangNhap, nv.HoTen, tk.VaiTro, "
                + "tk.MatKhauBam, tk.MuoiSalt, tk.HoatDong "
                + "FROM dbo.TaiKhoan tk "
                + "INNER JOIN dbo.NhanVien nv ON nv.MaNhanVien = tk.MaNhanVien "
                + "WHERE tk.TenDangNhap = ? AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM'";

        Connection conn = ConnectDB.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tenDangNhap.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String bam = rs.getString("MatKhauBam");
                    String salt = rs.getString("MuoiSalt");
                    if (MatKhauUtil.kiemTraMatKhau(matKhau, salt, bam)) {
                        return new TaiKhoan(
                                rs.getString("MaNhanVien"),
                                rs.getString("TenDangNhap"),
                                rs.getString("HoTen"),
                                rs.getString("VaiTro"),
                                bam,
                                salt,
                                rs.getBoolean("HoatDong")
                        );
                    }
                }
            }
        }
        return null;
    }
}
