import dao.HoaDonDAO.HoaDonTomTat;
import dao.ThanhToanDAO;
import entity.HinhThucThanhToan;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import ui.screen.letan.ThanhToanPanel;

/** Smoke test không ghi DB: chạy trên EDT và không cần cửa sổ desktop. */
public final class CashOnlyUiSmoke {
    private CashOnlyUiSmoke() {
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SwingUtilities.invokeAndWait(() -> {
            try {
                ThanhToanPanel panel = new ThanhToanPanel(null);
                panel.hienThi(new HoaDonTomTat("HD-TEST", "SC-TEST", null, "Khách kiểm thử",
                        "0900000000", "TEST", "Xe kiểm thử", "CHINH", "CHO_THANH_TOAN",
                        "NV002", LocalDateTime.now(), "", 100_000L, List.of()));
                check(!coTab(panel), "Thanh toán không còn tab lựa chọn phương thức");
                JTextField txt = (JTextField) doc(panel, "txtTienKhachDua");
                JButton xacNhan = (JButton) doc(panel, "btnXacNhan");
                check(!xacNhan.isEnabled(), "Chưa nhập tiền: không được xác nhận");
                txt.setText("99999");
                check(!xacNhan.isEnabled(), "Thiếu tiền: không được xác nhận");
                txt.setText("100000");
                check(xacNhan.isEnabled(), "Đủ 100%: được xác nhận");
                txt.setText("150000");
                check(xacNhan.isEnabled(), "Khách đưa dư: được xác nhận");
                check(((JLabel) doc(panel, "lblTienThua")).getText().contains("50"),
                        "Tính tiền thừa trả khách");
                txt.setText("abc");
                check(!xacNhan.isEnabled(), "Nhập chữ: không được xác nhận");
                txt.setText("99999999999999999999999999");
                check(!xacNhan.isEnabled(), "Tràn số: không được xác nhận");
                ((JButton) doc(panel, "btnDungSoTien")).doClick();
                check(txt.getText().equals("100000") && xacNhan.isEnabled(), "Nút đúng số tiền");
                check(HinhThucThanhToan.values().length == 2,
                        "Chỉ còn tiền mặt và ngoại lệ miễn thu");
                for (java.lang.reflect.Method method : ThanhToanDAO.class.getMethods()) {
                    if (method.getName().equals("thanhToanVietQRMoPhong")) {
                        throw new AssertionError("Còn API thanh toán đã loại bỏ");
                    }
                }
                check(true, "DAO không còn API thanh toán QR");
                boolean tuChoiHinhThucCu = false;
                try {
                    HinhThucThanhToan.tuMaCSDL("CHUYEN_KHOAN_VIETQR");
                } catch (IllegalArgumentException ex) {
                    tuChoiHinhThucCu = true;
                }
                check(tuChoiHinhThucCu, "Không tự đổi giao dịch lịch sử sang tiền mặt");
            } catch (ReflectiveOperationException ex) {
                throw new AssertionError(ex);
            }
        });
    }

    private static Object doc(Object object, String name) throws ReflectiveOperationException {
        Field field = object.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(object);
    }

    private static boolean coTab(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JTabbedPane || child instanceof Container nested && coTab(nested)) {
                return true;
            }
        }
        return false;
    }

    private static void check(boolean passed, String name) {
        if (!passed) throw new AssertionError(name);
        System.out.println("PASS: " + name);
    }
}