import entity.HoSoLeTan;
import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.ThongTinGarage;
import entity.Xe;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import javax.print.PrintService;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import ui.component.InChungTuDialog;
import ui.component.ThemeFlatLaf;
import ui.dialog.letan.InPhieuTiepNhanDialog;
import ui.screen.letan.ChiTietHoSoLeTanPanel;
import ui.screen.letan.HoSoLeTanPanel;

/** Bấm in từ danh sách/chi tiết mở thẳng modal chung, không thay card hoặc mất bộ lọc. */
public final class ReceptionPrintFlowSmoke {
    private static int assertions;
    private static final AtomicReference<Throwable> FAILURE = new AtomicReference<>();
    private static final ThongTinGarage GARAGE = new ThongTinGarage(1, "Garage kiểm thử", "Địa chỉ", "0281234567");

    public static void main(String[] args) {
        int exit = 0;
        Thread.setDefaultUncaughtExceptionHandler((thread, ex) -> { ex.printStackTrace(); FAILURE.set(ex); });
        try {
            edt(() -> { ThemeFlatLaf.caiDat(); return null; });
            verifyOpening();
            verifyRejectedData();
            verifyOwnerClosed();
            check(FAILURE.get() == null, "no async failure");
            System.out.println("PASS ReceptionPrintFlowSmoke: " + assertions + " assertions; direct shared dialog, no DB or physical print");
        } catch (Throwable ex) { ex.printStackTrace(); exit = 1; }
        finally {
            try { edt(() -> { for (Window w : Window.getWindows()) w.dispose(); return null; }); }
            catch (Exception ex) { ex.printStackTrace(); exit = 1; }
        }
        System.exit(exit);
    }

