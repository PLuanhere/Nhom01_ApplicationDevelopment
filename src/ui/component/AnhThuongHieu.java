package ui.component;

import java.awt.Dimension;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** Ảnh nhận diện dùng chung của Garage Ô tô Đức Dũng. */
final class AnhThuongHieu {
    private static final BufferedImage LOGO = docAnh("/images/thuong_hieu/logo-duc-dung.png");

    private AnhThuongHieu() {
    }

    static JLabel taoNhanLogo(int kichThuoc) {
        JLabel lblLogo = new JLabel("", SwingConstants.CENTER);
        lblLogo.setPreferredSize(new Dimension(kichThuoc, kichThuoc));
        lblLogo.getAccessibleContext().setAccessibleName("Logo Garage Ô tô Đức Dũng");
        if (LOGO != null) {
            lblLogo.setIcon(new ImageIcon(thuPhongLogo(kichThuoc)));
        }
        return lblLogo;
    }

    static void ganBieuTuongCuaSo(JFrame frame) {
        if (LOGO != null) {
            frame.setIconImages(List.of(thuPhongLogo(16), thuPhongLogo(32), thuPhongLogo(64), LOGO));
        }
    }

    private static Image thuPhongLogo(int kichThuoc) {
        return LOGO.getScaledInstance(kichThuoc, kichThuoc, Image.SCALE_SMOOTH);
    }

    static BufferedImage docAnh(String duongDan) {
        try (InputStream luongAnh = AnhThuongHieu.class.getResourceAsStream(duongDan)) {
            return luongAnh == null ? null : ImageIO.read(luongAnh);
        } catch (IOException ex) {
            System.err.println("Không đọc được ảnh thương hiệu " + duongDan);
            return null;
        }
    }
}
