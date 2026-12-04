package ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.LayoutManager;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Hàng bảng tùy biến dành cho nội dung không phù hợp với {@code JTable},
 * chẳng hạn ô có nhiều dòng, nhãn trạng thái và nút thao tác.
 */
public class DongBangPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int DEM_DOC = 7;
    private static final int DEM_NGANG = 12;

    private final double[] doRongCot;
    private final boolean dauBang;
    private final boolean keDuoi;

    public DongBangPanel(double[] doRongCot, Color mauNen, int chieuCao,
                         boolean dauBang, boolean keDuoi) {
        super();
        if (doRongCot == null || doRongCot.length == 0) {
            throw new IllegalArgumentException("Bảng phải có ít nhất một cột.");
        }
        this.doRongCot = doRongCot.clone();
        this.dauBang = dauBang;
        this.keDuoi = keDuoi;
        setLayout(new BoCucCotTheoTyLe(this.doRongCot));
        setBackground(mauNen);
        setOpaque(true);
        setPreferredSize(new Dimension(1, chieuCao));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, chieuCao));
        capNhatVien(false);
    }

    public void themCot(Component noiDung, int viTri) {
        if (viTri < 0 || viTri >= doRongCot.length) {
            throw new IllegalArgumentException("Vị trí cột không hợp lệ: " + viTri);
        }

        JPanel pnlCot = new JPanel(new BorderLayout());
        pnlCot.setOpaque(false);
        if (dauBang && viTri < doRongCot.length - 1) {
            pnlCot.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, ThemeFlatLaf.MAU_VIEN),
                    BorderFactory.createEmptyBorder(DEM_DOC, DEM_NGANG, DEM_DOC, DEM_NGANG)));
        } else {
            pnlCot.setBorder(BorderFactory.createEmptyBorder(DEM_DOC, DEM_NGANG, DEM_DOC, DEM_NGANG));
        }
        pnlCot.add(noiDung, BorderLayout.CENTER);

        add(pnlCot, viTri);
    }

    /** Cập nhật trạng thái chọn/focus của một dòng dữ liệu. */
    public void datDuocChon(boolean duocChon) {
        if (dauBang) {
            return;
        }
        setBackground(duocChon ? ThemeFlatLaf.MAU_CHINH_NHE : Color.WHITE);
        capNhatVien(duocChon);
        repaint();
    }

    private void capNhatVien(boolean duocChon) {
        if (duocChon) {
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 3, keDuoi ? 1 : 0, 1, ThemeFlatLaf.MAU_CHINH_VIEN),
                    BorderFactory.createEmptyBorder(0, 0, 0, 0)));
        } else if (keDuoi || dauBang) {
            setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN));
        } else {
            setBorder(BorderFactory.createEmptyBorder());
        }
    }

    private static final class BoCucCotTheoTyLe implements LayoutManager {
        private final double[] tyLeCot;
        private final double tongTyLe;

        private BoCucCotTheoTyLe(double[] tyLeCot) {
            this.tyLeCot = tyLeCot.clone();
            double tong = 0;
            for (double tyLe : tyLeCot) {
                if (tyLe <= 0) {
                    throw new IllegalArgumentException("Tỷ lệ cột phải lớn hơn 0.");
                }
                tong += tyLe;
            }
            tongTyLe = tong;
        }

        @Override
        public void addLayoutComponent(String name, Component component) {
        }

        @Override
        public void removeLayoutComponent(Component component) {
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return parent.getPreferredSize();
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(0, parent.getPreferredSize().height);
        }

        @Override
        public void layoutContainer(Container parent) {
            int rong = parent.getWidth();
            int cao = parent.getHeight();
            int x = 0;
            int soCot = Math.min(parent.getComponentCount(), tyLeCot.length);
            for (int i = 0; i < soCot; i++) {
                int xTiepTheo = i == soCot - 1
                        ? rong
                        : (int) Math.round(rong * tongTyLeDenCot(i) / tongTyLe);
                parent.getComponent(i).setBounds(x, 0, Math.max(0, xTiepTheo - x), cao);
                x = xTiepTheo;
            }
        }

        private double tongTyLeDenCot(int viTri) {
            double tong = 0;
            for (int i = 0; i <= viTri; i++) {
                tong += tyLeCot[i];
            }
            return tong;
        }
    }
}