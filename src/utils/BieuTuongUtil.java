package utils;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/**
 * Ve bieu tuong vector sac net bang Graphics2D (Core AWT/Swing, khong can them thu vien ngoai).
 */
public class BieuTuongUtil {

    private BieuTuongUtil() {
    }

    public static Icon iconKinhLup(final int kichThuoc, final Color mau) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = taoG2(g);
                try {
                    g2.setColor(mau);
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    double d = kichThuoc * 0.58;
                    g2.draw(new Ellipse2D.Double(x + 1.5, y + 1.5, d, d));
                    double batDau = 1.5 + d * 0.85;
                    g2.draw(new Line2D.Double(x + batDau, y + batDau, x + kichThuoc - 1.5, y + kichThuoc - 1.5));
                } finally {
                    g2.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return kichThuoc;
            }

            @Override
            public int getIconHeight() {
                return kichThuoc;
            }
        };
    }

    public static Icon iconChuong(final int kichThuoc, final Color mau) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = taoG2(g);
                try {
                    g2.setColor(mau);
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    double cx = x + kichThuoc / 2.0;
                    Path2D.Double than = new Path2D.Double();
                    than.moveTo(cx - kichThuoc * 0.34, y + kichThuoc * 0.72);
                    than.lineTo(cx - kichThuoc * 0.28, y + kichThuoc * 0.45);
                    than.curveTo(cx - kichThuoc * 0.28, y + kichThuoc * 0.16,
                            cx + kichThuoc * 0.28, y + kichThuoc * 0.16,
                            cx + kichThuoc * 0.28, y + kichThuoc * 0.45);
                    than.lineTo(cx + kichThuoc * 0.34, y + kichThuoc * 0.72);
                    than.closePath();
                    g2.draw(than);
                    g2.draw(new Arc2D.Double(cx - kichThuoc * 0.12, y + kichThuoc * 0.68,
                            kichThuoc * 0.24, kichThuoc * 0.22, 180, 180, Arc2D.OPEN));
                } finally {
                    g2.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return kichThuoc;
            }

            @Override
            public int getIconHeight() {
                return kichThuoc;
            }
        };
    }

    public static Icon iconThongTin(final int kichThuoc, final Color mau) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = taoG2(g);
                try {
                    g2.setColor(mau);
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Ellipse2D.Double(x + 1.0, y + 1.0, kichThuoc - 2.0, kichThuoc - 2.0));
                    double cx = x + kichThuoc / 2.0;
                    g2.fill(new Ellipse2D.Double(cx - 1.0, y + kichThuoc * 0.26, 2.0, 2.0));
                    g2.draw(new Line2D.Double(cx, y + kichThuoc * 0.46, cx, y + kichThuoc * 0.74));
                } finally {
                    g2.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return kichThuoc;
            }

            @Override
            public int getIconHeight() {
                return kichThuoc;
            }
        };
    }

    public static Icon iconMuiTenXuong(final int kichThuoc, final Color mau) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = taoG2(g);
                try {
                    g2.setColor(mau);
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D.Double p = new Path2D.Double();
                    p.moveTo(x + kichThuoc * 0.2, y + kichThuoc * 0.35);
                    p.lineTo(x + kichThuoc * 0.5, y + kichThuoc * 0.68);
                    p.lineTo(x + kichThuoc * 0.8, y + kichThuoc * 0.35);
                    g2.draw(p);
                } finally {
                    g2.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return kichThuoc;
            }

            @Override
            public int getIconHeight() {
                return kichThuoc;
            }
        };
    }

    // Dùng cho nút Quay lại, với kích thước vùng vẽ theo thiết kế.
    public static Icon iconMuiTenTrai(final int kichThuoc, final Color mau) {
        return new Icon() {
            // Vẽ chevron quay lại trong vùng icon của nút.
            @Override
            public void paintIcon(Component thanhPhan, Graphics net, int x, int y) {
                Graphics2D ve = taoG2(net);
                try {
                    ve.setColor(mau);
                    ve.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D.Double duong = new Path2D.Double();
                    duong.moveTo(x + kichThuoc * 0.65, y + kichThuoc * 0.25);
                    duong.lineTo(x + kichThuoc * 0.35, y + kichThuoc * 0.50);
                    duong.lineTo(x + kichThuoc * 0.65, y + kichThuoc * 0.75);
                    ve.draw(duong);
                } finally {
                    ve.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return kichThuoc;
            }

            @Override
            public int getIconHeight() {
                return kichThuoc;
            }
        };
    }

    // Dùng cho ô nhắc ngoại lệ, canh cùng trục với nội dung bên cạnh.
    public static Icon iconCanhBao(final int kichThuoc, final Color mau) {
        return new Icon() {
            // Vẽ dấu chấm than trong tam giác cảnh báo.
            @Override
            public void paintIcon(Component thanhPhan, Graphics net, int x, int y) {
                Graphics2D ve = taoG2(net);
                try {
                    ve.translate(x, y);
                    ve.scale(kichThuoc / 15.0, kichThuoc / 15.0);
                    ve.setColor(mau);
                    ve.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    ve.drawPolygon(new int[]{7, 14, 1}, new int[]{2, 13, 13}, 3);
                    ve.drawLine(7, 6, 7, 8);
                    ve.fillOval(7, 10, 1, 1);
                } finally {
                    ve.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return kichThuoc;
            }

            @Override
            public int getIconHeight() {
                return kichThuoc;
            }
        };
    }

    public static Icon iconChamTron(final int kichThuoc, final Color mau) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = taoG2(g);
                try {
                    g2.setColor(mau);
                    g2.fill(new Ellipse2D.Double(x, y, kichThuoc, kichThuoc));
                } finally {
                    g2.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return kichThuoc;
            }

            @Override
            public int getIconHeight() {
                return kichThuoc;
            }
        };
    }

    // Vẽ dấu tích cho trạng thái đã hoàn tất, độc lập với font giao diện.
    public static Icon iconDauTich(final int kichThuoc, final Color mau) {
        return new Icon() {
            @Override
            public void paintIcon(Component thanhPhan, Graphics g, int x, int y) {
                Graphics2D net = taoG2(g);
                try {
                    net.translate(x, y);
                    net.scale(kichThuoc / 12.0, kichThuoc / 12.0);
                    net.setColor(mau);
                    net.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    net.drawPolyline(new int[]{2, 5, 10}, new int[]{6, 9, 3}, 3);
                } finally {
                    net.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return kichThuoc;
            }

            @Override
            public int getIconHeight() {
                return kichThuoc;
            }
        };
    }

    public static Icon iconDong(final int kichThuoc, final Color mau) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = taoG2(g);
                try {
                    g2.setColor(mau);
                    g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    double le = kichThuoc * 0.2;
                    g2.draw(new Line2D.Double(x + le, y + le, x + kichThuoc - le, y + kichThuoc - le));
                    g2.draw(new Line2D.Double(x + kichThuoc - le, y + le, x + le, y + kichThuoc - le));
                } finally {
                    g2.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return kichThuoc;
            }

            @Override
            public int getIconHeight() {
                return kichThuoc;
            }
        };
    }

    private static Graphics2D taoG2(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }
}
