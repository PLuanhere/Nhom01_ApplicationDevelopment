package utils;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import javax.swing.ImageIcon;

/**
 * Tai, thu phong va sao chep hinh anh san pham / phu tung vao thu muc resources/images/phutung/.
 */
public class HinhAnhUtil {

    public static final String THU_MUC_ANH_PHU_TUNG = "resources/images/phutung";
    public static final String ANH_MAC_DINH = THU_MUC_ANH_PHU_TUNG + "/mac_dinh.png";

    private HinhAnhUtil() {
    }

    public static ImageIcon taiAnhThuPhong(String duongDanTuongDoi, int rong, int cao) {
        String duongDan = (duongDanTuongDoi == null || duongDanTuongDoi.trim().isEmpty())
                ? ANH_MAC_DINH
                : duongDanTuongDoi.trim();

        File tep = new File(duongDan);
        if (!tep.exists()) {
            tep = new File(ANH_MAC_DINH);
        }

        if (tep.exists()) {
            ImageIcon goc = new ImageIcon(tep.getAbsolutePath());
            if (goc.getIconWidth() > 0 && goc.getIconHeight() > 0) {
                Image anhMoi = goc.getImage().getScaledInstance(rong, cao, Image.SCALE_SMOOTH);
                return new ImageIcon(anhMoi);
            }
        }
        return taoAnhMacDinhTrongBoNho(rong, cao);
    }

    /** Sao chép ảnh vào resources/images/phutung/ và trả về đường dẫn tương đối. */
    public static String saoChepAnhPhuTung(File tepNguon, String maPhuTung) throws IOException {
        if (tepNguon == null || !tepNguon.isFile()) {
            throw new IOException("Tệp hình ảnh không tồn tại.");
        }
        String tenGoc = tepNguon.getName().toLowerCase(Locale.ROOT);
        String duoi;
        if (tenGoc.endsWith(".png")) {
            duoi = "png";
        } else if (tenGoc.endsWith(".jpg")) {
            duoi = "jpg";
        } else if (tenGoc.endsWith(".jpeg")) {
            duoi = "jpeg";
        } else {
            throw new IOException("Chỉ hỗ trợ ảnh định dạng .png, .jpg hoặc .jpeg.");
        }

        String maSach = (maPhuTung == null || maPhuTung.isBlank())
                ? "pt"
                : maPhuTung.trim().replaceAll("[^A-Za-z0-9_-]", "").toLowerCase(Locale.ROOT);
        Path thuMucDich = Paths.get(THU_MUC_ANH_PHU_TUNG);
        Files.createDirectories(thuMucDich);

        String tenTepDich = maSach + "_" + System.currentTimeMillis() + "." + duoi;
        Path dich = thuMucDich.resolve(tenTepDich);
        Files.copy(tepNguon.toPath(), dich, StandardCopyOption.REPLACE_EXISTING);
        return THU_MUC_ANH_PHU_TUNG + "/" + tenTepDich;
    }

    private static ImageIcon taoAnhMacDinhTrongBoNho(int rong, int cao) {
        BufferedImage anh = new BufferedImage(rong, cao, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = anh.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(241, 245, 249));
        g2.fillRoundRect(0, 0, rong, cao, 8, 8);
        g2.setColor(new Color(203, 213, 225));
        g2.drawRoundRect(0, 0, rong - 1, cao - 1, 8, 8);
        g2.setColor(new Color(100, 116, 139));
        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        String chu = "NO IMG";
        int x = (rong - g2.getFontMetrics().stringWidth(chu)) / 2;
        int y = (cao + g2.getFontMetrics().getAscent()) / 2 - 2;
        g2.drawString(chu, x, y);
        g2.dispose();
        return new ImageIcon(anh);
    }
}
