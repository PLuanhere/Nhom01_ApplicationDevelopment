package dao;

import connectDB.ConnectDB;
import entity.PhuTung;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import session.SessionNguoiDung;
import utils.HinhAnhUtil;
import utils.SinhMaUtil;

/** DAO quản lý kho phụ tùng và vật tư tiêu hao. */
public class PhuTungDAO {

    /** Gói kết quả thống kê và danh sách vật tư của một trang kho. */
    public static class KetQuaTrangKho {
        private final int tongDangHoatDong;
        private final int soSapHetHang;
        private final int tongKhopBoLoc;
        private final int trangHopLe;
        private final List<PhuTung> danhSach;

        public KetQuaTrangKho(int tongDangHoatDong, int soSapHetHang, int tongKhopBoLoc,
                              int trangHopLe, List<PhuTung> danhSach) {
            this.tongDangHoatDong = tongDangHoatDong;
            this.soSapHetHang = soSapHetHang;
            this.tongKhopBoLoc = tongKhopBoLoc;
            this.trangHopLe = trangHopLe;
            this.danhSach = danhSach;
        }

        public int getTongDangHoatDong() {
            return tongDangHoatDong;
        }

        public int getSoSapHetHang() {
            return soSapHetHang;
        }

        public int getTongKhopBoLoc() {
            return tongKhopBoLoc;
        }

        public int getTrangHopLe() {
            return trangHopLe;
        }

        public List<PhuTung> getDanhSach() {
            return danhSach;
        }
    }

