package app;

import javax.swing.SwingUtilities;
import ui.component.ManHinhKhoiDongFrame;
import ui.component.ThemeFlatLaf;

/** Điểm khởi chạy chính của ứng dụng Garage Ô tô Đức Dũng. */
public class App {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                ThemeFlatLaf.caiDat();
                ManHinhKhoiDongFrame splash = new ManHinhKhoiDongFrame();
                splash.batDauKhoiDong();
            }
        });
    }
}
