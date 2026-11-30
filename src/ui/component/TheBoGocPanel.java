package ui.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/**
 * Panel bo goc khu rang cua (anti-aliasing) chuan Figma Trang 6.
 * Khac phuc goc vuong cung cua BorderFactory.createLineBorder trong Swing mac dinh.
 */
public class TheBoGocPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private int banKinhBoGoc;
    private Color mauNen;
    private Color mauVien;
    private float doDayVien;

    public TheBoGocPanel(LayoutManager layout, int banKinhBoGoc, Color mauNen, Color mauVien) {
        this(layout, banKinhBoGoc, mauNen, mauVien, 1.0f);
    }

    public TheBoGocPanel(LayoutManager layout, int banKinhBoGoc, Color mauNen, Color mauVien, float doDayVien) {
        super(layout);
        this.banKinhBoGoc = banKinhBoGoc;
        this.mauNen = mauNen;
        this.mauVien = mauVien;
        this.doDayVien = doDayVien;
        setOpaque(false);
        setDoubleBuffered(true);
    }

    public void setMauNenBoGoc(Color mauNenMoi) {
        this.mauNen = mauNenMoi;
        repaint();
    }

    public Color getMauNenBoGoc() {
        return mauNen;
    }

    public void setMauVienBoGoc(Color mauVienMoi) {
        this.mauVien = mauVienMoi;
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
            float offset = mauVien != null ? doDayVien / 2.0f : 0f;
            float rw = Math.max(0, w - (mauVien != null ? doDayVien : 0f));
            float rh = Math.max(0, h - (mauVien != null ? doDayVien : 0f));
            float arc = Math.min(banKinhBoGoc * 2.0f, Math.min(rw, rh));

            RoundRectangle2D.Float shape = new RoundRectangle2D.Float(offset, offset, rw, rh, arc, arc);

            if (mauNen != null) {
                g2.setColor(mauNen);
                g2.fill(shape);
            }
            if (mauVien != null && doDayVien > 0f) {
                g2.setColor(mauVien);
                g2.setStroke(new BasicStroke(doDayVien));
                g2.draw(shape);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
