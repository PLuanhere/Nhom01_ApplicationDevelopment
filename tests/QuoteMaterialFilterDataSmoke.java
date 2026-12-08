import dao.BaoGiaDAO;
import dao.PhatSinhDAO;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.HoSoPhatSinh;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Exercises real DAO readers with JDBC proxies; never opens or writes a database. */
public final class QuoteMaterialFilterDataSmoke {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        Map<String, Object> header = new HashMap<>();
        header.put("MaPhieu", "PTN-TIM");
        header.put("MaBaoGiaGoc", "BG-TIM");
        header.put("PhienBan", 1);
        header.put("NguoiLap", "NV-TIM");
        header.put("NguoiKiemTra", "NV-TIM");
        header.put("ThoiGianDuKienPhut", 30);
        header.put("TrangThai", "CHO_KHACH_DUYET");
        header.put("NgayLap", Timestamp.valueOf("2026-12-08 08:00:00"));
        header.put("ThoiGianNhan", Timestamp.valueOf("2026-12-08 07:00:00"));
        Map<String, Object> material = new HashMap<>();
        material.put("MaChiTietBG", "CT-TIM");
        material.put("MaPhuTung", "PT-TIM");
        material.put("TenHangMuc", "Tên snapshot cũ");
        material.put("TenPhuTung", "Tên danh mục mới");
        material.put("LoaiSanPham", "Dầu nhớt");
        material.put("HangSanXuat", "Toyota");
        material.put("DonViTinh", "lít");
        material.put("SoLuong", 0.5);
        material.put("DonGia", 101L);
        material.put("DaChon", true);
        material.put("ThueSuatVAT", 8250L);
        material.put("MaDichVu", "DV-TIM");
        material.put("TenDichVu", "Dịch vụ danh mục");
        material.put("NhomDichVu", "Bảo dưỡng");
        List<String> queries = new ArrayList<>();
        Connection connection = connection(header, material, queries);
        BaoGia quote = (BaoGia) call(new BaoGiaDAO(), "docBaoGia", new Class<?>[] {Connection.class, String.class}, connection, "BG-TIM-V1");
        ChiTietBaoGia row = quote.getChiTiet().get(0);
        check(row.getPhuTung().getLoaiSanPham().equals("Dầu nhớt") && row.getPhuTung().getHangSanXuat().equals("Toyota"),
                "Saved quotation loads material classification and brand");
        check(queries.get(1).contains("p.LoaiSanPham,p.HangSanXuat"), "Saved quotation SELECT includes filter metadata");
        check(row.getTenHangMuc().equals("Tên snapshot cũ") && row.getDonGia() == 101 && row.getThueSuatVAT() == 8250,
                "Additional catalog fields never replace historical quote snapshots");
        check(row.getThanhTien() == 55, "Historical quantity, rounding and VAT remain unchanged");
        check(row.getDichVu().getNhomDichVu().equals("Bảo dưỡng") && queries.get(1).contains("d.NhomDichVu"),
                "Saved quotation loads service group without replacing money snapshots");

