package ui.dialog.kiemtra;

import entity.ChiTietBaoGia;
import entity.TinhTienVAT;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.GiaoDienBaoGia;
import utils.DinhDangUtil;
import utils.HinhAnhUtil;

/** Bản nháp vật tư riêng của một dịch vụ; chỉ trả dữ liệu khi người dùng bấm Lưu. */
public class VatTuDichVuDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final ChiTietBaoGia dichVu;
    private final List<ChiTietBaoGia> banNhap = new ArrayList<>();
    private final boolean choSua;
    private final boolean choDuyet;
    private final boolean phatSinh;
    private final boolean dichVuDuocChon;
    private List<ChiTietBaoGia> ketQua;
    private boolean dangVe;
    private final JLabel lblTong = new JLabel();
    private final JLabel lblHuongDan = new JLabel();
    private final JButton btnThem = ThemeFlatLaf.taoNutPhu("+ Thêm vật tư");
    private final JButton btnBo = ThemeFlatLaf.taoNutCanhBao("Bỏ vật tư đã chọn");
    private final JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu vật tư");
    private final DefaultTableModel mauVatTu = new DefaultTableModel(
            new String[] {"Duyệt", "Vật tư / phụ tùng", "SL", "ĐVT", "Giá chưa VAT", "VAT (%)", "Tổng gồm VAT"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override public Class<?> getColumnClass(int col) { return col == 0 ? Boolean.class : Object.class; }
        @Override public boolean isCellEditable(int row, int col) {
            return choSua && (col == 2 || phatSinh && col == 4)
                    || choDuyet && dichVuDuocChon && col == 0;
        }
    };
    private final JTable tblVatTu = new JTable(mauVatTu);

    public VatTuDichVuDialog(Window chu, ChiTietBaoGia dichVu, List<ChiTietBaoGia> vatTu,
            boolean choSua, boolean choDuyet, boolean phatSinh, boolean dichVuDuocChon, Set<String> maDuocChon) {
        super(chu, dichVu == null ? "Vật tư chưa liên kết · bản cũ"
                : "Chi tiết vật tư · " + dichVu.getTenHangMuc(), ModalityType.APPLICATION_MODAL);
        this.dichVu = dichVu;
        this.choSua = choSua && dichVu != null;
        this.choDuyet = choDuyet && dichVu != null;
        this.phatSinh = phatSinh;
        this.dichVuDuocChon = dichVuDuocChon;
        for (ChiTietBaoGia d : vatTu) {
            banNhap.add(saoChep(d, d.getSoLuong(), d.getDonGia(), choDuyet
                    ? maDuocChon.contains(d.getMaChiTiet()) : d.isDaChon()));
        }
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel pnlNoiDung = new JPanel(new BorderLayout(0, 12));
        pnlNoiDung.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlNoiDung.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JPanel pnlDau = new JPanel(new GridLayout(0, 1, 0, 6));
        pnlDau.setOpaque(false);
        JLabel lblDichVu = new JLabel(dichVu == null ? "Vật tư thiếu dòng dịch vụ · không tự động gán lại"
                : dichVu.getDichVu().getMaDichVu() + " · " + dichVu.getTenHangMuc());
        lblDichVu.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        pnlDau.add(lblDichVu);
        lblHuongDan.setText(this.choSua ? "Thêm vật tư, chỉnh số lượng trong bảng. Lưu để áp dụng vào báo giá nháp; Hủy để bỏ thay đổi."
                : this.choDuyet ? "Kiểm tra danh sách vật tư đi kèm dịch vụ trước khi chốt báo giá."
                : "Chỉ xem · không thay đổi vật tư của chứng từ đã lưu.");
        pnlDau.add(lblHuongDan);
        if (phatSinh) pnlDau.add(new JLabel(this.choSua ? "VAT là dự tính theo danh mục; giá phát sinh lưu chưa VAT."
                : "Phát sinh không lưu snapshot VAT; không suy diễn tiền thuế lịch sử."));
        pnlDau.add(GiaoDienBaoGia.hang(btnThem, btnBo));
        btnThem.setVisible(this.choSua);
        btnBo.setVisible(this.choSua);
        pnlNoiDung.add(pnlDau, BorderLayout.NORTH);

        ThemeFlatLaf.chuanHoaBang(tblVatTu);
        tblVatTu.setRowHeight(62);
        tblVatTu.setFillsViewportHeight(true);
        tblVatTu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblVatTu.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        int[] rong = {54, 340, 78, 58, 134, 76, 148};
        for (int i = 0; i < rong.length; i++) tblVatTu.getColumnModel().getColumn(i).setPreferredWidth(rong[i]);
        tblVatTu.getColumnModel().getColumn(0).setMaxWidth(60);
        tblVatTu.getColumnModel().getColumn(1).setCellRenderer(new TenVatTuRenderer());
        DefaultTableCellRenderer canPhai = new DefaultTableCellRenderer();
        canPhai.setHorizontalAlignment(JLabel.RIGHT);
        for (int i : new int[] {2, 4, 5, 6}) tblVatTu.getColumnModel().getColumn(i).setCellRenderer(canPhai);
        tblVatTu.getColumnModel().getColumn(2).setCellEditor(new SuaGiaTri(false));
        tblVatTu.getColumnModel().getColumn(4).setCellEditor(new SuaGiaTri(true));
        // Chỉ bỏ cột khỏi giao diện, không đổi chỉ số model của các editor số lượng/giá.
        tblVatTu.removeColumn(tblVatTu.getColumnModel().getColumn(0));
        pnlNoiDung.add(GiaoDienBaoGia.the("Danh sách vật tư của dịch vụ", GiaoDienBaoGia.cuon(tblVatTu)), BorderLayout.CENTER);
        JPanel pnlCuoi = new JPanel(new BorderLayout(0, 10));
        pnlCuoi.setOpaque(false);
        pnlCuoi.add(lblTong, BorderLayout.CENTER);
        JButton btnHuy = ThemeFlatLaf.taoNutPhu(this.choSua || this.choDuyet ? "Hủy" : "Đóng");
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnHuy);
        pnlNut.add(btnLuu);
        btnLuu.setText(this.choDuyet ? "Lưu lựa chọn" : "Lưu vật tư");
        btnLuu.setVisible(this.choSua || this.choDuyet && dichVuDuocChon);
        pnlCuoi.add(pnlNut, BorderLayout.SOUTH);
        pnlNoiDung.add(pnlCuoi, BorderLayout.SOUTH);
        setContentPane(pnlNoiDung);

        btnHuy.addActionListener(e -> dispose());
        btnThem.addActionListener(e -> themVatTu());
        btnBo.addActionListener(e -> {
            if (!ketThucNhap()) return;
            int i = viTriChon();
            if (i < 0) return;
            if (JOptionPane.showConfirmDialog(this, "Bỏ vật tư " + banNhap.get(i).getTenHangMuc() + " khỏi dịch vụ?",
                    "Bỏ vật tư", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            banNhap.remove(i);
            veBang();
        });
        btnLuu.addActionListener(e -> luu());
        tblVatTu.getSelectionModel().addListSelectionListener(e -> btnBo.setEnabled(this.choSua && viTriChon() >= 0));
        mauVatTu.addTableModelListener(e -> {
            if (dangVe || e.getFirstRow() < 0 || e.getColumn() < 0) return;
            int row = e.getFirstRow();
            int i = row;
            if (i >= banNhap.size()) return;
            ChiTietBaoGia cu = banNhap.get(i);
            int col = e.getColumn();
            if (col == 0) banNhap.set(i, saoChep(cu, cu.getSoLuong(), cu.getDonGia(), Boolean.TRUE.equals(mauVatTu.getValueAt(row, 0))));
            else if (col == 2 || col == 4) {
                double sl = col == 2 ? Double.parseDouble(mauVatTu.getValueAt(row, 2).toString().replace(',', '.')) : cu.getSoLuong();
                long gia = col == 4 ? DinhDangUtil.docTien(mauVatTu.getValueAt(row, 4).toString()) : cu.getDonGia();
                ChiTietBaoGia moi = saoChep(cu, sl, gia, cu.isDaChon());
                banNhap.set(i, moi);
                dangVe = true;
                mauVatTu.setValueAt(DinhDangUtil.dinhDangSoLuong(sl), row, 2);
                mauVatTu.setValueAt(GiaoDienBaoGia.tien(gia), row, 4);
                mauVatTu.setValueAt(GiaoDienBaoGia.tien(moi.getThanhTien()), row, 6);
                dangVe = false;
            }
            capNhatTong();
        });
        getRootPane().setDefaultButton(btnLuu.isVisible() ? btnLuu : btnHuy);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(1080, 640);
        setMinimumSize(new Dimension(960, 500));
        setLocationRelativeTo(chu);
        veBang();
    }

    public List<ChiTietBaoGia> getKetQua() { return ketQua == null ? null : new ArrayList<>(ketQua); }

    private void luu() {
        if (!ketThucNhap()) return;
        btnLuu.setEnabled(false);
        try {
            GiaoDienBaoGia.tongTien(banNhap);
            ketQua = new ArrayList<>(banNhap);
            dispose();
        } catch (RuntimeException ex) {
            baoLoi(ex);
            btnLuu.setEnabled(true);
        }
    }

    private void themVatTu() {
        if (!choSua || !ketThucNhap()) return;
        try {
            ChonPhuTungDialog win = new ChonPhuTungDialog(this, dichVu.getDichVu());
            win.setVisible(true);
            ChiTietBaoGia chon = win.getKetQua();
            if (chon == null) return;
            int viTri = -1;
            ChiTietBaoGia moi = saoChep(chon, chon.getSoLuong(), chon.getDonGia(), true);
            for (int i = 0; i < banNhap.size(); i++) {
                ChiTietBaoGia cu = banNhap.get(i);
                if (cu.getPhuTung().equals(chon.getPhuTung()) && (phatSinh
                        || cu.getDonGia() == chon.getDonGia() && cu.getThueSuatVAT() == chon.getThueSuatVAT()
                        && cu.getTenHangMuc().equals(chon.getTenHangMuc()) && cu.getDonViTinh().equals(chon.getDonViTinh()))) {
                    viTri = i;
                    moi = saoChep(cu, TinhTienVAT.congSoLuong(cu.getSoLuong(), chon.getSoLuong()), cu.getDonGia(), cu.isDaChon());
                    break;
                }
            }
            List<ChiTietBaoGia> kiemTra = new ArrayList<>(banNhap);
            if (viTri >= 0) kiemTra.set(viTri, moi); else { viTri = kiemTra.size(); kiemTra.add(moi); }
            GiaoDienBaoGia.tongTien(kiemTra);
            banNhap.clear();
            banNhap.addAll(kiemTra);
            veBang();
            int row = tblVatTu.convertRowIndexToView(viTri);
            tblVatTu.setRowSelectionInterval(row, row);
            tblVatTu.scrollRectToVisible(tblVatTu.getCellRect(row, 0, true));
        } catch (RuntimeException ex) { baoLoi(ex); }
    }

    private ChiTietBaoGia saoChep(ChiTietBaoGia d, double sl, long gia, boolean chon) {
        return new ChiTietBaoGia(d.getMaChiTiet(), d.getBaoGia(), dichVu == null ? d.getDichVu() : dichVu.getDichVu(),
                d.getPhuTung(), d.getTenHangMuc(), d.getDonViTinh(), sl, gia, chon, d.getThueSuatVAT());
    }

    private int viTriChon() {
        int row = tblVatTu.getSelectedRow();
        return row < 0 ? -1 : tblVatTu.convertRowIndexToModel(row);
    }

    private boolean ketThucNhap() { return !tblVatTu.isEditing() || tblVatTu.getCellEditor().stopCellEditing(); }

    private void veBang() {
        dangVe = true;
        tblVatTu.clearSelection();
        mauVatTu.setRowCount(0);
        // Hiển thị toàn bộ vật tư của dịch vụ; vùng bảng tự cuộn theo chiều cao dialog.
        for (ChiTietBaoGia d : banNhap) {
            mauVatTu.addRow(new Object[] {d.isDaChon(), d.getTenHangMuc(), DinhDangUtil.dinhDangSoLuong(d.getSoLuong()),
                    d.getDonViTinh(), GiaoDienBaoGia.tien(d.getDonGia()),
                    phatSinh && !choSua ? "—" : GiaoDienBaoGia.thueSuat(d.getThueSuatVAT()),
                    phatSinh && !choSua ? "—" : GiaoDienBaoGia.tien(d.getThanhTien())});
        }
        dangVe = false;
        btnBo.setEnabled(false);
        capNhatTong();
    }

    private void capNhatTong() {
        List<ChiTietBaoGia> chon = new ArrayList<>();
        for (ChiTietBaoGia d : banNhap) if (!choDuyet || d.isDaChon()) chon.add(d);
        lblTong.setText(phatSinh && !choSua ? "Không có snapshot VAT lịch sử · " + banNhap.size() + " dòng vật tư"
                : (phatSinh ? "Dự tính · " : "Vật tư · ") + GiaoDienBaoGia.tongTien(chon));
    }

    private void baoLoi(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, "Không thể cập nhật vật tư: " + ex.getMessage(), "Vật tư dịch vụ", JOptionPane.WARNING_MESSAGE);
    }

    private class SuaGiaTri extends DefaultCellEditor {
        private static final long serialVersionUID = 1L;
        private final boolean suaGia;
        private int viTri;
        SuaGiaTri(boolean suaGia) { super(new JTextField()); this.suaGia = suaGia; }
        @Override public Component getTableCellEditorComponent(JTable table, Object value, boolean selected, int row, int col) {
            viTri = table.convertRowIndexToModel(row);
            ChiTietBaoGia d = banNhap.get(viTri);
            JTextField txt = (JTextField) super.getTableCellEditorComponent(table,
                    suaGia ? String.valueOf(d.getDonGia()) : DinhDangUtil.dinhDangSoLuong(d.getSoLuong()), selected, row, col);
            txt.setHorizontalAlignment(JTextField.RIGHT);
            txt.setBorder(javax.swing.UIManager.getBorder("TextField.border"));
            txt.setToolTipText(null);
            txt.selectAll();
            return txt;
        }
        @Override public boolean stopCellEditing() {
            JTextField txt = (JTextField) getComponent();
            try {
                ChiTietBaoGia cu = banNhap.get(viTri);
                double sl = suaGia ? cu.getSoLuong() : Double.parseDouble(txt.getText().trim().replace(',', '.'));
                long gia = suaGia ? DinhDangUtil.docTien(txt.getText()) : cu.getDonGia();
                if (suaGia && gia <= 0) throw new IllegalArgumentException("Giá vật tư phải lớn hơn 0.");
                List<ChiTietBaoGia> kiemTra = new ArrayList<>(banNhap);
                kiemTra.set(viTri, saoChep(cu, sl, gia, cu.isDaChon()));
                GiaoDienBaoGia.tongTien(kiemTra);
                return super.stopCellEditing();
            } catch (RuntimeException ex) {
                txt.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_DO_DAM));
                txt.setToolTipText(ex.getMessage());
                lblHuongDan.setText("Dữ liệu chưa hợp lệ: số lượng dương, chỉ lít được lẻ tối đa 2 số; giá nguyên dương.");
                txt.requestFocusInWindow();
                return false;
            }
        }
    }

    private class TenVatTuRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final JLabel lblAnh = new JLabel();
        private final JLabel lblTen = new JLabel();
        TenVatTuRenderer() {
            super(new BorderLayout(8, 0));
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            add(lblAnh, BorderLayout.WEST);
            add(lblTen, BorderLayout.CENTER);
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int col) {
            ChiTietBaoGia d = banNhap.get(table.convertRowIndexToModel(row));
            lblAnh.setIcon(HinhAnhUtil.taiAnhThuPhong(d.getPhuTung().getDuongDanAnh(), 40, 40));
            String ten = d.getPhuTung().getMaPhuTung() + " · " + d.getTenHangMuc();
            lblTen.setText(ten);
            setToolTipText(ten);
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            lblTen.setForeground(selected ? table.getSelectionForeground() : table.getForeground());
            return this;
        }
    }
}