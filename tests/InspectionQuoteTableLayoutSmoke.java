import dao.DanhSachPhieuKiemTraDAO.TrangPhieu;
import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.TaiKhoan;
import entity.Xe;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import ui.component.BangTuyBienPanel;
import ui.component.DongBangPanel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.BaoGiaPanel;
import ui.screen.kiemtra.DanhSachPhieuKiemTraPanel;

/** Layout/pagination tests on actual panels. Fixtures/reflection only; no DB/business writes. */
public final class InspectionQuoteTableLayoutSmoke {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        Path output = args.length > 1 ? Path.of(args[1]) : null;
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                ThemeFlatLaf.caiDat();
                verifyInspection(desktop, output);
                verifyQuote(desktop, output);
            } catch (Throwable ex) { error.set(ex); }
        });
        if (error.get() != null) throw new AssertionError(error.get());
        System.out.println("PASS InspectionQuoteTableLayoutSmoke: " + assertions + " assertions; desktop=" + desktop + "; no DB");
    }

    private static void verifyInspection(boolean desktop, Path output) throws Exception {
        DanhSachPhieuKiemTraPanel panel = new DanhSachPhieuKiemTraPanel(new TaiKhoan(), () -> { }, () -> { }, title -> { });
        // Block background loading; test real pagination/filter callbacks without any database access.
        set(panel, DanhSachPhieuKiemTraPanel.class, "dangTai", true);
        BangTuyBienPanel table = get(panel, DanhSachPhieuKiemTraPanel.class, "pnlDong", BangTuyBienPanel.class);
        PhanTrangPanel pages = get(panel, DanhSachPhieuKiemTraPanel.class, "phanTrang", PhanTrangPanel.class);
        Container card = get(panel, DanhSachPhieuKiemTraPanel.class, "pnlCacTrang", JPanel.class).getComponent(0) instanceof Container c ? c : null;
        Container frame = table.getParent();
        check(frame instanceof TheBoGocPanel && pages.getParent() == frame, "Inspection rows and pagination share one rounded frame");
        check(((BorderLayout) frame.getLayout()).getLayoutComponent(BorderLayout.SOUTH) == pages, "Inspection pager anchored to table frame bottom");
        check(SwingUtilities.getAncestorOfClass(JScrollPane.class, pages) == null, "Inspection pager is outside scrolling data");
        check(SwingUtilities.getAncestorOfClass(JScrollPane.class, frame) == null, "Inspection whole page no longer scrolls/shrinks to row count");
        JScrollPane scroll = get(table, BangTuyBienPanel.class, "scrBang", JScrollPane.class);
        check(scroll != null && scroll.getColumnHeader().getView() instanceof DongBangPanel, "Inspection reuses scrolling table with fixed column header");
        check(scroll.getVerticalScrollBar().getUnitIncrement() == 16, "Inspection retains smooth wheel scrolling");
        JFrame window = show(panel, desktop, "Phiếu kiểm tra — bảng giãn chiều cao (dữ liệu giả lập)");
        try {
            for (Dimension size : sizes()) {
                resize(panel, window, size);
                int emptyHeight = table.getHeight();
                check(emptyHeight > 180, "Inspection empty table fills available height " + size);
                bottom(card, frame, "Inspection frame reaches card bottom " + size);
                bottom(frame, pages, "Inspection pager stays within table bottom " + size);
                applyInspection(panel, 1, 25);
                layout(panel);
                check(table.getHeight() == emptyHeight, "Inspection one row does not collapse table " + size);
                snapshot(panel, output, "inspection-one-" + size.width + "x" + size.height);
                applyInspection(panel, 10, 25);
                layout(panel);
                check(table.getHeight() == emptyHeight, "Inspection ten rows keep same table height " + size);
                JPanel body = get(table, BangTuyBienPanel.class, "pnlDong", JPanel.class);
                check(body.getComponentCount() == 10, "Inspection renders all ten fixture rows");
                check(body.getComponent(0).getHeight() >= 52 && body.getComponent(9).getHeight() >= 52, "Rows preserve natural readable height");
                checkTextFits(body);
                check(new Color(0xFFF5F5).equals(body.getComponent(0).getBackground()), "Overdue fixture keeps pale-red background");
                check(new Color(0xF5FBF8).equals(body.getComponent(1).getBackground()), "New-ticket fixture keeps pale-green background");
                table.chonDong(0);
                table.chonDong(1);
                check(new Color(0xFFF5F5).equals(body.getComponent(0).getBackground()), "Deselecting overdue row restores status color");
                table.boChonDong();
                check(new Color(0xF5FBF8).equals(body.getComponent(1).getBackground()), "Deselecting new row restores status color");
                boolean overflows = body.getPreferredSize().height > scroll.getViewport().getHeight();
                check(scroll.getVerticalScrollBar().isVisible() == overflows, "Inspection scrollbar shown only for overflowing rows " + size);
                int headerY = scroll.getColumnHeader().getY();
                int pageY = relative(pages, panel).y;
                scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum());
                layout(panel);
                check(!overflows || scroll.getViewport().getViewPosition().y > 0, "Overflowing inspection content actually scrolls");
                check(headerY == scroll.getColumnHeader().getY() && pageY == relative(pages, panel).y, "Header and pagination do not scroll away");
                Component lastRow = body.getComponent(9);
                Rectangle lastBounds = relative(lastRow, scroll.getViewport().getView());
                check(scroll.getViewport().getViewRect().intersects(lastBounds), "Last row reachable through internal scrollbar");
                snapshot(panel, output, "inspection-ten-" + size.width + "x" + size.height);
                applyInspection(panel, 0, 0); layout(panel);
                check(table.getHeight() == emptyHeight && !scroll.getVerticalScrollBar().isVisible(), "Empty reload retains full frame without stale scrollbar");
                check(!button(pages, "‹ Trước").isEnabled() && !button(pages, "Sau ›").isEnabled(), "Empty inspection pagination disabled");
                snapshot(panel, output, "inspection-empty-" + size.width + "x" + size.height);
            }
            pages.capNhatDuLieu(1, 25);
            button(pages, "Sau ›").doClick(0);
            check(get(panel, DanhSachPhieuKiemTraPanel.class, "trangYeuCau", Integer.class) == 2, "Inspection Next requests page 2 through original callback");
            button(pages, "‹ Trước").doClick(0);
            check(get(panel, DanhSachPhieuKiemTraPanel.class, "trangYeuCau", Integer.class) == 1, "Inspection Previous requests page 1");
            JToggleButton[] tabs = get(panel, DanhSachPhieuKiemTraPanel.class, "nutTab", JToggleButton[].class);
            tabs[3].doClick(0);
            check(get(panel, DanhSachPhieuKiemTraPanel.class, "trangYeuCau", Integer.class) == 1, "Inspection tab change still starts at page 1");
        } finally {
            get(panel, DanhSachPhieuKiemTraPanel.class, "henTimKiem", Timer.class).stop();
            if (window != null) window.dispose();
        }
    }

    private static void verifyQuote(boolean desktop, Path output) throws Exception {
        TestQuote panel = new TestQuote();
        JTabbedPane tabs = get(panel, BaoGiaPanel.class, "tabDanhSach", JTabbedPane.class);
        PhanTrangPanel pages = get(panel, BaoGiaPanel.class, "pnlTrang", PhanTrangPanel.class);
        Container frame = tabs.getParent();
        Container card = frame.getParent();
        check(frame instanceof TheBoGocPanel && SwingUtilities.isDescendingFrom(pages, frame), "Quote tables and pager in same rounded frame");
        check(((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.SOUTH) == null, "Quote pagination no longer outside table frame");
        check(SwingUtilities.getAncestorOfClass(JScrollPane.class, pages) == null, "Quote pager remains outside scrolling rows");
        JFrame window = show(panel, desktop, "Báo giá — phân trang trong khung bảng (dữ liệu giả lập)");
        try {
            for (Dimension size : sizes()) {
                resize(panel, window, size);
                int fixedHeight = frame.getHeight();
                bottom(card, frame, "Quote frame reaches available bottom " + size);
                bottom(frame, pages.getParent(), "Quote footer belongs to bottom of frame " + size);
                for (int tab = 0; tab < tabs.getTabCount(); tab++) {
                    tabs.setSelectedIndex(tab); layout(panel);
                    JScrollPane scroll = (JScrollPane) tabs.getComponentAt(tab);
                    JTable table = (JTable) scroll.getViewport().getView();
                    check(table.getFillsViewportHeight(), "Quote table fills viewport, tab " + tab);
                    DefaultTableModel model = (DefaultTableModel) table.getModel();
                    model.setRowCount(0); layout(panel);
                    int viewportHeight = scroll.getViewport().getHeight();
                    check(viewportHeight > 180 && table.getHeight() >= viewportHeight, "Quote empty table fills available height, tab " + tab + " " + size);
                    for (int row = 0; row < 10; row++) {
                        Object[] values = new Object[model.getColumnCount()];
                        for (int col = 0; col < values.length; col++) values[col] = "Kiểm thử " + (row + 1);
                        model.addRow(values);
                    }
                    pages.capNhatDuLieu(1, 25); layout(panel);
                    check(frame.getHeight() == fixedHeight && scroll.getViewport().getHeight() == viewportHeight,
                            "Quote ten rows keep full-height frame, tab " + tab);
                    table.setRowSelectionInterval(9, 9);
                    table.scrollRectToVisible(table.getCellRect(9, 0, true)); layout(panel);
                    check(scroll.getViewport().getViewRect().intersects(table.getCellRect(9, 0, true)), "Quote last row can be reached");
                    snapshot(panel, output, "quote-tab" + tab + "-" + size.width + "x" + size.height);
                }
            }
            int before = panel.loads;
            pages.capNhatDuLieu(1, 25);
            button(pages, "Sau ›").doClick(0);
            check(get(panel, BaoGiaPanel.class, "trang", Integer.class) == 2 && panel.loads == before + 1, "Quote Next still reloads page 2 once");
            button(pages, "‹ Trước").doClick(0);
            check(get(panel, BaoGiaPanel.class, "trang", Integer.class) == 1 && panel.loads == before + 2, "Quote Previous still reloads page 1 once");
            JTextField search = get(panel, BaoGiaPanel.class, "txtTim", JTextField.class);
            search.setText("51A"); search.postActionEvent();
            check(get(panel, BaoGiaPanel.class, "trang", Integer.class) == 1 && panel.loads == before + 3, "Quote search Enter preserves reload callback");
            tabs.setSelectedIndex(0);
            check(get(panel, BaoGiaPanel.class, "trang", Integer.class) == 1, "Quote tab change resets pagination");
        } finally { if (window != null) window.dispose(); }
    }

    private static void applyInspection(DanhSachPhieuKiemTraPanel panel, int rows, int total) throws Exception {
        KhachHang customer = new KhachHang("KH-TEST", "Khách kiểm thử", "0901234567");
        Xe car = new Xe("XE-TEST", customer, "51A-12345", "Toyota", "Vios");
        List<PhieuTiepNhan> data = new ArrayList<>();
        for (int i = 0; i < rows; i++) data.add(new PhieuTiepNhan("PTN-" + i, customer, car,
                "Kiểm tra phanh, động cơ và tiếng ồn khi tăng tốc; ghi nhận đầy đủ hiện trạng xe trước khi sửa chữa.",
                LocalDateTime.now().minusHours(1), i == 0 ? LocalDateTime.now().minusMinutes(10)
                        : LocalDateTime.now().plusMinutes(30), null, false, false, i == 1));
        Method method = DanhSachPhieuKiemTraPanel.class.getDeclaredMethod("hienTrang", TrangPhieu.class);
        method.setAccessible(true); method.invoke(panel, new TrangPhieu(new int[] {total, 0, 0, 0}, 1, data));
    }
    private static final class TestQuote extends BaoGiaPanel {
        private static final long serialVersionUID = 1L;
        private int loads;
        TestQuote() { super(() -> { }); }
        @Override public void lamMoi() { loads++; }
    }
    private static Dimension[] sizes() { return new Dimension[] {new Dimension(1000, 620), new Dimension(1280, 768), new Dimension(1600, 1000)}; }
    private static JFrame show(JPanel panel, boolean desktop, String title) {
        if (!desktop) return null;
        JFrame frame = new JFrame(title); frame.setContentPane(panel); frame.setSize(1280, 768); frame.setVisible(true); return frame;
    }
    private static void resize(JPanel panel, JFrame frame, Dimension size) {
        if (frame != null) { frame.setSize(size); frame.validate(); }
        else panel.setSize(size);
        layout(panel);
    }
    private static void layout(Container root) {
        for (int i = 0; i < 5; i++) {
            invalidateAll(root);
            layoutOnce(root);
        }
    }
    private static void invalidateAll(Container root) { root.invalidate(); for (Component c : root.getComponents()) if (c instanceof Container child) invalidateAll(child); }
    private static void checkTextFits(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JTextArea text) {
                javax.swing.text.View view = text.getUI().getRootView(text);
                view.setSize(text.getWidth(), Integer.MAX_VALUE);
                check(text.getHeight() >= Math.ceil(view.getPreferredSpan(javax.swing.text.View.Y_AXIS)), "Wrapped inspection text fits row height");
            }
            if (c instanceof Container child) checkTextFits(child);
        }
    }
    private static void layoutOnce(Container root) { root.doLayout(); for (Component c : root.getComponents()) if (c instanceof Container child) layoutOnce(child); }
    private static Rectangle relative(Component child, Component ancestor) { return SwingUtilities.convertRectangle(child.getParent(), child.getBounds(), ancestor); }
    private static void bottom(Container parent, Component child, String message) {
        Rectangle bounds = relative(child, parent);
        check(Math.abs(parent.getHeight() - parent.getInsets().bottom - bounds.y - bounds.height) <= 1, message);
    }
    private static void snapshot(JPanel panel, Path output, String name) throws Exception {
        if (output == null) return;
        Files.createDirectories(output);
        BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics(); try { panel.printAll(g); } finally { g.dispose(); }
        ImageIO.write(image, "png", output.resolve(name + ".png").toFile());
    }
    private static JButton button(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) return b;
            if (c instanceof Container child) { JButton b = button(child, text); if (b != null) return b; }
        }
        return null;
    }
    private static <T> T get(Object obj, Class<?> type, String name, Class<T> valueType) throws Exception {
        Field f = type.getDeclaredField(name); f.setAccessible(true); return valueType.cast(f.get(obj));
    }
    private static void set(Object obj, Class<?> type, String name, Object value) throws Exception {
        Field f = type.getDeclaredField(name); f.setAccessible(true); f.set(obj, value);
    }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}