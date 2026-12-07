package dao;

import connectDB.ConnectDB;
import entity.ChiTietSuaChua;
import entity.HangMucDuocPhanCong;
import entity.HangMucDuocPhanCong.Nhom;
import entity.KyNang;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import session.SessionNguoiDung;

// Truy vấn danh sách hạng mục mở trong phạm vi của thợ đang đăng nhập.
public class ViecCuaToiDAO {

    private static final String SQL_NGUON = """
            WITH Viec AS (
                SELECT ct.MaChiTietSC, ct.TenHangMuc, ct.TrangThaiSua, ct.TrangThaiPhanCong,
                       ct.ThoiDiemDuKienBatDau, ct.ThoiDiemDuKienXong, ct.LyDoChuaDat, ct.SoLanSuaLai,
                       ct.MaPhieuSC, p.MaPhieu, s.ThoiDiemPhatHanh,
                       x.MaXe, x.BienSo, x.HangXe, x.Model, k.MaKyNang, k.TenKyNang,
                       CASE WHEN ct.TrangThaiSua = 'CAN_SUA_LAI' THEN 'SUA_LAI'
                            WHEN ct.TrangThaiSua = 'DANG_SUA' THEN 'DANG_SUA'
                            WHEN ct.TrangThaiPhanCong = 'HANG_CHO' THEN 'DANG_CHO'
                            ELSE 'VIEC_MOI' END AS Nhom,
                       CASE WHEN EXISTS (
                           SELECT 1 FROM dbo.ThongBao t
                           WHERE t.NguoiNhan = ct.MaThoThucHien AND t.MaLienKet = ct.MaChiTietSC
                             AND t.Loai IN ('SUA_CHUA', 'NGHIEM_THU', 'HANG_CHO') AND t.DaDoc = 0
                       ) THEN 1 ELSE 0 END AS ChuaDoc
                FROM dbo.ChiTietSuaChua ct
                JOIN dbo.PhieuSuaChua s ON s.MaPhieuSC = ct.MaPhieuSC
                JOIN dbo.BaoGia b ON b.MaBaoGia = s.MaBaoGia
                JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = s.MaPhieuTiepNhan
                JOIN dbo.Xe x ON x.MaXe = p.MaXe
                LEFT JOIN dbo.KyNang k ON k.MaKyNang = ct.MaKyNangYeuCau
                WHERE ct.MaThoThucHien = ? AND p.TrangThaiHoSo = 'DANG_SUA_CHUA'
                  AND b.TrangThai IN ('DA_DUYET_TOAN_PHAN', 'DA_DUYET_MOT_PHAN')
                  AND s.TrangThai IN ('CHO_SUA', 'DANG_SUA', 'CAN_SUA_LAI')
                  AND ct.TrangThaiSua IN ('CHO_SUA', 'DANG_SUA', 'CAN_SUA_LAI')
            )
            """;
    private static final String SQL_TIM = """
            (NULLIF(?, N'') IS NULL OR CHARINDEX(?, BienSo) > 0
             OR CHARINDEX(?, MaPhieu) > 0 OR CHARINDEX(?, MaPhieuSC) > 0
             OR CHARINDEX(?, MaChiTietSC) > 0)
            """;

    // Kết quả lấy theo trang và số lượng ở mỗi bộ lọc.
    public record TrangCongViec(List<HangMucDuocPhanCong> danhSach, Map<Nhom, Integer> soLuong, int trang) {
        // Tổng công việc đang mở được tính từ số lượng của bốn nhóm.
        public int dem(Nhom nhom) {
            return demViecTheoNhom(soLuong, nhom);
        }
    }

