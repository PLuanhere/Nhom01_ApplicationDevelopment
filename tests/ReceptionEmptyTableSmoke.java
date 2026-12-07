import dao.HoSoLeTanDAO;
import entity.HoSoLeTan;
import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import ui.component.BangTrangThaiTrong;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.HoSoLeTanPanel;
import ui.screen.letan.KhachHangXePanel;

/** Test trạng thái trống qua đúng nút Lịch sử / xe quay lại; DAO giả, không đọc/ghi DB. */
public final class ReceptionEmptyTableSmoke {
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
        System.out.println("PASS ReceptionEmptyTableSmoke: " + assertions + " assertions; desktop=" + desktop + "; no DB");
    }

    private static void verify(boolean desktop, Path output) throws Exception {
        TestList history = new TestList();
        BangTrangThaiTrong table = get(history, HoSoLeTanPanel.class, "tbl", BangTrangThaiTrong.class);
        check(table.getRowCount() == 0 && table.getColumnCount() == 8, "Empty state preserves real zero rows and header");
        AtomicReference<Xe> selected = new AtomicReference<>();
        KhachHangXePanel customers = new KhachHangXePanel(x -> { selected.set(x); history.moLichSu(x.getMaXe(), x.getBienSo()); }, x -> { });
        KhachHang customer = new KhachHang("KH-EMPTY", "Khách kiểm thử", "0901234567");
        Xe car = new Xe("XE-EMPTY", customer, "51A-12345", "Toyota", "Vios");
        set(customers, KhachHangXePanel.class, "dangTai", true);
        set(customers, KhachHangXePanel.class, "khach", List.of(customer));
        get(customers, KhachHangXePanel.class, "mauKhach", DefaultTableModel.class).addRow(
                new Object[] {customer.getMaKhachHang(), customer.getHoTen(), customer.getSoDienThoai(), ""});
        get(customers, KhachHangXePanel.class, "tblKhach", JTable.class).setRowSelectionInterval(0, 0);
        set(customers, KhachHangXePanel.class, "xe", List.of(car));
        get(customers, KhachHangXePanel.class, "mauXe", DefaultTableModel.class).addRow(
                new Object[] {car.getBienSo(), car.ghepTenXe(), car.getNamSX(), ""});
        get(customers, KhachHangXePanel.class, "tblXe", JTable.class).setRowSelectionInterval(0, 0);
        JTextField search = get(history, HoSoLeTanPanel.class, "txtTim", JTextField.class);
        search.setText("biển số cũ");
        set(history, HoSoLeTanPanel.class, "trang", 4);
        button(customers, "Lịch sử / xe quay lại").doClick(0);
        check(selected.get() == car && "XE-EMPTY".equals(history.dao.vehicle), "History button uses selected vehicle");
        check(car.getBienSo().equals(search.getText()), "History navigation fills selected license plate even with no records");
        check(search.getText().equals(history.dao.query) && history.dao.page == 1, "Visible license plate is queried and old page resets to one");
        check(table.getAccessibleContext().getAccessibleDescription().contains("thay đổi từ khóa hoặc bộ lọc"), "Empty plate search explains no matching history");
        check(table.getRowCount() == 0 && table.getSelectedRow() == -1, "Empty message is not a selectable dummy row");
        check(!button(history, "Xem chi tiết hồ sơ").isEnabled() && !button(history, "In phiếu tiếp nhận").isEnabled(), "Empty history keeps view/print disabled");

        JFrame frame = desktop ? new JFrame("Lịch sử / xe quay lại — Không có dữ liệu (không DB)") : null;
        try {
            if (desktop) { frame.setContentPane(history); frame.setSize(1280, 768); frame.setLocationRelativeTo(null); frame.setVisible(true); }
            for (int width : new int[] {850, 1280, 1600}) {
                history.setSize(width, 768); layout(history);
                BufferedImage image = paint(table);
                check(centerInk(image) > 20, "Empty message is actually painted at width " + width);
                if (output != null) { Files.createDirectories(output); ImageIO.write(paint(history), "png", output.resolve("history-empty-" + width + ".png").toFile()); }
            }
            history.dao.rows = List.of(new HoSoLeTan(new PhieuTiepNhan("PTN-HISTORY", car, 1000, "Hiện trạng", "", "Kiểm tra",
                    LocalDateTime.of(2026, 12, 7, 10, 0), null, "HANG_CHO", null), "CHO_KIEM_TRA", null, 0, 0, false));
            history.lamMoi();
            check(table.getRowCount() == 1 && "PTN-HISTORY".equals(table.getValueAt(0, 0)), "New data shows actual record");
            check(centerInk(paint(table)) == 0, "Placeholder disappears when data arrives");
            check(table.getAccessibleContext().getAccessibleDescription() == null, "Nonempty table does not announce empty history");
            table.setRowSelectionInterval(0, 0);
            check(button(history, "Xem chi tiết hồ sơ").isEnabled() && button(history, "In phiếu tiếp nhận").isEnabled(), "Real row still allows view and print");

            @SuppressWarnings("unchecked") TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
            sorter.setRowFilter(RowFilter.regexFilter("NO-MATCH", 0));
            check(table.getAccessibleContext().getAccessibleDescription().startsWith("Không có dữ liệu"), "Filtered empty view exposes accessible empty message");
            check(table.getRowCount() == 0 && table.getModel().getRowCount() == 1 && centerInk(paint(table)) > 20,
                    "View-filtered zero rows shows empty state without modifying model");
            sorter.setRowFilter(null);
            check(centerInk(paint(table)) == 0, "Removing view filter removes empty message");

            history.dao.rows = List.of();
            history.lamMoi();
            check(table.getSelectedRow() == -1 && !button(history, "In phiếu tiếp nhận").isEnabled(), "Clearing loaded data clears selection/actions");
            check(centerInk(paint(table)) > 20, "Returning to zero rows restores message");
            get(history, HoSoLeTanPanel.class, "txtTim", JTextField.class).setText("PTN-NONE");
            history.lamMoi();
            check(table.getAccessibleContext().getAccessibleDescription().contains("thay đổi từ khóa hoặc bộ lọc"), "Filtered empty history explains no matches");

            history.dao.fail = true;
            history.lamMoi();
            check(table.getAccessibleContext().getAccessibleDescription().startsWith("Không tải được dữ liệu"), "Load failure is distinct from no history");
            check(get(history, HoSoLeTanPanel.class, "lblKetQua", JLabel.class).getToolTipText().contains("giả lập"), "Load error retains diagnostic tooltip");
            history.dao.fail = false;
            history.moLichSu("XE-EMPTY");
            check(table.getAccessibleContext().getAccessibleDescription().contains("Xe này chưa có lịch sử"), "Successful reload restores normal empty text");
            check(get(history, HoSoLeTanPanel.class, "lblKetQua", JLabel.class).getToolTipText() == null, "Successful reload clears stale error tooltip");
            history.moLichSu("XE-OTHER", " 59B-54321 ");
            check("59B-54321".equals(search.getText()) && "59B-54321".equals(history.dao.query)
                    && "XE-OTHER".equals(history.dao.vehicle), "Switching vehicle replaces both visible plate and ID filter");
            search.postActionEvent();
            check("59B-54321".equals(history.dao.query) && "XE-OTHER".equals(history.dao.vehicle), "Enter preserves visible plate and vehicle scope");
            history.moToanBo("");
            check(search.getText().isEmpty() && history.dao.vehicle.isEmpty() && history.dao.query.isEmpty(), "Whole list clears plate search and vehicle scope together");
            check(table.getAccessibleContext().getAccessibleDescription().contains("Chưa có hồ sơ tiếp nhận"), "Whole-list empty state has no misleading vehicle text");
            check(history.dao.loads > 0, "Real panel load handler exercised with fake DAO");
        } finally { if (frame != null) frame.dispose(); }
    }

    private static final class TestList extends HoSoLeTanPanel {
        private static final long serialVersionUID = 1L;
        private final FakeDAO dao = new FakeDAO();
        TestList() { super(() -> { }, h -> { }); }
        @Override protected HoSoLeTanDAO taoHoSoLeTanDAO() { return dao; }
    }
    private static final class FakeDAO extends HoSoLeTanDAO {
        private List<HoSoLeTan> rows = List.of();
        private boolean fail;
        private String vehicle;
        private String query;
        private int page;
        private int loads;
        @Override public Map<String, Integer> demTheoTrangThai(String text, String car) throws SQLException {
            vehicle = car; loads++;
            if (fail) throw new SQLException("Lỗi tải giả lập");
            return Map.of("", rows.size());
        }
        @Override public int demBoLoc(String text, String status, String car) { return rows.size(); }
        @Override public List<HoSoLeTan> layTrang(String text, String status, String car, int page, SapXepNgayNhan sort) {
            query = text; vehicle = car; this.page = page; return rows;
        }
    }
    private static int centerInk(BufferedImage image) {
        int count = 0;
        for (int y = image.getHeight() / 2 - 45; y < image.getHeight() / 2 + 45; y++)
            for (int x = 60; x < image.getWidth() - 60; x++) {
                int rgb = image.getRGB(x, y);
                if (((rgb >> 16) & 255) < 180 && ((rgb >> 8) & 255) < 180 && (rgb & 255) < 180) count++;
            }
        return count;
    }
    private static BufferedImage paint(Component component) {
        BufferedImage image = new BufferedImage(component.getWidth(), component.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try { component.printAll(g); } finally { g.dispose(); }
        return image;
    }
    private static void layout(Container root) { root.doLayout(); for (Component c : root.getComponents()) if (c instanceof Container child) layout(child); }
    private static JButton button(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) return b;
            if (c instanceof Container child) { JButton b = button(child, text); if (b != null) return b; }
        }
        return null;
    }
    private static <T> T get(Object obj, Class<?> type, String name, Class<T> valueType) throws Exception {
        Field field = type.getDeclaredField(name); field.setAccessible(true); return valueType.cast(field.get(obj));
    }
    private static void set(Object obj, Class<?> type, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name); field.setAccessible(true); field.set(obj, value);
    }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}