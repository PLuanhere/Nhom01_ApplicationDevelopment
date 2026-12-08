package ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import connectDB.ConnectDB;
import dao.TaiKhoanDAO;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.sql.SQLException;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import session.SessionNguoiDung;
import utils.BieuTuongUtil;

/**
 * Man hinh Dang nhap chuan Figma Trang 6 (00.3 · Dang nhap he thong).
 * Ban ung dung that, dang nhap bang tai khoan nhan vien duoc cap.
 */
public class DangNhapFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final JTextField txtTenDangNhap;
    private final JPasswordField txtMatKhau;
    private final JButton btnDangNhap;
    private final JLabel lblLoi;
    private final StatusBarPanel statusBar;
    private final transient TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();

    public DangNhapFrame() {
        setTitle("Đăng nhập — Garage Ô tô Đức Dũng");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1024, 640));
        setLocationRelativeTo(null);
        ThemeFlatLaf.apDungThanhTieuDeToi(this);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(ThemeFlatLaf.MAU_NEN_APP);

        // ============================================================
        // TRAI: Thuong hieu va mo ta ngan, khong hien thi danh sach vai tro.
        // ============================================================
        JPanel pnlTrai = new NenDangNhapPanel();
        pnlTrai.setPreferredSize(new Dimension(500, 0));
        pnlTrai.setBackground(ThemeFlatLaf.MAU_SIDEBAR);
        pnlTrai.setBorder(BorderFactory.createEmptyBorder(40, 40, 32, 40));

        JPanel pnlLogo = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        pnlLogo.setOpaque(false);

        JLabel lblLogo = AnhThuongHieu.taoNhanLogo(48);

        JPanel pnlTenLogo = new JPanel();
        pnlTenLogo.setLayout(new BoxLayout(pnlTenLogo, BoxLayout.Y_AXIS));
        pnlTenLogo.setOpaque(false);

        JLabel lblBrand = new JLabel("ĐỨC DŨNG");
        lblBrand.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 15));
        lblBrand.setForeground(Color.WHITE);

        JLabel lblBrandSub = new JLabel("QUẢN LÝ XƯỞNG SỬA CHỮA Ô TÔ");
        lblBrandSub.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 10));
        lblBrandSub.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);

        pnlTenLogo.add(lblBrand);
        pnlTenLogo.add(lblBrandSub);
        pnlLogo.add(lblLogo);
        pnlLogo.add(pnlTenLogo);
        pnlTrai.add(pnlLogo, BorderLayout.NORTH);

        JPanel pnlGiuaTrai = new JPanel();
        pnlGiuaTrai.setLayout(new BoxLayout(pnlGiuaTrai, BoxLayout.Y_AXIS));
        pnlGiuaTrai.setOpaque(false);

        JLabel lblHeadline = new JLabel("<html>Làm việc nhanh gọn,<br>đúng vai trò, đúng quy trình</html>");
        lblHeadline.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 26));
        lblHeadline.setForeground(Color.WHITE);
        lblHeadline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblMoTa = new JLabel("<html><body style='width:300px'>"
                + "Đăng nhập bằng tài khoản nhân viên được cấp. Hệ thống tự động mở đúng màn hình công việc "
                + "và hiện chấm đỏ cho các thông báo mới."
                + "</body></html>");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);
        lblMoTa.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlGiuaTrai.add(lblHeadline);
        pnlGiuaTrai.add(Box.createVerticalStrut(14));
        pnlGiuaTrai.add(lblMoTa);

        JPanel pnlNoiDungTrai = new JPanel(new GridBagLayout());
        pnlNoiDungTrai.setOpaque(false);
        GridBagConstraints gbcTrai = new GridBagConstraints();
        gbcTrai.weightx = 1.0;
        gbcTrai.fill = GridBagConstraints.HORIZONTAL;
        gbcTrai.insets = new Insets(0, 0, 72, 0);
        pnlNoiDungTrai.add(pnlGiuaTrai, gbcTrai);
        pnlTrai.add(pnlNoiDungTrai, BorderLayout.CENTER);

        // ============================================================
        // PHAI: Form dang nhap nen trang sach (Figma 00.3)
        // ============================================================
        JPanel pnlPhai = new JPanel(new GridBagLayout());
        pnlPhai.setBackground(Color.WHITE);

        JPanel pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblTieuDeForm = new JLabel("Đăng nhập tài khoản nhân viên");
        lblTieuDeForm.setHorizontalAlignment(JLabel.CENTER);
        lblTieuDeForm.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 22));
        lblTieuDeForm.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        pnlForm.add(lblTieuDeForm, gbc);

        JLabel lblSubForm = new JLabel("Nhập tài khoản nội bộ để bắt đầu làm việc.");
        lblSubForm.setHorizontalAlignment(JLabel.CENTER);
        lblSubForm.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblSubForm.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 20, 0);
        pnlForm.add(lblSubForm, gbc);

        JLabel lblUser = new JLabel("Mã nhân viên *");
        lblUser.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblUser.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 5, 0);
        pnlForm.add(lblUser, gbc);

        txtTenDangNhap = ThemeFlatLaf.taoOThongTin("Nhập mã nhân viên (VD: NV001, NV002, NV004, NV006)", 24);
        txtTenDangNhap.setPreferredSize(new Dimension(0, 38));
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 14, 0);
        pnlForm.add(txtTenDangNhap, gbc);

        JLabel lblPass = new JLabel("Mật khẩu *");
        lblPass.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblPass.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 5, 0);
        pnlForm.add(lblPass, gbc);

        txtMatKhau = new JPasswordField();
        txtMatKhau.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txtMatKhau.setPreferredSize(new Dimension(0, 38));
        txtMatKhau.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập mật khẩu...");
        txtMatKhau.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderColor: #D1DFDC; focusedBorderColor: #116653; showRevealButton: true; margin: 4,10,4,10");
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 8, 0);
        pnlForm.add(txtMatKhau, gbc);

        lblLoi = new JLabel(" ");
        lblLoi.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblLoi.setForeground(ThemeFlatLaf.MAU_DO_DAM);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 10, 0);
        pnlForm.add(lblLoi, gbc);

        btnDangNhap = ThemeFlatLaf.taoNutChinh("Đăng nhập (Enter)");
        btnDangNhap.setPreferredSize(new Dimension(0, 38));
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 16, 0);
        pnlForm.add(btnDangNhap, gbc);

        // Banner huong dan bo goc + icon thong tin vector
        TheBoGocPanel pnlBanner = new TheBoGocPanel(
                new BorderLayout(10, 0), 6,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        pnlBanner.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JLabel lblIconInfo = new JLabel(BieuTuongUtil.iconThongTin(16, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        JLabel lblBanner = new JLabel("<html><body style='width:300px'><b>Bước tiếp theo:</b> "
                + "Sau khi đăng nhập, xem ngay thẻ có chấm đỏ để xử lý việc mới được giao. "
                + "Quên mật khẩu? Liên hệ Quản lý để đặt lại.</body></html>");
        lblBanner.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblBanner.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);

        pnlBanner.add(lblIconInfo, BorderLayout.WEST);
        pnlBanner.add(lblBanner, BorderLayout.CENTER);

        gbc.gridy = 8;
        gbc.insets = new Insets(0, 0, 0, 0);
        pnlForm.add(pnlBanner, gbc);

        pnlForm.setPreferredSize(new Dimension(470, pnlForm.getPreferredSize().height));
        GridBagConstraints gbcForm = new GridBagConstraints();
        gbcForm.insets = new Insets(24, 28, 24, 28);
        pnlPhai.add(pnlForm, gbcForm);

        statusBar = new StatusBarPanel(null);

        JPanel pnlGiua = new JPanel(new BorderLayout());
        pnlGiua.add(pnlTrai, BorderLayout.WEST);
        pnlGiua.add(pnlPhai, BorderLayout.CENTER);

        pnlGoc.add(pnlGiua, BorderLayout.CENTER);
        pnlGoc.add(statusBar, BorderLayout.SOUTH);
        setContentPane(pnlGoc);

        getRootPane().setDefaultButton(btnDangNhap);
        btnDangNhap.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyDangNhap();
            }
        });

        // Phim tat F1 ngay o man Dang nhap
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), "moHuongDanF1");
        getRootPane().getActionMap().put("moHuongDanF1", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                JOptionPane.showMessageDialog(
                        DangNhapFrame.this,
                        "Nhập tài khoản và mật khẩu nội bộ được Quản lý cấp để vào đúng giao diện vai trò.\n"
                                + "Nếu quên mật khẩu hoặc tài khoản bị khóa, vui lòng liên hệ Quản lý xưởng.",
                        "Hướng dẫn đăng nhập (F1)",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }
        });

        kiemTraSqlTrenLuongNen();
    }

    private void kiemTraSqlTrenLuongNen() {
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean daKetNoi = ConnectDB.getInstance().kiemTraKetNoi();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        if (isDisplayable()) {
                            statusBar.capNhatTrangThaiSql(daKetNoi, null);
                        }
                    }
                });
            }
        }, "garage-check-sql-login");
        luong.setDaemon(true);
        luong.start();
    }

    private void xuLyDangNhap() {
        final String user = txtTenDangNhap.getText().trim();
        final String pass = new String(txtMatKhau.getPassword());

        if (user.isEmpty() || pass.isEmpty()) {
            lblLoi.setText("Vui lòng nhập đầy đủ mã nhân viên và mật khẩu.");
            return;
        }

        btnDangNhap.setEnabled(false);
        btnDangNhap.setText("Đang xác thực...");
        lblLoi.setText(" ");

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final TaiKhoan tk = taiKhoanDAO.dangNhap(user, pass);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnDangNhap.setEnabled(true);
                            btnDangNhap.setText("Đăng nhập (Enter)");
                            if (tk == null) {
                                lblLoi.setText("Sai mã nhân viên, mật khẩu hoặc tài khoản đang bị khóa.");
                                return;
                            }
                            if (tk.isBuocDoiMatKhau()) {
                                DoiMatKhauDialog dialog = new DoiMatKhauDialog(DangNhapFrame.this, tk, true);
                                dialog.setVisible(true);
                                if (!dialog.isDaDoiThanhCong()) {
                                    txtMatKhau.setText("");
                                    lblLoi.setText("Bạn bắt buộc đổi mật khẩu lần đầu trước khi vào hệ thống.");
                                    return;
                                }
                            }
                            SessionNguoiDung.dangNhap(tk);
                            MainFrame mainFrame = new MainFrame(tk);
                            mainFrame.setVisible(true);
                            dispose();
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnDangNhap.setEnabled(true);
                            btnDangNhap.setText("Đăng nhập (Enter)");
                            statusBar.capNhatTrangThaiSql(false, null);
                            JOptionPane.showMessageDialog(
                                    DangNhapFrame.this,
                                    "Không thể kết nối SQL Server QuanLiGarage.\n"
                                            + "Hãy chắc chắn đã chạy database/QuanLiGarage.sql và database/DuLieuMau.sql.\n"
                                            + "Chi tiết: " + ex.getMessage(),
                                    "Lỗi kết nối cơ sở dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-login-auth");
        luong.setDaemon(true);
        luong.start();
    }

    private static final class NenDangNhapPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final BufferedImage ANH_NEN = AnhThuongHieu.docAnh("/images/thuong_hieu/nen-dang-nhap.jpg");
        private static final float[] VI_TRI_LOP_TOI = {0.0f, 0.58f, 1.0f};
        private static final Color[] MAU_LOP_TOI = {
            new Color(13, 30, 31, 167),
            new Color(13, 30, 31, 118),
            new Color(13, 30, 31, 46)
        };

        NenDangNhapPanel() {
            super(new BorderLayout());
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int rong = getWidth();
            int cao = getHeight();
            if (ANH_NEN == null || rong <= 0 || cao <= 0) {
                return;
            }

            // Giữ tỷ lệ ảnh và cắt phần thừa theo khung khi cửa sổ đổi kích thước.
            double tyLe = Math.max((double) rong / ANH_NEN.getWidth(), (double) cao / ANH_NEN.getHeight());
            int rongAnh = (int) Math.ceil(ANH_NEN.getWidth() * tyLe);
            int caoAnh = (int) Math.ceil(ANH_NEN.getHeight() * tyLe);
            int x = (rong - rongAnh) / 2;
            int y = (cao - caoAnh) / 2;

            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(ANH_NEN, x, y, rongAnh, caoAnh, null);
                g2.setPaint(new LinearGradientPaint(0, 0, rong, cao, VI_TRI_LOP_TOI, MAU_LOP_TOI));
                g2.fillRect(0, 0, rong, cao);
            } finally {
                g2.dispose();
            }
        }
    }
}
