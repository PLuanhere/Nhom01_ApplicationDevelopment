package dao;

import connectDB.ConnectDB;
import entity.BaoGia;
import entity.ChiTietSuaChua;
import entity.HoSoSuaLaiHangMuc;
import entity.HoSoThucHienHangMuc;
import entity.HoSoThucHienHangMuc.VatTuDaCap;
import entity.HoSoThucHienHangMuc.VatTuChoCap;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.PhuTung;
import entity.Xe;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import session.SessionNguoiDung;
import utils.SinhMaUtil;

// Đọc chi tiết 03.2 và lưu hoàn tất hạng mục trong cùng giao dịch với kho.
public class ThucHienHangMucDAO {

    private static final String SQL_HANG_MUC = """
            SELECT c.TenHangMuc, c.ThoiDiemDuKienBatDau, c.ThoiDiemDuKienXong, s.MaPhieuSC,
                   g.MaBaoGia, g.MaBaoGiaGoc, g.PhienBan, p.MaPhieu, p.MaNhanVienKiemTra,
                   x.MaXe, x.BienSo, x.HangXe, x.Model, k.MaKH, k.HoTen, n.HoTen AS TenTho,
                   kt.HoTen AS TenNguoiKiemTra, c.SoLanSuaLai, c.LyDoChuaDat, s.HanHoanThanh
            FROM dbo.ChiTietSuaChua c
            JOIN dbo.PhieuSuaChua s ON s.MaPhieuSC = c.MaPhieuSC
            JOIN dbo.BaoGia g ON g.MaBaoGia = s.MaBaoGia
            JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = s.MaPhieuTiepNhan
            JOIN dbo.Xe x ON x.MaXe = p.MaXe
            JOIN dbo.KhachHang k ON k.MaKH = p.MaKH
            JOIN dbo.NhanVien n ON n.MaNhanVien = c.MaThoThucHien
            LEFT JOIN dbo.NhanVien kt ON kt.MaNhanVien = p.MaNhanVienKiemTra
            WHERE c.MaChiTietSC = ? AND c.MaThoThucHien = ? AND c.TrangThaiPhanCong = 'DA_GIAO'
              AND c.TrangThaiSua = ? AND p.TrangThaiHoSo = 'DANG_SUA_CHUA'
              AND (c.TrangThaiSua <> 'CAN_SUA_LAI' OR c.KetQuaNghiemThu = 'CHUA_DAT')
              AND s.TrangThai IN ('DANG_SUA', 'CAN_SUA_LAI')
              AND g.TrangThai IN ('DA_DUYET_TOAN_PHAN', 'DA_DUYET_MOT_PHAN')
            """;
    private final ThongBaoDAO thongBaoDAO = new ThongBaoDAO();

    // Dữ liệu nội bộ để định tuyến thông báo sau khi khóa đúng phiếu.
    private record HangMucDangSua(ChiTietSuaChua hangMuc, NhanVien nguoiKiemTra) { }

