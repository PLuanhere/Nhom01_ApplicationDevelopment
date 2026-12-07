import dao.KiemTraXeDAO;
import entity.BaoCaoKiemTra;
import entity.ChiTietKiemTra;
import entity.ChiTietKiemTra.TrangThai;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import entity.TaiKhoan;
import entity.Xe;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import ui.component.BangTuyBienPanel;
import ui.component.DongBangPanel;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.KiemTraXePanel;

/** Real form with fake DAO: customer section, row actions, draft/return and completion. No DB. */
public final class InspectionFormSmoke {
    private static int assertions;
    private static KiemTraXePanel panel;
    private static JFrame frame;
    private static final AtomicInteger navigation = new AtomicInteger();
    private static final AtomicInteger notifications = new AtomicInteger();
    private static final AtomicInteger draftReturns = new AtomicInteger();

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        if (!desktop) System.setProperty("java.awt.headless", "true");
        Path output = args.length > 1 ? Path.of(args[1]) : null;
        FakeDAO dao = new FakeDAO();
        try {
            edt(() -> {
                ThemeFlatLaf.caiDat();
                TaiKhoan account = new TaiKhoan(); account.setNhanVien(dao.report.getNguoiKiemTra());
                panel = new KiemTraXePanel(account, dao.report.getPhieu(), draftReturns::incrementAndGet, navigation::incrementAndGet,
                        notifications::incrementAndGet, dao);
                if (desktop) { frame = new JFrame("Phiếu kiểm tra — dữ liệu giả lập, không DB"); frame.setContentPane(panel); frame.setSize(1280, 768); frame.setVisible(true); }
            });
            waitLoaded(dao.report);
            edt(() -> verifyLayout(output));
            edt(() -> {
                check(!finish().isEnabled(), "Unchecked form cannot complete");
                List<?> rows = rows();
                Object general = rows.get(0);
                text(general).setText("Phanh trước mòn cần thay");
                check(!finish().isEnabled(), "Typing result without inspection status is not completion");
                get(panel, "locChuaKiemTra", JCheckBox.class).doClick(0);
                check(!finish().isEnabled(), "Filter does not bypass incomplete items");
                text(general).setText("");
                choose(general, TrangThai.BINH_THUONG);
                check(!finish().isEnabled(), "Inspected item still requires result");
                text(general).setText("Lốp, đèn và mức dầu bình thường");
                check(finish().isEnabled(), "Completed table items allow completion without customer status/result");
                text(general).setText(" "); check(!finish().isEnabled(), "Whitespace is not result");
                text(general).setText("x".repeat(1001)); check(!finish().isEnabled(), "Overlong result blocks completion");
                text(general).setText("Tổng quát bình thường");
                get(panel, "locChuaKiemTra", JCheckBox.class).doClick(0);
                get(panel, "btnLuuTam", JButton.class).doClick(0);
            });
            waitFor(() -> draftReturns.get() == 1, "draft returns to list");
            edt(() -> {
                check(dao.loads.get() == 1, "Draft return does not reload detached form");
                TaiKhoan account = new TaiKhoan(); account.setNhanVien(dao.report.getNguoiKiemTra());
                panel = new KiemTraXePanel(account, dao.report.getPhieu(), draftReturns::incrementAndGet,
                        navigation::incrementAndGet, notifications::incrementAndGet, dao);
                if (frame != null) { frame.setContentPane(panel); frame.validate(); }
            });
            waitLoaded(dao.report);
            edt(() -> {
                check(dao.lastSaved.getHangMuc().size() == 3, "Draft preserves customer entries outside table");
                check(dao.lastSaved.getHangMuc().get(0).isYeuCauKhach(), "Draft retains customer flag");
                check("Kết quả cũ cần giữ nguyên".equals(dao.lastSaved.getHangMuc().get(0).getGhiChu())
                        && dao.lastSaved.getHangMuc().get(0).getTrangThai() == TrangThai.CAN_THAY,
                        "Draft preserves historical customer result and status without hidden editors");
                check(dao.lastSaved.getHangMuc().get(1).getTrangThai() == TrangThai.CHUA_KIEM_TRA
                        && dao.lastSaved.getHangMuc().get(1).getGhiChu().isEmpty(), "No fabricated normal status/result for old unchecked customer entry");
                check("Tổng quát bình thường".equals(text(rows().get(0)).getText()), "Draft reload preserves table result");
                check(body().getComponentCount() == 1, "Reload does not duplicate customer rows in table");
                check(finish().isEnabled(), "Complete draft remains eligible after reload");
                dao.release = new CountDownLatch(1);
                finish().doClick(0); finish().doClick(0);
                check(!finish().isEnabled() && !get(panel, "btnLuuTam", JButton.class).isEnabled(), "Save disables repeat submissions");
            });
            waitFor(() -> dao.saves.get() == 2, "completion save");
            dao.release.countDown();
            waitFor(() -> navigation.get() == 1, "quote navigation");
            edt(() -> {
                check(dao.saves.get() == 2 && dao.completed, "One completion save after draft, no double submit");
                check(notifications.get() == 2, "Both successful saves refresh notifications");
                check(dao.lastSaved.getHangMuc().get(0).getMa().equals("CTKT-SMOKE-0"), "Completion retains saved customer ID");
                BaoCaoKiemTra readOnly = new BaoCaoKiemTra("BKT-SMOKE", dao.report.getPhieu(), dao.report.getNguoiKiemTra(),
                        25000, "Hiện trạng", true, dao.report.getHangMuc());
                invoke(panel, "dungManHinh", new Class<?>[] {BaoCaoKiemTra.class}, readOnly);
                check(!finish().isEnabled() && !get(panel, "btnThem", JButton.class).isEnabled(), "Historical form is read-only");
                for (Object row : rows()) check(!text(row).isEditable() && !get(row, "nutTrangThai", JButton.class).isEnabled(), "Readonly covers general controls");
                check(count(named(panel, "yeuCauKhachHang", JPanel.class), JButton.class) == 0,
                        "Historical customer card has no status buttons either");
                verifyDomain(dao.report);
            });
            System.out.println("PASS InspectionFormSmoke: " + assertions + " assertions; desktop=" + desktop + "; fake DAO, no DB");
        } finally { dao.release.countDown(); edt(() -> { if (frame != null) frame.dispose(); }); }
    }

    private static void verifyLayout(Path output) throws Exception {
        JPanel request = named(panel, "yeuCauKhachHang", JPanel.class);
        check(request != null, "Customer request has its own top card");
        JTextArea source = named(panel, "noiDungYeuCauKhachHang", JTextArea.class);
        check(!source.isEditable() && source.getText().equals(get(panel, "phieu", PhieuTiepNhan.class).getYeuCauKhachHang()), "Reception text preserved verbatim and readonly");
        BangTuyBienPanel table = get(panel, "danhSach", BangTuyBienPanel.class);
        check(body().getComponentCount() == 1 && rows().size() == 1, "Only real inspection items create editable rows");
        check(count(request, JButton.class) == 0 && count(request, JTextArea.class) == 1,
                "Customer card contains only readonly source, no status or result controls");
        check(!labels(request).contains("Kết quả"), "Customer card has no result label");
        check(labels(table).contains("KẾT QUẢ") && !labels(panel).contains("LÝ DO"), "Header only says result, no reason");
        get(panel, "btnThem", JButton.class).doClick(0);
        Object added = rows().get(1);
        JButton delete = get(added, "nutXoa", JButton.class);
        DongBangPanel rowPanel = get(added, "panel", DongBangPanel.class);
        check(SwingUtilities.isDescendingFrom(delete, (Container) rowPanel.getComponent(3)), "Delete action belongs to last column");
        check(!SwingUtilities.isDescendingFrom(delete, (Container) rowPanel.getComponent(0)), "Delete is not underneath item name");
        for (Dimension size : new Dimension[] {new Dimension(1056, 718), new Dimension(1280, 768), new Dimension(1600, 1000)}) {
            panel.setPreferredSize(size);
            if (frame != null) frame.pack(); else panel.setSize(size);
            layout(panel);
            check(relative(request).y < relative(table).y, "Request section appears before table");
            check(text(rows().get(0)).getWidth() >= 250, "Table result keeps useful width at " + size);
            check(rowPanel.getComponent(3).getWidth() < rowPanel.getWidth() * 0.12,
                    "Action column is narrower than old 15 percent at " + size);
            DongBangPanel header = (DongBangPanel) ((BorderLayout) table.getLayout()).getLayoutComponent(BorderLayout.NORTH);
            check(Math.abs(header.getComponent(3).getWidth() - rowPanel.getComponent(3).getWidth()) <= 1,
                    "Action header and cells align at " + size);
            check(delete.getWidth() >= delete.getPreferredSize().width, "Delete button not truncated at " + size);
            JButton status = get(added, "nutTrangThai", JButton.class);
            check(status.getWidth() >= status.getPreferredSize().width, "Status button not truncated at " + size);
            for (Object r : rows()) {
                check("Kết quả".equals(text(r).getToolTipText()), "Result tooltip independent of unchecked status");
                check("Nhập kết quả".equals(text(r).getAccessibleContext().getAccessibleDescription()), "Consistent accessible placeholder");
            }
            if (output != null) {
                Files.createDirectories(output);
                BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics(); try { panel.printAll(g); } finally { g.dispose(); }
                ImageIO.write(image, "png", output.resolve("inspection-form-" + size.width + "x" + size.height + ".png").toFile());
            }
        }
        delete.doClick(0);
        check(rows().size() == 1 && body().getComponentCount() == 1, "Blank new row deletion leaves default inspection item intact");
        check(!finish().isEnabled(), "Deleting blank row does not bypass required checks");
    }

    private static void verifyDomain(BaoCaoKiemTra valid) throws Exception {
        KiemTraXeDAO realDAO = new KiemTraXeDAO();
        List<ChiTietKiemTra> incomplete = new ArrayList<>(valid.getHangMuc());
        int index = incomplete.size() - 1;
        ChiTietKiemTra first = incomplete.get(index);
        incomplete.set(index, new ChiTietKiemTra(first.getMa(), null, first.getKhuVuc(), first.getTen(), false, TrangThai.CHUA_KIEM_TRA, "Có ghi chú nhưng chưa kiểm tra"));
        BaoCaoKiemTra invalid = new BaoCaoKiemTra("BKT-SMOKE", valid.getPhieu(), valid.getNguoiKiemTra(), 0, "", false, incomplete);
        check(!invalid.duKetQuaDeHoanTat(), "Domain rejects unchecked table item");
        Method validation = KiemTraXeDAO.class.getDeclaredMethod("kiemTraDuLieu", BaoCaoKiemTra.class, boolean.class); validation.setAccessible(true);
        validation.invoke(realDAO, invalid, false);
        try { validation.invoke(realDAO, invalid, true); throw new AssertionError("DAO accepted incomplete form"); }
        catch (InvocationTargetException ex) { check(ex.getCause() instanceof SQLException, "DAO independently rejects incomplete final save"); }
        validation.invoke(realDAO, new BaoCaoKiemTra("BKT-SMOKE", valid.getPhieu(), valid.getNguoiKiemTra(),
                0, "", false, valid.getHangMuc()), true);
        check(valid.duKetQuaDeHoanTat(), "DAO and entity accept completed table with untouched legacy customer entries");
        BaoCaoKiemTra onlyCustomer = new BaoCaoKiemTra(null, valid.getPhieu(), valid.getNguoiKiemTra(), 0, "", false,
                valid.getHangMuc().stream().filter(ChiTietKiemTra::isYeuCauKhach).toList());
        check(!onlyCustomer.duKetQuaDeHoanTat(), "Customer-only report cannot complete without a real inspection item");
        BaoCaoKiemTra noCustomer = new BaoCaoKiemTra(null, valid.getPhieu(), valid.getNguoiKiemTra(), 0, "", false,
                valid.getHangMuc().stream().filter(item -> !item.isYeuCauKhach()).toList());
        check(noCustomer.duKetQuaDeHoanTat(), "New reports need no artificial customer detail");
        validation.invoke(realDAO, noCustomer, true);
    }

    private static final class FakeDAO extends KiemTraXeDAO {
        final AtomicInteger loads = new AtomicInteger(), saves = new AtomicInteger();
        volatile CountDownLatch release = new CountDownLatch(0);
        volatile BaoCaoKiemTra report = fixture();
        volatile BaoCaoKiemTra lastSaved;
        volatile boolean completed;
        @Override public BaoCaoKiemTra taiBaoCao(PhieuTiepNhan receipt, String employee) { loads.incrementAndGet(); return report; }
        @Override public void luuBaoCao(BaoCaoKiemTra data, String employee, boolean complete) throws SQLException {
            lastSaved = data; completed = complete; saves.incrementAndGet();
            try { if (!release.await(10, TimeUnit.SECONDS)) throw new SQLException("Fake save timed out"); }
            catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new SQLException(ex); }
            List<ChiTietKiemTra> saved = new ArrayList<>();
            int index = 0;
            for (ChiTietKiemTra item : data.getHangMuc()) saved.add(new ChiTietKiemTra("CTKT-SMOKE-" + index++, null, item.getKhuVuc(), item.getTen(), item.isYeuCauKhach(), item.getTrangThai(), item.getGhiChu()));
            report = new BaoCaoKiemTra("BKT-SMOKE", data.getPhieu(), data.getNguoiKiemTra(), data.getSoKm(), data.getHienTrang(), complete, saved);
        }
    }

    private static BaoCaoKiemTra fixture() {
        KhachHang customer = new KhachHang("KH-SMOKE", "Khách kiểm thử", "0901234567");
        Xe car = new Xe("XE-SMOKE", customer, "51A-12345", "Toyota", "Vios");
        PhieuTiepNhan receipt = new PhieuTiepNhan("PTN-SMOKE", customer, car,
                "Kiểm tra phanh trước và động cơ rung khi tăng tốc.\nGhi nhận kết quả để tư vấn khách trước khi lập báo giá. ".repeat(5),
                LocalDateTime.of(2026, 12, 7, 10, 0), null, null, false, false, false);
        return new BaoCaoKiemTra(null, receipt, new NhanVien("NV004", "Nhân viên kiểm thử"), 25000, "Xe trầy nhẹ", false,
                List.of(new ChiTietKiemTra("CTKT-OLD-1", null, "Yêu cầu khách", "Kiểm tra ".repeat(20), true, TrangThai.CAN_THAY, "Kết quả cũ cần giữ nguyên"),
                        new ChiTietKiemTra("CTKT-OLD-2", null, "Động cơ", "Máy rung", true, TrangThai.CHUA_KIEM_TRA, ""),
                        new ChiTietKiemTra(null, null, "Tổng quát", "Kiểm tra tổng quát", false, TrangThai.CHUA_KIEM_TRA, "")));
    }
    private static void waitLoaded(BaoCaoKiemTra report) throws Exception { waitFor(() -> get(panel, "baoCao", BaoCaoKiemTra.class) == report, "form load"); }
    private interface Check { boolean test() throws Exception; }
    private interface Action { void run() throws Exception; }
    private static void waitFor(Check check, String label) throws Exception {
        for (int i = 0; i < 200; i++) { AtomicReference<Boolean> ok = new AtomicReference<>(false); edt(() -> ok.set(check.test())); if (ok.get()) return; Thread.sleep(25); }
        throw new AssertionError("Timeout: " + label);
    }
    private static void edt(Action action) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { action.run(); } catch (Throwable ex) { error.set(ex); } });
        if (error.get() != null) throw new AssertionError(error.get());
    }
    private static List<?> rows() throws Exception { return get(panel, "cacDong", List.class); }
    private static JTextArea text(Object row) throws Exception { return get(row, "ketQua", JTextArea.class); }
    private static JButton finish() throws Exception { return get(panel, "btnHoanTat", JButton.class); }
    private static JPanel body() throws Exception { return get(get(panel, "danhSach", BangTuyBienPanel.class), "pnlDong", JPanel.class); }
    private static void choose(Object row, TrangThai state) throws Exception { invoke(row, "chonTrangThai", new Class<?>[] {TrangThai.class}, state); }
    private static Object invoke(Object target, String name, Class<?>[] types, Object... values) throws Exception { Method m = target.getClass().getDeclaredMethod(name, types); m.setAccessible(true); return m.invoke(target, values); }
    private static <T> T get(Object target, String name, Class<T> type) throws Exception { Field f = target.getClass().getDeclaredField(name); f.setAccessible(true); return type.cast(f.get(target)); }
    private static <T> T named(Container root, String name, Class<T> type) { for (Component c : root.getComponents()) { if (name.equals(c.getName()) && type.isInstance(c)) return type.cast(c); if (c instanceof Container child) { T found = named(child, name, type); if (found != null) return found; } } return null; }
    private static String labels(Container root) { StringBuilder s = new StringBuilder(); for (Component c : root.getComponents()) { if (c instanceof JLabel l) s.append(l.getText()); if (c instanceof Container child) s.append(labels(child)); } return s.toString(); }
    private static int count(Container root, Class<?> type) { if (root instanceof javax.swing.JScrollBar) return 0; int total = 0; for (Component c : root.getComponents()) { if (type.isInstance(c)) total++; if (c instanceof Container child) total += count(child, type); } return total; }
    private static Rectangle relative(Component c) { return SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), panel); }
    private static void layout(Container root) { for (int i = 0; i < 5; i++) { invalidate(root); layoutOnce(root); } }
    private static void invalidate(Container root) { root.invalidate(); for (Component c : root.getComponents()) if (c instanceof Container child) invalidate(child); }
    private static void layoutOnce(Container root) { root.doLayout(); for (Component c : root.getComponents()) if (c instanceof Container child) layoutOnce(child); }
    private static void check(boolean condition, String message) { assertions++; if (!condition) throw new AssertionError(message); }
}