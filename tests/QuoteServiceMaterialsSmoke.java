import dao.BaoGiaDAO;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.KyNang;
import entity.PhuTung;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.TableRowSorter;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.BaoGiaPanel;

/** Parent-child quotation UI, snapshots, pagination and selection. Fake picker, no JDBC. */
public final class QuoteServiceMaterialsSmoke {
    private static int assertions;
    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        Path output = args.length > 1 ? Path.of(args[1]) : null;
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try { ThemeFlatLaf.caiDat(); verify(desktop, output); }
            catch (Throwable e) { failure.set(e); }
        });
        if (failure.get() != null) throw new AssertionError(failure.get());
        System.out.println("PASS QuoteServiceMaterialsSmoke: " + assertions + " assertions; desktop=" + desktop + "; fake picker, no DB");
    }

    private static void verify(boolean desktop, Path output) throws Exception {
        TestPanel panel = new TestPanel();
        set(panel, "dangNhapGia", true);
        JTable table = (JTable) get(panel, "tblDong");
        JButton add = (JButton) get(panel, "btnThemVatTu");
        @SuppressWarnings("unchecked") JComboBox<DichVu> combo = (JComboBox<DichVu>) get(panel, "cmbDichVu");
        List<ChiTietBaoGia> rows = rows(panel);
        DichVu a = service("DV-A", "Bảo dưỡng phanh"), b = service("DV-B", "Thay dầu động cơ");
        combo.addItem(a); combo.addItem(b);
        call(panel, "doiCheDo");
        check(!add.isEnabled(), "No standalone material addition before selecting service row");
        call(panel, "themVatTu");
        check(panel.picks == 0 && panel.message.contains("Chọn dòng dịch vụ"), "Missing selection does not open picker");
        combo.setSelectedItem(a); call(panel, "themDichVu");
        combo.setSelectedItem(b); call(panel, "themDichVu");
        check(rows.size() == 2 && add.isEnabled(), "Adding service selects its row and enables contextual material action");
        table.setRowSelectionInterval(0, 0); // Combo still B: selected row A must win.
        check(((JLabel) get(panel, "lblDichVuChon")).getText().contains("DV-A"), "Context label names selected row, not combo");
        PhuTung stock = stock();
        panel.next = material(b, stock, "Lọc dầu", 2, 123456, 8250);
        add.doClick(0);
        check(panel.target.equals(a), "Picker uses selected service row even when combo points elsewhere");
        ChiTietBaoGia child = rows.get(1);
        check(child.getPhuTung() == stock && child.getDichVu().equals(a) && rows.get(2).getDichVu().equals(b), "Child inserted directly after its actual parent, before next service");
        check(child.getSoLuong() == 2 && child.getDonGia() == 123456 && child.getThueSuatVAT() == 8250, "Binding preserves quantity, pre-tax price and VAT snapshot");
        check(table.getSelectedRow() == 1 && !add.isEnabled(), "Added material selected but cannot act as parent");
        check(((JLabel) get(panel, "lblDichVuChon")).getText().contains("Vật tư thuộc: DV-A"), "Selected material context identifies its actual parent");
        check(table.getColumnName(3).equals("Thuộc dịch vụ") && table.getValueAt(1, 3).toString().equals("DV-A · Bảo dưỡng phanh"), "Table states exact parent code and snapshot name");
        table.setRowSelectionInterval(2, 2);
        panel.next = material(a, stock, "Lọc dầu cho dịch vụ khác", 1, 88888, 10000);
        add.doClick(0);
        check(rows.size() == 4 && rows.get(3).getDichVu().equals(b), "Same material in another service remains a separate child");
        table.setRowSelectionInterval(0, 0); panel.next = null; int count = rows.size(); add.doClick(0);
        check(rows.size() == count && table.getSelectedRow() == 0 && add.isEnabled(), "Cancel picker retains service selection and data");
        check(table.editCellAt(0, 4), "Service quantity remains editable");
        JTextField quantity = find((Container) table.getEditorComponent(), JTextField.class);
        quantity.setText("bad");
        check(!quantity.getText().equals("bad"), "Quantity filter rejects nonnumeric text before commit");
        quantity.setText("0"); int picks = panel.picks; add.doClick(0);
        check(panel.picks == picks && table.isEditing() && quantity.getText().equals("0"), "Invalid quantity blocks picker and retains input");
        quantity.setText("3"); check(table.getCellEditor().stopCellEditing(), "Valid quantity commits");
        check(rows.get(0).getSoLuong() == 3 && rows.get(1).getSoLuong() == 2, "Service quantity does not multiply materials");
        combo.setSelectedItem(b); call(panel, "themDichVu");
        check(rows.size() == 4 && table.getSelectedRow() == 2 && add.isEnabled(), "Existing service is selected without duplicating it or its materials");
        TableRowSorter<?> sorter = (TableRowSorter<?>) table.getRowSorter();
        for (int c = 0; c < table.getColumnCount(); c++) {
            check(!sorter.isSortable(c), "Header sorting disabled to preserve hierarchy: " + c);
            sorter.toggleSortOrder(c);
        }
        check(sorter.getSortKeys().isEmpty(), "Header clicks cannot detach materials from service");
        a.setTenDichVu("Tên danh mục đã thay đổi"); call(panel, "doiCheDo");
        check(table.getValueAt(1, 3).toString().equals("DV-A · Bảo dưỡng phanh"), "Parent reference uses quote snapshot, not renamed catalog");

        JPanel cards = (JPanel) get(panel, "pnlThe"); ((CardLayout) cards.getLayout()).show(cards, "CT");
        JFrame window = null;
        try {
            if (desktop) { window = new JFrame("Báo giá theo dịch vụ — không DB"); window.setContentPane(panel); window.setSize(1280, 768); window.setVisible(true); }
            else panel.setSize(1280, 768);
            layout(panel);
            table.clearSelection();
            JComponent parentRenderer = (JComponent) table.prepareRenderer(table.getCellRenderer(0, 2), 0, 2);
            int left = parentRenderer.getInsets().left;
            check(find(parentRenderer, JTextArea.class).getFont().isBold(), "Parent name is bold");
            check(parentRenderer.getBackground().equals(ThemeFlatLaf.MAU_CHINH_NHE), "Parent row has semantic green background");
            JComponent childRenderer = (JComponent) table.prepareRenderer(table.getCellRenderer(1, 2), 1, 2);
            check(childRenderer.getInsets().left > left, "Material indented beneath parent");
            check(find(childRenderer, JLabel.class).getIcon() != null, "Material image retained");
            for (int column = 0; column < table.getColumnCount(); column++) {
                table.prepareRenderer(table.getCellRenderer(0, column), 0, column);
                Component materialRenderer = table.prepareRenderer(table.getCellRenderer(1, column), 1, column);
                check(materialRenderer.getBackground().equals(table.getBackground()), "Shared renderer does not leak service background into material column " + column);
            }
            table.setRowSelectionInterval(0, 0);
            check(add.getWidth() >= add.getPreferredSize().width && ((JLabel) get(panel, "lblDichVuChon")).getWidth() > 200,
                    "Context action and label fit at 1280x768");
            if (output != null) {
                Files.createDirectories(output);
                BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics(); try { panel.printAll(g); } finally { g.dispose(); }
                ImageIO.write(image, "png", output.resolve("quote-service-materials-1280.png").toFile());
            }
            // Legacy materials and shuffled details must survive every render unchanged.
            DichVu missing = service("DV-MISSING", "Không có dòng dịch vụ");
            ChiTietBaoGia unlinked = material(null, stock, "Legacy chưa liên kết", 1, 444, 0);
            ChiTietBaoGia orphan = material(missing, stock, "Legacy thiếu cha", 1, 555, 5500);
            rows.clear();
            ChiTietBaoGia parentA = serviceRow(a, "Snapshot dịch vụ A"), parentB = serviceRow(b, "Snapshot dịch vụ B");
            rows.addAll(List.of(child, parentA, orphan, parentB, unlinked));
            call(panel, "veDong");
            check(rows.equals(List.of(parentA, child, parentB, orphan, unlinked)), "Lossless stable grouping, unmatched legacy details remain visible");
            List<ChiTietBaoGia> before = new ArrayList<>(rows); call(panel, "veDong");
            check(rows.equals(before), "Repeated rendering is stable and keeps snapshot identity");
            check(table.getValueAt(3, 3).toString().contains("Thiếu dòng") && table.getValueAt(4, 3).toString().contains("Chưa liên kết"), "Distinct visible warnings for legacy orphan and null parent");
            rows.clear(); rows.add(parentA);
            for (int i = 0; i < 10; i++) rows.add(material(a, stock, "Vật tư " + i, 1, 123, 8250));
            rows.add(parentB); set(panel, "trangDong", 2); call(panel, "veDong");
            check(table.getRowCount() == 2 && table.getValueAt(0, 3).toString().equals("DV-A · Snapshot dịch vụ A"), "Page two child still identifies off-page parent");
            table.setRowSelectionInterval(1, 1); panel.next = material(a, stock, "Vật tư của B", 1, 456, 10000); add.doClick(0);
            check(rows.get(12).getDichVu().equals(b) && table.getSelectedRow() == 2, "Page-two selected service adds/selects correct child");
            table.setRowSelectionInterval(1, 1); call(panel, "boDong");
            check(rows.size() == 11 && rows.stream().noneMatch(row -> b.equals(row.getDichVu())), "Removing service removes its children across group");
            BaoGia saved = new BaoGia(); saved.setTrangThai("DA_CHOT"); set(panel, "daDoc", saved); set(panel, "dangNhapGia", false); call(panel, "doiCheDo");
            check(!add.isEnabled() && !table.isCellEditable(0, 4), "Read-only quotation cannot add/edit materials");
            verifyApproval(a, b, stock);
        } finally { if (window != null) window.dispose(); }
    }

    private static void verifyApproval(DichVu a, DichVu b, PhuTung stock) {
        ChiTietBaoGia parentA = serviceRow(a, "A"), parentB = serviceRow(b, "B"), child = material(a, stock, "Vật tư A", 1, 100, 8250);
        parentA.setMaChiTiet("A"); parentB.setMaChiTiet("B"); child.setMaChiTiet("C");
        List<ChiTietBaoGia> rows = List.of(parentA, child, parentB);
        BaoGiaDAO.kiemTraDong(rows, 60); BaoGiaDAO.kiemTraLuaChon(rows, Set.of("A", "C"));
        check(true, "Existing DAO accepts grouped rows and matching parent-child approval");
        try { BaoGiaDAO.kiemTraLuaChon(rows, Set.of("B", "C")); throw new AssertionError("Wrong parent approved"); }
        catch (IllegalArgumentException expected) { check(true, "Existing DAO rejects material approved with wrong service"); }
    }
    private static class TestPanel extends BaoGiaPanel {
        int picks; DichVu target; ChiTietBaoGia next; String message = "";
        TestPanel() { super(() -> { }); }
        @Override protected ChiTietBaoGia chonVatTu(DichVu service) { picks++; target = service; return next; }
        @Override protected void thongBao(String text) { message = text; }
    }
    private static DichVu service(String code, String name) { return new DichVu(code, name, "Bảo dưỡng", new KyNang("KN", "Kỹ năng", ""), "Lần", 150000, 30, "", true, 10000); }
    private static PhuTung stock() { return new PhuTung("PT-01", "Lọc dầu", "Phụ tùng", "Toyota", "Bộ", 10000, 123456, 100, 0, 0, "resources/images/phutung/mac_dinh.png", true); }
    private static ChiTietBaoGia serviceRow(DichVu service, String name) { return new ChiTietBaoGia(null, null, service, null, name, "Lần", 1, 150000, true, 10000); }
    private static ChiTietBaoGia material(DichVu service, PhuTung part, String name, double quantity, long price, long vat) { return new ChiTietBaoGia(null, null, service, part, name, "Bộ", quantity, price, true, vat); }
    @SuppressWarnings("unchecked") private static List<ChiTietBaoGia> rows(BaoGiaPanel panel) throws Exception { return (List<ChiTietBaoGia>) get(panel, "cacDong"); }
    private static Object get(Object panel, String name) throws Exception { Field f = BaoGiaPanel.class.getDeclaredField(name); f.setAccessible(true); return f.get(panel); }
    private static void set(Object panel, String name, Object value) throws Exception { Field f = BaoGiaPanel.class.getDeclaredField(name); f.setAccessible(true); f.set(panel, value); }
    private static void call(Object panel, String name) throws Exception { Method m = BaoGiaPanel.class.getDeclaredMethod(name); m.setAccessible(true); m.invoke(panel); }
    private static <T> T find(Container root, Class<T> type) { for (Component c : root.getComponents()) { if (type.isInstance(c)) return type.cast(c); if (c instanceof Container nested) { T found = find(nested, type); if (found != null) return found; } } return null; }
    private static void layout(Container root) { for (int i = 0; i < 5; i++) layoutOnce(root); }
    private static void layoutOnce(Container root) { root.doLayout(); for (Component c : root.getComponents()) if (c instanceof Container nested) layoutOnce(nested); }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}