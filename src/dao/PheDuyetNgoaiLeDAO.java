package dao;

import connectDB.ConnectDB;
import entity.DuLieuChiTietHoaDon;
import entity.HoSoNgoaiLeQuayLai;
import entity.HoaDon;
import entity.KhachHang;
import entity.LoaiDongHoaDon;
import entity.LoaiHoaDon;
import entity.NhanVien;
import entity.PheDuyetNgoaiLe;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.TrangThaiHoaDon;
import entity.Xe;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import session.SessionNguoiDung;
import utils.SinhMaUtil;

/** DAO quản lý xe quay lại và phê duyệt ngoại lệ của Quản lý (04.7). */
public class PheDuyetNgoaiLeDAO {

    public static final String PHUONG_AN_BAO_HANH_0D = "BAO_HANH_MIEN_THU";
    public static final String PHUONG_AN_KHACH_TRA_PHI = "KHACH_TRA_PHI";
    public static final String PHUONG_AN_KIEM_TRA_THEM = "KIEM_TRA_THEM";

    private final ThongBaoDAO thongBaoDAO = new ThongBaoDAO();

    /** Gói kết quả số đếm 2 tab và danh sách xe quay lại/ngoại lệ của một trang. */
    public static class KetQuaTrangNgoaiLe {
        private final int tongChoDuyet;
        private final int tongDaXuLy;
        private final int tongKhopBoLoc;
        private final int trangHopLe;
        private final List<HoSoNgoaiLeQuayLai> danhSach;

        public KetQuaTrangNgoaiLe(int tongChoDuyet, int tongDaXuLy, int tongKhopBoLoc,
                                  int trangHopLe, List<HoSoNgoaiLeQuayLai> danhSach) {
            this.tongChoDuyet = tongChoDuyet;
            this.tongDaXuLy = tongDaXuLy;
            this.tongKhopBoLoc = tongKhopBoLoc;
            this.trangHopLe = trangHopLe;
            this.danhSach = danhSach;
        }

        public int getTongChoDuyet() {
            return tongChoDuyet;
        }

        public int getTongDaXuLy() {
            return tongDaXuLy;
        }

        public int getTongKhopBoLoc() {
            return tongKhopBoLoc;
        }

        public int getTrangHopLe() {
            return trangHopLe;
        }

        public List<HoSoNgoaiLeQuayLai> getDanhSach() {
            return danhSach;
        }
    }

    /** Tải số đếm 2 tab và danh sách ngoại lệ/xe quay lại phân trang trên một kết nối đọc. */
    public KetQuaTrangNgoaiLe taiTrangNgoaiLe(String tuKhoa, boolean chiChoDuyet,
                                              int trangCanTai, int soDongMoiTrang) throws SQLException {
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongCho = 0;
            int tongDaXuLy = 0;
            String sqlDemTab = "SELECT "
                    + "ISNULL(SUM(CASE WHEN pd.TrangThai = 'CHO_DUYET' "
                    + " OR (pd.MaPheDuyet IS NULL AND ptn.TrangThaiHoSo NOT IN ('DA_HUY', 'DA_BAN_GIAO')) THEN 1 ELSE 0 END), 0) AS TongCho, "
                    + "ISNULL(SUM(CASE WHEN pd.TrangThai IN ('DA_DUYET', 'TU_CHOI') THEN 1 ELSE 0 END), 0) AS TongDaXuLy "
                    + "FROM dbo.PhieuTiepNhan ptn "
                    + "LEFT JOIN dbo.PheDuyetNgoaiLe pd ON pd.MaPhieuTiepNhan = ptn.MaPhieu "
                    + "WHERE pd.MaPheDuyet IS NOT NULL "
                    + "OR (ptn.LoaiTiepNhan = 'QUAY_LAI' AND ptn.TrangThaiHoSo NOT IN ('DA_HUY', 'DA_BAN_GIAO'))";
            try (PreparedStatement ps = conn.prepareStatement(sqlDemTab);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    tongCho = rs.getInt("TongCho");
                    tongDaXuLy = rs.getInt("TongDaXuLy");
                }
            }

            List<Object> thamSo = new ArrayList<>();
            String where = taoMenhDeWhere(tuKhoa, chiChoDuyet, thamSo);

