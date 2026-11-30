package ui.component;

import entity.ThongBao;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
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
import utils.DinhDangUtil;

/**
 * Popover Thong bao cham do chuan Figma Trang 6 (05.4).
 * Header toi #0D1E1F, the chua doc nen #FDF4F4 vien #FCA5A5 co nut xanh reu #116653.
 */
public class ThongBaoPopover extends JPopupMenu {

    private static final long serialVersionUID = 1L;

    public interface SuKienThongBao {
        void khiChonThongBao(ThongBao tb);
        void khiDanhDauTatCaDaDoc();
    }

    public ThongBaoPopover(String tenNhanVien, List<ThongBao> danhSach, final SuKienThongBao suKien) {
        setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN_DAM, 1));
        setBackground(Color.WHITE);

        JPanel pnlKhung = new JPanel(new BorderLayout());
        pnlKhung.setPreferredSize(new Dimension(460, 390));
        pnlKhung.setBackground(Color.WHITE);

        // Header toi #0D1E1F giong Figma 05.4
        JPanel pnlTitleBar = new JPanel(new BorderLayout());
        pnlTitleBar.setBackground(ThemeFlatLaf.MAU_TITLE_BAR);
        pnlTitleBar.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 12));

        JLabel lblHeader = new JLabel("Thông báo mới · " + tenNhanVien + " (" + danhSach.size() + " chưa đọc)");
        lblHeader.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblHeader.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);

        JLabel lblDong = new JLabel("✕");
        lblDong.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblDong.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);
        lblDong.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblDong.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                setVisible(false);
            }
        });

        pnlTitleBar.add(lblHeader, BorderLayout.WEST);
        pnlTitleBar.add(lblDong, BorderLayout.EAST);
        pnlKhung.add(pnlTitleBar, BorderLayout.NORTH);

        // Noi dung
        JPanel pnlBody = new JPanel(new BorderLayout(0, 10));
        pnlBody.setBackground(Color.WHITE);
        pnlBody.setBorder(BorderFactory.createEmptyBorder(12, 16, 14, 16));

        // Dong "Chua doc [N]" + "Danh dau tat ca da doc"
        JPanel pnlSub = new JPanel(new BorderLayout());
        pnlSub.setOpaque(false);

        JPanel pnlTraiSub = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlTraiSub.setOpaque(false);
        JLabel lblChuaDoc = new JLabel("Chưa đọc");
        lblChuaDoc.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblChuaDoc.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlTraiSub.add(lblChuaDoc);
        pnlTraiSub.add(ThemeFlatLaf.taoChamDoDem(danhSach.size()));

        JLabel lblDocHet = new JLabel("Đánh dấu tất cả đã đọc");
        lblDocHet.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblDocHet.setForeground(danhSach.isEmpty() ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_CHINH);
        if (!danhSach.isEmpty()) {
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

        // Danh sach the thong bao
        JPanel pnlList = new JPanel();
        pnlList.setLayout(new BoxLayout(pnlList, BoxLayout.Y_AXIS));
        pnlList.setBackground(Color.WHITE);

        if (danhSach.isEmpty()) {
            JLabel lblTrong = new JLabel("Tất cả thông báo đã được đọc.");
            lblTrong.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
            lblTrong.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            lblTrong.setBorder(BorderFactory.createEmptyBorder(24, 8, 24, 8));
            pnlList.add(lblTrong);
        } else {
            for (final ThongBao tb : danhSach) {
                pnlList.add(taoTheThongBao(tb, suKien));
                pnlList.add(Box.createVerticalStrut(10));
            }
            pnlList.add(Box.createVerticalGlue());
        }

        JScrollPane scroll = new JScrollPane(pnlList);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        pnlBody.add(scroll, BorderLayout.CENTER);

        pnlKhung.add(pnlBody, BorderLayout.CENTER);
        add(pnlKhung);
    }

    private JPanel taoTheThongBao(final ThongBao tb, final SuKienThongBao suKien) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(ThemeFlatLaf.MAU_DO_THE_TB);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeFlatLaf.MAU_DO_VIEN, 1),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)
        ));

        JPanel pnlTop = new JPanel(new BorderLayout(8, 0));
        pnlTop.setOpaque(false);

        JLabel lblTd = new JLabel("<html><span style='color:#DC2626'>●</span> <b>" + tb.getTieuDe() + "</b></html>");
        lblTd.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblTd.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblGio = new JLabel(DinhDangUtil.dinhDangNgayGio(tb.getThoiDiemTao()));
        lblGio.setFont(new java.awt.Font(ThemeFlatLaf.TEN_FONT, java.awt.Font.PLAIN, 10));
        lblGio.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTop.add(lblTd, BorderLayout.CENTER);
        pnlTop.add(lblGio, BorderLayout.EAST);

        JLabel lblNoiDung = new JLabel("<html><body style='width:380px'>" + tb.getNoiDung() + "</body></html>");
        lblNoiDung.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblNoiDung.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        JPanel pnlAction = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlAction.setOpaque(false);
        JButton btnMo = ThemeFlatLaf.taoNutChinh(tb.getMaLienKet().isEmpty() ? "Đã xem" : "Mở " + tb.getMaLienKet());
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
        card.add(lblNoiDung, BorderLayout.CENTER);
        card.add(pnlAction, BorderLayout.SOUTH);
        return card;
    }
}
