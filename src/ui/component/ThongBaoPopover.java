package ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import entity.ThongBao;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

/**
 * Popover Thong bao cham do chuan Figma Trang 6 (05.4).
 * Tu dong co gian noi dung vua khit chieu ngang popover, khong tran va khong cuon ngang.
 */
public class ThongBaoPopover extends JPopupMenu {

    private static final long serialVersionUID = 1L;
    public static final int CHIEU_RONG_POPOVER = 456;
    private static final int CHIEU_CAO_TOI_DA = 420;
    private static final int CHIEU_RONG_NOI_DUNG_UOC_LUONG = 376;

    public interface SuKienThongBao {
        void khiChonThongBao(ThongBao tb);
        void khiDanhDauTatCaDaDoc();
    }

    public ThongBaoPopover(String tenNhanVien, List<ThongBao> danhSach, final SuKienThongBao suKien) {
        setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN_DAM, 1));
        setBackground(Color.WHITE);

        int soChuaDoc = 0;
        for (ThongBao tb : danhSach) {
            if (!tb.isDaDoc()) {
                soChuaDoc++;
            }
        }

        int chieuCaoKhung;
        if (danhSach.isEmpty()) {
            chieuCaoKhung = 180;
        } else if (danhSach.size() == 1) {
            chieuCaoKhung = 228;
        } else if (danhSach.size() == 2) {
            chieuCaoKhung = 342;
        } else {
            chieuCaoKhung = CHIEU_CAO_TOI_DA;
        }

        JPanel pnlKhung = new JPanel(new BorderLayout());
        pnlKhung.setPreferredSize(new Dimension(CHIEU_RONG_POPOVER, chieuCaoKhung));
        pnlKhung.setBackground(Color.WHITE);

        // Header toi #0D1E1F giong Figma 05.4
        JPanel pnlTitleBar = new JPanel(new BorderLayout(10, 0));
        pnlTitleBar.setBackground(ThemeFlatLaf.MAU_TITLE_BAR);
        pnlTitleBar.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 12));

        JLabel lblHeader = new JLabel("Thông báo mới · " + tenNhanVien + " (" + soChuaDoc + " chưa đọc)");
        lblHeader.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblHeader.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);
        lblHeader.setMinimumSize(new Dimension(0, 18));

        JLabel lblDong = new JLabel(BieuTuongUtil.iconDong(13, ThemeFlatLaf.MAU_SIDEBAR_CHU));
        lblDong.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 2));
        lblDong.setToolTipText("Đóng");
        lblDong.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblDong.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                setVisible(false);
            }
        });

        pnlTitleBar.add(lblHeader, BorderLayout.CENTER);
        pnlTitleBar.add(lblDong, BorderLayout.EAST);
        pnlKhung.add(pnlTitleBar, BorderLayout.NORTH);

        JPanel pnlBody = new JPanel(new BorderLayout(0, 10));
        pnlBody.setBackground(Color.WHITE);
        pnlBody.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        // Dong phu: Chua doc [badge] + Danh dau tat ca da doc
        JPanel pnlSub = new JPanel(new BorderLayout(8, 0));
        pnlSub.setOpaque(false);

        JPanel pnlTraiSub = new JPanel();
        pnlTraiSub.setLayout(new BoxLayout(pnlTraiSub, BoxLayout.X_AXIS));
        pnlTraiSub.setOpaque(false);
        JLabel lblChuaDoc = new JLabel("Chưa đọc");
        lblChuaDoc.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblChuaDoc.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlTraiSub.add(lblChuaDoc);
        pnlTraiSub.add(Box.createHorizontalStrut(6));
        pnlTraiSub.add(ThemeFlatLaf.taoChamDoDem(soChuaDoc));

        JLabel lblDocHet = new JLabel("Đánh dấu tất cả đã đọc");
        lblDocHet.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblDocHet.setForeground(soChuaDoc == 0 ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_CHINH);
        if (soChuaDoc > 0) {
            lblDocHet.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lblDocHet.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    setVisible(false);
                    if (suKien != null) {
                        suKien.khiDanhDauTatCaDaDoc();
                    }
                }
            });
        }

        pnlSub.add(pnlTraiSub, BorderLayout.WEST);
        pnlSub.add(lblDocHet, BorderLayout.EAST);
        pnlBody.add(pnlSub, BorderLayout.NORTH);

        // Danh sach chi cuon doc, ep chieu ngang khop 100% voi viewport
        DanhSachCuonDocPanel pnlList = new DanhSachCuonDocPanel();
        pnlList.setBackground(Color.WHITE);
        pnlList.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 2));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        if (danhSach.isEmpty()) {
            JLabel lblTrong = new JLabel("Hiện chưa có thông báo nào.");
            lblTrong.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
            lblTrong.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            lblTrong.setBorder(BorderFactory.createEmptyBorder(24, 4, 24, 4));
            gbc.gridy = 0;
            gbc.insets = new Insets(0, 0, 0, 0);
            pnlList.add(lblTrong, gbc);
        } else {
            int dong = 0;
            for (final ThongBao tb : danhSach) {
                gbc.gridy = dong;
                gbc.insets = new Insets(0, 0, dong == danhSach.size() - 1 ? 0 : 10, 0);
                pnlList.add(taoTheThongBao(tb, suKien), gbc);
                dong++;
            }
            gbc.gridy = dong;
            gbc.weighty = 1.0;
            gbc.fill = GridBagConstraints.BOTH;
            gbc.insets = new Insets(0, 0, 0, 0);
            pnlList.add(Box.createGlue(), gbc);
        }

        JScrollPane scroll = new JScrollPane(pnlList);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        pnlBody.add(scroll, BorderLayout.CENTER);

        pnlKhung.add(pnlBody, BorderLayout.CENTER);
        add(pnlKhung);
    }

    private TheBoGocPanel taoTheThongBao(final ThongBao tb, final SuKienThongBao suKien) {
        boolean chuaDoc = !tb.isDaDoc();
        Color nen = chuaDoc ? ThemeFlatLaf.MAU_DO_THE_TB : ThemeFlatLaf.MAU_NEN_APP;
        Color vien = chuaDoc ? ThemeFlatLaf.MAU_DO_VIEN : ThemeFlatLaf.MAU_VIEN;

        TheBoGocPanel card = new TheBoGocPanel(new BorderLayout(0, 6), 8, nen, vien);
        card.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        // Dong 1: Cham do + Tieu de (ben trai) | Ngay gio (ben phai)
        JPanel pnlTop = new JPanel(new BorderLayout(8, 0));
        pnlTop.setOpaque(false);

        JLabel lblTd;
        if (chuaDoc) {
            lblTd = new JLabel(tb.getTieuDe(), BieuTuongUtil.iconChamTron(8, ThemeFlatLaf.MAU_DO_DAM), JLabel.LEFT);
            lblTd.setIconTextGap(7);
            lblTd.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        } else {
            lblTd = new JLabel(tb.getTieuDe());
            lblTd.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        }
        lblTd.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblTd.setMinimumSize(new Dimension(0, 18));

        JLabel lblGio = new JLabel(DinhDangUtil.dinhDangNgayGio(tb.getThoiDiemTao()));
        lblGio.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.PLAIN, 11));
        lblGio.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTop.add(lblTd, BorderLayout.CENTER);
        pnlTop.add(lblGio, BorderLayout.EAST);

        // Dong 2: Noi dung tu xuong dong chuan DPI, khong bao gio tran ngang
        TextNoiDungTuXuongDong txtNoiDung = new TextNoiDungTuXuongDong(tb.getNoiDung());

        // Dong 3: Nut thao tac gon dep can phai
        JPanel pnlAction = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlAction.setOpaque(false);
        String maLienKet = tb.getMaLienKet() == null ? "" : tb.getMaLienKet().trim();
        String nhanNut = chuaDoc
                ? (maLienKet.isEmpty() ? "Mở xử lý" : "Mở " + maLienKet)
                : "Xem hồ sơ";
        JButton btnMo = chuaDoc ? ThemeFlatLaf.taoNutChinh(nhanNut) : ThemeFlatLaf.taoNutPhu(nhanNut);
        btnMo.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        if (chuaDoc) {
            btnMo.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 4,12,4,12; hoverBackground: #0D5242; pressedBackground: #093F33");
        } else {
            btnMo.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 4,12,4,12; borderColor: #D1DFDC; hoverBackground: #F2F5F4; pressedBackground: #E6EEEC");
        }
        btnMo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setVisible(false);
                if (suKien != null) {
                    suKien.khiChonThongBao(tb);
                }
            }
        });
        pnlAction.add(btnMo);

        card.add(pnlTop, BorderLayout.NORTH);
        card.add(txtNoiDung, BorderLayout.CENTER);
        card.add(pnlAction, BorderLayout.SOUTH);
        return card;
    }

    /**
     * Panel danh sach ben trong JScrollPane luon khoa chieu ngang bang dung viewport.
     */
    private static class DanhSachCuonDocPanel extends JPanel implements Scrollable {

        private static final long serialVersionUID = 1L;

        public DanhSachCuonDocPanel() {
            super(new GridBagLayout());
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /**
     * JTextArea chi doc tu xuong dong theo chieu rong thuc cua the thong bao, khong day tran ngang.
     */
    private static class TextNoiDungTuXuongDong extends JTextArea {

        private static final long serialVersionUID = 1L;

        public TextNoiDungTuXuongDong(String noiDung) {
            super(noiDung == null ? "" : noiDung);
            setFont(ThemeFlatLaf.FONT_CHU_NHO);
            setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            setLineWrap(true);
            setWrapStyleWord(true);
            setEditable(false);
            setFocusable(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
            setSize(new Dimension(CHIEU_RONG_NOI_DUNG_UOC_LUONG, Short.MAX_VALUE));
        }

        @Override
        public Dimension getMinimumSize() {
            Dimension d = super.getMinimumSize();
            return new Dimension(0, d.height);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            int chieuRong = getWidth() > 0 ? getWidth() : CHIEU_RONG_NOI_DUNG_UOC_LUONG;
            return new Dimension(Math.min(d.width, chieuRong), d.height);
        }
    }
}
