package dao;

import connectDB.ConnectDB;
import entity.DuLieuChiTietHoaDon;
import entity.LoaiDongHoaDon;
import entity.ThongTinGarage;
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

/** Dữ liệu đọc phục vụ màn lập, xem và in hóa đơn bất biến. */
public class HoaDonDAO {
    public static final int SO_DONG_MOI_TRANG = 10;

    public enum SapXepHoSo {
        MOI_NHAT,
        LAU_NHAT
    }

    public enum TrangThaiLocHoaDon {
        TAT_CA,
        CHO_THANH_TOAN,
        DA_THANH_TOAN,
        MIEN_THU_0D
    }

    public record HoSoLapHoaDon(String maPhieuSC, String maPhieuTiepNhan, String maKhachHang,
            String tenKhachHang, String soDienThoai, String maXe, String bienSo, String tenXe,
            LocalDateTime thoiDiemHoanTat, String maHoaDon, String loaiHoaDon, String trangThaiHoaDon,
            boolean daDuyetMienThu) {

        public boolean daCoHoaDon() {
            return maHoaDon != null && !maHoaDon.isBlank();
        }
    }

    public record TrangHoSo(int trang, int tongBanGhi, List<HoSoLapHoaDon> danhSach) {
    }

    public record HoaDonDanhSach(String maHoaDon, String maPhieuSC, String maHoaDonGoc,
            String tenKhachHang, String soDienThoai, String bienSo, String tenXe,
            String loaiHoaDon, String trangThai, LocalDateTime thoiDiemLap, long tongTien) {
    }

    public record TrangHoaDon(int trang, int tongBanGhi, List<HoaDonDanhSach> danhSach) {
    }

    public record HoaDonTomTat(String maHoaDon, String maPhieuSC, String maHoaDonGoc,
            String tenKhachHang, String soDienThoai, String bienSo, String tenXe,
            String loaiHoaDon, String trangThai, String nguoiLap, LocalDateTime thoiDiemLap,
            String ghiChu, long tongTien, List<DuLieuChiTietHoaDon> chiTiet) {
    }

    public TrangHoSo layTrangHoSoChoLap(String tuKhoa, int trang) throws SQLException {
        return layTrangHoSoChoLap(tuKhoa, trang, SapXepHoSo.MOI_NHAT);
    }

