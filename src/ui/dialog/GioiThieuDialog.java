package ui.dialog;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;

/** Thông tin giới thiệu ứng dụng; không đọc hoặc thay đổi hồ sơ nghiệp vụ. */
public class GioiThieuDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    public GioiThieuDialog(Window chu) {
        super(chu, "Giới thiệu phần mềm", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel pnl = new JPanel(new BorderLayout(0, 12));
        pnl.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        pnl.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        JScrollPane scr = new JScrollPane(taoNoiDung());
        scr.setBorder(null);
        scr.getVerticalScrollBar().setUnitIncrement(16);
        pnl.add(scr, BorderLayout.CENTER);
        JButton btnDong = ThemeFlatLaf.taoNutChinh("Đóng giới thiệu");
        btnDong.addActionListener(e -> dispose());
        JPanel pnlNut = new JPanel(new BorderLayout());
        pnlNut.setOpaque(false);
        pnlNut.add(new JLabel("Hướng dẫn thao tác: bấm F1 trong cửa sổ chính"), BorderLayout.WEST);
        pnlNut.add(btnDong, BorderLayout.EAST);
        pnl.add(pnlNut, BorderLayout.SOUTH);
        setContentPane(pnl);
        getRootPane().setDefaultButton(btnDong);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(760, 580);
        setMinimumSize(new Dimension(650, 500));
        setLocationRelativeTo(chu);
    }

    /** Nội dung giới thiệu chung, dùng cùng màu và thẻ với khung ứng dụng. */
    public static JPanel taoNoiDung() {
        JPanel pnl = new JPanel(new BorderLayout(0, 14));
        pnl.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        TheBoGocPanel pnlDau = new TheBoGocPanel(new BorderLayout(0, 8), 8,
                ThemeFlatLaf.MAU_SIDEBAR, ThemeFlatLaf.MAU_SIDEBAR);
        pnlDau.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel lbl = new JLabel("GARAGE Ô TÔ ĐỨC DŨNG");
        lbl.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lbl.setForeground(ThemeFlatLaf.MAU_LOGO_LIME);
        pnlDau.add(lbl, BorderLayout.NORTH);
        JLabel lblMoTa = new JLabel("Hệ thống quản lý dịch vụ sửa chữa ô tô");
        lblMoTa.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);
        pnlDau.add(lblMoTa, BorderLayout.SOUTH);
        pnl.add(pnlDau, BorderLayout.NORTH);
        JPanel pnlThe = new JPanel(new GridLayout(0, 1, 0, 12));
        pnlThe.setOpaque(false);
        pnlThe.add(the("Mục đích sử dụng", "Hỗ trợ phối hợp tiếp nhận, kiểm tra, báo giá, sửa chữa, nghiệm thu, "
                + "thanh toán và bàn giao. Hồ sơ được liên kết theo từng lượt xe để tra cứu và đối chiếu."));
        pnlThe.add(the("Đồ án môn Phát triển ứng dụng · Nhóm 01", "Trường Đại học Công nghiệp TP.HCM (IUH)\n"
                + "Phan Hoàng Luân · Chung Ngô Minh Hoàng\nNguyễn Trung Hậu · Nguyễn Minh Vũ"));
        pnlThe.add(the("Nền tảng", "Java 17 · Java Swing / FlatLaf · Microsoft SQL Server\n"
                + "Ứng dụng desktop nội bộ dành cho Lễ tân, Nhân viên kiểm tra, Nhân viên sửa chữa và Quản lý."));
        JPanel pnlCanTren = new JPanel(new BorderLayout());
        pnlCanTren.setOpaque(false);
        pnlCanTren.add(pnlThe, BorderLayout.NORTH);
        pnl.add(pnlCanTren, BorderLayout.CENTER);
        return pnl;
    }

    private static JPanel the(String tieuDe, String noiDung) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 8), 8,
                ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel lbl = new JLabel(tieuDe);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        pnl.add(lbl, BorderLayout.NORTH);
        JTextArea txa = new JTextArea(noiDung, 3, 52);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        txa.setEditable(false);
        txa.setFocusable(false);
        txa.setOpaque(false);
        pnl.add(txa, BorderLayout.CENTER);
        return pnl;
    }
}
