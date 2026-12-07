package dao;

import connectDB.ConnectDB;
import entity.ChiTietSuaChua;
import entity.HoSoXeQuayLai;
import entity.HoSoXeQuayLai.DongTien;
import entity.HoSoXeQuayLai.HoaDonDoiChieu;
import entity.HoSoXeQuayLai.HuongXuLy;
import entity.NhanVien;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.TrangThaiHoaDon;
import session.SessionNguoiDung;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import utils.SinhMaUtil;

// Đọc hồ sơ gốc và ghi kết quả đối chiếu của phiếu quay lại được giao.
public class KiemTraXeQuayLaiDAO {
    private static final String LOAI_BAO_HANH = "BAO_HANH_MIEN_THU";
    private static final String LOAI_XE_QUAY_LAI = "UU_TIEN_QUAY_LAI";
    private static final String SQL_HO_SO = """
            SELECT p.TrangThaiHoSo, g.MaPhieu AS MaGocHopLe, bc.TrangThai AS TrangThaiBaoCao,
                   bc.KetLuanChung, pd.LoaiNgoaiLe, pd.TrangThai AS TrangThaiDuyet,
                   bgx.ThoiDiemGiao, bgx.MaHoaDon
            FROM dbo.PhieuTiepNhan p
            LEFT JOIN dbo.PhieuTiepNhan g ON g.MaPhieu = p.MaPhieuGoc AND g.MaXe = p.MaXe
            LEFT JOIN dbo.BaoCaoKiemTra bc ON bc.MaPhieuTiepNhan = p.MaPhieu
            OUTER APPLY (
                SELECT TOP (1) LoaiNgoaiLe, TrangThai FROM dbo.PheDuyetNgoaiLe
                WHERE MaPhieuTiepNhan = p.MaPhieu
                ORDER BY ThoiDiemDeNghi DESC, MaPheDuyet DESC
            ) pd
            OUTER APPLY (
                SELECT TOP (1) b.ThoiDiemGiao, COALESCE(h.MaHoaDonGoc, b.MaHoaDon) AS MaHoaDon
                FROM dbo.PhieuSuaChua s JOIN dbo.BanGiaoXe b ON b.MaPhieuSC = s.MaPhieuSC
                JOIN dbo.HoaDon h ON h.MaHoaDon = b.MaHoaDon
                WHERE s.MaPhieuTiepNhan = g.MaPhieu
                ORDER BY b.ThoiDiemGiao DESC, b.MaBanGiao DESC
            ) bgx
            WHERE p.MaPhieu = ? AND p.MaNhanVienKiemTra = ? AND p.LoaiTiepNhan = 'QUAY_LAI'
              AND p.TrangThaiHoSo <> 'DA_HUY'
            """;

    private final ThongBaoDAO thongBaoDAO = new ThongBaoDAO();

