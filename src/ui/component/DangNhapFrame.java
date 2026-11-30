package ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import connectDB.ConnectDB;
import dao.TaiKhoanDAO;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import session.SessionNguoiDung;
import utils.BieuTuongUtil;

/**
 * Man hinh Dang nhap chuan Figma Trang 6 (00.3) - bo goc muot, Title Bar toi #0D1E1F,
 * kiem tra SQL va dang nhap tren luong nen de khong bao gio giat giao dien.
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
        // TRAI: Brand panel xanh thong dam #142D2E (rong 520px)
        // ============================================================
        JPanel pnlTrai = new JPanel(new BorderLayout());
        pnlTrai.setPreferredSize(new Dimension(520, 0));
        pnlTrai.setBackground(ThemeFlatLaf.MAU_SIDEBAR);
        pnlTrai.setBorder(BorderFactory.createEmptyBorder(44, 48, 40, 48));

        JPanel pnlLogo = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        pnlLogo.setOpaque(false);

        NhanBoGocLabel lblDD = new NhanBoGocLabel("DD", 8, ThemeFlatLaf.MAU_LOGO_LIME,
                ThemeFlatLaf.MAU_SIDEBAR, null, 8, 10);
        lblDD.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 16));

        JPanel pnlTenLogo = new JPanel();
        pnlTenLogo.setLayout(new BoxLayout(pnlTenLogo, BoxLayout.Y_AXIS));
        pnlTenLogo.setOpaque(false);

        JLabel lblBrand = new JLabel("ĐỨC DŨNG");
        lblBrand.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 15));
        lblBrand.setForeground(Color.WHITE);

        JLabel lblBrandSub = new JLabel("QUẢN LÝ XƯỞNG SỬA CHỮA Ô TÔ");
        lblBrandSub.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 10));
        lblBrandSub.setForeground(ThemeFlatLaf.MAU_SIDEBAR_PHU);

        pnlTenLogo.add(lblBrand);
        pnlTenLogo.add(lblBrandSub);
        pnlLogo.add(lblDD);
        pnlLogo.add(pnlTenLogo);
        pnlTrai.add(pnlLogo, BorderLayout.NORTH);

        JPanel pnlGiuaTrai = new JPanel();
        pnlGiuaTrai.setLayout(new BoxLayout(pnlGiuaTrai, BoxLayout.Y_AXIS));
        pnlGiuaTrai.setOpaque(false);
        pnlGiuaTrai.setBorder(BorderFactory.createEmptyBorder(48, 0, 24, 0));

        JLabel lblHeadline = new JLabel("<html>Làm việc nhanh gọn,<br>đúng vai trò, đúng quy trình</html>");
        lblHeadline.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 28));
        lblHeadline.setForeground(Color.WHITE);
        lblHeadline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblMoTa = new JLabel("<html><body style='width:400px'>"
                + "Đăng nhập bằng tài khoản được cấp. Hệ thống tự động mở đúng màn hình công việc "
                + "và hiện chấm đỏ cho các thông báo mới. (Bấm vào thẻ vai trò bên dưới để điền nhanh tài khoản mẫu)"
                + "</body></html>");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);
        lblMoTa.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlGiuaTrai.add(lblHeadline);
        pnlGiuaTrai.add(Box.createVerticalStrut(14));
        pnlGiuaTrai.add(lblMoTa);
        pnlGiuaTrai.add(Box.createVerticalStrut(20));

        pnlGiuaTrai.add(taoTheVaiTroDemo("Lễ tân", "Tiếp nhận · Lập hóa đơn · Thanh toán · Bàn giao", "letan1"));
        pnlGiuaTrai.add(Box.createVerticalStrut(8));
        pnlGiuaTrai.add(taoTheVaiTroDemo("NV Kiểm tra", "Kiểm tra xe · Báo giá có hình ảnh · Nghiệm thu", "kiemtra1"));
        pnlGiuaTrai.add(Box.createVerticalStrut(8));
        pnlGiuaTrai.add(taoTheVaiTroDemo("NV Sửa chữa", "Thực hiện hạng mục · Ghi vật tư thực dùng", "suachua1"));
        pnlGiuaTrai.add(Box.createVerticalStrut(8));
        pnlGiuaTrai.add(taoTheVaiTroDemo("Quản lý", "Điều hành xưởng · Nhân sự · Kho · Thống kê", "quanly"));

        pnlTrai.add(pnlGiuaTrai, BorderLayout.CENTER);

        JLabel lblChanTrai = new JLabel("Mật khẩu được mã hóa SHA-256 + Salt · Hỗ trợ giới thiệu & hướng dẫn F1");
        lblChanTrai.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblChanTrai.setForeground(ThemeFlatLaf.MAU_SIDEBAR_PHU);
        pnlTrai.add(lblChanTrai, BorderLayout.SOUTH);

        // ============================================================
        // PHAI: Form dang nhap nen trang sach (Figma 00.3)
        // ============================================================
        JPanel pnlPhai = new JPanel(new GridBagLayout());
        pnlPhai.setBackground(Color.WHITE);

        JPanel pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setBackground(Color.WHITE);
        pnlForm.setPreferredSize(new Dimension(500, 390));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel lblTieuDeForm = new JLabel("Đăng nhập tài khoản nhân viên");
        lblTieuDeForm.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 22));
        lblTieuDeForm.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        pnlForm.add(lblTieuDeForm, gbc);

        JLabel lblSubForm = new JLabel("Nhập tài khoản nội bộ để bắt đầu ca làm việc.");
        lblSubForm.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblSubForm.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 20, 0);
        pnlForm.add(lblSubForm, gbc);

        JLabel lblUser = new JLabel("Tên đăng nhập *");
        lblUser.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblUser.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 5, 0);
        pnlForm.add(lblUser, gbc);

        txtTenDangNhap = ThemeFlatLaf.taoOThongTin("Nhập tài khoản (VD: letan1, kiemtra1, suachua1, quanly)", 24);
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
        txtMatKhau.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập mật khẩu... (demo: Garage@2026!)");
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

        JPanel pnlNut = new JPanel(new BorderLayout(10, 0));
        pnlNut.setOpaque(false);

        btnDangNhap = ThemeFlatLaf.taoNutChinh("Đăng nhập (Enter)");
        btnDangNhap.setPreferredSize(new Dimension(0, 38));

        JButton btnGioiThieu = ThemeFlatLaf.taoNutPhu("Giới thiệu (About)");
        btnGioiThieu.setPreferredSize(new Dimension(145, 38));

        pnlNut.add(btnDangNhap, BorderLayout.CENTER);
        pnlNut.add(btnGioiThieu, BorderLayout.EAST);
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 16, 0);
        pnlForm.add(pnlNut, gbc);

        // Banner huong dan bo goc + icon thong tin vector
        TheBoGocPanel pnlBanner = new TheBoGocPanel(
                new BorderLayout(10, 0), 6,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        pnlBanner.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JLabel lblIconInfo = new JLabel(BieuTuongUtil.iconThongTin(16, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        JLabel lblBanner = new JLabel("<html><body style='width:425px'><b>Bước tiếp theo:</b> "
                + "Sau khi đăng nhập, xem ngay thẻ có chấm đỏ để xử lý việc mới được giao. "
                + "Quên mật khẩu? Liên hệ Quản lý để đặt lại.</body></html>");
        lblBanner.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblBanner.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);

        pnlBanner.add(lblIconInfo, BorderLayout.WEST);
        pnlBanner.add(lblBanner, BorderLayout.CENTER);

        gbc.gridy = 8;
        gbc.insets = new Insets(0, 0, 0, 0);
        pnlForm.add(pnlBanner, gbc);

        pnlPhai.add(pnlForm);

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
        btnGioiThieu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JOptionPane.showMessageDialog(
                        DangNhapFrame.this,
                        "HỆ THỐNG QUẢN LÝ GARAGE Ô TÔ ĐỨC DŨNG\n"
                                + "Phiên bản: 2.0 (Java 17 · Swing FlatLaf · SQL Server)\n"
                                + "Nhóm 01 - Khoa CNTT - Đại học Công nghiệp TP.HCM (IUH)\n"
                                + "Thành viên: Phan Hoàng Luân (Leader), Chung Ngô Minh Hoàng, Nguyễn Trung Hậu, Nguyễn Minh Vũ.",
                        "Giới thiệu phần mềm (About)",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }
        });

        // Kiem tra SQL tren luong nen de cua so dang nhap hien len tuc thi khong bi dung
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
                        statusBar.capNhatTrangThaiSql(daKetNoi, null);
                    }
                });
            }
        }, "garage-check-sql-login");
        luong.setDaemon(true);
        luong.start();
    }

    private TheBoGocPanel taoTheVaiTroDemo(String tenVaiTro, String moTa, final String userDemo) {
        final TheBoGocPanel card = new TheBoGocPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 8), 6, ThemeFlatLaf.MAU_SIDEBAR_ACTIVE, null);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        NhanBoGocLabel lblBadge = ThemeFlatLaf.taoNhanTrangThai(
                tenVaiTro, ThemeFlatLaf.MAU_LOGO_LIME, ThemeFlatLaf.MAU_SIDEBAR);
        JLabel lblText = new JLabel(moTa);
        lblText.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblText.setForeground(ThemeFlatLaf.MAU_SIDEBAR_CHU);

        card.add(lblBadge);
        card.add(lblText);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                txtTenDangNhap.setText(userDemo);
                txtMatKhau.setText("Garage@2026!");
                lblLoi.setText(" ");
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                card.setMauNenBoGoc(new Color(44, 86, 88));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setMauNenBoGoc(ThemeFlatLaf.MAU_SIDEBAR_ACTIVE);
            }
        });
        return card;
    }

    private void xuLyDangNhap() {
        final String user = txtTenDangNhap.getText().trim();
        final String pass = new String(txtMatKhau.getPassword());

        if (user.isEmpty() || pass.isEmpty()) {
            lblLoi.setText("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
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
                                lblLoi.setText("Sai tên đăng nhập, mật khẩu hoặc tài khoản đang bị khóa.");
                                return;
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
}
