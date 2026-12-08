import dao.BaoGiaDAO;
import dao.PhatSinhDAO;
import entity.BaoCaoKiemTra;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.KhachHang;
import entity.KyNang;
import entity.NhanVien;
import entity.PhanCongDichVu;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToolTip;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.BaoGiaPanel;

/** Actual Swing renderer/cache, EDT and fake DAOs only; never opens SQL Server.
 * java -cp "<classes>:lib/*" QuoteAssignmentSmoke [--desktop outputdir]
 * Desktop mode also exercises the real chot action using a scoped dialog timer, not Robot.
 */
public final class QuoteAssignmentSmoke {
    private static final String BEFORE = "Phụ trách: Tự phân sau khi chốt";
    private static final String NOT_DONE = "Phụ trách: Không thực hiện";
    private static final String MISSING = "Phụ trách: Chưa có dữ liệu phân công";
    private static final String FAILED = "Phụ trách: Không tải được phân công";
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 7, 8, 15);
    private static final KyNang SKILL = new KyNang("KN-ASSIGN", "Kỹ năng phanh", "");
    private static final NhanVien WORKER = new NhanVien("NV-ASSIGN-01", "Nguyễn Trần Hoàng Minh Quang Anh Tuấn");
    private static final NhanVien OTHER = new NhanVien("NV-ASSIGN-02", "Lê Thị Thanh Huyền");
    private static int assertions;

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length == 2 && "--desktop".equals(args[0]);
        if (args.length != 0 && !desktop) throw new IllegalArgumentException("Usage: QuoteAssignmentSmoke [--desktop outputdir]");
        if (!desktop) System.setProperty("java.awt.headless", "true");
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                ThemeFlatLaf.caiDat();
                verifyBeforeAndTerminal();
                verifyMappingsAndStates();
                verifyCacheAndFailure();
                verifySupplementScopes();
                verifyRendererAndProjection();
                if (desktop) verifyDesktop(Path.of(args[1]));
            } catch (Throwable ex) { failure.set(ex); }
        });
        if (failure.get() != null) throw new AssertionError(failure.get());
        System.out.println("PASS QuoteAssignmentSmoke: " + assertions + " assertions; desktop=" + desktop + "; fake DAOs, no DB");
        if (!desktop) System.out.println("NOT_RUN actual quote chot dialogs and desktop screenshots (use --desktop outputdir)");
    }

    private static void verifyBeforeAndTerminal() throws Exception {
        Fixture f = fixture(); DichVu service = service("DV-A", "Kiểm tra phanh");
        ChiTietBaoGia row = row("CT-A", service, true);
        for (String status : List.of("DRAFT", "CHO_KHACH_DUYET", "TRANG_THAI_MOI")) {
            open(f, quote("BG-" + status, status, row), !"CHO_KHACH_DUYET".equals(status));
            check(assignment(f.panel, row).equals(BEFORE), "Before approval: " + status);
            check(f.dao.quoteReads.isEmpty(), "No assignment query for pre-approval/unknown status");
        }
        set(f.panel, "daDoc", null); set(f.panel, "dangNhapGia", true);
        check(assignment(f.panel, row).equals(BEFORE), "Brand-new unsaved quotation");
        f.dao.quoteResult = List.of(job("SC-A", service, WORKER, "DA_GIAO", "CHO_SUA"));
        open(f, quote("BG-CLOSED", "DA_CHOT", row), false);
        check(assignment(f.panel, row).equals(actual(WORKER, "Đã giao")), "Saved approved quotation has actual worker");
        set(f.panel, "dangNhapGia", true); call(f.panel, "doiCheDo");
        check(assignment(f.panel, row).equals(BEFORE), "Editing existing saved version never claims prior assignment");
        int reads = f.dao.totalReads(); call(f.panel, "doiCheDo");
        check(f.dao.totalReads() == reads, "Mode changes never query assignment");
        open(f, quote("BG-REFUSED", "TU_CHOI", row), false);
        check(assignment(f.panel, row).equals(NOT_DONE) && cache(f.panel).isEmpty(), "Rejected quote clears actual assignment and says not performed");
        check(f.dao.totalReads() == reads, "Rejected quote is not queried");
        ChiTietBaoGia rejected = row("CT-NO", service, false);
        open(f, quote("BG-PARTIAL", "DA_CHOT", row, rejected), false);
        check(assignment(f.panel, rejected).equals(NOT_DONE), "Unapproved row must not borrow approved same-service worker");
        check(assignment(f.panel, row).equals(actual(WORKER, "Đã giao")), "Chosen partial-approval row remains assigned");
        for (String actualStatus : List.of("DA_DUYET_TOAN_PHAN", "DA_DUYET_MOT_PHAN")) {
            int beforeReads = f.dao.totalReads();
            open(f, quote("BG-" + actualStatus, actualStatus, row, rejected), false);
            check(f.dao.totalReads() == beforeReads + 1 && assignment(f.panel, row).equals(actual(WORKER, "Đã giao")),
                    "Actual persisted approved state loads real worker: " + actualStatus);
            check(assignment(f.panel, rejected).equals(NOT_DONE), "Actual persisted state excludes unapproved service: " + actualStatus);
        }
    }

    private static void verifyMappingsAndStates() throws Exception {
        Fixture f = fixture(); DichVu a = service("DV-A", "Dịch vụ A"), b = service("DV-B", "Dịch vụ B");
        ChiTietBaoGia row = row("CT-A", a, true);
        String[][] states = {{"DA_GIAO", "CHO_SUA", "Đã giao"}, {"HANG_CHO", "CHO_SUA", "Hàng chờ"},
                {"DA_GIAO", "DANG_SUA", "Đang sửa"}, {"DA_GIAO", "HOAN_THANH", "Hoàn thành"},
                {"DA_GIAO", "CAN_SUA_LAI", "Cần sửa lại"}, {"FUTURE_ASSIGNMENT", "FUTURE_REPAIR", "Chưa rõ trạng thái"}};
        for (String[] state : states) {
            f.dao.quoteResult = List.of(job("SC-A", a, WORKER, state[0], state[1]));
            open(f, quote("BG-STATES", "DA_CHOT", row), false);
            check(assignment(f.panel, row).equals(actual(WORKER, state[2])), "Exact state wording: " + state[0] + "/" + state[1]);
        }
        f.dao.quoteResult = List.of(job("SC-B", b, OTHER, "DA_GIAO", "CHO_SUA"));
        open(f, quote("BG-MISMATCH", "DA_CHOT", row), false);
        check(assignment(f.panel, row).equals(MISSING), "Different service must never supply worker by list position");
        f.dao.quoteResult = List.of(); open(f, quote("BG-NONE", "DA_CHOT", row), false);
        check(assignment(f.panel, row).equals(MISSING), "Missing mapping explicit, no invented worker");
        f.dao.quoteResult = List.of(job("SC-1", a, WORKER, "DA_GIAO", "DANG_SUA"),
                job("SC-2", a, OTHER, "HANG_CHO", "CHO_SUA"), job("SC-B", b, new NhanVien("NV-WRONG", "Wrong worker"), "DA_GIAO", "CHO_SUA"));
        open(f, quote("BG-MULTI", "DA_CHOT", row, row("CT-A2", a, true)), false);
        String text = assignment(f.panel, row);
        check(text.contains(actual(WORKER, "Đang sửa")) && text.contains(actual(OTHER, "Hàng chờ"))
                && text.contains("\n") && !text.contains("Wrong worker"), "All matching repairs shown on separate lines, unrelated repair excluded");
        check(assignment(f.panel, rows(f.panel).get(1)).equals(text), "Duplicate service rows cannot arbitrarily choose one repair");
        f.dao.quoteResult = List.of(job("SC-NULL", a, null, "HANG_CHO", "CHO_SUA"));
        open(f, quote("BG-NULL", "DA_CHOT", row), false);
        check(assignment(f.panel, row).equals("Phụ trách: Chưa có thợ · Hàng chờ"), "Unassigned waiting repair uses exact honest wording, not stale worker/null text");
    }

    private static void verifyCacheAndFailure() throws Exception {
        Fixture f = fixture(); DichVu a = service("DV-A", "Kiểm tra phanh"); ChiTietBaoGia row = row("CT-A", a, true);
        Field cacheField = field(f.panel, "phanCongDichVu");
        check(Modifier.isFinal(cacheField.getModifiers()) && List.class.isAssignableFrom(cacheField.getType()), "Typed final per-open assignment cache");
        List<PhanCongDichVu> identity = cache(f.panel);
        f.dao.quoteResult = List.of(job("SC-A", a, WORKER, "DA_GIAO", "CHO_SUA"));
        BaoGia saved = quote("BG-REFRESH", "DA_CHOT", row); open(f, saved, false);
        check(f.dao.quoteReads.equals(List.of("BG-REFRESH")), "Exactly one assignment read on approved open");
        check(cache(f.panel) == identity && !(Boolean) get(f.panel, "loiTaiPhanCong"), "Open fills same final cache and resets error flag");
        f.dao.quoteResult = List.of(job("SC-A", a, OTHER, "DA_GIAO", "DANG_SUA"));
        for (int i = 0; i < 3; i++) {
            assignment(f.panel, row); call(f.panel, "veDong"); call(f.panel, "doiCheDo");
            search(f.panel).setText(i == 1 ? "NO-MATCH" : ""); layout(f.panel);
            renderAll(f.panel);
        }
        check(f.dao.totalReads() == 1 && assignment(f.panel, row).equals(actual(WORKER, "Đã giao")), "Render/filter/layout/mode use stable cache, zero SQL rereads");
        open(f, saved, false);
        check(f.dao.totalReads() == 2 && assignment(f.panel, row).equals(actual(OTHER, "Đang sửa")), "Reopen refreshes assignment rather than leaking stale cache");
        f.dao.fail = true; open(f, saved, false);
        check((Boolean) get(f.panel, "loiTaiPhanCong") && cache(f.panel).isEmpty(), "Failed read removes previous successful mapping");
        check(assignment(f.panel, row).equals(FAILED) && table(f.panel).getRowCount() == 1, "Failure explicit but original quote still opens");
        int reads = f.dao.totalReads(); call(f.panel, "veDong"); renderAll(f.panel);
        check(f.dao.totalReads() == reads && assignment(f.panel, row).equals(FAILED), "Rendering failure does not retry SQL");
        f.dao.fail = false; f.dao.quoteResult = List.of(); open(f, saved, false);
        check(!(Boolean) get(f.panel, "loiTaiPhanCong") && assignment(f.panel, row).equals(MISSING), "Successful empty reload resets failure, distinct from SQL error");
        f.dao.fail = true; open(f, saved, false);
        ChiTietBaoGia declined = row("CT-DECLINED", a, false);
        check(assignment(f.panel, declined).equals(NOT_DONE), "Failure cannot make excluded approved-scope row look actionable");
        open(f, quote("BG-PENDING", "CHO_KHACH_DUYET", row), false);
        check(cache(f.panel).isEmpty() && !(Boolean) get(f.panel, "loiTaiPhanCong") && assignment(f.panel, row).equals(BEFORE), "Different pending open clears both old cache and error");
    }

    private static void verifySupplementScopes() throws Exception {
        Fixture f = fixture(); DichVu a = service("DV-SHARED", "Dịch vụ chung báo giá và phát sinh");
        f.dao.quoteResult = List.of(job("SC-BASE", a, WORKER, "DA_GIAO", "CHO_SUA"));
        f.dao.supplementResult = List.of(job("SC-PS", a, OTHER, "HANG_CHO", "CHO_SUA"));
        open(f, quote("BG-BASE", "DA_CHOT", row("CT-BASE", a, true)), false);
        loadSupplement(f, supplement("PS-PENDING", a, "CHO_KHACH_DUYET"));
        check(assignment(f.panel, rows(f.panel).get(0)).equals(BEFORE) && cache(f.panel).isEmpty(), "Pending PS clears base-quote assignment");
        check(f.dao.supplementReads.isEmpty(), "Pending PS does not query actual workers");
        loadSupplement(f, supplement("PS-ACCEPTED", a, "DA_DONG_Y"));
        check(f.dao.quoteReads.equals(List.of("BG-BASE")) && f.dao.supplementReads.equals(List.of("PS-ACCEPTED")), "Accepted PS reads by PS key only, never quote source");
        check(assignment(f.panel, rows(f.panel).get(0)).equals(actual(OTHER, "Hàng chờ")), "PS worker cannot borrow same-service base quote assignment");
        int reads = f.dao.totalReads(); call(f.panel, "doiCheDo"); renderAll(f.panel);
        check(f.dao.totalReads() == reads, "PS mode/render never requery");
        loadSupplement(f, supplement("PS-REFUSED", a, "TU_CHOI"));
        check(assignment(f.panel, rows(f.panel).get(0)).equals(NOT_DONE) && cache(f.panel).isEmpty() && f.dao.totalReads() == reads, "Refused PS not performed, no read, cache cleared");
        f.dao.fail = true; loadSupplement(f, supplement("PS-FAIL", a, "DA_DONG_Y"));
        check(assignment(f.panel, rows(f.panel).get(0)).equals(FAILED), "PS assignment SQL failure handled independently");
        f.dao.fail = false; loadSupplement(f, supplement("PS-ACCEPTED", a, "DA_DONG_Y"));
        check(assignment(f.panel, rows(f.panel).get(0)).equals(actual(OTHER, "Hàng chờ")), "PS reopen recovers from prior failure");
        HoSoPhatSinh linked = supplement("PS-LEGACY", a, "DA_DONG_Y");
        HoSoPhatSinh legacy = new HoSoPhatSinh(linked.maPhatSinh(), linked.phieu(), linked.moTa(), linked.deXuat(),
                linked.dichVu(), linked.vatTu(), linked.soLuong(), linked.giaCong(), linked.giaVatTu(), linked.soPhut(),
                linked.trangThai(), linked.lucBao(), linked.giaCu(), false, linked.phanHoi(), linked.danhSachVatTu());
        reads = f.dao.totalReads(); loadSupplement(f, legacy);
        check(rows(f.panel).isEmpty() && cache(f.panel).isEmpty() && f.dao.totalReads() == reads,
                "Unlinked historical PS never guesses detail or base worker from aggregate legacy record");
        open(f, quote("BG-RETURN", "DA_CHOT", row("CT-RETURN", a, true)), false);
        check(assignment(f.panel, rows(f.panel).get(0)).equals(actual(WORKER, "Đã giao")), "Returning from PS restores distinct base scope");
    }

    private static void verifyRendererAndProjection() throws Exception {
        Fixture f = fixture(); DichVu a = service("DV-A", "A kiểm tra phanh"), z = service("DV-Z", "Z bảo dưỡng động cơ");
        ChiTietBaoGia ra = row("CT-A", a, true), rz = row("CT-Z", z, true);
        f.dao.quoteResult = List.of(job("SC-A", a, WORKER, "DA_GIAO", "DANG_SUA"), job("SC-Z", z, OTHER, "DA_GIAO", "HOAN_THANH"));
        open(f, quote("BG-RENDER", "DA_CHOT", ra, rz), false);
        JTable table = table(f.panel); DefaultTableModel model = (DefaultTableModel) table.getModel();
        String[] columns = {"Duyệt", "Mã dịch vụ", "Dịch vụ", "Thao tác", "SL", "ĐVT", "Giá công", "VAT công", "Tổng DV + VT", "TG tham khảo"};
        check(model.getColumnCount() == 10, "No assignment column added to legacy ten-column model");
        for (int i = 0; i < columns.length; i++) check(model.getColumnName(i).equals(columns[i]), "Legacy model index " + i + " intact");
        check(model.getValueAt(0, 2).equals(ra.getTenHangMuc()) && model.getValueAt(0, 1).equals(a.getMaDichVu())
                && model.getValueAt(0, 4).equals(1.0), "Model name/code/quantity are original raw values, not decorated assignment text");
        check(!model.isCellEditable(0, 2) && !model.isCellEditable(0, 4) && model.isCellEditable(0, 3), "Approved assignment does not enable editing name/quantity or break material action");
        @SuppressWarnings("unchecked") TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        sorter.setSortable(2, true); sorter.setSortKeys(List.of(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
        check(table.convertRowIndexToModel(0) == 1, "Test actively changes view/model order");
        check(secondary(f.panel, 0).getText().equals(actual(OTHER, "Hoàn thành")), "Sorted renderer resolves underlying service, not view index");
        search(f.panel).setText("DV-A");
        check(table.getRowCount() == 1 && secondary(f.panel, 0).getText().equals(actual(WORKER, "Đang sửa")), "Filtered renderer retains correct worker mapping");
        JTextArea secondary = secondary(f.panel, 0);
        check(!secondary.isEditable() && secondary.getLineWrap() && secondary.getWrapStyleWord(), "Secondary assignment area read-only and word wrapped");
        Component renderer = renderer(f.panel, 0);
        JTextArea name = (JTextArea) get(renderer, "txaNoiDung");
        check(name.getText().equals(ra.getTenHangMuc()), "Primary service name remains unchanged");
        renderer.setSize(table.getColumnModel().getColumn(table.convertColumnIndexToView(2)).getWidth(), table.getRowHeight(0)); layout((Container) renderer);
        Rectangle nameBounds = bounds(name, (Container) renderer), assignBounds = bounds(secondary, (Container) renderer);
        check(assignBounds.y >= nameBounds.y + nameBounds.height, "Actual assignment component is beneath service name");
        check(renderer.getPreferredSize().height <= table.getRowHeight(0), "Actual name plus secondary text fits grown row");
        String tip = ((JComponent) renderer).getToolTipText();
        check(tip.contains(ra.getTenHangMuc()) && tip.contains(WORKER.getHoTen()) && tip.contains(SKILL.getTenKyNang()), "Tooltip contains name, assignment and required skill");
        check(tip.contains("07/12/2026") && tip.contains("08:15") && tip.contains("09:00"), "Tooltip includes full planned date and start/end times");
        JToolTip tooltip = ((JComponent) renderer).createToolTip(); tooltip.setTipText(tip);
        check(tooltip.getPreferredSize().width <= 400 && tooltip.getPreferredSize().height > 40,
                "Long legal names and planned dates wrap in bounded tooltip, not a screen-wide line");
        check(secondary.getAccessibleContext().getAccessibleName().contains(WORKER.getHoTen()), "Assignment exposed in secondary text accessible name");
        int reads = f.dao.totalReads(); table.setRowSelectionInterval(0, 0);
        check(renderer(f.panel, 0).getBackground().equals(table.getSelectionBackground()), "Assignment renderer preserves selected-row background");
        table.clearSelection(); check(f.dao.totalReads() == reads, "Selection/render never queries assignment");
        check(ra.getTenHangMuc().equals(a.getTenDichVu()) && ra.getDonGia() == 350000 && ra.getThueSuatVAT() == 8250
                && ra.isDaChon() && rows(f.panel).get(0) == ra, "Rendering/sorting/filtering preserves entity snapshot and row identity");
        NhanVien injected = new NhanVien("NV-HTML", "<b>Thợ & tên</b>");
        DichVu html = service("DV-HTML", "<html><img src='file:fixture'> Dịch vụ & tên");
        f.dao.quoteResult = List.of(new PhanCongDichVu("SC-HTML", html, new KyNang("KN-HTML", "<i>Kỹ năng & tên</i>", ""), injected, "DA_GIAO", "CHO_SUA", START, START.plusMinutes(45)));
        open(f, quote("BG-HTML", "DA_CHOT", row("CT-HTML", html, true)), false);
        String htmlTip = ((JComponent) renderer(f.panel, 0)).getToolTipText();
        check(!htmlTip.toLowerCase(java.util.Locale.ROOT).startsWith("<html>") || (!htmlTip.contains("<b>Thợ")
                && !htmlTip.contains("<img src=") && !htmlTip.contains("<i>Kỹ năng")), "Tooltip cannot interpret entity values as injected HTML");
    }

    private static void verifyDesktop(Path output) throws Exception {
        Files.createDirectories(output); Fixture f = fixture();
        DichVu service = service("DV-LONG", "Kiểm tra và bảo dưỡng toàn bộ hệ thống phanh an toàn trước và sau");
        f.dao.quoteResult = List.of(job("SC-LONG", service, WORKER, "DA_GIAO", "DANG_SUA"));
        open(f, quote("BG-DESKTOP", "DA_CHOT", row("CT-LONG", service, true)), false);
        JFrame frame = new JFrame("Báo giá — phụ trách (DAO giả, không DB)");
        try {
            frame.setContentPane(f.panel);
            int narrowHeight = 0;
            for (Dimension size : List.of(new Dimension(1012, 660), new Dimension(1396, 700))) {
                f.panel.setPreferredSize(size); frame.pack(); frame.setVisible(true); settle(f.panel);
                check(f.panel.getWidth() == size.width && f.panel.getHeight() == size.height, "Exact screenshot content dimensions");
                JTable table = table(f.panel); Component renderer = renderer(f.panel, 0); JTextArea worker = (JTextArea) get(renderer, "txaPhanCong");
                renderer.setSize(table.getColumnModel().getColumn(table.convertColumnIndexToView(2)).getWidth(), table.getRowHeight(0)); settle((Container) renderer);
                check(worker.getText().contains(WORKER.getHoTen()) && worker.getText().contains(WORKER.getMaNhanVien()), "Full long worker name and ID retained at " + size.width);
                check(worker.getHeight() >= worker.getPreferredSize().height && renderer.getPreferredSize().height <= table.getRowHeight(0), "Wrapped full worker text fits row at " + size.width);
                check(table.getVisibleRect().contains(table.getCellRect(0, table.convertColumnIndexToView(2), true)),
                        "Full name/worker/status row visible without inner scrolling for one service at " + size.width);
                check(table.getWidth() <= f.panel.getWidth(), "Assignment does not expand table outside panel");
                JLabel total = (JLabel) get(f.panel, "lblTong");
                check(total.isShowing() && total.getVisibleRect().width == total.getWidth() && total.getVisibleRect().height == total.getHeight(), "Totals remain fully visible with long worker at " + size.width);
                if (narrowHeight == 0) narrowHeight = table.getRowHeight(0);
                else check(table.getRowHeight(0) <= narrowHeight, "Wide layout recomputes, not stale narrow row height");
                screenshot(f.panel, output.resolve("quote-assignment-" + size.width + "x" + size.height + ".png"));
            }
            verifyActualChot(f, frame, service);
        } finally { frame.dispose(); }
    }

    private static void verifyActualChot(Fixture f, JFrame frame, DichVu service) throws Exception {
        ChiTietBaoGia row = row("CT-CHOT", service, true);
        BaoGia pending = quote("BG-ACTUAL-CHOT", "CHO_KHACH_DUYET", row);
        f.dao.afterChot = quote("BG-ACTUAL-CHOT", "DA_DUYET_MOT_PHAN", row);
        open(f, pending, false); int reads = f.dao.totalReads();
        check(secondary(f.panel, 0).getText().equals(BEFORE), "Before actual chot renderer promises future assignment only");
        List<String> dialogs = new ArrayList<>(); long deadline = System.nanoTime() + 10_000_000_000L;
        Timer dismiss = new Timer(40, event -> {
            for (Window window : Window.getWindows()) {
                if (!(window instanceof JDialog dialog) || !dialog.isShowing() || dialog.getOwner() != frame) continue;
                JOptionPane pane = find(dialog, JOptionPane.class);
                if (pane != null && (dialog.getTitle().equals("Xác nhận với khách") || dialog.getTitle().equals("Đã chốt · Kết quả tự phân công"))) {
                    dialogs.add(dialog.getTitle()); pane.setValue(JOptionPane.YES_OPTION); dialog.dispose();
                } else if (System.nanoTime() > deadline) dialog.dispose();
            }
        });
        dismiss.start();
        try { invoke(f.panel, "chot", new Class<?>[] {boolean.class}, false); }
        finally { dismiss.stop(); }
        check(dialogs.contains("Xác nhận với khách") && dialogs.contains("Đã chốt · Kết quả tự phân công"), "Real quotation approval and result dialogs exercised without Robot");
        check(f.dao.chotCalls == 1 && f.dao.totalReads() == reads + 1, "Actual chot reloads assignment exactly once after fake successful transaction");
        check(secondary(f.panel, 0).getText().equals(actual(WORKER, "Đang sửa")), "Assignment appears immediately after actual chot, no reopen required");
        check(f.panel.messages.isEmpty(), "Actual fake chot produced no swallowed panel error: " + f.panel.messages);
    }

    private static Fixture fixture() throws Exception {
        check(SwingUtilities.isEventDispatchThread(), "Fixture uses EDT");
        FakeQuote dao = new FakeQuote(); TestPanel panel = new TestPanel(dao);
        panel.setSize(1012, 660); return new Fixture(panel, dao);
    }
    private record Fixture(TestPanel panel, FakeQuote dao) { }
    private static final class TestPanel extends BaoGiaPanel {
        private static final long serialVersionUID = 1L;
        final List<String> messages = new ArrayList<>();
        TestPanel(FakeQuote dao) { super(() -> { }, dao, new FakeSupplement()); }
        @Override protected void thongBao(String text) { messages.add(text); }
    }
    private static final class FakeQuote extends BaoGiaDAO {
        final List<String> quoteReads = new ArrayList<>(), supplementReads = new ArrayList<>();
        List<PhanCongDichVu> quoteResult = List.of(), supplementResult = List.of();
        boolean fail; int chotCalls; BaoGia afterChot;
        int totalReads() { return quoteReads.size() + supplementReads.size(); }
        @Override public List<DichVu> layDichVu() { return List.of(); }
        @Override public List<PhanCongDichVu> layPhanCongBaoGia(String id) throws SQLException {
            check(SwingUtilities.isEventDispatchThread(), "Quote assignment read on EDT"); quoteReads.add(id);
            if (fail) throw new SQLException("Synthetic assignment read failure — no SQL connection");
            return quoteResult;
        }
        @Override public List<PhanCongDichVu> layPhanCongPhatSinh(String id) throws SQLException {
            check(SwingUtilities.isEventDispatchThread(), "PS assignment read on EDT"); supplementReads.add(id);
            if (fail) throw new SQLException("Synthetic PS assignment read failure — no SQL connection");
            return supplementResult;
        }
        @Override public List<String> chot(BaoGia quote, Set<String> chosen, String note, boolean rejected) {
            check(!rejected && chosen.contains("CT-CHOT"), "Actual action sends chosen scope to fake DAO"); chotCalls++; return List.of("Đã phân thợ giả lập; không ghi DB");
        }
        @Override public BaoGia timTheoMa(String id) { check(afterChot != null && afterChot.getMaBaoGia().equals(id), "Fake approved DTO read by same quote key"); return afterChot; }
        @Override public int demCanCu(String query) { throw new AssertionError("Unexpected real-list query"); }
        @Override public int demBaoGia(String query) { throw new AssertionError("Unexpected real-list query"); }
        @Override public List<BaoGia> timKiem(String query, int page) { throw new AssertionError("Unexpected real-list query"); }
    }
    private static final class FakeSupplement extends PhatSinhDAO {
        @Override public String thongTinXuLy(String id) { return "Phát sinh giả lập, không DB"; }
        @Override public String quyetDinh(HoSoPhatSinh previous, boolean agreed, String feedback) { throw new AssertionError("No PS write expected"); }
    }
    private static BaoGia quote(String id, String status, ChiTietBaoGia... rows) {
        BaoGia q = new BaoGia(); q.setMaBaoGia(id); q.setTrangThai(status); q.setThoiGianDuKienPhut(45);
        for (ChiTietBaoGia row : rows) q.themChiTiet(row); return q;
    }
    private static DichVu service(String id, String name) { return new DichVu(id, name, "Phanh", SKILL, "Lần", 350000, 30, "", true, 8250); }
    private static ChiTietBaoGia row(String id, DichVu service, boolean chosen) { return new ChiTietBaoGia(id, null, service, null, service.getTenDichVu(), "Lần", 1, 350000, chosen, 8250); }
    private static PhanCongDichVu job(String id, DichVu service, NhanVien worker, String assigned, String repair) { return new PhanCongDichVu(id, service, SKILL, worker, assigned, repair, START, START.plusMinutes(45)); }
    private static String actual(NhanVien worker, String state) { return "Phụ trách: " + worker.getHoTen() + " (" + worker.getMaNhanVien() + ") · " + state; }
    private static PhieuTiepNhan receipt() {
        KhachHang customer = new KhachHang("KH-ASSIGN", "Khách kiểm thử", "0901234567");
        return new PhieuTiepNhan("PTN-ASSIGN", customer, new Xe("XE-ASSIGN", customer, "51A-12345", "Toyota", "Vios"), "Kiểm tra phanh", START, START.plusHours(2), null, false, true, false);
    }
    private static void open(Fixture f, BaoGia quote, boolean editing) throws Exception {
        set(f.panel, "phatSinhDangMo", null); set(f.panel, "daDoc", quote); set(f.panel, "dangNhapGia", editing);
        set(f.panel, "baoCao", new BaoCaoKiemTra("BKT-ASSIGN", receipt(), new NhanVien("NV-KT", "Kiểm tra viên"), 1000, "Kiểm tra phanh", true, List.of()));
        call(f.panel, "hienChiTiet"); settle(f.panel);
    }
    private static HoSoPhatSinh supplement(String id, DichVu service, String status) {
        PhieuSuaChua work = new PhieuSuaChua(); work.setMaPhieuSC("PSC-ASSIGN"); work.setPhieuTiepNhan(receipt());
        return new HoSoPhatSinh(id, work, "Hư hỏng giả lập", "Kiểm tra phanh", service, null, 1, 350000, 0, 45, status, START, 350000, true, "", List.of());
    }
    private static void loadSupplement(Fixture f, HoSoPhatSinh ps) throws Exception { invoke(f.panel, "napPhatSinh", new Class<?>[] {HoSoPhatSinh.class}, ps); settle(f.panel); }
    private static String assignment(Object panel, ChiTietBaoGia row) throws Exception { return (String) invoke(panel, "phuTrachDichVu", new Class<?>[] {ChiTietBaoGia.class}, row); }
    private static Component renderer(Object p, int row) throws Exception { JTable t = table(p); int column = t.convertColumnIndexToView(2); return t.prepareRenderer(t.getCellRenderer(row, column), row, column); }
    private static JTextArea secondary(Object p, int row) throws Exception { return (JTextArea) get(renderer(p, row), "txaPhanCong"); }
    private static void renderAll(Object p) throws Exception { for (int i = 0; i < table(p).getRowCount(); i++) renderer(p, i); }
    @SuppressWarnings("unchecked") private static List<ChiTietBaoGia> rows(Object p) throws Exception { return (List<ChiTietBaoGia>) get(p, "cacDong"); }
    @SuppressWarnings("unchecked") private static List<PhanCongDichVu> cache(Object p) throws Exception { return (List<PhanCongDichVu>) get(p, "phanCongDichVu"); }
    private static JTable table(Object p) throws Exception { return (JTable) get(p, "tblDong"); }
    private static JTextField search(Object p) throws Exception { return (JTextField) get(p, "txtTimDichVu"); }
    private static Field field(Object p, String name) throws Exception {
        for (Class<?> c = p.getClass(); c != null; c = c.getSuperclass()) {
            try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f; }
            catch (NoSuchFieldException ex) { if (c.getSuperclass() == null) throw ex; }
        }
        throw new NoSuchFieldException(name);
    }
    private static Object get(Object p, String name) throws Exception { return field(p, name).get(p); }
    private static void set(Object p, String name, Object value) throws Exception { field(p, name).set(p, value); }
    private static void call(Object p, String name) throws Exception { invoke(p, name, new Class<?>[0]); }
    private static Object invoke(Object p, String name, Class<?>[] types, Object... args) throws Exception {
        Method m = BaoGiaPanel.class.getDeclaredMethod(name, types); m.setAccessible(true);
        try { return m.invoke(p, args); }
        catch (InvocationTargetException ex) { throw new AssertionError("Panel method " + name, ex.getCause()); }
    }
    private static <T extends Component> T find(Container parent, Class<T> type) {
        if (type.isInstance(parent)) return type.cast(parent);
        for (Component child : parent.getComponents()) if (child instanceof Container c) { T match = find(c, type); if (match != null) return match; }
        return null;
    }
    private static Rectangle bounds(Component child, Container ancestor) { return SwingUtilities.convertRectangle(child.getParent(), child.getBounds(), ancestor); }
    private static void settle(Container c) { for (int i = 0; i < 5; i++) layout(c); }
    private static void layout(Container c) { c.doLayout(); for (Component child : c.getComponents()) if (child instanceof Container nested) layout(nested); }
    private static void screenshot(Component panel, Path file) throws Exception {
        BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB); Graphics2D g = image.createGraphics();
        try { panel.printAll(g); } finally { g.dispose(); }
        check(ImageIO.write(image, "png", file.toFile()), "Write screenshot " + file.getFileName());
    }
    private static void check(boolean result, String message) { assertions++; if (!result) throw new AssertionError(message); }
}