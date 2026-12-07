import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.KyNang;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.BaoGiaPanel;
import ui.screen.kiemtra.GiaoDienBaoGia;

/** Row selection and quantity controls using fixture data only; never opens a database. */
public final class QuoteRowQuantitySmoke {
    private static int assertions;
    private static BaoGiaPanel panel;
    private static JTable table;
    private static JFrame window;

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        try {
            edt(() -> { ThemeFlatLaf.caiDat(); verify(desktop); });
            if (desktop) verifyMouse();
            System.out.println("PASS QuoteRowQuantitySmoke: " + assertions + " assertions; desktop=" + desktop + "; no DB");
        } finally { edt(() -> { if (window != null) window.dispose(); }); }
    }

    private static void verify(boolean desktop) throws Exception {
        panel = new BaoGiaPanel(() -> { });
        set("dangNhapGia", true);
        table = (JTable) get("tblDong");
        List<ChiTietBaoGia> rows = rows();
        DichVu service = service("DV-01", "Bảo dưỡng", "Lần");
        for (int i = 0; i < 10; i++) rows.add(new ChiTietBaoGia("CT" + i, null, service, null,
                "Bảo dưỡng " + i, "Lần", 1, 100000, true, 8250L));
        call("doiCheDo");
        JPanel cards = (JPanel) get("pnlThe");
        ((CardLayout) cards.getLayout()).show(cards, "CT");
        if (desktop) {
            window = new JFrame("Báo giá — chọn hàng và SL (không DB)");
            window.setContentPane(panel); panel.setPreferredSize(new Dimension(1280, 768));
            window.pack(); window.setVisible(true);
        } else panel.setSize(1280, 768);
        layout(panel);
        check(table.getRowSelectionAllowed() && !table.getColumnSelectionAllowed()
                && !table.getCellSelectionEnabled(), "Select rows, not cells");
        check(Boolean.FALSE.equals(table.getClientProperty("Table.showCellFocusIndicator")), "No individual cell focus outline");
        verifyQuantityLayout();
        for (int column = 0; column < table.getColumnCount(); column++) {
            table.changeSelection(2, column, false, false);
            for (int c = 0; c < table.getColumnCount(); c++) check(table.isCellSelected(2, c), "Every column in selected row is highlighted");
            check(table.getSelectedRowCount() == 1 && !table.isCellSelected(1, column), "Exactly one whole row selected");
        }

        table.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
        @SuppressWarnings("unchecked") JComboBox<DichVu> combo = (JComboBox<DichVu>) get("cmbDichVu");
        DichVu added = service("DV-NEW", "ZZZ Dịch vụ mới", "Lần");
        combo.addItem(added); combo.setSelectedItem(added); call("themDichVu"); layout(panel);
        check((Integer) get("trangDong") == 2 && table.getRowCount() == 1, "Adding eleventh service opens page two");
        check(table.getSelectedRow() == 0 && table.isCellSelected(0, 8), "New service selected across entire row");
        check("ZZZ Dịch vụ mới".equals(table.getValueAt(0, 2)), "Selected row is the newly added service");
        DichVu earlier = service("DV-FIRST", "AAA Dịch vụ mới", "Lần");
        combo.addItem(earlier); combo.setSelectedItem(earlier); call("themDichVu"); layout(panel);
        check(table.getSelectedRow() == 1 && table.convertRowIndexToModel(1) == 1, "Select new service correctly under descending sort");

        check(table.editCellAt(1, 4), "Quantity editable after adding service");
        Container editor = (Container) table.getEditorComponent();
        JButton plus = button(editor, "+"); JButton minus = button(editor, "−");
        check(plus != null && minus != null, "Editor provides minus and plus buttons");
        check(!minus.isEnabled(), "Cannot decrease a discrete quantity below one");
        plus.doClick(0);
        check(rows.get(11).getSoLuong() == 2 && rows.get(10).getSoLuong() == 1, "Plus changes only correct sorted page-two row");
        check(rows.get(11).getThueSuatVAT() == 8250L, "Quantity retains VAT snapshot");
        check(GiaoDienBaoGia.tien(rows.get(11).getThanhTien()).equals(table.getValueAt(1, 8)), "Line total updates immediately");
        check("390".equals(((JTextField) get("txtThoiGian")).getText()), "Expected duration updates immediately");
        minus.doClick(0); check(rows.get(11).getSoLuong() == 1 && !minus.isEnabled(), "Minus returns to minimum and disables");
        JTextField text = text(editor);
        text.setText("1,5");
        check(!table.getCellEditor().stopCellEditing() && table.isEditing(), "Reject fractional non-liter quantity and retain editor");
        check("1,5".equals(text.getText()) && rows.get(11).getSoLuong() == 1, "Invalid value retained without changing entity");
        text.setText("0"); check(!table.getCellEditor().stopCellEditing(), "Reject zero");
        text.setText(""); check(!table.getCellEditor().stopCellEditing(), "Reject blank");
        text.setText("999999999999999999999999999");
        check(!table.getCellEditor().stopCellEditing(), "Reject overflow without crashing");
        text.setText("3"); check(table.getCellEditor().stopCellEditing() && rows.get(11).getSoLuong() == 3, "Direct input still commits");

        rows.add(new ChiTietBaoGia("CT-LIT", null, service, null, "Dầu máy", "lít", 0.1, 150000, true, 10000L));
        call("veDong"); layout(panel);
        int literView = table.convertRowIndexToView(2);
        table.editCellAt(literView, 4); editor = (Container) table.getEditorComponent();
        plus = button(editor, "+"); minus = button(editor, "−"); text = text(editor);
        for (int i = 0; i < 20; i++) plus.doClick(0);
        check(rows.get(12).getSoLuong() == 0.3, "Repeated liter increments avoid floating point drift");
        check(rows.get(12).getThueSuatVAT() == 10000L, "Liter keeps distinct VAT snapshot");
        text.setText("0,01"); check(table.getCellEditor().stopCellEditing(), "Comma and two decimals accepted for liters");
        table.editCellAt(literView, 4); editor = (Container) table.getEditorComponent();
        check(!button(editor, "−").isEnabled(), "Liter minimum is 0.01, not zero");
        text = text(editor); text.setText("0,001");
        button(editor, "+").doClick(0);
        check(rows.get(12).getSoLuong() == 0.01 && "0,001".equals(text.getText()), "Plus never silently normalizes invalid input");
        check(!table.getCellEditor().stopCellEditing(), "Reject more than two liter decimals");
        text.setText("1,25"); check(table.getCellEditor().stopCellEditing(), "Valid liter quantity commits");
        table.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(4, SortOrder.DESCENDING)));
        int edited = table.convertRowIndexToView(1); table.editCellAt(edited, 4);
        button((Container) table.getEditorComponent(), "+").doClick(0);
        check(rows.get(11).getSoLuong() == 4, "Quantity sort edits correct model row");
        check(table.getCellEditor().stopCellEditing(), "Quantity sort commits successfully");

        BaoGia saved = new BaoGia(); saved.setTrangThai("DA_CHOT");
        set("daDoc", saved); set("dangNhapGia", false); call("doiCheDo"); layout(panel);
        check(!table.editCellAt(0, 4), "Read-only quotation cannot edit quantity");
        Container renderer = (Container) table.prepareRenderer(table.getCellRenderer(0, 4), 0, 4);
        check(!button(renderer, "+").isVisible() && !button(renderer, "−").isVisible(), "Read-only quotation hides quantity buttons");
        set("daDoc", null); set("dangNhapGia", true); set("trangDong", 1); call("doiCheDo"); layout(panel);
        check(table.getRowCount() == 10, "Returning to page one retains ten-row pagination");
    }

    private static void verifyQuantityLayout() {
        int oldHeight = table.getRowHeight(0);
        for (int height : new int[] {54, 96, 160}) {
            table.setRowHeight(0, height);
            Rectangle cell = table.getCellRect(0, 4, false);
            Container renderer = (Container) table.prepareRenderer(table.getCellRenderer(0, 4), 0, 4);
            renderer.setSize(cell.width, cell.height); layout(renderer);
            checkQuantityButtons(renderer, "Renderer at row height " + height);
            JLabel number = null;
            for (Component child : renderer.getComponents()) if (child instanceof JLabel label) number = label;
            check(number != null && number.getHorizontalAlignment() == JLabel.CENTER,
                    "Displayed quantity is centered at row height " + height);
            check(table.editCellAt(0, 4), "Can edit tall quantity row " + height);
            Container editor = (Container) table.getEditorComponent();
            editor.setSize(cell.width, cell.height); layout(editor);
            checkQuantityButtons(editor, "Editor at row height " + height);
            JTextField input = text(editor);
            check(input.getHorizontalAlignment() == JTextField.CENTER && input.getHeight() == 28,
                    "Quantity entry is centered and stays 28px high at row height " + height);
            check(Math.abs(input.getY() * 2 + input.getHeight() - editor.getHeight()) <= 1,
                    "Quantity input is vertically centered at row height " + height);
            table.getCellEditor().cancelCellEditing();
        }
        table.setRowHeight(0, oldHeight);
    }

    private static void checkQuantityButtons(Container controls, String context) {
        for (String label : new String[] {"−", "+"}) {
            JButton button = button(controls, label);
            check(button.getWidth() == 20 && button.getHeight() == 28, context + ": fixed 20x28 button " + label);
            check(Math.abs(button.getY() * 2 + button.getHeight() - controls.getHeight()) <= 1,
                    context + ": vertically centered button " + label);
        }
    }

    private static void verifyMouse() throws Exception {
        edt(() -> {
            window.toFront();
            table.scrollRectToVisible(table.getCellRect(0, 2, true));
            layout(panel);
        });
        Robot robot = new Robot(); robot.setAutoDelay(90); robot.waitForIdle();
        AtomicReference<Point> target = new AtomicReference<>();
        edt(() -> {
            table.clearSelection();
            Rectangle cell = table.getCellRect(0, 2, true);
            Point p = new Point(cell.x + 20, cell.y + cell.height / 2);
            SwingUtilities.convertPointToScreen(p, table); target.set(p);
        });
        click(robot, target.get());
        edt(() -> { check(table.getSelectedRow() == 0, "Real mouse selects expected row");
            for (int c = 0; c < 9; c++) check(table.isCellSelected(0, c), "Real mouse highlights whole row");
        });
        final double[] before = new double[1];
        edt(() -> {
            before[0] = ((Number) table.getValueAt(0, 4)).doubleValue();
            Rectangle cell = table.getCellRect(0, 4, true);
            Container renderer = (Container) table.prepareRenderer(table.getCellRenderer(0, 4), 0, 4);
            renderer.setBounds(cell); layout(renderer);
            JButton plus = button(renderer, "+");
            Point p = SwingUtilities.convertPoint(plus, plus.getWidth() / 2, plus.getHeight() / 2, renderer);
            p.translate(cell.x, cell.y); SwingUtilities.convertPointToScreen(p, table); target.set(p);
        });
        click(robot, target.get());
        edt(() -> {
            check(((Number) table.getValueAt(0, 4)).doubleValue() == before[0] + 1, "First mouse click on plus immediately increments");
            check(table.isCellSelected(0, 8), "Clicking plus retains whole-row selection");
            table.getCellEditor().stopCellEditing();
        });
    }

    private static void click(Robot robot, Point p) { robot.mouseMove(p.x, p.y); robot.mousePress(InputEvent.BUTTON1_DOWN_MASK); robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK); robot.waitForIdle(); }
    private static DichVu service(String id, String name, String unit) { return new DichVu(id, name, "Nhóm", new KyNang("KN-SL", "Kiểm tra", ""), unit, 100000, 30, "", true, 8250L); }
    @SuppressWarnings("unchecked") private static List<ChiTietBaoGia> rows() throws Exception { return (List<ChiTietBaoGia>) get("cacDong"); }
    private static JButton button(Container root, String label) { for (Component child : root.getComponents()) { if (child instanceof JButton b && label.equals(b.getText())) return b; if (child instanceof Container nested) { JButton b = button(nested, label); if (b != null) return b; } } return null; }
    private static JTextField text(Container root) { for (Component child : root.getComponents()) { if (child instanceof JTextField t) return t; if (child instanceof Container nested) { JTextField t = text(nested); if (t != null) return t; } } return null; }
    private static Object get(String name) throws Exception { Field f = BaoGiaPanel.class.getDeclaredField(name); f.setAccessible(true); return f.get(panel); }
    private static void set(String name, Object value) throws Exception { Field f = BaoGiaPanel.class.getDeclaredField(name); f.setAccessible(true); f.set(panel, value); }
    private static void call(String name) throws Exception { Method m = BaoGiaPanel.class.getDeclaredMethod(name); m.setAccessible(true); m.invoke(panel); }
    private static void layout(Container root) { root.doLayout(); for (Component child : root.getComponents()) if (child instanceof Container nested) layout(nested); }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
    private static void edt(Checked action) throws Exception { AtomicReference<Throwable> error = new AtomicReference<>(); SwingUtilities.invokeAndWait(() -> { try { action.run(); } catch (Throwable ex) { error.set(ex); } }); if (error.get() != null) throw new AssertionError(error.get()); }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
}