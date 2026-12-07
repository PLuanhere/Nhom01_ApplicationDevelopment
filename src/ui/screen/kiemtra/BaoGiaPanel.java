package ui.screen.kiemtra;

import dao.BaoGiaDAO;
import dao.KiemTraXeDAO;
import dao.PhatSinhDAO;
import entity.BaoCaoKiemTra;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoLeTan;
import entity.HoSoPhatSinh;
import entity.VatTuPhatSinh;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JPopupMenu;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import session.SessionNguoiDung;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import ui.component.TheBoGocPanel;
import ui.dialog.kiemtra.VatTuDichVuDialog;

/** Nhân viên kiểm tra lập phiên bản giá, ghi nhận khách duyệt và xem kết quả phân thợ. */
public class BaoGiaPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final BaoGiaDAO dao;
    private final Runnable sauKhiLuu;
    private final CardLayout boThe = new CardLayout();
    private final JPanel pnlThe = new JPanel(boThe);
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Mã phiếu / báo giá / biển số", 25);
    private final JLabel lblTrangThai = new JLabel("Chọn báo cáo kiểm tra đã hoàn tất hoặc một phiên bản báo giá.");
    private final JTabbedPane tabDanhSach = new JTabbedPane();
    private final DefaultTableModel mauCanCu = mau("Mã phiếu", "Biển số", "Khách hàng", "Kết luận kiểm tra");
    private final DefaultTableModel mauBaoGia = mau("Mã báo giá", "Phiếu", "Biển số", "Trạng thái", "Tổng tiền");
    private final DefaultTableModel mauPhatSinh = mau("Mã phát sinh", "Phiếu", "Hư hỏng", "Trạng thái", "Giá chưa VAT");
    private final JTable tblPhatSinh = bang(mauPhatSinh);
    private final dao.PhatSinhDAO phatSinhDAO;
    private List<entity.HoSoPhatSinh> phatSinh = new ArrayList<>();
    private final JTable tblCanCu = bang(mauCanCu);
    private final JTable tblBaoGia = bang(mauBaoGia);
    private final PhanTrangPanel pnlTrang = new PhanTrangPanel(13, "hồ sơ");
    private int trang = 1;
    private boolean dangChuyenDanhSach;
    private List<BaoCaoKiemTra> canCu = new ArrayList<>();
    private List<BaoGia> baoGia = new ArrayList<>();
    private BaoCaoKiemTra baoCao;
    private BaoGia daDoc;
    // Màn con dùng chính UI này, giữ nguyên bản nháp báo giá ở màn trước.
    private BaoGiaPanel pnlPhatSinhChiTiet;
    private HoSoPhatSinh phatSinhDangMo;
    private java.util.function.Consumer<Boolean> khiDongPhatSinh;
    private boolean dangNhapGia;
    private boolean coThayDoi;
    private final List<ChiTietBaoGia> cacDong = new ArrayList<>();
    // Bảng chính chỉ chiếu các dòng dịch vụ; dữ liệu lưu vẫn gồm công và vật tư.
    private final List<Integer> chiSoDichVu = new ArrayList<>();
    private final List<DichVu> danhSachDichVu = new ArrayList<>();
    private final JTextField txtTimDichVu = ThemeFlatLaf.taoOTimKiem("Tìm mã hoặc tên dịch vụ…", 22);
    private final DefaultListModel<DichVu> mauGoiYDichVu = new DefaultListModel<>();
    private final JList<DichVu> lstGoiYDichVu = new JList<>(mauGoiYDichVu);
    private final JPopupMenu pmnGoiYDichVu = new JPopupMenu();
    private final JScrollPane scrGoiYDichVu = new JScrollPane(lstGoiYDichVu);
    private final JLabel lblKetQuaDichVu = new JLabel();
    private final JButton btnVatTuChuaGan = ThemeFlatLaf.taoNutCanhBao("Vật tư chưa liên kết");
    private final JTextField txtThoiGian = ThemeFlatLaf.taoOThongTin("Phút", 6);
    private final JTextArea txaKetQuaKiemTra = new JTextArea(3, 40);
    private final JLabel lblHoSo = new JLabel("Chưa chọn hồ sơ");
    private final JLabel lblTong = new JLabel("Tổng tiền: 0 đ");
    private final JLabel lblBuoc = new JLabel();
    private final DefaultTableModel mauDong = new DefaultTableModel(new String[] { "Duyệt", "Mã dịch vụ", "Dịch vụ", "Thao tác", "SL", "ĐVT", "Giá công", "VAT công", "Tổng DV + VT" }, 0) {
        private static final long serialVersionUID = 1L;
        @Override public Class<?> getColumnClass(int col) {
            return col == 0 ? Boolean.class : col == 4 ? Double.class : Object.class;
        }
        @Override public boolean isCellEditable(int row, int col) {
            if (col == 3) return viTriDuLieu(row) >= 0;
            if (phatSinhDangMo != null) {
                return dangNhapGia && viTriDuLieu(row) >= 0 && col == 6;
            }
            return dangNhapGia ? col == 4 : daDoc != null
                    && "CHO_KHACH_DUYET".equals(daDoc.getTrangThai()) && col == 0;
        }
    };
    private final JTable tblDong = new JTable(mauDong) {
        private static final long serialVersionUID = 1L;
        @Override public java.awt.Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
            java.awt.Component o = super.prepareRenderer(renderer, row, column);
            if (!isRowSelected(row)) {
                o.setBackground(getBackground());
            }
            return o;
        }
        @Override public void doLayout() {
            super.doLayout();
            capNhatChieuCaoDong();
        }
        @Override protected void paintComponent(java.awt.Graphics g) {
            super.paintComponent(g);
            if (getRowCount() != 0) return;
            // Vẽ thông báo, không thêm dòng giả vào model hoặc chặn tương tác của bảng.
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            try {
                g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                java.awt.Rectangle vung = getVisibleRect();
                String tieuDe = "Chưa có dịch vụ";
                String huongDan = dangNhapGia ? "Tìm theo mã hoặc tên ở ô phía trên để thêm dịch vụ."
                        : "Báo giá này chưa có dịch vụ.";
                java.awt.FontMetrics chuDam = g2.getFontMetrics(ThemeFlatLaf.FONT_CHU_DAM);
                java.awt.FontMetrics chuThuong = g2.getFontMetrics(ThemeFlatLaf.FONT_CHU_THUONG);
                int cao = chuDam.getHeight() + 8 + chuThuong.getHeight();
                int y = vung.y + Math.max(0, (vung.height - cao) / 2);
                g2.setFont(ThemeFlatLaf.FONT_CHU_DAM);
                g2.setColor(ThemeFlatLaf.MAU_CHU_CHINH);
                g2.drawString(tieuDe, vung.x + (vung.width - chuDam.stringWidth(tieuDe)) / 2,
                        y + chuDam.getAscent());
                g2.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
                g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                g2.drawString(huongDan, vung.x + (vung.width - chuThuong.stringWidth(huongDan)) / 2,
                        y + chuDam.getHeight() + 8 + chuThuong.getAscent());
            } finally {
                g2.dispose();
            }
        }
    };
    private final Set<String> duocChon = new HashSet<>();
    private boolean dangVe;
    private final JPanel pnlCongCu = new JPanel(new BorderLayout());
    private final JPanel pnlNut = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));
    private final JButton btnLuu = ThemeFlatLaf.taoNutChinh("Lưu báo giá · trình bày cho khách");
    private final JButton btnChot = ThemeFlatLaf.taoNutChinh("Chốt phần đã chọn · tự phân thợ");
    private final JButton btnTuChoi = ThemeFlatLaf.taoNutCanhBao("Khách từ chối toàn bộ");
    private final JButton btnDieuChinh = ThemeFlatLaf.taoNutPhu("Tạo phiên bản điều chỉnh");
    private final JButton btnVe = ThemeFlatLaf.taoNutPhu("Quay lại danh sách");
    private JPanel pnlKetQuaKiemTra;
    private boolean dangMo;
    private final java.awt.event.AWTEventListener khiBamNgoaiO = suKien -> {
        if (!(suKien instanceof java.awt.event.MouseEvent chuot)
                || chuot.getID() != java.awt.event.MouseEvent.MOUSE_PRESSED
                || !isShowing() || !tblDong.isEditing()) {
            return;
        }
        java.awt.Component dich = chuot.getComponent();
        java.awt.Component oNhap = tblDong.getEditorComponent();
        if (SwingUtilities.getWindowAncestor(dich) == SwingUtilities.getWindowAncestor(this)
                && dich != oNhap && !SwingUtilities.isDescendingFrom(dich, oNhap)) {
            tblDong.getCellEditor().stopCellEditing();
        }
    };

    @Override
    public void addNotify() {
        super.addNotify();
        // JLabel và vùng trống không nhận focus; bắt click để kết thúc nhập cả ở các vùng này.
        java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(khiBamNgoaiO, java.awt.AWTEvent.MOUSE_EVENT_MASK);
    }

    @Override
    public void removeNotify() {
        java.awt.Toolkit.getDefaultToolkit().removeAWTEventListener(khiBamNgoaiO);
        super.removeNotify();
    }

    public BaoGiaPanel(Runnable sauKhiLuu) {
        this(sauKhiLuu, new BaoGiaDAO());
    }

    public BaoGiaPanel(Runnable sauKhiLuu, BaoGiaDAO dao) {
        this(sauKhiLuu, dao, new dao.PhatSinhDAO());
    }

    public BaoGiaPanel(Runnable sauKhiLuu, BaoGiaDAO dao, dao.PhatSinhDAO phatSinhDAO) {
        this.dao = java.util.Objects.requireNonNull(dao);
        this.phatSinhDAO = java.util.Objects.requireNonNull(phatSinhDAO);
        this.sauKhiLuu = sauKhiLuu;
        setLayout(new BorderLayout());
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        pnlThe.setOpaque(false);
        pnlThe.add(taoDanhSach(), "DS");
        pnlThe.add(taoChiTiet(), "CT");
        add(pnlThe);
        boThe.show(pnlThe, "DS");
        lstGoiYDichVu.setCellRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String chu = value instanceof DichVu d ? d.getMaDichVu() + " · " + d.getTenDichVu() : "Chọn dịch vụ";
                return super.getListCellRendererComponent(list, chu, index, selected, focus);
            }
        });
        lstGoiYDichVu.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        lstGoiYDichVu.setFixedCellHeight(38);
        lstGoiYDichVu.setFocusable(false);
        lstGoiYDichVu.setSelectionBackground(ThemeFlatLaf.MAU_CHINH_NHE);
        lstGoiYDichVu.setSelectionForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pmnGoiYDichVu.setFocusable(false);
        pmnGoiYDichVu.setLayout(new BorderLayout());
        pmnGoiYDichVu.add(scrGoiYDichVu, BorderLayout.CENTER);
        txtTimDichVu.setToolTipText("Tìm theo mã hoặc tên, có dấu hoặc không dấu; xóa từ khóa để xem tất cả.");
        txtTimDichVu.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { locDichVu(); hienGoiYDichVu(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { locDichVu(); hienGoiYDichVu(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { locDichVu(); hienGoiYDichVu(); }
        });
        txtTimDichVu.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { locDichVu(); hienGoiYDichVu(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                // Đóng gợi ý khi rời ô tìm; không tự thêm dòng đang được tô sáng.
                SwingUtilities.invokeLater(() -> {
                    if (!txtTimDichVu.hasFocus()) pmnGoiYDichVu.setVisible(false);
                });
            }
        });
        txtTimDichVu.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { hienGoiYDichVu(); }
        });
        txtTimDichVu.addActionListener(e -> {
            if (pmnGoiYDichVu.isVisible() && !lstGoiYDichVu.isSelectionEmpty()) themDichVu();
            else hienGoiYDichVu();
        });
        lstGoiYDichVu.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int i = lstGoiYDichVu.locationToIndex(e.getPoint());
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 1 && i >= 0
                        && lstGoiYDichVu.getCellBounds(i, i).contains(e.getPoint())) {
                    lstGoiYDichVu.setSelectedIndex(i);
                    themDichVu();
                }
            }
        });
        for (String phim : new String[] {"UP", "DOWN", "ESCAPE"}) {
            txtTimDichVu.getInputMap().put(KeyStroke.getKeyStroke(phim), "goiY-" + phim);
            txtTimDichVu.getActionMap().put("goiY-" + phim, new AbstractAction() {
                private static final long serialVersionUID = 1L;
                @Override public void actionPerformed(ActionEvent e) {
                    if ("ESCAPE".equals(phim)) {
                        pmnGoiYDichVu.setVisible(false);
                        lstGoiYDichVu.clearSelection();
                        return;
                    }
                    if (!pmnGoiYDichVu.isVisible()) hienGoiYDichVu();
                    if (!pmnGoiYDichVu.isVisible()) return;
                    int daChon = lstGoiYDichVu.getSelectedIndex();
                    int i = daChon < 0 ? ("DOWN".equals(phim) ? 0 : mauGoiYDichVu.size() - 1)
                            : daChon + ("DOWN".equals(phim) ? 1 : -1);
                    if (!mauGoiYDichVu.isEmpty()) {
                        i = Math.max(0, Math.min(i, mauGoiYDichVu.size() - 1));
                        lstGoiYDichVu.setSelectedIndex(i);
                        lstGoiYDichVu.ensureIndexIsVisible(i);
                    }
                }
            });
        }
        ThemeFlatLaf.chuanHoaBang(tblDong);
        tblDong.setFillsViewportHeight(true);
        tblDong.setAutoCreateRowSorter(true);
        // Duy trì thứ tự dịch vụ của chứng từ.
        javax.swing.table.TableRowSorter<?> sapXep = (javax.swing.table.TableRowSorter<?>) tblDong.getRowSorter();
        for (int i = 0; i < mauDong.getColumnCount(); i++) sapXep.setSortable(i, false);
        sapXep.setSortKeys(null);
        tblDong.getTableHeader().setToolTipText("Giá công chưa VAT; tổng gồm dịch vụ và vật tư sau VAT. Xem vật tư hoặc xóa dịch vụ trong cột Thao tác.");
        tblDong.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblDong.setCellSelectionEnabled(false);
        tblDong.setRowSelectionAllowed(true);
        tblDong.setColumnSelectionAllowed(false);
        tblDong.putClientProperty("Table.showCellFocusIndicator", Boolean.FALSE);
        tblDong.setRowHeight(54);
        // Cột ngắn không giãn chiếm chỗ của tên hạng mục và dịch vụ đi kèm.
        int[][] kichThuocCot = {{52, 52, 52}, {84, 100, 124}, {170, 300, Integer.MAX_VALUE},
                {230, 244, 266}, {88, 88, 88}, {46, 50, 50},
                {116, 142, 180}, {76, 76, 86}, {132, 150, 190}};
        for (int i = 0; i < kichThuocCot.length; i++) {
            TableColumn cot = tblDong.getColumnModel().getColumn(i);
            cot.setMinWidth(kichThuocCot[i][0]);
            cot.setPreferredWidth(kichThuocCot[i][1]);
            cot.setMaxWidth(kichThuocCot[i][2]);
        }
        tblDong.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tblDong.getColumnModel().getColumn(4).setCellEditor(new SuaSoLuong());
        tblDong.getColumnModel().getColumn(4).setCellRenderer(new SoLuongRenderer());
        tblDong.getColumnModel().getColumn(6).setCellEditor(new SuaDonGia());
        javax.swing.table.DefaultTableCellRenderer canPhai = new javax.swing.table.DefaultTableCellRenderer();
        canPhai.setHorizontalAlignment(JLabel.RIGHT);
        for (int i : new int[] {6, 7, 8}) tblDong.getColumnModel().getColumn(i).setCellRenderer(canPhai);
        tblDong.getColumnModel().getColumn(2).setCellRenderer(new NoiDungDongRenderer(true));
        tblDong.getColumnModel().getColumn(3).setCellRenderer(new ThaoTacDongRenderer());
        tblDong.getColumnModel().getColumn(3).setCellEditor(new ThaoTacDongEditor());
        // Không hiển thị cột Duyệt; giữ trạng thái trong model để bảo toàn dữ liệu chứng từ.
        tblDong.removeColumn(tblDong.getColumnModel().getColumn(0));
        // Đặt thao tác vật tư cuối hàng, sau tổng tiền; giữ nguyên chỉ số model/editor.
        tblDong.moveColumn(tblDong.convertColumnIndexToView(3), tblDong.getColumnCount() - 1);
        javax.swing.event.DocumentListener khiSua = new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) {
                thayDoi();
            }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) {
                thayDoi();
            }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) {
                thayDoi();
            }
            private void thayDoi() {
                if (!dangMo) {
                    coThayDoi = true;
                }
            }
        };
        txtThoiGian.getDocument().addDocumentListener(khiSua);
        mauDong.addTableModelListener(e -> {
            if (!dangVe && (e.getColumn() == 4 || e.getColumn() == 6) && e.getFirstRow() >= 0) {
                int dong = e.getFirstRow();
                int i = viTriDuLieu(dong);
                if (i >= 0) {
                    ChiTietBaoGia cu = cacDong.get(i);
                    if (e.getColumn() == 4) {
                        double soLuong = ((Number) mauDong.getValueAt(dong, 4)).doubleValue();
                        cacDong.set(i, voiSoLuong(cu, soLuong));
                    } else {
                        cacDong.set(i, voiDonGia(cu, utils.DinhDangUtil.docTien(mauDong.getValueAt(dong, 6).toString())));
                    }
                    dangVe = true;
                    if (e.getColumn() == 6) mauDong.setValueAt(GiaoDienBaoGia.tien(cacDong.get(i).getDonGia()), dong, 6);
                    mauDong.setValueAt(tongDichVu(cacDong.get(i)), dong, 8);
                    dangVe = false;
                    coThayDoi = true;
                    if (phatSinhDangMo == null) tinhThoiGian();
                    capNhatTong();
                }
            }
            if (!dangVe && e.getColumn() == 0 && e.getFirstRow() >= 0) {
                int i = viTriDuLieu(e.getFirstRow());
                if (i >= 0) {
                    ChiTietBaoGia dichVu = cacDong.get(i);
                    boolean chon = Boolean.TRUE.equals(mauDong.getValueAt(e.getFirstRow(), 0));
                    // Duyệt/bỏ dịch vụ áp dụng cả nhóm; dialog cho phép bỏ từng vật tư.
                    for (ChiTietBaoGia d : cacDong) {
                        if (dichVu.getDichVu().equals(d.getDichVu())) {
                            if (chon) duocChon.add(d.getMaChiTiet());
                            else duocChon.remove(d.getMaChiTiet());
                        }
                    }
                    dangVe = true;
                    mauDong.setValueAt(tomTatVatTu(dichVu), e.getFirstRow(), 3);
                    dangVe = false;
                    coThayDoi = true;
                    capNhatTong();
                }
            }
        });
    }

    // Đo theo chiều rộng thực tế sau co giãn; không cắt tên dài hoặc ảnh vật tư.
    private void capNhatChieuCaoDong() {
        if (dangVe) {
            return;
        }
        for (int row = 0; row < tblDong.getRowCount(); row++) {
            int cao = 54;
            for (int modelColumn : new int[] {2, 3}) {
                int column = tblDong.convertColumnIndexToView(modelColumn);
                java.awt.Component o = tblDong.prepareRenderer(tblDong.getCellRenderer(row, column), row, column);
                cao = Math.max(cao, o.getPreferredSize().height);
            }
            if (tblDong.getRowHeight(row) != cao) {
                tblDong.setRowHeight(row, cao);
            }
        }
    }

    /** Nút thao tác tại chỗ, giữ đúng dịch vụ ngay cả khi bảng đổi thứ tự hiển thị. */
    private class ThaoTacDongRenderer extends JPanel implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final JButton btnChiTiet = ThemeFlatLaf.taoNutPhu("Xem vật tư (0)");
        private final JButton btnXoa = ThemeFlatLaf.taoNutCanhBao("Xóa");

        ThaoTacDongRenderer() {
            super(new GridBagLayout());
            btnChiTiet.setMargin(new java.awt.Insets(5, 7, 5, 7));
            btnXoa.setMargin(new java.awt.Insets(5, 7, 5, 7));
            add(btnChiTiet);
            GridBagConstraints gc = new GridBagConstraints();
            gc.gridx = 1;
            gc.insets = new java.awt.Insets(0, 8, 0, 0);
            add(btnXoa, gc);
        }

        @Override public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            btnChiTiet.setText(value == null ? "Xem vật tư (0)" : value.toString());
            btnChiTiet.setToolTipText("Xem danh sách và thêm/chỉnh vật tư của dịch vụ trên dòng này");
            btnXoa.setVisible(dangNhapGia);
            btnXoa.setToolTipText("Xóa dịch vụ và vật tư đi kèm khỏi bản nháp báo giá");
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    private class ThaoTacDongEditor extends javax.swing.AbstractCellEditor implements javax.swing.table.TableCellEditor {
        private static final long serialVersionUID = 1L;
        private final JPanel pnlNut = new JPanel(new GridBagLayout());
        private final JButton btnChiTiet = ThemeFlatLaf.taoNutPhu("Xem vật tư (0)");
        private final JButton btnXoa = ThemeFlatLaf.taoNutCanhBao("Xóa");
        private ChiTietBaoGia dichVu;
        private Object giaTri;

        ThaoTacDongEditor() {
            btnChiTiet.setMargin(new java.awt.Insets(5, 7, 5, 7));
            btnChiTiet.setToolTipText("Xem danh sách và thêm/chỉnh vật tư của dịch vụ trên dòng này");
            btnXoa.setMargin(new java.awt.Insets(5, 7, 5, 7));
            btnXoa.setToolTipText("Xóa dịch vụ và vật tư đi kèm khỏi bản nháp báo giá");
            pnlNut.add(btnChiTiet);
            GridBagConstraints gc = new GridBagConstraints();
            gc.gridx = 1;
            gc.insets = new java.awt.Insets(0, 8, 0, 0);
            pnlNut.add(btnXoa, gc);
            btnChiTiet.addActionListener(e -> {
                ChiTietBaoGia dichVuMo = dichVu;
                fireEditingStopped();
                // Kết thúc editor trước khi mở modal để không giữ ô đang sửa phía sau dialog.
                SwingUtilities.invokeLater(() -> moVatTuDichVu(dichVuMo));
            });
            btnXoa.addActionListener(e -> {
                ChiTietBaoGia dichVuXoa = dichVu;
                btnXoa.setEnabled(false);
                fireEditingStopped();
                // Giữ đúng đối tượng dòng đã bấm, không phụ thuộc dòng đang được chọn.
                SwingUtilities.invokeLater(() -> xoaDichVu(dichVuXoa));
            });
        }

        @Override public java.awt.Component getTableCellEditorComponent(JTable table, Object value,
                boolean selected, int row, int column) {
            int i = viTriDuLieu(table.convertRowIndexToModel(row));
            dichVu = i < 0 ? null : cacDong.get(i);
            giaTri = value;
            btnChiTiet.setText(value == null ? "Xem vật tư (0)" : value.toString());
            btnXoa.setVisible(dangNhapGia);
            btnXoa.setEnabled(dangNhapGia && dichVu != null);
            pnlNut.setBackground(table.getSelectionBackground());
            return pnlNut;
        }

        @Override public Object getCellEditorValue() { return giaTri; }
    }

    private class NoiDungDongRenderer extends JPanel implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final JLabel lblAnh = new JLabel();
        private final JTextArea txaNoiDung = new JTextArea();
        private final boolean hienAnh;

        NoiDungDongRenderer(boolean hienAnh) {
            super(new BorderLayout(8, 0));
            this.hienAnh = hienAnh;
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            txaNoiDung.setLineWrap(true);
            txaNoiDung.setWrapStyleWord(true);
            txaNoiDung.setEditable(false);
            txaNoiDung.setOpaque(false);
            txaNoiDung.setBorder(null);
            add(lblAnh, BorderLayout.WEST);
            // Text giữ chiều cao theo nội dung, không bị kéo giãn và dính lên đầu ô.
            JPanel pnlChu = new JPanel(new GridBagLayout());
            pnlChu.setOpaque(false);
            GridBagConstraints gc = new GridBagConstraints();
            gc.weightx = 1;
            gc.weighty = 1;
            gc.fill = GridBagConstraints.HORIZONTAL;
            gc.anchor = GridBagConstraints.CENTER;
            pnlChu.add(txaNoiDung, gc);
            add(pnlChu, BorderLayout.CENTER);
        }

        @Override public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            String noiDung = value == null ? "" : value.toString();
            txaNoiDung.setText(noiDung);
            txaNoiDung.setFont(table.getFont());
            txaNoiDung.setForeground(selected ? table.getSelectionForeground() : table.getForeground());
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            setToolTipText(noiDung);
            int i = viTriDuLieu(table.convertRowIndexToModel(row));
            boolean vatTu = i >= 0 && cacDong.get(i).getPhuTung() != null;
            setBorder(BorderFactory.createEmptyBorder(6, hienAnh && vatTu ? 26 : 8, 6, 8));
            if (hienAnh && !vatTu) txaNoiDung.setFont(table.getFont().deriveFont(java.awt.Font.BOLD));
            entity.PhuTung p = hienAnh && i >= 0 ? cacDong.get(i).getPhuTung() : null;
            lblAnh.setIcon(p == null ? null : utils.HinhAnhUtil.taiAnhThuPhong(p.getDuongDanAnh(), 40, 40));
            lblAnh.setVisible(p != null);
            int rongChu = Math.max(1, table.getColumnModel().getColumn(column).getWidth()
                    - getInsets().left - getInsets().right - (p == null ? 0 : 48));
            txaNoiDung.setPreferredSize(null);
            txaNoiDung.setSize(rongChu, Integer.MAX_VALUE);
            int caoChu = txaNoiDung.getPreferredSize().height;
            txaNoiDung.setPreferredSize(new Dimension(rongChu, caoChu));
            setPreferredSize(new Dimension(0, Math.max(p == null ? 0 : 40, caoChu) + 12));
            return this;
        }
    }

    private JPanel taoDanhSach() {
        JPanel pnl = new JPanel(new BorderLayout(8, 12));
        pnl.setOpaque(false);
        JButton btnTim = ThemeFlatLaf.taoNutPhu("Tìm kiếm");
        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setOpaque(false);
        JLabel lblTen = new JLabel("Báo giá sửa chữa");
        lblTen.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        pnlDau.add(lblTen, BorderLayout.CENTER);
        pnl.add(pnlDau, BorderLayout.NORTH);
        tabDanhSach.addTab("Kiểm tra hoàn tất · chưa lập giá", GiaoDienBaoGia.cuon(tblCanCu));
        tabDanhSach.addTab("Báo giá & lịch sử phiên bản", GiaoDienBaoGia.cuon(tblBaoGia));
        tabDanhSach.addTab("Phát sinh trong sửa chữa", GiaoDienBaoGia.cuon(tblPhatSinh));
        TheBoGocPanel pnlKhungBang = new TheBoGocPanel(new BorderLayout(), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlKhungBang.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        JPanel pnlLoc = GiaoDienBaoGia.hang(txtTim, btnTim);
        pnlLoc.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        pnlKhungBang.add(pnlLoc, BorderLayout.NORTH);
        pnlKhungBang.add(tabDanhSach, BorderLayout.CENTER);
        JPanel pnlCuoi = new JPanel(new BorderLayout());
        pnlCuoi.setOpaque(false);
        lblTrangThai.setBorder(BorderFactory.createEmptyBorder(8, 13, 8, 13));
        pnlCuoi.add(lblTrangThai, BorderLayout.NORTH);
        pnlCuoi.add(pnlTrang, BorderLayout.SOUTH);
        pnlKhungBang.add(pnlCuoi, BorderLayout.SOUTH);
        pnl.add(pnlKhungBang, BorderLayout.CENTER);
        btnTim.addActionListener(e -> {
            trang = 1; lamMoi();
        });
        txtTim.addActionListener(e -> btnTim.doClick());
        tabDanhSach.addChangeListener(e -> {
            if (!dangChuyenDanhSach) {
                trang = 1; lamMoi();
            }
        });
        pnlTrang.datSuKienChuyenTrang(t -> {
            trang = t; lamMoi();
        });
        dangKyMoDong(tblCanCu);
        dangKyMoDong(tblBaoGia);
        dangKyMoDong(tblPhatSinh);
        return pnl;
    }

    private void dangKyMoDong(JTable bang) {
        bang.setToolTipText("Nhấp đúp một dòng hoặc chọn dòng rồi nhấn Enter để mở hồ sơ.");
        bang.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int dong = bang.rowAtPoint(e.getPoint());
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2 && dong >= 0) {
                    bang.setRowSelectionInterval(dong, dong);
                    moDongChon();
                }
            }
        });
        bang.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "moHoSo");
        bang.getActionMap().put("moHoSo", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override public void actionPerformed(ActionEvent e) {
                if (bang.getSelectedRow() >= 0) {
                    moDongChon();
                }
            }
        });
    }

    private JPanel taoChiTiet() {
        JPanel pnl = new JPanel(new BorderLayout(8, 10));
        pnl.setOpaque(false);
        btnVe.addActionListener(e -> {
            if (!coTheRoiMan()) {
                return;
            }
            if (khiDongPhatSinh != null) {
                khiDongPhatSinh.accept(false);
            } else {
                dangNhapGia = false; coThayDoi = false; boThe.show(pnlThe, "DS"); lamMoi();
            }
        });
        JPanel pnlDau = new JPanel(new BorderLayout(8, 6));
        pnlDau.setOpaque(false);
        JPanel pnlDieuHuong = new JPanel(new BorderLayout(12, 0));
        pnlDieuHuong.setOpaque(false);
        pnlDieuHuong.add(lblHoSo, BorderLayout.CENTER);
        pnlDieuHuong.add(btnVe, BorderLayout.EAST);
        pnlDau.add(pnlDieuHuong, BorderLayout.NORTH);
        txaKetQuaKiemTra.setEditable(false);
        txaKetQuaKiemTra.setLineWrap(true);
        txaKetQuaKiemTra.setWrapStyleWord(true);
        pnlKetQuaKiemTra = GiaoDienBaoGia.the("Kết quả kiểm tra · chỉ đọc", GiaoDienBaoGia.cuon(txaKetQuaKiemTra));
        pnlDau.add(pnlKetQuaKiemTra, BorderLayout.CENTER);
        pnlDau.add(lblBuoc, BorderLayout.SOUTH);
        pnl.add(pnlDau, BorderLayout.NORTH);
        JPanel pnlChon = new JPanel(new GridLayout(0, 1));
        pnlChon.setOpaque(false);
        JPanel pnlTimDichVu = new JPanel(new BorderLayout(8, 0));
        pnlTimDichVu.setOpaque(false);
        pnlTimDichVu.setBorder(BorderFactory.createEmptyBorder(4, 7, 4, 7));
        pnlTimDichVu.add(txtTimDichVu, BorderLayout.CENTER);
        pnlChon.add(pnlTimDichVu);
        JPanel pnlDichVuChon = new JPanel(new BorderLayout(8, 4));
        pnlDichVuChon.setOpaque(false);
        pnlDichVuChon.setBorder(BorderFactory.createEmptyBorder(4, 7, 4, 7));
        pnlDichVuChon.add(GiaoDienBaoGia.hang(new JLabel("Bấm Xem vật tư trên từng dòng dịch vụ để xem hoặc thêm vật tư."),
                btnVatTuChuaGan), BorderLayout.CENTER);
        pnlChon.add(GiaoDienBaoGia.hang(lblKetQuaDichVu, new JLabel("SL dịch vụ: − / + hoặc nhập trực tiếp")));
        pnlCongCu.setOpaque(false);
        pnlCongCu.add(pnlChon, BorderLayout.NORTH);
        // Xem vật tư vẫn khả dụng khi báo giá đã lưu/chỉ đọc.
        pnlCongCu.add(pnlDichVuChon, BorderLayout.SOUTH);
        JPanel pnlBang = new JPanel(new BorderLayout(0, 6));
        pnlBang.setOpaque(false);
        pnlBang.add(pnlCongCu, BorderLayout.NORTH);
        // Chi tiết một báo giá: bảng chiếm vùng còn lại, cuộn liên tục, không chia trang.
        JScrollPane scrDichVu = GiaoDienBaoGia.cuon(tblDong);
        scrDichVu.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN));
        scrDichVu.getViewport().setBackground(ThemeFlatLaf.MAU_NEN_THE);
        scrDichVu.setMinimumSize(new Dimension(0, 100));
        pnlBang.add(scrDichVu, BorderLayout.CENTER);
        pnl.add(GiaoDienBaoGia.the("Danh sách dịch vụ · vật tư được quản lý trong chi tiết từng dịch vụ", pnlBang), BorderLayout.CENTER);
        JPanel pnlDuoi = new JPanel(new BorderLayout(5, 5));
        pnlDuoi.setOpaque(false);
        JPanel pnlTong = new JPanel(new GridLayout(0, 1));
        pnlTong.setOpaque(false);
        pnlTong.add(GiaoDienBaoGia.hang(new JLabel("<html>Tổng thời gian dự kiến <font color='#DC2626'>*</font> (phút)</html>"), txtThoiGian));
        pnlTong.add(lblTong);
        pnlBang.add(pnlTong, BorderLayout.SOUTH);
        pnlNut.setOpaque(false);
        pnlNut.add(btnDieuChinh);
        pnlNut.add(btnTuChoi);
        pnlNut.add(btnLuu);
        pnlNut.add(btnChot);
        pnlDuoi.add(pnlNut, BorderLayout.SOUTH);
        pnl.add(pnlDuoi, BorderLayout.SOUTH);
        btnVatTuChuaGan.setVisible(false);
        btnVatTuChuaGan.addActionListener(e -> moVatTuChuaGan());
        btnLuu.addActionListener(e -> luu());
        btnChot.addActionListener(e -> chot(false));
        btnTuChoi.addActionListener(e -> chot(true));
        btnDieuChinh.addActionListener(e -> {
            dangNhapGia = true; coThayDoi = true; doiCheDo();
        });
        return pnl;
    }

    public boolean coTheRoiMan() {
        if (!xacNhanRoiMan()) return false;
        if (pnlPhatSinhChiTiet != null) {
            dongChiTietPhatSinh(false, null, false);
        }
        coThayDoi = false;
        dangNhapGia = false;
        boThe.show(pnlThe, "DS");
        return true;
    }

    private boolean xacNhanRoiMan() {
        if (pnlPhatSinhChiTiet != null && !pnlPhatSinhChiTiet.xacNhanRoiMan()) return false;
        if (!ketThucNhap()) {
            return false;
        }
        return !coThayDoi || xacNhanBoThayDoi();
    }

    protected boolean xacNhanBoThayDoi() {
        return JOptionPane.showConfirmDialog(this, "Bỏ các thay đổi báo giá chưa lưu?", "Báo giá chưa lưu",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    public void lamMoi() {
        if (dangNhapGia) {
            return;
        }
        try {
            if (tabDanhSach.getSelectedIndex() == 2) {
                int tong = phatSinhDAO.dem(txtTim.getText());
                trang = Math.min(trang, Math.max(1, (tong + 9) / 10));
                phatSinh = phatSinhDAO.danhSach(txtTim.getText(), trang);
                mauPhatSinh.setRowCount(0);
                for (entity.HoSoPhatSinh ps : phatSinh) {
                    mauPhatSinh.addRow(new Object[] { ps.maPhatSinh(), ps.phieu().getPhieuTiepNhan().getMaPhieu(), ps.moTa(), ps.tenTrangThai(), GiaoDienBaoGia.tien(ps.tongTien()) });
                }
                pnlTrang.capNhatDuLieu(trang, tong);
                lblTrangThai.setText(tong == 0 ? "Không có phát sinh thuộc hồ sơ bạn phụ trách." : "Nhấp đúp hoặc nhấn Enter để mở phát sinh; đề xuất chờ xử lý hiển thị trước.");
                return;
            }
            if (tabDanhSach.getSelectedIndex() == 0) {
                int tong = dao.demCanCu(txtTim.getText());
                trang = Math.min(trang, Math.max(1, (tong + 9) / 10));
                canCu = dao.layCanCu(txtTim.getText(), trang);
                mauCanCu.setRowCount(0);
                for (BaoCaoKiemTra b : canCu) {
                    mauCanCu.addRow(new Object[] { b.getPhieu().getMaPhieu(), b.getPhieu().getXe().getBienSo(), b.getPhieu().getKhachHang().getHoTen(), b.getHienTrang() });
                }
                pnlTrang.capNhatDuLieu(trang, tong);
                lblTrangThai.setText(tong == 0 ? "Chưa có kết quả kiểm tra hoàn tất phù hợp được phân công cho bạn." : "Nhấp đúp một báo cáo hoặc chọn dòng rồi nhấn Enter để lập báo giá.");
            } else {
                int tong = dao.demBaoGia(txtTim.getText());
                trang = Math.min(trang, Math.max(1, (tong + 9) / 10));
                baoGia = dao.timKiem(txtTim.getText(), trang);
                mauBaoGia.setRowCount(0);
                for (BaoGia b : baoGia) {
                    mauBaoGia.addRow(new Object[] { b.getMaBaoGia(), b.getPhieuTiepNhan().getMaPhieu(), b.getPhieuTiepNhan().getXe().getBienSo(), HoSoLeTan.tenTrangThai(b.getTrangThai()), GiaoDienBaoGia.tien(b.getTongTien()) });
                }
                pnlTrang.capNhatDuLieu(trang, tong);
                lblTrangThai.setText(tong == 0 ? "Không tìm thấy báo giá phù hợp." : "Nhấp đúp hoặc nhấn Enter để mở báo giá. Bản đã chốt giữ nguyên nội dung.");
            }
        } catch (SQLException | RuntimeException ex) {
            mauCanCu.setRowCount(0);
            mauBaoGia.setRowCount(0);
            lblTrangThai.setText("Không tải được dữ liệu: " + ex.getMessage());
        }
    }

    private void moDongChon() {
        if (tabDanhSach.getSelectedIndex() == 2) {
            int i = tblPhatSinh.getSelectedRow();
            if (i < 0) {
                thongBao("Chọn một đề xuất phát sinh.");
                return;
            }
            moPhatSinh(phatSinh.get(tblPhatSinh.convertRowIndexToModel(i)).maPhatSinh());
            return;
        }
        dangMo = true;
        try {
            if (tabDanhSach.getSelectedIndex() == 0) {
                int i = tblCanCu.getSelectedRow();
                if (i < 0) {
                    thongBao("Chọn một báo cáo kiểm tra.");
                    return;
                }
                baoCao = new KiemTraXeDAO().taiBaoCao(canCu.get(tblCanCu.convertRowIndexToModel(i)).getPhieu(), SessionNguoiDung.getMaNhanVien());
                daDoc = null;
                dangNhapGia = true;
            } else {
                int i = tblBaoGia.getSelectedRow();
                if (i < 0) {
                    thongBao("Chọn một phiên bản báo giá.");
                    return;
                }
                daDoc = dao.timTheoMa(baoGia.get(tblBaoGia.convertRowIndexToModel(i)).getMaBaoGia());
                baoCao = new KiemTraXeDAO().taiBaoCao(daDoc.getPhieuTiepNhan(), SessionNguoiDung.getMaNhanVien());
                dangNhapGia = false;
            }
            hienChiTiet();
        } catch (SQLException | RuntimeException ex) {
            thongBao(ex.getMessage());
        }
        finally {
            dangMo = false;
        }
    }

    /** Mở đúng hồ sơ, độc lập trang và bộ lọc đang chọn trên danh sách. */
    public boolean moTheoPhieu(String maPhieu) {
        if (maPhieu == null || maPhieu.isBlank()) {
            thongBao("Chưa có mã hồ sơ báo giá.");
            return false;
        }
        if (!coTheRoiMan()) {
            return false;
        }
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
        } finally {
            dangMo = false;
        }
    }

    public boolean moTuThongBao(String maLienKet) {
        try {
            return moTheoPhieu(dao.timPhieuTuLienKet(maLienKet));
        } catch (SQLException | RuntimeException ex) {
            thongBao(ex.getMessage());
            return false;
        }
    }

    public boolean moPhatSinh(String maLienKet) {
        if (!ketThucNhap()) {
            return false;
        }
        try {
            HoSoPhatSinh ps = phatSinhDAO.lay(maLienKet);
            BaoGiaPanel chiTiet = taoManHinhPhatSinh();
            chiTiet.napPhatSinh(ps);
            if (pnlPhatSinhChiTiet != null) {
                if (!pnlPhatSinhChiTiet.coTheRoiMan()) return false;
                dongChiTietPhatSinh(false, null, false);
            }
            boolean tuDanhSach = pnlThe.getComponent(0).isVisible();
            JTable bangCu = tabDanhSach.getSelectedIndex() == 0 ? tblCanCu
                    : tabDanhSach.getSelectedIndex() == 1 ? tblBaoGia : tblPhatSinh;
            Object maDongCu = bangCu.getSelectedRow() < 0 ? null : bangCu.getValueAt(bangCu.getSelectedRow(), 0);
            chiTiet.khiDongPhatSinh = daLuu -> dongChiTietPhatSinh(daLuu, maDongCu, tuDanhSach);
            chiTiet.btnVe.setText("Quay lại trang trước");
            chiTiet.setBorder(BorderFactory.createEmptyBorder());
            pnlPhatSinhChiTiet = chiTiet;
            pnlThe.add(chiTiet, "PS");
            boThe.show(pnlThe, "PS");
            return true;
        } catch (SQLException | RuntimeException ex) {
            thongBao(ex.getMessage());
            return false;
        }
    }

    protected BaoGiaPanel taoManHinhPhatSinh() {
        return new BaoGiaPanel(sauKhiLuu, dao, phatSinhDAO);
    }

    private void dongChiTietPhatSinh(boolean daLuu, Object maDongCu, boolean tuDanhSach) {
        if (pnlPhatSinhChiTiet == null) return;
        pnlThe.remove(pnlPhatSinhChiTiet);
        pnlPhatSinhChiTiet = null;
        boThe.show(pnlThe, tuDanhSach ? "DS" : "CT");
        if (tuDanhSach) {
            if (daLuu) lamMoi();
            JTable bangCu = tabDanhSach.getSelectedIndex() == 0 ? tblCanCu
                    : tabDanhSach.getSelectedIndex() == 1 ? tblBaoGia : tblPhatSinh;
            for (int dong = 0; maDongCu != null && dong < bangCu.getRowCount(); dong++) {
                if (maDongCu.equals(bangCu.getValueAt(dong, 0))) {
                    bangCu.setRowSelectionInterval(dong, dong);
                    bangCu.scrollRectToVisible(bangCu.getCellRect(dong, 0, true));
                    break;
                }
            }
            SwingUtilities.invokeLater(bangCu::requestFocusInWindow);
        }
        pnlThe.revalidate();
        pnlThe.repaint();
    }

    private void napPhatSinh(HoSoPhatSinh ps) throws SQLException {
        List<DichVu> dichVu = dao.layDichVu();
        String xuLy = phatSinhDAO.thongTinXuLy(ps.maPhatSinh());
        dangMo = true;
        try {
            phatSinhDangMo = ps;
            dangNhapGia = "CHO_KHACH_DUYET".equals(ps.trangThai());
            napDanhSachDichVu(dichVu);
            cacDong.clear();
            if (!("DA_DONG_Y".equals(ps.trangThai()) && !ps.daLienKet())) {
                if (ps.dichVu() != null) {
                    cacDong.add(new ChiTietBaoGia("PS-DV", null, ps.dichVu(), null, ps.dichVu().getTenDichVu(),
                            ps.dichVu().getDonViTinh(), 1, ps.giaCong(), true, dangNhapGia ? ps.dichVu().getThueSuatVAT() : 0L));
                }
                for (VatTuPhatSinh vt : ps.danhSachVatTu()) {
                    cacDong.add(new ChiTietBaoGia(null, null, ps.dichVu(), vt.phuTung(), vt.phuTung().getTenPhuTung(),
                            vt.phuTung().getDonViTinh(), vt.soLuong(), vt.donGia(), true, dangNhapGia ? vt.phuTung().getThueSuatVAT() : 0L));
                }
            }
            txtThoiGian.setText(String.valueOf(ps.soPhut() > 0 ? ps.soPhut() : 30));
            lblHoSo.setText("Báo giá phát sinh · " + ps.maPhatSinh() + " · " + ps.phieu().getPhieuTiepNhan().getMaPhieu());
            txaKetQuaKiemTra.setText("Hư hỏng: " + ps.moTa() + "\nĐề xuất: " + ps.deXuat()
                    + "\n" + xuLy + (ps.phanHoi() == null || ps.phanHoi().isBlank() ? "" : "\n" + ps.phanHoi())
                    + "\nGiá đã lưu chưa VAT: " + GiaoDienBaoGia.tien(ps.tongTien()) + " · " + ps.tenTrangThai()
                    + ("DA_DONG_Y".equals(ps.trangThai()) && !ps.daLienKet()
                            ? "\nBản cũ: giữ giá gộp, không suy diễn giá công/vật tư hoặc VAT." : ""));
            txaKetQuaKiemTra.setCaretPosition(0);
            // Dùng cùng thẻ thông tin, chỉ thay tiêu đề để không nhầm với kiểm tra ban đầu.
            ((JLabel) ((BorderLayout) pnlKetQuaKiemTra.getLayout()).getLayoutComponent(BorderLayout.NORTH))
                    .setText("Nội dung đề xuất phát sinh · chỉ đọc");
            coThayDoi = false;
            doiCheDo();
            boThe.show(pnlThe, "CT");
        } finally {
            dangMo = false;
        }
    }

    private void hienChiTiet() throws SQLException {
            cacDong.clear();
        duocChon.clear();
            if (daDoc != null) {
                cacDong.addAll(daDoc.getChiTiet());
                for (ChiTietBaoGia d : cacDong) {
                if (d.isDaChon()) {
                    duocChon.add(d.getMaChiTiet());
                }
            }
            }
        napDanhSachDichVu(dao.layDichVu());
            txtThoiGian.setText(daDoc == null ? "60" : String.valueOf(daDoc.getThoiGianDuKienPhut()));
            lblHoSo.setText(baoCao.getPhieu().getMaPhieu() + " · " + baoCao.getPhieu().getXe().getBienSo()
                    + " · " + baoCao.getPhieu().getKhachHang().getHoTen() + (daDoc == null ? " · Bản mới" : " · " + daDoc.getMaBaoGia()));
            StringBuilder noiDung = new StringBuilder(baoCao.getHienTrang());
            if (!baoCao.getKetLuanChung().isBlank()) {
                noiDung.append("\nKết luận kiểm tra: ").append(baoCao.getKetLuanChung());
            }
            for (entity.ChiTietKiemTra ct : baoCao.getHangMuc()) {
                String tt = ct.getTrangThai() == entity.ChiTietKiemTra.TrangThai.CAN_THAY ? "Cần thay"
                        : (ct.getTrangThai() == entity.ChiTietKiemTra.TrangThai.CAN_SUA ? "Cần sửa"
                                : (ct.getTrangThai() == entity.ChiTietKiemTra.TrangThai.CHUA_KIEM_TRA ? "Chưa kiểm tra" : "Bình thường"));
                noiDung.append("\n- ").append(ct.getTen()).append(" [").append(tt).append("]: ").append(ct.getGhiChu());
            }
            txaKetQuaKiemTra.setText(noiDung.toString());
        txaKetQuaKiemTra.setCaretPosition(0);
            coThayDoi = false;
        doiCheDo();
        veDong();
        boThe.show(pnlThe, "CT");
    }

    private void doiCheDo() {
        if (phatSinhDangMo != null) {
            boolean cho = "CHO_KHACH_DUYET".equals(phatSinhDangMo.trangThai());
            pnlCongCu.setVisible(true);
            ((BorderLayout) pnlCongCu.getLayout()).getLayoutComponent(BorderLayout.NORTH).setVisible(cho);
            btnLuu.setText("Lưu giá phát sinh");
            btnChot.setText("Ghi nhận khách đồng ý · tự phân thợ");
            btnTuChoi.setText("Khách từ chối phát sinh");
            btnDieuChinh.setVisible(false);
            for (JButton btn : new JButton[] {btnLuu, btnChot, btnTuChoi}) {
                btn.setVisible(cho);
                btn.setEnabled(cho);
            }
            txtThoiGian.setEditable(cho);
            txtTimDichVu.setEnabled(cho);
            lblBuoc.setText(cho ? "Một dịch vụ / đề xuất · sửa giá chưa VAT trong bảng; lưu trước khi chốt. VAT hiện tại chỉ là dự tính."
                    : "Chỉ đọc · " + phatSinhDangMo.tenTrangThai() + " · Đề xuất không lưu snapshot VAT; không tính lại tiền lịch sử.");
            veDong();
            return;
        }
        boolean cho = daDoc != null && "CHO_KHACH_DUYET".equals(daDoc.getTrangThai());
        pnlCongCu.setVisible(true);
        ((BorderLayout) pnlCongCu.getLayout()).getLayoutComponent(BorderLayout.NORTH).setVisible(dangNhapGia);
        btnLuu.setVisible(dangNhapGia);
        btnDieuChinh.setVisible(!dangNhapGia && cho);
        btnChot.setVisible(!dangNhapGia && cho);
        btnTuChoi.setVisible(!dangNhapGia && cho);
        btnLuu.setEnabled(dangNhapGia);
        btnDieuChinh.setEnabled(!dangNhapGia && cho);
        btnChot.setEnabled(!dangNhapGia && cho);
        btnTuChoi.setEnabled(!dangNhapGia && cho);
        txtThoiGian.setEditable(dangNhapGia);
        txtTimDichVu.setEnabled(dangNhapGia);
        lblBuoc.setText(dangNhapGia ? "Lưu tạo phiên bản mới · chưa giữ kho, chưa giao thợ. Vật tư phải gắn với dịch vụ."
                : cho ? "Kiểm tra dịch vụ và chi tiết vật tư trước khi chốt. Chốt sẽ giữ kho và tự phân thợ."
                : "Phiên bản chỉ đọc · " + HoSoLeTan.tenTrangThai(daDoc.getTrangThai()));
        veDong();
    }

    private void napDanhSachDichVu(List<DichVu> dichVu) {
        danhSachDichVu.clear();
        danhSachDichVu.addAll(dichVu);
        txtTimDichVu.setText("");
        pmnGoiYDichVu.setVisible(false);
        locDichVu();
    }

    private void locDichVu() {
        String tuKhoa = chuanHoaTimDichVu(txtTimDichVu.getText());
        Set<String> daThem = new HashSet<>();
        for (ChiTietBaoGia dong : cacDong) {
            if (dong.getPhuTung() == null && dong.getDichVu() != null) {
                daThem.add(dong.getDichVu().getMaDichVu());
            }
        }
        mauGoiYDichVu.clear();
        int conLai = 0;
        for (DichVu d : danhSachDichVu) {
            if (daThem.contains(d.getMaDichVu())) continue;
            conLai++;
            String noiDung = chuanHoaTimDichVu(d.getMaDichVu() + " " + d.getTenDichVu());
            if (!noiDung.contains(tuKhoa)) continue;
            mauGoiYDichVu.addElement(d);
        }
        // Từ khóa/dữ liệu thay đổi phải chọn lại; không tự chọn kết quả đầu tiên.
        lstGoiYDichVu.clearSelection();
        lblKetQuaDichVu.setText(conLai == 0 ? "Không còn dịch vụ chưa thêm."
                : mauGoiYDichVu.isEmpty() ? "Không tìm thấy dịch vụ phù hợp."
                : mauGoiYDichVu.size() + " / " + conLai + " dịch vụ chưa thêm · Bấm gợi ý để thêm, hoặc ↑/↓ rồi Enter");
        if (mauGoiYDichVu.isEmpty() || !dangNhapGia) pmnGoiYDichVu.setVisible(false);
    }

    private void hienGoiYDichVu() {
        if (!dangNhapGia || !txtTimDichVu.isEnabled() || !txtTimDichVu.hasFocus()
                || !txtTimDichVu.isShowing() || mauGoiYDichVu.isEmpty()) return;
        scrGoiYDichVu.setPreferredSize(new Dimension(Math.max(300, txtTimDichVu.getWidth() - 4),
                Math.min(6, mauGoiYDichVu.size()) * 38 + 4));
        if (pmnGoiYDichVu.isVisible()) pmnGoiYDichVu.pack();
        else pmnGoiYDichVu.show(txtTimDichVu, 0, txtTimDichVu.getHeight());
        if (!lstGoiYDichVu.isSelectionEmpty()) {
            lstGoiYDichVu.ensureIndexIsVisible(lstGoiYDichVu.getSelectedIndex());
        }
    }

    private static String chuanHoaTimDichVu(String chu) {
        return java.text.Normalizer.normalize(chu, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D')
                .toLowerCase(java.util.Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    private void themDichVu() {
        if (!dangNhapGia) return;
        if (!ketThucNhap()) {
            return;
        }
        try {
            DichVu d = lstGoiYDichVu.getSelectedValue();
            if (d == null) {
                thongBao("Chọn dịch vụ phù hợp; thử đổi hoặc xóa từ khóa tìm kiếm.");
                return;
            }
            if (phatSinhDangMo != null) {
                for (int i = 0; i < cacDong.size(); i++) {
                    ChiTietBaoGia cu = cacDong.get(i);
                    if (cu.getPhuTung() == null) {
                        if (d.equals(cu.getDichVu())) {
                            hienVaChonDong(cu);
                            return;
                        }
                        ChiTietBaoGia moi = new ChiTietBaoGia("PS-DV", null, d, null, d.getTenDichVu(),
                                d.getDonViTinh(), 1, d.getDonGia(), true, d.getThueSuatVAT());
                        cacDong.set(i, moi);
                        for (int j = 0; j < cacDong.size(); j++) {
                            ChiTietBaoGia vt = cacDong.get(j);
                            if (vt.getPhuTung() != null) {
                                cacDong.set(j, new ChiTietBaoGia(vt.getMaChiTiet(), null, d, vt.getPhuTung(),
                                        vt.getTenHangMuc(), vt.getDonViTinh(), vt.getSoLuong(), vt.getDonGia(), true, vt.getThueSuatVAT()));
                            }
                        }
                        txtThoiGian.setText(String.valueOf(Math.max(1, d.getThoiGianDuKienPhut())));
                        coThayDoi = true;
                        hienVaChonDong(moi);
                        pmnGoiYDichVu.setVisible(false);
                        return;
                    }
                }
            }
            for (ChiTietBaoGia ct : cacDong) {
                if (ct.getPhuTung() == null && d.equals(ct.getDichVu())) {
                    hienVaChonDong(ct);
                    thongBao("Dịch vụ đã có. Đã chọn dòng dịch vụ để thêm vật tư hoặc chỉnh số lượng.");
                    return;
                }
            }
            ChiTietBaoGia moi = new ChiTietBaoGia(null, null, d, null, d.getTenDichVu(), d.getDonViTinh(), 1, d.getDonGia(), true,
                    d.getThueSuatVAT());
            cacDong.add(moi);
            coThayDoi = true;
            if (phatSinhDangMo != null) txtThoiGian.setText(String.valueOf(Math.max(1, d.getThoiGianDuKienPhut())));
            tinhThoiGian();
            hienVaChonDong(moi);
            pmnGoiYDichVu.setVisible(false);
        } catch (RuntimeException ex) {
            thongBao(ex.getMessage());
        }
    }

    private boolean dangDuyet() {
        return phatSinhDangMo == null && !dangNhapGia && daDoc != null
                && "CHO_KHACH_DUYET".equals(daDoc.getTrangThai());
    }

    private List<ChiTietBaoGia> vatTuCuaDichVu(ChiTietBaoGia dichVu) {
        List<ChiTietBaoGia> ketQua = new ArrayList<>();
        for (ChiTietBaoGia d : cacDong) {
            if (d.getPhuTung() != null && dichVu.getDichVu().equals(d.getDichVu())) ketQua.add(d);
        }
        return ketQua;
    }

    private void moVatTuDichVu(ChiTietBaoGia dichVu) {
        if (!ketThucNhap()) return;
        if (dichVu == null || !cacDong.contains(dichVu)) {
            thongBao("Dịch vụ không còn trong báo giá. Vui lòng mở lại chi tiết.");
            return;
        }
        try {
            VatTuDichVuDialog win = new VatTuDichVuDialog(SwingUtilities.getWindowAncestor(this), dichVu,
                    vatTuCuaDichVu(dichVu), dangNhapGia, dangDuyet(), phatSinhDangMo != null,
                    duocChon.contains(dichVu.getMaChiTiet()), duocChon);
            win.setVisible(true);
            List<ChiTietBaoGia> ketQua = win.getKetQua();
            if (ketQua == null) return; // Hủy/đóng không đụng vào bản nháp phía sau.
            if (dangNhapGia) {
                List<ChiTietBaoGia> moi = new ArrayList<>(cacDong);
                moi.removeIf(d -> d.getPhuTung() != null && dichVu.getDichVu().equals(d.getDichVu()));
                moi.addAll(ketQua);
                GiaoDienBaoGia.tongTien(moi); // Chặn tràn tổng trước khi áp dụng toàn bộ.
                cacDong.clear();
                cacDong.addAll(moi);
            } else if (dangDuyet()) {
                for (ChiTietBaoGia d : ketQua) {
                    if (d.isDaChon()) duocChon.add(d.getMaChiTiet());
                    else duocChon.remove(d.getMaChiTiet());
                }
            }
            coThayDoi = true;
            hienVaChonDong(dichVu);
        } catch (RuntimeException ex) {
            thongBao(ex.getMessage());
        }
    }

    private List<ChiTietBaoGia> vatTuChuaGan() {
        List<ChiTietBaoGia> ketQua = new ArrayList<>();
        for (ChiTietBaoGia d : cacDong) {
            if (d.getPhuTung() == null) continue;
            boolean coCha = false;
            for (int i : chiSoDichVu) {
                if (java.util.Objects.equals(cacDong.get(i).getDichVu(), d.getDichVu())) {
                    coCha = true;
                    break;
                }
            }
            if (!coCha) ketQua.add(d);
        }
        return ketQua;
    }

    private void moVatTuChuaGan() {
        // Giữ khả năng tra cứu vật tư legacy, không tự gán chúng sang dịch vụ khác.
        VatTuDichVuDialog win = new VatTuDichVuDialog(SwingUtilities.getWindowAncestor(this), null,
                vatTuChuaGan(), false, false, phatSinhDangMo != null, false, duocChon);
        win.setVisible(true);
    }

    // Nhóm ổn định theo mã dịch vụ, không tạo lại snapshot hoặc bỏ các dòng legacy chưa liên kết.
    private void nhomDongTheoDichVu() {
        List<ChiTietBaoGia> daNhom = new ArrayList<>();
        Set<String> daGanVatTu = new HashSet<>();
        for (ChiTietBaoGia dichVu : cacDong) {
            if (dichVu.getPhuTung() != null) continue;
            daNhom.add(dichVu);
            if (dichVu.getDichVu() == null || !daGanVatTu.add(dichVu.getDichVu().getMaDichVu())) continue;
            for (ChiTietBaoGia vatTu : cacDong) {
                if (vatTu.getPhuTung() != null && dichVu.getDichVu().equals(vatTu.getDichVu())) daNhom.add(vatTu);
            }
        }
        for (ChiTietBaoGia vatTu : cacDong) {
            if (vatTu.getPhuTung() != null && (vatTu.getDichVu() == null
                    || !daGanVatTu.contains(vatTu.getDichVu().getMaDichVu()))) daNhom.add(vatTu);
        }
        cacDong.clear();
        cacDong.addAll(daNhom);
    }

    private String tomTatVatTu(ChiTietBaoGia dong) {
        List<ChiTietBaoGia> vatTu = vatTuCuaDichVu(dong);
        return "Xem vật tư (" + vatTu.size() + ")";
    }

    private String tongDichVu(ChiTietBaoGia dong) {
        if (phatSinhDangMo != null && !dangNhapGia) return "—";
        long tong = dong.getThanhTien();
        for (ChiTietBaoGia d : vatTuCuaDichVu(dong)) tong = Math.addExact(tong, d.getThanhTien());
        return GiaoDienBaoGia.tien(tong);
    }

    private void capNhatChiSoDichVu() {
        chiSoDichVu.clear();
        for (int i = 0; i < cacDong.size(); i++) {
            if (cacDong.get(i).getPhuTung() == null) chiSoDichVu.add(i);
        }
    }

    private int viTriDuLieu(int dongMoHinh) {
        return dongMoHinh < 0 || dongMoHinh >= chiSoDichVu.size() ? -1 : chiSoDichVu.get(dongMoHinh);
    }

    private void hienVaChonDong(ChiTietBaoGia dong) {
        nhomDongTheoDichVu();
        capNhatChiSoDichVu();
        if (dong.getPhuTung() != null) {
            for (int i : chiSoDichVu) {
                if (java.util.Objects.equals(dong.getDichVu(), cacDong.get(i).getDichVu())) {
                    dong = cacDong.get(i);
                    break;
                }
            }
        }
        int i = chiSoDichVu.indexOf(cacDong.indexOf(dong));
        if (i < 0) return;
        veDong();
        chonDong(i);
    }

    private int viTriDong() {
        int i = tblDong.getSelectedRow();
        return i < 0 ? -1 : viTriDuLieu(tblDong.convertRowIndexToModel(i));
    }

    private void xoaDichVu(ChiTietBaoGia dichVu) {
        if (!dangNhapGia) return;
        if (!ketThucNhap() || dichVu == null || !cacDong.contains(dichVu) || dichVu.getPhuTung() != null) return;
        int soVatTu = vatTuCuaDichVu(dichVu).size();
        Object[] luaChon = {"Giữ lại", "Xóa dịch vụ"};
        int chon = JOptionPane.showOptionDialog(this,
                "Xóa dịch vụ “" + dichVu.getTenHangMuc() + "”"
                        + (soVatTu > 0 ? " và " + soVatTu + " dòng vật tư đi kèm" : "")
                        + " khỏi bản nháp báo giá?\nThay đổi chỉ được lưu khi bạn lưu báo giá.",
                "Xóa dịch vụ", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, luaChon, luaChon[0]);
        if (chon != 1 || !dangNhapGia || !cacDong.contains(dichVu)) return;
        cacDong.removeIf(ct -> dichVu.getDichVu().equals(ct.getDichVu()));
        coThayDoi = true;
        tinhThoiGian();
        veDong();
    }

    private void tinhThoiGian() {
        // Phát sinh có thời gian thỏa thuận riêng; đổi vật tư không ghi đè nó.
        if (phatSinhDangMo != null) return;
        long tong = 0;
        for (ChiTietBaoGia d : cacDong) {
            if (d.getPhuTung() == null) {
                tong += (long) Math.ceil(d.getSoLuong() * d.getDichVu().getThoiGianDuKienPhut());
            }
        }
        txtThoiGian.setText(String.valueOf(Math.max(1, tong)));
    }

    private void veDong() {
        nhomDongTheoDichVu();
        capNhatChiSoDichVu();
        dangVe = true;
        tblDong.clearSelection();
        // Xóa chiều cao theo dòng cũ trước khi sorter nhận dữ liệu mới.
        tblDong.setRowHeight(54);
        // Cập nhật toàn bộ dịch vụ bằng một sự kiện, không cắt danh sách theo trang.
        mauDong.getDataVector().clear();
        for (int chiSo : chiSoDichVu) {
            ChiTietBaoGia d = cacDong.get(chiSo);
            mauDong.getDataVector().add(new java.util.Vector<>(java.util.Arrays.asList(
                    phatSinhDangMo != null ? !"TU_CHOI".equals(phatSinhDangMo.trangThai())
                            : dangNhapGia || duocChon.contains(d.getMaChiTiet()), d.getDichVu().getMaDichVu(), d.getTenHangMuc(),
                    tomTatVatTu(d), d.getSoLuong(), d.getDonViTinh(),
                    GiaoDienBaoGia.tien(d.getDonGia()),
                    phatSinhDangMo != null && !dangNhapGia ? "—" : GiaoDienBaoGia.thueSuat(d.getThueSuatVAT()),
                    tongDichVu(d))));
        }
        mauDong.fireTableDataChanged();
        dangVe = false;
        int chuaGan = vatTuChuaGan().size();
        btnVatTuChuaGan.setVisible(chuaGan > 0);
        btnVatTuChuaGan.setText("Vật tư chưa liên kết (" + chuaGan + ")");
        locDichVu();
        capNhatTong();
    }

    private void capNhatTong() {
        if (phatSinhDangMo != null) {
            lblTong.setText(dangNhapGia ? "Dự tính theo VAT danh mục hiện tại · " + GiaoDienBaoGia.tongTien(cacDong)
                    : "Giá đã lưu chưa VAT: " + GiaoDienBaoGia.tien(phatSinhDangMo.tongTien())
                            + " · Không có snapshot VAT; hóa đơn chốt VAT độc lập.");
            return;
        }
        List<ChiTietBaoGia> dongChon = new ArrayList<>();
        for (ChiTietBaoGia d : cacDong) {
            if (dangNhapGia || duocChon.contains(d.getMaChiTiet())) {
                dongChon.add(d);
            }
        }
        lblTong.setText((dangNhapGia ? "Báo giá · " : "Khách duyệt · ") + GiaoDienBaoGia.tongTien(dongChon));
    }

    private void luu() {
        if (phatSinhDangMo != null) {
            luuPhatSinh();
            return;
        }
        if (!ketThucNhap()) {
            return;
        }
        btnLuu.setEnabled(false);
        try {
            if (!kiemTraTonTruocLuu()) {
                return;
            }
            int phut;
            try {
                phut = Integer.parseInt(txtThoiGian.getText().trim());
            }
            catch (NumberFormatException ex) {
                txtThoiGian.requestFocusInWindow();
                throw new IllegalArgumentException("Nhập thời gian dự kiến bằng số phút nguyên dương.");
            }
            BaoGia b = dao.luu(baoCao, daDoc, cacDong, phut);
            daDoc = b;
            cacDong.clear();
            cacDong.addAll(b.getChiTiet());
            duocChon.clear();
            for (ChiTietBaoGia d : cacDong) {
                duocChon.add(d.getMaChiTiet());
            }
            dangNhapGia = false;
            coThayDoi = false;
            doiCheDo();
            lblHoSo.setText(b.getMaBaoGia() + " · " + b.getPhieuTiepNhan().getXe().getBienSo());
            sauKhiLuu.run();
            veDanhSachSauLuu(b.getMaBaoGia());
        } catch (BaoGiaDAO.TonKhoThayDoiException ex) {
            try {
                if (kiemTraTonTruocLuu()) {
                    thongBao(ex.getMessage());
                }
            } catch (SQLException loiDoc) {
                thongBao(loiDoc.getMessage());
            }
        } catch (SQLException | RuntimeException ex) {
            thongBao(ex.getMessage());
        }
        finally {
            btnLuu.setEnabled(dangNhapGia);
        }
    }

    private void veDanhSachSauLuu(String maBaoGia) {
        // Tìm theo mã vừa lưu để không bị bộ lọc/trang cũ che khuất.
        txtTim.setText(maBaoGia);
        trang = 1;
        dangChuyenDanhSach = true;
        try {
            tabDanhSach.setSelectedIndex(1);
        } finally {
            dangChuyenDanhSach = false;
        }
        boThe.show(pnlThe, "DS");
        lamMoi();
        for (int dong = 0; dong < mauBaoGia.getRowCount(); dong++) {
            if (!maBaoGia.equals(mauBaoGia.getValueAt(dong, 0))) {
                continue;
            }
            int dongHienThi = tblBaoGia.convertRowIndexToView(dong);
            if (dongHienThi < 0) {
                return;
            }
            tblBaoGia.setRowSelectionInterval(dongHienThi, dongHienThi);
            tblBaoGia.scrollRectToVisible(tblBaoGia.getCellRect(dongHienThi, 0, true));
            lblTrangThai.setText("Đã lưu " + maBaoGia + ". Nhấn Enter hoặc nhấp đúp dòng đang chọn để mở báo giá.");
            // Chờ CardLayout bố trí xong rồi mới cuộn và chuyển focus bàn phím.
            SwingUtilities.invokeLater(() -> {
                int chon = tblBaoGia.getSelectedRow();
                if (tabDanhSach.getSelectedIndex() == 1 && tblBaoGia.isShowing() && chon >= 0
                        && maBaoGia.equals(tblBaoGia.getValueAt(chon, 0))) {
                    tblBaoGia.scrollRectToVisible(tblBaoGia.getCellRect(chon, 0, true));
                    tblBaoGia.requestFocusInWindow();
                }
            });
            return;
        }
        // Giữ thông báo lỗi tải dữ liệu của lamMoi(), không báo đã focus khi không có dòng.
    }

    private void chot(boolean tuChoi) {
        if (phatSinhDangMo != null) {
            chotPhatSinh(tuChoi);
            return;
        }
        if (!ketThucNhap()) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, tuChoi ? "Ghi nhận khách từ chối toàn bộ báo giá?" : "Chốt phạm vi khách đã duyệt, giữ vật tư và tự phân thợ? Không sửa lại sau khi chốt.",
                "Xác nhận với khách", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        btnChot.setEnabled(false);
        btnTuChoi.setEnabled(false);
        btnDieuChinh.setEnabled(false);
        try {
            List<String> ketQua = dao.chot(daDoc, Set.copyOf(duocChon), daDoc.getGhiChuKhach(), tuChoi);
            daDoc = dao.timTheoMa(daDoc.getMaBaoGia());
            cacDong.clear();
            cacDong.addAll(daDoc.getChiTiet());
            duocChon.clear();
            for (ChiTietBaoGia d : cacDong) {
                if (d.isDaChon()) {
                    duocChon.add(d.getMaChiTiet());
                }
            }
            dangNhapGia = false;
            coThayDoi = false;
            doiCheDo();
            sauKhiLuu.run();
            JTextArea txa = new JTextArea(String.join("\n\n", ketQua), Math.min(12, ketQua.size() * 2), 65);
            txa.setEditable(false);
            txa.setLineWrap(true);
            txa.setWrapStyleWord(true);
            JOptionPane.showMessageDialog(this, GiaoDienBaoGia.cuon(txa), "Đã chốt · Kết quả tự phân công", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException | RuntimeException ex) {
            thongBao(ex.getMessage());
        }
        finally {
            doiCheDo();
        }
    }

    private record GiaPhatSinh(DichVu dichVu, List<VatTuPhatSinh> vatTu, long tienCong, int phut) { }

    private GiaPhatSinh docGiaPhatSinh() {
        List<ChiTietBaoGia> dichVu = cacDong.stream().filter(d -> d.getPhuTung() == null).toList();
        if (dichVu.size() != 1 || dichVu.get(0).getSoLuong() != 1) {
            throw new IllegalArgumentException("Phát sinh cần đúng một dịch vụ với số lượng 1.");
        }
        ChiTietBaoGia cong = dichVu.get(0);
        List<VatTuPhatSinh> vatTu = new ArrayList<>();
        for (ChiTietBaoGia d : cacDong) {
            if (d.getPhuTung() != null) {
                if (!java.util.Objects.equals(d.getDichVu(), cong.getDichVu())) {
                    throw new IllegalArgumentException("Vật tư phải đi kèm dịch vụ phát sinh đã chọn.");
                }
                vatTu.add(new VatTuPhatSinh(d.getPhuTung(), d.getSoLuong(), d.getDonGia()));
            }
        }
        int phut;
        try {
            phut = Integer.parseInt(txtThoiGian.getText().trim());
        } catch (NumberFormatException ex) {
            txtThoiGian.requestFocusInWindow();
            throw new IllegalArgumentException("Nhập thời gian thêm bằng số phút nguyên dương.");
        }
        PhatSinhDAO.kiemTraGia(cong.getDichVu(), vatTu, cong.getDonGia(), phut);
        return new GiaPhatSinh(cong.getDichVu(), List.copyOf(vatTu), cong.getDonGia(), phut);
    }

    private void luuPhatSinh() {
        if (!dangNhapGia || !btnLuu.isEnabled() || !ketThucNhap()) return;
        khoaPhatSinh(true);
        try {
            GiaPhatSinh gia = docGiaPhatSinh();
            if (!kiemTraTonTruocLuu()) return;
            phatSinhDAO.luuGia(phatSinhDangMo, gia.dichVu(), gia.vatTu(), gia.tienCong(), gia.phut());
            coThayDoi = false;
            sauKhiLuu.run();
            khiDongPhatSinh.accept(true);
        } catch (SQLException | RuntimeException ex) {
            thongBao(ex.getMessage());
        } finally {
            khoaPhatSinh(false);
        }
    }

    private void chotPhatSinh(boolean tuChoi) {
        if (!dangNhapGia || !(tuChoi ? btnTuChoi : btnChot).isEnabled() || !ketThucNhap()) return;
        khoaPhatSinh(true);
        try {
            if (!tuChoi) {
                GiaPhatSinh gia = docGiaPhatSinh();
                if (!java.util.Objects.equals(gia.dichVu(), phatSinhDangMo.dichVu())
                        || gia.tienCong() != phatSinhDangMo.giaCong() || gia.phut() != phatSinhDangMo.soPhut()
                        || gia.vatTu().size() != phatSinhDangMo.danhSachVatTu().size()
                        || !new HashSet<>(gia.vatTu()).equals(new HashSet<>(phatSinhDangMo.danhSachVatTu()))) {
                    thongBao("Lưu giá đang nhập trước khi ghi nhận khách đồng ý.");
                    return;
                }
            }
            String cauHoi = tuChoi ? "Ghi nhận khách từ chối toàn bộ phát sinh?"
                    : "Khách đồng ý giá phát sinh đã lưu chưa VAT: " + GiaoDienBaoGia.tien(phatSinhDangMo.tongTien())
                            + "\n" + lblTong.getText() + "\nVAT hóa đơn được rà soát độc lập khi lập."
                            + "\nHệ thống sẽ giữ vật tư và tự phân thợ. Báo giá gốc được giữ nguyên. Tiếp tục?";
            if (!xacNhanPhatSinh(cauHoi)) return;
            String ketQua = phatSinhDAO.quyetDinh(phatSinhDangMo, !tuChoi, "");
            coThayDoi = false;
            sauKhiLuu.run();
            thongBao(ketQua);
            khiDongPhatSinh.accept(true);
        } catch (SQLException | RuntimeException ex) {
            thongBao(ex.getMessage());
        } finally {
            khoaPhatSinh(false);
        }
    }

    protected boolean xacNhanPhatSinh(String noiDung) {
        return JOptionPane.showConfirmDialog(this, noiDung, "Xác nhận phát sinh", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    private void khoaPhatSinh(boolean khoa) {
        boolean cho = !khoa && dangNhapGia;
        btnLuu.setEnabled(cho);
        btnChot.setEnabled(cho);
        btnTuChoi.setEnabled(cho);
    }

    private ChiTietBaoGia voiDonGia(ChiTietBaoGia d, long donGia) {
        return new ChiTietBaoGia(d.getMaChiTiet(), d.getBaoGia(), d.getDichVu(), d.getPhuTung(),
                d.getTenHangMuc(), d.getDonViTinh(), d.getSoLuong(), donGia, d.isDaChon(), d.getThueSuatVAT());
    }

    private class SuaDonGia extends javax.swing.DefaultCellEditor {
        private static final long serialVersionUID = 1L;
        private ChiTietBaoGia dong;

        SuaDonGia() { super(new JTextField()); }

        @Override public java.awt.Component getTableCellEditorComponent(JTable table, Object value,
                boolean selected, int row, int column) {
            dong = cacDong.get(viTriDuLieu(table.convertRowIndexToModel(row)));
            JTextField txt = (JTextField) super.getTableCellEditorComponent(table, String.valueOf(dong.getDonGia()), selected, row, column);
            txt.setHorizontalAlignment(JTextField.RIGHT);
            txt.setBorder(javax.swing.UIManager.getBorder("TextField.border"));
            txt.selectAll();
            return txt;
        }

        @Override public boolean stopCellEditing() {
            JTextField txt = (JTextField) getComponent();
            try {
                long gia = utils.DinhDangUtil.docTien(txt.getText());
                if (dong.getPhuTung() != null && gia <= 0) throw new IllegalArgumentException();
                voiDonGia(dong, gia);
                return super.stopCellEditing();
            } catch (IllegalArgumentException | ArithmeticException ex) {
                txt.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_DO_DAM));
                txt.setToolTipText("Nhập tiền nguyên không âm; giá vật tư phải lớn hơn 0 và không vượt giới hạn tiền.");
                txt.requestFocusInWindow();
                return false;
            }
        }
    }

    private ChiTietBaoGia voiSoLuong(ChiTietBaoGia d, double soLuong) {
        return new ChiTietBaoGia(d.getMaChiTiet(), d.getBaoGia(), d.getDichVu(), d.getPhuTung(),
                d.getTenHangMuc(), d.getDonViTinh(), soLuong, d.getDonGia(), d.isDaChon(), d.getThueSuatVAT());
    }

    private boolean ketThucNhap() {
        return !tblDong.isEditing() || tblDong.getCellEditor().stopCellEditing();
    }

    /** Tổng nhu cầu cùng mã vật tư phải dùng chung một lượng tồn khả dụng. */
    private boolean kiemTraTonTruocLuu() throws SQLException {
        nhomDongTheoDichVu();
        java.util.Map<String, Double> conLai = dao.layTonKhaDung(cacDong);
        for (int i = 0; i < cacDong.size(); i++) {
            ChiTietBaoGia d = cacDong.get(i);
            if (d.getPhuTung() == null) {
                continue;
            }
            String ma = d.getPhuTung().getMaPhuTung();
            double toiDa = Math.max(0, conLai.getOrDefault(ma, 0.0));
            if (!"lít".equals(d.getDonViTinh())) {
                toiDa = Math.floor(toiDa);
            }
            if (d.getSoLuong() > toiDa + 0.000001) {
                if (toiDa > 0) {
                    cacDong.set(i, voiSoLuong(d, toiDa));
                } else {
                    // Không tạo dòng số lượng 0 khi kho không còn cấp được vật tư này.
                    cacDong.remove(i);
                }
                coThayDoi = true;
                veDong();
                for (int chiSo : chiSoDichVu) {
                    ChiTietBaoGia cha = cacDong.get(chiSo);
                    if (java.util.Objects.equals(cha.getDichVu(), d.getDichVu())) {
                        hienVaChonDong(cha);
                        break;
                    }
                }
                thongBao(d.getTenHangMuc() + ": kho chỉ còn cấp được " + toiDa + " " + d.getDonViTinh()
                        + (toiDa > 0 ? ". Đã điều chỉnh số lượng, hãy kiểm tra lại trước khi lưu."
                        : ". Đã bỏ dòng vật tư hết hàng; hãy chọn vật tư khác trước khi lưu."));
                return false;
            }
            conLai.put(ma, Math.max(0, toiDa - d.getSoLuong()));
        }
        return true;
    }

    private void chonDong(int viTri) {
        int dongHienThi = tblDong.convertRowIndexToView(viTri);
        if (dongHienThi < 0) return;
        tblDong.setRowSelectionInterval(dongHienThi, dongHienThi);
        tblDong.scrollRectToVisible(tblDong.getCellRect(dongHienThi, 2, true));
    }

    /** Cùng bố cục cho renderer/editor để bấm nút SL ngay từ lần đầu. */
    private class BoSoLuong extends JPanel {
        private static final long serialVersionUID = 1L;
        final JButton btnGiam = nut("−", "Giảm số lượng");
        final JButton btnTang = nut("+", "Tăng số lượng");

        BoSoLuong(java.awt.Component oGiaTri) {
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

        private JButton nut(String chu, String goiY) {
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

        @Override public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            double soLuong = ((Number) value).doubleValue();
            lblSoLuong.setText(utils.DinhDangUtil.dinhDangSoLuong(soLuong));
            lblSoLuong.setFont(table.getFont());
            lblSoLuong.setForeground(selected ? table.getSelectionForeground() : table.getForeground());
            pnlSoLuong.setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            boolean suaDuoc = table.isCellEditable(row, column);
            pnlSoLuong.btnTang.setVisible(suaDuoc);
            pnlSoLuong.btnGiam.setVisible(suaDuoc);
            int i = viTriDuLieu(table.convertRowIndexToModel(row));
            double toiThieu = "lít".equals(cacDong.get(i).getDonViTinh()) ? 0.01 : 1;
            pnlSoLuong.btnGiam.setEnabled(soLuong > toiThieu);
            pnlSoLuong.setToolTipText(suaDuoc ? "Nút − / + hoặc nhập SL; lít tăng giảm 0,01, đơn vị khác tăng giảm 1" : null);
            return pnlSoLuong;
        }
    }

    /** Giữ nguyên ô đang sửa nếu dữ liệu không hợp lệ, không âm thầm bỏ giá trị người dùng nhập. */
    private class SuaSoLuong extends javax.swing.DefaultCellEditor {
        private static final long serialVersionUID = 1L;
        private int viTri;
        private Double giaTri;
        private final BoSoLuong pnlSoLuong;

        SuaSoLuong() {
            super(new JTextField());
            setClickCountToStart(1);
            JTextField txt = (JTextField) getComponent();
            txt.setHorizontalAlignment(JTextField.CENTER);
            pnlSoLuong = new BoSoLuong(txt);
            pnlSoLuong.btnGiam.addActionListener(e -> doiSoLuong(-1));
            pnlSoLuong.btnTang.addActionListener(e -> doiSoLuong(1));
            ((javax.swing.text.AbstractDocument) txt.getDocument()).setDocumentFilter(new javax.swing.text.DocumentFilter() {
                @Override
                public void replace(FilterBypass fb, int offset, int length, String text,
                                    javax.swing.text.AttributeSet attrs) throws javax.swing.text.BadLocationException {
                    String cu = fb.getDocument().getText(0, fb.getDocument().getLength());
                    String moi = cu.substring(0, offset) + (text == null ? "" : text) + cu.substring(offset + length);
                    if (moi.matches("[0-9]*([.,][0-9]*)?")) {
                        super.replace(fb, offset, length, text, attrs);
                    }
                }
                @Override
                public void insertString(FilterBypass fb, int offset, String text,
                                         javax.swing.text.AttributeSet attrs) throws javax.swing.text.BadLocationException {
                    replace(fb, offset, 0, text, attrs);
                }
            });
        }

        @Override
        public java.awt.Component getTableCellEditorComponent(JTable table, Object value, boolean selected,
                                                              int row, int column) {
            viTri = viTriDuLieu(table.convertRowIndexToModel(row));
            java.text.DecimalFormat dinhDang = new java.text.DecimalFormat("0.##",
                    java.text.DecimalFormatSymbols.getInstance(java.util.Locale.ROOT));
            Object hienThi = value instanceof Number so ? dinhDang.format(so.doubleValue()) : value;
            java.awt.Component o = super.getTableCellEditorComponent(table, hienThi, selected, row, column);
            txtXoaLoi();
            pnlSoLuong.setBackground(table.getSelectionBackground());
            pnlSoLuong.btnGiam.setEnabled(((Number) value).doubleValue()
                    > ("lít".equals(cacDong.get(viTri).getDonViTinh()) ? 0.01 : 1));
            ((JTextField) o).selectAll();
            return pnlSoLuong;
        }

        private double docSoLuong() {
            double soLuong = Double.parseDouble(((JTextField) getComponent()).getText().trim().replace(',', '.'));
            voiSoLuong(cacDong.get(viTri), soLuong);
            return soLuong;
        }

        private void doiSoLuong(int huong) {
            JTextField txt = (JTextField) getComponent();
            try {
                long buoc = "lít".equals(cacDong.get(viTri).getDonViTinh()) ? 1 : 100;
                long luong = entity.TinhTienVAT.soLuongPhanTram(docSoLuong());
                double moi = Math.max(buoc, Math.addExact(luong, huong * buoc)) / 100.0;
                voiSoLuong(cacDong.get(viTri), moi);
                giaTri = moi;
                txt.setText(utils.DinhDangUtil.dinhDangSoLuong(moi));
                txtXoaLoi();
                // Cập nhật tổng tiền/thời gian ngay khi bấm, không cần rời ô SL.
                int dongMoHinh = chiSoDichVu.indexOf(viTri);
                mauDong.setValueAt(moi, dongMoHinh, 4);
                pnlSoLuong.btnGiam.setEnabled(moi > buoc / 100.0);
            } catch (IllegalArgumentException | ArithmeticException ex) {
                baoLoi();
            }
        }

        private void txtXoaLoi() {
            JTextField txt = (JTextField) getComponent();
            txt.setToolTipText(null);
            txt.setBorder(javax.swing.UIManager.getBorder("TextField.border"));
        }

        private void baoLoi() {
            JTextField txt = (JTextField) getComponent();
            txt.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_DO_DAM));
            txt.setToolTipText("Nhập số lượng dương; chỉ lít được lẻ, tối đa 2 số thập phân và không vượt giới hạn tiền.");
            lblBuoc.setText("Số lượng chưa hợp lệ: nhập số dương; chỉ lít được lẻ, tối đa 2 số thập phân; tổng tiền không vượt giới hạn.");
            txt.requestFocusInWindow();
            txt.selectAll();
        }

        @Override
        public boolean stopCellEditing() {
            try {
                giaTri = docSoLuong();
                txtXoaLoi();
                return super.stopCellEditing();
            } catch (IllegalArgumentException | ArithmeticException ex) {
                baoLoi();
                return false;
            }
        }

        @Override public Object getCellEditorValue() {
            return giaTri;
        }
    }

    protected void thongBao(String chu) {
        JOptionPane.showMessageDialog(this, chu, "Báo giá", JOptionPane.INFORMATION_MESSAGE);
    }
    private DefaultTableModel mau(String... cot) {
        return new DefaultTableModel(cot, 0) {
        private static final long serialVersionUID = 1L;

    @Override public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }
    private JTable bang(DefaultTableModel mau) {
        JTable tbl = new JTable(mau);
        ThemeFlatLaf.chuanHoaBang(tbl);
        tbl.setFillsViewportHeight(true);
        tbl.setAutoCreateRowSorter(true);
        tbl.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        return tbl;
    }
}
