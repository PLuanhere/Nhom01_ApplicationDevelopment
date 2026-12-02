package dao;

import connectDB.ConnectDB;
import entity.TaiKhoan;
import entity.NhanVien;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import utils.MatKhauUtil;

/**
 * DAO xac thuc dang nhap theo MaNhanVien (TenDangNhap = MaNhanVien) va doi mat khau SHA-256 + Salt.
 */
public class TaiKhoanDAO {

    public TaiKhoan dangNhap(String maNhanVienNhap, String matKhau) throws SQLException {
        if (maNhanVienNhap == null || matKhau == null) {
            return null;
        }
        String maChuan = maNhanVienNhap.trim().toUpperCase();
        String sql = "SELECT tk.MaNhanVien, tk.TenDangNhap, nv.HoTen, tk.VaiTro, "
                + "tk.MatKhauBam, tk.MuoiSalt, tk.BuocDoiMatKhau, tk.HoatDong "
                + "FROM dbo.TaiKhoan tk "
                + "INNER JOIN dbo.NhanVien nv ON nv.MaNhanVien = tk.MaNhanVien "
                + "WHERE UPPER(tk.TenDangNhap) = ? AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM'";

        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maChuan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String bam = rs.getString("MatKhauBam");
                    String salt = rs.getString("MuoiSalt");
                    if (MatKhauUtil.kiemTraMatKhau(matKhau, salt, bam)) {
                        return new TaiKhoan(
                                new NhanVien(rs.getString("MaNhanVien"), rs.getString("HoTen")),
                                rs.getString("TenDangNhap"),
                                rs.getString("VaiTro"),
                                bam,
                                salt,
                                rs.getBoolean("BuocDoiMatKhau"),
                                rs.getBoolean("HoatDong")
                        );
                    }
                }
            }
        }
        return null;
    }

    /**
     * Doi mat khau moi (tao salt moi, bam SHA-256) va tat co BuocDoiMatKhau = 0.
     * Cap nhat lai doi tuong TaiKhoan truyen vao de SessionNguoiDung luon dong bo.
     */
    public boolean doiMatKhau(TaiKhoan taiKhoan, String matKhauMoi) throws SQLException {
        String muoiMoi = MatKhauUtil.taoMuoiSalt();
        String bamMoi = MatKhauUtil.bamMatKhau(matKhauMoi, muoiMoi);
        String sql = "UPDATE dbo.TaiKhoan "
                + "SET MatKhauBam = ?, MuoiSalt = ?, BuocDoiMatKhau = 0 "
                + "WHERE MaNhanVien = ? AND HoatDong = 1";

        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, bamMoi);
                ps.setString(2, muoiMoi);
                ps.setString(3, taiKhoan.getNhanVien().getMaNhanVien());
                int dong = ps.executeUpdate();
                if (dong > 0) {
                    taiKhoan.setMuoiSalt(muoiMoi);
                    taiKhoan.setMatKhauBam(bamMoi);
                    taiKhoan.setBuocDoiMatKhau(false);
                    return true;
                }
            }
        }
        return false;
    }
}
