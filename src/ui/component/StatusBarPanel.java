package ui.component;

import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import utils.BieuTuongUtil;

/**
 * Thanh trang thai day cua so chuan Figma Trang 6 (cao 28px, nen #E6EEEC).
 * Khong hien thi ca lam (nhan vien Fulltime) va khong hien thi Ctrl+K (da bo search o header).
 */
public class StatusBarPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel lblTrangThai;

    public StatusBarPanel(TaiKhoan taiKhoan) {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(0, 28));
        setBackground(ThemeFlatLaf.MAU_STATUS_BAR);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(0, 14, 0, 14)
        ));

        JPanel pnlTrai = new JPanel(new GridBagLayout());
        pnlTrai.setOpaque(false);

        String chuBanDau = taiKhoan == null
                ? "Chưa đăng nhập  |  SQL Server: Đang kiểm tra..."
                : "SQL Server: Đang kiểm tra...  |  " + taiKhoan.getHoTen()
                + " (" + taiKhoan.getNhanVien().getMaNhanVien() + " - " + taiKhoan.getTenVaiTroHienThi() + ")";
        lblTrangThai = new JLabel(chuBanDau,
                BieuTuongUtil.iconChamTron(8, ThemeFlatLaf.MAU_CAM_DAM), JLabel.LEFT);
        lblTrangThai.setIconTextGap(8);
        lblTrangThai.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblTrangThai.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTrai.add(lblTrangThai);
        add(pnlTrai, BorderLayout.WEST);

        String phimTat = (taiKhoan != null && "LE_TAN".equals(taiKhoan.getVaiTro()))
                ? "F1: Hướng dẫn  ·  Ctrl+N: Tiếp nhận xe"
                : "F1: Hướng dẫn";
        JLabel lblPhimTat = new JLabel(phimTat);
        lblPhimTat.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblPhimTat.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        add(lblPhimTat, BorderLayout.EAST);
    }

    public void capNhatTrangThaiSql(boolean daKetNoi, TaiKhoan taiKhoan) {
        lblTrangThai.setIcon(BieuTuongUtil.iconChamTron(8,
                daKetNoi ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_DO_DAM));
        String trangThaiSql = daKetNoi ? "SQL Server: Đã kết nối" : "SQL Server: Chưa kết nối";
        if (taiKhoan == null) {
            lblTrangThai.setText("Chưa đăng nhập  |  " + trangThaiSql);
        } else {
            lblTrangThai.setText(trangThaiSql + "  |  " + taiKhoan.getHoTen()
                    + " (" + taiKhoan.getNhanVien().getMaNhanVien() + " - " + taiKhoan.getTenVaiTroHienThi() + ")");
        }
    }
}
