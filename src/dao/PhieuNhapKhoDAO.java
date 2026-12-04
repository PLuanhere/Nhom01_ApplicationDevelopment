package dao;

import connectDB.ConnectDB;
import entity.BienDongKho;
import entity.ChiTietNhapKho;
import entity.NhanVien;
import entity.PhieuNhapKho;
import entity.PhuTung;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import session.SessionNguoiDung;
import utils.SinhMaUtil;

/** DAO xử lý phiếu nhập kho và truy vấn nhật ký biến động kho. */
public class PhieuNhapKhoDAO {

    /** Lưu phiếu nhập kho, tăng tồn và ghi nhật ký kho trong cùng một giao dịch. */
    public String nhapKho(PhieuNhapKho phieuNhap) throws SQLException {
        kiemTraQuyenQuanLy();
        if (phieuNhap == null || phieuNhap.getDanhSachChiTiet().isEmpty()) {
            throw new SQLException("Phiếu nhập kho phải có ít nhất 1 vật tư.");
        }

        String maNguoiNhap = phieuNhap.getNguoiNhap() != null
                ? phieuNhap.getNguoiNhap().getMaNhanVien()
                : SessionNguoiDung.getMaNhanVien();

        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                String maPhieuNhap = SinhMaUtil.sinhMaMoi(conn, "PhieuNhapKho", "MaPhieuNhap", "PNK-", 4);
                phieuNhap.setMaPhieuNhap(maPhieuNhap);

                String sqlPNK = "INSERT INTO dbo.PhieuNhapKho "
                        + "(MaPhieuNhap, NhaCungCap, SoChungTu, NguoiNhap, GhiChu) "
                        + "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlPNK)) {
                    ps.setString(1, maPhieuNhap);
                    ps.setString(2, phieuNhap.getNhaCungCap());
                    ps.setString(3, phieuNhap.getSoChungTu());
                    ps.setString(4, maNguoiNhap);
                    ps.setString(5, phieuNhap.getGhiChu());
                    ps.executeUpdate();
                }

                String sqlLockPT = "SELECT DonViTinh, SoLuongTon, HoatDong "
                        + "FROM dbo.PhuTung WITH (UPDLOCK, HOLDLOCK) WHERE MaPhuTung = ?";
                String sqlCT = "INSERT INTO dbo.ChiTietNhapKho (MaPhieuNhap, MaPhuTung, SoLuong, DonGiaNhap) "
                        + "VALUES (?, ?, ?, ?)";
                String sqlUpdPT = "UPDATE dbo.PhuTung SET SoLuongTon = ?, "
                        + "GiaNhap = CASE WHEN ? > 0 THEN ? ELSE GiaNhap END WHERE MaPhuTung = ?";
                String sqlBDK = "INSERT INTO dbo.BienDongKho "
                        + "(MaBienDong, MaPhuTung, LoaiBienDong, SoLuongThayDoi, TonTruoc, TonSau, "
                        + "MaChungTu, NguoiThucHien, LyDo) "
                        + "VALUES (?, ?, 'NHAP_KHO', ?, ?, ?, ?, ?, ?)";

