package dao;

import connectDB.ConnectDB;
import entity.HinhThucThanhToan;
import entity.TrangThaiGiaoDich;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import session.SessionNguoiDung;
import utils.SinhMaUtil;

/** Dữ liệu đọc cho màn thanh toán và danh sách giao dịch. */
public class ThanhToanDAO {
    public static final int SO_DONG_MOI_TRANG = 10;

    public record ThongTinThanhToan(String maHoaDon, String maPhieuSC, String tenKhachHang,
            String bienSo, String trangThai, long soTienPhaiThu, boolean daCoGiaoDichThanhCong) {
    }

    public record DongGiaoDich(String maGiaoDich, String maHoaDon, String tenKhachHang,
            String bienSo, HinhThucThanhToan hinhThuc, long soTienPhaiThu, long soTienKhachDua,
            long tienThua, TrangThaiGiaoDich trangThai, String nguoiThucHien,
            LocalDateTime thoiDiemThanhToan) {
    }

    public record TrangGiaoDich(int trang, int tongBanGhi, List<DongGiaoDich> danhSach) {
    }

    public record KetQuaThanhToan(String maGiaoDich, String maHoaDon, HinhThucThanhToan hinhThuc,
            long soTienPhaiThu, long soTienKhachDua, long tienThua,
            LocalDateTime thoiDiemThanhToan) {
    }

