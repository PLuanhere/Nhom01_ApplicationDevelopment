package dao;

import connectDB.ConnectDB;
import entity.BaoCaoLuu;
import entity.NhanVien;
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

/** Dữ liệu đọc cho thống kê doanh thu, biểu đồ và báo cáo snapshot đã lưu. */
public class BaoCaoDAO {
    public static final int SO_DONG_MOI_TRANG = 10;

    public record KpiDoanhThu(long tongDoanhThu, long doanhThuTienMat,
            long doanhThuChuyenKhoan, int soHoaDon, int soXeHoanThanh) {
    }

    public record DoanhThuNgay(LocalDate ngay, long tienMat, long chuyenKhoan) {
    }

    public record TrangBaoCao(int trang, int tongBanGhi, List<BaoCaoLuu> danhSach) {
    }

    public KpiDoanhThu layKpi(LocalDate tuNgay, LocalDate denNgay) throws SQLException {
        kiemTraKhoangNgay(tuNgay, denNgay);
        String sql = "SELECT COALESCE(SUM(CASE WHEN gd.TrangThai = 'THANH_CONG' "
                + "AND gd.HinhThuc IN ('TIEN_MAT', 'CHUYEN_KHOAN_VIETQR') THEN gd.SoTienPhaiThu ELSE 0 END), 0) Tong, "
                + "COALESCE(SUM(CASE WHEN gd.TrangThai = 'THANH_CONG' AND gd.HinhThuc = 'TIEN_MAT' "
                + "THEN gd.SoTienPhaiThu ELSE 0 END), 0) TienMat, "
                + "COALESCE(SUM(CASE WHEN gd.TrangThai = 'THANH_CONG' AND gd.HinhThuc = 'CHUYEN_KHOAN_VIETQR' "
                + "THEN gd.SoTienPhaiThu ELSE 0 END), 0) ChuyenKhoan, "
                + "COUNT(DISTINCT CASE WHEN gd.TrangThai = 'THANH_CONG' AND gd.HinhThuc IN "
                + "('TIEN_MAT', 'CHUYEN_KHOAN_VIETQR') THEN gd.MaHoaDon END) SoHoaDon, "
                + "(SELECT COUNT(*) FROM dbo.BanGiaoXe bg WHERE bg.ThoiDiemGiao >= ? "
                + "AND bg.ThoiDiemGiao < DATEADD(DAY, 1, ?)) SoXe "
                + "FROM dbo.GiaoDichThanhToan gd WHERE gd.ThoiDiemThanhToan >= ? "
                + "AND gd.ThoiDiemThanhToan < DATEADD(DAY, 1, ?)";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ganKhoangNgay(ps, tuNgay, denNgay, 1);
            ganKhoangNgay(ps, tuNgay, denNgay, 3);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new KpiDoanhThu(rs.getLong("Tong"), rs.getLong("TienMat"),
                        rs.getLong("ChuyenKhoan"), rs.getInt("SoHoaDon"), rs.getInt("SoXe"));
            }
        }
    }

    public List<DoanhThuNgay> layDoanhThuTheoNgay(LocalDate tuNgay, LocalDate denNgay) throws SQLException {
        kiemTraKhoangNgay(tuNgay, denNgay);
        String sql = "SELECT CAST(ThoiDiemThanhToan AS DATE) Ngay, "
                + "SUM(CASE WHEN HinhThuc = 'TIEN_MAT' THEN SoTienPhaiThu ELSE 0 END) TienMat, "
                + "SUM(CASE WHEN HinhThuc = 'CHUYEN_KHOAN_VIETQR' THEN SoTienPhaiThu ELSE 0 END) ChuyenKhoan "
                + "FROM dbo.GiaoDichThanhToan WHERE TrangThai = 'THANH_CONG' "
                + "AND HinhThuc IN ('TIEN_MAT', 'CHUYEN_KHOAN_VIETQR') "
                + "AND ThoiDiemThanhToan >= ? AND ThoiDiemThanhToan < DATEADD(DAY, 1, ?) "
                + "GROUP BY CAST(ThoiDiemThanhToan AS DATE) ORDER BY Ngay";
        List<DoanhThuNgay> danhSach = new ArrayList<>();
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ganKhoangNgay(ps, tuNgay, denNgay, 1);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(new DoanhThuNgay(rs.getDate("Ngay").toLocalDate(),
                            rs.getLong("TienMat"), rs.getLong("ChuyenKhoan")));
                }
            }
        }
        return List.copyOf(danhSach);
    }

    public TrangBaoCao layTrangBaoCaoDaLuu(String tuKhoa, int trang) throws SQLException {
        String mauTim = "%" + (tuKhoa == null ? "" : tuKhoa.trim()) + "%";
        String dieuKien = " FROM dbo.BaoCaoLuu bc JOIN dbo.NhanVien nv ON nv.MaNhanVien = bc.NguoiLap "
                + "WHERE bc.MaBaoCao LIKE ? OR bc.TieuDe LIKE ? ";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongBanGhi;
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*)" + dieuKien)) {
                ps.setNString(1, mauTim);
                ps.setNString(2, mauTim);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    tongBanGhi = rs.getInt(1);
                }
            }
            int tongTrang = Math.max(1, (tongBanGhi + SO_DONG_MOI_TRANG - 1) / SO_DONG_MOI_TRANG);
            int trangHopLe = Math.max(1, Math.min(trang, tongTrang));
            String sql = "SELECT bc.*, nv.HoTen AS TenNguoiLap" + dieuKien
                    + "ORDER BY bc.ThoiDiemLap DESC, bc.MaBaoCao DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            List<BaoCaoLuu> danhSach = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setNString(1, mauTim);
                ps.setNString(2, mauTim);
                ps.setInt(3, (trangHopLe - 1) * SO_DONG_MOI_TRANG);
                ps.setInt(4, SO_DONG_MOI_TRANG);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        danhSach.add(docBaoCao(rs));
                    }
                }
            }
            return new TrangBaoCao(trangHopLe, tongBanGhi, List.copyOf(danhSach));
        }
    }

    public BaoCaoLuu timBaoCaoTheoMa(String maBaoCao) throws SQLException {
        String sql = "SELECT bc.*, nv.HoTen AS TenNguoiLap FROM dbo.BaoCaoLuu bc "
                + "JOIN dbo.NhanVien nv ON nv.MaNhanVien = bc.NguoiLap WHERE bc.MaBaoCao = ?";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maBaoCao);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? docBaoCao(rs) : null;
            }
        }
    }

    private BaoCaoLuu docBaoCao(ResultSet rs) throws SQLException {
        Date tuNgay = rs.getDate("TuNgay");
        Date denNgay = rs.getDate("DenNgay");
        Timestamp thoiDiem = rs.getTimestamp("ThoiDiemLap");
        return new BaoCaoLuu(rs.getString("MaBaoCao"), rs.getString("TieuDe"), tuNgay.toLocalDate(),
                denNgay.toLocalDate(), rs.getLong("TongDoanhThu"), rs.getLong("DoanhThuTienMat"),
                rs.getLong("DoanhThuVietQR"), rs.getInt("SoHoaDon"), rs.getInt("SoXeHoanThanh"),
                rs.getString("DuLieuChiTiet"),
                new NhanVien(rs.getString("NguoiLap"), rs.getString("TenNguoiLap")),
                thoiDiem == null ? LocalDateTime.now() : thoiDiem.toLocalDateTime());
    }

    private void ganKhoangNgay(PreparedStatement ps, LocalDate tuNgay, LocalDate denNgay, int viTri)
            throws SQLException {
        ps.setDate(viTri, Date.valueOf(tuNgay));
        ps.setDate(viTri + 1, Date.valueOf(denNgay));
    }

    private void kiemTraKhoangNgay(LocalDate tuNgay, LocalDate denNgay) {
        if (tuNgay == null || denNgay == null || tuNgay.isAfter(denNgay)) {
            throw new IllegalArgumentException("Khoảng ngày thống kê không hợp lệ.");
        }
    }
}