    // Mở 03.3 theo đúng thợ, lấy ghi nhận trước và thời điểm trả về từ lịch sử thực tế.
    public HoSoSuaLaiHangMuc taiHoSoSuaLai(String maChiTiet) throws SQLException {
        String maTho = layMaTho();
        String sql = """
                SELECT
                    (SELECT TOP (1) t.NoiDung FROM dbo.ThongBao t
                     WHERE t.NguoiNhan = ? AND t.MaLienKet = ? AND t.Loai = 'SUA_CHUA'
                       AND t.TieuDe = N'Kết quả thực hiện hạng mục'
                     ORDER BY t.ThoiDiemTao DESC, t.MaThongBao DESC) AS GhiNhanTruoc,
                    (SELECT MAX(t.ThoiDiemTao) FROM dbo.ThongBao t
                     WHERE t.NguoiNhan = ? AND t.MaLienKet = ? AND t.Loai = 'NGHIEM_THU') AS TraVe
                """;
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan();
                PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            HangMucDangSua duLieu = docHangMuc(ketNoi, maChiTiet, maTho, "CAN_SUA_LAI");
            lenh.setString(1, maTho);
            lenh.setString(2, maChiTiet);
            lenh.setString(3, maTho);
            lenh.setString(4, maChiTiet);
            try (ResultSet dong = lenh.executeQuery()) {
                dong.next();
                return new HoSoSuaLaiHangMuc(duLieu.hangMuc(), duLieu.nguoiKiemTra(),
                        duLieu.hangMuc().getPhieuSuaChua().getHanHoanThanh(), docThoiDiem(dong, "TraVe"),
                        dong.getNString("GhiNhanTruoc"));
            }
        }
    }

    // Mở đúng hạng mục đang sửa của tài khoản hiện tại.
    public HoSoThucHienHangMuc taiHoSo(String maChiTiet) throws SQLException {
        String maTho = layMaTho();
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            HangMucDangSua duLieu = docHangMuc(ketNoi, maChiTiet, maTho);
            ChiTietSuaChua hangMuc = duLieu.hangMuc();
            String maPhieu = hangMuc.getPhieuSuaChua().getMaPhieuSC();
            return new HoSoThucHienHangMuc(hangMuc, docVatTu(ketNoi, maChiTiet, maPhieu),
                    docHangMucConLai(ketNoi, maPhieu, maChiTiet), coPhatSinhChoDuyet(ketNoi, maPhieu),
                    docVatTuChoCap(ketNoi, hangMuc), duLieu.nguoiKiemTra());
        }
    }

    // Ghi đề xuất và thông báo cùng giao dịch, kiểm lại phân công trước khi lưu.
    public String baoPhatSinh(String maChiTiet, String maPhieuSC, String noiDung) throws SQLException {
        String maTho = layMaTho();
        String moTa = noiDung == null ? "" : noiDung.strip();
        if (moTa.isEmpty() || moTa.length() > 1000) {
            throw new SQLException("Nhập nội dung phát sinh từ 1 đến 1.000 ký tự.");
        }
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiGiaoDich()) {
            ketNoi.setAutoCommit(false);
            try {
                khoaNhanVien(ketNoi, maTho);
                khoaPhieu(ketNoi, maPhieuSC, maChiTiet, maTho);
                HangMucDangSua duLieu = docHangMuc(ketNoi, maChiTiet, maTho);
                NhanVien nguoiKiemTra = duLieu.nguoiKiemTra();
                if (nguoiKiemTra == null) {
                    throw new SQLException("Phiếu chưa được phân công nhân viên kiểm tra để nhận đề xuất.");
                }
                String maPhatSinh = SinhMaUtil.sinhMaMoi(ketNoi, "DeXuatPhatSinh", "MaPhatSinh", "PS-", 4);
                ghi(ketNoi, """
                        INSERT INTO dbo.DeXuatPhatSinh
                            (MaPhatSinh, MaPhieuSC, LoaiPhatSinh, MoTaHuHong, DeXuatXuLy, TrangThai, NguoiBao)
                        VALUES (?, ?, 'TRONG_SUA_CHUA', ?, ?, 'CHO_KHACH_DUYET', ?)
                        """, maPhatSinh, maPhieuSC, moTa, "Lập báo giá bổ sung và xin khách duyệt.", maTho);
                String maPhieuTiepNhan = duLieu.hangMuc().getPhieuSuaChua().getPhieuTiepNhan().getMaPhieu();
                thongBaoDAO.taoThongBao(ketNoi, nguoiKiemTra.getMaNhanVien(),
                        "Có phát sinh " + maPhatSinh + " cần báo giá",
                        "Phiếu " + maPhieuTiepNhan + " có đề xuất ngoài báo giá từ thợ sửa chữa. "
                                + "Vui lòng xem đề xuất " + maPhatSinh + " và xác nhận với khách.",
                        "PHAT_SINH", maPhatSinh);
                ketNoi.commit();
                return maPhatSinh;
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

    // Chỉ cấp sau khi thợ xác nhận và kiểm lại báo giá, số đã cấp và tồn kho.
    public void capVatTu(String maChiTiet, String maPhieu, Map<String, Double> yeuCau) throws SQLException {
        String maTho = layMaTho();
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiGiaoDich()) {
            ketNoi.setAutoCommit(false);
            try {
                khoaNhanVien(ketNoi, maTho);
                khoaPhieu(ketNoi, maPhieu, maChiTiet, maTho);
                ChiTietSuaChua hangMuc = docHangMuc(ketNoi, maChiTiet, maTho).hangMuc();
                int soDongCap = 0;
                for (VatTuChoCap vatTu : docVatTuChoCap(ketNoi, hangMuc)) {
                    Double soLuong = yeuCau.get(vatTu.maDong());
                    if (soLuong != null) {
                        if (!vatTu.hopLe(soLuong)) {
                            throw new SQLException("Số lượng cấp không hợp lệ cho " + vatTu.phuTung().getTenPhuTung() + ".");
                        }
                        xuatKho(ketNoi, maPhieu, maChiTiet, maTho, vatTu, soLuong);
                        soDongCap++;
                    }
                }
                if (soDongCap != yeuCau.size() || soDongCap == 0) {
                    throw new SQLException("Danh sách vật tư đã thay đổi. Vui lòng tải lại trước khi cấp.");
                }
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

    // Lấy phần đã duyệt còn chưa cấp; các dòng không gắn dịch vụ phải được thợ xác nhận.
    private List<VatTuChoCap> docVatTuChoCap(Connection ketNoi, ChiTietSuaChua hangMuc) throws SQLException {
        String sql = """
                WITH DuocDuyet AS (
                    SELECT MaPhuTung, DonGia, MaDichVu, SUM(SoLuong) AS SoLuong
                    FROM dbo.ChiTietBaoGia
                    WHERE MaBaoGia = ? AND LoaiHangMuc = 'PHU_TUNG' AND DaChon = 1 AND MaPhuTung IS NOT NULL
                    GROUP BY MaPhuTung, DonGia, MaDichVu
                ), DaCap AS (
                    SELECT v.MaPhuTung, v.DonGia, c.MaDichVu, SUM(v.SoLuongCap) AS SoLuong
                    FROM dbo.PhuTungSuDung v JOIN dbo.ChiTietSuaChua c ON c.MaChiTietSC = v.MaChiTietSC
                    WHERE v.MaPhieuSC = ? GROUP BY v.MaPhuTung, v.DonGia, c.MaDichVu
                ), CapTuPhanChung AS (
                    SELECT a.MaPhuTung, a.DonGia,
                           SUM(CASE WHEN a.SoLuong > COALESCE(d.SoLuong, 0)
                                    THEN a.SoLuong - COALESCE(d.SoLuong, 0) ELSE 0 END) AS SoLuong
                    FROM DaCap a LEFT JOIN DuocDuyet d
                        ON d.MaPhuTung = a.MaPhuTung AND d.DonGia = a.DonGia AND d.MaDichVu = a.MaDichVu
                    GROUP BY a.MaPhuTung, a.DonGia
                )
                SELECT p.MaPhuTung, p.TenPhuTung, p.DonViTinh, d.DonGia,
                       SUM(CASE WHEN d.SoLuong > COALESCE(a.SoLuong, h.SoLuong, 0)
                                THEN d.SoLuong - COALESCE(a.SoLuong, h.SoLuong, 0) ELSE 0 END) AS ConLai
                FROM DuocDuyet d JOIN dbo.PhuTung p ON p.MaPhuTung = d.MaPhuTung
                JOIN dbo.ChiTietSuaChua c ON c.MaChiTietSC = ?
                LEFT JOIN DaCap a ON a.MaPhuTung = d.MaPhuTung AND a.DonGia = d.DonGia AND a.MaDichVu = d.MaDichVu
                LEFT JOIN CapTuPhanChung h ON h.MaPhuTung = d.MaPhuTung AND h.DonGia = d.DonGia AND d.MaDichVu IS NULL
                WHERE d.MaDichVu IS NULL OR d.MaDichVu = c.MaDichVu
                GROUP BY p.MaPhuTung, p.TenPhuTung, p.DonViTinh, d.DonGia
                ORDER BY p.MaPhuTung, d.DonGia
                """;
        PhieuSuaChua phieu = hangMuc.getPhieuSuaChua();
        List<VatTuChoCap> danhSach = new ArrayList<>();
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, phieu.getBaoGia().getMaBaoGia());
            lenh.setString(2, phieu.getMaPhieuSC());
            lenh.setString(3, hangMuc.getMaChiTietSC());
            try (ResultSet dong = lenh.executeQuery()) {
                while (dong.next()) {
                    double conLai = dong.getDouble("ConLai");
                    if (conLai > 0) {
                        PhuTung vatTu = new PhuTung();
                        vatTu.setMaPhuTung(dong.getString("MaPhuTung"));
                        vatTu.setTenPhuTung(dong.getNString("TenPhuTung"));
                        vatTu.setDonViTinh(dong.getNString("DonViTinh"));
                        danhSach.add(new VatTuChoCap(vatTu, dong.getLong("DonGia"), conLai));
                    }
                }
            }
        }
        return danhSach;
    }

    // Trừ tồn, giảm giữ chỗ và tạo chứng từ cấp cùng nhật ký kho trong giao dịch hiện tại.
    private void xuatKho(Connection ketNoi, String maPhieu, String maChiTiet, String maTho,
            VatTuChoCap vatTu, double soLuong) throws SQLException {
        String maVatTu = vatTu.phuTung().getMaPhuTung();
        String sql = """
                UPDATE dbo.PhuTung SET SoLuongTon = SoLuongTon - ?,
                    SoLuongGiuCho = CASE WHEN SoLuongGiuCho >= ? THEN SoLuongGiuCho - ? ELSE 0 END
                OUTPUT deleted.SoLuongTon, inserted.SoLuongTon
                WHERE MaPhuTung = ? AND SoLuongTon >= ?
                """;
        double tonTruoc;
        double tonSau;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setDouble(1, soLuong);
            lenh.setDouble(2, soLuong);
            lenh.setDouble(3, soLuong);
            lenh.setString(4, maVatTu);
            lenh.setDouble(5, soLuong);
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next()) {
                    throw new SQLException("Kho không đủ " + vatTu.phuTung().getTenPhuTung() + " để cấp.");
                }
                tonTruoc = dong.getDouble(1);
                tonSau = dong.getDouble(2);
            }
        }
        String maCap = sinhMa("CVT");
        ghi(ketNoi, """
                INSERT INTO dbo.PhuTungSuDung
                    (MaCapVatTu, MaPhieuSC, MaChiTietSC, MaPhuTung, SoLuongCap, SoLuongThucDung, DonGia, NguoiThucHien)
                VALUES (?, ?, ?, ?, ?, 0, ?, ?)
                """, maCap, maPhieu, maChiTiet, maVatTu, soLuong, vatTu.donGia(), maTho);
        ghi(ketNoi, """
                INSERT INTO dbo.BienDongKho
                    (MaBienDong, MaPhuTung, LoaiBienDong, SoLuongThayDoi, TonTruoc, TonSau, MaChungTu, NguoiThucHien, LyDo)
                VALUES (?, ?, 'CAP_SUA_CHUA', ?, ?, ?, ?, ?, N'Cấp vật tư đã duyệt cho hạng mục sửa chữa')
                """, sinhMa("BDK"), maVatTu, -soLuong, tonTruoc, tonSau, maCap, maTho);
    }

    // Lưu lượng dùng, hoàn kho, kết quả sửa và chuyển nghiệm thu nếu đủ điều kiện.
    public boolean hoanTat(String maChiTiet, String maPhieu, Map<String, Double> soLuongDung, String ketQua)
            throws SQLException {
        return baoXong(maChiTiet, maPhieu, soLuongDung, ketQua, false);
    }

    // Chỉ báo hoàn tất hạng mục được trả về, giữ số lần sửa và các mục khác.
    public boolean hoanTatSuaLai(String maChiTiet, String maPhieu, String ketQua) throws SQLException {
        return baoXong(maChiTiet, maPhieu, Map.of(), ketQua, true);
    }

    // Hai màn dùng cùng giao dịch kiểm tra điều kiện và chuyển nghiệm thu.
    private boolean baoXong(String maChiTiet, String maPhieu, Map<String, Double> soLuongDung, String ketQua,
            boolean suaLai) throws SQLException {
        String maTho = layMaTho();
        String trangThai = suaLai ? "CAN_SUA_LAI" : "DANG_SUA";
        String ghiChu = ketQua == null ? "" : ketQua.trim();
        if (ghiChu.isBlank() || ghiChu.length() > 1000) {
            throw new SQLException("Nhập kết quả thực hiện từ 1 đến 1.000 ký tự.");
        }
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiGiaoDich()) {
            ketNoi.setAutoCommit(false);
            try {
                khoaNhanVien(ketNoi, maTho);
                khoaPhieu(ketNoi, maPhieu, maChiTiet, maTho);
                HangMucDangSua duLieu = docHangMuc(ketNoi, maChiTiet, maTho, trangThai);
                boolean hangMucCuoi = docHangMucConLai(ketNoi, maPhieu, maChiTiet).isEmpty();
                if (hangMucCuoi && coPhatSinhChoDuyet(ketNoi, maPhieu)) {
                    throw new SQLException("Phiếu còn đề xuất phát sinh chờ khách duyệt. Vui lòng xử lý đề xuất trước.");
                }
                kiemTraNguoiNghiemThu(hangMucCuoi, duLieu.nguoiKiemTra());
                if (!suaLai) {
                    luuVatTu(ketNoi, maChiTiet, maPhieu, maTho, soLuongDung);
                }
                ghi(ketNoi, """
                        UPDATE dbo.ChiTietSuaChua SET TrangThaiSua = 'HOAN_THANH', KetQuaNghiemThu = 'CHUA_NGHIEM_THU'
                        WHERE MaChiTietSC = ? AND MaThoThucHien = ? AND TrangThaiSua = ?
                        """, maChiTiet, maTho, trangThai);
                luuKetQua(ketNoi, maChiTiet, maTho, ghiChu);
                if (hangMucCuoi) {
                    chuyenNghiemThu(ketNoi, duLieu, ghiChu);
                }
                if (suaLai) {
                    danhDauThongBaoSuaLai(ketNoi, maChiTiet, maTho);
                } else {
                    dayHangCho(ketNoi, maTho);
                }
                ketNoi.commit();
                return hangMucCuoi;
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

    // Giữ cùng thứ tự khóa nhân viên với thao tác Bắt đầu sửa ở 03.1.
    private void khoaNhanVien(Connection ketNoi, String maTho) throws SQLException {
        try (PreparedStatement lenh = ketNoi.prepareStatement(
                "SELECT MaNhanVien FROM dbo.NhanVien WITH (UPDLOCK, HOLDLOCK) WHERE MaNhanVien = ?")) {
            lenh.setString(1, maTho);
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next()) {
                    throw new SQLException("Không tìm thấy nhân viên sửa chữa.");
                }
            }
        }
    }

    // Khóa phiếu để hai thợ hoàn tất cùng lúc vẫn chỉ chuyển nghiệm thu một lần.
    private void khoaPhieu(Connection ketNoi, String maPhieu, String maChiTiet, String maTho) throws SQLException {
        String sql = """
                SELECT s.MaPhieuSC
                FROM dbo.PhieuSuaChua s WITH (UPDLOCK, HOLDLOCK)
                WHERE s.MaPhieuSC = ? AND EXISTS (
                    SELECT 1 FROM dbo.ChiTietSuaChua c
                    WHERE c.MaPhieuSC = s.MaPhieuSC AND c.MaChiTietSC = ? AND c.MaThoThucHien = ?
                )
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maPhieu);
            lenh.setString(2, maChiTiet);
            lenh.setString(3, maTho);
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next()) {
                    throw new SQLException("Hạng mục không thuộc phiếu đã mở hoặc không được giao cho bạn.");
                }
            }
        }
    }

    // Đọc các thực thể liên quan cho tiêu đề, lịch và thông tin xe.
    private HangMucDangSua docHangMuc(Connection ketNoi, String maChiTiet, String maTho) throws SQLException {
        return docHangMuc(ketNoi, maChiTiet, maTho, "DANG_SUA");
    }

    // Dùng cùng thông tin phiếu cho màn đang sửa và màn sửa lại.
    private HangMucDangSua docHangMuc(Connection ketNoi, String maChiTiet, String maTho, String trangThai)
            throws SQLException {
        try (PreparedStatement lenh = ketNoi.prepareStatement(SQL_HANG_MUC)) {
            lenh.setString(1, maChiTiet);
            lenh.setString(2, maTho);
            lenh.setString(3, trangThai);
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next()) {
                    throw new SQLException("Hạng mục đã đổi trạng thái hoặc không được giao cho bạn.");
                }
                KhachHang khach = new KhachHang(dong.getString("MaKH"), dong.getNString("HoTen"), "");
                Xe xe = new Xe(dong.getString("MaXe"), khach, dong.getString("BienSo"),
                        dong.getNString("HangXe"), dong.getNString("Model"));
                PhieuTiepNhan tiepNhan = new PhieuTiepNhan(dong.getString("MaPhieu"), khach, xe, "",
                        null, null, null, false, true, false);
                BaoGia baoGia = new BaoGia();
                baoGia.setMaBaoGia(dong.getString("MaBaoGia"));
                baoGia.setMaBaoGiaGoc(dong.getString("MaBaoGiaGoc"));
                baoGia.setPhienBan(dong.getInt("PhienBan"));
                PhieuSuaChua phieu = new PhieuSuaChua();
                phieu.setMaPhieuSC(dong.getString("MaPhieuSC"));
                phieu.setPhieuTiepNhan(tiepNhan);
                phieu.setBaoGia(baoGia);
                phieu.setHanHoanThanh(docThoiDiem(dong, "HanHoanThanh"));
                ChiTietSuaChua hangMuc = new ChiTietSuaChua();
                hangMuc.setPhieuSuaChua(phieu);
                hangMuc.setMaChiTietSC(maChiTiet);
                hangMuc.setTenHangMuc(dong.getNString("TenHangMuc"));
                hangMuc.setThoThucHien(new NhanVien(maTho, dong.getNString("TenTho")));
                hangMuc.setThoiDiemDuKienBatDau(docThoiDiem(dong, "ThoiDiemDuKienBatDau"));
                hangMuc.setThoiDiemDuKienXong(docThoiDiem(dong, "ThoiDiemDuKienXong"));
                hangMuc.setSoLanSuaLai(dong.getInt("SoLanSuaLai"));
                hangMuc.setLyDoChuaDat(dong.getNString("LyDoChuaDat"));
                String maKiemTra = dong.getString("MaNhanVienKiemTra");
                NhanVien nguoiKiemTra = maKiemTra == null ? null : new NhanVien(maKiemTra, dong.getNString("TenNguoiKiemTra"));
                return new HangMucDangSua(hangMuc, nguoiKiemTra);
            }
        }
    }

    // Chỉ đưa vào bảng những vật tư đã xuất cho đúng hạng mục.
    private List<VatTuDaCap> docVatTu(Connection ketNoi, String maChiTiet, String maPhieu) throws SQLException {
        String sql = """
                SELECT v.MaCapVatTu, p.MaPhuTung, p.TenPhuTung, p.DonViTinh, v.SoLuongCap, v.SoLuongThucDung,
                    COALESCE((SELECT SUM(h.SoLuongHoan) FROM dbo.PhieuHoanVatTu h
                              WHERE h.MaCapVatTu = v.MaCapVatTu), 0) AS DaHoan
                FROM dbo.PhuTungSuDung v JOIN dbo.PhuTung p ON p.MaPhuTung = v.MaPhuTung
                WHERE v.MaChiTietSC = ? AND v.MaPhieuSC = ?
                ORDER BY p.MaPhuTung, v.ThoiDiem, v.MaCapVatTu
                """;
        List<VatTuDaCap> vatTu = new ArrayList<>();
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maChiTiet);
            lenh.setString(2, maPhieu);
            try (ResultSet dong = lenh.executeQuery()) {
                while (dong.next()) {
                    PhuTung phuTung = new PhuTung();
                    phuTung.setMaPhuTung(dong.getString("MaPhuTung"));
                    phuTung.setTenPhuTung(dong.getNString("TenPhuTung"));
                    phuTung.setDonViTinh(dong.getNString("DonViTinh"));
                    vatTu.add(new VatTuDaCap(dong.getString("MaCapVatTu"), phuTung, dong.getDouble("SoLuongCap"),
                            dong.getDouble("SoLuongThucDung"), dong.getDouble("DaHoan")));
                }
            }
        }
        return vatTu;
    }

    // Lấy các mục còn mở trong cùng hồ sơ để trình bày cảnh báo đa hạng mục.
    private List<ChiTietSuaChua> docHangMucConLai(Connection ketNoi, String maPhieu, String maChiTiet)
            throws SQLException {
        String sql = """
                SELECT c.MaChiTietSC, c.TenHangMuc, c.MaThoThucHien, n.HoTen
                FROM dbo.ChiTietSuaChua c LEFT JOIN dbo.NhanVien n ON n.MaNhanVien = c.MaThoThucHien
                WHERE c.MaPhieuSC = ? AND c.MaChiTietSC <> ? AND c.TrangThaiSua <> 'HOAN_THANH'
                ORDER BY c.MaChiTietSC
                """;
        List<ChiTietSuaChua> conLai = new ArrayList<>();
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maPhieu);
            lenh.setString(2, maChiTiet);
            try (ResultSet dong = lenh.executeQuery()) {
                while (dong.next()) {
                    ChiTietSuaChua muc = new ChiTietSuaChua();
                    muc.setMaChiTietSC(dong.getString("MaChiTietSC"));
                    muc.setTenHangMuc(dong.getNString("TenHangMuc"));
                    String maTho = dong.getString("MaThoThucHien");
                    if (maTho != null) {
                        muc.setThoThucHien(new NhanVien(maTho, dong.getNString("HoTen")));
                    }
                    conLai.add(muc);
                }
            }
        }
        return conLai;
    }

    // Kiểm tra phát sinh chưa có quyết định trước khi chuyển hồ sơ.
    private boolean coPhatSinhChoDuyet(Connection ketNoi, String maPhieu) throws SQLException {
        String sql = """
                SELECT TOP (1) MaPhatSinh FROM dbo.DeXuatPhatSinh WITH (HOLDLOCK)
                WHERE MaPhieuSC = ? AND TrangThai = 'CHO_KHACH_DUYET'
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maPhieu);
            try (ResultSet dong = lenh.executeQuery()) {
                return dong.next();
            }
        }
    }

    // Kiểm tra lần cuối dựa trên số liệu trong giao dịch, tránh hoàn hai lần.
    private void luuVatTu(Connection ketNoi, String maChiTiet, String maPhieu, String maTho,
            Map<String, Double> soLuongDung) throws SQLException {
        List<VatTuDaCap> daCap = docVatTu(ketNoi, maChiTiet, maPhieu);
        if (soLuongDung.size() != daCap.size()) {
            throw new SQLException("Danh sách vật tư đã thay đổi. Hãy mở lại hạng mục rồi kiểm tra.");
        }
        for (VatTuDaCap vatTu : daCap) {
            Double thucDung = soLuongDung.get(vatTu.maCap());
            if (thucDung == null || !vatTu.hopLe(thucDung)) {
                throw new SQLException("Số lượng thực dùng không hợp lệ cho " + vatTu.phuTung().getTenPhuTung() + ".");
            }
            ghi(ketNoi, "UPDATE dbo.PhuTungSuDung SET SoLuongThucDung = ? WHERE MaCapVatTu = ?",
                    thucDung, vatTu.maCap());
            double canHoan = vatTu.tinhCanHoan(thucDung);
            if (canHoan > 0) {
                hoanKho(ketNoi, vatTu, canHoan, maTho);
            }
        }
    }

    // Cộng tồn và lấy số trước/sau từ cùng lệnh UPDATE để ghi biến động chính xác.
    private void hoanKho(Connection ketNoi, VatTuDaCap vatTu, double soLuong, String maTho) throws SQLException {
        String maVatTu = vatTu.phuTung().getMaPhuTung();
        String lyDo = "Hoàn vật tư dư khi báo hoàn tất hạng mục";
        String maHoan = sinhMa("HVT");
        String sql = """
                UPDATE dbo.PhuTung SET SoLuongTon = SoLuongTon + ?
                OUTPUT deleted.SoLuongTon, inserted.SoLuongTon WHERE MaPhuTung = ?
                """;
        double tonTruoc;
        double tonSau;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setDouble(1, soLuong);
            lenh.setString(2, maVatTu);
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next()) {
                    throw new SQLException("Vật tư " + maVatTu + " không còn trong kho.");
                }
                tonTruoc = dong.getDouble(1);
                tonSau = dong.getDouble(2);
            }
        }
        ghi(ketNoi, """
                INSERT INTO dbo.PhieuHoanVatTu (MaPhieuHoan, MaCapVatTu, MaPhuTung, SoLuongHoan, LyDo, NguoiHoan)
                VALUES (?, ?, ?, ?, ?, ?)
                """, maHoan, vatTu.maCap(), maVatTu, soLuong, lyDo, maTho);
        ghi(ketNoi, """
                INSERT INTO dbo.BienDongKho
                    (MaBienDong, MaPhuTung, LoaiBienDong, SoLuongThayDoi, TonTruoc, TonSau, MaChungTu, NguoiThucHien, LyDo)
                VALUES (?, ?, 'HOAN_KHO', ?, ?, ?, ?, ?, ?)
                """, sinhMa("BDK"), maVatTu, soLuong, tonTruoc, tonSau, maHoan, maTho, lyDo);
    }

    // Lưu ghi nhận theo mã hạng mục trong lịch sử thông báo của thợ, tránh đổi cấu trúc SQL.
    private void luuKetQua(Connection ketNoi, String maChiTiet, String maTho, String ketQua) throws SQLException {
        ghi(ketNoi, """
                INSERT INTO dbo.ThongBao (MaThongBao, NguoiNhan, TieuDe, NoiDung, Loai, MaLienKet, DaDoc)
                VALUES (?, ?, N'Kết quả thực hiện hạng mục', ?, 'SUA_CHUA', ?, 1)
                """, sinhMa("TB"), maTho, ketQua, maChiTiet);
    }

    // Bỏ chấm đỏ sửa lại khi hạng mục đã được thợ báo hoàn tất.
    private void danhDauThongBaoSuaLai(Connection ketNoi, String maChiTiet, String maTho) throws SQLException {
        String sql = """
                UPDATE dbo.ThongBao SET DaDoc = 1
                WHERE NguoiNhan = ? AND MaLienKet = ? AND Loai = 'NGHIEM_THU' AND DaDoc = 0
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maTho);
            lenh.setString(2, maChiTiet);
            lenh.executeUpdate();
        }
    }

    // Phiếu sắp chuyển nghiệm thu phải có người kiểm tra nhận được việc.
    private void kiemTraNguoiNghiemThu(boolean hangMucCuoi, NhanVien nguoiKiemTra) throws SQLException {
        if (hangMucCuoi && nguoiKiemTra == null) {
            throw new SQLException("Phiếu chưa được phân công nhân viên kiểm tra để nghiệm thu.");
        }
    }

    // Đồng bộ lệnh sửa, phiếu tiếp nhận và thông báo vào đúng hàng chờ 02.6.
    private void chuyenNghiemThu(Connection ketNoi, HangMucDangSua duLieu, String ketQua) throws SQLException {
        PhieuSuaChua phieu = duLieu.hangMuc().getPhieuSuaChua();
        String maPhieu = phieu.getPhieuTiepNhan().getMaPhieu();
        ghi(ketNoi, """
                UPDATE dbo.PhieuSuaChua SET TrangThai = 'CHO_NGHIEM_THU', ThoiDiemHoanTat = SYSDATETIME()
                WHERE MaPhieuSC = ?
                """, phieu.getMaPhieuSC());
        ghi(ketNoi, """
                UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo = 'CHO_NGHIEM_THU' WHERE MaPhieu = ?
                """, maPhieu);
        String noiDung = "Phiếu " + maPhieu + " đã hoàn tất các hạng mục. Kết quả mục cuối: " + ketQua;
        thongBaoDAO.taoThongBao(ketNoi, sinhMa("TB"), duLieu.nguoiKiemTra().getMaNhanVien(), "Xe chờ nghiệm thu",
                noiDung.substring(0, Math.min(noiDung.length(), 1000)), "NGHIEM_THU", phieu.getMaPhieuSC());
    }

    // Đẩy việc chờ sớm nhất của chính thợ lên hàng đã giao khi thợ vừa rảnh.
    private void dayHangCho(Connection ketNoi, String maTho) throws SQLException {
        String sql = """
                ;WITH ViecKeTiep AS (
                    SELECT TOP (1) c.MaChiTietSC
                    FROM dbo.ChiTietSuaChua c
                    JOIN dbo.PhieuSuaChua s ON s.MaPhieuSC = c.MaPhieuSC
                    JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = s.MaPhieuTiepNhan
                    WHERE c.MaThoThucHien = ? AND c.TrangThaiPhanCong = 'HANG_CHO'
                      AND c.TrangThaiSua = 'CHO_SUA' AND p.TrangThaiHoSo = 'DANG_SUA_CHUA'
                      AND s.TrangThai IN ('CHO_SUA', 'DANG_SUA', 'CAN_SUA_LAI')
                    ORDER BY COALESCE(c.ThoiDiemDuKienBatDau, s.ThoiDiemPhatHanh), c.MaChiTietSC
                )
                UPDATE c SET TrangThaiPhanCong = 'DA_GIAO'
                OUTPUT inserted.MaChiTietSC
                FROM dbo.ChiTietSuaChua c JOIN ViecKeTiep v ON v.MaChiTietSC = c.MaChiTietSC
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maTho);
            String maViec = null;
            try (ResultSet dong = lenh.executeQuery()) {
                if (dong.next()) {
                    maViec = dong.getString(1);
                }
            }
            if (maViec != null) {
                thongBaoDAO.taoThongBao(ketNoi, sinhMa("TB"), maTho, "Có hạng mục mới được giao",
                        "Hạng mục " + maViec + " đã được đưa ra khỏi hàng chờ.", "SUA_CHUA", maViec);
            }
        }
    }

    // Ghi dữ liệu với tham số JDBC và xác nhận đúng một dòng thay đổi.
    private void ghi(Connection ketNoi, String sql, Object... giaTri) throws SQLException {
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            for (int i = 0; i < giaTri.length; i++) {
                lenh.setObject(i + 1, giaTri[i]);
            }
            if (lenh.executeUpdate() != 1) {
                throw new SQLException("Dữ liệu đã thay đổi. Vui lòng tải lại hạng mục.");
            }
        }
    }

    // Ràng buộc vai trò và mã nhân viên tại tầng dữ liệu.
    private String layMaTho() throws SQLException {
        if (!SessionNguoiDung.daDangNhap() || !"NHAN_VIEN_SUA_CHUA".equals(SessionNguoiDung.getVaiTro())) {
            throw new SQLException("Chỉ Nhân viên sửa chữa được thực hiện hạng mục.");
        }
        return SessionNguoiDung.getMaNhanVien();
    }

    // Đọc giờ dự kiến, cho phép phiếu chưa được lên lịch.
    private LocalDateTime docThoiDiem(ResultSet dong, String cot) throws SQLException {
        Timestamp thoiDiem = dong.getTimestamp(cot);
        return thoiDiem == null ? null : thoiDiem.toLocalDateTime();
    }

    // Dùng tiền tố chứng từ hiện tại và giữ mã trong giới hạn 30 ký tự.
    private String sinhMa(String tienTo) {
        return tienTo + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
    }
}
