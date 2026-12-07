import entity.HoSoNgoaiLeQuayLai;
import entity.HoSoXeTrongXuong;
import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.PhuTung;
import entity.TaiKhoan;
import entity.TongQuanXuong;
import entity.Xe;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.TableCellRenderer;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.HuongDanDialog;
import ui.screen.quanly.TongQuanXuongPanel;
import ui.screen.suachua.ViecCuaToiPanel;

/** Presentation-only fixtures/reflection; no DAO loads, DB connections or writes. */
public final class ManagerStyleSmoke {
    private static int assertions;
    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        Path output = args.length > 1 ? Path.of(args[1]) : null;
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try { ThemeFlatLaf.caiDat(); verifyDashboard(desktop, output); verifyRenderers(); verifyRename(); }
            catch (Throwable ex) { error.set(ex); }
        });
        if (error.get() != null) throw new AssertionError(error.get());
        System.out.println("PASS ManagerStyleSmoke: " + assertions + " assertions; desktop=" + desktop + "; presentation fixtures, no DB");
    }

    private static void verifyDashboard(boolean desktop, Path output) throws Exception {
        Navigation navigation = new Navigation();
        TongQuanXuongPanel panel = new TongQuanXuongPanel(navigation);
        JFrame window = null;
        if (desktop) { window = new JFrame("Quản lý — chữ màu, nền trung tính (không DB)"); window.setContentPane(panel); window.setVisible(true); }
        try {
            showData(panel, fixture(true));
            check(get(panel, "lblSoTreHen", JLabel.class).getForeground().equals(ThemeFlatLaf.MAU_DO_DAM), "Late KPI keeps red text");
            check(get(panel, "lblSoQuayLai", JLabel.class).getForeground().equals(ThemeFlatLaf.MAU_CAM_CHU), "Pending exception keeps orange text");
            check(get(panel, "lblSoTienMat", JLabel.class).getForeground().equals(ThemeFlatLaf.MAU_CHINH), "Cash KPI keeps green text");
            neutralPanels(panel);
            plainLabels(panel);
            for (String name : new String[] {"pnlKpiXeXuong", "pnlKpiTreHen", "pnlKpiQuayLai", "pnlKpiTienMat"}) {
                TheBoGocPanel card = get(panel, name, TheBoGocPanel.class);
                card.dispatchEvent(new MouseEvent(card, MouseEvent.MOUSE_ENTERED, 0, 0, 1, 1, 0, false));
                check(field(card, TheBoGocPanel.class, "mauVien").equals(ThemeFlatLaf.MAU_VIEN_DAM), "KPI hover border remains neutral");
                card.dispatchEvent(new MouseEvent(card, MouseEvent.MOUSE_EXITED, 0, 0, 1, 1, 0, false));
                card.dispatchEvent(new MouseEvent(card, MouseEvent.MOUSE_CLICKED, 0, 0, 1, 1, 1, false));
            }
            check(navigation.late == 1 && navigation.all == 1 && navigation.exceptions == 1 && navigation.reports == 1, "KPI navigation callbacks preserved");
            button(panel, "Xem xe trễ").doClick(0); button(panel, "Nhập kho ngay").doClick(0); button(panel, "Mở duyệt ngay").doClick(0);
            check(navigation.late == 2 && navigation.stock == 1 && navigation.exceptions == 2, "Urgent actions preserved");
            for (Dimension size : new Dimension[] {new Dimension(1056, 690), new Dimension(1280, 768), new Dimension(1600, 1000)}) {
                if (window != null) { panel.setPreferredSize(size); window.pack(); } else panel.setSize(size);
                layout(panel);
                check(panel.getWidth() == size.width, "Dashboard resizes to " + size.width);
                snapshot(panel, output, "manager-overview-" + size.width + "x" + size.height);
            }
            showData(panel, fixture(false));
            neutralPanels(panel); plainLabels(panel);
            check(get(panel, "lblSoTreHen", JLabel.class).getForeground().equals(ThemeFlatLaf.MAU_CHINH), "Zero late vehicles restores safe text without stale tint");
            check(labels(panel).contains("Xưởng đang vận hành ổn định"), "No-alert state keeps explanatory text");
            showData(panel, fixture(true)); neutralPanels(panel); plainLabels(panel);
        } finally { if (window != null) window.dispose(); }
    }

    private static void verifyRenderers() throws Exception {
        String base = "ui.screen.quanly.";
        verifyRenderer(base + "DichVuPanel", "RendererHieuLuc", new Object[0], new String[] {"Đang áp dụng", "Ngừng áp dụng"});
        verifyRenderer(base + "NhanVienPanel", "RendererTrangThai", new Object[0], new String[] {"Đang kiểm tra", "Đang sửa", "TK bị khóa", "Đã nghỉ", "Đang làm"});
        verifyRenderer(base + "NhatKyKhoPanel", "RendererLoaiGiaoDich", new Object[] {new dao.PhieuNhapKhoDAO()}, new String[] {"Cấp sửa chữa", "Hoàn về kho", "Nhập kho"});
        verifyRenderer(base + "XeTrongXuongPanel", "RendererBuoc", new Object[0], new String[] {"Đang sửa chữa", "Chờ kiểm tra", "Chờ bàn giao", "Cần sửa lại", "Hoàn tất"});
        verifyRenderer(base + "XeQuayLaiNgoaiLePanel", "RendererTrangThai", new Object[] {(Runnable) () -> { }}, new String[] {"Chờ Quản lý duyệt", "Đã phê duyệt", "Từ chối miễn thu"});
        verifyRenderer(base + "KhoVatTuPanel", "RendererTrangThai", new Object[] {(Runnable) () -> { }}, new String[] {"Sắp hết hàng", "Còn hàng", "Ngừng dùng"});
    }

    private static void verifyRenderer(String className, String nestedName, Object[] args, String[] values) throws Exception {
        Class<?> ownerType = Class.forName(className);
        Object owner = null;
        for (Constructor<?> c : ownerType.getConstructors()) if (c.getParameterCount() == args.length) { owner = c.newInstance(args); break; }
        check(owner != null, "Create presentation panel without loading DB: " + className);
        plainLabels((Container) owner);
        Class<?> rendererType = Class.forName(className + "$" + nestedName);
        Constructor<?> ctor = rendererType.getDeclaredConstructors()[0]; ctor.setAccessible(true);
        TableCellRenderer renderer = (TableCellRenderer) (Modifier.isStatic(rendererType.getModifiers()) ? ctor.newInstance() : ctor.newInstance(owner));
        JTable table = new JTable(new Object[][] {{values[0]}}, new String[] {"Trạng thái"}); ThemeFlatLaf.chuanHoaBang(table);
        for (String value : values) for (boolean selected : new boolean[] {false, true}) {
            Component rendered = renderer.getTableCellRendererComponent(table, value, selected, false, 0, 0);
            check(rendered instanceof JLabel, "Status is text label, not badge container: " + className);
            JLabel label = (JLabel) rendered;
            check(value.equals(label.getText()), "Status text preserved");
            check(label.getBackground().equals(selected ? table.getSelectionBackground() : table.getBackground()), "Status honors row selection background");
            check(label.getForeground().equals(statusColor(value)), "Status semantic text color preserved: " + value);
            if (rendered instanceof NhanBoGocLabel badge) { check(field(badge, NhanBoGocLabel.class, "mauNen") == null && field(badge, NhanBoGocLabel.class, "mauVien") == null, "No painted status tint/border"); }
            check(label.getToolTipText() != null, "Full status tooltip retained");
        }
    }

    private static Color statusColor(String value) {
        return switch (value) {
            case "Đang kiểm tra", "Đang sửa", "Đang sửa chữa", "Hoàn về kho" -> ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU;
            case "TK bị khóa", "Cần sửa lại" -> ThemeFlatLaf.MAU_DO_CHU;
            case "Ngừng áp dụng", "Đã nghỉ", "Từ chối miễn thu", "Ngừng dùng" -> ThemeFlatLaf.MAU_CHU_PHU;
            case "Cấp sửa chữa", "Chờ kiểm tra", "Chờ bàn giao", "Chờ Quản lý duyệt", "Sắp hết hàng" -> ThemeFlatLaf.MAU_CAM_CHU;
            default -> ThemeFlatLaf.MAU_CHINH;
        };
    }

    private static void verifyRename() throws Exception {
        String source = Files.readString(Path.of("src/ui/component/MainFrame.java"));
        check(source.contains("themMuc(ds, \"SC_VIEC\", \"Tổng quan\""), "Sidebar label renamed without changing routing key");
        check(source.contains("sidebarPanel.chonMenu(\"SC_VIEC\")"), "Child screens retain original menu routing");
        check(!source.contains("\"Việc của tôi\""), "No stale visible menu label");
        TaiKhoan account = new TaiKhoan(); account.setNhanVien(new entity.NhanVien("NV006", "Thợ kiểm thử"));
        ViecCuaToiPanel panel = new ViecCuaToiPanel(account, () -> { }, id -> { }, id -> { });
        check(labels(panel).contains("Tổng quan sửa chữa · Thợ kiểm thử"), "Actual repair overview title renamed");
        check(!labels(HuongDanDialog.taoNoiDung("NHAN_VIEN_SUA_CHUA")).contains("Việc của tôi"), "Help content no longer references old menu");
    }

    private static TongQuanXuong fixture(boolean alerts) {
        KhachHang customer = new KhachHang("KH-STYLE", "Khách kiểm thử", "0901234567");
        Xe car = new Xe("XE-STYLE", customer, "51A-12345", "Toyota", "Vios");
        PhieuTiepNhan receipt = new PhieuTiepNhan("PTN-STYLE", customer, car, "Kiểm tra tiếng ồn phanh", LocalDateTime.now().minusHours(2), null, null, true, true, false);
        HoSoXeTrongXuong late = new HoSoXeTrongXuong(receipt, null, null, "DANG_SUA_CHUA", "DA_KIEM_TRA", LocalDateTime.now().minusMinutes(30), "Chờ vật tư", 3, 1, 1, 0, 0, List.of());
        PhuTung stock = new PhuTung("PT-STYLE", "Dầu động cơ", "NHOT", "", "lít", 100000, 150000, 2, 1, 5, "", true);
        HoSoNgoaiLeQuayLai exception = new HoSoNgoaiLeQuayLai(null, receipt, null, null, null, "", "Đề xuất kiểm tra bảo hành", null, null, null, null);
        return new TongQuanXuong(10, alerts ? 1 : 0, 2, alerts ? 1 : 0, 2500000, 25000000, 2, 2, 4, 2, 5, 8,
                alerts ? List.of(late) : List.of(), alerts ? List.of(stock) : List.of(), alerts ? List.of(exception) : List.of());
    }
    private static void showData(TongQuanXuongPanel panel, TongQuanXuong data) throws Exception { Method m = TongQuanXuongPanel.class.getDeclaredMethod("hienThiDuLieu", TongQuanXuong.class, boolean.class); m.setAccessible(true); m.invoke(panel, data, true); }
    private static void neutralPanels(Container root) throws Exception {
        if (root instanceof TheBoGocPanel card) {
            check(Color.WHITE.equals(card.getMauNenBoGoc()), "Manager overview cards keep white background");
            check(ThemeFlatLaf.MAU_VIEN.equals(field(card, TheBoGocPanel.class, "mauVien")), "Manager overview cards keep neutral border");
        }
        for (Component c : root.getComponents()) if (c instanceof Container child) neutralPanels(child);
    }
    private static void plainLabels(Container root) throws Exception {
        // Pagination/navigation keeps its shared selected-page treatment.
        if (root instanceof ui.component.PhanTrangPanel) return;
        if (root instanceof NhanBoGocLabel label) check(field(label, NhanBoGocLabel.class, "mauNen") == null && field(label, NhanBoGocLabel.class, "mauVien") == null, "Manager informational labels are colored text only");
        for (Component c : root.getComponents()) if (c instanceof Container child) plainLabels(child);
    }
    private static final class Navigation implements TongQuanXuongPanel.SuKienDieuHuong {
        int late, all, stock, exceptions, reports;
        public void khiMoXeTrongXuong(boolean onlyLate) { if (onlyLate) late++; else all++; }
        public void khiMoKhoSapHet() { stock++; }
        public void khiMoDuyetNgoaiLe(String id) { exceptions++; }
        public void khiMoThongKeDoanhThu() { reports++; }
        public void khiMoNhanVien() { }
    }
    private static Object field(Object obj, Class<?> type, String name) throws Exception { Field f = type.getDeclaredField(name); f.setAccessible(true); return f.get(obj); }
    private static <T> T get(Object obj, String name, Class<T> type) throws Exception { return type.cast(field(obj, obj.getClass(), name)); }
    private static JButton button(Container root, String title) { for (Component c : root.getComponents()) { if (c instanceof JButton b && title.equals(b.getText())) return b; if (c instanceof Container child) { JButton b = button(child, title); if (b != null) return b; } } return null; }
    private static String labels(Container root) { StringBuilder s = new StringBuilder(); for (Component c : root.getComponents()) { if (c instanceof JLabel l) s.append(l.getText()); if (c instanceof Container child) s.append(labels(child)); } return s.toString(); }
    private static void layout(Container root) { root.doLayout(); for (Component c : root.getComponents()) if (c instanceof Container child) layout(child); }
    private static void snapshot(JPanel panel, Path output, String name) throws Exception { if (output == null) return; Files.createDirectories(output); BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB); Graphics2D g = image.createGraphics(); try { panel.printAll(g); } finally { g.dispose(); } ImageIO.write(image, "png", output.resolve(name + ".png").toFile()); }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}