package dao;

import connectDB.ConnectDB;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import session.SessionNguoiDung;
import utils.SinhMaUtil;

/** Truy vấn danh sách và giao dịch xác nhận bàn giao xe. */
public class BanGiaoXeDAO {
    public static final int SO_DONG_MOI_TRANG = 10;

    public enum SapXepBanGiao {
        MOI_NHAT, LAU_NHAT
    }

    public record HoSoBanGiao(String maBanGiao, String maPhieuSC, String maPhieuTiepNhan,
            String maHoaDon, String tenKhachHang, String soDienThoai, String bienSo, String tenXe,
            String tinhTrangBanDau, String taiSanGuiKem, int tongHoaDon, long tongTien,
            LocalDateTime thoiDiemHoanTat, LocalDateTime thoiDiemSanSangBanGiao,
            String nguoiNhan, String soDienThoaiNguoiNhan, String nguoiGiao,
            String tinhTrangLucGiao, String taiSanDaTra, LocalDateTime thoiDiemGiao, String ghiChu) {
    }

    public record TrangBanGiao(int trang, int tongBanGhi, List<HoSoBanGiao> danhSach) { }

    public record KetQuaBanGiao(String maBanGiao, String maPhieuSC, String maHoaDon,
            LocalDateTime thoiDiemGiao) { }

    public TrangBanGiao layTrangChoBanGiao(String tuKhoa, int trang, SapXepBanGiao sapXep)
            throws SQLException {
        String mauTim = "%" + chuanHoa(tuKhoa) + "%";
        String dieuKien = nguonHoSoChoBanGiao()
                + " AND (sc.MaPhieuSC LIKE ? OR p.MaPhieu LIKE ? OR k.HoTen LIKE ? "
                + "OR k.SoDienThoai LIKE ? OR x.BienSo LIKE ? OR hdChon.MaHoaDon LIKE ?) ";
        String thuTu = sapXep == SapXepBanGiao.LAU_NHAT
                ? " ORDER BY mocSanSang.ThoiDiemSanSangBanGiao ASC, sc.MaPhieuSC ASC "
                : " ORDER BY mocSanSang.ThoiDiemSanSangBanGiao DESC, sc.MaPhieuSC DESC ";
        return docTrang(dieuKien, thuTu, mauTim, trang, false);
    }

    public TrangBanGiao layTrangDaBanGiao(String tuKhoa, int trang, SapXepBanGiao sapXep)
            throws SQLException {
        String mauTim = "%" + chuanHoa(tuKhoa) + "%";
        String dieuKien = nguonHoSoDaBanGiao()
                + " WHERE (bg.MaBanGiao LIKE ? OR sc.MaPhieuSC LIKE ? OR k.HoTen LIKE ? "
                + "OR k.SoDienThoai LIKE ? OR x.BienSo LIKE ? OR bg.MaHoaDon LIKE ?) ";
        String thuTu = sapXep == SapXepBanGiao.LAU_NHAT
                ? " ORDER BY bg.ThoiDiemGiao ASC, bg.MaBanGiao ASC "
                : " ORDER BY bg.ThoiDiemGiao DESC, bg.MaBanGiao DESC ";
        return docTrang(dieuKien, thuTu, mauTim, trang, true);
    }

