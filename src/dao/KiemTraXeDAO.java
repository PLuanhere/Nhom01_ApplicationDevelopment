package dao;

import connectDB.ConnectDB;
import entity.BaoCaoKiemTra;
import entity.ChiTietKiemTra;
import entity.ChiTietKiemTra.TrangThai;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import utils.SinhMaUtil;

// Đọc và ghi báo cáo kiểm tra, luôn giới hạn theo nhân viên được giao phiếu.
public class KiemTraXeDAO {
    // Đọc thông tin tiếp nhận và các mục đã lưu mà không thay đổi dữ liệu.
    public BaoCaoKiemTra taiBaoCao(PhieuTiepNhan phieu, String maNhanVien) throws SQLException {
        String sql = """
                SELECT p.SoKm, p.TinhTrangBanDau, p.TrangThaiHoSo, b.MaBaoCao, b.NguoiKiemTra,
                       nv.HoTen AS HoTenNguoiKiemTra, b.TrangThai, b.KetLuanChung,
                       c.MaChiTietKT, c.NhomKhuVuc, c.TenHangMuc, c.LaYeuCauKhach,
                       c.TrangThaiKiemTra, c.GhiChuDeXuat
                FROM dbo.PhieuTiepNhan p
                LEFT JOIN dbo.BaoCaoKiemTra b ON b.MaPhieuTiepNhan = p.MaPhieu
                LEFT JOIN dbo.NhanVien nv ON nv.MaNhanVien = b.NguoiKiemTra
                LEFT JOIN dbo.ChiTietKiemTra c ON c.MaBaoCao = b.MaBaoCao
                WHERE p.MaPhieu = ? AND p.MaNhanVienKiemTra = ?
                ORDER BY c.LaYeuCauKhach DESC, c.MaChiTietKT
                """;
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, phieu.getMaPhieu());
            lenh.setString(2, maNhanVien);
            try (ResultSet kq = lenh.executeQuery()) {
                if (!kq.next()) {
                    throw new SQLException("Phiếu không còn thuộc danh sách được phân công.");
                }
                long soKm = kq.getLong("SoKm");
                String hienTrang = kq.getString("TinhTrangBanDau");
                String ketLuanChung = kq.getString("KetLuanChung");
                String trangThai = kq.getString("TrangThaiHoSo");
                boolean chiDoc = "HOAN_TAT".equals(kq.getString("TrangThai"))
                        || !("CHO_KIEM_TRA".equals(trangThai) || "DANG_KIEM_TRA".equals(trangThai));
                String maBaoCao = kq.getString("MaBaoCao");
                String maNguoiKiemTra = kq.getString("NguoiKiemTra");
                if (maNguoiKiemTra == null) {
                    maNguoiKiemTra = maNhanVien;
                }
                String hoTenNguoiKiemTra = kq.getString("HoTenNguoiKiemTra");
                if (hoTenNguoiKiemTra == null || hoTenNguoiKiemTra.isBlank()) {
                    hoTenNguoiKiemTra = maNguoiKiemTra;
                }
                NhanVien nguoiKiemTra = new NhanVien(maNguoiKiemTra, hoTenNguoiKiemTra);
                List<ChiTietKiemTra> danhSach = new ArrayList<>();
                do {
                    String ma = kq.getString("MaChiTietKT");
                    if (ma != null) {
                        danhSach.add(new ChiTietKiemTra(ma, null, kq.getString("NhomKhuVuc"), kq.getString("TenHangMuc"),
                                kq.getBoolean("LaYeuCauKhach"), TrangThai.valueOf(kq.getString("TrangThaiKiemTra")),
                                kq.getString("GhiChuDeXuat")));
                    }
                } while (kq.next());
                if (danhSach.isEmpty() && !chiDoc) {
                    danhSach.add(new ChiTietKiemTra(null, null, "Yêu cầu khách", "Yêu cầu khách hàng", true,
                            TrangThai.CHUA_KIEM_TRA, ""));
                    danhSach.add(new ChiTietKiemTra(null, null, "Tổng quát", "Kiểm tra tổng quát", false,
                            TrangThai.CHUA_KIEM_TRA, ""));
                }
                return new BaoCaoKiemTra(maBaoCao, phieu, nguoiKiemTra, soKm, hienTrang,
                        ketLuanChung, chiDoc, danhSach);
            }
        }
    }

    // Lưu báo cáo, chi tiết, trạng thái phiếu và việc kế tiếp trong cùng giao dịch.
    public void luuBaoCao(BaoCaoKiemTra baoCao, String maNhanVien, boolean hoanTat) throws SQLException {
        kiemTraDuLieu(baoCao, hoanTat);
        String maPhieu = baoCao.getPhieu().getMaPhieu();
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiGiaoDich()) {
            ketNoi.setAutoCommit(false);
            try {
                capNhatPhieu(ketNoi, maPhieu, maNhanVien, hoanTat);
                String maBaoCao = timHoacTaoBaoCao(ketNoi, maPhieu, maNhanVien);
                for (ChiTietKiemTra muc : baoCao.getHangMuc()) {
                    luuHangMuc(ketNoi, maBaoCao, muc);
                }
                if (hoanTat) {
                    String ketLuanChung = tongHopKetLuanChung(baoCao.getHangMuc());
                    thucThi(ketNoi, "UPDATE dbo.BaoCaoKiemTra SET KetLuanChung = ?, TrangThai = 'HOAN_TAT', "
                            + "ThoiDiemHoanTat = SYSDATETIME() WHERE MaBaoCao = ?", ketLuanChung, maBaoCao);
                    giaoPhieuTiepTheo(ketNoi, maNhanVien);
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

    // Kiểm tra dữ liệu trước khi ghi, kể cả khi DAO được gọi ngoài giao diện.
    private void kiemTraDuLieu(BaoCaoKiemTra baoCao, boolean hoanTat) throws SQLException {
        if (baoCao.isHoanTat() || baoCao.getHangMuc().isEmpty()) {
            throw new SQLException("Báo cáo không thể chỉnh sửa hoặc chưa có hạng mục.");
        }
        for (ChiTietKiemTra muc : baoCao.getHangMuc()) {
            if (muc.getTen().isBlank() || muc.getTen().length() > 200 || muc.getGhiChu().length() > 1000) {
                throw new SQLException("Tên hạng mục cần từ 1 đến 200 ký tự, kết quả tối đa 1000 ký tự.");
            }
        }
        if (hoanTat && !baoCao.duKetQuaDeHoanTat()) {
            throw new SQLException("Hãy nhập kết quả cho các mục khách yêu cầu và kiểm tra tổng quát trước khi hoàn tất.");
        }
    }

    // Cập nhật có điều kiện để khóa đúng phiếu và chống ghi đè phiếu đã chuyển bước.
    private void capNhatPhieu(Connection ketNoi, String ma, String maNhanVien, boolean hoanTat) throws SQLException {
        String sql = """
                UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo = ?, TrangThaiPhanCongKT = ?
                WHERE MaPhieu = ? AND MaNhanVienKiemTra = ?
                    AND TrangThaiHoSo IN ('CHO_KIEM_TRA', 'DANG_KIEM_TRA')
                """;
        int soDong = thucThi(ketNoi, sql, hoanTat ? "CHO_BAO_GIA" : "DANG_KIEM_TRA",
                hoanTat ? "DA_KIEM_TRA" : "DANG_KIEM_TRA", ma, maNhanVien);
        if (soDong != 1) {
            throw new SQLException("Phiếu đã chuyển bước hoặc không còn được phân công cho bạn.");
        }
    }

    // Tái sử dụng báo cáo đang mở hoặc khởi tạo lần đầu.
    private String timHoacTaoBaoCao(Connection ketNoi, String maPhieu, String maNhanVien) throws SQLException {
        String sql = "SELECT MaBaoCao, TrangThai FROM dbo.BaoCaoKiemTra WHERE MaPhieuTiepNhan = ?";
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maPhieu);
            try (ResultSet kq = lenh.executeQuery()) {
                if (kq.next()) {
                    if ("HOAN_TAT".equals(kq.getString("TrangThai"))) {
                        throw new SQLException("Báo cáo đã hoàn tất.");
                    }
                    return kq.getString("MaBaoCao");
                }
            }
        }
        String maBaoCao = SinhMaUtil.sinhMaMoi(ketNoi, "BaoCaoKiemTra", "MaBaoCao", "BKT-", 4);
        thucThi(ketNoi, "INSERT INTO dbo.BaoCaoKiemTra (MaBaoCao, MaPhieuTiepNhan, NguoiKiemTra) VALUES (?, ?, ?)",
                maBaoCao, maPhieu, maNhanVien);
        return maBaoCao;
    }

    // Cập nhật mục đã tồn tại hoặc thêm mục mới mà không xóa các mục của báo cáo.
    private void luuHangMuc(Connection ketNoi, String maBaoCao, ChiTietKiemTra muc) throws SQLException {
        if (muc.getMa() == null) {
            String sql = """
                    INSERT INTO dbo.ChiTietKiemTra (MaChiTietKT, MaBaoCao, NhomKhuVuc, TenHangMuc,
                        LaYeuCauKhach, TrangThaiKiemTra, GhiChuDeXuat) VALUES (?, ?, ?, ?, ?, ?, ?)
                    """;
            String maChiTietKT = SinhMaUtil.sinhMaMoi(ketNoi, "ChiTietKiemTra", "MaChiTietKT", "CTKT-", 4);
            thucThi(ketNoi, sql, maChiTietKT, maBaoCao, muc.getKhuVuc(), muc.getTen(), muc.isYeuCauKhach(),
                    muc.getTrangThai().name(), muc.getGhiChu());
        } else {
            String sql = """
                    UPDATE dbo.ChiTietKiemTra SET TenHangMuc = ?, TrangThaiKiemTra = ?, GhiChuDeXuat = ?
                    WHERE MaChiTietKT = ? AND MaBaoCao = ?
                    """;
            if (thucThi(ketNoi, sql, muc.getTen(), muc.getTrangThai().name(), muc.getGhiChu(),
                    muc.getMa(), maBaoCao) != 1) {
                throw new SQLException("Một hạng mục không còn thuộc báo cáo.");
            }
        }
    }

    // Tổng hợp ngắn kết luận kiểm tra từ các mục cần sửa/thay (hoặc mục đã kiểm tra).
    private String tongHopKetLuanChung(List<ChiTietKiemTra> hangMuc) {
        StringBuilder uuTien = new StringBuilder();
        StringBuilder tatCa = new StringBuilder();
        for (ChiTietKiemTra muc : hangMuc) {
            if (muc == null || muc.getTrangThai() == TrangThai.CHUA_KIEM_TRA) {
                continue;
            }
            String nhan = muc.getTrangThai() == TrangThai.CAN_THAY ? "Cần thay"
                    : (muc.getTrangThai() == TrangThai.CAN_SUA ? "Cần sửa" : "Bình thường");
            String moTa = muc.getTen() + " (" + nhan + ")"
                    + (muc.getGhiChu().isBlank() ? "" : ": " + muc.getGhiChu().trim());
            if (tatCa.length() > 0) {
                tatCa.append("; ");
            }
            tatCa.append(moTa);
            if (muc.getTrangThai() == TrangThai.CAN_SUA || muc.getTrangThai() == TrangThai.CAN_THAY) {
                if (uuTien.length() > 0) {
                    uuTien.append("; ");
                }
                uuTien.append(moTa);
            }
        }
        String ketQua = uuTien.length() > 0 ? uuTien.toString() : tatCa.toString();
        return ketQua.length() > 1000 ? ketQua.substring(0, 1000) : ketQua;
    }

    // Giao phiếu chờ lâu nhất cho người vừa hoàn tất nếu người đó đã rảnh và cập nhật lại mốc kiểm tra.
    void giaoPhieuTiepTheo(Connection ketNoi, String maNhanVien) throws SQLException {
        String sqlDangBan = """
                SELECT TOP (1) 1 FROM dbo.PhieuTiepNhan
                WHERE MaNhanVienKiemTra = ?
                  AND TrangThaiHoSo IN ('CHO_KIEM_TRA', 'DANG_KIEM_TRA')
                  AND TrangThaiPhanCongKT IN ('DA_PHAN_CONG', 'DANG_KIEM_TRA')
                """;
        try (PreparedStatement lenhCheck = ketNoi.prepareStatement(sqlDangBan)) {
            lenhCheck.setString(1, maNhanVien);
            try (ResultSet rsCheck = lenhCheck.executeQuery()) {
                if (rsCheck.next()) {
                    return;
                }
            }
        }
        String sql = """
                WITH PhieuCho AS (
                    SELECT TOP (1) * FROM dbo.PhieuTiepNhan WITH (UPDLOCK, ROWLOCK)
                    WHERE TrangThaiPhanCongKT = 'HANG_CHO' AND TrangThaiHoSo = 'CHO_KIEM_TRA'
                    ORDER BY ThoiGianNhan, MaPhieu
                )
                UPDATE PhieuCho
                SET MaNhanVienKiemTra = ?, TrangThaiPhanCongKT = 'DA_PHAN_CONG',
                    ThoiDiemDuKienKT = SYSDATETIME()
                OUTPUT inserted.MaPhieu
                """;
        String ma = null;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maNhanVien);
            try (ResultSet kq = lenh.executeQuery()) {
                if (kq.next()) {
                    ma = kq.getString(1);
                }
            }
        }
        if (ma != null) {
            new ThongBaoDAO().taoThongBao(ketNoi, maNhanVien,
                    "Phiếu kiểm tra mới " + ma, "Phiếu từ hàng chờ đã được phân công cho bạn.", "KIEM_TRA", ma);
        }
    }

    // Truyền tham số Unicode để lưu nội dung tiếng Việt.
    private int thucThi(Connection ketNoi, String sql, Object... thamSo) throws SQLException {
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            for (int i = 0; i < thamSo.length; i++) {
                Object giaTri = thamSo[i];
                if (giaTri instanceof String chuoi) {
                    lenh.setNString(i + 1, chuoi);
                } else {
                    lenh.setObject(i + 1, giaTri);
                }
            }
            return lenh.executeUpdate();
        }
    }
}
