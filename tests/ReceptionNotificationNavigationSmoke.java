import dao.HoaDonDAO;
import dao.HoSoLeTanDAO;
import dao.HoaDonDAO.SapXepHoSo;
import dao.HoaDonDAO.TrangHoSo;
import entity.HoSoLeTan;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JComboBox;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.HoSoLeTanPanel;
import ui.screen.letan.HoaDonPanel;

/** Actual notification destination handlers with fake DAOs: never SQL Server, print or invoice creation. */
public final class ReceptionNotificationNavigationSmoke {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        edt(() -> { ThemeFlatLaf.caiDat(); return null; });
        verifyReceipt();
        FakeInvoiceDAO dao = new FakeInvoiceDAO();
        HoaDonPanel invoice = edt(() -> {
            HoaDonPanel panel = new HoaDonPanel(() -> { throw new AssertionError("Navigation must not write"); });
            field(HoaDonPanel.class, "hoaDonDAO").set(panel, dao);
            // Simulate stale invoice tab and keyword from earlier browsing.
            get(panel, HoaDonPanel.class, "txtTimChoLap", JTextField.class).setText("khách cũ");
            get(panel, HoaDonPanel.class, "tabHoaDon", JTabbedPane.class).setSelectedIndex(1);
            panel.moTuThongBao(" PSC-TEST ");
            check(get(panel, HoaDonPanel.class, "tabHoaDon", JTabbedPane.class).getSelectedIndex() == 0,
                    "Payment/exception notification opens waiting-to-issue tab, not old paid-invoice tab");
            check(get(panel, HoaDonPanel.class, "txtTimChoLap", JTextField.class).getText().equals("PSC-TEST"),
                    "Linked repair ticket becomes waiting-list keyword");
            check(!get(panel, HoaDonPanel.class, "henTimChoLap", Timer.class).isRunning(), "No leftover debounce request");
            return panel;
        });
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (System.nanoTime() < deadline && !edt(() -> !get(invoice, HoaDonPanel.class, "dangTaiChoLap", Boolean.class))) {
            Thread.sleep(15);
        }
        edt(() -> {
            check(!get(invoice, HoaDonPanel.class, "dangTaiChoLap", Boolean.class), "Invoice destination finished loading");
            check(dao.calls.get() > 0 && dao.keyword.get().equals("PSC-TEST") && dao.page.get() == 1,
                    "DAO receives exact linked ticket on page one, without stale pagination");
            check(dao.edtCalls.get() == 0, "Invoice notification read runs off EDT");
            get(invoice, HoaDonPanel.class, "henTimChoLap", Timer.class).stop();
            get(invoice, HoaDonPanel.class, "henTimHoaDon", Timer.class).stop();
            return null;
        });
        System.out.println("PASS ReceptionNotificationNavigationSmoke: " + assertions + " assertions; fake DAO, no DB/write/print");
    }

    private static void verifyReceipt() throws Exception {
        TestReceipt panel = edt(TestReceipt::new);
        edt(() -> {
            field(HoSoLeTanPanel.class, "maXe").set(panel, "XE-OLD");
            field(HoSoLeTanPanel.class, "trang").set(panel, 8);
            get(panel, HoSoLeTanPanel.class, "txtTim", JTextField.class).setText("biển số cũ");
            get(panel, HoSoLeTanPanel.class, "cmbTrangThai", JComboBox.class).setSelectedIndex(2);
            get(panel, HoSoLeTanPanel.class, "tbl", JTable.class).getRowSorter().toggleSortOrder(0);
            panel.datSuKienInPhieu((HoSoLeTan h, javax.swing.JButton button) -> {
                throw new AssertionError("Opening a notification must not trigger printing");
            });
            panel.moTuThongBao(" PTN-TEST ");
            check(get(panel, HoSoLeTanPanel.class, "maXe", String.class).isEmpty(), "Old vehicle scope cleared");
            check(get(panel, HoSoLeTanPanel.class, "trangThai", String.class).isEmpty(), "Old status scope cleared");
            check(get(panel, HoSoLeTanPanel.class, "trang", Integer.class) == 1, "Receipt pagination reset");
            check(get(panel, HoSoLeTanPanel.class, "txtTim", JTextField.class).getText().equals("PTN-TEST"),
                    "Exact receipt link replaces old keyword");
            check(get(panel, HoSoLeTanPanel.class, "tbl", JTable.class).getRowSorter().getSortKeys().isEmpty(),
                    "Stale client sorting reset");
            return null;
        });
        check(panel.dao.started.await(3, TimeUnit.SECONDS), "Receipt notification worker starts");
        edt(() -> { check(true, "EDT remains responsive while receipt DAO is blocked"); return null; });
        panel.dao.release.countDown();
        long limit = System.nanoTime() + 3_000_000_000L;
        while (System.nanoTime() < limit && !edt(() -> get(panel, HoSoLeTanPanel.class, "lblKetQua", javax.swing.JLabel.class)
                .getText().contains("Không tìm thấy"))) Thread.sleep(10);
        check(panel.dao.calls.get() == 3 && panel.dao.edtCalls.get() == 0,
                "All three receipt reads are off EDT, no automatic print/write");
        check(panel.dao.keyword.get().equals("PTN-TEST"), "Receipt DAO receives linked identifier");
        edt(() -> {
            panel.moTuThongBao(null);
            check(get(panel, HoSoLeTanPanel.class, "txtTim", JTextField.class).getText().isEmpty(),
                    "Legacy missing receipt link opens unfiltered list");
            return null;
        });
    }

    private static final class TestReceipt extends HoSoLeTanPanel {
        private static final long serialVersionUID = 1L;
        private int loads;
        private final FakeReceiptDAO dao = new FakeReceiptDAO();
        private TestReceipt() { super(() -> { }, h -> { }); }
        @Override public void lamMoi() { loads++; }
        @Override protected HoSoLeTanDAO taoHoSoLeTanDAO() { return dao; }
    }

    private static final class FakeReceiptDAO extends HoSoLeTanDAO {
        private final AtomicInteger calls = new AtomicInteger();
        private final AtomicInteger edtCalls = new AtomicInteger();
        private final AtomicReference<String> keyword = new AtomicReference<>("");
        private final CountDownLatch started = new CountDownLatch(1);
        private final CountDownLatch release = new CountDownLatch(1);
        private void read(String search, String vehicle) {
            calls.incrementAndGet();
            if (SwingUtilities.isEventDispatchThread()) edtCalls.incrementAndGet();
            keyword.set(search);
            if (!vehicle.isEmpty()) throw new AssertionError("Stale vehicle filter");
        }
        @Override public Map<String, Integer> demTheoTrangThai(String search, String vehicle) {
            read(search, vehicle);
            started.countDown();
            try {
                if (!release.await(3, TimeUnit.SECONDS)) throw new AssertionError("Blocked receipt read");
            } catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new AssertionError(ex); }
            return Map.of();
        }
        @Override public int demBoLoc(String search, String status, String vehicle) {
            read(search, vehicle);
            return 0;
        }
        @Override public List<HoSoLeTan> layTrang(String search, String status, String vehicle, int page, SapXepNgayNhan sort) {
            read(search, vehicle);
            return List.of();
        }
    }

    private static final class FakeInvoiceDAO extends HoaDonDAO {
        private final AtomicInteger calls = new AtomicInteger();
        private final AtomicInteger edtCalls = new AtomicInteger();
        private final AtomicReference<String> keyword = new AtomicReference<>("");
        private final AtomicInteger page = new AtomicInteger();
        @Override public TrangHoSo layTrangHoSoChoLap(String search, int current, SapXepHoSo sort) {
            calls.incrementAndGet();
            if (SwingUtilities.isEventDispatchThread()) edtCalls.incrementAndGet();
            keyword.set(search);
            page.set(current);
            return new TrangHoSo(current, 0, List.of());
        }
        @Override public HoaDonDAO.TrangHoaDon layTrangHoaDonDaLap(String search, int current,
                SapXepHoSo sort, HoaDonDAO.TrangThaiLocHoaDon status) {
            return new HoaDonDAO.TrangHoaDon(current, 0, List.of());
        }
    }

    private static Field field(Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
    private static <T> T get(Object object, Class<?> type, String name, Class<T> result) throws Exception {
        return result.cast(field(type, name).get(object));
    }
    private static <T> T edt(Callable<T> action) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try { result.set(action.call()); } catch (Throwable ex) { error.set(ex); }
        });
        if (error.get() != null) throw new AssertionError(error.get());
        return result.get();
    }
    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }
}