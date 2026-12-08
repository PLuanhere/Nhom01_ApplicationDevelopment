import connectDB.ConnectDB;
import dao.ThongBaoDAO;
import entity.NhanVien;
import entity.TaiKhoan;
import entity.ThongBao;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import session.SessionNguoiDung;
import ui.component.MainFrame;
import ui.component.ThemeFlatLaf;

/** Real DAO, strict JDBC proxies, no SQL Server. Run from repository root:
 * GARAGE_DB_URL=jdbc:reception-notification:test java -cp "<classes>:lib/*" ReceptionNotificationJdbcSmoke [--desktop]
 * --desktop constructs the real reception MainFrame and fires its actual timer listener.
 * Unknown SQL always throws; only the optional GUI may encounter handled statistics-query failures.
 */
public final class ReceptionNotificationJdbcSmoke {
    private static final String URL = "jdbc:reception-notification:test";
    private static final String OWNER = "LT-A";
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 7, 10, 0);
    private static final String COUNT = "SELECT COUNT(*) FROM dbo.ThongBao WHERE NguoiNhan = ? AND DaDoc = 0";
    private static final String TYPES = "SELECT Loai, COUNT(*) AS SoLuong FROM dbo.ThongBao WHERE NguoiNhan = ? AND DaDoc = 0 GROUP BY Loai";
    private static final String CASE = "CASE WHEN Loai = 'THANH_TOAN' OR (Loai = 'NGOAI_LE' AND ISNULL(MaLienKet, '') NOT LIKE 'PTN-%') THEN 'LT_HOA_DON' ELSE 'LT_HO_SO' END";
    private static final String SCREENS = "SELECT " + CASE + " AS ManHinh, COUNT(*) AS SoLuong FROM dbo.ThongBao WHERE NguoiNhan = ? AND DaDoc = 0 GROUP BY " + CASE;
    private static final String COLUMNS = "MaThongBao, NguoiNhan, TieuDe, NoiDung, Loai, MaLienKet, DaDoc, ThoiDiemTao";
    private static final String UNREAD = "SELECT " + COLUMNS + " FROM dbo.ThongBao WHERE NguoiNhan = ? AND DaDoc = 0 ORDER BY ThoiDiemTao DESC, MaThongBao DESC";
    private static final String THREE = UNREAD.replace("SELECT ", "SELECT TOP 3 ");
    private static final String RECENT = "SELECT TOP 10 " + COLUMNS + " FROM dbo.ThongBao WHERE NguoiNhan = ? AND TieuDe <> N'Kết quả thực hiện hạng mục' ORDER BY DaDoc ASC, ThoiDiemTao DESC, MaThongBao DESC";
    private static final String SINGLE = "UPDATE dbo.ThongBao SET DaDoc = 1 WHERE MaThongBao = ? AND NguoiNhan = ? AND DaDoc = 0";
    private static final String LEGACY = "UPDATE dbo.ThongBao SET DaDoc = 1 WHERE MaThongBao = ?";
    private static final String ALL = "UPDATE dbo.ThongBao SET DaDoc = 1 WHERE NguoiNhan = ? AND DaDoc = 0";
    private static final List<Row> ROWS = new ArrayList<>();
    private static final List<Query> QUERIES = Collections.synchronizedList(new ArrayList<>());
    private static final List<String> UNKNOWN = Collections.synchronizedList(new ArrayList<>());
    private static final AtomicInteger assertions = new AtomicInteger();
    private static final AtomicInteger connections = new AtomicInteger();
    private static final AtomicInteger connectionsClosed = new AtomicInteger();
    private static final AtomicInteger statements = new AtomicInteger();
    private static final AtomicInteger statementsClosed = new AtomicInteger();
    private static final AtomicInteger results = new AtomicInteger();
    private static final AtomicInteger resultsClosed = new AtomicInteger();
    private static final AtomicInteger groupCalls = new AtomicInteger();
    private static final AtomicInteger groupActive = new AtomicInteger();
    private static final AtomicInteger groupMax = new AtomicInteger();
    private static final AtomicReference<Gate> nextGate = new AtomicReference<>();
    private static final AtomicReference<Throwable> backgroundError = new AtomicReference<>();
    private static volatile String failure = "";
    private static volatile String failureSql = "";
    private static boolean desktop;
    private record Query(String sql, Map<Integer, String> bindings, boolean shared) { }
    private static final class Gate {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
    }
    private static final class Row {
        final String id;
        final String owner;
        final String type;
        final String link;
        final String title;
        final LocalDateTime time;
        boolean read;
        Row(String id, String owner, String type, String link, boolean read, LocalDateTime time, String title) {
            this.id = id; this.owner = owner; this.type = type; this.link = link;
            this.read = read; this.time = time; this.title = title;
        }
        Map<Object, Object> columns() {
            Map<Object, Object> map = new HashMap<>();
            map.put("MaThongBao", id); map.put("NguoiNhan", owner); map.put("Loai", type);
            map.put("MaLienKet", link); map.put("TieuDe", title); map.put("NoiDung", "Nội dung " + id);
            map.put("DaDoc", read); map.put("ThoiDiemTao", time == null ? null : Timestamp.valueOf(time));
            return map;
        }
    }

    public static void main(String[] args) throws Exception {
        check(URL.equals(System.getenv("GARAGE_DB_URL")), "Require exact isolated proxy URL; real DB forbidden");
        check(args.length == 0 || (args.length == 1 && args[0].equals("--desktop")), "Only optional --desktop accepted");
        desktop = args.length == 1;
        System.setProperty("java.awt.headless", Boolean.toString(!desktop));
        Thread.UncaughtExceptionHandler previousHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace(); backgroundError.compareAndSet(null, error);
        });
        Driver driver = proxy(Driver.class, (p, method, values) -> switch (method.getName()) {
            case "acceptsURL" -> URL.equals(values[0]);
            case "connect" -> URL.equals(values[0]) ? connection(false) : null;
            case "getMajorVersion" -> 1;
            case "getMinorVersion" -> 0;
            case "jdbcCompliant" -> false;
            case "toString" -> "ReceptionNotificationProxyDriver";
            case "equals" -> p == values[0];
            case "hashCode" -> System.identityHashCode(p);
            default -> throw new AssertionError("Unexpected Driver call " + method.getName());
        });
        DriverManager.registerDriver(driver);
        Field shared = field(ConnectDB.class, "connection");
        Object previous = shared.get(ConnectDB.getInstance());
        Connection main = connection(true);
        shared.set(ConnectDB.getInstance(), main);
        try {
            resetRows();
            verifyReads();
            verifyUpdates();
            verifyFailures();
            check(UNKNOWN.isEmpty(), "All headless SQL recognized explicitly");
            verifyResources();
            verifySourceWiring();
            System.out.println("PASS real ThongBaoDAO: grouped screens/types/count, all-role owner lists/order/TOP, owner updates, failure propagation/resources");
            if (desktop) verifyDesktop();
            else System.out.println("NOT_RUN desktop MainFrame constructor/timer/badges/poll race (enable --desktop)");
            check(shared.get(ConnectDB.getInstance()) == main, "Shared connection not replaced");
            verifyResources();
            check(backgroundError.get() == null, "No uncaught background/EDT failures: " + backgroundError.get());
        } finally {
            Gate gate = nextGate.getAndSet(null);
            if (gate != null) gate.release.countDown();
            if (desktop) edt(() -> { for (Window window : Window.getWindows()) window.dispose(); return null; });
            shared.set(ConnectDB.getInstance(), previous);
            SessionNguoiDung.dangXuat();
            DriverManager.deregisterDriver(driver);
            Thread.setDefaultUncaughtExceptionHandler(previousHandler);
        }
        System.out.println("PASS ReceptionNotificationJdbcSmoke: " + assertions.get() + " assertions; JDBC proxies only; SQL Server NOT_RUN");
    }

    private static void resetRows() {
        synchronized (ROWS) {
            ROWS.clear();
            String[] types = { "NGOAI_LE", "NGOAI_LE", "NGOAI_LE", "THANH_TOAN", "BAO_GIA", "KIEM_TRA",
                    "PHAT_SINH", "NGHIEM_THU", "SUA_CHUA", "HANG_CHO", "KHO", "NGOAI_LE", "OTHER", "THANH_TOAN", "BAO_GIA" };
            String[] links = { "PTN-01", "PSC-01", null, "PTN-02", "BG-01", "PTN-03", "PS-01", "PSC-02",
                    "PSC-03", "PSC-04", "NK-01", "", null, "HD-01", "BG-02" };
            for (int i = 0; i < types.length; i++) {
                ROWS.add(new Row(String.format("A%02d", i + 1), OWNER, types[i], links[i], i >= 13,
                        i == 14 ? null : i == 13 ? START.plusDays(1) : START.minusMinutes(i / 2),
                        i == 12 ? "Kết quả thực hiện hạng mục" : "Tiêu đề " + (i + 1)));
            }
            for (String owner : List.of("LT-B", "KT-A", "SC-A", "QL-A")) {
                ROWS.add(new Row(owner + "-1", owner, "NGOAI_LE", "PTN-99", false, START, "Khác"));
                ROWS.add(new Row(owner + "-2", owner, "THANH_TOAN", "HD-99", false, START, "Khác"));
                ROWS.add(new Row(owner + "-3", owner, "BAO_GIA", null, true, START.plusDays(2), "Đã đọc"));
                ROWS.add(new Row(owner + "-4", owner, "KHO", null, false, START.minusDays(1), "Khác"));
            }
        }
    }

    private static void verifyReads() throws Exception {
        ThongBaoDAO dao = new ThongBaoDAO();
        check(dao.demChuaDocTheoManHinhLeTan(OWNER).equals(Map.of("LT_HOA_DON", 4, "LT_HO_SO", 9)),
                "Payment (even PTN), non-PTN/null/blank exception => invoice; PTN exception and every other type => receipt");
        check(dao.demChuaDoc(OWNER) == 13, "Total includes all unread types, not preview size");
        Map<String, Integer> types = dao.demChuaDocTheoLoai(OWNER);
        check(types.size() == 10 && types.get("NGOAI_LE") == 4 && types.get("THANH_TOAN") == 1
                && types.values().stream().mapToInt(Integer::intValue).sum() == 13, "Legacy role/type grouping unchanged");
        check(ids(dao.layDanhSachChuaDoc(OWNER, false)).equals(List.of("A02", "A01", "A04")), "TOP 3 actual newest with deterministic ID tie-break");
        List<String> all = List.of("A02", "A01", "A04", "A03", "A06", "A05", "A08", "A07", "A10", "A09", "A12", "A11", "A13");
        check(ids(dao.layDanhSachChuaDoc(OWNER, true)).equals(all), "All 13 unread untruncated, including special title");
        check(ids(dao.layDanhSachGanDay(OWNER)).equals(all.subList(0, 10)), "Recent TOP 10 unread-first despite newer read row");
        ThongBao first = dao.layDanhSachChuaDoc(OWNER, true).get(0);
        check(first.getNguoiNhan().getMaNhanVien().equals(OWNER) && first.getLoai().equals("NGOAI_LE")
                && first.getMaLienKet().equals("PSC-01") && first.getTieuDe().equals("Tiêu đề 2")
                && first.getNoiDung().equals("Nội dung A02") && first.getThoiDiemTao().equals(START) && !first.isDaDoc(), "Real DTO maps all columns/owner relation");
        TaiKhoan account = account();
        for (String role : List.of("LE_TAN", "NHAN_VIEN_KIEM_TRA", "NHAN_VIEN_SUA_CHUA", "QUAN_LY")) {
            account.setVaiTro(role);
            SessionNguoiDung.dangNhap(account);
            for (String owner : List.of("LT-B", "KT-A", "SC-A", "QL-A")) {
                check(dao.demChuaDoc(owner) == 3, "Explicit recipient not session role/owner: " + role + "/" + owner);
                check(dao.demChuaDocTheoLoai(owner).equals(Map.of("NGOAI_LE", 1, "THANH_TOAN", 1, "KHO", 1)), "Unchanged type counts for every role");
                check(dao.demChuaDocTheoManHinhLeTan(owner).equals(Map.of("LT_HOA_DON", 1, "LT_HO_SO", 2)), "Grouped query binds explicit recipient");
                check(ids(dao.layDanhSachChuaDoc(owner, false)).equals(List.of(owner + "-2", owner + "-1", owner + "-4")), "Owner preview exact ordered rows");
                check(ids(dao.layDanhSachChuaDoc(owner, true)).equals(List.of(owner + "-2", owner + "-1", owner + "-4")), "Owner unread excludes read");
                List<ThongBao> recent = dao.layDanhSachGanDay(owner);
                check(ids(recent).equals(List.of(owner + "-2", owner + "-1", owner + "-4", owner + "-3")), "Recent includes read last, not date-first");
                check(recent.get(3).isDaDoc(), "Read flag preserved");
            }
        }
        for (String absent : new String[] { "NONE", "LT-A' OR 1=1--", " LT-A ", "", null }) {
            check(dao.demChuaDoc(absent) == 0 && dao.demChuaDocTheoLoai(absent).isEmpty()
                    && dao.demChuaDocTheoManHinhLeTan(absent).isEmpty(), "Unknown/null/injection recipient literal, not broadened");
            check(dao.layDanhSachChuaDoc(absent, false).isEmpty() && dao.layDanhSachChuaDoc(absent, true).isEmpty()
                    && dao.layDanhSachGanDay(absent).isEmpty(), "No other owner's list for absent recipient");
        }
        SessionNguoiDung.dangXuat();
    }

    private static void verifyUpdates() throws Exception {
        ThongBaoDAO dao = new ThongBaoDAO();
        dao.danhDauDaDoc("A01", "LT-B");
        check(!row("A01").read, "Wrong owner cannot mark single notification");
        dao.danhDauDaDoc("A01", OWNER);
        check(row("A01").read && !row("LT-B-1").read && dao.demChuaDoc(OWNER) == 12, "Only requested owner's unread row changes");
        dao.danhDauDaDoc("A01", OWNER);
        check(dao.demChuaDoc(OWNER) == 12, "Repeated owner mark is idempotent");
        dao.danhDauDaDoc("A02' OR 1=1--", OWNER);
        check(!row("A02").read, "Identifier injection bound as literal");
        dao.danhDauTatCaDaDoc(OWNER);
        check(dao.demChuaDoc(OWNER) == 0 && dao.demChuaDoc("LT-B") == 3, "Mark-all owner-only, no other inbox touched");
        check(dao.demChuaDocTheoManHinhLeTan(OWNER).isEmpty() && dao.layDanhSachChuaDoc(OWNER, true).isEmpty(), "Real zero after marking all");
        List<ThongBao> recent = dao.layDanhSachGanDay(OWNER);
        check(recent.size() == 10 && recent.get(0).getMaThongBao().equals("A14")
                && recent.stream().noneMatch(t -> t.getMaThongBao().equals("A13")), "Recent preserves read history and legacy title exclusion");
        dao.danhDauDaDoc("LT-B-1");
        check(row("LT-B-1").read && !row("LT-B-2").read, "Legacy one-argument API still updates exact identifier");
        dao.danhDauTatCaDaDoc("LT-B");
        // A15 is deliberately older than TOP 10, so use a separate owner to exercise nullable mapping.
        synchronized (ROWS) { ROWS.add(new Row("NULL-TIME", "NULL-OWNER", "NGOAI_LE", null, false, null, "Không giờ")); }
        ThongBao nullTime = dao.layDanhSachChuaDoc("NULL-OWNER", true).get(0);
        check(nullTime.getThoiDiemTao() == null && nullTime.getMaLienKet() == null, "Null timestamp/link preserved, no invented values");
        resetRows();
    }

    private static void verifyFailures() throws Exception {
        ThongBaoDAO dao = new ThongBaoDAO();
        List<Checked> reads = List.of(() -> dao.demChuaDoc(OWNER), () -> dao.demChuaDocTheoLoai(OWNER),
                () -> dao.demChuaDocTheoManHinhLeTan(OWNER), () -> dao.layDanhSachChuaDoc(OWNER, false),
                () -> dao.layDanhSachChuaDoc(OWNER, true), () -> dao.layDanhSachGanDay(OWNER));
        for (String stage : List.of("prepare", "execute", "read")) {
            failure = stage;
            for (Checked action : reads) { expectSql(action); verifyResources(); }
        }
        for (String stage : List.of("prepare", "update")) {
            failure = stage;
            expectSql(() -> dao.danhDauDaDoc("A01", OWNER));
            expectSql(() -> dao.danhDauDaDoc("A01"));
            expectSql(() -> dao.danhDauTatCaDaDoc(OWNER));
            verifyResources();
            check(!row("A01").read && daoSafeUnread() == 13, "Failed writes do not mutate fixture");
        }
        failure = "";
    }

    private static long daoSafeUnread() {
        synchronized (ROWS) { return ROWS.stream().filter(r -> r.owner.equals(OWNER) && !r.read).count(); }
    }

    private static void verifySourceWiring() throws Exception {
        String source = Files.readString(Path.of("src/ui/component/MainFrame.java"));
        check(source.contains("CHU_KY_THONG_BAO_MS = 8000") && source.contains("new Timer(CHU_KY_THONG_BAO_MS"), "Production 8-second timer retained");
        check(source.contains("trangChuLeTanPanel != null && trangChuLeTanPanel.isShowing()")
                && source.contains("trangChuLeTanPanel.lamMoi();"), "Visible reception dashboard refresh hook present (source check)");
        check(source.contains("taiKhoan, this::moVaDanhDauThongBao, this::lamMoiThongBaoVaTrangThaiSql)"), "Seven-argument production dashboard wiring (source check)");
        check(source.contains("thongBaoDAO.danhDauDaDoc(maThongBao, taiKhoan.getNhanVien().getMaNhanVien())"), "Main uses owner-aware mark-read API (source check)");
    }

    private static void verifyDesktop() throws Exception {
        resetRows();
        TaiKhoan account = account();
        SessionNguoiDung.dangNhap(account);
        System.out.println("GUI_BEGIN ReceptionNotificationJdbcSmoke");
        AtomicReference<MainFrame> reference = new AtomicReference<>();
        Gate gate = new Gate();
        MainFrame frame = null;
        try {
            frame = edt(() -> {
                ThemeFlatLaf.caiDat();
                MainFrame created = new MainFrame(account);
                reference.set(created);
                Timer timer = (Timer) get(created, "timerThongBao");
                check(timer.getDelay() == 8000 && timer.isRunning(), "Real constructor starts actual 8s timer");
                timer.stop(); // deterministic listener invocation, no wall-clock 8s sleeps
                created.setVisible(true);
                return created;
            });
            MainFrame actual = frame;
            await(() -> !busy(actual) && topBadge(actual).getText().equals("13"), "Initial MainFrame poll applies real DAO data");
            edt(() -> {
                Method render = method(MainFrame.class, "capNhatChamDoTheoVaiTro", Map.class);
                render.invoke(actual, Map.of("LT_HO_SO", 8, "LT_HOA_DON", 5));
                assertBadge(sideBadge(actual, "LT_HO_SO"), 8);
                assertBadge(sideBadge(actual, "LT_HOA_DON"), 5);
                assertBadge(topBadge(actual), 13);
                render.invoke(actual, Map.of("LT_HOA_DON", 2));
                assertBadge(sideBadge(actual, "LT_HO_SO"), 0);
                assertBadge(sideBadge(actual, "LT_HOA_DON"), 2);
                assertBadge(topBadge(actual), 2);
                render.invoke(actual, Map.of());
                assertBadge(topBadge(actual), 0);
                assertBadge(sideBadge(actual, "LT_HOA_DON"), 0);
                verifyMappings(actual, account);
                return null;
            });
            actual.lamMoiThongBaoVaTrangThaiSql(); // public off-EDT API
            await(() -> !busy(actual) && topBadge(actual).getText().equals("13"), "Public off-EDT refresh restores fixture badges");

            Object dashboard = get(actual, "trangChuLeTanPanel");
            await(() -> !(Boolean) get(dashboard, "dangTaiThongBao") && !(Boolean) get(dashboard, "dangTaiTongQuan"), "Constructor dashboard workers settle");
            int countBefore = countSql(COUNT);
            int groupsBefore = groupCalls.get();
            edt(() -> {
                check(((javax.swing.JPanel) dashboard).isShowing(), "Actual reception dashboard visible");
                Timer timer = (Timer) get(actual, "timerThongBao");
                for (java.awt.event.ActionListener listener : timer.getActionListeners()) {
                    listener.actionPerformed(new ActionEvent(timer, ActionEvent.ACTION_PERFORMED, "test-real-timer"));
                }
                return null;
            });
            await(() -> countSql(COUNT) > countBefore && groupCalls.get() > groupsBefore && !busy(actual)
                    && !(Boolean) get(dashboard, "dangTaiThongBao") && !(Boolean) get(dashboard, "dangTaiTongQuan"),
                    "Actual 8s timer listener refreshes both Main badges and dashboard through real JDBC");

            // Snapshot the OLD grouped count, then mark read while that poll is in flight.
            // A second explicit request must drain immediately, not disappear behind CAS until the next 8s tick.
            groupMax.set(0);
            nextGate.set(gate);
            actual.lamMoiThongBaoVaTrangThaiSql();
            check(gate.entered.await(3, TimeUnit.SECONDS), "Controlled old grouped snapshot entered");
            int beforeDrain = groupCalls.get();
            new ThongBaoDAO().danhDauTatCaDaDoc(OWNER);
            actual.lamMoiThongBaoVaTrangThaiSql();
            edt(() -> {
                check((Boolean) get(actual, "choCapNhatThongBaoNen"), "Busy public refresh queues one pending request on EDT");
                check(busy(actual), "Old poll still owns busy flag until EDT completion");
                return null;
            });
            long released = System.nanoTime();
            gate.release.countDown();
            await(() -> groupCalls.get() > beforeDrain && !busy(actual) && topBadge(actual).getText().equals("0"),
                    "Post-mark-read pending poll applies latest zero without waiting 8s");
            check(System.nanoTime() - released < TimeUnit.SECONDS.toNanos(6), "Pending refresh drained before next scheduled tick");
            check(groupMax.get() == 1, "No overlapping grouped notification queries");
            edt(() -> {
                assertBadge(topBadge(actual), 0);
                assertBadge(sideBadge(actual, "LT_HO_SO"), 0);
                assertBadge(sideBadge(actual, "LT_HOA_DON"), 0);
                return null;
            });
            // A handled poll failure must not erase a known badge value.
            edt(() -> { method(MainFrame.class, "capNhatChamDoTheoVaiTro", Map.class).invoke(actual, Map.of("LT_HO_SO", 7)); return null; });
            failure = "execute"; failureSql = SCREENS;
            int failedBefore = groupCalls.get();
            actual.lamMoiThongBaoVaTrangThaiSql();
            await(() -> groupCalls.get() > failedBefore && !busy(actual), "Controlled Main poll failure completes");
            edt(() -> { assertBadge(topBadge(actual), 7); return null; });
            failure = ""; failureSql = "";
            check(backgroundError.get() == null, "Desktop workers have no uncaught failures");
            System.out.println("PASS actual MainFrame constructor/8s timer/dashboard/badge sum/mapping all four roles/controlled pending-poll race/no overlap/stale-on-error");
            System.out.println("Handled unknown optional statistics queries: " + UNKNOWN.size() + " (all rejected with SQLException, none silently fabricated)");
        } finally {
            gate.release.countDown(); nextGate.set(null); failure = ""; failureSql = "";
            MainFrame cleanup = frame == null ? reference.get() : frame;
            if (cleanup != null) {
                edt(() -> { ((Timer) get(cleanup, "timerThongBao")).stop(); cleanup.dispose(); return null; });
                await(() -> !busy(cleanup), "Main poll cleanup");
                Object dashboard = get(cleanup, "trangChuLeTanPanel");
                await(() -> !(Boolean) get(dashboard, "dangTaiThongBao") && !(Boolean) get(dashboard, "dangTaiTongQuan"), "Dashboard worker cleanup");
            }
            System.out.println("GUI_END ReceptionNotificationJdbcSmoke");
        }
    }

    private static void verifyMappings(MainFrame frame, TaiKhoan account) throws Exception {
        Method mapping = method(MainFrame.class, "anhXaManHinhTuThongBao", ThongBao.class);
        try {
            for (String[] sample : new String[][] {
                    { "LE_TAN", "NGOAI_LE", "PTN-01", "LT_HO_SO" },
                    { "LE_TAN", "NGOAI_LE", "PSC-01", "LT_HOA_DON" },
                    { "LE_TAN", "NGOAI_LE", null, "LT_HOA_DON" },
                    { "LE_TAN", "NGOAI_LE", "", "LT_HOA_DON" },
                    { "LE_TAN", "THANH_TOAN", "PTN-01", "LT_HOA_DON" },
                    { "LE_TAN", "BAO_GIA", "BG-01", "LT_HO_SO" },
                    { "LE_TAN", "OTHER", null, "LT_HO_SO" },
                    { "NHAN_VIEN_KIEM_TRA", "NGHIEM_THU", "PSC-01", "KT_NGHIEM_THU" },
                    { "NHAN_VIEN_KIEM_TRA", "BAO_GIA", null, "KT_BAO_GIA" },
                    { "NHAN_VIEN_KIEM_TRA", "PHAT_SINH", null, "KT_BAO_GIA" },
                    { "NHAN_VIEN_KIEM_TRA", "KIEM_TRA", null, "KT_PHIEU" },
                    { "NHAN_VIEN_SUA_CHUA", "SUA_CHUA", null, "SC_VIEC" },
                    { "NHAN_VIEN_SUA_CHUA", "NGOAI_LE", null, "SC_VIEC" },
                    { "QUAN_LY", "KHO", null, "QL_KHO" },
                    { "QUAN_LY", "NGOAI_LE", null, "QL_QUAY_LAI" },
                    { "QUAN_LY", "SUA_CHUA", null, "QL_XE_XUONG" } }) {
                account.setVaiTro(sample[0]); // map only; never construct/query the other role screens
                ThongBao notification = new ThongBao("MAP", new NhanVien(OWNER, OWNER), "Map", "Map", sample[1], sample[2], false, START);
                check(mapping.invoke(frame, notification).equals(sample[3]), "Actual role destination " + List.of(sample[0], sample[1], sample[3]));
            }
        } finally { account.setVaiTro("LE_TAN"); }
    }

    private static Connection connection(boolean shared) {
        if (!shared) connections.incrementAndGet();
        boolean[] closed = { false };
        return proxy(Connection.class, (p, method, values) -> switch (method.getName()) {
            case "isClosed" -> closed[0];
            case "isValid" -> !closed[0];
            case "close" -> {
                check(!shared, "DAO must never close shared main connection");
                check(!closed[0], "Connection closed once");
                closed[0] = true; connectionsClosed.incrementAndGet(); yield null;
            }
            case "prepareStatement" -> {
                check(!closed[0], "No use after connection close");
                String sql = normalize((String) values[0]);
                boolean schema = sql.equals(normalize("SELECT COUNT_BIG(*) AS SoCotDung FROM sys.columns c JOIN sys.tables t ON t.object_id = c.object_id JOIN sys.schemas s ON s.schema_id = t.schema_id WHERE s.name = 'dbo' AND c.name = 'ThueSuatVAT' AND t.name IN ('DichVu', 'PhuTung', 'ChiTietBaoGia', 'ChiTietHoaDon') AND c.system_type_id = 127 AND c.is_nullable = 0"));
                if (!schema && !List.of(COUNT, TYPES, SCREENS, UNREAD, THREE, RECENT, SINGLE, LEGACY, ALL).contains(sql)) {
                    UNKNOWN.add(sql);
                    throw new SQLException("Strict fake JDBC rejects unsupported SQL: " + sql);
                }
                if (!schema && fails("prepare", sql)) throw new SQLException("Simulated prepare failure");
                Query query = new Query(sql, new HashMap<>(), shared);
                yield statement(query, schema);
            }
            default -> throw new AssertionError("Unexpected/mutating Connection call: " + method.getName());
        });
    }

    private static PreparedStatement statement(Query query, boolean schema) {
        statements.incrementAndGet();
        boolean[] closed = { false };
        return proxy(PreparedStatement.class, (p, method, values) -> switch (method.getName()) {
            case "setString" -> {
                check(!closed[0], "Statement open for binding");
                int position = (Integer) values[0];
                check(!query.bindings.containsKey(position), "Parameter bound exactly once");
                query.bindings.put(position, (String) values[1]); yield null;
            }
            case "close" -> {
                check(!closed[0], "Statement closes once"); closed[0] = true;
                statementsClosed.incrementAndGet(); yield null;
            }
            case "executeQuery" -> {
                check(!closed[0], "Statement open for execution");
                if (schema) yield result(List.of(Map.of("SoCotDung", 4L)), true, query.sql);
                verifyQuery(query, false);
                boolean group = query.sql.equals(SCREENS);
                if (group) {
                    groupCalls.incrementAndGet();
                    groupMax.accumulateAndGet(groupActive.incrementAndGet(), Math::max);
                }
                try {
                    if (fails("execute", query.sql)) throw new SQLException("Simulated query failure");
                    List<Map<Object, Object>> snapshot = select(query);
                    Gate gate = group ? nextGate.getAndSet(null) : null;
                    if (gate != null) {
                        gate.entered.countDown();
                        if (!gate.release.await(10, TimeUnit.SECONDS)) throw new SQLException("Controlled grouped query latch timed out");
                    }
                    yield result(snapshot, false, query.sql);
                } finally { if (group) groupActive.decrementAndGet(); }
            }
            case "executeUpdate" -> {
                check(!closed[0], "Statement open for update");
                verifyQuery(query, true);
                check(Thread.holdsLock(ConnectDB.KHOA_GIAO_DICH), "Main-connection update holds transaction lock");
                if (fails("update", query.sql)) throw new SQLException("Simulated update failure");
                int changed = 0;
                synchronized (ROWS) {
                    for (Row row : ROWS) {
                        boolean matches = query.sql.equals(ALL)
                                ? Objects.equals(row.owner, query.bindings.get(1)) && !row.read
                                : Objects.equals(row.id, query.bindings.get(1)) && (query.sql.equals(LEGACY)
                                || Objects.equals(row.owner, query.bindings.get(2)) && !row.read);
                        if (matches) { row.read = true; changed++; }
                    }
                }
                yield changed;
            }
            default -> throw new AssertionError("Unexpected PreparedStatement call " + method.getName());
        });
    }

    private static void verifyQuery(Query query, boolean update) {
        check(query.shared == update, "Reads use short-lived connections; updates use shared main only");
        int expected = query.sql.equals(SINGLE) ? 2 : 1;
        check(query.bindings.size() == expected && query.sql.chars().filter(c -> c == '?').count() == expected,
                "Exact SQL shape and recipient/id placeholder count");
        for (int i = 1; i <= expected; i++) check(query.bindings.containsKey(i), "Every placeholder bound");
        check(update == query.sql.startsWith("UPDATE "), "No unexpected write on read path");
        QUERIES.add(query);
    }

    private static List<Map<Object, Object>> select(Query query) {
        synchronized (ROWS) {
            List<Row> owner = ROWS.stream().filter(r -> Objects.equals(r.owner, query.bindings.get(1))).toList();
            if (query.sql.equals(COUNT)) return List.of(Map.of(1, (int) owner.stream().filter(r -> !r.read).count()));
            if (query.sql.equals(TYPES) || query.sql.equals(SCREENS)) {
                Map<String, Integer> groups = new LinkedHashMap<>();
                for (Row row : owner) if (!row.read) {
                    String key = query.sql.equals(TYPES) ? row.type
                            : row.type.equals("THANH_TOAN") || row.type.equals("NGOAI_LE") && (row.link == null || !row.link.startsWith("PTN-"))
                            ? "LT_HOA_DON" : "LT_HO_SO";
                    groups.merge(key, 1, Integer::sum);
                }
                List<Map<Object, Object>> result = new ArrayList<>();
                groups.forEach((key, value) -> result.add(Map.of(query.sql.equals(TYPES) ? "Loai" : "ManHinh", key, "SoLuong", value)));
                return result;
            }
            boolean recent = query.sql.equals(RECENT);
            Comparator<Row> order = Comparator.comparing((Row r) -> r.time, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(r -> r.id, Comparator.reverseOrder());
            if (recent) order = Comparator.comparing((Row r) -> r.read).thenComparing(order);
            return owner.stream().filter(r -> recent ? !r.title.equals("Kết quả thực hiện hạng mục") : !r.read)
                    .sorted(order).limit(query.sql.equals(THREE) ? 3 : recent ? 10 : Long.MAX_VALUE).map(Row::columns).toList();
        }
    }

    private static ResultSet result(List<Map<Object, Object>> rows, boolean schema, String sql) {
        results.incrementAndGet();
        int[] cursor = { -1 };
        boolean[] closed = { false };
        return proxy(ResultSet.class, (p, method, values) -> switch (method.getName()) {
            case "next" -> { check(!closed[0], "ResultSet open"); yield ++cursor[0] < rows.size(); }
            case "close" -> {
                check(!closed[0], "ResultSet closes once"); closed[0] = true;
                resultsClosed.incrementAndGet(); yield null;
            }
            case "getString", "getInt", "getLong", "getBoolean", "getTimestamp" -> {
                if (!schema && fails("read", sql)) throw new SQLException("Simulated result mapping failure");
                check(!closed[0] && cursor[0] >= 0 && cursor[0] < rows.size(), "Cursor on valid open row");
                check(rows.get(cursor[0]).containsKey(values[0]), "Only explicit selected column read: " + values[0]);
                yield rows.get(cursor[0]).get(values[0]);
            }
            default -> throw new AssertionError("Unexpected ResultSet call " + method.getName());
        });
    }

    private static boolean fails(String stage, String sql) { return failure.equals(stage) && (failureSql.isEmpty() || failureSql.equals(sql)); }
    private static String normalize(String sql) { return sql.replaceAll("\\s+", " ").trim(); }
    private static int countSql(String sql) { synchronized (QUERIES) { return (int) QUERIES.stream().filter(q -> q.sql.equals(sql)).count(); } }
    private static Row row(String id) { synchronized (ROWS) { return ROWS.stream().filter(r -> r.id.equals(id)).findFirst().orElseThrow(); } }
    private static List<String> ids(List<ThongBao> rows) { return rows.stream().map(ThongBao::getMaThongBao).toList(); }
    private static TaiKhoan account() {
        TaiKhoan account = new TaiKhoan(); account.setNhanVien(new NhanVien(OWNER, "Lễ tân thử nghiệm"));
        account.setVaiTro("LE_TAN"); account.setHoatDong(true);
        account.setTenDangNhap("reception-proxy"); return account;
    }
    private static void verifyResources() {
        check(connections.get() == connectionsClosed.get(), "Every short-lived connection closed, including failures");
        check(statements.get() == statementsClosed.get(), "Every statement closed, including failures");
        check(results.get() == resultsClosed.get(), "Every ResultSet closed, including mapping failures");
    }
    private static Field field(Class<?> type, String name) throws Exception { Field field = type.getDeclaredField(name); field.setAccessible(true); return field; }
    private static Object get(Object object, String name) throws Exception { return field(object.getClass(), name).get(object); }
    private static Method method(Class<?> type, String name, Class<?>... args) throws Exception { Method method = type.getDeclaredMethod(name, args); method.setAccessible(true); return method; }
    private static boolean busy(MainFrame frame) throws Exception { return ((java.util.concurrent.atomic.AtomicBoolean) get(frame, "dangCapNhatNen")).get(); }
    private static JLabel topBadge(MainFrame frame) throws Exception { return (JLabel) get(get(frame, "topbarPanel"), "lblChamDo"); }
    private static JLabel sideBadge(MainFrame frame, String screen) throws Exception { return (JLabel) ((Map<?, ?>) get(get(frame, "sidebarPanel"), "mapChamDo")).get(screen); }
    private static void assertBadge(JLabel label, int expected) { check(label != null && label.getText().equals(Integer.toString(expected)) && label.isVisible() == (expected > 0), "Actual rendered badge " + expected); }
    private static <T> T proxy(Class<T> type, InvocationHandler handler) { return type.cast(Proxy.newProxyInstance(ReceptionNotificationJdbcSmoke.class.getClassLoader(), new Class<?>[] { type }, handler)); }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
    private static void expectSql(Checked action) throws Exception {
        try { action.run(); throw new AssertionError("Expected propagated SQLException"); }
        catch (SQLException error) { check(error.getMessage().startsWith("Simulated"), "Original SQL failure propagated"); }
    }
    private static <T> T edt(Callable<T> action) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) return action.call();
        AtomicReference<T> result = new AtomicReference<>(); AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { result.set(action.call()); } catch (Throwable ex) { error.set(ex); } });
        if (error.get() != null) throw new AssertionError("EDT test failure", error.get());
        return result.get();
    }
    private static void await(Callable<Boolean> predicate, String message) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (edt(predicate)) { check(true, message); return; }
            if (backgroundError.get() != null) throw new AssertionError("Background failure", backgroundError.get());
            Thread.sleep(15);
        }
        throw new AssertionError("Timed out: " + message);
    }
    private static void check(boolean condition, String message) { assertions.incrementAndGet(); if (!condition) throw new AssertionError(message); }
}