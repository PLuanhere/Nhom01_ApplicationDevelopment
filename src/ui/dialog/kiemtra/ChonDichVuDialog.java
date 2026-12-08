package ui.dialog.kiemtra;

import entity.DichVu;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.GiaoDienBaoGia;

/** Thêm nhiều dịch vụ hoặc đổi một dịch vụ; chỉ đọc danh mục, không truy cập DB. */
public class ChonDichVuDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final List<DichVu> danhMuc = new ArrayList<>();
    private final List<DichVu> danhSachLoc = new ArrayList<>();
    private final List<DichVu> dichVuTrang = new ArrayList<>();
    private final Set<String> maDaThem;
    private final Set<String> maDaChon = new LinkedHashSet<>();
    private final boolean thayThe;
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Tìm theo mã / tên dịch vụ", 26);
    private final JComboBox<String> cmbNhom = new JComboBox<>();
    private final DefaultTableModel mauBang = new DefaultTableModel(new String[] {
        "Mã dịch vụ", "Tên dịch vụ", "Nhóm", "Đơn vị", "Đơn giá chưa VAT", "VAT", "Thời gian", "Trạng thái"
    }, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int dong, int cot) {
            return !thayThe && cot == 8 && dong >= 0 && dong < dichVuTrang.size()
                    && (coTheChon(dichVuTrang.get(dong))
                    || maDaChon.contains(dichVuTrang.get(dong).getMaDichVu()));
        }

        @Override
        public Class<?> getColumnClass(int cot) {
            return cot == 8 ? Boolean.class : Object.class;
        }

        @Override
        public void setValueAt(Object giaTri, int dong, int cot) {
            if (!isCellEditable(dong, cot)) return;
            String ma = dichVuTrang.get(dong).getMaDichVu();
            if (Boolean.TRUE.equals(giaTri)) {
                if (!coTheChon(dichVuTrang.get(dong))) return;
                maDaChon.add(ma);
            } else {
                maDaChon.remove(ma);
            }
            super.setValueAt(Boolean.TRUE.equals(giaTri), dong, cot);
            capNhatLuaChon();
        }
    };
    private final JTable tblDichVu = new JTable(mauBang) {
        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Component prepareRenderer(TableCellRenderer renderer, int dong, int cot) {
            java.awt.Component o = super.prepareRenderer(renderer, dong, cot);
            o.setEnabled(convertColumnIndexToModel(cot) != 8
                    || mauBang.isCellEditable(convertRowIndexToModel(dong), 8));
            return o;
        }
    };
    private final JButton btnChon;
    private final JButton btnBoChon = ThemeFlatLaf.taoNutPhu("Bỏ chọn tất cả");
    private final JLabel lblDaChon = new JLabel();
    private final JLabel lblKetQua = new JLabel();
    private final PhanTrangPanel pnlTrang = new PhanTrangPanel(true, "dịch vụ", true);
    private int trang = 1;
    private DichVu ketQua;
    private List<DichVu> danhSachKetQua;

    public ChonDichVuDialog(Window owner, List<DichVu> catalog, Set<String> addedCodes, boolean replacement) {
        super(owner, replacement ? "Đổi dịch vụ" : "Chọn dịch vụ", ModalityType.APPLICATION_MODAL);
        thayThe = replacement;
        maDaThem = addedCodes == null ? new HashSet<>() : new HashSet<>(addedCodes);
        // Sao chép cấu trúc danh sách; chỉ đọc entity và giữ nguyên thứ tự danh mục.
        Set<String> maDanhMuc = new HashSet<>();
        if (catalog != null) {
            for (DichVu dichVu : catalog) {
                if (dichVu != null && dichVu.isHoatDong() && dichVu.getMaDichVu() != null
                        && !dichVu.getMaDichVu().isBlank()
                        && (thayThe || !maDaThem.contains(dichVu.getMaDichVu()))
                        && maDanhMuc.add(dichVu.getMaDichVu())) {
                    danhMuc.add(dichVu);
                }
            }
        }
        btnChon = ThemeFlatLaf.taoNutChinh(replacement ? "Đổi dịch vụ" : "Thêm 0 dịch vụ");
        if (!replacement) mauBang.addColumn("Chọn");
        btnChon.setEnabled(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);

        JPanel pnlGoc = new JPanel(new BorderLayout(0, 12));
        pnlGoc.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlGoc.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel pnlBoLoc = new JPanel(new BorderLayout(12, 0));
        pnlBoLoc.setOpaque(false);
        pnlBoLoc.add(txtTim, BorderLayout.CENTER);
        cmbNhom.addItem("Tất cả nhóm");
        Set<String> cacNhom = new LinkedHashSet<>();
        for (DichVu dichVu : danhMuc) {
            String nhom = dichVu.getNhomDichVu();
            if (nhom != null && !nhom.isBlank()) {
                cacNhom.add(nhom);
            }
        }
        for (String nhom : cacNhom) {
            cmbNhom.addItem(nhom);
        }
        cmbNhom.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        cmbNhom.setPreferredSize(new Dimension(220, txtTim.getPreferredSize().height));
        txtTim.getAccessibleContext().setAccessibleName("Tìm theo mã hoặc tên dịch vụ");
        cmbNhom.getAccessibleContext().setAccessibleName("Nhóm dịch vụ");
        pnlBoLoc.add(cmbNhom, BorderLayout.EAST);
        pnlGoc.add(pnlBoLoc, BorderLayout.NORTH);

        ThemeFlatLaf.chuanHoaBang(tblDichVu);
        tblDichVu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblDichVu.setFillsViewportHeight(true);
        int[] doRongCot = { 100, 220, 120, 65, 140, 60, 90, 105, 60 };
        for (int cot = 0; cot < mauBang.getColumnCount(); cot++) {
            tblDichVu.getColumnModel().getColumn(cot).setPreferredWidth(doRongCot[cot]);
        }
        if (!replacement) {
            tblDichVu.getColumnModel().getColumn(8).setMinWidth(54);
            tblDichVu.getColumnModel().getColumn(8).setMaxWidth(64);
        }
        tblDichVu.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer canPhai = new DefaultTableCellRenderer();
        canPhai.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int cot = 4; cot <= 6; cot++) {
            tblDichVu.getColumnModel().getColumn(cot).setCellRenderer(canPhai);
        }
        pnlGoc.add(GiaoDienBaoGia.the("Danh mục dịch vụ · Đơn giá chưa VAT",
                GiaoDienBaoGia.cuon(tblDichVu)), BorderLayout.CENTER);

        JPanel pnlDuoi = new JPanel(new BorderLayout(0, 10));
        pnlDuoi.setOpaque(false);
        lblKetQua.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblKetQua.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlDuoi.add(lblKetQua, BorderLayout.NORTH);
        pnlDuoi.add(pnlTrang, BorderLayout.CENTER);
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        JButton btnHuy = ThemeFlatLaf.taoNutPhu("Hủy");
        btnHuy.addActionListener(e -> huy());
        btnChon.addActionListener(e -> chonDichVu());
        pnlNut.add(btnHuy);
        pnlNut.add(btnChon);
        JPanel pnlHanhDong = new JPanel(new BorderLayout(8, 0));
        pnlHanhDong.setOpaque(false);
        if (!replacement) {
            JPanel pnlLuaChon = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            pnlLuaChon.setOpaque(false);
            lblDaChon.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            btnBoChon.addActionListener(e -> {
                if (tblDichVu.isEditing()) tblDichVu.getCellEditor().cancelCellEditing();
                maDaChon.clear();
                hienTrang();
            });
            pnlLuaChon.add(lblDaChon);
            pnlLuaChon.add(btnBoChon);
            pnlHanhDong.add(pnlLuaChon, BorderLayout.WEST);
        }
        pnlHanhDong.add(pnlNut, BorderLayout.EAST);
        pnlDuoi.add(pnlHanhDong, BorderLayout.SOUTH);
        pnlGoc.add(pnlDuoi, BorderLayout.SOUTH);
        setContentPane(pnlGoc);

        txtTim.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                locDichVu();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                locDichVu();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                locDichVu();
            }
        });
        cmbNhom.addActionListener(e -> locDichVu());
        pnlTrang.datSuKienChuyenTrang(trangMoi -> {
            trang = trangMoi;
            hienTrang();
        });
        tblDichVu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                capNhatLuaChon();
            }
        });
        getRootPane().setDefaultButton(btnChon);
        txtTim.addActionListener(e -> btnChon.doClick());
        tblDichVu.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke("ENTER"), "chonDichVu");
        tblDichVu.getActionMap().put("chonDichVu", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                btnChon.doClick();
            }
        });
        getRootPane().registerKeyboardAction(e -> huy(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        locDichVu();
        setSize(1000, 650);
        setMinimumSize(new Dimension(900, 500));
        setLocationRelativeTo(owner);
    }

    public DichVu getKetQua() {
        return ketQua;
    }

    /** Null khi hủy/đóng; danh sách bất biến chỉ có sau khi xác nhận thêm. */
    public List<DichVu> getDanhSachKetQua() {
        return danhSachKetQua;
    }

    private void locDichVu() {
        String tuKhoa = chuanHoa(txtTim.getText());
        String nhom = cmbNhom.getSelectedIndex() <= 0 ? null : (String) cmbNhom.getSelectedItem();
        danhSachLoc.clear();
        for (DichVu dichVu : danhMuc) {
            if (dichVu.isHoatDong()
                    && (nhom == null || nhom.equals(dichVu.getNhomDichVu()))
                    && (chuanHoa(dichVu.getMaDichVu()).contains(tuKhoa)
                    || chuanHoa(dichVu.getTenDichVu()).contains(tuKhoa))) {
                danhSachLoc.add(dichVu);
            }
        }
        trang = 1;
        hienTrang();
    }

    private void hienTrang() {
        // Chỉ bỏ highlight/editor; các mã đã tích được giữ độc lập với bộ lọc và trang.
        if (tblDichVu.isEditing()) tblDichVu.getCellEditor().cancelCellEditing();
        tblDichVu.clearSelection();
        btnChon.setEnabled(false);
        int tong = danhSachLoc.size();
        int kichThuocTrang = PhanTrangPanel.SO_DONG_MOI_TRANG;
        int soTrang = Math.max(1, (int) Math.ceil((double) tong / kichThuocTrang));
        trang = Math.max(1, Math.min(trang, soTrang));
        int tu = (trang - 1) * kichThuocTrang;
        int den = Math.min(tu + kichThuocTrang, tong);
        dichVuTrang.clear();
        dichVuTrang.addAll(danhSachLoc.subList(tu, den));
        mauBang.setRowCount(0);
        for (DichVu dichVu : dichVuTrang) {
            String trangThai = maDaThem.contains(dichVu.getMaDichVu())
                    ? (thayThe ? "Đang chọn" : "Đã thêm") : "Có thể chọn";
            mauBang.addRow(new Object[] {
                dichVu.getMaDichVu(), dichVu.getTenDichVu(), dichVu.getNhomDichVu(), dichVu.getDonViTinh(),
                GiaoDienBaoGia.tien(dichVu.getDonGia()), GiaoDienBaoGia.thueSuat(dichVu.getThueSuatVAT()),
                dichVu.getThoiGianDuKienPhut() + " phút", trangThai,
                maDaChon.contains(dichVu.getMaDichVu())
            });
        }
        tblDichVu.clearSelection();
        capNhatLuaChon();
        pnlTrang.capNhatDuLieu(trang, tong);
        lblKetQua.setText(tong == 0
                ? (danhMuc.isEmpty() ? (thayThe ? "Không có dịch vụ đang hoạt động trong danh mục."
                        : "Không còn dịch vụ mới đang hoạt động để thêm.")
                        : "Không tìm thấy dịch vụ phù hợp (0 kết quả).")
                : "Hiển thị " + (tu + 1) + "–" + den + " / " + tong + " dịch vụ · "
                        + (thayThe ? "Chọn một dòng để đổi dịch vụ."
                                : "Tích cột Chọn để thêm. Dịch vụ đã có được ẩn khỏi danh sách."));
    }

    private void capNhatLuaChon() {
        if (thayThe) {
            btnChon.setEnabled(coTheChon(dichVuDangChon()));
        } else {
            lblDaChon.setText("Đã chọn: " + maDaChon.size());
            btnBoChon.setEnabled(!maDaChon.isEmpty());
            btnChon.setText("Thêm " + maDaChon.size() + " dịch vụ");
            btnChon.setEnabled(!maDaChon.isEmpty());
        }
    }

    private DichVu dichVuDangChon() {
        int dong = tblDichVu.getSelectedRow();
        if (dong < 0) {
            return null;
        }
        int dongMau = tblDichVu.convertRowIndexToModel(dong);
        return dongMau < dichVuTrang.size() ? dichVuTrang.get(dongMau) : null;
    }

    private boolean coTheChon(DichVu dichVu) {
        return dichVu != null && dichVu.isHoatDong() && dichVu.getMaDichVu() != null
                && !dichVu.getMaDichVu().isBlank() && !maDaThem.contains(dichVu.getMaDichVu());
    }

    private void chonDichVu() {
        if (ketQua != null || danhSachKetQua != null) return;
        if (tblDichVu.isEditing() && !tblDichVu.getCellEditor().stopCellEditing()) return;
        if (!thayThe) {
            List<DichVu> chon = new ArrayList<>();
            for (DichVu dichVu : danhMuc) {
                if (!maDaChon.contains(dichVu.getMaDichVu())) continue;
                if (!coTheChon(dichVu)) {
                    lblKetQua.setText("Dịch vụ đã chọn không còn khả dụng. Hãy bỏ chọn và chọn lại.");
                    return;
                }
                chon.add(dichVu);
            }
            if (chon.isEmpty() || chon.size() != maDaChon.size()) return;
            danhSachKetQua = List.copyOf(chon);
            btnChon.setEnabled(false);
            dispose();
            return;
        }
        DichVu dichVu = dichVuDangChon();
        if (ketQua != null || !coTheChon(dichVu)) {
            return;
        }
        ketQua = dichVu;
        btnChon.setEnabled(false);
        dispose();
    }

    private void huy() {
        ketQua = null;
        danhSachKetQua = null;
        dispose();
    }

    private static String chuanHoa(String chu) {
        return Normalizer.normalize(chu == null ? "" : chu, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D')
                .toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }
}