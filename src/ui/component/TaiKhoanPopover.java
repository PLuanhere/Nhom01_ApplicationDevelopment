package ui.component;

import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

/**
 * Popover Tai khoan bo goc muot chuan Figma Trang 6 (06.8).
 */
public class TaiKhoanPopover extends JPopupMenu {

    private static final long serialVersionUID = 1L;

    public interface SuKienTaiKhoan {
        void khiMoHoSoDoiMatKhau();
        void khiChuyenVaiTroDemo(String tenDangNhapDemo);
        void khiDangXuat();
    }

    public TaiKhoanPopover(TaiKhoan taiKhoan, final SuKienTaiKhoan suKien) {
        setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN_DAM, 1));
        setBackground(Color.WHITE);

        JPanel pnlKhung = new JPanel(new BorderLayout());
        pnlKhung.setPreferredSize(new Dimension(270, 296));
        pnlKhung.setBackground(Color.WHITE);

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
                : taiKhoan.getHoTen() + " · " + taiKhoan.getTenVaiTroHienThi();
        JLabel lblTen = new JLabel(ten);
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblTen.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        pnlDau.add(lblSub);
        pnlDau.add(Box.createVerticalStrut(2));
        pnlDau.add(lblTen);
        pnlKhung.add(pnlDau, BorderLayout.NORTH);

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

        JLabel lblDemo = new JLabel("— Chuyển nhanh vai trò (Demo) —");
        lblDemo.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 10));
        lblDemo.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblDemo.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        lblDemo.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlBody.add(lblDemo);

        pnlBody.add(taoNutChuyenVaiTro("Vào vai trò: Lễ tân (letan1)", "letan1", suKien));
        pnlBody.add(Box.createVerticalStrut(4));
        pnlBody.add(taoNutChuyenVaiTro("Vào vai trò: NV Kiểm tra (kiemtra1)", "kiemtra1", suKien));
        pnlBody.add(Box.createVerticalStrut(4));
        pnlBody.add(taoNutChuyenVaiTro("Vào vai trò: NV Sửa chữa (suachua1)", "suachua1", suKien));
        pnlBody.add(Box.createVerticalStrut(4));
        pnlBody.add(taoNutChuyenVaiTro("Vào vai trò: Quản lý (quanly)", "quanly", suKien));
        pnlBody.add(Box.createVerticalStrut(8));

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

    private TheBoGocPanel taoNutChuyenVaiTro(String nhan, final String userDemo, final SuKienTaiKhoan suKien) {
        return taoNutItem(nhan, ThemeFlatLaf.MAU_NEN_APP, ThemeFlatLaf.MAU_CHU_CHINH, false, new Runnable() {
            @Override
            public void run() {
                setVisible(false);
                if (suKien != null) {
                    suKien.khiChuyenVaiTroDemo(userDemo);
                }
            }
        });
    }

    private TheBoGocPanel taoNutItem(String nhan, final Color nenGoc, Color mauChu, boolean dam,
                                     final Runnable hanhDong) {
        final TheBoGocPanel item = new TheBoGocPanel(new BorderLayout(), 5, nenGoc, null);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        item.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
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
                        : ThemeFlatLaf.MAU_CHINH_NHE);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                item.setMauNenBoGoc(nenGoc);
            }
        });
        return item;
    }
}
