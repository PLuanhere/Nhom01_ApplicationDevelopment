package utils;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.swing.ImageIcon;

/**
 * Tai va thu phong hinh anh san pham / phu tung tu thu muc resources/images/.
 */
public class HinhAnhUtil {

    public static final String ANH_MAC_DINH = "resources/images/phutung/mac_dinh.png";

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
