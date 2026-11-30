package ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Topbar cao 50px chuan Figma Trang 6 (01.1):
 * Breadcrumb "Vai tro › Man hinh" + Tim nhanh Ctrl+K + Nut Thong bao [cham do] + Chip Tai khoan.
 */
public class TopbarPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public interface SuKienTopbar {
        void khiBamThongBao(JPanel nutThongBao);
        void khiBamTaiKhoan(JPanel nutTaiKhoan);
    }

    private final JLabel lblVaiTro;
    private final JLabel lblManHinh;
    private final JTextField txtTimNhanh;
    private final JLabel lblChamDo;

    public TopbarPanel(TaiKhoan taiKhoan, final SuKienTopbar suKien) {
        setLayout(new BorderLayout(12, 0));
        setPreferredSize(new Dimension(0, 50));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(0, 20, 0, 20)
        ));

        // Trai: Breadcrumb "Le tan › Tong quan"
        JPanel pnlBreadcrumb = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 15));
        pnlBreadcrumb.setOpaque(false);

        lblVaiTro = new JLabel(taiKhoan == null ? "" : taiKhoan.getTenVaiTroHienThi());
        lblVaiTro.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblVaiTro.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        JLabel lblMuiTen = new JLabel("›");
        lblMuiTen.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblMuiTen.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        lblManHinh = new JLabel("Tổng quan");
        lblManHinh.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblManHinh.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        pnlBreadcrumb.add(lblVaiTro);
        pnlBreadcrumb.add(lblMuiTen);
        pnlBreadcrumb.add(lblManHinh);
        add(pnlBreadcrumb, BorderLayout.WEST);

        // Phai: Tim nhanh + Thong bao [badge do] + Chip Tai khoan [MA] Ten ⌄
        JPanel pnlPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        pnlPhai.setOpaque(false);

        txtTimNhanh = new JTextField();
        txtTimNhanh.setPreferredSize(new Dimension(280, 32));
        txtTimNhanh.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        txtTimNhanh.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        txtTimNhanh.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        txtTimNhanh.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                "Tìm nhanh biển số, SĐT, mã phiếu... (Ctrl+K)");
        txtTimNhanh.putClientProperty(FlatClientProperties.STYLE,
                "arc: 5; borderColor: #D1DFDC; focusedBorderColor: #116653; margin: 4,10,4,10");

        // Nut Thong bao co cham do nam ben trong giong Figma 01.1
        final JPanel pnlNutThongBao = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlNutThongBao.setPreferredSize(new Dimension(112, 32));
        pnlNutThongBao.setBackground(Color.WHITE);
        pnlNutThongBao.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        pnlNutThongBao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel lblChuong = new JLabel("Thông báo");
        lblChuong.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblChuong.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        lblChamDo = ThemeFlatLaf.taoChamDoDem(0);
        pnlNutThongBao.add(lblChuong);
        pnlNutThongBao.add(lblChamDo);

        pnlNutThongBao.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (suKien != null) {
                    suKien.khiBamThongBao(pnlNutThongBao);
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                pnlNutThongBao.setBackground(ThemeFlatLaf.MAU_NEN_APP);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                pnlNutThongBao.setBackground(Color.WHITE);
            }
        });

        // Chip Tai khoan [VN] Ten ⌄ (mo Popover 06.8)
        final JPanel pnlTaiKhoan = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlTaiKhoan.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlTaiKhoan.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        pnlTaiKhoan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        String tenNgan = layTenNgan(taiKhoan == null ? "User" : taiKhoan.getHoTen());
        String vietTat = layChuVietTat(taiKhoan == null ? "NV" : taiKhoan.getHoTen());

        JLabel lblAvatar = ThemeFlatLaf.taoNhanTrangThai(vietTat, ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH);
        JLabel lblTen = new JLabel(tenNgan + " ⌄");
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTen.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        pnlTaiKhoan.add(lblAvatar);
        pnlTaiKhoan.add(lblTen);

        pnlTaiKhoan.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (suKien != null) {
                    suKien.khiBamTaiKhoan(pnlTaiKhoan);
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                pnlTaiKhoan.setBackground(ThemeFlatLaf.MAU_CHINH_NHE);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                pnlTaiKhoan.setBackground(ThemeFlatLaf.MAU_NEN_APP);
            }
        });

        pnlPhai.add(txtTimNhanh);
        pnlPhai.add(pnlNutThongBao);
        pnlPhai.add(pnlTaiKhoan);
        add(pnlPhai, BorderLayout.EAST);
    }

    public void capNhatBreadcrumb(String tenManHinh) {
        lblManHinh.setText(tenManHinh);
    }

    public void capNhatSoThongBao(int soChuaDoc) {
        lblChamDo.setText(String.valueOf(soChuaDoc));
        lblChamDo.setVisible(soChuaDoc > 0);
    }

    public void focusTimNhanh() {
        txtTimNhanh.requestFocusInWindow();
        txtTimNhanh.selectAll();
    }

    private String layTenNgan(String hoTen) {
        String[] tu = hoTen.trim().split("\\s+");
        if (tu.length >= 2) {
            return tu[tu.length - 2] + " " + tu[tu.length - 1];
        }
        return hoTen;
    }

    private String layChuVietTat(String hoTen) {
        String[] tu = hoTen.trim().split("\\s+");
        if (tu.length >= 2) {
            return ("" + tu[tu.length - 2].charAt(0) + tu[tu.length - 1].charAt(0)).toUpperCase();
        }
        return hoTen.length() >= 2 ? hoTen.substring(0, 2).toUpperCase() : "NV";
    }
}
