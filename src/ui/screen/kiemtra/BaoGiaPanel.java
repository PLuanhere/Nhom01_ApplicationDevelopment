package ui.screen.kiemtra;

import dao.BaoGiaDAO;
import dao.KiemTraXeDAO;
import entity.BaoCaoKiemTra;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoLeTan;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import session.SessionNguoiDung;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.kiemtra.ChonPhuTungDialog;

/** Nhân viên kiểm tra lập phiên bản giá, ghi nhận khách duyệt và xem kết quả phân thợ. */
public class BaoGiaPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final BaoGiaDAO dao = new BaoGiaDAO();
    private final Runnable sauKhiLuu;
    private final CardLayout boThe = new CardLayout();
    private final JPanel pnlThe = new JPanel(boThe);
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Mã phiếu / báo giá / biển số", 25);
    private final JLabel lblTrangThai = new JLabel("Chọn báo cáo kiểm tra đã hoàn tất hoặc một phiên bản báo giá.");
    private final JTabbedPane tabDanhSach = new JTabbedPane();
    private final DefaultTableModel mauCanCu = mau("Mã phiếu", "Biển số", "Khách hàng", "Kết luận kiểm tra");
    private final DefaultTableModel mauBaoGia = mau("Mã báo giá", "Phiếu", "Biển số", "Trạng thái", "Tổng tiền");
    private final JTable tblCanCu = bang(mauCanCu);
    private final JTable tblBaoGia = bang(mauBaoGia);
    private final PhanTrangPanel pnlTrang = new PhanTrangPanel(true, "hồ sơ", true);
    private int trang = 1;
    private List<BaoCaoKiemTra> canCu = new ArrayList<>();
    private List<BaoGia> baoGia = new ArrayList<>();
    private BaoCaoKiemTra baoCao;
    private BaoGia daDoc;
    private boolean dangNhapGia;
    private boolean coThayDoi;
    private final List<ChiTietBaoGia> cacDong = new ArrayList<>();
    private final JComboBox<DichVu> cmbDichVu = new JComboBox<>();
    private final JTextField txtSoLuong = ThemeFlatLaf.taoOThongTin("Số lượng", 6);
    private final JTextField txtThoiGian = ThemeFlatLaf.taoOThongTin("Phút", 6);
    private final JTextArea txaGhiChu = new JTextArea(2, 30);
    private final JTextArea txaKetQuaKiemTra = new JTextArea(3, 40);
    private final JLabel lblHoSo = new JLabel("Chưa chọn hồ sơ");
    private final JLabel lblTong = new JLabel("Tổng tiền: 0 đ");
    private final JLabel lblBuoc = new JLabel();
    private final DefaultTableModel mauDong = new DefaultTableModel(new String[] { "Duyệt", "Loại", "Hạng mục", "Dịch vụ sử dụng", "SL", "ĐVT", "Đơn giá", "Thành tiền" }, 0) {
        @Override public Class<?> getColumnClass(int col) { return col == 0 ? Boolean.class : Object.class; }
        @Override public boolean isCellEditable(int row, int col) { return !dangNhapGia && daDoc != null && "CHO_KHACH_DUYET".equals(daDoc.getTrangThai()) && col == 0; }
    };
    private final JTable tblDong = bang(mauDong);
    private final PhanTrangPanel pnlTrangDong = new PhanTrangPanel(true, "hạng mục", true);
    private int trangDong = 1;
    private final Set<String> duocChon = new HashSet<>();
    private boolean dangVe;
    private final JPanel pnlCongCu = new JPanel(new BorderLayout());
    private final JPanel pnlNut = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));
    private JPanel pnlGhiChu;
    private final JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu báo giá · trình bày cho khách");
    private final JButton btnChot = ThemeFlatLaf.taoNutChinh("Chốt phần đã chọn · tự phân thợ");
    private final JButton btnTuChoi = ThemeFlatLaf.taoNutCanhBao("Khách từ chối toàn bộ");
    private final JButton btnDieuChinh = ThemeFlatLaf.taoNutPhu("Tạo phiên bản điều chỉnh");
    private boolean dangMo;

    public BaoGiaPanel(Runnable sauKhiLuu) {
        this.sauKhiLuu = sauKhiLuu;
        setLayout(new BorderLayout()); setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        pnlThe.setOpaque(false); pnlThe.add(taoDanhSach(), "DS"); pnlThe.add(taoChiTiet(), "CT");
        add(pnlThe); boThe.show(pnlThe, "DS");
        cmbDichVu.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String chu = value instanceof DichVu d ? d.getMaDichVu() + " · " + d.getTenDichVu() : "Chọn dịch vụ";
                return super.getListCellRendererComponent(list, chu, index, selected, focus);
            }
        });
        cmbDichVu.setPreferredSize(new Dimension(380, 32));
        tblDong.setRowHeight(54);
        tblDong.getColumnModel().getColumn(2).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                int i = (trangDong - 1) * 10 + table.convertRowIndexToModel(row);
                entity.PhuTung p = i < cacDong.size() ? cacDong.get(i).getPhuTung() : null;
                lbl.setIcon(p == null ? null : utils.HinhAnhUtil.taiAnhThuPhong(p.getDuongDanAnh(), 40, 40));
                lbl.setToolTipText(String.valueOf(value)); return lbl;
            }
        });
        javax.swing.event.DocumentListener khiSua = new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { thayDoi(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { thayDoi(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { thayDoi(); }
            private void thayDoi() { if (!dangMo) { coThayDoi = true; } }
        };
        txtThoiGian.getDocument().addDocumentListener(khiSua); txaGhiChu.getDocument().addDocumentListener(khiSua);
        mauDong.addTableModelListener(e -> {
            if (!dangVe && e.getColumn() == 0 && e.getFirstRow() >= 0) {
                int i = (trangDong - 1) * 10 + e.getFirstRow();
                if (i < cacDong.size()) {
                    String ma = cacDong.get(i).getMaChiTiet();
                    if (Boolean.TRUE.equals(mauDong.getValueAt(e.getFirstRow(), 0))) { duocChon.add(ma); }
                    else { duocChon.remove(ma); }
                    coThayDoi = true;
                    capNhatTong();
                }
            }
        });
    }

    private JPanel taoDanhSach() {
        JPanel pnl = new JPanel(new BorderLayout(8, 12)); pnl.setOpaque(false);
        JButton btnTim = ThemeFlatLaf.taoNutPhu("Tìm kiếm");
        JButton btnMo = ThemeFlatLaf.taoNutChinh("Mở hồ sơ đã chọn");
        JPanel pnlDau = new JPanel(new BorderLayout()); pnlDau.setOpaque(false);
        JLabel lblTen = new JLabel("Báo giá sửa chữa"); lblTen.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        pnlDau.add(lblTen, BorderLayout.NORTH);
        pnlDau.add(GiaoDienBaoGia.hang(txtTim, btnTim, btnMo), BorderLayout.CENTER); pnl.add(pnlDau, BorderLayout.NORTH);
        tabDanhSach.addTab("Kiểm tra hoàn tất · chưa lập giá", GiaoDienBaoGia.cuon(tblCanCu));
        tabDanhSach.addTab("Báo giá & lịch sử phiên bản", GiaoDienBaoGia.cuon(tblBaoGia)); pnl.add(tabDanhSach, BorderLayout.CENTER);
        JPanel pnlCuoi = new JPanel(new BorderLayout()); pnlCuoi.setOpaque(false);
        pnlCuoi.add(lblTrangThai, BorderLayout.NORTH); pnlCuoi.add(pnlTrang, BorderLayout.SOUTH); pnl.add(pnlCuoi, BorderLayout.SOUTH);
        btnTim.addActionListener(e -> { trang = 1; lamMoi(); }); txtTim.addActionListener(e -> btnTim.doClick());
        tabDanhSach.addChangeListener(e -> { trang = 1; lamMoi(); });
        pnlTrang.datSuKienChuyenTrang(t -> { trang = t; lamMoi(); });
        btnMo.addActionListener(e -> moDongChon());
        return pnl;
    }

    private JPanel taoChiTiet() {
        JPanel pnl = new JPanel(new BorderLayout(8, 10)); pnl.setOpaque(false);
        JButton btnVe = ThemeFlatLaf.taoNutPhu("Quay lại danh sách");
        btnVe.addActionListener(e -> {
            if (!coTheRoiMan()) { return; }
            dangNhapGia = false; coThayDoi = false; boThe.show(pnlThe, "DS"); lamMoi();
        });
        JPanel pnlDau = new JPanel(new BorderLayout(8, 6)); pnlDau.setOpaque(false);
        pnlDau.add(GiaoDienBaoGia.hang(btnVe, lblHoSo), BorderLayout.NORTH);
        txaKetQuaKiemTra.setEditable(false); txaKetQuaKiemTra.setLineWrap(true); txaKetQuaKiemTra.setWrapStyleWord(true);
        pnlDau.add(GiaoDienBaoGia.the("Kết quả kiểm tra · chỉ đọc", GiaoDienBaoGia.cuon(txaKetQuaKiemTra)), BorderLayout.CENTER);
        pnlDau.add(lblBuoc, BorderLayout.SOUTH); pnl.add(pnlDau, BorderLayout.NORTH);
        JButton btnDV = ThemeFlatLaf.taoNutPhu("+ Dịch vụ");
        JButton btnVatTu = ThemeFlatLaf.taoNutPhu("+ Vật tư thay thế");
        JButton btnSua = ThemeFlatLaf.taoNutPhu("Đổi SL dòng chọn");
        JButton btnXoa = ThemeFlatLaf.taoNutPhu("Bỏ dòng chọn");
        JPanel pnlChon = new JPanel(new GridLayout(0, 1)); pnlChon.setOpaque(false);
        pnlChon.add(GiaoDienBaoGia.hang(new JLabel("Dịch vụ:"), cmbDichVu, btnDV, btnVatTu));
        pnlChon.add(GiaoDienBaoGia.hang(new JLabel("Số lượng:"), txtSoLuong, btnSua, btnXoa));
        pnlCongCu.setOpaque(false); pnlCongCu.add(pnlChon); txtSoLuong.setText("1");
        JPanel pnlBang = new JPanel(new BorderLayout(0, 6)); pnlBang.setOpaque(false);
        pnlBang.add(pnlCongCu, BorderLayout.NORTH); pnlBang.add(GiaoDienBaoGia.cuon(tblDong), BorderLayout.CENTER);
        pnlBang.add(pnlTrangDong, BorderLayout.SOUTH); pnl.add(GiaoDienBaoGia.the("Hạng mục, vật tư đi kèm và phạm vi khách đồng ý", pnlBang), BorderLayout.CENTER);
        JPanel pnlDuoi = new JPanel(new BorderLayout(5, 5)); pnlDuoi.setOpaque(false);
        JPanel pnlThongTin = new JPanel(new BorderLayout()); pnlThongTin.setOpaque(false);
        pnlThongTin.add(GiaoDienBaoGia.hang(new JLabel("<html>Tổng thời gian dự kiến <font color='#DC2626'>*</font> (phút)</html>"), txtThoiGian, lblTong), BorderLayout.NORTH);
        txaGhiChu.setLineWrap(true); txaGhiChu.setWrapStyleWord(true);
        pnlGhiChu = GiaoDienBaoGia.the("<html>Khi chốt/từ chối: người, kênh và nội dung khách xác nhận <font color='#DC2626'>*</font></html>", GiaoDienBaoGia.cuon(txaGhiChu));
        pnlThongTin.add(pnlGhiChu, BorderLayout.CENTER);
        pnlDuoi.add(pnlThongTin, BorderLayout.CENTER);
        pnlNut.setOpaque(false); pnlNut.add(btnDieuChinh); pnlNut.add(btnTuChoi); pnlNut.add(btnLuu); pnlNut.add(btnChot);
        pnlDuoi.add(pnlNut, BorderLayout.SOUTH); pnl.add(pnlDuoi, BorderLayout.SOUTH);
        btnDV.addActionListener(e -> themDichVu()); btnVatTu.addActionListener(e -> themVatTu());
        btnSua.addActionListener(e -> doiSoLuong()); btnXoa.addActionListener(e -> boDong());
        btnLuu.addActionListener(e -> luu()); btnChot.addActionListener(e -> chot(false)); btnTuChoi.addActionListener(e -> chot(true));
        btnDieuChinh.addActionListener(e -> { dangNhapGia = true; coThayDoi = true; doiCheDo(); });
        pnlTrangDong.datSuKienChuyenTrang(t -> { trangDong = t; veDong(); });
        return pnl;
    }

    public boolean coTheRoiMan() {
        if (coThayDoi && JOptionPane.showConfirmDialog(this, "Bỏ các thay đổi báo giá chưa lưu?", "Báo giá chưa lưu", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) { return false; }
        coThayDoi = false; dangNhapGia = false; boThe.show(pnlThe, "DS"); return true;
    }

    public void lamMoi() {
        if (dangNhapGia) { return; }
        try {
            if (tabDanhSach.getSelectedIndex() == 0) {
                int tong = dao.demCanCu(txtTim.getText()); trang = Math.min(trang, Math.max(1, (tong + 9) / 10));
                canCu = dao.layCanCu(txtTim.getText(), trang); mauCanCu.setRowCount(0);
                for (BaoCaoKiemTra b : canCu) { mauCanCu.addRow(new Object[] { b.getPhieu().getMaPhieu(), b.getPhieu().getXe().getBienSo(), b.getPhieu().getKhachHang().getHoTen(), b.getHienTrang() }); }
                pnlTrang.capNhatDuLieu(trang, tong); lblTrangThai.setText(tong == 0 ? "Chưa có kết quả kiểm tra hoàn tất phù hợp được phân công cho bạn." : "Chọn báo cáo để lập báo giá.");
            } else {
                int tong = dao.demBaoGia(txtTim.getText()); trang = Math.min(trang, Math.max(1, (tong + 9) / 10));
                baoGia = dao.timKiem(txtTim.getText(), trang); mauBaoGia.setRowCount(0);
                for (BaoGia b : baoGia) { mauBaoGia.addRow(new Object[] { b.getMaBaoGia(), b.getPhieuTiepNhan().getMaPhieu(), b.getPhieuTiepNhan().getXe().getBienSo(), HoSoLeTan.tenTrangThai(b.getTrangThai()), GiaoDienBaoGia.tien(b.getTongTien()) }); }
                pnlTrang.capNhatDuLieu(trang, tong); lblTrangThai.setText(tong == 0 ? "Không tìm thấy báo giá phù hợp." : "Bản đã chốt giữ nguyên nội dung; các bản cũ dùng để đối chiếu.");
            }
        } catch (SQLException | RuntimeException ex) { mauCanCu.setRowCount(0); mauBaoGia.setRowCount(0); lblTrangThai.setText("Không tải được dữ liệu: " + ex.getMessage()); }
    }

    private void moDongChon() {
        dangMo = true;
        try {
            if (tabDanhSach.getSelectedIndex() == 0) {
                int i = tblCanCu.getSelectedRow(); if (i < 0) { thongBao("Chọn một báo cáo kiểm tra."); return; }
                baoCao = new KiemTraXeDAO().taiBaoCao(canCu.get(tblCanCu.convertRowIndexToModel(i)).getPhieu(), SessionNguoiDung.getMaNhanVien());
                daDoc = null; dangNhapGia = true;
            } else {
                int i = tblBaoGia.getSelectedRow(); if (i < 0) { thongBao("Chọn một phiên bản báo giá."); return; }
                daDoc = dao.timTheoMa(baoGia.get(tblBaoGia.convertRowIndexToModel(i)).getMaBaoGia());
                baoCao = new KiemTraXeDAO().taiBaoCao(daDoc.getPhieuTiepNhan(), SessionNguoiDung.getMaNhanVien());
                dangNhapGia = false;
            }
            hienChiTiet();
        } catch (SQLException | RuntimeException ex) { thongBao(ex.getMessage()); }
        finally { dangMo = false; }
    }

    /** Mở đúng hồ sơ, độc lập trang và bộ lọc đang chọn trên danh sách. */
    public boolean moTheoPhieu(String maPhieu) {
        if (maPhieu == null || maPhieu.isBlank()) {
            thongBao("Chưa có mã hồ sơ báo giá.");
            return false;
        }
        if (!coTheRoiMan()) { return false; }
        dangMo = true;
        try {
            BaoGia bg = dao.timMoiNhatTheoPhieu(maPhieu);
            BaoCaoKiemTra bc = bg == null ? dao.layCanCuTheoPhieu(maPhieu) : bg.getBaoCaoKiemTra();
            baoCao = new KiemTraXeDAO().taiBaoCao(bc.getPhieu(), SessionNguoiDung.getMaNhanVien());
            daDoc = bg;
            dangNhapGia = bg == null;
            hienChiTiet();
            return true;
        } catch (SQLException | RuntimeException ex) {
            thongBao(ex.getMessage());
            return false;
        } finally { dangMo = false; }
    }

    public boolean moTuThongBao(String maLienKet) {
        try {
            return moTheoPhieu(dao.timPhieuTuLienKet(maLienKet));
        } catch (SQLException | RuntimeException ex) {
            thongBao(ex.getMessage());
            return false;
        }
    }

    private void hienChiTiet() throws SQLException {
            cacDong.clear(); duocChon.clear();
            if (daDoc != null) {
                cacDong.addAll(daDoc.getChiTiet());
                for (ChiTietBaoGia d : cacDong) { if (d.isDaChon()) { duocChon.add(d.getMaChiTiet()); } }
            }
            cmbDichVu.removeAllItems(); for (DichVu d : dao.layDichVu()) { cmbDichVu.addItem(d); }
            txtThoiGian.setText(daDoc == null ? "60" : String.valueOf(daDoc.getThoiGianDuKienPhut()));
            txaGhiChu.setText(daDoc == null ? "" : daDoc.getGhiChuKhach());
            lblHoSo.setText(baoCao.getPhieu().getMaPhieu() + " · " + baoCao.getPhieu().getXe().getBienSo()
                    + " · " + baoCao.getPhieu().getKhachHang().getHoTen() + (daDoc == null ? " · Bản mới" : " · " + daDoc.getMaBaoGia()));
            StringBuilder noiDung = new StringBuilder(baoCao.getHienTrang());
            for (entity.ChiTietKiemTra ct : baoCao.getHangMuc()) { noiDung.append("\n").append(ct.getTen()).append(": ").append(ct.getGhiChu()); }
            txaKetQuaKiemTra.setText(noiDung.toString()); txaKetQuaKiemTra.setCaretPosition(0);
            coThayDoi = false; trangDong = 1; doiCheDo(); veDong(); boThe.show(pnlThe, "CT");
    }

    private void doiCheDo() {
        boolean cho = daDoc != null && "CHO_KHACH_DUYET".equals(daDoc.getTrangThai());
        pnlCongCu.setVisible(dangNhapGia); btnLuu.setVisible(dangNhapGia);
        btnDieuChinh.setVisible(!dangNhapGia && cho); btnChot.setVisible(!dangNhapGia && cho); btnTuChoi.setVisible(!dangNhapGia && cho);
        btnLuu.setEnabled(dangNhapGia);
        btnDieuChinh.setEnabled(!dangNhapGia && cho);
        btnChot.setEnabled(!dangNhapGia && cho);
        btnTuChoi.setEnabled(!dangNhapGia && cho);
        txtThoiGian.setEditable(dangNhapGia); txaGhiChu.setEditable(!dangNhapGia && cho);
        pnlGhiChu.setVisible(!dangNhapGia);
        lblBuoc.setText(dangNhapGia ? "Lưu tạo phiên bản mới · chưa giữ kho, chưa giao thợ. Vật tư phải gắn với dịch vụ."
                : cho ? "Tick đúng phạm vi khách đồng ý; Chốt sẽ giữ vật tư và tự phân thợ trong cùng giao dịch."
                : "Phiên bản chỉ đọc · " + HoSoLeTan.tenTrangThai(daDoc.getTrangThai()));
        veDong();
    }

    private void themDichVu() {
        try {
            DichVu d = (DichVu) cmbDichVu.getSelectedItem(); if (d == null) { thongBao("Chưa có dịch vụ hoạt động."); return; }
            for (ChiTietBaoGia ct : cacDong) { if (ct.getPhuTung() == null && d.equals(ct.getDichVu())) { thongBao("Dịch vụ đã có. Chọn dòng rồi chỉnh số lượng."); return; } }
            cacDong.add(new ChiTietBaoGia(null, null, d, null, d.getTenDichVu(), d.getDonViTinh(), docSoLuong(), d.getDonGia(), true));
            coThayDoi = true; tinhThoiGian(); trangDong = (cacDong.size() - 1) / 10 + 1; veDong();
        } catch (RuntimeException ex) { thongBao(ex.getMessage()); }
    }

    private void themVatTu() {
        DichVu d = (DichVu) cmbDichVu.getSelectedItem(); boolean co = false;
        for (ChiTietBaoGia ct : cacDong) { if (ct.getPhuTung() == null && ct.getDichVu().equals(d)) { co = true; } }
        if (!co) { thongBao("Thêm dịch vụ vào báo giá trước, rồi chọn vật tư đi kèm dịch vụ đó."); return; }
        ChonPhuTungDialog win = new ChonPhuTungDialog(SwingUtilities.getWindowAncestor(this), d); win.setVisible(true);
        if (win.getKetQua() != null) { cacDong.add(win.getKetQua()); coThayDoi = true; trangDong = (cacDong.size() - 1) / 10 + 1; veDong(); }
    }

    private int viTriDong() {
        int i = tblDong.getSelectedRow(); return i < 0 ? -1 : (trangDong - 1) * 10 + tblDong.convertRowIndexToModel(i);
    }

    private void doiSoLuong() {
        int i = viTriDong(); if (i < 0) { thongBao("Chọn dòng để đổi số lượng."); return; }
        try {
            ChiTietBaoGia d = cacDong.get(i);
            cacDong.set(i, new ChiTietBaoGia(null, null, d.getDichVu(), d.getPhuTung(), d.getTenHangMuc(), d.getDonViTinh(), docSoLuong(), d.getDonGia(), true));
            coThayDoi = true; tinhThoiGian(); veDong();
        } catch (RuntimeException ex) { thongBao(ex.getMessage()); }
    }

    private void boDong() {
        int i = viTriDong(); if (i < 0) { thongBao("Chọn dòng cần bỏ."); return; }
        ChiTietBaoGia d = cacDong.get(i);
        if (d.getPhuTung() == null) { cacDong.removeIf(ct -> d.getDichVu().equals(ct.getDichVu())); }
        else { cacDong.remove(i); }
        coThayDoi = true; tinhThoiGian(); veDong();
    }

    private double docSoLuong() {
        try { return Double.parseDouble(txtSoLuong.getText().trim().replace(',', '.')); }
        catch (NumberFormatException ex) { txtSoLuong.requestFocusInWindow(); throw new IllegalArgumentException("Nhập số lượng hợp lệ."); }
    }

    private void tinhThoiGian() {
        long tong = 0;
        for (ChiTietBaoGia d : cacDong) { if (d.getPhuTung() == null) { tong += (long) Math.ceil(d.getSoLuong() * d.getDichVu().getThoiGianDuKienPhut()); } }
        txtThoiGian.setText(String.valueOf(Math.max(1, tong)));
    }

    private void veDong() {
        dangVe = true; mauDong.setRowCount(0);
        trangDong = Math.min(trangDong, Math.max(1, (cacDong.size() + 9) / 10));
        for (int i = (trangDong - 1) * 10; i < Math.min(cacDong.size(), trangDong * 10); i++) {
            ChiTietBaoGia d = cacDong.get(i);
            mauDong.addRow(new Object[] { dangNhapGia || duocChon.contains(d.getMaChiTiet()), d.getPhuTung() == null ? "Dịch vụ" : "Vật tư", d.getTenHangMuc(),
                    d.getDichVu() == null ? "Chưa liên kết (bản cũ)" : d.getDichVu().getTenDichVu(), d.getSoLuong(), d.getDonViTinh(), GiaoDienBaoGia.tien(d.getDonGia()), GiaoDienBaoGia.tien(d.getThanhTien()) });
        }
        dangVe = false; pnlTrangDong.capNhatDuLieu(trangDong, cacDong.size()); capNhatTong();
    }

    private void capNhatTong() {
        long tong = 0;
        for (ChiTietBaoGia d : cacDong) { if (dangNhapGia || duocChon.contains(d.getMaChiTiet())) { tong = Math.addExact(tong, d.getThanhTien()); } }
        lblTong.setText((dangNhapGia ? "Tổng báo giá: " : "Khách duyệt: ") + GiaoDienBaoGia.tien(tong));
    }

    private void luu() {
        btnLuu.setEnabled(false);
        try {
            int phut;
            try { phut = Integer.parseInt(txtThoiGian.getText().trim()); }
            catch (NumberFormatException ex) { txtThoiGian.requestFocusInWindow(); throw new IllegalArgumentException("Nhập thời gian dự kiến bằng số phút nguyên dương."); }
            BaoGia b = dao.luu(baoCao, daDoc, cacDong, phut);
            daDoc = b; cacDong.clear(); cacDong.addAll(b.getChiTiet()); duocChon.clear();
            for (ChiTietBaoGia d : cacDong) { duocChon.add(d.getMaChiTiet()); }
            dangNhapGia = false; coThayDoi = false; doiCheDo();
            lblHoSo.setText(b.getMaBaoGia() + " · " + b.getPhieuTiepNhan().getXe().getBienSo()); sauKhiLuu.run();
        } catch (SQLException | RuntimeException ex) { thongBao(ex.getMessage()); }
        finally { doiCheDo(); }
    }

    private void chot(boolean tuChoi) {
        if (tblDong.isEditing()) { tblDong.getCellEditor().stopCellEditing(); }
        if (JOptionPane.showConfirmDialog(this, tuChoi ? "Ghi nhận khách từ chối toàn bộ báo giá?" : "Chốt phạm vi khách đã duyệt, giữ vật tư và tự phân thợ? Không sửa lại sau khi chốt.",
                "Xác nhận với khách", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) { return; }
        btnChot.setEnabled(false); btnTuChoi.setEnabled(false); btnDieuChinh.setEnabled(false);
        try {
            List<String> ketQua = dao.chot(daDoc, Set.copyOf(duocChon), txaGhiChu.getText(), tuChoi);
            daDoc = dao.timTheoMa(daDoc.getMaBaoGia());
            cacDong.clear(); cacDong.addAll(daDoc.getChiTiet()); duocChon.clear();
            for (ChiTietBaoGia d : cacDong) { if (d.isDaChon()) { duocChon.add(d.getMaChiTiet()); } }
            dangNhapGia = false; coThayDoi = false; doiCheDo(); sauKhiLuu.run();
            JTextArea txa = new JTextArea(String.join("\n\n", ketQua), Math.min(12, ketQua.size() * 2), 65);
            txa.setEditable(false); txa.setLineWrap(true); txa.setWrapStyleWord(true);
            JOptionPane.showMessageDialog(this, GiaoDienBaoGia.cuon(txa), "Đã chốt · Kết quả tự phân công", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException | RuntimeException ex) { thongBao(ex.getMessage()); }
        finally { doiCheDo(); }
    }

    private void thongBao(String chu) { JOptionPane.showMessageDialog(this, chu, "Báo giá", JOptionPane.INFORMATION_MESSAGE); }
    private DefaultTableModel mau(String... cot) { return new DefaultTableModel(cot, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } }; }
    private JTable bang(DefaultTableModel mau) {
        JTable tbl = new JTable(mau); ThemeFlatLaf.chuanHoaBang(tbl); tbl.setAutoCreateRowSorter(true);
        tbl.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION); return tbl;
    }
}
