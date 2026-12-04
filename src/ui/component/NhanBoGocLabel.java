package ui.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JLabel;

/**
 * Nhan pill / badge bo goc khu rang cua (logo DD, cham do dem so, nhan trang thai).
 */
public class NhanBoGocLabel extends JLabel {

    private static final long serialVersionUID = 1L;

    private int banKinhBoGoc;
    private Color mauNen;
    private Color mauVien;

    public NhanBoGocLabel(String noiDung, int banKinhBoGoc, Color mauNen, Color mauChu, Color mauVien,
                          int padTrenDuoi, int padTraiPhai) {
        super(noiDung);
        this.banKinhBoGoc = banKinhBoGoc;
        this.mauNen = mauNen;
        this.mauVien = mauVien;
        setForeground(mauChu);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(padTrenDuoi, padTraiPhai, padTrenDuoi, padTraiPhai));
    }

    public void setMauNen(Color mauNenMoi) {
        this.mauNen = mauNenMoi;
        repaint();
    }

    /** Cập nhật đồng thời màu nền, màu chữ và màu viền của nhãn. */
    public void capNhatMau(Color mauNenMoi, Color mauChuMoi, Color mauVienMoi) {
        this.mauNen = mauNenMoi;
        this.mauVien = mauVienMoi;
        setForeground(mauChuMoi);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int w = getWidth();
            int h = getHeight();
            float offset = mauVien != null ? 0.5f : 0f;
            float rw = Math.max(0, w - (mauVien != null ? 1.0f : 0f));
            float rh = Math.max(0, h - (mauVien != null ? 1.0f : 0f));
            float arc = banKinhBoGoc >= 999 ? rh : Math.min(banKinhBoGoc * 2.0f, Math.min(rw, rh));

            RoundRectangle2D.Float shape = new RoundRectangle2D.Float(offset, offset, rw, rh, arc, arc);
            if (mauNen != null) {
                g2.setColor(mauNen);
                g2.fill(shape);
            }
            if (mauVien != null) {
                g2.setColor(mauVien);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(shape);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
