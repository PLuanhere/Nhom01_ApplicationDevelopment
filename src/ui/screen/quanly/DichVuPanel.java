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
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EventObject;
import java.util.List;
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
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.quanly.DichVuDialog;
import utils.DinhDangUtil;

/**
 * Man hinh 04.4: Danh muc Dich vu & Bang gia tien cong (phan trang 10 dong/trang).
 */
public class DichVuPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int COT_THOI_LUONG = 2;
    private static final int COT_DON_GIA = 3;
    private static final int COT_HIEU_LUC = 4;
    private static final int COT_THAO_TAC = 5;

    private final transient DichVuDAO dichVuDAO = new DichVuDAO();
    private final transient NhanVienDAO nhanVienDAO = new NhanVienDAO();
    private final transient List<DichVu> danhSachHienTai = new ArrayList<>();
    private final transient List<KyNang> danhMucKyNang = new ArrayList<>();

    private final JTextField txtTimKiem;
    private final JComboBox<MucLoc> cmbKyNang;
    private final JComboBox<MucLoc> cmbHieuLuc;
    private final JButton btnThemDichVu;
    private final DefaultTableModel modelBang;
    private final JTable tblDichVu;
    private final PhanTrangPanel pnlPhanTrang;
    private final Timer timerTimKiem;

    private int trangHienTai = 1;
    private boolean dangNapComboKyNang;

    /**
     * Khoi tao man hinh Danh muc Dich vu & Bang gia (04.4).
     */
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

        pnlComboPhai.add(cmbKyNang);
        pnlComboPhai.add(cmbHieuLuc);

        pnlBoLoc.add(txtTimKiem, BorderLayout.WEST);
        pnlBoLoc.add(pnlComboPhai, BorderLayout.EAST);
        pnlThe.add(pnlBoLoc, BorderLayout.NORTH);

        // Bang 6 cot dung Figma 04.4
        String[] cot = {"MÃ · TÊN DỊCH VỤ", "KỸ NĂNG YÊU CẦU", "THỜI LƯỢNG", "ĐƠN GIÁ", "HIỆU LỰC", "THAO TÁC"};
        modelBang = new DefaultTableModel(cot, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == COT_THAO_TAC;
            }
        };

        tblDichVu = new JTable(modelBang);
        ThemeFlatLaf.chuanHoaBang(tblDichVu);
        tblDichVu.setRowHeight(52);
        tblDichVu.setRowSelectionAllowed(false);

        tblDichVu.getColumnModel().getColumn(0).setPreferredWidth(310);
        tblDichVu.getColumnModel().getColumn(1).setPreferredWidth(155);
        tblDichVu.getColumnModel().getColumn(COT_THOI_LUONG).setPreferredWidth(105);
        tblDichVu.getColumnModel().getColumn(COT_DON_GIA).setPreferredWidth(155);
        tblDichVu.getColumnModel().getColumn(COT_HIEU_LUC).setPreferredWidth(135);
        tblDichVu.getColumnModel().getColumn(COT_THAO_TAC).setPreferredWidth(115);

        tblDichVu.getColumnModel().getColumn(0).setCellRenderer(new RendererTenDichVu());
        tblDichVu.getColumnModel().getColumn(COT_THOI_LUONG).setCellRenderer(
                new RendererSoCanPhai(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        tblDichVu.getColumnModel().getColumn(COT_DON_GIA).setCellRenderer(
                new RendererSoCanPhai(ThemeFlatLaf.MAU_CHINH));
        tblDichVu.getColumnModel().getColumn(COT_HIEU_LUC).setCellRenderer(new RendererHieuLuc());
        tblDichVu.getColumnModel().getColumn(COT_THAO_TAC).setCellRenderer(new RendererThaoTac());
        tblDichVu.getColumnModel().getColumn(COT_THAO_TAC).setCellEditor(new EditorThaoTac());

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

    /**
     * Tai lai danh muc ky nang va bang dich vu tu SQL Server.
     */
    public void lamMoi() {
        taiDuLieu();
    }

    private void ganSuKienLoc() {
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                timerTimKiem.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                timerTimKiem.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                timerTimKiem.restart();
            }
        });

        cmbKyNang.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (dangNapComboKyNang) {
                    return;
                }
                trangHienTai = 1;
                taiDuLieu();
            }
        });

        cmbHieuLuc.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                trangHienTai = 1;
                taiDuLieu();
            }
        });
    }

    private void taiDuLieu() {
        if (tblDichVu.isEditing()) {
            tblDichVu.getCellEditor().stopCellEditing();
        }
        final String tuKhoa = txtTimKiem.getText().trim();
        MucLoc mucKN = (MucLoc) cmbKyNang.getSelectedItem();
        final String maKyNang = mucKN == null ? "TAT_CA" : mucKN.ma;
        MucLoc mucHL = (MucLoc) cmbHieuLuc.getSelectedItem();
        final String hieuLuc = mucHL == null ? "TAT_CA" : mucHL.ma;
        final int trangCanTai = trangHienTai;

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<KyNang> dsKN = nhanVienDAO.layTatCaKyNang();
                    final int tong = dichVuDAO.demDichVu(tuKhoa, maKyNang, hieuLuc);
                    int tongTrang = Math.max(1, (int) Math.ceil((double) tong / PhanTrangPanel.SO_DONG_MOI_TRANG));
                    final int trangHopLe = Math.min(Math.max(1, trangCanTai), tongTrang);
                    final List<DichVu> ds = dichVuDAO.layDanhSachPhanTrang(
                            tuKhoa, maKyNang, hieuLuc, trangHopLe, PhanTrangPanel.SO_DONG_MOI_TRANG);

                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            trangHienTai = trangHopLe;
                            capNhatComboKyNang(dsKN, maKyNang);
                            capNhatBang(ds, tong);
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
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
                    dv.getMaDichVu() + " · " + dv.getTenDichVu(),
                    tenKyNang,
                    dv.getThoiGianDuKienPhut() + " phút",
                    donGiaText,
                    dv.isHoatDong() ? "Đang áp dụng" : "Ngừng áp dụng",
                    ""
            });
        }
        pnlPhanTrang.capNhatDuLieu(trangHienTai, tong);
    }

    private void moDialogDichVu(DichVu dichVu) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        DichVuDialog dialog = new DichVuDialog(owner, dichVuDAO, dichVu, danhMucKyNang);
        dialog.setVisible(true);
        if (dialog.isDaLuuThanhCong()) {
            taiDuLieu();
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
