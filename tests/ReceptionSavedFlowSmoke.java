import dao.PhieuTiepNhanDAO;
import entity.HoSoLeTan;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import entity.ThongTinGarage;
import entity.Xe;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.print.PrintService;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import ui.component.ThemeFlatLaf;
import ui.dialog.letan.InPhieuTiepNhanDialog;
import ui.screen.letan.HoSoLeTanPanel;
import ui.screen.letan.PhieuTiepNhanPanel;

/** Actual form save handler + fake DAO -> actual list selection -> shared native print dialog. No real DB/print. */
public final class ReceptionSavedFlowSmoke {
    private static int assertions;
    private static final Xe XE = new Xe("XE-TEST", new KhachHang("KH-TEST", "Khách kiểm thử", "0901234567"),
            "51A-12345", "Toyota", "Vios");
    private static final AtomicReference<Throwable> ASYNC_ERROR = new AtomicReference<>();

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        Thread.setDefaultUncaughtExceptionHandler((t, ex) -> { ex.printStackTrace(); ASYNC_ERROR.set(ex); });
        try {
            edt(() -> {
                ThemeFlatLaf.caiDat();
                verifySuccess(false, false, null);
                verifySuccess(true, false, null);
                verifyMissingOrCancelled();
                return null;
            });
            if (desktop) {
                verifySaveFailures();
                verifyPostSaveFailure();
                Path output = args.length > 1 ? Path.of(args[1]) : null;
                edt(() -> { verifySuccess(false, true, output); return null; });
            }
            check(ASYNC_ERROR.get() == null, "No asynchronous exception");
            System.out.println("PASS ReceptionSavedFlowSmoke: " + assertions + " assertions; desktop=" + desktop
                    + "; fake save/list DAO, no DB or physical print");
        } finally {
            edt(() -> { for (Window window : Window.getWindows()) window.dispose(); return null; });
        }
    }

    private static void verifySuccess(boolean queued, boolean desktop, Path output) throws Exception {
        PhieuTiepNhan saved = record(queued);
        HoSoLeTan target = new HoSoLeTan(saved, "CHO_KIEM_TRA", null, 0, 0, false);
        TestList list = new TestList();
        list.rows = List.of(new HoSoLeTan(record(false, "PTN-OTHER"), "CHO_KIEM_TRA", null, 0, 0, false), target);
        // Set stale search/history/status/order/page before returning from the form.
        get(list, HoSoLeTanPanel.class, "txtTim", JTextField.class).setText("xe cũ");
        set(list, HoSoLeTanPanel.class, "maXe", "XE-OLD");
        get(list, HoSoLeTanPanel.class, "cmbTrangThai", JComboBox.class).setSelectedIndex(2);
        get(list, HoSoLeTanPanel.class, "cmbSapXep", JComboBox.class).setSelectedIndex(1);
        set(list, HoSoLeTanPanel.class, "trang", 8);
        JTable table = get(list, HoSoLeTanPanel.class, "tbl", JTable.class);
        table.getRowSorter().toggleSortOrder(0);
        int previousLoads = list.loads;
        CardLayout layout = new CardLayout();
        JPanel cards = new JPanel(layout);
        AtomicInteger prints = new AtomicInteger();
        AtomicInteger callbacks = new AtomicInteger();
        AtomicInteger modalClosed = new AtomicInteger();
        FakeDAO dao = new FakeDAO(saved);
        TestForm[] formRef = new TestForm[1];
        JFrame owner = desktop ? new JFrame("Kiểm thử lưu tiếp nhận → chọn dòng → mở in (không DB)") : null;
        list.datSuKienInPhieu((data, button) -> {
            check(data == target, "Print uses exact freshly saved receipt, not first or stale row");
            check(table.getSelectedRow() >= 0 && table.getValueAt(table.getSelectedRow(), 0).equals(saved.getMaPhieu()),
                    "Exact row is already selected before print opens");
            check(!formRef[0].isShowing() && list.isShowing(), "List is visible and form is hidden before preview");
            check(button.isEnabled(), "List print button available");
            prints.incrementAndGet();
            if (!desktop) return;
            TestPrint.open(owner, button, () -> data,
                    () -> new ThongTinGarage(1, "Garage kiểm thử", "Địa chỉ", "0281234567"), (loaded, garage) -> {
                        TestPrint dialog = new TestPrint(owner, loaded, garage);
                        Timer close = new Timer(800, e -> {
                            try {
                                check(dialog.isShowing() && dialog.isModal() && dialog.getOwner() == owner,
                                        "Real shared print dialog is modal, showing and owned");
                                check(table.getSelectedRow() >= 0 && saved.getMaPhieu().equals(
                                        table.getValueAt(table.getSelectedRow(), 0)), "Selection remains while preview is open");
                                if (output != null) {
                                    Files.createDirectories(output);
                                    capture(owner, output.resolve("saved-list-under-preview.png"));
                                    capture(dialog, output.resolve("saved-print-dialog.png"));
                                }
                                dialog.getRootPane().getActionForKeyStroke(KeyStroke.getKeyStroke("ESCAPE"))
                                        .actionPerformed(new ActionEvent(dialog, ActionEvent.ACTION_PERFORMED, "ESCAPE"));
                                check(!dialog.isShowing(), "Escape closes preview without physical print");
                                modalClosed.incrementAndGet();
                            } catch (Throwable ex) { ASYNC_ERROR.set(ex); dialog.dispose(); }
                        });
                        close.setRepeats(false); close.start();
                        dialog.setVisible(true);
                    });
        });
        TestForm form = new TestForm(phieu -> {
            check(phieu == saved, "Callback receives returned entity after successful save");
            check(dao.saves == 1, "One save before callback");
            callbacks.incrementAndGet();
            layout.show(cards, "list");
            // A reentrant submit after hide/reset must still be blocked.
            invokeSave(formRef[0]);
            check(list.moPhieuVuaTaoVaIn(phieu.getMaPhieu()), "New receipt found and selected");
        }, dao);
        formRef[0] = form;
        cards.add(form, "form"); cards.add(list, "list");
        if (desktop) { owner.setContentPane(cards); owner.setSize(1400, 900); owner.setLocationRelativeTo(null); owner.setVisible(true); }
        else cards.addNotify();
        try {
            fill(form);
            get(form, PhieuTiepNhanPanel.class, "btnLuu", JButton.class).doClick(0);
            check(dao.saves == 1 && callbacks.get() == 1 && prints.get() == 1, "Save -> return -> select -> print runs once");
            check(list.loads == previousLoads + 1, "Only one list reload after save");
            check(get(list, HoSoLeTanPanel.class, "trang", Integer.class) == 1, "Old pagination reset");
            check(get(list, HoSoLeTanPanel.class, "maXe", String.class).isEmpty(), "Old vehicle filter reset");
            check(get(list, HoSoLeTanPanel.class, "trangThai", String.class).isEmpty(), "Cancelled/status filter reset");
            check(get(list, HoSoLeTanPanel.class, "txtTim", JTextField.class).getText().equals(saved.getMaPhieu()), "Search targets saved ID");
            check(table.getRowSorter().getSortKeys().isEmpty(), "Stale table sorting reset");
            check(table.convertRowIndexToModel(table.getSelectedRow()) == 1, "Not assuming new receipt is row zero");
            check(get(form, PhieuTiepNhanPanel.class, "txtKm", JTextField.class).getText().isEmpty(), "Leaving clears draft form");
            check(get(form, PhieuTiepNhanPanel.class, "cmbXe", JComboBox.class).getSelectedItem() == null, "Leaving clears selected vehicle");
            get(form, PhieuTiepNhanPanel.class, "btnLuu", JButton.class).doClick(0);
            check(dao.saves == 1 && prints.get() == 1, "No duplicate save/preview from second click");
            if (desktop) {
                // Nested event loop lets SwingWorker open/close the actual modal while this test remains on EDT.
                java.awt.SecondaryLoop loop = java.awt.Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
                long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(15);
                Timer wait = new Timer(30, e -> {
                    if (modalClosed.get() == 1 || ASYNC_ERROR.get() != null || System.nanoTime() > deadline) loop.exit();
                });
                wait.start(); loop.enter(); wait.stop();
                check(modalClosed.get() == 1 && ASYNC_ERROR.get() == null, "Automatic print preview opened and closed successfully");
                check(saved.getMaPhieu().equals(table.getValueAt(table.getSelectedRow(), 0)), "Closing preview leaves saved row selected");
                java.awt.SecondaryLoop focusLoop = java.awt.Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
                Timer focusWait = new Timer(300, e -> focusLoop.exit());
                focusWait.setRepeats(false); focusWait.start(); focusLoop.enter();
                check(table.isFocusOwner(), "Keyboard focus returns to selected table after preview closes");
                if (output != null) capture(owner, output.resolve("saved-selected-row.png"));
            }
        } finally {
            get(form, PhieuTiepNhanPanel.class, "henTraCuu", Timer.class).stop();
            if (desktop) owner.dispose(); else cards.removeNotify();
        }
    }

    private static void verifyMissingOrCancelled() throws Exception {
        TestList list = new TestList();
        AtomicInteger prints = new AtomicInteger();
        list.datSuKienInPhieu((h, b) -> prints.incrementAndGet());
        check(!list.moPhieuVuaTaoVaIn("PTN-MISSING"), "Missing/reload failure cannot open wrong receipt");
        check(prints.get() == 0, "No preview for missing row");
        list.rows = List.of(new HoSoLeTan(record(false), "DA_HUY", null, 0, 0, false));
        check(list.moPhieuVuaTaoVaIn(record(false).getMaPhieu()), "Cancelled row can still be selected");
        check(prints.get() == 0, "Cancelled receipt cannot print");
    }

    private static void verifySaveFailures() throws Exception {
        edt(() -> {
            FakeDAO dao = new FakeDAO(record(false)); dao.fail = true;
            AtomicInteger callbacks = new AtomicInteger();
            TestForm form = new TestForm(p -> callbacks.incrementAndGet(), dao);
            JFrame frame = new JFrame("Test lỗi lưu"); frame.setContentPane(form); frame.setSize(1400, 900); frame.setVisible(true);
            Timer dismiss = new Timer(25, e -> {
                for (Window w : Window.getWindows()) if (w.isShowing()) {
                    JOptionPane pane = pane(w);
                    if (pane != null) pane.setValue(JOptionPane.OK_OPTION);
                }
            });
            dismiss.start();
            try {
                fill(form);
                get(form, PhieuTiepNhanPanel.class, "btnLuu", JButton.class).doClick(0);
                check(callbacks.get() == 0, "Save failure does not navigate or print");
                check(form.isShowing() && !get(form, PhieuTiepNhanPanel.class, "daLuu", Boolean.class), "Failure stays on unsaved form");
                check(get(form, PhieuTiepNhanPanel.class, "txtKm", JTextField.class).getText().equals("12345"), "Save error preserves km");
                check(get(form, PhieuTiepNhanPanel.class, "txaYeuCau", JTextArea.class).getText().equals("Kiểm tra phanh"), "Save error preserves request");
                check(get(form, PhieuTiepNhanPanel.class, "cmbXe", JComboBox.class).getSelectedItem() == XE, "Save error preserves vehicle");
                check(get(form, PhieuTiepNhanPanel.class, "btnLuu", JButton.class).isEnabled(), "Save error allows retry");
                // Negative input must fail validation before reaching DAO.
                int calls = dao.saves;
                get(form, PhieuTiepNhanPanel.class, "txtKm", JTextField.class).setText("abc");
                get(form, PhieuTiepNhanPanel.class, "chkXacNhan", JCheckBox.class).doClick(0);
                get(form, PhieuTiepNhanPanel.class, "btnLuu", JButton.class).doClick(0);
                check(dao.saves == calls && callbacks.get() == 0, "Invalid km cannot call DAO or navigate");
                check(get(form, PhieuTiepNhanPanel.class, "txtKm", JTextField.class).getText().equals("abc"), "Invalid data preserved for correction");
            } finally { dismiss.stop(); frame.dispose(); }
            return null;
        });
    }

    private static void verifyPostSaveFailure() throws Exception {
        edt(() -> {
            FakeDAO dao = new FakeDAO(record(false));
            AtomicInteger alerts = new AtomicInteger();
            AtomicReference<String> message = new AtomicReference<>();
            TestForm form = new TestForm(p -> { throw new IllegalStateException("Không tải được màn hình giả lập"); }, dao);
            JFrame frame = new JFrame("Test lỗi sau lưu"); frame.setContentPane(form); frame.setSize(1400, 900); frame.setVisible(true);
            Timer dismiss = new Timer(25, e -> {
                for (Window w : Window.getWindows()) if (w.isShowing()) {
                    JOptionPane pane = pane(w);
                    if (pane != null) {
                        alerts.incrementAndGet(); message.set(String.valueOf(pane.getMessage()));
                        pane.setValue(JOptionPane.OK_OPTION);
                    }
                }
            });
            dismiss.start();
            try {
                fill(form);
                get(form, PhieuTiepNhanPanel.class, "btnLuu", JButton.class).doClick(0);
                check(dao.saves == 1 && alerts.get() == 1, "Post-save failure reports one warning without retrying save");
                check(message.get().contains("đã lưu thành công") && message.get().contains("không cần tạo phiếu mới"),
                        "Post-commit warning clearly distinguishes saved receipt from preview failure");
                check(get(form, PhieuTiepNhanPanel.class, "daLuu", Boolean.class), "Post-save error preserves successful-save state");
                invokeSave(form);
                check(dao.saves == 1, "Post-save error cannot duplicate receipt");
            } finally { dismiss.stop(); frame.dispose(); }
            return null;
        });
    }

    private static void fill(PhieuTiepNhanPanel form) throws Exception {
        check(form.moTiepNhan(XE, null), "Vehicle prefill accepted");
        get(form, PhieuTiepNhanPanel.class, "txtKm", JTextField.class).setText("12345");
        get(form, PhieuTiepNhanPanel.class, "txaYeuCau", JTextArea.class).setText("Kiểm tra phanh");
        get(form, PhieuTiepNhanPanel.class, "txaTaiSan", JTextArea.class).setText("Chìa khóa");
        get(form, PhieuTiepNhanPanel.class, "txaTinhTrang", JTextArea.class).setText("Trầy cửa trái");
        get(form, PhieuTiepNhanPanel.class, "chkXacNhan", JCheckBox.class).doClick(0);
    }

    private static PhieuTiepNhan record(boolean queued) { return record(queued, "PTN-TEST"); }
    private static PhieuTiepNhan record(boolean queued, String id) {
        LocalDateTime time = LocalDateTime.of(2026, 12, 7, 10, 30);
        return new PhieuTiepNhan(id, XE, 12345, "Trầy cửa trái", "Chìa khóa", "Kiểm tra phanh", time,
                queued ? null : new NhanVien("NV-KT", "Nhân viên kiểm tra"), queued ? "HANG_CHO" : "DA_PHAN_CONG", time.plusMinutes(30));
    }

    private static final class FakeDAO extends PhieuTiepNhanDAO {
        private final PhieuTiepNhan result;
        private int saves;
        private boolean fail;
        FakeDAO(PhieuTiepNhan result) { this.result = result; }
        @Override public PhieuTiepNhan luu(Xe xe, long km, String state, String assets, String request,
                boolean confirmed, PhieuTiepNhan original) throws SQLException {
            saves++;
            check(SwingUtilities.isEventDispatchThread(), "Save handler runs on EDT");
            check(xe == XE && km == 12345 && confirmed && original == null, "DAO receives entered receipt data");
            if (fail) throw new SQLException("Lỗi lưu giả lập, không ghi DB");
            return result;
        }
    }

    private static final class TestForm extends PhieuTiepNhanPanel {
        private static final long serialVersionUID = 1L;
        private final FakeDAO dao;
        TestForm(Consumer<PhieuTiepNhan> callback, FakeDAO dao) { super(() -> { }, callback); this.dao = dao; }
        @Override protected PhieuTiepNhanDAO taoPhieuTiepNhanDAO() { return dao; }
    }

    private static final class TestList extends HoSoLeTanPanel {
        private static final long serialVersionUID = 1L;
        private List<HoSoLeTan> rows = List.of();
        private int loads;
        TestList() { super(() -> { }, h -> { }); }
        @Override public void lamMoi() {
            loads++;
            set(this, HoSoLeTanPanel.class, "danhSach", rows);
            DefaultTableModel model = get(this, HoSoLeTanPanel.class, "mau", DefaultTableModel.class);
            model.setRowCount(0);
            for (HoSoLeTan h : rows) model.addRow(new Object[] {h.getPhieu().getMaPhieu(), XE.getBienSo(),
                    XE.getKhachHang().getHoTen(), h.getPhieu().getThoiGianNhan(), h.getTrangThai(), "Kiểm tra", "0/0", null});
            get(this, HoSoLeTanPanel.class, "pnlTrang", ui.component.PhanTrangPanel.class).capNhatDuLieu(1, rows.size());
        }
    }

    private static final class TestPrint extends InPhieuTiepNhanDialog {
        private static final long serialVersionUID = 1L;
        TestPrint(Window owner, HoSoLeTan data, ThongTinGarage garage) {
            super(owner, data, garage, () -> { throw new AssertionError("No physical printing"); }, () -> new PrintService[0]);
        }
        static void open(Component owner, JButton button, Callable<HoSoLeTan> data, Callable<ThongTinGarage> garage,
                BiConsumer<HoSoLeTan, ThongTinGarage> open) { mo(owner, button, data, garage, open); }
    }

    private static void capture(Window window, Path path) throws Exception {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(window.getWidth(), window.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = image.createGraphics();
        try { window.printAll(g); } finally { g.dispose(); }
        ImageIO.write(image, "png", path.toFile());
    }

    private static void invokeSave(PhieuTiepNhanPanel form) {
        try { Method m = PhieuTiepNhanPanel.class.getDeclaredMethod("luu"); m.setAccessible(true); m.invoke(form); }
        catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static JOptionPane pane(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JOptionPane p) return p;
            if (c instanceof Container con) { JOptionPane p = pane(con); if (p != null) return p; }
        }
        return null;
    }
    private static <T> T get(Object obj, Class<?> type, String name, Class<T> valueType) {
        try { Field f = type.getDeclaredField(name); f.setAccessible(true); return valueType.cast(f.get(obj)); }
        catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static void set(Object obj, Class<?> type, String name, Object value) {
        try { Field f = type.getDeclaredField(name); f.setAccessible(true); f.set(obj, value); }
        catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static <T> T edt(Callable<T> action) throws Exception {
        AtomicReference<T> result = new AtomicReference<>(); AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { result.set(action.call()); } catch (Throwable ex) { error.set(ex); } });
        if (error.get() != null) throw new AssertionError(error.get());
        return result.get();
    }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}