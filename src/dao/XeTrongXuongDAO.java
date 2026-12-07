package dao;

import connectDB.ConnectDB;
import entity.ChiTietSuaChua;
import entity.DichVu;
import entity.HoSoXeTrongXuong;
import entity.KhachHang;
import entity.KyNang;
import entity.NhanVien;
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
import java.util.List;
import session.SessionNguoiDung;

/** DAO truy vấn danh sách xe đang trong xưởng, xe trễ hẹn và chi tiết hạng mục (04.2). */
public class XeTrongXuongDAO {

    public static final String LOC_TAT_CA = "TAT_CA";
    public static final String LOC_TRE_HEN = "TRE_HEN";
    public static final String LOC_CHO_THO_VAT_TU = "CHO_THO_VAT_TU";

    /** Gói kết quả thống kê các tab và danh sách xe của một trang. */
    public static class KetQuaTrangXeXuong {
        private final int tongTatCa;
        private final int tongTreHen;
        private final int tongChoThoVatTu;
        private final int tongKhopBoLoc;
        private final int trangHopLe;
        private final List<HoSoXeTrongXuong> danhSach;

        public KetQuaTrangXeXuong(int tongTatCa, int tongTreHen, int tongChoThoVatTu,
                                  int tongKhopBoLoc, int trangHopLe, List<HoSoXeTrongXuong> danhSach) {
            this.tongTatCa = tongTatCa;
            this.tongTreHen = tongTreHen;
            this.tongChoThoVatTu = tongChoThoVatTu;
            this.tongKhopBoLoc = tongKhopBoLoc;
            this.trangHopLe = trangHopLe;
            this.danhSach = danhSach;
        }

        public int getTongTatCa() {
            return tongTatCa;
        }

        public int getTongTreHen() {
            return tongTreHen;
        }

        public int getTongChoThoVatTu() {
            return tongChoThoVatTu;
        }

        public int getTongKhopBoLoc() {
            return tongKhopBoLoc;
        }

        public int getTrangHopLe() {
            return trangHopLe;
        }

        public List<HoSoXeTrongXuong> getDanhSach() {
            return danhSach;
        }
    }

    /** Tải số đếm 3 tab và danh sách xe trong xưởng phân trang trên một kết nối đọc. */
    public KetQuaTrangXeXuong taiTrangXeTrongXuong(String tuKhoa, String cheDoLoc,
                                                   int trangCanTai, int soDongMoiTrang) throws SQLException {
        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tongTatCa = 0;
            int tongTreHen = 0;
            int tongCho = 0;

            String sqlDemTab = "SELECT COUNT(*) AS TongTatCa, "
                    + "ISNULL(SUM(t.LaTreHen), 0) AS TongTreHen, "
                    + "ISNULL(SUM(t.LaChoTho), 0) AS TongCho "
                    + "FROM (SELECT "
                    + " CASE WHEN psc.HanHoanThanh IS NOT NULL "
                    + "  AND psc.HanHoanThanh < SYSDATETIME() THEN 1 ELSE 0 END AS LaTreHen, "
                    + " CASE WHEN ptn.TrangThaiPhanCongKT = 'HANG_CHO' "
                    + "  OR EXISTS (SELECT 1 FROM dbo.ChiTietSuaChua c WHERE c.MaPhieuSC = psc.MaPhieuSC AND c.TrangThaiPhanCong = 'HANG_CHO') "
                    + "  OR EXISTS (SELECT 1 FROM dbo.DeXuatPhatSinh ps WHERE ps.MaPhieuSC = psc.MaPhieuSC AND ps.TrangThai = 'CHO_KHACH_DUYET') "
                    + "  THEN 1 ELSE 0 END AS LaChoTho "
                    + " FROM dbo.PhieuTiepNhan ptn "
                    + " OUTER APPLY (SELECT TOP 1 MaPhieuSC, HanHoanThanh FROM dbo.PhieuSuaChua s "
                    + "  WHERE s.MaPhieuTiepNhan = ptn.MaPhieu ORDER BY s.ThoiDiemPhatHanh DESC) psc "
                    + " WHERE ptn.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY')) t";
            try (PreparedStatement ps = conn.prepareStatement(sqlDemTab);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    tongTatCa = rs.getInt("TongTatCa");
                    tongTreHen = rs.getInt("TongTreHen");
                    tongCho = rs.getInt("TongCho");
                }
            }

