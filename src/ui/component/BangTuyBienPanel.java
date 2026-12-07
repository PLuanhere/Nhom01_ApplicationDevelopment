package ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Bảng cuộn dùng chung cho các dòng tùy biến có nhiều thành phần Swing.
 * Header được gắn vào column header của scroll pane để luôn thẳng cột với body.
 */
public class BangTuyBienPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JPanel pnlDong = new JPanel();
    private final JPanel pnlNenDong = new JPanel(new BorderLayout());
    private final JLabel lblThongTinGiua = new JLabel("", JLabel.CENTER);
    private final JScrollPane scrBang;
    private final boolean trongTrang;
    private final List<DongBangPanel> danhSachDong = new ArrayList<>();
    private DongBangPanel dongDangChon;
    private int chiSoDangChon = -1;

    public BangTuyBienPanel(DongBangPanel pnlDauBang) {
        this(pnlDauBang, false);
    }

    // Trang đã có vùng cuộn riêng dùng bảng vừa nội dung và giữ focus tại ô đang nhập.
    public static BangTuyBienPanel taoTrongTrang(DongBangPanel pnlDauBang) {
        return new BangTuyBienPanel(pnlDauBang, true);
    }

    private BangTuyBienPanel(DongBangPanel pnlDauBang, boolean trongTrang) {
        super(new BorderLayout());
        this.trongTrang = trongTrang;
        setBackground(Color.WHITE);

        pnlDong.setLayout(new BoxLayout(pnlDong, BoxLayout.Y_AXIS));
        pnlDong.setOpaque(false);
        if (trongTrang) {
            scrBang = null;
            add(pnlDauBang, BorderLayout.NORTH);
            add(pnlDong, BorderLayout.CENTER);
            setAlignmentX(LEFT_ALIGNMENT);
            return;
        }

        pnlNenDong.setBackground(Color.WHITE);
        pnlNenDong.add(pnlDong, BorderLayout.NORTH);
        pnlNenDong.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                boChonDong();
                pnlNenDong.requestFocusInWindow();
            }
        });

        scrBang = new JScrollPane(pnlNenDong,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrBang.setBorder(BorderFactory.createEmptyBorder());
        scrBang.getViewport().setBackground(Color.WHITE);
        scrBang.getVerticalScrollBar().setUnitIncrement(16);
        scrBang.setColumnHeaderView(pnlDauBang);
        add(scrBang, BorderLayout.CENTER);
    }

    @Override
    public Dimension getMaximumSize() {
        return trongTrang ? new Dimension(Integer.MAX_VALUE, getPreferredSize().height) : super.getMaximumSize();
    }

    public void xoaDuLieu() {
        pnlDong.removeAll();
        pnlNenDong.remove(lblThongTinGiua);
        pnlDong.setToolTipText(null);
        danhSachDong.clear();
        dongDangChon = null;
        chiSoDangChon = -1;
    }

    public void themDong(Component pnlDongMoi) {
        if (pnlDongMoi instanceof JComponent thanhPhan) {
            thanhPhan.setAlignmentX(LEFT_ALIGNMENT);
        }
        pnlDong.add(pnlDongMoi);
        if (!trongTrang && pnlDongMoi instanceof DongBangPanel dong) {
            cauHinhDongCoTheChon(dong);
            danhSachDong.add(dong);
        }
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

    /** Thông báo giữa vùng bảng cuộn, không tạo dòng dữ liệu giả. */
    public void hienThongTinGiua(String noiDung) {
        if (trongTrang) {
            hienThongTin(noiDung);
            return;
        }
        xoaDuLieu();
        lblThongTinGiua.setText(noiDung);
        lblThongTinGiua.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblThongTinGiua.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblThongTinGiua.setVerticalAlignment(JLabel.CENTER);
        pnlNenDong.add(lblThongTinGiua, BorderLayout.CENTER);
        scrBang.getViewport().setViewPosition(new java.awt.Point(0, 0));
        capNhatHienThi();
    }

    public void datLoi(String noiDungLoi) {
        pnlDong.setToolTipText(noiDungLoi);
    }

    public void capNhatHienThi() {
        revalidate();
        repaint();
    }

    public int getChiSoDongDangChon() {
        return chiSoDangChon;
    }

    public boolean chonDong(int chiSo) {
        if (chiSo < 0 || chiSo >= danhSachDong.size()) {
            return false;
        }
        DongBangPanel dong = danhSachDong.get(chiSo);
        chonDong(dong);
        dong.requestFocusInWindow();
        return true;
    }

    public void boChonDong() {
        chonDong(null);
    }

    private void cauHinhDongCoTheChon(DongBangPanel dong) {
        dong.setFocusable(true);
        dong.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        dong.getAccessibleContext().setAccessibleDescription("Dòng dữ liệu có thể chọn");

        MouseAdapter boChonBangChuot = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                chonDong(dong);
                dong.requestFocusInWindow();
            }
        };
        ganSuKienChuotDeQuy(dong, boChonBangChuot);

        dong.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                chonDong(dong);
            }
        });
        ganPhimDieuHuong(dong);
    }

    private void ganSuKienChuotDeQuy(Component component, MouseAdapter suKien) {
        component.addMouseListener(suKien);
        if (component instanceof Container container) {
            for (Component con : container.getComponents()) {
                ganSuKienChuotDeQuy(con, suKien);
            }
        }
    }

    private void ganPhimDieuHuong(DongBangPanel dong) {
        dong.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "dongTruoc");
        dong.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "dongSau");
        dong.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_HOME, 0), "dongDau");
        dong.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_END, 0), "dongCuoi");
        dong.getActionMap().put("dongTruoc", new HanhDongChuyenDong(-1, false));
        dong.getActionMap().put("dongSau", new HanhDongChuyenDong(1, false));
        dong.getActionMap().put("dongDau", new HanhDongChuyenDong(0, true));
        dong.getActionMap().put("dongCuoi", new HanhDongChuyenDong(1, true));
    }

    private void chonDong(DongBangPanel dongMoi) {
        if (dongDangChon == dongMoi) {
            return;
        }
        if (dongDangChon != null) {
            dongDangChon.datDuocChon(false);
        }
        dongDangChon = dongMoi;
        chiSoDangChon = dongMoi == null ? -1 : danhSachDong.indexOf(dongMoi);
        if (dongDangChon != null) {
            dongDangChon.datDuocChon(true);
            DongBangPanel dongCanCuon = dongDangChon;
            SwingUtilities.invokeLater(() -> dongCanCuon.scrollRectToVisible(
                    new Rectangle(0, 0, dongCanCuon.getWidth(), dongCanCuon.getHeight())));
        }
    }

    private final class HanhDongChuyenDong extends AbstractAction {
        private static final long serialVersionUID = 1L;
        private final int buoc;
        private final boolean denBien;

        private HanhDongChuyenDong(int buoc, boolean denBien) {
            this.buoc = buoc;
            this.denBien = denBien;
        }

        @Override
        public void actionPerformed(java.awt.event.ActionEvent e) {
            if (danhSachDong.isEmpty()) {
                return;
            }
            int chiSoMoi;
            if (denBien) {
                chiSoMoi = buoc == 0 ? 0 : danhSachDong.size() - 1;
            } else {
                int chiSoHienTai = chiSoDangChon < 0 ? 0 : chiSoDangChon;
                chiSoMoi = Math.max(0, Math.min(danhSachDong.size() - 1, chiSoHienTai + buoc));
            }
            DongBangPanel dongMoi = danhSachDong.get(chiSoMoi);
            chonDong(dongMoi);
            dongMoi.requestFocusInWindow();
        }
    }
}