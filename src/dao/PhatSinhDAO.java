package dao;

import connectDB.ConnectDB;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.KyNang;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.PhuTung;
import entity.VatTuPhatSinh;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import session.SessionNguoiDung;

/** Định giá và quyết định phát sinh trong sửa chữa; không thay báo giá gốc. */
public class PhatSinhDAO {
    public record TrangPhatSinh(int tong, int trang, List<HoSoPhatSinh> danhSach) { }

    public TrangPhatSinh taiTrang(String tuKhoa, int trang) throws SQLException {
        quyen();
        String maNhanVien = SessionNguoiDung.getMaNhanVien();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            int tong = dem(c, tuKhoa, maNhanVien);
            int trangHopLe = Math.max(1, Math.min(trang, (tong + 9) / 10));
            return new TrangPhatSinh(tong, trangHopLe, danhSach(c, tuKhoa, trangHopLe, maNhanVien));
        }
    }
    private static final String SQL_DOC = """
            SELECT ps.MaPhatSinh,ps.MaPhieuSC,ps.MoTaHuHong,ps.DeXuatXuLy,ps.MaDichVu,ps.MaPhuTung,
                ps.SoLuong,ps.GiaCongDuKien,ps.DonGiaVatTuDuKien,ps.ThoiGianThemPhut,ps.TrangThai,
                ps.ThoiDiemBao,ps.DonGiaDuKien,sc.MaPhieuTiepNhan,dv.TenDichVu,dv.NhomDichVu,dv.MaKyNang,dv.DonViTinh AS DonViDV,
                pt.TenPhuTung,pt.LoaiSanPham,pt.HangSanXuat, pt.DonViTinh AS DonViVT,dv.ThueSuatVAT AS VATDichVu,pt.ThueSuatVAT AS VATVatTu,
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
        String maNhanVien = SessionNguoiDung.getMaNhanVien();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return danhSach(c, tuKhoa, trang, maNhanVien);
        }
    }

    private List<HoSoPhatSinh> danhSach(Connection c, String tuKhoa, int trang, String maNhanVien) throws SQLException {
        List<HoSoPhatSinh> ds = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement(SQL_DOC + " AND (ps.MaPhatSinh LIKE ? OR tn.MaPhieu LIKE ?) "
                     + "ORDER BY CASE WHEN ps.TrangThai='CHO_KHACH_DUYET' THEN 0 ELSE 1 END,ps.ThoiDiemBao DESC,ps.MaPhatSinh "
                     + "OFFSET ? ROWS FETCH NEXT 10 ROWS ONLY")) {
            p.setString(1, maNhanVien);
            p.setString(2, "%" + tuKhoa.trim() + "%");
            p.setString(3, "%" + tuKhoa.trim() + "%");
            p.setInt(4, Math.max(0, trang - 1) * 10);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    ds.add(doc(r));
                }
            }
            ganVatTuTrang(c, ds);
        }
        return ds;
    }

    public int dem(String tuKhoa) throws SQLException {
        quyen();
        String maNhanVien = SessionNguoiDung.getMaNhanVien();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
            return dem(c, tuKhoa, maNhanVien);
        }
    }

    private int dem(Connection c, String tuKhoa, String maNhanVien) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("""
                SELECT COUNT(*) FROM dbo.DeXuatPhatSinh ps JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC=ps.MaPhieuSC
                JOIN dbo.PhieuTiepNhan tn ON tn.MaPhieu=sc.MaPhieuTiepNhan
                WHERE ps.LoaiPhatSinh='TRONG_SUA_CHUA' AND tn.MaNhanVienKiemTra=?
                AND (ps.MaPhatSinh LIKE ? OR tn.MaPhieu LIKE ?)
                """)) {
            p.setString(1, maNhanVien);
            p.setString(2, "%" + tuKhoa.trim() + "%");
        p.setString(3, "%" + tuKhoa.trim() + "%");
            try (ResultSet r = p.executeQuery()) {
            r.next();
            return r.getInt(1);
        }
        }
    }

    public HoSoPhatSinh lay(String ma) throws SQLException {
        quyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan()) {
        return lay(c, ma);
    }
    }

    private HoSoPhatSinh lay(Connection c, String ma) throws SQLException {
        HoSoPhatSinh ketQua;
        try (PreparedStatement p = c.prepareStatement(SQL_DOC + " AND ps.MaPhatSinh=?")) {
            p.setString(1, SessionNguoiDung.getMaNhanVien());
        p.setString(2, ma);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) {
                throw new IllegalStateException("Không tìm thấy phát sinh thuộc hồ sơ bạn phụ trách.");
            }
                ketQua = doc(r);
            }
        }
        return ganVatTu(c, ketQua);
    }

    private HoSoPhatSinh doc(ResultSet r) throws SQLException {
        PhieuTiepNhan tn = new PhieuTiepNhan(r.getString("MaPhieuTiepNhan"), null, null, "", null, null, null, false, false, false);
        PhieuSuaChua sc = new PhieuSuaChua();
    sc.setMaPhieuSC(r.getString("MaPhieuSC"));
    sc.setPhieuTiepNhan(tn);
        DichVu dv = null;
        if (r.getString("MaDichVu") != null) {
            KyNang kn = new KyNang();
            kn.setMaKyNang(r.getString("MaKyNang"));
            dv = new DichVu();
            dv.setMaDichVu(r.getString("MaDichVu"));
            dv.setTenDichVu(r.getNString("TenDichVu"));
            if (r.getNString("NhomDichVu") != null) dv.setNhomDichVu(r.getNString("NhomDichVu"));
            dv.setKyNang(kn);
            dv.setDonViTinh(r.getNString("DonViDV"));
            dv.setThueSuatVAT(DocThueSuatVAT.doc(r, "VATDichVu"));
        }
        PhuTung vt = null;
        if (r.getString("MaPhuTung") != null) {
            vt = new PhuTung();
            vt.setMaPhuTung(r.getString("MaPhuTung"));
            vt.setTenPhuTung(r.getNString("TenPhuTung"));
            if (r.getNString("LoaiSanPham") != null) vt.setLoaiSanPham(r.getNString("LoaiSanPham"));
            vt.setHangSanXuat(r.getNString("HangSanXuat"));
            vt.setDonViTinh(r.getNString("DonViVT"));
            vt.setThueSuatVAT(DocThueSuatVAT.doc(r, "VATVatTu"));
        }
        return new HoSoPhatSinh(r.getString("MaPhatSinh"), sc, r.getNString("MoTaHuHong"), r.getNString("DeXuatXuLy"),
                dv, vt, r.getDouble("SoLuong"), r.getLong("GiaCongDuKien"), r.getLong("DonGiaVatTuDuKien"),
                r.getInt("ThoiGianThemPhut"), r.getString("TrangThai"), r.getTimestamp("ThoiDiemBao").toLocalDateTime(),
                r.getLong("DonGiaDuKien"), r.getBoolean("DaLienKet"), r.getNString("PhanHoi"), List.of());
    }

    private HoSoPhatSinh ganVatTu(Connection c, HoSoPhatSinh ps) throws SQLException {
        List<VatTuPhatSinh> vatTu = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement("""
                SELECT ct.MaPhuTung,pt.TenPhuTung,pt.LoaiSanPham,pt.HangSanXuat,pt.DonViTinh,ct.SoLuong,ct.DonGia,pt.ThueSuatVAT
                FROM dbo.ChiTietVatTuPhatSinh ct JOIN dbo.PhuTung pt ON pt.MaPhuTung=ct.MaPhuTung
                WHERE ct.MaPhatSinh=? ORDER BY ct.MaPhuTung
                """)) {
            p.setString(1, ps.maPhatSinh());
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    PhuTung pt = new PhuTung();
                    pt.setMaPhuTung(r.getString("MaPhuTung"));
                    pt.setTenPhuTung(r.getNString("TenPhuTung"));
                    if (r.getNString("LoaiSanPham") != null) pt.setLoaiSanPham(r.getNString("LoaiSanPham"));
                    pt.setHangSanXuat(r.getNString("HangSanXuat"));
                    pt.setDonViTinh(r.getNString("DonViTinh"));
                    pt.setThueSuatVAT(DocThueSuatVAT.doc(r, "ThueSuatVAT"));
                    vatTu.add(new VatTuPhatSinh(pt, r.getDouble("SoLuong"), r.getLong("DonGia")));
                }
            }
        }
        return new HoSoPhatSinh(ps.maPhatSinh(), ps.phieu(), ps.moTa(), ps.deXuat(), ps.dichVu(), ps.vatTu(),
                ps.soLuong(), ps.giaCong(), ps.giaVatTu(), ps.soPhut(), ps.trangThai(), ps.lucBao(), ps.giaCu(),
                ps.daLienKet(), ps.phanHoi(), vatTu);
    }

    // Một truy vấn vật tư cho cả trang, giữ nguyên thứ tự đề xuất và bản giá từng vật tư.
    private void ganVatTuTrang(Connection c, List<HoSoPhatSinh> ds) throws SQLException {
        if (ds.isEmpty()) return;
        Map<String, List<VatTuPhatSinh>> theoDeXuat = new LinkedHashMap<>();
        for (HoSoPhatSinh ps : ds) theoDeXuat.put(ps.maPhatSinh(), new ArrayList<>());
        String dauHoi = String.join(",", Collections.nCopies(ds.size(), "?"));
        String sql = """
                SELECT ps.MaPhatSinh,ct.MaPhuTung,pt.TenPhuTung,pt.LoaiSanPham,pt.HangSanXuat,
                       pt.DonViTinh,ct.SoLuong,ct.DonGia,pt.ThueSuatVAT
                FROM dbo.ChiTietVatTuPhatSinh ct JOIN dbo.DeXuatPhatSinh ps ON ps.MaPhatSinh=ct.MaPhatSinh
                JOIN dbo.PhuTung pt ON pt.MaPhuTung=ct.MaPhuTung
                WHERE ps.MaPhatSinh IN (
                """ + dauHoi + ") ORDER BY ps.MaPhatSinh,ct.MaPhuTung";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            int i = 1;
            for (String ma : theoDeXuat.keySet()) p.setString(i++, ma);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    PhuTung pt = new PhuTung();
                    pt.setMaPhuTung(r.getString("MaPhuTung"));
                    pt.setTenPhuTung(r.getNString("TenPhuTung"));
                    if (r.getNString("LoaiSanPham") != null) pt.setLoaiSanPham(r.getNString("LoaiSanPham"));
                    pt.setHangSanXuat(r.getNString("HangSanXuat"));
                    pt.setDonViTinh(r.getNString("DonViTinh"));
                    pt.setThueSuatVAT(DocThueSuatVAT.doc(r, "ThueSuatVAT"));
                    theoDeXuat.get(r.getString("MaPhatSinh")).add(
                            new VatTuPhatSinh(pt, r.getDouble("SoLuong"), r.getLong("DonGia")));
                }
            }
        }
        for (int i = 0; i < ds.size(); i++) {
            HoSoPhatSinh ps = ds.get(i);
            ds.set(i, new HoSoPhatSinh(ps.maPhatSinh(), ps.phieu(), ps.moTa(), ps.deXuat(), ps.dichVu(), ps.vatTu(),
                    ps.soLuong(), ps.giaCong(), ps.giaVatTu(), ps.soPhut(), ps.trangThai(), ps.lucBao(), ps.giaCu(),
                    ps.daLienKet(), ps.phanHoi(), theoDeXuat.get(ps.maPhatSinh())));
        }
    }

    public static void kiemTraGia(DichVu dv, PhuTung vt, double sl, long cong, long giaVT, int phut) {
        if (vt == null && (sl != 1 || giaVT != 0)) {
        throw new IllegalArgumentException("Không chọn vật tư: số lượng phải là 1, giá vật tư bằng 0.");
    }
        kiemTraGia(dv, vt == null ? List.of() : List.of(new VatTuPhatSinh(vt, sl, giaVT)), cong, phut);
    }

    public static void kiemTraGia(DichVu dv, List<VatTuPhatSinh> vatTu, long cong, int phut) {
        if (dv == null || dv.getKyNang() == null || cong < 0 || phut < 1 || phut > 525600 || vatTu == null) {
            throw new IllegalArgumentException("Chọn dịch vụ; tiền công không âm và thời gian từ 1 đến 525600 phút.");
        }
        long tong = cong;
        HashSet<String> maDaCo = new HashSet<>();
        for (VatTuPhatSinh dong : vatTu) {
            if (dong == null || !maDaCo.add(dong.phuTung().getMaPhuTung().toUpperCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Mỗi vật tư chỉ được có một dòng; gộp số lượng trước khi lưu.");
            }
            if (dong.donGia() <= 0) {
                throw new IllegalArgumentException("Đơn giá vật tư phát sinh phải lớn hơn 0 đ: "
                        + dong.phuTung().getTenPhuTung());
            }
            // Kiểm tra lại đơn vị hiện có của đối tượng trước khi dùng bản chụp để ghi SQL.
            new VatTuPhatSinh(dong.phuTung(), dong.soLuong(), dong.donGia());
            try {
                tong = Math.addExact(tong, dong.thanhTien());
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException("Tổng giá phát sinh vượt giới hạn số tiền.");
            }
        }
        if (tong <= 0) {
            throw new IllegalArgumentException("Tổng giá phát sinh phải lớn hơn 0 đ.");
        }
    }

    /** Lưu giá nháp không giữ kho; kho và bản chụp được kiểm tra lại lúc khách chốt. */
    public void luuGia(HoSoPhatSinh cu, DichVu dv, PhuTung vt, double sl, long cong, long giaVT, int phut) throws SQLException {
        kiemTraGia(dv, vt, sl, cong, giaVT, phut);
        luuGia(cu, dv, vt == null ? List.of() : List.of(new VatTuPhatSinh(vt, sl, giaVT)), cong, phut);
    }

    public void luuGia(HoSoPhatSinh cu, DichVu dv, List<VatTuPhatSinh> vatTu, long cong, int phut) throws SQLException {
        kiemTraGia(dv, vatTu, cong, phut);
        List<VatTuPhatSinh> danhSach = sapXepVatTu(vatTu);
        giaoDich(cu, (c, ps) -> {
            kiemTraDanhMuc(c, dv, danhSach);
            ghi(c, "UPDATE dbo.DeXuatPhatSinh SET MaDichVu=?,MaPhuTung=NULL,SoLuong=1,GiaCongDuKien=?,DonGiaVatTuDuKien=0,ThoiGianThemPhut=? WHERE MaPhatSinh=?",
                    dv.getMaDichVu(), cong, phut, ps.maPhatSinh());
            // Chỉ thay các dòng giá nháp; đề xuất đã chốt bị chặn trong giaoDich.
            ghi(c, "DELETE FROM dbo.ChiTietVatTuPhatSinh WHERE MaPhatSinh=?", ps.maPhatSinh());
            for (VatTuPhatSinh dong : danhSach) {
                ghi(c, "INSERT dbo.ChiTietVatTuPhatSinh(MaPhatSinh,MaPhuTung,SoLuong,DonGia) VALUES(?,?,?,?)",
                        ps.maPhatSinh(), dong.phuTung().getMaPhuTung(), dong.soLuong(), dong.donGia());
            }
        });
    }

    private static List<VatTuPhatSinh> sapXepVatTu(List<VatTuPhatSinh> vatTu) {
        List<VatTuPhatSinh> ketQua = new ArrayList<>(vatTu);
        ketQua.sort(Comparator.comparing(dong -> dong.phuTung().getMaPhuTung()));
        return ketQua;
    }

    public String quyetDinh(HoSoPhatSinh cu, boolean dongY, String xacNhan) throws SQLException {
        if (xacNhan != null && xacNhan.trim().length() > 400) {
            throw new IllegalArgumentException("Nội dung khách phản hồi tối đa 400 ký tự.");
        }
        List<String> phanCong = new ArrayList<>();
        giaoDich(cu, (c, ps) -> {
            String chungCu = "\nKhách " + (dongY ? "đồng ý" : "từ chối") + " · " + LocalDateTime.now()
                    + " · ghi nhận bởi " + SessionNguoiDung.getMaNhanVien()
                    + (xacNhan == null || xacNhan.isBlank() ? "" : ": " + xacNhan.trim());
            if (dongY) {
                kiemTraGia(ps.dichVu(), ps.danhSachVatTu(), ps.giaCong(), ps.soPhut());
                List<VatTuPhatSinh> vatTu = sapXepVatTu(ps.danhSachVatTu());
                kiemTraDanhMuc(c, ps.dichVu(), vatTu);
                for (VatTuPhatSinh dong : vatTu) {
                    if (ghi(c, "UPDATE dbo.PhuTung SET SoLuongGiuCho=SoLuongGiuCho+? WHERE MaPhuTung=? AND HoatDong=1 AND SoLuongTon-SoLuongGiuCho>=?",
                            dong.soLuong(), dong.phuTung().getMaPhuTung(), dong.soLuong()) != 1) {
                        throw new IllegalStateException("Tồn khả dụng của " + dong.phuTung().getTenPhuTung() + " vừa thay đổi; tải lại trước khi chốt.");
                    }
                }
                ChiTietBaoGia dong = new ChiTietBaoGia(null, null, ps.dichVu(), null, ps.dichVu().getTenDichVu(), ps.dichVu().getDonViTinh(),
                        1, ps.giaCong(), true, ps.dichVu().getThueSuatVAT());
                LocalDateTime han = new BaoGiaDAO().phanCong(c, ps.phieu().getMaPhieuSC(), dong, ps.soPhut(), LocalDateTime.now(), phanCong, ps.maPhatSinh());
                ghi(c, "UPDATE dbo.PhieuSuaChua "
                        + "SET TrangThai=CASE WHEN EXISTS (SELECT 1 FROM dbo.ChiTietSuaChua "
                        + "WHERE MaPhieuSC=? AND TrangThaiSua='CAN_SUA_LAI') THEN 'CAN_SUA_LAI' ELSE 'DANG_SUA' END,"
                        + "ThoiDiemHoanTat=NULL,"
                        + "HanHoanThanh=CASE WHEN HanHoanThanh<? THEN ? ELSE HanHoanThanh END "
                        + "WHERE MaPhieuSC=?",
                        ps.phieu().getMaPhieuSC(), Timestamp.valueOf(han), Timestamp.valueOf(han),
                        ps.phieu().getMaPhieuSC());
                ghi(c, "UPDATE dbo.PhieuTiepNhan SET TrangThaiHoSo='DANG_SUA_CHUA' WHERE MaPhieu=?", ps.phieu().getPhieuTiepNhan().getMaPhieu());
            }
            ghi(c, "UPDATE dbo.DeXuatPhatSinh SET TrangThai=?,ThoiDiemXacNhan=SYSDATETIME() WHERE MaPhatSinh=?",
                    dongY ? "DA_DONG_Y" : "TU_CHOI", ps.maPhatSinh());
            // Lưu bằng chứng vào lịch sử thông báo đã đọc; giữ nguyên đề xuất kể cả khi đủ 1000 ký tự.
            new ThongBaoDAO().taoThongBao(c, SessionNguoiDung.getMaNhanVien(), "Phản hồi khách về phát sinh", chungCu.trim(), "PHAT_SINH", ps.maPhatSinh());
            ghi(c, "UPDATE dbo.ThongBao SET DaDoc=1 WHERE NguoiNhan=? AND Loai='PHAT_SINH' AND MaLienKet=?", SessionNguoiDung.getMaNhanVien(), ps.maPhatSinh());
            if (!dongY) {
            moKhoaNghiemThu(c, ps);
        }
        });
        return dongY ? "Đã thêm hạng mục phát sinh vào lệnh " + cu.phieu().getMaPhieuSC()
                + ".\n" + String.join("\n", phanCong)
                + "\nThợ nhận việc tại mục Sửa chữa; phiếu kiểm tra/báo giá gốc được giữ nguyên."
                : "Đã ghi nhận khách từ chối; không thêm hạng mục hoặc giữ vật tư.";
    }

    /** Đọc người báo và kết quả phân công thực tế, không dự đoán người nhận trên giao diện. */
    public String thongTinXuLy(String ma) throws SQLException {
        quyen();
        try (Connection c = ConnectDB.getInstance().moKetNoiDocNganHan();
             PreparedStatement p = c.prepareStatement("""
                SELECT bao.HoTen AS NguoiBao,ct.MaChiTietSC,tho.HoTen AS NguoiNhan,
                    ct.TrangThaiPhanCong,ct.ThoiDiemDuKienBatDau
                FROM dbo.DeXuatPhatSinh ps
                JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC=ps.MaPhieuSC
                JOIN dbo.PhieuTiepNhan tn ON tn.MaPhieu=sc.MaPhieuTiepNhan
                JOIN dbo.NhanVien bao ON bao.MaNhanVien=ps.NguoiBao
                LEFT JOIN dbo.ChiTietSuaChua ct ON ct.MaPhatSinh=ps.MaPhatSinh
                LEFT JOIN dbo.NhanVien tho ON tho.MaNhanVien=ct.MaThoThucHien
                WHERE ps.MaPhatSinh=? AND tn.MaNhanVienKiemTra=? AND ps.LoaiPhatSinh='TRONG_SUA_CHUA'
                """)) {
            p.setString(1, ma); p.setString(2, SessionNguoiDung.getMaNhanVien());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) {
            throw new IllegalStateException("Không tìm thấy phát sinh thuộc hồ sơ bạn phụ trách.");
        }
                String ketQua = "Thợ báo phát sinh: " + r.getNString("NguoiBao");
                if (r.getString("MaChiTietSC") != null) {
                    ketQua += " · Hạng mục " + r.getString("MaChiTietSC") + " · Người nhận: " + r.getNString("NguoiNhan")
                            + ("HANG_CHO".equals(r.getString("TrangThaiPhanCong")) ? " · Đang xếp hàng chờ" : " · Đã giao")
                            + (r.getTimestamp("ThoiDiemDuKienBatDau") == null ? "" : " · Bắt đầu dự kiến: "
                                    + r.getTimestamp("ThoiDiemDuKienBatDau").toLocalDateTime()
                                            .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
                }
                return ketQua;
            }
        }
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

    private void kiemTraDanhMuc(Connection c, DichVu dv, List<VatTuPhatSinh> vatTu) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT MaKyNang,ThueSuatVAT FROM dbo.DichVu WITH(UPDLOCK,HOLDLOCK) WHERE MaDichVu=? AND HoatDong=1")) {
            p.setString(1, dv.getMaDichVu());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next() || !Objects.equals(r.getString(1), dv.getKyNang().getMaKyNang())) {
                    throw new IllegalStateException("Dịch vụ/kỹ năng đã thay đổi; tải lại danh mục.");
                }
                if (dv.getThueSuatVAT() != DocThueSuatVAT.doc(r, 2)) {
                    throw new IllegalStateException("VAT dịch vụ vừa thay đổi; mở lại để đối chiếu.");
                }
            }
        }
        for (VatTuPhatSinh dong : vatTu) {
            PhuTung vt = dong.phuTung();
            try (PreparedStatement p = c.prepareStatement("SELECT DonViTinh,SoLuongTon-SoLuongGiuCho,ThueSuatVAT FROM dbo.PhuTung WITH(UPDLOCK,HOLDLOCK) WHERE MaPhuTung=? AND HoatDong=1")) {
                p.setString(1, vt.getMaPhuTung());
                try (ResultSet r = p.executeQuery()) {
                    if (!r.next()) {
                        throw new IllegalStateException("Vật tư không còn hoạt động.");
                    }
                    if (!Objects.equals(vt.getDonViTinh(), r.getNString(1))) {
                        throw new IllegalStateException("Đơn vị vật tư đã đổi; chọn lại vật tư.");
                    }
                    if (vt.getThueSuatVAT() != DocThueSuatVAT.doc(r, 3)) {
                        throw new IllegalStateException("VAT vật tư vừa thay đổi; mở lại để đối chiếu.");
                    }
                    if (dong.soLuong() > r.getDouble(2)) {
                        throw new IllegalStateException(vt.getTenPhuTung() + " không đủ. Tồn khả dụng: " + r.getDouble(2) + " " + vt.getDonViTinh() + ".");
                    }
                }
            }
        }
    }

    private void giaoDich(HoSoPhatSinh cu, ThaoTac thaoTac) throws SQLException {
        quyen();
        if (cu == null) {
        throw new IllegalArgumentException("Chưa mở đề xuất phát sinh.");
    }
        try (Connection c = ConnectDB.getInstance().moKetNoiGiaoDich()) {
            c.setAutoCommit(false);
            try {
                HoSoPhatSinh nguon = lay(c, cu.maPhatSinh());
                if (!Objects.equals(nguon.phieu().getMaPhieuSC(), cu.phieu().getMaPhieuSC())) {
                    throw new IllegalStateException("Đề xuất không thuộc lệnh sửa đã mở.");
                }
                // Cùng thứ tự khóa với thợ: nhân viên, lệnh sửa, sau đó đề xuất.
                try (PreparedStatement p = c.prepareStatement("SELECT MaNhanVien FROM dbo.NhanVien WITH(UPDLOCK,HOLDLOCK) ORDER BY MaNhanVien"); ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    r.getString(1);
                }
            }
                try (PreparedStatement p = c.prepareStatement("SELECT TrangThai FROM dbo.PhieuSuaChua WITH(UPDLOCK,HOLDLOCK) WHERE MaPhieuSC=?")) {
                    p.setString(1, nguon.phieu().getMaPhieuSC());
                    try (ResultSet r = p.executeQuery()) {
                        if (!r.next() || !(List.of("DANG_SUA", "CAN_SUA_LAI", "CHO_NGHIEM_THU").contains(r.getString(1)))) {
                        throw new IllegalStateException("Lệnh sửa đã chuyển bước; không thể xử lý phát sinh.");
                    }
                    }
                }
                try (PreparedStatement p = c.prepareStatement("SELECT MaPhatSinh FROM dbo.DeXuatPhatSinh WITH(UPDLOCK,HOLDLOCK) WHERE MaPhatSinh=?")) {
                    p.setString(1, cu.maPhatSinh()); try (ResultSet r = p.executeQuery()) {
                    if (!r.next()) {
                        throw new IllegalStateException("Đề xuất không tồn tại.");
                    }
                }
                }
                HoSoPhatSinh moi = lay(c, cu.maPhatSinh());
                if (!"CHO_KHACH_DUYET".equals(moi.trangThai()) || !cungBanChup(cu, moi)) {
                throw new IllegalStateException("Đề xuất vừa thay đổi hoặc đã chốt; mở lại để đối chiếu.");
            }
                try (PreparedStatement p = c.prepareStatement("SELECT MaHoaDon FROM dbo.HoaDon WITH(UPDLOCK,HOLDLOCK) WHERE MaPhieuSC=?")) {
                    p.setString(1, moi.phieu().getMaPhieuSC()); try (ResultSet r = p.executeQuery()) {
                    if (r.next()) {
                        throw new IllegalStateException("Đã có hóa đơn; không sửa giá hoặc thêm hạng mục vào lệnh này.");
                    }
                }
                }
                thaoTac.chay(c, moi); c.commit();
            } catch (SQLException | RuntimeException ex) {
            c.rollback(); throw ex;
        }
        }
    }

    private boolean cungBanChup(HoSoPhatSinh a, HoSoPhatSinh b) {
        return Objects.equals(a.dichVu(), b.dichVu()) && Objects.equals(a.vatTu(), b.vatTu())
                && Objects.equals(a.phieu().getMaPhieuSC(), b.phieu().getMaPhieuSC())
                && a.soLuong() == b.soLuong() && a.giaCong() == b.giaCong() && a.giaVatTu() == b.giaVatTu()
                && a.soPhut() == b.soPhut() && Objects.equals(a.deXuat(), b.deXuat())
                && a.danhSachVatTu().equals(b.danhSachVatTu()) && cungVAT(a, b);
    }

    /** VAT phát sinh là giá danh mục đang xem, không phải snapshot lưu trên đề xuất. */
    private boolean cungVAT(HoSoPhatSinh a, HoSoPhatSinh b) {
        if (a.dichVu() != null && a.dichVu().getThueSuatVAT() != b.dichVu().getThueSuatVAT()) { return false; }
        if (a.vatTu() != null && a.vatTu().getThueSuatVAT() != b.vatTu().getThueSuatVAT()) { return false; }
        for (int i = 0; i < a.danhSachVatTu().size(); i++) {
            if (a.danhSachVatTu().get(i).phuTung().getThueSuatVAT()
                    != b.danhSachVatTu().get(i).phuTung().getThueSuatVAT()) { return false; }
        }
        return true;
    }

    private void quyen() {
        if (!"NHAN_VIEN_KIEM_TRA".equals(SessionNguoiDung.getVaiTro())) {
        throw new SecurityException("Chỉ nhân viên kiểm tra được xử lý phát sinh.");
    }
    }

    private int ghi(Connection c, String sql, Object... giaTri) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(sql)) {
            for (int i = 0; i < giaTri.length; i++) {
            p.setObject(i + 1, giaTri[i]);
        }
            return p.executeUpdate();
        }
    }

    @FunctionalInterface
    private interface ThaoTac {
    void chay(Connection c, HoSoPhatSinh ps) throws SQLException;
}
}
