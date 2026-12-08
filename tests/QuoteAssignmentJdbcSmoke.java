import connectDB.ConnectDB;
import dao.BaoGiaDAO;
import entity.NhanVien;
import entity.PhanCongDichVu;
import entity.TaiKhoan;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import session.SessionNguoiDung;

/** Public DAO + isolated JDBC proxy, never a real DB. Run from repository root:
 * GARAGE_DB_URL=jdbc:quote-assignment:test java -cp "<classes>:lib/*" QuoteAssignmentJdbcSmoke
 */
public final class QuoteAssignmentJdbcSmoke {
    private static final String URL = "jdbc:quote-assignment:test";
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 7, 9, 15);
    private static final List<Query> QUERIES = new ArrayList<>();
    private static int assertions;
    private static int opened;
    private static int closed;
    private static int statementsOpened;
    private static int statementsClosed;
    private static int resultsOpened;
    private static int resultsClosed;
    private static String failure = "";

    private record Query(String sql, Map<Integer, String> bindings) { }
    private record Stored(String quote, String owner, String supplement, String proposalTicket,
                          String ticket, boolean extra, Map<String, Object> columns) { }

    // Intentionally repeat service codes across versions, owners, main and supplement rows.
    private static final List<Stored> ROWS = List.of(
            row("CT-01", "BG-V2", "KT-A", null, null, "SC-1", false, "NV-OLD", "KN-OLD"),
            row("CT-02", "BG-V2", "KT-A", null, null, "SC-1", false, null, null),
            row("CT-03", "BG-V1", "KT-A", null, null, "SC-0", false, "NV-OLD", "KN-OLD"),
            row("CT-04", "BG-V2", "KT-B", null, null, "SC-2", false, "NV-OLD", "KN-OLD"),
            row("CT-05", "BG-V2", "KT-A", "PS-1", "SC-1", "SC-1", true, "NV-OLD", "KN-OLD"),
            row("CT-06", "BG-V2", "KT-A", "PS-2", "SC-1", "SC-1", true, "NV-OLD", "KN-OLD"),
            row("CT-07", "BG-V2", "KT-A", "PS-BAD", "SC-9", "SC-1", true, "NV-OLD", "KN-OLD"),
            row("CT-08", "BG-V2", "KT-A", null, null, "SC-1", true, "NV-OLD", "KN-OLD"),
            row("CT-09", "BG-V2", "KT-A", "PS-MAIN", "SC-1", "SC-1", false, "NV-OLD", "KN-OLD"),
            row("CT-10", "BG-V2", "KT-A", null, null, "SC-1", false, null, "KN-OLD"));

    public static void main(String[] args) throws Exception {
        check(URL.equals(System.getenv("GARAGE_DB_URL")), "Require isolated proxy URL, never real DB");
        Driver driver = proxy(Driver.class, (p, m, a) -> switch (m.getName()) {
            case "acceptsURL" -> URL.equals(a[0]);
            case "connect" -> URL.equals(a[0]) ? connection() : null;
            case "getMajorVersion" -> 1;
            case "getMinorVersion" -> 0;
            case "jdbcCompliant" -> false;
            case "toString" -> "QuoteAssignmentProxyDriver";
            case "hashCode" -> System.identityHashCode(p);
            case "equals" -> p == a[0];
            default -> throw new AssertionError("Unexpected driver call: " + m.getName());
        });
        DriverManager.registerDriver(driver);
        Field shared = ConnectDB.class.getDeclaredField("connection");
        shared.setAccessible(true);
        Object previous = shared.get(ConnectDB.getInstance());
        Connection sentinel = proxy(Connection.class, (p, m, a) -> {
            throw new AssertionError("Shared connection must not be used/closed: " + m.getName());
        });
        shared.set(ConnectDB.getInstance(), sentinel);
        try {
            BaoGiaDAO dao = new BaoGiaDAO();
            login("KT-A", "NHAN_VIEN_KIEM_TRA");
            List<PhanCongDichVu> main = dao.layPhanCongBaoGia(" BG-V2 ");
            check(ids(main).equals(List.of("CT-01", "CT-02", "CT-10")), "Exact version/main only, duplicate service preserved");
            PhanCongDichVu first = main.get(0);
            check(first.dichVu().getMaDichVu().equals("DV-SAME")
                    && first.dichVu().getTenDichVu().equals("Dịch vụ thật"), "Service relation uses stored code/name");
            check(first.kyNangYeuCau().getMaKyNang().equals("KN-OLD")
                    && first.kyNangYeuCau().getTenKyNang().equals("Kỹ năng đã giao"), "Required skill from CT, not current service skill");
            check(first.thoThucHien().getMaNhanVien().equals("NV-OLD")
                    && first.thoThucHien().getHoTen().equals("Thợ đã nghỉ"), "Inactive assigned worker still displayed");
            check(first.trangThaiPhanCong().equals("HANG_CHO") && first.trangThaiSua().equals("CAN_SUA_LAI"), "Stored statuses unchanged");
            check(first.batDau().equals(START) && first.xong().equals(START.plusMinutes(45)), "Stored planned dates unchanged");
            check(main.get(1).thoThucHien() == null && main.get(1).kyNangYeuCau() == null
                    && main.get(1).batDau() == null && main.get(1).xong() == null, "SQL nulls preserved without fake employee");
            check(main.get(2).thoThucHien() == null && main.get(2).kyNangYeuCau() != null, "Required skill survives unassigned worker");
            check(ids(dao.layPhanCongBaoGia("BG-V1")).equals(List.of("CT-03")), "Old version never borrows newer assignment");
            check(dao.layPhanCongBaoGia("BG-UNCHOSEN").isEmpty(), "Unissued version returns empty");
            check(ids(dao.layPhanCongPhatSinh(" PS-1 ")).equals(List.of("CT-05")), "Exact supplement excludes same-service main/other PS");
            check(ids(dao.layPhanCongPhatSinh("PS-2")).equals(List.of("CT-06")), "Other supplement independently resolved");
            check(dao.layPhanCongPhatSinh("PS-BAD").isEmpty(), "Proposal and detail repair tickets must agree");
            check(dao.layPhanCongPhatSinh("PS-MAIN").isEmpty(), "Supplement requires LaPhatSinh flag");
            check(dao.layPhanCongPhatSinh("PS-NONE").isEmpty(), "Unknown supplement returns empty");
            String injection = "BG-V2' OR 1=1--";
            check(dao.layPhanCongBaoGia(injection).isEmpty(), "Injection treated as literal identifier");
            check(QUERIES.get(QUERIES.size() - 1).bindings().get(1).equals(injection), "Identifier bound without interpolation");
            login("KT-B", "NHAN_VIEN_KIEM_TRA");
            check(ids(dao.layPhanCongBaoGia("BG-V2")).equals(List.of("CT-04")), "Owner uses current session, not stale inspector");
            check(dao.layPhanCongPhatSinh("PS-1").isEmpty(), "Other inspector cannot read supplement");
            login("KT-A", "NHAN_VIEN_KIEM_TRA");
            int before = opened;
            for (String blank : new String[] { null, "", " \t\n" }) {
                expect(IllegalArgumentException.class, () -> dao.layPhanCongBaoGia(blank));
                expect(IllegalArgumentException.class, () -> dao.layPhanCongPhatSinh(blank));
            }
            check(opened == before, "Invalid identifiers rejected before JDBC");
            for (String role : new String[] { "QUAN_LY", "LE_TAN", "NHAN_VIEN_SUA_CHUA", "UNKNOWN", null }) {
                login("KT-A", role);
                unauthorized(dao);
            }
            SessionNguoiDung.dangXuat();
            unauthorized(dao);
            check(opened == before, "Every unauthorized role rejected before JDBC, even blank identifiers");
            login("KT-A", "NHAN_VIEN_KIEM_TRA");
            failure = "execute";
            expect(SQLException.class, () -> dao.layPhanCongBaoGia("BG-V2"));
            failure = "read";
            expect(SQLException.class, () -> dao.layPhanCongPhatSinh("PS-1"));
            failure = "";
            check(opened == closed, "All short-lived connections closed, including failures");
            check(statementsOpened == statementsClosed, "All schema/query statements closed");
            check(resultsOpened == resultsClosed, "All result sets closed, including mapping failures");
            check(shared.get(ConnectDB.getInstance()) == sentinel, "Shared connection left untouched");
        } finally {
            shared.set(ConnectDB.getInstance(), previous);
            SessionNguoiDung.dangXuat();
            DriverManager.deregisterDriver(driver);
        }
        System.out.println("PASS QuoteAssignmentJdbcSmoke: " + assertions + " assertions; proxies only, SQL Server NOT_RUN");
    }

    private static void unauthorized(BaoGiaDAO dao) throws Exception {
        expect(SecurityException.class, () -> dao.layPhanCongBaoGia("BG-V2"));
        expect(SecurityException.class, () -> dao.layPhanCongPhatSinh("PS-1"));
        expect(SecurityException.class, () -> dao.layPhanCongBaoGia(null));
        expect(SecurityException.class, () -> dao.layPhanCongPhatSinh(" "));
    }

    private static void login(String owner, String role) {
        TaiKhoan account = new TaiKhoan();
        account.setNhanVien(new NhanVien(owner, "Người kiểm tra"));
        account.setVaiTro(role);
        SessionNguoiDung.dangNhap(account);
    }

    private static List<String> ids(List<PhanCongDichVu> rows) {
        return rows.stream().map(PhanCongDichVu::maChiTietSC).toList();
    }

    private static Stored row(String id, String quote, String owner, String supplement, String proposalTicket,
                              String ticket, boolean extra, String worker, String skill) {
        Map<String, Object> c = new HashMap<>();
        c.put("MaChiTietSC", id);
        c.put("MaDichVu", "DV-SAME");
        c.put("TenDichVu", "Dịch vụ thật");
        c.put("MaKyNangYeuCau", skill);
        c.put("TenKyNang", skill == null ? null : "Kỹ năng đã giao");
        c.put("MaThoThucHien", worker);
        c.put("TenTho", worker == null ? null : "Thợ đã nghỉ");
        c.put("TrangThaiPhanCong", "HANG_CHO");
        c.put("TrangThaiSua", "CAN_SUA_LAI");
        c.put("ThoiDiemDuKienBatDau", worker == null ? null : Timestamp.valueOf(START));
        c.put("ThoiDiemDuKienXong", worker == null ? null : Timestamp.valueOf(START.plusMinutes(45)));
        return new Stored(quote, owner, supplement, proposalTicket, ticket, extra, c);
    }

    private static void verify(Query q, boolean supplement) {
        String s = q.sql();
        check(s.startsWith("SELECT ") && !s.contains("SELECT *"), "Explicit read-only SELECT");
        check(s.contains("JOIN dbo.PhieuSuaChua sc ON sc.MaPhieuSC=ct.MaPhieuSC")
                && s.contains("JOIN dbo.PhieuTiepNhan t ON t.MaPhieu=sc.MaPhieuTiepNhan"), "Ownership follows actual repair ticket");
        check(s.contains("t.MaNhanVienKiemTra=?"), "Inspector scope mandatory in SQL");
        check(s.contains("LEFT JOIN dbo.KyNang k ON k.MaKyNang=ct.MaKyNangYeuCau")
                && s.contains("LEFT JOIN dbo.NhanVien n ON n.MaNhanVien=ct.MaThoThucHien"), "Optional stored skill/worker joins");
        check(s.contains("ct.MaDichVu,d.TenDichVu") && s.contains("ct.MaKyNangYeuCau,k.TenKyNang")
                && s.contains("ct.MaThoThucHien,n.HoTen AS TenTho"), "Actual related codes and names selected");
        check(!s.contains("HoatDong") && !s.contains("DANG_LAM") && !s.contains("TaiKhoan"), "No current-availability filter hides historical assignment");
        check(s.endsWith("ORDER BY ct.MaDichVu,ct.MaChiTietSC") && !s.contains("DISTINCT") && !s.contains("GROUP BY"), "Stable service/detail order without collapsing duplicates");
        if (supplement) {
            check(s.contains("WHERE ct.MaPhatSinh=? AND ct.LaPhatSinh=1"), "Exact supplement and extra-only condition");
            check(s.contains("JOIN dbo.DeXuatPhatSinh p ON p.MaPhatSinh=ct.MaPhatSinh AND p.MaPhieuSC=ct.MaPhieuSC"), "Proposal joined on both source and ticket");
        } else {
            check(s.contains("WHERE sc.MaBaoGia=? AND ct.LaPhatSinh=0 AND ct.MaPhatSinh IS NULL"), "Exact issued version and both main exclusions");
        }
        check(q.bindings().size() == 2 && s.chars().filter(c -> c == '?').count() == 2, "Exactly identifier and inspector parameters");
        check(!s.contains(q.bindings().get(1)) && !s.contains(q.bindings().get(2)), "No identifier or owner interpolation");
    }

    private static Connection connection() {
        opened++;
        return proxy(Connection.class, (p, m, a) -> {
            if (m.getName().equals("close")) { closed++; return null; }
            if (!m.getName().equals("prepareStatement")) throw new AssertionError("Connection mutation/unexpected call: " + m.getName());
            statementsOpened++;
            Query q = new Query((String) a[0], new HashMap<>());
            boolean schema = q.sql().contains("sys.columns");
            if (!schema) QUERIES.add(q);
            return proxy(PreparedStatement.class, (ps, method, values) -> switch (method.getName()) {
                case "setString" -> {
                    check(q.bindings().put((Integer) values[0], (String) values[1]) == null, "Bind each parameter once");
                    yield null;
                }
                case "close" -> { statementsClosed++; yield null; }
                case "executeQuery" -> {
                    if (schema) yield result(List.of(Map.of("SoCotDung", 4L)), true);
                    boolean supplement = q.sql().contains("JOIN dbo.DeXuatPhatSinh");
                    verify(q, supplement);
                    if (failure.equals("execute")) throw new SQLException("Simulated query failure");
                    // Small relational fixture, only after verifying the public method's actual SQL contract.
                    List<Map<String, Object>> matched = ROWS.stream()
                            .filter(r -> r.owner().equals(q.bindings().get(2)))
                            .filter(r -> supplement
                                    ? q.bindings().get(1).equals(r.supplement()) && r.extra() && r.ticket().equals(r.proposalTicket())
                                    : q.bindings().get(1).equals(r.quote()) && !r.extra() && r.supplement() == null)
                            .map(Stored::columns).toList();
                    yield result(matched, false);
                }
                default -> throw new AssertionError("Write/unexpected statement call: " + method.getName());
            });
        });
    }

    private static ResultSet result(List<Map<String, Object>> rows, boolean schema) {
        resultsOpened++;
        int[] cursor = { -1 };
        return proxy(ResultSet.class, (p, m, a) -> switch (m.getName()) {
            case "next" -> ++cursor[0] < rows.size();
            case "close" -> { resultsClosed++; yield null; }
            case "getString", "getTimestamp", "getLong" -> {
                if (!schema && failure.equals("read")) throw new SQLException("Simulated row failure");
                check(rows.get(cursor[0]).containsKey(a[0]), "Selected result column exists: " + a[0]);
                yield rows.get(cursor[0]).get(a[0]);
            }
            default -> throw new AssertionError("Unexpected result call: " + m.getName());
        });
    }

    private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(QuoteAssignmentJdbcSmoke.class.getClassLoader(), new Class<?>[] { type }, handler));
    }

    @FunctionalInterface
    private interface CheckedAction { void run() throws Exception; }

    private static void expect(Class<? extends Exception> type, CheckedAction action) throws Exception {
        try {
            action.run();
            throw new AssertionError("Expected " + type.getSimpleName());
        } catch (Exception ex) {
            check(type.isInstance(ex), "Expected " + type.getSimpleName() + ", got " + ex.getClass().getSimpleName());
        }
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }
}