    // Đếm các nhóm theo từ khóa và đọc đúng mười hạng mục của trang được chọn.
    public TrangCongViec taiTrang(Nhom nhom, String tuKhoa, int trangYeuCau, int soDong) throws SQLException {
        String maTho = layMaTho();
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            Map<Nhom, Integer> soLuong = demTheoNhom(ketNoi, maTho, tuKhoa);
            int tong = demViecTheoNhom(soLuong, nhom);
            int trangCuoi = Math.max(1, (int) Math.ceil((double) tong / soDong));
            int trang = Math.max(1, Math.min(trangYeuCau, trangCuoi));
            List<HangMucDuocPhanCong> danhSach = docTrang(ketNoi, maTho, tuKhoa, nhom, trang, soDong);
            return new TrangCongViec(danhSach, soLuong, trang);
        }
    }

    // Tính số lượng đang mở từ các nhóm, không lưu trùng tổng.
    private static int demViecTheoNhom(Map<Nhom, Integer> soLuong, Nhom nhom) {
        if (nhom != Nhom.TAT_CA) {
            return soLuong.getOrDefault(nhom, 0);
        }
        int tong = 0;
        for (int soViec : soLuong.values()) {
            tong += soViec;
        }
        return tong;
    }

    // Dùng cùng nguồn dữ liệu với bảng để số đếm phản ánh đúng kết quả tìm kiếm.
    private Map<Nhom, Integer> demTheoNhom(Connection ketNoi, String maTho, String tuKhoa) throws SQLException {
        String sql = SQL_NGUON + "SELECT Nhom, COUNT(*) AS SoViec FROM Viec WHERE " + SQL_TIM + " GROUP BY Nhom";
        Map<Nhom, Integer> soLuong = new EnumMap<>(Nhom.class);
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            ganDieuKienTim(lenh, maTho, tuKhoa);
            try (ResultSet dong = lenh.executeQuery()) {
                while (dong.next()) {
                    soLuong.put(Nhom.valueOf(dong.getString("Nhom")), dong.getInt("SoViec"));
                }
            }
        }
        return soLuong;
    }

    // Xếp việc sửa lại, việc mới, việc đang sửa rồi đến hàng chờ.
    private List<HangMucDuocPhanCong> docTrang(Connection ketNoi, String maTho, String tuKhoa,
            Nhom nhom, int trang, int soDong) throws SQLException {
        String sql = SQL_NGUON + "SELECT * FROM Viec WHERE " + SQL_TIM + """
                AND (? = 'TAT_CA' OR Nhom = ?)
                ORDER BY CASE Nhom WHEN 'SUA_LAI' THEN 1 WHEN 'VIEC_MOI' THEN 2
                                   WHEN 'DANG_SUA' THEN 3 ELSE 4 END,
                         ChuaDoc DESC, COALESCE(ThoiDiemDuKienBatDau, ThoiDiemPhatHanh), MaChiTietSC
                OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
                """;
        List<HangMucDuocPhanCong> danhSach = new ArrayList<>();
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            ganDieuKienTim(lenh, maTho, tuKhoa);
            lenh.setString(7, nhom.name());
            lenh.setString(8, nhom.name());
            lenh.setInt(9, (trang - 1) * soDong);
            lenh.setInt(10, soDong);
            try (ResultSet dong = lenh.executeQuery()) {
                while (dong.next()) {
                    danhSach.add(docHangMuc(dong));
                }
            }
        }
        return danhSach;
    }

    // Đọc phiếu, xe và kỹ năng bằng các thực thể nhóm đã có.
    private HangMucDuocPhanCong docHangMuc(ResultSet dong) throws SQLException {
        Xe xe = new Xe(dong.getString("MaXe"), null, dong.getString("BienSo"),
                dong.getNString("HangXe"), dong.getNString("Model"));
        PhieuTiepNhan tiepNhan = new PhieuTiepNhan(dong.getString("MaPhieu"), null, xe, "",
                null, null, null, false, false, false);
        PhieuSuaChua phieu = new PhieuSuaChua();
        phieu.setMaPhieuSC(dong.getString("MaPhieuSC"));
        phieu.setPhieuTiepNhan(tiepNhan);

        ChiTietSuaChua chiTiet = new ChiTietSuaChua();
        chiTiet.setMaChiTietSC(dong.getString("MaChiTietSC"));
        chiTiet.setPhieuSuaChua(phieu);
        chiTiet.setTenHangMuc(dong.getNString("TenHangMuc"));
        String maKyNang = dong.getString("MaKyNang");
        if (maKyNang != null) {
            chiTiet.setKyNangYeuCau(new KyNang(maKyNang, dong.getNString("TenKyNang"), ""));
        }
        chiTiet.setTrangThaiSua(dong.getString("TrangThaiSua"));
        chiTiet.setTrangThaiPhanCong(dong.getString("TrangThaiPhanCong"));
        chiTiet.setLyDoChuaDat(dong.getNString("LyDoChuaDat"));
        chiTiet.setSoLanSuaLai(dong.getInt("SoLanSuaLai"));
        chiTiet.setThoiDiemDuKienBatDau(docThoiDiem(dong, "ThoiDiemDuKienBatDau"));
        chiTiet.setThoiDiemDuKienXong(docThoiDiem(dong, "ThoiDiemDuKienXong"));
        return new HangMucDuocPhanCong(chiTiet, Nhom.valueOf(dong.getString("Nhom")), dong.getBoolean("ChuaDoc"));
    }

    // Chỉ bắt đầu công việc đã giao, còn chờ sửa và thuộc thợ đang đăng nhập.
    public void batDauSua(String maChiTiet) throws SQLException {
        String maTho = layMaTho();
        String sql = """
                UPDATE ct SET TrangThaiSua = 'DANG_SUA'
                FROM dbo.ChiTietSuaChua ct
                JOIN dbo.PhieuSuaChua s ON s.MaPhieuSC = ct.MaPhieuSC
                JOIN dbo.BaoGia b ON b.MaBaoGia = s.MaBaoGia
                JOIN dbo.PhieuTiepNhan p ON p.MaPhieu = s.MaPhieuTiepNhan
                WHERE ct.MaChiTietSC = ? AND ct.MaThoThucHien = ? AND ct.TrangThaiPhanCong = 'DA_GIAO'
                  AND ct.TrangThaiSua = 'CHO_SUA' AND p.TrangThaiHoSo = 'DANG_SUA_CHUA'
                  AND b.TrangThai IN ('DA_DUYET_TOAN_PHAN', 'DA_DUYET_MOT_PHAN')
                  AND s.TrangThai IN ('CHO_SUA', 'DANG_SUA', 'CAN_SUA_LAI')
                  AND NOT EXISTS (
                      SELECT 1 FROM dbo.ChiTietSuaChua dangSua
                      WHERE dangSua.MaThoThucHien = ct.MaThoThucHien AND dangSua.TrangThaiSua = 'DANG_SUA'
                  )
                """;
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiGiaoDich()) {
            ketNoi.setAutoCommit(false);
            try {
                khoaNhanVien(ketNoi, maTho);
                try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
                    lenh.setString(1, maChiTiet);
                    lenh.setString(2, maTho);
                    if (lenh.executeUpdate() != 1) {
                        throw new SQLException("Hạng mục không còn sẵn sàng hoặc bạn đang thực hiện hạng mục khác.");
                    }
                }
                capNhatPhieuDangSua(ketNoi, maChiTiet);
                new XuatVatTuDAO().capTheoPhieu(ketNoi, maChiTiet, maTho);
                danhDauDaDoc(ketNoi, maTho, maChiTiet);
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

    // Tuần tự hóa hai lần bắt đầu việc cùng lúc của một thợ.
    private void khoaNhanVien(Connection ketNoi, String maTho) throws SQLException {
        String sql = "SELECT MaNhanVien FROM dbo.NhanVien WITH (UPDLOCK, HOLDLOCK) WHERE MaNhanVien = ?";
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maTho);
            try (ResultSet dong = lenh.executeQuery()) {
                if (!dong.next()) {
                    throw new SQLException("Không tìm thấy nhân viên sửa chữa.");
                }
            }
        }
    }

    // Chuyển phiếu đang chờ sửa sang đang sửa trong cùng giao dịch.
    private void capNhatPhieuDangSua(Connection ketNoi, String maChiTiet) throws SQLException {
        String sql = """
                UPDATE dbo.PhieuSuaChua SET TrangThai = 'DANG_SUA'
                WHERE TrangThai = 'CHO_SUA'
                  AND MaPhieuSC = (SELECT MaPhieuSC FROM dbo.ChiTietSuaChua WHERE MaChiTietSC = ?)
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maChiTiet);
            lenh.executeUpdate();
        }
    }

    // Bỏ chấm đỏ của thông báo phân công sau khi thợ bắt đầu.
    private void danhDauDaDoc(Connection ketNoi, String maTho, String maChiTiet) throws SQLException {
        String sql = """
                UPDATE dbo.ThongBao SET DaDoc = 1
                WHERE NguoiNhan = ? AND MaLienKet = ? AND Loai IN ('SUA_CHUA', 'HANG_CHO') AND DaDoc = 0
                """;
        try (PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maTho);
            lenh.setString(2, maChiTiet);
            lenh.executeUpdate();
        }
    }

    // Chuẩn hóa và gắn tham số thay vì nối nội dung người dùng vào SQL.
    private void ganDieuKienTim(PreparedStatement lenh, String maTho, String tuKhoa) throws SQLException {
        lenh.setString(1, maTho);
        String tuKhoaSach = tuKhoa == null ? "" : tuKhoa.trim();
        for (int viTri = 2; viTri <= 6; viTri++) {
            lenh.setNString(viTri, tuKhoaSach);
        }
    }

    // Đọc thời điểm có thể để trống trong dữ liệu hàng chờ.
    private LocalDateTime docThoiDiem(ResultSet dong, String cot) throws SQLException {
        Timestamp thoiDiem = dong.getTimestamp(cot);
        return thoiDiem == null ? null : thoiDiem.toLocalDateTime();
    }

    // Ràng buộc quyền tại DAO để mọi lối gọi đều dùng đúng mã nhân viên.
    private String layMaTho() throws SQLException {
        if (!SessionNguoiDung.daDangNhap() || !"NHAN_VIEN_SUA_CHUA".equals(SessionNguoiDung.getVaiTro())) {
            throw new SQLException("Chỉ Nhân viên sửa chữa được mở danh sách này.");
        }
        return SessionNguoiDung.getMaNhanVien();
    }
}
