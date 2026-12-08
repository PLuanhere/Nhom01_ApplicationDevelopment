package ui.dialog.letan;

import dao.KhachHangDAO;
import entity.KhachHang;

import ui.component.ThemeFlatLaf;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.sql.SQLException;
import entity.TaiKhoan;
import session.SessionNguoiDung;
import javax.swing.SwingUtilities;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;

/** Thêm khách hàng; chỉ đóng khi ghi SQL thành công. */
public class ThemKhachHangDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final JTextField txtHoTen = ThemeFlatLaf.taoOThongTin("VD: Nguyễn Văn An", 24);
    private final JTextField txtSoDienThoai = ThemeFlatLaf.taoOThongTin("VD: 0901234567", 24);
    private final JTextField txtDiaChi = ThemeFlatLaf.taoOThongTin("VD: 12 Nguyễn Huệ, TP. Hồ Chí Minh", 24);
    private final JTextField txtEmail = ThemeFlatLaf.taoOThongTin("VD: an.nguyen@example.com", 24);
    private final JTextField txtGhiChu = ThemeFlatLaf.taoOThongTin("VD: Liên hệ trước khi giao xe", 24);
    private KhachHang ketQua;
    private boolean dangLuu;


    public ThemKhachHangDialog(Window chu) {
        this(chu, null);
    }

    public ThemKhachHangDialog(Window chu, KhachHang cu) {
        super(chu, cu == null ? "Thêm khách hàng mới" : "Sửa hồ sơ khách hàng", ModalityType.APPLICATION_MODAL);
        if (cu != null) {
            txtHoTen.setText(cu.getHoTen());
            txtSoDienThoai.setText(cu.getSoDienThoai());
            txtDiaChi.setText(cu.getDiaChi());
            txtEmail.setText(cu.getEmail());
            txtGhiChu.setText(cu.getGhiChu());
        }

        JPanel pnl = new JPanel(new GridBagLayout());
        pnl.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        themDong(pnl, 0, "Họ tên *", txtHoTen);
        themDong(pnl, 1, "Số điện thoại *", txtSoDienThoai);
        themDong(pnl, 2, "Địa chỉ", txtDiaChi);
        themDong(pnl, 3, "Email", txtEmail);
        themDong(pnl, 4, "Ghi chú", txtGhiChu);
        JLabel lblBatBuoc = new JLabel("Các trường có dấu * là bắt buộc.");
        lblBatBuoc.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 5;
        gc.gridwidth = 2;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(8, 0, 0, 0);
        pnl.add(lblBatBuoc, gc);
        JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu và chọn");
        JButton btnHuy = ThemeFlatLaf.taoNutPhu("Hủy");
        JPanel pnlNut = new JPanel();
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        add(pnl, BorderLayout.CENTER);
        add(pnlNut, BorderLayout.SOUTH);
        btnHuy.addActionListener(e -> dispose());
        btnLuu.addActionListener(e -> {
            if (dangLuu) {
                return;
            }
            String hoTen = txtHoTen.getText();
            String soDienThoai = txtSoDienThoai.getText();
            String diaChi = txtDiaChi.getText();
            String email = txtEmail.getText();
            String ghiChu = txtGhiChu.getText();
            if (hoTen.trim().replaceAll("\\s+", " ").length() < 2
                    || hoTen.trim().replaceAll("\\s+", " ").length() > 150) {
                baoLoi(new IllegalArgumentException("Họ tên phải có từ 2 đến 150 ký tự."));
                return;
            }
            if (!soDienThoai.replaceAll("[\\s-]", "").matches("0[0-9]{9}")) {
                baoLoi(new IllegalArgumentException("Số điện thoại phải có 10 số và bắt đầu bằng 0."));
                return;
            }
            if (!email.trim().isEmpty() && !email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                baoLoi(new IllegalArgumentException("Email không đúng định dạng."));
                return;
            }
            if (diaChi.trim().length() > 300 || email.trim().length() > 150 || ghiChu.trim().length() > 500) {
                baoLoi(new IllegalArgumentException("Địa chỉ tối đa 300, email 150 và ghi chú 500 ký tự."));
                return;
            }
            TaiKhoan taiKhoan = SessionNguoiDung.getTaiKhoanHienTai();
            dangLuu = true;
            datChoPhep(getContentPane(), false);
            Thread luong = new Thread(() -> {
                KhachHang duLieu = null;
                Exception loi = null;
                try {
                    if (taiKhoan != SessionNguoiDung.getTaiKhoanHienTai()) {
                        throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                    }
                    KhachHangDAO dao = taoDAO();
                    duLieu = cu == null ? dao.them(hoTen, soDienThoai, diaChi, email, ghiChu)
                            : dao.sua(cu, hoTen, soDienThoai, diaChi, email, ghiChu);
                } catch (SQLException | RuntimeException ex) {
                    loi = ex;
                }
                KhachHang daLuu = duLieu;
                Exception loiLuu = loi;
                SwingUtilities.invokeLater(() -> {
                    dangLuu = false;
                    datChoPhep(getContentPane(), true);
                    if (taiKhoan != SessionNguoiDung.getTaiKhoanHienTai()) {
                        dispose();
                        return;
                    }
                    if (loiLuu == null) {
                        ketQua = daLuu;
                        dispose();
                    } else {
                        baoLoi(loiLuu);
                    }
                });
            }, "luu-khach-dialog");
            luong.setDaemon(true);
            luong.start();
        });
        getRootPane().setDefaultButton(btnLuu);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(chu);
    }

    public KhachHang getKetQua() {
        return ketQua;
    }

    @Override
    public void dispose() {
        if (!dangLuu) {
            super.dispose();
        }
    }

    protected KhachHangDAO taoDAO() {
        return new KhachHangDAO();
    }

    private void baoLoi(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Không lưu được", JOptionPane.ERROR_MESSAGE);
        String noiDung = ex.getMessage();
        if (noiDung != null && (noiDung.contains("điện thoại") || noiDung.contains("10 số"))) {
            txtSoDienThoai.requestFocusInWindow();
        } else if (noiDung != null && (noiDung.contains("Email") || noiDung.contains("email"))) {
            txtEmail.requestFocusInWindow();
        } else {
            txtHoTen.requestFocusInWindow();
        }
    }

    private void datChoPhep(java.awt.Container khung, boolean choPhep) {
        for (Component o : khung.getComponents()) {
            o.setEnabled(choPhep);
            if (o instanceof java.awt.Container con) {
                datChoPhep(con, choPhep);
            }
        }
    }

    private void themDong(JPanel pnl, int dong, String nhan, Component oNhap) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 0, 6, 12);
        gc.gridx = 0;
        gc.gridy = dong;
        gc.anchor = GridBagConstraints.WEST;
        pnl.add(new JLabel("<html>" + nhan.replace("*", "<font color='#DC2626'>*</font>") + "</html>"), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        pnl.add(oNhap, gc);
    }
}
