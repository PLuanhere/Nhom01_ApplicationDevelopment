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
    private boolean dangLuu;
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
            if (dangLuu) {
                return;
            }
            String bienSo = txtBienSo.getText();
            String hangXe = txtHangXe.getText();
            String model = txtModel.getText();
            String namSX = txtNamSX.getText();
            String mauXe = txtMauXe.getText();
            String soKhung = txtSoKhung.getText();
            String soMay = txtSoMay.getText();
            int nam;
            try {
                nam = Integer.parseInt(namSX.trim());
            } catch (NumberFormatException ex) {
                baoLoi(new IllegalArgumentException("Năm sản xuất phải là số nguyên."));
                return;
            }
            if (!bienSo.replaceAll("\\s", "").toUpperCase(java.util.Locale.ROOT)
                    .matches("[0-9]{2}[A-Z][0-9A-Z]?-[0-9]{3}\\.[0-9]{2}|[0-9]{2}[A-Z]-[0-9]{4,5}")) {
                baoLoi(new IllegalArgumentException("Biển số không hợp lệ, ví dụ 51H-123.45 hoặc 51A-12345."));
                return;
            }
            if (hangXe.isBlank() || hangXe.trim().length() > 80 || model.isBlank() || model.trim().length() > 100) {
                baoLoi(new IllegalArgumentException("Cần hãng và dòng xe hợp lệ."));
                return;
            }
            if (khach == null || nam < 1950 || nam > java.time.Year.now().getValue() + 1) {
                baoLoi(new IllegalArgumentException("Năm sản xuất phải hợp lệ (từ 1950). Cần chọn chủ xe."));
                return;
            }
            if (mauXe.trim().length() > 50 || soKhung.trim().length() > 60 || soMay.trim().length() > 60) {
                baoLoi(new IllegalArgumentException("Màu tối đa 50, số khung/số máy tối đa 60 ký tự."));
                return;
            }
            TaiKhoan taiKhoan = SessionNguoiDung.getTaiKhoanHienTai();
            dangLuu = true;
            datChoPhep(getContentPane(), false);
            Thread luong = new Thread(() -> {
                Xe duLieu = null;
                Exception loi = null;
                try {
                    if (taiKhoan != SessionNguoiDung.getTaiKhoanHienTai()) {
                        throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                    }
                    XeDAO dao = taoDAO();
                    duLieu = cu == null ? dao.them(khach, bienSo, hangXe, model, nam, mauXe, soKhung, soMay)
                            : dao.sua(cu, bienSo, hangXe, model, nam, mauXe, soKhung, soMay);
                } catch (SQLException | RuntimeException ex) {
                    loi = ex;
                }
                Xe daLuu = duLieu;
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
            }, "luu-xe-dialog");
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

    public Xe getKetQua() {
        return ketQua;
    }

    @Override
    public void dispose() {
        if (!dangLuu) {
            super.dispose();
        }
    }

    protected XeDAO taoDAO() {
        return new XeDAO();
    }

    private void baoLoi(Exception ex) {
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
