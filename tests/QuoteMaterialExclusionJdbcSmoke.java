import dao.BaoGiaDAO;
import entity.TaiKhoan;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import session.SessionNguoiDung;

/** Real public DAO queries through JDBC proxies; no network, SQL Server or writes.
 * Run with GARAGE_DB_URL=jdbc:material-exclusion:test (a test-only JDBC driver).
 */
public final class QuoteMaterialExclusionJdbcSmoke {
    private static final String URL = "jdbc:material-exclusion:test";
    private static int assertions;
    private static int connectionsClosed;
    private static int statementsClosed;
    private static int resultsClosed;
    private static final List<Query> QUERIES = new ArrayList<>();

    private record Query(String sql, Map<Integer, Object> args) { }

    public static void main(String[] args) throws Exception {
        check(URL.equals(System.getenv("GARAGE_DB_URL")), "Must use isolated proxy JDBC URL");
        Driver driver = (Driver) Proxy.newProxyInstance(QuoteMaterialExclusionJdbcSmoke.class.getClassLoader(),
                new Class<?>[] { Driver.class }, (p, m, a) -> switch (m.getName()) {
                    case "acceptsURL" -> URL.equals(a[0]);
                    case "connect" -> URL.equals(a[0]) ? connection() : null;
                    case "getMajorVersion" -> 1;
                    case "getMinorVersion" -> 0;
                    case "jdbcCompliant" -> false;
                    case "toString" -> "MaterialExclusionTestDriver";
                    case "hashCode" -> System.identityHashCode(p);
                    case "equals" -> p == a[0];
                    default -> throw new AssertionError("Unexpected Driver call: " + m.getName());
                });
        DriverManager.registerDriver(driver);
        TaiKhoan user = new TaiKhoan();
        user.setVaiTro("NHAN_VIEN_KIEM_TRA");
        SessionNguoiDung.dangNhap(user);
        try {
            BaoGiaDAO dao = new BaoGiaDAO();
            Set<String> excluded = new LinkedHashSet<>(List.of("PT01", "PT02'); DROP TABLE dbo.PhuTung;--"));
            check(dao.demVatTu(" dầu ", "Dầu nhớt", "Toyota", true, excluded) == 12, "Count reads JDBC result");
            verify(QUERIES.get(0), excluded, false, 0);
            check(dao.timVatTu(" dầu ", "Dầu nhớt", "Toyota", true, "DV001", 2, excluded).isEmpty(),
                    "Page reads JDBC result");
            verify(QUERIES.get(1), excluded, true, 10);
            dao.demVatTu(" dầu ", "Dầu nhớt", "Toyota", true);
            verify(QUERIES.get(2), Set.of(), false, 0);
            dao.timVatTu(" dầu ", "Dầu nhớt", "Toyota", true, "DV001", 0);
            verify(QUERIES.get(3), Set.of(), true, 0);
            check(connectionsClosed == 4, "Every short-lived connection closed");
            check(statementsClosed == 8 && resultsClosed == 8, "Schema and material JDBC resources all closed");
            SessionNguoiDung.dangXuat();
            try {
                dao.demVatTu("", "", "", true, excluded);
                throw new AssertionError("Unauthorized count must fail");
            } catch (SecurityException expected) {
                check(QUERIES.size() == 4, "Authorization checked before DB access");
            }
        } finally {
            SessionNguoiDung.dangXuat();
            DriverManager.deregisterDriver(driver);
        }
        System.out.println("PASS QuoteMaterialExclusionJdbcSmoke: " + assertions + " assertions; JDBC proxies, no SQL Server");
    }

    private static void verify(Query query, Set<String> excluded, boolean page, int offset) {
        String sql = query.sql();
        Map<Integer, Object> params = query.args();
        check(sql.contains("p.HoatDong=1") && sql.contains("p.TonKhaDung>0"), "Existing active/stock filters preserved");
        check(sql.contains("NOT IN") == !excluded.isEmpty(), "Exclusion clause omitted for empty set");
        if (!excluded.isEmpty()) {
            check(sql.contains("AND p.MaPhuTung NOT IN (?,?)"), "Exclusions use bound placeholders");
            for (String code : excluded) check(!sql.contains(code), "Material codes never interpolated into SQL");
        }
        int first = page ? 2 : 1;
        if (page) {
            check(params.get(1).equals("DV001"), "RCM service parameter remains first");
            check(sql.indexOf("NOT IN") < sql.indexOf("ORDER BY") || excluded.isEmpty(), "Exclude before ORDER/OFFSET");
            check(sql.contains("FETCH NEXT 10 ROWS ONLY"), "Page size remains ten");
            check(params.get(9 + excluded.size()).equals(offset), "Offset bound after exclusion parameters");
        }
        check(params.get(first).equals("%dầu%") && params.get(first + 1).equals("%dầu%"), "Keyword trimmed and bound twice");
        check(params.get(first + 2).equals("Dầu nhớt") && params.get(first + 3).equals("Dầu nhớt"), "Type bound correctly");
        check(params.get(first + 4).equals("Toyota") && params.get(first + 5).equals("Toyota"), "Brand bound correctly");
        check(params.get(first + 6).equals(true), "Stock toggle bound correctly");
        int i = first + 7;
        for (String code : excluded) check(params.get(i++).equals(code), "Excluded code bound correctly");
        check(params.size() == (page ? 9 : 7) + excluded.size(), "Exact SQL parameter count");
        check(sql.chars().filter(c -> c == '?').count() == params.size(), "Every placeholder bound once");
    }

    private static Connection connection() {
        return (Connection) Proxy.newProxyInstance(QuoteMaterialExclusionJdbcSmoke.class.getClassLoader(),
                new Class<?>[] { Connection.class }, (p, m, a) -> {
                    if (m.getName().equals("close")) { connectionsClosed++; return null; }
                    if (!m.getName().equals("prepareStatement")) throw new AssertionError("Unexpected Connection call: " + m.getName());
                    String sql = (String) a[0];
                    boolean schema = sql.contains("sys.columns");
                    Query query = new Query(sql, new HashMap<>());
                    if (!schema) QUERIES.add(query);
                    return Proxy.newProxyInstance(QuoteMaterialExclusionJdbcSmoke.class.getClassLoader(),
                            new Class<?>[] { PreparedStatement.class }, (s, method, values) -> {
                                if (method.getName().startsWith("set")) {
                                    check(query.args().put((Integer) values[0], values[1]) == null, "Parameter not overwritten");
                                    return null;
                                }
                                if (method.getName().equals("close")) { statementsClosed++; return null; }
                                if (method.getName().equals("executeQuery")) return result(schema, sql.contains("SELECT COUNT(*)"));
                                throw new AssertionError("Unexpected Statement call: " + method.getName());
                            });
                });
    }

    private static ResultSet result(boolean schema, boolean count) {
        int[] cursor = {0};
        return (ResultSet) Proxy.newProxyInstance(QuoteMaterialExclusionJdbcSmoke.class.getClassLoader(),
                new Class<?>[] { ResultSet.class }, (p, m, a) -> switch (m.getName()) {
                    case "next" -> (schema || count) && cursor[0]++ == 0;
                    case "getLong" -> 4L;
                    case "getInt" -> 12;
                    case "close" -> { resultsClosed++; yield null; }
                    default -> throw new AssertionError("Unexpected ResultSet call: " + m.getName());
                });
    }

    private static void check(boolean yes, String message) {
        assertions++;
        if (!yes) throw new AssertionError(message);
    }
}