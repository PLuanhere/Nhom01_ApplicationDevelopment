import dao.BaoGiaDAO;
import dao.PhatSinhDAO;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.KyNang;
import entity.NhanVien;
import entity.PhuTung;
import entity.TaiKhoan;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import session.SessionNguoiDung;
import ui.screen.kiemtra.BaoGiaPanel;
import ui.screen.kiemtra.GiaoDienBaoGia;

/** Isolated quote VAT UI/DAO smoke; JDBC proxies never open a database. */
public final class VatQuoteSmoke {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        TaiKhoan tk = new TaiKhoan(); tk.setNhanVien(new NhanVien("NV004", "Kiểm tra"));
        tk.setVaiTro("NHAN_VIEN_KIEM_TRA"); SessionNguoiDung.dangNhap(tk);
        try {
            kiemTraGhiChuKhach();
            kiemTraDocSnapshot();
            kiemTraPhanCong();
            kiemTraPhatSinh();
            SwingUtilities.invokeAndWait(() -> {
                try { kiemTraUI(); } catch (Exception ex) { throw new AssertionError(ex); }
            });
        } finally { SessionNguoiDung.dangXuat(); }
        System.out.println("PASS VatQuoteSmoke: " + assertions + " assertions (fake JDBC/headless, no DB)");
    }

    private static void kiemTraGhiChuKhach() throws Exception {
        BaoGiaDAO dao = new BaoGiaDAO();
        for (String note : new String[] {null, "", "   ", "Khách đã xác nhận qua điện thoại"}) {
            Object normalized = goi(dao, "chuanHoaGhiChuKhach", new Class<?>[] {String.class}, note);
            check((note == null ? "" : note.trim()).equals(normalized),
                    "Approval/rejection accepts absent note and preserves existing note");
        }
        try {
            goi(dao, "chuanHoaGhiChuKhach", new Class<?>[] {String.class}, "x".repeat(1001));
            throw new AssertionError("Oversized note accepted");
        } catch (java.lang.reflect.InvocationTargetException ex) {
            check(ex.getCause() instanceof IllegalArgumentException, "Note length limit preserved");
        }
        // Đi qua validation phản hồi nhưng dừng trước JDBC vì không có đề xuất.
        for (boolean agree : new boolean[] {true, false}) {
            for (String response : new String[] {null, "", "   "}) {
                try {
                    new PhatSinhDAO().quyetDinh(null, agree, response);
                    throw new AssertionError("Missing supplement must be rejected");
                } catch (IllegalArgumentException ex) {
                    check("Chưa mở đề xuất phát sinh.".equals(ex.getMessage()),
                            "Supplement approval/rejection no longer requires removed response input");
                }
            }
        }
        try {
            new PhatSinhDAO().quyetDinh(null, true, "x".repeat(401));
            throw new AssertionError("Oversized supplement response accepted");
        } catch (IllegalArgumentException ex) {
            check(ex.getMessage().contains("400"), "Supplement response length limit preserved before JDBC");
        }
    }

    private static DichVu dichVu() {
        return new DichVu("DV001", "Dịch vụ", "Nhóm", new KyNang("KN001", "Kỹ năng", ""),
                "Lần", 100000, 30, "", true, 8250L);
    }

    private static void kiemTraUI() throws Exception {
        BaoGiaPanel panel = new BaoGiaPanel(() -> { });
        DichVu dv = dichVu();
        @SuppressWarnings("unchecked") JComboBox<DichVu> combo = (JComboBox<DichVu>) lay(panel, "cmbDichVu");
        combo.addItem(dv); gan(panel, "dangNhapGia", true);
        goi(panel, "themDichVu", new Class<?>[0]);
        @SuppressWarnings("unchecked") List<ChiTietBaoGia> dong = (List<ChiTietBaoGia>) lay(panel, "cacDong");
        check(dong.get(0).getThueSuatVAT() == 8250L, "New service copies catalog VAT");
        dv.setThueSuatVAT(10000L);
        ChiTietBaoGia doi = (ChiTietBaoGia) goi(panel, "voiSoLuong", new Class<?>[] {ChiTietBaoGia.class, double.class}, dong.get(0), 2.0);
        check(doi.getThueSuatVAT() == 8250L, "Quantity preserves historical rate");
        check(doi.getThanhTien() == 216500, "Quantity recomputes gross using preserved rate");
        dong.set(0, doi);
        PhuTung pt = new PhuTung(); pt.setMaPhuTung("PT001"); pt.setTenPhuTung("Dầu"); pt.setDonViTinh("lít");
        pt.setThueSuatVAT(10000L);
        ChiTietBaoGia vatTu = new ChiTietBaoGia("PT", null, dv, pt, "Dầu", "lít", 0.5, 101, false, pt.getThueSuatVAT());
        dong.add(vatTu); pt.setThueSuatVAT(0L);
        check(vatTu.getTienTruocThue() == 51 && vatTu.getTienVAT() == 5 && vatTu.getThanhTien() == 56, "Fractional rounding per row");
        goi(panel, "veDong", new Class<?>[0]);
        JTable table = (JTable) lay(panel, "tblDong");
        check(table.getColumnCount() == 9, "Read-only row VAT column added");
        check(!table.getModel().isCellEditable(0, 7), "VAT not globally/row editable");
        check(table.getModel().getColumnName(6).contains("chưa VAT"), "Unit price pre-tax label");
        check("8.25%".equals(table.getModel().getValueAt(0, 7)), "Exact decimal VAT displayed");
        table.getModel().setValueAt(3.0, 0, 4);
        check(dong.get(0).getThanhTien() == 324750, "Quantity event updates inclusive money");
        check(GiaoDienBaoGia.tien(324750).equals(table.getModel().getValueAt(0, 8)), "Quantity event updates correct gross column");
        JLabel total = (JLabel) lay(panel, "lblTong");
        check(total.getText().contains(GiaoDienBaoGia.tien(24755)), "Mixed VAT summary aggregates rounded VAT");
        doi = dong.get(0); doi.setMaChiTiet("DV");
        gan(panel, "dangNhapGia", false);
        @SuppressWarnings("unchecked") Set<String> selected = (Set<String>) lay(panel, "duocChon");
        selected.add("DV"); goi(panel, "capNhatTong", new Class<?>[0]);
        check(total.getText().contains(GiaoDienBaoGia.tien(300000)) && total.getText().contains(GiaoDienBaoGia.tien(324750)), "Partial approval totals only selected rows");
        BaoGiaDAO.kiemTraLuaChon(dong, Set.of("DV"));
        check(GiaoDienBaoGia.tongTien(List.of()).contains(GiaoDienBaoGia.tien(0)), "Empty selection zero summary");
        PhatSinhDAO.kiemTraGia(dv, pt, 1, 100000, 500, 30);
    }

    private static void kiemTraDocSnapshot() throws Exception {
        Map<Object, Object> header = new HashMap<>();
        for (String name : List.of("MaKH", "HoTen", "SoDienThoai", "MaXe", "BienSo", "HangXe", "Model", "MaPhieu",
                "TinhTrangBanDau", "TaiSanGuiKem", "YeuCauKhachHang", "MaBaoCao", "NguoiKiemTra", "KetLuanChung", "NguoiLap")) { header.put(name, name); }
        header.put("SoKm", 100L); header.put("ThoiGianNhan", Timestamp.valueOf("2026-12-07 08:00:00"));
        header.put("MaBaoGiaGoc", "BG-0001"); header.put("PhienBan", 1); header.put("ThoiGianDuKienPhut", 30);
        header.put("NgayLap", Timestamp.valueOf("2026-12-07 08:00:00")); header.put("TrangThai", "CHO_KHACH_DUYET");
        Map<Object, Object> detail = new HashMap<>();
        detail.put("MaChiTietBG", "CTBG-0001"); detail.put("MaDichVu", "DV001"); detail.put("MaKyNangYeuCau", "KN001");
        detail.put("TenDichVu", "Tên hiện tại"); detail.put("TenHangMuc", "Tên snapshot"); detail.put("DonViTinh", "Lần");
        detail.put("SoLuong", 2.0); detail.put("DonGia", 100000L); detail.put("DaChon", true);
        detail.put("ThoiGianDuKienPhut", 30); detail.put("ThueSuatVAT", 8250L);
        List<String> queries = new ArrayList<>();
        Connection c = ketNoi((sql, params) -> {
            queries.add(sql);
            return sql.contains("FROM dbo.ChiTietBaoGia") ? List.of(detail) : List.of(header);
        }, new ArrayList<>());
        BaoGia bg = (BaoGia) goi(new BaoGiaDAO(), "docBaoGia", new Class<?>[] {Connection.class, String.class}, c, "BG-0001-V1");
        check(bg.getChiTiet().get(0).getThueSuatVAT() == 8250L, "DAO reads quote snapshot decimal");
        check(bg.getTongTien() == 216500, "DAO read total includes historical VAT");
        check(queries.get(1).contains("ct.ThueSuatVAT") && !queries.get(1).contains("d.ThueSuatVAT"), "History never revalues from catalog VAT");
        check("Tên snapshot".equals(bg.getChiTiet().get(0).getTenHangMuc()), "Read preserves historical name");
        // Danh mục thay giá/VAT/tên giữa hai lần đọc; snapshot ct không thay đổi.
        detail.put("CatalogDonGia", 900000L); detail.put("CatalogVAT", 10000L);
        detail.put("TenDichVu", "Tên danh mục mới");
        BaoGia reread = (BaoGia) goi(new BaoGiaDAO(), "docBaoGia", new Class<?>[] {Connection.class, String.class}, c, "BG-0001-V1");
        check(reread.getTongTien() == 216500 && reread.getChiTiet().get(0).getDonGia() == 100000
                && reread.getChiTiet().get(0).getThueSuatVAT() == 8250L,
                "Catalog changes do not replace saved quote price/VAT on reread");
        check(!queries.get(3).contains("d.DonGia") && !queries.get(3).contains("d.ThueSuatVAT"),
                "Quote reread SQL excludes current catalog monetary fields");
        BaoGia changed = new BaoGia(bg.getMaBaoGia(), bg.getMaBaoGiaGoc(), 1, bg.getBaoCaoKiemTra(), bg.getPhieuTiepNhan(),
                bg.getNguoiLap(), 30, bg.getNgayLap(), bg.getTrangThai(), null, "");
        ChiTietBaoGia ct = bg.getChiTiet().get(0);
        changed.themChiTiet(new ChiTietBaoGia(ct.getMaChiTiet(), changed, ct.getDichVu(), null, ct.getTenHangMuc(),
                ct.getDonViTinh(), 2, 100000, true, 10000L));
        check(!(Boolean) goi(new BaoGiaDAO(), "cungNoiDung", new Class<?>[] {BaoGia.class, BaoGia.class}, bg, changed), "Optimistic quote comparison detects VAT-only change");
    }

    private static void kiemTraPhanCong() throws Exception {
        List<Map<Integer, Object>> inserts = new ArrayList<>();
        Connection c = ketNoi((sql, params) -> {
            if (sql.contains("SELECT n.MaNhanVien")) { return List.of(Map.of(1, "NV006", 2, "Thợ")); }
            if (sql.contains("SELECT MAX(")) { return List.of(Map.of(1, 0L)); }
            return List.of();
        }, inserts);
        DichVu dv = dichVu();
        ChiTietBaoGia ct = new ChiTietBaoGia(null, null, dv, null, "Dịch vụ", "Lần", 2, 100000, true, dv.getThueSuatVAT());
        goi(new BaoGiaDAO(), "phanCong", new Class<?>[] {Connection.class, String.class, ChiTietBaoGia.class, int.class, LocalDateTime.class, List.class, String.class},
                c, "SC-0001", ct, 60, LocalDateTime.of(2026, 12, 7, 8, 0), new ArrayList<String>(), "PS-0001");
        check(((Number) inserts.get(0).get(6)).longValue() == 200000, "Repair DonGiaCong receives base, not 216500 gross");
        check("PS-0001".equals(inserts.get(0).get(12)), "Supplement assignment link preserved");
    }

    private static void kiemTraPhatSinh() throws Exception {
        Map<Object, Object> row = new HashMap<>();
        for (String key : List.of("MaPhieuTiepNhan", "MaPhieuSC", "MaPhatSinh", "MaDichVu", "MaKyNang", "MaPhuTung")) { row.put(key, key); }
        row.put("TenDichVu", "Công"); row.put("DonViDV", "Lần"); row.put("TenPhuTung", "Dầu"); row.put("DonViVT", "lít");
        row.put("VATDichVu", 8250L); row.put("VATVatTu", 10000L);
        row.put("SoLuong", 0.5); row.put("GiaCongDuKien", 100000L); row.put("DonGiaVatTuDuKien", 101L);
        row.put("ThoiGianThemPhut", 30); row.put("TrangThai", "CHO_KHACH_DUYET");
        row.put("ThoiDiemBao", Timestamp.valueOf("2026-12-07 08:00:00"));
        PhatSinhDAO dao = new PhatSinhDAO(); ResultSet result = tapKetQua(List.of(row)); result.next();
        HoSoPhatSinh base = (HoSoPhatSinh) goi(dao, "doc", new Class<?>[] {ResultSet.class}, result);
        check(base.dichVu().getThueSuatVAT() == 8250L, "Supplement service reads current catalog rate");
        check(base.vatTu().getThueSuatVAT() == 10000L, "Legacy supplement part reads current catalog rate");
        Map<Object, Object> part = new HashMap<>(); part.put("MaPhuTung", "PT001"); part.put("TenPhuTung", "Dầu");
        part.put("DonViTinh", "lít"); part.put("SoLuong", 0.5); part.put("DonGia", 101L); part.put("ThueSuatVAT", 10000L);
        List<String> queries = new ArrayList<>();
        Connection c = ketNoi((sql, params) -> { queries.add(sql); return List.of(part); }, new ArrayList<>());
        HoSoPhatSinh loaded = (HoSoPhatSinh) goi(dao, "ganVatTu", new Class<?>[] {Connection.class, HoSoPhatSinh.class}, c, base);
        check(loaded.danhSachVatTu().get(0).phuTung().getThueSuatVAT() == 10000L, "Multiple parts load current rate");
        check(queries.get(0).contains("pt.ThueSuatVAT") && !queries.get(0).contains("ct.ThueSuatVAT"), "No assumed VAT on proposal detail");
        check(loaded.tongTien() == 100051, "Persisted supplement quote money remains pre-tax");
        row.put("VATDichVu", 10000L); ResultSet changedResult = tapKetQua(List.of(row)); changedResult.next();
        HoSoPhatSinh changed = (HoSoPhatSinh) goi(dao, "doc", new Class<?>[] {ResultSet.class}, changedResult);
        check(!(Boolean) goi(dao, "cungBanChup", new Class<?>[] {HoSoPhatSinh.class, HoSoPhatSinh.class}, base, changed), "Pending supplement detects catalog VAT change before confirmation");
    }

    private interface DocSQL { List<Map<Object, Object>> doc(String sql, Map<Integer, Object> params); }

    private static Connection ketNoi(DocSQL data, List<Map<Integer, Object>> inserts) {
        return (Connection) Proxy.newProxyInstance(VatQuoteSmoke.class.getClassLoader(), new Class<?>[] {Connection.class}, (proxy, method, args) -> {
            if (method.getName().equals("prepareStatement")) {
                String sql = (String) args[0]; Map<Integer, Object> params = new HashMap<>();
                return Proxy.newProxyInstance(VatQuoteSmoke.class.getClassLoader(), new Class<?>[] {PreparedStatement.class}, (p, m, a) -> {
                    if (m.getName().startsWith("set")) { params.put((Integer) a[0], a[1]); return null; }
                    if (m.getName().equals("executeQuery")) { return tapKetQua(data.doc(sql, params)); }
                    if (m.getName().equals("executeUpdate")) { if (sql.startsWith("INSERT dbo.ChiTietSuaChua")) { inserts.add(new HashMap<>(params)); } return 1; }
                    if (m.getName().equals("close")) { return null; }
                    throw new AssertionError("Unexpected JDBC statement call " + m.getName());
                });
            }
            if (method.getName().equals("close")) { return null; }
            throw new AssertionError("Unexpected JDBC connection call " + method.getName());
        });
    }

    private static ResultSet tapKetQua(List<Map<Object, Object>> rows) {
        int[] row = {-1}; boolean[] wasNull = {false};
        List<Object> columns = rows.isEmpty() ? List.of() : new ArrayList<>(rows.get(0).keySet());
        return (ResultSet) Proxy.newProxyInstance(VatQuoteSmoke.class.getClassLoader(), new Class<?>[] {ResultSet.class}, (p, m, a) -> {
            if (m.getName().equals("next")) { return ++row[0] < rows.size(); }
            if (m.getName().equals("close")) { return null; }
            if (m.getName().equals("wasNull")) { return wasNull[0]; }
            if (m.getName().equals("findColumn")) { return columns.indexOf(a[0]) + 1; }
            if (m.getName().equals("getMetaData")) {
                return Proxy.newProxyInstance(VatQuoteSmoke.class.getClassLoader(),
                        new Class<?>[] {java.sql.ResultSetMetaData.class}, (mp, mm, ma) -> {
                            if (mm.getName().equals("getColumnType")) return java.sql.Types.BIGINT;
                            throw new AssertionError("Unexpected metadata " + mm.getName());
                        });
            }
            Object key = a[0];
            if (key instanceof Integer && !rows.get(row[0]).containsKey(key)) {
                key = columns.get((Integer) key - 1);
            }
            Object value = rows.get(row[0]).get(key); wasNull[0] = value == null;
            return switch (m.getName()) {
                case "getLong" -> value == null ? 0L : ((Number) value).longValue();
                case "getInt" -> value == null ? 0 : ((Number) value).intValue();
                case "getDouble" -> value == null ? 0.0 : ((Number) value).doubleValue();
                case "getBoolean" -> value != null && (Boolean) value;
                case "getString", "getNString", "getTimestamp" -> value;
                default -> throw new AssertionError("Unexpected JDBC result call " + m.getName());
            };
        });
    }

    private static Object lay(Object o, String name) throws Exception { Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    private static void gan(Object o, String name, Object value) throws Exception { Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); f.set(o, value); }
    private static Object goi(Object o, String name, Class<?>[] types, Object... args) throws Exception {
        Method method = o.getClass().getDeclaredMethod(name, types); method.setAccessible(true); return method.invoke(o, args);
    }
    private static void check(boolean value, String message) { if (!value) { throw new AssertionError(message); } assertions++; }
}