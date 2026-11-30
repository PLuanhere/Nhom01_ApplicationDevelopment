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
import session.SessionNguoiDung;

/**
 * Man hinh Dang nhap chuan Figma Trang 6 (00.3 · Dang nhap he thong).
 * Ben trai nen xanh thong dam #142D2E + 4 the vai tro bam dien nhanh; ben phai form trang + banner buoc tiep theo.
 */
public class DangNhapFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final JTextField txtTenDangNhap;
    private final JPasswordField txtMatKhau;
    private final JLabel lblLoi;
    private final transient TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();

    public DangNhapFrame() {
        setTitle("Đăng nhập — Garage Ô tô Đức Dũng");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1024, 640));
        setLocationRelativeTo(null);

        JPanel pnlGoc = new JPanel(new BorderLayout());
        pnlGoc.setBackground(ThemeFlatLaf.MAU_NEN_APP);

        // ============================================================
        // TRAI: Brand panel toi mau xanh thong #142D2E (rong 520px)
        // ============================================================
        JPanel pnlTrai = new JPanel(new BorderLayout());
        pnlTrai.setPreferredSize(new Dimension(520, 0));
        pnlTrai.setBackground(ThemeFlatLaf.MAU_SIDEBAR);
        pnlTrai.setBorder(BorderFactory.createEmptyBorder(44, 48, 40, 48));

        // Logo tren cung
        JPanel pnlLogo = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        pnlLogo.setOpaque(false);

        JLabel lblDD = new JLabel("DD");
        lblDD.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 16));
        lblDD.setOpaque(true);
        lblDD.setBackground(ThemeFlatLaf.MAU_LOGO_LIME);
        lblDD.setForeground(ThemeFlatLaf.MAU_SIDEBAR);
        lblDD.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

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

        // Giua: Headline + mo ta + 4 the vai tro bam dien nhanh tai khoan demo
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
        pnlForm.setPreferredSize(new Dimension(500, 380));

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
                "arc: 5; borderColor: #D1DFDC; focusedBorderColor: #116653; showRevealButton: true");
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 8, 0);
        pnlForm.add(txtMatKhau, gbc);

        lblLoi = new JLabel(" ");
        lblLoi.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblLoi.setForeground(ThemeFlatLaf.MAU_DO_DAM);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 10, 0);
        pnlForm.add(lblLoi, gbc);

        // Hang 2 nut: Dang nhap (Enter) [#116653] + Gioi thieu (About) [trang]
        JPanel pnlNut = new JPanel(new BorderLayout(10, 0));
        pnlNut.setOpaque(false);

        JButton btnDangNhap = ThemeFlatLaf.taoNutChinh("Đăng nhập (Enter)");
        btnDangNhap.setPreferredSize(new Dimension(0, 38));

        JButton btnGioiThieu = ThemeFlatLaf.taoNutPhu("Giới thiệu (About)");
        btnGioiThieu.setPreferredSize(new Dimension(145, 38));

        pnlNut.add(btnDangNhap, BorderLayout.CENTER);
        pnlNut.add(btnGioiThieu, BorderLayout.EAST);
        gbc.gridy = 7;
        gbc.insets = new Insets(0, 0, 16, 0);
        pnlForm.add(pnlNut, gbc);

        // Banner huong dan xanh duong #E0F2FE giong Figma 00.3
        JPanel pnlBanner = new JPanel(new BorderLayout(8, 0));
        pnlBanner.setBackground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN);
        pnlBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN, 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        JLabel lblBanner = new JLabel("<html><body style='width:450px'><b>ⓘ Bước tiếp theo:</b> "
                + "Sau khi đăng nhập, xem ngay thẻ có chấm đỏ để xử lý việc mới được giao. "
                + "Quên mật khẩu? Liên hệ Quản lý để đặt lại.</body></html>");
        lblBanner.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblBanner.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnlBanner.add(lblBanner, BorderLayout.CENTER);

        gbc.gridy = 8;
        gbc.insets = new Insets(0, 0, 0, 0);
        pnlForm.add(pnlBanner, gbc);

        pnlPhai.add(pnlForm);

        // Status bar day (Figma 00.3)
        StatusBarPanel statusBar = new StatusBarPanel(null);
        statusBar.capNhatTrangThaiSql(ConnectDB.getInstance().kiemTraKetNoi(), null);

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
    }

    private JPanel taoTheVaiTroDemo(String tenVaiTro, String moTa, final String userDemo) {
        final JPanel card = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        card.setBackground(ThemeFlatLaf.MAU_SIDEBAR_ACTIVE);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel lblBadge = ThemeFlatLaf.taoNhanTrangThai(tenVaiTro, ThemeFlatLaf.MAU_LOGO_LIME, ThemeFlatLaf.MAU_SIDEBAR);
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
                card.setBackground(new Color(44, 86, 88));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setBackground(ThemeFlatLaf.MAU_SIDEBAR_ACTIVE);
            }
        });
        return card;
    }

    private void xuLyDangNhap() {
        String user = txtTenDangNhap.getText().trim();
        String pass = new String(txtMatKhau.getPassword());

        if (user.isEmpty() || pass.isEmpty()) {
            lblLoi.setText("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
            return;
        }

        try {
            TaiKhoan tk = taiKhoanDAO.dangNhap(user, pass);
            if (tk == null) {
                lblLoi.setText("Sai tên đăng nhập, mật khẩu hoặc tài khoản đang bị khóa.");
                return;
            }
            SessionNguoiDung.dangNhap(tk);
            MainFrame mainFrame = new MainFrame(tk);
            mainFrame.setVisible(true);
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Không thể kết nối SQL Server QuanLiGarage.\n"
                            + "Hãy chắc chắn đã chạy database/QuanLiGarage.sql và database/DuLieuMau.sql.\n"
                            + "Chi tiết: " + ex.getMessage(),
                    "Lỗi kết nối cơ sở dữ liệu",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
