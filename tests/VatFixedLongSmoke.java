import connectDB.ConnectDB;
import entity.ChiTietNhapKho;
import entity.HoSoPhatSinh;
import entity.PhieuNhapKho;
import entity.PhuTung;
import entity.TinhTienVAT;
import entity.VatTuPhatSinh;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Random;
import utils.DinhDangUtil;

/** Fixed-point regressions; independent integer oracle only in tests, no real DB/GUI/printer. */
public final class VatFixedLongSmoke {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        kiemTraParser();
        kiemTraHoiQuy();
        kiemTraNgauNhien();
        kiemTraJDBC();
        kiemTraNguon();
        System.out.println("PASS VatFixedLongSmoke: " + assertions
                + " assertions, 200000 random cases; independent BigInteger oracle, no DB");
    }

    private static void kiemTraParser() {
        for (long rate = 0; rate <= 100000; rate += 10) {
            String display = TinhTienVAT.dinhDangThueSuat(rate);
            bang(rate, TinhTienVAT.docThueSuat(display), "VAT roundtrip");
            bang(rate, TinhTienVAT.docThueSuat(display.replace('.', ',')), "VAT comma roundtrip");
        }
        bang(8250, TinhTienVAT.docThueSuat(" 8,25 "), "8.25% = 8250");
        check("8.25".equals(TinhTienVAT.dinhDangThueSuat(8250)), "display not 8250%");
        check("8.05".equals(TinhTienVAT.dinhDangThueSuat(8050)), "leading fractional zero");
        for (String value : new String[] {null, "", "8.000", "8.001", "100.01", "-1", "+8", "8%", "1e1"}) {
            chan(IllegalArgumentException.class, () -> TinhTienVAT.docThueSuat(value));
        }
        for (String value : List.of("100000", "100.000", "100,000", "100 000")) {
            bang(100000, DinhDangUtil.docTien(value), "strict money grouping");
        }
        bang(Long.MAX_VALUE, DinhDangUtil.docTien("9.223.372.036.854.775.807"), "parse max long");
        for (String value : new String[] {null, "", "1,5", "1.5", "1.000,000", "1 00", "-1", "1e3", "9223372036854775808"}) {
            chan(NumberFormatException.class, () -> DinhDangUtil.docTien(value));
        }
    }

    private static void kiemTraHoiQuy() {
        PhuTung pt = new PhuTung("PT-FIX", "Dầu", "Vật tư", "", "lít", 50, 50,
                100000, 99999.99, 0, "", true, 8250);
        bang(1, TinhTienVAT.soLuongPhanTram(pt.getTonKhaDung()), "stock subtraction canonical");
        bang(15, new ChiTietNhapKho(null, pt, 0.29, 50).getThanhTien(), "warehouse half dong");
        bang(9007199254740993L, new ChiTietNhapKho(null, pt, 1, 9007199254740993L).getThanhTien(),
                "warehouse preserves price beyond 2^53");
        chan(ArithmeticException.class, () -> new ChiTietNhapKho(null, pt, 2, Long.MAX_VALUE).getThanhTien());
        PhieuNhapKho phieu = new PhieuNhapKho();
        phieu.setDanhSachChiTiet(List.of(new ChiTietNhapKho(null, pt, 1, Long.MAX_VALUE),
                new ChiTietNhapKho(null, pt, 1, 1)));
        chan(ArithmeticException.class, phieu::getTongTienNhap);
        HoSoPhatSinh legacy = new HoSoPhatSinh("PS-FIX", null, "Test", "Test", null, null,
                0.29, 0, 0, 1, "DA_DONG_Y", null, 50, false, "", List.of());
        bang(15, legacy.tongTien(), "legacy proposal exact rounding");
        bang(30, TinhTienVAT.soLuongPhanTram(0.1 + 0.2), "binary addition artifact accepted");
        bang(30, TinhTienVAT.soLuongPhanTram(TinhTienVAT.congSoLuong(0.1, 0.2)), "integer quantity sum");
        bang(15, new VatTuPhatSinh(pt, 0.1 + 0.2, 50).thanhTien(), "proposal merge accepts valid quantity");
        for (double qty : new double[] {0.001, 0.30000001, 1.001, 100000000, Double.NaN, Double.POSITIVE_INFINITY, -1}) {
            chan(IllegalArgumentException.class, () -> TinhTienVAT.soLuongPhanTram(qty));
        }
        chan(IllegalArgumentException.class, () -> TinhTienVAT.congSoLuong(99999999.99, 0.01));
        bang(Long.MAX_VALUE, TinhTienVAT.tienTruocThue(1, Long.MAX_VALUE), "long maximum base");
        bang(Long.MAX_VALUE, TinhTienVAT.tienVAT(1, Long.MAX_VALUE, 100000), "tax multiplication avoids overflow");
        bang(760928193040519004L, TinhTienVAT.tienVAT(1, Long.MAX_VALUE, 8250), "max long at 8.25%");
        chan(ArithmeticException.class, () -> TinhTienVAT.tongTien(1, Long.MAX_VALUE, 10));
        bang(8250, TinhTienVAT.tienVAT(1, 100000, 8250), "agreed scale divisor 100000");
        bang(108250, TinhTienVAT.tongTien(1, 100000, 8250), "agreed total");
    }

    private static void kiemTraNgauNhien() {
        Random random = new Random(8250);
        for (int i = 0; i < 100000; i++) {
            long qty = 1 + Math.floorMod(random.nextLong(), TinhTienVAT.SO_LUONG_TOI_DA_PHAN_TRAM);
            long price = i % 2 == 0 ? random.nextLong() & Long.MAX_VALUE : random.nextInt(1000000);
            long rate = random.nextInt(10001) * 10L;
            double quantity = qty / 100.0;
            bang(qty, TinhTienVAT.soLuongPhanTram(quantity), "quantity roundtrip");
            BigInteger base = lamTron(BigInteger.valueOf(qty).multiply(BigInteger.valueOf(price)), 100);
            if (base.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0) {
                chan(ArithmeticException.class, () -> TinhTienVAT.tienTruocThue(quantity, price));
                continue;
            }
            long b = base.longValueExact();
            long tax = lamTron(base.multiply(BigInteger.valueOf(rate)), 100000).longValueExact();
            bang(b, TinhTienVAT.tienTruocThue(quantity, price), "random base");
            bang(tax, TinhTienVAT.tienVAT(quantity, price, rate), "random VAT");
            BigInteger gross = base.add(BigInteger.valueOf(tax));
            if (gross.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0) {
                chan(ArithmeticException.class, () -> TinhTienVAT.tongTien(quantity, price, rate));
            } else {
                bang(gross.longValueExact(), TinhTienVAT.tongTien(quantity, price, rate), "random gross");
            }
        }
        for (int i = 0; i < 100000; i++) {
            long price = random.nextLong() & Long.MAX_VALUE;
            long rate = random.nextInt(10001) * 10L;
            long tax = lamTron(BigInteger.valueOf(price).multiply(BigInteger.valueOf(rate)), 100000).longValueExact();
            bang(tax, TinhTienVAT.tienVAT(1, price, rate), "full-range tax, overflow-safe intermediate");
        }
    }

    private static BigInteger lamTron(BigInteger tu, long mau) {
        return tu.add(BigInteger.valueOf(mau / 2)).divide(BigInteger.valueOf(mau));
    }

    private static void kiemTraJDBC() throws Exception {
        Method read = Class.forName("dao.DocThueSuatVAT").getDeclaredMethod("doc", ResultSet.class, String.class);
        read.setAccessible(true);
        bang(8250, (Long) read.invoke(null, vatResult(Types.BIGINT, 8250L), "ThueSuatVAT"), "JDBC long rate");
        for (Object[] data : new Object[][] {{Types.DECIMAL, 8250L}, {Types.BIGINT, null},
                {Types.BIGINT, -10L}, {Types.BIGINT, 8001L}, {Types.BIGINT, 100010L}}) {
            try {
                read.invoke(null, vatResult((Integer) data[0], (Long) data[1]), "ThueSuatVAT");
                throw new AssertionError("Invalid JDBC rate accepted");
            } catch (InvocationTargetException ex) {
                check(ex.getCause() instanceof SQLException, "JDBC rejects wrong schema/null/range");
            }
        }
        Method guard = ConnectDB.class.getDeclaredMethod("kiemTraKieuVAT", Connection.class);
        guard.setAccessible(true);
        guard.invoke(null, schemaConnection(4));
        check(true, "schema 4 BIGINT columns accepted");
        try {
            guard.invoke(null, schemaConnection(3));
            throw new AssertionError("Old schema accepted");
        } catch (InvocationTargetException ex) {
            check(ex.getCause() instanceof SQLException, "old schema blocked before app uses rate");
        }
    }

    private static ResultSet vatResult(int type, Long rate) {
        ResultSetMetaData meta = (ResultSetMetaData) Proxy.newProxyInstance(VatFixedLongSmoke.class.getClassLoader(),
                new Class<?>[] {ResultSetMetaData.class}, (p, m, a) -> {
                    if (m.getName().equals("getColumnType")) return type;
                    throw new AssertionError(m.getName());
                });
        return (ResultSet) Proxy.newProxyInstance(VatFixedLongSmoke.class.getClassLoader(),
                new Class<?>[] {ResultSet.class}, (p, m, a) -> switch (m.getName()) {
                    case "findColumn" -> 1;
                    case "getMetaData" -> meta;
                    case "getLong" -> rate == null ? 0L : rate;
                    case "wasNull" -> rate == null;
                    default -> throw new AssertionError(m.getName());
                });
    }

    private static Connection schemaConnection(long columns) {
        ResultSet rs = (ResultSet) Proxy.newProxyInstance(VatFixedLongSmoke.class.getClassLoader(),
                new Class<?>[] {ResultSet.class}, (p, m, a) -> switch (m.getName()) {
                    case "next" -> true;
                    case "getLong" -> columns;
                    case "close" -> null;
                    default -> throw new AssertionError(m.getName());
                });
        PreparedStatement ps = (PreparedStatement) Proxy.newProxyInstance(VatFixedLongSmoke.class.getClassLoader(),
                new Class<?>[] {PreparedStatement.class}, (p, m, a) -> switch (m.getName()) {
                    case "executeQuery" -> rs;
                    case "close" -> null;
                    default -> throw new AssertionError(m.getName());
                });
        return (Connection) Proxy.newProxyInstance(VatFixedLongSmoke.class.getClassLoader(),
                new Class<?>[] {Connection.class}, (p, m, a) -> {
                    if (m.getName().equals("prepareStatement")) return ps;
                    throw new AssertionError(m.getName());
                });
    }

    private static void kiemTraNguon() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        try (var files = Files.walk(root.resolve("src"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                check(!Files.readString(file).contains("BigDecimal"), "production must not use decimal object: " + file);
            }
        }
        for (String name : List.of("ThanhToanDAO", "HoSoLeTanDAO")) {
            String code = Files.readString(root.resolve("src/dao/" + name + ".java"));
            check(code.contains("CAST(100000 AS DECIMAL(6,0))"), "embedded SQL divisor " + name);
            check(!code.matches("(?s).*ThueSuatVAT\\s*/\\s*100\\b.*"), "old SQL divisor forbidden " + name);
        }
        String invoice = Files.readString(root.resolve("src/dao/HoaDonDAO.java"));
        check(invoice.contains("CAST(NULL AS BIGINT)"), "UNION unknown VAT must stay BIGINT/NULL");
        String schema = Files.readString(root.resolve("database/QuanLiGarage.sql"));
        check(java.util.regex.Pattern.compile("(?m)^\\s*ThueSuatVAT\\s+BIGINT\\b")
                .matcher(schema).results().count() == 4, "four BIGINT rate columns");
        String migration = Files.readString(root.resolve("database/migrations/20261207_vat_snapshot.sql"));
        check(migration.contains("IF @Kieu IN (N'decimal', N'numeric')"), "migration type detects rerun");
        check(migration.indexOf("DROP CONSTRAINT") < migration.indexOf("SET ThueSuatVAT = ThueSuatVAT * 1000"),
                "drop legacy range before scaling");
        check(migration.contains("ROLLBACK") && migration.contains("BEGIN TRANSACTION"), "atomic migration source");
    }

    private static void bang(long expected, long actual, String message) {
        check(expected == actual, message + ": expected " + expected + ", actual " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        assertions++;
    }

    private static void chan(Class<? extends Throwable> type, Runnable action) {
        try {
            action.run();
        } catch (Throwable ex) {
            check(type.isInstance(ex), "expected " + type.getSimpleName() + ", got " + ex);
            return;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }
}