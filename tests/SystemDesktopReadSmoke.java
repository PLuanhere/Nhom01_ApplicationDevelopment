import app.App;
import connectDB.ConnectDB;
import dao.TaiKhoanDAO;
import entity.TaiKhoan;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import session.SessionNguoiDung;
import ui.component.DangNhapFrame;
import ui.component.MainFrame;
import ui.component.ThemeFlatLaf;

/** Opt-in desktop/read-only smoke on the configured sample DB; no save/payment/printing actions. */
public final class SystemDesktopReadSmoke {
    private static final AtomicReference<Throwable> failure = new AtomicReference<>();
    private static int assertions;
    private static int screens;
    private static Path evidence;

    public static void main(String[] args) {
        int exit = 0;
        TaiKhoan previous = SessionNguoiDung.getTaiKhoanHienTai();
        Thread.setDefaultUncaughtExceptionHandler((thread, ex) -> { ex.printStackTrace(); failure.compareAndSet(null, ex); });
        try {
            check(List.of(args).contains("--read-only"), "explicit --read-only required");
            check(!GraphicsEnvironment.isHeadless(), "actual desktop required");
            evidence = Path.of(System.getProperty("garage.test.evidence", System.getProperty("java.io.tmpdir")))
                    .resolve("system-desktop-" + System.nanoTime());
            Files.createDirectories(evidence);
            App.main(new String[0]);
            long limit = System.nanoTime() + 15_000_000_000L;
            boolean login = false;
            while (System.nanoTime() < limit && !login) {
                login = edt(() -> {
                    for (Window w : Window.getWindows()) if (w instanceof DangNhapFrame && w.isShowing()) return true;
                    return false;
                });
                Thread.sleep(100);
            }
            check(login, "App splash reaches real login window");
            edt(() -> {
                for (Window w : Window.getWindows()) if (w instanceof DangNhapFrame && w.isShowing()) capture(w, "login");
                for (Window w : Window.getWindows()) w.dispose();
                ThemeFlatLaf.caiDat();
                return null;
            });
            for (String id : List.of("NV002", "NV001", "NV004", "NV006")) verifyRole(id);
            check(failure.get() == null, "no uncaught background/EDT error");
            System.out.println("PASS SystemDesktopReadSmoke: " + screens + " screens, four roles, " + assertions
                    + " assertions; real JDBC, no write actions/physical print; screenshots=" + evidence);
        } catch (Throwable ex) { ex.printStackTrace(); exit = 1; }
        finally {
            try {
                edt(() -> { for (Window w : Window.getWindows()) w.dispose(); return null; });
                SessionNguoiDung.dangNhap(previous);
                ConnectDB.getInstance().dongKetNoiKhiThoat();
            } catch (Exception ex) { ex.printStackTrace(); exit = 1; }
        }
        System.exit(exit);
    }

    private static void verifyRole(String id) throws Exception {
        TaiKhoan account = new TaiKhoanDAO().dangNhap(id, "123456");
        check(account != null, "sample login " + id);
        SessionNguoiDung.dangNhap(account);
        MainFrame frame = edt(() -> {
            MainFrame result = new MainFrame(account);
            result.setVisible(true);
            ((Timer) field(result, "timerThongBao")).stop();
            return result;
        });
        try {
            @SuppressWarnings("unchecked") Map<String, String> menu = (Map<String, String>) edt(() -> field(frame, "mapTenManHinh"));
            for (String screen : new ArrayList<>(menu.keySet())) {
                edt(() -> { frame.chuyenManHinh(screen); return null; });
                // Allow real background DAO reads to finish without interacting with write buttons.
                Thread.sleep(1500);
                edt(() -> {
                    for (Window w : Window.getWindows()) {
                        check(!(w instanceof JDialog) || !w.isShowing(), "unexpected modal on " + screen + ": " + w.getName());
                    }
                    JPanel root = (JPanel) field(frame, "pnlNoiDung");
                    Component active = null;
                    for (Component c : root.getComponents()) if (c.isVisible()) active = c;
                    check(active != null && active.isShowing() && active.getWidth() > 0, "active card " + screen);
                    String labels = text(active);
                    check(!labels.contains("Không tải được") && !labels.contains("Lỗi tải dữ liệu")
                            && !labels.contains("Không thể tải"), "load error label " + screen + ": " + labels);
                    int rows = rows(active);
                    if (screen.equals("QL_DICH_VU") || screen.equals("QL_KHO")) check(rows > 0, "live catalogue rows " + screen);
                    capture(frame, id + "-" + screen);
                    System.out.println("PASS desktop read " + id + " " + screen + " visibleTableRows=" + rows);
                    return null;
                });
                check(failure.get() == null, "background error " + screen);
                screens++;
            }
        } finally {
            edt(() -> { ((Timer) field(frame, "timerThongBao")).stop(); frame.dispose(); return null; });
            Thread.sleep(500);
        }
    }

    private static int rows(Component root) {
        if (root == null || !root.isShowing()) return 0;
        int count = root instanceof JTable table ? table.getRowCount() : 0;
        if (root instanceof Container container) for (Component child : container.getComponents()) count += rows(child);
        return count;
    }

    private static String text(Component root) {
        if (root == null || !root.isShowing()) return "";
        StringBuilder result = new StringBuilder(root instanceof JLabel label ? label.getText() + "\n" : "");
        if (root instanceof Container container) for (Component child : container.getComponents()) result.append(text(child));
        return result.toString();
    }

    private static void capture(Window window, String name) throws Exception {
        BufferedImage image = new BufferedImage(window.getWidth(), window.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try { window.printAll(graphics); } finally { graphics.dispose(); }
        Path png = evidence.resolve(name + ".png");
        ImageIO.write(image, "png", png.toFile());
        check(Files.size(png) > 1000, "rendered screenshot " + name);
    }

    private static Object field(Object object, String name) throws Exception {
        Field f = object.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(object);
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { result.set(action.call()); } catch (Throwable ex) { error.set(ex); } });
        if (error.get() != null) throw new AssertionError(error.get());
        return result.get();
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }
}