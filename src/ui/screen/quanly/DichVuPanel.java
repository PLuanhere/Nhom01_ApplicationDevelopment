package ui.screen.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.DichVuDAO;
import dao.NhanVienDAO;
import entity.DichVu;
import entity.KyNang;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EventObject;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import session.SessionNguoiDung;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.quanly.DichVuDialog;
import utils.DinhDangUtil;

/** Màn hình quản lý danh mục dịch vụ và bảng giá tiền công. */
public class DichVuPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int COT_MA_DV = 0;
    private static final int COT_TEN_DV = 1;
    private static final int COT_THOI_LUONG = 3;
    private static final int COT_DON_GIA = 4;
    private static final int COT_HIEU_LUC = 5;
    private static final int COT_THAO_TAC = 6;
    private static final int COT_VAT = 7;

    private final transient DichVuDAO dichVuDAO = new DichVuDAO();
    private final transient NhanVienDAO nhanVienDAO = new NhanVienDAO();
    private final transient List<DichVu> danhSachHienTai = new ArrayList<>();
    private final transient List<KyNang> danhMucKyNang = new ArrayList<>();
    private final transient List<String> danhSachNhomDichVu = new ArrayList<>();
    private final transient AtomicLong phienTaiDuLieu = new AtomicLong(0);

    private final JTextField txtTimKiem;
    private final JComboBox<MucLoc> cmbKyNang;
    private final JComboBox<MucLoc> cmbHieuLuc;
    private final JButton btnDatLaiLoc;
    private final JButton btnThemDichVu;
    private final DefaultTableModel modelBang;
    private final JTable tblDichVu;
    private final PhanTrangPanel pnlPhanTrang;
    private final Timer timerTimKiem;

    private int trangHienTai = 1;
    private boolean dangNapComboKyNang;
    private boolean dangDatLaiLoc;

    /** Khởi tạo màn hình danh mục dịch vụ và bảng giá. */
    public DichVuPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Tieu de + nut "+ Them dich vu moi"
        JPanel pnlHeader = new JPanel(new BorderLayout(12, 0));
        pnlHeader.setOpaque(false);

        JPanel pnlTieuDe = new JPanel();
        pnlTieuDe.setLayout(new BoxLayout(pnlTieuDe, BoxLayout.Y_AXIS));
        pnlTieuDe.setOpaque(false);

        JLabel lblTieuDe = new JLabel("Danh mục Dịch vụ & Bảng giá tiền công");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblMoTa = new JLabel("Đơn giá và thời lượng dự kiến dùng cho Lập báo giá & Xếp lịch tự động. "
                + "Cập nhật giá không làm thay đổi hóa đơn cũ.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTieuDe.add(lblTieuDe);
        pnlTieuDe.add(Box.createVerticalStrut(3));
        pnlTieuDe.add(lblMoTa);

        btnThemDichVu = ThemeFlatLaf.taoNutChinh("+ Thêm dịch vụ mới");
        btnThemDichVu.setVisible(SessionNguoiDung.daDangNhap() && "QUAN_LY".equals(SessionNguoiDung.getVaiTro()));
        btnThemDichVu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                moDialogDichVu(null);
            }
        });

        JPanel pnlNutPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNutPhai.setOpaque(false);
        pnlNutPhai.add(btnThemDichVu);

        pnlHeader.add(pnlTieuDe, BorderLayout.CENTER);
        pnlHeader.add(pnlNutPhai, BorderLayout.EAST);
        add(pnlHeader, BorderLayout.NORTH);

        // The trang chua bo loc + bang + phan trang
        TheBoGocPanel pnlThe = new TheBoGocPanel(new BorderLayout(0, 12), 10, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlThe.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JPanel pnlBoLoc = new JPanel(new BorderLayout(12, 0));
        pnlBoLoc.setOpaque(false);

        txtTimKiem = ThemeFlatLaf.taoOTimKiem("Tìm mã, tên hoặc nhóm dịch vụ...", 28);
        txtTimKiem.setPreferredSize(new Dimension(320, 34));

        JPanel pnlComboPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlComboPhai.setOpaque(false);

        cmbKyNang = new JComboBox<>(new MucLoc[] {new MucLoc("TAT_CA", "Kỹ năng: Tất cả")});
        cmbKyNang.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        cmbKyNang.setPreferredSize(new Dimension(200, 34));

        cmbHieuLuc = new JComboBox<>(new MucLoc[] {
                new MucLoc("TAT_CA", "Hiệu lực: Tất cả"),
                new MucLoc("DANG_AP_DUNG", "Hiệu lực: Đang áp dụng"),
                new MucLoc("NGUNG_AP_DUNG", "Hiệu lực: Ngừng áp dụng")
        });
        cmbHieuLuc.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        cmbHieuLuc.setPreferredSize(new Dimension(185, 34));

        btnDatLaiLoc = taoNutNhoPhu("Đặt lại");
        btnDatLaiLoc.setToolTipText("Xóa bộ lọc và tải lại danh sách (F5)");
        btnDatLaiLoc.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                datLaiBoLoc();
            }
        });

        pnlComboPhai.add(cmbKyNang);
        pnlComboPhai.add(cmbHieuLuc);
        pnlComboPhai.add(btnDatLaiLoc);

        pnlBoLoc.add(txtTimKiem, BorderLayout.WEST);
        pnlBoLoc.add(pnlComboPhai, BorderLayout.EAST);
        pnlThe.add(pnlBoLoc, BorderLayout.NORTH);

        // Them VAT cuoi model de giu nguyen chi so cac cot cu.
        String[] cot = {"MÃ DV", "TÊN DỊCH VỤ", "KỸ NĂNG YÊU CẦU", "THỜI LƯỢNG",
                "<html>ĐƠN GIÁ<br>CHƯA VAT</html>", "HIỆU LỰC", "THAO TÁC", "VAT (%)"};
        modelBang = new DefaultTableModel(cot, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == COT_THAO_TAC && SessionNguoiDung.daDangNhap()
                        && "QUAN_LY".equals(SessionNguoiDung.getVaiTro());
            }
        };

        tblDichVu = new JTable(modelBang);
        ThemeFlatLaf.chuanHoaBang(tblDichVu);
        tblDichVu.setRowHeight(52);
        tblDichVu.setRowSelectionAllowed(false);

        tblDichVu.getColumnModel().getColumn(COT_MA_DV).setPreferredWidth(85);
        tblDichVu.getColumnModel().getColumn(COT_TEN_DV).setPreferredWidth(260);
        tblDichVu.getColumnModel().getColumn(2).setPreferredWidth(145);
        tblDichVu.getColumnModel().getColumn(COT_THOI_LUONG).setPreferredWidth(95);
        tblDichVu.getColumnModel().getColumn(COT_DON_GIA).setPreferredWidth(145);
        tblDichVu.getColumnModel().getColumn(COT_HIEU_LUC).setPreferredWidth(130);
        tblDichVu.getColumnModel().getColumn(COT_THAO_TAC).setPreferredWidth(115);

        tblDichVu.getColumnModel().getColumn(COT_MA_DV).setCellRenderer(new RendererTenDichVu());
        tblDichVu.getColumnModel().getColumn(COT_TEN_DV).setCellRenderer(new RendererTenDichVu());
        tblDichVu.getColumnModel().getColumn(COT_THOI_LUONG).setCellRenderer(
                new RendererSoCanPhai(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        tblDichVu.getColumnModel().getColumn(COT_DON_GIA).setCellRenderer(
                new RendererSoCanPhai(ThemeFlatLaf.MAU_CHINH));
        tblDichVu.getColumnModel().getColumn(COT_HIEU_LUC).setCellRenderer(new RendererHieuLuc());
        tblDichVu.getColumnModel().getColumn(COT_THAO_TAC).setCellRenderer(new RendererThaoTac());
        tblDichVu.getColumnModel().getColumn(COT_THAO_TAC).setCellEditor(new EditorThaoTac());
        tblDichVu.getColumnModel().getColumn(COT_VAT).setPreferredWidth(70);
        tblDichVu.getColumnModel().getColumn(COT_VAT).setCellRenderer(
                new RendererSoCanPhai(ThemeFlatLaf.MAU_CHU_CHINH));
        tblDichVu.moveColumn(COT_VAT, COT_HIEU_LUC);
        tblDichVu.setToolTipText("Đơn giá tiền công chưa VAT; thuế suất áp dụng hiển thị tại cột VAT (%).");
        tblDichVu.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int viewRow = tblDichVu.rowAtPoint(e.getPoint());
                    int viewCol = tblDichVu.columnAtPoint(e.getPoint());
                    if (viewRow >= 0 && viewCol >= 0
                            && tblDichVu.convertColumnIndexToModel(viewCol) != COT_THAO_TAC) {
                        int modelRow = tblDichVu.convertRowIndexToModel(viewRow);
                        if (modelRow >= 0 && modelRow < danhSachHienTai.size()) {
                            moDialogDichVu(danhSachHienTai.get(modelRow));
                        }
                    }
                }
            }
        });

        JScrollPane scrBang = new JScrollPane(tblDichVu);
        scrBang.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrBang.getViewport().setBackground(Color.WHITE);
        scrBang.getVerticalScrollBar().setUnitIncrement(16);
        pnlThe.add(scrBang, BorderLayout.CENTER);

        pnlPhanTrang = new PhanTrangPanel(0);
        pnlPhanTrang.datSuKienChuyenTrang(new PhanTrangPanel.SuKienChuyenTrang() {
            @Override
            public void khiChuyenTrang(int trangMoi) {
                trangHienTai = trangMoi;
                taiDuLieu();
            }
        });
        pnlThe.add(pnlPhanTrang, BorderLayout.SOUTH);

        add(pnlThe, BorderLayout.CENTER);

        timerTimKiem = new Timer(260, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                trangHienTai = 1;
                taiDuLieu();
            }
        });
        timerTimKiem.setRepeats(false);

        ganSuKienLoc();
    }

    /** Tải lại danh mục kỹ năng, nhóm dịch vụ và bảng dịch vụ. */
    public void lamMoi() {
        taiDuLieu(true);
    }

    private void datLaiBoLoc() {
        dangDatLaiLoc = true;
        try {
            timerTimKiem.stop();
            txtTimKiem.setText("");
            if (cmbKyNang.getItemCount() > 0) {
                cmbKyNang.setSelectedIndex(0);
            }
            cmbHieuLuc.setSelectedIndex(0);
            trangHienTai = 1;
        } finally {
            dangDatLaiLoc = false;
        }
        taiDuLieu(true);
    }

    private void ganSuKienLoc() {
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                if (!dangDatLaiLoc) {
                    timerTimKiem.restart();
                }
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                if (!dangDatLaiLoc) {
                    timerTimKiem.restart();
                }
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                if (!dangDatLaiLoc) {
                    timerTimKiem.restart();
                }
            }
        });

        cmbKyNang.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (dangNapComboKyNang || dangDatLaiLoc) {
                    return;
                }
                trangHienTai = 1;
                taiDuLieu(false);
            }
        });

        cmbHieuLuc.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (dangDatLaiLoc) {
                    return;
                }
                trangHienTai = 1;
                taiDuLieu(false);
            }
        });
    }

    private void taiDuLieu() {
        taiDuLieu(false);
    }

    private void taiDuLieu(final boolean taiLaiDanhMuc) {
        if (tblDichVu.isEditing()) {
            tblDichVu.getCellEditor().stopCellEditing();
        }
        final String tuKhoa = txtTimKiem.getText().trim();
        MucLoc mucKN = (MucLoc) cmbKyNang.getSelectedItem();
        final String maKyNang = mucKN == null ? "TAT_CA" : mucKN.ma;
        MucLoc mucHL = (MucLoc) cmbHieuLuc.getSelectedItem();
        final String hieuLuc = mucHL == null ? "TAT_CA" : mucHL.ma;
        final int trangCanTai = trangHienTai;
        final boolean canTaiDanhMuc = taiLaiDanhMuc || danhMucKyNang.isEmpty();
        final long phien = phienTaiDuLieu.incrementAndGet();

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<KyNang> dsKN = canTaiDanhMuc ? nhanVienDAO.layTatCaKyNang() : null;
                    final List<String> dsNhom = canTaiDanhMuc ? dichVuDAO.layDanhSachNhomDichVu() : null;
                    final int tong = dichVuDAO.demDichVu(tuKhoa, maKyNang, hieuLuc);
                    int tongTrang = Math.max(1, (int) Math.ceil((double) tong / PhanTrangPanel.SO_DONG_MOI_TRANG));
                    final int trangHopLe = Math.min(Math.max(1, trangCanTai), tongTrang);
                    final List<DichVu> ds = dichVuDAO.layDanhSachPhanTrang(
                            tuKhoa, maKyNang, hieuLuc, trangHopLe, PhanTrangPanel.SO_DONG_MOI_TRANG);

                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                return;
                            }
                            trangHienTai = trangHopLe;
                            if (dsKN != null) {
                                capNhatComboKyNang(dsKN, maKyNang);
                            }
                            if (dsNhom != null) {
                                danhSachNhomDichVu.clear();
                                danhSachNhomDichVu.addAll(dsNhom);
                            }
                            capNhatBang(ds, tong);
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                return;
                            }
                            JOptionPane.showMessageDialog(
                                    DichVuPanel.this,
                                    "Không tải được danh mục dịch vụ: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-load-dichvu");
        luong.setDaemon(true);
        luong.start();
    }

    private void capNhatComboKyNang(List<KyNang> dsKN, String maDangChon) {
        danhMucKyNang.clear();
        danhMucKyNang.addAll(dsKN);

        dangNapComboKyNang = true;
        try {
            cmbKyNang.removeAllItems();
            cmbKyNang.addItem(new MucLoc("TAT_CA", "Kỹ năng: Tất cả"));
            int chiSoChon = 0;
            for (int i = 0; i < dsKN.size(); i++) {
                KyNang kn = dsKN.get(i);
                cmbKyNang.addItem(new MucLoc(kn.getMaKyNang(), "Kỹ năng: " + kn.getTenKyNang()));
                if (kn.getMaKyNang().equals(maDangChon)) {
                    chiSoChon = i + 1;
                }
            }
            cmbKyNang.setSelectedIndex(chiSoChon);
        } finally {
            dangNapComboKyNang = false;
        }
    }

    private void capNhatBang(List<DichVu> ds, int tong) {
        danhSachHienTai.clear();
        danhSachHienTai.addAll(ds);
        modelBang.setRowCount(0);

        for (DichVu dv : ds) {
            String tenKyNang = dv.getKyNang() == null ? "Không yêu cầu" : dv.getKyNang().getTenKyNang();
            String donGiaText = DinhDangUtil.dinhDangTien(dv.getDonGia())
                    + " / " + dv.getDonViTinh().toLowerCase();
            modelBang.addRow(new Object[] {
                    dv.getMaDichVu(),
                    dv.getTenDichVu(),
                    tenKyNang,
                    dv.getThoiGianDuKienPhut() + " phút",
                    donGiaText,
                    dv.isHoatDong() ? "Đang áp dụng" : "Ngừng áp dụng",
                    "",
                    entity.TinhTienVAT.dinhDangThueSuat(dv.getThueSuatVAT())
            });
        }
        pnlPhanTrang.capNhatDuLieu(trangHienTai, tong);
    }

    private void moDialogDichVu(DichVu dichVu) {
        if (!SessionNguoiDung.daDangNhap() || !"QUAN_LY".equals(SessionNguoiDung.getVaiTro())) {
            JOptionPane.showMessageDialog(this, "Chỉ tài khoản Quản lý mới được cập nhật dịch vụ và VAT.",
                    "Không đủ quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        DichVuDialog dialog = new DichVuDialog(owner, dichVuDAO, dichVu, danhMucKyNang, danhSachNhomDichVu);
        dialog.setVisible(true);
        if (dialog.isDaLuuThanhCong()) {
            taiDuLieu(true);
        }
    }

    private static class MucLoc {
        final String ma;
        final String nhan;

        MucLoc(String ma, String nhan) {
            this.ma = ma;
            this.nhan = nhan;
        }

        @Override
        public String toString() {
            return nhan;
        }
    }

    private static class RendererTenDichVu extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            lbl.setBackground(Color.WHITE);
            return lbl;
        }
    }

    private static class RendererSoCanPhai extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final Color mauChu;

        RendererSoCanPhai(Color mauChu) {
            this.mauChu = mauChu;
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lbl.setForeground(mauChu);
            lbl.setBackground(Color.WHITE);
            return lbl;
        }
    }

    private static class RendererHieuLuc implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String nhan = value == null ? "" : value.toString();
            boolean dangApDung = "Đang áp dụng".equals(nhan);
            Color nen = dangApDung ? ThemeFlatLaf.MAU_CHINH_NHE : ThemeFlatLaf.MAU_NEN_CHI_DOC;
            Color chu = dangApDung ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_PHU;
            Color vien = dangApDung ? ThemeFlatLaf.MAU_CHINH_VIEN : ThemeFlatLaf.MAU_VIEN;

            JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 11));
            pnl.setBackground(Color.WHITE);
            pnl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            NhanBoGocLabel pill = new NhanBoGocLabel(nhan, 6, nen, chu, vien, 4, 10);
            pill.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            pnl.add(pill);
            return pnl;
        }
    }

    private static JButton taoNutNhoPhu(String nhan) {
        JButton btn = ThemeFlatLaf.taoNutPhu(nhan);
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 4,10,4,10; borderColor: #D1DFDC; hoverBackground: #F2F5F4");
        return btn;
    }

    private static JButton taoNutSuaBang() {
        JButton btn = ThemeFlatLaf.taoNutPhu("Chỉnh sửa");
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 4,12,4,12; borderColor: #D1DFDC; hoverBackground: #F2F5F4");
        return btn;
    }

    private static class RendererThaoTac implements TableCellRenderer {
        private final JPanel pnl;

        RendererThaoTac() {
            pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 10));
            pnl.setBackground(Color.WHITE);
            pnl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            pnl.add(taoNutSuaBang());
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            return pnl;
        }
    }

    private class EditorThaoTac extends AbstractCellEditor implements TableCellEditor {
        private static final long serialVersionUID = 1L;
        private final JPanel pnl;
        private int dongDangChon = -1;

        EditorThaoTac() {
            pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 10));
            pnl.setBackground(Color.WHITE);
            pnl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));

            JButton btnSua = taoNutSuaBang();
            btnSua.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int idx = dongDangChon;
                    fireEditingStopped();
                    if (idx >= 0 && idx < danhSachHienTai.size()) {
                        moDialogDichVu(danhSachHienTai.get(idx));
                    }
                }
            });
            pnl.add(btnSua);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                                                     int row, int column) {
            dongDangChon = table.convertRowIndexToModel(row);
            return pnl;
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }

        @Override
        public boolean isCellEditable(EventObject e) {
            return true;
        }
    }
}