            List<Object> thamSo = new ArrayList<>();
            String where = taoMenhDeWhere(tuKhoa, cheDoLoc, thamSo);

            int tongLoc = 0;
            String sqlDemLoc = "SELECT COUNT(*) "
                    + "FROM dbo.PhieuTiepNhan ptn "
                    + "INNER JOIN dbo.KhachHang kh ON kh.MaKH = ptn.MaKH "
                    + "INNER JOIN dbo.Xe xe ON xe.MaXe = ptn.MaXe "
                    + "OUTER APPLY (SELECT TOP 1 MaPhieuSC, HanHoanThanh, TrangThai, ThoiDiemPhatHanh, ThoiDiemHoanTat "
                    + " FROM dbo.PhieuSuaChua s WHERE s.MaPhieuTiepNhan = ptn.MaPhieu ORDER BY s.ThoiDiemPhatHanh DESC) psc "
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

            String sqlDanhSach = taoCauSelectCoBan()
                    + where
                    + " ORDER BY CASE WHEN psc.HanHoanThanh IS NOT NULL "
                    + "  AND psc.HanHoanThanh < SYSDATETIME() THEN 0 ELSE 1 END, "
                    + " COALESCE(psc.HanHoanThanh, DATEADD(YEAR, 10, SYSDATETIME())) ASC, "
                    + " ptn.ThoiGianNhan DESC "
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

