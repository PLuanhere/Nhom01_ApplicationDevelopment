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
import utils.BieuTuongUtil;

/**
 * Topbar cao 50px bo goc muot + bieu tuong vector sac net chuan Figma Trang 6 (01.1).
 */
public class TopbarPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public interface SuKienTopbar {
        void khiBamThongBao(JPanel nutThongBao);
        void khiBamTaiKhoan(JPanel nutTaiKhoan);
    }

    private final JLabel lblManHinh;
    private final JTextField txtTimNhanh;
    private final NhanBoGocLabel lblChamDo;
    private final TheBoGocPanel pnlNutThongBao;
    private final TheBoGocPanel pnlTaiKhoan;
    private boolean laTongQuanKiemTra;

    public TopbarPanel(TaiKhoan taiKhoan, final SuKienTopbar suKien) {
        setLayout(new BorderLayout(12, 0));
        setPreferredSize(new Dimension(0, 52));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(0, 20, 0, 20)
        ));
        setDoubleBuffered(true);

        // Trai: Breadcrumb "Le tan › Tong quan"
        JPanel pnlBreadcrumb = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 16));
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
        add(pnlBreadcrumb, BorderLayout.WEST);

        // Phai: O tim kiem co kinh lup + Nut Thong bao bo goc co chuong & cham do + Chip Tai khoan
        JPanel pnlPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 9));
        pnlPhai.setOpaque(false);

        txtTimNhanh = ThemeFlatLaf.taoOTimKiem("Tìm nhanh biển số, SĐT, mã phiếu... (Ctrl+K)", 24);
        txtTimNhanh.setPreferredSize(new Dimension(285, 34));
        txtTimNhanh.setBackground(ThemeFlatLaf.MAU_NEN_APP);

        // Nut Thong bao bo goc + icon chuong vector + cham do tron
        pnlNutThongBao = new TheBoGocPanel(
                new FlowLayout(FlowLayout.CENTER, 6, 6), 6, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlNutThongBao.setPreferredSize(new Dimension(126, 34));
        pnlNutThongBao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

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

        // Chip Tai khoan bo goc [MA] Ten + icon chevron vector
        pnlTaiKhoan = new TheBoGocPanel(
                new FlowLayout(FlowLayout.CENTER, 6, 5), 6, ThemeFlatLaf.MAU_NEN_APP, ThemeFlatLaf.MAU_VIEN);
        pnlTaiKhoan.setPreferredSize(new Dimension(148, 34));
        pnlTaiKhoan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        String hoTen = taiKhoan == null ? "Nhân viên" : taiKhoan.getHoTen();
        NhanBoGocLabel lblAvatar = ThemeFlatLaf.taoNhanTrangThai(
                layChuVietTat(hoTen), ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH);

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
        capNhatVienThongBao();
    }

    // Áp dụng kích thước và viền header của Figma riêng khi mở 02.1.
    public void apDungKieuTongQuanKiemTra(boolean apDung) {
        if (laTongQuanKiemTra == apDung) {
            return;
        }
        laTongQuanKiemTra = apDung;
        setPreferredSize(new Dimension(0, apDung ? 50 : 52));
        txtTimNhanh.setPreferredSize(new Dimension(apDung ? 250 : 285, apDung ? 32 : 34));
        txtTimNhanh.setFont(apDung ? ThemeFlatLaf.FONT_CHU_NHO : ThemeFlatLaf.FONT_CHU_THUONG);
        txtTimNhanh.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, apDung
                ? "Tìm biển số, mã phiếu... (Ctrl+K)" : "Tìm nhanh biển số, SĐT, mã phiếu... (Ctrl+K)");
        txtTimNhanh.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderColor: #D1DFDC; focusedBorderColor: #116653; margin: 4,10,4,10"
                + (apDung ? "; focusWidth: 0" : ""));
        pnlNutThongBao.setPreferredSize(new Dimension(apDung ? 124 : 126, apDung ? 32 : 34));
        pnlTaiKhoan.setPreferredSize(new Dimension(apDung ? 136 : 148, apDung ? 32 : 34));
        capNhatVienThongBao();
        revalidate();
    }

    // Vẽ viền đỏ quanh nút thông báo nếu có thông báo chưa đọc trên 02.1.
    private void capNhatVienThongBao() {
        pnlNutThongBao.setMauVienBoGoc(laTongQuanKiemTra && lblChamDo.isVisible()
                ? new Color(0xFCA5A5) : ThemeFlatLaf.MAU_VIEN);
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
