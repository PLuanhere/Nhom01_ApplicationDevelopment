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
        return docDanhSach(khach, tuKhoa, 0);
    }

    public List<Xe> layTrang(KhachHang khach, String tuKhoa, int trang) throws SQLException {
        return docDanhSach(khach, tuKhoa, Math.max(1, trang));
    }

    public int dem(KhachHang khach, String tuKhoa) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        if (khach == null) {
            return 0;
        }
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return dem(c, khach, tuKhoa);
        }
    }

    private int dem(Connection c, KhachHang khach, String tuKhoa) throws SQLException {
        if (khach == null) {
            return 0;
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM dbo.Xe WHERE HoatDong=1 AND MaKH=? AND (BienSo LIKE ? OR Model LIKE ?)")) {
            ps.setString(1, khach.getMaKhachHang());
            ps.setNString(2, "%" + tuKhoa.trim() + "%");
            ps.setNString(3, "%" + tuKhoa.trim() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private List<Xe> docDanhSach(KhachHang khach, String tuKhoa, int trang) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        if (khach == null) {
            return new ArrayList<>();
        }
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return docDanhSach(c, khach, tuKhoa, trang);
        }
    }

    public record TrangXe(List<Xe> danhSach, int tong, int trang) { }

    public TrangXe taiTrang(KhachHang khach, String tuKhoa, int trang) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        if (khach == null) {
            return new TrangXe(List.of(), 0, 1);
        }
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tong = dem(c, khach, tuKhoa);
            int hopLe = Math.max(1, Math.min(trang, (tong + 9) / 10));
            return new TrangXe(docDanhSach(c, khach, tuKhoa, hopLe), tong, hopLe);
        }
    }

    private List<Xe> docDanhSach(Connection c, KhachHang khach, String tuKhoa, int trang) throws SQLException {
        List<Xe> ds = new ArrayList<>();
        if (khach == null) {
            return ds;
        }
        String sql = "SELECT MaXe,BienSo,HangXe,Model,NamSX,MauXe,SoKhung,SoMay FROM dbo.Xe "
                + "WHERE HoatDong=1 AND MaKH=? AND (BienSo LIKE ? OR Model LIKE ?) ORDER BY BienSo";
        if (trang > 0) {
            sql += " OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY";
        }
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, khach.getMaKhachHang());
            ps.setNString(2, "%" + tuKhoa.trim() + "%");
            ps.setNString(3, "%" + tuKhoa.trim() + "%");
            if (trang > 0) {
                ps.setInt(4, (trang - 1) * 10);
            }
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
        return luu(null, khach, bien, hang, model, nam, mau, khung, may);
    }

    public Xe sua(Xe cu, String bien, String hang, String model, int nam,
                  String mau, String khung, String may) throws SQLException {
        if (cu == null) {
            throw new IllegalArgumentException("Chọn xe cần sửa.");
        }
        return luu(cu.getMaXe(), cu.getKhachHang(), bien, hang, model, nam, mau, khung, may);
    }

    private Xe luu(String maCu, KhachHang khach, String bien, String hang, String model, int nam,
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
            boolean tuDong = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT MaKH FROM dbo.KhachHang WITH(UPDLOCK,HOLDLOCK) WHERE MaKH=? AND HoatDong=1")) {
                    ps.setString(1, khach.getMaKhachHang());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Khách hàng không còn hoạt động.");
                        }
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("SELECT MaXe FROM dbo.Xe WITH(UPDLOCK,HOLDLOCK) "
                        + "WHERE REPLACE(REPLACE(REPLACE(BienSo,'-',''),'.',''),' ','')=? AND MaXe<>?")) {
                    ps.setString(1, bien.replace("-", "").replace(".", ""));
                    ps.setString(2, maCu == null ? "" : maCu);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalArgumentException("Biển số đã có hồ sơ xe.");
                        }
                    }
                }
                String ma = maCu == null ? SinhMaUtil.sinhMaMoi(c, "Xe", "MaXe", "XE", 3) : maCu;
                String sql = maCu == null ? "INSERT dbo.Xe(MaXe,BienSo,MaKH,HangXe,Model,NamSX,MauXe,SoKhung,SoMay) VALUES(?,?,?,?,?,?,?,?,?)"
                        : "UPDATE dbo.Xe SET MaXe=?,BienSo=?,MaKH=?,HangXe=?,Model=?,NamSX=?,MauXe=?,SoKhung=?,SoMay=? WHERE MaXe=? AND HoatDong=1 AND MaKH=?";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, ma);
                    ps.setString(2, bien);
                    ps.setString(3, khach.getMaKhachHang());
                    ps.setNString(4, hang.trim());
                    ps.setNString(5, model.trim());
                    ps.setInt(6, nam);
                    ps.setNString(7, mau.trim());
                    ps.setString(8, khung.trim());
                    ps.setString(9, may.trim());
                    if (maCu != null) {
                        ps.setString(10, maCu);
                        ps.setString(11, khach.getMaKhachHang());
                    }
                    if (ps.executeUpdate() != 1) {
                        throw new IllegalStateException("Xe không còn hoạt động.");
                    }
                }
                c.commit();
                return new Xe(ma, khach, bien, hang.trim(), model.trim(), nam, mau.trim(), khung.trim(), may.trim());
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
            finally {
                c.setAutoCommit(tuDong);
            }
        }
    }
}
