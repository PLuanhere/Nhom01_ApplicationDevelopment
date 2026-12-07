package ui.dialog.kiemtra;

import dao.BaoGiaDAO;
import dao.PhatSinhDAO;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.VatTuPhatSinh;
import entity.ChiTietBaoGia;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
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
import javax.swing.Scrollable;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.GiaoDienBaoGia;

/** Chốt một đề xuất theo giá đã lưu, không thay đổi báo giá gốc. */
public class PhatSinhDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final PhatSinhDAO dao;
    private final BaoGiaDAO baoGiaDAO;
    private HoSoPhatSinh daDoc;
    private final List<VatTuPhatSinh> vatTu = new ArrayList<>();
    private final DefaultTableModel mauVatTu = new DefaultTableModel(new String[] { "Vật tư", "ĐVT", "Số lượng", "Giá chưa VAT (đ)", "Tiền chưa VAT", "VAT hiện tại (%)" }, 0) {
        @Override public boolean isCellEditable(int row, int col) {
            return daDoc != null && "CHO_KHACH_DUYET".equals(daDoc.trangThai()) && (col == 2 || col == 3);
        }
        @Override public void setValueAt(Object value, int row, int col) {
            try {
                VatTuPhatSinh cu = vatTu.get(row);
                VatTuPhatSinh moi = new VatTuPhatSinh(cu.phuTung(), col == 2 ? Double.parseDouble(value.toString().trim().replace(',', '.')) : cu.soLuong(),
                        col == 3 ? utils.DinhDangUtil.docTien(value.toString()) : cu.donGia());
                vatTu.set(row, moi);
                if (col == 2) {
                    super.setValueAt(moi.soLuong(), row, col);
                }
                else {
                    super.setValueAt(moi.donGia(), row, col);
                }
                super.setValueAt(GiaoDienBaoGia.tien(moi.thanhTien()), row, 4);
                hienTongDangNhap();
            } catch (RuntimeException ex) {
                loi("Số lượng phải dương, tối đa 2 số lẻ cho lít; đơn giá phải là số nguyên không âm.");
            }
        }
    };
    private final JTable tblVatTu = new JTable(mauVatTu);
    private final JComboBox<DichVu> cmbDV = new JComboBox<>();
    private final JTextField txtCong = new JTextField("0");
    private final JTextField txtPhut = new JTextField("30");
    private final JTextArea txtPhanHoi = new JTextArea(3, 25);
    private final JTextArea lblGia = new JTextArea(2, 30);
    private final JLabel lblTongDangNhap = new JLabel();
    private final JTextArea lblXuLy = new JTextArea(2, 30);
    private final JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu giá phát sinh");
    private final JButton btnDongY = ThemeFlatLaf.taoNutChinh("Ghi nhận khách đồng ý");
    private final JButton btnTuChoi = ThemeFlatLaf.taoNutCanhBao("Khách từ chối");
    private final JButton btnXoaVatTu = ThemeFlatLaf.taoNutPhu("Xóa dòng vật tư");
    private final Runnable sauKhiLuu;
    private final java.awt.event.AWTEventListener khiBamNgoai = e -> {
        if (e instanceof java.awt.event.MouseEvent chuot && chuot.getID() == java.awt.event.MouseEvent.MOUSE_PRESSED
                && tblVatTu.isEditing() && chuot.getSource() instanceof java.awt.Component con
                && javax.swing.SwingUtilities.getWindowAncestor(con) == this
                && !javax.swing.SwingUtilities.isDescendingFrom(con, btnXoaVatTu)
                && !javax.swing.SwingUtilities.isDescendingFrom(con, tblVatTu.getEditorComponent())) {
            ketThucNhap();
        }
    };

    @Override public void addNotify() {
        super.addNotify();
        java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(khiBamNgoai, java.awt.AWTEvent.MOUSE_EVENT_MASK);
    }

    @Override public void removeNotify() {
        java.awt.Toolkit.getDefaultToolkit().removeAWTEventListener(khiBamNgoai);
        super.removeNotify();
    }

    public PhatSinhDialog(Window chu, HoSoPhatSinh ps, Runnable sauKhiLuu) throws SQLException {
        this(chu, ps, sauKhiLuu, new PhatSinhDAO(), new BaoGiaDAO());
    }

    public PhatSinhDialog(Window chu, HoSoPhatSinh ps, Runnable sauKhiLuu,
                          PhatSinhDAO dao, BaoGiaDAO baoGiaDAO) throws SQLException {
        super(chu, "Báo giá phát sinh · " + ps.maPhatSinh(), ModalityType.APPLICATION_MODAL);
        this.dao = java.util.Objects.requireNonNull(dao);
        this.baoGiaDAO = java.util.Objects.requireNonNull(baoGiaDAO);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.sauKhiLuu = sauKhiLuu;
        JPanel noiDung = new JPanel(new BorderLayout(8, 12));
        noiDung.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JTextArea moTa = new JTextArea(ps.phieu().getPhieuTiepNhan().getMaPhieu() + " · " + ps.maPhatSinh()
                + "\nHư hỏng: " + ps.moTa() + "\nĐề xuất: " + ps.deXuat()
                + (ps.phanHoi() == null ? "" : "\n" + ps.phanHoi()), 5, 50);
        moTa.setEditable(false);
        moTa.setLineWrap(true);
        moTa.setWrapStyleWord(true);
        noiDung.add(GiaoDienBaoGia.the("Nội dung đề xuất · chỉ đọc", GiaoDienBaoGia.cuon(moTa)), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridBagLayout());
        for (DichVu dv : baoGiaDAO.layDichVu()) {
            cmbDV.addItem(dv);
        }
        cmbDV.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int i, boolean chon, boolean focus) {
                return super.getListCellRendererComponent(list, value instanceof DichVu d ? d.getMaDichVu() + " · " + d.getTenDichVu() : "Chọn dịch vụ", i, chon, focus);
            }
        });
        lblXuLy.setEditable(false);
        lblXuLy.setOpaque(false);
        lblXuLy.setLineWrap(true);
        lblXuLy.setWrapStyleWord(true);
        themDong(form, lblXuLy);
        themDong(form, new JLabel("<html>Dịch vụ sửa chữa phát sinh <font color='#C62828'>*</font></html>"));
        themDong(form, cmbDV);
        JButton btnChon = ThemeFlatLaf.taoNutPhu("+ Thêm vật tư");
        btnXoaVatTu.setRequestFocusEnabled(false);
        themDong(form, GiaoDienBaoGia.hang(btnChon, btnXoaVatTu));
        tblVatTu.setRowHeight(30);
        tblVatTu.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblVatTu.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        for (int cot : new int[] { 2, 3 }) {
            tblVatTu.getColumnModel().getColumn(cot).setCellEditor(new javax.swing.DefaultCellEditor(new JTextField()) {
                @Override public boolean stopCellEditing() {
                    try {
                        VatTuPhatSinh cu = vatTu.get(tblVatTu.convertRowIndexToModel(tblVatTu.getEditingRow()));
                        String chu = getCellEditorValue().toString().trim().replace(',', '.');
                        new VatTuPhatSinh(cu.phuTung(), cot == 2 ? Double.parseDouble(chu) : cu.soLuong(), cot == 3 ? Long.parseLong(chu) : cu.donGia());
                        return super.stopCellEditing();
                    } catch (RuntimeException ex) {
                        loi("Số lượng phải dương, tối đa 2 số lẻ cho lít; đơn giá phải là số nguyên không âm.");
                        getComponent().requestFocusInWindow(); return false;
                    }
                }
            });
        }
        tblVatTu.setPreferredScrollableViewportSize(new java.awt.Dimension(700, 120));
        tblVatTu.getColumnModel().getColumn(0).setPreferredWidth(310);
        themDong(form, GiaoDienBaoGia.cuon(tblVatTu));
        themDong(form, new JLabel("Sửa số lượng / đơn giá chưa VAT. VAT danh mục chỉ để đối chiếu hiện tại, không lưu trên đề xuất."));
        JPanel so = new JPanel(new GridLayout(2, 2, 8, 4));
        so.add(new JLabel("<html>Tiền công chưa VAT (đ) <font color='#C62828'>*</font></html>"));
        so.add(new JLabel("<html>Thời gian thêm (phút) <font color='#C62828'>*</font></html>"));
        so.add(txtCong);
        so.add(txtPhut);
        themDong(form, so);
        JButton btnGiaDanhMuc = ThemeFlatLaf.taoNutPhu("Dùng giá danh mục");
        themDong(form, GiaoDienBaoGia.hang(btnGiaDanhMuc,
                new JLabel("<html>Lấy lại tiền công và thời gian từ dịch vụ đã chọn; có thể điều chỉnh.<br>Không chọn vật tư nếu chỉ tính công.</html>")));
        lblTongDangNhap.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        themDong(form, lblTongDangNhap);
        lblGia.setEditable(false);
        lblGia.setOpaque(false);
        lblGia.setLineWrap(true);
        lblGia.setWrapStyleWord(true);
        themDong(form, lblGia);
        themDong(form, new JLabel("Phản hồi khách: người xác nhận, kênh và nội dung (tối đa 400 ký tự)"));
        themDong(form, new JLabel("Chỉ bắt buộc khi ghi nhận đồng ý / từ chối; lưu giá nháp không cần phản hồi."));
        txtPhanHoi.setLineWrap(true);
        txtPhanHoi.setWrapStyleWord(true);
        themDong(form, GiaoDienBaoGia.cuon(txtPhanHoi));
        JPanel khungForm = new KhungCuonDoc();
        khungForm.add(form, BorderLayout.NORTH);
        noiDung.add(GiaoDienBaoGia.cuon(khungForm), BorderLayout.CENTER);
        JButton btnDong = ThemeFlatLaf.taoNutPhu("Đóng");
        btnDong.addActionListener(e -> dispose());
        noiDung.add(GiaoDienBaoGia.hang(btnLuu, btnDongY, btnTuChoi, btnDong), BorderLayout.SOUTH);
        add(noiDung);
        btnChon.addActionListener(e -> {
            DichVu dv = (DichVu) cmbDV.getSelectedItem();
            if (dv == null) {
                loi("Chọn dịch vụ trước."); return;
            }
            ChonPhuTungDialog win = new ChonPhuTungDialog(this, dv); win.setVisible(true);
            if (win.getKetQua() != null) {
                if (!ketThucNhap()) {
                    return;
                }
                try {
                var chon = win.getKetQua();
                int trung = -1;
                for (int i = 0; i < vatTu.size(); i++) {
                    if (vatTu.get(i).phuTung().equals(chon.getPhuTung())) {
                            trung = i; break;
                        }
                }
                if (trung >= 0) {
                    VatTuPhatSinh cu = vatTu.get(trung);
                    vatTu.set(trung, new VatTuPhatSinh(cu.phuTung(), entity.TinhTienVAT.congSoLuong(cu.soLuong(), chon.getSoLuong()), cu.donGia()));
                    if (cu.donGia() != chon.getDonGia()) {
                        JOptionPane.showMessageDialog(this, "Đã tăng số lượng, giữ đơn giá đang có trên dòng. Có thể sửa đơn giá trong bảng.");
                    }
                } else {
                    vatTu.add(new VatTuPhatSinh(chon.getPhuTung(), chon.getSoLuong(), chon.getDonGia()));
                }
                hienVT();
                } catch (RuntimeException ex) {
                    loi("Không thể thêm vật tư: " + ex.getMessage());
                }
            }
        });
        btnXoaVatTu.addActionListener(e -> {
            if (tblVatTu.isEditing()) {
                tblVatTu.getCellEditor().cancelCellEditing();
            }
            int dong = tblVatTu.getSelectedRow();
            if (dong < 0) {
                loi("Chọn dòng vật tư cần xóa."); return;
            }
            vatTu.remove(tblVatTu.convertRowIndexToModel(dong)); hienVT();
        });
        cmbDV.addActionListener(e -> apDungGiaDanhMuc());
        btnGiaDanhMuc.addActionListener(e -> {
            if (cmbDV.getSelectedItem() == null) {
                loi("Chọn dịch vụ trước khi lấy giá danh mục."); return;
            }
            apDungGiaDanhMuc();
        });
        DocumentListener capNhatTong = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) {
                hienTongDangNhap();
            }
            @Override public void removeUpdate(DocumentEvent e) {
                hienTongDangNhap();
            }
            @Override public void changedUpdate(DocumentEvent e) {
                hienTongDangNhap();
            }
        };
        txtCong.getDocument().addDocumentListener(capNhatTong);
        btnLuu.addActionListener(e -> luu());
        btnDongY.addActionListener(e -> chot(true));
        btnTuChoi.addActionListener(e -> chot(false));
        boolean cho = "CHO_KHACH_DUYET".equals(ps.trangThai());
        cmbDV.setEnabled(cho);
        btnChon.setEnabled(cho);
        btnXoaVatTu.setEnabled(cho);
        btnGiaDanhMuc.setEnabled(cho);
        for (JTextField txt : new JTextField[] { txtCong, txtPhut }) {
            txt.setEditable(cho);
        }
        txtPhanHoi.setEditable(cho);
        txtPhanHoi.setText(ps.phanHoi() == null ? "" : ps.phanHoi());
        nap(ps);
        khoa(false);
        getRootPane().setDefaultButton(btnLuu);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setMinimumSize(new java.awt.Dimension(920, 600));
        setSize(1050, 650);
        setLocationRelativeTo(chu);
    }

    private void apDungGiaDanhMuc() {
        for (int i = 0; i < cmbDV.getItemCount(); i++) {
            DichVu dv = cmbDV.getItemAt(i);
            if (dv.equals(cmbDV.getSelectedItem())) {
                txtCong.setText(String.valueOf(dv.getDonGia()));
                txtPhut.setText(String.valueOf(dv.getThoiGianDuKienPhut()));
                return;
            }
        }
    }

    private void themDong(JPanel form, java.awt.Component con) {
        GridBagConstraints viTri = new GridBagConstraints();
        viTri.gridx = 0;
        viTri.gridy = form.getComponentCount();
        viTri.weightx = 1;
        viTri.fill = GridBagConstraints.HORIZONTAL;
        viTri.insets = new Insets(3, 0, 3, 0);
        form.add(con, viTri);
    }

    private static class KhungCuonDoc extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        KhungCuonDoc() {
            super(new BorderLayout());
        }
        @Override public java.awt.Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle v, int o, int d) {
            return 16;
        }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle v, int o, int d) {
            return Math.max(16, v.height - 16);
        }
        @Override public boolean getScrollableTracksViewportWidth() {
            return true;
        }
        @Override public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private void nap(HoSoPhatSinh ps) throws SQLException {
        // Combo giữ đối tượng danh mục đã nạp lúc mở dialog; đồng bộ VAT vừa đọc lại sau khi lưu.
        for (int i = 0; ps.dichVu() != null && i < cmbDV.getItemCount(); i++) {
            DichVu dv = cmbDV.getItemAt(i);
            if (dv.equals(ps.dichVu())) {
                dv.setThueSuatVAT(ps.dichVu().getThueSuatVAT());
            }
        }
        daDoc = ps;
        vatTu.clear();
        vatTu.addAll(ps.danhSachVatTu());
        cmbDV.setSelectedItem(ps.dichVu());
        txtCong.setText(String.valueOf(ps.giaCong()));
        txtPhut.setText(String.valueOf(ps.soPhut() > 0 ? ps.soPhut() : 30));
        lblXuLy.setText(dao.thongTinXuLy(ps.maPhatSinh()));
        lblXuLy.setToolTipText(lblXuLy.getText());
        hienVT();
        lblGia.setText("Giá đã lưu chưa VAT: " + GiaoDienBaoGia.tien(ps.tongTien()) + " · " + ps.tenTrangThai()
                + ("DA_DONG_Y".equals(ps.trangThai()) && !ps.daLienKet() ? " · Bản cũ: giữ đơn giá gộp, không suy diễn giá công/vật tư."
                    : "CHO_KHACH_DUYET".equals(ps.trangThai()) ? " · Lưu giá trước khi xin khách chốt; lưu nháp chưa giữ vật tư."
                    : " · Quyết định đã chốt; nội dung chỉ đọc."));
    }

    private void hienVT() {
        mauVatTu.setRowCount(0);
        for (VatTuPhatSinh dong : vatTu) {
            mauVatTu.addRow(new Object[] { dong.phuTung().getTenPhuTung(), dong.phuTung().getDonViTinh(), dong.soLuong(), dong.donGia(),
                    GiaoDienBaoGia.tien(dong.thanhTien()), GiaoDienBaoGia.thueSuat(dong.phuTung().getThueSuatVAT()) });
        }
        hienTongDangNhap();
    }

    private void hienTongDangNhap() {
        try {
            long cong = Long.parseLong(txtCong.getText().trim());
            if (cong < 0) {
                throw new IllegalArgumentException();
            }
            if (daDoc == null || !"CHO_KHACH_DUYET".equals(daDoc.trangThai())) {
                lblTongDangNhap.setText("Đề xuất không lưu snapshot VAT; hóa đơn sẽ chốt VAT độc lập khi lập.");
                return;
            }
            DichVu dv = (DichVu) cmbDV.getSelectedItem();
            List<ChiTietBaoGia> dongGia = new ArrayList<>();
            dongGia.add(new ChiTietBaoGia(null, null, dv, null, dv.getTenDichVu(), dv.getDonViTinh(),
                    1, cong, true, dv.getThueSuatVAT()));
            for (VatTuPhatSinh dong : vatTu) {
                dongGia.add(new ChiTietBaoGia(null, null, dv, dong.phuTung(), dong.phuTung().getTenPhuTung(),
                        dong.phuTung().getDonViTinh(), dong.soLuong(), dong.donGia(), true, dong.phuTung().getThueSuatVAT()));
            }
            lblTongDangNhap.setText("<html>Dự tính theo VAT danh mục hiện tại (công " + GiaoDienBaoGia.thueSuat(dv.getThueSuatVAT())
                    + "):<br>" + GiaoDienBaoGia.tongTien(dongGia) + "</html>");
        } catch (RuntimeException ex) {
            lblTongDangNhap.setText("Tổng đang nhập: kiểm tra lại tiền công, số lượng và đơn giá.");
        }
    }

    private void luu() {
        khoa(true);
        try {
            if (!ketThucNhap() || !kiemTraTon()) {
                return;
            }
            dao.luuGia(daDoc, (DichVu) cmbDV.getSelectedItem(), List.copyOf(vatTu),
                    Long.parseLong(txtCong.getText().trim()), Integer.parseInt(txtPhut.getText().trim()));
            sauKhiLuu.run();
            dispose();
        } catch (NumberFormatException ex) {
            loi("Số lượng phải là số; tiền và thời gian phải là số nguyên hợp lệ.");
        }
        catch (SQLException | RuntimeException ex) {
            loi(ex.getMessage());
        }
        finally {
            khoa(false);
        }
    }

    private void chot(boolean dongY) {
        try {
            if (!ketThucNhap()) {
                return;
            }
            if (txtPhanHoi.getText().isBlank() || txtPhanHoi.getText().trim().length() > 400) {
                loi("Ghi người xác nhận, kênh và nội dung khách phản hồi (tối đa 400 ký tự) trước khi chốt.");
                txtPhanHoi.requestFocusInWindow();
                return;
            }
            if (dongY && (!java.util.Objects.equals(cmbDV.getSelectedItem(), daDoc.dichVu())
                    || !cungVatTuDaLuu()
                    || Long.parseLong(txtCong.getText().trim()) != daDoc.giaCong()
                    || Integer.parseInt(txtPhut.getText().trim()) != daDoc.soPhut())) {
                loi("Lưu giá đang nhập trước khi ghi nhận khách đồng ý.");
                return;
            }
            if (dongY && daDoc.tongTien() <= 0) {
                loi("Tổng giá phát sinh phải lớn hơn 0 đ. Hãy kiểm tra tiền công/đơn giá vật tư và lưu lại trước khi chốt.");
                return;
            }
            if (JOptionPane.showConfirmDialog(this, dongY ? "Khách đồng ý giá đã lưu chưa VAT: " + GiaoDienBaoGia.tien(daDoc.tongTien())
                    + ".\n" + lblTongDangNhap.getText().replace("<html>", "").replace("</html>", "").replace("<br>", "\n")
                    + "\nVAT hóa đơn được rà soát và chốt độc lập khi lập hóa đơn"
                    + ".\nHệ thống giữ vật tư và giao hạng mục theo kỹ năng, lịch rảnh; có thể khác thợ báo phát sinh.\nTiếp tục?"
                    : "Ghi nhận khách từ chối phát sinh?", "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            khoa(true);
            String ketQua = dao.quyetDinh(daDoc, dongY, txtPhanHoi.getText());
            sauKhiLuu.run();
            JOptionPane.showMessageDialog(this, ketQua, "Đã xử lý phát sinh", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (SQLException | RuntimeException ex) {
            loi(ex.getMessage());
        }
        finally {
            khoa(false);
        }
    }

    private void khoa(boolean khoa) {
        boolean cho = !khoa && "CHO_KHACH_DUYET".equals(daDoc.trangThai());
        btnLuu.setEnabled(cho);
        btnDongY.setEnabled(cho);
        btnTuChoi.setEnabled(cho);
    }

    private boolean ketThucNhap() {
        return !tblVatTu.isEditing() || tblVatTu.getCellEditor().stopCellEditing();
    }

    private boolean cungVatTuDaLuu() {
        if (vatTu.size() != daDoc.danhSachVatTu().size()) {
            return false;
        }
        for (VatTuPhatSinh dong : vatTu) {
            if (!daDoc.danhSachVatTu().contains(dong)) {
                return false;
            }
        }
        return true;
    }

    // Đối chiếu tồn ngay khi lưu nháp; DAO kiểm tra lại trong giao dịch để tránh tranh chấp kho.
    private boolean kiemTraTon() throws SQLException {
        List<ChiTietBaoGia> dongGia = new ArrayList<>();
        DichVu dv = (DichVu) cmbDV.getSelectedItem();
        for (VatTuPhatSinh dong : vatTu) {
            dongGia.add(new ChiTietBaoGia(null, null, dv, dong.phuTung(), dong.phuTung().getTenPhuTung(),
                    dong.phuTung().getDonViTinh(), dong.soLuong(), dong.donGia(), true, dong.phuTung().getThueSuatVAT()));
        }
        var ton = baoGiaDAO.layTonKhaDung(dongGia);
        for (int i = 0; i < vatTu.size(); i++) {
            VatTuPhatSinh dong = vatTu.get(i);
            double con = ton.getOrDefault(dong.phuTung().getMaPhuTung(), 0.0);
            if (!"lít".equals(dong.phuTung().getDonViTinh())) {
                con = Math.floor(con);
            }
            if (dong.soLuong() > con) {
                if (con > 0) {
                    vatTu.set(i, new VatTuPhatSinh(dong.phuTung(), con, dong.donGia()));
                }
                else {
                    vatTu.remove(i);
                }
                hienVT();
                loi(dong.phuTung().getTenPhuTung() + ": tồn khả dụng " + con
                        + (con > 0 ? ". Đã điều chỉnh số lượng; kiểm tra lại trước khi lưu."
                                : ". Đã bỏ dòng vì không còn tồn khả dụng; kiểm tra lại trước khi lưu."));
                if (con > 0) {
                    tblVatTu.setRowSelectionInterval(i, i);
                    tblVatTu.editCellAt(i, 2);
                    tblVatTu.getEditorComponent().requestFocusInWindow();
                }
                return false;
            }
        }
        return true;
    }
    private void loi(String noiDung) {
        JOptionPane.showMessageDialog(this, noiDung, "Báo giá phát sinh", JOptionPane.ERROR_MESSAGE);
    }
}