    // Chỉ đọc lịch sử khi phiếu hiện tại được giao và hồ sơ gốc thuộc cùng chiếc xe.
    public HoSoXeQuayLai taiHoSo(PhieuTiepNhan phieu) throws SQLException {
        String maNhanVien = layMaNhanVien();
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan();
                PreparedStatement lenh = ketNoi.prepareStatement(SQL_HO_SO)) {
            lenh.setString(1, phieu.getMaPhieu());
            lenh.setString(2, maNhanVien);
            String maGoc;
            String maHoaDon;
            String ketLuan;
            String trangThaiDuyet;
            LocalDateTime ngayGiao;
            HuongXuLy huongXuLy;
            boolean duocKiemTra;
            boolean duocLapBaoGia;
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next()) {
                    throw new SQLException("Phiếu quay lại không còn thuộc danh sách được phân công.");
                }
                maGoc = dong.getString("MaGocHopLe");
                maHoaDon = dong.getString("MaHoaDon");
                Timestamp thoiDiem = dong.getTimestamp("ThoiDiemGiao");
                ngayGiao = thoiDiem == null ? null : thoiDiem.toLocalDateTime();
                ketLuan = dong.getNString("KetLuanChung");
                trangThaiDuyet = dong.getString("TrangThaiDuyet");
                huongXuLy = docHuongXuLy(dong.getString("LoaiNgoaiLe"), dong.getString("TrangThaiHoSo"));
                boolean dangKiemTra = laTrangThaiKiemTra(dong.getString("TrangThaiHoSo"));
                boolean baoCaoDaChot = "HOAN_TAT".equals(dong.getString("TrangThaiBaoCao"));
                duocKiemTra = maGoc != null && dangKiemTra && !baoCaoDaChot && trangThaiDuyet == null;
                duocLapBaoGia = maGoc != null && dangKiemTra && baoCaoDaChot
                        && huongXuLy == HuongXuLy.KET_HOP && "DA_DUYET".equals(trangThaiDuyet);
            }
            List<ChiTietSuaChua> hangMuc = maGoc == null ? List.of()
                    : docHangMucGoc(ketNoi, phieu.getPhieuGoc(), maGoc);
            HoaDonDoiChieu hoaDon = maHoaDon == null ? null : docHoaDonGoc(ketNoi, maHoaDon);
            return new HoSoXeQuayLai(phieu, ngayGiao, hangMuc, hoaDon, ketLuan, duocKiemTra, huongXuLy,
                    trangThaiDuyet, duocLapBaoGia);
        }
    }

    // Lưu kết luận và gửi yêu cầu duyệt, hoặc chuyển phần phát sinh sang Báo giá.
    public void luuDoiChieu(PhieuTiepNhan phieu, String ketLuan, HuongXuLy huongXuLy, boolean chuyenBaoGia)
            throws SQLException {
        String maNhanVien = layMaNhanVien();
        String noiDung = ketLuan == null ? "" : ketLuan.trim();
        if (noiDung.isBlank() || noiDung.length() > 1000 || huongXuLy == null) {
            throw new SQLException("Nhập kết quả từ 1 đến 1.000 ký tự và chọn hướng xử lý.");
        }
        if (chuyenBaoGia && huongXuLy == HuongXuLy.BAO_HANH
                || !chuyenBaoGia && huongXuLy == HuongXuLy.PHAT_SINH) {
            throw new SQLException("Thao tác không phù hợp với hướng xử lý đã chọn.");
        }
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiGiaoDich()) {
            ketNoi.setAutoCommit(false);
            try {
                String maPhieu = phieu.getMaPhieu();
                khoaPhieu(ketNoi, maPhieu, maNhanVien);
                if (chuyenBaoGia && huongXuLy == HuongXuLy.KET_HOP) {
                    kiemTraDaDuyet(ketNoi, maPhieu);
                } else {
                    luuBaoCao(ketNoi, maPhieu, maNhanVien, noiDung);
                }
                capNhatTienDo(ketNoi, maPhieu, chuyenBaoGia);
                if (!chuyenBaoGia) {
                    guiQuanLy(ketNoi, maPhieu, maNhanVien, noiDung, huongXuLy);
                }
                new KiemTraXeDAO().giaoPhieuTiepTheo(ketNoi, maNhanVien);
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

    // Ràng buộc vai trò trước khi đọc hoặc ghi hồ sơ.
    private String layMaNhanVien() throws SQLException {
        if (!SessionNguoiDung.daDangNhap() || !"NHAN_VIEN_KIEM_TRA".equals(SessionNguoiDung.getVaiTro())) {
            throw new SQLException("Chỉ nhân viên kiểm tra được mở phiếu xe quay lại.");
        }
        return SessionNguoiDung.getMaNhanVien();
    }

    // Phân loại lại dữ liệu đã lưu theo hợp đồng phê duyệt hiện tại.
    private HuongXuLy docHuongXuLy(String loai, String trangThai) {
        if (LOAI_BAO_HANH.equals(loai)) {
            return HuongXuLy.BAO_HANH;
        }
        if (LOAI_XE_QUAY_LAI.equals(loai)) {
            return HuongXuLy.KET_HOP;
        }
        return "CHO_BAO_GIA".equals(trangThai) ? HuongXuLy.PHAT_SINH : null;
    }

    // Chỉ hai trạng thái này còn ở bước đối chiếu.
    private boolean laTrangThaiKiemTra(String trangThai) {
        return "CHO_KIEM_TRA".equals(trangThai) || "DANG_KIEM_TRA".equals(trangThai);
    }

    // Lấy các hạng mục đã làm từ những lệnh sửa của hồ sơ lần trước.
    private List<ChiTietSuaChua> docHangMucGoc(Connection ketNoi, PhieuTiepNhan phieuGoc, String maPhieu)
            throws SQLException {
        String sql = """
                SELECT ct.MaChiTietSC, ct.TenHangMuc, ct.MaPhieuSC, nv.MaNhanVien, nv.HoTen
                FROM dbo.PhieuSuaChua s JOIN dbo.ChiTietSuaChua ct ON ct.MaPhieuSC = s.MaPhieuSC
                LEFT JOIN dbo.NhanVien nv ON nv.MaNhanVien = ct.MaThoThucHien
                WHERE s.MaPhieuTiepNhan = ? AND ct.TrangThaiSua = 'HOAN_THANH'
                ORDER BY s.ThoiDiemPhatHanh, ct.MaChiTietSC
                """;
        List<ChiTietSuaChua> hangMuc = new ArrayList<>();
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maPhieu);
            try (ResultSet dong = lenh.executeQuery()) {
                while (dong.next()) {
                    PhieuSuaChua phieuSua = new PhieuSuaChua();
                    phieuSua.setMaPhieuSC(dong.getString("MaPhieuSC"));
                    if (phieuGoc != null && maPhieu.equals(phieuGoc.getMaPhieu())) {
                        phieuSua.setPhieuTiepNhan(phieuGoc);
                    }
                    ChiTietSuaChua muc = new ChiTietSuaChua();
                    muc.setMaChiTietSC(dong.getString("MaChiTietSC"));
                    muc.setPhieuSuaChua(phieuSua);
                    muc.setTenHangMuc(dong.getNString("TenHangMuc"));
                    String maTho = dong.getString("MaNhanVien");
                    if (maTho != null) {
                        muc.setThoThucHien(new NhanVien(maTho, dong.getNString("HoTen")));
                    }
                    hangMuc.add(muc);
                }
            }
        }
        return hangMuc;
    }

    // Dùng snapshot dòng hóa đơn đã bàn giao để tính đúng số tiền lịch sử.
    private HoaDonDoiChieu docHoaDonGoc(Connection ketNoi, String maHoaDon) throws SQLException {
        String sql = """
                SELECT h.TrangThai, ct.MaChiTietHD, ct.SoLuong, ct.DonGia, ct.ThueSuatVAT
                FROM dbo.HoaDon h LEFT JOIN dbo.ChiTietHoaDon ct ON ct.MaHoaDon = h.MaHoaDon
                WHERE h.MaHoaDon = ?
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maHoaDon);
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next()) {
                    return null;
                }
                TrangThaiHoaDon trangThai = TrangThaiHoaDon.valueOf(dong.getString("TrangThai"));
                List<DongTien> danhSachDong = new ArrayList<>();
                do {
                    if (dong.getString("MaChiTietHD") != null) {
                        danhSachDong.add(new DongTien(dong.getDouble("SoLuong"), dong.getLong("DonGia"),
                                DocThueSuatVAT.doc(dong, "ThueSuatVAT")));
                    }
                } while (dong.next());
                return new HoaDonDoiChieu(maHoaDon, trangThai, danhSachDong);
            }
        }
    }

    // Khóa phiếu đang ở bước hợp lệ để hai lần nhấn không thể gửi lặp.
    private void khoaPhieu(Connection ketNoi, String maPhieu, String maNhanVien) throws SQLException {
        String sql = """
                SELECT p.MaPhieu FROM dbo.PhieuTiepNhan p WITH (UPDLOCK, HOLDLOCK)
                JOIN dbo.PhieuTiepNhan g ON g.MaPhieu = p.MaPhieuGoc AND g.MaXe = p.MaXe
                WHERE p.MaPhieu = ? AND p.MaNhanVienKiemTra = ? AND p.LoaiTiepNhan = 'QUAY_LAI'
                  AND p.TrangThaiHoSo IN ('CHO_KIEM_TRA', 'DANG_KIEM_TRA')
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maPhieu);
            lenh.setString(2, maNhanVien);
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next()) {
                    throw new SQLException("Phiếu thiếu hồ sơ gốc hợp lệ, đã chuyển bước hoặc đã đổi người phụ trách.");
                }
            }
        }
    }

    // Tái sử dụng báo cáo còn mở và chốt kết luận một lần.
    private void luuBaoCao(Connection ketNoi, String maPhieu, String maNhanVien, String ketLuan)
            throws SQLException {
        String sql = """
                UPDATE dbo.BaoCaoKiemTra SET KetLuanChung = ?, TrangThai = 'HOAN_TAT',
                    ThoiDiemHoanTat = SYSDATETIME(), NguoiKiemTra = ?
                WHERE MaPhieuTiepNhan = ? AND TrangThai = 'DANG_KIEM_TRA'
                """;
        if (ghi(ketNoi, sql, ketLuan, maNhanVien, maPhieu) == 1) {
            return;
        }
        String them = """
                INSERT INTO dbo.BaoCaoKiemTra
                    (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra, KetLuanChung, ThoiDiemHoanTat, TrangThai)
                SELECT ?, ?, ?, ?, SYSDATETIME(), 'HOAN_TAT'
                WHERE NOT EXISTS (SELECT 1 FROM dbo.BaoCaoKiemTra WHERE MaPhieuTiepNhan = ?)
                """;
        String maBaoCao = SinhMaUtil.sinhMaMoi(ketNoi, "BaoCaoKiemTra", "MaBaoCao", "BKT-", 4);
        if (ghi(ketNoi, them, maBaoCao, maPhieu, maNhanVien, ketLuan, maPhieu) != 1) {
            throw new SQLException("Kết quả đối chiếu đã được lưu. Hãy mở lại phiếu để kiểm tra.");
        }
    }

    // Phần phát sinh của hồ sơ kết hợp chỉ chuyển sau quyết định của Quản lý.
    private void kiemTraDaDuyet(Connection ketNoi, String maPhieu) throws SQLException {
        String sql = """
                SELECT TOP (1) LoaiNgoaiLe, TrangThai FROM dbo.PheDuyetNgoaiLe WITH (UPDLOCK, HOLDLOCK)
                WHERE MaPhieuTiepNhan = ? ORDER BY ThoiDiemDeNghi DESC, MaPheDuyet DESC
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maPhieu);
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next() || !LOAI_XE_QUAY_LAI.equals(dong.getString("LoaiNgoaiLe"))
                        || !"DA_DUYET".equals(dong.getString("TrangThai"))) {
                    throw new SQLException("Hồ sơ kết hợp chưa được Quản lý duyệt.");
                }
            }
        }
    }

    // Giữ hồ sơ ở bước kiểm tra trong khi yêu cầu ngoại lệ chờ quyết định.
    private void capNhatTienDo(Connection ketNoi, String maPhieu, boolean chuyenBaoGia) throws SQLException {
        String sql = """
                UPDATE dbo.PhieuTiepNhan SET TrangThaiPhanCongKT = 'DA_KIEM_TRA', TrangThaiHoSo = ?
                WHERE MaPhieu = ?
                """;
        ghi(ketNoi, sql, chuyenBaoGia ? "CHO_BAO_GIA" : "DANG_KIEM_TRA", maPhieu);
    }

    // Tạo đề nghị sau đối chiếu và thông báo cho các tài khoản Quản lý còn hoạt động.
    private void guiQuanLy(Connection ketNoi, String maPhieu, String maNhanVien, String ketLuan,
            HuongXuLy huongXuLy) throws SQLException {
        String maDeNghi = SinhMaUtil.sinhMaMoi(ketNoi, "PheDuyetNgoaiLe", "MaPheDuyet", "PD-", 4);
        String sql = """
                INSERT INTO dbo.PheDuyetNgoaiLe (MaPheDuyet, MaPhieuTiepNhan, LoaiNgoaiLe, LyDo, NguoiDeNghi)
                SELECT ?, ?, ?, ?, ?
                WHERE NOT EXISTS (SELECT 1 FROM dbo.PheDuyetNgoaiLe WHERE MaPhieuTiepNhan = ?)
                """;
        String loai = huongXuLy == HuongXuLy.BAO_HANH ? LOAI_BAO_HANH : LOAI_XE_QUAY_LAI;
        if (ghi(ketNoi, sql, maDeNghi, maPhieu, loai, ketLuan, maNhanVien, maPhieu) != 1) {
            throw new SQLException("Phiếu này đã có yêu cầu duyệt ngoại lệ.");
        }

        List<String> quanLy = new ArrayList<>();
        String sqlQuanLy = """
                SELECT t.MaNhanVien FROM dbo.TaiKhoan t JOIN dbo.NhanVien n ON n.MaNhanVien = t.MaNhanVien
                WHERE t.VaiTro = 'QUAN_LY' AND t.HoatDong = 1 AND n.TrangThai = 'DANG_LAM'
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sqlQuanLy); ResultSet dong = lenh.executeQuery()) {
            while (dong.next()) {
                quanLy.add(dong.getString("MaNhanVien"));
            }
        }
        for (String nguoiNhan : quanLy) {
            thongBaoDAO.taoThongBao(ketNoi, nguoiNhan, "Xe quay lại · " + maPhieu,
                    "Phiếu " + maPhieu + " đã được đối chiếu và đang chờ duyệt ngoại lệ.", "NGOAI_LE", maDeNghi);
        }
    }

    // Gắn tham số và thực thi một câu ghi trong giao dịch hiện tại.
    private int ghi(Connection ketNoi, String sql, String... thamSo) throws SQLException {
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            for (int viTri = 0; viTri < thamSo.length; viTri++) {
                lenh.setNString(viTri + 1, thamSo[viTri]);
            }
            return lenh.executeUpdate();
        }
    }
}