            int tongLoc = 0;
            String sqlDemLoc = "SELECT COUNT(*) "
                    + "FROM dbo.PhieuTiepNhan ptn "
                    + "INNER JOIN dbo.KhachHang kh ON kh.MaKH = ptn.MaKH "
                    + "INNER JOIN dbo.Xe xe ON xe.MaXe = ptn.MaXe "
                    + "LEFT JOIN dbo.PheDuyetNgoaiLe pd ON pd.MaPhieuTiepNhan = ptn.MaPhieu "
                    + where;
            try (PreparedStatement ps = conn.prepareStatement(sqlDemLoc)) {
                ganThamSo(ps, thamSo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        tongLoc = rs.getInt(1);
                    }
                }
            }

            int tongTrang = Math.max(1, (int) Math.ceil((double) tongLoc / soDongMoiTrang));
            int trangHopLe = Math.min(Math.max(1, trangCanTai), tongTrang);
            int offset = Math.max(0, (trangHopLe - 1) * soDongMoiTrang);

            List<Object> thamSoTrang = new ArrayList<>(thamSo);
            thamSoTrang.add(offset);
            thamSoTrang.add(soDongMoiTrang);

            String sqlTrang = "SELECT " + taoDanhSachCotSelect()
                    + taoFromVaJoin()
                    + where
                    + " ORDER BY CASE WHEN pd.MaPheDuyet IS NULL OR pd.TrangThai = 'CHO_DUYET' THEN 0 ELSE 1 END, "
                    + " COALESCE(pd.ThoiDiemDeNghi, ptn.ThoiGianNhan) DESC "
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

            List<HoSoNgoaiLeQuayLai> ds = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sqlTrang)) {
                ganThamSo(ps, thamSoTrang);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ds.add(docHoSoNgoaiLe(conn, rs, false));
                    }
                }
            }
            return new KetQuaTrangNgoaiLe(tongCho, tongDaXuLy, tongLoc, trangHopLe, ds);
        }
    }

    /** Lấy tối đa N hồ sơ ngoại lệ đang chờ duyệt (dùng cho màn 04.1). */
    public List<HoSoNgoaiLeQuayLai> layTopChoDuyet(Connection conn, int gioiHan) throws SQLException {
        String sql = "SELECT TOP (?) "
                + taoDanhSachCotSelect()
                + taoFromVaJoin()
                + " WHERE pd.TrangThai = 'CHO_DUYET' "
                + " OR (pd.MaPheDuyet IS NULL AND ptn.LoaiTiepNhan = 'QUAY_LAI' "
                + "  AND ptn.TrangThaiHoSo NOT IN ('DA_HUY', 'DA_BAN_GIAO')) "
                + " ORDER BY COALESCE(pd.ThoiDiemDeNghi, ptn.ThoiGianNhan) DESC";

        List<HoSoNgoaiLeQuayLai> ds = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, gioiHan));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(docHoSoNgoaiLe(conn, rs, false));
                }
            }
        }
        return ds;
    }

    /** Tìm chi tiết một hồ sơ ngoại lệ theo mã phê duyệt hoặc mã phiếu tiếp nhận. */
    public HoSoNgoaiLeQuayLai layChiTietTheoMa(String maCanTim) throws SQLException {
        if (maCanTim == null || maCanTim.isBlank()) {
            return null;
        }
        String sql = "SELECT TOP 1 " + taoDanhSachCotSelect()
                + taoFromVaJoin()
                + " WHERE pd.MaPheDuyet = ? OR ptn.MaPhieu = ? OR psc.MaPhieuSC = ?";
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String ma = maCanTim.trim();
            ps.setString(1, ma);
            ps.setString(2, ma);
            ps.setString(3, ma);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return docHoSoNgoaiLe(conn, rs, true);
                }
            }
        }
        return null;
    }

    /** Lưu quyết định phê duyệt/từ chối ngoại lệ và bắn thông báo chấm đỏ trong cùng một giao dịch. */
    public String xuLyQuyetDinhQuanLy(HoSoNgoaiLeQuayLai hoSo, String phuongAn, String ghiChuQuanLy)
            throws SQLException {
        kiemTraQuyenQuanLy();
        if (hoSo == null || hoSo.getPhieuTiepNhan() == null) {
            throw new SQLException("Không xác định được hồ sơ xe quay lại cần xử lý.");
        }
        String lyDoSach = ghiChuQuanLy == null ? "" : ghiChuQuanLy.trim();
        if (lyDoSach.length() < 5 || lyDoSach.length() > 900) {
            throw new SQLException("Vui lòng nhập ghi chú / lý do quyết định từ 5 đến 900 ký tự.");
        }

        String loaiNgoaiLe;
        String trangThaiMoi;
        String tienToLyDo;
        String tieuDeTB;
        String loaiTB;

        if (PHUONG_AN_BAO_HANH_0D.equals(phuongAn)) {
            loaiNgoaiLe = "BAO_HANH_MIEN_THU";
            trangThaiMoi = "DA_DUYET";
            tienToLyDo = "[Duyệt bảo hành miễn thu 0 đ] ";
            tieuDeTB = "Quản lý đã duyệt miễn thu 0 đ cho " + hoSo.getPhieuTiepNhan().getMaPhieu();
            loaiTB = "NGOAI_LE";
        } else if (PHUONG_AN_KHACH_TRA_PHI.equals(phuongAn)) {
            loaiNgoaiLe = "UU_TIEN_QUAY_LAI";
            trangThaiMoi = "TU_CHOI";
            tienToLyDo = "[Khách trả phí phát sinh mới — Lập báo giá] ";
            tieuDeTB = "Quản lý yêu cầu lập báo giá tính phí cho " + hoSo.getPhieuTiepNhan().getMaPhieu();
            loaiTB = "KIEM_TRA";
        } else if (PHUONG_AN_KIEM_TRA_THEM.equals(phuongAn)) {
            loaiNgoaiLe = "UU_TIEN_QUAY_LAI";
            trangThaiMoi = "TU_CHOI";
            tienToLyDo = "[Yêu cầu kiểm tra kỹ thuật thêm] ";
            tieuDeTB = "Quản lý yêu cầu kiểm tra lại xe " + hoSo.getPhieuTiepNhan().getXe().getBienSo();
            loaiTB = "KIEM_TRA";
        } else {
            throw new SQLException("Phương án quyết định không hợp lệ.");
        }

        String lyDoLuu = tienToLyDo + lyDoSach;
        if (lyDoLuu.length() > 1000) {
            lyDoLuu = lyDoLuu.substring(0, 1000);
        }

        String maQuanLy = SessionNguoiDung.getMaNhanVien();
        String maPhieu = hoSo.getPhieuTiepNhan().getMaPhieu();
        String maPhieuSC = hoSo.getPhieuSuaChua() == null ? null : hoSo.getPhieuSuaChua().getMaPhieuSC();
        String maPheDuyetCu = hoSo.getPheDuyet() == null ? null : hoSo.getPheDuyet().getMaPheDuyet();

        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                // Kiểm tra phiếu tiếp nhận chưa bị hủy/bàn giao trước khi phê duyệt.
                String sqlTrangThaiPTN = "SELECT TrangThaiHoSo FROM dbo.PhieuTiepNhan WITH (UPDLOCK, HOLDLOCK) "
                        + "WHERE MaPhieu = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlTrangThaiPTN)) {
                    ps.setString(1, maPhieu);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Không tìm thấy phiếu tiếp nhận " + maPhieu + ".");
                        }
                        String ttPTN = rs.getString("TrangThaiHoSo");
                        if ("DA_HUY".equals(ttPTN) || "DA_BAN_GIAO".equals(ttPTN)) {
                            throw new SQLException("Hồ sơ " + maPhieu + " đã kết thúc (" + ttPTN + "), không thể phê duyệt ngoại lệ.");
                        }
                    }
                }

                // Nếu giao diện mở lúc chưa có MaPheDuyet, kiểm tra lại trong DB để chống tạo trùng.
                String maCanCapNhat = maPheDuyetCu;
                if (maCanCapNhat == null) {
                    String sqlTimCoSan = "SELECT TOP 1 MaPheDuyet, TrangThai FROM dbo.PheDuyetNgoaiLe WITH (UPDLOCK, HOLDLOCK) "
                            + "WHERE MaPhieuTiepNhan = ? ORDER BY ThoiDiemDeNghi DESC";
                    try (PreparedStatement ps = conn.prepareStatement(sqlTimCoSan)) {
                        ps.setString(1, maPhieu);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                String maCoSan = rs.getString("MaPheDuyet");
                                String ttCoSan = rs.getString("TrangThai");
                                if (!"CHO_DUYET".equals(ttCoSan)) {
                                    throw new SQLException("Hồ sơ " + maPhieu + " đã được phê duyệt ngoại lệ trước đó (" + maCoSan + ").");
                                }
                                maCanCapNhat = maCoSan;
                            }
                        }
                    }
                }

                String maPheDuyetKetQua;
                if (maCanCapNhat == null) {
                    maPheDuyetKetQua = SinhMaUtil.sinhMaMoi(conn, "PheDuyetNgoaiLe", "MaPheDuyet", "PD-", 4);
                    String maNguoiDeNghi = hoSo.getNhanVienKiemTra() != null
                            ? hoSo.getNhanVienKiemTra().getMaNhanVien()
                            : (hoSo.getNguoiTiepNhan() != null ? hoSo.getNguoiTiepNhan().getMaNhanVien() : maQuanLy);

                    String sqlInsert = "INSERT INTO dbo.PheDuyetNgoaiLe "
                            + "(MaPheDuyet, MaPhieuTiepNhan, MaPhieuSC, LoaiNgoaiLe, LyDo, TrangThai, "
                            + "NguoiDeNghi, NguoiDuyet, ThoiDiemDeNghi, ThoiDiemDuyet) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATETIME(), SYSDATETIME())";
                    try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                        ps.setString(1, maPheDuyetKetQua);
                        ps.setString(2, maPhieu);
                        if (maPhieuSC != null && !maPhieuSC.isBlank()) {
                            ps.setString(3, maPhieuSC);
                        } else {
                            ps.setNull(3, Types.VARCHAR);
                        }
                        ps.setString(4, loaiNgoaiLe);
                        ps.setString(5, lyDoLuu);
                        ps.setString(6, trangThaiMoi);
                        ps.setString(7, maNguoiDeNghi);
                        ps.setString(8, maQuanLy);
                        ps.executeUpdate();
                    }
                } else {
                    String sqlCheck = "SELECT TrangThai FROM dbo.PheDuyetNgoaiLe WITH (UPDLOCK, HOLDLOCK) "
                            + "WHERE MaPheDuyet = ?";
                    try (PreparedStatement ps = conn.prepareStatement(sqlCheck)) {
                        ps.setString(1, maCanCapNhat);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Không tìm thấy phiếu ngoại lệ " + maCanCapNhat + ".");
                            }
                            if (!"CHO_DUYET".equals(rs.getString("TrangThai"))) {
                                throw new SQLException("Phiếu ngoại lệ " + maCanCapNhat + " đã được xử lý trước đó.");
                            }
                        }
                    }

                    String sqlUpdate = "UPDATE dbo.PheDuyetNgoaiLe "
                            + "SET LoaiNgoaiLe = ?, LyDo = ?, TrangThai = ?, "
                            + "NguoiDuyet = ?, ThoiDiemDuyet = SYSDATETIME() "
                            + "WHERE MaPheDuyet = ?";
                    try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                        ps.setString(1, loaiNgoaiLe);
                        ps.setString(2, lyDoLuu);
                        ps.setString(3, trangThaiMoi);
                        ps.setString(4, maQuanLy);
                        ps.setString(5, maCanCapNhat);
                        ps.executeUpdate();
                    }
                    maPheDuyetKetQua = maCanCapNhat;
                }

                // Tắt chấm đỏ NGOAI_LE cũ của Quản lý TRƯỚC khi tạo thông báo mới cho Lễ tân / NV kiểm tra.
                String sqlDocTB = "UPDATE dbo.ThongBao SET DaDoc = 1 "
                        + "WHERE Loai = 'NGOAI_LE' AND DaDoc = 0 "
                        + "AND NguoiNhan IN (SELECT MaNhanVien FROM dbo.NhanVien WHERE BoPhan = 'QUAN_LY') "
                        + "AND MaLienKet IN (?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(sqlDocTB)) {
                    ps.setString(1, maPheDuyetKetQua);
                    ps.setString(2, maPhieu);
                    ps.executeUpdate();
                }

                // Bắn thông báo chấm đỏ đúng người phụ trách theo ma trận sự kiện.
                String nguoiNhanTB;
                String maLienKetTB = (maPhieuSC != null && !maPhieuSC.isBlank()) ? maPhieuSC : maPhieu;
                boolean guiChoKiemTra = PHUONG_AN_KIEM_TRA_THEM.equals(phuongAn)
                        || PHUONG_AN_KHACH_TRA_PHI.equals(phuongAn);
                if (guiChoKiemTra && hoSo.getNhanVienKiemTra() != null) {
                    nguoiNhanTB = hoSo.getNhanVienKiemTra().getMaNhanVien();
                    maLienKetTB = maPhieu;
                } else if (hoSo.getNguoiTiepNhan() != null) {
                    nguoiNhanTB = hoSo.getNguoiTiepNhan().getMaNhanVien();
                    if (guiChoKiemTra) {
                        loaiTB = "NGOAI_LE";
                    }
                } else {
                    nguoiNhanTB = maQuanLy;
                }

                String noiDungTB = "Xe " + hoSo.getPhieuTiepNhan().getXe().getBienSo()
                        + " (" + maPhieu + ") — " + lyDoLuu;
                thongBaoDAO.taoThongBao(conn, nguoiNhanTB, tieuDeTB, noiDungTB, loaiTB, maLienKetTB);

                conn.commit();
                return maPheDuyetKetQua;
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
            throw new SQLException("Chỉ tài khoản Quản lý mới được phép phê duyệt ngoại lệ xe quay lại.");
        }
    }

    private String taoDanhSachCotSelect() {
        return "pd.MaPheDuyet, pd.LoaiNgoaiLe, pd.LyDo AS LyDoNgoaiLe, pd.TrangThai AS TrangThaiPD, "
                + "pd.ThoiDiemDeNghi, pd.ThoiDiemDuyet, "
                + "ndn.MaNhanVien AS MaNguoiDeNghi, ndn.HoTen AS TenNguoiDeNghi, "
                + "nd.MaNhanVien AS MaNguoiDuyet, nd.HoTen AS TenNguoiDuyet, "
                + "ptn.MaPhieu, ptn.YeuCauKhachHang, ptn.TinhTrangBanDau, ptn.ThoiGianNhan, ptn.MaPhieuGoc, "
                + "kh.MaKH, kh.HoTen AS TenKhachHang, kh.SoDienThoai AS SdtKhachHang, "
                + "xe.MaXe, xe.BienSo, xe.HangXe, xe.Model, "
                + "lt.MaNhanVien AS MaLeTan, lt.HoTen AS TenLeTan, "
                + "kt.MaNhanVien AS MaNVKiemTra, kt.HoTen AS TenNVKiemTra, "
                + "bkt.KetLuanChung, "
                + "psc.MaPhieuSC, psc.HanHoanThanh, psc.TrangThai AS TrangThaiSC, psc.ThoiDiemPhatHanh, "
                + "ptnGoc.MaPhieu AS MaPhieuGocThuc, ptnGoc.ThoiGianNhan AS ThoiGianNhanGoc, "
                + "ktGoc.MaNhanVien AS MaKTGoc, ktGoc.HoTen AS TenKTGoc, "
                + "bgxGoc.ThoiDiemGiao AS NgayBanGiaoGoc, "
                + "thoGoc.MaNhanVien AS MaThoGoc, thoGoc.HoTen AS TenThoGoc, "
                + "pscGoc.MaPhieuSC AS MaPhieuSCGoc, pscGoc.HanHoanThanh AS HanSCGoc, "
                + "pscGoc.TrangThai AS TrangThaiSCGoc, pscGoc.ThoiDiemPhatHanh AS PhatHanhSCGoc, "
                + "hdGoc.MaHoaDon AS MaHoaDonGoc, hdGoc.LoaiHoaDon AS LoaiHDGoc, "
                + "hdGoc.TrangThai AS TrangThaiHDGoc, hdGoc.ThoiDiemLap AS ThoiDiemLapHDGoc, "
                + "hdGoc.GhiChu AS GhiChuHDGoc, "
                + "nlHD.MaNhanVien AS MaNguoiLapHDGoc, nlHD.HoTen AS TenNguoiLapHDGoc ";
    }

    private String taoFromVaJoin() {
        return "FROM dbo.PhieuTiepNhan ptn "
                + "INNER JOIN dbo.KhachHang kh ON kh.MaKH = ptn.MaKH "
                + "INNER JOIN dbo.Xe xe ON xe.MaXe = ptn.MaXe "
                + "LEFT JOIN dbo.PheDuyetNgoaiLe pd ON pd.MaPhieuTiepNhan = ptn.MaPhieu "
                + "LEFT JOIN dbo.NhanVien ndn ON ndn.MaNhanVien = pd.NguoiDeNghi "
                + "LEFT JOIN dbo.NhanVien nd ON nd.MaNhanVien = pd.NguoiDuyet "
                + "LEFT JOIN dbo.NhanVien lt ON lt.MaNhanVien = ptn.NguoiTiepNhan "
                + "LEFT JOIN dbo.NhanVien kt ON kt.MaNhanVien = ptn.MaNhanVienKiemTra "
                + "LEFT JOIN dbo.BaoCaoKiemTra bkt ON bkt.MaPhieuTiepNhan = ptn.MaPhieu "
                + "OUTER APPLY (SELECT TOP 1 MaPhieuSC, HanHoanThanh, TrangThai, ThoiDiemPhatHanh "
                + " FROM dbo.PhieuSuaChua s WHERE s.MaPhieuTiepNhan = ptn.MaPhieu ORDER BY s.ThoiDiemPhatHanh DESC) psc "
                + "LEFT JOIN dbo.PhieuTiepNhan ptnGoc ON ptnGoc.MaPhieu = ptn.MaPhieuGoc "
                + "LEFT JOIN dbo.NhanVien ktGoc ON ktGoc.MaNhanVien = ptnGoc.MaNhanVienKiemTra "
                + "OUTER APPLY (SELECT TOP 1 MaPhieuSC, HanHoanThanh, TrangThai, ThoiDiemPhatHanh FROM dbo.PhieuSuaChua sGoc "
                + " WHERE sGoc.MaPhieuTiepNhan = ptnGoc.MaPhieu ORDER BY sGoc.ThoiDiemPhatHanh DESC) pscGoc "
                + "LEFT JOIN dbo.BanGiaoXe bgxGoc ON bgxGoc.MaPhieuSC = pscGoc.MaPhieuSC "
                + "OUTER APPLY (SELECT TOP 1 nv.MaNhanVien, nv.HoTen FROM dbo.ChiTietSuaChua ct "
                + " INNER JOIN dbo.NhanVien nv ON nv.MaNhanVien = ct.MaThoThucHien "
                + " WHERE ct.MaPhieuSC = pscGoc.MaPhieuSC ORDER BY ct.MaChiTietSC ASC) thoGoc "
                + "OUTER APPLY (SELECT TOP 1 hd.MaHoaDon, hd.LoaiHoaDon, hd.TrangThai, hd.NguoiLap, "
                + " hd.ThoiDiemLap, hd.GhiChu FROM dbo.HoaDon hd "
                + " WHERE hd.MaPhieuSC = pscGoc.MaPhieuSC AND hd.LoaiHoaDon = 'CHINH' "
                + " ORDER BY hd.ThoiDiemLap ASC) hdGoc "
                + "LEFT JOIN dbo.NhanVien nlHD ON nlHD.MaNhanVien = hdGoc.NguoiLap ";
    }

    private String taoMenhDeWhere(String tuKhoa, boolean chiChoDuyet, List<Object> thamSo) {
        StringBuilder where = new StringBuilder(" WHERE (pd.MaPheDuyet IS NOT NULL "
                + "OR (ptn.LoaiTiepNhan = 'QUAY_LAI' AND ptn.TrangThaiHoSo NOT IN ('DA_HUY', 'DA_BAN_GIAO'))) ");
        if (chiChoDuyet) {
            where.append(" AND (pd.TrangThai = 'CHO_DUYET' "
                    + "OR (pd.MaPheDuyet IS NULL AND ptn.TrangThaiHoSo NOT IN ('DA_HUY', 'DA_BAN_GIAO'))) ");
        } else {
            where.append(" AND pd.TrangThai IN ('DA_DUYET', 'TU_CHOI') ");
        }
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            String mau = "%" + tuKhoa.trim() + "%";
            where.append(" AND (ISNULL(pd.MaPheDuyet, '') LIKE ? OR ptn.MaPhieu LIKE ? "
                    + "OR xe.BienSo LIKE ? OR kh.HoTen LIKE ? OR ISNULL(ptn.MaPhieuGoc, '') LIKE ?) ");
            for (int i = 0; i < 5; i++) {
                thamSo.add(mau);
            }
        }
        return where.toString();
    }

    private HoSoNgoaiLeQuayLai docHoSoNgoaiLe(Connection conn, ResultSet rs, boolean coTaiHoaDonGoc) throws SQLException {
        KhachHang kh = new KhachHang(
                rs.getString("MaKH"),
                rs.getString("TenKhachHang"),
                rs.getString("SdtKhachHang")
        );
        Xe xe = new Xe(
                rs.getString("MaXe"),
                kh,
                rs.getString("BienSo"),
                rs.getString("HangXe"),
                rs.getString("Model")
        );

        PhieuTiepNhan ptnGoc = null;
        String maGoc = rs.getString("MaPhieuGocThuc");
        if (maGoc != null && !maGoc.isBlank()) {
            Timestamp tsGoc = rs.getTimestamp("ThoiGianNhanGoc");
            ptnGoc = new PhieuTiepNhan(maGoc, kh, xe, "",
                    tsGoc == null ? null : tsGoc.toLocalDateTime(), null, null, false, true, false);
        }

        Timestamp tsNhan = rs.getTimestamp("ThoiGianNhan");
        PhieuTiepNhan ptn = new PhieuTiepNhan(
                rs.getString("MaPhieu"),
                kh,
                xe,
                rs.getString("YeuCauKhachHang"),
                tsNhan == null ? null : tsNhan.toLocalDateTime(),
                null,
                ptnGoc,
                true,
                true,
                false
        );

        PhieuSuaChua psc = null;
        String maPSC = rs.getString("MaPhieuSC");
        if (maPSC != null && !maPSC.isBlank()) {
            psc = new PhieuSuaChua();
            psc.setMaPhieuSC(maPSC);
            psc.setPhieuTiepNhan(ptn);
            Timestamp tsHan = rs.getTimestamp("HanHoanThanh");
            Timestamp tsPH = rs.getTimestamp("ThoiDiemPhatHanh");
            if (tsHan != null) {
                psc.setHanHoanThanh(tsHan.toLocalDateTime());
            }
            psc.setTrangThai(rs.getString("TrangThaiSC"));
            if (tsPH != null) {
                psc.setThoiDiemPhatHanh(tsPH.toLocalDateTime());
            }
        }

        PheDuyetNgoaiLe pd = null;
        String maPD = rs.getString("MaPheDuyet");
        if (maPD != null && !maPD.isBlank()) {
            NhanVien nguoiDeNghi = new NhanVien(
                    rs.getString("MaNguoiDeNghi"),
                    rs.getString("TenNguoiDeNghi") == null ? rs.getString("MaNguoiDeNghi") : rs.getString("TenNguoiDeNghi")
            );
            String maND = rs.getString("MaNguoiDuyet");
            NhanVien nguoiDuyet = (maND != null && !maND.isBlank())
                    ? new NhanVien(maND, rs.getString("TenNguoiDuyet") == null ? maND : rs.getString("TenNguoiDuyet"))
                    : null;
            Timestamp tsDN = rs.getTimestamp("ThoiDiemDeNghi");
            Timestamp tsDuyet = rs.getTimestamp("ThoiDiemDuyet");
            pd = new PheDuyetNgoaiLe(
                    maPD,
                    ptn,
                    psc,
                    rs.getString("LoaiNgoaiLe"),
                    rs.getString("LyDoNgoaiLe"),
                    rs.getString("TrangThaiPD"),
                    nguoiDeNghi,
                    nguoiDuyet,
                    tsDN == null ? LocalDateTime.now() : tsDN.toLocalDateTime(),
                    tsDuyet == null ? null : tsDuyet.toLocalDateTime()
            );
        }

        String maLT = rs.getString("MaLeTan");
        NhanVien leTan = (maLT != null && !maLT.isBlank()) ? new NhanVien(maLT, rs.getString("TenLeTan")) : null;
        String maKT = rs.getString("MaNVKiemTra");
        NhanVien nvKT = (maKT != null && !maKT.isBlank()) ? new NhanVien(maKT, rs.getString("TenNVKiemTra")) : null;
        String maThoGoc = rs.getString("MaThoGoc");
        NhanVien thoGoc = (maThoGoc != null && !maThoGoc.isBlank())
                ? new NhanVien(maThoGoc, rs.getString("TenThoGoc")) : null;
        String maKTGoc = rs.getString("MaKTGoc");
        NhanVien ktGoc = (maKTGoc != null && !maKTGoc.isBlank())
                ? new NhanVien(maKTGoc, rs.getString("TenKTGoc")) : null;
        Timestamp tsGiaoGoc = rs.getTimestamp("NgayBanGiaoGoc");

        HoaDon hoaDonGoc = coTaiHoaDonGoc ? docHoaDonGoc(conn, rs, ptnGoc, kh, xe) : null;

        return new HoSoNgoaiLeQuayLai(
                pd, ptn, psc, leTan, nvKT,
                rs.getString("TinhTrangBanDau"),
                rs.getString("KetLuanChung"),
                tsGiaoGoc == null ? null : tsGiaoGoc.toLocalDateTime(),
                thoGoc, ktGoc, hoaDonGoc
        );
    }

    private HoaDon docHoaDonGoc(Connection conn, ResultSet rs, PhieuTiepNhan ptnGoc, KhachHang kh, Xe xe)
            throws SQLException {
        String maHD = rs.getString("MaHoaDonGoc");
        String maPSCGoc = rs.getString("MaPhieuSCGoc");
        if (maHD == null || maHD.isBlank() || maPSCGoc == null || maPSCGoc.isBlank() || ptnGoc == null) {
            return null;
        }
        PhieuSuaChua pscGoc = new PhieuSuaChua();
        pscGoc.setMaPhieuSC(maPSCGoc);
        pscGoc.setPhieuTiepNhan(ptnGoc);
        Timestamp tsHanGoc = rs.getTimestamp("HanSCGoc");
        Timestamp tsPHGoc = rs.getTimestamp("PhatHanhSCGoc");
        if (tsHanGoc != null) {
            pscGoc.setHanHoanThanh(tsHanGoc.toLocalDateTime());
        }
        if (rs.getString("TrangThaiSCGoc") != null) {
            pscGoc.setTrangThai(rs.getString("TrangThaiSCGoc"));
        }
        if (tsPHGoc != null) {
            pscGoc.setThoiDiemPhatHanh(tsPHGoc.toLocalDateTime());
        }

        String maNL = rs.getString("MaNguoiLapHDGoc");
        NhanVien nguoiLap = new NhanVien(
                maNL == null ? "NV002" : maNL,
                rs.getString("TenNguoiLapHDGoc") == null ? "Lễ tân" : rs.getString("TenNguoiLapHDGoc")
        );
        Timestamp tsLap = rs.getTimestamp("ThoiDiemLapHDGoc");
        LocalDateTime thoiDiemLap = tsLap == null ? LocalDateTime.now() : tsLap.toLocalDateTime();
        LoaiHoaDon loaiHD = LoaiHoaDon.tuMaCSDL(rs.getString("LoaiHDGoc"));
        TrangThaiHoaDon trangThaiHD = TrangThaiHoaDon.tuMaCSDL(rs.getString("TrangThaiHDGoc"));
        String ghiChu = rs.getString("GhiChuHDGoc");

        List<DuLieuChiTietHoaDon> dsChiTiet = new ArrayList<>();
        String sqlCT = "SELECT MaChiTietHD, LoaiDong, TenHangMuc, DonViTinh, SoLuong, DonGia, ThueSuatVAT "
                + "FROM dbo.ChiTietHoaDon WHERE MaHoaDon = ? ORDER BY MaChiTietHD ASC";
        try (PreparedStatement ps = conn.prepareStatement(sqlCT)) {
            ps.setString(1, maHD);
            try (ResultSet rsCT = ps.executeQuery()) {
                while (rsCT.next()) {
                    dsChiTiet.add(new DuLieuChiTietHoaDon(
                            rsCT.getString("MaChiTietHD"),
                            LoaiDongHoaDon.tuMaCSDL(rsCT.getString("LoaiDong")),
                            rsCT.getString("TenHangMuc"),
                            rsCT.getString("DonViTinh"),
                            rsCT.getDouble("SoLuong"),
                            rsCT.getLong("DonGia"),
                            DocThueSuatVAT.doc(rsCT, "ThueSuatVAT")
                    ));
                }
            }
        }
        if (dsChiTiet.isEmpty()) {
            return new HoaDon(maHD, pscGoc, null, kh, xe, loaiHD, trangThaiHD, nguoiLap, thoiDiemLap, ghiChu, List.of());
        }
        return HoaDon.lapHoaDon(maHD, pscGoc, null, kh, xe, loaiHD, trangThaiHD, nguoiLap, thoiDiemLap, ghiChu, dsChiTiet);
    }

    private void ganThamSo(PreparedStatement ps, List<Object> thamSo) throws SQLException {
        for (int i = 0; i < thamSo.size(); i++) {
            Object gt = thamSo.get(i);
            if (gt instanceof Integer) {
                ps.setInt(i + 1, (Integer) gt);
            } else {
                ps.setString(i + 1, String.valueOf(gt));
            }
        }
    }
}
