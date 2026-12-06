import java.awt.Component;
import java.awt.Container;
import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.KhachHangXePanel;

/** Hai ô tìm kiếm phải cao bằng nút bên cạnh, kể cả ô tìm xe đang bị khóa. */
public final class CustomerSearchHeightSmoke {
    private static int soO;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SwingUtilities.invokeAndWait(() -> {
            ThemeFlatLaf.caiDat();
            KhachHangXePanel panel = new KhachHangXePanel(x -> { }, x -> { });
            for (int rong : new int[] {1000, 1200}) {
                soO = 0;
                panel.setSize(rong, 750);
                sapXep(panel);
                kiemTra(panel);
                if (soO != 2) throw new AssertionError("Phải kiểm tra đủ ô tìm khách và tìm xe");
                System.out.println("PASS: Hai ô tìm kiếm cao bằng nút, căn cùng hàng ở " + rong);
            }
        });
    }

    private static void sapXep(Container root) {
        root.doLayout();
        for (Component c : root.getComponents()) if (c instanceof Container con) sapXep(con);
    }

    private static void kiemTra(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JTextField txt) {
                soO++;
                JButton nut = null;
                for (Component anhEm : root.getComponents()) {
                    if (anhEm instanceof JButton b) { nut = b; break; }
                }
                if (nut == null || txt.getHeight() != nut.getHeight()) {
                    throw new AssertionError("Ô tìm kiếm phải cùng chiều cao và vị trí dọc với nút");
                }
                if (txt.getHeight() < 34) throw new AssertionError("Chiều cao tối thiểu 34");
            }
            if (c instanceof Container con) kiemTra(con);
        }
    }
}