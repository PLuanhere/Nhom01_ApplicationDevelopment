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

/** DAO quản lý xe quay lại và phê duyệt ngoại lệ của Quản lý (04.7). */
public class PheDuyetNgoaiLeDAO {

    public static final String PHUONG_AN_BAO_HANH_0D = "BAO_HANH_MIEN_THU";
    public static final String PHUONG_AN_KHACH_TRA_PHI = "KHACH_TRA_PHI";

    private final ThongBaoDAO thongBaoDAO = new ThongBaoDAO();

    /** Gói kết quả số đếm 3 tab và danh sách xe quay lại/ngoại lệ của một trang. */
    public static class KetQuaTrangNgoaiLe {
        private final int tongChoDuyet;
        private final int tongDaXuLy;
        private final int tongPhieuCho;
        private final int tongKhopBoLoc;
        private final int trangHopLe;
        private final List<HoSoNgoaiLeQuayLai> danhSach;

        public KetQuaTrangNgoaiLe(int tongChoDuyet, int tongDaXuLy, int tongPhieuCho, int tongKhopBoLoc,
                                  int trangHopLe, List<HoSoNgoaiLeQuayLai> danhSach) {
            this.tongChoDuyet = tongChoDuyet;
            this.tongDaXuLy = tongDaXuLy;
            this.tongPhieuCho = tongPhieuCho;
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

        public int getTongPhieuCho() {
            return tongPhieuCho;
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

    /** Bản ghi phiếu/hạng mục đang chờ Quản lý phân công lại (nhân viên cũ nghỉ/khóa/chuyển bộ phận). */
    public static class PhieuChoPhanCong {
        public static final String LOAI_KIEM_TRA = "KIEM_TRA";
        public static final String LOAI_SUA_CHUA = "SUA_CHUA";

        private final String loaiViec;
        private final String maDoiTuong;
        private final String maPhieu;
        private final String bienSo;
        private final String tenKhachHang;
        private final String maKyNangYeuCau;
        private final String tenKyNangYeuCau;
        private final String moTaViec;
        private final String trangThaiHienTai;

        public PhieuChoPhanCong(String loaiViec, String maDoiTuong, String maPhieu, String bienSo,
                                String tenKhachHang, String maKyNangYeuCau, String tenKyNangYeuCau,
                                String moTaViec, String trangThaiHienTai) {
            this.loaiViec = loaiViec;
            this.maDoiTuong = maDoiTuong;
            this.maPhieu = maPhieu;
            this.bienSo = bienSo;
            this.tenKhachHang = tenKhachHang;
            this.maKyNangYeuCau = maKyNangYeuCau;
            this.tenKyNangYeuCau = tenKyNangYeuCau;
            this.moTaViec = moTaViec;
            this.trangThaiHienTai = trangThaiHienTai;
        }

        public String getLoaiViec() {
            return loaiViec;
        }

        public String getMaDoiTuong() {
            return maDoiTuong;
        }

        public String getMaPhieu() {
            return maPhieu;
        }

        public String getBienSo() {
            return bienSo;
        }

        public String getTenKhachHang() {
            return tenKhachHang;
        }

        public String getMaKyNangYeuCau() {
            return maKyNangYeuCau;
        }

        public String getTenKyNangYeuCau() {
            return tenKyNangYeuCau;
        }

        public String getMoTaViec() {
            return moTaViec;
        }

        public String getTrangThaiHienTai() {
            return trangThaiHienTai;
        }

        public String getTenLoaiHienThi() {
            return LOAI_KIEM_TRA.equals(loaiViec) ? "NV Kiểm tra" : "NV Sửa chữa";
        }
    }

    /** Gói kết quả phân trang cho tab Phiếu đang chờ phân công lại. */
    public static class KetQuaTrangPhieuCho {
        private final int tongChoDuyet;
        private final int tongDaXuLy;
        private final int tongPhieuCho;
        private final int tongKhopBoLoc;
        private final int trangHopLe;
        private final List<PhieuChoPhanCong> danhSach;

        public KetQuaTrangPhieuCho(int tongChoDuyet, int tongDaXuLy, int tongPhieuCho, int tongKhopBoLoc,
                                   int trangHopLe, List<PhieuChoPhanCong> danhSach) {
            this.tongChoDuyet = tongChoDuyet;
            this.tongDaXuLy = tongDaXuLy;
            this.tongPhieuCho = tongPhieuCho;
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

        public int getTongPhieuCho() {
            return tongPhieuCho;
        }

        public int getTongKhopBoLoc() {
            return tongKhopBoLoc;
        }

        public int getTrangHopLe() {
            return trangHopLe;
        }

        public List<PhieuChoPhanCong> getDanhSach() {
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
                    + "ISNULL(SUM(CASE WHEN pd.TrangThai = 'CHO_DUYET' THEN 1 ELSE 0 END), 0) AS TongCho, "
                    + "ISNULL(SUM(CASE WHEN pd.TrangThai IN ('DA_DUYET', 'TU_CHOI') THEN 1 ELSE 0 END), 0) AS TongDaXuLy "
                    + "FROM dbo.PhieuTiepNhan ptn "
                    + "INNER JOIN dbo.PheDuyetNgoaiLe pd ON pd.MaPhieuTiepNhan = ptn.MaPhieu";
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
            int tongPhieuCho = demPhieuChoPhanCong(conn);
            return new KetQuaTrangNgoaiLe(tongCho, tongDaXuLy, tongPhieuCho, tongLoc, trangHopLe, ds);
        }
    }

    /** Lấy tối đa N hồ sơ ngoại lệ đang chờ duyệt (dùng cho màn 04.1). */
    public List<HoSoNgoaiLeQuayLai> layTopChoDuyet(Connection conn, int gioiHan) throws SQLException {
        String sql = "SELECT TOP (?) "
                + taoDanhSachCotSelect()
                + taoFromVaJoin()
                + " WHERE pd.TrangThai = 'CHO_DUYET' "
                + " ORDER BY pd.ThoiDiemDeNghi DESC";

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
            tieuDeTB = "Quản lý đã duyệt bảo hành miễn thu 0 đ cho " + hoSo.getPhieuTiepNhan().getMaPhieu();
            loaiTB = "BAO_GIA";
        } else if (PHUONG_AN_KHACH_TRA_PHI.equals(phuongAn)) {
            loaiNgoaiLe = "UU_TIEN_QUAY_LAI";
            trangThaiMoi = "TU_CHOI";
            tienToLyDo = "[Từ chối bảo hành — Khách trả phí phát sinh mới] ";
            tieuDeTB = "Quản lý yêu cầu lập báo giá tính phí cho " + hoSo.getPhieuTiepNhan().getMaPhieu();
            loaiTB = "BAO_GIA";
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

                // Chỉ cho phép Quản lý phê duyệt sau khi NV Kiểm tra đã đối chiếu và gửi đề nghị.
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
                if (maCanCapNhat == null) {
                    throw new SQLException("Hồ sơ " + maPhieu + " chưa được Nhân viên kiểm tra đối chiếu và gửi đề nghị duyệt.");
                }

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
                        + "MaPhieuSC = COALESCE(MaPhieuSC, ?), "
                        + "NguoiDuyet = ?, ThoiDiemDuyet = SYSDATETIME() "
                        + "WHERE MaPheDuyet = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                    ps.setString(1, loaiNgoaiLe);
                    ps.setString(2, lyDoLuu);
                    ps.setString(3, trangThaiMoi);
                    if (maPhieuSC != null && !maPhieuSC.isBlank()) {
                        ps.setString(4, maPhieuSC);
                    } else {
                        ps.setNull(4, Types.VARCHAR);
                    }
                    ps.setString(5, maQuanLy);
                    ps.setString(6, maCanCapNhat);
                    ps.executeUpdate();
                }
                String maPheDuyetKetQua = maCanCapNhat;

                // Nếu chưa phát hành lệnh sửa chữa, chuyển hồ sơ sang CHO_BAO_GIA để NV Kiểm tra tiếp tục lập báo giá/lệnh sửa.
                boolean daCoPhieuSuaChua = maPhieuSC != null && !maPhieuSC.isBlank();
                if (!daCoPhieuSuaChua) {
                    String sqlChuyenBaoGia = "UPDATE dbo.PhieuTiepNhan "
                            + "SET TrangThaiPhanCongKT = 'DA_KIEM_TRA', TrangThaiHoSo = 'CHO_BAO_GIA' "
                            + "WHERE MaPhieu = ?";
                    try (PreparedStatement ps = conn.prepareStatement(sqlChuyenBaoGia)) {
                        ps.setString(1, maPhieu);
                        ps.executeUpdate();
                    }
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

                // Bắn thông báo chấm đỏ đúng người xử lý bước kế tiếp.
                String nguoiNhanTB;
                String maLienKetTB;
                if (!daCoPhieuSuaChua && hoSo.getNhanVienKiemTra() != null) {
                    nguoiNhanTB = hoSo.getNhanVienKiemTra().getMaNhanVien();
                    maLienKetTB = maPhieu;
                    loaiTB = "BAO_GIA";
                } else if (daCoPhieuSuaChua && PHUONG_AN_BAO_HANH_0D.equals(phuongAn)
                        && hoSo.getNguoiTiepNhan() != null) {
                    nguoiNhanTB = hoSo.getNguoiTiepNhan().getMaNhanVien();
                    maLienKetTB = maPhieuSC;
                    loaiTB = "NGOAI_LE";
                } else if (hoSo.getNguoiTiepNhan() != null) {
                    nguoiNhanTB = hoSo.getNguoiTiepNhan().getMaNhanVien();
                    maLienKetTB = maPhieu;
                    loaiTB = "NGOAI_LE";
                } else {
                    nguoiNhanTB = maQuanLy;
                    maLienKetTB = maPhieu;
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
        StringBuilder where = new StringBuilder(" WHERE pd.MaPheDuyet IS NOT NULL ");
        if (chiChoDuyet) {
            where.append(" AND pd.TrangThai = 'CHO_DUYET' ");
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

    /** Tải danh sách phiếu kiểm tra và hạng mục sửa chữa đang chờ Quản lý phân công lại. */
    public KetQuaTrangPhieuCho taiTrangPhieuChoPhanCong(String tuKhoa, int trangCanTai,
                                                        int soDongMoiTrang) throws SQLException {
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongCho = 0;
            int tongDaXuLy = 0;
            String sqlDemTab = "SELECT "
                    + "ISNULL(SUM(CASE WHEN pd.TrangThai = 'CHO_DUYET' THEN 1 ELSE 0 END), 0) AS TongCho, "
                    + "ISNULL(SUM(CASE WHEN pd.TrangThai IN ('DA_DUYET', 'TU_CHOI') THEN 1 ELSE 0 END), 0) AS TongDaXuLy "
                    + "FROM dbo.PhieuTiepNhan ptn "
                    + "INNER JOIN dbo.PheDuyetNgoaiLe pd ON pd.MaPhieuTiepNhan = ptn.MaPhieu";
            try (PreparedStatement ps = conn.prepareStatement(sqlDemTab);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    tongCho = rs.getInt("TongCho");
                    tongDaXuLy = rs.getInt("TongDaXuLy");
                }
            }
            int tongPhieuCho = demPhieuChoPhanCong(conn);

            String nguonUnion = taoNguonPhieuChoPhanCong();
            List<Object> thamSo = new ArrayList<>();
            String whereTim = "";
            if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
                String mau = "%" + tuKhoa.trim() + "%";
                whereTim = " WHERE (MaDoiTuong LIKE ? OR MaPhieu LIKE ? OR BienSo LIKE ? "
                        + "OR TenKhachHang LIKE ? OR MoTaViec LIKE ?) ";
                for (int i = 0; i < 5; i++) {
                    thamSo.add(mau);
                }
            }

            int tongLoc = 0;
            String sqlDem = "SELECT COUNT(*) FROM (" + nguonUnion + ") ds " + whereTim;
            try (PreparedStatement ps = conn.prepareStatement(sqlDem)) {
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

            String sqlTrang = "SELECT LoaiViec, MaDoiTuong, MaPhieu, BienSo, TenKhachHang, "
                    + "MaKyNangYeuCau, TenKyNangYeuCau, MoTaViec, TrangThaiHienTai "
                    + "FROM (" + nguonUnion + ") ds "
                    + whereTim
                    + "ORDER BY MocThoiGian ASC, MaDoiTuong ASC "
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

            List<PhieuChoPhanCong> ds = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sqlTrang)) {
                ganThamSo(ps, thamSoTrang);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ds.add(new PhieuChoPhanCong(
                                rs.getString("LoaiViec"),
                                rs.getString("MaDoiTuong"),
                                rs.getString("MaPhieu"),
                                rs.getString("BienSo"),
                                rs.getString("TenKhachHang"),
                                rs.getString("MaKyNangYeuCau"),
                                rs.getString("TenKyNangYeuCau"),
                                rs.getString("MoTaViec"),
                                rs.getString("TrangThaiHienTai")
                        ));
                    }
                }
            }
            return new KetQuaTrangPhieuCho(tongCho, tongDaXuLy, tongPhieuCho, tongLoc, trangHopLe, ds);
        }
    }

