package dao;

import connectDB.ConnectDB;
import entity.BaoCaoKiemTra;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.KhachHang;
import entity.KyNang;
import entity.NhanVien;
import entity.PhanCongDichVu;
import entity.PhieuTiepNhan;
import entity.PhuTung;
import entity.Xe;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import session.SessionNguoiDung;
import utils.SinhMaUtil;

/** Báo giá và phân công được ghi cùng giao dịch, chỉ cho người kiểm tra phụ trách. */
public class BaoGiaDAO {
    public record VatTuGoiY(PhuTung phuTung, double luongDaDung) { }
    public record TrangCanCu(int tong, int trang, List<BaoCaoKiemTra> danhSach) { }
    public record TrangBaoGia(int tong, int trang, List<BaoGia> danhSach) { }

    public TrangCanCu taiTrangCanCu(String tuKhoa, int trang) throws SQLException {
        quyen();
        String maNhanVien = SessionNguoiDung.getMaNhanVien();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tong = demCanCu(c, tuKhoa, maNhanVien);
            int trangHopLe = Math.max(1, Math.min(trang, (tong + 9) / 10));
            return new TrangCanCu(tong, trangHopLe, layCanCu(c, tuKhoa, trangHopLe, maNhanVien));
        }
    }

    public TrangBaoGia taiTrangBaoGia(String tuKhoa, int trang) throws SQLException {
        quyen();
        String maNhanVien = SessionNguoiDung.getMaNhanVien();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tong = demBaoGia(c, tuKhoa, maNhanVien);
            int trangHopLe = Math.max(1, Math.min(trang, (tong + 9) / 10));
            return new TrangBaoGia(tong, trangHopLe, timKiem(c, tuKhoa, trangHopLe, maNhanVien));
        }
    }
    private static final String LOC_VAT_TU = " WHERE p.HoatDong=1 AND (p.TenPhuTung LIKE ? OR p.MaPhuTung LIKE ?) "
            + "AND (?='' OR p.LoaiSanPham=?) AND (?='' OR p.HangSanXuat=?) "
            + "AND (?=0 OR p.TonKhaDung>0) ";

    public List<VatTuGoiY> timVatTu(String khoa, String loai, String hang, boolean conHang,
                                   String maDV, int trang) throws SQLException {
        return timVatTu(khoa, loai, hang, conHang, maDV, trang, Set.of());
    }

    /** Loại vật tư đã có trước OFFSET để trang và tổng số dùng cùng tập dữ liệu. */
    public List<VatTuGoiY> timVatTu(String khoa, String loai, String hang, boolean conHang,
                                   String maDV, int trang, Set<String> maDaCo) throws SQLException {
        quyen();
        List<String> maLoaiTru = List.copyOf(maDaCo);
        String sql = "SELECT p.MaPhuTung,p.TenPhuTung,p.LoaiSanPham,p.HangSanXuat,p.DonViTinh,p.GiaNhap,p.GiaBan,"
                + "p.SoLuongTon,p.SoLuongGiuCho,p.MucToiThieu,p.DuongDanAnh,COALESCE(u.DaDung,0) AS DaDung,dm.ThueSuatVAT "
                + "FROM dbo.vw_TonKhoKhaDung p JOIN dbo.PhuTung dm ON dm.MaPhuTung=p.MaPhuTung "
                + "OUTER APPLY (SELECT SUM(v.SoLuongThucDung) AS DaDung "
                + "FROM dbo.PhuTungSuDung v JOIN dbo.ChiTietSuaChua ct ON ct.MaChiTietSC=v.MaChiTietSC "
                + "WHERE v.MaPhuTung=p.MaPhuTung AND ct.MaDichVu=? AND v.ThoiDiem>=DATEADD(DAY,-90,SYSDATETIME())) u "
                + LOC_VAT_TU + dieuKienLoaiTruVatTu(maLoaiTru)
                + "ORDER BY DaDung DESC,p.MaPhuTung OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY";
        List<VatTuGoiY> ds = new ArrayList<>();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maDV);
            ganLocVatTu(ps, 2, khoa, loai, hang, conHang);
            int i = ganMaLoaiTruVatTu(ps, 9, maLoaiTru);
            ps.setInt(i, Math.max(0, trang - 1) * 10);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(new VatTuGoiY(new PhuTung(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getLong(6), rs.getLong(7), rs.getDouble(8), rs.getDouble(9), rs.getDouble(10),
                            rs.getString(11), true, DocThueSuatVAT.doc(rs, 13)), rs.getDouble(12)));
                }
            }
        }
        return ds;
    }

    public int demVatTu(String khoa, String loai, String hang, boolean conHang) throws SQLException {
        return demVatTu(khoa, loai, hang, conHang, Set.of());
    }

    public int demVatTu(String khoa, String loai, String hang, boolean conHang, Set<String> maDaCo) throws SQLException {
        quyen();
        List<String> maLoaiTru = List.copyOf(maDaCo);
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan(); PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM dbo.vw_TonKhoKhaDung p " + LOC_VAT_TU + dieuKienLoaiTruVatTu(maLoaiTru))) {
            ganLocVatTu(ps, 1, khoa, loai, hang, conHang);
            ganMaLoaiTruVatTu(ps, 8, maLoaiTru);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private String dieuKienLoaiTruVatTu(List<String> maLoaiTru) {
        if (maLoaiTru.isEmpty()) return "";
        return "AND p.MaPhuTung NOT IN (" + String.join(",", Collections.nCopies(maLoaiTru.size(), "?")) + ") ";
    }

    private int ganMaLoaiTruVatTu(PreparedStatement ps, int i, List<String> maLoaiTru) throws SQLException {
        for (String ma : maLoaiTru) ps.setString(i++, ma);
        return i;
    }

    public List<String> layHangVatTu() throws SQLException {
        quyen();
        List<String> ds = new ArrayList<>();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan(); PreparedStatement ps = c.prepareStatement(
                "SELECT DISTINCT HangSanXuat FROM dbo.PhuTung WHERE HoatDong=1 AND HangSanXuat<>'' ORDER BY HangSanXuat");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ds.add(rs.getString(1));
            }
        }
        return ds;
    }

    private void ganLocVatTu(PreparedStatement ps, int i, String khoa, String loai, String hang, boolean conHang) throws SQLException {
        ps.setNString(i, "%" + khoa.trim() + "%");
        ps.setNString(i + 1, "%" + khoa.trim() + "%");
        ps.setNString(i + 2, loai);
        ps.setNString(i + 3, loai);
        ps.setNString(i + 4, hang);
        ps.setNString(i + 5, hang);
        ps.setBoolean(i + 6, conHang);
    }
    private static final String COT_PHIEU = "p.MaPhieu,p.YeuCauKhachHang,p.ThoiGianNhan,p.SoKm,p.TinhTrangBanDau,"
            + "p.TaiSanGuiKem,k.MaKH,k.HoTen,k.SoDienThoai,x.MaXe,x.BienSo,x.HangXe,x.Model,";
    private static final String JOIN_PHIEU = " JOIN dbo.PhieuTiepNhan p ON p.MaPhieu=b.MaPhieuTiepNhan "
            + "JOIN dbo.KhachHang k ON k.MaKH=p.MaKH JOIN dbo.Xe x ON x.MaXe=p.MaXe ";

    public List<BaoCaoKiemTra> layCanCu(String tuKhoa, int trang) throws SQLException {
        quyen();
        String maNhanVien = SessionNguoiDung.getMaNhanVien();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return layCanCu(c, tuKhoa, trang, maNhanVien);
        }
    }

    private List<BaoCaoKiemTra> layCanCu(Connection c, String tuKhoa, int trang, String maNhanVien) throws SQLException {
        String sql = "SELECT " + COT_PHIEU + "b.MaBaoCao,b.NguoiKiemTra,b.KetLuanChung "
                + "FROM dbo.BaoCaoKiemTra b" + JOIN_PHIEU
                + "WHERE p.MaNhanVienKiemTra=? AND b.TrangThai='HOAN_TAT' "
                + "AND p.TrangThaiHoSo='CHO_BAO_GIA' AND NOT EXISTS(SELECT 1 FROM dbo.BaoGia g WHERE g.MaBaoCao=b.MaBaoCao) "
                + "AND (p.MaPhieu LIKE ? OR x.BienSo LIKE ? OR k.HoTen LIKE ?) "
                + "ORDER BY p.ThoiGianNhan,p.MaPhieu OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY";
        List<BaoCaoKiemTra> ds = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            for (int i = 2; i <= 4; i++) {
                ps.setNString(i, "%" + tuKhoa.trim() + "%");
            }
            ps.setInt(5, Math.max(0, trang - 1) * 10);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(docBaoCao(rs));
                }
            }
        }
        return ds;
    }

    public int demCanCu(String khoa) throws SQLException {
        quyen();
        String maNhanVien = SessionNguoiDung.getMaNhanVien();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return demCanCu(c, khoa, maNhanVien);
        }
    }

    private int demCanCu(Connection c, String khoa, String maNhanVien) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.BaoCaoKiemTra b" + JOIN_PHIEU
                + "WHERE p.MaNhanVienKiemTra=? AND b.TrangThai='HOAN_TAT' AND p.TrangThaiHoSo='CHO_BAO_GIA' "
                + "AND NOT EXISTS(SELECT 1 FROM dbo.BaoGia g WHERE g.MaBaoCao=b.MaBaoCao) "
                + "AND (p.MaPhieu LIKE ? OR x.BienSo LIKE ? OR k.HoTen LIKE ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            for (int i = 2; i <= 4; i++) {
                ps.setNString(i, "%" + khoa.trim() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public List<BaoGia> timKiem(String khoa, int trang) throws SQLException {
        quyen();
        String maNhanVien = SessionNguoiDung.getMaNhanVien();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return timKiem(c, khoa, trang, maNhanVien);
        }
    }

    private List<BaoGia> timKiem(Connection c, String khoa, int trang, String maNhanVien) throws SQLException {
        String sql = "SELECT " + COT_PHIEU + "b.MaBaoCao,b.NguoiKiemTra,b.KetLuanChung,g.MaBaoGia,g.MaBaoGiaGoc,"
                + "g.PhienBan,g.NguoiLap,g.ThoiGianDuKienPhut,g.NgayLap,g.TrangThai,g.ThoiDiemChot,g.GhiChuKhach "
                + "FROM dbo.BaoGia g JOIN dbo.BaoCaoKiemTra b ON b.MaBaoCao=g.MaBaoCao" + JOIN_PHIEU
                + "WHERE p.MaNhanVienKiemTra=? "
                + "AND (g.MaBaoGia LIKE ? OR p.MaPhieu LIKE ? OR x.BienSo LIKE ?) "
                + "ORDER BY g.NgayLap DESC,g.MaBaoGia DESC OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY";
        Map<String, BaoGia> ds = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            for (int i = 2; i <= 4; i++) {
                ps.setNString(i, "%" + khoa.trim() + "%");
            }
            ps.setInt(5, Math.max(0, trang - 1) * 10);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BaoGia baoGia = docDauBaoGia(rs);
                    ds.put(baoGia.getMaBaoGia(), baoGia);
                }
            }
            ganChiTietTrang(c, ds);
        }
        return new ArrayList<>(ds.values());
    }

    // Đọc chi tiết của cả trang một lần; tổng và VAT vẫn do entity tính theo từng dòng.
    private void ganChiTietTrang(Connection c, Map<String, BaoGia> ds) throws SQLException {
        if (ds.isEmpty()) return;
        String dauHoi = String.join(",", Collections.nCopies(ds.size(), "?"));
        String sql = "SELECT g.MaBaoGia,ct.MaChiTietBG,ct.MaDichVu,ct.MaPhuTung,ct.MaKyNangYeuCau,ct.TenHangMuc,ct.DonViTinh,"
                + "ct.SoLuong,ct.DonGia,ct.DaChon,ct.ThueSuatVAT,d.TenDichVu,d.ThoiGianDuKienPhut,p.DuongDanAnh "
                + "FROM dbo.ChiTietBaoGia ct JOIN dbo.BaoGia g ON g.MaBaoGia=ct.MaBaoGia "
                + "LEFT JOIN dbo.DichVu d ON d.MaDichVu=ct.MaDichVu "
                + "LEFT JOIN dbo.PhuTung p ON p.MaPhuTung=ct.MaPhuTung "
                + "WHERE g.MaBaoGia IN (" + dauHoi + ") ORDER BY g.MaBaoGia,ct.MaChiTietBG";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            for (String ma : ds.keySet()) ps.setString(i++, ma);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BaoGia baoGia = ds.get(rs.getString("MaBaoGia"));
                    baoGia.themChiTiet(docDongBaoGia(rs, baoGia));
                }
            }
        }
    }

    public int demBaoGia(String khoa) throws SQLException {
        quyen();
        String maNhanVien = SessionNguoiDung.getMaNhanVien();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return demBaoGia(c, khoa, maNhanVien);
        }
    }

    private int demBaoGia(Connection c, String khoa, String maNhanVien) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM dbo.BaoGia g JOIN dbo.PhieuTiepNhan p ON p.MaPhieu=g.MaPhieuTiepNhan "
                + "JOIN dbo.Xe x ON x.MaXe=p.MaXe WHERE p.MaNhanVienKiemTra=? "
                + "AND (g.MaBaoGia LIKE ? OR p.MaPhieu LIKE ? OR x.BienSo LIKE ?)")) {
            ps.setString(1, maNhanVien);
            for (int i = 2; i <= 4; i++) {
                ps.setNString(i, "%" + khoa.trim() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public BaoGia timTheoMa(String ma) throws SQLException {
        quyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return docBaoGia(c, ma);
        }
    }

    private static final String SELECT_PHAN_CONG = "SELECT ct.MaChiTietSC,ct.MaDichVu,d.TenDichVu,"
            + "ct.MaKyNangYeuCau,k.TenKyNang,ct.MaThoThucHien,n.HoTen AS TenTho,"
            + "ct.TrangThaiPhanCong,ct.TrangThaiSua,ct.ThoiDiemDuKienBatDau,ct.ThoiDiemDuKienXong "
            + "FROM dbo.ChiTietSuaChua ct JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC=ct.MaPhieuSC "
            + "JOIN dbo.PhieuTiepNhan t ON t.MaPhieu=sc.MaPhieuTiepNhan "
            + "LEFT JOIN dbo.DichVu d ON d.MaDichVu=ct.MaDichVu "
            + "LEFT JOIN dbo.KyNang k ON k.MaKyNang=ct.MaKyNangYeuCau "
            + "LEFT JOIN dbo.NhanVien n ON n.MaNhanVien=ct.MaThoThucHien ";

    /** Chỉ công chính của đúng phiên bản đã phát hành lệnh; bản chưa chốt trả danh sách rỗng. */
    public List<PhanCongDichVu> layPhanCongBaoGia(String maBaoGia) throws SQLException {
        quyen();
        String ma = maPhanCongBatBuoc(maBaoGia);
        return docPhanCong(SELECT_PHAN_CONG
                + "WHERE sc.MaBaoGia=? AND ct.LaPhatSinh=0 AND ct.MaPhatSinh IS NULL "
                + "AND t.MaNhanVienKiemTra=? ORDER BY ct.MaDichVu,ct.MaChiTietSC", ma);
    }

    /** Không lẫn công chính hoặc đề xuất khác dù cùng dịch vụ; đối chiếu cả lệnh sở hữu. */
    public List<PhanCongDichVu> layPhanCongPhatSinh(String maPhatSinh) throws SQLException {
        quyen();
        String ma = maPhanCongBatBuoc(maPhatSinh);
        return docPhanCong(SELECT_PHAN_CONG
                + "JOIN dbo.DeXuatPhatSinh p ON p.MaPhatSinh=ct.MaPhatSinh AND p.MaPhieuSC=ct.MaPhieuSC "
                + "WHERE ct.MaPhatSinh=? AND ct.LaPhatSinh=1 AND t.MaNhanVienKiemTra=? "
                + "ORDER BY ct.MaDichVu,ct.MaChiTietSC", ma);
    }

    private String maPhanCongBatBuoc(String ma) {
        if (ma == null || ma.isBlank()) {
            throw new IllegalArgumentException("Mã báo giá hoặc phát sinh không được để trống.");
        }
        return ma.trim();
    }

    /** Quan hệ là projection mã/tên thật; giữ null nếu chưa có kỹ năng hoặc thợ. */
    private List<PhanCongDichVu> docPhanCong(String sql, String ma) throws SQLException {
        List<PhanCongDichVu> ds = new ArrayList<>();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ma);
            ps.setString(2, SessionNguoiDung.getMaNhanVien());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DichVu dv = null;
                    if (rs.getString("MaDichVu") != null) {
                        dv = new DichVu();
                        dv.setMaDichVu(rs.getString("MaDichVu"));
                        if (rs.getString("TenDichVu") != null) dv.setTenDichVu(rs.getString("TenDichVu"));
                    }
                    KyNang kyNang = null;
                    if (rs.getString("MaKyNangYeuCau") != null) {
                        kyNang = new KyNang();
                        kyNang.setMaKyNang(rs.getString("MaKyNangYeuCau"));
                        if (rs.getString("TenKyNang") != null) kyNang.setTenKyNang(rs.getString("TenKyNang"));
                    }
                    NhanVien tho = null;
                    if (rs.getString("MaThoThucHien") != null) {
                        tho = new NhanVien();
                        tho.setMaNhanVien(rs.getString("MaThoThucHien"));
                        if (rs.getString("TenTho") != null) tho.setHoTen(rs.getString("TenTho"));
                    }
                    Timestamp batDau = rs.getTimestamp("ThoiDiemDuKienBatDau");
                    Timestamp xong = rs.getTimestamp("ThoiDiemDuKienXong");
                    ds.add(new PhanCongDichVu(rs.getString("MaChiTietSC"), dv, kyNang, tho,
                            rs.getString("TrangThaiPhanCong"), rs.getString("TrangThaiSua"),
                            batDau == null ? null : batDau.toLocalDateTime(), xong == null ? null : xong.toLocalDateTime()));
                }
            }
        }
        return ds;
    }

    /** Mở đúng phiên bản gần nhất của hồ sơ thuộc người kiểm tra đang đăng nhập. */
    public BaoGia timMoiNhatTheoPhieu(String maPhieu) throws SQLException {
        quyen();
        String sql = "SELECT TOP (1) g.MaBaoGia FROM dbo.BaoGia g "
                + "JOIN dbo.PhieuTiepNhan p ON p.MaPhieu=g.MaPhieuTiepNhan "
                + "WHERE p.MaPhieu=? AND p.MaNhanVienKiemTra=? ORDER BY g.NgayLap DESC,g.PhienBan DESC,g.MaBaoGia DESC";
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maPhieu);
            ps.setString(2, SessionNguoiDung.getMaNhanVien());
            String ma = null;
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ma = rs.getString(1);
                }
            }
            return ma == null ? null : docBaoGia(c, ma);
        }
    }

    public String timPhieuTuLienKet(String maLienKet) throws SQLException {
        quyen();
        String sql = "SELECT p.MaPhieu FROM dbo.PhieuTiepNhan p WHERE p.MaNhanVienKiemTra=? AND "
                + "(p.MaPhieu=? OR EXISTS(SELECT 1 FROM dbo.BaoGia g WHERE g.MaPhieuTiepNhan=p.MaPhieu AND g.MaBaoGia=?) "
                + "OR EXISTS(SELECT 1 FROM dbo.BaoCaoKiemTra b WHERE b.MaPhieuTiepNhan=p.MaPhieu AND b.MaBaoCao=?))";
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, SessionNguoiDung.getMaNhanVien());
            for (int i = 2; i <= 4; i++) {
                ps.setString(i, maLienKet);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        }
        throw new IllegalArgumentException("Không tìm thấy hồ sơ báo giá thuộc phân công của bạn từ liên kết này.");
    }

    public BaoCaoKiemTra layCanCuTheoPhieu(String maPhieu) throws SQLException {
        quyen();
        String sql = "SELECT " + COT_PHIEU + "b.MaBaoCao,b.NguoiKiemTra,b.KetLuanChung "
                + "FROM dbo.BaoCaoKiemTra b" + JOIN_PHIEU
                + "WHERE p.MaPhieu=? AND p.MaNhanVienKiemTra=? AND b.TrangThai='HOAN_TAT' "
                + "AND p.TrangThaiHoSo='CHO_BAO_GIA' "
                + "AND NOT EXISTS(SELECT 1 FROM dbo.BaoGia g WHERE g.MaBaoCao=b.MaBaoCao)";
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maPhieu);
            ps.setString(2, SessionNguoiDung.getMaNhanVien());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return docBaoCao(rs);
                }
            }
        }
        throw new IllegalArgumentException("Hồ sơ chưa có báo cáo hoàn tất để lập giá hoặc không thuộc phân công của bạn.");
    }

    public List<DichVu> layDichVu() throws SQLException {
        quyen();
        List<DichVu> ds = new ArrayList<>();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan(); PreparedStatement ps = c.prepareStatement(
                "SELECT d.MaDichVu,d.TenDichVu,d.NhomDichVu,d.DonViTinh,d.DonGia,d.ThoiGianDuKienPhut,"
                + "d.MaKyNang,k.TenKyNang,d.ThueSuatVAT FROM dbo.DichVu d JOIN dbo.KyNang k ON k.MaKyNang=d.MaKyNang "
                + "WHERE d.HoatDong=1 ORDER BY d.TenDichVu"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ds.add(new DichVu(rs.getString(1), rs.getString(2), rs.getString(3),
                        new KyNang(rs.getString(7), rs.getString(8), ""), rs.getString(4), rs.getLong(5), rs.getInt(6), "", true,
                        DocThueSuatVAT.doc(rs, 9)));
            }
        }
        return ds;
    }

    /** Mỗi lần lưu chỉnh sửa tạo phiên bản mới, không sửa đè nội dung đã trình bày cho khách. */
    public BaoGia luu(BaoCaoKiemTra baoCao, BaoGia coSo, List<ChiTietBaoGia> dong, int phut) throws SQLException {
        quyen();
        kiemTraDong(dong, phut);
        if (baoCao == null || baoCao.getMaBaoCaoKT() == null) {
            throw new IllegalArgumentException("Chưa chọn báo cáo kiểm tra.");
        }
        String ma;
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection c = ConnectDB.getInstance().getConnection();
            boolean tuDong = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                khoaPhieu(c, baoCao.getPhieu().getMaPhieu());
                String sql = "SELECT MaBaoCao FROM dbo.BaoCaoKiemTra WITH(UPDLOCK,HOLDLOCK) "
                        + "WHERE MaBaoCao=? AND MaPhieuTiepNhan=? AND TrangThai='HOAN_TAT'";
                if (!tonTai(c, sql, baoCao.getMaBaoCaoKT(), baoCao.getPhieu().getMaPhieu())) {
                    throw new IllegalStateException("Báo cáo chưa hoàn tất hoặc không còn thuộc hồ sơ.");
                }
                String goc;
                int phien = 1;
                if (coSo == null) {
                    if (tonTai(c, "SELECT MaBaoGia FROM dbo.BaoGia WITH(UPDLOCK,HOLDLOCK) WHERE MaBaoCao=?", baoCao.getMaBaoCaoKT())) {
                        throw new IllegalStateException("Báo cáo đã có báo giá; tải lại để mở đúng phiên bản.");
                    }
                    goc = SinhMaUtil.sinhMaMoi(c, "BaoGia", "MaBaoGiaGoc", "BG-", 4);
                } else {
                    BaoGia hienTai = khoaBaoGia(c, coSo);
                    if (!hienTai.getBaoCaoKiemTra().getMaBaoCaoKT().equals(baoCao.getMaBaoCaoKT())) {
                        throw new IllegalStateException("Báo cáo không khớp phiên bản cơ sở.");
                    }
                    goc = hienTai.getMaBaoGiaGoc();
                    phien = hienTai.getPhienBan() + 1;
                    ghi(c, "UPDATE dbo.BaoGia SET TrangThai='YEU_CAU_SUA' WHERE MaBaoGia=?", hienTai.getMaBaoGia());
                }
                kiemTraDanhMuc(c, dong);
                kiemTraTonKhiLuu(c, dong);
                ma = goc + "-V" + phien;
                ghi(c, "INSERT dbo.BaoGia(MaBaoGia,MaBaoGiaGoc,PhienBan,MaBaoCao,MaPhieuTiepNhan,NguoiLap,"
                        + "ThoiGianDuKienPhut,TrangThai) VALUES(?,?,?,?,?,?,?,'CHO_KHACH_DUYET')",
                        ma, goc, phien, baoCao.getMaBaoCaoKT(), baoCao.getPhieu().getMaPhieu(), SessionNguoiDung.getMaNhanVien(), phut);
                for (ChiTietBaoGia d : dong) {
                    ghi(c, "INSERT dbo.ChiTietBaoGia(MaChiTietBG,MaBaoGia,LoaiHangMuc,MaDichVu,MaPhuTung,"
                            + "MaKyNangYeuCau,TenHangMuc,DonViTinh,SoLuong,DonGia,DaChon,ThueSuatVAT) VALUES(?,?,?,?,?,?,?,?,?,?,1,?)",
                            SinhMaUtil.sinhMaMoi(c, "ChiTietBaoGia", "MaChiTietBG", "CTBG-", 4), ma, d.getLoai(),
                            d.getDichVu().getMaDichVu(), d.getPhuTung() == null ? null : d.getPhuTung().getMaPhuTung(),
                            d.getDichVu().getKyNang().getMaKyNang(), d.getTenHangMuc(), d.getDonViTinh(), d.getSoLuong(), d.getDonGia(),
                            d.getThueSuatVAT());
                }
                ghi(c, "UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo='CHO_DUYET_GIA' WHERE MaPhieu=?", baoCao.getPhieu().getMaPhieu());
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
            finally {
                c.setAutoCommit(tuDong);
            }
        }
        return timTheoMa(ma);
    }

    /** Đọc tồn hiện tại để form đối chiếu trước khi lưu, chưa giữ chỗ vật tư. */
    public java.util.Map<String, Double> layTonKhaDung(List<ChiTietBaoGia> dong) throws SQLException {
        quyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return docTonKhaDung(c, dong, false);
        }
    }

    /** Phân biệt tồn vừa đổi để giao diện tải lại và sửa đúng ô số lượng. */
    public static class TonKhoThayDoiException extends IllegalStateException {
        private static final long serialVersionUID = 1L;
        public TonKhoThayDoiException(String thongBao) {
            super(thongBao);
        }
    }

    private java.util.Map<String, Double> docTonKhaDung(Connection c, List<ChiTietBaoGia> dong,
                                                       boolean khoa) throws SQLException {
        java.util.Map<String, Double> ton = new java.util.LinkedHashMap<>();
        String sql = "SELECT SoLuongTon-SoLuongGiuCho FROM dbo.PhuTung "
                + (khoa ? "WITH(UPDLOCK,HOLDLOCK) " : "") + "WHERE MaPhuTung=? AND HoatDong=1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (ChiTietBaoGia d : dong) {
                if (d.getPhuTung() == null) {
                    continue;
                }
                String ma = d.getPhuTung().getMaPhuTung();
                if (ton.containsKey(ma)) {
                    continue;
                }
                ps.setString(1, ma);
                try (ResultSet rs = ps.executeQuery()) {
                    ton.put(ma, rs.next() ? Math.max(0, rs.getDouble(1)) : 0.0);
                }
            }
        }
        return ton;
    }

    private void kiemTraTonKhiLuu(Connection c, List<ChiTietBaoGia> dong) throws SQLException {
        java.util.Map<String, Double> conLai = docTonKhaDung(c, dong, true);
        for (ChiTietBaoGia d : dong) {
            if (d.getPhuTung() == null) {
                continue;
            }
            String ma = d.getPhuTung().getMaPhuTung();
            double ton = conLai.getOrDefault(ma, 0.0);
            if (d.getSoLuong() > ton + 0.000001) {
                throw new TonKhoThayDoiException(d.getTenHangMuc()
                        + ": tồn khả dụng vừa thay đổi, chỉ còn " + ton + " " + d.getDonViTinh()
                        + ". Kiểm tra lại số lượng rồi lưu lại.");
            }
            conLai.put(ma, Math.max(0, ton - d.getSoLuong()));
        }
    }

    /** Chốt giá, giữ kho và phát hành đúng một lệnh trong cùng transaction. */
    public List<String> chot(BaoGia daDoc, Set<String> maDuocChon, String ghiChu, boolean tuChoi) throws SQLException {
        quyen();
        if (daDoc == null) {
            throw new IllegalArgumentException("Chọn báo giá cần chốt.");
        }
        ghiChu = chuanHoaGhiChuKhach(ghiChu);
        List<String> ketQua = new ArrayList<>();
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection c = ConnectDB.getInstance().getConnection();
            boolean tuDong = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                BaoGia nguon = docBaoGia(c, daDoc.getMaBaoGia());
                khoaPhieu(c, nguon.getPhieuTiepNhan().getMaPhieu());
                BaoGia bg = khoaBaoGia(c, daDoc);
                Set<String> chon = maDuocChon == null ? Set.of() : maDuocChon;
                if (tuChoi) {
                    ghi(c, "UPDATE dbo.BaoGia SET TrangThai='TU_CHOI',ThoiDiemChot=SYSDATETIME(),GhiChuKhach=? WHERE MaBaoGia=?",
                            ghiChu, bg.getMaBaoGia());
                    ghi(c, "UPDATE dbo.ChiTietBaoGia SET DaChon=0 WHERE MaBaoGia=?", bg.getMaBaoGia());
                    ghi(c, "UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo='DA_HUY' WHERE MaPhieu=?",
                            bg.getPhieuTiepNhan().getMaPhieu());
                    thongBaoLeTan(c, bg.getPhieuTiepNhan().getMaPhieu());
                    ketQua.add("Khách từ chối: đã đóng/hủy hồ sơ và báo lễ tân trả xe miễn phí kiểm tra ban đầu.");
                } else {
                    List<ChiTietBaoGia> dong = bg.getChiTiet();
                    kiemTraLuaChon(dong, chon);
                    List<ChiTietBaoGia> dongChon = new ArrayList<>();
                    for (ChiTietBaoGia d : dong) {
                        if (chon.contains(d.getMaChiTiet())) {
                            dongChon.add(d);
                        }
                    }
                    kiemTraDanhMuc(c, dongChon);
                    for (ChiTietBaoGia d : dong) {
                        boolean daChon = chon.contains(d.getMaChiTiet());
                        d.setDaChon(daChon);
                        ghi(c, "UPDATE dbo.ChiTietBaoGia SET DaChon=? WHERE MaChiTietBG=? AND MaBaoGia=?",
                                daChon, d.getMaChiTiet(), bg.getMaBaoGia());
                        if (daChon && d.getPhuTung() != null) {
                            if (ghi(c, "UPDATE dbo.PhuTung SET SoLuongGiuCho=SoLuongGiuCho+? "
                                    + "WHERE MaPhuTung=? AND HoatDong=1 AND SoLuongTon-SoLuongGiuCho>=?",
                                    d.getSoLuong(), d.getPhuTung().getMaPhuTung(), d.getSoLuong()) != 1) {
                                throw new IllegalStateException("Tồn khả dụng không đủ: " + d.getTenHangMuc());
                            }
                        }
                    }
                    String sc = SinhMaUtil.sinhMaMoi(c, "PhieuSuaChua", "MaPhieuSC", "SC-", 4);
                    LocalDateTime bayGio = LocalDateTime.now();
                    ghi(c, "INSERT dbo.PhieuSuaChua(MaPhieuSC,MaPhieuTiepNhan,MaBaoGia,HanHoanThanh) VALUES(?,?,?,?)",
                            sc, bg.getPhieuTiepNhan().getMaPhieu(), bg.getMaBaoGia(), Timestamp.valueOf(bayGio.plusMinutes(bg.getThoiGianDuKienPhut())));
                    ghi(c, "UPDATE dbo.PheDuyetNgoaiLe SET MaPhieuSC=? WHERE MaPhieuTiepNhan=? AND MaPhieuSC IS NULL",
                            sc, bg.getPhieuTiepNhan().getMaPhieu());
                    LocalDateTime han = bayGio;
                    for (ChiTietBaoGia d : dong) {
                        if (!d.isDaChon() || d.getPhuTung() != null) {
                            continue;
                        }
                        int phut = Math.max(1, (int) Math.ceil(d.getDichVu().getThoiGianDuKienPhut() * d.getSoLuong()));
                        LocalDateTime xong = phanCong(c, sc, d, phut, bayGio, ketQua);
                        if (xong.isAfter(han)) {
                            han = xong;
                        }
                    }
                    if (bayGio.plusMinutes(bg.getThoiGianDuKienPhut()).isAfter(han)) {
                        han = bayGio.plusMinutes(bg.getThoiGianDuKienPhut());
                    }
                    ghi(c, "UPDATE dbo.PhieuSuaChua SET HanHoanThanh=? WHERE MaPhieuSC=?", Timestamp.valueOf(han), sc);
                    ghi(c, "UPDATE dbo.BaoGia SET TrangThai=?,ThoiDiemChot=SYSDATETIME(),GhiChuKhach=? WHERE MaBaoGia=?",
                            chon.size() == dong.size() ? "DA_DUYET_TOAN_PHAN" : "DA_DUYET_MOT_PHAN", ghiChu, bg.getMaBaoGia());
                    ghi(c, "UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo='DANG_SUA_CHUA' WHERE MaPhieu=?", bg.getPhieuTiepNhan().getMaPhieu());
                    ketQua.add(0, "Đã phát hành " + sc + ". Vật tư đã được giữ chỗ và sẽ tự động ghi nhận cấp khi thợ bắt đầu từng hạng mục.");
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            }
            finally {
                c.setAutoCommit(tuDong);
            }
        }
        return ketQua;
    }

    /** Ô xác nhận đã bỏ khỏi form; ghi chú cũ vẫn được giữ khi chốt/từ chối. */
    private static String chuanHoaGhiChuKhach(String ghiChu) {
        if (ghiChu != null && ghiChu.length() > 1000) {
            throw new IllegalArgumentException("Ghi chú khách tối đa 1000 ký tự.");
        }
        return ghiChu == null ? "" : ghiChu.trim();
    }

    public static void kiemTraDong(List<ChiTietBaoGia> ds, int phut) {
        if (ds == null || ds.isEmpty() || phut <= 0 || phut > 525600) {
            throw new IllegalArgumentException("Cần hạng mục và tổng thời gian từ 1 đến 525600 phút.");
        }
        Set<String> dichVu = new HashSet<>();
        long tong = 0;
        for (ChiTietBaoGia d : ds) {
            if (d == null || d.getDichVu() == null || d.getDichVu().getKyNang() == null) {
                throw new IllegalArgumentException("Mỗi dòng phải gắn với dịch vụ và kỹ năng.");
            }
            if (d.getPhuTung() == null && !dichVu.add(d.getDichVu().getMaDichVu())) {
                throw new IllegalArgumentException("Dịch vụ trùng; hãy chỉnh số lượng trên một dòng.");
            }
            tong = Math.addExact(tong, d.getThanhTien());
        }
        if (dichVu.isEmpty()) {
            throw new IllegalArgumentException("Cần ít nhất một dịch vụ thực hiện.");
        }
        for (ChiTietBaoGia d : ds) {
            if (d.getPhuTung() != null && !dichVu.contains(d.getDichVu().getMaDichVu())) {
                throw new IllegalArgumentException("Vật tư phải đi kèm dịch vụ trong báo giá.");
            }
        }
    }

    public static void kiemTraLuaChon(List<ChiTietBaoGia> ds, Set<String> chon) {
        Set<String> ma = new HashSet<>();
        Set<String> dichVu = new HashSet<>();
        for (ChiTietBaoGia d : ds) {
            ma.add(d.getMaChiTiet());
            if (chon.contains(d.getMaChiTiet()) && d.getPhuTung() == null) {
                dichVu.add(d.getDichVu().getMaDichVu());
            }
        }
        if (dichVu.isEmpty() || !ma.containsAll(chon)) {
            throw new IllegalArgumentException("Chọn ít nhất một dịch vụ hợp lệ khách đồng ý.");
        }
        for (ChiTietBaoGia d : ds) {
            if (chon.contains(d.getMaChiTiet()) && d.getPhuTung() != null
                    && (d.getDichVu() == null || !dichVu.contains(d.getDichVu().getMaDichVu()))) {
                throw new IllegalArgumentException("Vật tư được chọn phải có dịch vụ tương ứng được duyệt.");
            }
        }
    }

    LocalDateTime phanCong(Connection c, String maSC, ChiTietBaoGia d, int phut,
                                   LocalDateTime bayGio, List<String> ketQua) throws SQLException {
        return phanCong(c, maSC, d, phut, bayGio, ketQua, null);
    }

    LocalDateTime phanCong(Connection c, String maSC, ChiTietBaoGia d, int phut,
                          LocalDateTime bayGio, List<String> ketQua, String maPhatSinh) throws SQLException {
        String sql = "SELECT n.MaNhanVien,n.HoTen FROM dbo.NhanVien n WITH(UPDLOCK,HOLDLOCK) "
                + "JOIN dbo.TaiKhoan t WITH(UPDLOCK,HOLDLOCK) ON t.MaNhanVien=n.MaNhanVien "
                + "JOIN dbo.NhanVienKyNang k ON k.MaNhanVien=n.MaNhanVien "
                + "WHERE n.TrangThai='DANG_LAM' AND t.HoatDong=1 AND t.VaiTro='NHAN_VIEN_SUA_CHUA' "
                + "AND k.MaKyNang=? ORDER BY n.MaNhanVien";
        List<NhanVien> ds = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, d.getDichVu().getKyNang().getMaKyNang());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(new NhanVien(rs.getString(1), rs.getString(2)));
                }
            }
        }
        NhanVien chon = null;
        LocalDateTime lucChon = null;
        for (NhanVien nv : ds) {
            LocalDateTime ranh = bayGio;
            try (PreparedStatement ps = c.prepareStatement("SELECT ThoiDiemDuKienXong,ThoiGianDuKienPhut "
                    + "FROM dbo.ChiTietSuaChua WITH(UPDLOCK,HOLDLOCK) WHERE MaThoThucHien=? "
                    + "AND TrangThaiSua<>'HOAN_THANH' ORDER BY ThoiDiemDuKienXong,MaChiTietSC")) {
                ps.setString(1, nv.getMaNhanVien());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Timestamp t = rs.getTimestamp(1);
                        LocalDateTime xong = t == null ? bayGio : t.toLocalDateTime();
                        ranh = xong.isAfter(ranh) ? xong : ranh.plusMinutes(Math.max(1, rs.getInt(2)));
                    }
                }
            }
            if (lucChon == null || ranh.isBefore(lucChon)) {
                chon = nv;
                lucChon = ranh;
            }
        }
        if (chon == null) {
            throw new IllegalStateException("Chưa có thợ hoạt động đủ kỹ năng cho " + d.getTenHangMuc() + ". Liên hệ quản lý.");
        }
        String ma = SinhMaUtil.sinhMaMoi(c, "ChiTietSuaChua", "MaChiTietSC", "CTSC-", 4);
        LocalDateTime xong = lucChon.plusMinutes(phut);
        boolean cho = lucChon.isAfter(bayGio);
        ghi(c, "INSERT dbo.ChiTietSuaChua(MaChiTietSC,MaPhieuSC,MaDichVu,MaKyNangYeuCau,TenHangMuc,"
                + "DonGiaCong,ThoiGianDuKienPhut,MaThoThucHien,TrangThaiPhanCong,ThoiDiemDuKienBatDau,ThoiDiemDuKienXong,MaPhatSinh,LaPhatSinh) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)", ma, maSC, d.getDichVu().getMaDichVu(), d.getDichVu().getKyNang().getMaKyNang(),
                d.getTenHangMuc(), d.getTienTruocThue(), phut, chon.getMaNhanVien(), cho ? "HANG_CHO" : "DA_GIAO",
                Timestamp.valueOf(lucChon), Timestamp.valueOf(xong), maPhatSinh, maPhatSinh != null);
        new ThongBaoDAO().taoThongBao(c, chon.getMaNhanVien(), "Hạng mục mới " + ma,
                d.getTenHangMuc(), cho ? "HANG_CHO" : "SUA_CHUA", ma);
        ketQua.add(d.getTenHangMuc() + " · " + chon.getHoTen() + " · " + (cho ? "Hàng chờ" : "Đã giao")
                + " · " + lucChon + " → " + xong);
        return xong;
    }

    private void kiemTraDanhMuc(Connection c, List<ChiTietBaoGia> ds) throws SQLException {
        for (ChiTietBaoGia d : ds) {
            if (d.getDichVu() == null || !tonTai(c, "SELECT MaDichVu FROM dbo.DichVu WHERE MaDichVu=? AND HoatDong=1 AND MaKyNang=?",
                    d.getDichVu().getMaDichVu(), d.getDichVu().getKyNang().getMaKyNang())) {
                throw new IllegalStateException("Dịch vụ đã ngừng hoạt động hoặc kỹ năng thay đổi; tải lại danh mục.");
            }
            if (d.getPhuTung() != null && !tonTai(c, "SELECT MaPhuTung FROM dbo.PhuTung WHERE MaPhuTung=? AND HoatDong=1 AND DonViTinh=?",
                    d.getPhuTung().getMaPhuTung(), d.getDonViTinh())) {
                throw new IllegalStateException("Vật tư đã thay đổi hoặc ngừng sử dụng.");
            }
        }
    }

    private void khoaPhieu(Connection c, String ma) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT TrangThaiHoSo FROM dbo.PhieuTiepNhan WITH(UPDLOCK,HOLDLOCK) "
                + "WHERE MaPhieu=? AND MaNhanVienKiemTra=?")) {
            ps.setString(1, ma);
            ps.setString(2, SessionNguoiDung.getMaNhanVien());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !("CHO_BAO_GIA".equals(rs.getString(1)) || "CHO_DUYET_GIA".equals(rs.getString(1)))) {
                    throw new IllegalStateException("Hồ sơ không thuộc bạn hoặc đã chuyển bước; hãy tải lại.");
                }
            }
        }
        if (tonTai(c, "SELECT MaPhieuSC FROM dbo.PhieuSuaChua WITH(UPDLOCK,HOLDLOCK) WHERE MaPhieuTiepNhan=?", ma)) {
            throw new IllegalStateException("Hồ sơ đã có lệnh sửa chữa; không phát hành thêm từ báo giá này.");
        }
    }

    private BaoGia khoaBaoGia(Connection c, BaoGia daDoc) throws SQLException {
        if (daDoc == null) {
            throw new IllegalArgumentException("Chưa chọn báo giá.");
        }
        if (tonTai(c, "SELECT MaBaoGia FROM dbo.BaoGia WITH(UPDLOCK,HOLDLOCK) WHERE MaBaoGiaGoc=? AND PhienBan>?",
                daDoc.getMaBaoGiaGoc(), daDoc.getPhienBan())) {
            throw new IllegalStateException("Đã có phiên bản mới hơn; hãy tải lại.");
        }
        BaoGia hienTai = docBaoGia(c, daDoc.getMaBaoGia());
        if (!"CHO_KHACH_DUYET".equals(hienTai.getTrangThai()) || !cungNoiDung(hienTai, daDoc)) {
            throw new IllegalStateException("Báo giá đã thay đổi hoặc đã chốt; hãy tải lại.");
        }
        return hienTai;
    }

    private boolean cungNoiDung(BaoGia a, BaoGia b) {
        if (!Objects.equals(a.getTrangThai(), b.getTrangThai()) || a.getPhienBan() != b.getPhienBan()
                || !Objects.equals(a.getMaBaoGiaGoc(), b.getMaBaoGiaGoc())
                || !Objects.equals(a.getBaoCaoKiemTra().getMaBaoCaoKT(), b.getBaoCaoKiemTra().getMaBaoCaoKT())
                || !Objects.equals(a.getPhieuTiepNhan().getMaPhieu(), b.getPhieuTiepNhan().getMaPhieu())
                || a.getThoiGianDuKienPhut() != b.getThoiGianDuKienPhut() || a.getChiTiet().size() != b.getChiTiet().size()) {
            return false;
        }
        for (int i = 0; i < a.getChiTiet().size(); i++) {
            ChiTietBaoGia x = a.getChiTiet().get(i), y = b.getChiTiet().get(i);
            if (!Objects.equals(x.getMaChiTiet(), y.getMaChiTiet()) || x.getSoLuong() != y.getSoLuong()
                    || x.getDonGia() != y.getDonGia() || x.getThueSuatVAT() != y.getThueSuatVAT()
                    || !x.getTenHangMuc().equals(y.getTenHangMuc())
                    || x.isDaChon() != y.isDaChon() || !Objects.equals(x.getDonViTinh(), y.getDonViTinh())
                    || !Objects.equals(x.getDichVu(), y.getDichVu()) || !Objects.equals(x.getPhuTung(), y.getPhuTung())) {
                return false;
            }
        }
        return true;
    }

    private BaoGia docBaoGia(Connection c, String ma) throws SQLException {
        String sql = "SELECT " + COT_PHIEU + "b.MaBaoCao,b.NguoiKiemTra,b.KetLuanChung,g.MaBaoGia,g.MaBaoGiaGoc,"
                + "g.PhienBan,g.NguoiLap,g.ThoiGianDuKienPhut,g.NgayLap,g.TrangThai,g.ThoiDiemChot,g.GhiChuKhach "
                + "FROM dbo.BaoGia g JOIN dbo.BaoCaoKiemTra b ON b.MaBaoCao=g.MaBaoCao" + JOIN_PHIEU
                + "WHERE g.MaBaoGia=? AND p.MaNhanVienKiemTra=?";
        BaoGia bg;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ma);
            ps.setString(2, SessionNguoiDung.getMaNhanVien());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Báo giá không tồn tại hoặc không thuộc bạn.");
                }
                BaoCaoKiemTra bc = docBaoCao(rs);
                Timestamp chot = rs.getTimestamp("ThoiDiemChot");
                bg = new BaoGia(ma, rs.getString("MaBaoGiaGoc"), rs.getInt("PhienBan"), bc, bc.getPhieu(),
                        new NhanVien(rs.getString("NguoiLap"), rs.getString("NguoiLap")), rs.getInt("ThoiGianDuKienPhut"),
                        rs.getTimestamp("NgayLap").toLocalDateTime(), rs.getString("TrangThai"),
                        chot == null ? null : chot.toLocalDateTime(), rs.getString("GhiChuKhach"));
            }
        }
        sql = "SELECT ct.MaChiTietBG,ct.MaDichVu,ct.MaPhuTung,ct.MaKyNangYeuCau,ct.TenHangMuc,ct.DonViTinh,"
                + "ct.SoLuong,ct.DonGia,ct.DaChon,ct.ThueSuatVAT,d.TenDichVu,d.ThoiGianDuKienPhut,p.DuongDanAnh,"
                + "p.LoaiSanPham,p.HangSanXuat,d.NhomDichVu "
                + "FROM dbo.ChiTietBaoGia ct LEFT JOIN dbo.DichVu d ON d.MaDichVu=ct.MaDichVu "
                + "LEFT JOIN dbo.PhuTung p ON p.MaPhuTung=ct.MaPhuTung WHERE ct.MaBaoGia=? ORDER BY ct.MaChiTietBG";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ma);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DichVu dv = null;
                    if (rs.getString("MaDichVu") != null) {
                        dv = new DichVu();
                        dv.setMaDichVu(rs.getString("MaDichVu"));
                        dv.setTenDichVu(rs.getString("TenDichVu"));
                        if (rs.getString("NhomDichVu") != null) dv.setNhomDichVu(rs.getString("NhomDichVu"));
                        dv.setThoiGianDuKienPhut(Math.max(1, rs.getInt("ThoiGianDuKienPhut")));
                        if (rs.getString("MaKyNangYeuCau") != null) {
                            dv.setKyNang(new KyNang(rs.getString("MaKyNangYeuCau"), rs.getString("MaKyNangYeuCau"), ""));
                        }
                    }
                    PhuTung pt = null;
                    if (rs.getString("MaPhuTung") != null) {
                        pt = new PhuTung();
                        pt.setMaPhuTung(rs.getString("MaPhuTung"));
                        pt.setDuongDanAnh(rs.getString("DuongDanAnh"));
                        if (rs.getString("LoaiSanPham") != null) pt.setLoaiSanPham(rs.getString("LoaiSanPham"));
                        pt.setHangSanXuat(rs.getString("HangSanXuat"));
                    }
                    bg.themChiTiet(new ChiTietBaoGia(rs.getString("MaChiTietBG"), bg, dv, pt,
                            rs.getString("TenHangMuc"), rs.getString("DonViTinh"), rs.getDouble("SoLuong"), rs.getLong("DonGia"),
                            rs.getBoolean("DaChon"), DocThueSuatVAT.doc(rs, "ThueSuatVAT")));
                }
            }
        }
        return bg;
    }

    private BaoGia docDauBaoGia(ResultSet rs) throws SQLException {
        BaoCaoKiemTra bc = docBaoCao(rs);
        Timestamp chot = rs.getTimestamp("ThoiDiemChot");
        return new BaoGia(rs.getString("MaBaoGia"), rs.getString("MaBaoGiaGoc"), rs.getInt("PhienBan"), bc, bc.getPhieu(),
                new NhanVien(rs.getString("NguoiLap"), rs.getString("NguoiLap")), rs.getInt("ThoiGianDuKienPhut"),
                rs.getTimestamp("NgayLap").toLocalDateTime(), rs.getString("TrangThai"),
                chot == null ? null : chot.toLocalDateTime(), rs.getString("GhiChuKhach"));
    }

    private ChiTietBaoGia docDongBaoGia(ResultSet rs, BaoGia bg) throws SQLException {
        DichVu dv = null;
        if (rs.getString("MaDichVu") != null) {
            dv = new DichVu();
            dv.setMaDichVu(rs.getString("MaDichVu"));
            dv.setTenDichVu(rs.getString("TenDichVu"));
            dv.setThoiGianDuKienPhut(Math.max(1, rs.getInt("ThoiGianDuKienPhut")));
            if (rs.getString("MaKyNangYeuCau") != null) {
                dv.setKyNang(new KyNang(rs.getString("MaKyNangYeuCau"), rs.getString("MaKyNangYeuCau"), ""));
            }
        }
        PhuTung pt = null;
        if (rs.getString("MaPhuTung") != null) {
            pt = new PhuTung();
            pt.setMaPhuTung(rs.getString("MaPhuTung"));
            pt.setDuongDanAnh(rs.getString("DuongDanAnh"));
        }
        return new ChiTietBaoGia(rs.getString("MaChiTietBG"), bg, dv, pt,
                rs.getString("TenHangMuc"), rs.getString("DonViTinh"), rs.getDouble("SoLuong"), rs.getLong("DonGia"),
                rs.getBoolean("DaChon"), DocThueSuatVAT.doc(rs, "ThueSuatVAT"));
    }

    private BaoCaoKiemTra docBaoCao(ResultSet rs) throws SQLException {
        KhachHang kh = new KhachHang(rs.getString("MaKH"), rs.getString("HoTen"), rs.getString("SoDienThoai"));
        Xe xe = new Xe(rs.getString("MaXe"), kh, rs.getString("BienSo"), rs.getString("HangXe"), rs.getString("Model"));
        PhieuTiepNhan phieu = new PhieuTiepNhan(rs.getString("MaPhieu"), xe, rs.getLong("SoKm"), rs.getString("TinhTrangBanDau"),
                rs.getString("TaiSanGuiKem"), rs.getString("YeuCauKhachHang"), rs.getTimestamp("ThoiGianNhan").toLocalDateTime(), null, "DA_KIEM_TRA", null);
        return new BaoCaoKiemTra(rs.getString("MaBaoCao"), phieu, new NhanVien(rs.getString("NguoiKiemTra"), rs.getString("NguoiKiemTra")),
                phieu.getSoKm(), rs.getString("KetLuanChung"), true, List.of());
    }

    private void thongBaoLeTan(Connection c, String phieu) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT NguoiTiepNhan FROM dbo.PhieuTiepNhan WHERE MaPhieu=?")) {
            ps.setString(1, phieu);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    new ThongBaoDAO().taoThongBao(c, rs.getString(1), "Khách từ chối báo giá",
                            "Hồ sơ " + phieu + " đã hủy theo yêu cầu khách, mời trả xe miễn phí kiểm tra.",
                            "TIEP_NHAN", phieu);
                }
            }
        }
    }

    private boolean tonTai(Connection c, String sql, Object... giaTri) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            gan(ps, giaTri);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
    private int ghi(Connection c, String sql, Object... giaTri) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            gan(ps, giaTri);
            return ps.executeUpdate();
        }
    }
    private void gan(PreparedStatement ps, Object... giaTri) throws SQLException {
        for (int i = 0; i < giaTri.length; i++) {
            if (giaTri[i] instanceof String chu) {
                ps.setNString(i + 1, chu);
            } else if (giaTri[i] instanceof Long so) {
                ps.setLong(i + 1, so);
            } else {
                ps.setObject(i + 1, giaTri[i]);
            }
        }
    }
    private void quyen() {
        if (!SessionNguoiDung.daDangNhap() || !"NHAN_VIEN_KIEM_TRA".equals(SessionNguoiDung.getVaiTro())) {
            throw new SecurityException("Chỉ nhân viên kiểm tra được thao tác báo giá.");
        }
    }
}
