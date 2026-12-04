package dao;

import connectDB.ConnectDB;
import entity.KhachHang;
import entity.Xe;
import utils.SinhMaUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Hồ sơ xe luôn gắn với khách hàng đang hoạt động. */
public class XeDAO {
    public List<Xe> timKiem(KhachHang khach, String tuKhoa) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        List<Xe> ds = new ArrayList<>();
        if (khach == null) { return ds; }
        String sql = "SELECT MaXe,BienSo,HangXe,Model,NamSX,MauXe,SoKhung,SoMay FROM dbo.Xe "
                + "WHERE HoatDong=1 AND MaKH=? AND (BienSo LIKE ? OR Model LIKE ?) ORDER BY BienSo";
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, khach.getMaKhachHang());
            ps.setNString(2, "%" + tuKhoa.trim() + "%"); ps.setNString(3, "%" + tuKhoa.trim() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(new Xe(rs.getString("MaXe"), khach, rs.getString("BienSo"), rs.getString("HangXe"),
                            rs.getString("Model"), rs.getInt("NamSX"), rs.getString("MauXe"),
                            rs.getString("SoKhung"), rs.getString("SoMay")));
                }
            }
        }
        return ds;
    }

    public Xe them(KhachHang khach, String bien, String hang, String model, int nam,
                   String mau, String khung, String may) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        bien = bien.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
        if (!bien.matches("[0-9]{2}[A-Z][0-9A-Z]?-[0-9]{3}\\.[0-9]{2}|[0-9]{2}[A-Z]-[0-9]{4,5}")) {
            throw new IllegalArgumentException("Biển số không hợp lệ, ví dụ 51H-123.45 hoặc 51A-12345.");
        }
        if (khach == null || hang.isBlank() || model.isBlank() || hang.trim().length() > 80
                || model.trim().length() > 100 || nam < 1950 || nam > Year.now().getValue() + 1) {
            throw new IllegalArgumentException("Cần chủ xe, hãng, dòng xe và năm sản xuất hợp lệ (từ 1950).");
        }
        if (mau.trim().length() > 50 || khung.trim().length() > 60 || may.trim().length() > 60) {
            throw new IllegalArgumentException("Màu tối đa 50, số khung/số máy tối đa 60 ký tự.");
        }
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection c = ConnectDB.getInstance().getConnection();
            boolean tuDong = c.getAutoCommit(); c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT MaKH FROM dbo.KhachHang WITH(UPDLOCK,HOLDLOCK) WHERE MaKH=? AND HoatDong=1")) {
                    ps.setString(1, khach.getMaKhachHang());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { throw new IllegalArgumentException("Khách hàng không còn hoạt động."); }
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("SELECT MaXe FROM dbo.Xe WITH(UPDLOCK,HOLDLOCK) "
                        + "WHERE REPLACE(REPLACE(REPLACE(BienSo,'-',''),'.',''),' ','')=?")) {
                    ps.setString(1, bien.replace("-", "").replace(".", ""));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) { throw new IllegalArgumentException("Biển số đã có hồ sơ xe."); }
                    }
                }
                String ma = SinhMaUtil.sinhMaMoi(c, "Xe", "MaXe", "XE", 3);
                try (PreparedStatement ps = c.prepareStatement("INSERT dbo.Xe(MaXe,BienSo,MaKH,HangXe,Model,NamSX,"
                        + "MauXe,SoKhung,SoMay) VALUES(?,?,?,?,?,?,?,?,?)")) {
                    ps.setString(1, ma); ps.setString(2, bien); ps.setString(3, khach.getMaKhachHang());
                    ps.setNString(4, hang.trim()); ps.setNString(5, model.trim()); ps.setInt(6, nam);
                    ps.setNString(7, mau.trim()); ps.setString(8, khung.trim()); ps.setString(9, may.trim());
                    ps.executeUpdate();
                }
                c.commit();
                return new Xe(ma, khach, bien, hang.trim(), model.trim(), nam, mau.trim(), khung.trim(), may.trim());
            } catch (SQLException | RuntimeException ex) { c.rollback(); throw ex; }
            finally { c.setAutoCommit(tuDong); }
        }
    }
}
