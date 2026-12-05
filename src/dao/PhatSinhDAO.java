package dao;

import connectDB.ConnectDB;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.KyNang;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.PhuTung;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import session.SessionNguoiDung;

/** Định giá và quyết định phát sinh trong sửa chữa; không thay báo giá gốc. */
public class PhatSinhDAO {
    private static final String SQL_DOC = """
            SELECT ps.MaPhatSinh,ps.MaPhieuSC,ps.MoTaHuHong,ps.DeXuatXuLy,ps.MaDichVu,ps.MaPhuTung,
                ps.SoLuong,ps.GiaCongDuKien,ps.DonGiaVatTuDuKien,ps.ThoiGianThemPhut,ps.TrangThai,
                ps.ThoiDiemBao,ps.DonGiaDuKien,sc.MaPhieuTiepNhan,dv.TenDichVu,dv.MaKyNang,dv.DonViTinh AS DonViDV,
                pt.TenPhuTung, pt.DonViTinh AS DonViVT,
                CASE WHEN EXISTS(SELECT 1 FROM dbo.ChiTietSuaChua ct WHERE ct.MaPhatSinh=ps.MaPhatSinh) THEN 1 ELSE 0 END AS DaLienKet,
                (SELECT TOP(1) tb.NoiDung FROM dbo.ThongBao tb WHERE tb.MaLienKet=ps.MaPhatSinh
                    AND tb.Loai='PHAT_SINH' AND tb.TieuDe=N'Phản hồi khách về phát sinh' ORDER BY tb.ThoiDiemTao DESC,tb.MaThongBao DESC) AS PhanHoi
            FROM dbo.DeXuatPhatSinh ps
            JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC=ps.MaPhieuSC
            JOIN dbo.PhieuTiepNhan tn ON tn.MaPhieu=sc.MaPhieuTiepNhan
            LEFT JOIN dbo.DichVu dv ON dv.MaDichVu=ps.MaDichVu
            LEFT JOIN dbo.PhuTung pt ON pt.MaPhuTung=ps.MaPhuTung
            WHERE ps.LoaiPhatSinh='TRONG_SUA_CHUA' AND tn.MaNhanVienKiemTra=?
            """;

