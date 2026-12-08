package dao;

import connectDB.ConnectDB;
import entity.HoSoLeTan;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tra cứu hồ sơ cho lễ tân; chỉ đọc trạng thái do các nghiệp vụ nguồn quyết định. */
public class HoSoLeTanDAO {
    public record TrangHoSo(Map<String, Integer> dem, int tong, int trang, List<HoSoLeTan> danhSach) { }
    public record TrangChiTiet(HoSoLeTan hoSo, int tong, int trang, List<Object[]> danhSach) { }

    /** Cả lượt tải dùng một kết nối đọc, tránh xác thực SQL lặp cho từng phần của màn hình. */
    public TrangHoSo taiTrang(String tu, String tt, String xe, int trang, SapXepNgayNhan sapXep)
            throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            Map<String, Integer> dem = demTheoTrangThai(c, tu, xe);
            int tong = dem.containsKey(tt) ? dem.get(tt) : demBoLoc(c, tu, tt, xe);
            int hopLe = Math.max(1, Math.min(trang, (tong + 9) / 10));
            return new TrangHoSo(dem, tong, hopLe, layTrang(c, tu, tt, xe, hopLe, sapXep));
        }
    }

    public TrangChiTiet taiChiTiet(String ma, String loai, int trang) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            HoSoLeTan hoSo = timTheoMa(c, ma);
            int tong = demChiTiet(c, ma, loai);
            int hopLe = Math.max(1, Math.min(trang, (tong + 9) / 10));
            return new TrangChiTiet(hoSo, tong, hopLe, layChiTiet(c, ma, loai, hopLe));
        }
    }
    public enum SapXepNgayNhan {
        MOI_NHAT, CU_NHAT
    }

    public static final String[] TRANG_THAI = { "", "CHO_KIEM_TRA", "DANG_KIEM_TRA", "CHO_BAO_GIA",
            "CHO_DUYET_GIA", "DANG_SUA_CHUA", "CHO_NGHIEM_THU", "CHO_THANH_TOAN", "DA_BAN_GIAO", "DA_HUY" };
    private static final String NGUON = " FROM dbo.PhieuTiepNhan p JOIN dbo.KhachHang k ON k.MaKH=p.MaKH "
            + "JOIN dbo.Xe x ON x.MaXe=p.MaXe LEFT JOIN dbo.NhanVien n ON n.MaNhanVien=p.MaNhanVienKiemTra "
            + "OUTER APPLY (SELECT TOP (1) s.MaPhieuSC,s.HanHoanThanh FROM dbo.PhieuSuaChua s "
            + "WHERE s.MaPhieuTiepNhan=p.MaPhieu ORDER BY s.ThoiDiemPhatHanh DESC,s.MaPhieuSC DESC) sc ";
    private static final String COT = "p.MaPhieu,p.SoKm,p.ThoiGianNhan,p.TinhTrangBanDau,p.TaiSanGuiKem,"
            + "p.YeuCauKhachHang,p.MaPhieuGoc,p.LoaiTiepNhan,p.TrangThaiHoSo,p.TrangThaiPhanCongKT,"
            + "p.ThoiDiemDuKienKT,k.MaKH,k.HoTen,k.SoDienThoai,k.DiaChi,k.Email,k.GhiChu,"
            + "x.MaXe,x.BienSo,x.HangXe,x.Model,x.NamSX,x.MauXe,x.SoKhung,x.SoMay,"
            + "n.MaNhanVien,n.HoTen AS TenKiemTra,sc.HanHoanThanh,"
            + "(SELECT COUNT(*) FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhieuSC=sc.MaPhieuSC) AS TongMuc,"
            + "(SELECT COUNT(*) FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhieuSC=sc.MaPhieuSC "
            + "AND ct.TrangThaiSua='HOAN_THANH') AS MucXong,"
            + "CASE WHEN p.TrangThaiHoSo='DA_BAN_GIAO' THEN 1 ELSE 0 END AS DuocQuayLai";

    public List<HoSoLeTan> layTrang(String tuKhoa, String trangThai, String maXe, int trang) throws SQLException {
        return layTrang(tuKhoa, trangThai, maXe, trang, SapXepNgayNhan.MOI_NHAT);
    }

    public List<HoSoLeTan> layTrang(String tuKhoa, String trangThai, String maXe, int trang,
                                  SapXepNgayNhan sapXep) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return layTrang(c, tuKhoa, trangThai, maXe, trang, sapXep);
        }
    }

    private List<HoSoLeTan> layTrang(Connection c, String tuKhoa, String trangThai, String maXe, int trang,
                                    SapXepNgayNhan sapXep) throws SQLException {
        List<HoSoLeTan> ds = new ArrayList<>();
        String sql = sqlLayTrang(trangThai, sapXep);
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ganLoc(ps, tuKhoa, trangThai, maXe);
            ps.setInt(9, Math.max(0, trang - 1) * 10);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(docHoSo(rs));
                }
            }
        }
        return ds;
    }

    private String sqlLayTrang(String trangThai, SapXepNgayNhan sapXep) {
        String thuTu = sapXep == SapXepNgayNhan.CU_NHAT ? "ASC" : "DESC";
        return "SELECT " + COT + NGUON + dieuKien() + locDacBiet(trangThai)
                + " ORDER BY p.ThoiGianNhan " + thuTu + ",p.MaPhieu " + thuTu
                + " OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY";
    }

    private String locDacBiet(String tt) {
        if ("DANG_XU_LY".equals(tt)) {
            return " AND p.TrangThaiHoSo IN ('CHO_KIEM_TRA','DANG_KIEM_TRA','CHO_BAO_GIA','CHO_DUYET_GIA','DANG_SUA_CHUA','CHO_NGHIEM_THU')";
        }
        if ("TRE_HEN".equals(tt)) {
            return " AND sc.HanHoanThanh<SYSDATETIME() AND p.TrangThaiHoSo NOT IN ('DA_BAN_GIAO','DA_HUY')";
        }
        if ("CHO_LAP_HD".equals(tt)) {
            return " AND p.TrangThaiHoSo NOT IN ('DA_BAN_GIAO','DA_HUY') "
                    + "AND EXISTS(SELECT 1 FROM dbo.PhieuSuaChua s WHERE s.MaPhieuSC=sc.MaPhieuSC AND s.TrangThai='DA_NGHIEM_THU') "
                    + "AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.MaPhieuSC=sc.MaPhieuSC AND h.LoaiHoaDon IN ('CHINH','MIEN_THU'))";
        }
        if ("CHO_BAN_GIAO".equals(tt)) {
            return " AND p.TrangThaiHoSo NOT IN ('DA_BAN_GIAO','DA_HUY') "
                    + "AND EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.MaPhieuSC=sc.MaPhieuSC) "
                    + "AND NOT EXISTS(SELECT 1 FROM dbo.HoaDon h WHERE h.MaPhieuSC=sc.MaPhieuSC AND h.TrangThai NOT IN ('DA_THANH_TOAN','MIEN_THU_0D')) "
                    + "AND NOT EXISTS(SELECT 1 FROM dbo.BanGiaoXe b WHERE b.MaPhieuSC=sc.MaPhieuSC)";
        }
        if ("HANG_CHO".equals(tt)) {
            return " AND p.TrangThaiPhanCongKT='HANG_CHO' AND p.TrangThaiHoSo='CHO_KIEM_TRA'";
        }
        if ("HOM_NAY".equals(tt)) {
            return " AND p.ThoiGianNhan>=CAST(GETDATE() AS DATE) AND p.ThoiGianNhan<DATEADD(DAY,1,CAST(GETDATE() AS DATE))";
        }
        return "";
    }

    public int demBoLoc(String tu, String tt, String xe) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return demBoLoc(c, tu, tt, xe);
        }
    }

    int demBoLoc(Connection c, String tu, String tt, String xe) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*)" + NGUON + dieuKien() + locDacBiet(tt))) {
            ganLoc(ps, tu, tt, xe);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public Map<String, Integer> demTheoTrangThai(String tuKhoa, String maXe) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return demTheoTrangThai(c, tuKhoa, maXe);
        }
    }

    private Map<String, Integer> demTheoTrangThai(Connection c, String tuKhoa, String maXe) throws SQLException {
        Map<String, Integer> dem = new LinkedHashMap<>();
        for (String tt : TRANG_THAI) {
            dem.put(tt, 0);
        }
        String sql = "SELECT p.TrangThaiHoSo,COUNT(*) AS SoLuong" + NGUON + dieuKien() + " GROUP BY p.TrangThaiHoSo";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ganLoc(ps, tuKhoa, "", maXe);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int so = rs.getInt("SoLuong");
                    dem.put(rs.getString("TrangThaiHoSo"), so);
                    dem.put("", dem.get("") + so);
                }
            }
        }
        return dem;
    }

    public HoSoLeTan timTheoMa(String ma) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return timTheoMa(c, ma);
        }
    }

    private HoSoLeTan timTheoMa(Connection c, String ma) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COT + NGUON + " WHERE p.MaPhieu=?")) {
            ps.setString(1, ma);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return docHoSo(rs);
                }
            }
        }
        throw new IllegalArgumentException("Hồ sơ không còn tồn tại. Hãy tải lại danh sách.");
    }

    public List<HoSoLeTan> layUuTien() throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return layUuTien(c);
        }
    }

    List<HoSoLeTan> layUuTien(Connection c) throws SQLException {
        List<HoSoLeTan> ds = new ArrayList<>();
        String sql = "SELECT TOP (10) " + COT + NGUON
                + " WHERE p.TrangThaiHoSo NOT IN ('DA_BAN_GIAO','DA_HUY') ORDER BY "
                + "CASE WHEN sc.HanHoanThanh<SYSDATETIME() THEN 0 WHEN p.TrangThaiHoSo='CHO_THANH_TOAN' THEN 1 "
                + "WHEN p.TrangThaiPhanCongKT='HANG_CHO' THEN 2 ELSE 3 END,p.ThoiGianNhan,p.MaPhieu";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ds.add(docHoSo(rs));
            }
        }
        return ds;
    }

    /** Bảng chi tiết là các dòng chiếu SQL chỉ đọc, không được ghi ngược từ màn hình này. */
    private String sqlChiTiet(String loai) {
        return switch (loai) {
            case "kiemtra" -> "SELECT ct.NhomKhuVuc,ct.TenHangMuc,ct.TrangThaiKiemTra,ct.GhiChuDeXuat "
                    + "FROM dbo.ChiTietKiemTra ct JOIN dbo.BaoCaoKiemTra b ON b.MaBaoCao=ct.MaBaoCao "
                    + "WHERE b.MaPhieuTiepNhan=? ORDER BY ct.MaChiTietKT";
            case "baogia" -> "SELECT b.MaBaoGia,b.PhienBan,b.TrangThai,b.NgayLap,"
                    + "CAST(COALESCE(SUM(CASE "
                    + "WHEN b.TrangThai='TU_CHOI' THEN 0 "
                    + "WHEN b.TrangThai IN ('DA_DUYET_TOAN_PHAN','DA_DUYET_MOT_PHAN') AND ct.DaChon=0 THEN 0 "
                    + "ELSE t.TienTruocThue + v.TienVAT END),0) AS BIGINT) AS TongTien "
                    + "FROM dbo.BaoGia b LEFT JOIN dbo.ChiTietBaoGia ct ON ct.MaBaoGia=b.MaBaoGia "
                    + "CROSS APPLY (SELECT CAST(ROUND(ct.SoLuong * CAST(ct.DonGia AS DECIMAL(19,0)), 0) "
                    + "AS DECIMAL(19,0)) AS TienTruocThue) t "
                    + "CROSS APPLY (SELECT CAST(ROUND(t.TienTruocThue * CAST(ct.ThueSuatVAT AS DECIMAL(6,0)) "
                    + "/ CAST(100000 AS DECIMAL(6,0)), 0) AS DECIMAL(19,0)) AS TienVAT) v "
                    + "WHERE b.MaPhieuTiepNhan=? GROUP BY b.MaBaoGia,b.PhienBan,b.TrangThai,b.NgayLap "
                    + "ORDER BY b.NgayLap DESC,b.PhienBan DESC";
            case "suachua" -> "SELECT ct.TenHangMuc,COALESCE(n.HoTen,N'Chưa phân công') AS TenTho,ct.TrangThaiPhanCong,"
                    + "ct.TrangThaiSua,ct.KetQuaNghiemThu,ct.LyDoChuaDat,ct.ThoiDiemDuKienXong "
                    + "FROM dbo.ChiTietSuaChua ct JOIN dbo.PhieuSuaChua s ON s.MaPhieuSC=ct.MaPhieuSC "
                    + "LEFT JOIN dbo.NhanVien n ON n.MaNhanVien=ct.MaThoThucHien "
                    + "WHERE s.MaPhieuTiepNhan=? ORDER BY s.ThoiDiemPhatHanh,ct.MaChiTietSC";
            case "hoadon" -> "SELECT h.MaHoaDon,h.LoaiHoaDon,h.TrangThai,h.ThoiDiemLap,"
                    + "COALESCE(v.TongTien,0) AS TongTien FROM dbo.HoaDon h JOIN dbo.PhieuSuaChua s ON s.MaPhieuSC=h.MaPhieuSC "
                    + "LEFT JOIN dbo.vw_TongTienHoaDon v ON v.MaHoaDon=h.MaHoaDon "
                    + "WHERE s.MaPhieuTiepNhan=? ORDER BY h.ThoiDiemLap";
            case "bangiao" -> "SELECT b.MaBanGiao,b.NguoiNhan,b.TinhTrangLucGiao,b.TaiSanDaTra,b.ThoiDiemGiao "
                    + "FROM dbo.BanGiaoXe b JOIN dbo.PhieuSuaChua s ON s.MaPhieuSC=b.MaPhieuSC "
                    + "WHERE s.MaPhieuTiepNhan=? ORDER BY b.ThoiDiemGiao";
            default -> throw new IllegalArgumentException("Loại chi tiết không hợp lệ.");
        };
    }

    public int demChiTiet(String maPhieu, String loai) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return demChiTiet(c, maPhieu, loai);
        }
    }

    private int demChiTiet(Connection c, String maPhieu, String loai) throws SQLException {
        String sql = sqlChiTiet(loai);
        sql = "SELECT COUNT(*) FROM (" + sql.substring(0, sql.lastIndexOf(" ORDER BY")) + ") q";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maPhieu);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public List<Object[]> layChiTiet(String maPhieu, String loai, int trang) throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return layChiTiet(c, maPhieu, loai, trang);
        }
    }

    private List<Object[]> layChiTiet(Connection c, String maPhieu, String loai, int trang) throws SQLException {
        String sql = sqlChiTiet(loai) + " OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY";
        List<Object[]> ds = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maPhieu);
            ps.setInt(2, Math.max(0, trang - 1) * 10);
            try (ResultSet rs = ps.executeQuery()) {
                int cot = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    Object[] dong = new Object[cot];
                    for (int i = 0; i < cot; i++) {
                        dong[i] = rs.getObject(i + 1);
                    }
                    ds.add(dong);
                }
            }
        }
        return ds;
    }

    private String dieuKien() {
        return " WHERE (p.MaPhieu LIKE ? OR k.HoTen LIKE ? OR k.SoDienThoai LIKE ? "
                + "OR REPLACE(REPLACE(x.BienSo,'-',''),'.','') LIKE ?) "
                + "AND (?='' OR p.TrangThaiHoSo=?) AND (?='' OR x.MaXe=?)";
    }

    private void ganLoc(PreparedStatement ps, String tu, String tt, String xe) throws SQLException {
        if (!locDacBiet(tt).isEmpty()) {
            tt = "";
        }
        String khoa = tu == null ? "" : tu.trim();
        for (int i = 1; i <= 3; i++) {
            ps.setNString(i, "%" + khoa + "%");
        }
        ps.setString(4, "%" + khoa.replace("-", "").replace(".", "") + "%");
        ps.setString(5, tt == null ? "" : tt);
        ps.setString(6, tt == null ? "" : tt);
        ps.setString(7, xe == null ? "" : xe);
        ps.setString(8, xe == null ? "" : xe);
    }

    private HoSoLeTan docHoSo(ResultSet rs) throws SQLException {
        KhachHang k = KhachHangDAO.docKhach(rs);
        Xe x = new Xe(rs.getString("MaXe"), k, rs.getString("BienSo"), rs.getString("HangXe"),
                rs.getString("Model"), rs.getInt("NamSX"), rs.getString("MauXe"), rs.getString("SoKhung"), rs.getString("SoMay"));
        String maGoc = rs.getString("MaPhieuGoc");
        PhieuTiepNhan goc = maGoc == null ? null : new PhieuTiepNhan(maGoc, k, x, "", null, null, null, false, false, false);
        String maNV = rs.getString("MaNhanVien");
        NhanVien nv = maNV == null ? null : new NhanVien(maNV, rs.getString("TenKiemTra"));
        PhieuTiepNhan p = new PhieuTiepNhan(rs.getString("MaPhieu"), x, rs.getLong("SoKm"),
                rs.getString("TinhTrangBanDau"), rs.getString("TaiSanGuiKem"), rs.getString("YeuCauKhachHang"),
                luc(rs, "ThoiGianNhan"), nv, rs.getString("TrangThaiPhanCongKT"), luc(rs, "ThoiDiemDuKienKT"), goc);
        return new HoSoLeTan(p, rs.getString("TrangThaiHoSo"), luc(rs, "HanHoanThanh"),
                rs.getInt("TongMuc"), rs.getInt("MucXong"), rs.getBoolean("DuocQuayLai"));
    }

    private LocalDateTime luc(ResultSet rs, String cot) throws SQLException {
        Timestamp t = rs.getTimestamp(cot);
        return t == null ? null : t.toLocalDateTime();
    }
}
