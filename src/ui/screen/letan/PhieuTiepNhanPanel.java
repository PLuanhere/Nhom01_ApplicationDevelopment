package ui.screen.letan;

import dao.KhachHangDAO;
import dao.XeDAO;
import dao.PhieuTiepNhanDAO;
import entity.KhachHang;
import entity.Xe;
import entity.PhieuTiepNhan;
import ui.component.ThemeFlatLaf;
import ui.component.TheBoGocPanel;
import ui.dialog.letan.ThemKhachHangDialog;
import ui.dialog.letan.ThemXeDialog;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Phiếu mới chọn hồ sơ có sẵn; mọi thao tác tạo khách/xe nằm ở dialog riêng. */
public class PhieuTiepNhanPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JTextField txtTimKhach = ThemeFlatLaf.taoOTimKiem("Tên / mã khách / số điện thoại", 25);
    private final JComboBox<KhachHang> cmbKhach = new JComboBox<>();
    private final JComboBox<Xe> cmbXe = new JComboBox<>();
    private final JTextField txtKm = ThemeFlatLaf.taoOThongTin("Số km hiện tại", 15);
    private final JTextArea txaTinhTrang = new JTextArea(2, 30);
    private final JTextArea txaTaiSan = new JTextArea(2, 30);
    private final JTextArea txaYeuCau = new JTextArea(3, 30);
    private final JCheckBox chkXacNhan = new JCheckBox("Khách đã đối chiếu và xác nhận thông tin tiếp nhận");
    private final JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu phiếu và tự phân kiểm tra");
    private final JLabel lblKetQua = new JLabel("Chưa lưu phiếu.");
    private final JLabel lblHoSo = new JLabel("<html>Chọn khách và xe để đối chiếu hồ sơ.</html>");
    private final Runnable sauKhiLuu;
    private boolean dangTai;
    private boolean daLuu;

    public PhieuTiepNhanPanel(Runnable quayLai, Runnable sauKhiLuu) {
        this.sauKhiLuu = sauKhiLuu;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JPanel pnlDau = new JPanel(new BorderLayout()); pnlDau.setOpaque(false);
        JLabel lblTieuDe = new JLabel("Lập phiếu tiếp nhận xe");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        JButton btnQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại hồ sơ");
        btnQuayLai.addActionListener(e -> quayLai.run());
        pnlDau.add(lblTieuDe, BorderLayout.WEST); pnlDau.add(btnQuayLai, BorderLayout.EAST);
        add(pnlDau, BorderLayout.NORTH);
        TheBoGocPanel pnlForm = new TheBoGocPanel(new GridBagLayout(), 8,
                ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnlForm.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JButton btnTim = ThemeFlatLaf.taoNutPhu("Tra cứu");
        JButton btnThemKhach = ThemeFlatLaf.taoNutPhu("+ Thêm khách mới");
        JButton btnThemXe = ThemeFlatLaf.taoNutPhu("+ Thêm xe mới");
        themDong(pnlForm, 0, "1. Tra cứu khách", hang(txtTimKhach, btnTim));
        themDong(pnlForm, 1, "Khách hàng *", hang(cmbKhach, btnThemKhach));
        themDong(pnlForm, 2, "Xe của khách *", hang(cmbXe, btnThemXe));
        themDong(pnlForm, 3, "Số kilomet *", txtKm);
        themDong(pnlForm, 4, "Hiện trạng ban đầu *", cuon(txaTinhTrang));
        themDong(pnlForm, 5, "Tài sản gửi kèm", cuon(txaTaiSan));
        themDong(pnlForm, 6, "Yêu cầu khách hàng *", cuon(txaYeuCau));
        themDong(pnlForm, 7, "Đối chiếu với khách", chkXacNhan);
        themDong(pnlForm, 8, "Bước tiếp theo", new JLabel("Lưu phiếu → tự phân người kiểm tra hoặc xếp hàng chờ."));
        JScrollPane scrForm = new JScrollPane(pnlForm);
        scrForm.setBorder(null); scrForm.getVerticalScrollBar().setUnitIncrement(16);
        JPanel pnlNoiDung = new JPanel(new BorderLayout(16, 0)); pnlNoiDung.setOpaque(false);
        pnlNoiDung.add(scrForm, BorderLayout.CENTER);
        JPanel pnlBenPhai = new JPanel(new GridLayout(2, 1, 0, 12)); pnlBenPhai.setOpaque(false);
        pnlBenPhai.setPreferredSize(new Dimension(270, 0));
        pnlBenPhai.add(theThongTin("Hồ sơ từ cơ sở dữ liệu", lblHoSo));
        pnlBenPhai.add(theThongTin("Bước tiếp theo", new JLabel("<html>1. Đối chiếu khách, xe và yêu cầu."
                + "<br><br>2. Khách xác nhận nội dung trước khi lưu.<br><br>3. Hệ thống tự phân nhân viên kiểm tra."
                + "<br><br>Nếu tất cả đều bận, phiếu được xếp hàng chờ; giờ dự kiến chỉ là ước lượng.</html>")));
        pnlNoiDung.add(pnlBenPhai, BorderLayout.EAST);
        add(pnlNoiDung, BorderLayout.CENTER);
        JPanel pnlCuoi = new JPanel(new BorderLayout(12, 8)); pnlCuoi.setOpaque(false);
        JButton btnMoi = ThemeFlatLaf.taoNutPhu("Lập phiếu tiếp theo");
        btnMoi.addActionListener(e -> phieuMoi());
        pnlCuoi.add(lblKetQua, BorderLayout.NORTH); pnlCuoi.add(btnMoi, BorderLayout.WEST);
        pnlCuoi.add(btnLuu, BorderLayout.EAST); add(pnlCuoi, BorderLayout.SOUTH);
        btnLuu.setEnabled(false);
        chkXacNhan.addActionListener(e -> btnLuu.setEnabled(chkXacNhan.isSelected() && !daLuu));
        btnTim.addActionListener(e -> taiKhach()); txtTimKhach.addActionListener(e -> taiKhach());
        cmbKhach.addActionListener(e -> { if (!dangTai) { taiXe(); huyXacNhan(); } });
        cmbXe.addActionListener(e -> { capNhatHoSo(); huyXacNhan(); });
        btnThemKhach.addActionListener(e -> themKhach()); btnThemXe.addActionListener(e -> themXe());
        btnLuu.addActionListener(e -> luu());
        DocumentListener khiSua = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { huyXacNhan(); }
            @Override public void removeUpdate(DocumentEvent e) { huyXacNhan(); }
            @Override public void changedUpdate(DocumentEvent e) { huyXacNhan(); }
        };
        txtKm.getDocument().addDocumentListener(khiSua);
        txaTinhTrang.getDocument().addDocumentListener(khiSua);
        txaTaiSan.getDocument().addDocumentListener(khiSua);
        txaYeuCau.getDocument().addDocumentListener(khiSua);
    }

    private void huyXacNhan() {
        chkXacNhan.setSelected(false);
        btnLuu.setEnabled(false);
    }

    private JPanel theThongTin(String tieuDe, JLabel noiDung) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 12), 8,
                ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel lblTieuDe = new JLabel(tieuDe); lblTieuDe.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        pnl.add(lblTieuDe, BorderLayout.NORTH); noiDung.setVerticalAlignment(JLabel.TOP);
        pnl.add(noiDung, BorderLayout.CENTER); return pnl;
    }

    private void capNhatHoSo() {
        Xe xe = (Xe) cmbXe.getSelectedItem();
        if (xe == null) { lblHoSo.setText("<html>Chọn khách và xe để đối chiếu hồ sơ.</html>"); return; }
        lblHoSo.setText("<html>Chủ xe: " + anToan(xe.getKhachHang().getHoTen()) + "<br><br>SĐT: "
                + anToan(xe.getKhachHang().getSoDienThoai()) + "<br><br>Biển số: " + anToan(xe.getBienSo())
                + "<br><br>Hãng / dòng: " + anToan(xe.ghepTenXe()) + "<br><br>Năm: " + xe.getNamSX() + "</html>");
    }

    private String anToan(String chu) {
        return chu.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private JPanel hang(javax.swing.JComponent trai, javax.swing.JComponent phai) {
        JPanel pnl = new JPanel(new BorderLayout(8, 0)); pnl.setOpaque(false);
        pnl.add(trai, BorderLayout.CENTER); pnl.add(phai, BorderLayout.EAST); return pnl;
    }

    private JScrollPane cuon(JTextArea txa) {
        txa.setLineWrap(true); txa.setWrapStyleWord(true);
        JScrollPane scr = new JScrollPane(txa); scr.getVerticalScrollBar().setUnitIncrement(16); return scr;
    }

    private void themDong(JPanel pnl, int dong, String nhan, java.awt.Component oNhap) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0; gc.gridy = dong; gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new Insets(8, 0, 8, 18); pnl.add(new JLabel(nhan), gc);
        gc.gridx = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; pnl.add(oNhap, gc);
    }

    private void taiKhach() {
        try {
            java.util.List<KhachHang> ds = new KhachHangDAO().timKiem(txtTimKhach.getText());
            dangTai = true; cmbKhach.removeAllItems();
            for (KhachHang khach : ds) { cmbKhach.addItem(khach); }
            dangTai = false; taiXe();
            if (ds.isEmpty()) { lblKetQua.setText("Không có khách phù hợp. Có thể thêm hồ sơ khách mới."); }
        } catch (SQLException | RuntimeException ex) { baoLoi(ex); }
        finally { dangTai = false; }
    }

    private void taiXe() {
        cmbXe.removeAllItems();
        try {
            for (Xe xe : new XeDAO().timKiem((KhachHang) cmbKhach.getSelectedItem(), "")) { cmbXe.addItem(xe); }
        } catch (SQLException | RuntimeException ex) { baoLoi(ex); }
    }

    private void themKhach() {
        ThemKhachHangDialog win = new ThemKhachHangDialog(SwingUtilities.getWindowAncestor(this));
        win.setVisible(true);
        if (win.getKetQua() != null) {
            dangTai = true; cmbKhach.addItem(win.getKetQua()); cmbKhach.setSelectedItem(win.getKetQua());
            dangTai = false; taiXe();
        }
    }

    private void themXe() {
        KhachHang khach = (KhachHang) cmbKhach.getSelectedItem();
        if (khach == null) { baoLoi(new IllegalArgumentException("Hãy chọn khách hàng trước.")); return; }
        ThemXeDialog win = new ThemXeDialog(SwingUtilities.getWindowAncestor(this), khach);
        win.setVisible(true);
        if (win.getKetQua() != null) { cmbXe.addItem(win.getKetQua()); cmbXe.setSelectedItem(win.getKetQua()); }
    }

    private void luu() {
        if (daLuu) { return; }
        btnLuu.setEnabled(false);
        try {
            long km;
            try { km = Long.parseLong(txtKm.getText().trim()); }
            catch (NumberFormatException ex) {
                txtKm.requestFocusInWindow(); throw new IllegalArgumentException("Số km phải là số nguyên không âm.");
            }
            PhieuTiepNhan phieu = new PhieuTiepNhanDAO().luu((Xe) cmbXe.getSelectedItem(), km,
                    txaTinhTrang.getText(), txaTaiSan.getText(), txaYeuCau.getText(), chkXacNhan.isSelected());
            daLuu = true;
            boolean cho = "HANG_CHO".equals(phieu.getTrangThaiPhanCong());
            lblKetQua.setForeground(cho ? ThemeFlatLaf.MAU_CAM_CHU : ThemeFlatLaf.MAU_CHINH);
            lblKetQua.setText("<html><b>" + phieu.getMaPhieu() + " · " + anToan(phieu.getXe().getBienSo())
                    + " · " + anToan(phieu.getKhachHang().getHoTen())
                    + (cho ? " · Đang xếp hàng chờ kiểm tra</b><br>Dự kiến: "
                    + phieu.getGioHen().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    + ". Báo giờ ước lượng cho khách; hệ thống tự giao phiếu khi có người rảnh."
                    : " · Đã giao: " + anToan(phieu.getNhanVienKiemTra().getHoTen())
                    + "</b><br>Nhân viên kiểm tra đã nhận thông báo mới.") + "</html>");
            sauKhiLuu.run();
        } catch (SQLException | RuntimeException ex) { baoLoi(ex); }
        finally { btnLuu.setEnabled(!daLuu && chkXacNhan.isSelected()); }
    }

    private void phieuMoi() {
        if (!daLuu && (!txtKm.getText().isBlank() || !txaYeuCau.getText().isBlank())
                && JOptionPane.showConfirmDialog(this, "Bỏ nội dung đang nhập để lập phiếu mới?", "Phiếu mới",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) { return; }
        daLuu = false; txtKm.setText(""); txaTinhTrang.setText(""); txaTaiSan.setText(""); txaYeuCau.setText("");
        chkXacNhan.setSelected(false); btnLuu.setEnabled(false); lblKetQua.setText("Chưa lưu phiếu.");
        lblKetQua.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
    }

    private void baoLoi(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Tiếp nhận xe", JOptionPane.ERROR_MESSAGE);
    }
}