    public TrangHoSo layTrangHoSoChoLap(String tuKhoa, int trang, SapXepHoSo sapXep) throws SQLException {
        String mauTim = "%" + chuanHoa(tuKhoa) + "%";
        SapXepHoSo sapXepHopLe = sapXep == null ? SapXepHoSo.MOI_NHAT : sapXep;
        String dieuKien = " FROM dbo.PhieuSuaChua sc "
                + "JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = sc.MaPhieuTiepNhan "
                + "JOIN dbo.KhachHang k ON k.MaKH = p.MaKH "
                + "JOIN dbo.Xe x ON x.MaXe = p.MaXe "
                + "WHERE sc.TrangThai = 'DA_NGHIEM_THU' "
                + "AND (sc.MaPhieuSC LIKE ? OR p.MaPhieu LIKE ? OR k.HoTen LIKE ? "
                + "OR k.SoDienThoai LIKE ? OR x.BienSo LIKE ?) "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.HoaDon hd WHERE hd.MaPhieuSC = sc.MaPhieuSC "
                + "AND hd.LoaiHoaDon IN ('CHINH', 'MIEN_THU')) ";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongBanGhi;
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*)" + dieuKien)) {
                ganMauTim(ps, mauTim, 5);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    tongBanGhi = rs.getInt(1);
                }
            }
            int tongTrang = Math.max(1, (tongBanGhi + SO_DONG_MOI_TRANG - 1) / SO_DONG_MOI_TRANG);
            int trangHopLe = Math.max(1, Math.min(trang, tongTrang));
            String sql = "SELECT sc.MaPhieuSC, p.MaPhieu, k.MaKH, k.HoTen, k.SoDienThoai, "
                    + "x.MaXe, x.BienSo, x.HangXe, x.Model, sc.ThoiDiemHoanTat, "
                    + "CASE WHEN EXISTS (SELECT 1 FROM dbo.PheDuyetNgoaiLe pd "
                    + "WHERE (pd.MaPhieuSC = sc.MaPhieuSC OR pd.MaPhieuTiepNhan = sc.MaPhieuTiepNhan) "
                    + "AND pd.LoaiNgoaiLe = 'BAO_HANH_MIEN_THU' "
                    + "AND pd.TrangThai = 'DA_DUYET') THEN 1 ELSE 0 END AS DaDuyetMienThu "
                    + dieuKien + taoThuTuSapXep(sapXepHopLe)
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            List<HoSoLapHoaDon> danhSach = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ganMauTim(ps, mauTim, 5);
                ps.setInt(6, (trangHopLe - 1) * SO_DONG_MOI_TRANG);
                ps.setInt(7, SO_DONG_MOI_TRANG);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        danhSach.add(new HoSoLapHoaDon(rs.getString("MaPhieuSC"), rs.getString("MaPhieu"),
                                rs.getString("MaKH"), rs.getString("HoTen"), rs.getString("SoDienThoai"),
                                rs.getString("MaXe"), rs.getString("BienSo"),
                                ghepTenXe(rs.getString("HangXe"), rs.getString("Model")),
                                docThoiDiem(rs, "ThoiDiemHoanTat"), null, null, null,
                                rs.getBoolean("DaDuyetMienThu")));
                    }
                }
            }
            return new TrangHoSo(trangHopLe, tongBanGhi, List.copyOf(danhSach));
        }
    }

    private String taoThuTuSapXep(SapXepHoSo sapXep) {
        return sapXep == SapXepHoSo.LAU_NHAT
                ? "ORDER BY sc.ThoiDiemHoanTat ASC, sc.MaPhieuSC ASC "
                : "ORDER BY sc.ThoiDiemHoanTat DESC, sc.MaPhieuSC DESC ";
    }

    public TrangHoaDon layTrangHoaDonDaLap(String tuKhoa, int trang, SapXepHoSo sapXep,
                                            TrangThaiLocHoaDon trangThaiLoc) throws SQLException {
        String mauTim = "%" + chuanHoa(tuKhoa) + "%";
        SapXepHoSo sapXepHopLe = sapXep == null ? SapXepHoSo.MOI_NHAT : sapXep;
        TrangThaiLocHoaDon trangThaiHopLe = trangThaiLoc == null
                ? TrangThaiLocHoaDon.TAT_CA : trangThaiLoc;
        String dieuKien = " FROM dbo.HoaDon hd "
                + "JOIN dbo.KhachHang k ON k.MaKH = hd.MaKH "
                + "JOIN dbo.Xe x ON x.MaXe = hd.MaXe "
                + "JOIN dbo.vw_TongTienHoaDon v ON v.MaHoaDon = hd.MaHoaDon "
                + "WHERE (hd.MaHoaDon LIKE ? OR hd.MaPhieuSC LIKE ? OR k.HoTen LIKE ? "
                + "OR k.SoDienThoai LIKE ? OR x.BienSo LIKE ? OR COALESCE(hd.MaHoaDonGoc, '') LIKE ?) "
                + taoDieuKienHoaDon(trangThaiHopLe);
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongBanGhi;
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*)" + dieuKien)) {
                ganMauTim(ps, mauTim, 6);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    tongBanGhi = rs.getInt(1);
                }
            }
            int tongTrang = Math.max(1, (tongBanGhi + SO_DONG_MOI_TRANG - 1) / SO_DONG_MOI_TRANG);
            int trangHopLe = Math.max(1, Math.min(trang, tongTrang));
            String thuTu = sapXepHopLe == SapXepHoSo.LAU_NHAT
                    ? "ORDER BY hd.ThoiDiemLap ASC, hd.MaHoaDon ASC "
                    : "ORDER BY hd.ThoiDiemLap DESC, hd.MaHoaDon DESC ";
            String sql = "SELECT hd.MaHoaDon, hd.MaPhieuSC, hd.MaHoaDonGoc, k.HoTen, k.SoDienThoai, "
                    + "x.BienSo, x.HangXe, x.Model, hd.LoaiHoaDon, hd.TrangThai, hd.ThoiDiemLap, v.TongTien "
                    + dieuKien + thuTu + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            List<HoaDonDanhSach> danhSach = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ganMauTim(ps, mauTim, 6);
                ps.setInt(7, (trangHopLe - 1) * SO_DONG_MOI_TRANG);
                ps.setInt(8, SO_DONG_MOI_TRANG);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        danhSach.add(new HoaDonDanhSach(rs.getString("MaHoaDon"), rs.getString("MaPhieuSC"),
                                rs.getString("MaHoaDonGoc"), rs.getString("HoTen"), rs.getString("SoDienThoai"),
                                rs.getString("BienSo"), ghepTenXe(rs.getString("HangXe"), rs.getString("Model")),
                                rs.getString("LoaiHoaDon"), rs.getString("TrangThai"),
                                docThoiDiem(rs, "ThoiDiemLap"), rs.getLong("TongTien")));
                    }
                }
            }
            return new TrangHoaDon(trangHopLe, tongBanGhi, List.copyOf(danhSach));
        }
    }

    /**
     * Tìm trang đang chứa một hóa đơn theo đúng từ khóa, trạng thái và thứ tự hiện hành.
     * Trả về trang 1 nếu hóa đơn không còn thuộc bộ lọc.
     */
    public int timTrangChuaHoaDon(String maHoaDon, String tuKhoa, SapXepHoSo sapXep,
                                  TrangThaiLocHoaDon trangThaiLoc) throws SQLException {
        String maHoaDonHopLe = chuanHoa(maHoaDon);
        if (maHoaDonHopLe.isEmpty()) {
            return 1;
        }
        String mauTim = "%" + chuanHoa(tuKhoa) + "%";
        SapXepHoSo sapXepHopLe = sapXep == null ? SapXepHoSo.MOI_NHAT : sapXep;
        TrangThaiLocHoaDon trangThaiHopLe = trangThaiLoc == null
                ? TrangThaiLocHoaDon.TAT_CA : trangThaiLoc;
        String thuTu = sapXepHopLe == SapXepHoSo.LAU_NHAT
                ? "hd.ThoiDiemLap ASC, hd.MaHoaDon ASC"
                : "hd.ThoiDiemLap DESC, hd.MaHoaDon DESC";
        String sql = "WITH DanhSachHoaDon AS ("
                + "SELECT hd.MaHoaDon, ROW_NUMBER() OVER (ORDER BY " + thuTu + ") AS ThuTu "
                + "FROM dbo.HoaDon hd "
                + "JOIN dbo.KhachHang k ON k.MaKH = hd.MaKH "
                + "JOIN dbo.Xe x ON x.MaXe = hd.MaXe "
                + "WHERE (hd.MaHoaDon LIKE ? OR hd.MaPhieuSC LIKE ? OR k.HoTen LIKE ? "
                + "OR k.SoDienThoai LIKE ? OR x.BienSo LIKE ? OR COALESCE(hd.MaHoaDonGoc, '') LIKE ?) "
                + taoDieuKienHoaDon(trangThaiHopLe)
                + ") SELECT ThuTu FROM DanhSachHoaDon WHERE MaHoaDon = ?";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ganMauTim(ps, mauTim, 6);
            ps.setString(7, maHoaDonHopLe);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return 1;
                }
                long viTriHoaDon = rs.getLong("ThuTu");
                return (int) ((viTriHoaDon - 1) / SO_DONG_MOI_TRANG) + 1;
            }
        }
    }

    private String taoDieuKienHoaDon(TrangThaiLocHoaDon trangThai) {
        return switch (trangThai) {
            case CHO_THANH_TOAN -> "AND hd.TrangThai = 'CHO_THANH_TOAN' ";
            case DA_THANH_TOAN -> "AND hd.TrangThai = 'DA_THANH_TOAN' ";
            case MIEN_THU_0D -> "AND hd.TrangThai = 'MIEN_THU_0D' ";
            case TAT_CA -> "";
        };
    }

    public List<DuLieuChiTietHoaDon> layChiPhiThucTe(String maPhieuSC) throws SQLException {
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return layChiPhiThucTe(conn, maPhieuSC);
        }
    }

    /** Lập hóa đơn chính cùng toàn bộ snapshot chi tiết trong một JDBC Transaction. */
    public String lapHoaDonChinh(String maPhieuSC, String nguoiLap) throws SQLException {
        String maPhieu = chuanHoa(maPhieuSC);
        String maNhanVien = chuanHoa(nguoiLap);
        kiemTraQuyenLeTan(maNhanVien);
        if (maPhieu.isEmpty() || maNhanVien.isEmpty()) {
            throw new IllegalArgumentException("Phiếu sửa chữa và người lập hóa đơn không được để trống.");
        }

        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            boolean tuDongCommitCu = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);
                String[] thongTin = khoaVaLayThongTinLapHoaDon(conn, maPhieu, maNhanVien);
                if (coPheDuyetMienThu(conn, maPhieu)) {
                    throw new SQLException("Hồ sơ này đã được Quản lý duyệt bảo hành miễn thu 0 đ. "
                            + "Vui lòng dùng nút Miễn thu 0 đ thay vì lập hóa đơn chính.");
                }
                List<DuLieuChiTietHoaDon> chiTiet = layChiPhiThucTe(conn, maPhieu);
                if (chiTiet.isEmpty()) {
                    throw new SQLException("Hồ sơ không có chi phí hợp lệ để lập hóa đơn.");
                }
                long tongTien = 0;
                for (DuLieuChiTietHoaDon dong : chiTiet) {
                    tongTien += Math.round(dong.soLuong() * dong.donGia());
                }
                if (tongTien <= 0) {
                    throw new SQLException("Tổng tiền hóa đơn chính phải lớn hơn 0 đ. "
                            + "Nếu là hồ sơ bảo hành miễn phí, vui lòng dùng luồng Miễn thu 0 đ.");
                }

                String maHoaDon = SinhMaUtil.sinhMaMoi(conn, "HoaDon", "MaHoaDon", "HD-", 4);
                String sqlHoaDon = "INSERT INTO dbo.HoaDon (MaHoaDon, MaPhieuSC, MaHoaDonGoc, MaKH, MaXe, "
                        + "LoaiHoaDon, TrangThai, NguoiLap, ThoiDiemLap, GhiChu) "
                        + "VALUES (?, ?, NULL, ?, ?, 'CHINH', 'CHO_THANH_TOAN', ?, SYSDATETIME(), ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlHoaDon)) {
                    ps.setString(1, maHoaDon);
                    ps.setString(2, maPhieu);
                    ps.setString(3, thongTin[0]);
                    ps.setString(4, thongTin[1]);
                    ps.setString(5, maNhanVien);
                    ps.setNString(6, "Hóa đơn chính bất biến");
                    ps.executeUpdate();
                }

                String sqlChiTiet = "INSERT INTO dbo.ChiTietHoaDon (MaChiTietHD, MaHoaDon, LoaiDong, "
                        + "TenHangMuc, DonViTinh, SoLuong, DonGia) VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlChiTiet)) {
                    for (DuLieuChiTietHoaDon dong : chiTiet) {
                        ps.setString(1, SinhMaUtil.sinhMaMoi(conn, "ChiTietHoaDon", "MaChiTietHD", "CTHD-", 4));
                        ps.setString(2, maHoaDon);
                        ps.setString(3, dong.loaiDong().getMaCSDL());
                        ps.setNString(4, dong.tenHangMuc());
                        ps.setNString(5, dong.donViTinh());
                        ps.setDouble(6, dong.soLuong());
                        ps.setLong(7, dong.donGia());
                        ps.executeUpdate();
                    }
                }
                danhDauThongBaoLeTanDaDoc(conn, maPhieu);
                conn.commit();
                return maHoaDon;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(tuDongCommitCu);
            }
        }
    }

    /** Lập hóa đơn miễn thu 0 đồng và giao dịch miễn thu trong cùng Transaction. */
    public String lapHoaDonMienThu(String maPhieuSC, String nguoiLap) throws SQLException {
        String maPhieu = chuanHoa(maPhieuSC);
        String maNhanVien = chuanHoa(nguoiLap);
        kiemTraQuyenLeTan(maNhanVien);
        if (maPhieu.isEmpty()) {
            throw new IllegalArgumentException("Phiếu sửa chữa không được để trống.");
        }
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            boolean tuDongCommitCu = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);
                String[] thongTin = khoaVaLayThongTinMienThu(conn, maPhieu, maNhanVien);
                String maHoaDon = SinhMaUtil.sinhMaMoi(conn, "HoaDon", "MaHoaDon", "HD-", 4);
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO dbo.HoaDon (MaHoaDon, MaPhieuSC, MaHoaDonGoc, MaKH, MaXe, "
                                + "LoaiHoaDon, TrangThai, NguoiLap, ThoiDiemLap, GhiChu) "
                                + "VALUES (?, ?, NULL, ?, ?, 'MIEN_THU', 'MIEN_THU_0D', ?, SYSDATETIME(), ?)") ) {
                    ps.setString(1, maHoaDon);
                    ps.setString(2, maPhieu);
                    ps.setString(3, thongTin[0]);
                    ps.setString(4, thongTin[1]);
                    ps.setString(5, maNhanVien);
                    ps.setNString(6, "Miễn thu 0 đồng theo phê duyệt ngoại lệ " + thongTin[2]);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO dbo.ChiTietHoaDon (MaChiTietHD, MaHoaDon, LoaiDong, "
                                + "TenHangMuc, DonViTinh, SoLuong, DonGia) "
                                + "VALUES (?, ?, 'CONG_SUA_CHUA', ?, N'Lần', 1, 0)")) {
                    ps.setString(1, SinhMaUtil.sinhMaMoi(conn, "ChiTietHoaDon", "MaChiTietHD", "CTHD-", 4));
                    ps.setString(2, maHoaDon);
                    ps.setNString(3, "Bảo hành miễn thu 0 đ theo phê duyệt " + thongTin[2]);
                    ps.executeUpdate();
                }
                String maGiaoDich = SinhMaUtil.sinhMaMoi(conn, "GiaoDichThanhToan",
                        "MaGiaoDich", "GD-", 4);
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO dbo.GiaoDichThanhToan (MaGiaoDich, MaHoaDon, HinhThuc, "
                                + "SoTienPhaiThu, SoTienKhachDua, TienThua, TrangThai, "
                                + "NguoiThucHien, ThoiDiemThanhToan) "
                                + "VALUES (?, ?, 'MIEN_THU', 0, 0, 0, 'THANH_CONG', ?, SYSDATETIME())")) {
                    ps.setString(1, maGiaoDich);
                    ps.setString(2, maHoaDon);
                    ps.setString(3, maNhanVien);
                    ps.executeUpdate();
                }
                capNhatPhieuDaHoanTatTaiChinh(conn, maPhieu);
                danhDauThongBaoLeTanDaDoc(conn, maPhieu);
                conn.commit();
                return maHoaDon;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(tuDongCommitCu);
            }
        }
    }

    /**
     * Ghi nhận yêu cầu sửa thêm đã được khách đồng ý và phát hành hóa đơn bổ sung bất biến.
     * Khoản bổ sung được snapshot trực tiếp vì schema hiện tại chưa có FK từ đề xuất sang chi tiết hóa đơn.
     */
    public String lapHoaDonBoSung(String maPhieuSC, String nguoiLap, String moTa,
            String deXuatXuLy, long soTienBoSung) throws SQLException {
        String maPhieu = chuanHoa(maPhieuSC);
        String maNhanVien = chuanHoa(nguoiLap);
        String moTaChuan = chuanHoa(moTa);
        String xuLyChuan = chuanHoa(deXuatXuLy);
        kiemTraQuyenLeTan(maNhanVien);
        if (maPhieu.isEmpty() || moTaChuan.isEmpty() || xuLyChuan.isEmpty()) {
            throw new IllegalArgumentException("Mô tả và đề xuất sửa thêm không được để trống.");
        }
        if (moTaChuan.length() > 1000) {
            throw new IllegalArgumentException("Mô tả yêu cầu sửa thêm không được vượt quá 1000 ký tự.");
        }
        if (xuLyChuan.length() > 250) {
            throw new IllegalArgumentException("Kết quả xử lý / hạng mục bổ sung không được vượt quá 250 ký tự.");
        }
        if (soTienBoSung <= 0) {
            throw new IllegalArgumentException("Số tiền bổ sung phải lớn hơn 0 đồng.");
        }
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            boolean tuDongCommitCu = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);
                String[] thongTin = khoaVaLayThongTinBoSung(conn, maPhieu, maNhanVien);
                String maPhatSinh = SinhMaUtil.sinhMaMoi(conn, "DeXuatPhatSinh", "MaPhatSinh", "PS-", 4);
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO dbo.DeXuatPhatSinh (MaPhatSinh, MaPhieuSC, LoaiPhatSinh, "
                                + "MoTaHuHong, DeXuatXuLy, SoLuong, DonGiaDuKien, ThoiGianThemPhut, "
                                + "TrangThai, NguoiBao, ThoiDiemBao, ThoiDiemXacNhan) "
                                + "VALUES (?, ?, 'SUA_THEM_TRUOC_GIAO', ?, ?, 1, ?, 0, "
                                + "'DA_DONG_Y', ?, SYSDATETIME(), SYSDATETIME())")) {
                    ps.setString(1, maPhatSinh);
                    ps.setString(2, maPhieu);
                    ps.setNString(3, moTaChuan);
                    ps.setNString(4, xuLyChuan);
                    ps.setLong(5, soTienBoSung);
                    ps.setString(6, maNhanVien);
                    ps.executeUpdate();
                }
                String maHoaDon = sinhMaHoaDonBoSung(conn, thongTin[0]);
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO dbo.HoaDon (MaHoaDon, MaPhieuSC, MaHoaDonGoc, MaKH, MaXe, "
                                + "LoaiHoaDon, TrangThai, NguoiLap, ThoiDiemLap, GhiChu) "
                                + "VALUES (?, ?, ?, ?, ?, 'BO_SUNG', 'CHO_THANH_TOAN', ?, SYSDATETIME(), ?)") ) {
                    ps.setString(1, maHoaDon);
                    ps.setString(2, maPhieu);
                    ps.setString(3, thongTin[0]);
                    ps.setString(4, thongTin[1]);
                    ps.setString(5, thongTin[2]);
                    ps.setString(6, maNhanVien);
                    ps.setNString(7, "Hóa đơn bổ sung sửa thêm trước bàn giao · " + maPhatSinh);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO dbo.ChiTietHoaDon (MaChiTietHD, MaHoaDon, LoaiDong, "
                                + "TenHangMuc, DonViTinh, SoLuong, DonGia) VALUES (?, ?, 'PHAT_SINH', ?, N'Lần', 1, ?)") ) {
                    ps.setString(1, SinhMaUtil.sinhMaMoi(conn, "ChiTietHoaDon", "MaChiTietHD", "CTHD-", 4));
                    ps.setString(2, maHoaDon);
                    ps.setNString(3, xuLyChuan);
                    ps.setLong(4, soTienBoSung);
                    ps.executeUpdate();
                }
                conn.commit();
                return maHoaDon;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(tuDongCommitCu);
            }
        }
    }

    private boolean coPheDuyetMienThu(Connection conn, String maPhieuSC) throws SQLException {
        String sql = "SELECT TOP (1) 1 FROM dbo.PhieuSuaChua sc "
                + "JOIN dbo.PheDuyetNgoaiLe pd "
                + "ON (pd.MaPhieuSC = sc.MaPhieuSC OR pd.MaPhieuTiepNhan = sc.MaPhieuTiepNhan) "
                + "WHERE sc.MaPhieuSC = ? AND pd.LoaiNgoaiLe = 'BAO_HANH_MIEN_THU' "
                + "AND pd.TrangThai = 'DA_DUYET'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuSC);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void danhDauThongBaoLeTanDaDoc(Connection conn, String maLienKet) throws SQLException {
        String sql = "UPDATE dbo.ThongBao SET DaDoc = 1 "
                + "WHERE DaDoc = 0 AND Loai IN ('THANH_TOAN', 'NGOAI_LE') "
                + "AND MaLienKet = ? "
                + "AND NguoiNhan IN (SELECT MaNhanVien FROM dbo.NhanVien WHERE BoPhan = 'LE_TAN')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maLienKet);
            ps.executeUpdate();
        }
    }

    private String[] khoaVaLayThongTinMienThu(Connection conn, String maPhieuSC, String nguoiLap)
            throws SQLException {
        String sql = "SELECT p.MaKH, p.MaXe, pd.MaPheDuyet FROM dbo.PhieuSuaChua sc WITH (UPDLOCK, HOLDLOCK) "
                + "JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = sc.MaPhieuTiepNhan "
                + "JOIN dbo.PheDuyetNgoaiLe pd WITH (UPDLOCK, HOLDLOCK) "
                + "ON (pd.MaPhieuSC = sc.MaPhieuSC OR pd.MaPhieuTiepNhan = sc.MaPhieuTiepNhan) "
                + "WHERE sc.MaPhieuSC = ? AND sc.TrangThai = 'DA_NGHIEM_THU' "
                + "AND pd.LoaiNgoaiLe = 'BAO_HANH_MIEN_THU' AND pd.TrangThai = 'DA_DUYET' "
                + "AND EXISTS (SELECT 1 FROM dbo.TaiKhoan tk JOIN dbo.NhanVien nv "
                + "ON nv.MaNhanVien = tk.MaNhanVien WHERE tk.MaNhanVien = ? AND tk.VaiTro = 'LE_TAN' "
                + "AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM') "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.HoaDon hd WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE hd.MaPhieuSC = sc.MaPhieuSC AND hd.LoaiHoaDon IN ('CHINH', 'MIEN_THU')) "
                + "ORDER BY pd.ThoiDiemDuyet DESC, pd.MaPheDuyet DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuSC);
            ps.setString(2, nguoiLap);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Hồ sơ chưa có phê duyệt miễn thu hợp lệ hoặc đã được lập hóa đơn.");
                }
                return new String[] {rs.getString("MaKH"), rs.getString("MaXe"), rs.getString("MaPheDuyet")};
            }
        }
    }

    private String[] khoaVaLayThongTinBoSung(Connection conn, String maPhieuSC, String nguoiLap)
            throws SQLException {
        String sql = "SELECT TOP (1) hd.MaHoaDon, hd.MaKH, hd.MaXe FROM dbo.PhieuSuaChua sc WITH (UPDLOCK, HOLDLOCK) "
                + "JOIN dbo.HoaDon hd WITH (UPDLOCK, HOLDLOCK) ON hd.MaPhieuSC = sc.MaPhieuSC "
                + "AND hd.LoaiHoaDon = 'CHINH' WHERE sc.MaPhieuSC = ? "
                + "AND sc.TrangThai IN ('DA_NGHIEM_THU', 'DA_THANH_TOAN') "
                + "AND hd.TrangThai = 'DA_THANH_TOAN' "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.BanGiaoXe bg WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE bg.MaPhieuSC = sc.MaPhieuSC) "
                + "AND EXISTS (SELECT 1 FROM dbo.TaiKhoan tk JOIN dbo.NhanVien nv "
                + "ON nv.MaNhanVien = tk.MaNhanVien WHERE tk.MaNhanVien = ? AND tk.VaiTro = 'LE_TAN' "
                + "AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM') ORDER BY hd.ThoiDiemLap, hd.MaHoaDon";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuSC);
            ps.setString(2, nguoiLap);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Chỉ hồ sơ có hóa đơn chính đã thanh toán và chưa bàn giao mới được sửa thêm.");
                }
                return new String[] {rs.getString("MaHoaDon"), rs.getString("MaKH"), rs.getString("MaXe")};
            }
        }
    }

    private String sinhMaHoaDonBoSung(Connection conn, String maHoaDonGoc) throws SQLException {
        String sql = "SELECT COALESCE(MAX(TRY_CONVERT(INT, RIGHT(MaHoaDon, 2))), 0) "
                + "FROM dbo.HoaDon WITH (UPDLOCK, HOLDLOCK) WHERE MaHoaDonGoc = ? AND LoaiHoaDon = 'BO_SUNG'";
        int soThuTu = 1;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHoaDonGoc);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    soThuTu = rs.getInt(1) + 1;
                }
            }
        }
        if (soThuTu > 99) {
            throw new SQLException("Hóa đơn gốc đã vượt quá 99 hóa đơn bổ sung.");
        }
        return maHoaDonGoc + "-BS" + String.format("%02d", soThuTu);
    }

    private void capNhatPhieuDaHoanTatTaiChinh(Connection conn, String maPhieuSC) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE dbo.PhieuSuaChua SET TrangThai = 'DA_THANH_TOAN' "
                        + "WHERE MaPhieuSC = ? AND TrangThai = 'DA_NGHIEM_THU'")) {
            ps.setString(1, maPhieuSC);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Trạng thái phiếu sửa chữa đã thay đổi, vui lòng tải lại.");
            }
        }
    }

    private void kiemTraQuyenLeTan(String maNhanVien) {
        if (!SessionNguoiDung.daDangNhap() || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())
                || !maNhanVien.equals(SessionNguoiDung.getMaNhanVien())) {
            throw new IllegalArgumentException("Chỉ Lễ tân đang đăng nhập được phép lập hóa đơn.");
        }
    }

    private String[] khoaVaLayThongTinLapHoaDon(Connection conn, String maPhieuSC, String nguoiLap)
            throws SQLException {
        String sql = "SELECT p.MaKH, p.MaXe FROM dbo.PhieuSuaChua sc WITH (UPDLOCK, HOLDLOCK) "
                + "JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = sc.MaPhieuTiepNhan "
                + "WHERE sc.MaPhieuSC = ? AND sc.TrangThai = 'DA_NGHIEM_THU' "
                + "AND EXISTS (SELECT 1 FROM dbo.TaiKhoan tk JOIN dbo.NhanVien nv "
                + "ON nv.MaNhanVien = tk.MaNhanVien WHERE tk.MaNhanVien = ? "
                + "AND tk.VaiTro = 'LE_TAN' AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM') "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.HoaDon hd WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE hd.MaPhieuSC = sc.MaPhieuSC AND hd.LoaiHoaDon IN ('CHINH', 'MIEN_THU'))";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuSC);
            ps.setString(2, nguoiLap);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Hồ sơ không còn đủ điều kiện, đã có hóa đơn hoặc người lập không có quyền.");
                }
                return new String[] {rs.getString("MaKH"), rs.getString("MaXe")};
            }
        }
    }

    private List<DuLieuChiTietHoaDon> layChiPhiThucTe(Connection conn, String maPhieuSC) throws SQLException {
        String sql = """
                SELECT 'CONG_SUA_CHUA' AS LoaiDong, ct.TenHangMuc, N'Lần' AS DonViTinh,
                       CAST(1 AS DECIMAL(10,2)) AS SoLuong, ct.DonGiaCong AS DonGia
                FROM dbo.ChiTietSuaChua ct
                WHERE ct.MaPhieuSC = ? AND ct.KetQuaNghiemThu = 'DAT'
                UNION ALL
                SELECT 'PHU_TUNG', pt.TenPhuTung, pt.DonViTinh, sd.SoLuongThucDung, sd.DonGia
                FROM dbo.PhuTungSuDung sd JOIN dbo.PhuTung pt ON pt.MaPhuTung = sd.MaPhuTung
                WHERE sd.MaPhieuSC = ? AND sd.SoLuongThucDung > 0
                UNION ALL
                SELECT 'PHAT_SINH', COALESCE(dv.TenDichVu, pt.TenPhuTung, ps.DeXuatXuLy),
                       COALESCE(pt.DonViTinh, N'Lần'), ps.SoLuong, ps.DonGiaDuKien
                FROM dbo.DeXuatPhatSinh ps
                LEFT JOIN dbo.DichVu dv ON dv.MaDichVu = ps.MaDichVu
                LEFT JOIN dbo.PhuTung pt ON pt.MaPhuTung = ps.MaPhuTung
                WHERE ps.MaPhieuSC = ? AND ps.TrangThai = 'DA_DONG_Y'
                  AND ps.LoaiPhatSinh = 'TRONG_SUA_CHUA'
                  AND NOT EXISTS (SELECT 1 FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhatSinh=ps.MaPhatSinh)
                ORDER BY LoaiDong, TenHangMuc
                """;
        List<DuLieuChiTietHoaDon> danhSach = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuSC);
            ps.setString(2, maPhieuSC);
            ps.setString(3, maPhieuSC);
            try (ResultSet rs = ps.executeQuery()) {
                int thuTu = 1;
                while (rs.next()) {
                    danhSach.add(new DuLieuChiTietHoaDon("XEM-" + thuTu++,
                            LoaiDongHoaDon.tuMaCSDL(rs.getString("LoaiDong")),
                            rs.getString("TenHangMuc"), rs.getString("DonViTinh"),
                            rs.getDouble("SoLuong"), rs.getLong("DonGia")));
                }
            }
        }
        return List.copyOf(danhSach);
    }

    public HoaDonTomTat timHoaDonTheoMa(String maHoaDon) throws SQLException {
        String sql = "SELECT hd.MaHoaDon, hd.MaPhieuSC, hd.MaHoaDonGoc, k.HoTen, k.SoDienThoai, "
                + "x.BienSo, x.HangXe, x.Model, hd.LoaiHoaDon, hd.TrangThai, nv.HoTen AS NguoiLap, "
                + "hd.ThoiDiemLap, hd.GhiChu, v.TongTien FROM dbo.HoaDon hd "
                + "JOIN dbo.KhachHang k ON k.MaKH = hd.MaKH JOIN dbo.Xe x ON x.MaXe = hd.MaXe "
                + "JOIN dbo.NhanVien nv ON nv.MaNhanVien = hd.NguoiLap "
                + "JOIN dbo.vw_TongTienHoaDon v ON v.MaHoaDon = hd.MaHoaDon WHERE hd.MaHoaDon = ?";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHoaDon);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new HoaDonTomTat(rs.getString("MaHoaDon"), rs.getString("MaPhieuSC"),
                        rs.getString("MaHoaDonGoc"), rs.getString("HoTen"), rs.getString("SoDienThoai"),
                        rs.getString("BienSo"), ghepTenXe(rs.getString("HangXe"), rs.getString("Model")),
                        rs.getString("LoaiHoaDon"), rs.getString("TrangThai"), rs.getString("NguoiLap"),
                        docThoiDiem(rs, "ThoiDiemLap"), rs.getString("GhiChu"), rs.getLong("TongTien"),
                        layChiTiet(conn, maHoaDon));
            }
        }
    }

    public ThongTinGarage layThongTinGarage() throws SQLException {
        String sql = "SELECT TOP 1 MaCauHinh, TenGarage, DiaChi, SoDienThoai "
                + "FROM dbo.ThongTinGarage ORDER BY MaCauHinh";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            return new ThongTinGarage(rs.getInt("MaCauHinh"), rs.getString("TenGarage"),
                    rs.getString("DiaChi"), rs.getString("SoDienThoai"));
        }
    }

    private List<DuLieuChiTietHoaDon> layChiTiet(Connection conn, String maHoaDon) throws SQLException {
        String sql = "SELECT MaChiTietHD, LoaiDong, TenHangMuc, DonViTinh, SoLuong, DonGia "
                + "FROM dbo.ChiTietHoaDon WHERE MaHoaDon = ? ORDER BY MaChiTietHD";
        List<DuLieuChiTietHoaDon> danhSach = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHoaDon);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(new DuLieuChiTietHoaDon(rs.getString("MaChiTietHD"),
                            LoaiDongHoaDon.tuMaCSDL(rs.getString("LoaiDong")), rs.getString("TenHangMuc"),
                            rs.getString("DonViTinh"), rs.getDouble("SoLuong"), rs.getLong("DonGia")));
                }
            }
        }
        return List.copyOf(danhSach);
    }

    private void ganMauTim(PreparedStatement ps, String mauTim, int soThamSo) throws SQLException {
        for (int i = 1; i <= soThamSo; i++) {
            ps.setNString(i, mauTim);
        }
    }

    private String chuanHoa(String giaTri) {
        return giaTri == null ? "" : giaTri.trim();
    }

    private String ghepTenXe(String hangXe, String model) {
        return (chuanHoa(hangXe) + " " + chuanHoa(model)).trim();
    }

    private LocalDateTime docThoiDiem(ResultSet rs, String cot) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(cot);
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