                for (ChiTietNhapKho ct : phieuNhap.getDanhSachChiTiet()) {
                    String maPT = ct.getPhuTung().getMaPhuTung();
                    if (Math.abs(ct.getSoLuong() * 100.0 - Math.rint(ct.getSoLuong() * 100.0)) > 1e-6) {
                        throw new SQLException("Số lượng nhập chỉ cho phép tối đa 2 chữ số thập phân.");
                    }
                    double soLuong = lamTron2ChuSo(ct.getSoLuong());
                    if (soLuong <= 0) {
                        throw new SQLException("Số lượng nhập phải lớn hơn 0.");
                    }

                    String donViTinh;
                    double tonTruoc;
                    boolean hoatDong;
                    try (PreparedStatement ps = conn.prepareStatement(sqlLockPT)) {
                        ps.setString(1, maPT);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Không tìm thấy vật tư " + maPT + " trong kho.");
                            }
                            donViTinh = rs.getString("DonViTinh");
                            tonTruoc = rs.getDouble("SoLuongTon");
                            hoatDong = rs.getBoolean("HoatDong");
                        }
                    }

                    if (!hoatDong) {
                        throw new SQLException("Vật tư " + maPT + " đã ngừng sử dụng, không thể nhập kho.");
                    }
                    if (!"lít".equals(donViTinh) && Math.abs(soLuong - Math.rint(soLuong)) > 1e-6) {
                        throw new SQLException("Vật tư đơn vị \"" + donViTinh
                                + "\" chỉ chấp nhận số lượng nhập nguyên.");
                    }

                    double tonSau = lamTron2ChuSo(tonTruoc + soLuong);

                    try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
                        ps.setString(1, maPhieuNhap);
                        ps.setString(2, maPT);
                        ps.setDouble(3, soLuong);
                        ps.setLong(4, ct.getDonGiaNhap());
                        ps.executeUpdate();
                    }

                    try (PreparedStatement ps = conn.prepareStatement(sqlUpdPT)) {
                        ps.setDouble(1, tonSau);
                        ps.setLong(2, ct.getDonGiaNhap());
                        ps.setLong(3, ct.getDonGiaNhap());
                        ps.setString(4, maPT);
                        ps.executeUpdate();
                    }

                    String maBienDong = SinhMaUtil.sinhMaMoi(conn, "BienDongKho", "MaBienDong", "BDK-", 4);
                    String lyDo = taoLyDoNhapKho(phieuNhap);
                    try (PreparedStatement ps = conn.prepareStatement(sqlBDK)) {
                        ps.setString(1, maBienDong);
                        ps.setString(2, maPT);
                        ps.setDouble(3, soLuong);
                        ps.setDouble(4, tonTruoc);
                        ps.setDouble(5, tonSau);
                        ps.setString(6, maPhieuNhap);
                        ps.setString(7, maNguoiNhap);
                        ps.setString(8, lyDo);
                        ps.executeUpdate();
                    }
                }

                conn.commit();
                return maPhieuNhap;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /** Đếm tổng số dòng nhật ký kho theo từ khóa và loại giao dịch. */
    public int demBienDongKho(String tuKhoa, String loaiBienDong) throws SQLException {
        return demBienDongKho(tuKhoa, loaiBienDong, null, null);
    }

    /** Đếm tổng số dòng nhật ký kho theo bộ lọc và khoảng ngày. */
    public int demBienDongKho(String tuKhoa, String loaiBienDong, LocalDate tuNgay, LocalDate denNgay)
            throws SQLException {
        List<Object> thamSo = new ArrayList<>();
        String where = taoMenhDeWhereNhatKy(tuKhoa, loaiBienDong, tuNgay, denNgay, thamSo);
        String sql = "SELECT COUNT(*) FROM dbo.BienDongKho bdk "
                + "INNER JOIN dbo.PhuTung pt ON pt.MaPhuTung = bdk.MaPhuTung "
                + "INNER JOIN dbo.NhanVien nv ON nv.MaNhanVien = bdk.NguoiThucHien "
                + where;

        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ganThamSo(ps, thamSo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    /** Lấy nhật ký biến động kho phân trang. */
    public List<BienDongKho> layNhatKyKhoPhanTrang(String tuKhoa, String loaiBienDong,
                                                   int trang, int soDongMoiTrang) throws SQLException {
        return layNhatKyKhoPhanTrang(tuKhoa, loaiBienDong, null, null, trang, soDongMoiTrang);
    }

    /** Lấy nhật ký biến động kho phân trang theo bộ lọc và khoảng ngày. */
    public List<BienDongKho> layNhatKyKhoPhanTrang(String tuKhoa, String loaiBienDong,
                                                   LocalDate tuNgay, LocalDate denNgay,
                                                   int trang, int soDongMoiTrang) throws SQLException {
        List<Object> thamSo = new ArrayList<>();
        String where = taoMenhDeWhereNhatKy(tuKhoa, loaiBienDong, tuNgay, denNgay, thamSo);

        String sql = "SELECT bdk.MaBienDong, bdk.LoaiBienDong, bdk.SoLuongThayDoi, bdk.TonTruoc, bdk.TonSau, "
                + "bdk.MaChungTu, bdk.ThoiDiem, bdk.LyDo, "
                + "pt.MaPhuTung, pt.TenPhuTung, pt.LoaiSanPham, pt.HangSanXuat, pt.DonViTinh, "
                + "pt.GiaNhap, pt.GiaBan, pt.SoLuongTon, pt.SoLuongGiuCho, pt.MucToiThieu, pt.DuongDanAnh, pt.HoatDong, "
                + "nv.MaNhanVien, nv.HoTen "
                + "FROM dbo.BienDongKho bdk "
                + "INNER JOIN dbo.PhuTung pt ON pt.MaPhuTung = bdk.MaPhuTung "
                + "INNER JOIN dbo.NhanVien nv ON nv.MaNhanVien = bdk.NguoiThucHien "
                + where
                + " ORDER BY bdk.ThoiDiem DESC, bdk.MaBienDong DESC "
                + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

        int offset = Math.max(0, (trang - 1) * soDongMoiTrang);
        thamSo.add(offset);
        thamSo.add(soDongMoiTrang);

        List<BienDongKho> danhSach = new ArrayList<>();
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ganThamSo(ps, thamSo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhuTung pt = new PhuTung(
                            rs.getString("MaPhuTung"),
                            rs.getString("TenPhuTung"),
                            rs.getString("LoaiSanPham"),
                            rs.getString("HangSanXuat"),
                            rs.getString("DonViTinh"),
                            rs.getLong("GiaNhap"),
                            rs.getLong("GiaBan"),
                            rs.getDouble("SoLuongTon"),
                            rs.getDouble("SoLuongGiuCho"),
                            rs.getDouble("MucToiThieu"),
                            rs.getString("DuongDanAnh"),
                            rs.getBoolean("HoatDong")
                    );
                    NhanVien nv = new NhanVien(rs.getString("MaNhanVien"), rs.getString("HoTen"));
                    Timestamp ts = rs.getTimestamp("ThoiDiem");
                    danhSach.add(new BienDongKho(
                            rs.getString("MaBienDong"),
                            pt,
                            rs.getString("LoaiBienDong"),
                            rs.getDouble("SoLuongThayDoi"),
                            rs.getDouble("TonTruoc"),
                            rs.getDouble("TonSau"),
                            rs.getString("MaChungTu"),
                            nv,
                            ts == null ? null : ts.toLocalDateTime(),
                            rs.getString("LyDo")
                    ));
                }
            }
        }
        return danhSach;
    }

    private void kiemTraQuyenQuanLy() throws SQLException {
        if (!SessionNguoiDung.daDangNhap() || !"QUAN_LY".equals(SessionNguoiDung.getVaiTro())) {
            throw new SQLException("Chỉ tài khoản Quản lý mới được phép thực hiện nhập kho.");
        }
    }

    private String taoLyDoNhapKho(PhieuNhapKho phieu) {
        StringBuilder sb = new StringBuilder("Nhập từ ");
        sb.append(phieu.getNhaCungCap());
        if (!phieu.getSoChungTu().isEmpty()) {
            sb.append(" (Chứng từ: ").append(phieu.getSoChungTu()).append(")");
        }
        if (!phieu.getGhiChu().isEmpty()) {
            sb.append(" — ").append(phieu.getGhiChu());
        }
        String kq = sb.toString();
        return kq.length() > 500 ? kq.substring(0, 500) : kq;
    }

    private double lamTron2ChuSo(double giaTri) {
        return Math.round(giaTri * 100.0) / 100.0;
    }

    private String taoMenhDeWhereNhatKy(String tuKhoa, String loaiBienDong,
                                         LocalDate tuNgay, LocalDate denNgay, List<Object> thamSo) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1 ");
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            String mau = "%" + tuKhoa.trim() + "%";
            where.append(" AND (bdk.MaChungTu LIKE ? OR pt.MaPhuTung LIKE ? OR pt.TenPhuTung LIKE ? "
                    + "OR nv.HoTen LIKE ? OR nv.MaNhanVien LIKE ?) ");
            thamSo.add(mau);
            thamSo.add(mau);
            thamSo.add(mau);
            thamSo.add(mau);
            thamSo.add(mau);
        }
        if (loaiBienDong != null && !loaiBienDong.isBlank() && !"TAT_CA".equals(loaiBienDong)) {
            where.append(" AND bdk.LoaiBienDong = ? ");
            thamSo.add(loaiBienDong);
        }
        if (tuNgay != null) {
            where.append(" AND bdk.ThoiDiem >= ? ");
            thamSo.add(Timestamp.valueOf(tuNgay.atStartOfDay()));
        }
        if (denNgay != null) {
            // Dung < ngayKeTiep 00:00:00 de bao phu tron ngay denNgay va van dung duoc index ThoiDiem.
            where.append(" AND bdk.ThoiDiem < ? ");
            thamSo.add(Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
        }
        return where.toString();
    }

    private void ganThamSo(PreparedStatement ps, List<Object> thamSo) throws SQLException {
        for (int i = 0; i < thamSo.size(); i++) {
            Object giaTri = thamSo.get(i);
            if (giaTri instanceof Integer) {
                ps.setInt(i + 1, (Integer) giaTri);
            } else if (giaTri instanceof Timestamp) {
                ps.setTimestamp(i + 1, (Timestamp) giaTri);
            } else {
                ps.setString(i + 1, String.valueOf(giaTri));
            }
        }
    }
}
