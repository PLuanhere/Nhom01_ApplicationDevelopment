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
                                HinhThucThanhToan.tuMaCSDL(rs.getString("HinhThuc")),
                                rs.getLong("SoTienPhaiThu"), rs.getLong("SoTienKhachDua"),
                                rs.getLong("TienThua"), TrangThaiGiaoDich.tuMaCSDL(rs.getString("TrangThai")),
                                rs.getString("NguoiThucHien"), docThoiDiem(rs, "ThoiDiemThanhToan")));
                    }
                }
            }
            return new TrangGiaoDich(trangHopLe, tongBanGhi, List.copyOf(danhSach));
        }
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