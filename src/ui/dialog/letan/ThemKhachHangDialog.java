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
            btnLuu.setEnabled(false);
            try {
                KhachHangDAO dao = new KhachHangDAO();
                ketQua = cu == null ? dao.them(txtHoTen.getText(), txtSoDienThoai.getText(), txtDiaChi.getText(),
                        txtEmail.getText(), txtGhiChu.getText()) : dao.sua(cu, txtHoTen.getText(),
                        txtSoDienThoai.getText(), txtDiaChi.getText(), txtEmail.getText(), txtGhiChu.getText());
                dispose();
            } catch (SQLException | RuntimeException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Không lưu được", JOptionPane.ERROR_MESSAGE);
                String noiDung = ex.getMessage();
                if (noiDung != null && (noiDung.contains("điện thoại") || noiDung.contains("10 số"))) {
                    txtSoDienThoai.requestFocusInWindow();
                } else if (noiDung != null && noiDung.contains("Email")) {
                    txtEmail.requestFocusInWindow();
                } else {
                    txtHoTen.requestFocusInWindow();
                }
            } finally {
                btnLuu.setEnabled(true);
            }
        });
        getRootPane().setDefaultButton(btnLuu);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(chu);
    }

    public KhachHang getKetQua() {
        return ketQua;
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
