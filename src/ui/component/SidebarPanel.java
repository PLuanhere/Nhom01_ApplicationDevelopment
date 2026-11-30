package ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Sidebar toi mau xanh thong (#142D2E, rong 224px) bo goc muot chuan Figma Trang 6.
 */
public class SidebarPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public static class MucMenu {
        private final String maManHinh;
        private final String tenHienThi;

        public MucMenu(String maManHinh, String tenHienThi) {
            this.maManHinh = maManHinh;
            this.tenHienThi = tenHienThi;
        }

        public String getMaManHinh() {
            return maManHinh;
        }

        public String getTenHienThi() {
            return tenHienThi;
        }
    }

    public interface SuKienSidebar {
        void khiChonMenu(String maManHinh);
        void khiMoHuongDan();
        void khiMoGioiThieu();
    }

    private final transient Map<String, TheBoGocPanel> mapDongMenu = new LinkedHashMap<>();
    private final transient Map<String, JLabel> mapNhanMenu = new LinkedHashMap<>();
    private final transient Map<String, String> mapTenGoc = new LinkedHashMap<>();
    private final transient Map<String, NhanBoGocLabel> mapChamDo = new LinkedHashMap<>();
    private final transient SuKienSidebar suKien;

    private String maDangChon = "";

    public SidebarPanel(String nhanVaiTroInHoa, List<MucMenu> danhSachMenu, SuKienSidebar suKien) {
        this.suKien = suKien;

        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(224, 0));
        setBackground(ThemeFlatLaf.MAU_SIDEBAR);
        setBorder(BorderFactory.createEmptyBorder(14, 12, 14, 12));
        setDoubleBuffered(true);

        JPanel pnlTren = new JPanel();
        pnlTren.setLayout(new BoxLayout(pnlTren, BoxLayout.Y_AXIS));
        pnlTren.setOpaque(false);

        // Logo block bo goc (DD lime #D8F38B + DUC DUNG + QUAN LY XUONG)
        JPanel pnlLogo = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlLogo.setOpaque(false);
        pnlLogo.setAlignmentX(Component.LEFT_ALIGNMENT);

        NhanBoGocLabel lblDD = new NhanBoGocLabel("DD", 6, ThemeFlatLaf.MAU_LOGO_LIME,
                ThemeFlatLaf.MAU_SIDEBAR, null, 6, 8);
        lblDD.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 13));

        JPanel pnlChuLogo = new JPanel();
        pnlChuLogo.setLayout(new BoxLayout(pnlChuLogo, BoxLayout.Y_AXIS));
        pnlChuLogo.setOpaque(false);

        JLabel lblTenGarage = new JLabel("ĐỨC DŨNG");
        lblTenGarage.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 13));
        lblTenGarage.setForeground(Color.WHITE);

        JLabel lblSubGarage = new JLabel("QUẢN LÝ XƯỞNG");
        lblSubGarage.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 9));
        lblSubGarage.setForeground(ThemeFlatLaf.MAU_SIDEBAR_PHU);

        pnlChuLogo.add(lblTenGarage);
        pnlChuLogo.add(lblSubGarage);
        pnlLogo.add(lblDD);
        pnlLogo.add(pnlChuLogo);

        pnlTren.add(pnlLogo);
        pnlTren.add(Box.createVerticalStrut(18));

        JLabel lblVaiTro = new JLabel(nhanVaiTroInHoa.toUpperCase());
        lblVaiTro.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 10));
        lblVaiTro.setForeground(ThemeFlatLaf.MAU_SIDEBAR_PHU);
        lblVaiTro.setBorder(BorderFactory.createEmptyBorder(0, 8, 6, 8));
        lblVaiTro.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTren.add(lblVaiTro);

        for (MucMenu muc : danhSachMenu) {
            pnlTren.add(taoDongMenu(muc));
            pnlTren.add(Box.createVerticalStrut(4));
        }

        add(pnlTren, BorderLayout.NORTH);

        // Chan sidebar
        JPanel pnlDay = new JPanel();
        pnlDay.setLayout(new BoxLayout(pnlDay, BoxLayout.Y_AXIS));
        pnlDay.setOpaque(false);

        pnlDay.add(taoLinkDay("Hướng dẫn sử dụng (F1)", new Runnable() {
            @Override
            public void run() {
                if (suKien != null) {
                    suKien.khiMoHuongDan();
                }
            }
        }));
        pnlDay.add(Box.createVerticalStrut(2));
        pnlDay.add(taoLinkDay("Giới thiệu (About)", new Runnable() {
            @Override
            public void run() {
                if (suKien != null) {
                    suKien.khiMoGioiThieu();
                }
            }
        }));

        add(pnlDay, BorderLayout.SOUTH);
    }

    private TheBoGocPanel taoDongMenu(final MucMenu muc) {
        final TheBoGocPanel dong = new TheBoGocPanel(new BorderLayout(8, 0), 6, ThemeFlatLaf.MAU_SIDEBAR, null);
        dong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        dong.setPreferredSize(new Dimension(200, 36));
        dong.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 8));
        dong.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        dong.setAlignmentX(Component.LEFT_ALIGNMENT);

        final JLabel lblTen = new JLabel(muc.getTenHienThi());
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblTen.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);

        final NhanBoGocLabel lblChamDo = ThemeFlatLaf.taoChamDoDem(0);

        dong.add(lblTen, BorderLayout.CENTER);
        dong.add(lblChamDo, BorderLayout.EAST);

        dong.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                chonMenu(muc.getMaManHinh());
                if (suKien != null) {
                    suKien.khiChonMenu(muc.getMaManHinh());
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                if (!muc.getMaManHinh().equals(maDangChon)) {
                    dong.setMauNenBoGoc(ThemeFlatLaf.MAU_SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!muc.getMaManHinh().equals(maDangChon)) {
                    dong.setMauNenBoGoc(ThemeFlatLaf.MAU_SIDEBAR);
                }
            }
        });

        mapDongMenu.put(muc.getMaManHinh(), dong);
        mapNhanMenu.put(muc.getMaManHinh(), lblTen);
        mapTenGoc.put(muc.getMaManHinh(), muc.getTenHienThi());
        mapChamDo.put(muc.getMaManHinh(), lblChamDo);
        return dong;
    }

    private JLabel taoLinkDay(String nhan, final Runnable hanhDong) {
        final JLabel lbl = new JLabel(nhan);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lbl.setForeground(ThemeFlatLaf.MAU_SIDEBAR_PHU);
        lbl.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 8));
        lbl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                hanhDong.run();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                lbl.setForeground(Color.WHITE);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                lbl.setForeground(ThemeFlatLaf.MAU_SIDEBAR_PHU);
            }
        });
        return lbl;
    }

    public void chonMenu(String maManHinh) {
        this.maDangChon = maManHinh;
        for (Map.Entry<String, TheBoGocPanel> entry : mapDongMenu.entrySet()) {
            String ma = entry.getKey();
            TheBoGocPanel dong = entry.getValue();
            JLabel lbl = mapNhanMenu.get(ma);
            String tenGoc = mapTenGoc.get(ma);
            if (ma.equals(maManHinh)) {
                dong.setMauNenBoGoc(ThemeFlatLaf.MAU_SIDEBAR_ACTIVE);
                lbl.setText("•  " + tenGoc);
                lbl.setForeground(Color.WHITE);
                lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            } else {
                dong.setMauNenBoGoc(ThemeFlatLaf.MAU_SIDEBAR);
                lbl.setText(tenGoc);
                lbl.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);
                lbl.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
            }
        }
    }

    public void capNhatChamDo(String maManHinh, int soLuong) {
        NhanBoGocLabel badge = mapChamDo.get(maManHinh);
        if (badge != null) {
            badge.setText(String.valueOf(soLuong));
            badge.setVisible(soLuong > 0);
        }
    }
}