        Map<String, Object> supplement = new HashMap<>();
        supplement.put("MaPhatSinh", "PS-TIM");
        supplement.put("MaPhieuSC", "SC-TIM");
        supplement.put("MaPhieuTiepNhan", "PTN-TIM");
        supplement.put("MaPhuTung", "PT-TIM");
        supplement.put("TenPhuTung", "Dầu");
        supplement.put("DonViVT", "lít");
        supplement.put("LoaiSanPham", "Dầu nhớt");
        supplement.put("HangSanXuat", "Toyota");
        supplement.put("VATVatTu", 10000L);
        supplement.put("MaDichVu", "DV-TIM");
        supplement.put("TenDichVu", "Dịch vụ danh mục");
        supplement.put("NhomDichVu", "Bảo dưỡng");
        supplement.put("MaKyNang", "KN-TIM");
        supplement.put("DonViDV", "Lần");
        supplement.put("VATDichVu", 8250L);
        supplement.put("ThoiDiemBao", Timestamp.valueOf("2026-12-08 08:00:00"));
        ResultSet result = result(supplement);
        result.next();
        HoSoPhatSinh proposal = (HoSoPhatSinh) call(new PhatSinhDAO(), "doc", new Class<?>[] {ResultSet.class}, result);
        check(proposal.dichVu().getNhomDichVu().equals("Bảo dưỡng"), "Supplement loads service group");
        check(proposal.vatTu().getLoaiSanPham().equals("Dầu nhớt") && proposal.vatTu().getHangSanXuat().equals("Toyota"),
                "Legacy supplement material loads filter metadata");
        HoSoPhatSinh loaded = (HoSoPhatSinh) call(new PhatSinhDAO(), "ganVatTu",
                new Class<?>[] {Connection.class, HoSoPhatSinh.class}, connection, proposal);
        check(loaded.danhSachVatTu().get(0).phuTung().getHangSanXuat().equals("Toyota")
                        && loaded.danhSachVatTu().get(0).phuTung().getLoaiSanPham().equals("Dầu nhớt"),
                "Multi-material supplement loads filter metadata");
        check(queries.get(2).contains("pt.LoaiSanPham,pt.HangSanXuat"), "Supplement SELECT includes filter metadata");
        material.remove("LoaiSanPham");
        material.remove("HangSanXuat");
        BaoGia legacy = (BaoGia) call(new BaoGiaDAO(), "docBaoGia", new Class<?>[] {Connection.class, String.class}, connection, "BG-TIM-V1");
        check(legacy.getChiTiet().size() == 1 && legacy.getChiTiet().get(0).getPhuTung().getHangSanXuat().isEmpty(),
                "Missing metadata from left join does not lose historical material");
        System.out.println("PASS QuoteMaterialFilterDataSmoke: " + assertions + " assertions; JDBC proxies, no DB");
    }

    private static Connection connection(Map<String, Object> header, Map<String, Object> material, List<String> queries) {
        return (Connection) Proxy.newProxyInstance(QuoteMaterialFilterDataSmoke.class.getClassLoader(), new Class<?>[] {Connection.class}, (p, method, args) -> {
            if (method.getName().equals("prepareStatement")) {
                String sql = (String) args[0];
                queries.add(sql);
                return Proxy.newProxyInstance(QuoteMaterialFilterDataSmoke.class.getClassLoader(), new Class<?>[] {PreparedStatement.class}, (s, m, a) -> {
                    if (m.getName().startsWith("set") || m.getName().equals("close")) return null;
                    if (m.getName().equals("executeQuery")) return result(sql.contains("FROM dbo.BaoGia g") ? header : material);
                    throw new AssertionError("Unexpected statement call: " + m.getName());
                });
            }
            throw new AssertionError("Unexpected connection call: " + method.getName());
        });
    }

    private static ResultSet result(Map<String, Object> data) {
        int[] index = {0};
        boolean[] wasNull = {false};
        List<String> columns = new ArrayList<>(data.keySet());
        return (ResultSet) Proxy.newProxyInstance(QuoteMaterialFilterDataSmoke.class.getClassLoader(), new Class<?>[] {ResultSet.class}, (p, m, args) -> {
            if (m.getName().equals("next")) return index[0]++ == 0;
            if (m.getName().equals("close")) return null;
            if (m.getName().equals("wasNull")) return wasNull[0];
            if (m.getName().equals("findColumn")) return columns.indexOf(args[0]) + 1;
            if (m.getName().equals("getMetaData")) return Proxy.newProxyInstance(QuoteMaterialFilterDataSmoke.class.getClassLoader(),
                    new Class<?>[] {ResultSetMetaData.class}, (md, mm, ma) -> {
                        if (mm.getName().equals("getColumnType")) return Types.BIGINT;
                        throw new AssertionError("Unexpected metadata call: " + mm.getName());
                    });
            Object key = args[0] instanceof Integer ? columns.get((Integer) args[0] - 1) : args[0];
            Object value = data.get(key);
            wasNull[0] = value == null;
            return switch (m.getName()) {
                case "getLong" -> value == null ? 0L : ((Number) value).longValue();
                case "getInt" -> value == null ? 0 : ((Number) value).intValue();
                case "getDouble" -> value == null ? 0.0 : ((Number) value).doubleValue();
                case "getBoolean" -> value != null && (Boolean) value;
                case "getString", "getNString", "getTimestamp" -> value;
                default -> throw new AssertionError("Unexpected result call: " + m.getName());
            };
        });
    }

    private static Object call(Object target, String name, Class<?>[] types, Object... args) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(target, args);
    }
    private static void check(boolean value, String message) {
        assertions++;
        if (!value) throw new AssertionError(message);
    }
}