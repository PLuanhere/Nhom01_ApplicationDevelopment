import dao.BaoGiaDAO;
import entity.BaoCaoKiemTra;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.KyNang;
import entity.PhuTung;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.kiemtra.ChonDichVuDialog;
import ui.screen.kiemtra.BaoGiaPanel;
import ui.screen.kiemtra.GiaoDienBaoGia;

/**
 * EDT-only quotation search/picker regression smoke; fake DAO, no JDBC or new libraries.
 * Run: java -cp "<classes>:lib/*" QuoteServiceSearchSmoke [--desktop outputdir]
 * Desktop adds real application-modal dialogs and three PNGs; default is headless.
 */
public final class QuoteServiceSearchSmoke {
    private static final String CAPTURE_ONLY = "SMOKE_CAPTURE_ONLY: intentional fake save failure";
    private static int assertions;

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length == 2 && "--desktop".equals(args[0]);
        if (args.length != 0 && !desktop) {
            throw new IllegalArgumentException("Usage: QuoteServiceSearchSmoke [--desktop outputdir]");
        }
        if (!desktop) System.setProperty("java.awt.headless", "true");
        edt(() -> {
            ThemeFlatLaf.caiDat();
            verifySearchAndEditing();
            verifyGroupFilter();
            verifyPickerActions();
            verifyReadOnly();
            verifySupplementReplacement();
            verifyFilteredSave();
            verifyOverflowAtomicity();
            verifyBatchActions();
            if (desktop) verifyDesktop(Path.of(args[1]));
        });
        if (desktop) verifyMouseCheckbox();
        System.out.println("PASS QuoteServiceSearchSmoke: " + assertions + " assertions; desktop="
                + desktop + "; Swing EDT, fake DAO, no DB");
        if (!desktop) System.out.println("NOT_RUN: actual JDialog checks/screenshots (use --desktop outputdir)");
    }

    private static void verifySearchAndEditing() throws Exception {
        TestPanel p = fixture(14);
        JTable table = table(p);
        JTextField search = search(p);
        List<RowState> before = states(rows(p));
        List<ChiTietBaoGia> identities = List.copyOf(rows(p));
        String total = total(p), minutes = minutes(p), reference = reference(p).getText();
        check(table.getRowCount() == 14 && table.getModel().getRowCount() == 14,
                "Main detail table contains ALL fourteen services, no ten-row pagination");
        check(indices(p).size() == 14 && indices(p).get(12) == 36,
                "Service projection maps across interleaved material rows");
        for (String keyword : List.of("  DAU   DONG CO  ", "dẦu ĐỘNG cơ", "dv-12", "[5W-30]")) {
            search.setText(keyword);
            check(table.getRowCount() == 1 && table.convertRowIndexToModel(0) == 12,
                    "Accent/case/literal code or snapshot name search beyond row ten: " + keyword);
        }
        for (String keyword : List.of("Tên danh mục mới", "Vật tư snapshot", "DV-CATALOG-ONLY", "không tồn tại")) {
            search.setText(keyword);
            search.postActionEvent();
            check(table.getRowCount() == 0 && table.getModel().getRowCount() == 14,
                    "Existing-service snapshot search excludes catalog/material-only text: " + keyword);
        }
        search.setText("");
        check(table.getRowCount() == 14 && result(p).isEmpty(), "Clear restores all services without verbose status line");
        check(before.equals(states(rows(p))) && total.equals(total(p)) && minutes.equals(minutes(p))
                        && reference.equals(reference(p).getText())
                        && !dirty(p) && p.pickerCalls == 0,
                "Search/Enter preserves complete draft, totals, time, dirty state and never opens picker");
        for (int i = 0; i < identities.size(); i++) {
            check(rows(p).get(i) == identities.get(i), "Filtering never recreates snapshot " + i);
        }

        search.setText("dv-12");
        table.setRowSelectionInterval(0, 0);
        check((Integer) call(p, "viTriDong") == 36, "Filtered selection resolves to full-draft index");
        int quantity = table.convertColumnIndexToView(4);
        Container renderer = (Container) table.prepareRenderer(table.getCellRenderer(0, quantity), 0, quantity);
        check(button(renderer, "+").isVisible(), "Filtered renderer uses editable model row");
        Container editor = edit(table, 0, 4);
        button(editor, "+").doClick(0);
        check(rows(p).get(36).getSoLuong() == 2 && rows(p).get(0).getSoLuong() == 1,
                "Plus updates filtered model service, not view-zero service");
        check(before.get(37).equals(state(rows(p).get(37))) && before.get(38).equals(state(rows(p).get(38)))
                        && rows(p).get(36).getThueSuatVAT() == 8250,
                "Plus leaves associated material quantities and VAT snapshots intact");
        check(!total.equals(total(p)) && !reference.equals(reference(p).getText()) && minutes(p).equals("450"),
                "Plus updates money/reference and synchronizes manual duration to all fourteen services");
        long groupTotal = rows(p).get(36).getThanhTien() + rows(p).get(37).getThanhTien() + rows(p).get(38).getThanhTien();
        check(GiaoDienBaoGia.tien(groupTotal).equals(table.getValueAt(0, table.convertColumnIndexToView(8))),
                "Filtered service gross includes its own materials, not first service's materials");
        button(editor, "−").doClick(0);
        check(rows(p).get(36).getSoLuong() == 1 && total.equals(total(p)) && !button(editor, "−").isEnabled(),
                "Minus restores full total and disables at discrete minimum");
        check(minutes(p).equals("420"), "Minus auto time includes hidden services");
        text(editor).setText("3");
        search.setText("dv-00");
        check(!table.isEditing() && rows(p).get(36).getSoLuong() == 3
                        && table.getRowCount() == 1 && table.convertRowIndexToModel(0) == 0,
                "Changing search commits valid pending edit to original filtered model row before hiding it");
        check(minutes(p).equals("480"), "Changed pending quantity synchronizes before filter");

        editor = edit(table, 0, 4);
        text(editor).setText("0");
        List<RowState> invalidBefore = states(rows(p));
        String invalidTotal = total(p), invalidTime = minutes(p);
        search.setText("dv-13");
        check(table.isEditing() && table.getEditorComponent() == editor && "0".equals(text(editor).getText())
                        && table.getRowCount() == 1 && table.convertRowIndexToModel(0) == 0,
                "Invalid edit retains editor/input and OLD filter instead of hiding erroneous row");
        check(result(p).contains("Enter") && invalidBefore.equals(states(rows(p))) && invalidTotal.equals(total(p))
                        && invalidTime.equals(minutes(p)),
                "Blocked filtering explains Enter retry and preserves complete draft/total");
        p.next = service("DV-BLOCKED", "Không được thêm", "Nhóm A");
        add(p).doClick(0);
        search.postActionEvent();
        check(p.pickerCalls == 0 && table.isEditing(), "Invalid editor blocks add and search Enter does not bypass validation");
        text(editor).setText("2");
        search.postActionEvent();
        check(!table.isEditing() && rows(p).get(0).getSoLuong() == 2 && rows(p).get(36).getSoLuong() == 3
                        && table.convertRowIndexToModel(0) == 13 && p.pickerCalls == 0,
                "Enter retry commits repaired value and applies waiting filter without adding service");
        check(minutes(p).equals("510"), "Repaired changed quantity auto total includes full draft");
    }

    private static void verifyPickerActions() throws Exception {
        TestPanel p = fixture(14);
        JTable table = table(p);
        search(p).setText("dv-12"); table.setRowSelectionInterval(0, 0);
        List<RowState> before = states(rows(p));
        String total = total(p), time = minutes(p), filter = search(p).getText(), reference = reference(p).getText();
        p.next = null;
        add(p).doClick(0);
        check(p.pickerCalls == 1 && add(p).isEnabled(), "Add invokes overridable picker once and restores button after cancel");
        check(before.equals(states(rows(p))) && total.equals(total(p)) && time.equals(minutes(p))
                        && reference.equals(reference(p).getText()) && !dirty(p)
                        && filter.equals(search(p).getText()) && table.getSelectedRow() == 0
                        && table.convertRowIndexToModel(0) == 12,
                "Fake cancel retains complete draft, filter, selection, totals, duration and dirty state");
        search(p).postActionEvent();
        check(p.pickerCalls == 1 && before.equals(states(rows(p))), "Search Enter never chooses/adds even with selected row");

        DichVu added = service("DV-NEW", "Dịch vụ chọn mới", "Nhóm B");
        added.setDonGia(234567); added.setThueSuatVAT(10000); added.setThoiGianDuKienPhut(47);
        p.next = added;
        add(p).doClick(0);
        ChiTietBaoGia newRow = rows(p).get(42);
        check(p.pickerCalls == 2 && rows(p).size() == 43 && table.getModel().getRowCount() == 15,
                "Nonmatching picker result adds exactly one complete service row");
        check(search(p).getText().isEmpty() && table.getSelectedRow() >= 0
                        && table.convertRowIndexToModel(table.getSelectedRow()) == 14,
                "Adding under nonmatching filter clears search and selects new service");
        check(newRow.getDichVu() == added && newRow.getTenHangMuc().equals(added.getTenDichVu())
                        && newRow.getDonViTinh().equals(added.getDonViTinh()) && newRow.getSoLuong() == 1
                        && newRow.getDonGia() == 234567 && newRow.getThueSuatVAT() == 10000 && dirty(p),
                "New service snapshots catalog name/unit/pre-VAT price/VAT");
        check(referenceMinutes(p) == 14 * 30 + 47 && minutes(p).equals("467"),
                "New service synchronizes manual duration to full catalog total including hidden rows");

        // Use a different catalog object with the SAME code and deliberately different price/VAT/name.
        DichVu duplicate = service("DV-12", "Tên danh mục thay đổi lần nữa", "Nhóm B");
        duplicate.setDonGia(999999); duplicate.setThueSuatVAT(0);
        List<RowState> duplicateBefore = states(rows(p));
        String duplicateTotal = total(p), duplicateTime = minutes(p), duplicateReference = reference(p).getText();
        set(p, "coThayDoi", false); search(p).setText("không khớp");
        p.next = duplicate; add(p).doClick(0);
        check(p.pickerCalls == 3 && duplicateBefore.equals(states(rows(p))) && rows(p).get(36).getDonGia() != duplicate.getDonGia(),
                "Duplicate code cannot duplicate a row or reset any service/material snapshots");
        check(table.getSelectedRow() == -1 && search(p).getText().equals("không khớp")
                        && duplicateTotal.equals(total(p)) && duplicateTime.equals(minutes(p))
                        && duplicateReference.equals(reference(p).getText()) && !dirty(p),
                "Rejected duplicate retains filters without changing money/time/dirty state");
        check(!p.messages.isEmpty(), "Duplicate reports existing service through overridden notification");
        DichVu inactive = service("DV-INACTIVE", "Ngừng hoạt động", "Nhóm A"); inactive.setHoatDong(false);
        p.next = inactive; add(p).doClick(0);
        check(duplicateBefore.equals(states(rows(p))) && !dirty(p), "Inactive fake picker result is rejected without mutating draft");
    }

    private static void verifyReadOnly() throws Exception {
        for (String status : List.of("DA_CHOT", "CHO_KHACH_DUYET")) {
            TestPanel p = fixture(14);
            BaoGia saved = new BaoGia(); saved.setTrangThai(status);
            set(p, "daDoc", saved); set(p, "dangNhapGia", false); call(p, "doiCheDo");
            List<RowState> before = states(rows(p)); String total = total(p);
            search(p).setText("dau dong co"); search(p).postActionEvent();
            check(search(p).isEnabled() && table(p).getRowCount() == 1 && table(p).convertRowIndexToModel(0) == 12,
                    "Saved/read-only quotation keeps existing-row search enabled: " + status);
            check(!add(p).isVisible() && !add(p).isEnabled(), "Read-only hides/disables add: " + status);
            p.next = service("DV-NO", "Không được thêm", "Nhóm A");
            add(p).doClick(0); call(p, "moChonDichVu");
            check(p.pickerCalls == 0 && before.equals(states(rows(p))) && total.equals(total(p)),
                    "Read-only cannot invoke picker or mutate snapshots even via action entry: " + status);
            int quantity = table(p).convertColumnIndexToView(4);
            check(!table(p).editCellAt(0, quantity), "Filtered saved quantity remains locked: " + status);
            Container renderer = (Container) table(p).prepareRenderer(table(p).getCellRenderer(0, quantity), 0, quantity);
            check(!button(renderer, "+").isVisible() && !button(renderer, "−").isVisible(),
                    "Read-only filtered quantity hides minus/plus: " + status);
        }
    }

    private static void verifySupplementReplacement() throws Exception {
        TestPanel p = fixture(1);
        DichVu oldService = rows(p).get(0).getDichVu();
        HoSoPhatSinh supplement = new HoSoPhatSinh("PS-SEARCH", null, "Kiểm thử", "Đổi dịch vụ", oldService,
                null, 1, 777777, 0, 19, "CHO_KHACH_DUYET", LocalDateTime.of(2026, 1, 2, 3, 4), 0, true, "");
        set(p, "phatSinhDangMo", supplement); call(p, "doiCheDo"); set(p, "coThayDoi", false);
        check(add(p).isVisible() && add(p).isEnabled(), "Pending supplement exposes replacement action");
        search(p).setText("dv-00");
        Container editor = edit(table(p), 0, 6);
        text(editor).setText("222222"); search(p).setText("không khớp");
        check(!table(p).isEditing() && rows(p).get(0).getDonGia() == 222222 && table(p).getRowCount() == 0,
                "Supplement price edit commits before service filter hides row");
        check(minutes(p).equals("137"), "PS price-only commit/filter preserves manual duration");
        search(p).setText("dv-00"); editor = edit(table(p), 0, 6);
        text(editor).setText("invalid"); search(p).setText("đợi sửa giá");
        check(table(p).isEditing() && table(p).getRowCount() == 1 && "invalid".equals(text(editor).getText()),
                "Invalid supplement price retains editor and previous filter");
        text(editor).setText("333333"); search(p).postActionEvent();
        check(!table(p).isEditing() && table(p).getRowCount() == 0 && rows(p).get(0).getDonGia() == 333333,
                "Search Enter retries repaired supplement price without adding");
        check(minutes(p).equals("137"), "Repaired PS price-only commit preserves manual duration");
        List<RowState> before = states(rows(p));
        DichVu replacement = service("DV-REPLACE", "Thay dịch vụ mới", "Nhóm B");
        replacement.setDonGia(345678); replacement.setThueSuatVAT(10000); replacement.setThoiGianDuKienPhut(83);
        p.next = replacement; add(p).doClick(0);
        check(p.pickerCalls == 1 && rows(p).size() == before.size() && table(p).getModel().getRowCount() == 1,
                "Pending supplement replaces its single service instead of appending");
        ChiTietBaoGia service = rows(p).get(0);
        check(service.getDichVu() == replacement && service.getTenHangMuc().equals(replacement.getTenDichVu())
                        && service.getDonViTinh().equals(replacement.getDonViTinh()) && service.getSoLuong() == 1
                        && service.getDonGia() == 345678 && service.getThueSuatVAT() == 10000
                        && referenceMinutes(p) == 83 && minutes(p).equals("83"),
                "Replacement uses catalog snapshot/reference and auto duration83");
        for (int i = 1; i < before.size(); i++) {
            check(rows(p).get(i).getDichVu() == replacement
                            && before.get(i).withService("DV-REPLACE").equals(state(rows(p).get(i))),
                    "Replacement reparents material but preserves ALL snapshot fields, quantity, price and VAT: " + i);
        }
        check(search(p).getText().isEmpty() && table(p).getSelectedRow() == 0 && dirty(p),
                "Replacement reveals/selects new service under nonmatching filter");
        List<RowState> replaced = states(rows(p));
        ((JTextField) get(p, "txtThoiGian")).setText(" 00137 ");
        set(p, "coThayDoi", false); p.next = replacement; add(p).doClick(0);
        check(replaced.equals(states(rows(p))) && !dirty(p) && referenceMinutes(p) == 83 && minutes(p).equals(" 00137 "),
                "Selecting same supplement service preserves raw manual override and service/material snapshots");
        set(p, "dangNhapGia", false);
        set(p, "phatSinhDangMo", new HoSoPhatSinh("PS-READ", null, "Kiểm thử", "", replacement, null,
                1, 345678, 0, 83, "DA_DONG_Y", LocalDateTime.of(2026, 1, 2, 3, 4), 0, true, ""));
        call(p, "doiCheDo"); search(p).setText("dv-replace");
        check(search(p).isEnabled() && table(p).getRowCount() == 1 && !add(p).isVisible(),
                "Read-only supplement permits search without exposing replace");
        int calls = p.pickerCalls; call(p, "moChonDichVu");
        check(p.pickerCalls == calls && replaced.equals(states(rows(p))), "Read-only supplement action is inert");
    }

    private static void verifyGroupFilter() throws Exception {
        TestPanel p = fixture(14);
        JComboBox<?> group = (JComboBox<?>) get(p, "cmbNhomDichVu");
        List<RowState> before = states(rows(p));
        String originalTotal = total(p), duration = minutes(p), reference = reference(p).getText();
        check(group.getItemCount() == 3, "Outer group filter contains all groups in draft, once each");
        group.setSelectedItem("Nhóm B");
        check(table(p).getRowCount() == 7, "Group alone filters entire service table");
        search(p).setText("dv-12");
        check(table(p).getRowCount() == 0, "Search AND group, not OR");
        group.setSelectedItem("Nhóm A");
        check(table(p).getRowCount() == 1 && table(p).convertRowIndexToModel(0) == 12,
                "Combined group/search finds service beyond row ten");
        check(before.equals(states(rows(p))) && total(p).equals(originalTotal) && minutes(p).equals(duration)
                        && reference.equals(reference(p).getText()) && !dirty(p),
                "Changing both filters never mutates draft snapshots/totals/time or dirty state");
        Container editor = edit(table(p), 0, 4);
        text(editor).setText("0");
        group.setSelectedItem("Nhóm B");
        check(table(p).isEditing() && table(p).getRowCount() == 1 && before.equals(states(rows(p))),
                "Invalid input blocks group filter without discarding editor or snapshots");
        text(editor).setText("2");
        search(p).postActionEvent();
        check(!table(p).isEditing() && table(p).getRowCount() == 0 && rows(p).get(36).getSoLuong() == 2,
                "Enter retry commits to original model row then applies pending group filter");
        search(p).setText("");
        p.next = service("DV-NEW-GROUP", "Dịch vụ nhóm mới", "Nhóm C");
        add(p).doClick(0);
        check(group.getSelectedIndex() == 0 && group.getItemCount() == 4
                        && table(p).getValueAt(table(p).getSelectedRow(), 0).equals("DV-NEW-GROUP"),
                "Add from another group refreshes options and clears hiding group filter to select new service");
        group.setSelectedItem("Nhóm A");
        BaoGia saved = new BaoGia(); saved.setTrangThai("DA_CHOT");
        set(p, "daDoc", saved); set(p, "dangNhapGia", false); call(p, "doiCheDo");
        check(group.isEnabled() && group.getSelectedItem().equals("Nhóm A") && table(p).getRowCount() == 7,
                "Read-only keeps group selection and permits filtering");
        group.setSelectedItem("Nhóm C");
        check(table(p).getRowCount() == 1 && !add(p).isVisible(), "Read-only group filter does not enable addition");
        TestPanel legacy = fixture(0);
        DichVu missing = new DichVu(); missing.setMaDichVu("DV-LEGACY"); missing.setTenDichVu("Legacy");
        missing.setThoiGianDuKienPhut(30);
        rows(legacy).add(new ChiTietBaoGia("LEGACY", null, missing, null, "Tên snapshot", "Lần", 1, 100, true, 0));
        call(legacy, "veDong");
        JComboBox<?> legacyGroup = (JComboBox<?>) get(legacy, "cmbNhomDichVu");
        legacyGroup.setSelectedItem("Chưa phân nhóm");
        check(table(legacy).getRowCount() == 1, "Legacy missing metadata remains filterable as unclassified");
    }

    private static void verifyFilteredSave() throws Exception {
        TestPanel p = fixture(14);
        FakeDAO dao = p.fake;
        List<RowState> expected = states(rows(p));
        ((JComboBox<?>) get(p, "cmbNhomDichVu")).setSelectedItem("Nhóm A");
        for (String keyword : List.of("dv-12", "không có dòng nào")) {
            search(p).setText(keyword);
            ((JTextField) get(p, "txtThoiGian")).setText("137"); // Explicit inspector override, not the service total420.
            int visible = table(p).getRowCount();
            call(p, "luu");
            check(expected.equals(dao.stockRows) && expected.equals(dao.savedRows),
                    "Stock check AND save receive all fourteen services and twenty-eight materials while filtered: " + keyword);
            check(dao.savedMinutes == 137 && minutes(p).equals("137"),
                    "Filtered save persists inspector's manual137, not service reference420");
            check(dao.savedRows.size() == 42 && dao.savedRows.stream().filter(r -> r.part() == null).count() == 14,
                    "Fake save captures hidden service and material snapshots, not only visible projection");
            check(p.messages.get(p.messages.size() - 1).equals(CAPTURE_ONLY) && p.callbacks[0] == 0,
                    "Intentional SQLException is captured, with no real save/reload/callback");
            check(expected.equals(states(rows(p))) && search(p).getText().equals(keyword)
                            && table(p).getRowCount() == visible && (Boolean) get(p, "dangNhapGia") && add(p).isEnabled(),
                    "Fake save failure retains complete draft/filter/edit mode");
        }
        check(dao.saves == 2 && dao.stockChecks == 2, "Both filtered and zero-visible-row saves reach fake DAO exactly once");
    }

    private static TestPanel fixture(int count) throws Exception {
        check(SwingUtilities.isEventDispatchThread(), "Fixture created on Swing EDT");
        TestPanel p = new TestPanel();
        set(p, "dangNhapGia", true);
        ((JTextField) get(p, "txtThoiGian")).setText("137");
        for (int i = 0; i < count; i++) {
            DichVu service = service(String.format("DV-%02d", i), "Tên danh mục mới " + i, i % 2 == 0 ? "Nhóm A" : "Nhóm B");
            rows(p).add(new ChiTietBaoGia("CT-DV-" + i, null, service, null,
                    i == 12 ? "Dầu động cơ [5W-30]" : "Dịch vụ snapshot " + i, "Lần", 1, 100000 + i, true, 8250));
            for (int j = 0; j < 2; j++) {
                PhuTung material = new PhuTung("PT-" + i + "-" + j, "Tên vật tư danh mục", "Phụ tùng", "Bosch",
                        "cái", 10, 999999, 1000, 0, 0, "", true);
                rows(p).add(new ChiTietBaoGia("CT-PT-" + i + "-" + j, null, service, material,
                        "Vật tư snapshot " + i + "-" + j, j == 0 ? "lít" : "cái", j == 0 ? 1.25 : 3,
                        23456 + i + j, true, j == 0 ? 10000 : 0));
            }
        }
        @SuppressWarnings("unchecked") List<DichVu> catalog = (List<DichVu>) get(p, "danhSachDichVu");
        catalog.add(service("DV-CATALOG-ONLY", "Chỉ có trong danh mục", "Nhóm A"));
        call(p, "tinhThoiGian"); call(p, "doiCheDo");
        JPanel cards = (JPanel) get(p, "pnlThe"); ((CardLayout) cards.getLayout()).show(cards, "CT");
        set(p, "coThayDoi", false);
        p.setSize(1280, 768); layout(p);
        return p;
    }

    private static void verifyOverflowAtomicity() throws Exception {
        TestPanel p = fixture(0);
        DichVu first = service("LIMIT-A", "Giới hạn A", "Nhóm A");
        DichVu second = service("LIMIT-B", "Giới hạn B", "Nhóm B");
        rows(p).add(new ChiTietBaoGia("LIMIT-A", null, first, null, "Giới hạn A", "Lần", 1, Long.MAX_VALUE / 3, true, 0));
        rows(p).add(new ChiTietBaoGia("LIMIT-B", null, second, null, "Giới hạn B", "Lần", 1, Long.MAX_VALUE / 2, true, 0));
        call(p, "tinhThoiGian"); call(p, "veDong"); set(p, "coThayDoi", false);
        List<RowState> before = states(rows(p)); String total = total(p), time = minutes(p);
        search(p).setText("limit-a");
        Container editor = edit(table(p), 0, 4); text(editor).setText("2");
        search(p).setText("limit-b");
        check(table(p).isEditing() && text(editor).getText().equals("2") && table(p).convertRowIndexToModel(0) == 0,
                "Individually valid quantity whose complete draft total overflows retains editor/old filter");
        check(before.equals(states(rows(p))) && total.equals(total(p)) && time.equals(minutes(p)) && !dirty(p),
                "Full-total overflow never partially mutates draft/model/total/time/dirty state");
        check(((Number) table(p).getModel().getValueAt(0, 4)).doubleValue() == 1,
                "Rejected full-total overflow leaves table model quantity unchanged");
        text(editor).setText("1"); search(p).postActionEvent();
        check(!table(p).isEditing() && table(p).convertRowIndexToModel(0) == 1, "Repair after overflow retries filter through Enter");
        set(p, "coThayDoi", false);
        DichVu expensive = service("LIMIT-ADD", "Tràn tổng khi thêm", "Nhóm A");
        expensive.setDonGia(Long.MAX_VALUE / 3); expensive.setThueSuatVAT(0);
        p.next = expensive; add(p).doClick(0);
        check(before.equals(states(rows(p))) && total.equals(total(p)) && time.equals(minutes(p)) && !dirty(p)
                        && search(p).getText().equals("limit-b") && table(p).getModel().getRowCount() == 2,
                "Adding individually valid service with overflowing draft total is atomic");
        check(!p.messages.isEmpty() && add(p).isEnabled(), "Overflow add reports error and restores add action");

        TestPanel supplement = fixture(1);
        ChiTietBaoGia old = rows(supplement).get(0);
        set(supplement, "phatSinhDangMo", new HoSoPhatSinh("PS-LIMIT", null, "Kiểm thử", "", old.getDichVu(),
                null, 1, old.getDonGia(), 0, 30, "CHO_KHACH_DUYET", LocalDateTime.of(2026, 1, 2, 3, 4), 0, true, ""));
        call(supplement, "doiCheDo"); set(supplement, "coThayDoi", false);
        List<RowState> supplementBefore = states(rows(supplement));
        String supplementTotal = total(supplement), supplementTime = minutes(supplement);
        search(supplement).setText("dv-00");
        DichVu replacement = service("LIMIT-REPLACE", "Tràn tổng thay thế", "Nhóm B");
        replacement.setDonGia(Long.MAX_VALUE); replacement.setThueSuatVAT(0);
        supplement.next = replacement; add(supplement).doClick(0);
        check(supplementBefore.equals(states(rows(supplement))) && supplementTotal.equals(total(supplement))
                        && supplementTime.equals(minutes(supplement)) && !dirty(supplement)
                        && search(supplement).getText().equals("dv-00") && table(supplement).getRowCount() == 1,
                "Replacement overflow preserves old service AND all reparentable material snapshots atomically");
        check(!supplement.messages.isEmpty() && add(supplement).isEnabled(), "Replacement overflow reports error and restores action");
    }

    private static DichVu service(String code, String name, String group) {
        return new DichVu(code, name, group, new KyNang("KN-SEARCH", "Kiểm tra", ""),
                "Lần", 567890, 30, "", true, 10000);
    }

    private static void verifyBatchActions() throws Exception {
        TestPanel p = fixture(14);
        List<RowState> before = states(rows(p));
        List<ChiTietBaoGia> identities = List.copyOf(rows(p));
        JComboBox<?> group = (JComboBox<?>) get(p, "cmbNhomDichVu");
        group.setSelectedItem("Nhóm A"); search(p).setText("dv-12");
        DichVu a = service("BATCH-A", "Nhóm mới A", "Nhóm A");
        DichVu b = service("BATCH-B", "Nhóm mới B", "Nhóm C");
        a.setThueSuatVAT(8250); b.setThueSuatVAT(10000);
        p.nextBatch = List.of(a, b); add(p).doClick(0);
        check(rows(p).size() == before.size() + 2 && p.pickerCalls == 1 && add(p).isEnabled(),
                "Batch confirm adds both services exactly once and restores action");
        for (int i = 0; i < before.size(); i++) {
            check(before.get(i).equals(state(rows(p).get(i))) && identities.get(i) == rows(p).get(i),
                    "Batch preserves old row identity and every historical snapshot " + i);
        }
        for (int i = 0; i < 2; i++) {
            DichVu expected = List.of(a, b).get(i);
            ChiTietBaoGia row = rows(p).get(before.size() + i);
            check(row.getDichVu() == expected && row.getSoLuong() == 1 && row.isDaChon()
                            && row.getDonGia() == expected.getDonGia() && row.getThueSuatVAT() == expected.getThueSuatVAT(),
                    "Batch snapshots own price/VAT and defaults quantity to one " + i);
        }
        check(group.getSelectedIndex() == 0 && search(p).getText().isEmpty() && table(p).getRowCount() == 16
                        && table(p).getValueAt(table(p).getSelectedRow(), 0).equals("BATCH-A"),
                "Batch clears restrictive filters and selects first added service");
        check(referenceMinutes(p) == 14 * 30 + 60 && minutes(p).equals("480") && dirty(p)
                        && ((JLabel) get(p, "lblTong")).getText().equals(GiaoDienBaoGia.tien(
                                GiaoDienBaoGia.tinhTongTien(rows(p)).tong()))
                        && ((JLabel) get(p, "lblPhamViTong")).getText().equals("Báo giá"),
                "Batch recomputes full money/reference and auto duration including hidden rows");
        ((JTextField) get(p, "txtThoiGian")).setText("137");
        call(p, "luu");
        check(states(rows(p)).equals(p.fake.savedRows) && p.fake.savedMinutes == 137,
                "Batch save includes complete old draft/new snapshots and explicit manual override");

        // A matching first addition must not leave a different-group second addition hidden.
        TestPanel mixed = fixture(1);
        ((JComboBox<?>) get(mixed, "cmbNhomDichVu")).setSelectedItem("Nhóm A");
        mixed.nextBatch = List.of(a, b); add(mixed).doClick(0);
        check(table(mixed).getRowCount() == 3 && ((JComboBox<?>) get(mixed, "cmbNhomDichVu")).getSelectedIndex() == 0,
                "Any hidden batch row clears filters, even when first added row matches");

        DichVu inactive = service("BATCH-OFF", "Ngừng", "Nhóm A"); inactive.setHoatDong(false);
        DichVu huge = service("BATCH-HUGE", "Giới hạn", "Nhóm A"); huge.setDonGia(Long.MAX_VALUE); huge.setThueSuatVAT(0);
        DichVu badCode = new DichVu();
        for (List<DichVu> rejected : List.of(List.of(service("FRESH", "Mới", "Nhóm A"), a),
                List.of(service("FRESH", "Mới", "Nhóm A"), inactive), List.of(a, a),
                List.of(service("FRESH", "Mới", "Nhóm A"), huge), List.of(service("FRESH", "Mới", "Nhóm A"), badCode))) {
            set(p, "coThayDoi", false); search(p).setText("dv-12"); table(p).setRowSelectionInterval(0, 0);
            List<RowState> old = states(rows(p)); String oldTotal = total(p), oldTime = minutes(p);
            int errors = p.messages.size();
            p.nextBatch = rejected; add(p).doClick(0);
            check(old.equals(states(rows(p))) && total(p).equals(oldTotal) && minutes(p).equals(oldTime) && !dirty(p)
                            && search(p).getText().equals("dv-12") && table(p).getSelectedRow() == 0
                            && p.messages.size() == errors + 1 && add(p).isEnabled(),
                    "Invalid later batch member rejects whole batch without draft/filter/selection mutation");
        }
        TestPanel overflow = fixture(0);
        DichVu x = service("SUM-X", "X", "Nhóm A"); x.setDonGia(Long.MAX_VALUE / 2 + 1); x.setThueSuatVAT(0);
        DichVu y = service("SUM-Y", "Y", "Nhóm B"); y.setDonGia(Long.MAX_VALUE / 2 + 1); y.setThueSuatVAT(0);
        overflow.nextBatch = List.of(x, y); add(overflow).doClick(0);
        check(rows(overflow).isEmpty() && !dirty(overflow) && overflow.messages.size() == 1,
                "Individually valid additions whose combined total overflows never partially append");
        TestPanel locked = fixture(1); set(locked, "dangNhapGia", false);
        Method batch = BaoGiaPanel.class.getDeclaredMethod("themNhieuDichVu", List.class); batch.setAccessible(true);
        List<RowState> lockedBefore = states(rows(locked)); batch.invoke(locked, List.of(a, b));
        check(lockedBefore.equals(states(rows(locked))), "Direct batch entry cannot bypass read-only mode");
    }

    private static final class TestPanel extends BaoGiaPanel {
        private static final long serialVersionUID = 1L;
        final FakeDAO fake;
        final List<String> messages = new ArrayList<>();
        DichVu next;
        List<DichVu> nextBatch;
        boolean useRealPicker;
        int pickerCalls;
        final int[] callbacks;
        TestPanel() { this(new FakeDAO(), new int[1]); }
        private TestPanel(FakeDAO dao, int[] callbacks) {
            super(() -> callbacks[0]++, dao); fake = dao; this.callbacks = callbacks;
        }
        @Override protected DichVu chonDichVu() {
            check(SwingUtilities.isEventDispatchThread(), "Picker override runs on EDT");
            JButton add = button(this, "+ Thêm dịch vụ");
            check((add != null && !add.isEnabled()) || nextSupplement(), "Add disabled while picker is open");
            pickerCalls++; return useRealPicker ? super.chonDichVu() : next;
        }
        @Override protected List<DichVu> chonNhieuDichVu() {
            check(SwingUtilities.isEventDispatchThread(), "Batch picker runs on EDT");
            check(!button(this, "+ Thêm dịch vụ").isEnabled(), "Add disabled throughout batch modal");
            pickerCalls++;
            return useRealPicker ? super.chonNhieuDichVu() : nextBatch != null ? nextBatch : next == null ? null : List.of(next);
        }
        private boolean nextSupplement() {
            JButton replace = button(this, "Đổi dịch vụ");
            return replace != null && !replace.isEnabled();
        }
        @Override protected void thongBao(String message) { messages.add(message); }
    }

    private static final class FakeDAO extends BaoGiaDAO {
        @Override public List<entity.PhanCongDichVu> layPhanCongBaoGia(String id) { return List.of(); }
        @Override public List<entity.PhanCongDichVu> layPhanCongPhatSinh(String id) { return List.of(); }
        int stockChecks;
        int saves;
        int savedMinutes;
        List<RowState> stockRows;
        List<RowState> savedRows;
        @Override public Map<String, Double> layTonKhaDung(List<ChiTietBaoGia> rows) {
            check(SwingUtilities.isEventDispatchThread(), "Fake stock check on EDT");
            stockChecks++; stockRows = states(rows);
            Map<String, Double> stock = new HashMap<>();
            for (ChiTietBaoGia row : rows) if (row.getPhuTung() != null) stock.put(row.getPhuTung().getMaPhuTung(), 1000000.0);
            return stock;
        }
        @Override public BaoGia luu(BaoCaoKiemTra report, BaoGia previous, List<ChiTietBaoGia> rows, int minutes) throws SQLException {
            check(SwingUtilities.isEventDispatchThread() && minutes > 0, "Fake save on EDT with valid duration");
            saves++; savedRows = states(rows); savedMinutes = minutes;
            throw new SQLException(CAPTURE_ONLY);
        }
        @Override public int demBaoGia(String keyword) { throw new AssertionError("Unexpected list load; never use real DAO"); }
        @Override public List<BaoGia> timKiem(String keyword, int page) { throw new AssertionError("Unexpected list load; never use real DAO"); }
    }

    private record RowState(String code, String service, String part, String name, String unit,
            double quantity, long price, long vat, boolean chosen, long net, long tax, long gross) {
        RowState withService(String replacement) {
            return new RowState(code, replacement, part, name, unit, quantity, price, vat, chosen, net, tax, gross);
        }
    }
    private static RowState state(ChiTietBaoGia r) {
        return new RowState(r.getMaChiTiet(), r.getDichVu() == null ? null : r.getDichVu().getMaDichVu(),
                r.getPhuTung() == null ? null : r.getPhuTung().getMaPhuTung(), r.getTenHangMuc(), r.getDonViTinh(),
                r.getSoLuong(), r.getDonGia(), r.getThueSuatVAT(), r.isDaChon(), r.getTienTruocThue(), r.getTienVAT(), r.getThanhTien());
    }
    private static List<RowState> states(List<ChiTietBaoGia> rows) { return rows.stream().map(QuoteServiceSearchSmoke::state).toList(); }

    private static void verifyDesktop(Path output) throws Exception {
        Files.createDirectories(output);
        TestPanel p = fixture(14);
        JFrame frame = new JFrame("Báo giá — tìm dịch vụ (DAO giả, không DB)");
        try {
            p.setPreferredSize(new Dimension(1280, 768)); frame.setContentPane(p); frame.pack(); frame.setVisible(true);
            search(p).setText("dau dong co"); table(p).setRowSelectionInterval(0, 0); layout(p);
            check(p.getWidth() == 1280 && p.getHeight() == 768 && search(p).getWidth() > 200 && add(p).getWidth() > 0,
                    "Main panel/search/add fit 1280x768 content area");
            check(search(p).getWidth() == 360, "Search remains compact instead of stretching across toolbar");
            java.awt.Point left = SwingUtilities.convertPoint(search(p), 0, 0, p);
            java.awt.Point right = SwingUtilities.convertPoint(add(p), 0, 0, p);
            check(right.x - left.x - search(p).getWidth() > 250
                            && Math.abs(left.y + search(p).getHeight() / 2 - right.y - add(p).getHeight() / 2) <= 2,
                    "Search left and add right remain visibly separated on one row");
            check(!((JLabel) get(p, "lblKetQuaDichVu")).isVisible(), "Normal search hides redundant status row");
            JComboBox<?> group = (JComboBox<?>) get(p, "cmbNhomDichVu");
            group.setSelectedItem("Nhóm A");
            java.awt.Point groupPosition = SwingUtilities.convertPoint(group, 0, 0, p);
            check(group.getWidth() == 180 && groupPosition.x == left.x + search(p).getWidth() + 10
                            && right.x - groupPosition.x - group.getWidth() > 200,
                    "Compact group dropdown immediately follows search while add stays separate on right");
            screenshot(p, output.resolve("quote-service-search-1280x768.png"));
            List<DichVu> catalog = new ArrayList<>();
            for (int i = 0; i < 23; i++) catalog.add(service(String.format("PICK-%02d", i),
                    i == 12 ? "Dầu động cơ [5W-30]" : "Bảo dưỡng " + i, i % 2 == 0 ? "Nhóm A" : "Nhóm B"));
            DichVu inactive = service("PICK-INACTIVE", "Ngừng hoạt động", "Nhóm C"); inactive.setHoatDong(false);
            catalog.add(inactive);
            verifyDialogFilters(frame, catalog, output);
            verifyDialogExit(frame, catalog, "cancel");
            verifyDialogExit(frame, catalog, "escape");
            verifyDialogExit(frame, catalog, "close");
            verifyDialogConfirm(frame, catalog, false);
            verifyDialogConfirm(frame, catalog, true);
            verifyDialogGuards(frame);
            verifyRealPanelPicker(p);
        } finally { frame.dispose(); }
    }

    private static void verifyRealPanelPicker(TestPanel p) throws Exception {
        p.useRealPicker = true;
        @SuppressWarnings("unchecked") List<DichVu> source = (List<DichVu>) get(p, "danhSachDichVu");
        source.add(service("DV-CATALOG-TWO", "Chọn thêm lần hai", "Nhóm C"));
        for (boolean cancel : new boolean[] {true, false}) {
            search(p).setText("dv-12"); table(p).setRowSelectionInterval(0, 0);
            ((JTextField) get(p, "txtThoiGian")).setText(" 00137 ");
            List<RowState> before = states(rows(p));
            AtomicReference<Throwable> failure = new AtomicReference<>();
            Timer timer = new Timer(100, e -> {
                try {
                    ChonDichVuDialog dialog = null;
                    for (Window window : Window.getWindows()) {
                        if (window instanceof ChonDichVuDialog candidate && candidate.isShowing()) dialog = candidate;
                    }
                    check(dialog != null && dialog.isModal(), "Panel add action opens actual modal catalog picker");
                    JTable catalog = (JTable) get(dialog, "tblDichVu");
                    catalog.setValueAt(true, 0, catalog.convertColumnIndexToView(8));
                    catalog.setValueAt(true, 1, catalog.convertColumnIndexToView(8));
                    if (cancel) button(dialog, "Hủy").doClick(0);
                    else {
                        ((JButton) get(dialog, "btnChon")).doClick(0);
                    }
                } catch (Throwable ex) {
                    failure.set(ex);
                    for (Window window : Window.getWindows()) if (window instanceof ChonDichVuDialog) window.dispose();
                }
            });
            timer.setRepeats(false);
            try { timer.start(); add(p).doClick(0); } finally { timer.stop(); }
            if (failure.get() != null) throw new AssertionError("Panel modal workflow", failure.get());
            if (cancel) {
                check(before.equals(states(rows(p))) && search(p).getText().equals("dv-12")
                                && minutes(p).equals(" 00137 ")
                                && table(p).getSelectedRow() == 0 && table(p).convertRowIndexToModel(0) == 12,
                        "Real panel modal cancel also preserves full draft/filter/selection");
            } else {
                check(rows(p).size() == before.size() + 2 && search(p).getText().isEmpty()
                                && minutes(p).equals("480") && referenceMinutes(p) == 480
                                && table(p).getModel().getValueAt(table(p).convertRowIndexToModel(table(p).getSelectedRow()), 1)
                                        .equals("DV-CATALOG-ONLY"),
                        "Real panel modal confirms whole batch through private add flow and selects first service");
            }
            check(add(p).isEnabled(), "Panel add restored after real modal returns");
        }
    }

    private static void verifyDialogFilters(JFrame owner, List<DichVu> catalog, Path output) throws Exception {
        ChonDichVuDialog dialog = new ChonDichVuDialog(owner, catalog, Set.of("PICK-00"), false);
        modal(dialog, () -> {
            JTable table = (JTable) get(dialog, "tblDichVu");
            JTextField search = (JTextField) get(dialog, "txtTim");
            JComboBox<?> group = (JComboBox<?>) get(dialog, "cmbNhom");
            JButton choose = (JButton) get(dialog, "btnChon");
            PhanTrangPanel pages = (PhanTrangPanel) get(dialog, "pnlTrang");
            check(table.getRowCount() == 10 && pages.getTrangHienTai() == 1 && group.getItemCount() == 3,
                    "Real modal picker uses ten-row catalog pages and active-only unique groups");
            check(dialog.getRootPane().getDefaultButton() == choose && !choose.isEnabled(), "Picker Enter default is confirm, disabled without selection");
            check(table.getValueAt(0, 0).equals("PICK-01") && ((JLabel) get(dialog, "lblKetQua")).getText().contains("/ 22 dịch vụ"),
                    "Added service is removed before pagination and result count");
            search.setText("PICK-00");
            check(table.getRowCount() == 0 && !choose.isEnabled(), "Searching exact added code does not reveal it");
            search.postActionEvent();
            check(dialog.getDanhSachKetQua() == null && dialog.isShowing(), "Enter with only an added-code search cannot add it");
            search.setText("");
            table.setRowSelectionInterval(0, 0);
            check(!choose.isEnabled(), "Highlight alone never checks a service or enables batch confirmation");
            check(table.getColumnCount() == 9 && table.getColumnName(8).equals("Chọn")
                            && table.getColumnClass(8) == Boolean.class && table.isCellEditable(0, 8),
                    "Last column is Boolean checkbox for remaining available service");
            table.setValueAt(true, 0, 8);
            check(choose.isEnabled() && choose.getText().equals("Thêm 1 dịch vụ"), "Checkbox enables counted confirmation");
            ((JButton) get(pages, "btnSau")).doClick(0);
            check(table.getRowCount() == 10 && table.getValueAt(0, 0).equals("PICK-11") && pages.getTrangHienTai() == 2
                            && table.getSelectedRow() == -1 && choose.isEnabled(), "Next page clears highlight but preserves checked IDs and confirm");
            table.setValueAt(true, 1, 8);
            ((JButton) get(pages, "btnSau")).doClick(0);
            check(table.getRowCount() == 2 && table.getValueAt(0, 0).equals("PICK-21"), "Last page excludes inactive and already-added services");
            table.setRowSelectionInterval(0, 0); search.setText("  DAU   DONG CO  ");
            check(table.getRowCount() == 1 && table.getValueAt(0, 0).equals("PICK-12") && pages.getTrangHienTai() == 1
                            && table.getSelectedRow() == -1 && choose.getText().equals("Thêm 2 dịch vụ")
                            && Boolean.TRUE.equals(table.getValueAt(0, 8)), "Search restores checked ID beyond page one");
            group.setSelectedItem("Nhóm B"); check(table.getRowCount() == 0 && choose.isEnabled(), "Zero results retain offscreen checks and allow confirmation");
            group.setSelectedItem("Nhóm A"); search.setText("dẦu ĐỘNG cơ");
            check(table.getRowCount() == 1, "Catalog search normalizes case/accents including đ");
            search.setText("[5W-30]"); check(table.getRowCount() == 1, "Picker treats regex punctuation literally");
            search.setText("pick-12"); check(table.getRowCount() == 1, "Picker finds service code");
            search.setText(""); check(table.getRowCount() == 10, "Clearing keyword retains group and paginates its eleven available matches");
            ((JButton) get(pages, "btnSau")).doClick(0);
            check(table.getRowCount() == 1 && table.getValueAt(0, 0).equals("PICK-22"), "AND filter pagination excludes added services before paging");
            group.setSelectedIndex(0);
            check(pages.getTrangHienTai() == 1 && table.getRowCount() == 10 && choose.isEnabled()
                            && Boolean.TRUE.equals(table.getValueAt(0, 8)), "Group change resets page/highlight and restores earlier checkbox");
            table.setValueAt(false, 0, 8);
            check(choose.getText().equals("Thêm 1 dịch vụ"), "Unchecking removes ID once");
            button(dialog, "Bỏ chọn tất cả").doClick(0);
            check(!choose.isEnabled() && !button(dialog, "Bỏ chọn tất cả").isEnabled()
                            && ((JLabel) get(dialog, "lblDaChon")).getText().equals("Đã chọn: 0"),
                    "Clear selection also removes hidden cross-page IDs and disables empty confirmation");
            search.setText("pick-12"); check(Boolean.FALSE.equals(table.getValueAt(0, 8)), "Clear removes hidden check from page two");
            search.setText(""); table.setValueAt(true, 0, 8); table.setValueAt(true, 1, 8);
            for (Dimension size : List.of(new Dimension(1280, 768), new Dimension(900, 500))) {
                dialog.setSize(size); dialog.validate(); layout(dialog);
                check(dialog.getMinimumSize().equals(new Dimension(900, 500)) && search.getWidth() > 200
                                && group.getWidth() > 0 && table.getParent().getHeight() >= table.getRowHeight()
                                && choose.getWidth() > 0 && choose.isShowing(), "Dialog controls/table fit " + size.width + "x" + size.height);
                JButton clear = button(dialog, "Bỏ chọn tất cả");
                Point clearEnd = SwingUtilities.convertPoint(clear, clear.getWidth(), 0, dialog.getContentPane());
                Point confirmStart = SwingUtilities.convertPoint(choose, 0, 0, dialog.getContentPane());
                check(clearEnd.x < confirmStart.x && choose.getWidth() >= choose.getPreferredSize().width
                                && table.getColumnModel().getColumn(8).getWidth() >= 54,
                        "Selection controls and full confirmation text do not overlap at " + size.width);
                screenshot(dialog, output.resolve("quote-service-picker-" + size.width + "x" + size.height + ".png"));
            }
            search.setText("pick-12"); table.setValueAt(true, 0, 8);
            search.setText("no results"); search.postActionEvent();
            check(dialog.getKetQua() == null && dialog.getDanhSachKetQua().equals(List.of(catalog.get(1), catalog.get(2), catalog.get(12))),
                    "Enter with zero visible matches confirms all checked catalog objects, never row highlight");
            try { dialog.getDanhSachKetQua().clear(); throw new AssertionError("Mutable batch result"); }
            catch (UnsupportedOperationException expected) { check(true, "Batch result is immutable"); }
        });
    }

    private static void verifyDialogExit(JFrame owner, List<DichVu> catalog, String mode) throws Exception {
        ChonDichVuDialog dialog = new ChonDichVuDialog(owner, catalog, Set.of(), false);
        modal(dialog, () -> {
            JTable table = (JTable) get(dialog, "tblDichVu"); table.setValueAt(true, 1, 8);
            if (mode.equals("cancel")) button(dialog, "Hủy").doClick(0);
            else if (mode.equals("close")) dialog.dispatchEvent(new WindowEvent(dialog, WindowEvent.WINDOW_CLOSING));
            else invokeKey(dialog.getRootPane(), JComponent.WHEN_IN_FOCUSED_WINDOW, "ESCAPE");
            check(dialog.getKetQua() == null && dialog.getDanhSachKetQua() == null && !dialog.isShowing(),
                    "Real modal " + mode + " returns no batch despite prior checked items");
        });
    }

    private static void verifyDialogConfirm(JFrame owner, List<DichVu> catalog, boolean tableEnter) throws Exception {
        ChonDichVuDialog dialog = new ChonDichVuDialog(owner, catalog, Set.of("PICK-00"), true);
        modal(dialog, () -> {
            JTable table = (JTable) get(dialog, "tblDichVu");
            JButton choose = (JButton) get(dialog, "btnChon");
            check(table.getColumnCount() == 8, "Replacement remains single-select without checkbox column");
            table.setRowSelectionInterval(0, 0);
            check(!choose.isEnabled() && table.getValueAt(0, 7).equals("Đang chọn"), "Replacement picker cannot reselect current service");
            table.setRowSelectionInterval(2, 2);
            check(dialog.getRootPane().getDefaultButton() == choose, "Enter default remains confirm before disposal");
            if (tableEnter) invokeKey(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, "ENTER");
            else ((JTextField) get(dialog, "txtTim")).postActionEvent();
            check(dialog.getKetQua() == catalog.get(2)
                            && !dialog.isShowing(), "Enter confirms exact replacement via " + (tableEnter ? "table binding" : "search/default action"));
        });
    }

    private static void verifyDialogGuards(JFrame owner) throws Exception {
        DichVu a = service("GUARD-A", "Một", "Nhóm A");
        DichVu b = service("GUARD-B", "Hai", "Nhóm B");
        DichVu duplicate = service("GUARD-A", "Trùng mã khác object", "Nhóm A");
        ChonDichVuDialog dialog = new ChonDichVuDialog(owner, List.of(a, duplicate, b), Set.of(), false);
        modal(dialog, () -> {
            JTable table = (JTable) get(dialog, "tblDichVu");
            JButton choose = (JButton) get(dialog, "btnChon");
            check(table.getRowCount() == 2, "Duplicate catalog IDs only appear once");
            for (int i = 0; i < 2; i++) table.setValueAt(true, 0, 8);
            check(choose.getText().equals("Thêm 1 dịch vụ"), "Repeated checking same ID never duplicates count");
            table.setValueAt(true, 1, 8);
            b.setHoatDong(false); choose.doClick(0);
            check(dialog.isShowing() && dialog.getDanhSachKetQua() == null
                            && ((JLabel) get(dialog, "lblKetQua")).getText().contains("không còn khả dụng"),
                    "Service becoming inactive after checking blocks complete confirmation");
            table.setValueAt(false, 1, 8); choose.doClick(0);
            check(dialog.getDanhSachKetQua().equals(List.of(a)), "Invalid checked row can be removed before retry");
        });
        b.setHoatDong(true);
        ChonDichVuDialog allAdded = new ChonDichVuDialog(owner, List.of(a, b), Set.of("GUARD-A", "GUARD-B"), false);
        modal(allAdded, () -> {
            check(((JTable) get(allAdded, "tblDichVu")).getRowCount() == 0
                            && ((JComboBox<?>) get(allAdded, "cmbNhom")).getItemCount() == 1
                            && !((JButton) get(allAdded, "btnChon")).isEnabled()
                            && ((JLabel) get(allAdded, "lblKetQua")).getText().contains("Không còn dịch vụ mới"),
                    "All added services leave empty picker and no stale group choices");
        });
        ChonDichVuDialog reopened = new ChonDichVuDialog(owner, List.of(a, b), Set.of("GUARD-B"), false);
        modal(reopened, () -> {
            JTable table = (JTable) get(reopened, "tblDichVu");
            check(table.getRowCount() == 1 && table.getValueAt(0, 0).equals("GUARD-A"),
                    "Service removed from draft reappears when opening picker again");
            table.setValueAt(true, 0, 8);
            ((JButton) get(reopened, "btnChon")).doClick(0);
            check(reopened.getDanhSachKetQua().equals(List.of(a)), "Previously removed service can be added again");
        });
    }

    private static void verifyMouseCheckbox() throws Exception {
        AtomicReference<ChonDichVuDialog> window = new AtomicReference<>();
        try {
            edt(() -> {
                ChonDichVuDialog dialog = new ChonDichVuDialog(null,
                        List.of(service("MOUSE-A", "Click checkbox", "Nhóm A"),
                                service("MOUSE-B", "Chỉ highlight", "Nhóm B")), Set.of(), false);
                window.set(dialog);
                dialog.setModalityType(Dialog.ModalityType.MODELESS);
                dialog.setVisible(true); dialog.toFront();
            });
            Robot robot = new Robot(); robot.setAutoDelay(100); robot.waitForIdle();
            boolean expectedChecked = false;
            for (int column : new int[] {1, 8, 8, 8}) {
                AtomicReference<Point> target = new AtomicReference<>();
                edt(() -> {
                    JTable table = (JTable) get(window.get(), "tblDichVu");
                    Rectangle cell = table.getCellRect(0, column, false);
                    Point point = new Point(cell.x + cell.width / 2, cell.y + cell.height / 2);
                    SwingUtilities.convertPointToScreen(point, table); target.set(point);
                });
                robot.mouseMove(target.get().x, target.get().y);
                robot.mousePress(InputEvent.BUTTON1_DOWN_MASK); robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
                robot.waitForIdle();
                if (column == 8) expectedChecked = !expectedChecked;
                final boolean expected = expectedChecked;
                edt(() -> {
                    JTable table = (JTable) get(window.get(), "tblDichVu");
                    JButton choose = (JButton) get(window.get(), "btnChon");
                    check(choose.isEnabled() == expected && Boolean.TRUE.equals(table.getValueAt(0, 8)) == expected,
                            "Real mouse checkbox state and confirm count stay synchronized");
                    if (column == 1) check(!choose.isEnabled(), "Real row-text click highlights but never checks/adds");
                });
            }
            edt(() -> {
                JTable table = (JTable) get(window.get(), "tblDichVu");
                invokeKey(table, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, "ENTER");
                check(window.get().getDanhSachKetQua().size() == 1 && !window.get().isShowing(),
                        "Table Enter confirms exactly one service after repeated real mouse checkbox toggles");
            });
        } finally { edt(() -> { if (window.get() != null) window.get().dispose(); }); }
    }

    /** A timer enters the real modal nested event loop; no Robot/display interaction needed for assertions. */
    private static void modal(ChonDichVuDialog dialog, Checked action) throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Timer timer = new Timer(100, e -> {
            try {
                check(SwingUtilities.isEventDispatchThread() && dialog.isShowing()
                                && dialog.getModalityType() == Dialog.ModalityType.APPLICATION_MODAL, "Actual application-modal JDialog running on EDT");
                action.run();
            } catch (Throwable ex) { failure.set(ex); }
            finally { dialog.dispose(); }
        });
        timer.setRepeats(false);
        try { timer.start(); dialog.setVisible(true); }
        finally { timer.stop(); dialog.dispose(); }
        if (failure.get() != null) throw new AssertionError("Modal dialog check failed", failure.get());
    }

    private static void invokeKey(JComponent target, int condition, String stroke) {
        Object key = target.getInputMap(condition).get(KeyStroke.getKeyStroke(stroke));
        Action action = key == null ? null : target.getActionMap().get(key);
        check(action != null, "Registered " + stroke + " key action exists");
        action.actionPerformed(new ActionEvent(target, ActionEvent.ACTION_PERFORMED, stroke));
    }
    private static void screenshot(Component component, Path output) throws Exception {
        BufferedImage image = new BufferedImage(component.getWidth(), component.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try { component.printAll(g); } finally { g.dispose(); }
        check(ImageIO.write(image, "png", output.toFile()), "PNG written: " + output.getFileName());
    }
    private static Container edit(JTable table, int row, int modelColumn) {
        check(table.editCellAt(row, table.convertColumnIndexToView(modelColumn)), "Begin editing model column " + modelColumn);
        return (Container) table.getEditorComponent();
    }
    @SuppressWarnings("unchecked") private static List<ChiTietBaoGia> rows(Object p) throws Exception { return (List<ChiTietBaoGia>) get(p, "cacDong"); }
    @SuppressWarnings("unchecked") private static List<Integer> indices(Object p) throws Exception { return (List<Integer>) get(p, "chiSoDichVu"); }
    private static JTable table(Object p) throws Exception { return (JTable) get(p, "tblDong"); }
    private static JTextField search(Object p) throws Exception { return (JTextField) get(p, "txtTimDichVu"); }
    private static JButton add(Object p) throws Exception { return (JButton) get(p, "btnThemDichVu"); }
    private static String total(Object p) throws Exception {
        StringBuilder text = new StringBuilder();
        for (String name : List.of("lblPhamViTong", "lblTruocThue", "lblVAT", "lblTieuDeTong", "lblTong", "lblGhiChuTong")) {
            JLabel label = (JLabel) get(p, name);
            if (label.isVisible()) text.append(name).append('=').append(label.getText()).append('\n');
        }
        return text.toString();
    }
    private static String result(Object p) throws Exception { return ((JLabel) get(p, "lblKetQuaDichVu")).getText(); }
    private static String minutes(Object p) throws Exception { return ((JTextField) get(p, "txtThoiGian")).getText(); }
    private static JLabel reference(Object p) throws Exception { return (JLabel) get(p, "lblTongThoiGianDichVu"); }
    private static long referenceMinutes(Object p) throws Exception {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("Tổng theo dịch vụ: (\\d+) phút").matcher(reference(p).getText());
        check(matcher.find(), "Reference label displays explicit total minutes");
        return Long.parseLong(matcher.group(1));
    }
    private static boolean dirty(Object p) throws Exception { return (Boolean) get(p, "coThayDoi"); }
    private static Field field(Object target, String name) throws NoSuchFieldException {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try { Field field = type.getDeclaredField(name); field.setAccessible(true); return field; }
            catch (NoSuchFieldException ex) { if (type.getSuperclass() == null) throw ex; }
        }
        throw new NoSuchFieldException(name);
    }
    private static Object get(Object target, String name) throws Exception { return field(target, name).get(target); }
    private static void set(Object target, String name, Object value) throws Exception { field(target, name).set(target, value); }
    private static Object call(Object target, String name) throws Exception {
        Method method = BaoGiaPanel.class.getDeclaredMethod(name); method.setAccessible(true);
        try { return method.invoke(target); }
        catch (InvocationTargetException ex) { throw new AssertionError("Invocation failed: " + name, ex.getCause()); }
    }
    private static JTextField text(Container root) {
        if (root instanceof JTextField field) return field;
        for (Component child : root.getComponents()) if (child instanceof Container nested) {
            JTextField found = text(nested); if (found != null) return found;
        }
        return null;
    }
    private static JButton button(Container root, String label) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton button && label.equals(button.getText())) return button;
            if (child instanceof Container nested) { JButton found = button(nested, label); if (found != null) return found; }
        }
        return null;
    }
    private static void layout(Container root) {
        root.doLayout(); for (Component child : root.getComponents()) if (child instanceof Container nested) layout(nested);
    }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
    private static void edt(Checked action) throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { action.run(); } catch (Throwable ex) { failure.set(ex); } });
        if (failure.get() != null) throw new AssertionError(failure.get());
    }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
}