    private static void verifyOpening() throws Exception {
        HoSoLeTan hoSo = record("CHO_KIEM_TRA");
        AtomicReference<TestReception> opened = new AtomicReference<>();
        AtomicInteger loads = new AtomicInteger();
        CountDownLatch release = new CountDownLatch(1);
        JFrame frame = edt(() -> {
            JFrame w = new JFrame("Reception flow test");
            JPanel cards = new JPanel(new CardLayout());
            HoSoLeTanPanel list = new HoSoLeTanPanel(() -> { }, h -> { });
            ChiTietHoSoLeTanPanel detail = new ChiTietHoSoLeTanPanel(() -> { }, h -> { });
            set(detail, "hoSo", hoSo);
            button(detail, "In phiếu tiếp nhận").setEnabled(true);
            set(list, "danhSach", List.of(hoSo));
            JTable table = get(list, "tbl", JTable.class);
            ((DefaultTableModel) table.getModel()).addRow(new Object[] {"PTN-DIRECT"});
            table.setRowSelectionInterval(0, 0);
            JComboFilterState filter = new JComboFilterState(get(list, "cmbTrangThai", javax.swing.JComboBox.class).getSelectedIndex(),
                    get(list, "cmbSapXep", javax.swing.JComboBox.class).getSelectedIndex());
            list.putClientProperty("originalFilters", filter);
            Callable<HoSoLeTan> load = () -> {
                check(!SwingUtilities.isEventDispatchThread(), "load off EDT");
                loads.incrementAndGet();
                if (!release.await(8, TimeUnit.SECONDS)) throw new AssertionError("load release timeout");
                return hoSo;
            };
            BiConsumer<HoSoLeTan, JButton> print = (h, btn) -> TestReception.open(w, btn, load, () -> {
                check(!SwingUtilities.isEventDispatchThread(), "garage load off EDT");
                return GARAGE;
            }, (data, garage) -> {
                check(SwingUtilities.isEventDispatchThread(), "open dialog on EDT");
                check(data == hoSo && garage == GARAGE, "open with fresh loaded data");
                check(!btn.isEnabled(), "origin button stays locked until modal closes");
                TestReception dialog = new TestReception(w, data, garage);
                opened.set(dialog);
                dialog.setVisible(true);
            });
            list.datSuKienInPhieu(print);
            detail.datSuKienInPhieu(print);
            cards.add(list, "list"); cards.add(detail, "detail");
            w.setContentPane(cards); w.setSize(1100, 740); w.setVisible(true);
            return w;
        });
        try {
            JPanel cards = (JPanel) frame.getContentPane();
            HoSoLeTanPanel list = (HoSoLeTanPanel) cards.getComponent(0);
            ChiTietHoSoLeTanPanel detail = (ChiTietHoSoLeTanPanel) cards.getComponent(1);
            edt(() -> {
                JButton btn = button(list, "In phiếu tiếp nhận");
                btn.doClick(0);
                check(!btn.isEnabled(), "first click locks immediately");
                btn.doClick(0);
                TestReception.open(frame, btn, () -> { throw new AssertionError("duplicate request must be ignored"); },
                        () -> GARAGE, (h, g) -> { throw new AssertionError("duplicate dialog"); });
                return null;
            });
            release.countDown();
            await(() -> opened.get() != null && opened.get().isShowing()
                    && getShared(opened.get(), "lblSoTrang", JLabel.class).getText().equals("Trang 1 / 1"));
            edt(() -> {
                TestReception dialog = opened.get();
                check(dialog instanceof InChungTuDialog, "real reception wrapper uses common component");
                check(dialog.getOwner() == frame && dialog.isModal(), "preview owned modal dialog");
                check(countCombos(dialog.getContentPane()) == 2,
                        "real reception wrapper has only printer/orientation selectors, no paper selector");
                check(getShared(dialog, "banDangXem", utils.BanInChungTu.class) instanceof utils.BanInPhieuTiepNhan,
                        "real wrapper selects original A4 renderer");
                java.awt.print.PageFormat giay = getShared(dialog, "dinhDangTrang", java.awt.print.PageFormat.class);
                check(giay != null && Math.abs(giay.getWidth() - 210 * 72.0 / 25.4) < 0.01
                        && Math.abs(giay.getHeight() - 297 * 72.0 / 25.4) < 0.01,
                        "reception uses exact A4 paper dimensions");
                check(list.isVisible() && !detail.isVisible() && cards.getComponentCount() == 2,
                        "list remains current, no intermediary card created");
                check(get(list, "tbl", JTable.class).getSelectedRow() == 0, "selected row unchanged");
                JComboFilterState state = (JComboFilterState) list.getClientProperty("originalFilters");
                check(state.status == get(list, "cmbTrangThai", javax.swing.JComboBox.class).getSelectedIndex()
                        && state.sort == get(list, "cmbSapXep", javax.swing.JComboBox.class).getSelectedIndex(), "filters unchanged");
                getShared(dialog, "btnDong", JButton.class).doClick(0);
                return null;
            });
            await(() -> button(list, "In phiếu tiếp nhận").isEnabled());
            check(loads.get() == 1, "double click only loads once");
            opened.set(null);
            edt(() -> {
                ((CardLayout) cards.getLayout()).show(cards, "detail");
                button(detail, "In phiếu tiếp nhận").doClick(0);
                return null;
            });
            await(() -> opened.get() != null && opened.get().isShowing());
            edt(() -> {
                check(detail.isVisible() && cards.getComponentCount() == 2, "detail print also bypasses intermediary page");
                TestReception dialog = opened.get();
                check(countCombos(dialog.getContentPane()) == 2,
                        "detail entry also has no paper selector");
                Object key = dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                        .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
                dialog.getRootPane().getActionMap().get(key).actionPerformed(new ActionEvent(dialog, 0, "Esc"));
                return null;
            });
            await(() -> button(detail, "In phiếu tiếp nhận").isEnabled());
            check(loads.get() == 2, "both entry points use same loader");
        } finally { release.countDown(); edt(() -> { frame.dispose(); return null; }); }
    }

    private static void verifyRejectedData() throws Exception {
        for (HoSoLeTan data : new HoSoLeTan[] {null, record("DA_HUY")}) {
            AtomicInteger alerts = new AtomicInteger();
            JButton btn = new JButton("Print");
            Timer closeAlert = edt(() -> {
                Timer timer = new Timer(25, e -> {
                    for (Window w : Window.getWindows()) {
                        JOptionPane pane = findPane(w);
                        if (w.isShowing() && pane != null) {
                            alerts.incrementAndGet();
                            pane.setValue(JOptionPane.OK_OPTION);
                        }
                    }
                });
                timer.start();
                TestReception.open(null, btn, () -> data,
                        () -> { throw new AssertionError("invalid record should not load garage"); },
                        (h, g) -> { throw new AssertionError("invalid record should not open preview"); });
                return timer;
            });
            try { await(() -> btn.isEnabled() && alerts.get() == 1); }
            finally { edt(() -> { closeAlert.stop(); return null; }); }
            check(alerts.get() == 1, "missing/cancelled records rejected and button restored");
        }
    }

