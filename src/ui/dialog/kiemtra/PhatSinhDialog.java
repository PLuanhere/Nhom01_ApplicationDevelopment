package ui.dialog.kiemtra;

import dao.BaoGiaDAO;
import dao.PhatSinhDAO;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.PhuTung;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.GiaoDienBaoGia;

/** Chốt một đề xuất theo giá đã lưu, không thay đổi báo giá gốc. */
public class PhatSinhDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final PhatSinhDAO dao = new PhatSinhDAO();
    private HoSoPhatSinh daDoc;
    private PhuTung vatTu;
    private final JComboBox<DichVu> cmbDV = new JComboBox<>();
    private final JTextField txtSL = new JTextField("1");
    private final JTextField txtCong = new JTextField("0");
    private final JTextField txtGiaVT = new JTextField("0");
    private final JTextField txtPhut = new JTextField("30");
    private final JTextArea txtPhanHoi = new JTextArea(3, 25);
    private final JLabel lblVT = new JLabel();
    private final JLabel lblGia = new JLabel();
    private final JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu giá phát sinh");
    private final JButton btnDongY = ThemeFlatLaf.taoNutChinh("Khách đồng ý · phân thợ");
    private final JButton btnTuChoi = ThemeFlatLaf.taoNutCanhBao("Khách từ chối");
    private final Runnable sauKhiLuu;

    public PhatSinhDialog(Window chu, HoSoPhatSinh ps, Runnable sauKhiLuu) throws SQLException {
        super(chu, "Báo giá phát sinh · " + ps.maPhatSinh(), ModalityType.APPLICATION_MODAL);
        this.sauKhiLuu = sauKhiLuu;
        JPanel noiDung = new JPanel(new BorderLayout(8, 12));
        noiDung.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JTextArea moTa = new JTextArea(ps.phieu().getPhieuTiepNhan().getMaPhieu() + " · " + ps.maPhatSinh()
                + "\nHư hỏng: " + ps.moTa() + "\nĐề xuất: " + ps.deXuat()
                + (ps.phanHoi() == null ? "" : "\n" + ps.phanHoi()), 5, 50);
        moTa.setEditable(false); moTa.setLineWrap(true); moTa.setWrapStyleWord(true);
        noiDung.add(GiaoDienBaoGia.the("Nội dung đề xuất · chỉ đọc", GiaoDienBaoGia.cuon(moTa)), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        for (DichVu dv : new BaoGiaDAO().layDichVu()) { cmbDV.addItem(dv); }
        cmbDV.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int i, boolean chon, boolean focus) {
                return super.getListCellRendererComponent(list, value instanceof DichVu d ? d.getMaDichVu() + " · " + d.getTenDichVu() : "Chọn dịch vụ", i, chon, focus);
            }
        });
        form.add(new JLabel("<html>Dịch vụ cần làm <font color='#C62828'>*</font> (một đề xuất = một hạng mục)</html>")); form.add(cmbDV);
        JButton btnChon = ThemeFlatLaf.taoNutPhu("Chọn vật tư thay thế");
        JButton btnBo = ThemeFlatLaf.taoNutPhu("Không dùng vật tư");
        form.add(GiaoDienBaoGia.hang(btnChon, btnBo, lblVT));
        JPanel so = new JPanel(new GridLayout(2, 4, 8, 4));
        so.add(new JLabel("<html>Tiền công toàn hạng mục <font color='#C62828'>*</font></html>")); so.add(new JLabel("<html>SL vật tư <font color='#C62828'>*</font></html>"));
        so.add(new JLabel("<html>Đơn giá vật tư <font color='#C62828'>*</font></html>")); so.add(new JLabel("<html>Thời gian thêm (phút) <font color='#C62828'>*</font></html>"));
        so.add(txtCong); so.add(txtSL); so.add(txtGiaVT); so.add(txtPhut); form.add(so);
        form.add(lblGia);
        form.add(new JLabel("<html>Phản hồi khách: người xác nhận, kênh và nội dung <font color='#C62828'>*</font> (tối đa 400 ký tự)</html>"));
        txtPhanHoi.setLineWrap(true); txtPhanHoi.setWrapStyleWord(true); form.add(GiaoDienBaoGia.cuon(txtPhanHoi));
        noiDung.add(form, BorderLayout.CENTER);
        JButton btnDong = ThemeFlatLaf.taoNutPhu("Đóng"); btnDong.addActionListener(e -> dispose());
        noiDung.add(GiaoDienBaoGia.hang(btnLuu, btnDongY, btnTuChoi, btnDong), BorderLayout.SOUTH); add(noiDung);
        btnChon.addActionListener(e -> {
            DichVu dv = (DichVu) cmbDV.getSelectedItem();
            if (dv == null) { loi("Chọn dịch vụ trước."); return; }
            ChonPhuTungDialog win = new ChonPhuTungDialog(this, dv); win.setVisible(true);
            if (win.getKetQua() != null) {
                vatTu = win.getKetQua().getPhuTung(); txtSL.setText(String.valueOf(win.getKetQua().getSoLuong()));
                txtGiaVT.setText(String.valueOf(win.getKetQua().getDonGia())); hienVT();
            }
        });
        btnBo.addActionListener(e -> { vatTu = null; txtSL.setText("1"); txtGiaVT.setText("0"); hienVT(); });
        btnLuu.addActionListener(e -> luu()); btnDongY.addActionListener(e -> chot(true)); btnTuChoi.addActionListener(e -> chot(false));
        boolean cho = "CHO_KHACH_DUYET".equals(ps.trangThai());
        cmbDV.setEnabled(cho); btnChon.setEnabled(cho); btnBo.setEnabled(cho);
        for (JTextField txt : new JTextField[] { txtSL, txtCong, txtGiaVT, txtPhut }) { txt.setEditable(cho); }
        txtPhanHoi.setEditable(cho); nap(ps); khoa(false);
        getRootPane().setDefaultButton(btnLuu);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setMinimumSize(new java.awt.Dimension(920, 600)); setSize(1050, 650); setLocationRelativeTo(chu);
    }

    private void nap(HoSoPhatSinh ps) {
        daDoc = ps; vatTu = ps.vatTu(); cmbDV.setSelectedItem(ps.dichVu());
        txtSL.setText(String.valueOf(ps.soLuong())); txtCong.setText(String.valueOf(ps.giaCong()));
        txtGiaVT.setText(String.valueOf(ps.giaVatTu())); txtPhut.setText(String.valueOf(ps.soPhut() > 0 ? ps.soPhut() : 30));
        hienVT(); lblGia.setText("Giá đã lưu: " + GiaoDienBaoGia.tien(ps.tongTien()) + " · " + ps.trangThai()
                + ("DA_DONG_Y".equals(ps.trangThai()) && !ps.daLienKet() ? " · Bản cũ: giữ đơn giá gộp, không suy diễn giá công/vật tư."
                    : "CHO_KHACH_DUYET".equals(ps.trangThai()) ? " · Lưu giá trước khi xin khách chốt; lưu nháp chưa giữ vật tư."
                    : " · Quyết định đã chốt; nội dung chỉ đọc."));
    }

    private void hienVT() { lblVT.setText(vatTu == null ? "Không dùng vật tư" : vatTu.getTenPhuTung() + " · " + vatTu.getDonViTinh()); }

    private void luu() {
        khoa(true);
        try {
            dao.luuGia(daDoc, (DichVu) cmbDV.getSelectedItem(), vatTu, Double.parseDouble(txtSL.getText().trim().replace(',', '.')),
                    Long.parseLong(txtCong.getText().trim()), Long.parseLong(txtGiaVT.getText().trim()), Integer.parseInt(txtPhut.getText().trim()));
            nap(dao.lay(daDoc.maPhatSinh())); sauKhiLuu.run();
        } catch (NumberFormatException ex) { loi("Số lượng phải là số; tiền và thời gian phải là số nguyên hợp lệ."); }
        catch (SQLException | RuntimeException ex) { loi(ex.getMessage()); }
        finally { khoa(false); }
    }

    private void chot(boolean dongY) {
        try {
            if (dongY && (!java.util.Objects.equals(cmbDV.getSelectedItem(), daDoc.dichVu())
                    || !java.util.Objects.equals(vatTu, daDoc.vatTu())
                    || Double.parseDouble(txtSL.getText().trim().replace(',', '.')) != daDoc.soLuong()
                    || Long.parseLong(txtCong.getText().trim()) != daDoc.giaCong()
                    || Long.parseLong(txtGiaVT.getText().trim()) != daDoc.giaVatTu()
                    || Integer.parseInt(txtPhut.getText().trim()) != daDoc.soPhut())) {
                loi("Lưu giá đang nhập trước khi ghi nhận khách đồng ý."); return;
            }
            if (JOptionPane.showConfirmDialog(this, dongY ? "Khách đồng ý giá đã lưu: " + GiaoDienBaoGia.tien(daDoc.tongTien())
                    + ". Giữ vật tư và phân thợ ngay?" : "Ghi nhận khách từ chối phát sinh?", "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) { return; }
            khoa(true); dao.quyetDinh(daDoc, dongY, txtPhanHoi.getText()); sauKhiLuu.run(); dispose();
        } catch (SQLException | RuntimeException ex) { loi(ex.getMessage()); }
        finally { khoa(false); }
    }

    private void khoa(boolean khoa) {
        boolean cho = !khoa && "CHO_KHACH_DUYET".equals(daDoc.trangThai());
        btnLuu.setEnabled(cho); btnDongY.setEnabled(cho); btnTuChoi.setEnabled(cho);
    }
    private void loi(String noiDung) { JOptionPane.showMessageDialog(this, noiDung, "Báo giá phát sinh", JOptionPane.ERROR_MESSAGE); }
}
