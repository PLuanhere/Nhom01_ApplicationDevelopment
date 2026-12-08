import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.KyNang;
import entity.PhuTung;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import ui.component.ThemeFlatLaf;
import ui.dialog.kiemtra.VatTuDichVuDialog;

/**
 * Desktop-only, no JDBC: exercises the real parent buttons with a fake picker and
 * confirmation/error hooks plus a timer-answered real JOptionPane. Run on Java 17 from the repository root:
 * java -cp "<isolated-build>:lib/*" QuoteMaterialBatchSmoke --desktop <png-dir>
 * Deferred delete actions deliberately cross EDT callbacks; Robot is never run on EDT.
 */
public final class QuoteMaterialBatchSmoke {
    private static int assertions;
    private static final List<TestDialog> WINDOWS = new ArrayList<>();
    private static final List<String> FAILURES = new ArrayList<>();
    private static final DichVu SERVICE = new DichVu("DV-BATCH", "Bảo dưỡng · snapshot",
            "Bảo dưỡng", new KyNang("KN-BATCH", "Kỹ năng", ""), "Lần", 100, 30, "", true, 8250);

    private QuoteMaterialBatchSmoke() { }

    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("NOT_RUN: desktop/EDT/Robot tests require a graphical session; no DB is used.");
        }
        Path output = args.length > 1 ? Path.of(args[1]) : Files.createTempDirectory("quote-material-batch-images-");
        Files.createDirectories(output);
        try {
            edt(() -> { ThemeFlatLaf.caiDat(); return null; });
            run("snapshots, merge, hidden-row save", () -> edt(() -> { snapshotsAndSave(); return null; }));
            run("batch cancel leaves source unchanged", () -> edt(() -> { batchCancel(); return null; }));
            run("atomic invalid later items", () -> edt(() -> { invalidBatches(); return null; }));
            run("phatSinh negotiated-price merge", () -> edt(() -> { supplementMerge(); return null; }));
            run("read-only / approval / default / Esc", () -> edt(() -> { permissionsAndKeys(); return null; }));
            run("deferred editor, filtered deletion and cancel", QuoteMaterialBatchSmoke::deferredDelete);
            run("real JOptionPane confirmation No then Yes", QuoteMaterialBatchSmoke::realConfirmation);
            run("invalid editor blocks deletion", QuoteMaterialBatchSmoke::invalidEditorBlocksDelete);
            run("layout and screenshots", () -> edt(() -> { screenshots(output); return null; }));
            run("Robot first-click rendered delete", QuoteMaterialBatchSmoke::robotDelete);
            run("Robot Escape cancels unsaved batch", QuoteMaterialBatchSmoke::robotEscape);
        } finally {
            edt(() -> { for (TestDialog dialog : WINDOWS) dialog.dispose(); return null; });
        }
        if (!FAILURES.isEmpty()) throw new AssertionError(String.join("\n", FAILURES));
        System.out.println("PASS QuoteMaterialBatchSmoke: " + assertions
                + " assertions; real desktop EDT + Robot; fake picker/confirm, no DB; screenshots=" + output);
    }

    private static void snapshotsAndSave() throws Exception {
        PhuTung part = part("PT-A", "Dầu nhớt", "Hãng A", 100);
        PhuTung hidden = part("PT-B", "Phụ tùng", "Hãng B", 100);
        BaoGia quote = new BaoGia();
        ChiTietBaoGia old = row("OLD-A", part, "Tên snapshot cũ", "Bộ", 2, 101, false, 8250);
        old.setBaoGia(quote);
        ChiTietBaoGia other = row("OLD-B", hidden, "Dòng ẩn", "Bộ", 1, 99, true, 10000);
        List<ChiTietBaoGia> source = new ArrayList<>(List.of(old, other));
        List<Snapshot> before = snapshots(source);
        TestDialog dialog = open(source, true, false, false, true, Set.of());
        check(rows(dialog).get(0) != old && rows(dialog).get(1) != other, "Opening creates independent draft rows");
        check(snapshots(rows(dialog)).equals(before), "Opening preserves all snapshot values and references");
        part.setTenPhuTung("Danh mục đổi tên");
        part.setDonViTinh("cái");
        part.setGiaBan(9999);
        part.setThueSuatVAT(10000);
        check(snapshots(rows(dialog)).equals(before), "Catalog mutation cannot rewrite historical name/unit/price/VAT");

        filter(dialog, "PT-B");
        combo(dialog, "cmbLoai").setSelectedItem("Phụ tùng");
        combo(dialog, "cmbHang").setSelectedItem("Hãng B");
        check(table(dialog).getRowCount() == 1 && table(dialog).convertRowIndexToModel(0) == 1,
                "Combined filters hide old row without dropping its snapshot");
        table(dialog).setRowSelectionInterval(0, 0);
        dialog.next = null;
        add(dialog);
        check(table(dialog).getSelectedRow() == 0 && text(dialog).getText().equals("PT-B")
                && snapshots(rows(dialog)).equals(before), "Canceled picker preserves filters, selection and draft");
        dialog.next = List.of();
        add(dialog);
        check(snapshots(rows(dialog)).equals(before), "Empty picker result is also a no-op");

        dialog.next = List.of(row("NEW", part, old.getTenHangMuc(), "Bộ", 3, 101, true, 8250));
        add(dialog);
        ChiTietBaoGia merged = rows(dialog).get(0);
        check(rows(dialog).size() == 2 && merged.getSoLuong() == 5, "Same code and identical snapshot merges hidden row");
        check(!merged.isDaChon() && merged.getMaChiTiet().equals("OLD-A") && merged.getBaoGia() == quote,
                "Merge preserves old selection, detail ID and quotation reference");
        check(merged.getDonGia() == 101 && merged.getThueSuatVAT() == 8250
                && merged.getTenHangMuc().equals("Tên snapshot cũ") && merged.getDonViTinh().equals("Bộ"),
                "Merged row keeps historical money/name/unit snapshot");
        check(text(dialog).getText().isEmpty() && combo(dialog, "cmbLoai").getSelectedIndex() == 0
                && combo(dialog, "cmbHang").getSelectedIndex() == 0 && table(dialog).getRowCount() == 2,
                "Successful batch clears hidden filters and exposes/selects first affected model row");
        check(table(dialog).convertRowIndexToModel(table(dialog).getSelectedRow()) == 0, "Merged model row selected");

        List<ChiTietBaoGia> distinct = List.of(
                row("PRICE", part, old.getTenHangMuc(), "Bộ", 1, 102, false, 8250),
                row("VAT", part, old.getTenHangMuc(), "Bộ", 1, 101, false, 10000),
                row("NAME", part, "Tên snapshot mới", "Bộ", 1, 101, false, 8250),
                row("UNIT", part, old.getTenHangMuc(), "cái", 1, 101, false, 8250));
        for (ChiTietBaoGia different : distinct) {
            int count = rows(dialog).size();
            dialog.next = List.of(different);
            add(dialog);
            ChiTietBaoGia added = rows(dialog).get(count);
            check(rows(dialog).size() == count + 1 && added.getSoLuong() == 1 && added.isDaChon(),
                    "Different snapshot " + different.getMaChiTiet() + " adds separate selected row");
            check(added.getDonGia() == different.getDonGia() && added.getThueSuatVAT() == different.getThueSuatVAT()
                    && added.getTenHangMuc().equals(different.getTenHangMuc())
                    && added.getDonViTinh().equals(different.getDonViTinh()), "New row keeps chosen snapshot, not catalog values");
        }
        dialog.next = List.of(row("C", part("PT-C", "Phụ tùng", "C", 10), "Vật tư C", "Bộ", 1, 10, true, 0),
                row("D", part("PT-D", "Phụ tùng", "D", 10), "Vật tư D", "Bộ", 2, 20, true, 10000));
        add(dialog);
        check(rows(dialog).size() == 8, "Multiple distinct picked items are added in one button action");
        filter(dialog, "PT-B");
        check(table(dialog).getRowCount() == 1, "Save starts with seven hidden rows");
        List<Snapshot> draft = snapshots(rows(dialog));
        check(dialog.getKetQua() == null, "Unsaved draft is not exposed as result");
        button(dialog, "btnLuu").doClick(0);
        check(!dialog.isDisplayable() && snapshots(dialog.getKetQua()).equals(draft), "Save returns every model row including hidden rows");
        List<ChiTietBaoGia> copy = dialog.getKetQua();
        copy.clear();
        check(dialog.getKetQua().size() == 8, "Result list is a defensive list copy");
        check(source.equals(List.of(old, other)) && snapshots(source).equals(before), "Save never mutates caller source list/entities");
        check(dialog.errors.isEmpty(), "Valid snapshot operations do not report errors");
    }

    private static void batchCancel() throws Exception {
        PhuTung a = part("PT-CANCEL", "Phụ tùng", "A", 20);
        ChiTietBaoGia old = row("OLD", a, "Snapshot", "Bộ", 1, 10, false, 8250);
        List<ChiTietBaoGia> source = new ArrayList<>(List.of(old));
        List<Snapshot> before = snapshots(source);
        TestDialog dialog = open(source, true, false, false, true, Set.of());
        dialog.next = List.of(row("ADD", a, "Snapshot", "Bộ", 2, 10, true, 8250),
                row("B", part("PT-CANCEL-B", "Phụ tùng", "B", 20), "B", "Bộ", 1, 20, true, 0));
        add(dialog);
        check(rows(dialog).size() == 2 && rows(dialog).get(0).getSoLuong() == 3, "Batch changes draft before cancel");
        findButton(dialog, "Hủy").doClick(0);
        check(!dialog.isDisplayable() && dialog.getKetQua() == null, "Cancel after successful batch returns no result");
        check(source.size() == 1 && source.get(0) == old && snapshots(source).equals(before), "Cancel preserves original source identity and all snapshots");
    }

    private static void invalidBatches() throws Exception {
        PhuTung oldPart = part("PT-BASE", "Phụ tùng", "Base", 100);
        ChiTietBaoGia original = row("BASE", oldPart, "Base", "Bộ", 1, 100, false, 8250);
        TestDialog dialog = open(List.of(original), true, false, false, true, Set.of());
        ChiTietBaoGia good = row("GOOD", part("PT-GOOD", "Phụ tùng", "Good", 100), "Good", "Bộ", 1, 10, true, 0);
        PhuTung inactive = part("PT-OFF", "Phụ tùng", "Off", 100);
        inactive.setHoatDong(false);
        rejected(dialog, List.of(good, row("OFF", inactive, "Off", "Bộ", 1, 10, true, 0)), "inactive later item");
        rejected(dialog, List.of(good, good), "duplicate later code");
        DichVu wrong = new DichVu();
        wrong.setMaDichVu("DV-WRONG");
        ChiTietBaoGia wrongService = new ChiTietBaoGia("WRONG", null, wrong,
                part("PT-WRONG", "Phụ tùng", "Wrong", 100), "Wrong service", "Bộ", 1, 10, true, 0);
        rejected(dialog, List.of(good, wrongService), "wrong service later item");
        List<ChiTietBaoGia> nullLater = new ArrayList<>();
        nullLater.add(good); nullLater.add(null);
        rejected(dialog, nullLater, "null later item");
        rejected(dialog, List.of(good, parent()), "service-only later row");

        // Every individual line is valid; only the aggregate document overflows long.
        ChiTietBaoGia huge = row("HUGE", part("PT-HUGE", "Phụ tùng", "Huge", 100), "Huge", "Bộ", 1, Long.MAX_VALUE - 50, true, 0);
        rejected(dialog, List.of(good, huge), "later total-money overflow");
        // Include parent service in the aggregate check even if materials alone still fit.
        TestDialog parentOverflow = open(List.of(), true, false, false, true, Set.of());
        rejected(parentOverflow, List.of(good, huge), "service plus materials total-money overflow");

        PhuTung quantityPart = part("PT-QUANTITY", "Dầu nhớt", "Quantity", 99999999.99);
        ChiTietBaoGia maxQuantity = row("MAX-Q", quantityPart, "Quantity", "lít", 99999999.99, 0, false, 0);
        TestDialog quantity = open(List.of(maxQuantity), true, false, false, true, Set.of());
        rejected(quantity, List.of(good, row("MORE", quantityPart, "Quantity", "lít", 0.01, 0, true, 0)), "later merged quantity overflow");

        // Both historical snapshots share a code. Available = 10 - 4 reserved = 6, not on-hand 10.
        PhuTung stocked = part("PT-STOCK", "Phụ tùng", "Stock", 10);
        stocked.setSoLuongGiuCho(4);
        List<ChiTietBaoGia> historical = List.of(row("S1", stocked, "Cũ 1", "Bộ", 2, 10, false, 8250),
                row("S2", stocked, "Cũ 2", "Bộ", 3, 20, true, 10000));
        TestDialog stock = open(historical, true, false, false, true, Set.of());
        rejected(stock, List.of(good, row("S3", stocked, "Snapshot mới", "Bộ", 2, 30, true, 0)),
                "stock aggregates all old snapshots, including unselected/hidden rows");
        stock.next = List.of(row("S4", stocked, "Snapshot mới", "Bộ", 1, 30, true, 0));
        add(stock);
        check(rows(stock).size() == 3 && stock.errors.size() == 1, "Exact available-stock boundary is accepted after rejected batch");
        check(stocked.getSoLuongTon() == 10 && stocked.getSoLuongGiuCho() == 4, "Draft tests never reserve/decrement inventory");
        check(original.getSoLuong() == 1 && !original.isDaChon(), "Invalid batches cannot mutate original source");
    }

    private static void rejected(TestDialog dialog, List<ChiTietBaoGia> batch, String reason) throws Exception {
        filter(dialog, "not-visible");
        List<ChiTietBaoGia> identities = new ArrayList<>(rows(dialog));
        List<Snapshot> before = snapshots(rows(dialog));
        int errors = dialog.errors.size();
        dialog.next = batch;
        add(dialog);
        check(dialog.errors.size() == errors + 1, "Rejected batch reports one nonmodal error: " + reason);
        check(rows(dialog).equals(identities) && snapshots(rows(dialog)).equals(before), "Atomic rollback retains draft values/identities: " + reason);
        check(table(dialog).getModel().getRowCount() == before.size() && table(dialog).getRowCount() == 0
                && text(dialog).getText().equals("not-visible"), "Rejected batch preserves model/filter: " + reason);
        check(button(dialog, "btnThem").isEnabled() && dialog.getKetQua() == null, "Rejected batch re-enables Add without publishing result: " + reason);
    }

    private static void supplementMerge() throws Exception {
        PhuTung p = part("PT-PS", "Phụ tùng", "PS", 30);
        ChiTietBaoGia negotiated = row("PS-OLD", p, "Tên cũ", "Bộ", 2, 777, false, 8250);
        TestDialog dialog = open(List.of(negotiated), true, false, true, true, Set.of());
        dialog.next = List.of(row("PS-NEW", p, "Tên mới", "cái", 3, 9999, true, 10000));
        add(dialog);
        check(rows(dialog).size() == 1, "Supplement merges by code for database unique key despite different snapshots");
        ChiTietBaoGia merged = rows(dialog).get(0);
        check(merged.getSoLuong() == 5 && merged.getDonGia() == 777 && merged.getThueSuatVAT() == 8250
                && merged.getTenHangMuc().equals("Tên cũ") && merged.getDonViTinh().equals("Bộ")
                && merged.getMaChiTiet().equals("PS-OLD") && !merged.isDaChon(), "Supplement preserves negotiated price and old snapshot/selection");
        check(negotiated.getSoLuong() == 2 && negotiated.getDonGia() == 777, "Supplement source stays unchanged");
        button(dialog, "btnLuu").doClick(0);
        check(dialog.getKetQua().size() == 1 && dialog.getKetQua().get(0).getDonGia() == 777, "Supplement saves one row/code at negotiated pre-tax price");
    }

    private static void permissionsAndKeys() throws Exception {
        ChiTietBaoGia a = row("APPROVE", part("PT-APP", "Phụ tùng", "A", 10), "Approval", "Bộ", 1, 10, false, 8250);
        for (boolean approval : new boolean[] {false, true}) {
            TestDialog dialog = open(List.of(a), false, approval, false, true, Set.of("APPROVE"));
            JTable table = table(dialog);
            check(table.getModel().getColumnCount() == 8 && table.convertColumnIndexToView(7) == -1,
                    "Delete remains last model column 7 but absent from read-only/approval view: " + approval);
            check(table.getColumnCount() == 6 && !table.getModel().isCellEditable(0, 7)
                    && !table.getModel().isCellEditable(0, 2) && !button(dialog, "btnThem").isVisible(),
                    "Read-only/approval does not expose add/delete/quantity controls");
            check(table.getModel().isCellEditable(0, 0) == approval, "Approval checkbox contract remains intact in hidden model column");
            check(dialog.getRootPane().getDefaultButton() == (approval ? button(dialog, "btnLuu") : findButton(dialog, "Đóng")),
                    "Default action matches permissions");
            if (approval) {
                check(rows(dialog).get(0).isDaChon(), "Approval initialization uses supplied selected IDs");
                button(dialog, "btnLuu").doClick(0);
                check(dialog.getKetQua().size() == 1 && dialog.getKetQua().get(0).isDaChon(), "Approval saves selected snapshot without source mutation");
            } else {
                // A hidden button must not bypass the read-only contract programmatically.
                button(dialog, "btnLuu").doClick(0);
                check(dialog.getKetQua() == null, "Read-only hidden Save cannot publish result");
                escapeBinding(dialog);
                check(!dialog.isDisplayable() && dialog.getKetQua() == null, "Escape binding closes read-only view without result");
            }
        }
        TestDialog blocked = open(List.of(a), false, true, false, false, Set.of("APPROVE"));
        check(!table(blocked).getModel().isCellEditable(0, 0) && !button(blocked, "btnLuu").isVisible(),
                "Unselected parent blocks approval edits and hides Save");
        button(blocked, "btnLuu").doClick(0);
        check(blocked.getKetQua() == null, "Hidden Save cannot approve child of unselected service");
        escapeBinding(blocked);
        TestDialog editable = open(List.of(a), true, false, false, true, Set.of());
        check(editable.getRootPane().getDefaultButton() == button(editable, "btnLuu"), "Editable dialog defaults Enter to Save");
        check(table(editable).convertColumnIndexToView(7) == table(editable).getColumnCount() - 1
                && table(editable).getColumnName(table(editable).getColumnCount() - 1).equals("Thao tác"),
                "Editable Xóa is final visible column mapped to model 7");
        text(editable).setText("PT-APP");
        text(editable).postActionEvent();
        check(editable.isDisplayable() && editable.getKetQua() == null, "Enter in filter does not trigger default Save");
        escapeBinding(editable);
        check(editable.getKetQua() == null && !a.isDaChon(), "Escape cancels editable dialog and preserves original selection");
    }

    private static List<ChiTietBaoGia> deletionRows() {
        return List.of(row("DEL-A", part("PT-DEL-A", "Phụ tùng", "Hãng ẩn", 20), "Dòng giữ lại", "Bộ", 1, 10, true, 8250),
                row("DEL-B", part("PT-DEL-B", "Dầu nhớt", "Hãng xóa", 20), "Dòng cần xóa", "Bộ", 2, 20, false, 10000),
                row("DEL-C", part("PT-DEL-C", "Phụ tùng", "Hãng khác", 20), "Dòng ẩn khác", "Bộ", 3, 30, true, 0));
    }

    private static TestDialog deletionDialog() throws Exception {
        return deletionDialog(deletionRows());
    }

    private static TestDialog deletionDialog(List<ChiTietBaoGia> source) throws Exception {
        TestDialog dialog = open(source, true, false, false, true, Set.of());
        filter(dialog, "PT-DEL-B");
        combo(dialog, "cmbLoai").setSelectedItem("Dầu nhớt");
        combo(dialog, "cmbHang").setSelectedItem("Hãng xóa");
        check(table(dialog).getRowCount() == 1 && table(dialog).convertRowIndexToModel(0) == 1, "Filtered delete maps view row zero to model row one");
        return dialog;
    }

    private static void deferredDelete() throws Exception {
        TestDialog dialog = edt(QuoteMaterialBatchSmoke::deletionDialog);
        List<Snapshot> before = edt(() -> snapshots(rows(dialog)));
        edt(() -> {
            dialog.confirm = false;
            clickEditorDelete(dialog);
            check(dialog.confirmations == 0, "Delete confirmation is deferred, not inside button's EDT callback");
            return null;
        });
        timerBarrier();
        edt(() -> {
            check(dialog.confirmations == 1 && dialog.target.getMaChiTiet().equals("DEL-B"), "Deferred confirmation targets correct filtered model snapshot");
            check(snapshots(rows(dialog)).equals(before) && table(dialog).getRowCount() == 1,
                    "Confirmation No keeps draft and filter unchanged");
            dialog.confirm = true;
            clickEditorDelete(dialog);
            check(rows(dialog).size() == 3, "No removal before invokeLater callback");
            return null;
        });
        timerBarrier();
        edt(() -> {
            check(dialog.confirmations == 2 && rows(dialog).size() == 2
                    && rows(dialog).get(0).getMaChiTiet().equals("DEL-A") && rows(dialog).get(1).getMaChiTiet().equals("DEL-C"),
                    "Actual editor JButton action removes only correct model row");
            assertDeleteFilters(dialog);
            check(dialog.getKetQua() == null, "Delete remains a draft operation until Save");
            button(dialog, "btnLuu").doClick(0);
            check(dialog.getKetQua().size() == 2, "Save after filtered deletion retains remaining hidden rows");
            return null;
        });
    }

    private static void invalidEditorBlocksDelete() throws Exception {
        TestDialog dialog = edt(QuoteMaterialBatchSmoke::deletionDialog);
        edt(() -> {
            JTable table = table(dialog);
            check(table.editCellAt(0, table.convertColumnIndexToView(2)), "Quantity editor starts before deletion attempt");
            JTextField quantity = find(table.getEditorComponent(), JTextField.class);
            quantity.setText("0");
            check(!table.getCellEditor().stopCellEditing(), "Invalid editor refuses commit");
            // A JTable can have only one editor. Exercise the delete guard directly
            // without replacing the invalid editor with the delete cell editor.
            // The real delete JButton/invokeLater path is tested separately above.
            Method remove = VatTuDichVuDialog.class.getDeclaredMethod("xoaVatTu", ChiTietBaoGia.class);
            remove.setAccessible(true);
            remove.invoke(dialog, rows(dialog).get(1));
            check(dialog.confirmations == 0 && rows(dialog).size() == 3 && table.isEditing(),
                    "Invalid editor blocks deletion before confirmation or removal");
            int picks = dialog.picks;
            add(dialog);
            check(dialog.picks == picks, "Invalid editor also blocks Add picker");
            button(dialog, "btnLuu").doClick(0);
            check(dialog.getKetQua() == null && table.isEditing(), "Invalid editor blocks Save");
            check(quantity.getText().equals("0"), "Invalid edit text retained for correction");
            table.getCellEditor().cancelCellEditing();
            findButton(dialog, "Hủy").doClick(0);
            check(dialog.getKetQua() == null, "Cancel invalid editor publishes no result");
            return null;
        });
    }

    private static void realConfirmation() throws Exception {
        List<ChiTietBaoGia> source = new ArrayList<>(deletionRows());
        List<Snapshot> original = snapshots(source);
        TestDialog dialog = edt(() -> {
            TestDialog d = deletionDialog(source);
            d.realConfirmation = true;
            // Make catalog name differ, proving confirmation uses the immutable snapshot.
            source.get(1).getPhuTung().setTenPhuTung("Nominal catalog name must not appear");
            return d;
        });
        List<ChiTietBaoGia> identities = edt(() -> new ArrayList<>(rows(dialog)));
        answerRealConfirmation(dialog, JOptionPane.NO_OPTION);
        edt(() -> {
            check(dialog.confirmations == 1 && dialog.target == identities.get(1), "Real No confirmation targets filtered model snapshot");
            check(rows(dialog).equals(identities) && snapshots(rows(dialog)).equals(original)
                    && table(dialog).getRowCount() == 1, "Actual JOptionPane No leaves draft identities, snapshots and filter unchanged");
            check(snapshots(source).equals(original) && dialog.getKetQua() == null, "Real No keeps source unchanged and result unpublished");
            return null;
        });
        answerRealConfirmation(dialog, JOptionPane.YES_OPTION);
        edt(() -> {
            check(dialog.confirmations == 2 && dialog.target == identities.get(1), "Separate real Yes confirmation targets same correct row");
            check(rows(dialog).equals(List.of(identities.get(0), identities.get(2))), "Actual JOptionPane Yes removes only intended filtered model row");
            assertDeleteFilters(dialog);
            check(snapshots(source).equals(original) && source.size() == 3, "Real confirmation removal does not mutate caller source");
            findButton(dialog, "Hủy").doClick(0);
            check(!dialog.isDisplayable() && dialog.getKetQua() == null && snapshots(source).equals(original),
                    "Cancel after real confirmed deletion still returns null and preserves original snapshots");
            check(dialog.errors.isEmpty(), "Actual confirmation flow reports no errors");
            return null;
        });
    }

    private static void answerRealConfirmation(TestDialog dialog, int answer) throws Exception {
        CountDownLatch answered = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        Timer responder = edt(() -> {
            Timer timer = new Timer(40, null);
            timer.addActionListener(e -> {
                for (Window owned : dialog.getOwnedWindows()) {
                    if (!(owned instanceof JDialog confirm) || !owned.isShowing()) continue;
                    JOptionPane pane = find(confirm, JOptionPane.class);
                    if (pane == null) continue;
                    timer.stop();
                    try {
                        check(confirm.isModal() && confirm.getTitle().equals("Xóa vật tư"), "Actual owned modal confirmation is displayed");
                        String expected = "Xóa vật tư “Dòng cần xóa” khỏi dịch vụ?\nChỉ áp dụng khi Lưu vật tư; không xóa khỏi kho/danh mục.";
                        check(expected.equals(pane.getMessage()), "Actual JOptionPane displays exact historical snapshot name and draft-only warning");
                        check(pane.getOptionType() == JOptionPane.YES_NO_OPTION && pane.getMessageType() == JOptionPane.WARNING_MESSAGE,
                                "Actual delete confirmation uses Yes/No warning contract");
                    } catch (Throwable ex) { failure.set(ex); }
                    finally {
                        // Runs inside the genuine modal secondary event loop; no Robot/DB needed.
                        pane.setValue(answer);
                        answered.countDown();
                    }
                    return;
                }
                if (System.nanoTime() > deadline) {
                    timer.stop();
                    failure.set(new AssertionError("Timed out waiting for owned delete JOptionPane"));
                    for (Window owned : dialog.getOwnedWindows()) owned.dispose();
                    answered.countDown();
                }
            });
            timer.start();
            clickEditorDelete(dialog);
            return timer;
        });
        try {
            check(answered.await(7, TimeUnit.SECONDS), "Real confirmation responder completed within timeout");
            timerBarrier(); // deletion resumes only after the modal loop exits
            if (failure.get() != null) throw new AssertionError("Real confirmation responder failed", failure.get());
        } finally {
            edt(() -> { responder.stop(); return null; });
        }
    }

    private static void assertDeleteFilters(TestDialog dialog) throws Exception {
        check(table(dialog).getRowCount() == 0 && text(dialog).getText().equals("PT-DEL-B")
                && combo(dialog, "cmbLoai").getSelectedItem().equals("Dầu nhớt")
                && combo(dialog, "cmbHang").getSelectedItem().equals("Hãng xóa"),
                "Deleting last matching brand preserves search/type/brand filters and empty filtered view");
    }

    private static void robotDelete() throws Exception {
        TestDialog dialog = edt(QuoteMaterialBatchSmoke::deletionDialog);
        Robot robot = new Robot();
        robot.setAutoDelay(100);
        edt(() -> { dialog.toFront(); dialog.requestFocus(); return null; });
        robot.waitForIdle();
        robot.delay(350);
        Point click = edt(() -> {
            JTable table = table(dialog);
            check(!table.isEditing(), "Robot starts on renderer, not an already-open editor");
            int col = table.convertColumnIndexToView(7);
            Rectangle cell = table.getCellRect(0, col, true);
            Component renderer = table.prepareRenderer(table.getCellRenderer(0, col), 0, col);
            renderer.setBounds(0, 0, cell.width, cell.height);
            layout(renderer);
            JButton delete = findButton(renderer, "Xóa");
            check(delete != null && delete.isVisible() && delete.getWidth() > 0, "Rendered Xóa button has clickable geometry");
            Point center = SwingUtilities.convertPoint(delete, delete.getWidth() / 2, delete.getHeight() / 2, renderer);
            Point screen = table.getLocationOnScreen();
            return new Point(screen.x + cell.x + center.x, screen.y + cell.y + center.y);
        });
        robot.mouseMove(click.x, click.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        robot.waitForIdle();
        timerBarrier();
        edt(() -> {
            check(dialog.confirmations == 1, "First real Robot click on rendered Xóa opens confirmation exactly once");
            check(dialog.target != null && dialog.target.getMaChiTiet().equals("DEL-B"), "Robot confirmation captures correct filtered model target");
            check(rows(dialog).size() == 2 && rows(dialog).stream().noneMatch(r -> r.getMaChiTiet().equals("DEL-B")),
                    "Robot Yes confirmation removes exactly intended row on first click");
            assertDeleteFilters(dialog);
            dialog.dispose();
            return null;
        });
    }

    private static void robotEscape() throws Exception {
        List<ChiTietBaoGia> source = deletionRows();
        List<Snapshot> before = snapshots(source);
        TestDialog dialog = edt(() -> {
            TestDialog d = open(source, true, false, false, true, Set.of());
            d.next = List.of(row("ESC-NEW", part("PT-ESC", "Phụ tùng", "Esc", 10), "Esc draft", "Bộ", 1, 10, true, 0));
            add(d);
            d.toFront();
            text(d).requestFocusInWindow();
            return d;
        });
        Robot robot = new Robot();
        robot.waitForIdle();
        robot.delay(300);
        robot.keyPress(KeyEvent.VK_ESCAPE);
        robot.keyRelease(KeyEvent.VK_ESCAPE);
        robot.waitForIdle();
        timerBarrier();
        edt(() -> {
            check(!dialog.isDisplayable() && dialog.getKetQua() == null, "Real Escape cancels unsaved batch from focused search field");
            check(snapshots(source).equals(before), "Robot Escape leaves all caller snapshots unchanged");
            return null;
        });
    }

    private static void screenshots(Path output) throws Exception {
        TestDialog dialog = open(deletionRows(), true, false, false, true, Set.of());
        for (int[] size : new int[][] {{960, 500}, {1280, 768}}) {
            dialog.setSize(size[0], size[1]);
            dialog.validate();
            layout(dialog);
            JTable table = table(dialog);
            int col = table.convertColumnIndexToView(7);
            Rectangle delete = table.getCellRect(0, col, true);
            check(col == table.getColumnCount() - 1 && delete.width >= 70 && table.getVisibleRect().contains(delete),
                    "Xóa column visible and usable at " + size[0] + "x" + size[1]);
            JButton save = button(dialog, "btnLuu");
            check(save.isShowing() && save.getWidth() >= save.getPreferredSize().width, "Save button fits desktop layout");
            BufferedImage image = new BufferedImage(size[0], size[1], BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            try { dialog.printAll(g); } finally { g.dispose(); }
            Path file = output.resolve("quote-material-batch-" + size[0] + "x" + size[1] + ".png");
            check(ImageIO.write(image, "png", file.toFile()) && Files.size(file) > 1000, "Screenshot written with Xóa column: " + file.getFileName());
        }
        dialog.dispose();
    }

    private static final class TestDialog extends VatTuDichVuDialog {
        private static final long serialVersionUID = 1L;
        List<ChiTietBaoGia> next;
        final List<RuntimeException> errors = new ArrayList<>();
        int picks;
        int confirmations;
        boolean confirm = true;
        boolean realConfirmation;
        ChiTietBaoGia target;

        TestDialog(List<ChiTietBaoGia> source, boolean edit, boolean approve, boolean supplement,
                boolean selected, Set<String> approved) {
            super((Window) null, parent(), source, edit, approve, supplement, selected, approved);
        }
        @Override protected List<ChiTietBaoGia> chonVatTu() {
            picks++;
            try { check(!button(this, "btnThem").isEnabled(), "Add is disabled while picker hook runs"); }
            catch (Exception ex) { throw new AssertionError(ex); }
            return next;
        }
        @Override protected boolean xacNhanXoa(ChiTietBaoGia row) {
            check(SwingUtilities.isEventDispatchThread(), "Delete confirmation runs on EDT");
            confirmations++;
            target = row;
            return realConfirmation ? super.xacNhanXoa(row) : confirm;
        }
        @Override protected void baoLoi(RuntimeException ex) { errors.add(ex); }
    }

    private record Snapshot(String id, BaoGia quote, DichVu service, PhuTung part, String name,
            String unit, double quantity, long price, boolean selected, long vat, long total) { }

    private static List<Snapshot> snapshots(List<ChiTietBaoGia> rows) {
        return rows.stream().map(r -> new Snapshot(r.getMaChiTiet(), r.getBaoGia(), r.getDichVu(), r.getPhuTung(),
                r.getTenHangMuc(), r.getDonViTinh(), r.getSoLuong(), r.getDonGia(), r.isDaChon(), r.getThueSuatVAT(), r.getThanhTien())).toList();
    }
    private static ChiTietBaoGia parent() {
        return new ChiTietBaoGia("PARENT", null, SERVICE, null, "Dịch vụ snapshot", "Lần", 1, 100, true, 8250);
    }
    private static PhuTung part(String code, String type, String brand, double stock) {
        return new PhuTung(code, "Danh mục " + code, type, brand, "Bộ", 1, 1000, stock, 0, 0,
                "resources/images/phutung/mac_dinh.png", true, 10000);
    }
    private static ChiTietBaoGia row(String id, PhuTung p, String name, String unit, double quantity,
            long price, boolean selected, long vat) {
        return new ChiTietBaoGia(id, null, SERVICE, p, name, unit, quantity, price, selected, vat);
    }
    private static TestDialog open(List<ChiTietBaoGia> rows, boolean edit, boolean approve,
            boolean supplement, boolean selected, Set<String> approved) {
        check(SwingUtilities.isEventDispatchThread(), "Dialog construction is on EDT");
        TestDialog dialog = new TestDialog(rows, edit, approve, supplement, selected, approved);
        WINDOWS.add(dialog);
        dialog.setModalityType(Dialog.ModalityType.MODELESS);
        dialog.setLocation(20, 25);
        dialog.setVisible(true);
        dialog.validate();
        return dialog;
    }
    private static Object field(TestDialog dialog, String name) throws Exception {
        Field field = VatTuDichVuDialog.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(dialog);
    }
    @SuppressWarnings("unchecked")
    private static List<ChiTietBaoGia> rows(TestDialog dialog) throws Exception { return (List<ChiTietBaoGia>) field(dialog, "banNhap"); }
    private static JTable table(TestDialog dialog) throws Exception { return (JTable) field(dialog, "tblVatTu"); }
    private static JTextField text(TestDialog dialog) throws Exception { return (JTextField) field(dialog, "txtTimVatTu"); }
    private static JComboBox<?> combo(TestDialog dialog, String name) throws Exception { return (JComboBox<?>) field(dialog, name); }
    private static JButton button(TestDialog dialog, String name) throws Exception { return (JButton) field(dialog, name); }
    private static void filter(TestDialog dialog, String filter) throws Exception { text(dialog).setText(filter); }
    private static void add(TestDialog dialog) throws Exception { button(dialog, "btnThem").doClick(0); }
    private static void clickEditorDelete(TestDialog dialog) throws Exception {
        JTable table = table(dialog);
        check(table.editCellAt(0, table.convertColumnIndexToView(7)), "Actual delete cell editor starts");
        JButton delete = findButton(table.getEditorComponent(), "Xóa");
        check(delete != null && delete.isEnabled(), "Actual editor supplies enabled Xóa JButton");
        delete.doClick(0);
    }
    private static void escapeBinding(TestDialog dialog) {
        Object key = dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke("ESCAPE"));
        Action action = dialog.getRootPane().getActionMap().get(key);
        check(action != null, "Escape is registered in root-pane window input map");
        action.actionPerformed(new ActionEvent(dialog, ActionEvent.ACTION_PERFORMED, "ESCAPE"));
    }
    private static JButton findButton(Component root, String text) {
        if (root instanceof JButton button && text.equals(button.getText())) return button;
        if (root instanceof Container container) for (Component child : container.getComponents()) {
            JButton found = findButton(child, text);
            if (found != null) return found;
        }
        return null;
    }
    private static <T> T find(Component root, Class<T> type) {
        if (type.isInstance(root)) return type.cast(root);
        if (root instanceof Container container) for (Component child : container.getComponents()) {
            T found = find(child, type);
            if (found != null) return found;
        }
        return null;
    }
    private static void layout(Component root) {
        if (root instanceof Container container) {
            container.doLayout();
            for (Component child : container.getComponents()) layout(child);
        }
    }
    private static <T> T edt(Callable<T> action) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Nested EDT driver would hide deferred actions");
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try { result.set(action.call()); }
            catch (Throwable ex) { failure.set(ex); }
        });
        if (failure.get() instanceof Error error) throw error;
        if (failure.get() instanceof Exception ex) throw ex;
        return result.get();
    }
    private static void timerBarrier() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        edt(() -> {
            Timer timer = new Timer(80, e -> done.countDown());
            timer.setRepeats(false);
            timer.start();
            return null;
        });
        if (!done.await(5, TimeUnit.SECONDS)) throw new AssertionError("EDT timer barrier timed out");
        edt(() -> null);
    }
    @FunctionalInterface private interface TestCase { void run() throws Exception; }
    private static void run(String name, TestCase test) throws Exception {
        try {
            test.run();
            System.out.println("PASS " + name);
        } catch (Exception | AssertionError ex) {
            FAILURES.add("FAIL " + name + ": " + ex);
            ex.printStackTrace(System.err);
        } finally {
            edt(() -> { for (TestDialog dialog : WINDOWS) dialog.dispose(); return null; });
        }
    }
    private static void check(boolean ok, String message) {
        assertions++;
        if (!ok) throw new AssertionError(message);
    }
}