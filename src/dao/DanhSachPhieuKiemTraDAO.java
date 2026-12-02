package dao;

import connectDB.ConnectDB;
import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Truy vấn số lượng theo tab, tải từng trang và đánh dấu phiếu đã xem.
public class DanhSachPhieuKiemTraDAO {
    public static final int SO_DONG_MOI_TRANG = 10;

    // Các điều kiện được dùng chung giữa phép đếm và danh sách.
    private static final String SQL_NGUON = """
            WITH Phieu AS (
                SELECT p.MaPhieu, p.MaPhieuGoc, p.LoaiTiepNhan, p.YeuCauKhachHang,
                    p.ThoiGianNhan, p.ThoiDiemDuKienKT, x.MaXe, x.BienSo, x.HangXe, x.Model,
                    k.MaKH, k.HoTen, k.SoDienThoai,
                    CASE WHEN p.TrangThaiPhanCongKT = 'DA_KIEM_TRA' OR b.TrangThai = 'HOAN_TAT'
                         THEN 1 ELSE 0 END AS DaKiemTra,
                    CASE WHEN p.TrangThaiHoSo IN ('CHO_KIEM_TRA', 'DANG_KIEM_TRA')
                              AND p.TrangThaiPhanCongKT <> 'DA_KIEM_TRA'
                              AND (b.TrangThai IS NULL OR b.TrangThai <> 'HOAN_TAT')
                              AND p.ThoiDiemDuKienKT < SYSDATETIME() THEN 1 ELSE 0 END AS TreHan,
                    CASE WHEN b.TrangThai = 'DANG_KIEM_TRA' AND p.TrangThaiPhanCongKT <> 'DA_KIEM_TRA' THEN 1 ELSE 0 END AS ChuaKiemTraDu,
                    CASE WHEN EXISTS (SELECT 1 FROM dbo.ThongBao t WHERE t.NguoiNhan = p.MaNhanVienKiemTra
                              AND t.MaLienKet = p.MaPhieu AND t.Loai = 'KIEM_TRA' AND t.DaDoc = 0)
                         THEN 1 ELSE 0 END AS PhieuMoi
                FROM dbo.PhieuTiepNhan p
                JOIN dbo.Xe x ON x.MaXe = p.MaXe
                JOIN dbo.KhachHang k ON k.MaKH = p.MaKH
                LEFT JOIN dbo.BaoCaoKiemTra b ON b.MaPhieuTiepNhan = p.MaPhieu
                WHERE p.MaNhanVienKiemTra = ? AND p.TrangThaiHoSo <> 'DA_HUY'
                    AND (NULLIF(?, '') IS NULL OR CHARINDEX(?, p.MaPhieu) > 0 OR CHARINDEX(?, x.BienSo) > 0
                         OR CHARINDEX(?, k.SoDienThoai) > 0)
            ), PhanLoai AS (
                SELECT *, CASE WHEN DaKiemTra = 0 AND ChuaKiemTraDu = 0 THEN 1 ELSE 0 END AS ChoKiemTra
                FROM Phieu
            )
            """;

    // Tên cột cố định tương ứng bốn tab trên màn hình.
    public enum BoLoc {
        CHO_KIEM_TRA("ChoKiemTra"), TRE_HAN("TreHan"),
        CHUA_KIEM_TRA_DU("ChuaKiemTraDu"), DA_KIEM_TRA("DaKiemTra");

        private final String cot;
        BoLoc(String cot) {
            this.cot = cot;
        }
    }

    // Kết quả của một lần tải, gồm số lượng theo tab và các phiếu trong trang hiện tại.
    public static class TrangPhieu {
        private final int[] soLuong;
        private final int trang;
        private final List<PhieuTiepNhan> danhSach;

        public TrangPhieu(int[] soLuong, int trang, List<PhieuTiepNhan> danhSach) {
            this.soLuong = soLuong;
            this.trang = trang;
            this.danhSach = danhSach;
        }

        public int getSoLuong(BoLoc boLoc) {
            return soLuong[boLoc.ordinal()];
        }
        public int getTrang() {
            return trang;
        }
        public List<PhieuTiepNhan> getDanhSach() {
            return danhSach;
        }
    }

