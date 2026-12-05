package dao;

import connectDB.ConnectDB;
import entity.BaoGia;
import entity.ChiTietSuaChua;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuNghiemThu;
import entity.PhieuNghiemThu.DongNghiemThu;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.Xe;
import session.SessionNguoiDung;
import utils.DinhDangUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

// Đọc hàng chờ nghiệm thu và lưu kết quả từng hạng mục bằng JDBC.
public class NghiemThuXeDAO {
    public static final String DAT = "DAT";
    public static final String CHUA_DAT = "CHUA_DAT";
    private static final String DIEU_KIEN_NGHIEM_THU = """
              AND (
                  (sc.TrangThai = 'CHO_NGHIEM_THU' AND tn.TrangThaiHoSo = 'CHO_NGHIEM_THU')
                  OR (sc.TrangThai IN ('DANG_SUA', 'CAN_SUA_LAI') AND tn.TrangThaiHoSo = 'DANG_SUA_CHUA'
                      AND (
                          EXISTS (
                              SELECT 1 FROM dbo.ChiTietSuaChua ct
                              WHERE ct.MaPhieuSC = sc.MaPhieuSC AND ct.SoLanSuaLai > 0
                                AND ct.TrangThaiSua = 'HOAN_THANH' AND ct.KetQuaNghiemThu = 'CHUA_NGHIEM_THU'
                          )
                          OR (
                              EXISTS (SELECT 1 FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhieuSC = sc.MaPhieuSC)
                              AND NOT EXISTS (
                                  SELECT 1 FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhieuSC = sc.MaPhieuSC
                                    AND (ct.TrangThaiSua <> 'HOAN_THANH' OR ct.KetQuaNghiemThu <> 'DAT')
                              )
                              AND NOT EXISTS (
                                  SELECT 1 FROM dbo.DeXuatPhatSinh ps
                                  WHERE ps.MaPhieuSC = sc.MaPhieuSC AND ps.TrangThai = 'CHO_KHACH_DUYET'
                              )
                          )
                      )
                  )
              )
            """;

    private static final String COT_PHIEU = """
            SELECT sc.MaPhieuSC, sc.MaBaoGia, sc.HanHoanThanh, sc.TrangThai, sc.ThoiDiemPhatHanh,
                   sc.ThoiDiemHoanTat, tn.MaPhieu, tn.YeuCauKhachHang, tn.ThoiGianNhan,
                   tn.ThoiDiemDuKienKT, tn.LoaiTiepNhan,
                   kh.MaKH, kh.HoTen, kh.SoDienThoai, x.MaXe, x.BienSo, x.HangXe, x.Model
            """;
    private static final String BANG_PHIEU = """
            FROM dbo.PhieuSuaChua sc
            JOIN dbo.PhieuTiepNhan tn ON tn.MaPhieu = sc.MaPhieuTiepNhan
            JOIN dbo.KhachHang kh ON kh.MaKH = tn.MaKH
            JOIN dbo.Xe x ON x.MaXe = tn.MaXe
            """;
    private static final String DIEU_KIEN_PHIEU = """
            WHERE tn.MaNhanVienKiemTra = ?
            """ + DIEU_KIEN_NGHIEM_THU;
    private static final String TONG_HANG_MUC_CHO = """
            OUTER APPLY (
                SELECT COUNT(*) AS SoHangMucCho, COALESCE(MAX(ct.SoLanSuaLai), 0) + 1 AS LuotNghiemThu,
                       MAX(ghiNhan.ThoiDiem) AS LucBaoXong
                FROM dbo.ChiTietSuaChua ct
                OUTER APPLY (
                    SELECT MAX(tb.ThoiDiemTao) AS ThoiDiem
                    FROM dbo.ThongBao tb
                    WHERE tb.MaLienKet = ct.MaChiTietSC AND tb.NguoiNhan = ct.MaThoThucHien
                      AND tb.Loai = 'SUA_CHUA' AND tb.TieuDe = N'Kết quả thực hiện hạng mục'
                ) ghiNhan
                WHERE ct.MaPhieuSC = sc.MaPhieuSC AND ct.TrangThaiSua = 'HOAN_THANH'
                  AND ct.KetQuaNghiemThu = 'CHUA_NGHIEM_THU'
                  AND (sc.TrangThai = 'CHO_NGHIEM_THU' OR ct.SoLanSuaLai > 0)
            ) mucCho
            """;
    private static final String DIEU_KIEN_TIM = """
              AND (? = N'' OR CHARINDEX(?, UPPER(sc.MaPhieuSC)) > 0 OR CHARINDEX(?, UPPER(tn.MaPhieu)) > 0
                   OR CHARINDEX(NULLIF(?, N''),
                       REPLACE(REPLACE(REPLACE(UPPER(x.BienSo), N'-', N''), N'.', N''), N' ', N'')) > 0)
            """;

