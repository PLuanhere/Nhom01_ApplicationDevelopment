package ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Component phan trang chuan Figma Trang 6 (01.4) - co dinh 10 dong/trang.
 */
public class PhanTrangPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    public static final int SO_DONG_MOI_TRANG = 10;

    public interface SuKienChuyenTrang {
        void khiChuyenTrang(int trangMoi);
    }

    private final JLabel lblThongTin;
    private final JButton btnTruoc;
    private final JLabel lblTrang;
    private final JButton btnSau;

    private int trangHienTai = 1;
    private int tongSoTrang = 1;
    private int tongBanGhi = 0;
    private transient SuKienChuyenTrang suKien;

    public PhanTrangPanel() {
        setLayout(new BorderLayout(8, 0));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        lblThongTin = new JLabel("Hiển thị 0 trên tổng 0 hồ sơ · Giới hạn: 10 dòng / trang (Truy vấn phân trang SQL)");
        lblThongTin.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblThongTin.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        add(lblThongTin, BorderLayout.WEST);

        JPanel pnlDieuKhien = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlDieuKhien.setOpaque(false);

        btnTruoc = ThemeFlatLaf.taoNutPhu("‹ Trước");
        lblTrang = new JLabel("Trang 1 / 1");
        lblTrang.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTrang.setOpaque(true);
        lblTrang.setBackground(ThemeFlatLaf.MAU_CHINH_NHE);
        lblTrang.setForeground(ThemeFlatLaf.MAU_CHINH);
        lblTrang.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeFlatLaf.MAU_CHINH_VIEN, 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        btnSau = ThemeFlatLaf.taoNutPhu("Sau ›");

        pnlDieuKhien.add(btnTruoc);
        pnlDieuKhien.add(lblTrang);
        pnlDieuKhien.add(btnSau);
        add(pnlDieuKhien, BorderLayout.EAST);

        btnTruoc.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chuyenDenTrang(trangHienTai - 1);
            }
        });
        btnSau.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chuyenDenTrang(trangHienTai + 1);
            }
        });

        capNhatTrangThaiNut();
    }

    public void datSuKienChuyenTrang(SuKienChuyenTrang suKien) {
        this.suKien = suKien;
    }

    public void capNhatDuLieu(int trangHienTai, int tongBanGhi) {
        this.tongBanGhi = Math.max(0, tongBanGhi);
        this.tongSoTrang = Math.max(1, (int) Math.ceil((double) this.tongBanGhi / SO_DONG_MOI_TRANG));
        this.trangHienTai = Math.max(1, Math.min(trangHienTai, this.tongSoTrang));

        int batDau = this.tongBanGhi == 0 ? 0 : (this.trangHienTai - 1) * SO_DONG_MOI_TRANG + 1;
        int ketThuc = Math.min(this.trangHienTai * SO_DONG_MOI_TRANG, this.tongBanGhi);

        lblThongTin.setText("Hiển thị " + batDau + "–" + ketThuc + " trên tổng " + this.tongBanGhi
                + " hồ sơ · Giới hạn: " + SO_DONG_MOI_TRANG + " dòng / trang (Truy vấn phân trang SQL)");
        lblTrang.setText("Trang " + this.trangHienTai + " / " + this.tongSoTrang);
        capNhatTrangThaiNut();
    }

    public int getTrangHienTai() {
        return trangHienTai;
    }

    private void chuyenDenTrang(int trangMoi) {
        if (trangMoi < 1 || trangMoi > tongSoTrang || trangMoi == trangHienTai) {
            return;
        }
        trangHienTai = trangMoi;
        capNhatDuLieu(trangHienTai, tongBanGhi);
        if (suKien != null) {
            suKien.khiChuyenTrang(trangHienTai);
        }
    }

    private void capNhatTrangThaiNut() {
        btnTruoc.setEnabled(trangHienTai > 1);
        btnSau.setEnabled(trangHienTai < tongSoTrang);
    }
}
