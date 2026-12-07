import dao.HoaDonDAO.HoaDonTomTat;
import entity.DuLieuChiTietHoaDon;
import entity.ThongTinGarage;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.XemInHoaDonPanel;

/** Chi tiết là giao diện chỉ đọc, không chứa giấy preview; không SQL/PrinterJob. */
public final class InvoiceDetailSmoke {
    private static int assertions;
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ThemeFlatLaf.caiDat();
            try {
                for (int soDong : new int[] {0, 1, 40}) kiemTra(soDong);
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
        System.out.println("PASS InvoiceDetailSmoke: " + assertions + " assertions");
    }

    private static void kiemTra(int soDong) throws Exception {
        boolean[] quayLai = {false};
        XemInHoaDonPanel pnl = new XemInHoaDonPanel(() -> quayLai[0] = true);
        check(!nut(pnl, "In hóa đơn").isEnabled(), "Chưa có hóa đơn không được in");
        List<DuLieuChiTietHoaDon> dong = new ArrayList<>();
        String tenDai = "Hạng mục đầu với tên rất dài cần được xuống dòng ".repeat(5);
        for (int i = 0; i < soDong; i++) dong.add(new DuLieuChiTietHoaDon("CT" + i, null,
                i == 0 ? tenDai : "Hạng mục " + i, "lít", 1.25, 100000));
        pnl.hienThi(new HoaDonTomTat("HD-DETAIL", "SC-DETAIL", "HD-GOC", "Khách kiểm thử", "0900000000",
                "TEST", "Xe kiểm thử", "BO_SUNG", "DA_THANH_TOAN", "NV-TEST",
                LocalDateTime.of(2026, 12, 7, 10, 0), "Ghi chú kiểm thử", 125000L * soDong, dong),
                new ThongTinGarage(1, "Garage kiểm thử", "Địa chỉ", "0280000000"));
        for (int rong : new int[] {900, 1280}) {
            pnl.setSize(rong, 650);
            sapXep(pnl);
            check(tatCa(pnl, JLabel.class).stream().anyMatch(l -> "Chi tiết hóa đơn".equals(l.getText())), "Tiêu đề chi tiết");
            check(tatCa(pnl, JLabel.class).stream().noneMatch(l -> "HÓA ĐƠN DỊCH VỤ".equals(l.getText())), "Không nhúng preview");
            check(tatCa(pnl, JLabel.class).stream().anyMatch(l -> "HD-GOC".equals(l.getText())), "Giữ liên kết hóa đơn gốc");
            check(nut(pnl, "In hóa đơn").isEnabled(), "Có dữ liệu mới cho in");
            if (soDong > 0) {
                JTextArea txa = tatCa(pnl, JTextArea.class).stream().filter(t -> tenDai.trim().equals(t.getText())).findFirst().orElseThrow();
                check(!txa.isEditable() && txa.getLineWrap(), "Tên dài chỉ đọc và xuống dòng");
                check(txa.getHeight() >= txa.getPreferredSize().height, "Không cắt chiều cao tên hạng mục");
                JLabel lblDonVi = tatCa(pnl, JLabel.class).stream().filter(t -> "lít".equals(t.getText())).findFirst().orElseThrow();
                check(lblDonVi.getWidth() >= 20 && lblDonVi.getHeight() >= 12, "Đơn vị tính có vùng hiển thị đủ rộng");
                if (soDong == 40) {
                    JScrollPane scr = tatCa(pnl, JScrollPane.class).get(0);
                    check(scr.getViewport().getViewSize().height > scr.getViewport().getExtentSize().height,
                            "Nhiều dòng cuộn dọc, không cắt nội dung");
                }
                Rectangle trong = SwingUtilities.convertRectangle(txa, new Rectangle(0, 0, txa.getWidth(), txa.getHeight()),
                        (Container) txa.getParent());
                check(trong.height > 0, "Tên hạng mục có vùng hiển thị");
            }
        }
        nut(pnl, "Quay lại").doClick();
        check(quayLai[0], "Quay lại đúng callback");
        if (soDong == 1) {
            BufferedImage anh = new BufferedImage(pnl.getWidth(), pnl.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = anh.createGraphics();
            try { pnl.printAll(g); } finally { g.dispose(); }
            Path path = Files.createTempFile("invoice-detail-", ".png");
            ImageIO.write(anh, "png", path.toFile());
            System.out.println("PNG detail: " + path);
        }
    }

    private static JButton nut(Container c, String ten) {
        return tatCa(c, JButton.class).stream().filter(b -> ten.equals(b.getText())).findFirst().orElseThrow();
    }
    private static <T> List<T> tatCa(Container root, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (Component c : root.getComponents()) {
            if (type.isInstance(c)) result.add(type.cast(c));
            if (c instanceof Container con) result.addAll(tatCa(con, type));
        }
        return result;
    }
    private static void sapXep(Container root) {
        root.doLayout();
        for (Component c : root.getComponents()) if (c instanceof Container con) sapXep(con);
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        assertions++;
    }
}