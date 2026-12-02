package ui.component;

import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSeparator;

/**
 * Popover Tai khoan chuan Figma Trang 6 (06.8 - phien ban ung dung that, khong co demo switch & khong chia ca).
 */
public class TaiKhoanPopover extends JPopupMenu {

    private static final long serialVersionUID = 1L;

    public interface SuKienTaiKhoan {
        void khiMoHoSoDoiMatKhau();
        void khiDangXuat();
    }

    public TaiKhoanPopover(TaiKhoan taiKhoan, final SuKienTaiKhoan suKien) {
        setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN_DAM, 1));
        setBackground(Color.WHITE);

        JPanel pnlKhung = new JPanel(new BorderLayout());
        pnlKhung.setPreferredSize(new Dimension(255, 162));
        pnlKhung.setBackground(Color.WHITE);

        // Header thong tin dang nhap (#F2F5F4)
        JPanel pnlDau = new JPanel();
        pnlDau.setLayout(new BoxLayout(pnlDau, BoxLayout.Y_AXIS));
        pnlDau.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlDau.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        JLabel lblSub = new JLabel("Tài khoản đang đăng nhập");
        lblSub.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblSub.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        String ten = taiKhoan == null ? "Garage Ô tô Đức Dũng"
                : taiKhoan.getHoTen() + " (" + taiKhoan.getNhanVien().getMaNhanVien() + ")";
        JLabel lblTen = new JLabel(ten);
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblTen.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        String vaiTro = taiKhoan == null ? "Toàn thời gian"
                : taiKhoan.getTenVaiTroHienThi() + " · Garage Ô tô Đức Dũng";
        JLabel lblVaiTro = new JLabel(vaiTro);
        lblVaiTro.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblVaiTro.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlDau.add(lblSub);
        pnlDau.add(Box.createVerticalStrut(3));
        pnlDau.add(lblTen);
        pnlDau.add(Box.createVerticalStrut(1));
        pnlDau.add(lblVaiTro);
        pnlKhung.add(pnlDau, BorderLayout.NORTH);

        // Noi dung hanh dong that
        JPanel pnlBody = new JPanel();
        pnlBody.setLayout(new BoxLayout(pnlBody, BoxLayout.Y_AXIS));
        pnlBody.setBackground(Color.WHITE);
        pnlBody.setBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10));

        pnlBody.add(taoNutItem("Hồ sơ & Đổi mật khẩu", Color.WHITE, ThemeFlatLaf.MAU_CHU_CHINH, false, new Runnable() {
            @Override
            public void run() {
                setVisible(false);
                if (suKien != null) {
                    suKien.khiMoHoSoDoiMatKhau();
                }
            }
        }));
        pnlBody.add(Box.createVerticalStrut(6));

        JSeparator sep = new JSeparator();
        sep.setForeground(ThemeFlatLaf.MAU_VIEN);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        pnlBody.add(sep);
        pnlBody.add(Box.createVerticalStrut(6));

        pnlBody.add(taoNutItem("Đăng xuất tài khoản", ThemeFlatLaf.MAU_DO_NEN, ThemeFlatLaf.MAU_DO_CHU, true,
                new Runnable() {
                    @Override
                    public void run() {
                        setVisible(false);
                        if (suKien != null) {
                            suKien.khiDangXuat();
                        }
                    }
                }));

        pnlKhung.add(pnlBody, BorderLayout.CENTER);
        add(pnlKhung);
    }

    private TheBoGocPanel taoNutItem(String nhan, final Color nenGoc, Color mauChu, boolean dam,
                                     final Runnable hanhDong) {
        final TheBoGocPanel item = new TheBoGocPanel(new BorderLayout(), 5, nenGoc, null);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        item.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
        item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lbl = new JLabel(nhan);
        lbl.setFont(dam ? ThemeFlatLaf.FONT_CHU_DAM : ThemeFlatLaf.FONT_CHU_THUONG);
        lbl.setForeground(mauChu);
        item.add(lbl, BorderLayout.CENTER);

        item.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                hanhDong.run();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                item.setMauNenBoGoc(nenGoc.equals(ThemeFlatLaf.MAU_DO_NEN)
                        ? new Color(254, 202, 202)
                        : ThemeFlatLaf.MAU_NEN_APP);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                item.setMauNenBoGoc(nenGoc);
            }
        });
        return item;
    }
}
