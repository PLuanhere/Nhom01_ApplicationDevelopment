import com.formdev.flatlaf.FlatClientProperties;
import dao.KhachHangDAO;
import entity.KhachHang;
import entity.NhanVien;
import entity.TaiKhoan;
import entity.Xe;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import session.SessionNguoiDung;
import ui.component.ThemeFlatLaf;
import ui.dialog.letan.ThemKhachHangDialog;
import ui.dialog.letan.ThemXeDialog;
import ui.screen.letan.KhachHangXePanel;

/** Placeholder/required-note UI and customer SQL contracts; isolated fake JDBC, never a real DB. */
public final class CustomerVehicleFormSmoke {
    private static int assertions;
    private static final List<Query> queries = new ArrayList<>();
    private static final KhachHang KHACH = new KhachHang("KH-TEST", "Khách kiểm thử", "0901234567",
            "Địa chỉ cũ", "old@example.com", "Ghi chú cũ");

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        kiemTraTimKhach();
        SwingUtilities.invokeAndWait(() -> {
            ThemeFlatLaf.caiDat();
            KhachHangXePanel panel = new KhachHangXePanel(x -> { }, x -> { });
            String hint = (String) field(panel, "txtTimKhach", JTextField.class)
                    .getClientProperty(FlatClientProperties.PLACEHOLDER_TEXT);
            check(hint.contains("tên") && hint.contains("SĐT") && !hint.contains("biển số"), "Customer search hint excludes plate");
            check(((String) field(panel, "txtTimXe", JTextField.class)
                    .getClientProperty(FlatClientProperties.PLACEHOLDER_TEXT)).contains("Biển số"), "Vehicle search retains plate");
            if (desktop) {
                try { kiemTraDialog(args.length > 1 ? Path.of(args[1]) : null); }
                catch (Exception ex) { throw new AssertionError(ex); }
            }
        });
        System.out.println("PASS CustomerVehicleFormSmoke: " + assertions + " assertions; fake JDBC, no real DB; desktop=" + desktop);
    }

    private static void kiemTraTimKhach() throws Exception {
        List<Driver> drivers = Collections.list(DriverManager.getDrivers());
        Driver fake = (Driver) Proxy.newProxyInstance(CustomerVehicleFormSmoke.class.getClassLoader(),
                new Class<?>[] {Driver.class}, (p, m, a) -> switch (m.getName()) {
                    case "connect" -> connection();
                    case "acceptsURL" -> true;
                    case "getMajorVersion", "getMinorVersion" -> 1;
                    case "jdbcCompliant" -> false;
                    case "getPropertyInfo" -> new java.sql.DriverPropertyInfo[0];
                    case "getParentLogger" -> java.util.logging.Logger.getGlobal();
                    case "toString" -> "CustomerVehicleFakeDriver";
                    case "hashCode" -> System.identityHashCode(p);
                    case "equals" -> p == a[0];
                    default -> throw new AssertionError("Unexpected driver call: " + m.getName());
                });
        TaiKhoan previous = SessionNguoiDung.getTaiKhoanHienTai();
        try {
            // Remove real drivers for this isolated process, so accidental real access cannot occur.
            for (Driver driver : drivers) DriverManager.deregisterDriver(driver);
            DriverManager.registerDriver(fake);
            TaiKhoan tk = new TaiKhoan();
            tk.setNhanVien(new NhanVien("NV-TEST", "Lễ tân kiểm thử"));
            tk.setVaiTro("LE_TAN"); tk.setHoatDong(true); SessionNguoiDung.dangNhap(tk);
            KhachHangDAO dao = new KhachHangDAO();
            for (String keyword : new String[] {" Nguyễn ", "0901", "KH-TEST", "51A-123.45", ""}) {
                queries.clear();
                check(dao.dem(keyword) == 1, "Count result is read");
                List<KhachHang> rows = dao.layTrang(keyword, 2);
                check(rows.size() == 1 && rows.get(0).equals(KHACH), "Customer page result is read");
                List<Query> searches = queries.stream().filter(q -> q.sql().contains("FROM dbo.KhachHang")).toList();
                check(searches.size() == 2, "Both count and page queries executed");
                for (Query query : searches) {
                    check(!query.sql().contains("BienSo") && !query.sql().contains("dbo.Xe"), "Customer table SQL does not search plates");
                    for (int i = 1; i <= 3; i++) {
                        check(("%" + keyword.trim() + "%").equals(query.params().get(i)), "Bind code/name/phone keyword " + i);
                    }
                    if (query.sql().contains("OFFSET")) {
                        check(query.params().size() == 4 && Integer.valueOf(10).equals(query.params().get(4)), "Page offset moves to parameter 4");
                    } else check(query.params().size() == 3, "Count has only three search params");
                }
            }
            queries.clear();
            dao.layTrang("", 0);
            check(queries.stream().filter(q -> q.sql().contains("OFFSET"))
                    .allMatch(q -> Integer.valueOf(0).equals(q.params().get(4))), "Invalid page clamps offset to zero");
            queries.clear();
            check(dao.timKiem("51A-123.45").size() == 1, "Reception autocomplete still runs");
            Query reception = queries.stream().filter(q -> q.sql().contains("TOP (30)")).findFirst().orElseThrow();
            check(reception.sql().contains("x.BienSo") && "%51A12345%".equals(reception.params().get(4)),
                    "Reception retains normalized plate search");
            SessionNguoiDung.dangXuat();
            try { dao.dem(""); throw new AssertionError("Must reject unauthenticated search"); }
            catch (SecurityException expected) { assertions++; }
        } finally {
            SessionNguoiDung.dangXuat();
            if (previous != null) SessionNguoiDung.dangNhap(previous);
            DriverManager.deregisterDriver(fake);
            for (Driver driver : drivers) DriverManager.registerDriver(driver);
        }
    }

    private static Connection connection() {
        return (Connection) Proxy.newProxyInstance(CustomerVehicleFormSmoke.class.getClassLoader(),
                new Class<?>[] {Connection.class}, (p, m, a) -> {
                    if (m.getName().equals("close")) return null;
                    if (!m.getName().equals("prepareStatement")) throw new AssertionError("Unexpected connection call: " + m.getName());
                    String sql = (String) a[0];
                    Map<Integer, Object> params = new HashMap<>();
                    return Proxy.newProxyInstance(CustomerVehicleFormSmoke.class.getClassLoader(),
                            new Class<?>[] {PreparedStatement.class}, (ps, method, values) -> {
                                if (method.getName().startsWith("set")) { params.put((Integer) values[0], values[1]); return null; }
                                if (method.getName().equals("close")) return null;
                                if (!method.getName().equals("executeQuery")) throw new AssertionError("Read-only test: " + method.getName());
                                queries.add(new Query(sql, Map.copyOf(params)));
                                boolean[] first = {true};
                                return Proxy.newProxyInstance(CustomerVehicleFormSmoke.class.getClassLoader(),
                                        new Class<?>[] {ResultSet.class}, (rs, get, col) -> switch (get.getName()) {
                                            case "next" -> { boolean value = first[0]; first[0] = false; yield value; }
                                            case "close" -> null;
                                            case "getLong" -> 4L; // ConnectDB VAT schema guard
                                            case "getInt" -> 1;
                                            case "getString" -> switch ((String) col[0]) {
                                                case "MaKH" -> KHACH.getMaKhachHang();
                                                case "HoTen" -> KHACH.getHoTen();
                                                case "SoDienThoai" -> KHACH.getSoDienThoai();
                                                case "DiaChi" -> KHACH.getDiaChi();
                                                case "Email" -> KHACH.getEmail();
                                                case "GhiChu" -> KHACH.getGhiChu();
                                                default -> throw new AssertionError("Unexpected result column");
                                            };
                                            default -> throw new AssertionError("Unexpected result call: " + get.getName());
                                        });
                            });
                });
    }

    private static void kiemTraDialog(Path output) throws Exception {
        if (output != null) Files.createDirectories(output);
        String[] khachFields = {"txtHoTen", "txtSoDienThoai", "txtDiaChi", "txtEmail", "txtGhiChu"};
        String[] xeFields = {"txtBienSo", "txtHangXe", "txtModel", "txtNamSX", "txtMauXe", "txtSoKhung", "txtSoMay"};
        ThemKhachHangDialog customer = new ThemKhachHangDialog(null);
        try { verifyForm(customer, khachFields, output, "customer-add.png"); }
        finally { customer.dispose(); }
        ThemXeDialog vehicle = new ThemXeDialog(null, KHACH);
        try { verifyForm(vehicle, xeFields, output, "vehicle-add.png"); }
        finally { vehicle.dispose(); }
        ThemKhachHangDialog editCustomer = new ThemKhachHangDialog(null, KHACH);
        try {
            String[] values = {KHACH.getHoTen(), KHACH.getSoDienThoai(), KHACH.getDiaChi(), KHACH.getEmail(), KHACH.getGhiChu()};
            for (int i = 0; i < values.length; i++) check(values[i].equals(field(editCustomer, khachFields[i], JTextField.class).getText()), "Customer edit keeps stored value");
        } finally { editCustomer.dispose(); }
        Xe xe = new Xe("XE-TEST", KHACH, "51A-12345", "Toyota", "Vios", 2022, "Trắng", "KHUNG", "MAY");
        ThemXeDialog editVehicle = new ThemXeDialog(null, KHACH, xe);
        try {
            String[] values = {xe.getBienSo(), xe.getHangXe(), xe.getModel(), "2022", xe.getMauXe(), xe.getSoKhung(), xe.getSoMay()};
            for (int i = 0; i < values.length; i++) check(values[i].equals(field(editVehicle, xeFields[i], JTextField.class).getText()), "Vehicle edit keeps stored value");
        } finally { editVehicle.dispose(); }
    }

    private static void verifyForm(JDialog dialog, String[] names, Path output, String imageName) throws Exception {
        // Non-modal only for this test; production constructor remains modal.
        dialog.setModal(false); dialog.setVisible(true); dialog.validate();
        check(dialog.isShowing(), "Native dialog is showing");
        for (String name : names) {
            JTextField txt = field(dialog, name, JTextField.class);
            Object placeholder = txt.getClientProperty(FlatClientProperties.PLACEHOLDER_TEXT);
            check(placeholder instanceof String && ((String) placeholder).startsWith("VD: "), name + " has sample placeholder");
            check(txt.getText().isEmpty(), name + " sample is not actual input");
            check(txt.getWidth() > 150 && txt.getHeight() > 0, name + " has visible bounds");
        }
        JLabel note = requiredNote(dialog.getContentPane());
        check(note != null && note.isShowing() && ThemeFlatLaf.MAU_DO_CHU.equals(note.getForeground()), "Required note is visible and red");
        check(note.getWidth() >= note.getPreferredSize().width, "Required note is not clipped");
        check(dialog.getRootPane().getDefaultButton() != null, "Enter still binds Save");
        if (output != null) {
            BufferedImage image = new BufferedImage(dialog.getWidth(), dialog.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            try { dialog.printAll(graphics); } finally { graphics.dispose(); }
            ImageIO.write(image, "png", output.resolve(imageName).toFile());
        }
        java.awt.event.ActionListener esc = dialog.getRootPane().getActionForKeyStroke(KeyStroke.getKeyStroke("ESCAPE"));
        check(esc != null, "Escape action exists");
        esc.actionPerformed(new ActionEvent(dialog, ActionEvent.ACTION_PERFORMED, "ESCAPE"));
        check(!dialog.isDisplayable(), "Escape closes dialog without saving");
    }

    private static JLabel requiredNote(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JLabel lbl && "Các trường có dấu * là bắt buộc.".equals(lbl.getText())) return lbl;
            if (c instanceof Container con) { JLabel found = requiredNote(con); if (found != null) return found; }
        }
        return null;
    }

    private static <T> T field(Object obj, String name, Class<T> type) {
        try { Field f = obj.getClass().getDeclaredField(name); f.setAccessible(true); return type.cast(f.get(obj)); }
        catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }

    private static void check(boolean ok, String message) {
        assertions++;
        if (!ok) throw new AssertionError(message);
    }

    private record Query(String sql, Map<Integer, Object> params) { }
}