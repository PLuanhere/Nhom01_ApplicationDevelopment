package dao;

import connectDB.ConnectDB;
import entity.DichVu;
import entity.KyNang;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import session.SessionNguoiDung;
import utils.SinhMaUtil;

/** DAO quản lý danh mục dịch vụ và bảng giá tiền công. */
public class DichVuDAO {

    /** Lấy danh sách các nhóm dịch vụ hiện có trong CSDL. */
    public List<String> layDanhSachNhomDichVu() throws SQLException {
        List<String> danhSach = new ArrayList<>();
        String sql = "SELECT DISTINCT NhomDichVu FROM dbo.DichVu "
                + "WHERE NhomDichVu IS NOT NULL AND LTRIM(RTRIM(NhomDichVu)) <> '' "
                + "ORDER BY NhomDichVu ASC";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                danhSach.add(rs.getString("NhomDichVu"));
            }
        }
        return danhSach;
    }

    /** Đếm tổng số dịch vụ khớp bộ lọc. */
    public int demDichVu(String tuKhoa, String maKyNang, String hieuLuc) throws SQLException {
        List<Object> thamSo = new ArrayList<>();
        String where = taoMenhDeWhere(tuKhoa, maKyNang, hieuLuc, thamSo);
        String sql = "SELECT COUNT(*) FROM dbo.DichVu dv " + where;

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

    /** Lấy danh sách dịch vụ phân trang kèm kỹ năng yêu cầu. */
    public List<DichVu> layDanhSachPhanTrang(String tuKhoa, String maKyNang, String hieuLuc,
                                             int trang, int soDongMoiTrang) throws SQLException {
        List<Object> thamSo = new ArrayList<>();
        String where = taoMenhDeWhere(tuKhoa, maKyNang, hieuLuc, thamSo);

        String sql = "SELECT dv.MaDichVu, dv.TenDichVu, dv.NhomDichVu, dv.MaKyNang, "
                + "kn.TenKyNang, kn.MoTa AS MoTaKyNang, dv.DonViTinh, dv.DonGia, "
                + "dv.ThoiGianDuKienPhut, dv.MoTa, dv.HoatDong, dv.ThueSuatVAT "
                + "FROM dbo.DichVu dv "
                + "LEFT JOIN dbo.KyNang kn ON kn.MaKyNang = dv.MaKyNang "
                + where
                + " ORDER BY CASE WHEN dv.HoatDong = 1 THEN 0 ELSE 1 END, dv.MaDichVu ASC "
                + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

        int offset = Math.max(0, (trang - 1) * soDongMoiTrang);
        thamSo.add(offset);
        thamSo.add(soDongMoiTrang);

        List<DichVu> danhSach = new ArrayList<>();
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ganThamSo(ps, thamSo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    KyNang kyNang = null;
                    String maKN = rs.getString("MaKyNang");
                    if (maKN != null && !maKN.isBlank()) {
                        kyNang = new KyNang(maKN, rs.getString("TenKyNang"), rs.getString("MoTaKyNang"));
                    }
                    DichVu dichVu = new DichVu(
                            rs.getString("MaDichVu"),
                            rs.getString("TenDichVu"),
                            rs.getString("NhomDichVu"),
                            kyNang,
                            rs.getString("DonViTinh"),
                            rs.getLong("DonGia"),
                            rs.getInt("ThoiGianDuKienPhut"),
                            rs.getString("MoTa"),
                            rs.getBoolean("HoatDong")
                    );
                    dichVu.setThueSuatVAT(DocThueSuatVAT.doc(rs, "ThueSuatVAT"));
                    danhSach.add(dichVu);
                }
            }
        }
        return danhSach;
    }

    /** Thêm dịch vụ mới và tự sinh mã dịch vụ. */
    public String themDichVu(DichVu dichVu) throws SQLException {
        kiemTraQuyenQuanLy();
        kiemTraKyNangBatBuoc(dichVu);
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                if (tonTaiTenDichVu(conn, dichVu.getTenDichVu(), null)) {
                    throw new SQLException("Tên dịch vụ \"" + dichVu.getTenDichVu() + "\" đã tồn tại.");
                }

                String maMoi = SinhMaUtil.sinhMaMoi(conn, "DichVu", "MaDichVu", "DV", 3);
                dichVu.setMaDichVu(maMoi);

                String sql = "INSERT INTO dbo.DichVu "
                        + "(MaDichVu, TenDichVu, NhomDichVu, MaKyNang, DonViTinh, DonGia, ThoiGianDuKienPhut, MoTa, HoatDong, ThueSuatVAT) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, maMoi);
                    ps.setString(2, dichVu.getTenDichVu());
                    ps.setString(3, dichVu.getNhomDichVu());
                    if (dichVu.getKyNang() != null) {
                        ps.setString(4, dichVu.getKyNang().getMaKyNang());
                    } else {
                        ps.setNull(4, Types.VARCHAR);
                    }
                    ps.setString(5, dichVu.getDonViTinh());
                    ps.setLong(6, dichVu.getDonGia());
                    ps.setInt(7, dichVu.getThoiGianDuKienPhut());
                    ps.setString(8, dichVu.getMoTa());
                    ps.setBoolean(9, dichVu.isHoatDong());
                    ps.setLong(10, dichVu.getThueSuatVAT());
                    ps.executeUpdate();
                }

                conn.commit();
                return maMoi;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /** Cập nhật thông tin, đơn giá và hiệu lực dịch vụ. */
    public void capNhatDichVu(DichVu dichVu) throws SQLException {
        kiemTraQuyenQuanLy();
        kiemTraKyNangBatBuoc(dichVu);
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                if (tonTaiTenDichVu(conn, dichVu.getTenDichVu(), dichVu.getMaDichVu())) {
                    throw new SQLException("Tên dịch vụ \"" + dichVu.getTenDichVu() + "\" đã tồn tại.");
                }
                if (!dichVu.isHoatDong() && dangChoKhachDuyet(conn, dichVu.getMaDichVu())) {
                    throw new SQLException("Dịch vụ đang có trong báo giá hoặc đề xuất phát sinh chờ khách duyệt, "
                            + "chưa thể ngừng áp dụng.");
                }

                String sql = "UPDATE dbo.DichVu "
                        + "SET TenDichVu = ?, NhomDichVu = ?, MaKyNang = ?, DonViTinh = ?, "
                        + "DonGia = ?, ThoiGianDuKienPhut = ?, MoTa = ?, HoatDong = ?, ThueSuatVAT = ? "
                        + "WHERE MaDichVu = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, dichVu.getTenDichVu());
                    ps.setString(2, dichVu.getNhomDichVu());
                    if (dichVu.getKyNang() != null) {
                        ps.setString(3, dichVu.getKyNang().getMaKyNang());
                    } else {
                        ps.setNull(3, Types.VARCHAR);
                    }
                    ps.setString(4, dichVu.getDonViTinh());
                    ps.setLong(5, dichVu.getDonGia());
                    ps.setInt(6, dichVu.getThoiGianDuKienPhut());
                    ps.setString(7, dichVu.getMoTa());
                    ps.setBoolean(8, dichVu.isHoatDong());
                    ps.setLong(9, dichVu.getThueSuatVAT());
                    ps.setString(10, dichVu.getMaDichVu());
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Không tìm thấy dịch vụ " + dichVu.getMaDichVu() + " để cập nhật.");
                    }
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private void kiemTraQuyenQuanLy() throws SQLException {
        if (!SessionNguoiDung.daDangNhap() || !"QUAN_LY".equals(SessionNguoiDung.getVaiTro())) {
            throw new SQLException("Chỉ tài khoản Quản lý mới được phép cập nhật danh mục dịch vụ.");
        }
    }

    private void kiemTraKyNangBatBuoc(DichVu dichVu) throws SQLException {
        if (dichVu == null || dichVu.getKyNang() == null
                || dichVu.getKyNang().getMaKyNang() == null
                || dichVu.getKyNang().getMaKyNang().isBlank()) {
            throw new SQLException("Dịch vụ bắt buộc phải gắn với một kỹ năng yêu cầu để tự động phân công thợ.");
        }
    }

    private boolean dangChoKhachDuyet(Connection conn, String maDichVu) throws SQLException {
        String sql = "SELECT TOP (1) 1 FROM dbo.ChiTietBaoGia ct "
                + "INNER JOIN dbo.BaoGia bg ON bg.MaBaoGia = ct.MaBaoGia "
                + "WHERE ct.MaDichVu = ? AND bg.TrangThai = 'CHO_KHACH_DUYET' "
                + "UNION ALL "
                + "SELECT TOP (1) 1 FROM dbo.DeXuatPhatSinh ps "
                + "WHERE ps.MaDichVu = ? AND ps.TrangThai = 'CHO_KHACH_DUYET'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maDichVu);
            ps.setString(2, maDichVu);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private String taoMenhDeWhere(String tuKhoa, String maKyNang, String hieuLuc, List<Object> thamSo) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1 ");
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            String mau = "%" + tuKhoa.trim() + "%";
            where.append(" AND (dv.MaDichVu LIKE ? OR dv.TenDichVu LIKE ? OR dv.NhomDichVu LIKE ?) ");
            thamSo.add(mau);
            thamSo.add(mau);
            thamSo.add(mau);
        }
        if (maKyNang != null && !maKyNang.isBlank() && !"TAT_CA".equals(maKyNang)) {
            where.append(" AND dv.MaKyNang = ? ");
            thamSo.add(maKyNang);
        }
        if ("DANG_AP_DUNG".equals(hieuLuc)) {
            where.append(" AND dv.HoatDong = 1 ");
        } else if ("NGUNG_AP_DUNG".equals(hieuLuc)) {
            where.append(" AND dv.HoatDong = 0 ");
        }
        return where.toString();
    }

    private void ganThamSo(PreparedStatement ps, List<Object> thamSo) throws SQLException {
        for (int i = 0; i < thamSo.size(); i++) {
            Object giaTri = thamSo.get(i);
            if (giaTri instanceof Integer) {
                ps.setInt(i + 1, (Integer) giaTri);
            } else {
                ps.setString(i + 1, String.valueOf(giaTri));
            }
        }
    }

    private boolean tonTaiTenDichVu(Connection conn, String tenDichVu, String boQuaMaDV) throws SQLException {
        String sql = boQuaMaDV == null
                ? "SELECT 1 FROM dbo.DichVu WHERE LOWER(TenDichVu) = LOWER(?)"
                : "SELECT 1 FROM dbo.DichVu WHERE LOWER(TenDichVu) = LOWER(?) AND MaDichVu <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tenDichVu);
            if (boQuaMaDV != null) {
                ps.setString(2, boQuaMaDV);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
