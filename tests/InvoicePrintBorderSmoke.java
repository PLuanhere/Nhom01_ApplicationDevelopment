import dao.HoaDonDAO.HoaDonTomTat;
import entity.DuLieuChiTietHoaDon;
import entity.ThongTinGarage;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.XemInHoaDonPanel;

/** Kiểm tra đường kẻ hạng mục không có cạnh dọc khi in thu tỷ lệ. */
public final class InvoicePrintBorderSmoke {
    private static int soO;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SwingUtilities.invokeAndWait(() -> {
            try {
                ThemeFlatLaf.caiDat();
                XemInHoaDonPanel panel = new XemInHoaDonPanel(() -> { });
                panel.hienThi(new HoaDonTomTat("HD-TEST", "SC-TEST", null, "Khách kiểm thử", "0900123456",
                        "51A-12345", "Toyota Vios", "MIEN_THU", "MIEN_THU_0D", "Lễ tân",
                        LocalDateTime.of(2026, 12, 6, 10, 0), "", 0,
                        List.of(new DuLieuChiTietHoaDon("CT1", null, "Bảo dưỡng điều hòa", "Lần", 1, 0),
                                new DuLieuChiTietHoaDon("CT2", null, "Lọc gió", "cái", 1, 0))),
                        new ThongTinGarage(1, "Garage kiểm thử", "Địa chỉ", "0281234567"));
                kiemTra(panel);
                check(soO == 12, "Đủ 12 ô của hai dòng hạng mục chỉ có cạnh dưới");
                Field f = XemInHoaDonPanel.class.getDeclaredField("pnlHoaDonIn");
                f.setAccessible(true);
                JPanel giay = (JPanel) f.get(panel);
                giay.setSize(giay.getPreferredSize());
                sapXep(giay);
                BufferedImage anh = new BufferedImage(595, 842, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = anh.createGraphics();
                try {
                    g.setColor(java.awt.Color.WHITE);
                    g.fillRect(0, 0, 595, 842);
                    g.translate(36, 36);
                    double tiLe = 523.0 / giay.getWidth();
                    g.scale(tiLe, tiLe);
                    giay.printAll(g);
                } finally { g.dispose(); }
                ImageIO.write(anh, "png", new java.io.File("/tmp/garage-invoice-print-border.png"));
                System.out.println("PASS: Render hóa đơn ở tỷ lệ A4 thành công");
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
    }

    private static void kiemTra(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JPanel p && p.getBorder() instanceof CompoundBorder compound
                    && compound.getOutsideBorder().getClass().getSimpleName().equals("VienNgangDongHoaDon")) {
                soO++;
                BufferedImage anh = new BufferedImage(100, 40, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = anh.createGraphics();
                try {
                    g.setColor(java.awt.Color.WHITE);
                    g.fillRect(0, 0, 100, 40);
                    compound.getOutsideBorder().paintBorder(p, g, 0, 0, 100, 40);
                } finally { g.dispose(); }
                for (int y = 0; y < 39; y++) {
                    check(anh.getRGB(0, y) == java.awt.Color.WHITE.getRGB()
                            && anh.getRGB(99, y) == java.awt.Color.WHITE.getRGB(), "Không vẽ cạnh dọc");
                }
                check(anh.getRGB(50, 39) == ThemeFlatLaf.MAU_VIEN.getRGB(), "Giữ đường ngang dưới dòng");
            }
            if (c instanceof Container con) kiemTra(con);
        }
    }

    private static void sapXep(Container root) {
        root.doLayout();
        for (Component c : root.getComponents()) if (c instanceof Container con) sapXep(con);
    }

    private static void check(boolean dung, String ten) {
        if (!dung) throw new AssertionError(ten);
    }
}