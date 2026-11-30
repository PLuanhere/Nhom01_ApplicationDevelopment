package ui.component;

import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Thanh trang thai day cua so chuan Figma Trang 6 (cao 28px, nen #E6EEEC).
 */
public class StatusBarPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel lblChamSql;
    private final JLabel lblTrangThai;

    public StatusBarPanel(TaiKhoan taiKhoan) {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(0, 28));
        setBackground(ThemeFlatLaf.MAU_STATUS_BAR);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(0, 14, 0, 14)
        ));

        JPanel pnlTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        pnlTrai.setOpaque(false);

        lblChamSql = new JLabel("●");
        lblChamSql.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblChamSql.setForeground(ThemeFlatLaf.MAU_CHINH);

        String thongTinNguoiDung = taiKhoan == null
                ? "Chưa đăng nhập  |  SQL Server: Đang kiểm tra..."
                : "SQL Server: Đang kiểm tra...  |  " + taiKhoan.getHoTen()
                + " (" + taiKhoan.getTenVaiTroHienThi() + ")  |  Ca làm: 07:30–17:30";
        lblTrangThai = new JLabel(thongTinNguoiDung);
        lblTrangThai.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblTrangThai.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTrai.add(lblChamSql);
        pnlTrai.add(lblTrangThai);
        add(pnlTrai, BorderLayout.WEST);

        JLabel lblPhimTat = new JLabel("F1: Hướng dẫn  ·  Ctrl+K: Tìm biển số  ·  Ctrl+N: Tiếp nhận xe");
        lblPhimTat.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblPhimTat.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        add(lblPhimTat, BorderLayout.EAST);
    }

    public void capNhatTrangThaiSql(boolean daKetNoi, TaiKhoan taiKhoan) {
        lblChamSql.setForeground(daKetNoi ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_DO_DAM);
        String trangThaiSql = daKetNoi ? "SQL Server: Đã kết nối" : "SQL Server: Chưa kết nối";
        if (taiKhoan == null) {
            lblTrangThai.setText("Chưa đăng nhập  |  " + trangThaiSql);
        } else {
            lblTrangThai.setText(trangThaiSql + "  |  " + taiKhoan.getHoTen()
                    + " (" + taiKhoan.getTenVaiTroHienThi() + ")  |  Ca làm: 07:30–17:30");
        }
    }
}
