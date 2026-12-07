import dao.BaoGiaDAO;
import dao.PhatSinhDAO;
import entity.BaoCaoKiemTra;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.KhachHang;
import entity.KyNang;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.PhuTung;
import entity.VatTuPhatSinh;
import entity.Xe;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.BaoGiaPanel;

/**
 * Inline supplement regression, fake DAOs only. All Swing work runs on the EDT.
 * Default: headless. Use --desktop for JFrame and actual dirty-Back NO/YES dialogs.
 * Optional second argument: PNG output directory (also supported with --headless).
 */
public final class SupplementQuoteReturnSmoke {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 7, 9, 0);
    private static final DichVu SERVICE = new DichVu("DV-RETURN", "A Kiểm tra phanh", "Phanh",
            new KyNang("KN-RETURN", "Phanh", ""), "Lần", 100000, 30, "", true, 8250L);
    private static int assertions;
    private static JFrame frame;
    private static Path output;

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        System.setProperty("java.awt.headless", Boolean.toString(!desktop));
        if (args.length > 1) { output = Path.of(args[1]); Files.createDirectories(output); }
        try {
            edt(() -> {
                ThemeFlatLaf.caiDat();
                Fixture f = new Fixture(desktop);
                verifyListSaveAndBack(f);
                verifyDetailPreserved(f);
                verifyReadOnlyAndLegacy(f);
                verifyFailureAndDecisions(f);
                verifyParentRefusesDeparture(f);
                verifyServiceReplacementAndDuration(f);
                if (desktop) verifyDirtyBack(f);
            });
            System.out.println("PASS SupplementQuoteReturnSmoke: " + assertions
                    + " assertions; desktop=" + desktop + "; fake DAOs, no DB");
            if (!desktop) System.out.println("NOT_RUN: desktop-only actual dirty-Back NO/YES confirmation");
        } finally {
            edt(() -> {
                if (frame != null) {
                    for (Window window : frame.getOwnedWindows()) window.dispose();
                    frame.dispose();
                }
            });
        }
    }

    private static void verifyListSaveAndBack(Fixture f) throws Exception {
        f.tabs.setSelectedIndex(2); f.search.setText("PTN-RETURN"); set(f.parent, "trang", 3); f.parent.lamMoi();
        TableRowSorter<TableModel> sorter = sorter(f.list);
        List<RowSorter.SortKey> keys = List.of(new RowSorter.SortKey(0, SortOrder.DESCENDING));
        sorter.setSortKeys(keys);
        RowFilter<TableModel, Integer> filter = RowFilter.regexFilter("PS-0[23]", 0);
        sorter.setRowFilter(filter); select(f.list, "PS-02");
        int loads = f.dao.loads;
        TestPanel child = open(f, "PS-02");
        check(get(child, "phatSinhDangMo") == f.dao.lastRead, "Child holds fake lay snapshot");
        check(f.dao.infoReads > 0 && f.quotes.serviceReads > 0, "Processing info and service choices use fake DAOs");
        JTable table = table(child); List<ChiTietBaoGia> rows = rows(child);
        check(rows.size() == 13 && table.getRowCount() == 10, "One service plus twelve stocks use detail pagination");
        check(((JComboBox<?>) get(child, "cmbDichVu")).getSelectedItem() == SERVICE, "Existing service selected");
        for (String name : List.of("btnLuu", "btnChot", "btnTuChoi", "btnVe")) {
            check(button(child, name).isVisible() && button(child, name).isEnabled(), "Pending action available: " + name);
        }
        check(((JTextField) get(child, "txtThoiGian")).isEditable(), "Pending duration editable");
        table.getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
        check(table.convertRowIndexToView(0) != 0, "Fixture actually reorders service under sorting");
        verifyEditableColumns(child, true);
        edit(child, 0, 6, "200000"); edit(child, 1, 4, "3"); edit(child, 1, 6, "70001");
        check(rows.get(0).getSoLuong() == 1 && rows.get(0).getDonGia() == 200000,
                "Sorted service price edit preserves fixed quantity one");
        check(rows.get(1).getSoLuong() == 3 && rows.get(1).getDonGia() == 70001
                && rows.get(2).getDonGia() == 10002, "Sorted stock edits target correct entity only");
        check(rows.get(0).getThueSuatVAT() == 8250L && rows.get(1).getThueSuatVAT() == 10000L,
                "Edits retain distinct VAT rates");
        set(child, "trangDong", 2); call(child, "veDong");
        check(table.getRowCount() == 3, "Second detail page contains last three stocks");
        verifyEditableColumns(child, true);
        edit(child, 12, 4, "1,25"); edit(child, 12, 6, "40000");
        ((JTextField) get(child, "txtThoiGian")).setText("47");
        check(rows.get(12).getSoLuong() == 1.25, "Second-page sorted liter quantity commits");
        screenshot(f.parent, "inline-pending-page2.png");
        Dimension original = f.parent.getSize();
        f.parent.setSize(1280, 768);
        for (int i = 0; i < 5; i++) layout(f.parent);
        JScrollPane pageScroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, table);
        check(pageScroll != null && pageScroll.getViewport().getView() != table,
                "Supplement reuses whole-page scroll, not nested table viewport");
        check(table.getWidth() <= pageScroll.getViewport().getWidth(), "Supplement table fits 1280px screen");
        for (String name : List.of("btnLuu", "btnChot", "btnTuChoi")) {
            JButton action = button(child, name);
            check(action.getX() >= 0 && action.getX() + action.getWidth() <= action.getParent().getWidth(),
                    "Supplement action fits minimum width: " + name);
        }
        screenshot(f.parent, "inline-pending-1280.png");
        f.parent.setSize(original);
        for (int i = 0; i < 5; i++) layout(f.parent);
        button(child, "btnLuu").doClick(0);
        check(f.dao.attempts == 1 && f.dao.saves == 1 && f.notifications == 1, "One save, one callback");
        check(f.dao.savedOld.maPhatSinh().equals("PS-02") && f.dao.savedService == SERVICE && f.dao.savedMinutes == 47,
                "Save sends original snapshot, service and agreed duration");
        check(f.dao.savedLabor == 200000 && f.dao.savedStocks.size() == 12,
                "Pre-VAT labor (not taxed total) and all stocks across pages sent to DAO");
        check(stock(f.dao.savedStocks, "PT-01").donGia() == 70001 && stock(f.dao.savedStocks, "PT-01").soLuong() == 3
                && stock(f.dao.savedStocks, "PT-12").donGia() == 40000 && stock(f.dao.savedStocks, "PT-12").soLuong() == 1.25,
                "Stock prices are pre-VAT unit amounts, not line totals");
        long expected = 200000 + 3 * 70001 + 50000;
        for (int i = 2; i <= 11; i++) expected += 10000 + i;
        check(f.dao.lay("PS-02").tongTien() == expected, "Persisted total includes all stocks and excludes VAT");
        closed(f, child, true);
        check(f.dao.loads == loads + 1 && f.quotes.listLoads == 0, "Reload only previous supplement list once");
        check(f.tabs.getSelectedIndex() == 2 && (Integer) get(f.parent, "trang") == 3
                && f.search.getText().equals("PTN-RETURN") && f.dao.page == 3 && f.dao.query.equals("PTN-RETURN"),
                "Keep tab, search and page during reload");
        check(sorter.getSortKeys().equals(keys) && sorter.getRowFilter() == filter, "Keep sort and row filter");
        check("PS-02".equals(f.list.getValueAt(f.list.getSelectedRow(), 0)), "Restore selected ID under sorting/filtering/reordered DAO results");
        check(f.list.getValueAt(f.list.getSelectedRow(), 4).equals(ui.screen.kiemtra.GiaoDienBaoGia.tien(expected)),
                "Reloaded list displays saved pre-VAT price");
        loads = f.dao.loads; child = open(f, "PS-02"); button(child, "btnVe").doClick(0); closed(f, child, true);
        check(f.dao.loads == loads && f.dao.saves == 1 && f.notifications == 1, "Clean Back does not save, reload or notify");
        check("PS-02".equals(f.list.getValueAt(f.list.getSelectedRow(), 0)), "Back preserves selection");
        check(f.dao.decisions == 0, "Editing/save/back do not implicitly accept or reject");
    }

    private static void verifyDetailPreserved(Fixture f) throws Exception {
        f.tabs.setSelectedIndex(1); f.search.setText("BG-RETURN"); set(f.parent, "trang", 2);
        List<ChiTietBaoGia> draft = rows(f.parent);
        ChiTietBaoGia original = new ChiTietBaoGia("DRAFT", null, SERVICE, null, "Bản nháp chưa lưu", "Lần", 2, 123456, true, 8250L);
        draft.add(original);
        BaoGia quotation = new BaoGia(); quotation.setTrangThai("CHO_KHACH_DUYET");
        set(f.parent, "daDoc", quotation); set(f.parent, "dangNhapGia", true); call(f.parent, "doiCheDo");
        ((JTextField) get(f.parent, "txtThoiGian")).setText("45"); set(f.parent, "coThayDoi", true);
        JPanel cards = (JPanel) get(f.parent, "pnlThe"); ((CardLayout) cards.getLayout()).show(cards, "CT");
        int loads = f.dao.loads, quoteLoads = f.quotes.listLoads;
        TestPanel child = open(f, "PS-02"); edit(child, 0, 6, "210000"); button(child, "btnLuu").doClick(0); closed(f, child, false);
        check(f.dao.loads == loads && f.quotes.listLoads == quoteLoads, "Returning CT never reloads hidden DS");
        check(get(f.parent, "daDoc") == quotation && rows(f.parent) == draft && draft.size() == 1 && draft.get(0) == original,
                "Keep exact original quotation and unsaved row objects behind child");
        check(((JTextField) get(f.parent, "txtThoiGian")).getText().equals("45")
                && (Boolean) get(f.parent, "coThayDoi") && (Boolean) get(f.parent, "dangNhapGia"),
                "Keep unsaved parent duration and dirty/editing flags");
        check(f.tabs.getSelectedIndex() == 1 && f.search.getText().equals("BG-RETURN") && (Integer) get(f.parent, "trang") == 2,
                "Keep quotation context, not forced supplement list");
        check(f.dao.saves == 2 && f.notifications == 2, "CT save notifies once");
        child = open(f, "PS-02"); button(child, "btnVe").doClick(0); closed(f, child, false);
        check((Boolean) get(f.parent, "coThayDoi") && draft.get(0) == original && f.notifications == 2,
                "Child Back leaves dirty parent quotation untouched");
    }

    private static void verifyReadOnlyAndLegacy(Fixture f) throws Exception {
        for (String id : List.of("PS-ACCEPTED", "PS-REJECTED", "PS-LEGACY")) {
            TestPanel child = open(f, id); verifyEditableColumns(child, false);
            for (String name : List.of("btnLuu", "btnChot", "btnTuChoi")) {
                JButton b = button(child, name); check(!b.isVisible() || !b.isEnabled(), "Read-only write action unavailable: " + id + "/" + name);
            }
            check(!((JTextField) get(child, "txtThoiGian")).isEditable() && !((JComboBox<?>) get(child, "cmbDichVu")).isEnabled(),
                    "Read-only duration/service: " + id);
            if (id.equals("PS-LEGACY")) {
                check(rows(child).isEmpty() && table(child).getRowCount() == 0, "Legacy lump sum invents no service/stock/VAT rows");
                check(((JTextArea) get(child, "txaKetQuaKiemTra")).getText().contains("Bản cũ")
                        && ((JLabel) get(child, "lblTong")).getText().contains("777.777"), "Legacy explanation and historical amount retained");
            } else {
                JTable t = table(child); check(t.getRowCount() > 0, "Linked read-only proposal shows lines");
                for (int row = 0; row < t.getRowCount(); row++) {
                    check(Boolean.valueOf(!id.equals("PS-REJECTED")).equals(t.getValueAt(row, 0)), "All-or-nothing approval display");
                    check("—".equals(t.getValueAt(row, 7)) && "—".equals(t.getValueAt(row, 8)), "No snapshot: do not invent historical VAT");
                }
            }
            screenshot(f.parent, id.toLowerCase() + ".png"); button(child, "btnVe").doClick(0); closed(f, child, false);
        }
        check(f.dao.saves == 2 && f.notifications == 2 && f.dao.decisions == 0, "Read-only visits do not write/notify");
    }

    private static void verifyFailureAndDecisions(Fixture f) throws Exception {
        TestPanel child = open(f, "PS-02"); edit(child, 0, 6, "333333");
        ((JTextField) get(child, "txtThoiGian")).setText("59");
        int saves = f.dao.saves, loads = f.dao.loads, callbacks = f.notifications;
        f.dao.failSave = true; button(child, "btnLuu").doClick(0);
        check(f.dao.saves == saves && f.notifications == callbacks && f.dao.loads == loads, "Failed save does not persist/reload/notify");
        check(get(f.parent, "pnlPhatSinhChiTiet") == child && rows(child).get(0).getDonGia() == 333333
                && ((JTextField) get(child, "txtThoiGian")).getText().equals("59")
                && (Boolean) get(child, "coThayDoi") && button(child, "btnLuu").isEnabled(), "Failure retains input and enables retry");
        check(child.messages.size() == 1 && child.messages.get(0).contains("giả lập"), "Failure surfaced through protected notification seam");
        button(child, "btnChot").doClick(0);
        check(f.dao.decisions == 0 && child.confirmations == 0 && child.messages.size() == 2, "Dirty approval blocked before confirmation/DAO");
        screenshot(f.parent, "failed-save-retains-input.png");
        button(child, "btnLuu").doClick(0); closed(f, child, false);
        check(f.dao.saves == saves + 1 && f.notifications == callbacks + 1 && f.dao.savedLabor == 333333 && f.dao.savedMinutes == 59,
                "Retry saves exact retained inputs once");
        for (boolean accept : new boolean[] {true, false}) {
            child = open(f, accept ? "PS-02" : "PS-03");
            int decisions = f.dao.decisions; callbacks = f.notifications; loads = f.dao.loads;
            String action = accept ? "btnChot" : "btnTuChoi";
            child.confirmAnswer = false; button(child, action).doClick(0);
            check(f.dao.decisions == decisions && f.notifications == callbacks && get(f.parent, "pnlPhatSinhChiTiet") == child,
                    "Cancelled decision keeps editor and does not write");
            child.confirmAnswer = true; button(child, action).doClick(0); closed(f, child, false);
            check(f.dao.decisions == decisions + 1 && f.dao.lastAgree == accept && f.notifications == callbacks + 1
                    && f.dao.loads == loads && child.confirmations == 2, "Confirmed whole proposal decision once; return CT without reload");
        }
    }

    private static void verifyDirtyBack(Fixture f) throws Exception {
        TestPanel child = open(f, "PS-DIRTY"); edit(child, 0, 6, "444444");
        int saves = f.dao.saves, callbacks = f.notifications, loads = f.dao.loads;
        respond(JOptionPane.NO_OPTION, () -> button(child, "btnVe").doClick(0));
        check(get(f.parent, "pnlPhatSinhChiTiet") == child && rows(child).get(0).getDonGia() == 444444, "Dirty Back NO keeps child input");
        respond(JOptionPane.YES_OPTION, () -> button(child, "btnVe").doClick(0)); closed(f, child, false);
        check(f.dao.saves == saves && f.notifications == callbacks && f.dao.loads == loads, "Dirty Back YES discards child without save/reload/callback");
        check((Boolean) get(f.parent, "coThayDoi") && rows(f.parent).get(0).getDonGia() == 123456, "Discard child preserves dirty parent draft");
    }

    private static void verifyParentRefusesDeparture(Fixture f) throws Exception {
        TestPanel child = open(f, "PS-NAV");
        edit(child, 0, 6, "456789");
        ((JTextField) get(child, "txtThoiGian")).setText("67");
        List<ChiTietBaoGia> childRows = rows(child), parentRows = rows(f.parent);
        List<ChiTietBaoGia> childSnapshot = new ArrayList<>(childRows);
        ChiTietBaoGia parentRow = parentRows.get(0);
        Object parentQuote = get(f.parent, "daDoc"), supplement = get(child, "phatSinhDangMo");
        int loads = f.dao.loads, quoteLoads = f.quotes.listLoads, saves = f.dao.saves, callbacks = f.notifications;
        int parentPrompts = f.parent.discardConfirmations;
        child.discardAnswer = true;
        f.parent.discardAnswer = false;
        try {
            check(!f.parent.coTheRoiMan(), "Dirty parent refusing departure after child agrees returns false");
            check(child.discardConfirmations == 1 && f.parent.discardConfirmations == parentPrompts + 1,
                    "Both dirty child and underlying parent were consulted");
            check(get(f.parent, "pnlPhatSinhChiTiet") == child && child.getParent() != null && child.isVisible()
                    && SwingUtilities.isDescendingFrom(child, f.parent), "Parent refusal keeps same visible inline child attached");
            JPanel parentCards = (JPanel) get(f.parent, "pnlThe"), childCards = (JPanel) get(child, "pnlThe");
            check(!parentCards.getComponent(0).isVisible() && !parentCards.getComponent(1).isVisible()
                    && childCards.getComponent(1).isVisible(), "Refusal does not change either visible card");
            check(rows(child) == childRows && get(child, "phatSinhDangMo") == supplement
                    && childRows.size() == childSnapshot.size(), "Refusal keeps supplement snapshot and row list");
            for (int i = 0; i < childRows.size(); i++) check(childRows.get(i) == childSnapshot.get(i), "Refusal retains exact child row " + i);
            check((Boolean) get(child, "coThayDoi") && (Boolean) get(child, "dangNhapGia")
                    && childRows.get(0).getDonGia() == 456789
                    && ((JTextField) get(child, "txtThoiGian")).getText().equals("67"), "Child agreement has no destructive side effects before parent refusal");
            check(rows(f.parent) == parentRows && parentRows.get(0) == parentRow && get(f.parent, "daDoc") == parentQuote
                    && (Boolean) get(f.parent, "coThayDoi") && (Boolean) get(f.parent, "dangNhapGia")
                    && ((JTextField) get(f.parent, "txtThoiGian")).getText().equals("45"), "Parent draft and editing flags survive refusal");
            check(f.dao.loads == loads && f.quotes.listLoads == quoteLoads && f.dao.saves == saves && f.notifications == callbacks,
                    "Refused departure does not load, save or notify");
            button(child, "btnVe").doClick(0); closed(f, child, false);
        } finally {
            f.parent.discardAnswer = null;
        }
    }

    private static void verifyServiceReplacementAndDuration(Fixture f) throws Exception {
        TestPanel child = open(f, "PS-SERVICE");
        DichVu replacement = new DichVu("DV-REPLACE", "B Dịch vụ thay thế", "Phanh",
                new KyNang("KN-REPLACE", "Phanh", ""), "Lần", 234567, 73, "", true, 5500L);
        JTextField duration = (JTextField) get(child, "txtThoiGian");
        duration.setText("91");
        table(child).getRowSorter().setSortKeys(List.of(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
        edit(child, 1, 4, "4"); edit(child, 1, 6, "76543");
        set(child, "trangDong", 2); call(child, "veDong");
        edit(child, 12, 4, "1,75"); edit(child, 12, 6, "54321");
        check(duration.getText().equals("91"), "Part price/quantity edits across pages preserve negotiated duration");
        List<ChiTietBaoGia> before = new ArrayList<>(rows(child));
        JComboBox<DichVu> combo = serviceCombo(child);
        combo.addItem(replacement); combo.setSelectedItem(replacement); call(child, "themDichVu");
        List<ChiTietBaoGia> after = rows(child);
        check(after.size() == 13 && after.stream().filter(row -> row.getPhuTung() == null).count() == 1,
                "Replacing sole service does not add duplicate service or drop any material");
        ChiTietBaoGia service = after.get(0);
        check(service.getDichVu() == replacement && service.getPhuTung() == null && service.getSoLuong() == 1
                && service.getDonGia() == 234567 && service.getThueSuatVAT() == 5500L,
                "Replacement service uses catalog price/VAT and fixed quantity one");
        for (int i = 1; i < before.size(); i++) {
            ChiTietBaoGia old = before.get(i), updated = after.get(i);
            check(updated.getDichVu() == replacement && updated.getPhuTung() == old.getPhuTung()
                    && updated.getSoLuong() == old.getSoLuong() && updated.getDonGia() == old.getDonGia()
                    && updated.getThueSuatVAT() == old.getThueSuatVAT()
                    && updated.getTenHangMuc().equals(old.getTenHangMuc()) && updated.getDonViTinh().equals(old.getDonViTinh()),
                    "Rebind material " + i + " without losing quantity, price, VAT or identity metadata");
        }
        check(duration.getText().equals("73"), "Replacing service refreshes catalog duration");
        check((Integer) get(child, "trangDong") == 1 && table(child).getSelectedRow() == table(child).convertRowIndexToView(0)
                        && button(child, "btnThemVatTu").isEnabled(),
                "Replacing service returns to its page and selects it for adding bound materials");
        set(child, "trangDong", 2); call(child, "veDong");
        duration.setText("96"); edit(child, 12, 4, "2,25"); edit(child, 12, 6, "65432");
        check(duration.getText().equals("96"), "Material edits after service replacement still preserve negotiated duration");
        set(child, "trangDong", 1); call(child, "veDong");
        int serviceView = table(child).convertRowIndexToView(0);
        table(child).setRowSelectionInterval(serviceView, serviceView); call(child, "boDong");
        check(rows(child).isEmpty(), "Removing sole service also removes its bound material rows");
        call(child, "themDichVu");
        check(rows(child).size() == 1 && rows(child).get(0).getDichVu() == replacement
                && rows(child).get(0).getSoLuong() == 1 && duration.getText().equals("73"),
                "Remove/readd service resets duration from catalog, not empty-form minimum one");
        int saves = f.dao.saves, callbacks = f.notifications, loads = f.dao.loads;
        child.discardAnswer = true; button(child, "btnVe").doClick(0); closed(f, child, false);
        check(f.dao.saves == saves && f.notifications == callbacks && f.dao.loads == loads, "Service experiment discarded without persistence or reload");
    }

    private static TestPanel open(Fixture f, String id) throws Exception {
        List<Window> before = Arrays.asList(Window.getWindows()); check(f.parent.moPhatSinh(id), "Open inline " + id);
        TestPanel child = (TestPanel) get(f.parent, "pnlPhatSinhChiTiet");
        check(child != null && child != f.parent && child.isVisible() && SwingUtilities.isDescendingFrom(child, f.parent), "Same BaoGiaPanel UI embedded, not dialog");
        JPanel cards = (JPanel) get(f.parent, "pnlThe");
        check(!cards.getComponent(0).isVisible() && !cards.getComponent(1).isVisible(), "Child hides previous DS/CT card");
        check(rows(child) != rows(f.parent) && table(child) != table(f.parent), "Child rows/table isolated from parent");
        for (Window window : Window.getWindows()) check(!(window instanceof JDialog) || before.contains(window), "Opening inline UI creates no JDialog");
        layout(f.parent); return child;
    }

    private static void closed(Fixture f, BaoGiaPanel child, boolean list) throws Exception {
        JPanel cards = (JPanel) get(f.parent, "pnlThe");
        check(get(f.parent, "pnlPhatSinhChiTiet") == null && child.getParent() == null && cards.getComponentCount() == 2, "Return removes child and clears reference");
        check(cards.getComponent(list ? 0 : 1).isVisible() && !cards.getComponent(list ? 1 : 0).isVisible(), "Restore previous " + (list ? "DS" : "CT"));
    }

    private static void verifyEditableColumns(BaoGiaPanel child, boolean pending) throws Exception {
        JTable t = table(child); int offset = ((Integer) get(child, "trangDong") - 1) * 10;
        for (int view = 0; view < t.getRowCount(); view++) {
            ChiTietBaoGia row = rows(child).get(offset + t.convertRowIndexToModel(view));
            for (int col = 0; col < t.getColumnCount(); col++) {
                boolean editable = pending && (col == 6 || col == 4 && row.getPhuTung() != null);
                check(t.isCellEditable(view, col) == editable, "Sorted editable contract row=" + view + " col=" + col + " pending=" + pending);
            }
            check(!t.editCellAt(view, 0) && !t.editCellAt(view, 7), "No partial checkbox approval or VAT editing");
        }
    }

    private static void edit(BaoGiaPanel child, int absoluteRow, int column, String value) throws Exception {
        JTable t = table(child); int model = absoluteRow - ((Integer) get(child, "trangDong") - 1) * 10;
        check(t.editCellAt(t.convertRowIndexToView(model), column), "Start actual editor model=" + absoluteRow + " col=" + column);
        JTextField input = find(t.getEditorComponent(), JTextField.class); check(input != null, "Editor has input");
        input.setText(value); check(t.getCellEditor().stopCellEditing(), "Commit input " + value);
    }

    /** Bounded desktop modal pump: never leave an unexpected dialog hanging CI. */
    private static void respond(int answer, Checked action) throws Exception {
        boolean[] answered = {false}; AtomicReference<Throwable> error = new AtomicReference<>();
        long deadline = System.nanoTime() + 5_000_000_000L;
        Timer timer = new Timer(40, event -> {
            for (Window window : Window.getWindows()) if (window instanceof JDialog dialog && dialog.isShowing()) {
                JOptionPane pane = find(dialog, JOptionPane.class);
                if (pane != null && dialog.getOwner() == frame) {
                    answered[0] = true; pane.setValue(answer); dialog.dispose(); ((Timer) event.getSource()).stop(); return;
                }
            }
            if (System.nanoTime() > deadline) {
                error.set(new AssertionError("Timed out waiting for dirty confirmation"));
                for (Window window : Window.getWindows()) if (window instanceof JDialog) window.dispose();
                ((Timer) event.getSource()).stop();
            }
        });
        timer.start(); try { action.run(); } finally { timer.stop(); }
        if (error.get() != null) throw new AssertionError(error.get());
        check(answered[0], "Actual dirty confirmation shown and answered");
    }

    private static final class TestPanel extends BaoGiaPanel {
        private static final long serialVersionUID = 1L;
        final FakeQuote quotes; final FakeSupplement supplements; final Runnable after;
        final List<String> messages = new ArrayList<>(); boolean confirmAnswer = true; int confirmations;
        Boolean discardAnswer; int discardConfirmations;
        TestPanel(Runnable after, FakeQuote quotes, FakeSupplement supplements) {
            super(after, quotes, supplements); this.after = after; this.quotes = quotes; this.supplements = supplements;
        }
        @Override protected BaoGiaPanel taoManHinhPhatSinh() { return new TestPanel(after, quotes, supplements); }
        @Override protected void thongBao(String message) { onEdt(); messages.add(message); }
        @Override protected boolean xacNhanPhatSinh(String message) { onEdt(); confirmations++; return confirmAnswer; }
        @Override protected boolean xacNhanBoThayDoi() {
            onEdt(); discardConfirmations++;
            return discardAnswer == null ? super.xacNhanBoThayDoi() : discardAnswer;
        }
    }

    private static final class Fixture {
        final FakeSupplement dao = new FakeSupplement(); final FakeQuote quotes = new FakeQuote(); int notifications;
        final TestPanel parent = new TestPanel(() -> { onEdt(); notifications++; }, quotes, dao);
        final JTabbedPane tabs; final JTextField search; final JTable list;
        Fixture(boolean desktop) throws Exception {
            tabs = (JTabbedPane) get(parent, "tabDanhSach"); search = (JTextField) get(parent, "txtTim"); list = (JTable) get(parent, "tblPhatSinh");
            if (desktop) {
                frame = new JFrame("Phát sinh inline — DAO giả lập, không DB"); frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.setContentPane(parent); frame.setSize(1440, 900); frame.setVisible(true);
            } else parent.setSize(1440, 900);
            layout(parent);
        }
    }

    private static final class FakeQuote extends BaoGiaDAO {
        int listLoads, serviceReads;
        @Override public List<DichVu> layDichVu() { onEdt(); serviceReads++; return List.of(SERVICE); }
        @Override public Map<String, Double> layTonKhaDung(List<ChiTietBaoGia> rows) {
            onEdt(); Map<String, Double> result = new HashMap<>();
            for (ChiTietBaoGia row : rows) if (row.getPhuTung() != null) result.put(row.getPhuTung().getMaPhuTung(), 1000.0);
            return result;
        }
        @Override public int demCanCu(String query) { onEdt(); return 0; }
        @Override public List<BaoCaoKiemTra> layCanCu(String query, int page) { onEdt(); listLoads++; return List.of(); }
        @Override public int demBaoGia(String query) { onEdt(); return 20; }
        @Override public List<BaoGia> timKiem(String query, int page) { onEdt(); listLoads++; return List.of(); }
    }

    private static final class FakeSupplement extends PhatSinhDAO {
        final Map<String, HoSoPhatSinh> data = new HashMap<>();
        int saves, attempts, loads, page, infoReads, decisions; String query; boolean failSave, lastAgree;
        HoSoPhatSinh lastRead, savedOld; DichVu savedService; List<VatTuPhatSinh> savedStocks; long savedLabor; int savedMinutes;
        FakeSupplement() {
            List<VatTuPhatSinh> stocks = new ArrayList<>();
            for (int i = 1; i <= 12; i++) {
                PhuTung part = new PhuTung(String.format("PT-%02d", i), String.format("Z Vật tư %02d", i), "Phanh", "Fixture",
                        i == 12 ? "lít" : "cái", 5000, 10000 + i, 1000, 0, 1, "", true);
                part.setThueSuatVAT(i % 2 == 0 ? 8000L : 10000L); stocks.add(new VatTuPhatSinh(part, 1, 10000 + i));
            }
            for (String id : List.of("PS-01", "PS-02", "PS-03", "PS-DIRTY", "PS-NAV", "PS-SERVICE", "PS-ACCEPTED", "PS-REJECTED", "PS-LEGACY")) {
                String state = id.equals("PS-REJECTED") ? "TU_CHOI" : id.equals("PS-ACCEPTED") || id.equals("PS-LEGACY") ? "DA_DONG_Y" : "CHO_KHACH_DUYET";
                data.put(id, snapshot(id, state, !id.equals("PS-LEGACY"), SERVICE, stocks, 100000, 30));
            }
        }
        @Override public int dem(String query) { onEdt(); return 30; }
        @Override public List<HoSoPhatSinh> danhSach(String query, int page) {
            onEdt(); loads++; this.query = query; this.page = page;
            // Change model order after reload: selection must be restored by ID, not index.
            return loads % 2 == 0 ? List.of(data.get("PS-03"), data.get("PS-01"), data.get("PS-02"))
                    : List.of(data.get("PS-01"), data.get("PS-02"), data.get("PS-03"));
        }
        @Override public HoSoPhatSinh lay(String id) {
            onEdt(); lastRead = data.get(id); if (lastRead == null) throw new AssertionError("Unknown fixture ID: " + id); return lastRead;
        }
        @Override public String thongTinXuLy(String id) { onEdt(); infoReads++; return "Thông tin xử lý giả lập: " + id; }
        @Override public void luuGia(HoSoPhatSinh old, DichVu service, List<VatTuPhatSinh> stocks, long labor, int minutes) throws SQLException {
            onEdt(); attempts++; if (failSave) { failSave = false; throw new SQLException("Lỗi lưu giá giả lập; giữ dữ liệu nhập."); }
            saves++; savedOld = old; savedService = service; savedStocks = List.copyOf(stocks); savedLabor = labor; savedMinutes = minutes;
            data.put(old.maPhatSinh(), snapshot(old.maPhatSinh(), old.trangThai(), true, service, stocks, labor, minutes));
        }
        @Override public void luuGia(HoSoPhatSinh old, DichVu service, PhuTung part, double quantity, long labor, long price, int minutes) {
            throw new AssertionError("Use multi-stock luuGia overload");
        }
        @Override public String quyetDinh(HoSoPhatSinh old, boolean agree, String evidence) {
            onEdt(); decisions++; lastAgree = agree;
            data.put(old.maPhatSinh(), snapshot(old.maPhatSinh(), agree ? "DA_DONG_Y" : "TU_CHOI", true,
                    old.dichVu(), old.danhSachVatTu(), old.giaCong(), old.soPhut()));
            return "Đã ghi nhận phản hồi khách (DAO giả lập).";
        }
    }

    private static HoSoPhatSinh snapshot(String id, String state, boolean linked, DichVu service, List<VatTuPhatSinh> stocks, long labor, int minutes) {
        KhachHang customer = new KhachHang("KH-RETURN", "Khách kiểm thử", "0901234567");
        Xe car = new Xe("XE-RETURN", customer, "51A-12345", "Toyota", "Vios");
        PhieuTiepNhan ticket = new PhieuTiepNhan("PTN-RETURN", customer, car, "Kiểm tra", NOW, NOW.plusHours(2), null, false, false, false);
        PhieuSuaChua repair = new PhieuSuaChua(); repair.setPhieuTiepNhan(ticket);
        return new HoSoPhatSinh(id, repair, "Phanh mòn", "Bảo dưỡng", service, null, 1, labor, 0, minutes, state, NOW, 777777, linked, "Phản hồi kiểm thử", stocks);
    }
    private static VatTuPhatSinh stock(List<VatTuPhatSinh> stocks, String id) { return stocks.stream().filter(row -> id.equals(row.phuTung().getMaPhuTung())).findFirst().orElseThrow(); }
    private static void select(JTable table, String id) {
        for (int view = 0; view < table.getRowCount(); view++) if (id.equals(table.getValueAt(view, 0))) { table.setRowSelectionInterval(view, view); return; }
        throw new AssertionError("Fixture row not visible: " + id);
    }
    @SuppressWarnings("unchecked") private static TableRowSorter<TableModel> sorter(JTable table) { return (TableRowSorter<TableModel>) table.getRowSorter(); }
    @SuppressWarnings("unchecked") private static List<ChiTietBaoGia> rows(BaoGiaPanel panel) throws Exception { return (List<ChiTietBaoGia>) get(panel, "cacDong"); }
    @SuppressWarnings("unchecked") private static JComboBox<DichVu> serviceCombo(BaoGiaPanel panel) throws Exception { return (JComboBox<DichVu>) get(panel, "cmbDichVu"); }
    private static JTable table(BaoGiaPanel panel) throws Exception { return (JTable) get(panel, "tblDong"); }
    private static JButton button(BaoGiaPanel panel, String name) throws Exception { return (JButton) get(panel, name); }
    private static Object get(Object panel, String name) throws Exception { Field field = BaoGiaPanel.class.getDeclaredField(name); field.setAccessible(true); return field.get(panel); }
    private static void set(Object panel, String name, Object value) throws Exception { Field field = BaoGiaPanel.class.getDeclaredField(name); field.setAccessible(true); field.set(panel, value); }
    private static void call(Object panel, String name) throws Exception { Method method = BaoGiaPanel.class.getDeclaredMethod(name); method.setAccessible(true); method.invoke(panel); }
    private static <T extends Component> T find(Component root, Class<T> type) {
        if (type.isInstance(root)) return type.cast(root);
        if (root instanceof Container container) for (Component child : container.getComponents()) { T found = find(child, type); if (found != null) return found; }
        return null;
    }
    private static void layout(Container root) { root.doLayout(); for (Component child : root.getComponents()) if (child instanceof Container nested) layout(nested); }
    private static void screenshot(JPanel panel, String name) throws Exception {
        if (output == null) return; layout(panel);
        BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D graphics = image.createGraphics(); try { panel.printAll(graphics); } finally { graphics.dispose(); }
        check(ImageIO.write(image, "png", output.resolve(name).toFile()), "Write optional screenshot " + name);
    }
    private static void onEdt() { if (!SwingUtilities.isEventDispatchThread()) throw new AssertionError("Swing/DAO interaction outside EDT"); }
    private static void check(boolean ok, String message) { onEdt(); assertions++; if (!ok) throw new AssertionError(message); }
    private static void edt(Checked action) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { action.run(); } catch (Throwable failure) { error.set(failure); } });
        if (error.get() != null) throw new AssertionError(error.get());
    }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
}