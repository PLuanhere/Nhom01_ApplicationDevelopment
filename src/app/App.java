package app;

import javax.swing.SwingUtilities;
import ui.component.DangNhapFrame;
import ui.component.ThemeFlatLaf;

/**
 * Diem khoi chay chinh cua ung dung Garage O To Duc Dung.
 */
public class App {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                ThemeFlatLaf.caiDat();
                DangNhapFrame dangNhap = new DangNhapFrame();
                dangNhap.setVisible(true);
            }
        });
    }
}
