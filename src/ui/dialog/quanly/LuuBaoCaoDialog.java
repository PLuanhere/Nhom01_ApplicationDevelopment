package ui.dialog.quanly;

import dao.BaoCaoDAO;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.DinhDangUtil;

/** Nhập tiêu đề và lưu báo cáo bằng API snapshot hiện có của DAO. */
public class LuuBaoCaoDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final LocalDate tuNgay;
    private final LocalDate denNgay;
    private final boolean theoThang;
    private final BaoCaoDAO baoCaoDAO;
    private final String maNhanVien;
    private final JTextField txtTieuDe = ThemeFlatLaf.taoOThongTin("Nhập tiêu đề báo cáo", 30);
    private final JTextArea txaThongBao = taoVanBan(" ");
    private final JButton btnHuy = ThemeFlatLaf.taoNutPhu("Hủy");
    private final JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu báo cáo");
    private boolean dangLuu;
    private String maBaoCaoDaLuu;

    public LuuBaoCaoDialog(Window cha, LocalDate tu, LocalDate den, boolean theoThang,
            BaoCaoDAO dao, String maNhanVien) {
        super(cha, "Lưu báo cáo", ModalityType.APPLICATION_MODAL);
        tuNgay = tu;
        denNgay = den;
        this.theoThang = theoThang;
        baoCaoDAO = dao;
        this.maNhanVien = maNhanVien;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);

        JPanel pnlGoc = new JPanel(new BorderLayout(0, 14));
        pnlGoc.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlGoc.setBorder(BorderFactory.createEmptyBorder(18, 20, 14, 20));
        JLabel lblTieuDe = new JLabel("Lưu báo cáo doanh thu");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlGoc.add(lblTieuDe, BorderLayout.NORTH);

        TheBoGocPanel pnlForm = new TheBoGocPanel(new GridBagLayout(), 10,
                ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnlForm.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        String khoangNgay = DinhDangUtil.dinhDangNgay(tu) + " – " + DinhDangUtil.dinhDangNgay(den);
        themDong(pnlForm, taoVanBan("Khoảng thống kê: " + khoangNgay
                + "\nNhóm biểu đồ đã lưu: " + (theoThang ? "Theo tháng" : "Theo ngày")
                + (tu.equals(den) ? " (một cột tổng doanh thu ngày; không lưu chi tiết theo giờ)" : "")), 0, 10);
        JLabel lblNhan = new JLabel("Tiêu đề báo cáo *");
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblNhan.setLabelFor(txtTieuDe);
        themDong(pnlForm, lblNhan, 1, 5);
        txtTieuDe.setText("Báo cáo doanh thu " + khoangNgay);
        txtTieuDe.setMinimumSize(new Dimension(0, txtTieuDe.getPreferredSize().height));
        themDong(pnlForm, txtTieuDe, 2, 5);
        themDong(pnlForm, taoVanBan("Từ 3 đến 200 ký tự sau khi bỏ khoảng trắng đầu/cuối"
                + " và gộp khoảng trắng liên tiếp."), 3, 12);

        TheBoGocPanel pnlLuuY = new TheBoGocPanel(new BorderLayout(), 8,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        pnlLuuY.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JTextArea txaLuuY = taoVanBan("Số liệu được đọc lại tại thời điểm lưu, có thể khác số đang"
                + " hiển thị trên màn hình. Báo cáo lưu KPI và dữ liệu biểu đồ tổng hợp, không phải"
                + " snapshot danh sách từng giao dịch. Biểu đồ lưu theo ngày/tháng, không lưu các cột giờ."
                + " Doanh thu chỉ tính giao dịch thu tiền thành công.");
        txaLuuY.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnlLuuY.add(txaLuuY, BorderLayout.CENTER);
        themDong(pnlForm, pnlLuuY, 4, 12);
        txaThongBao.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        themDong(pnlForm, txaThongBao, 5, 0);

        JPanel pnlVungCuon = new JPanel(new BorderLayout());
        pnlVungCuon.setOpaque(false);
        pnlVungCuon.add(pnlForm, BorderLayout.NORTH);
        JScrollPane scrForm = new JScrollPane(pnlVungCuon);
        scrForm.setBorder(BorderFactory.createEmptyBorder());
        scrForm.getViewport().setBackground(ThemeFlatLaf.MAU_NEN_APP);
        scrForm.getVerticalScrollBar().setUnitIncrement(16);
        pnlGoc.add(scrForm, BorderLayout.CENTER);
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnlGoc.add(pnlNut, BorderLayout.SOUTH);
        setContentPane(pnlGoc);

        btnHuy.addActionListener(e -> dispose());
        btnLuu.addActionListener(e -> luuBaoCao());
        txtTieuDe.addActionListener(e -> luuBaoCao());
        getRootPane().setDefaultButton(btnLuu);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dispose();
            }

            @Override
            public void windowOpened(WindowEvent e) {
                txtTieuDe.requestFocusInWindow();
                txtTieuDe.selectAll();
            }
        });
        gioiHanManHinh(cha);
    }

    /** Null nếu chưa lưu thành công (bao gồm trường hợp người dùng hủy). */
    public String getMaBaoCaoDaLuu() {
        return maBaoCaoDaLuu;
    }

    /** Không cho đóng/mất kết quả khi DAO đang ghi; không hủy luồng ghi. */
    @Override
    public void dispose() {
        if (!dangLuu) {
            super.dispose();
        }
    }

    private void luuBaoCao() {
        if (dangLuu || !isShowing()) {
            return;
        }
        // Phải trùng cách chuẩn hóa trong BaoCaoDAO; không sửa nội dung ô khi có lỗi.
        String tieuDeChuan = txtTieuDe.getText().trim().replaceAll("\\s+", " ");
        if (tieuDeChuan.length() < 3 || tieuDeChuan.length() > 200) {
            hienThiLoi("Tiêu đề báo cáo phải có từ 3 đến 200 ký tự sau khi chuẩn hóa.");
            return;
        }
        if (tuNgay == null || denNgay == null || tuNgay.isAfter(denNgay)) {
            hienThiLoi("Khoảng ngày thống kê không hợp lệ. Vui lòng đóng và chọn lại khoảng ngày.");
            return;
        }
        if (baoCaoDAO == null || maNhanVien == null || maNhanVien.isBlank()) {
            hienThiLoi("Thiếu thông tin lưu báo cáo hoặc người lập. Vui lòng đóng và mở lại biểu mẫu.");
            return;
        }
        datDangLuu(true);
        Thread luong = new Thread(() -> {
            try {
                String ma = baoCaoDAO.luuBaoCao(tieuDeChuan, tuNgay, denNgay, maNhanVien, theoThang);
                if (ma == null || ma.isBlank()) {
                    throw new IllegalStateException("Không nhận được mã báo cáo đã lưu.");
                }
                SwingUtilities.invokeLater(() -> {
                    // Ghi nhận kết quả trước khi đóng; cha tự quyết định có mở báo cáo hay không.
                    maBaoCaoDaLuu = ma;
                    dangLuu = false;
                    dispose();
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    datDangLuu(false);
                    if (isDisplayable()) {
                        String chiTiet = ex.getMessage();
                        hienThiLoi("Không lưu được báo cáo: "
                                + (chiTiet == null || chiTiet.isBlank() ? "Vui lòng thử lại sau." : chiTiet));
                    }
                });
            }
        }, "garage-quanly-luu-bao-cao");
        // Không ngắt tác vụ ghi khi đóng cửa sổ; chờ nhận kết quả commit/rollback.
        luong.start();
    }

    private void datDangLuu(boolean giaTri) {
        dangLuu = giaTri;
        txtTieuDe.setEnabled(!giaTri);
        btnHuy.setEnabled(!giaTri);
        btnLuu.setEnabled(!giaTri);
        btnLuu.setText(giaTri ? "Đang lưu..." : "Lưu báo cáo");
        txaThongBao.setForeground(giaTri ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_DO_CHU);
        txaThongBao.setText(giaTri ? "Đang đọc lại số liệu và lưu báo cáo. Vui lòng chờ, không đóng cửa sổ." : " ");
    }

    private void hienThiLoi(String thongBao) {
        txaThongBao.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        txaThongBao.setText(thongBao);
        txtTieuDe.requestFocusInWindow();
        txaThongBao.scrollRectToVisible(new Rectangle(0, 0,
                txaThongBao.getWidth(), txaThongBao.getHeight()));
    }

    private static JTextArea taoVanBan(String noiDung) {
        JTextArea txa = new JTextArea(noiDung);
        txa.setEditable(false);
        txa.setFocusable(false);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        txa.setOpaque(false);
        txa.setBorder(BorderFactory.createEmptyBorder());
        txa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        return txa;
    }

    private static void themDong(JPanel pnl, JComponent thanhPhan, int dong, int leDuoi) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = dong;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(0, 0, leDuoi, 0);
        pnl.add(thanhPhan, gbc);
    }

    private void gioiHanManHinh(Window cha) {
        Rectangle vung = new Rectangle(getGraphicsConfiguration().getBounds());
        Insets le = Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        vung.x += le.left;
        vung.y += le.top;
        vung.width -= le.left + le.right;
        vung.height -= le.top + le.bottom;
        int rongToiDa = Math.max(1, vung.width - 24);
        int caoToiDa = Math.max(1, vung.height - 24);
        setMinimumSize(new Dimension(Math.min(420, rongToiDa), Math.min(300, caoToiDa)));
        setSize(Math.min(640, rongToiDa), Math.min(480, caoToiDa));
        setLocationRelativeTo(cha);
        setLocation(Math.max(vung.x, Math.min(getX(), vung.x + vung.width - getWidth())),
                Math.max(vung.y, Math.min(getY(), vung.y + vung.height - getHeight())));
    }
}