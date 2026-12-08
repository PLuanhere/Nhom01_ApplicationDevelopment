import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.KyNang;
import entity.PhuTung;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import ui.dialog.kiemtra.VatTuDichVuDialog;

/** Real material dialog with fixture snapshots only; no JDBC or database writes. */
public final class QuoteMaterialSearchSmoke {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        Path output = args.length > 0 ? Path.of(args[0]) : null;
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                ThemeFlatLaf.caiDat();
                verify(output);
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) throw new AssertionError(failure.get());
        verifyMouse();
        System.out.println("PASS QuoteMaterialSearchSmoke: " + assertions + " assertions; real Swing dialog, no DB");
    }

    private static void verify(Path output) throws Exception {
        DichVu service = new DichVu("DV-TIM", "Bảo dưỡng động cơ", "Bảo dưỡng",
                new KyNang("KN-TIM", "Động cơ", ""), "Lần", 150000, 30, "", true, 10000);
        ChiTietBaoGia parent = new ChiTietBaoGia("DV", null, service, null,
                service.getTenDichVu(), "Lần", 1, 150000, true, 10000);
        List<ChiTietBaoGia> original = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            String name = i == 12 ? "Dầu động cơ [5W-30]" : "Lọc dầu " + i;
            PhuTung stock = new PhuTung("PT-" + i, "Tên danh mục mới " + i,
                    i % 2 == 0 ? "Dầu nhớt" : "Phụ tùng", i == 13 ? "" : i % 3 == 0 ? "Toyota" : "Bosch",
                    "lít", 10000, 123456, 100, 0, 0, "resources/images/phutung/mac_dinh.png", true);
            original.add(new ChiTietBaoGia("CT-" + i, null, service, stock, name, "lít", 1, 123456, true, 8250));
        }
        VatTuDichVuDialog dialog = new VatTuDichVuDialog(null, parent, original, true, false, false, true, Set.of());
        try {
            dialog.setModalityType(java.awt.Dialog.ModalityType.MODELESS);
            dialog.setVisible(true);
            JTable table = (JTable) get(dialog, "tblVatTu");
            JTextField search = (JTextField) get(dialog, "txtTimVatTu");
            JLabel result = (JLabel) get(dialog, "lblKetQuaTim");
            JLabel total = (JLabel) get(dialog, "lblTong");
            JComboBox<?> type = (JComboBox<?>) get(dialog, "cmbLoai");
            JComboBox<?> brand = (JComboBox<?>) get(dialog, "cmbHang");
            check(table.getRowCount() == 14 && result.getText().contains("14 / 14"), "All draft rows visible initially");
            String before = total.getText();
            check(type.getItemCount() == 5 && type.getItemAt(0).equals("Tất cả loại"), "Same material types as add-material picker");
            check(brand.getItemCount() == 3 && brand.getItemAt(0).equals("Tất cả hãng"), "Brand list is unique and skips blank names");
            type.setSelectedItem("Dầu nhớt");
            check(table.getRowCount() == 7, "Type filter narrows draft rows");
            brand.setSelectedItem("Toyota");
            check(table.getRowCount() == 3, "Type and brand filters use AND");
            search.setText("dong co");
            check(table.getRowCount() == 1 && table.convertRowIndexToModel(0) == 12, "Search combines with both dropdown filters");
            brand.setSelectedItem("Bosch");
            check(table.getRowCount() == 0 && result.getText().contains("Không tìm thấy"), "Combined unmatched filters show empty message");
            search.setText("");
            check(table.getRowCount() == 4, "Clearing keyword retains selected type and brand");
            type.setSelectedItem("Nước làm mát");
            check(table.getRowCount() == 0 && result.getText().contains("Không tìm thấy"), "Dropdown-only empty result is explained");
            type.setSelectedIndex(0);
            brand.setSelectedIndex(0);
            check(table.getRowCount() == 14 && total.getText().equals(before), "Reset filters restores blank-brand rows without changing totals");
            search.setText("  DAU   DONG CO  ");
            check(table.getRowCount() == 1 && table.convertRowIndexToModel(0) == 12, "Unaccented, case-insensitive search across all rows");
            check(total.getText().equals(before), "Filtering never changes complete draft total");
            search.setText("dẦu động cơ");
            check(table.getRowCount() == 1, "Accented search includes Vietnamese đ");
            search.setText("pt-12");
            check(table.getRowCount() == 1 && table.convertRowIndexToModel(0) == 12, "Search matches material code");
            check(table.prepareRenderer(table.getCellRenderer(0, 0), 0, 0) != null, "Filtered material renderer resolves correct model row");
            table.setRowSelectionInterval(0, 0);
            int deleteColumn = table.convertColumnIndexToView(7);
            check(deleteColumn == table.getColumnCount() - 1 && table.isCellEditable(0, deleteColumn)
                            && button((Container) table.prepareRenderer(table.getCellRenderer(0, deleteColumn), 0, deleteColumn), "Xóa") != null,
                    "Inline delete is last column and targets filtered material row");
            check(table.editCellAt(0, 1), "Filtered material quantity remains editable");
            Container quantityEditor = (Container) table.getEditorComponent();
            JButton plus = button(quantityEditor, "+"), minus = button(quantityEditor, "−");
            check(plus != null && minus != null, "Material quantity editor provides minus/plus buttons");
            plus.doClick(0);
            check(draft(dialog).get(12).getSoLuong() == 1.01 && draft(dialog).get(0).getSoLuong() == 1,
                    "Plus increments liters by 0.01 on correct filtered model row");
            check(!total.getText().equals(before)
                            && table.getValueAt(0, 5).equals(ui.screen.kiemtra.GiaoDienBaoGia.tien(draft(dialog).get(12).getThanhTien())),
                    "Plus immediately updates line gross and full draft total");
            minus.doClick(0);
            check(draft(dialog).get(12).getSoLuong() == 1 && total.getText().equals(before), "Minus reverses increment without floating-point drift");
            text(quantityEditor).setText("0,01");
            check(table.getCellEditor().stopCellEditing(), "Accept minimum fractional liter quantity");
            check(table.editCellAt(0, 1), "Reopen minimum quantity editor");
            quantityEditor = (Container) table.getEditorComponent();
            check(!button(quantityEditor, "−").isEnabled(), "Minus disabled at minimum 0.01 liter");
            text(quantityEditor).setText("invalid");
            button(quantityEditor, "+").doClick(0);
            check(text(quantityEditor).getText().equals("invalid") && draft(dialog).get(12).getSoLuong() == 0.01
                            && !table.getCellEditor().stopCellEditing(), "Invalid input blocks increment/commit and retains entered value");
            text(quantityEditor).setText("1,001");
            check(!table.getCellEditor().stopCellEditing(), "Reject more than two fractional digits");
            text(quantityEditor).setText("0");
            check(!table.getCellEditor().stopCellEditing(), "Reject zero quantity without losing editor");
            text(quantityEditor).setText("-1");
            check(!table.getCellEditor().stopCellEditing(), "Reject negative quantity");
            text(quantityEditor).setText("2,5");
            check(table.getCellEditor().stopCellEditing(), "Fractional liters commit through existing validation");
            List<ChiTietBaoGia> draft = draft(dialog);
            check(draft.get(12).getSoLuong() == 2.5 && draft.get(0).getSoLuong() == 1, "Edit updates only correct filtered material");
            check(original.get(12).getSoLuong() == 1 && draft.get(12).getThueSuatVAT() == 8250,
                    "Search/edit preserves original data and VAT snapshot");
            search.setText("[5W-30]");
            check(table.getRowCount() == 1, "Search treats regex punctuation as literal text");
            search.setText("Không tồn tại");
            check(table.getRowCount() == 0 && result.getText().contains("Không tìm thấy"),
                    "Empty search result is explained and has no delete row");
            search.postActionEvent();
            check(dialog.getKetQua() == null, "Enter in search does not save draft via default button");
            search.setText("Tên danh mục mới");
            check(table.getRowCount() == 0, "Search follows displayed quote snapshot, not changed catalog name");
            search.setText("");
            check(table.getRowCount() == 14 && draft.get(12).getSoLuong() == 2.5, "Clear search restores all rows and edits");
            search.setText("pt-12");
            draft.remove(0);
            call(dialog, "veBang");
            check(table.getRowCount() == 1 && table.convertRowIndexToModel(0) == 11,
                    "Rebuilding after removal keeps filter and correct shifted model index");
            draft.add(0, original.get(0));
            call(dialog, "veBang");
            search.setText("");
            for (Dimension size : new Dimension[] {new Dimension(960, 500), new Dimension(1080, 640), new Dimension(1280, 768)}) {
                dialog.setSize(size);
                dialog.validate();
                layout(dialog);
                check(search.getWidth() >= search.getPreferredSize().width && search.getHeight() > 0,
                        "Search field fits dialog at " + size.width);
                check(type.getY() == search.getY() && brand.getY() == search.getY()
                                && brand.getX() + brand.getWidth() <= brand.getParent().getWidth(),
                        "Dropdown filters fit next to search without wrapping at " + size.width);
                check(table.getParent().getHeight() >= table.getRowHeight(), "Table retains at least one complete row at " + size.width);
                Container renderer = (Container) table.prepareRenderer(table.getCellRenderer(0, 1), 0, 1);
                renderer.setSize(table.getColumnModel().getColumn(1).getWidth(), table.getRowHeight());
                layout(renderer);
                for (String label : new String[] {"−", "+"}) {
                    JButton control = button(renderer, label);
                    check(control.getWidth() == 20 && control.getHeight() == 28, "Quantity button fits at " + size.width + ": " + label);
                }
            }
            search.setText("pt-12");
            type.setSelectedItem("Dầu nhớt");
            brand.setSelectedItem("Toyota");
            if (output != null) {
                Files.createDirectories(output);
                BufferedImage image = new BufferedImage(dialog.getContentPane().getWidth(), dialog.getContentPane().getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics();
                try { dialog.getContentPane().printAll(g); } finally { g.dispose(); }
                ImageIO.write(image, "png", output.resolve("quote-material-search.png").toFile());
            }
            call(dialog, "luu");
            check(dialog.getKetQua().size() == 14 && dialog.getKetQua().get(12).getSoLuong() == 2.5,
                    "Saving filtered draft includes hidden materials and edited quantity");
        } finally { dialog.dispose(); }

        for (boolean legacy : new boolean[] {false, true}) {
            VatTuDichVuDialog readOnly = new VatTuDichVuDialog(null, legacy ? null : parent, original,
                    false, false, false, false, Set.of());
            try {
                JTextField search = (JTextField) get(readOnly, "txtTimVatTu");
                JTable table = (JTable) get(readOnly, "tblVatTu");
                search.setText("pt-12");
                ((JComboBox<?>) get(readOnly, "cmbLoai")).setSelectedItem("Dầu nhớt");
                ((JComboBox<?>) get(readOnly, "cmbHang")).setSelectedItem("Toyota");
                check(table.getRowCount() == 1 && !table.isCellEditable(0, 1), "Search works in read-only/legacy mode: " + legacy);
                check(table.convertColumnIndexToView(7) == -1 && !table.getModel().isCellEditable(0, 7),
                        "Read-only/legacy hides and locks delete column");
                check(!((JButton) get(readOnly, "btnLuu")).isVisible(), "Search does not unlock saved document");
                Container renderer = (Container) table.prepareRenderer(table.getCellRenderer(0, 1), 0, 1);
                check(!button(renderer, "+").isVisible() && !button(renderer, "−").isVisible(), "Readonly/legacy quantity hides controls");
            } finally { readOnly.dispose(); }
        }
        VatTuDichVuDialog supplement = new VatTuDichVuDialog(null, parent, original, true, false, true, true, Set.of());
        try {
            JTextField search = (JTextField) get(supplement, "txtTimVatTu");
            JTable table = (JTable) get(supplement, "tblVatTu");
            search.setText("pt-12");
            check(table.editCellAt(0, 3), "Supplement price editable while filtered");
            ((JTextField) table.getEditorComponent()).setText("222222");
            search.setText("pt-0");
            check(!table.isEditing() && draft(supplement).get(12).getDonGia() == 222222
                            && draft(supplement).get(0).getDonGia() == 123456,
                    "Changing filter commits valid pending edit to original model row");
            search.setText("pt-12");
            check(table.editCellAt(0, 1), "Begin quantity edit before changing dropdown");
            text((Container) table.getEditorComponent()).setText("3,5");
            ((JComboBox<?>) get(supplement, "cmbHang")).setSelectedItem("Bosch");
            check(!table.isEditing() && draft(supplement).get(12).getSoLuong() == 3.5 && table.getRowCount() == 0,
                    "Dropdown change commits correct model row before hiding it");
            PhuTung added = new PhuTung("PT-NEW", "Vật tư mới", "Vật tư tiêu hao", "Hãng mới",
                    "cái", 10, 100, 10, 0, 0, "", true);
            draft(supplement).add(new ChiTietBaoGia("CT-NEW", null, service, added, "Vật tư mới", "cái", 1, 100, true, 0));
            call(supplement, "veBang");
            JComboBox<?> brands = (JComboBox<?>) get(supplement, "cmbHang");
            check(brands.getSelectedItem().equals("Bosch") && brands.getItemCount() == 4,
                    "Rebuilding refreshes brand options without losing active filter");
            search.setText("");
            brands.setSelectedItem("Hãng mới");
            check(table.getRowCount() == 1 && table.convertRowIndexToModel(0) == 14, "New brand is immediately filterable");
            check(table.editCellAt(0, 1), "Discrete unit quantity remains editable");
            Container controls = (Container) table.getEditorComponent();
            check(!button(controls, "−").isEnabled(), "Discrete unit cannot decrease below one");
            button(controls, "+").doClick(0);
            check(draft(supplement).get(14).getSoLuong() == 2, "Discrete plus increments by one");
            button(controls, "−").doClick(0);
            check(draft(supplement).get(14).getSoLuong() == 1 && !button(controls, "−").isEnabled(), "Discrete minus returns to one and disables");
            text(controls).setText("1,5");
            button(controls, "+").doClick(0);
            check(!table.getCellEditor().stopCellEditing() && draft(supplement).get(14).getSoLuong() == 1,
                    "Discrete unit rejects fractional entry and plus does not silently round it");
            table.getCellEditor().cancelCellEditing();
            draft(supplement).remove(14);
            call(supplement, "veBang");
            check(table.getRowCount() == 0 && brands.getSelectedItem().equals("Hãng mới"),
                    "Removing last material of selected brand does not silently clear filter");
        } finally { supplement.dispose(); }
        VatTuDichVuDialog empty = new VatTuDichVuDialog(null, parent, List.of(), true, false, false, true, Set.of());
        try {
            JTextField search = (JTextField) get(empty, "txtTimVatTu");
            search.setText("dau");
            check(((JTable) get(empty, "tblVatTu")).getRowCount() == 0, "Search accepts initially empty service");
            search.setText("");
            check(((JLabel) get(empty, "lblKetQuaTim")).getText().contains("0 / 0"), "Empty service count restores after clear");
        } finally { empty.dispose(); }
        ChiTietBaoGia maximum = new ChiTietBaoGia("MAX", null, service, original.get(0).getPhuTung(),
                "Giới hạn số lượng", "lít", 99999999.99, 1, true, 0);
        ChiTietBaoGia expensive = new ChiTietBaoGia("OVERFLOW", null, service, original.get(0).getPhuTung(),
                "Giới hạn tiền", "cái", 1, Long.MAX_VALUE, true, 0);
        for (ChiTietBaoGia limit : List.of(maximum, expensive)) {
            VatTuDichVuDialog limited = new VatTuDichVuDialog(null, parent, List.of(limit), true, false, false, true, Set.of());
            try {
                JTable table = (JTable) get(limited, "tblVatTu");
                table.editCellAt(0, 1);
                Container editor = (Container) table.getEditorComponent();
                String value = text(editor).getText();
                button(editor, "+").doClick(0);
                check(text(editor).getText().equals(value) && draft(limited).get(0).getSoLuong() == limit.getSoLuong(),
                        "Increment at quantity/money limit preserves original value: " + limit.getMaChiTiet());
            } finally { limited.dispose(); }
        }
    }

    private static void verifyMouse() throws Exception {
        AtomicReference<VatTuDichVuDialog> window = new AtomicReference<>();
        AtomicReference<JTable> table = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    DichVu service = new DichVu("DV-MOUSE", "Thử nút số lượng", "Bảo dưỡng",
                            new KyNang("KN", "Kiểm tra", ""), "Lần", 100, 30, "", true);
                    PhuTung stock = new PhuTung("PT-MOUSE", "Vật tư", "Phụ tùng", "Toyota", "cái", 1, 100, 10, 0, 0, "", true);
                    ChiTietBaoGia parent = new ChiTietBaoGia("DV", null, service, null, "Dịch vụ", "Lần", 1, 100, true);
                    ChiTietBaoGia material = new ChiTietBaoGia("PT", null, service, stock, "Vật tư", "cái", 1, 100, true);
                    VatTuDichVuDialog dialog = new VatTuDichVuDialog(null, parent, List.of(material), true, false, false, true, Set.of());
                    window.set(dialog);
                    table.set((JTable) get(dialog, "tblVatTu"));
                    dialog.setModalityType(java.awt.Dialog.ModalityType.MODELESS);
                    dialog.setVisible(true);
                    dialog.toFront();
                } catch (Throwable ex) { failure.set(ex); }
            });
            if (failure.get() != null) throw new AssertionError(failure.get());
            Robot robot = new Robot();
            robot.setAutoDelay(100);
            robot.waitForIdle();
            for (String label : new String[] {"+", "+", "−"}) {
                AtomicReference<Point> target = new AtomicReference<>();
                SwingUtilities.invokeAndWait(() -> {
                    JTable tbl = table.get();
                    Rectangle cell = tbl.getCellRect(0, 1, false);
                    Container controls = tbl.isEditing() ? (Container) tbl.getEditorComponent()
                            : (Container) tbl.prepareRenderer(tbl.getCellRenderer(0, 1), 0, 1);
                    controls.setSize(cell.width, cell.height);
                    layout(controls);
                    JButton btn = button(controls, label);
                    Point point = SwingUtilities.convertPoint(btn, btn.getWidth() / 2, btn.getHeight() / 2, controls);
                    point.translate(cell.x, cell.y);
                    SwingUtilities.convertPointToScreen(point, tbl);
                    target.set(point);
                });
                robot.mouseMove(target.get().x, target.get().y);
                robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
                robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
                robot.waitForIdle();
            }
            SwingUtilities.invokeAndWait(() -> {
                try {
                    check(draft(window.get()).get(0).getSoLuong() == 2, "Real mouse first click and repeated plus/minus update quantity immediately");
                    check(table.get().getSelectedRow() == 0, "Real mouse quantity buttons retain row selection");
                } catch (Throwable ex) { failure.set(ex); }
            });
            if (failure.get() != null) throw new AssertionError(failure.get());
        } finally {
            SwingUtilities.invokeAndWait(() -> { if (window.get() != null) window.get().dispose(); });
        }
    }

    @SuppressWarnings("unchecked") private static List<ChiTietBaoGia> draft(Object dialog) throws Exception {
        return (List<ChiTietBaoGia>) get(dialog, "banNhap");
    }
    private static Object get(Object dialog, String name) throws Exception {
        Field field = VatTuDichVuDialog.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(dialog);
    }
    private static Object call(Object dialog, String name) throws Exception {
        Method method = VatTuDichVuDialog.class.getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(dialog);
    }
    private static void layout(Container root) {
        root.doLayout();
        for (Component child : root.getComponents()) if (child instanceof Container nested) layout(nested);
    }
    private static JTextField text(Container root) {
        for (Component child : root.getComponents()) {
            if (child instanceof JTextField txt) return txt;
            if (child instanceof Container nested) {
                JTextField found = text(nested);
                if (found != null) return found;
            }
        }
        return null;
    }
    private static JButton button(Container root, String label) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton btn && label.equals(btn.getText())) return btn;
            if (child instanceof Container nested) {
                JButton found = button(nested, label);
                if (found != null) return found;
            }
        }
        return null;
    }
    private static void check(boolean ok, String message) {
        assertions++;
        if (!ok) throw new AssertionError(message);
    }
}