import dao.DanhSachPhieuKiemTraDAO;
import dao.DanhSachPhieuKiemTraDAO.BoLoc;
import dao.KiemTraXeDAO;
import entity.BaoCaoKiemTra;
import entity.ChiTietKiemTra;
import entity.ChiTietKiemTra.TrangThai;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import entity.TaiKhoan;
import entity.Xe;
import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.Robot;
import java.awt.Window;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import ui.component.BangTuyBienPanel;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.DanhSachPhieuKiemTraPanel;
import ui.screen.kiemtra.KiemTraXePanel;

/** Full draft-save/list navigation with delayed fake DAOs. Never opens JDBC. */
public final class InspectionDraftReturnSmoke {
    private static int assertions;
    private static JFrame window;
    private static DanhSachPhieuKiemTraPanel list;
    private static KiemTraXePanel form;
    private static final AtomicInteger notifications = new AtomicInteger(), quotes = new AtomicInteger();
    private static final AtomicReference<String> title = new AtomicReference<>();

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        FakeFormDAO formDAO = new FakeFormDAO();
        FakeListDAO listDAO = new FakeListDAO(formDAO.receipt);
        try {
            edt(() -> {
                ThemeFlatLaf.caiDat();
                TaiKhoan account = new TaiKhoan(); account.setNhanVien(formDAO.report.getNguoiKiemTra());
                list = new DanhSachPhieuKiemTraPanel(account, notifications::incrementAndGet,
                        code -> { check(code.equals(formDAO.receipt.getMaPhieu()), "Quote receives correct receipt"); quotes.incrementAndGet(); },
                        title::set, listDAO, formDAO);
                if (desktop) {
                    window = new JFrame("Lưu tạm phiếu kiểm tra — DAO giả, không DB");
                    window.setContentPane(list); window.setSize(1280, 768); window.setVisible(true);
                }
                get(list, "txtTim", JTextField.class).setText("bộ lọc cũ không khớp");
                call(list, "lamMoi", new Class<?>[] {int.class}, 7);
                open(receipt(formDAO.receipt.getMaPhieu(), true));
            });
            check(listDAO.oldStarted.await(5, TimeUnit.SECONDS), "Old list request started");
            waitFor(() -> get(form, "baoCao", BaoCaoKiemTra.class) != null, "form loaded");
            edt(() -> {
                result().setText("Ghi nhận phanh trước, còn mục chưa kiểm tra");
                JButton save = get(form, "btnLuuTam", JButton.class);
                save.doClick(0); save.doClick(0);
                check(!save.isEnabled() && !get(form, "btnQuayLai", JButton.class).isEnabled(), "Saving blocks double-submit and Back");
                check(!form.coTheRoiTrang(), "Cannot leave while save is pending");
            });
            waitFor(() -> formDAO.saves.get() == 1, "draft save started");
            formDAO.release.countDown();
            waitFor(() -> get(list, "kiemTraXePanel", KiemTraXePanel.class) == null, "returned to list");
            edt(() -> {
                check(get(list, "boLoc", BoLoc.class) == BoLoc.CHUA_KIEM_TRA_DU, "Switch to incomplete inspections tab");
                check(get(list, "nutTab", JToggleButton[].class)[2].isSelected(), "Incomplete tab visibly selected");
                check(get(list, "txtTim", JTextField.class).getText().equals(formDAO.receipt.getMaPhieu()), "Saved ID replaces incompatible old search");
                check(get(list, "trangYeuCau", Integer.class) == 1, "Old page seven reset to one");
                check(get(list, "pnlCacTrang", JPanel.class).getComponent(0).isVisible(), "List card shown");
                check(title.get().equals("Phiếu kiểm tra"), "Restore list title");
                check(notifications.get() == 1 && quotes.get() == 0, "Draft refreshes notifications, not quotation navigation");
                check(!get(form, "daSua", Boolean.class) && form.coTheRoiTrang(), "Saved form is no longer dirty");
            });
            listDAO.releaseOld.countDown();
            waitFor(() -> get(list, "pnlDong", BangTuyBienPanel.class).getChiSoDongDangChon() == 9, "saved row selected after stale request discarded");
            if (desktop) {
                new Robot().waitForIdle();
                waitFor(() -> {
                    JPanel body = get(get(list, "pnlDong", BangTuyBienPanel.class), "pnlDong", JPanel.class);
                    return KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() == body.getComponent(9);
                }, "native keyboard focus on saved row");
            }
            edt(() -> {
                check(listDAO.loads.get() == 2, "One fresh load after stale request, no duplicate debounce query");
                check(listDAO.filter == BoLoc.CHUA_KIEM_TRA_DU && listDAO.page == 1
                        && listDAO.query.equals(formDAO.receipt.getMaPhieu()), "DAO receives saved ID, correct tab and page");
                check(get(list, "phanTrang", PhanTrangPanel.class).getTrangHienTai() == 1, "Pagination shows first page");
                BangTuyBienPanel table = get(list, "pnlDong", BangTuyBienPanel.class);
                JPanel body = get(table, "pnlDong", JPanel.class);
                check(body.getComponentCount() == 10, "Ten-row pagination unchanged");
                Component savedRow = body.getComponent(9);
                if (desktop) {
                    check(KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() == savedRow, "Keyboard focus lands on exact saved row, not prefix match");
                    JScrollPane scroll = get(table, "scrBang", JScrollPane.class);
                    check(scroll.getViewport().getViewRect().contains(savedRow.getBounds()), "Saved row fully visible after deferred scroll");
                }
            });
            listDAO.releaseMark.countDown();
            waitFor(() -> notifications.get() == 2, "late mark-viewed callback");
            edt(() -> {
                check(listDAO.loads.get() == 2, "Late mark-viewed callback does not trigger stale list refresh");
                check(get(list, "pnlDong", BangTuyBienPanel.class).getChiSoDongDangChon() == 9,
                        "Late mark-viewed callback preserves saved-row selection");
                if (desktop) {
                    JPanel body = get(get(list, "pnlDong", BangTuyBienPanel.class), "pnlDong", JPanel.class);
                    check(KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() == body.getComponent(9),
                            "Late mark-viewed callback preserves keyboard focus");
                }
                open(formDAO.receipt);
            });
            waitFor(() -> get(form, "baoCao", BaoCaoKiemTra.class) == formDAO.report, "reopened saved report");
            edt(() -> {
                check(result().getText().equals("Ghi nhận phanh trước, còn mục chưa kiểm tra"), "Reopening retains draft input");
                check(get(form, "baoCao", BaoCaoKiemTra.class).getHangMuc().get(0).getMa().equals("CTKT-SAVED"), "Reopening loads persisted item ID");
                get(form, "btnQuayLai", JButton.class).doClick(0);
                check(get(list, "kiemTraXePanel", KiemTraXePanel.class) == null, "Ordinary Back still returns without discard prompt");
                check(get(list, "txtTim", JTextField.class).getText().equals(formDAO.receipt.getMaPhieu()), "Ordinary Back preserves search");
                open(formDAO.receipt);
            });
            waitFor(() -> get(form, "baoCao", BaoCaoKiemTra.class) != null, "completion form loaded");
            if (desktop) verifyFailedSave(formDAO);
            edt(() -> {
                Object row = get(form, "cacDong", List.class).get(0);
                call(row, "chonTrangThai", new Class<?>[] {TrangThai.class}, TrangThai.BINH_THUONG);
                get(form, "btnHoanTat", JButton.class).doClick(0);
            });
            waitFor(() -> quotes.get() == 1, "completion still opens quotation");
            edt(() -> check(formDAO.completed && get(list, "kiemTraXePanel", KiemTraXePanel.class) == form,
                    "Completion does not invoke draft-return callback"));
            System.out.println("PASS InspectionDraftReturnSmoke: " + assertions + " assertions; desktop=" + desktop + "; fake DAO, no DB");
        } finally {
            formDAO.release.countDown(); listDAO.releaseOld.countDown(); listDAO.releaseMark.countDown();
            edt(() -> { if (window != null) window.dispose(); });
        }
    }

    private static void verifyFailedSave(FakeFormDAO dao) throws Exception {
        dao.fail = true;
        AtomicInteger errors = new AtomicInteger();
        Timer closeError = new Timer(30, e -> {
            for (Window w : Window.getWindows()) if (w instanceof JDialog d && d.isVisible()
                    && "Không lưu được phiếu".equals(d.getTitle())) { errors.incrementAndGet(); d.dispose(); }
        });
        try {
            edt(() -> { closeError.start(); result().setText("Giữ nguyên khi SQL lỗi"); get(form, "btnLuuTam", JButton.class).doClick(0); });
            waitFor(() -> errors.get() == 1, "save error dialog");
            edt(() -> {
                check(get(list, "kiemTraXePanel", KiemTraXePanel.class) == form, "Failed save stays on same form");
                check(result().getText().equals("Giữ nguyên khi SQL lỗi") && get(form, "daSua", Boolean.class), "Failed save retains input and dirty state");
                check(get(form, "btnLuuTam", JButton.class).isEnabled(), "Failed save enables retry");
                check(notifications.get() == 2 && quotes.get() == 0, "Failed save triggers neither notifications nor navigation");
            });
        } finally { edt(closeError::stop); dao.fail = false; }
    }

    private static void open(PhieuTiepNhan receipt) throws Exception {
        call(list, "moPhieu", new Class<?>[] {PhieuTiepNhan.class}, receipt);
        form = get(list, "kiemTraXePanel", KiemTraXePanel.class);
    }
    private static JTextArea result() throws Exception { return get(get(form, "cacDong", List.class).get(0), "ketQua", JTextArea.class); }

    private static final class FakeListDAO extends DanhSachPhieuKiemTraDAO {
        final PhieuTiepNhan receipt;
        final CountDownLatch oldStarted = new CountDownLatch(1), releaseOld = new CountDownLatch(1);
        final CountDownLatch releaseMark = new CountDownLatch(1);
        final AtomicInteger loads = new AtomicInteger();
        volatile String query;
        volatile BoLoc filter;
        volatile int page;
        FakeListDAO(PhieuTiepNhan receipt) { this.receipt = receipt; }
        @Override public void danhDauDaXem(String employee, String code) throws SQLException { await(releaseMark); }
        @Override public TrangPhieu layTrang(String employee, String query, BoLoc filter, int page) throws SQLException {
            int number = loads.incrementAndGet();
            if (number == 1) { oldStarted.countDown(); await(releaseOld); }
            this.query = query; this.filter = filter; this.page = page;
            List<PhieuTiepNhan> rows = new ArrayList<>();
            // Prefix matches deliberately precede the exact saved ID.
            for (int i = 0; i < 9; i++) rows.add(receipt(receipt.getMaPhieu() + "-" + i));
            rows.add(receipt);
            return new TrangPhieu(new int[] {0, 0, 10, 0}, 1, rows);
        }
    }
    private static final class FakeFormDAO extends KiemTraXeDAO {
        final PhieuTiepNhan receipt = receipt("PTN-SAVED");
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicInteger saves = new AtomicInteger();
        volatile boolean fail, completed;
        volatile BaoCaoKiemTra report = new BaoCaoKiemTra("BKT-SAVED", receipt, new NhanVien("NV004", "Kiểm thử"),
                25000, "", false, List.of(new ChiTietKiemTra(null, null, "Tổng quát", "Kiểm tra tổng quát", false, TrangThai.CHUA_KIEM_TRA, "")));
        @Override public BaoCaoKiemTra taiBaoCao(PhieuTiepNhan receipt, String employee) { return report; }
        @Override public void luuBaoCao(BaoCaoKiemTra data, String employee, boolean complete) throws SQLException {
            saves.incrementAndGet(); await(release);
            if (fail) throw new SQLException("Lỗi lưu giả lập, không truy cập SQL Server");
            ChiTietKiemTra item = data.getHangMuc().get(0);
            report = new BaoCaoKiemTra("BKT-SAVED", receipt, data.getNguoiKiemTra(), data.getSoKm(), "", complete,
                    List.of(new ChiTietKiemTra("CTKT-SAVED", null, item.getKhuVuc(), item.getTen(), false, item.getTrangThai(), item.getGhiChu())));
            completed = complete;
        }
    }
    private static PhieuTiepNhan receipt(String code) {
        return receipt(code, false);
    }
    private static PhieuTiepNhan receipt(String code, boolean isNew) {
        KhachHang customer = new KhachHang("KH-SMOKE", "Khách kiểm thử", "0901234567");
        return new PhieuTiepNhan(code, customer, new Xe("XE-SMOKE", customer, "51A-12345", "Toyota", "Vios"),
                "Kiểm tra phanh", LocalDateTime.of(2026, 12, 7, 10, 0), null, null, false, false, isNew);
    }
    private static void await(CountDownLatch latch) throws SQLException {
        try { if (!latch.await(10, TimeUnit.SECONDS)) throw new SQLException("Fake DAO timeout"); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new SQLException(e); }
    }
    private interface Action { void run() throws Exception; }
    private interface Check { boolean test() throws Exception; }
    private static void edt(Action action) throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { action.run(); } catch (Throwable e) { failure.set(e); } });
        if (failure.get() != null) throw new AssertionError(failure.get());
    }
    private static void waitFor(Check check, String label) throws Exception {
        for (int i = 0; i < 240; i++) { AtomicReference<Boolean> done = new AtomicReference<>(false); edt(() -> done.set(check.test())); if (done.get()) return; Thread.sleep(25); }
        throw new AssertionError("Timeout: " + label);
    }
    private static <T> T get(Object target, String name, Class<T> type) throws Exception {
        Field field = target.getClass().getDeclaredField(name); field.setAccessible(true); return type.cast(field.get(target));
    }
    private static void call(Object target, String name, Class<?>[] types, Object... args) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name, types); method.setAccessible(true); method.invoke(target, args);
    }
    private static void check(boolean condition, String label) { assertions++; if (!condition) throw new AssertionError(label); }
}