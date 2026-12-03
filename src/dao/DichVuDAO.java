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

/**
 * DAO quan ly danh muc Dich vu & Bang gia tien cong (04.4).
 * Cap nhat gia moi chi ap dung cho bao gia moi, khong lam thay doi hoa don cu (snapshot).
 */
public class DichVuDAO {

    /**
     * Dem tong so dich vu theo bo loc phuc vu phan trang 10 dong/trang.
     *
     * @param tuKhoa tim theo ma, ten hoac nhom dich vu
     * @param maKyNang ma ky nang hoac TAT_CA
     * @param hieuLuc TAT_CA, DANG_AP_DUNG hoac NGUNG_AP_DUNG
     * @return tong so dich vu phu hop
     * @throws SQLException neu truy van that bai
     */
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

    /**
     * Lay danh sach dich vu phan trang 10 dong/trang kem thong tin doi tuong KyNang.
     *
     * @param tuKhoa tu khoa tim kiem
     * @param maKyNang ma ky nang hoac TAT_CA
     * @param hieuLuc bo loc hieu luc
     * @param trang trang hien tai (>= 1)
     * @param soDongMoiTrang so dong moi trang (chuan 10)
     * @return danh sach DichVu
     * @throws SQLException neu truy van that bai
     */
    public List<DichVu> layDanhSachPhanTrang(String tuKhoa, String maKyNang, String hieuLuc,
                                             int trang, int soDongMoiTrang) throws SQLException {
        List<Object> thamSo = new ArrayList<>();
        String where = taoMenhDeWhere(tuKhoa, maKyNang, hieuLuc, thamSo);

        String sql = "SELECT dv.MaDichVu, dv.TenDichVu, dv.NhomDichVu, dv.MaKyNang, "
                + "kn.TenKyNang, kn.MoTa AS MoTaKyNang, dv.DonViTinh, dv.DonGia, "
                + "dv.ThoiGianDuKienPhut, dv.MoTa, dv.HoatDong "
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
                    danhSach.add(new DichVu(
                            rs.getString("MaDichVu"),
                            rs.getString("TenDichVu"),
                            rs.getString("NhomDichVu"),
                            kyNang,
                            rs.getString("DonViTinh"),
                            rs.getLong("DonGia"),
                            rs.getInt("ThoiGianDuKienPhut"),
                            rs.getString("MoTa"),
                            rs.getBoolean("HoatDong")
                    ));
                }
            }
        }
        return danhSach;
    }

    /**
     * Them moi mot dich vu vao danh muc (tu sinh MaDichVu dang DVxxx trong Transaction).
     *
     * @param dichVu doi tuong DichVu can luu
     * @return ma dich vu vua sinh
     * @throws SQLException neu khong du quyen, trung ten hoac loi DB
     */
    public String themDichVu(DichVu dichVu) throws SQLException {
        kiemTraQuyenQuanLy();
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
                        + "(MaDichVu, TenDichVu, NhomDichVu, MaKyNang, DonViTinh, DonGia, ThoiGianDuKienPhut, MoTa, HoatDong) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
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

    /**
     * Cap nhat thong tin dich vu, don gia, thoi luong va hieu luc (xoa mem bang HoatDong).
     *
     * @param dichVu doi tuong DichVu da chinh sua
     * @throws SQLException neu khong du quyen, trung ten hoac loi DB
     */
    public void capNhatDichVu(DichVu dichVu) throws SQLException {
        kiemTraQuyenQuanLy();
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                if (tonTaiTenDichVu(conn, dichVu.getTenDichVu(), dichVu.getMaDichVu())) {
                    throw new SQLException("Tên dịch vụ \"" + dichVu.getTenDichVu() + "\" đã tồn tại.");
                }

                String sql = "UPDATE dbo.DichVu "
                        + "SET TenDichVu = ?, NhomDichVu = ?, MaKyNang = ?, DonViTinh = ?, "
                        + "DonGia = ?, ThoiGianDuKienPhut = ?, MoTa = ?, HoatDong = ? "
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
                    ps.setString(9, dichVu.getMaDichVu());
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