    private static void verifyOwnerClosed() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger opens = new AtomicInteger();
        JButton btn = new JButton("Print");
        edt(() -> {
            JFrame owner = new JFrame(); owner.pack();
            TestReception.open(owner, btn, () -> {
                release.await(8, TimeUnit.SECONDS);
                return record("CHO_KIEM_TRA");
            }, () -> GARAGE, (h, g) -> opens.incrementAndGet());
            owner.dispose();
            return null;
        });
        release.countDown();
        await(btn::isEnabled);
        check(opens.get() == 0, "closing owner during load does not open orphaned preview");
    }

    private static int countCombos(Container root) {
        int count = 0;
        for (Component component : root.getComponents()) {
            if (component instanceof javax.swing.JComboBox<?>) count++;
            if (component instanceof Container nested) count += countCombos(nested);
        }
        return count;
    }

    private static HoSoLeTan record(String status) {
        KhachHang customer = new KhachHang("KH1", "Nguyễn An", "0900123456");
        Xe car = new Xe("XE1", customer, "51A-12345", "Toyota", "Vios");
        return new HoSoLeTan(new PhieuTiepNhan("PTN-DIRECT", car, 1000, "Xe rung", "Chìa khóa", "Kiểm tra",
                LocalDateTime.of(2026, 12, 7, 10, 0), null, "", null), status, null, 0, 0, false);
    }

    private static final class TestReception extends InPhieuTiepNhanDialog {
        private static final long serialVersionUID = 1L;
        TestReception(Window parent, HoSoLeTan data, ThongTinGarage garage) {
            super(parent, data, garage, () -> { throw new AssertionError("offline preview never creates a print job"); },
                    () -> new PrintService[0]);
        }
        static void open(Component parent, JButton button, Callable<HoSoLeTan> data, Callable<ThongTinGarage> garage,
                BiConsumer<HoSoLeTan, ThongTinGarage> open) { mo(parent, button, data, garage, open); }
    }

    private record JComboFilterState(int status, int sort) { }
    private static <T> T get(Object object, String name, Class<T> type) {
        try { Field f = object.getClass().getDeclaredField(name); f.setAccessible(true); return type.cast(f.get(object)); }
        catch (Exception ex) { throw new AssertionError(ex); }
    }
    private static <T> T getShared(Object object, String name, Class<T> type) {
        try { Field f = InChungTuDialog.class.getDeclaredField(name); f.setAccessible(true); return type.cast(f.get(object)); }
        catch (Exception ex) { throw new AssertionError(ex); }
    }
    private static void set(Object object, String name, Object value) {
        try { Field f = object.getClass().getDeclaredField(name); f.setAccessible(true); f.set(object, value); }
        catch (Exception ex) { throw new AssertionError(ex); }
    }
    private static JButton button(Container parent, String text) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) return b;
            if (c instanceof Container child) { JButton b = button(child, text); if (b != null) return b; }
        }
        return null;
    }
    private static JOptionPane findPane(Container parent) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JOptionPane pane) return pane;
            if (c instanceof Container child) { JOptionPane p = findPane(child); if (p != null) return p; }
        }
        return null;
    }
    private static <T> T edt(Callable<T> action) throws Exception {
        AtomicReference<T> value = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { value.set(action.call()); } catch (Throwable ex) { error.set(ex); } });
        if (error.get() != null) throw new AssertionError(error.get());
        return value.get();
    }
    private static void await(java.util.function.BooleanSupplier condition) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
        while (System.nanoTime() < end) {
            if (FAILURE.get() != null) throw new AssertionError(FAILURE.get());
            if (edt(condition::getAsBoolean)) return;
            Thread.sleep(25);
        }
        throw new AssertionError("Timed out waiting for reception flow");
    }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); assertions++; }
}