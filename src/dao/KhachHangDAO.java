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
                + "WHERE HoatDong=1 AND (MaKH LIKE ? OR HoTen LIKE ? OR SoDienThoai LIKE ? "
                + "OR EXISTS (SELECT 1 FROM dbo.Xe x WHERE x.MaKH=KhachHang.MaKH AND x.HoatDong=1 "
                + "AND REPLACE(REPLACE(x.BienSo,'-',''),'.','') LIKE ?)) ORDER BY HoTen,MaKH";
        List<KhachHang> ds = new ArrayList<>();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 3; i++) {
                ps.setNString(i, "%" + tuKhoa.trim() + "%");
            }
            ps.setString(4, "%" + tuKhoa.trim().replace("-", "").replace(".", "").replace(" ", "") + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(docKhach(rs));
                }
            }
        }
        return ds;
    }

    public KhachHang them(String ten, String so, String diaChi, String email, String ghiChu) throws SQLException {
        return luu(null, ten, so, diaChi, email, ghiChu);
    }

    public KhachHang sua(KhachHang cu, String ten, String so, String diaChi, String email, String ghiChu) throws SQLException {
        if (cu == null) {
            throw new IllegalArgumentException("Chọn khách cần sửa.");
        }
        return luu(cu.getMaKhachHang(), ten, so, diaChi, email, ghiChu);
    }

    private KhachHang luu(String maCu, String ten, String so, String diaChi, String email, String ghiChu) throws SQLException {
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
                        "SELECT MaKH FROM dbo.KhachHang WITH(UPDLOCK,HOLDLOCK) WHERE SoDienThoai=? AND MaKH<>?")) {
                    ps.setString(1, so);
                    ps.setString(2, maCu == null ? "" : maCu);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalArgumentException("Số điện thoại đã có hồ sơ khách hàng.");
                        }
                    }
                }
                String ma = maCu == null ? SinhMaUtil.sinhMaMoi(c, "KhachHang", "MaKH", "KH", 3) : maCu;
                String sql = maCu == null
                        ? "INSERT dbo.KhachHang(MaKH,HoTen,SoDienThoai,DiaChi,Email,GhiChu) VALUES(?,?,?,?,?,?)"
                        : "UPDATE dbo.KhachHang SET MaKH=?,HoTen=?,SoDienThoai=?,DiaChi=?,Email=?,GhiChu=? WHERE MaKH=? AND HoatDong=1";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, ma);
                    ps.setNString(2, ten);
                    ps.setString(3, so);
                    ps.setNString(4, diaChi.trim());
                    ps.setString(5, email);
                    ps.setNString(6, ghiChu.trim());
                    if (maCu != null) {
                        ps.setString(7, maCu);
                    }
                    if (ps.executeUpdate() != 1) {
                        throw new IllegalStateException("Khách không còn hoạt động.");
                    }
                }
                c.commit();
                return new KhachHang(ma, ten, so, diaChi.trim(), email, ghiChu.trim());
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(tuDong);
            }
        }
    }

    static KhachHang docKhach(ResultSet rs) throws SQLException {
        return new KhachHang(rs.getString("MaKH"), rs.getString("HoTen"), rs.getString("SoDienThoai"),
                rs.getString("DiaChi"), rs.getString("Email"), rs.getString("GhiChu"));
    }

    public int dem(String tuKhoa) throws SQLException {
        kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return dem(c, tuKhoa);
        }
    }

    private int dem(Connection c, String tuKhoa) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.KhachHang WHERE HoatDong=1 "
                + "AND (MaKH LIKE ? OR HoTen LIKE ? OR SoDienThoai LIKE ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 3; i++) {
                ps.setNString(i, "%" + tuKhoa.trim() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public List<KhachHang> layTrang(String tuKhoa, int trang) throws SQLException {
        kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return layTrang(c, tuKhoa, trang);
        }
    }

    public record TrangKhach(List<KhachHang> danhSach, int tong, int trang) { }

    public TrangKhach taiTrang(String tuKhoa, int trang) throws SQLException {
        kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tong = dem(c, tuKhoa);
            int hopLe = Math.max(1, Math.min(trang, (tong + 9) / 10));
            return new TrangKhach(layTrang(c, tuKhoa, hopLe), tong, hopLe);
        }
    }

    private List<KhachHang> layTrang(Connection c, String tuKhoa, int trang) throws SQLException {
        List<KhachHang> ds = new ArrayList<>();
        String sql = "SELECT MaKH,HoTen,SoDienThoai,DiaChi,Email,GhiChu FROM dbo.KhachHang WHERE HoatDong=1 "
                + "AND (MaKH LIKE ? OR HoTen LIKE ? OR SoDienThoai LIKE ?) "
                + "ORDER BY HoTen,MaKH OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 3; i++) {
                ps.setNString(i, "%" + tuKhoa.trim() + "%");
            }
            ps.setInt(4, Math.max(0, trang - 1) * 10);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(docKhach(rs));
                }
            }
        }
        return ds;
    }

    static void kiemTraQuyen() {
        if (!SessionNguoiDung.daDangNhap() || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())
                || !SessionNguoiDung.getTaiKhoanHienTai().isHoatDong()) {
            throw new SecurityException("Chỉ lễ tân được thực hiện tiếp nhận xe.");
        }
        String maNV = SessionNguoiDung.getMaNhanVien();
        String sql = "SELECT 1 FROM dbo.TaiKhoan tk "
                + "JOIN dbo.NhanVien nv ON nv.MaNhanVien = tk.MaNhanVien "
                + "WHERE tk.MaNhanVien = ? AND tk.VaiTro = 'LE_TAN' "
                + "AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM'";
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SecurityException("Tài khoản Lễ tân hiện đã bị khóa hoặc ngừng làm việc.");
                }
            }
        } catch (SQLException ex) {
            throw new SecurityException("Không thể xác minh trạng thái tài khoản: " + ex.getMessage());
        }
    }
}
