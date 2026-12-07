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
import java.awt.Rectangle;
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
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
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
import ui.dialog.kiemtra.ChonPhuTungDialog;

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
    private final JComboBox<DichVu> cmbDichVu = new JComboBox<>();
    private final JButton btnThemVatTu = ThemeFlatLaf.taoNutPhu("+ Thêm vật tư cho dịch vụ");
    private final JLabel lblDichVuChon = new JLabel("Chọn dòng dịch vụ trong bảng để thêm vật tư.");
    private final JTextField txtThoiGian = ThemeFlatLaf.taoOThongTin("Phút", 6);
    private final JTextArea txaKetQuaKiemTra = new JTextArea(3, 40);
    private final JLabel lblHoSo = new JLabel("Chưa chọn hồ sơ");
    private final JLabel lblTong = new JLabel("Tổng tiền: 0 đ");
    private final JLabel lblBuoc = new JLabel();
    private final DefaultTableModel mauDong = new DefaultTableModel(new String[] { "Duyệt", "Loại", "Hạng mục", "Thuộc dịch vụ", "SL", "ĐVT", "Giá chưa VAT", "VAT (%)", "Tổng gồm VAT" }, 0) {
        private static final long serialVersionUID = 1L;
        @Override public Class<?> getColumnClass(int col) {
            return col == 0 ? Boolean.class : col == 4 ? Double.class : Object.class;
        }
        @Override public boolean isCellEditable(int row, int col) {
            if (phatSinhDangMo != null) {
                int i = (trangDong - 1) * 10 + row;
                return dangNhapGia && i < cacDong.size()
                        && (col == 6 || col == 4 && cacDong.get(i).getPhuTung() != null);
            }
            return dangNhapGia ? col == 4 : daDoc != null
                    && "CHO_KHACH_DUYET".equals(daDoc.getTrangThai()) && col == 0;
        }
    };
    private final JTable tblDong = new JTable(mauDong) {
        private static final long serialVersionUID = 1L;
        @Override public java.awt.Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
            java.awt.Component o = super.prepareRenderer(renderer, row, column);
            int i = (trangDong - 1) * 10 + convertRowIndexToModel(row);
            if (!isRowSelected(row)) {
                o.setBackground(i < cacDong.size() && cacDong.get(i).getPhuTung() == null
                        ? ThemeFlatLaf.MAU_CHINH_NHE : getBackground());
            }
            return o;
        }
        @Override public void doLayout() {
            super.doLayout();
            capNhatChieuCaoDong();
        }
    };
    private final PhanTrangPanel pnlTrangDong = new PhanTrangPanel(true, "hạng mục", true);
    private int trangDong = 1;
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
        cmbDichVu.setRenderer(new javax.swing.DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String chu = value instanceof DichVu d ? d.getMaDichVu() + " · " + d.getTenDichVu() : "Chọn dịch vụ";
                return super.getListCellRendererComponent(list, chu, index, selected, focus);
            }
        });
        cmbDichVu.setPreferredSize(new Dimension(380, 32));
        ThemeFlatLaf.chuanHoaBang(tblDong);
        tblDong.setFillsViewportHeight(true);
        tblDong.setAutoCreateRowSorter(true);
        // Giữ nguyên thứ tự cha-con; không sort riêng vật tư ra khỏi nhóm dịch vụ.
        javax.swing.table.TableRowSorter<?> sapXep = (javax.swing.table.TableRowSorter<?>) tblDong.getRowSorter();
        for (int i = 0; i < mauDong.getColumnCount(); i++) sapXep.setSortable(i, false);
        sapXep.setSortKeys(null);
        tblDong.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) capNhatDichVuChon();
        });
        tblDong.getTableHeader().setToolTipText("Các dòng được nhóm theo dịch vụ; chọn dòng dịch vụ để thêm vật tư đi kèm.");
        tblDong.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblDong.setCellSelectionEnabled(false);
        tblDong.setRowSelectionAllowed(true);
        tblDong.setColumnSelectionAllowed(false);
        tblDong.putClientProperty("Table.showCellFocusIndicator", Boolean.FALSE);
        tblDong.setRowHeight(54);
        // Cột ngắn không giãn chiếm chỗ của tên hạng mục và dịch vụ đi kèm.
        int[][] kichThuocCot = {{52, 52, 52}, {66, 66, 66}, {220, 340, Integer.MAX_VALUE},
                {144, 220, Integer.MAX_VALUE}, {88, 88, 88}, {50, 50, 50},
                {110, 124, 160}, {68, 68, 68}, {122, 136, 176}};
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
        tblDong.getColumnModel().getColumn(2).setCellRenderer(new NoiDungDongRenderer(true));
        tblDong.getColumnModel().getColumn(3).setCellRenderer(new NoiDungDongRenderer(false));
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
                int i = (trangDong - 1) * 10 + dong;
                if (i < cacDong.size()) {
                    ChiTietBaoGia cu = cacDong.get(i);
                    if (e.getColumn() == 4) {
                        double soLuong = ((Number) mauDong.getValueAt(dong, 4)).doubleValue();
                        cacDong.set(i, voiSoLuong(cu, soLuong));
                    } else {
                        cacDong.set(i, voiDonGia(cu, utils.DinhDangUtil.docTien(mauDong.getValueAt(dong, 6).toString())));
                    }
                    dangVe = true;
                    if (e.getColumn() == 6) mauDong.setValueAt(GiaoDienBaoGia.tien(cacDong.get(i).getDonGia()), dong, 6);
                    mauDong.setValueAt(GiaoDienBaoGia.tien(cacDong.get(i).getThanhTien()), dong, 8);
                    dangVe = false;
                    coThayDoi = true;
                    if (phatSinhDangMo == null) tinhThoiGian();
                    capNhatTong();
                }
            }
            if (!dangVe && e.getColumn() == 0 && e.getFirstRow() >= 0) {
                int i = (trangDong - 1) * 10 + e.getFirstRow();
                if (i < cacDong.size()) {
                    String ma = cacDong.get(i).getMaChiTiet();
                    if (Boolean.TRUE.equals(mauDong.getValueAt(e.getFirstRow(), 0))) {
                        duocChon.add(ma);
                    }
                    else {
                        duocChon.remove(ma);
                    }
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
            add(txaNoiDung, BorderLayout.CENTER);
        }

        @Override public java.awt.Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            String noiDung = value == null ? "" : value.toString();
            txaNoiDung.setText(noiDung);
            txaNoiDung.setFont(table.getFont());
            txaNoiDung.setForeground(selected ? table.getSelectionForeground() : table.getForeground());
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            setToolTipText(noiDung);
            int i = (trangDong - 1) * 10 + table.convertRowIndexToModel(row);
            boolean vatTu = i < cacDong.size() && cacDong.get(i).getPhuTung() != null;
            setBorder(BorderFactory.createEmptyBorder(6, hienAnh && vatTu ? 26 : 8, 6, 8));
            if (hienAnh && !vatTu) txaNoiDung.setFont(table.getFont().deriveFont(java.awt.Font.BOLD));
            entity.PhuTung p = hienAnh && i < cacDong.size() ? cacDong.get(i).getPhuTung() : null;
            lblAnh.setIcon(p == null ? null : utils.HinhAnhUtil.taiAnhThuPhong(p.getDuongDanAnh(), 40, 40));
            lblAnh.setVisible(p != null);
            int rongChu = Math.max(1, table.getColumnModel().getColumn(column).getWidth()
                    - getInsets().left - getInsets().right - (p == null ? 0 : 48));
            txaNoiDung.setSize(rongChu, Integer.MAX_VALUE);
            setPreferredSize(new Dimension(0, Math.max(p == null ? 0 : 40, txaNoiDung.getPreferredSize().height) + 12));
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
        JPanel pnl = new NoiDungChiTiet();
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
        pnlDau.add(GiaoDienBaoGia.hang(btnVe, lblHoSo), BorderLayout.NORTH);
        txaKetQuaKiemTra.setEditable(false);
        txaKetQuaKiemTra.setLineWrap(true);
        txaKetQuaKiemTra.setWrapStyleWord(true);
        pnlKetQuaKiemTra = GiaoDienBaoGia.the("Kết quả kiểm tra · chỉ đọc", GiaoDienBaoGia.cuon(txaKetQuaKiemTra));
        pnlDau.add(pnlKetQuaKiemTra, BorderLayout.CENTER);
        pnlDau.add(lblBuoc, BorderLayout.SOUTH);
        pnl.add(pnlDau, BorderLayout.NORTH);
        JButton btnDV = ThemeFlatLaf.taoNutPhu("+ Thêm dịch vụ");
        JButton btnXoa = ThemeFlatLaf.taoNutPhu("Bỏ dòng chọn");
        JPanel pnlChon = new JPanel(new GridLayout(0, 1));
        pnlChon.setOpaque(false);
        pnlChon.add(GiaoDienBaoGia.hang(new JLabel("1. Thêm dịch vụ:"), cmbDichVu, btnDV));
        JPanel pnlDichVuChon = new JPanel(new BorderLayout(12, 0));
        pnlDichVuChon.setOpaque(false);
        pnlDichVuChon.setBorder(BorderFactory.createEmptyBorder(4, 7, 4, 7));
        pnlDichVuChon.add(btnThemVatTu, BorderLayout.WEST);
        pnlDichVuChon.add(lblDichVuChon, BorderLayout.CENTER);
        pnlChon.add(pnlDichVuChon);
        pnlChon.add(GiaoDienBaoGia.hang(new JLabel("2. Chọn dòng dịch vụ → thêm vật tư đi kèm · SL: − / + hoặc nhập trực tiếp"), btnXoa));
        pnlCongCu.setOpaque(false);
        pnlCongCu.add(pnlChon);
        JPanel pnlBang = new JPanel(new BorderLayout(0, 6));
        pnlBang.setOpaque(false);
        pnlBang.add(pnlCongCu, BorderLayout.NORTH);
        // Không đặt bảng trong viewport riêng: hiển thị đủ hàng của trang đang chọn.
        JPanel pnlBangDayDu = new JPanel(new BorderLayout());
        pnlBangDayDu.setOpaque(false);
        pnlBangDayDu.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN));
        pnlBangDayDu.add(tblDong.getTableHeader(), BorderLayout.NORTH);
        pnlBangDayDu.add(tblDong, BorderLayout.CENTER);
        pnlBang.add(pnlBangDayDu, BorderLayout.CENTER);
        pnl.add(GiaoDienBaoGia.the("Hạng mục, vật tư đi kèm và phạm vi khách đồng ý", pnlBang), BorderLayout.CENTER);
        JPanel pnlDuoi = new JPanel(new BorderLayout(5, 5));
        pnlDuoi.setOpaque(false);
        JPanel pnlTong = new JPanel(new GridLayout(0, 1));
        pnlTong.setOpaque(false);
        pnlTong.add(GiaoDienBaoGia.hang(new JLabel("<html>Tổng thời gian dự kiến <font color='#DC2626'>*</font> (phút)</html>"), txtThoiGian));
        pnlTong.add(lblTong);
        JPanel pnlChanBang = new JPanel(new BorderLayout(0, 8));
        pnlChanBang.setOpaque(false);
        pnlChanBang.add(pnlTrangDong, BorderLayout.NORTH);
        pnlChanBang.add(pnlTong, BorderLayout.SOUTH);
        pnlBang.add(pnlChanBang, BorderLayout.SOUTH);
        pnlNut.setOpaque(false);
        pnlNut.add(btnDieuChinh);
        pnlNut.add(btnTuChoi);
        pnlNut.add(btnLuu);
        pnlNut.add(btnChot);
        pnlDuoi.add(pnlNut, BorderLayout.SOUTH);
        pnl.add(pnlDuoi, BorderLayout.SOUTH);
        btnDV.addActionListener(e -> themDichVu());
        btnThemVatTu.setEnabled(false);
        btnThemVatTu.addActionListener(e -> themVatTu());
        btnXoa.addActionListener(e -> boDong());
        btnLuu.addActionListener(e -> luu());
        btnChot.addActionListener(e -> chot(false));
        btnTuChoi.addActionListener(e -> chot(true));
        btnDieuChinh.addActionListener(e -> {
            dangNhapGia = true; coThayDoi = true; doiCheDo();
        });
        pnlTrangDong.datSuKienChuyenTrang(t -> {
            if (ketThucNhap()) {
                trangDong = t; veDong();
            }
            else {
                pnlTrangDong.capNhatDuLieu(trangDong, cacDong.size());
            }
        });
        // Chỉ cuộn cả màn chi tiết khi nhiều hạng mục hoặc cửa sổ thấp.
        JScrollPane scrChiTiet = GiaoDienBaoGia.cuon(pnl);
        scrChiTiet.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrChiTiet.getViewport().setBackground(ThemeFlatLaf.MAU_NEN_APP);
        JPanel pnlKhung = new JPanel(new BorderLayout());
        pnlKhung.setOpaque(false);
        pnlKhung.add(scrChiTiet, BorderLayout.CENTER);
        return pnlKhung;
    }

    /** Bám bề rộng màn hình, chiều cao tự nhiên theo toàn bộ nội dung báo giá. */
    private static class NoiDungChiTiet extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        NoiDungChiTiet() {
            super(new BorderLayout(8, 10));
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(16, visible.height - 16);
        }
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
            cmbDichVu.removeAllItems();
            for (DichVu dv : dichVu) cmbDichVu.addItem(dv);
            cmbDichVu.setSelectedItem(ps.dichVu());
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
            trangDong = 1;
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
            cmbDichVu.removeAllItems();
        for (DichVu d : dao.layDichVu()) {
            cmbDichVu.addItem(d);
        }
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
        trangDong = 1;
        doiCheDo();
        veDong();
        boThe.show(pnlThe, "CT");
    }

    private void doiCheDo() {
        if (phatSinhDangMo != null) {
            boolean cho = "CHO_KHACH_DUYET".equals(phatSinhDangMo.trangThai());
            pnlCongCu.setVisible(cho);
            btnLuu.setText("Lưu giá phát sinh");
            btnChot.setText("Ghi nhận khách đồng ý · tự phân thợ");
            btnTuChoi.setText("Khách từ chối phát sinh");
            btnDieuChinh.setVisible(false);
            for (JButton btn : new JButton[] {btnLuu, btnChot, btnTuChoi}) {
                btn.setVisible(cho);
                btn.setEnabled(cho);
            }
            txtThoiGian.setEditable(cho);
            cmbDichVu.setEnabled(cho);
            lblBuoc.setText(cho ? "Một dịch vụ / đề xuất · sửa giá chưa VAT trong bảng; lưu trước khi chốt. VAT hiện tại chỉ là dự tính."
                    : "Chỉ đọc · " + phatSinhDangMo.tenTrangThai() + " · Đề xuất không lưu snapshot VAT; không tính lại tiền lịch sử.");
            veDong();
            return;
        }
        boolean cho = daDoc != null && "CHO_KHACH_DUYET".equals(daDoc.getTrangThai());
        pnlCongCu.setVisible(dangNhapGia);
        btnLuu.setVisible(dangNhapGia);
        btnDieuChinh.setVisible(!dangNhapGia && cho);
        btnChot.setVisible(!dangNhapGia && cho);
        btnTuChoi.setVisible(!dangNhapGia && cho);
        btnLuu.setEnabled(dangNhapGia);
        btnDieuChinh.setEnabled(!dangNhapGia && cho);
        btnChot.setEnabled(!dangNhapGia && cho);
        btnTuChoi.setEnabled(!dangNhapGia && cho);
        txtThoiGian.setEditable(dangNhapGia);
        lblBuoc.setText(dangNhapGia ? "Lưu tạo phiên bản mới · chưa giữ kho, chưa giao thợ. Vật tư phải gắn với dịch vụ."
                : cho ? "Tick đúng phạm vi khách đồng ý; Chốt sẽ giữ vật tư và tự phân thợ trong cùng giao dịch."
                : "Phiên bản chỉ đọc · " + HoSoLeTan.tenTrangThai(daDoc.getTrangThai()));
        veDong();
    }

    private void themDichVu() {
        if (!dangNhapGia) return;
        if (!ketThucNhap()) {
            return;
        }
        try {
            DichVu d = (DichVu) cmbDichVu.getSelectedItem();
            if (d == null) {
                thongBao("Chưa có dịch vụ hoạt động.");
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
        } catch (RuntimeException ex) {
            thongBao(ex.getMessage());
        }
    }

    private void themVatTu() {
        if (!dangNhapGia) return;
        if (!ketThucNhap()) {
            return;
        }
        ChiTietBaoGia dichVu = dichVuDangChon();
        if (dichVu == null) {
            thongBao("Chọn dòng dịch vụ trong bảng trước khi thêm vật tư cho dịch vụ đó.");
            return;
        }
        try {
            ChiTietBaoGia chon = chonVatTu(dichVu.getDichVu());
            if (chon != null) themVatTuChoDichVu(dichVu, chon);
        } catch (RuntimeException ex) {
            thongBao(ex.getMessage());
        }
    }

    // Tách điểm mở dialog để kiểm thử liên kết bằng dữ liệu giả, không truy cập SQL.
    protected ChiTietBaoGia chonVatTu(DichVu dichVu) {
        ChonPhuTungDialog win = new ChonPhuTungDialog(SwingUtilities.getWindowAncestor(this), dichVu);
        win.setVisible(true);
        return win.getKetQua();
    }

    private void themVatTuChoDichVu(ChiTietBaoGia dichVu, ChiTietBaoGia chon) {
        // Chỉ dòng dịch vụ thực trong báo giá mới có thể làm cha, không lấy combo phía trên.
        if (!cacDong.contains(dichVu) || dichVu.getPhuTung() != null || chon.getPhuTung() == null) return;
        ChiTietBaoGia moi = new ChiTietBaoGia(null, null, dichVu.getDichVu(), chon.getPhuTung(),
                chon.getTenHangMuc(), chon.getDonViTinh(), chon.getSoLuong(), chon.getDonGia(), true, chon.getThueSuatVAT());
        if (phatSinhDangMo != null) {
            for (int i = 0; i < cacDong.size(); i++) {
                ChiTietBaoGia cu = cacDong.get(i);
                if (cu.getPhuTung() != null && cu.getPhuTung().equals(chon.getPhuTung())) {
                    ChiTietBaoGia tang = voiSoLuong(cu, entity.TinhTienVAT.congSoLuong(cu.getSoLuong(), chon.getSoLuong()));
                    cacDong.set(i, tang);
                    coThayDoi = true;
                    hienVaChonDong(tang);
                    return;
                }
            }
        }
        cacDong.add(moi);
        coThayDoi = true;
        hienVaChonDong(moi);
    }

    private ChiTietBaoGia dichVuDangChon() {
        int i = viTriDong();
        if (i < 0 || i >= cacDong.size()) return null;
        ChiTietBaoGia dong = cacDong.get(i);
        return dong.getPhuTung() == null && dong.getDichVu() != null ? dong : null;
    }

    private void capNhatDichVuChon() {
        ChiTietBaoGia dong = dichVuDangChon();
        btnThemVatTu.setEnabled(dangNhapGia && dong != null);
        String chu = dong == null ? "Chọn dòng dịch vụ trong bảng để thêm vật tư."
                : "Đang chọn: " + dong.getDichVu().getMaDichVu() + " · " + dong.getTenHangMuc();
        int i = viTriDong();
        if (dong == null && i >= 0 && i < cacDong.size() && cacDong.get(i).getPhuTung() != null) {
            chu = "Vật tư thuộc: " + thuocDichVu(cacDong.get(i)) + " · Chọn dòng dịch vụ để thêm vật tư.";
        }
        lblDichVuChon.setText(chu);
        lblDichVuChon.setToolTipText(chu);
        btnThemVatTu.setToolTipText(chu);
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

    private String thuocDichVu(ChiTietBaoGia dong) {
        if (dong.getDichVu() == null) return "Chưa liên kết (bản cũ)";
        String ma = dong.getDichVu().getMaDichVu();
        for (ChiTietBaoGia cha : cacDong) {
            if (cha.getPhuTung() == null && dong.getDichVu().equals(cha.getDichVu())) {
                return ma + " · " + cha.getTenHangMuc();
            }
        }
        return ma + " · Thiếu dòng dịch vụ (bản cũ)";
    }

    private void hienVaChonDong(ChiTietBaoGia dong) {
        nhomDongTheoDichVu();
        int i = cacDong.indexOf(dong);
        if (i < 0) return;
        trangDong = i / 10 + 1;
        veDong();
        chonDong(i);
    }

    private int viTriDong() {
        int i = tblDong.getSelectedRow();
        return i < 0 ? -1 : (trangDong - 1) * 10 + tblDong.convertRowIndexToModel(i);
    }

    private void boDong() {
        if (!dangNhapGia) return;
        if (!ketThucNhap()) {
            return;
        }
        int i = viTriDong();
        if (i < 0) {
            thongBao("Chọn dòng cần bỏ.");
            return;
        }
        ChiTietBaoGia d = cacDong.get(i);
        if (d.getPhuTung() == null) {
            cacDong.removeIf(ct -> d.getDichVu().equals(ct.getDichVu()));
        }
        else {
            cacDong.remove(i);
        }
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
        dangVe = true;
        tblDong.clearSelection();
        // Xóa chiều cao theo dòng của trang cũ trước khi sorter nhận dữ liệu mới.
        tblDong.setRowHeight(54);
        // Thay trang bằng một sự kiện để sorter không giữ chỉ số chọn của trang cũ.
        mauDong.getDataVector().clear();
        trangDong = Math.min(trangDong, Math.max(1, (cacDong.size() + 9) / 10));
        for (int i = (trangDong - 1) * 10; i < Math.min(cacDong.size(), trangDong * 10); i++) {
            ChiTietBaoGia d = cacDong.get(i);
            mauDong.getDataVector().add(new java.util.Vector<>(java.util.Arrays.asList(
                    phatSinhDangMo != null ? !"TU_CHOI".equals(phatSinhDangMo.trangThai())
                            : dangNhapGia || duocChon.contains(d.getMaChiTiet()), d.getPhuTung() == null ? "Dịch vụ" : "Vật tư", d.getTenHangMuc(),
                    thuocDichVu(d), d.getSoLuong(), d.getDonViTinh(),
                    GiaoDienBaoGia.tien(d.getDonGia()),
                    phatSinhDangMo != null && !dangNhapGia ? "—" : GiaoDienBaoGia.thueSuat(d.getThueSuatVAT()),
                    phatSinhDangMo != null && !dangNhapGia ? "—" : GiaoDienBaoGia.tien(d.getThanhTien()))));
        }
        mauDong.fireTableDataChanged();
        dangVe = false;
        pnlTrangDong.capNhatDuLieu(trangDong, cacDong.size());
        capNhatTong();
        capNhatDichVuChon();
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
            dong = cacDong.get((trangDong - 1) * 10 + table.convertRowIndexToModel(row));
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
                trangDong = Math.min(i / 10 + 1, Math.max(1, (cacDong.size() + 9) / 10));
                veDong();
                thongBao(d.getTenHangMuc() + ": kho chỉ còn cấp được " + toiDa + " " + d.getDonViTinh()
                        + (toiDa > 0 ? ". Đã điều chỉnh số lượng, hãy kiểm tra lại trước khi lưu."
                        : ". Đã bỏ dòng vật tư hết hàng; hãy chọn vật tư khác trước khi lưu."));
                if (toiDa > 0) {
                    suaTaiDong(i);
                }
                return false;
            }
            conLai.put(ma, Math.max(0, toiDa - d.getSoLuong()));
        }
        return true;
    }

    private void chonDong(int viTri) {
        int dongMoHinh = viTri % 10;
        int dongHienThi = tblDong.convertRowIndexToView(dongMoHinh);
        tblDong.setRowSelectionInterval(dongHienThi, dongHienThi);
        tblDong.scrollRectToVisible(tblDong.getCellRect(dongHienThi, 2, true));
    }

    private void suaTaiDong(int viTri) {
        chonDong(viTri);
        int dongHienThi = tblDong.convertRowIndexToView(viTri % 10);
        if (tblDong.editCellAt(dongHienThi, 4)) {
            ((SuaSoLuong) tblDong.getCellEditor()).getComponent().requestFocusInWindow();
        }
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
            int i = (trangDong - 1) * 10 + table.convertRowIndexToModel(row);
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
            viTri = (trangDong - 1) * 10 + table.convertRowIndexToModel(row);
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
                mauDong.setValueAt(moi, viTri % 10, 4);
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