    public ThongTinThanhToan layThongTinThanhToan(String maHoaDon) throws SQLException {
        String sql = "SELECT hd.MaHoaDon, hd.MaPhieuSC, k.HoTen, x.BienSo, hd.TrangThai, v.TongTien, "
                + "CASE WHEN EXISTS (SELECT 1 FROM dbo.GiaoDichThanhToan gd WHERE gd.MaHoaDon = hd.MaHoaDon "
                + "AND gd.TrangThai = 'THANH_CONG') THEN 1 ELSE 0 END AS DaThanhCong "
                + "FROM dbo.HoaDon hd JOIN dbo.KhachHang k ON k.MaKH = hd.MaKH "
                + "JOIN dbo.Xe x ON x.MaXe = hd.MaXe JOIN dbo.vw_TongTienHoaDon v ON v.MaHoaDon = hd.MaHoaDon "
                + "WHERE hd.MaHoaDon = ?";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHoaDon);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new ThongTinThanhToan(rs.getString("MaHoaDon"), rs.getString("MaPhieuSC"),
                        rs.getString("HoTen"), rs.getString("BienSo"), rs.getString("TrangThai"),
                        rs.getLong("TongTien"), rs.getBoolean("DaThanhCong"));
            }
        }
    }

    public TrangGiaoDich layTrangGiaoDich(String tuKhoa, HinhThucThanhToan hinhThuc,
            TrangThaiGiaoDich trangThai, LocalDate tuNgay, LocalDate denNgay, int trang) throws SQLException {
        kiemTraKhoangNgay(tuNgay, denNgay);
        String mauTim = "%" + (tuKhoa == null ? "" : tuKhoa.trim()) + "%";
        String dieuKien = " FROM dbo.GiaoDichThanhToan gd "
                + "JOIN dbo.HoaDon hd ON hd.MaHoaDon = gd.MaHoaDon "
                + "JOIN dbo.KhachHang k ON k.MaKH = hd.MaKH JOIN dbo.Xe x ON x.MaXe = hd.MaXe "
                + "JOIN dbo.NhanVien nv ON nv.MaNhanVien = gd.NguoiThucHien "
                + "WHERE (gd.MaGiaoDich LIKE ? OR gd.MaHoaDon LIKE ? OR k.HoTen LIKE ? OR x.BienSo LIKE ?) "
                + "AND (? IS NULL OR gd.HinhThuc = ?) AND (? IS NULL OR gd.TrangThai = ?) "
                + "AND (? IS NULL OR gd.ThoiDiemThanhToan >= ?) "
                + "AND (? IS NULL OR gd.ThoiDiemThanhToan < DATEADD(DAY, 1, ?)) ";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongBanGhi;
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*)" + dieuKien)) {
                ganBoLoc(ps, mauTim, hinhThuc, trangThai, tuNgay, denNgay);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    tongBanGhi = rs.getInt(1);
                }
            }
            int tongTrang = Math.max(1, (tongBanGhi + SO_DONG_MOI_TRANG - 1) / SO_DONG_MOI_TRANG);
            int trangHopLe = Math.max(1, Math.min(trang, tongTrang));
            String sql = "SELECT gd.MaGiaoDich, gd.MaHoaDon, k.HoTen, x.BienSo, gd.HinhThuc, "
                    + "gd.SoTienPhaiThu, gd.SoTienKhachDua, gd.TienThua, gd.TrangThai, "
                    + "nv.HoTen AS NguoiThucHien, gd.ThoiDiemThanhToan " + dieuKien
                    + "ORDER BY gd.ThoiDiemThanhToan DESC, gd.MaGiaoDich DESC "
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            List<DongGiaoDich> danhSach = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ganBoLoc(ps, mauTim, hinhThuc, trangThai, tuNgay, denNgay);
                ps.setInt(13, (trangHopLe - 1) * SO_DONG_MOI_TRANG);
                ps.setInt(14, SO_DONG_MOI_TRANG);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        danhSach.add(new DongGiaoDich(rs.getString("MaGiaoDich"), rs.getString("MaHoaDon"),
                                rs.getString("HoTen"), rs.getString("BienSo"),
                                docHinhThuc(rs.getString("HinhThuc")),
                                rs.getLong("SoTienPhaiThu"), rs.getLong("SoTienKhachDua"),
                                rs.getLong("TienThua"), TrangThaiGiaoDich.tuMaCSDL(rs.getString("TrangThai")),
                                rs.getString("NguoiThucHien"), docThoiDiem(rs, "ThoiDiemThanhToan")));
                    }
                }
            }
            return new TrangGiaoDich(trangHopLe, tongBanGhi, List.copyOf(danhSach));
        }
    }

    private HinhThucThanhToan docHinhThuc(String ma) throws SQLException {
        try {
            return HinhThucThanhToan.tuMaCSDL(ma);
        } catch (IllegalArgumentException ex) {
            throw new SQLException("Database còn giao dịch thuộc phương thức cũ. "
                    + "Cần xử lý lịch sử và migration tiền mặt trước khi xem danh sách này; "
                    + "không tự chuyển lịch sử thành tiền mặt.", ex);
        }
    }

    public KetQuaThanhToan thanhToanTienMat(String maHoaDon, long soTienKhachDua,
            String nguoiThucHien) throws SQLException {
        if (soTienKhachDua < 0) {
            throw new IllegalArgumentException("Số tiền khách đưa không được âm.");
        }
        return thanhToan(maHoaDon, nguoiThucHien, HinhThucThanhToan.TIEN_MAT,
                soTienKhachDua);
    }

    private KetQuaThanhToan thanhToan(String maHoaDon, String nguoiThucHien,
            HinhThucThanhToan hinhThuc, long soTienKhachDuaNhap) throws SQLException {
        String maHoaDonChuan = chuanHoa(maHoaDon);
        String maNhanVien = chuanHoa(nguoiThucHien);
        if (maHoaDonChuan.isEmpty() || maNhanVien.isEmpty()) {
            throw new IllegalArgumentException("Hóa đơn và người thực hiện không được để trống.");
        }
        if (!SessionNguoiDung.daDangNhap()
                || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())
                || !maNhanVien.equals(SessionNguoiDung.getMaNhanVien())) {
            throw new IllegalArgumentException("Chỉ Lễ tân đang đăng nhập được phép thanh toán hóa đơn.");
        }

        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            boolean tuDongCommitCu = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);
                ThongTinKhoa thongTin = khoaVaLayThongTin(conn, maHoaDonChuan, maNhanVien);
                long soTienPhaiThu = thongTin.soTienPhaiThu();
                long soTienKhachDua = soTienKhachDuaNhap;
                if (hinhThuc == HinhThucThanhToan.TIEN_MAT && soTienKhachDua < soTienPhaiThu) {
                    throw new IllegalArgumentException("Tiền khách đưa còn thiếu "
                            + (soTienPhaiThu - soTienKhachDua) + " đồng.");
                }
                long tienThua = soTienKhachDua - soTienPhaiThu;
                String maGiaoDich = SinhMaUtil.sinhMaMoi(conn, "GiaoDichThanhToan",
                        "MaGiaoDich", "GD-", 4);

                String sqlThem = "INSERT INTO dbo.GiaoDichThanhToan (MaGiaoDich, MaHoaDon, HinhThuc, "
                        + "SoTienPhaiThu, SoTienKhachDua, TienThua, TrangThai, NguoiThucHien, ThoiDiemThanhToan) "
                        + "VALUES (?, ?, ?, ?, ?, ?, 'THANH_CONG', ?, SYSDATETIME())";
                try (PreparedStatement ps = conn.prepareStatement(sqlThem)) {
                    ps.setString(1, maGiaoDich);
                    ps.setString(2, maHoaDonChuan);
                    ps.setString(3, hinhThuc.getMaCSDL());
                    ps.setLong(4, soTienPhaiThu);
                    ps.setLong(5, soTienKhachDua);
                    ps.setLong(6, tienThua);
                    ps.setString(7, maNhanVien);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE dbo.HoaDon SET TrangThai = 'DA_THANH_TOAN' "
                                + "WHERE MaHoaDon = ? AND TrangThai = 'CHO_THANH_TOAN'")) {
                    ps.setString(1, maHoaDonChuan);
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Hóa đơn không còn ở trạng thái chờ thanh toán.");
                    }
                }

                String sqlCapNhatPhieu = "UPDATE dbo.PhieuSuaChua SET TrangThai = 'DA_THANH_TOAN' "
                        + "WHERE MaPhieuSC = ? AND NOT EXISTS (SELECT 1 FROM dbo.HoaDon hd "
                        + "WHERE hd.MaPhieuSC = ? AND hd.TrangThai = 'CHO_THANH_TOAN')";
                try (PreparedStatement ps = conn.prepareStatement(sqlCapNhatPhieu)) {
                    ps.setString(1, thongTin.maPhieuSC());
                    ps.setString(2, thongTin.maPhieuSC());
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE dbo.ThongBao SET DaDoc = 1 "
                                + "WHERE DaDoc = 0 AND Loai IN ('THANH_TOAN', 'NGOAI_LE') "
                                + "AND MaLienKet IN (?, ?) "
                                + "AND NguoiNhan IN (SELECT MaNhanVien FROM dbo.NhanVien WHERE BoPhan = 'LE_TAN')")) {
                    ps.setString(1, maHoaDonChuan);
                    ps.setString(2, thongTin.maPhieuSC());
                    ps.executeUpdate();
                }

                LocalDateTime thoiDiem = layThoiDiemGiaoDich(conn, maGiaoDich);
                conn.commit();
                return new KetQuaThanhToan(maGiaoDich, maHoaDonChuan, hinhThuc,
                        soTienPhaiThu, soTienKhachDua, tienThua, thoiDiem);
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(tuDongCommitCu);
            }
        }
    }

    private ThongTinKhoa khoaVaLayThongTin(Connection conn, String maHoaDon,
            String nguoiThucHien) throws SQLException {
        String sql = "SELECT hd.MaPhieuSC, CAST(COALESCE(SUM(b.TienTruocThue + v.TienVAT), 0) AS BIGINT) TongTien "
                + "FROM dbo.HoaDon hd WITH (UPDLOCK, HOLDLOCK) "
                + "JOIN dbo.ChiTietHoaDon ct ON ct.MaHoaDon = hd.MaHoaDon "
                + "CROSS APPLY (SELECT CAST(ROUND(ct.SoLuong * CAST(ct.DonGia AS DECIMAL(19,0)), 0) "
                + "AS DECIMAL(19,0)) AS TienTruocThue) b "
                + "CROSS APPLY (SELECT CAST(ROUND(b.TienTruocThue * CAST(ct.ThueSuatVAT AS DECIMAL(6,0)) "
                + "/ CAST(100000 AS DECIMAL(6,0)), 0) AS DECIMAL(19,0)) AS TienVAT) v "
                + "WHERE hd.MaHoaDon = ? AND hd.TrangThai = 'CHO_THANH_TOAN' "
                + "AND EXISTS (SELECT 1 FROM dbo.TaiKhoan tk JOIN dbo.NhanVien nv "
                + "ON nv.MaNhanVien = tk.MaNhanVien WHERE tk.MaNhanVien = ? "
                + "AND tk.VaiTro = 'LE_TAN' AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM') "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.GiaoDichThanhToan gd WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE gd.MaHoaDon = hd.MaHoaDon AND gd.TrangThai = 'THANH_CONG') "
                + "GROUP BY hd.MaPhieuSC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHoaDon);
            ps.setString(2, nguoiThucHien);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Hóa đơn không còn được phép thanh toán hoặc người thực hiện không có quyền.");
                }
                long tongTien = rs.getLong("TongTien");
                if (tongTien <= 0) {
                    throw new SQLException("Hóa đơn thanh toán phải có số tiền lớn hơn 0 đồng.");
                }
                return new ThongTinKhoa(rs.getString("MaPhieuSC"), tongTien);
            }
        }
    }

    private LocalDateTime layThoiDiemGiaoDich(Connection conn, String maGiaoDich) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT ThoiDiemThanhToan FROM dbo.GiaoDichThanhToan WHERE MaGiaoDich = ?")) {
            ps.setString(1, maGiaoDich);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Không đọc lại được giao dịch vừa tạo.");
                }
                return docThoiDiem(rs, "ThoiDiemThanhToan");
            }
        }
    }

    private String chuanHoa(String giaTri) {
        return giaTri == null ? "" : giaTri.trim();
    }

    private record ThongTinKhoa(String maPhieuSC, long soTienPhaiThu) {
    }

    private void ganBoLoc(PreparedStatement ps, String mauTim, HinhThucThanhToan hinhThuc,
            TrangThaiGiaoDich trangThai, LocalDate tuNgay, LocalDate denNgay) throws SQLException {
        for (int i = 1; i <= 4; i++) {
            ps.setNString(i, mauTim);
        }
        String maHinhThuc = hinhThuc == null ? null : hinhThuc.getMaCSDL();
        String maTrangThai = trangThai == null ? null : trangThai.getMaCSDL();
        ps.setString(5, maHinhThuc);
        ps.setString(6, maHinhThuc);
        ps.setString(7, maTrangThai);
        ps.setString(8, maTrangThai);
        ps.setDate(9, tuNgay == null ? null : Date.valueOf(tuNgay));
        ps.setDate(10, tuNgay == null ? null : Date.valueOf(tuNgay));
        ps.setDate(11, denNgay == null ? null : Date.valueOf(denNgay));
        ps.setDate(12, denNgay == null ? null : Date.valueOf(denNgay));
    }

    private void kiemTraKhoangNgay(LocalDate tuNgay, LocalDate denNgay) {
        if (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) {
            throw new IllegalArgumentException("Từ ngày không được sau đến ngày.");
        }
    }

    private LocalDateTime docThoiDiem(ResultSet rs, String cot) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(cot);
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}