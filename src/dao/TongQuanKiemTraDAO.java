package dao;

import connectDB.ConnectDB;
import entity.TongQuanKiemTra;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Đọc hồ sơ được giao, kết quả trong ngày và ca làm của nhân viên kiểm tra.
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
                (SELECT COUNT(*) FROM HoSo WHERE TrangThaiHoSo IN ('CHO_KIEM_TRA', 'DANG_KIEM_TRA')
                    AND ThoiDiemDuKienKT < HienTai) AS TreHan,
                (SELECT COUNT(*) FROM HoSo WHERE TrangThaiHoSo = 'CHO_DUYET_GIA') AS ChoChotGia,
                (SELECT COUNT(*) FROM HoSo WHERE TrangThaiHoSo = 'CHO_NGHIEM_THU') AS ChoNghiemThu,
                (SELECT COUNT(*) FROM dbo.BaoCaoKiemTra WHERE NguoiKiemTra = ? AND TrangThai = 'HOAN_TAT'
                    AND ThoiDiemHoanTat >= HomNay AND ThoiDiemHoanTat <= HienTai) AS DaKiemTra,
                (SELECT COUNT(DISTINCT MaPhieuTiepNhan) FROM dbo.BaoGia AS bg JOIN HoSo AS hs
                    ON hs.MaPhieu = bg.MaPhieuTiepNhan
                    WHERE bg.TrangThai IN ('DA_DUYET_TOAN_PHAN', 'DA_DUYET_MOT_PHAN')
                    AND ThoiDiemChot >= HomNay AND ThoiDiemChot <= HienTai) AS DaDuyetGia,
                (SELECT COUNT(DISTINCT MaPhieuTiepNhan) FROM dbo.PhieuSuaChua AS sc JOIN HoSo AS hs
                    ON hs.MaPhieu = sc.MaPhieuTiepNhan
                    WHERE sc.TrangThai IN ('DA_NGHIEM_THU', 'DA_THANH_TOAN', 'DA_BAN_GIAO')
                    AND ThoiDiemHoanTat >= HomNay AND ThoiDiemHoanTat <= HienTai) AS DaNghiemThu,
                (SELECT TOP 1 LEFT(CONVERT(char(8), GioBatDau, 108), 5) + N' – ' + LEFT(CONVERT(char(8), GioKetThuc, 108), 5)
                    FROM dbo.CaLam WHERE MaNhanVien = ? AND NgayLam = HomNay AND TrangThai <> 'NGHI_PHEP'
                    ORDER BY CASE WHEN CAST(HienTai AS time) >= GioBatDau
                        AND CAST(HienTai AS time) < GioKetThuc THEN 0 ELSE 1 END, GioBatDau, MaCaLam) AS CaLam
            FROM MocGio
            """;

    // Đóng tài nguyên truy vấn sau khi đọc xong, giữ kết nối chung cho ứng dụng.
    public TongQuanKiemTra layTongQuan(String maNhanVien) throws SQLException {
        Connection ketNoi = ConnectDB.getInstance().getConnection();
        int soChoKiemTra;
        int soTreHan;
        int soChoChotGia;
        int soChoNghiemThu;
        int soDaKiemTra;
        int soDaDuyetGia;
        int soDaNghiemThu;
        String caLam;
        try (PreparedStatement lenh = ketNoi.prepareStatement(SQL_TONG_QUAN)) {
            lenh.setString(1, maNhanVien);
            lenh.setString(2, maNhanVien);
            lenh.setString(3, maNhanVien);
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
                caLam = ketQua.getString("CaLam");
            }
        }
        return new TongQuanKiemTra(soChoKiemTra, soTreHan, soChoChotGia, soChoNghiemThu,
                soDaKiemTra, soDaDuyetGia, soDaNghiemThu, caLam, thongBaoDAO.demChuaDoc(maNhanVien),
                thongBaoDAO.layDanhSachChuaDoc(maNhanVien));
    }
}
