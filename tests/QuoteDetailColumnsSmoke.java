import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.KyNang;
import entity.PhuTung;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import ui.component.TheBoGocPanel;
import ui.screen.kiemtra.BaoGiaPanel;

/** Actual quotation detail layout, fixture rows only; no DAO calls or DB writes. */
public final class QuoteDetailColumnsSmoke {
    private static int assertions;
    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        Path output = args.length > 1 ? Path.of(args[1]) : null;
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try { ThemeFlatLaf.caiDat(); verify(desktop, output); }
            catch (Throwable ex) { error.set(ex); }
        });
        if (error.get() != null) throw new AssertionError(error.get());
        System.out.println("PASS QuoteDetailColumnsSmoke: " + assertions + " assertions; desktop=" + desktop + "; no DB");
    }

    private static void verify(boolean desktop, Path output) throws Exception {
        BaoGiaPanel panel = new BaoGiaPanel(() -> { });
        check(noConfirmationInput(panel, (JTextArea) get(panel, "txaKetQuaKiemTra")),
                "No customer confirmation input/card remains in quotation form");
        set(panel, "dangNhapGia", true);
        DichVu service = new DichVu("DV-COT", "Kiểm tra và bảo dưỡng hệ thống phanh trước và sau",
                "Phanh", new KyNang("KN-COT", "Phanh", ""), "Lần", 350000, 30, "", true, 8250L);
        PhuTung stock = new PhuTung("PT-COT", "Má phanh trước chính hãng dành cho xe Toyota Vios đời 2020 đến 2026",
                "Phanh", "Toyota", "Bộ", 100000, 250000, 10, 0, 2, "resources/images/phutung/mac_dinh.png", true);
        @SuppressWarnings("unchecked") List<ChiTietBaoGia> rows = (List<ChiTietBaoGia>) get(panel, "cacDong");
        rows.add(new ChiTietBaoGia("CT01", null, service, null, service.getTenDichVu(), "Lần", 1, 350000, true, 8250L));
        rows.add(new ChiTietBaoGia("CT02", null, service, stock, stock.getTenPhuTung(), "Bộ", 2, 250000, true, 10000L));
        for (int i = 2; i < 12; i++) rows.add(new ChiTietBaoGia("CT" + (i + 1), null, service, null,
                "Hạng mục bảo dưỡng " + (i + 1), "Lần", 1, 100000, true, 8250L));
        call(panel, "doiCheDo");
        JPanel cards = (JPanel) get(panel, "pnlThe"); ((CardLayout) cards.getLayout()).show(cards, "CT");
        JTable table = (JTable) get(panel, "tblDong");
        JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, table);
        check(scroll != null && scroll.getViewport().getView() != table, "Only whole detail scrolls, not the table viewport");
        check(table.getParent() == table.getTableHeader().getParent(), "Header and complete table share a non-scrolling container");
        JTextField duration = (JTextField) get(panel, "txtThoiGian");
        JLabel total = (JLabel) get(panel, "lblTong");
        Container card = SwingUtilities.getAncestorOfClass(TheBoGocPanel.class, table);
        check(card != null && SwingUtilities.isDescendingFrom(duration, card) && SwingUtilities.isDescendingFrom(total, card),
                "Duration and VAT totals belong to the same white card as table");
        JFrame window = null;
        if (desktop) { window = new JFrame("Báo giá — cột hạng mục (không DB)"); window.setContentPane(panel); window.setVisible(true); }
        try {
            int narrowHeight = 0;
            for (Dimension size : new Dimension[] {new Dimension(1056, 718), new Dimension(1280, 768), new Dimension(1600, 1000)}) {
                if (window != null) { panel.setPreferredSize(size); window.pack(); } else panel.setSize(size);
                layout(panel);
                check(table.getColumnCount() == 9, "Retain all nine columns");
                check(table.getColumnModel().getColumn(2).getWidth() >= 220, "Item name gets readable minimum width");
                check(table.getColumnModel().getColumn(2).getWidth() > table.getColumnModel().getColumn(3).getWidth(), "Item name gets priority over service reference");
                for (int column : new int[] {0, 1, 5, 7}) check(table.getColumnModel().getColumn(column).getWidth() <= 68, "Short column stays compact: " + column);
                check(table.getColumnModel().getColumn(4).getWidth() == 88, "Quantity leaves room for minus/value/plus without expanding");
                for (int column = 0; column < table.getColumnCount(); column++) {
                    Component header = table.getTableHeader().getDefaultRenderer().getTableCellRendererComponent(table,
                            table.getColumnName(column), false, false, -1, column);
                    check(header.getPreferredSize().width <= table.getColumnModel().getColumn(column).getWidth(), "Column heading fits: " + table.getColumnName(column));
                }
                for (int column : new int[] {6, 7, 8}) {
                    Component value = table.prepareRenderer(table.getCellRenderer(1, column), 1, column);
                    check(value.getPreferredSize().width <= table.getColumnModel().getColumn(column).getWidth(), "Money/VAT value fits compact column");
                }
                check(table.getWidth() <= scroll.getViewport().getWidth(), "No unnecessary horizontal overflow at " + size.width);
                check(table.getHeight() == table.getPreferredSize().height, "Table displays all page rows without clipping at " + size.width);
                check(relative(duration, card).y >= relative(table, card).y + table.getHeight()
                                && relative(total, card).y > relative(duration, card).y,
                        "Duration and totals sit below the full table at " + size.width);
                check(scroll.getHorizontalScrollBarPolicy() == JScrollPane.HORIZONTAL_SCROLLBAR_NEVER,
                        "No horizontal scrolling in detail at " + size.width);
                total.scrollRectToVisible(new Rectangle(0, 0, total.getWidth(), total.getHeight()));
                layout(panel);
                Rectangle totalBounds = relative(total, scroll.getViewport().getView());
                check(scroll.getViewport().getViewRect().intersects(totalBounds), "Totals reachable by whole-page scrolling at " + size.width);
                scroll.getVerticalScrollBar().setValue(0);
                layout(panel);
                for (int row : new int[] {0, 1}) for (int column : new int[] {2, 3}) {
                    Component renderer = table.prepareRenderer(table.getCellRenderer(row, column), row, column);
                    check(renderer.getPreferredSize().height <= table.getRowHeight(row), "Wrapped name fits row at " + size.width);
                    check(((javax.swing.JComponent) renderer).getToolTipText().equals(table.getValueAt(row, column)), "Full name tooltip retained");
                    JTextArea text = text((Container) renderer);
                    check(text.getLineWrap() && text.getWrapStyleWord(), "Long name wraps at word boundary");
                }
                if (narrowHeight == 0) narrowHeight = table.getRowHeight(1);
                else check(table.getRowHeight(1) <= narrowHeight, "Wider window does not leave stale tall row");
                table.setRowSelectionInterval(1, 1);
                Component selected = table.prepareRenderer(table.getCellRenderer(1, 2), 1, 2);
                check(selected.getBackground().equals(table.getSelectionBackground()), "Wrapped item preserves row selection");
                table.clearSelection();
                check(table.getModel().isCellEditable(1, 4) && !table.getModel().isCellEditable(1, 7), "Quantity editor and VAT read-only unchanged");
                if (output != null) { Files.createDirectories(output); BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB); Graphics2D g = image.createGraphics(); try { panel.printAll(g); } finally { g.dispose(); } ImageIO.write(image, "png", output.resolve("quote-detail-" + size.width + ".png").toFile()); }
            }
            check(table.getRowCount() == 10, "Pagination remains ten rows");
            set(panel, "trangDong", 2); call(panel, "veDong"); layout(panel);
            check(table.getRowCount() == 2 && table.getRowHeight(0) == 54, "Next page resets row heights for short items");
            check(table.getHeight() == table.getPreferredSize().height && table.getHeight() == 108,
                    "Table shrinks to two rows on next page, no blank ten-row viewport");
            rows.subList(5, rows.size()).clear(); set(panel, "trangDong", 1); call(panel, "veDong");
            if (window != null) { panel.setPreferredSize(new Dimension(1280, 768)); window.pack(); }
            else panel.setSize(1280, 768);
            scroll.getVerticalScrollBar().setValue(0); layout(panel);
            check(table.getRowCount() == 5 && table.getHeight() == table.getPreferredSize().height,
                    "Five-item quotation displays every row without inner scrolling");
            if (output != null) {
                BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics(); try { panel.printAll(g); } finally { g.dispose(); }
                ImageIO.write(image, "png", output.resolve("quote-detail-five-items.png").toFile());
            }
            rows.clear(); call(panel, "veDong"); layout(panel);
            check(table.getRowCount() == 0 && table.getHeight() == 0 && table.getTableHeader().getHeight() > 0,
                    "Empty quotation preserves header without blank scrolling area");
            entity.BaoGia saved = new entity.BaoGia(); saved.setTrangThai("CHO_KHACH_DUYET");
            set(panel, "daDoc", saved);
            set(panel, "dangNhapGia", false); call(panel, "doiCheDo");
            check(noConfirmationInput(panel, (JTextArea) get(panel, "txaKetQuaKiemTra")),
                    "Pending approval has no required confirmation input");
            check(((javax.swing.JButton) get(panel, "btnChot")).isVisible()
                            && ((javax.swing.JButton) get(panel, "btnTuChoi")).isVisible(),
                    "Approve/reject actions remain available");
            saved.setTrangThai("DA_CHOT"); call(panel, "doiCheDo");
            check(!table.getModel().isCellEditable(0, 4), "Read-only mode preserved");
        } finally { if (window != null) window.dispose(); }
    }
    private static boolean noConfirmationInput(Container parent, JTextArea inspection) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JTextArea && child != inspection) return false;
            if (child instanceof JLabel label && label.getText() != null && label.getText().contains("Khi chốt/từ chối")) return false;
            if (child instanceof Container nested && !noConfirmationInput(nested, inspection)) return false;
        }
        return true;
    }
    private static JTextArea text(Container c) { for (Component child : c.getComponents()) { if (child instanceof JTextArea t) return t; if (child instanceof Container nested) { JTextArea t = text(nested); if (t != null) return t; } } return null; }
    private static Rectangle relative(Component child, Component ancestor) { return SwingUtilities.convertRectangle(child.getParent(), child.getBounds(), ancestor); }
    private static Object get(Object p, String n) throws Exception { Field f = BaoGiaPanel.class.getDeclaredField(n); f.setAccessible(true); return f.get(p); }
    private static void set(Object p, String n, Object v) throws Exception { Field f = BaoGiaPanel.class.getDeclaredField(n); f.setAccessible(true); f.set(p, v); }
    private static void call(Object p, String n) throws Exception { Method m = BaoGiaPanel.class.getDeclaredMethod(n); m.setAccessible(true); m.invoke(p); }
    private static void layout(Container c) { for (int i = 0; i < 5; i++) layoutOnce(c); }
    private static void layoutOnce(Container c) { c.doLayout(); for (Component child : c.getComponents()) if (child instanceof Container nested) layoutOnce(nested); }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}