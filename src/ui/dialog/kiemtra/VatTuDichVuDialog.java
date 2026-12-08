package ui.dialog.kiemtra;

import entity.ChiTietBaoGia;
import entity.PhuTung;
import entity.TinhTienVAT;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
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
    private boolean dangNapBoLoc;
    private final String huongDanMacDinh;
    private long lanTaiAnh;
    private final java.util.Map<String, javax.swing.ImageIcon> anhVatTu = new java.util.HashMap<>();
    private final JLabel lblTong = new JLabel();
    private final JLabel lblHuongDan = new JLabel();
    private final JTextField txtTimVatTu = ThemeFlatLaf.taoOTimKiem("Tìm mã hoặc tên vật tư...", 22);
    private final JComboBox<String> cmbLoai = new JComboBox<>(new String[] {
        "Tất cả loại", "Phụ tùng", "Dầu nhớt", "Nước làm mát", "Vật tư tiêu hao"
    });
    private final JComboBox<String> cmbHang = new JComboBox<>(new String[] {"Tất cả hãng"});
    private final JLabel lblKetQuaTim = new JLabel();
    private final JButton btnThem = ThemeFlatLaf.taoNutPhu("+ Thêm vật tư");
    private final JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu vật tư");
    private final DefaultTableModel mauVatTu = new DefaultTableModel(
            new String[] {"Duyệt", "Vật tư / phụ tùng", "SL", "ĐVT", "Giá chưa VAT", "VAT (%)", "Tổng gồm VAT", "Thao tác"}, 0) {
        private static final long serialVersionUID = 1L;
        @Override public Class<?> getColumnClass(int col) { return col == 0 ? Boolean.class : Object.class; }
        @Override public boolean isCellEditable(int row, int col) {
            return choSua && (col == 2 || col == 7 || phatSinh && col == 4)
                    || choDuyet && dichVuDuocChon && col == 0;
        }
    };
    private final JTable tblVatTu = new JTable(mauVatTu);
    private final TableRowSorter<DefaultTableModel> boLocVatTu = new TableRowSorter<>(mauVatTu);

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
        lblHuongDan.setText(this.choSua ? "Thêm vật tư, chỉnh số lượng bằng − / + hoặc nhập trực tiếp. Lưu để áp dụng; Hủy để bỏ thay đổi."
                : this.choDuyet ? "Kiểm tra danh sách vật tư đi kèm dịch vụ trước khi chốt báo giá."
                : "Chỉ xem · không thay đổi vật tư của chứng từ đã lưu.");
        huongDanMacDinh = lblHuongDan.getText();
        pnlDau.add(lblHuongDan);
        if (phatSinh) pnlDau.add(new JLabel(this.choSua ? "VAT là dự tính theo danh mục; giá phát sinh lưu chưa VAT."
                : "Phát sinh không lưu snapshot VAT; không suy diễn tiền thuế lịch sử."));
        pnlDau.add(GiaoDienBaoGia.hang(btnThem));
        btnThem.setVisible(this.choSua);
        pnlNoiDung.add(pnlDau, BorderLayout.NORTH);

        ThemeFlatLaf.chuanHoaBang(tblVatTu);
        tblVatTu.setRowHeight(62);
        tblVatTu.setFillsViewportHeight(true);
        tblVatTu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblVatTu.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tblVatTu.setRowSorter(boLocVatTu);
        for (int i = 0; i < mauVatTu.getColumnCount(); i++) boLocVatTu.setSortable(i, false);
        int[] rong = {54, 340, 148, 58, 134, 76, 148, 76};
        for (int i = 0; i < rong.length; i++) tblVatTu.getColumnModel().getColumn(i).setPreferredWidth(rong[i]);
        tblVatTu.getColumnModel().getColumn(0).setMaxWidth(60);
        tblVatTu.getColumnModel().getColumn(1).setCellRenderer(new TenVatTuRenderer());
        DefaultTableCellRenderer canPhai = new DefaultTableCellRenderer();
        canPhai.setHorizontalAlignment(JLabel.RIGHT);
        for (int i : new int[] {2, 4, 5, 6}) tblVatTu.getColumnModel().getColumn(i).setCellRenderer(canPhai);
        tblVatTu.getColumnModel().getColumn(2).setMinWidth(140);
        tblVatTu.getColumnModel().getColumn(2).setMaxWidth(160);
        tblVatTu.getColumnModel().getColumn(2).setCellRenderer(new SoLuongRenderer());
        tblVatTu.getColumnModel().getColumn(2).setCellEditor(new SuaGiaTri(false));
        tblVatTu.getColumnModel().getColumn(4).setCellEditor(new SuaGiaTri(true));
        tblVatTu.getColumnModel().getColumn(7).setCellRenderer(new XoaVatTuRenderer());
        tblVatTu.getColumnModel().getColumn(7).setCellEditor(new XoaVatTuEditor());
        tblVatTu.getColumnModel().getColumn(7).setMinWidth(70);
        tblVatTu.getColumnModel().getColumn(7).setMaxWidth(82);
        if (!this.choSua) tblVatTu.removeColumn(tblVatTu.getColumnModel().getColumn(7));
        tblVatTu.getTableHeader().setReorderingAllowed(false);
        // Chỉ bỏ cột khỏi giao diện, không đổi chỉ số model của các editor số lượng/giá.
        tblVatTu.removeColumn(tblVatTu.getColumnModel().getColumn(0));
        JPanel pnlBang = new JPanel(new BorderLayout(0, 8));
        pnlBang.setOpaque(false);
        lblKetQuaTim.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblKetQuaTim.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        txtTimVatTu.setToolTipText("Tìm theo mã hoặc tên vật tư, có dấu hoặc không dấu.");
        cmbLoai.setToolTipText("Lọc theo loại vật tư.");
        cmbHang.setToolTipText("Lọc theo hãng sản xuất.");
        cmbLoai.setPreferredSize(new Dimension(160, txtTimVatTu.getPreferredSize().height));
        cmbHang.setPreferredSize(new Dimension(150, txtTimVatTu.getPreferredSize().height));
        pnlBang.add(GiaoDienBaoGia.hang(txtTimVatTu, cmbLoai, cmbHang, lblKetQuaTim), BorderLayout.NORTH);
        pnlBang.add(GiaoDienBaoGia.cuon(tblVatTu), BorderLayout.CENTER);
        pnlNoiDung.add(GiaoDienBaoGia.the("Danh sách vật tư của dịch vụ", pnlBang), BorderLayout.CENTER);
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
        btnLuu.addActionListener(e -> luu());
        txtTimVatTu.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locVatTu(); }
            @Override public void removeUpdate(DocumentEvent e) { locVatTu(); }
            @Override public void changedUpdate(DocumentEvent e) { locVatTu(); }
        });
        // Enter trong ô tìm chỉ lọc, không kích hoạt nút Lưu mặc định của dialog.
        txtTimVatTu.addActionListener(e -> locVatTu());
        cmbLoai.addActionListener(e -> locVatTu());
        cmbHang.addActionListener(e -> locVatTu());
        mauVatTu.addTableModelListener(e -> {
            if (dangVe || e.getFirstRow() < 0 || e.getColumn() < 0 || e.getColumn() == 7) return;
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
        taiAnh();
    }

    @Override public void dispose() {
        lanTaiAnh++; super.dispose();
    }

    private void taiAnh() {
        long lan = ++lanTaiAnh;
        List<ChiTietBaoGia> dong = List.copyOf(banNhap);
        Set<String> daCo = new java.util.HashSet<>(anhVatTu.keySet());
        Thread luong = new Thread(() -> {
            java.util.Map<String, javax.swing.ImageIcon> ketQua = new java.util.HashMap<>();
            for (ChiTietBaoGia d : dong) {
                String duongDan = d.getPhuTung().getDuongDanAnh();
                if (daCo.contains(duongDan)) continue;
                ketQua.computeIfAbsent(duongDan, p -> HinhAnhUtil.taiAnhThuPhong(p, 40, 40));
            }
            javax.swing.SwingUtilities.invokeLater(() -> {
                if (lan == lanTaiAnh) {
                    anhVatTu.putAll(ketQua); tblVatTu.repaint();
                }
            });
        }, "garage-anh-vat-tu");
        luong.setDaemon(true); luong.start();
    }

    public List<ChiTietBaoGia> getKetQua() { return ketQua == null ? null : new ArrayList<>(ketQua); }

    private void luu() {
        if (!(choSua || choDuyet && dichVuDuocChon) || ketQua != null || !btnLuu.isEnabled() || !ketThucNhap()) return;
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
        if (!choSua || !btnThem.isEnabled() || !ketThucNhap()) return;
        btnThem.setEnabled(false);
        try {
            List<ChiTietBaoGia> chon = chonVatTu();
            if (chon != null && !chon.isEmpty()) themNhieuVatTu(chon);
        } catch (RuntimeException ex) {
            baoLoi(ex instanceof ArithmeticException
                    ? new IllegalArgumentException("Tổng tiền vượt giới hạn. Chưa thêm vật tư nào.", ex) : ex);
        }
        finally { btnThem.setEnabled(choSua); }
    }

    protected List<ChiTietBaoGia> chonVatTu() {
        ChonPhuTungDialog win = new ChonPhuTungDialog(this, dichVu.getDichVu(), List.copyOf(banNhap), phatSinh);
        win.setVisible(true);
        return win.getDanhSachKetQua();
    }

    private void themNhieuVatTu(List<ChiTietBaoGia> danhSach) {
        if (!choSua || danhSach == null || danhSach.isEmpty() || !ketThucNhap()) return;
        List<ChiTietBaoGia> kiemTra = new ArrayList<>(banNhap);
        Set<String> maDaChon = new HashSet<>();
        Map<String, PhuTung> vatTuMoi = new HashMap<>();
        int viTriDau = -1;
        for (ChiTietBaoGia chon : danhSach) {
            PhuTung p = chon == null ? null : chon.getPhuTung();
            if (p == null || !p.isHoatDong() || p.getMaPhuTung() == null || p.getMaPhuTung().isBlank()
                    || !dichVu.getDichVu().equals(chon.getDichVu()) || !maDaChon.add(p.getMaPhuTung())) {
                throw new IllegalArgumentException("Vật tư không khả dụng, sai dịch vụ hoặc bị chọn trùng. Chưa thêm vật tư nào.");
            }
            vatTuMoi.put(p.getMaPhuTung(), p);
            int viTri = -1;
            ChiTietBaoGia moi = saoChep(chon, chon.getSoLuong(), chon.getDonGia(), true);
            for (int i = 0; i < kiemTra.size(); i++) {
                ChiTietBaoGia cu = kiemTra.get(i);
                // Phát sinh chỉ cho một dòng/mã theo khóa DB; giữ nguyên giá đã thỏa thuận.
                if (cu.getPhuTung().equals(p) && (phatSinh || cungSnapshot(cu, chon))) {
                    viTri = i;
                    moi = saoChep(cu, TinhTienVAT.congSoLuong(cu.getSoLuong(), chon.getSoLuong()), cu.getDonGia(), cu.isDaChon());
                    break;
                }
            }
            if (viTri < 0) { viTri = kiemTra.size(); kiemTra.add(moi); }
            else kiemTra.set(viTri, moi);
            if (viTriDau < 0) viTriDau = viTri;
        }
        Map<String, Long> nhuCau = new HashMap<>();
        for (ChiTietBaoGia dong : kiemTra) {
            String ma = dong.getPhuTung().getMaPhuTung();
            if (vatTuMoi.containsKey(ma)) nhuCau.merge(ma, TinhTienVAT.soLuongPhanTram(dong.getSoLuong()), Math::addExact);
        }
        for (Map.Entry<String, Long> dong : nhuCau.entrySet()) {
            PhuTung p = vatTuMoi.get(dong.getKey());
            if (dong.getValue() > TinhTienVAT.soLuongPhanTram(p.getTonKhaDung())) {
                throw new IllegalArgumentException(p.getTenPhuTung() + ": tổng lượng đã có và lượng thêm vượt tồn khả dụng. Chưa thêm vật tư nào.");
            }
        }
        List<ChiTietBaoGia> caDichVu = new ArrayList<>(kiemTra);
        caDichVu.add(dichVu);
        GiaoDienBaoGia.tongTien(caDichVu);
        banNhap.clear();
        banNhap.addAll(kiemTra);
        txtTimVatTu.setText("");
        cmbLoai.setSelectedIndex(0);
        cmbHang.setSelectedIndex(0);
        veBang();
        int row = tblVatTu.convertRowIndexToView(viTriDau);
        if (row >= 0) {
            tblVatTu.setRowSelectionInterval(row, row);
            tblVatTu.scrollRectToVisible(tblVatTu.getCellRect(row, 0, true));
        }
    }

    private boolean cungSnapshot(ChiTietBaoGia a, ChiTietBaoGia b) {
        return a.getDonGia() == b.getDonGia() && a.getThueSuatVAT() == b.getThueSuatVAT()
                && a.getTenHangMuc().equals(b.getTenHangMuc()) && a.getDonViTinh().equals(b.getDonViTinh());
    }

    protected boolean xacNhanXoa(ChiTietBaoGia dong) {
        return JOptionPane.showConfirmDialog(this,
                "Xóa vật tư “" + dong.getTenHangMuc() + "” khỏi dịch vụ?\nChỉ áp dụng khi Lưu vật tư; không xóa khỏi kho/danh mục.",
                "Xóa vật tư", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void xoaVatTu(ChiTietBaoGia dong) {
        if (!choSua || !ketThucNhap() || dong == null || !banNhap.contains(dong)) return;
        if (!xacNhanXoa(dong) || !banNhap.contains(dong)) return;
        banNhap.remove(dong);
        veBang();
    }

    private ChiTietBaoGia saoChep(ChiTietBaoGia d, double sl, long gia, boolean chon) {
        return new ChiTietBaoGia(d.getMaChiTiet(), d.getBaoGia(), dichVu == null ? d.getDichVu() : dichVu.getDichVu(),
                d.getPhuTung(), d.getTenHangMuc(), d.getDonViTinh(), sl, gia, chon, d.getThueSuatVAT());
    }

    private boolean ketThucNhap() { return !tblVatTu.isEditing() || tblVatTu.getCellEditor().stopCellEditing(); }

    private void locVatTu() {
        if (dangNapBoLoc || !ketThucNhap()) return;
        String tuKhoa = chuanHoaTimVatTu(txtTimVatTu.getText());
        String loai = cmbLoai.getSelectedIndex() <= 0 ? "" : (String) cmbLoai.getSelectedItem();
        String hang = cmbHang.getSelectedIndex() <= 0 ? "" : (String) cmbHang.getSelectedItem();
        tblVatTu.clearSelection();
        boLocVatTu.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> dong) {
                ChiTietBaoGia d = banNhap.get(dong.getIdentifier());
                PhuTung p = d.getPhuTung();
                return (loai.isEmpty() || loai.equals(p.getLoaiSanPham()))
                        && (hang.isEmpty() || hang.equals(p.getHangSanXuat()))
                        && chuanHoaTimVatTu(p.getMaPhuTung() + " " + d.getTenHangMuc()).contains(tuKhoa);
            }
        });
        capNhatKetQuaTim();
    }

    private static String chuanHoaTimVatTu(String chu) {
        return java.text.Normalizer.normalize(chu, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D')
                .toLowerCase(java.util.Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    private void capNhatKetQuaTim() {
        boolean coBoLoc = !txtTimVatTu.getText().isBlank() || cmbLoai.getSelectedIndex() > 0 || cmbHang.getSelectedIndex() > 0;
        lblKetQuaTim.setText(tblVatTu.getRowCount() == 0 && coBoLoc
                ? "Không tìm thấy vật tư phù hợp."
                : "Hiển thị " + tblVatTu.getRowCount() + " / " + banNhap.size() + " vật tư");
    }

    private void capNhatDanhSachHang() {
        String hangDaChon = (String) cmbHang.getSelectedItem();
        Set<String> cacHang = new TreeSet<>();
        for (ChiTietBaoGia d : banNhap) {
            String hang = d.getPhuTung().getHangSanXuat();
            if (hang != null && !hang.isBlank()) cacHang.add(hang);
        }
        // Giữ bộ lọc khi bỏ vật tư cuối cùng của hãng đang chọn, không tự hiện các hãng khác.
        if (cmbHang.getSelectedIndex() > 0) cacHang.add(hangDaChon);
        dangNapBoLoc = true;
        cmbHang.removeAllItems();
        cmbHang.addItem("Tất cả hãng");
        for (String hang : cacHang) cmbHang.addItem(hang);
        cmbHang.setSelectedItem(hangDaChon);
        dangNapBoLoc = false;
    }

    private void veBang() {
        dangVe = true;
        tblVatTu.clearSelection();
        mauVatTu.setRowCount(0);
        // Hiển thị toàn bộ vật tư của dịch vụ; vùng bảng tự cuộn theo chiều cao dialog.
        for (ChiTietBaoGia d : banNhap) {
            mauVatTu.addRow(new Object[] {d.isDaChon(), d.getTenHangMuc(), DinhDangUtil.dinhDangSoLuong(d.getSoLuong()),
                    d.getDonViTinh(), GiaoDienBaoGia.tien(d.getDonGia()),
                    phatSinh && !choSua ? "—" : GiaoDienBaoGia.thueSuat(d.getThueSuatVAT()),
                    phatSinh && !choSua ? "—" : GiaoDienBaoGia.tien(d.getThanhTien()), "Xóa"});
        }
        dangVe = false;
        capNhatDanhSachHang();
        locVatTu();
        capNhatTong();
    }

    private void capNhatTong() {
        List<ChiTietBaoGia> chon = new ArrayList<>();
        for (ChiTietBaoGia d : banNhap) if (!choDuyet || d.isDaChon()) chon.add(d);
        lblTong.setText(phatSinh && !choSua ? "Không có snapshot VAT lịch sử · " + banNhap.size() + " dòng vật tư"
                : (phatSinh ? "Dự tính · " : "Vật tư · ") + GiaoDienBaoGia.tongTien(chon));
    }

    protected void baoLoi(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, "Không thể cập nhật vật tư: " + ex.getMessage(), "Vật tư dịch vụ", JOptionPane.WARNING_MESSAGE);
    }

    private class XoaVatTuRenderer extends JPanel implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final JButton btnXoa = ThemeFlatLaf.taoNutCanhBao("Xóa");
        XoaVatTuRenderer() {
            super(new GridBagLayout());
            btnXoa.setMargin(new java.awt.Insets(5, 7, 5, 7));
            add(btnXoa);
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int col) {
            btnXoa.setVisible(choSua);
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    private class XoaVatTuEditor extends javax.swing.AbstractCellEditor implements javax.swing.table.TableCellEditor {
        private static final long serialVersionUID = 1L;
        private final JPanel pnlNut = new JPanel(new GridBagLayout());
        private final JButton btnXoa = ThemeFlatLaf.taoNutCanhBao("Xóa");
        private ChiTietBaoGia dong;
        XoaVatTuEditor() {
            btnXoa.setMargin(new java.awt.Insets(5, 7, 5, 7));
            btnXoa.setToolTipText("Xóa đúng dòng vật tư này khỏi bản nháp của dịch vụ");
            pnlNut.add(btnXoa);
            btnXoa.addActionListener(e -> {
                ChiTietBaoGia canXoa = dong;
                btnXoa.setEnabled(false);
                fireEditingStopped();
                SwingUtilities.invokeLater(() -> {
                    if (isDisplayable()) xoaVatTu(canXoa);
                });
            });
        }
        @Override public Component getTableCellEditorComponent(JTable table, Object value,
                boolean selected, int row, int col) {
            dong = banNhap.get(table.convertRowIndexToModel(row));
            btnXoa.setEnabled(choSua);
            pnlNut.setBackground(table.getSelectionBackground());
            return pnlNut;
        }
        @Override public Object getCellEditorValue() { return "Xóa"; }
    }

    /** Renderer và editor cùng bố cục để nút nhận thao tác ngay từ lần bấm đầu. */
    private class BoSoLuong extends JPanel {
        private static final long serialVersionUID = 1L;
        final JButton btnGiam = taoNut("−", "Giảm số lượng");
        final JButton btnTang = taoNut("+", "Tăng số lượng");

        BoSoLuong(Component oGiaTri) {
            super(new GridBagLayout());
            setBorder(BorderFactory.createEmptyBorder(6, 2, 6, 2));
            GridBagConstraints viTri = new GridBagConstraints();
            viTri.gridy = 0;
            add(btnGiam, viTri);
            viTri.gridx = 1;
            viTri.weightx = 1;
            viTri.fill = GridBagConstraints.HORIZONTAL;
            viTri.insets = new java.awt.Insets(0, 1, 0, 1);
            oGiaTri.setPreferredSize(new Dimension(1, 28));
            add(oGiaTri, viTri);
            viTri.gridx = 2;
            viTri.weightx = 0;
            viTri.fill = GridBagConstraints.NONE;
            viTri.insets = new java.awt.Insets(0, 0, 0, 0);
            add(btnTang, viTri);
        }

        private JButton taoNut(String chu, String goiY) {
            JButton btn = new JButton(chu);
            btn.setToolTipText(goiY);
            btn.setFocusable(false);
            btn.setMargin(new java.awt.Insets(0, 0, 0, 0));
            btn.setPreferredSize(new Dimension(20, 28));
            return btn;
        }
    }

    private class SoLuongRenderer implements TableCellRenderer {
        private final JLabel lblSoLuong = new JLabel("", JLabel.CENTER);
        private final BoSoLuong pnlSoLuong = new BoSoLuong(lblSoLuong);

        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int col) {
            ChiTietBaoGia d = banNhap.get(table.convertRowIndexToModel(row));
            lblSoLuong.setText(DinhDangUtil.dinhDangSoLuong(d.getSoLuong()));
            lblSoLuong.setFont(table.getFont());
            lblSoLuong.setForeground(selected ? table.getSelectionForeground() : table.getForeground());
            pnlSoLuong.setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            boolean suaDuoc = table.isCellEditable(row, col);
            pnlSoLuong.btnGiam.setVisible(suaDuoc);
            pnlSoLuong.btnTang.setVisible(suaDuoc);
            pnlSoLuong.btnGiam.setEnabled(d.getSoLuong() > ("lít".equals(d.getDonViTinh()) ? 0.01 : 1));
            pnlSoLuong.setToolTipText(suaDuoc ? "Nút − / + hoặc nhập SL; lít tăng giảm 0,01, đơn vị khác tăng giảm 1" : null);
            return pnlSoLuong;
        }
    }

    private class SuaGiaTri extends DefaultCellEditor {
        private static final long serialVersionUID = 1L;
        private final boolean suaGia;
        private final BoSoLuong pnlSoLuong;
        private int viTri;
        SuaGiaTri(boolean suaGia) {
            super(new JTextField());
            this.suaGia = suaGia;
            pnlSoLuong = suaGia ? null : new BoSoLuong(getComponent());
            if (!suaGia) {
                setClickCountToStart(1);
                pnlSoLuong.btnGiam.addActionListener(e -> doiSoLuong(-1));
                pnlSoLuong.btnTang.addActionListener(e -> doiSoLuong(1));
            }
        }
        @Override public Component getTableCellEditorComponent(JTable table, Object value, boolean selected, int row, int col) {
            viTri = table.convertRowIndexToModel(row);
            ChiTietBaoGia d = banNhap.get(viTri);
            JTextField txt = (JTextField) super.getTableCellEditorComponent(table,
                    suaGia ? String.valueOf(d.getDonGia()) : DinhDangUtil.dinhDangSoLuong(d.getSoLuong()), selected, row, col);
            txt.setHorizontalAlignment(suaGia ? JTextField.RIGHT : JTextField.CENTER);
            txt.setBorder(javax.swing.UIManager.getBorder("TextField.border"));
            txt.setToolTipText(null);
            txt.selectAll();
            if (suaGia) return txt;
            pnlSoLuong.setBackground(table.getSelectionBackground());
            pnlSoLuong.btnGiam.setEnabled(d.getSoLuong() > ("lít".equals(d.getDonViTinh()) ? 0.01 : 1));
            return pnlSoLuong;
        }

        private void doiSoLuong(int huong) {
            JTextField txt = (JTextField) getComponent();
            try {
                ChiTietBaoGia cu = banNhap.get(viTri);
                double sl = Double.parseDouble(txt.getText().trim().replace(',', '.'));
                saoChep(cu, sl, cu.getDonGia(), cu.isDaChon());
                long buoc = "lít".equals(cu.getDonViTinh()) ? 1 : 100;
                double moi = Math.max(buoc, Math.addExact(TinhTienVAT.soLuongPhanTram(sl), huong * buoc)) / 100.0;
                List<ChiTietBaoGia> kiemTra = new ArrayList<>(banNhap);
                kiemTra.set(viTri, saoChep(cu, moi, cu.getDonGia(), cu.isDaChon()));
                GiaoDienBaoGia.tongTien(kiemTra);
                txt.setText(DinhDangUtil.dinhDangSoLuong(moi));
                txt.setBorder(javax.swing.UIManager.getBorder("TextField.border"));
                txt.setToolTipText(null);
                lblHuongDan.setText(huongDanMacDinh);
                // Dùng chỉ số model: bộ lọc không được làm đổi vật tư đang chỉnh.
                mauVatTu.setValueAt(txt.getText(), viTri, 2);
                pnlSoLuong.btnGiam.setEnabled(moi > buoc / 100.0);
            } catch (RuntimeException ex) {
                baoLoiNhap(ex);
            }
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
                txt.setBorder(javax.swing.UIManager.getBorder("TextField.border"));
                txt.setToolTipText(null);
                lblHuongDan.setText(huongDanMacDinh);
                return super.stopCellEditing();
            } catch (RuntimeException ex) {
                baoLoiNhap(ex);
                return false;
            }
        }

        private void baoLoiNhap(RuntimeException ex) {
            JTextField txt = (JTextField) getComponent();
            txt.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_DO_DAM));
            txt.setToolTipText(ex.getMessage());
            lblHuongDan.setText("Dữ liệu chưa hợp lệ: số lượng dương, chỉ lít được lẻ tối đa 2 số; giá nguyên dương; tổng tiền không vượt giới hạn.");
            txt.requestFocusInWindow();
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
            lblAnh.setIcon(anhVatTu.get(d.getPhuTung().getDuongDanAnh()));
            String ten = d.getPhuTung().getMaPhuTung() + " · " + d.getTenHangMuc();
            lblTen.setText(ten);
            setToolTipText(ten);
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            lblTen.setForeground(selected ? table.getSelectionForeground() : table.getForeground());
            return this;
        }
    }
}
