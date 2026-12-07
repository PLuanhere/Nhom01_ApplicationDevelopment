import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.PhieuTiepNhanPanel;

/** Vòng đời CardLayout thật, chạy trên EDT/headless, không truy vấn hoặc ghi DB. */
public final class ReceptionFormResetSmoke {
    private static int assertions;
    private static final Xe XE = new Xe("XE-RESET", new KhachHang("KH-RESET", "Khách kiểm thử", "0901234567"),
            "51A-12345", "Toyota", "Vios");

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SwingUtilities.invokeAndWait(() -> {
            ThemeFlatLaf.caiDat();
            CardLayout layout = new CardLayout();
            JPanel cards = new JPanel(layout);
            AtomicInteger quayLai = new AtomicInteger();
            PhieuTiepNhanPanel[] ref = new PhieuTiepNhanPanel[1];
            PhieuTiepNhanPanel panel = new PhieuTiepNhanPanel(() -> {
                kiemTraTrong(ref[0]);
                quayLai.incrementAndGet();
                layout.show(cards, "khac");
            }, () -> { throw new AssertionError("Không được lưu DB trong smoke test"); });
            ref[0] = panel;
            cards.add(new JPanel(), "khac");
            cards.add(panel, "tiepNhan");
            // Tạo hierarchy hiển thị mà không cần JFrame/native desktop.
            cards.addNotify();
            try {
                kiemTraTrong(panel);
                check(panel.moTiepNhan(XE, null), "Mở tiếp nhận từ xe");
                layout.show(cards, "tiepNhan");
                check(panel.isShowing(), "Card tiếp nhận thực sự showing");
                check(get(panel, "cmbXe", JComboBox.class).getSelectedItem() == XE,
                        "Prefill trước khi mở card không bị xóa");
                dienForm(panel);
                layout.show(cards, "tiepNhan");
                check(get(panel, "txtKm", JTextField.class).getText().equals("12345"),
                        "Ở nguyên card không xóa dữ liệu");
                check(get(panel, "chkXacNhan", JCheckBox.class).isSelected(), "Xác nhận giữ khi chưa rời màn");
                layout.show(cards, "khac");
                check(!panel.isShowing(), "Đã rời card tiếp nhận");
                kiemTraTrong(panel);
                layout.show(cards, "tiepNhan");
                kiemTraTrong(panel);

                // Chỉ gõ tìm khách, chưa chọn gì và timer vẫn chờ chạy.
                get(panel, "txtTimKhach", JTextField.class).setText("Khách chưa chọn");
                check(get(panel, "henTraCuu", Timer.class).isRunning(), "Timer tra cứu đã được hẹn");
                layout.show(cards, "khac");
                kiemTraTrong(panel);

                // Xe quay lại: phải bỏ hồ sơ gốc và mở khóa lại phần chọn khách/xe.
                LocalDateTime now = LocalDateTime.of(2026, 12, 7, 9, 0);
                PhieuTiepNhan goc = new PhieuTiepNhan("PTN-RESET", XE, 100, "Nguyên vẹn", "", "Kiểm tra",
                        now, null, "HANG_CHO", now.plusHours(1));
                check(panel.moTiepNhan(XE, goc), "Mở lượt xe quay lại");
                layout.show(cards, "tiepNhan");
                check(!get(panel, "txtTimKhach", JTextField.class).isEnabled(), "Luồng quay lại khóa hồ sơ");
                dienForm(panel);
                button(panel, "Quay lại hồ sơ").doClick(0);
                check(quayLai.get() == 1, "Quay lại gọi callback sau khi reset");
                kiemTraTrong(panel);

                // Trạng thái sau lưu được mô phỏng trong RAM, tuyệt đối không gọi DAO.
                check(panel.moTiepNhan(XE, null), "Mở lượt khác không giữ xe cũ");
                layout.show(cards, "tiepNhan");
                dienForm(panel);
                set(panel, "daLuu", true);
                get(panel, "btnMoi", JButton.class).setVisible(true);
                get(panel, "txtGioNhan", JTextField.class).setText("07/12/2026 09:00");
                layout.show(cards, "khac");
                kiemTraTrong(panel);
                check(panel.moTiepNhanMoi(), "Mở phiếu mới sau khi rời màn");
                layout.show(cards, "tiepNhan");
                kiemTraTrong(panel);
            } finally {
                get(panel, "henTraCuu", Timer.class).stop();
                cards.removeNotify();
            }
        });
        System.out.println("PASS ReceptionFormResetSmoke: " + assertions + " assertions; no DB");
    }

    private static void dienForm(PhieuTiepNhanPanel panel) {
        set(panel, "dangTai", true);
        get(panel, "txtTimKhach", JTextField.class).setText("Khách kiểm thử");
        set(panel, "dangTai", false);
        get(panel, "txtKm", JTextField.class).setText("12345");
        get(panel, "txaYeuCau", JTextArea.class).setText("Kiểm tra phanh");
        get(panel, "txaTaiSan", JTextArea.class).setText("1 chìa khóa");
        get(panel, "txaTinhTrang", JTextArea.class).setText("Trầy cửa trái");
        get(panel, "chkNgoaiThatNguyenVen", JCheckBox.class).doClick(0);
        get(panel, "chkXacNhan", JCheckBox.class).doClick(0);
        check(get(panel, "btnLuu", JButton.class).isEnabled(), "Phiếu được xác nhận trước khi rời màn");
        get(panel, "lblTraCuu", JLabel.class).setToolTipText("Lỗi tra cứu cũ");
        get(panel, "lblTraCuu", JLabel.class).setForeground(ThemeFlatLaf.MAU_DO_CHU);
        set(panel, "oNhapLoi", get(panel, "txtKm", JTextField.class));
    }

    private static void kiemTraTrong(PhieuTiepNhanPanel panel) {
        for (String name : new String[] {"txtTimKhach", "txtKm", "txtGioNhan"}) {
            check(get(panel, name, JTextField.class).getText().isEmpty(), name + " phải trống");
        }
        for (String name : new String[] {"txaYeuCau", "txaTaiSan", "txaTinhTrang"}) {
            check(get(panel, name, JTextArea.class).getText().isEmpty(), name + " phải trống");
        }
        for (String name : new String[] {"cmbKhach", "cmbXe"}) {
            JComboBox<?> cmb = get(panel, name, JComboBox.class);
            check(cmb.getItemCount() == 0 && cmb.getSelectedItem() == null && !cmb.isEnabled(), name + " phải bỏ hồ sơ cũ");
        }
        check(get(panel, "txtTimKhach", JTextField.class).isEnabled(), "Mở khóa ô tìm khách");
        check(get(panel, "txaTinhTrang", JTextArea.class).isEnabled(), "Mở khóa hiện trạng");
        check(!get(panel, "chkNgoaiThatNguyenVen", JCheckBox.class).isSelected(), "Bỏ chọn ngoại thất");
        check(!get(panel, "chkXacNhan", JCheckBox.class).isSelected(), "Bỏ xác nhận khách");
        check(!get(panel, "btnLuu", JButton.class).isEnabled(), "Khóa lưu cho đến khi xác nhận lại");
        check(!get(panel, "btnMoi", JButton.class).isVisible(), "Ẩn nút lập phiếu tiếp theo");
        check(!get(panel, "daLuu", Boolean.class), "Bỏ trạng thái đã lưu");
        check(get(panel, "phieuGoc", PhieuTiepNhan.class) == null, "Bỏ liên kết phiếu gốc");
        check(get(panel, "oNhapLoi", Component.class) == null, "Bỏ ô lỗi cũ");
        check(get(panel, "lblPhieuGoc", JLabel.class).getText().isBlank(), "Bỏ nhãn hồ sơ gốc");
        check(get(panel, "lblKetQua", JLabel.class).getText().equals("Chưa lưu phiếu."), "Reset kết quả");
        check(get(panel, "lblHoSo", JLabel.class).getText().equals("<html>Chọn khách và xe để đối chiếu hồ sơ.</html>"),
                "Bỏ thông tin hồ sơ chỉ đọc");
        JLabel lbl = get(panel, "lblTraCuu", JLabel.class);
        check(lbl.getText().equals("Nhập một phần tên, mã khách hoặc số điện thoại để xem gợi ý."), "Reset hướng dẫn tra cứu");
        check(lbl.getToolTipText() == null, "Bỏ tooltip lỗi tra cứu");
        check(lbl.getForeground().equals(ThemeFlatLaf.MAU_CHU_PHU), "Reset màu tra cứu");
        check(!get(panel, "henTraCuu", Timer.class).isRunning(), "Không còn timer tra cứu sau reset");
    }

    private static JButton button(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton btn && btn.getText().equals(text)) return btn;
            if (c instanceof Container con) {
                JButton btn = button(con, text);
                if (btn != null) return btn;
            }
        }
        return null;
    }

    private static <T> T get(Object obj, String name, Class<T> type) {
        try {
            Field field = PhieuTiepNhanPanel.class.getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(obj));
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }

    private static void set(Object obj, String name, Object value) {
        try {
            Field field = PhieuTiepNhanPanel.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(obj, value);
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) throw new AssertionError(message);
    }
}