            List<HoSoXeTrongXuong> ds = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sqlDanhSach)) {
                ganThamSo(ps, thamSoTrang);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ds.add(docHoSoXeTrongXuong(rs));
                    }
                }
            }
            return new KetQuaTrangXeXuong(tongTatCa, tongTreHen, tongCho, tongLoc, trangHopLe, ds);
        }
    }

    /** Lấy danh sách tối đa N xe đang trễ hẹn giao (dùng cho màn 04.1). */
    public List<HoSoXeTrongXuong> layTopXeTreHen(Connection conn, int gioiHan) throws SQLException {
        String sql = "SELECT TOP (?) "
                + taoDanhSachCotSelect()
                + taoFromVaJoin()
                + " WHERE ptn.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY') "
                + " AND psc.HanHoanThanh IS NOT NULL "
                + " AND psc.HanHoanThanh < SYSDATETIME() "
                + " ORDER BY psc.HanHoanThanh ASC";

        List<HoSoXeTrongXuong> ds = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, gioiHan));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ds.add(docHoSoXeTrongXuong(rs));
                }
            }
        }
        return ds;
    }

    /** Lấy chi tiết từng hạng mục sửa chữa và thợ phụ trách của một phiếu sửa chữa. */
    public List<ChiTietSuaChua> layDanhSachHangMucCuaPhieu(PhieuSuaChua phieuSuaChua) throws SQLException {
        List<ChiTietSuaChua> ds = new ArrayList<>();
        if (phieuSuaChua == null || phieuSuaChua.getMaPhieuSC() == null) {
            return ds;
        }
        String sql = "SELECT ct.MaChiTietSC, ct.MaDichVu, dv.TenDichVu, ct.MaKyNangYeuCau, kn.TenKyNang, "
                + "ct.TenHangMuc, ct.DonGiaCong, ct.ThoiGianDuKienPhut, "
                + "ct.MaThoThucHien, tho.HoTen AS TenTho, ct.TrangThaiPhanCong, "
                + "ct.ThoiDiemDuKienBatDau, ct.ThoiDiemDuKienXong, ct.TrangThaiSua, "
                + "ct.KetQuaNghiemThu, ct.LyDoChuaDat, ct.SoLanSuaLai, ct.LaPhatSinh "
                + "FROM dbo.ChiTietSuaChua ct "
                + "LEFT JOIN dbo.DichVu dv ON dv.MaDichVu = ct.MaDichVu "
                + "LEFT JOIN dbo.KyNang kn ON kn.MaKyNang = ct.MaKyNangYeuCau "
                + "LEFT JOIN dbo.NhanVien tho ON tho.MaNhanVien = ct.MaThoThucHien "
                + "WHERE ct.MaPhieuSC = ? "
                + "ORDER BY CASE WHEN ct.TrangThaiSua = 'CAN_SUA_LAI' THEN 0 "
                + " WHEN ct.TrangThaiPhanCong = 'HANG_CHO' THEN 1 "
                + " WHEN ct.TrangThaiSua = 'DANG_SUA' THEN 2 "
                + " WHEN ct.TrangThaiSua = 'CHO_SUA' THEN 3 ELSE 4 END, ct.MaChiTietSC ASC";

        try (Connection conn = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phieuSuaChua.getMaPhieuSC());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChiTietSuaChua ct = new ChiTietSuaChua();
                    ct.setMaChiTietSC(rs.getString("MaChiTietSC"));
                    ct.setPhieuSuaChua(phieuSuaChua);
                    String maDV = rs.getString("MaDichVu");
                    if (maDV != null && !maDV.isBlank()) {
                        DichVu dv = new DichVu();
                        dv.setMaDichVu(maDV);
                        dv.setTenDichVu(rs.getString("TenDichVu") == null ? maDV : rs.getString("TenDichVu"));
                        ct.setDichVu(dv);
                    }
                    String maKN = rs.getString("MaKyNangYeuCau");
                    if (maKN != null && !maKN.isBlank()) {
                        ct.setKyNangYeuCau(new KyNang(maKN,
                                rs.getString("TenKyNang") == null ? maKN : rs.getString("TenKyNang"), ""));
                    }
                    ct.setTenHangMuc(rs.getString("TenHangMuc"));
                    ct.setDonGiaCong(rs.getLong("DonGiaCong"));
                    ct.setThoiGianDuKienPhut(Math.max(1, rs.getInt("ThoiGianDuKienPhut")));
                    String maTho = rs.getString("MaThoThucHien");
                    if (maTho != null && !maTho.isBlank()) {
                        ct.setThoThucHien(new NhanVien(maTho,
                                rs.getString("TenTho") == null ? maTho : rs.getString("TenTho")));
                    }
                    ct.setTrangThaiPhanCong(rs.getString("TrangThaiPhanCong"));
                    Timestamp tsBD = rs.getTimestamp("ThoiDiemDuKienBatDau");
                    Timestamp tsKT = rs.getTimestamp("ThoiDiemDuKienXong");
                    ct.setThoiDiemDuKienBatDau(tsBD == null ? null : tsBD.toLocalDateTime());
                    ct.setThoiDiemDuKienXong(tsKT == null ? null : tsKT.toLocalDateTime());
                    ct.setTrangThaiSua(rs.getString("TrangThaiSua"));
                    ct.setKetQuaNghiemThu(rs.getString("KetQuaNghiemThu"));
                    ct.setLyDoChuaDat(rs.getString("LyDoChuaDat"));
                    ct.setSoLanSuaLai(rs.getInt("SoLanSuaLai"));
                    ct.setPhatSinh(rs.getBoolean("LaPhatSinh"));
                    ds.add(ct);
                }
            }
        }
        return ds;
    }

    private String taoCauSelectCoBan() {
        return "SELECT " + taoDanhSachCotSelect() + taoFromVaJoin();
    }

    private String taoDanhSachCotSelect() {
        return "ptn.MaPhieu, ptn.YeuCauKhachHang, ptn.ThoiGianNhan, ptn.ThoiDiemDuKienKT, "
                + "ptn.LoaiTiepNhan, ptn.TrangThaiPhanCongKT, ptn.TrangThaiHoSo, "
                + "kh.MaKH, kh.HoTen AS TenKhachHang, kh.SoDienThoai AS SdtKhachHang, "
                + "xe.MaXe, xe.BienSo, xe.HangXe, xe.Model, "
                + "lt.MaNhanVien AS MaLeTan, lt.HoTen AS TenLeTan, "
                + "kt.MaNhanVien AS MaNVKiemTra, kt.HoTen AS TenNVKiemTra, "
                + "psc.MaPhieuSC, psc.HanHoanThanh, psc.TrangThai AS TrangThaiSC, "
                + "psc.ThoiDiemPhatHanh, psc.ThoiDiemHoanTat, "
                + "thoUuTien.MaNhanVien AS MaThoUuTien, thoUuTien.HoTen AS TenThoUuTien, "
                + "(SELECT COUNT(*) FROM dbo.ChiTietSuaChua c WHERE c.MaPhieuSC = psc.MaPhieuSC) AS TongHangMuc, "
                + "(SELECT COUNT(*) FROM dbo.ChiTietSuaChua c WHERE c.MaPhieuSC = psc.MaPhieuSC "
                + " AND c.TrangThaiSua = 'HOAN_THANH') AS SoHangMucXong, "
                + "(SELECT COUNT(*) FROM dbo.ChiTietSuaChua c WHERE c.MaPhieuSC = psc.MaPhieuSC "
                + " AND c.TrangThaiPhanCong = 'HANG_CHO') AS SoHangMucHangCho, "
                + "(SELECT COUNT(*) FROM dbo.ChiTietSuaChua c WHERE c.MaPhieuSC = psc.MaPhieuSC "
                + " AND c.TrangThaiSua = 'CAN_SUA_LAI') AS SoHangMucSuaLai, "
                + "(SELECT COUNT(*) FROM dbo.DeXuatPhatSinh ps WHERE ps.MaPhieuSC = psc.MaPhieuSC "
                + " AND ps.TrangThai = 'CHO_KHACH_DUYET') AS SoPhatSinhChoDuyet, "
                + "(SELECT TOP 1 c.LyDoChuaDat FROM dbo.ChiTietSuaChua c "
                + " WHERE c.MaPhieuSC = psc.MaPhieuSC AND c.TrangThaiSua = 'CAN_SUA_LAI' "
                + " ORDER BY c.SoLanSuaLai DESC, c.MaChiTietSC ASC) AS LyDoSuaLaiDauTien, "
                + "(SELECT TOP 1 ps.MoTaHuHong FROM dbo.DeXuatPhatSinh ps "
                + " WHERE ps.MaPhieuSC = psc.MaPhieuSC AND ps.TrangThai = 'CHO_KHACH_DUYET' "
                + " ORDER BY ps.ThoiDiemBao DESC) AS MoTaPhatSinhDauTien, "
                + "CASE WHEN EXISTS (SELECT 1 FROM dbo.PheDuyetNgoaiLe pd "
                + " WHERE pd.MaPhieuTiepNhan = ptn.MaPhieu AND pd.TrangThai = 'DA_DUYET' "
                + " AND pd.LoaiNgoaiLe = 'BAO_HANH_MIEN_THU') THEN 1 ELSE 0 END AS DaDuyetMienThu ";
    }

    private String taoFromVaJoin() {
        return "FROM dbo.PhieuTiepNhan ptn "
                + "INNER JOIN dbo.KhachHang kh ON kh.MaKH = ptn.MaKH "
                + "INNER JOIN dbo.Xe xe ON xe.MaXe = ptn.MaXe "
                + "LEFT JOIN dbo.NhanVien lt ON lt.MaNhanVien = ptn.NguoiTiepNhan "
                + "LEFT JOIN dbo.NhanVien kt ON kt.MaNhanVien = ptn.MaNhanVienKiemTra "
                + "OUTER APPLY (SELECT TOP 1 MaPhieuSC, HanHoanThanh, TrangThai, ThoiDiemPhatHanh, ThoiDiemHoanTat "
                + " FROM dbo.PhieuSuaChua s WHERE s.MaPhieuTiepNhan = ptn.MaPhieu ORDER BY s.ThoiDiemPhatHanh DESC) psc "
                + "OUTER APPLY (SELECT TOP 1 nv.MaNhanVien, nv.HoTen "
                + " FROM dbo.ChiTietSuaChua c "
                + " INNER JOIN dbo.NhanVien nv ON nv.MaNhanVien = c.MaThoThucHien "
                + " WHERE c.MaPhieuSC = psc.MaPhieuSC "
                + " ORDER BY CASE WHEN c.TrangThaiSua = 'CAN_SUA_LAI' THEN 0 "
                + "  WHEN c.TrangThaiSua = 'DANG_SUA' THEN 1 "
                + "  WHEN c.TrangThaiPhanCong = 'HANG_CHO' THEN 2 ELSE 3 END, c.MaChiTietSC ASC) thoUuTien ";
    }

    private String taoMenhDeWhere(String tuKhoa, String cheDoLoc, List<Object> thamSo) {
        StringBuilder where = new StringBuilder(" WHERE ptn.TrangThaiHoSo NOT IN ('DA_BAN_GIAO', 'DA_HUY') ");
        if (tuKhoa != null && !tuKhoa.trim().isEmpty()) {
            String mau = "%" + tuKhoa.trim() + "%";
            where.append(" AND (ptn.MaPhieu LIKE ? OR ISNULL(psc.MaPhieuSC, '') LIKE ? "
                    + "OR xe.BienSo LIKE ? OR kh.HoTen LIKE ? OR xe.HangXe LIKE ? OR xe.Model LIKE ?) ");
            for (int i = 0; i < 6; i++) {
                thamSo.add(mau);
            }
        }
        if (LOC_TRE_HEN.equals(cheDoLoc)) {
            where.append(" AND psc.HanHoanThanh IS NOT NULL "
                    + " AND psc.HanHoanThanh < SYSDATETIME() ");
        } else if (LOC_CHO_THO_VAT_TU.equals(cheDoLoc)) {
            where.append(" AND (ptn.TrangThaiPhanCongKT = 'HANG_CHO' "
                    + " OR EXISTS (SELECT 1 FROM dbo.ChiTietSuaChua c WHERE c.MaPhieuSC = psc.MaPhieuSC AND c.TrangThaiPhanCong = 'HANG_CHO') "
                    + " OR EXISTS (SELECT 1 FROM dbo.DeXuatPhatSinh ps WHERE ps.MaPhieuSC = psc.MaPhieuSC AND ps.TrangThai = 'CHO_KHACH_DUYET')) ");
        }
        return where.toString();
    }

    private HoSoXeTrongXuong docHoSoXeTrongXuong(ResultSet rs) throws SQLException {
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

        Timestamp tsNhan = rs.getTimestamp("ThoiGianNhan");
        Timestamp tsDuKienKT = rs.getTimestamp("ThoiDiemDuKienKT");
        LocalDateTime thoiGianNhan = tsNhan == null ? null : tsNhan.toLocalDateTime();
        LocalDateTime duKienKT = tsDuKienKT == null ? null : tsDuKienKT.toLocalDateTime();
        String trangThaiKT = rs.getString("TrangThaiPhanCongKT");
        String trangThaiHoSo = rs.getString("TrangThaiHoSo");

        PhieuTiepNhan ptn = new PhieuTiepNhan(
                rs.getString("MaPhieu"),
                kh,
                xe,
                rs.getString("YeuCauKhachHang"),
                thoiGianNhan,
                duKienKT,
                null,
                "QUAY_LAI".equals(rs.getString("LoaiTiepNhan")),
                "DA_KIEM_TRA".equals(trangThaiKT),
                false
        );

        PhieuSuaChua psc = null;
        String maPhieuSC = rs.getString("MaPhieuSC");
        LocalDateTime hanGiao = null;
        if (maPhieuSC != null && !maPhieuSC.isBlank()) {
            psc = new PhieuSuaChua();
            psc.setMaPhieuSC(maPhieuSC);
            psc.setPhieuTiepNhan(ptn);
            Timestamp tsHan = rs.getTimestamp("HanHoanThanh");
            Timestamp tsPhatHanh = rs.getTimestamp("ThoiDiemPhatHanh");
            Timestamp tsHoanTat = rs.getTimestamp("ThoiDiemHoanTat");
            if (tsHan != null) {
                psc.setHanHoanThanh(tsHan.toLocalDateTime());
                hanGiao = tsHan.toLocalDateTime();
            }
            psc.setTrangThai(rs.getString("TrangThaiSC"));
            if (tsPhatHanh != null) {
                psc.setThoiDiemPhatHanh(tsPhatHanh.toLocalDateTime());
            }
            psc.setThoiDiemHoanTat(tsHoanTat == null ? null : tsHoanTat.toLocalDateTime());
        }

        NhanVien phuTrach = chonNguoiPhuTrach(rs, trangThaiHoSo);
        int tongHM = rs.getInt("TongHangMuc");
        int xongHM = rs.getInt("SoHangMucXong");
        int choHM = rs.getInt("SoHangMucHangCho");
        int suaLaiHM = rs.getInt("SoHangMucSuaLai");
        int phatSinhCho = rs.getInt("SoPhatSinhChoDuyet");
        boolean daDuyetMienThu = rs.getInt("DaDuyetMienThu") == 1;
        String vanDe = taoMoTaVanDe(
                trangThaiHoSo, trangThaiKT, tongHM, xongHM, choHM, suaLaiHM, phatSinhCho, daDuyetMienThu,
                rs.getString("LyDoSuaLaiDauTien"), rs.getString("MoTaPhatSinhDauTien")
        );

        return new HoSoXeTrongXuong(
                ptn, psc, phuTrach, trangThaiHoSo, trangThaiKT, hanGiao,
                vanDe, tongHM, xongHM, choHM, suaLaiHM, phatSinhCho, null
        );
    }

    private NhanVien chonNguoiPhuTrach(ResultSet rs, String trangThaiHoSo) throws SQLException {
        if ("DANG_SUA_CHUA".equals(trangThaiHoSo)) {
            String maTho = rs.getString("MaThoUuTien");
            if (maTho != null && !maTho.isBlank()) {
                return new NhanVien(maTho, rs.getString("TenThoUuTien"));
            }
        }
        if ("CHO_THANH_TOAN".equals(trangThaiHoSo)) {
            String maLT = rs.getString("MaLeTan");
            if (maLT != null && !maLT.isBlank()) {
                return new NhanVien(maLT, rs.getString("TenLeTan"));
            }
        }
        String maKT = rs.getString("MaNVKiemTra");
        if (maKT != null && !maKT.isBlank()) {
            return new NhanVien(maKT, rs.getString("TenNVKiemTra"));
        }
        String maLT = rs.getString("MaLeTan");
        return (maLT != null && !maLT.isBlank()) ? new NhanVien(maLT, rs.getString("TenLeTan")) : null;
    }

    private String taoMoTaVanDe(String trangThaiHoSo, String trangThaiKT, int tongHM, int xongHM,
                                int choHM, int suaLaiHM, int phatSinhCho, boolean daDuyetMienThu,
                                String lyDoSuaLai, String moTaPhatSinh) {
        if (suaLaiHM > 0) {
            String chiTiet = (lyDoSuaLai != null && !lyDoSuaLai.isBlank()) ? ": " + lyDoSuaLai.trim() : "";
            return suaLaiHM + " hạng mục nghiệm thu chưa đạt, đang sửa lại" + chiTiet;
        }
        if (phatSinhCho > 0) {
            String chiTiet = (moTaPhatSinh != null && !moTaPhatSinh.isBlank()) ? ": " + moTaPhatSinh.trim() : "";
            return phatSinhCho + " đề xuất phát sinh chờ khách duyệt" + chiTiet;
        }
        if ("HANG_CHO".equals(trangThaiKT)) {
            return "Đang xếp hàng chờ NV kiểm tra rảnh";
        }
        if (choHM > 0) {
            return choHM + " hạng mục đang xếp hàng chờ thợ (" + xongHM + "/" + tongHM + " xong)";
        }
        if ("DANG_SUA_CHUA".equals(trangThaiHoSo) && tongHM > 0) {
            return "Tiến độ sửa chữa: " + xongHM + "/" + tongHM + " hạng mục hoàn thành";
        }
        if ("CHO_NGHIEM_THU".equals(trangThaiHoSo)) {
            return "Đã sửa xong " + tongHM + "/" + tongHM + " hạng mục — chờ NV kiểm tra nghiệm thu";
        }
        if ("CHO_THANH_TOAN".equals(trangThaiHoSo)) {
            if (tongHM == 0) {
                return "Chờ Lễ tân đối chiếu & trả xe";
            }
            if (daDuyetMienThu) {
                return "Đã duyệt bảo hành 0 đ — chờ Lễ tân lập hóa đơn miễn thu & bàn giao";
            }
            return "Đã nghiệm thu đạt — chờ Lễ tân lập hóa đơn thu tiền mặt & bàn giao";
        }
        if ("DANG_KIEM_TRA".equals(trangThaiHoSo)) {
            return "NV kiểm tra đang đánh giá các hạng mục";
        }
        return "Đang xử lý theo quy trình";
    }

    /** Hủy hồ sơ trước khi phát hành lệnh sửa chữa và tự kéo hàng chờ kiểm tra nếu NV kiểm tra vừa rảnh. */
    public void huyHoSoTruocSuaChua(String maPhieu) throws SQLException {
        if (!SessionNguoiDung.daDangNhap() || !"QUAN_LY".equals(SessionNguoiDung.getVaiTro())) {
            throw new SQLException("Chỉ tài khoản Quản lý mới được hủy hồ sơ từ màn Xe trong xưởng.");
        }
        if (maPhieu == null || maPhieu.isBlank()) {
            throw new SQLException("Mã phiếu tiếp nhận không hợp lệ.");
        }
        synchronized (ConnectDB.KHOA_GIAO_DICH) {
            Connection conn = ConnectDB.getInstance().getConnection();
            try {
                conn.setAutoCommit(false);

                String maNVKiemTra = null;
                String sqlKhoa = "SELECT TrangThaiHoSo, MaNhanVienKiemTra "
                        + "FROM dbo.PhieuTiepNhan WITH (UPDLOCK, HOLDLOCK) WHERE MaPhieu = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlKhoa)) {
                    ps.setString(1, maPhieu);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Không tìm thấy phiếu tiếp nhận " + maPhieu + ".");
                        }
                        String trangThai = rs.getString("TrangThaiHoSo");
                        if ("DA_BAN_GIAO".equals(trangThai) || "DA_HUY".equals(trangThai)) {
                            throw new SQLException("Hồ sơ " + maPhieu + " đã kết thúc (" + trangThai + ").");
                        }
                        maNVKiemTra = rs.getString("MaNhanVienKiemTra");
                    }
                }

                String sqlKiemTraSC = "SELECT TOP (1) 1 FROM dbo.PhieuSuaChua WITH (UPDLOCK, HOLDLOCK) "
                        + "WHERE MaPhieuTiepNhan = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlKiemTraSC)) {
                    ps.setString(1, maPhieu);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            throw new SQLException("Hồ sơ đã phát hành lệnh sửa chữa, không thể hủy trực tiếp.");
                        }
                    }
                }

                String sqlHuyBaoGia = "UPDATE dbo.BaoGia "
                        + "SET TrangThai = 'TU_CHOI', ThoiDiemChot = COALESCE(ThoiDiemChot, SYSDATETIME()) "
                        + "WHERE MaPhieuTiepNhan = ? AND TrangThai IN ('NHAP', 'CHO_KHACH_DUYET')";
                try (PreparedStatement ps = conn.prepareStatement(sqlHuyBaoGia)) {
                    ps.setString(1, maPhieu);
                    ps.executeUpdate();
                }

                String sqlHuyPhieu = "UPDATE dbo.PhieuTiepNhan "
                        + "SET TrangThaiHoSo = 'DA_HUY' WHERE MaPhieu = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlHuyPhieu)) {
                    ps.setString(1, maPhieu);
                    ps.executeUpdate();
                }

                if (maNVKiemTra != null && !maNVKiemTra.isBlank()) {
                    keoHangChoKiemTraNeuRanh(conn, maNVKiemTra);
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

    private void keoHangChoKiemTraNeuRanh(Connection conn, String maNV) throws SQLException {
        String sqlDangBan = "SELECT TOP (1) 1 FROM dbo.PhieuTiepNhan "
                + "WHERE MaNhanVienKiemTra = ? "
                + "AND TrangThaiHoSo IN ('CHO_KIEM_TRA', 'DANG_KIEM_TRA') "
                + "AND TrangThaiPhanCongKT IN ('DA_PHAN_CONG', 'DANG_KIEM_TRA')";
        try (PreparedStatement ps = conn.prepareStatement(sqlDangBan)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        String sqlKeo = "WITH PhieuCho AS ("
                + "    SELECT TOP (1) * FROM dbo.PhieuTiepNhan WITH (UPDLOCK, ROWLOCK) "
                + "    WHERE TrangThaiPhanCongKT = 'HANG_CHO' AND TrangThaiHoSo = 'CHO_KIEM_TRA' "
                + "    ORDER BY ThoiGianNhan ASC, MaPhieu ASC"
                + ") "
                + "UPDATE PhieuCho "
                + "SET MaNhanVienKiemTra = ?, TrangThaiPhanCongKT = 'DA_PHAN_CONG', "
                + "    ThoiDiemDuKienKT = SYSDATETIME() "
                + "OUTPUT inserted.MaPhieu";
        String maKeTiep = null;
        try (PreparedStatement ps = conn.prepareStatement(sqlKeo)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    maKeTiep = rs.getString(1);
                }
            }
        }
        if (maKeTiep != null) {
            new ThongBaoDAO().taoThongBao(conn, maNV, "Phiếu kiểm tra mới " + maKeTiep,
                    "Phiếu từ hàng chờ đã được phân công cho bạn.", "KIEM_TRA", maKeTiep);
        }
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
}