    /** Đếm tổng vật tư đang hoạt động và số vật tư sắp hết hàng. */
    public int[] demTongVaSapHetHang() throws SQLException {
        String sql = "SELECT COUNT(*) AS TongHoatDong, "
                + "ISNULL(SUM(CASE WHEN SapHetHang = 1 THEN 1 ELSE 0 END), 0) AS SoSapHet "
                + "FROM dbo.vw_TonKhoKhaDung WHERE HoatDong = 1";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new int[] {rs.getInt("TongHoatDong"), rs.getInt("SoSapHet")};
            }
        }
        return new int[] {0, 0};
    }

    /** Tải số đếm header và danh sách vật tư theo trang trên cùng một kết nối đọc. */
    public KetQuaTrangKho taiTrangKho(String tuKhoa, String loaiSanPham, boolean chiSapHetHang,
                                      String hieuLuc, int trangCanTai, int soDongMoiTrang) throws SQLException {
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongHoatDong = 0;
            int soSapHet = 0;
            String sqlHeader = "SELECT COUNT(*) AS TongHoatDong, "
                    + "ISNULL(SUM(CASE WHEN SapHetHang = 1 THEN 1 ELSE 0 END), 0) AS SoSapHet "
                    + "FROM dbo.vw_TonKhoKhaDung WHERE HoatDong = 1";
            try (PreparedStatement ps = conn.prepareStatement(sqlHeader);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    tongHoatDong = rs.getInt("TongHoatDong");
                    soSapHet = rs.getInt("SoSapHet");
                }
            }

            List<Object> thamSoDem = new ArrayList<>();
            String where = taoMenhDeWhere(tuKhoa, loaiSanPham, chiSapHetHang, hieuLuc, thamSoDem);
            int tongLoc = 0;
            String sqlDem = "SELECT COUNT(*) FROM dbo.vw_TonKhoKhaDung " + where;
            try (PreparedStatement ps = conn.prepareStatement(sqlDem)) {
                ganThamSo(ps, thamSoDem);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        tongLoc = rs.getInt(1);
                    }
                }
            }

            int tongTrang = Math.max(1, (int) Math.ceil((double) tongLoc / soDongMoiTrang));
            int trangHopLe = Math.min(Math.max(1, trangCanTai), tongTrang);
            int offset = Math.max(0, (trangHopLe - 1) * soDongMoiTrang);

            List<Object> thamSoTrang = new ArrayList<>(thamSoDem);
            thamSoTrang.add(offset);
            thamSoTrang.add(soDongMoiTrang);

            String sqlTrang = "SELECT MaPhuTung, TenPhuTung, LoaiSanPham, HangSanXuat, DonViTinh, "
                    + "GiaNhap, GiaBan, SoLuongTon, SoLuongGiuCho, MucToiThieu, DuongDanAnh, HoatDong, ThueSuatVAT "
                    + "FROM dbo.vw_TonKhoKhaDung "
                    + where
                    + " ORDER BY CASE WHEN HoatDong = 1 THEN 0 ELSE 1 END, SapHetHang DESC, MaPhuTung ASC "
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

            List<PhuTung> danhSach = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sqlTrang)) {
                ganThamSo(ps, thamSoTrang);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        danhSach.add(docPhuTung(rs));
                    }
                }
            }

            return new KetQuaTrangKho(tongHoatDong, soSapHet, tongLoc, trangHopLe, danhSach);
        }
    }

    /** Đếm tổng số vật tư đang hoạt động. */
    public int demTatCaDangHoatDong() throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.vw_TonKhoKhaDung WHERE HoatDong = 1";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    /** Đếm số vật tư sắp hết hàng (tồn khả dụng <= mức tối thiểu). */
    public int demVatTuSapHetHang() throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.vw_TonKhoKhaDung WHERE HoatDong = 1 AND SapHetHang = 1";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    /** Đếm số vật tư khớp bộ lọc. */
    public int demVatTu(String tuKhoa, String loaiSanPham, boolean chiSapHetHang, String hieuLuc)
            throws SQLException {
        List<Object> thamSo = new ArrayList<>();
        String where = taoMenhDeWhere(tuKhoa, loaiSanPham, chiSapHetHang, hieuLuc, thamSo);
        String sql = "SELECT COUNT(*) FROM dbo.vw_TonKhoKhaDung " + where;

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

    /** Lấy danh sách vật tư phân trang. */
    public List<PhuTung> layDanhSachPhanTrang(String tuKhoa, String loaiSanPham, boolean chiSapHetHang,
                                              String hieuLuc, int trang, int soDongMoiTrang) throws SQLException {
        List<Object> thamSo = new ArrayList<>();
        String where = taoMenhDeWhere(tuKhoa, loaiSanPham, chiSapHetHang, hieuLuc, thamSo);

        String sql = "SELECT MaPhuTung, TenPhuTung, LoaiSanPham, HangSanXuat, DonViTinh, "
                + "GiaNhap, GiaBan, SoLuongTon, SoLuongGiuCho, MucToiThieu, DuongDanAnh, HoatDong, ThueSuatVAT "
                + "FROM dbo.vw_TonKhoKhaDung "
                + where
                + " ORDER BY CASE WHEN HoatDong = 1 THEN 0 ELSE 1 END, SapHetHang DESC, MaPhuTung ASC "
                + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

        int offset = Math.max(0, (trang - 1) * soDongMoiTrang);
        thamSo.add(offset);
        thamSo.add(soDongMoiTrang);

        List<PhuTung> danhSach = new ArrayList<>();
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ganThamSo(ps, thamSo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    danhSach.add(docPhuTung(rs));
                }
            }
        }
        return danhSach;
    }

    /** Lấy toàn bộ vật tư đang sử dụng để chọn khi nhập kho. */
    public List<PhuTung> layTatCaDangHoatDong() throws SQLException {
        List<PhuTung> danhSach = new ArrayList<>();
        String sql = "SELECT MaPhuTung, TenPhuTung, LoaiSanPham, HangSanXuat, DonViTinh, "
                + "GiaNhap, GiaBan, SoLuongTon, SoLuongGiuCho, MucToiThieu, DuongDanAnh, HoatDong, ThueSuatVAT "
                + "FROM dbo.vw_TonKhoKhaDung "
                + "WHERE HoatDong = 1 "
                + "ORDER BY SapHetHang DESC, MaPhuTung ASC";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                danhSach.add(docPhuTung(rs));
            }
        }
        return danhSach;
    }

    /** Thêm vật tư mới với tồn kho ban đầu bằng 0. */
    public String themPhuTung(PhuTung pt) throws SQLException {
        kiemTraQuyenQuanLy();
        kiemTraDuLieuPhuTung(pt);
        String duongDanAnh = chuanHoaDuongDanAnh(pt.getDuongDanAnh());

        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                if (tonTaiTenPhuTung(conn, pt.getTenPhuTung(), null)) {
                    throw new SQLException("Tên vật tư \"" + pt.getTenPhuTung() + "\" đã tồn tại trong kho.");
                }

                String maMoi = SinhMaUtil.sinhMaMoi(conn, "PhuTung", "MaPhuTung", "PT", 3);
                pt.setMaPhuTung(maMoi);
                pt.setSoLuongTon(0);
                pt.setSoLuongGiuCho(0);
                pt.setDuongDanAnh(duongDanAnh);

                String sql = "INSERT INTO dbo.PhuTung "
                        + "(MaPhuTung, TenPhuTung, LoaiSanPham, HangSanXuat, DonViTinh, GiaNhap, GiaBan, "
                        + "SoLuongTon, SoLuongGiuCho, MucToiThieu, DuongDanAnh, HoatDong, ThueSuatVAT) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, 0, 0, ?, ?, 1, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, maMoi);
                    ps.setString(2, pt.getTenPhuTung());
                    ps.setString(3, pt.getLoaiSanPham());
                    ps.setString(4, pt.getHangSanXuat());
                    ps.setString(5, pt.getDonViTinh());
                    ps.setLong(6, pt.getGiaNhap());
                    ps.setLong(7, pt.getGiaBan());
                    ps.setDouble(8, pt.getMucToiThieu());
                    ps.setString(9, duongDanAnh);
                    ps.setLong(10, pt.getThueSuatVAT());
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

    /** Cập nhật thông tin danh mục, giá và ảnh vật tư (không sửa tồn kho trực tiếp). */
    public void capNhatPhuTung(PhuTung pt) throws SQLException {
        kiemTraQuyenQuanLy();
        kiemTraDuLieuPhuTung(pt);
        String duongDanAnh = chuanHoaDuongDanAnh(pt.getDuongDanAnh());

        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                if (tonTaiTenPhuTung(conn, pt.getTenPhuTung(), pt.getMaPhuTung())) {
                    throw new SQLException("Tên vật tư \"" + pt.getTenPhuTung() + "\" đã tồn tại trong kho.");
                }

                // Khong cho doi don vi tu 'lit' sang don vi nguyen neu ton/giu cho hien tai dang la so le.
                String sqlCheck = "SELECT SoLuongTon, SoLuongGiuCho, DonViTinh "
                        + "FROM dbo.PhuTung WITH (UPDLOCK, HOLDLOCK) WHERE MaPhuTung = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlCheck)) {
                    ps.setString(1, pt.getMaPhuTung());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Không tìm thấy vật tư " + pt.getMaPhuTung() + ".");
                        }
                        double ton = rs.getDouble("SoLuongTon");
                        double giuCho = rs.getDouble("SoLuongGiuCho");
                        String donViCu = rs.getString("DonViTinh");
                        if (!"lít".equals(pt.getDonViTinh())
                                && (Math.abs(ton - Math.rint(ton)) > 1e-6 || Math.abs(giuCho - Math.rint(giuCho)) > 1e-6)) {
                            throw new SQLException("Vật tư đang có tồn kho số lẻ, không thể đổi sang đơn vị nguyên ("
                                    + pt.getDonViTinh() + ").");
                        }
                        if (!pt.isHoatDong() && giuCho > 0) {
                            throw new SQLException("Vật tư đang có số lượng giữ chỗ cho phiếu sửa chữa, "
                                    + "chưa thể ngừng sử dụng.");
                        }
                        boolean doiDonVi = donViCu != null && !donViCu.equals(pt.getDonViTinh());
                        if ((!pt.isHoatDong() || doiDonVi) && dangChoKhachDuyet(conn, pt.getMaPhuTung())) {
                            throw new SQLException("Vật tư đang nằm trong báo giá hoặc đề xuất phát sinh chờ khách duyệt, "
                                    + "chưa thể ngừng sử dụng hoặc đổi đơn vị tính.");
                        }
                    }
                }

                String sql = "UPDATE dbo.PhuTung "
                        + "SET TenPhuTung = ?, LoaiSanPham = ?, HangSanXuat = ?, DonViTinh = ?, "
                        + "GiaNhap = ?, GiaBan = ?, MucToiThieu = ?, DuongDanAnh = ?, HoatDong = ?, ThueSuatVAT = ? "
                        + "WHERE MaPhuTung = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, pt.getTenPhuTung());
                    ps.setString(2, pt.getLoaiSanPham());
                    ps.setString(3, pt.getHangSanXuat());
                    ps.setString(4, pt.getDonViTinh());
                    ps.setLong(5, pt.getGiaNhap());
                    ps.setLong(6, pt.getGiaBan());
                    ps.setDouble(7, pt.getMucToiThieu());
                    ps.setString(8, duongDanAnh);
                    ps.setBoolean(9, pt.isHoatDong());
                    ps.setLong(10, pt.getThueSuatVAT());
                    ps.setString(11, pt.getMaPhuTung());
                    ps.executeUpdate();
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
            throw new SQLException("Chỉ tài khoản Quản lý mới được phép cập nhật danh mục kho vật tư.");
        }
    }

    private boolean dangChoKhachDuyet(Connection conn, String maPhuTung) throws SQLException {
        String sql = "SELECT TOP (1) 1 FROM dbo.ChiTietBaoGia ct "
                + "INNER JOIN dbo.BaoGia bg ON bg.MaBaoGia = ct.MaBaoGia "
                + "WHERE ct.MaPhuTung = ? AND bg.TrangThai = 'CHO_KHACH_DUYET' "
                + "UNION ALL "
                + "SELECT TOP (1) 1 FROM dbo.DeXuatPhatSinh ps "
                + "WHERE ps.MaPhuTung = ? AND ps.TrangThai = 'CHO_KHACH_DUYET' "
                + "UNION ALL "
                + "SELECT TOP (1) 1 FROM dbo.ChiTietVatTuPhatSinh vt "
                + "INNER JOIN dbo.DeXuatPhatSinh ps ON ps.MaPhatSinh = vt.MaPhatSinh "
                + "WHERE vt.MaPhuTung = ? AND ps.TrangThai = 'CHO_KHACH_DUYET'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhuTung);
            ps.setString(2, maPhuTung);
            ps.setString(3, maPhuTung);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void kiemTraDuLieuPhuTung(PhuTung pt) throws SQLException {
        if (pt == null) {
            throw new SQLException("Thông tin vật tư không được để trống.");
        }
        String ten = pt.getTenPhuTung() == null ? "" : pt.getTenPhuTung().trim();
        if (ten.length() < 2 || ten.length() > 200) {
            throw new SQLException("Tên vật tư phải từ 2 đến 200 ký tự.");
        }
        String dvt = pt.getDonViTinh();
        if (!"cái".equals(dvt) && !"bộ".equals(dvt) && !"lít".equals(dvt) && !"chai".equals(dvt)) {
            throw new SQLException("Đơn vị tính chỉ chấp nhận: cái, bộ, lít hoặc chai.");
        }
        if (pt.getGiaNhap() < 0 || pt.getGiaBan() < 0) {
            throw new SQLException("Giá nhập và giá bán không được âm.");
        }
        if (!Double.isFinite(pt.getMucToiThieu()) || pt.getMucToiThieu() < 0) {
            throw new SQLException("Mức tối thiểu không được âm.");
        }
        if (Math.abs(pt.getMucToiThieu() * 100.0 - Math.rint(pt.getMucToiThieu() * 100.0)) > 1e-6) {
            throw new SQLException("Mức tối thiểu chỉ cho phép tối đa 2 chữ số thập phân.");
        }
        if (!"lít".equals(dvt) && Math.abs(pt.getMucToiThieu() - Math.rint(pt.getMucToiThieu())) > 1e-6) {
            throw new SQLException("Đơn vị \"" + dvt + "\" yêu cầu mức tối thiểu phải là số nguyên.");
        }
    }

    private String chuanHoaDuongDanAnh(String duongDan) throws SQLException {
        if (duongDan == null || duongDan.trim().isEmpty()) {
            return HinhAnhUtil.ANH_MAC_DINH;
        }
        String sach = duongDan.trim().replace('\\', '/');
        if (sach.matches("^[A-Za-z]:/.*") || sach.startsWith("/")) {
            throw new SQLException("Đường dẫn ảnh phải là đường dẫn tương đối trong resources/images/phutung/.");
        }
        return sach;
    }

    private String taoMenhDeWhere(String tuKhoa, String loaiSanPham, boolean chiSapHetHang,
                                  String hieuLuc, List<Object> thamSo) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1 ");
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            String mau = "%" + tuKhoa.trim() + "%";
            where.append(" AND (MaPhuTung LIKE ? OR TenPhuTung LIKE ? OR HangSanXuat LIKE ?) ");
            thamSo.add(mau);
            thamSo.add(mau);
            thamSo.add(mau);
        }
        if (loaiSanPham != null && !loaiSanPham.isBlank() && !"TAT_CA".equals(loaiSanPham)) {
            where.append(" AND LoaiSanPham = ? ");
            thamSo.add(loaiSanPham);
        }
        if (chiSapHetHang) {
            where.append(" AND HoatDong = 1 AND SapHetHang = 1 ");
        } else if ("DANG_SU_DUNG".equals(hieuLuc)) {
            where.append(" AND HoatDong = 1 ");
        } else if ("NGUNG_SU_DUNG".equals(hieuLuc)) {
            where.append(" AND HoatDong = 0 ");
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

    private PhuTung docPhuTung(ResultSet rs) throws SQLException {
        PhuTung phuTung = new PhuTung(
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
        phuTung.setThueSuatVAT(DocThueSuatVAT.doc(rs, "ThueSuatVAT"));
        return phuTung;
    }

    private boolean tonTaiTenPhuTung(Connection conn, String ten, String boQuaMa) throws SQLException {
        String sql = boQuaMa == null
                ? "SELECT 1 FROM dbo.PhuTung WHERE LOWER(TenPhuTung) = LOWER(?)"
                : "SELECT 1 FROM dbo.PhuTung WHERE LOWER(TenPhuTung) = LOWER(?) AND MaPhuTung <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ten);
            if (boQuaMa != null) {
                ps.setString(2, boQuaMa);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
