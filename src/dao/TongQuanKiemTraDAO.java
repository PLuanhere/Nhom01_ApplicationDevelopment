package dao;

import connectDB.ConnectDB;
import entity.TongQuanKiemTra;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Đọc hồ sơ được giao, kết quả trong ngày của nhân viên kiểm tra.
public class TongQuanKiemTraDAO {

    private final ThongBaoDAO thongBaoDAO = new ThongBaoDAO();

    // Đếm theo mã phiếu để các phiên bản báo giá hoặc lệnh sửa không làm tăng số xe.
    private static final String SQL_TONG_QUAN = """
            WITH HoSo AS (
                SELECT MaPhieu, TrangThaiHoSo, ThoiDiemDuKienKT
                FROM dbo.PhieuTiepNhan WHERE MaNhanVienKiemTra = ?
            ), MocGio AS (
                SELECT SYSDATETIME() AS HienTai, CAST(GETDATE() AS date) AS HomNay
            )
            SELECT
                (SELECT COUNT(*) FROM HoSo WHERE TrangThaiHoSo = 'CHO_KIEM_TRA') AS ChoKiemTra,
                (SELECT COUNT(*) FROM HoSo hs
                    WHERE hs.TrangThaiHoSo IN ('CHO_KIEM_TRA', 'DANG_KIEM_TRA')
                      AND hs.ThoiDiemDuKienKT < HienTai
                      AND NOT EXISTS (
                          SELECT 1 FROM dbo.BaoCaoKiemTra bc
                          WHERE bc.MaPhieuTiepNhan = hs.MaPhieu AND bc.TrangThai = 'HOAN_TAT'
                      )) AS TreHan,
                (SELECT COUNT(*) FROM HoSo WHERE TrangThaiHoSo = 'CHO_DUYET_GIA') AS ChoChotGia,
                (SELECT COUNT(*) FROM HoSo hs
                    WHERE hs.TrangThaiHoSo = 'CHO_NGHIEM_THU'
                       OR (hs.TrangThaiHoSo = 'DANG_SUA_CHUA' AND EXISTS (
                           SELECT 1 FROM dbo.PhieuSuaChua sc
                           JOIN dbo.ChiTietSuaChua ct ON ct.MaPhieuSC = sc.MaPhieuSC
                           WHERE sc.MaPhieuTiepNhan = hs.MaPhieu
                             AND ct.TrangThaiSua = 'HOAN_THANH'
                             AND ct.KetQuaNghiemThu = 'CHUA_NGHIEM_THU'
                             AND ct.SoLanSuaLai > 0
                       ))) AS ChoNghiemThu,
                (SELECT COUNT(*) FROM dbo.BaoCaoKiemTra WHERE NguoiKiemTra = ? AND TrangThai = 'HOAN_TAT'
                    AND ThoiDiemHoanTat >= HomNay AND ThoiDiemHoanTat <= HienTai) AS DaKiemTra,
                (SELECT COUNT(DISTINCT MaPhieuTiepNhan) FROM dbo.BaoGia AS bg JOIN HoSo AS hs
                    ON hs.MaPhieu = bg.MaPhieuTiepNhan
                    WHERE bg.TrangThai IN ('DA_DUYET_TOAN_PHAN', 'DA_DUYET_MOT_PHAN')
                    AND ThoiDiemChot >= HomNay AND ThoiDiemChot <= HienTai) AS DaDuyetGia,
                (SELECT COUNT(DISTINCT MaPhieuTiepNhan) FROM dbo.PhieuSuaChua AS sc JOIN HoSo AS hs
                    ON hs.MaPhieu = sc.MaPhieuTiepNhan
                    WHERE sc.TrangThai IN ('DA_NGHIEM_THU', 'DA_THANH_TOAN', 'DA_BAN_GIAO')
                    AND ThoiDiemHoanTat >= HomNay AND ThoiDiemHoanTat <= HienTai) AS DaNghiemThu
            FROM MocGio
            """;

    // Đọc số liệu trên kết nối ngắn hạn và đóng kết nối sau khi truy vấn.
    public TongQuanKiemTra layTongQuan(String maNhanVien, boolean xemTatCaThongBao) throws SQLException {
        int soChoKiemTra;
        int soTreHan;
        int soChoChotGia;
        int soChoNghiemThu;
        int soDaKiemTra;
        int soDaDuyetGia;
        int soDaNghiemThu;
        try (Connection ketNoi = ConnectDB.getInstance().moKetNoiDocNganHan();
                PreparedStatement lenh = ketNoi.prepareStatement(SQL_TONG_QUAN)) {
            lenh.setString(1, maNhanVien);
            lenh.setString(2, maNhanVien);
            try (ResultSet ketQua = lenh.executeQuery()) {
                if (!ketQua.next()) {
                    throw new SQLException("Không đọc được dữ liệu tổng quan kiểm tra.");
                }
                soChoKiemTra = ketQua.getInt("ChoKiemTra");
                soTreHan = ketQua.getInt("TreHan");
                soChoChotGia = ketQua.getInt("ChoChotGia");
                soChoNghiemThu = ketQua.getInt("ChoNghiemThu");
                soDaKiemTra = ketQua.getInt("DaKiemTra");
                soDaDuyetGia = ketQua.getInt("DaDuyetGia");
                soDaNghiemThu = ketQua.getInt("DaNghiemThu");
            }
        }
        return new TongQuanKiemTra(soChoKiemTra, soTreHan, soChoChotGia, soChoNghiemThu,
                soDaKiemTra, soDaDuyetGia, soDaNghiemThu, thongBaoDAO.demChuaDoc(maNhanVien),
                thongBaoDAO.layDanhSachChuaDoc(maNhanVien, xemTatCaThongBao));
    }
}