    public List<HoSoPhatSinh> danhSach(String tuKhoa, int trang) throws SQLException {
        quyen();
        List<HoSoPhatSinh> ds = new ArrayList<>();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement p = c.prepareStatement(SQL_DOC + " AND (ps.MaPhatSinh LIKE ? OR tn.MaPhieu LIKE ?) "
                     + "ORDER BY CASE WHEN ps.TrangThai='CHO_KHACH_DUYET' THEN 0 ELSE 1 END,ps.ThoiDiemBao DESC,ps.MaPhatSinh "
                     + "OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY")) {
            p.setString(1, SessionNguoiDung.getMaNhanVien());
            p.setString(2, "%" + tuKhoa.trim() + "%"); p.setString(3, "%" + tuKhoa.trim() + "%");
            p.setInt(4, Math.max(0, trang - 1) * 10);
            try (ResultSet r = p.executeQuery()) { while (r.next()) { ds.add(doc(r)); } }
        }
        return ds;
    }

    public int dem(String tuKhoa) throws SQLException {
        quyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan(); PreparedStatement p = c.prepareStatement("""
                SELECT COUNT(*) FROM dbo.DeXuatPhatSinh ps JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC=ps.MaPhieuSC
                JOIN dbo.PhieuTiepNhan tn ON tn.MaPhieu=sc.MaPhieuTiepNhan
                WHERE ps.LoaiPhatSinh='TRONG_SUA_CHUA' AND tn.MaNhanVienKiemTra=?
                AND (ps.MaPhatSinh LIKE ? OR tn.MaPhieu LIKE ?)
                """)) {
            p.setString(1, SessionNguoiDung.getMaNhanVien());
            p.setString(2, "%" + tuKhoa.trim() + "%"); p.setString(3, "%" + tuKhoa.trim() + "%");
            try (ResultSet r = p.executeQuery()) { r.next(); return r.getInt(1); }
        }
    }

    public HoSoPhatSinh lay(String ma) throws SQLException {
        quyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) { return lay(c, ma); }
    }

    private HoSoPhatSinh lay(Connection c, String ma) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(SQL_DOC + " AND ps.MaPhatSinh=?")) {
            p.setString(1, SessionNguoiDung.getMaNhanVien()); p.setString(2, ma);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) { throw new IllegalStateException("Không tìm thấy phát sinh thuộc hồ sơ bạn phụ trách."); }
                return doc(r);
            }
        }
    }

    private HoSoPhatSinh doc(ResultSet r) throws SQLException {
        PhieuTiepNhan tn = new PhieuTiepNhan(r.getString("MaPhieuTiepNhan"), null, null, "", null, null, null, false, false, false);
        PhieuSuaChua sc = new PhieuSuaChua(); sc.setMaPhieuSC(r.getString("MaPhieuSC")); sc.setPhieuTiepNhan(tn);
        DichVu dv = null;
        if (r.getString("MaDichVu") != null) {
            KyNang kn = new KyNang(); kn.setMaKyNang(r.getString("MaKyNang"));
            dv = new DichVu(); dv.setMaDichVu(r.getString("MaDichVu")); dv.setTenDichVu(r.getNString("TenDichVu"));
            dv.setKyNang(kn); dv.setDonViTinh(r.getNString("DonViDV"));
        }
        PhuTung vt = null;
        if (r.getString("MaPhuTung") != null) {
            vt = new PhuTung(); vt.setMaPhuTung(r.getString("MaPhuTung"));
            vt.setTenPhuTung(r.getNString("TenPhuTung")); vt.setDonViTinh(r.getNString("DonViVT"));
        }
        return new HoSoPhatSinh(r.getString("MaPhatSinh"), sc, r.getNString("MoTaHuHong"), r.getNString("DeXuatXuLy"),
                dv, vt, r.getDouble("SoLuong"), r.getLong("GiaCongDuKien"), r.getLong("DonGiaVatTuDuKien"),
                r.getInt("ThoiGianThemPhut"), r.getString("TrangThai"), r.getTimestamp("ThoiDiemBao").toLocalDateTime(),
                r.getLong("DonGiaDuKien"), r.getBoolean("DaLienKet"), r.getNString("PhanHoi"));
    }

    public static void kiemTraGia(DichVu dv, PhuTung vt, double sl, long cong, long giaVT, int phut) {
        if (dv == null || dv.getKyNang() == null || cong < 0 || giaVT < 0 || phut < 1 || phut > 525600) {
            throw new IllegalArgumentException("Chọn dịch vụ; giá không âm và thời gian từ 1 đến 525600 phút.");
        }
        new ChiTietBaoGia(null, null, dv, vt, dv.getTenDichVu(), vt == null ? dv.getDonViTinh() : vt.getDonViTinh(), sl, giaVT, true);
        if (vt == null && (sl != 1 || giaVT != 0)) { throw new IllegalArgumentException("Không chọn vật tư: số lượng phải là 1, giá vật tư bằng 0."); }
        Math.addExact(cong, Math.round(sl * giaVT));
    }

    /** Lưu giá nháp không giữ kho; kho và bản chụp được kiểm tra lại lúc khách chốt. */
    public void luuGia(HoSoPhatSinh cu, DichVu dv, PhuTung vt, double sl, long cong, long giaVT, int phut) throws SQLException {
        kiemTraGia(dv, vt, sl, cong, giaVT, phut);
        giaoDich(cu, (c, ps) -> {
            kiemTraDanhMuc(c, dv, vt, sl);
            ghi(c, "UPDATE dbo.DeXuatPhatSinh SET MaDichVu=?,MaPhuTung=?,SoLuong=?,GiaCongDuKien=?,DonGiaVatTuDuKien=?,ThoiGianThemPhut=? WHERE MaPhatSinh=?",
                    dv.getMaDichVu(), vt == null ? null : vt.getMaPhuTung(), sl, cong, giaVT, phut, ps.maPhatSinh());
        });
    }

    public void quyetDinh(HoSoPhatSinh cu, boolean dongY, String xacNhan) throws SQLException {
        if (xacNhan == null || xacNhan.isBlank() || xacNhan.trim().length() > 400) {
            throw new IllegalArgumentException("Ghi người, kênh và nội dung khách phản hồi (tối đa 400 ký tự).");
        }
        giaoDich(cu, (c, ps) -> {
            String chungCu = "\nKhách " + (dongY ? "đồng ý" : "từ chối") + " · " + LocalDateTime.now()
                    + " · ghi nhận bởi " + SessionNguoiDung.getMaNhanVien() + ": " + xacNhan.trim();
            if (dongY) {
                kiemTraGia(ps.dichVu(), ps.vatTu(), ps.soLuong(), ps.giaCong(), ps.giaVatTu(), ps.soPhut());
                kiemTraDanhMuc(c, ps.dichVu(), ps.vatTu(), ps.soLuong());
                if (ps.vatTu() != null && ghi(c, "UPDATE dbo.PhuTung SET SoLuongGiuCho=SoLuongGiuCho+? WHERE MaPhuTung=? AND HoatDong=1 AND SoLuongTon-SoLuongGiuCho>=?",
                        ps.soLuong(), ps.vatTu().getMaPhuTung(), ps.soLuong()) != 1) {
                    throw new IllegalStateException("Tồn khả dụng vừa thay đổi; tải lại vật tư trước khi chốt.");
                }
                ChiTietBaoGia dong = new ChiTietBaoGia(null, null, ps.dichVu(), null, ps.dichVu().getTenDichVu(), ps.dichVu().getDonViTinh(), 1, ps.giaCong(), true);
                LocalDateTime han = new BaoGiaDAO().phanCong(c, ps.phieu().getMaPhieuSC(), dong, ps.soPhut(), LocalDateTime.now(), new ArrayList<>(), ps.maPhatSinh());
                ghi(c, "UPDATE dbo.PhieuSuaChua SET TrangThai='DANG_SUA',ThoiDiemHoanTat=NULL,HanHoanThanh=CASE WHEN HanHoanThanh<? THEN ? ELSE HanHoanThanh END WHERE MaPhieuSC=?",
                        Timestamp.valueOf(han), Timestamp.valueOf(han), ps.phieu().getMaPhieuSC());
                ghi(c, "UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo='DANG_SUA_CHUA' WHERE MaPhieu=?", ps.phieu().getPhieuTiepNhan().getMaPhieu());
            }
            ghi(c, "UPDATE dbo.DeXuatPhatSinh SET TrangThai=?,ThoiDiemXacNhan=SYSDATETIME() WHERE MaPhatSinh=?",
                    dongY ? "DA_DONG_Y" : "TU_CHOI", ps.maPhatSinh());
            // Lưu bằng chứng vào lịch sử thông báo đã đọc; giữ nguyên đề xuất kể cả khi đủ 1000 ký tự.
            new ThongBaoDAO().taoThongBao(c, SessionNguoiDung.getMaNhanVien(), "Phản hồi khách về phát sinh", chungCu.trim(), "PHAT_SINH", ps.maPhatSinh());
            ghi(c, "UPDATE dbo.ThongBao SET DaDoc=1 WHERE NguoiNhan=? AND Loai='PHAT_SINH' AND MaLienKet=?", SessionNguoiDung.getMaNhanVien(), ps.maPhatSinh());
            if (!dongY) { moKhoaNghiemThu(c, ps); }
        });
    }

    private void moKhoaNghiemThu(Connection c, HoSoPhatSinh ps) throws SQLException {
        String maSC = ps.phieu().getMaPhieuSC();
        if (ghi(c, """
                UPDATE dbo.PhieuSuaChua SET TrangThai='CHO_NGHIEM_THU',ThoiDiemHoanTat=SYSDATETIME()
                WHERE MaPhieuSC=? AND TrangThai IN ('DANG_SUA','CAN_SUA_LAI')
                AND NOT EXISTS(SELECT 1 FROM dbo.ChiTietSuaChua WHERE MaPhieuSC=? AND TrangThaiSua<>'HOAN_THANH')
                AND NOT EXISTS(SELECT 1 FROM dbo.DeXuatPhatSinh WHERE MaPhieuSC=? AND TrangThai='CHO_KHACH_DUYET')
                """, maSC, maSC, maSC) == 1) {
            ghi(c, "UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo='CHO_NGHIEM_THU' WHERE MaPhieu=?", ps.phieu().getPhieuTiepNhan().getMaPhieu());
            new ThongBaoDAO().taoThongBao(c, SessionNguoiDung.getMaNhanVien(), "Xe chờ nghiệm thu", "Đã xử lý phát sinh; các hạng mục sửa đã hoàn tất.", "NGHIEM_THU", maSC);
        }
    }

    private void kiemTraDanhMuc(Connection c, DichVu dv, PhuTung vt, double sl) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT MaKyNang FROM dbo.DichVu WHERE MaDichVu=? AND HoatDong=1")) {
            p.setString(1, dv.getMaDichVu());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next() || !Objects.equals(r.getString(1), dv.getKyNang().getMaKyNang())) { throw new IllegalStateException("Dịch vụ/kỹ năng đã thay đổi; tải lại danh mục."); }
            }
        }
        if (vt != null) {
            try (PreparedStatement p = c.prepareStatement("SELECT DonViTinh,SoLuongTon-SoLuongGiuCho FROM dbo.PhuTung WITH(UPDLOCK,HOLDLOCK) WHERE MaPhuTung=? AND HoatDong=1")) {
                p.setString(1, vt.getMaPhuTung());
                try (ResultSet r = p.executeQuery()) {
                    if (!r.next()) { throw new IllegalStateException("Vật tư không còn hoạt động."); }
                    if (!Objects.equals(vt.getDonViTinh(), r.getNString(1))) { throw new IllegalStateException("Đơn vị vật tư đã đổi; chọn lại vật tư."); }
                    if (sl > r.getDouble(2)) { throw new IllegalStateException("Vật tư không đủ. Tồn khả dụng: " + r.getDouble(2) + " " + vt.getDonViTinh() + "."); }
                }
            }
        }
    }

    private void giaoDich(HoSoPhatSinh cu, ThaoTac thaoTac) throws SQLException {
        quyen();
        if (cu == null) { throw new IllegalArgumentException("Chưa mở đề xuất phát sinh."); }
        try (Connection c = ConnectDB.getInstance().moKetNoiGiaoDich()) {
            c.setAutoCommit(false);
            try {
                HoSoPhatSinh nguon = lay(c, cu.maPhatSinh());
                if (!Objects.equals(nguon.phieu().getMaPhieuSC(), cu.phieu().getMaPhieuSC())) {
                    throw new IllegalStateException("Đề xuất không thuộc lệnh sửa đã mở.");
                }
                // Cùng thứ tự khóa với thợ: nhân viên, lệnh sửa, sau đó đề xuất.
                try (PreparedStatement p = c.prepareStatement("SELECT MaNhanVien FROM dbo.NhanVien WITH(UPDLOCK,HOLDLOCK) ORDER BY MaNhanVien"); ResultSet r = p.executeQuery()) { while (r.next()) { r.getString(1); } }
                try (PreparedStatement p = c.prepareStatement("SELECT TrangThai FROM dbo.PhieuSuaChua WITH(UPDLOCK,HOLDLOCK) WHERE MaPhieuSC=?")) {
                    p.setString(1, nguon.phieu().getMaPhieuSC());
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next() || !(List.of("DANG_SUA", "CAN_SUA_LAI", "CHO_NGHIEM_THU").contains(r.getString(1)))) { throw new IllegalStateException("Lệnh sửa đã chuyển bước; không thể xử lý phát sinh."); }
                    }
                }
                try (PreparedStatement p = c.prepareStatement("SELECT MaPhatSinh FROM dbo.DeXuatPhatSinh WITH(UPDLOCK,HOLDLOCK) WHERE MaPhatSinh=?")) {
                    p.setString(1, cu.maPhatSinh()); try (ResultSet r = p.executeQuery()) { if (!r.next()) { throw new IllegalStateException("Đề xuất không tồn tại."); } }
                }
                HoSoPhatSinh moi = lay(c, cu.maPhatSinh());
                if (!"CHO_KHACH_DUYET".equals(moi.trangThai()) || !cungBanChup(cu, moi)) { throw new IllegalStateException("Đề xuất vừa thay đổi hoặc đã chốt; mở lại để đối chiếu."); }
                try (PreparedStatement p = c.prepareStatement("SELECT MaHoaDon FROM dbo.HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE MaPhieuSC=?")) {
                    p.setString(1, moi.phieu().getMaPhieuSC()); try (ResultSet r = p.executeQuery()) { if (r.next()) { throw new IllegalStateException("Đã có hóa đơn; không sửa giá hoặc thêm hạng mục vào lệnh này."); } }
                }
                thaoTac.chay(c, moi); c.commit();
            } catch (SQLException | RuntimeException ex) { c.rollback(); throw ex; }
        }
    }

    private boolean cungBanChup(HoSoPhatSinh a, HoSoPhatSinh b) {
        return Objects.equals(a.dichVu(), b.dichVu()) && Objects.equals(a.vatTu(), b.vatTu())
                && Objects.equals(a.phieu().getMaPhieuSC(), b.phieu().getMaPhieuSC())
                && a.soLuong() == b.soLuong() && a.giaCong() == b.giaCong() && a.giaVatTu() == b.giaVatTu()
                && a.soPhut() == b.soPhut() && Objects.equals(a.deXuat(), b.deXuat());
    }

    private void quyen() {
        if (!"NHAN_VIEN_KIEM_TRA".equals(SessionNguoiDung.getVaiTro())) { throw new SecurityException("Chỉ nhân viên kiểm tra được xử lý phát sinh."); }
    }

    private int ghi(Connection c, String sql, Object... giaTri) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(sql)) {
            for (int i = 0; i < giaTri.length; i++) { p.setObject(i + 1, giaTri[i]); }
            return p.executeUpdate();
        }
    }

    @FunctionalInterface
    private interface ThaoTac { void chay(Connection c, HoSoPhatSinh ps) throws SQLException; }
}