    // Lấy tối đa 10 phiếu từ SQL Server, ưu tiên phiếu trễ rồi đến phiếu mới.
    public TrangPhieu layTrang(String maNhanVien, String tuKhoa, BoLoc boLoc, int trang) throws SQLException {
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int[] soLuong = new int[BoLoc.values().length];
            String sqlDem = SQL_NGUON + "SELECT SUM(ChoKiemTra), SUM(TreHan), "
                    + "SUM(ChuaKiemTraDu), SUM(DaKiemTra) FROM PhanLoai";
            try (PreparedStatement lenh = ketNoi.prepareStatement(sqlDem)) {
                ganThamSoTimKiem(lenh, maNhanVien, tuKhoa);
                try (ResultSet kq = lenh.executeQuery()) {
                    if (kq.next()) {
                        for (int i = 0; i < soLuong.length; i++) {
                            soLuong[i] = kq.getInt(i + 1);
                        }
                    }
                }
            }

            int tongTrang = Math.max(1, (soLuong[boLoc.ordinal()] + SO_DONG_MOI_TRANG - 1) / SO_DONG_MOI_TRANG);
            int trangHienTai = Math.max(1, Math.min(trang, tongTrang));
            String sqlTrang = SQL_NGUON + "SELECT * FROM PhanLoai WHERE " + boLoc.cot + " = 1 "
                    + "ORDER BY TreHan DESC, PhieuMoi DESC, ThoiGianNhan ASC, MaPhieu "
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            List<PhieuTiepNhan> danhSach = new ArrayList<>();
            try (PreparedStatement lenh = ketNoi.prepareStatement(sqlTrang)) {
                ganThamSoTimKiem(lenh, maNhanVien, tuKhoa);
                lenh.setInt(6, (trangHienTai - 1) * SO_DONG_MOI_TRANG);
                lenh.setInt(7, SO_DONG_MOI_TRANG);
                try (ResultSet kq = lenh.executeQuery()) {
                    while (kq.next()) {
                        danhSach.add(docPhieu(kq));
                    }
                }
            }
            return new TrangPhieu(soLuong, trangHienTai, danhSach);
        }
    }

    // Dùng tham số JDBC để tìm mã phiếu, biển số hoặc số điện thoại.
    private void ganThamSoTimKiem(PreparedStatement lenh, String maNhanVien, String tuKhoa) throws SQLException {
        lenh.setString(1, maNhanVien);
        for (int i = 2; i <= 5; i++) {
            lenh.setNString(i, tuKhoa);
        }
    }

    // Ghép các bảng vào các entity tương ứng.
    private PhieuTiepNhan docPhieu(ResultSet kq) throws SQLException {
        KhachHang khach = new KhachHang(kq.getString("MaKH"), kq.getString("HoTen"), kq.getString("SoDienThoai"));
        Xe xe = new Xe(kq.getString("MaXe"), khach, kq.getString("BienSo"), kq.getString("HangXe"), kq.getString("Model"));
        String maPhieuGoc = kq.getString("MaPhieuGoc");
        PhieuTiepNhan phieuGoc = maPhieuGoc == null ? null : new PhieuTiepNhan(
                maPhieuGoc, khach, xe, "", null, null, null, false, true, false);
        return new PhieuTiepNhan(kq.getString("MaPhieu"), khach, xe, kq.getString("YeuCauKhachHang"),
                docThoiDiem(kq, "ThoiGianNhan"), docThoiDiem(kq, "ThoiDiemDuKienKT"),
                phieuGoc, "QUAY_LAI".equals(kq.getString("LoaiTiepNhan")),
                kq.getBoolean("DaKiemTra"), kq.getBoolean("PhieuMoi"));
    }

    // Đọc giờ hẹn, một phiếu chưa lên lịch có thể chưa có giá trị này.
    private LocalDateTime docThoiDiem(ResultSet kq, String cot) throws SQLException {
        Timestamp thoiDiem = kq.getTimestamp(cot);
        return thoiDiem == null ? null : thoiDiem.toLocalDateTime();
    }

    // Chỉ đánh dấu thông báo kiểm tra của đúng người nhận và đúng mã phiếu.
    public void danhDauDaXem(String maNhanVien, String maPhieu) throws SQLException {
        String sql = """
                UPDATE dbo.ThongBao SET DaDoc = 1
                WHERE NguoiNhan = ? AND MaLienKet = ? AND Loai = 'KIEM_TRA' AND DaDoc = 0
                """;
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiGiaoDich();
             PreparedStatement lenh = ketNoi.prepareStatement(sql)) {
            lenh.setString(1, maNhanVien);
            lenh.setString(2, maPhieu);
            lenh.executeUpdate();
        }
    }
}
