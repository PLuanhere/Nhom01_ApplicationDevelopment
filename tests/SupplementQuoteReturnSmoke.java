import dao.BaoGiaDAO;
import dao.PhatSinhDAO;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.KhachHang;
import entity.KyNang;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.VatTuPhatSinh;
import entity.Xe;
import java.awt.CardLayout;
import java.awt.Window;
import java.lang.reflect.Field;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import ui.component.ThemeFlatLaf;
import ui.dialog.kiemtra.PhatSinhDialog;
import ui.screen.kiemtra.BaoGiaPanel;

/** Desktop modal save/return and cancel using fake DAOs only, no database. */
public final class SupplementQuoteReturnSmoke {
    private static int assertions;
    private static final DichVu SERVICE = new DichVu("DV-RETURN", "Kiểm tra phanh", "Phanh",
            new KyNang("KN-RETURN", "Phanh", ""), "Lần", 100000, 30, "", true, 8250L);
    public static void main(String[] args) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame("Phát sinh — quay về trang trước (DAO giả lập)");
            try {
                ThemeFlatLaf.caiDat();
                FakeSupplement dao = new FakeSupplement(); FakeQuote quotes = new FakeQuote();
                int[] notifications = {0}; TestPanel panel = new TestPanel(dao, quotes, () -> notifications[0]++);
                frame.setContentPane(panel); frame.setSize(1280, 768); frame.setVisible(true);
                JTabbedPane tabs = (JTabbedPane) get(panel, BaoGiaPanel.class, "tabDanhSach");
                JTextField search = (JTextField) get(panel, BaoGiaPanel.class, "txtTim");
                JTable table = (JTable) get(panel, BaoGiaPanel.class, "tblPhatSinh");
                tabs.setSelectedIndex(2); search.setText("PTN-RETURN");
                set(panel, "trang", 3); panel.lamMoi();
                table.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(0, SortOrder.DESCENDING)));
                table.setRowSelectionInterval(table.convertRowIndexToView(1), table.convertRowIndexToView(1));
                int loads = dao.loads;
                panel.save = true;
                check(panel.moPhatSinh("PS-02"), "Open and save supplement successfully");
                check(dao.saves == 1 && notifications[0] == 1, "One save and one notification refresh");
                check(!panel.dialog.isDisplayable(), "Save closes modal and reveals previous page");
                check(tabs.getSelectedIndex() == 2 && (Integer) get(panel, BaoGiaPanel.class, "trang") == 3, "Retain supplement tab and page three");
                check(search.getText().equals("PTN-RETURN") && dao.query.equals(search.getText()) && dao.page == 3, "Retain original search and page for reload");
                check(dao.loads == loads + 1, "Refresh previous list once after modal closes");
                check("PS-02".equals(table.getValueAt(table.getSelectedRow(), 0)), "Restore selected row by ID under sorting");
                check("200.000 đ".equals(table.getValueAt(table.getSelectedRow(), 4)), "Previous list displays updated price");
                check(quotes.loads == 0, "Do not navigate to or reload original quotation");
                panel.save = false; loads = dao.loads;
                check(panel.moPhatSinh("PS-02"), "Cancel supplement editor");
                check(dao.saves == 1 && notifications[0] == 1 && dao.loads == loads, "Cancel neither saves nor refreshes list");
                check(tabs.getSelectedIndex() == 2 && "PS-02".equals(table.getValueAt(table.getSelectedRow(), 0)), "Cancel preserves tab and selection");

                tabs.setSelectedIndex(1); search.setText("BG-RETURN"); set(panel, "trang", 2);
                JPanel cards = (JPanel) get(panel, BaoGiaPanel.class, "pnlThe");
                ((CardLayout) cards.getLayout()).show(cards, "CT");
                JTextField duration = (JTextField) get(panel, BaoGiaPanel.class, "txtThoiGian"); duration.setText("45");
                set(panel, "coThayDoi", true);
                set(panel, "dangNhapGia", true);
                panel.save = true; loads = dao.loads;
                check(panel.moPhatSinh("PS-02"), "Save supplement opened from existing quotation detail");
                check(cards.getComponent(1).isVisible() && !cards.getComponent(0).isVisible(), "Return to quotation detail, not forced supplements list");
                check(tabs.getSelectedIndex() == 1 && search.getText().equals("BG-RETURN") && (Integer) get(panel, BaoGiaPanel.class, "trang") == 2, "Preserve original quotation context");
                check(duration.getText().equals("45") && dao.loads == loads, "Do not replace detail or reload hidden list");
                check((Boolean) get(panel, BaoGiaPanel.class, "coThayDoi")
                        && (Boolean) get(panel, BaoGiaPanel.class, "dangNhapGia"), "Preserve unsaved quotation edit state behind modal");
                check(dao.saves == 2 && notifications[0] == 2, "Second save refreshes notifications exactly once");
            } catch (Throwable ex) { error.set(ex); }
            finally { for (Window w : frame.getOwnedWindows()) w.dispose(); frame.dispose(); }
        });
        if (error.get() != null) throw new AssertionError(error.get());
        System.out.println("PASS SupplementQuoteReturnSmoke: " + assertions + " assertions; desktop modal, fake DAOs, no DB");
    }

    private static final class TestPanel extends BaoGiaPanel {
        private static final long serialVersionUID = 1L;
        final FakeSupplement dao; final FakeQuote quotes; boolean save; PhatSinhDialog dialog;
        TestPanel(FakeSupplement dao, FakeQuote quotes, Runnable after) { super(after, quotes, dao); this.dao = dao; this.quotes = quotes; }
        @Override protected PhatSinhDialog taoHopThoaiPhatSinh(HoSoPhatSinh ps, Runnable after) throws SQLException {
            dialog = new PhatSinhDialog(SwingUtilities.getWindowAncestor(this), ps, after, dao, quotes);
            Timer timer = new Timer(150, e -> {
                try {
                    if (save) {
                        ((JTextField) get(dialog, PhatSinhDialog.class, "txtCong")).setText("200000");
                        ((JButton) get(dialog, PhatSinhDialog.class, "btnLuu")).doClick(0);
                    } else dialog.dispose();
                } catch (Exception ex) { dialog.dispose(); throw new AssertionError(ex); }
            }); timer.setRepeats(false); timer.start(); return dialog;
        }
    }
    private static final class FakeQuote extends BaoGiaDAO {
        int loads;
        @Override public List<DichVu> layDichVu() { return List.of(SERVICE); }
        @Override public Map<String, Double> layTonKhaDung(List<ChiTietBaoGia> rows) { return Map.of(); }
        @Override public int demBaoGia(String query) { return 20; }
        @Override public List<BaoGia> timKiem(String query, int page) { loads++; return List.of(); }
    }
    private static final class FakeSupplement extends PhatSinhDAO {
        int saves; int loads; int page; String query; long price = 100000;
        @Override public int dem(String query) { return 30; }
        @Override public List<HoSoPhatSinh> danhSach(String query, int page) { loads++; this.query = query; this.page = page; return List.of(lay("PS-01"), lay("PS-02")); }
        @Override public HoSoPhatSinh lay(String id) {
            KhachHang customer = new KhachHang("KH-RETURN", "Khách kiểm thử", "0901234567");
            Xe car = new Xe("XE-RETURN", customer, "51A-12345", "Toyota", "Vios");
            PhieuTiepNhan ticket = new PhieuTiepNhan("PTN-RETURN", customer, car, "Kiểm tra", LocalDateTime.now(), LocalDateTime.now().plusHours(2), null, false, false, false);
            PhieuSuaChua repair = new PhieuSuaChua(); repair.setPhieuTiepNhan(ticket);
            return new HoSoPhatSinh(id, repair, "Phanh mòn", "Bảo dưỡng", SERVICE, null, 1, price, 0, 30,
                    "CHO_KHACH_DUYET", LocalDateTime.now(), 0, false, "", List.of());
        }
        @Override public void luuGia(HoSoPhatSinh old, DichVu service, List<VatTuPhatSinh> stocks, long price, int minutes) { saves++; this.price = price; }
        @Override public String thongTinXuLy(String id) { return "Đang chờ khách duyệt"; }
    }
    private static Object get(Object object, Class<?> type, String name) throws Exception { Field f = type.getDeclaredField(name); f.setAccessible(true); return f.get(object); }
    private static void set(Object panel, String name, Object value) throws Exception { Field f = BaoGiaPanel.class.getDeclaredField(name); f.setAccessible(true); f.set(panel, value); }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}