    /** Lấy danh sách nhân viên đang làm việc phù hợp để phân công lại. */
    public List<NhanVien> layDanhSachNhanVienPhuHop(String loaiViec, String maKyNangYeuCau) throws SQLException {
        List<NhanVien> ds = new ArrayList<>();
        String sql;
        boolean locKyNang = PhieuChoPhanCong.LOAI_SUA_CHUA.equals(loaiViec)
                && maKyNangYeuCau != null && !maKyNangYeuCau.isBlank();
        if (PhieuChoPhanCong.LOAI_KIEM_TRA.equals(loaiViec)) {
            sql = "SELECT nv.MaNhanVien, nv.HoTen, nv.BoPhan "
                    + "FROM dbo.NhanVien nv "
                    + "INNER JOIN dbo.TaiKhoan tk ON tk.MaNhanVien = nv.MaNhanVien "
                    + "WHERE nv.BoPhan = 'NHAN_VIEN_KIEM_TRA' AND nv.TrangThai = 'DANG_LAM' AND tk.HoatDong = 1 "
                    + "ORDER BY nv.MaNhanVien ASC";
        } else if (locKyNang) {
            sql = "SELECT nv.MaNhanVien, nv.HoTen, nv.BoPhan "
                    + "FROM dbo.NhanVien nv "
                    + "INNER JOIN dbo.TaiKhoan tk ON tk.MaNhanVien = nv.MaNhanVien "
                    + "INNER JOIN dbo.NhanVienKyNang kn ON kn.MaNhanVien = nv.MaNhanVien "
                    + "WHERE nv.BoPhan = 'NHAN_VIEN_SUA_CHUA' AND nv.TrangThai = 'DANG_LAM' AND tk.HoatDong = 1 "
                    + "AND kn.MaKyNang = ? "
                    + "ORDER BY nv.MaNhanVien ASC";
        } else {
            sql = "SELECT nv.MaNhanVien, nv.HoTen, nv.BoPhan "
                    + "FROM dbo.NhanVien nv "
                    + "INNER JOIN dbo.TaiKhoan tk ON tk.MaNhanVien = nv.MaNhanVien "
                    + "WHERE nv.BoPhan = 'NHAN_VIEN_SUA_CHUA' AND nv.TrangThai = 'DANG_LAM' AND tk.HoatDong = 1 "
                    + "ORDER BY nv.MaNhanVien ASC";
        }
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (locKyNang) {
                ps.setString(1, maKyNangYeuCau);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NhanVien nv = new NhanVien(rs.getString("MaNhanVien"), rs.getString("HoTen"));
                    nv.setBoPhan(rs.getString("BoPhan"));
                    ds.add(nv);
                }
            }
        }
        return ds;
    }

    /** Phân công lại một phiếu kiểm tra hoặc hạng mục sửa chữa cho nhân viên đang hoạt động. */
    public void phanCongLaiNhanVien(String loaiViec, String maDoiTuong, String maNhanVienMoi) throws SQLException {
        kiemTraQuyenQuanLy();
        if (maDoiTuong == null || maDoiTuong.isBlank() || maNhanVienMoi == null || maNhanVienMoi.isBlank()) {
            throw new SQLException("Thiếu thông tin phiếu hoặc nhân viên cần phân công.");
        }
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                if (PhieuChoPhanCong.LOAI_KIEM_TRA.equals(loaiViec)) {
                    kiemTraNhanVienHopLe(conn, maNhanVienMoi, "NHAN_VIEN_KIEM_TRA", null);
                    String trangThaiHoSo = null;
                    String sqlDoc = "SELECT TrangThaiHoSo FROM dbo.PhieuTiepNhan WITH (UPDLOCK, HOLDLOCK) "
                            + "WHERE MaPhieu = ? AND TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY')";
                    try (PreparedStatement ps = conn.prepareStatement(sqlDoc)) {
                        ps.setString(1, maDoiTuong);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Phiếu " + maDoiTuong + " không còn hoạt động để phân công.");
                            }
                            trangThaiHoSo = rs.getString("TrangThaiHoSo");
                        }
                    }

                    String sqlCapNhat = "UPDATE dbo.PhieuTiepNhan "
                            + "SET MaNhanVienKiemTra = ?, "
                            + "TrangThaiPhanCongKT = CASE "
                            + "    WHEN TrangThaiPhanCongKT IN ('CHO_PHAN_CONG', 'HANG_CHO') THEN 'DA_PHAN_CONG' "
                            + "    ELSE TrangThaiPhanCongKT END "
                            + "WHERE MaPhieu = ?";
                    try (PreparedStatement ps = conn.prepareStatement(sqlCapNhat)) {
                        ps.setString(1, maNhanVienMoi);
                        ps.setString(2, maDoiTuong);
                        ps.executeUpdate();
                    }

                    String sqlBaoCao = "UPDATE dbo.BaoCaoKiemTra SET NguoiKiemTra = ? "
                            + "WHERE MaPhieuTiepNhan = ? AND TrangThai = 'DANG_KIEM_TRA'";
                    try (PreparedStatement ps = conn.prepareStatement(sqlBaoCao)) {
                        ps.setString(1, maNhanVienMoi);
                        ps.setString(2, maDoiTuong);
                        ps.executeUpdate();
                    }

                    String loaiTB = "KIEM_TRA";
                    String maLienKet = maDoiTuong;
                    if ("CHO_BAO_GIA".equals(trangThaiHoSo) || "CHO_DUYET_GIA".equals(trangThaiHoSo)) {
                        loaiTB = "BAO_GIA";
                    } else if ("CHO_NGHIEM_THU".equals(trangThaiHoSo)) {
                        loaiTB = "NGHIEM_THU";
                        String sqlSC = "SELECT TOP 1 MaPhieuSC FROM dbo.PhieuSuaChua "
                                + "WHERE MaPhieuTiepNhan = ? ORDER BY ThoiDiemPhatHanh DESC";
                        try (PreparedStatement ps = conn.prepareStatement(sqlSC)) {
                            ps.setString(1, maDoiTuong);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next()) {
                                    maLienKet = rs.getString("MaPhieuSC");
                                }
                            }
                        }
                    }
                    thongBaoDAO.taoThongBao(conn, maNhanVienMoi, "Quản lý phân công hồ sơ " + maDoiTuong,
                            "Bạn vừa được Quản lý phân công phụ trách hồ sơ " + maDoiTuong + ".",
                            loaiTB, maLienKet);
                } else if (PhieuChoPhanCong.LOAI_SUA_CHUA.equals(loaiViec)) {
                    String maKyNang = null;
                    String tenHangMuc = null;
                    String sqlDoc = "SELECT ct.MaKyNangYeuCau, ct.TenHangMuc "
                            + "FROM dbo.ChiTietSuaChua ct WITH (UPDLOCK, HOLDLOCK) "
                            + "INNER JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC = ct.MaPhieuSC "
                            + "INNER JOIN dbo.PhieuTiepNhan ptn ON ptn.MaPhieu = sc.MaPhieuTiepNhan "
                            + "WHERE ct.MaChiTietSC = ? AND ct.TrangThaiSua <> 'HOAN_THANH' "
                            + "AND ptn.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY')";
                    try (PreparedStatement ps = conn.prepareStatement(sqlDoc)) {
                        ps.setString(1, maDoiTuong);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Hạng mục " + maDoiTuong + " không còn chờ phân công.");
                            }
                            maKyNang = rs.getString("MaKyNangYeuCau");
                            tenHangMuc = rs.getString("TenHangMuc");
                        }
                    }

                    kiemTraNhanVienHopLe(conn, maNhanVienMoi, "NHAN_VIEN_SUA_CHUA", maKyNang);

                    boolean thoDangBan = false;
                    String sqlBan = "SELECT TOP 1 1 FROM dbo.ChiTietSuaChua "
                            + "WHERE MaThoThucHien = ? "
                            + "AND (TrangThaiSua IN ('DANG_SUA', 'CAN_SUA_LAI') "
                            + "     OR (TrangThaiSua = 'CHO_SUA' AND TrangThaiPhanCong = 'DA_GIAO'))";
                    try (PreparedStatement ps = conn.prepareStatement(sqlBan)) {
                        ps.setString(1, maNhanVienMoi);
                        try (ResultSet rs = ps.executeQuery()) {
                            thoDangBan = rs.next();
                        }
                    }

                    String trangThaiPC = thoDangBan ? "HANG_CHO" : "DA_GIAO";
                    String sqlCapNhat = "UPDATE dbo.ChiTietSuaChua "
                            + "SET MaThoThucHien = ?, TrangThaiPhanCong = ? "
                            + "WHERE MaChiTietSC = ?";
                    try (PreparedStatement ps = conn.prepareStatement(sqlCapNhat)) {
                        ps.setString(1, maNhanVienMoi);
                        ps.setString(2, trangThaiPC);
                        ps.setString(3, maDoiTuong);
                        ps.executeUpdate();
                    }

                    String loaiTB = thoDangBan ? "HANG_CHO" : "SUA_CHUA";
                    thongBaoDAO.taoThongBao(conn, maNhanVienMoi, "Quản lý phân công hạng mục " + maDoiTuong,
                            "Bạn được phân công thực hiện: " + (tenHangMuc == null ? maDoiTuong : tenHangMuc) + ".",
                            loaiTB, maDoiTuong);
                } else {
                    throw new SQLException("Loại công việc phân công không hợp lệ.");
                }

                // Nếu không còn phiếu nào chờ phân công lại, tắt chấm đỏ CHO_PHAN_CONG của Quản lý.
                if (demPhieuChoPhanCong(conn) == 0) {
                    String sqlTatTB = "UPDATE dbo.ThongBao SET DaDoc = 1 "
                            + "WHERE Loai = 'NGOAI_LE' AND MaLienKet = 'CHO_PHAN_CONG' AND DaDoc = 0";
                    try (PreparedStatement ps = conn.prepareStatement(sqlTatTB)) {
                        ps.executeUpdate();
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

    private void kiemTraNhanVienHopLe(Connection conn, String maNV, String boPhanYeuCau,
                                      String maKyNangYeuCau) throws SQLException {
        String sql = "SELECT 1 FROM dbo.NhanVien nv "
                + "INNER JOIN dbo.TaiKhoan tk ON tk.MaNhanVien = nv.MaNhanVien "
                + "WHERE nv.MaNhanVien = ? AND nv.BoPhan = ? "
                + "AND nv.TrangThai = 'DANG_LAM' AND tk.HoatDong = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNV);
            ps.setString(2, boPhanYeuCau);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Nhân viên được chọn không còn hoạt động hoặc không đúng bộ phận.");
                }
            }
        }
        if (maKyNangYeuCau != null && !maKyNangYeuCau.isBlank()) {
            String sqlKN = "SELECT 1 FROM dbo.NhanVienKyNang WHERE MaNhanVien = ? AND MaKyNang = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlKN)) {
                ps.setString(1, maNV);
                ps.setString(2, maKyNangYeuCau);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Nhân viên được chọn chưa có kỹ năng yêu cầu của hạng mục này.");
                    }
                }
            }
        }
    }

    private int demPhieuChoPhanCong(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM (" + taoNguonPhieuChoPhanCong() + ") ds";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        }
    }

    private String taoNguonPhieuChoPhanCong() {
        return "SELECT 'KIEM_TRA' AS LoaiViec, ptn.MaPhieu AS MaDoiTuong, ptn.MaPhieu AS MaPhieu, "
                + "xe.BienSo, kh.HoTen AS TenKhachHang, "
                + "CAST(NULL AS VARCHAR(20)) AS MaKyNangYeuCau, N'Kiểm tra / Phụ trách hồ sơ' AS TenKyNangYeuCau, "
                + "ptn.YeuCauKhachHang AS MoTaViec, ptn.TrangThaiHoSo AS TrangThaiHienTai, "
                + "ptn.ThoiGianNhan AS MocThoiGian "
                + "FROM dbo.PhieuTiepNhan ptn "
                + "INNER JOIN dbo.Xe xe ON xe.MaXe = ptn.MaXe "
                + "INNER JOIN dbo.KhachHang kh ON kh.MaKH = ptn.MaKH "
                + "LEFT JOIN dbo.NhanVien nv ON nv.MaNhanVien = ptn.MaNhanVienKiemTra "
                + "LEFT JOIN dbo.TaiKhoan tk ON tk.MaNhanVien = ptn.MaNhanVienKiemTra "
                + "WHERE ptn.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY') "
                + "AND ((ptn.MaNhanVienKiemTra IS NULL AND ptn.TrangThaiPhanCongKT <> 'HANG_CHO') "
                + "     OR (ptn.MaNhanVienKiemTra IS NOT NULL "
                + "         AND (nv.TrangThai <> 'DANG_LAM' OR tk.HoatDong = 0 OR nv.BoPhan <> 'NHAN_VIEN_KIEM_TRA'))) "
                + "UNION ALL "
                + "SELECT 'SUA_CHUA' AS LoaiViec, ct.MaChiTietSC AS MaDoiTuong, ptn.MaPhieu AS MaPhieu, "
                + "xe.BienSo, kh.HoTen AS TenKhachHang, "
                + "ct.MaKyNangYeuCau, ISNULL(kn.TenKyNang, N'Sửa chữa') AS TenKyNangYeuCau, "
                + "ct.TenHangMuc AS MoTaViec, ct.TrangThaiSua AS TrangThaiHienTai, "
                + "sc.ThoiDiemPhatHanh AS MocThoiGian "
                + "FROM dbo.ChiTietSuaChua ct "
                + "INNER JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC = ct.MaPhieuSC "
                + "INNER JOIN dbo.PhieuTiepNhan ptn ON ptn.MaPhieu = sc.MaPhieuTiepNhan "
                + "INNER JOIN dbo.Xe xe ON xe.MaXe = ptn.MaXe "
                + "INNER JOIN dbo.KhachHang kh ON kh.MaKH = ptn.MaKH "
                + "LEFT JOIN dbo.KyNang kn ON kn.MaKyNang = ct.MaKyNangYeuCau "
                + "LEFT JOIN dbo.NhanVien nv ON nv.MaNhanVien = ct.MaThoThucHien "
                + "LEFT JOIN dbo.TaiKhoan tk ON tk.MaNhanVien = ct.MaThoThucHien "
                + "WHERE ct.TrangThaiSua <> 'HOAN_THANH' "
                + "AND ptn.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY') "
                + "AND (ct.MaThoThucHien IS NULL "
                + "     OR nv.TrangThai <> 'DANG_LAM' OR tk.HoatDong = 0 OR nv.BoPhan <> 'NHAN_VIEN_SUA_CHUA')";
    }
}