    public int timTrangDaBanGiao(String maBanGiao, String tuKhoa, SapXepBanGiao sapXep)
            throws SQLException {
        String maCanTim = chuanHoa(maBanGiao);
        if (maCanTim.isEmpty())
            return 1;
        String mauTim = "%" + chuanHoa(tuKhoa) + "%";
        String thuTu = sapXep == SapXepBanGiao.LAU_NHAT
                ? "bg.ThoiDiemGiao ASC, bg.MaBanGiao ASC"
                : "bg.ThoiDiemGiao DESC, bg.MaBanGiao DESC";
        String sql = "WITH KetQua AS (SELECT bg.MaBanGiao, ROW_NUMBER() OVER (ORDER BY " + thuTu
                + ") AS STT " + nguonHoSoDaBanGiao()
                + " WHERE (bg.MaBanGiao LIKE ? OR sc.MaPhieuSC LIKE ? OR k.HoTen LIKE ? "
                + "OR k.SoDienThoai LIKE ? OR x.BienSo LIKE ? OR bg.MaHoaDon LIKE ?)) "
                + "SELECT STT FROM KetQua WHERE MaBanGiao = ?";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ganMauTim(ps, mauTim);
            ps.setString(7, maCanTim);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? ((rs.getInt("STT") - 1) / SO_DONG_MOI_TRANG) + 1 : 1;
            }
        }
    }

    public KetQuaBanGiao xacNhanBanGiao(String maPhieuSC, String nguoiGiao, String nguoiNhan,
            String soDienThoaiNguoiNhan,
            String tinhTrangLucGiao, String taiSanDaTra, String ghiChu) throws SQLException {
        String maPhieu = chuanHoa(maPhieuSC);
        String maNhanVien = chuanHoa(nguoiGiao);
        String tenNguoiNhan = chuanHoaKhoangTrang(nguoiNhan);
        String soDienThoai = chuanHoa(soDienThoaiNguoiNhan).replaceAll("[\\s-]", "");
        String tinhTrang = chuanHoa(tinhTrangLucGiao);
        String taiSan = chuanHoa(taiSanDaTra);
        String ghiChuChuan = chuanHoa(ghiChu);
        kiemTraDuLieuBanGiao(maPhieu, maNhanVien, tenNguoiNhan,
                soDienThoai, tinhTrang, taiSan, ghiChuChuan);
        if (!SessionNguoiDung.daDangNhap()
                || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())
                || !maNhanVien.equals(SessionNguoiDung.getMaNhanVien())) {
            throw new SecurityException("Chỉ tài khoản Lễ tân đang đăng nhập mới được xác nhận bàn giao xe.");
        }

        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            boolean tuDongCommitCu = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);
                ThongTinKhoa thongTin = khoaVaKiemTraDieuKien(conn, maPhieu, maNhanVien);
                String maBanGiao = SinhMaUtil.sinhMaMoi(conn, "BanGiaoXe", "MaBanGiao", "BGX-", 4);
                String sqlThem = "INSERT INTO dbo.BanGiaoXe (MaBanGiao, MaPhieuSC, MaHoaDon, "
                        + "NguoiGiao, NguoiNhan, SoDienThoaiNguoiNhan, TinhTrangLucGiao, "
                        + "TaiSanDaTra, ThoiDiemGiao, GhiChu) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATETIME(), ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlThem)) {
                    ps.setString(1, maBanGiao);
                    ps.setString(2, maPhieu);
                    ps.setString(3, thongTin.maHoaDon());
                    ps.setString(4, maNhanVien);
                    ps.setNString(5, tenNguoiNhan);
                    ps.setString(6, soDienThoai);
                    ps.setNString(7, tinhTrang);
                    ps.setNString(8, taiSan);
                    ps.setNString(9, ghiChuChuan);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE dbo.PhieuSuaChua SET TrangThai = 'DA_BAN_GIAO' "
                                + "WHERE MaPhieuSC = ? AND TrangThai IN ('DA_NGHIEM_THU', 'DA_THANH_TOAN')")) {
                    ps.setString(1, maPhieu);
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Trạng thái phiếu sửa chữa đã thay đổi, vui lòng tải lại.");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo = 'DA_BAN_GIAO' "
                                + "WHERE MaPhieu = ? AND TrangThaiHoSo <> 'DA_BAN_GIAO'")) {
                    ps.setString(1, thongTin.maPhieuTiepNhan());
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Không thể hoàn tất trạng thái hồ sơ tiếp nhận.");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE dbo.ThongBao SET DaDoc = 1 "
                                + "WHERE DaDoc = 0 AND Loai IN ('THANH_TOAN', 'NGOAI_LE') "
                                + "AND MaLienKet IN (?, ?, ?) "
                                + "AND NguoiNhan IN (SELECT MaNhanVien FROM dbo.NhanVien WHERE BoPhan = 'LE_TAN')")) {
                    ps.setString(1, maPhieu);
                    ps.setString(2, thongTin.maHoaDon() == null ? "" : thongTin.maHoaDon());
                    ps.setString(3, thongTin.maPhieuTiepNhan());
                    ps.executeUpdate();
                }
                LocalDateTime thoiDiemGiao = layThoiDiemGiao(conn, maBanGiao);
                conn.commit();
                return new KetQuaBanGiao(maBanGiao, maPhieu, thongTin.maHoaDon(), thoiDiemGiao);
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(tuDongCommitCu);
            }
        }
    }

    private TrangBanGiao docTrang(String dieuKien, String thuTu, String mauTim, int trang,
            boolean daBanGiao) throws SQLException {
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongBanGhi;
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*)" + dieuKien)) {
                ganMauTim(ps, mauTim);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    tongBanGhi = rs.getInt(1);
                }
            }
            int tongTrang = Math.max(1, (tongBanGhi + SO_DONG_MOI_TRANG - 1) / SO_DONG_MOI_TRANG);
            int trangHopLe = Math.max(1, Math.min(trang, tongTrang));
            String cot = daBanGiao
                    ? "SELECT bg.MaBanGiao, sc.MaPhieuSC, p.MaPhieu, bg.MaHoaDon, k.HoTen, k.SoDienThoai, "
                            + "x.BienSo, x.HangXe, x.Model, p.TinhTrangBanDau, p.TaiSanGuiKem, "
                             + "hdTong.TongHoaDon, hdTong.TongTien, sc.ThoiDiemHoanTat, "
                             + "NULL AS ThoiDiemSanSangBanGiao, bg.NguoiNhan, bg.SoDienThoaiNguoiNhan, "
                            + "nv.HoTen AS NguoiGiao, bg.TinhTrangLucGiao, bg.TaiSanDaTra, "
                            + "bg.ThoiDiemGiao, bg.GhiChu "
                    : "SELECT NULL AS MaBanGiao, sc.MaPhieuSC, p.MaPhieu, hdChon.MaHoaDon, k.HoTen, "
                            + "k.SoDienThoai, x.BienSo, x.HangXe, x.Model, p.TinhTrangBanDau, "
                             + "p.TaiSanGuiKem, hdTong.TongHoaDon, hdTong.TongTien, sc.ThoiDiemHoanTat, "
                             + "mocSanSang.ThoiDiemSanSangBanGiao, "
                             + "NULL AS NguoiNhan, NULL AS SoDienThoaiNguoiNhan, NULL AS NguoiGiao, NULL AS TinhTrangLucGiao, "
                            + "NULL AS TaiSanDaTra, NULL AS ThoiDiemGiao, NULL AS GhiChu ";
            List<HoSoBanGiao> danhSach = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(cot + dieuKien + thuTu
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY")) {
                ganMauTim(ps, mauTim);
                ps.setInt(7, (trangHopLe - 1) * SO_DONG_MOI_TRANG);
                ps.setInt(8, SO_DONG_MOI_TRANG);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next())
                        danhSach.add(docHoSo(rs));
                }
            }
            return new TrangBanGiao(trangHopLe, tongBanGhi, List.copyOf(danhSach));
        }
    }

    private String nguonHoSoChoBanGiao() {
        return " FROM dbo.PhieuSuaChua sc "
                + "JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = sc.MaPhieuTiepNhan "
                + "JOIN dbo.KhachHang k ON k.MaKH = p.MaKH JOIN dbo.Xe x ON x.MaXe = p.MaXe "
                + "CROSS APPLY (SELECT COUNT(*) TongHoaDon, COALESCE(SUM(v.TongTien), 0) TongTien "
                + "FROM dbo.HoaDon hd JOIN dbo.vw_TongTienHoaDon v ON v.MaHoaDon = hd.MaHoaDon "
                + "WHERE hd.MaPhieuSC = sc.MaPhieuSC) hdTong "
                + "CROSS APPLY (SELECT TOP (1) hd.MaHoaDon FROM dbo.HoaDon hd "
                + "WHERE hd.MaPhieuSC = sc.MaPhieuSC ORDER BY hd.ThoiDiemLap DESC, hd.MaHoaDon DESC) hdChon "
                + "CROSS APPLY (SELECT MAX(gd.ThoiDiemThanhToan) AS ThoiDiemHoanTatTaiChinh "
                + "FROM dbo.HoaDon hd JOIN dbo.GiaoDichThanhToan gd ON gd.MaHoaDon = hd.MaHoaDon "
                + "WHERE hd.MaPhieuSC = sc.MaPhieuSC AND gd.TrangThai = 'THANH_CONG') taiChinh "
                + "CROSS APPLY (SELECT CASE WHEN sc.ThoiDiemHoanTat IS NULL "
                + "OR taiChinh.ThoiDiemHoanTatTaiChinh > sc.ThoiDiemHoanTat "
                + "THEN taiChinh.ThoiDiemHoanTatTaiChinh ELSE sc.ThoiDiemHoanTat END "
                + "AS ThoiDiemSanSangBanGiao) mocSanSang "
                + "WHERE sc.TrangThai IN ('DA_NGHIEM_THU', 'DA_THANH_TOAN') "
                + "AND p.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY') "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.BanGiaoXe bg WHERE bg.MaPhieuSC = sc.MaPhieuSC) "
                + "AND hdTong.TongHoaDon > 0 "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.HoaDon hd WHERE hd.MaPhieuSC = sc.MaPhieuSC "
                + "AND hd.TrangThai NOT IN ('DA_THANH_TOAN', 'MIEN_THU_0D')) "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.HoaDon hd WHERE hd.MaPhieuSC = sc.MaPhieuSC "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.GiaoDichThanhToan gd WHERE gd.MaHoaDon = hd.MaHoaDon "
                + "AND gd.TrangThai = 'THANH_CONG')) "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.HoaDon hd WHERE hd.MaPhieuSC = sc.MaPhieuSC "
                + "AND hd.TrangThai = 'MIEN_THU_0D' AND NOT EXISTS (SELECT 1 FROM dbo.PheDuyetNgoaiLe pd "
                + "WHERE (pd.MaPhieuSC = sc.MaPhieuSC OR pd.MaPhieuTiepNhan = sc.MaPhieuTiepNhan) "
                + "AND pd.LoaiNgoaiLe = 'BAO_HANH_MIEN_THU' AND pd.TrangThai = 'DA_DUYET')) "
                + "AND EXISTS (SELECT 1 FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhieuSC = sc.MaPhieuSC) "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhieuSC = sc.MaPhieuSC "
                + "AND (ct.TrangThaiSua <> 'HOAN_THANH' OR COALESCE(ct.KetQuaNghiemThu, '') <> 'DAT')) ";
    }

    private String nguonHoSoDaBanGiao() {
        return " FROM dbo.BanGiaoXe bg JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC = bg.MaPhieuSC "
                + "JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = sc.MaPhieuTiepNhan "
                + "JOIN dbo.KhachHang k ON k.MaKH = p.MaKH JOIN dbo.Xe x ON x.MaXe = p.MaXe "
                + "JOIN dbo.NhanVien nv ON nv.MaNhanVien = bg.NguoiGiao "
                + "CROSS APPLY (SELECT COUNT(*) TongHoaDon, COALESCE(SUM(v.TongTien), 0) TongTien "
                + "FROM dbo.HoaDon hd JOIN dbo.vw_TongTienHoaDon v ON v.MaHoaDon = hd.MaHoaDon "
                + "WHERE hd.MaPhieuSC = sc.MaPhieuSC) hdTong ";
    }

    private ThongTinKhoa khoaVaKiemTraDieuKien(Connection conn, String maPhieuSC,
            String nguoiGiao) throws SQLException {
        String sqlKhoa = "SELECT sc.MaPhieuTiepNhan FROM dbo.PhieuSuaChua sc WITH (UPDLOCK, HOLDLOCK) "
                + "JOIN dbo.PhieuTiepNhan p WITH (UPDLOCK, HOLDLOCK) ON p.MaPhieu = sc.MaPhieuTiepNhan "
                + "WHERE sc.MaPhieuSC = ? AND sc.TrangThai IN ('DA_NGHIEM_THU', 'DA_THANH_TOAN') "
                + "AND p.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY') AND EXISTS (SELECT 1 FROM dbo.TaiKhoan tk "
                + "JOIN dbo.NhanVien nv ON nv.MaNhanVien = tk.MaNhanVien WHERE tk.MaNhanVien = ? "
                + "AND tk.VaiTro = 'LE_TAN' AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM')";
        String maPhieuTiepNhan;
        try (PreparedStatement ps = conn.prepareStatement(sqlKhoa)) {
            ps.setString(1, maPhieuSC);
            ps.setString(2, nguoiGiao);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new SQLException(
                        "Hồ sơ không còn được phép bàn giao hoặc người thực hiện không có quyền.");
                maPhieuTiepNhan = rs.getString("MaPhieuTiepNhan");
            }
        }
        if (tonTai(conn, "SELECT 1 FROM dbo.BanGiaoXe WITH (UPDLOCK, HOLDLOCK) WHERE MaPhieuSC = ?", maPhieuSC))
            throw new SQLException("Xe đã được bàn giao trước đó.");
        if (!tonTai(conn, "SELECT 1 FROM dbo.HoaDon WITH (UPDLOCK, HOLDLOCK) WHERE MaPhieuSC = ?", maPhieuSC)
                || tonTai(conn, "SELECT 1 FROM dbo.HoaDon WITH (UPDLOCK, HOLDLOCK) WHERE MaPhieuSC = ? "
                        + "AND TrangThai NOT IN ('DA_THANH_TOAN', 'MIEN_THU_0D')", maPhieuSC))
            throw new SQLException("Tất cả hóa đơn của hồ sơ phải được thanh toán hoặc miễn thu trước khi bàn giao.");
        if (tonTai(conn, "SELECT 1 FROM dbo.HoaDon hd WITH (UPDLOCK, HOLDLOCK) WHERE hd.MaPhieuSC = ? "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.GiaoDichThanhToan gd WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE gd.MaHoaDon = hd.MaHoaDon AND gd.TrangThai = 'THANH_CONG')", maPhieuSC))
            throw new SQLException("Hồ sơ còn hóa đơn chưa có giao dịch thanh toán thành công.");
        if (tonTai(conn, "SELECT 1 FROM dbo.HoaDon hd WITH (UPDLOCK, HOLDLOCK) "
                + "JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC = hd.MaPhieuSC "
                + "WHERE hd.MaPhieuSC = ? AND hd.TrangThai = 'MIEN_THU_0D' "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.PheDuyetNgoaiLe pd "
                + "WHERE (pd.MaPhieuSC = sc.MaPhieuSC OR pd.MaPhieuTiepNhan = sc.MaPhieuTiepNhan) "
                + "AND pd.LoaiNgoaiLe = 'BAO_HANH_MIEN_THU' AND pd.TrangThai = 'DA_DUYET')", maPhieuSC))
            throw new SQLException("Hóa đơn miễn thu chưa có phê duyệt ngoại lệ hợp lệ.");
        if (!tonTai(conn, "SELECT 1 FROM dbo.ChiTietSuaChua WITH (UPDLOCK, HOLDLOCK) WHERE MaPhieuSC = ?", maPhieuSC)
                || tonTai(conn, "SELECT 1 FROM dbo.ChiTietSuaChua WITH (UPDLOCK, HOLDLOCK) WHERE MaPhieuSC = ? "
                        + "AND (TrangThaiSua <> 'HOAN_THANH' OR COALESCE(KetQuaNghiemThu, '') <> 'DAT')", maPhieuSC))
            throw new SQLException("Phiếu sửa chữa chưa hoàn tất nghiệm thu tất cả hạng mục.");
        String maHoaDon = null;
        try (PreparedStatement ps = conn.prepareStatement("SELECT TOP (1) MaHoaDon FROM dbo.HoaDon "
                + "WHERE MaPhieuSC = ? ORDER BY ThoiDiemLap DESC, MaHoaDon DESC")) {
            ps.setString(1, maPhieuSC);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next())
                    maHoaDon = rs.getString(1);
            }
        }
        return new ThongTinKhoa(maPhieuTiepNhan, maHoaDon);
    }

    private boolean tonTai(Connection conn, String sql, String maPhieuSC) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuSC);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private LocalDateTime layThoiDiemGiao(Connection conn, String maBanGiao) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT ThoiDiemGiao FROM dbo.BanGiaoXe WHERE MaBanGiao = ?")) {
            ps.setString(1, maBanGiao);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new SQLException("Không đọc lại được phiếu bàn giao vừa tạo.");
                return docThoiDiem(rs, "ThoiDiemGiao");
            }
        }
    }

    private HoSoBanGiao docHoSo(ResultSet rs) throws SQLException {
        return new HoSoBanGiao(rs.getString("MaBanGiao"), rs.getString("MaPhieuSC"),
                rs.getString("MaPhieu"), rs.getString("MaHoaDon"), rs.getString("HoTen"),
                rs.getString("SoDienThoai"), rs.getString("BienSo"),
                (rs.getString("HangXe") + " " + rs.getString("Model")).trim(),
                rs.getString("TinhTrangBanDau"), rs.getString("TaiSanGuiKem"),
                rs.getInt("TongHoaDon"), rs.getLong("TongTien"), docThoiDiem(rs, "ThoiDiemHoanTat"),
                docThoiDiem(rs, "ThoiDiemSanSangBanGiao"), rs.getString("NguoiNhan"),
                rs.getString("SoDienThoaiNguoiNhan"), rs.getString("NguoiGiao"), rs.getString("TinhTrangLucGiao"),
                rs.getString("TaiSanDaTra"), docThoiDiem(rs, "ThoiDiemGiao"), rs.getString("GhiChu"));
    }

    private void ganMauTim(PreparedStatement ps, String mauTim) throws SQLException {
        for (int i = 1; i <= 6; i++)
            ps.setNString(i, mauTim);
    }

    private void kiemTraDuLieuBanGiao(String maPhieuSC, String nguoiGiao, String nguoiNhan,
            String soDienThoaiNguoiNhan,
            String tinhTrang, String taiSan, String ghiChu) {
        if (maPhieuSC.isEmpty() || nguoiGiao.isEmpty())
            throw new IllegalArgumentException("Phiếu sửa chữa và người giao không được để trống.");
        if (nguoiNhan.length() < 2 || nguoiNhan.length() > 150)
            throw new IllegalArgumentException("Người nhận phải có từ 2 đến 150 ký tự.");
        if (!soDienThoaiNguoiNhan.matches("^0\\d{9}$"))
            throw new IllegalArgumentException("Số điện thoại người nhận phải gồm 10 chữ số và bắt đầu bằng 0.");
        if (tinhTrang.isEmpty() || tinhTrang.length() > 1000)
            throw new IllegalArgumentException("Tình trạng lúc giao bắt buộc nhập và tối đa 1000 ký tự.");
        if (taiSan.isEmpty() || taiSan.length() > 1000)
            throw new IllegalArgumentException("Tài sản đã trả bắt buộc nhập và tối đa 1000 ký tự.");
        if (ghiChu.length() > 500)
            throw new IllegalArgumentException("Ghi chú tối đa 500 ký tự.");
    }

    private String chuanHoa(String giaTri) {
        return giaTri == null ? "" : giaTri.trim();
    }
    private String chuanHoaKhoangTrang(String giaTri) {
        return chuanHoa(giaTri).replaceAll("\\s+", " ");
    }

    private LocalDateTime docThoiDiem(ResultSet rs, String cot) throws SQLException {
        Timestamp thoiDiem = rs.getTimestamp(cot);
        return thoiDiem == null ? null : thoiDiem.toLocalDateTime();
    }

    private record ThongTinKhoa(String maPhieuTiepNhan, String maHoaDon) { }
}