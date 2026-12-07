package dao;

import connectDB.ConnectDB;
import entity.HoSoLeTan;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tổng hợp số liệu thật tại quầy; ngày tính theo thời gian máy garage. */
public class TrangChuLeTanDAO {
    public Map<String, Integer> laySoLieu() throws SQLException {
        KhachHangDAO.kiemTraQuyen();
        Map<String, Integer> kq = new LinkedHashMap<>();
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM dbo.PhieuTiepNhan WHERE ThoiGianNhan>=? AND ThoiGianNhan<?) AS MoiHomNay,"
                + "(SELECT COUNT(*) FROM dbo.PhieuTiepNhan WHERE TrangThaiPhanCongKT='HANG_CHO' "
                + "AND TrangThaiHoSo='CHO_KIEM_TRA') AS HangCho,"
                + "(SELECT COUNT(*) FROM dbo.PhieuTiepNhan WHERE TrangThaiHoSo='CHO_THANH_TOAN') AS ChoThuGiao,"
                + "(SELECT COUNT(*) FROM dbo.PhieuTiepNhan WHERE LoaiTiepNhan='QUAY_LAI' "
                + "AND TrangThaiHoSo NOT IN ('DA_BAN_GIAO','DA_HUY')) AS QuayLai,"
                + "(SELECT COUNT(*) FROM dbo.BanGiaoXe WHERE ThoiDiemGiao>=? AND ThoiDiemGiao<?) AS GiaoHomNay,"
                + "(SELECT COUNT(*) FROM dbo.PhieuTiepNhan WHERE TrangThaiHoSo NOT IN ('DA_BAN_GIAO','DA_HUY')) AS DangXuLy";
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan(); PreparedStatement ps = c.prepareStatement(sql)) {
            Timestamp dau = Timestamp.valueOf(LocalDate.now().atStartOfDay());
            Timestamp cuoi = Timestamp.valueOf(LocalDate.now().plusDays(1).atStartOfDay());
            ps.setTimestamp(1, dau);
            ps.setTimestamp(2, cuoi);
            ps.setTimestamp(3, dau);
            ps.setTimestamp(4, cuoi);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                for (String ten : new String[] { "MoiHomNay", "HangCho", "ChoThuGiao", "QuayLai", "GiaoHomNay", "DangXuLy" }) {
                    kq.put(ten, rs.getInt(ten));
                }
            }
        }
        HoSoLeTanDAO hoSo = new HoSoLeTanDAO();
        for (String loc : new String[] { "DANG_XU_LY", "CHO_LAP_HD", "TRE_HEN", "CHO_BAN_GIAO" }) {
            kq.put(loc, hoSo.demBoLoc("", loc, ""));
        }
        return kq;
    }

    public List<HoSoLeTan> layGanDay() throws SQLException {
        return new HoSoLeTanDAO().layTrang("", "", "", 1);
    }
}
