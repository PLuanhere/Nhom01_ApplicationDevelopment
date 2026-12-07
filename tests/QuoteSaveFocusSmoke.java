import dao.BaoGiaDAO;
import entity.BaoCaoKiemTra;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.KhachHang;
import entity.KyNang;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.Robot;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.BaoGiaPanel;

/** Full save/navigation via fake DAO; no JDBC, database access or writes. */
public final class QuoteSaveFocusSmoke {
    private static int assertions;
    private static JFrame window;
    private static BaoGiaPanel panel;
    private static JTable table;

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        try {
            edt(() -> { ThemeFlatLaf.caiDat(); verify(desktop); });
            if (desktop) {
                new Robot().waitForIdle();
                edt(() -> {
                    check(KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() == table,
                            "Keyboard focus lands on saved quotation table after layout");
                    JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, table);
                    check(scroll.getViewport().getViewRect().intersects(table.getCellRect(table.getSelectedRow(), 0, true)),
                            "Saved quotation is visible after deferred scroll");
                });
            }
            System.out.println("PASS QuoteSaveFocusSmoke: " + assertions + " assertions; desktop=" + desktop + "; fake DAO, no DB");
        } finally { edt(() -> { if (window != null) window.dispose(); }); }
    }

    private static void verify(boolean desktop) throws Exception {
        FakeDAO dao = new FakeDAO();
        int[] callbacks = {0};
        panel = new BaoGiaPanel(() -> callbacks[0]++, dao);
        table = (JTable) get(panel, "tblBaoGia");
        JTabbedPane tabs = (JTabbedPane) get(panel, "tabDanhSach");
        JTextField search = (JTextField) get(panel, "txtTim");
        JLabel status = (JLabel) get(panel, "lblTrangThai");
        prepare(panel);
        search.setText("bộ lọc cũ không khớp"); set(panel, "trang", 7);
        table.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(0, SortOrder.DESCENDING)));
        if (desktop) {
            window = new JFrame("Báo giá — lưu và chọn dòng (DAO giả lập)");
            window.setContentPane(panel); window.setSize(1280, 768); window.setVisible(true);
        } else panel.setSize(1280, 768);
        call(panel, "luu"); layout(panel);
        check(dao.saves == 1 && callbacks[0] == 1, "One save and one notification callback");
        check(dao.counts == 1 && dao.loads == 1, "Changing tab reloads list only once");
        check(tabs.getSelectedIndex() == 1, "Return to saved quotations tab, not inspection or supplements");
        check(dao.saved.getMaBaoGia().equals(search.getText()) && search.getText().equals(dao.query), "Old search replaced by saved quotation code");
        check(dao.page == 1 && (Integer) get(panel, "trang") == 1, "Old page seven resets to page one");
        check(table.getRowCount() == 10, "Ten-row page retained");
        check(table.convertRowIndexToModel(table.getSelectedRow()) == 9, "Select by exact saved ID, not first model row");
        check(dao.saved.getMaBaoGia().equals(table.getValueAt(table.getSelectedRow(), 0)), "Sorted view selects saved quotation, not prefix match");
        for (int c = 0; c < table.getColumnCount(); c++) check(table.isCellSelected(table.getSelectedRow(), c), "Highlight all columns of saved row");
        check(!((Boolean) get(panel, "dangNhapGia")) && !((Boolean) get(panel, "coThayDoi")), "Successful save leaves editing and dirty modes");
        check(!((JButton) get(panel, "btnLuu")).isEnabled(), "Save button disabled after success");
        check(status.getText().contains(dao.saved.getMaBaoGia()) && status.getText().contains("Enter"), "Success message identifies saved row and keyboard action");
        check(((JPanel) get(panel, "pnlThe")).getComponent(0).isVisible(), "List card visible after save");

        // Saving a new version while already on the quotations tab must also reload/select once.
        prepare(panel); call(panel, "luu"); layout(panel);
        check(dao.saves == 2 && dao.loads == 2 && callbacks[0] == 2, "Save from existing quotations tab still refreshes once");
        check(dao.saved.getMaBaoGia().equals(table.getValueAt(table.getSelectedRow(), 0)), "Latest saved version selected");

        FakeDAO invalidDao = new FakeDAO(); BaoGiaPanel invalid = new BaoGiaPanel(() -> { }, invalidDao);
        prepare(invalid);
        JTable details = (JTable) get(invalid, "tblDong");
        check(details.editCellAt(0, 4), "Begin editing quantity before save");
        text((Container) details.getEditorComponent()).setText("0");
        call(invalid, "luu");
        check(invalidDao.saves == 0 && invalidDao.loads == 0, "Invalid quantity does not save or navigate");
        check((Boolean) get(invalid, "dangNhapGia") && details.isEditing(), "Invalid quantity retains editing screen and input");
        check(((JPanel) get(invalid, "pnlThe")).getComponent(1).isVisible(), "Detail card remains visible on invalid save");
        details.getCellEditor().cancelCellEditing();

        FakeDAO failedLoad = new FakeDAO(); failedLoad.failRead = true;
        BaoGiaPanel failed = new BaoGiaPanel(() -> { }, failedLoad); prepare(failed); call(failed, "luu");
        JLabel error = (JLabel) get(failed, "lblTrangThai");
        check(failedLoad.saves == 1 && error.getText().contains("Không tải được dữ liệu"), "Save followed by read failure preserves reload error");
        check(((JTable) get(failed, "tblBaoGia")).getSelectedRow() == -1, "No phantom row selection after failed reload");
    }

    private static void prepare(BaoGiaPanel p) throws Exception {
        set(p, "dangNhapGia", true); set(p, "coThayDoi", true);
        @SuppressWarnings("unchecked") List<ChiTietBaoGia> rows = (List<ChiTietBaoGia>) get(p, "cacDong");
        rows.clear(); rows.add(detail());
        ((JTextField) get(p, "txtThoiGian")).setText("30");
        call(p, "doiCheDo"); call(p, "veDong");
        JPanel cards = (JPanel) get(p, "pnlThe"); ((CardLayout) cards.getLayout()).show(cards, "CT");
    }

    private static ChiTietBaoGia detail() {
        DichVu service = new DichVu("DV-FOCUS", "Kiểm tra phanh", "Phanh", new KyNang("KN-FOCUS", "Phanh", ""), "Lần", 100000, 30, "", true, 8250L);
        return new ChiTietBaoGia("CT-FOCUS", null, service, null, service.getTenDichVu(), "Lần", 1, 100000, true, 8250L);
    }

    private static final class FakeDAO extends BaoGiaDAO {
        int saves; int counts; int loads; int page; String query; BaoGia saved; boolean failRead;
        @Override public Map<String, Double> layTonKhaDung(List<ChiTietBaoGia> rows) { return Map.of(); }
        @Override public BaoGia luu(BaoCaoKiemTra report, BaoGia previous, List<ChiTietBaoGia> rows, int minutes) {
            saves++; saved = quote("BG-FOCUS-V" + saves); saved.themChiTiet(detail()); return saved;
        }
        @Override public int demBaoGia(String keyword) throws SQLException {
            counts++; if (failRead) throw new SQLException("Lỗi tải giả lập"); return 10;
        }
        @Override public List<BaoGia> timKiem(String keyword, int requestedPage) {
            loads++; query = keyword; page = requestedPage;
            List<BaoGia> matches = new ArrayList<>();
            for (int i = 0; i < 9; i++) matches.add(quote(keyword + "-" + i));
            matches.add(saved); return matches;
        }
        private BaoGia quote(String code) {
            KhachHang customer = new KhachHang("KH-FOCUS", "Khách kiểm thử", "0901234567");
            Xe car = new Xe("XE-FOCUS", customer, "51A-12345", "Toyota", "Vios");
            PhieuTiepNhan ticket = new PhieuTiepNhan("PTN-FOCUS", customer, car, "Kiểm tra", LocalDateTime.now(), LocalDateTime.now().plusHours(2), null, false, false, false);
            BaoGia result = new BaoGia(); result.setMaBaoGia(code); result.setPhieuTiepNhan(ticket); result.setTrangThai("CHO_KHACH_DUYET"); return result;
        }
    }

    private static JTextField text(Container root) { for (Component c : root.getComponents()) { if (c instanceof JTextField t) return t; if (c instanceof Container nested) { JTextField t = text(nested); if (t != null) return t; } } return null; }
    private static Object get(Object p, String name) throws Exception { Field f = BaoGiaPanel.class.getDeclaredField(name); f.setAccessible(true); return f.get(p); }
    private static void set(Object p, String name, Object value) throws Exception { Field f = BaoGiaPanel.class.getDeclaredField(name); f.setAccessible(true); f.set(p, value); }
    private static void call(Object p, String name) throws Exception { Method m = BaoGiaPanel.class.getDeclaredMethod(name); m.setAccessible(true); m.invoke(p); }
    private static void layout(Container root) { root.doLayout(); for (Component c : root.getComponents()) if (c instanceof Container nested) layout(nested); }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
    private static void edt(Checked action) throws Exception { AtomicReference<Throwable> error = new AtomicReference<>(); SwingUtilities.invokeAndWait(() -> { try { action.run(); } catch (Throwable ex) { error.set(ex); } }); if (error.get() != null) throw new AssertionError(error.get()); }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
}