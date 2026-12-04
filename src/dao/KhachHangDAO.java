package dao;

import connectDB.ConnectDB;
import entity.KhachHang;
import session.SessionNguoiDung;
import utils.SinhMaUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tra cứu hồ sơ có sẵn và tạo khách độc lập với phiếu tiếp nhận. */
public class KhachHangDAO {
    public List<KhachHang> timKiem(String tuKhoa) throws SQLException {
        kiemTraQuyen();
        String sql = "SELECT TOP (30) MaKH,HoTen,SoDienThoai,DiaChi,Email,GhiChu FROM dbo.KhachHang "
                + "WHERE HoatDong=1 AND (MaKH LIKE ? OR HoTen LIKE ? OR SoDienThoai LIKE ?) ORDER BY HoTen,MaKH";
        List<KhachHang> ds = new ArrayList<>();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 3; i++) { ps.setNString(i, "%" + tuKhoa.trim() + "%"); }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) { ds.add(docKhach(rs)); }
            }
        }
        return ds;
    }

    public KhachHang them(String ten, String so, String diaChi, String email, String ghiChu) throws SQLException {
        kiemTraQuyen();
        ten = ten.trim().replaceAll("\\s+", " ");
        so = so.replaceAll("[\\s-]", "");
        email = email.trim().toLowerCase(Locale.ROOT);
        if (ten.length() < 2 || ten.length() > 150) {
            throw new IllegalArgumentException("Họ tên phải có từ 2 đến 150 ký tự.");
        }
        if (!so.matches("0[0-9]{9}")) {
            throw new IllegalArgumentException("Số điện thoại phải có 10 số và bắt đầu bằng 0.");
        }
        if (!email.isEmpty() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Email không đúng định dạng.");
        }
        if (diaChi.trim().length() > 300 || email.length() > 150 || ghiChu.trim().length() > 500) {
            throw new IllegalArgumentException("Địa chỉ tối đa 300, email 150 và ghi chú 500 ký tự.");
        }
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection c = ConnectDB.getInstance().getConnection();
            boolean tuDong = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT MaKH FROM dbo.KhachHang WITH(UPDLOCK,HOLDLOCK) WHERE SoDienThoai=?")) {
                    ps.setString(1, so);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) { throw new IllegalArgumentException("Số điện thoại đã có hồ sơ khách hàng."); }
                    }
                }
                String ma = SinhMaUtil.sinhMaMoi(c, "KhachHang", "MaKH", "KH", 3);
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT dbo.KhachHang(MaKH,HoTen,SoDienThoai,DiaChi,Email,GhiChu) VALUES(?,?,?,?,?,?)")) {
                    ps.setString(1, ma); ps.setNString(2, ten); ps.setString(3, so);
                    ps.setNString(4, diaChi.trim()); ps.setString(5, email); ps.setNString(6, ghiChu.trim());
                    ps.executeUpdate();
                }
                c.commit();
                return new KhachHang(ma, ten, so, diaChi.trim(), email, ghiChu.trim());
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            } finally { c.setAutoCommit(tuDong); }
        }
    }

    static KhachHang docKhach(ResultSet rs) throws SQLException {
        return new KhachHang(rs.getString("MaKH"), rs.getString("HoTen"), rs.getString("SoDienThoai"),
                rs.getString("DiaChi"), rs.getString("Email"), rs.getString("GhiChu"));
    }

    static void kiemTraQuyen() {
        if (!SessionNguoiDung.daDangNhap() || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())
                || !SessionNguoiDung.getTaiKhoanHienTai().isHoatDong()) {
            throw new SecurityException("Chỉ lễ tân được thực hiện tiếp nhận xe.");
        }
    }
}
