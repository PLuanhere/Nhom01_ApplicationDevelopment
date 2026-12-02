package ui.component;

import com.formdev.flatlaf.FlatClientProperties;
import dao.TaiKhoanDAO;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import utils.BieuTuongUtil;
import utils.MatKhauUtil;

/**
 * Hop thoai Ho so & Doi mat khau chuan Figma Trang 6 (00.4).
 * Ho tro 2 che do:
 * - batBuocLanDau = true: Bat buoc doi mat khau mac dinh ngay sau khi dang nhap lan dau moi duoc vao MainFrame.
 * - batBuocLanDau = false: Mo tu Popover Tai khoan de xem ho so va chu dong doi mat khau.
 */
public class DoiMatKhauDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final transient TaiKhoan taiKhoan;
    private final boolean batBuocLanDau;
    private final transient TaiKhoanDAO taiKhoanDAO = new TaiKhoanDAO();

    private JPasswordField txtMatKhauCu;
    private final JPasswordField txtMatKhauMoi;
    private final JPasswordField txtXacNhan;
    private final JLabel lblLoi;
    private final JButton btnLuu;

    private boolean daDoiThanhCong = false;

    public DoiMatKhauDialog(Frame owner, TaiKhoan taiKhoan, boolean batBuocLanDau) {
        super(owner,
                batBuocLanDau
                        ? "Bắt buộc đổi mật khẩu lần đầu · " + taiKhoan.getNhanVien().getMaNhanVien()
                        : "Hồ sơ & Đổi mật khẩu · " + taiKhoan.getNhanVien().getMaNhanVien(),
                true);
        this.taiKhoan = taiKhoan;
        this.batBuocLanDau = batBuocLanDau;

        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setSize(500, batBuocLanDau ? 450 : 510);
        setResizable(false);
        setLocationRelativeTo(owner);

        if (getRootPane() != null) {
            getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
            getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);
        }

        JPanel pnlGoc = new JPanel(new BorderLayout(0, 14));
        pnlGoc.setBackground(Color.WHITE);
        pnlGoc.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // 1. Phan tren: Banner canh bao (neu bat buoc) + The thong tin tai khoan chi doc
        JPanel pnlTren = new JPanel();
        pnlTren.setLayout(new BoxLayout(pnlTren, BoxLayout.Y_AXIS));
        pnlTren.setOpaque(false);

        if (batBuocLanDau) {
            TheBoGocPanel pnlCanhBao = new TheBoGocPanel(
                    new BorderLayout(8, 0), 6, ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_VIEN);
            pnlCanhBao.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

            JLabel lblIc = new JLabel(BieuTuongUtil.iconThongTin(16, ThemeFlatLaf.MAU_CAM_CHU));
            JLabel lblMsg = new JLabel("<html><body style='width:395px'><b>Đổi mật khẩu lần đầu:</b> "
                    + "Tài khoản đang dùng mật khẩu mặc định của Garage. Bạn phải đặt mật khẩu mới "
                    + "trước khi vào màn hình làm việc.</body></html>");
            lblMsg.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            lblMsg.setForeground(ThemeFlatLaf.MAU_CAM_CHU);

            pnlCanhBao.add(lblIc, BorderLayout.WEST);
            pnlCanhBao.add(lblMsg, BorderLayout.CENTER);
            pnlTren.add(pnlCanhBao);
            pnlTren.add(Box.createVerticalStrut(12));
        }

        // The thong tin nhan vien chi doc (#F2F5F4)
        TheBoGocPanel pnlHoSo = new TheBoGocPanel(null, 6, ThemeFlatLaf.MAU_NEN_APP, ThemeFlatLaf.MAU_VIEN);
        pnlHoSo.setLayout(new BoxLayout(pnlHoSo, BoxLayout.Y_AXIS));
        pnlHoSo.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JLabel lblMa = new JLabel("Mã nhân viên (Tài khoản):  " + taiKhoan.getNhanVien().getMaNhanVien());
        lblMa.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblMa.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblTenVaiTro = new JLabel("Họ tên: " + taiKhoan.getHoTen()
                + "  ·  Vai trò: " + taiKhoan.getTenVaiTroHienThi());
        lblTenVaiTro.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblTenVaiTro.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlHoSo.add(lblMa);
        pnlHoSo.add(Box.createVerticalStrut(3));
        pnlHoSo.add(lblTenVaiTro);
        pnlTren.add(pnlHoSo);

        pnlGoc.add(pnlTren, BorderLayout.NORTH);

        // 2. Form nhap mat khau
        JPanel pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        int row = 0;

        if (!batBuocLanDau) {
            JLabel lblCu = new JLabel("Mật khẩu hiện tại *");
            lblCu.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            lblCu.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            gbc.gridy = row++;
            gbc.insets = new Insets(0, 0, 4, 0);
            pnlForm.add(lblCu, gbc);

            txtMatKhauCu = taoOMatKhau("Nhập mật khẩu hiện tại...");
            gbc.gridy = row++;
            gbc.insets = new Insets(0, 0, 12, 0);
            pnlForm.add(txtMatKhauCu, gbc);
        }

        JLabel lblMoi = new JLabel("Mật khẩu mới * (tối thiểu 6 ký tự, khác mật khẩu mặc định)");
        lblMoi.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblMoi.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        pnlForm.add(lblMoi, gbc);

        txtMatKhauMoi = taoOMatKhau("Nhập mật khẩu mới...");
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 12, 0);
        pnlForm.add(txtMatKhauMoi, gbc);

        JLabel lblXn = new JLabel("Xác nhận mật khẩu mới *");
        lblXn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblXn.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        pnlForm.add(lblXn, gbc);

        txtXacNhan = taoOMatKhau("Nhập lại mật khẩu mới...");
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        pnlForm.add(txtXacNhan, gbc);

        lblLoi = new JLabel(" ");
        lblLoi.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblLoi.setForeground(ThemeFlatLaf.MAU_DO_DAM);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 0, 0);
        pnlForm.add(lblLoi, gbc);

        pnlGoc.add(pnlForm, BorderLayout.CENTER);

        // 3. Chan dialog: Huy (Esc) + Luu (Enter)
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);

        JButton btnHuy = ThemeFlatLaf.taoNutPhu(batBuocLanDau ? "Quay lại đăng nhập (Esc)" : "Đóng (Esc)");
        btnLuu = ThemeFlatLaf.taoNutChinh(batBuocLanDau ? "Lưu mật khẩu & Tiếp tục" : "Cập nhật mật khẩu");

        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        pnlGoc.add(pnlNut, BorderLayout.SOUTH);

        setContentPane(pnlGoc);
        getRootPane().setDefaultButton(btnLuu);

        btnHuy.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
        btnLuu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyDoiMatKhau();
            }
        });

        // Phim tat Esc dong dialog
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dongDialogEsc");
        getRootPane().getActionMap().put("dongDialogEsc", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
    }

    public boolean isDaDoiThanhCong() {
        return daDoiThanhCong;
    }

    private JPasswordField taoOMatKhau(String placeholder) {
        JPasswordField pf = new JPasswordField();
        pf.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        pf.setPreferredSize(new Dimension(0, 36));
        pf.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        pf.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderColor: #D1DFDC; focusedBorderColor: #116653; showRevealButton: true; margin: 4,10,4,10");
        return pf;
    }

    private void xuLyDoiMatKhau() {
        if (!batBuocLanDau) {
            String mkCu = new String(txtMatKhauCu.getPassword());
            if (mkCu.isEmpty()) {
                lblLoi.setText("Vui lòng nhập mật khẩu hiện tại.");
                txtMatKhauCu.requestFocusInWindow();
                return;
            }
            if (!MatKhauUtil.kiemTraMatKhau(mkCu, taiKhoan.getMuoiSalt(), taiKhoan.getMatKhauBam())) {
                lblLoi.setText("Mật khẩu hiện tại không chính xác.");
                txtMatKhauCu.requestFocusInWindow();
                return;
            }
        }

        final String mkMoi = new String(txtMatKhauMoi.getPassword());
        String xacNhan = new String(txtXacNhan.getPassword());

        if (mkMoi.length() < MatKhauUtil.DO_DAI_TOI_THIEU || mkMoi.trim().isEmpty()) {
            lblLoi.setText("Mật khẩu mới phải có ít nhất " + MatKhauUtil.DO_DAI_TOI_THIEU + " ký tự và không toàn khoảng trắng.");
            txtMatKhauMoi.requestFocusInWindow();
            return;
        }
        if (MatKhauUtil.MAT_KHAU_MAC_DINH.equals(mkMoi)) {
            lblLoi.setText("Mật khẩu mới không được trùng mật khẩu mặc định của Garage.");
            txtMatKhauMoi.requestFocusInWindow();
            return;
        }
        if (MatKhauUtil.kiemTraMatKhau(mkMoi, taiKhoan.getMuoiSalt(), taiKhoan.getMatKhauBam())) {
            lblLoi.setText("Mật khẩu mới phải khác mật khẩu hiện tại.");
            txtMatKhauMoi.requestFocusInWindow();
            return;
        }
        if (!mkMoi.equals(xacNhan)) {
            lblLoi.setText("Xác nhận mật khẩu mới không khớp.");
            txtXacNhan.requestFocusInWindow();
            return;
        }

        // Chong double-click
        btnLuu.setEnabled(false);
        btnLuu.setText("Đang lưu...");
        lblLoi.setText(" ");

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final boolean thanhCong = taiKhoanDAO.doiMatKhau(taiKhoan, mkMoi);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnLuu.setEnabled(true);
                            btnLuu.setText(batBuocLanDau ? "Lưu mật khẩu & Tiếp tục" : "Cập nhật mật khẩu");
                            if (!thanhCong) {
                                lblLoi.setText("Không thể cập nhật mật khẩu. Tài khoản có thể đã bị khóa.");
                                return;
                            }
                            daDoiThanhCong = true;
                            JOptionPane.showMessageDialog(
                                    DoiMatKhauDialog.this,
                                    "Đổi mật khẩu thành công!",
                                    "Thông báo",
                                    JOptionPane.INFORMATION_MESSAGE
                            );
                            dispose();
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnLuu.setEnabled(true);
                            btnLuu.setText(batBuocLanDau ? "Lưu mật khẩu & Tiếp tục" : "Cập nhật mật khẩu");
                            JOptionPane.showMessageDialog(
                                    DoiMatKhauDialog.this,
                                    "Lỗi khi lưu mật khẩu mới: " + ex.getMessage(),
                                    "Lỗi cơ sở dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-change-password");
        luong.setDaemon(true);
        luong.start();
    }
}
