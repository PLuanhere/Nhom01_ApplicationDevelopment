package ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Bảng cuộn dùng chung cho các dòng tùy biến có nhiều thành phần Swing.
 * Header được gắn vào column header của scroll pane để luôn thẳng cột với body.
 */
public class BangTuyBienPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JPanel pnlDong = new JPanel();
    private final JPanel pnlNenDong = new JPanel(new BorderLayout());
    private final JScrollPane scrBang;

    public BangTuyBienPanel(DongBangPanel pnlDauBang) {
        super(new BorderLayout());
        setBackground(Color.WHITE);

        pnlDong.setLayout(new BoxLayout(pnlDong, BoxLayout.Y_AXIS));
        pnlDong.setOpaque(false);
        pnlNenDong.setBackground(Color.WHITE);
        pnlNenDong.add(pnlDong, BorderLayout.NORTH);

        scrBang = new JScrollPane(pnlNenDong,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrBang.setBorder(BorderFactory.createEmptyBorder());
        scrBang.getViewport().setBackground(Color.WHITE);
        scrBang.getVerticalScrollBar().setUnitIncrement(16);
        scrBang.setColumnHeaderView(pnlDauBang);
        add(scrBang, BorderLayout.CENTER);
    }

    public void xoaDuLieu() {
        pnlDong.removeAll();
        pnlDong.setToolTipText(null);
    }

    public void themDong(Component pnlDongMoi) {
        pnlDong.add(pnlDongMoi);
    }

    public void hienThongTin(String noiDung) {
        xoaDuLieu();
        JPanel pnlThongTin = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 15));
        pnlThongTin.setOpaque(false);
        JLabel lblThongTin = new JLabel(noiDung);
        lblThongTin.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblThongTin.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlThongTin.add(lblThongTin);
        pnlDong.add(pnlThongTin);
        capNhatHienThi();
    }

    public void datLoi(String noiDungLoi) {
        pnlDong.setToolTipText(noiDungLoi);
    }

    public void capNhatHienThi() {
        pnlDong.revalidate();
        pnlDong.repaint();
    }
}