package ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.LayoutManager;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.Icon;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.text.View;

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
    private final int chieuCaoToiThieu;
    private final Color mauNenBanDau;

    public DongBangPanel(double[] doRongCot, Color mauNen, int chieuCao,
                         boolean dauBang, boolean keDuoi) {
        super();
        if (doRongCot == null || doRongCot.length == 0) {
            throw new IllegalArgumentException("Bảng phải có ít nhất một cột.");
        }
        this.doRongCot = doRongCot.clone();
        this.dauBang = dauBang;
        this.keDuoi = keDuoi;
        this.chieuCaoToiThieu = chieuCao;
        this.mauNenBanDau = mauNen;
        setLayout(new BoCucCotTheoTyLe(this.doRongCot));
        setBackground(mauNen);
        setOpaque(true);
        setPreferredSize(new Dimension(1, chieuCao));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, chieuCao));
        capNhatVien(false);
    }

    // Cùng kiểu chữ, nền, viền cột và chiều cao với bảng Lễ tân.
    public static DongBangPanel taoDauBang(double[] tyLe, String... tieuDe) {
        DongBangPanel dong = new DongBangPanel(tyLe, ThemeFlatLaf.MAU_NEN_CHI_DOC, 34, true, true);
        for (int i = 0; i < tieuDe.length; i++) {
            JLabel nhan = new JLabel(tieuDe[i]);
            nhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            nhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            nhan.setToolTipText(tieuDe[i]);
            dong.themCot(nhan, i);
        }
        return dong;
    }

    // Căn trái và giữa theo chiều dọc, giữ kích thước tự nhiên của nút và nhãn.
    public void themCotGon(Component noiDung, int viTri) {
        themCotCanDoc(noiDung, viTri, GridBagConstraints.NONE);
    }

    // Giữ đủ chiều rộng cho ô nhập hoặc đoạn văn nhưng căn giữa theo chiều dọc.
    public void themCotCanGiuaDoc(Component noiDung, int viTri) {
        themCotCanDoc(noiDung, viTri, GridBagConstraints.HORIZONTAL);
    }

    private void themCotCanDoc(Component noiDung, int viTri, int kieuGian) {
        JPanel can = new JPanel(new GridBagLayout());
        can.setOpaque(false);
        GridBagConstraints viTriChu = new GridBagConstraints();
        viTriChu.weightx = 1;
        viTriChu.anchor = GridBagConstraints.WEST;
        viTriChu.fill = kieuGian;
        can.add(noiDung, viTriChu);
        themCot(can, viTri);
    }

    // Xuống dòng theo chiều rộng của ô và căn giữa chữ cùng biểu tượng theo chiều dọc.
    public void themCotVanBan(String chu, Font font, Color mauChu, Icon bieuTuong, int viTri) {
        JTextArea vanBan = new JTextArea(chu);
        vanBan.setFont(font);
        vanBan.setForeground(mauChu);
        vanBan.setLineWrap(true);
        vanBan.setWrapStyleWord(true);
        vanBan.setEditable(false);
        vanBan.setFocusable(false);
        vanBan.setOpaque(false);
        vanBan.setBorder(BorderFactory.createEmptyBorder());
        vanBan.setToolTipText(chu);
        JLabel nhanIcon = bieuTuong == null ? null : new JLabel(bieuTuong);
        JPanel can = new JPanel(null) {
            private static final long serialVersionUID = 1L;

            @Override
            public void doLayout() {
                int leIcon = nhanIcon == null ? 0 : bieuTuong.getIconWidth() + 6;
                int rongChu = Math.max(1, getWidth() - leIcon);
                View view = vanBan.getUI().getRootView(vanBan);
                view.setSize(rongChu, Integer.MAX_VALUE);
                int caoChu = (int) Math.ceil(view.getPreferredSpan(View.Y_AXIS));
                int caoIcon = nhanIcon == null ? 0 : bieuTuong.getIconHeight();
                int caoNoiDung = Math.max(caoChu, caoIcon);
                vanBan.setBounds(leIcon, Math.max(0, (getHeight() - caoChu) / 2), rongChu, caoChu);
                if (nhanIcon != null) {
                    nhanIcon.setBounds(0, Math.max(0, (getHeight() - caoIcon) / 2), bieuTuong.getIconWidth(), caoIcon);
                }
                capNhatChieuCaoVanBan(caoNoiDung);
            }
        };
        can.setOpaque(false);
        can.add(vanBan);
        if (nhanIcon != null) {
            can.add(nhanIcon);
        }
        themCot(can, viTri);
    }

    // Giữ chiều cao tối thiểu của hàng và tăng thêm khi chữ xuống dòng.
    private void capNhatChieuCaoVanBan(int caoNoiDung) {
        Insets vien = getInsets();
        int cao = Math.max(chieuCaoToiThieu, caoNoiDung + 2 * DEM_DOC + vien.top + vien.bottom);
        if (getPreferredSize().height != cao) {
            setPreferredSize(new Dimension(1, cao));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, cao));
            SwingUtilities.invokeLater(this::revalidate);
        }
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
        setBackground(duocChon ? ThemeFlatLaf.MAU_CHINH_NHE : mauNenBanDau);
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