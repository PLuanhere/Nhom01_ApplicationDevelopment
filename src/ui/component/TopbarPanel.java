package ui.component;

import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import utils.BieuTuongUtil;

/**
 * Topbar cao 50px chuan Figma Trang 6 (da bo thanh search o header theo yeu cau).
 * Trai: Breadcrumb "Vai tro › Man hinh" | Phai: Nut Thong bao [cham do] + Chip Tai khoan.
 */
public class TopbarPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public interface SuKienTopbar {
        void khiBamThongBao(JPanel nutThongBao);
        void khiBamTaiKhoan(JPanel nutTaiKhoan);
    }

    private final JLabel lblManHinh;
    private final NhanBoGocLabel lblChamDo;

    public TopbarPanel(TaiKhoan taiKhoan, final SuKienTopbar suKien) {
        setLayout(new BorderLayout(12, 0));
        setPreferredSize(new Dimension(0, 50));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(0, 20, 0, 20)
        ));
        setDoubleBuffered(true);

        // Trai: Breadcrumb can giua doc chinh xac
        JPanel pnlTraiWrap = new JPanel(new GridBagLayout());
        pnlTraiWrap.setOpaque(false);

        JPanel pnlBreadcrumb = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        pnlBreadcrumb.setOpaque(false);

        JLabel lblVaiTro = new JLabel(taiKhoan == null ? "" : taiKhoan.getTenVaiTroHienThi());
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
        pnlTraiWrap.add(pnlBreadcrumb);
        add(pnlTraiWrap, BorderLayout.WEST);

        // Phai: Nut Thong bao + Chip Tai khoan (can giua doc chinh xac, khong co thanh search)
        JPanel pnlPhaiWrap = new JPanel(new GridBagLayout());
        pnlPhaiWrap.setOpaque(false);

        JPanel pnlPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlPhai.setOpaque(false);

        // Nut Thong bao bo goc 5px + icon chuong vector + cham do tron
        final TheBoGocPanel pnlNutThongBao = new TheBoGocPanel(
                new FlowLayout(FlowLayout.CENTER, 6, 6), 5, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlNutThongBao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pnlNutThongBao.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));

        JLabel lblChuong = new JLabel("Thông báo", BieuTuongUtil.iconChuong(14, ThemeFlatLaf.MAU_CHU_CHINH), JLabel.LEFT);
        lblChuong.setIconTextGap(6);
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
                pnlNutThongBao.setMauNenBoGoc(ThemeFlatLaf.MAU_NEN_APP);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                pnlNutThongBao.setMauNenBoGoc(Color.WHITE);
            }
        });

        // Chip Tai khoan bo goc 5px: [MA] Ten + icon chevron vector
        final TheBoGocPanel pnlTaiKhoan = new TheBoGocPanel(
                new FlowLayout(FlowLayout.CENTER, 6, 4), 5, ThemeFlatLaf.MAU_NEN_APP, ThemeFlatLaf.MAU_VIEN);
        pnlTaiKhoan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pnlTaiKhoan.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));

        String hoTen = taiKhoan == null ? "Nhân viên" : taiKhoan.getHoTen();
        NhanBoGocLabel lblAvatar = new NhanBoGocLabel(
                layChuVietTat(hoTen), 4, ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH, null, 2, 6);
        lblAvatar.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);

        JLabel lblTen = new JLabel(layTenNgan(hoTen));
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTen.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblChev = new JLabel(BieuTuongUtil.iconMuiTenXuong(11, ThemeFlatLaf.MAU_CHU_PHU));

        pnlTaiKhoan.add(lblAvatar);
        pnlTaiKhoan.add(lblTen);
        pnlTaiKhoan.add(lblChev);

        pnlTaiKhoan.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (suKien != null) {
                    suKien.khiBamTaiKhoan(pnlTaiKhoan);
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                pnlTaiKhoan.setMauNenBoGoc(ThemeFlatLaf.MAU_CHINH_NHE);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                pnlTaiKhoan.setMauNenBoGoc(ThemeFlatLaf.MAU_NEN_APP);
            }
        });

        pnlPhai.add(pnlNutThongBao);
        pnlPhai.add(pnlTaiKhoan);
        pnlPhaiWrap.add(pnlPhai);
        add(pnlPhaiWrap, BorderLayout.EAST);
    }

    public void capNhatBreadcrumb(String tenManHinh) {
        lblManHinh.setText(tenManHinh);
    }

    public void capNhatSoThongBao(int soChuaDoc) {
        lblChamDo.setText(String.valueOf(soChuaDoc));
        lblChamDo.setVisible(soChuaDoc > 0);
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