    private final ThongBaoDAO thongBaoDAO = new ThongBaoDAO();

    // Thông tin gộp từ các hạng mục đang chờ, dùng riêng cho danh sách.
    public record DongPhieuCho(PhieuSuaChua phieu, int soHangMucCho, int luotNghiemThu, LocalDateTime lucBaoXong) { }

    // Đếm phiếu khớp từ khóa của nhân viên đang đăng nhập.
    public int demPhieuCho(String tuKhoa) throws SQLException {
        String maNhanVien = layMaNguoiKiemTra();
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan();
                PreparedStatement lenh = ketNoi.prepareStatement(
                        "SELECT COUNT(*) " + BANG_PHIEU + DIEU_KIEN_PHIEU + DIEU_KIEN_TIM)) {
            ganThamSoTim(lenh, maNhanVien, tuKhoa);
            try (ResultSet duLieu = lenh.executeQuery()) {
                duLieu.next();
                return duLieu.getInt(1);
            }
        }
    }

    // Lọc toàn bộ hàng chờ trước khi lấy một trang theo hạn hoàn thành.
    public List<DongPhieuCho> layPhieuCho(int trang, int soDong, String tuKhoa) throws SQLException {
        String maNhanVien = layMaNguoiKiemTra();
        String sql = COT_PHIEU + """
                , mucCho.SoHangMucCho, mucCho.LuotNghiemThu,
                  COALESCE(mucCho.LucBaoXong, CASE WHEN sc.TrangThai = 'CHO_NGHIEM_THU'
                                                THEN sc.ThoiDiemHoanTat END) AS LucBaoXong
                """
                + BANG_PHIEU + TONG_HANG_MUC_CHO + DIEU_KIEN_PHIEU + DIEU_KIEN_TIM + """
                ORDER BY sc.HanHoanThanh, sc.MaPhieuSC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
                """;
        List<DongPhieuCho> danhSach = new ArrayList<>();
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan();
                PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            ganThamSoTim(lenh, maNhanVien, tuKhoa);
            lenh.setInt(6, (trang - 1) * soDong);
            lenh.setInt(7, soDong);
            try (ResultSet duLieu = lenh.executeQuery()) {
                while (duLieu.next()) {
                    danhSach.add(new DongPhieuCho(docPhieu(duLieu), duLieu.getInt("SoHangMucCho"),
                            duLieu.getInt("LuotNghiemThu"), docThoiDiem(duLieu, "LucBaoXong")));
                }
            }
        }
        return danhSach;
    }

    // Dùng cùng từ khóa cho số phiếu và bỏ dấu phân cách khi tìm biển số.
    private void ganThamSoTim(PreparedStatement lenh, String maNhanVien, String tuKhoa) throws SQLException {
        String chu = tuKhoa.strip().toUpperCase(Locale.ROOT);
        lenh.setString(1, maNhanVien);
        lenh.setNString(2, chu);
        lenh.setNString(3, chu);
        lenh.setNString(4, chu);
        lenh.setNString(5, chu.replace("-", "").replace(".", "").replace(" ", ""));
    }

    // Mở phiếu chờ nghiệm thu cùng từng hạng mục và vật tư thực tế.
    public PhieuNghiemThu layChiTiet(String maPhieuSuaChua) throws SQLException {
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan();
                PreparedStatement lenh = ketNoi.prepareStatement(
                        COT_PHIEU + BANG_PHIEU + DIEU_KIEN_PHIEU + " AND sc.MaPhieuSC = ?")) {
            lenh.setString(1, layMaNguoiKiemTra());
            lenh.setString(2, maPhieuSuaChua);
            PhieuNghiemThu phieu;
            try (ResultSet duLieu = lenh.executeQuery()) {
                if (!duLieu.next()) {
                    throw new SQLException("Phiếu không còn trong hàng chờ nghiệm thu của bạn.");
                }
                phieu = new PhieuNghiemThu(docPhieu(duLieu));
            }
            Map<String, String> vatTu = layVatTuThucDung(ketNoi, maPhieuSuaChua);
            List<ChiTietSuaChua> tatCa = layHangMuc(ketNoi, phieu.getPhieuSuaChua(), false);
            boolean caPhieu = "CHO_NGHIEM_THU".equals(phieu.getPhieuSuaChua().getTrangThai());
            for (ChiTietSuaChua chiTiet : locHangMucNghiemThu(tatCa, caPhieu)) {
                String moTa = vatTu.getOrDefault(chiTiet.getMaChiTietSC(), "Không phát sinh vật tư");
                phieu.getDanhSachDong().add(new DongNghiemThu(chiTiet, moTa));
            }
            return phieu;
        }
    }

    // Lưu một lượt nghiệm thu. Bản đồ chứa các mục đánh giá lại và lý do nếu chưa đạt.
    public void luuKetQua(PhieuNghiemThu phieu, Map<ChiTietSuaChua, String> ketQua) throws SQLException {
        String maNhanVien = layMaNguoiKiemTra();
        PhieuSuaChua phieuSuaChua = phieu.getPhieuSuaChua();
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            try (Connection ketNoi = ConnectDB.getInstance().moKetNoiGiaoDich()) {
                ketNoi.setAutoCommit(false);
                try {
                    PhieuDangCho dangCho = khoaPhieuDangCho(ketNoi, phieuSuaChua, maNhanVien);
                    List<ChiTietSuaChua> tatCa = layHangMuc(ketNoi, phieuSuaChua, true);
                    List<ChiTietSuaChua> hangMuc = locHangMucNghiemThu(tatCa, dangCho.caPhieu());
                    kiemTraTruocKhiLuu(phieu, hangMuc, ketQua);
                    boolean dotNayDat = capNhatHangMuc(ketNoi, hangMuc, ketQua);
                    boolean duocLapHoaDon = dotNayDat && hangMuc.size() == tatCa.size()
                            && !coPhatSinhChoDuyet(ketNoi, phieuSuaChua.getMaPhieuSC());
                    boolean canSuaLai = !dotNayDat || tatCa.stream()
                            .anyMatch(muc -> "CAN_SUA_LAI".equals(muc.getTrangThaiSua()));
                    capNhatHoSo(ketNoi, phieuSuaChua, dangCho.nguoiTiepNhan(), maNhanVien, duocLapHoaDon, canSuaLai);
                    ketNoi.commit();
                } catch (SQLException | RuntimeException loi) {
                    try {
                        ketNoi.rollback();
                    } catch (SQLException loiHoanTac) {
                        loi.addSuppressed(loiHoanTac);
                    }
                    throw loi;
                }
            }
        }
    }

    // Ràng buộc mọi truy vấn của màn này với tài khoản kiểm tra đang dùng.
    private String layMaNguoiKiemTra() throws SQLException {
        if (!SessionNguoiDung.daDangNhap() || !"NHAN_VIEN_KIEM_TRA".equals(SessionNguoiDung.getVaiTro())) {
            throw new SQLException("Chỉ nhân viên kiểm tra được truy cập màn nghiệm thu.");
        }
        return SessionNguoiDung.getMaNhanVien();
    }

    // Ánh xạ thông tin hiển thị vào các đối tượng phiếu, xe và khách hàng mà dự án đã có.
    private PhieuSuaChua docPhieu(ResultSet duLieu) throws SQLException {
        KhachHang khach = new KhachHang(duLieu.getString("MaKH"), duLieu.getString("HoTen"),
                duLieu.getString("SoDienThoai"));
        Xe xe = new Xe(duLieu.getString("MaXe"), khach, duLieu.getString("BienSo"),
                duLieu.getString("HangXe"), duLieu.getString("Model"));
        PhieuTiepNhan tiepNhan = new PhieuTiepNhan(duLieu.getString("MaPhieu"), khach, xe,
                duLieu.getString("YeuCauKhachHang"), docThoiDiem(duLieu, "ThoiGianNhan"),
                docThoiDiem(duLieu, "ThoiDiemDuKienKT"), null,
                "QUAY_LAI".equals(duLieu.getString("LoaiTiepNhan")), true, false);
        BaoGia baoGia = new BaoGia();
        baoGia.setMaBaoGia(duLieu.getString("MaBaoGia"));
        baoGia.setPhieuTiepNhan(tiepNhan);
        return new PhieuSuaChua(duLieu.getString("MaPhieuSC"), tiepNhan, baoGia,
                docThoiDiem(duLieu, "HanHoanThanh"), duLieu.getString("TrangThai"),
                docThoiDiem(duLieu, "ThoiDiemPhatHanh"), docThoiDiem(duLieu, "ThoiDiemHoanTat"));
    }

    // Đọc ngày giờ JDBC, kể cả các cột cho phép NULL.
    private LocalDateTime docThoiDiem(ResultSet duLieu, String cot) throws SQLException {
        Timestamp thoiDiem = duLieu.getTimestamp(cot);
        return thoiDiem == null ? null : thoiDiem.toLocalDateTime();
    }

    // Dùng khóa cập nhật khi lưu để không ghi đè kết quả từ một phiên khác.
    private List<ChiTietSuaChua> layHangMuc(Connection ketNoi, PhieuSuaChua phieu, boolean khoa)
            throws SQLException {
        String sql = """
                SELECT ct.MaChiTietSC, ct.TenHangMuc, ct.MaThoThucHien, nv.HoTen, ct.TrangThaiSua,
                       ct.KetQuaNghiemThu, ct.LyDoChuaDat, ct.SoLanSuaLai
                FROM dbo.ChiTietSuaChua ct
                """ + (khoa ? " WITH (UPDLOCK, HOLDLOCK) " : "") + """
                LEFT JOIN dbo.NhanVien nv ON nv.MaNhanVien = ct.MaThoThucHien
                WHERE ct.MaPhieuSC = ? ORDER BY ct.MaChiTietSC
                """;
        List<ChiTietSuaChua> danhSach = new ArrayList<>();
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, phieu.getMaPhieuSC());
            try (ResultSet duLieu = lenh.executeQuery()) {
                while (duLieu.next()) {
                    ChiTietSuaChua chiTiet = new ChiTietSuaChua();
                    chiTiet.setPhieuSuaChua(phieu);
                    chiTiet.setMaChiTietSC(duLieu.getString("MaChiTietSC"));
                    chiTiet.setTenHangMuc(duLieu.getString("TenHangMuc"));
                    String maTho = duLieu.getString("MaThoThucHien");
                    if (maTho != null) {
                        chiTiet.setThoThucHien(new NhanVien(maTho, duLieu.getString("HoTen")));
                    }
                    chiTiet.setTrangThaiSua(duLieu.getString("TrangThaiSua"));
                    chiTiet.setKetQuaNghiemThu(duLieu.getString("KetQuaNghiemThu"));
                    chiTiet.setLyDoChuaDat(duLieu.getString("LyDoChuaDat"));
                    chiTiet.setSoLanSuaLai(duLieu.getInt("SoLanSuaLai"));
                    danhSach.add(chiTiet);
                }
            }
        }
        return danhSach;
    }

    // Hiển thị lượng dùng thực tế và lượng đã hoàn, kể cả số lẻ.
    private Map<String, String> layVatTuThucDung(Connection ketNoi, String maPhieu) throws SQLException {
        String sql = """
                SELECT sd.MaChiTietSC, pt.TenPhuTung, pt.DonViTinh, sd.SoLuongThucDung,
                       (SELECT SUM(ph.SoLuongHoan) FROM dbo.PhieuHoanVatTu ph
                         WHERE ph.MaCapVatTu = sd.MaCapVatTu) AS SoLuongHoan
                FROM dbo.PhuTungSuDung sd JOIN dbo.PhuTung pt ON pt.MaPhuTung = sd.MaPhuTung
                WHERE sd.MaPhieuSC = ? ORDER BY sd.MaCapVatTu
                """;
        Map<String, String> vatTu = new HashMap<>();
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maPhieu);
            try (ResultSet duLieu = lenh.executeQuery()) {
                while (duLieu.next()) {
                    String donVi = duLieu.getString("DonViTinh");
                    double soLuong = duLieu.getDouble("SoLuongThucDung");
                    double soLuongHoan = duLieu.getDouble("SoLuongHoan");
                    String moTa = duLieu.getString("TenPhuTung") + " · "
                            + DinhDangUtil.dinhDangSoLuong(soLuong) + " " + donVi;
                    if (soLuongHoan > 0) {
                        moTa += " (hoàn " + DinhDangUtil.dinhDangSoLuong(soLuongHoan) + " " + donVi + ")";
                    }
                    vatTu.merge(duLieu.getString("MaChiTietSC"), moTa, (cu, moi) -> cu + "\n" + moi);
                }
            }
        }
        return vatTu;
    }

    private record PhieuDangCho(String nguoiTiepNhan, boolean caPhieu) { }

    // Nghiệm thu lại chỉ mở mục vừa khắc phục và những mục đã đạt ở chế độ đọc.
    private List<ChiTietSuaChua> locHangMucNghiemThu(List<ChiTietSuaChua> tatCa, boolean caPhieu) {
        if (caPhieu) {
            return tatCa;
        }
        return tatCa.stream().filter(muc -> "HOAN_THANH".equals(muc.getTrangThaiSua())
                && (DAT.equals(muc.getKetQuaNghiemThu()) || (muc.getSoLanSuaLai() > 0
                    && "CHUA_NGHIEM_THU".equals(muc.getKetQuaNghiemThu())))).toList();
    }

    // Khóa đồng thời lệnh sửa chữa và hồ sơ tiếp nhận trước khi xác nhận quyền lưu.
    private PhieuDangCho khoaPhieuDangCho(Connection ketNoi, PhieuSuaChua phieu, String maNhanVien)
            throws SQLException {
        String sql = """
                SELECT tn.NguoiTiepNhan, sc.TrangThai FROM dbo.PhieuSuaChua sc WITH (UPDLOCK, HOLDLOCK)
                JOIN dbo.PhieuTiepNhan tn WITH (UPDLOCK, HOLDLOCK) ON tn.MaPhieu = sc.MaPhieuTiepNhan
                WHERE sc.MaPhieuSC = ? AND tn.MaPhieu = ? AND tn.MaNhanVienKiemTra = ?
                """ + DIEU_KIEN_NGHIEM_THU;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, phieu.getMaPhieuSC());
            lenh.setString(2, phieu.getPhieuTiepNhan().getMaPhieu());
            lenh.setString(3, maNhanVien);
            try (ResultSet duLieu = lenh.executeQuery()) {
                if (!duLieu.next()) {
                    throw new SQLException("Phiếu không còn hạng mục chờ nghiệm thu. Hãy mở lại danh sách.");
                }
                return new PhieuDangCho(duLieu.getString("NguoiTiepNhan"),
                        "CHO_NGHIEM_THU".equals(duLieu.getString("TrangThai")));
            }
        }
    }

    // Phát sinh chờ duyệt là điều kiện chốt cả hồ sơ, không chặn lưu đánh giá.
    private boolean coPhatSinhChoDuyet(Connection ketNoi, String maPhieuSC) throws SQLException {
        String sql = """
                SELECT TOP (1) 1 FROM dbo.DeXuatPhatSinh WITH (UPDLOCK, HOLDLOCK)
                WHERE MaPhieuSC = ? AND TrangThai = 'CHO_KHACH_DUYET'
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maPhieuSC);
            try (ResultSet dong = lenh.executeQuery()) {
                return dong.next();
            }
        }
    }

    // So sánh từng dòng với bản đang mở để phát hiện lượt sửa mới hoặc thay đổi phân công.
    private void kiemTraTruocKhiLuu(PhieuNghiemThu phieu, List<ChiTietSuaChua> hienTai,
            Map<ChiTietSuaChua, String> ketQua) throws SQLException {
        List<DongNghiemThu> banGoc = phieu.getDanhSachDong();
        if (hienTai.isEmpty() || hienTai.size() != banGoc.size()) {
            throw new SQLException("Danh sách hạng mục đã thay đổi. Hãy mở lại phiếu.");
        }
        for (int viTri = 0; viTri < hienTai.size(); viTri++) {
            ChiTietSuaChua cu = banGoc.get(viTri).getChiTiet();
            ChiTietSuaChua moi = hienTai.get(viTri);
            if (!moi.equals(cu) || moi.getSoLanSuaLai() != cu.getSoLanSuaLai()
                    || !moi.getKetQuaNghiemThu().equals(cu.getKetQuaNghiemThu())
                    || !Objects.equals(moi.getThoThucHien(), cu.getThoThucHien())
                    || !"HOAN_THANH".equals(moi.getTrangThaiSua())) {
                throw new SQLException("Hạng mục đã thay đổi hoặc chưa sửa xong. Hãy mở lại phiếu.");
            }
            if (DAT.equals(moi.getKetQuaNghiemThu())) {
                continue;
            }
            if (!ketQua.containsKey(moi)) {
                throw new SQLException("Cần chọn kết quả cho hạng mục “" + moi.getTenHangMuc() + "”.");
            }
            String lyDo = ketQua.get(moi);
            if (lyDo != null && (lyDo.isBlank() || lyDo.length() > 1000 || moi.getThoThucHien() == null)) {
                throw new SQLException("Mục chưa đạt cần có thợ phụ trách và lý do dài từ 1 đến 1.000 ký tự.");
            }
        }
    }

    // Giữ các dòng đã chốt, chỉ đổi trạng thái sửa của những mục chưa đạt.
    private boolean capNhatHangMuc(Connection ketNoi, List<ChiTietSuaChua> hangMuc,
            Map<ChiTietSuaChua, String> ketQua) throws SQLException {
        String sql = """
                UPDATE dbo.ChiTietSuaChua SET KetQuaNghiemThu = ?, LyDoChuaDat = ?,
                    TrangThaiSua = ?, SoLanSuaLai = SoLanSuaLai + ?
                WHERE MaChiTietSC = ? AND MaPhieuSC = ?
                """;
        boolean tatCaDat = true;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            for (ChiTietSuaChua chiTiet : hangMuc) {
                if (DAT.equals(chiTiet.getKetQuaNghiemThu())) {
                    continue;
                }
                String lyDo = ketQua.get(chiTiet);
                boolean chuaDat = lyDo != null;
                lenh.setString(1, chuaDat ? CHUA_DAT : DAT);
                lenh.setNString(2, chuaDat ? lyDo : "");
                lenh.setString(3, chuaDat ? "CAN_SUA_LAI" : "HOAN_THANH");
                lenh.setInt(4, chuaDat ? 1 : 0);
                lenh.setString(5, chiTiet.getMaChiTietSC());
                lenh.setString(6, chiTiet.getPhieuSuaChua().getMaPhieuSC());
                lenh.executeUpdate();
                if (chuaDat) {
                    tatCaDat = false;
                    thongBaoDAO.taoThongBao(ketNoi, taoMaThongBao(), chiTiet.getThoThucHien().getMaNhanVien(),
                            "Cần sửa lại hạng mục " + chiTiet.getMaChiTietSC(), lyDo,
                            "NGHIEM_THU", chiTiet.getMaChiTietSC());
                }
            }
        }
        return tatCaDat;
    }

    // Đồng bộ hồ sơ với lệnh sửa chữa và báo lễ tân đúng thời điểm đủ kết quả đạt.
    private void capNhatHoSo(Connection ketNoi, PhieuSuaChua phieu, String nguoiTiepNhan, String maNhanVien,
            boolean duocLapHoaDon, boolean canSuaLai) throws SQLException {
        String sqlSuaChua = """
                UPDATE dbo.PhieuSuaChua
                SET TrangThai = ?, ThoiDiemHoanTat = CASE WHEN ? = 1 THEN SYSDATETIME() ELSE NULL END
                WHERE MaPhieuSC = ?
                """;
        String sqlTiepNhan = "UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo = ? WHERE MaPhieu = ?";
        try (PreparedStatement lenhSuaChua = ketNoi.prepareStatement(sqlSuaChua);
                PreparedStatement lenhTiepNhan = ketNoi.prepareStatement(sqlTiepNhan)) {
            String trangThai = duocLapHoaDon ? "DA_NGHIEM_THU" : canSuaLai ? "CAN_SUA_LAI" : "DANG_SUA";
            lenhSuaChua.setString(1, trangThai);
            lenhSuaChua.setBoolean(2, duocLapHoaDon);
            lenhSuaChua.setString(3, phieu.getMaPhieuSC());
            lenhSuaChua.executeUpdate();
            lenhTiepNhan.setString(1, duocLapHoaDon ? "CHO_THANH_TOAN" : "DANG_SUA_CHUA");
            lenhTiepNhan.setString(2, phieu.getPhieuTiepNhan().getMaPhieu());
            lenhTiepNhan.executeUpdate();
            // Thông báo chờ nghiệm thu cũ đã được xử lý kể cả khi mở phiếu từ danh sách.
            String sqlDaDoc = "UPDATE dbo.ThongBao SET DaDoc = 1 WHERE NguoiNhan = ? AND Loai = 'NGHIEM_THU'"
                    + " AND MaLienKet = ?";
            try (PreparedStatement lenhDaDoc = ketNoi.prepareStatement(sqlDaDoc)) {
                lenhDaDoc.setString(1, maNhanVien);
                lenhDaDoc.setString(2, phieu.getMaPhieuSC());
                lenhDaDoc.executeUpdate();
            }
        }
        if (duocLapHoaDon) {
            thongBaoDAO.taoThongBao(ketNoi, taoMaThongBao(), nguoiTiepNhan, "Xe đã nghiệm thu đạt",
                    "Phiếu " + phieu.getPhieuTiepNhan().getMaPhieu() + " đã đạt tất cả hạng mục. Có thể lập hóa đơn.",
                    "THANH_TOAN", phieu.getMaPhieuSC());
        }
    }

    // Dùng cùng định dạng mã thông báo với màn kiểm tra xe.
    private String taoMaThongBao() {
        return "TB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
    }
}
