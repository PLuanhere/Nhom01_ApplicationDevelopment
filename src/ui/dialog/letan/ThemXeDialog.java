package ui.dialog.letan;

import dao.XeDAO;
import entity.Xe;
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

/** Thêm xe cho khách đã chọn; chỉ đóng khi ghi SQL thành công. */
public class ThemXeDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final JTextField txtBienSo = ThemeFlatLaf.taoOThongTin("VD: 51A-123.45", 24);
    private final JTextField txtHangXe = ThemeFlatLaf.taoOThongTin("VD: Toyota", 24);
    private final JTextField txtModel = ThemeFlatLaf.taoOThongTin("VD: Vios", 24);
    private final JTextField txtNamSX = ThemeFlatLaf.taoOThongTin("VD: 2022", 24);
    private final JTextField txtMauXe = ThemeFlatLaf.taoOThongTin("VD: Trắng", 24);
    private final JTextField txtSoKhung = ThemeFlatLaf.taoOThongTin("VD: RL4BT9F33M0123456", 24);
    private final JTextField txtSoMay = ThemeFlatLaf.taoOThongTin("VD: 1NZ1234567", 24);
    private Xe ketQua;
    private final KhachHang khach;

    public ThemXeDialog(Window chu, KhachHang khach) {
        this(chu, khach, null);
    }

    public ThemXeDialog(Window chu, KhachHang khach, Xe cu) {
        super(chu, cu == null ? "Thêm xe mới" : "Sửa hồ sơ xe", ModalityType.APPLICATION_MODAL);
        this.khach = khach;
        if (cu != null) {
            txtBienSo.setText(cu.getBienSo());
            txtHangXe.setText(cu.getHangXe());
            txtModel.setText(cu.getModel());
            txtNamSX.setText(String.valueOf(cu.getNamSX()));
            txtMauXe.setText(cu.getMauXe());
            txtSoKhung.setText(cu.getSoKhung());
            txtSoMay.setText(cu.getSoMay());
        }
        JPanel pnl = new JPanel(new GridBagLayout());
        pnl.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        themDong(pnl, 0, "Biển số *", txtBienSo);
        themDong(pnl, 1, "Hãng xe *", txtHangXe);
        themDong(pnl, 2, "Dòng xe *", txtModel);
        themDong(pnl, 3, "Năm sản xuất *", txtNamSX);
        themDong(pnl, 4, "Màu xe", txtMauXe);
        themDong(pnl, 5, "Số khung", txtSoKhung);
        themDong(pnl, 6, "Số máy", txtSoMay);
        JLabel lblBatBuoc = new JLabel("Các trường có dấu * là bắt buộc.");
        lblBatBuoc.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 7;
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
                int nam;
                try {
                    nam = Integer.parseInt(txtNamSX.getText().trim());
                }
                catch (NumberFormatException ex) {
                    txtNamSX.requestFocusInWindow();
                    throw new IllegalArgumentException("Năm sản xuất phải là số nguyên.");
                }
                XeDAO dao = new XeDAO();
                ketQua = cu == null ? dao.them(khach, txtBienSo.getText(), txtHangXe.getText(), txtModel.getText(), nam,
                        txtMauXe.getText(), txtSoKhung.getText(), txtSoMay.getText())
                        : dao.sua(cu, txtBienSo.getText(), txtHangXe.getText(), txtModel.getText(), nam,
                        txtMauXe.getText(), txtSoKhung.getText(), txtSoMay.getText());
                dispose();
            } catch (SQLException | RuntimeException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Không lưu được", JOptionPane.ERROR_MESSAGE);
                String noiDung = ex.getMessage();
                if (noiDung != null && noiDung.contains("Năm")) {
                    txtNamSX.requestFocusInWindow();
                } else if (txtHangXe.getText().isBlank()) {
                    txtHangXe.requestFocusInWindow();
                } else if (txtModel.getText().isBlank()) {
                    txtModel.requestFocusInWindow();
                } else {
                    txtBienSo.requestFocusInWindow();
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

    public Xe getKetQua() {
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
