package dao;

import connectDB.ConnectDB;
import entity.HoSoNhanVien;
import entity.KyNang;
import entity.NhanVien;
import entity.TaiKhoan;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import session.SessionNguoiDung;
import utils.MatKhauUtil;
import utils.SinhMaUtil;

/**
 * DAO quan ly Nhan vien Fulltime, Ky nang chuyen mon (NhanVienKyNang) va Tai khoan (04.3, 05.7).
 */
public class NhanVienDAO {

    /**
     * Lay toan bo danh muc ky nang chuyen mon trong bang dbo.KyNang.
     *
     * @return danh sach ky nang sap xep theo MaKyNang
     * @throws SQLException neu truy van that bai
     */
    public List<KyNang> layTatCaKyNang() throws SQLException {
        List<KyNang> danhSach = new ArrayList<>();
        String sql = "SELECT MaKyNang, TenKyNang, MoTa FROM dbo.KyNang ORDER BY MaKyNang ASC";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                danhSach.add(new KyNang(
                        rs.getString("MaKyNang"),
                        rs.getString("TenKyNang"),
                        rs.getString("MoTa")
                ));
            }
        }
        return danhSach;
    }

    /**
     * Dem tong so nhan vien theo bo loc de phuc vu phan trang 10 dong/trang.
     *
     * @param tuKhoa tim theo ho ten, ma NV hoac so dien thoai
     * @param vaiTro loc theo vai tro (TAT_CA hoac ma vai tro cu the)
     * @param trangThaiTaiKhoan loc theo trang thai (TAT_CA, DANG_HOAT_DONG, BI_KHOA, DA_NGHI)
     * @return tong so ban ghi khop bo loc
     * @throws SQLException neu truy van that bai
     */
    public int demNhanVien(String tuKhoa, String vaiTro, String trangThaiTaiKhoan) throws SQLException {
        List<Object> thamSo = new ArrayList<>();
        String menhDeWhere = taoMenhDeWhere(tuKhoa, vaiTro, trangThaiTaiKhoan, thamSo);
        String sql = "SELECT COUNT(*) FROM dbo.NhanVien nv "
                + "LEFT JOIN dbo.TaiKhoan tk ON tk.MaNhanVien = nv.MaNhanVien "
                + menhDeWhere;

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
     * Lay danh sach ho so nhan vien phan trang 10 dong/trang kem ky nang va trang thai van hanh thuc te.
     *
     * @param tuKhoa tu khoa tim kiem
     * @param vaiTro ma vai tro hoac TAT_CA
     * @param trangThaiTaiKhoan bo loc trang thai tai khoan/lam viec
     * @param trang trang hien tai (bat dau tu 1)
     * @param soDongMoiTrang so dong moi trang (chuan 10)
     * @return danh sach HoSoNhanVien
     * @throws SQLException neu truy van that bai
     */
    public List<HoSoNhanVien> layDanhSachPhanTrang(String tuKhoa, String vaiTro, String trangThaiTaiKhoan,
                                                   int trang, int soDongMoiTrang) throws SQLException {
        List<Object> thamSo = new ArrayList<>();
        String menhDeWhere = taoMenhDeWhere(tuKhoa, vaiTro, trangThaiTaiKhoan, thamSo);

        String sql = "SELECT nv.MaNhanVien, nv.HoTen, nv.NgaySinh, nv.SoDienThoai, nv.GioiTinh, "
                + "nv.DiaChi, nv.SoNamKinhNghiem, nv.BoPhan, nv.TrangThai, "
                + "tk.TenDangNhap, tk.VaiTro, tk.MatKhauBam, tk.MuoiSalt, tk.BuocDoiMatKhau, tk.HoatDong, "
                + "(SELECT COUNT(*) FROM dbo.PhieuTiepNhan ptn "
                + " WHERE ptn.MaNhanVienKiemTra = nv.MaNhanVien "
                + " AND ptn.TrangThaiPhanCongKT IN ('DA_PHAN_CONG', 'DANG_KIEM_TRA') "
                + " AND ptn.TrangThaiHoSo IN ('CHO_KIEM_TRA', 'DANG_KIEM_TRA')) AS SoPhieuDangKiemTra, "
                + "(SELECT COUNT(*) FROM dbo.ChiTietSuaChua ctsc "
                + " WHERE ctsc.MaThoThucHien = nv.MaNhanVien "
                + " AND (ctsc.TrangThaiSua IN ('DANG_SUA', 'CAN_SUA_LAI') "
                + " OR (ctsc.TrangThaiPhanCong = 'DA_GIAO' AND ctsc.TrangThaiSua = 'CHO_SUA'))) AS SoViecDangSua "
                + "FROM dbo.NhanVien nv "
                + "LEFT JOIN dbo.TaiKhoan tk ON tk.MaNhanVien = nv.MaNhanVien "
                + menhDeWhere
                + " ORDER BY CASE WHEN nv.TrangThai = 'DANG_LAM' THEN 0 ELSE 1 END, nv.MaNhanVien ASC "
                + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

        int offset = Math.max(0, (trang - 1) * soDongMoiTrang);
        thamSo.add(offset);
        thamSo.add(soDongMoiTrang);

        List<HoSoNhanVien> ketQua = new ArrayList<>();
        Map<String, NhanVien> mapNhanVien = new LinkedHashMap<>();
        Map<String, TaiKhoan> mapTaiKhoan = new HashMap<>();
        Map<String, String> mapTrangThai = new HashMap<>();

        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ganThamSo(ps, thamSo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NhanVien nv = docNhanVien(rs);
                    TaiKhoan tk = docTaiKhoan(rs, nv);
                    int soDangKiemTra = rs.getInt("SoPhieuDangKiemTra");
                    int soDangSua = rs.getInt("SoViecDangSua");
                    String trangThai = xacDinhTrangThaiVanHanh(nv, tk, soDangKiemTra, soDangSua);

                    mapNhanVien.put(nv.getMaNhanVien(), nv);
                    mapTaiKhoan.put(nv.getMaNhanVien(), tk);
                    mapTrangThai.put(nv.getMaNhanVien(), trangThai);
                }
            }

            Map<String, List<KyNang>> mapKyNang = layKyNangTheoDanhSachNhanVien(conn, mapNhanVien.keySet());
            for (Map.Entry<String, NhanVien> entry : mapNhanVien.entrySet()) {
                String maNV = entry.getKey();
                ketQua.add(new HoSoNhanVien(
                        entry.getValue(),
                        mapTaiKhoan.get(maNV),
                        mapKyNang.getOrDefault(maNV, new ArrayList<>()),
                        mapTrangThai.get(maNV)
                ));
            }
        }
        return ketQua;
    }

    /**
     * Them nhan vien moi kem tu dong cap tai khoan dang nhap bang MaNhanVien, MK mac dinh 123456
     * (BuocDoiMatKhau = 1) va gan danh sach ky nang trong cung 1 JDBC Transaction.
     *
     * @param nhanVien thong tin nhan vien (chua can ma)
     * @param danhSachKyNang danh sach ky nang duoc chon
     * @return ma nhan vien moi vua tao (vi du NV009)
     * @throws SQLException neu trung SDT hoac loi DB
     */
    public String themNhanVien(NhanVien nhanVien, List<KyNang> danhSachKyNang) throws SQLException {
        kiemTraQuyenQuanLy();
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                if (tonTaiSoDienThoai(conn, nhanVien.getSoDienThoai(), null)) {
                    throw new SQLException("Số điện thoại " + nhanVien.getSoDienThoai()
                            + " đã tồn tại cho nhân viên khác.");
                }

                String maMoi = SinhMaUtil.sinhMaMoi(conn, "NhanVien", "MaNhanVien", "NV", 3);
                nhanVien.setMaNhanVien(maMoi);

                String sqlNV = "INSERT INTO dbo.NhanVien "
                        + "(MaNhanVien, HoTen, NgaySinh, SoDienThoai, GioiTinh, DiaChi, SoNamKinhNghiem, BoPhan, TrangThai) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlNV)) {
                    ps.setString(1, maMoi);
                    ps.setString(2, nhanVien.getHoTen());
                    ps.setDate(3, Date.valueOf(nhanVien.getNgaySinh()));
                    ps.setString(4, nhanVien.getSoDienThoai());
                    ps.setString(5, nhanVien.getGioiTinh());
                    ps.setString(6, nhanVien.getDiaChi());
                    ps.setInt(7, nhanVien.getSoNamKinhNghiem());
                    ps.setString(8, nhanVien.getBoPhan());
                    ps.setString(9, nhanVien.getTrangThai());
                    ps.executeUpdate();
                }

                // Tu dong tao tai khoan dang nhap bang MaNhanVien, MK mac dinh 123456 va buoc doi lan dau.
                String muoi = MatKhauUtil.taoMuoiSalt();
                String bam = MatKhauUtil.bamMatKhau(MatKhauUtil.MAT_KHAU_MAC_DINH, muoi);
                boolean taiKhoanHoatDong = "DANG_LAM".equals(nhanVien.getTrangThai());

                String sqlTK = "INSERT INTO dbo.TaiKhoan "
                        + "(MaNhanVien, TenDangNhap, MatKhauBam, MuoiSalt, VaiTro, BuocDoiMatKhau, HoatDong) "
                        + "VALUES (?, ?, ?, ?, ?, 1, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlTK)) {
                    ps.setString(1, maMoi);
                    ps.setString(2, maMoi);
                    ps.setString(3, bam);
                    ps.setString(4, muoi);
                    ps.setString(5, nhanVien.getBoPhan());
                    ps.setBoolean(6, taiKhoanHoatDong);
                    ps.executeUpdate();
                }

                dongBoKyNangNhanVien(conn, maMoi, laVaiTroKyThuat(nhanVien.getBoPhan()) ? danhSachKyNang : null);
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
     * Cap nhat thong tin nhan vien, vai tro, ky nang trong cung 1 JDBC Transaction.
     * Bao ve Quan ly cuoi cung va tu dong khoa tai khoan khi chuyen sang DA_NGHI.
     *
     * @param nhanVien thong tin nhan vien can cap nhat
     * @param danhSachKyNang danh sach ky nang moi
     * @throws SQLException neu vi pham quy tac nghiep vu hoac loi DB
     */
    public void capNhatNhanVien(NhanVien nhanVien, List<KyNang> danhSachKyNang) throws SQLException {
        kiemTraQuyenQuanLy();
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                String maNV = nhanVien.getMaNhanVien();
                if (tonTaiSoDienThoai(conn, nhanVien.getSoDienThoai(), maNV)) {
                    throw new SQLException("Số điện thoại " + nhanVien.getSoDienThoai()
                            + " đã thuộc về nhân viên khác.");
                }

                boolean laQuanLyCu = laQuanLyDangHoatDong(conn, maNV);
                boolean vanLaQuanLyHoatDong = "QUAN_LY".equals(nhanVien.getBoPhan())
                        && "DANG_LAM".equals(nhanVien.getTrangThai());

                if (laQuanLyCu && !vanLaQuanLyHoatDong) {
                    if (maNV.equals(SessionNguoiDung.getMaNhanVien())) {
                        throw new SQLException("Không thể tự chuyển trạng thái nghỉ hoặc hạ quyền của chính mình.");
                    }
                    if (demQuanLyHoatDongKhac(conn, maNV) < 1) {
                        throw new SQLException("Không thể cho nghỉ hoặc đổi vai trò Quản lý hoạt động cuối cùng.");
                    }
                }

                String sqlNV = "UPDATE dbo.NhanVien "
                        + "SET HoTen = ?, NgaySinh = ?, SoDienThoai = ?, GioiTinh = ?, "
                        + "DiaChi = ?, SoNamKinhNghiem = ?, BoPhan = ?, TrangThai = ? "
                        + "WHERE MaNhanVien = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlNV)) {
                    ps.setString(1, nhanVien.getHoTen());
                    ps.setDate(2, Date.valueOf(nhanVien.getNgaySinh()));
                    ps.setString(3, nhanVien.getSoDienThoai());
                    ps.setString(4, nhanVien.getGioiTinh());
                    ps.setString(5, nhanVien.getDiaChi());
                    ps.setInt(6, nhanVien.getSoNamKinhNghiem());
                    ps.setString(7, nhanVien.getBoPhan());
                    ps.setString(8, nhanVien.getTrangThai());
                    ps.setString(9, maNV);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Không tìm thấy nhân viên " + maNV + " để cập nhật.");
                    }
                }

                // Khi chuyen NhanVien sang DA_NGHI, bat buoc tu dong khoa TaiKhoan trong cung Transaction.
                String sqlTK;
                if ("DA_NGHI".equals(nhanVien.getTrangThai())) {
                    sqlTK = "UPDATE dbo.TaiKhoan SET VaiTro = ?, HoatDong = 0 WHERE MaNhanVien = ?";
                } else {
                    sqlTK = "UPDATE dbo.TaiKhoan SET VaiTro = ? WHERE MaNhanVien = ?";
                }
                try (PreparedStatement ps = conn.prepareStatement(sqlTK)) {
                    ps.setString(1, nhanVien.getBoPhan());
                    ps.setString(2, maNV);
                    ps.executeUpdate();
                }

                dongBoKyNangNhanVien(conn, maNV, laVaiTroKyThuat(nhanVien.getBoPhan()) ? danhSachKyNang : null);
                thuHoiPhieuKhiKhongHoatDong(conn, maNV, nhanVien.getBoPhan(),
                        !"DA_NGHI".equals(nhanVien.getTrangThai()));
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Dat lai mat khau cua nhan vien ve mat khau mac dinh 123456 va bat BuocDoiMatKhau = 1.
     *
     * @param maNhanVien ma nhan vien can dat lai mat khau
     * @throws SQLException neu khong du quyen hoac loi DB
     */
    public void datLaiMatKhauMacDinh(String maNhanVien) throws SQLException {
        kiemTraQuyenQuanLy();
        String muoiMoi = MatKhauUtil.taoMuoiSalt();
        String bamMoi = MatKhauUtil.bamMatKhau(MatKhauUtil.MAT_KHAU_MAC_DINH, muoiMoi);
        String sqlCheck = "SELECT TrangThai FROM dbo.NhanVien WHERE MaNhanVien = ?";
        String sql = "UPDATE dbo.TaiKhoan "
                + "SET MatKhauBam = ?, MuoiSalt = ?, BuocDoiMatKhau = 1 "
                + "WHERE MaNhanVien = ?";
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try (PreparedStatement psCheck = conn.prepareStatement(sqlCheck)) {
                psCheck.setString(1, maNhanVien);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Không tìm thấy nhân viên " + maNhanVien + ".");
                    }
                    if ("DA_NGHI".equals(rs.getString("TrangThai"))) {
                        throw new SQLException("Nhân viên đã nghỉ việc, không thể đặt lại mật khẩu.");
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, bamMoi);
                ps.setString(2, muoiMoi);
                ps.setString(3, maNhanVien);
                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Không tìm thấy tài khoản của nhân viên " + maNhanVien + ".");
                }
            }
        }
    }

    /**
     * Khoa hoac mo khoa tai khoan nhan vien (co bao ve Quan ly cuoi cung va cam tu khoa chinh minh).
     *
     * @param maNhanVien ma nhan vien
     * @param hoatDong true de mo khoa, false de khoa
     * @throws SQLException neu vi pham quy tac bao ve hoac loi DB
     */
    public void capNhatTrangThaiTaiKhoan(String maNhanVien, boolean hoatDong) throws SQLException {
        kiemTraQuyenQuanLy();
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                if (!hoatDong) {
                    if (maNhanVien.equals(SessionNguoiDung.getMaNhanVien())) {
                        throw new SQLException("Không thể tự khóa tài khoản đang đăng nhập của chính mình.");
                    }
                    if (laQuanLyDangHoatDong(conn, maNhanVien) && demQuanLyHoatDongKhac(conn, maNhanVien) < 1) {
                        throw new SQLException("Không thể khóa tài khoản Quản lý hoạt động cuối cùng.");
                    }
                } else {
                    String sqlCheckNV = "SELECT TrangThai FROM dbo.NhanVien WHERE MaNhanVien = ?";
                    try (PreparedStatement ps = conn.prepareStatement(sqlCheckNV)) {
                        ps.setString(1, maNhanVien);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Không tìm thấy nhân viên " + maNhanVien + ".");
                            }
                            if ("DA_NGHI".equals(rs.getString("TrangThai"))) {
                                throw new SQLException("Nhân viên đang ở trạng thái Đã nghỉ. "
                                        + "Vui lòng chuyển về Đang làm trước khi mở khóa tài khoản.");
                            }
                        }
                    }
                }

                String sql = "UPDATE dbo.TaiKhoan SET HoatDong = ? WHERE MaNhanVien = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setBoolean(1, hoatDong);
                    ps.setString(2, maNhanVien);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Không tìm thấy tài khoản của nhân viên " + maNhanVien + ".");
                    }
                }

                if (!hoatDong) {
                    thuHoiPhieuKhiKhongHoatDong(conn, maNhanVien, null, false);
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
            throw new SQLException("Chỉ tài khoản Quản lý mới được phép thực hiện thao tác quản trị nhân sự.");
        }
    }

    /**
     * Khi nhân viên nghỉ việc, bị khóa tài khoản hoặc chuyển bộ phận, thu hồi phiếu/hạng mục đang dở dang
     * sang hàng chờ để Quản lý phân công lại cho nhân viên khác.
     */
    private void thuHoiPhieuKhiKhongHoatDong(Connection conn, String maNV, String boPhanMoi,
            boolean dangHoatDong) throws SQLException {
        int soPhieuKT = 0;
        int soHangMucSC = 0;

        if (!dangHoatDong || !"NHAN_VIEN_KIEM_TRA".equals(boPhanMoi)) {
            String sqlKT = "UPDATE dbo.PhieuTiepNhan "
                    + "SET MaNhanVienKiemTra = NULL, "
                    + "TrangThaiPhanCongKT = CASE "
                    + "    WHEN TrangThaiPhanCongKT IN ('DA_PHAN_CONG', 'DANG_KIEM_TRA') THEN 'CHO_PHAN_CONG' "
                    + "    ELSE TrangThaiPhanCongKT END "
                    + "WHERE MaNhanVienKiemTra = ? "
                    + "AND TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY')";
            try (PreparedStatement ps = conn.prepareStatement(sqlKT)) {
                ps.setString(1, maNV);
                soPhieuKT = ps.executeUpdate();
            }
        }

        if (!dangHoatDong || !"NHAN_VIEN_SUA_CHUA".equals(boPhanMoi)) {
            String sqlSC = "UPDATE ct "
                    + "SET ct.MaThoThucHien = NULL, "
                    + "ct.TrangThaiPhanCong = 'HANG_CHO', "
                    + "ct.TrangThaiSua = CASE WHEN ct.TrangThaiSua = 'DANG_SUA' THEN 'CHO_SUA' ELSE ct.TrangThaiSua END "
                    + "FROM dbo.ChiTietSuaChua ct "
                    + "INNER JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC = ct.MaPhieuSC "
                    + "INNER JOIN dbo.PhieuTiepNhan ptn ON ptn.MaPhieu = sc.MaPhieuTiepNhan "
                    + "WHERE ct.MaThoThucHien = ? "
                    + "AND ct.TrangThaiSua <> 'HOAN_THANH' "
                    + "AND ptn.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY')";
            try (PreparedStatement ps = conn.prepareStatement(sqlSC)) {
                ps.setString(1, maNV);
                soHangMucSC = ps.executeUpdate();
            }
        }

        int tongThuHoi = soPhieuKT + soHangMucSC;
        if (tongThuHoi > 0) {
            List<String> dsQuanLy = new ArrayList<>();
            String sqlQL = "SELECT tk.MaNhanVien FROM dbo.TaiKhoan tk "
                    + "INNER JOIN dbo.NhanVien nv ON nv.MaNhanVien = tk.MaNhanVien "
                    + "WHERE tk.VaiTro = 'QUAN_LY' AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM'";
            try (PreparedStatement ps = conn.prepareStatement(sqlQL);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    dsQuanLy.add(rs.getString("MaNhanVien"));
                }
            }
            ThongBaoDAO thongBaoDAO = new ThongBaoDAO();
            String noiDung = "Nhân viên " + maNV + " ngừng phụ trách: có " + tongThuHoi
                    + " phiếu/hạng mục đã chuyển vào tab Phiếu đang chờ để phân công lại.";
            for (String maQL : dsQuanLy) {
                thongBaoDAO.taoThongBao(conn, maQL, "Có phiếu chờ phân công lại", noiDung,
                        "NGOAI_LE", "CHO_PHAN_CONG");
            }
        }
    }

    private String taoMenhDeWhere(String tuKhoa, String vaiTro, String trangThaiTaiKhoan, List<Object> thamSo) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1 ");
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            String mau = "%" + tuKhoa.trim() + "%";
            where.append(" AND (nv.HoTen LIKE ? OR nv.MaNhanVien LIKE ? OR nv.SoDienThoai LIKE ?) ");
            thamSo.add(mau);
            thamSo.add(mau);
            thamSo.add(mau);
        }
        if (vaiTro != null && !vaiTro.isBlank() && !"TAT_CA".equals(vaiTro)) {
            where.append(" AND nv.BoPhan = ? ");
            thamSo.add(vaiTro);
        }
        if ("DANG_HOAT_DONG".equals(trangThaiTaiKhoan)) {
            where.append(" AND nv.TrangThai = 'DANG_LAM' AND tk.HoatDong = 1 ");
        } else if ("BI_KHOA".equals(trangThaiTaiKhoan)) {
            where.append(" AND nv.TrangThai = 'DANG_LAM' AND tk.HoatDong = 0 ");
        } else if ("DA_NGHI".equals(trangThaiTaiKhoan)) {
            where.append(" AND nv.TrangThai = 'DA_NGHI' ");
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

    private NhanVien docNhanVien(ResultSet rs) throws SQLException {
        Date ngaySinh = rs.getDate("NgaySinh");
        return new NhanVien(
                rs.getString("MaNhanVien"),
                rs.getString("HoTen"),
                ngaySinh == null ? null : ngaySinh.toLocalDate(),
                rs.getString("SoDienThoai"),
                rs.getString("GioiTinh"),
                rs.getString("DiaChi"),
                rs.getInt("SoNamKinhNghiem"),
                rs.getString("BoPhan"),
                rs.getString("TrangThai")
        );
    }

    private TaiKhoan docTaiKhoan(ResultSet rs, NhanVien nv) throws SQLException {
        String tenDangNhap = rs.getString("TenDangNhap");
        if (tenDangNhap == null) {
            return null;
        }
        return new TaiKhoan(
                nv,
                tenDangNhap,
                rs.getString("VaiTro"),
                rs.getString("MatKhauBam"),
                rs.getString("MuoiSalt"),
                rs.getBoolean("BuocDoiMatKhau"),
                rs.getBoolean("HoatDong")
        );
    }

    private String xacDinhTrangThaiVanHanh(NhanVien nv, TaiKhoan tk, int soDangKiemTra, int soDangSua) {
        if ("DA_NGHI".equals(nv.getTrangThai())) {
            return "Đã nghỉ";
        }
        if (tk != null && !tk.isHoatDong()) {
            return "TK bị khóa";
        }
        String vaiTro = tk != null ? tk.getVaiTro() : nv.getBoPhan();
        if ("NHAN_VIEN_KIEM_TRA".equals(vaiTro)) {
            return soDangKiemTra > 0 ? "Đang kiểm tra" : "Sẵn sàng";
        }
        if ("NHAN_VIEN_SUA_CHUA".equals(vaiTro)) {
            return soDangSua > 0 ? "Đang sửa" : "Sẵn sàng";
        }
        return "Đang trực";
    }

    private Map<String, List<KyNang>> layKyNangTheoDanhSachNhanVien(Connection conn, Set<String> dsMaNV)
            throws SQLException {
        Map<String, List<KyNang>> ketQua = new HashMap<>();
        if (dsMaNV.isEmpty()) {
            return ketQua;
        }
        StringBuilder placeholders = new StringBuilder();
        int dem = 0;
        for (int i = 0; i < dsMaNV.size(); i++) {
            if (i > 0) {
                placeholders.append(", ");
            }
            placeholders.append("?");
        }
        String sql = "SELECT nvkn.MaNhanVien, kn.MaKyNang, kn.TenKyNang, kn.MoTa "
                + "FROM dbo.NhanVienKyNang nvkn "
                + "INNER JOIN dbo.KyNang kn ON kn.MaKyNang = nvkn.MaKyNang "
                + "WHERE nvkn.MaNhanVien IN (" + placeholders + ") "
                + "ORDER BY kn.MaKyNang ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String ma : dsMaNV) {
                dem++;
                ps.setString(dem, ma);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maNV = rs.getString("MaNhanVien");
                    KyNang kn = new KyNang(
                            rs.getString("MaKyNang"),
                            rs.getString("TenKyNang"),
                            rs.getString("MoTa")
                    );
                    ketQua.computeIfAbsent(maNV, k -> new ArrayList<>()).add(kn);
                }
            }
        }
        return ketQua;
    }

    private boolean tonTaiSoDienThoai(Connection conn, String sdt, String boQuaMaNV) throws SQLException {
        String sql = boQuaMaNV == null
                ? "SELECT 1 FROM dbo.NhanVien WHERE SoDienThoai = ?"
                : "SELECT 1 FROM dbo.NhanVien WHERE SoDienThoai = ? AND MaNhanVien <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sdt);
            if (boQuaMaNV != null) {
                ps.setString(2, boQuaMaNV);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean laQuanLyDangHoatDong(Connection conn, String maNV) throws SQLException {
        String sql = "SELECT 1 FROM dbo.TaiKhoan tk "
                + "INNER JOIN dbo.NhanVien nv ON nv.MaNhanVien = tk.MaNhanVien "
                + "WHERE tk.MaNhanVien = ? AND tk.VaiTro = 'QUAN_LY' "
                + "AND tk.HoatDong = 1 AND nv.TrangThai = 'DANG_LAM'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private int demQuanLyHoatDongKhac(Connection conn, String maNVLoaiTru) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.TaiKhoan tk "
                + "INNER JOIN dbo.NhanVien nv ON nv.MaNhanVien = tk.MaNhanVien "
                + "WHERE tk.VaiTro = 'QUAN_LY' AND tk.HoatDong = 1 "
                + "AND nv.TrangThai = 'DANG_LAM' AND tk.MaNhanVien <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNVLoaiTru);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    private boolean laVaiTroKyThuat(String boPhan) {
        return "NHAN_VIEN_KIEM_TRA".equals(boPhan) || "NHAN_VIEN_SUA_CHUA".equals(boPhan);
    }

    private void dongBoKyNangNhanVien(Connection conn, String maNV, List<KyNang> danhSachMoi) throws SQLException {
        // Giu lai CapDo cu cua nhung ky nang da gan truoc do; ky nang moi gan mac dinh 'Kha'.
        Map<String, String> capDoCu = new HashMap<>();
        String sqlDocCu = "SELECT MaKyNang, CapDo FROM dbo.NhanVienKyNang WHERE MaNhanVien = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlDocCu)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    capDoCu.put(rs.getString("MaKyNang"), rs.getString("CapDo"));
                }
            }
        }

        String sqlXoa = "DELETE FROM dbo.NhanVienKyNang WHERE MaNhanVien = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlXoa)) {
            ps.setString(1, maNV);
            ps.executeUpdate();
        }

        if (danhSachMoi == null || danhSachMoi.isEmpty()) {
            return;
        }
        String sqlThem = "INSERT INTO dbo.NhanVienKyNang (MaNhanVien, MaKyNang, CapDo) VALUES (?, ?, ?)";
        Set<String> daThem = new HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement(sqlThem)) {
            for (KyNang kn : danhSachMoi) {
                if (kn == null || !daThem.add(kn.getMaKyNang())) {
                    continue;
                }
                ps.setString(1, maNV);
                ps.setString(2, kn.getMaKyNang());
                ps.setString(3, capDoCu.getOrDefault(kn.getMaKyNang(), "Khá"));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
