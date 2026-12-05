import java.awt.Component;
import java.awt.Container;
import java.awt.FlowLayout;
import java.lang.reflect.Field;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.HoaDonPanel;

/** Kiểm tra bố cục bộ lọc hóa đơn trên EDT, không truy vấn hoặc ghi DB. */
public final class InvoiceFilterLayoutSmoke {
    private InvoiceFilterLayoutSmoke() {
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SwingUtilities.invokeAndWait(() -> {
            ThemeFlatLaf.caiDat();
            HoaDonPanel panel = new HoaDonPanel(null);
            try {
                kiemTraCum(panel, "Chờ lập", "txtTimChoLap", "cmbSapXepChoLap");
                kiemTraCum(panel, "Đã lập", "txtTimHoaDon", "cmbTrangThaiHoaDon", "cmbSapXepHoaDon");
                JComboBox<?> trangThai = (JComboBox<?>) doc(panel, "cmbTrangThaiHoaDon");
                JComboBox<?> sapXep = (JComboBox<?>) doc(panel, "cmbSapXepHoaDon");
                check(trangThai.getItemCount() == 4 && sapXep.getItemCount() == 2,
                        "Giữ nguyên lựa chọn trạng thái và sắp xếp");
                check(trangThai.getActionListeners().length > 0 && sapXep.getActionListeners().length > 0,
                        "Giữ sự kiện thay đổi bộ lọc");
            } catch (ReflectiveOperationException ex) {
                throw new AssertionError(ex);
            }
        });
    }

    private static void kiemTraCum(HoaDonPanel panel, String ten, String... truong)
            throws ReflectiveOperationException {
        Component[] cacO = new Component[truong.length];
        for (int i = 0; i < truong.length; i++) cacO[i] = (Component) doc(panel, truong[i]);
        Container cum = cacO[0].getParent();
        check(cum.getLayout() instanceof FlowLayout flow && flow.getAlignment() == FlowLayout.LEFT,
                ten + ": cụm tra cứu căn trái");
        for (int i = 0; i < cacO.length; i++) {
            check(cacO[i].getParent() == cum && cum.getComponent(i) == cacO[i],
                    ten + ": cùng cụm, đúng thứ tự " + truong[i]);
        }
        for (int rong : new int[] {850, 1200}) {
            cum.setSize(rong, 60);
            cum.doLayout();
            for (int i = 1; i < cacO.length; i++) {
                check(cacO[i].getX() - (cacO[i - 1].getX() + cacO[i - 1].getWidth()) == 8
                                && cacO[i].getY() == cacO[0].getY()
                                && cacO[i].getX() + cacO[i].getWidth() <= rong,
                        ten + ": các ô liền nhau, không đẩy sang phải ở chiều rộng " + rong);
            }
        }
    }

    private static Object doc(Object root, String ten) throws ReflectiveOperationException {
        Field field = root.getClass().getDeclaredField(ten);
        field.setAccessible(true);
        return field.get(root);
    }

    private static void check(boolean dung, String ten) {
        if (!dung) throw new AssertionError(ten);
        System.out.println("PASS: " + ten);
    }
}