package ui.screen.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.NhanVienDAO;
import entity.HoSoNhanVien;
import entity.KyNang;
import entity.NhanVien;
import entity.TaiKhoan;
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
import ui.dialog.quanly.NhanVienKyNangDialog;
import utils.MatKhauUtil;

/** Màn hình quản lý nhân viên và kỹ năng chuyên môn. */
public class NhanVienPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int COT_MA_NV = 0;
    private static final int COT_HO_TEN = 1;
    private static final int COT_TRANG_THAI = 4;
    private static final int COT_THAO_TAC = 5;

    private final transient NhanVienDAO nhanVienDAO = new NhanVienDAO();
    private final transient List<HoSoNhanVien> danhSachHienTai = new ArrayList<>();
    private final transient List<KyNang> danhMucKyNang = new ArrayList<>();
    private final transient AtomicLong phienTaiDuLieu = new AtomicLong(0);

    private final JTextField txtTimKiem;
    private final JComboBox<MucLoc> cmbVaiTro;
    private final JComboBox<MucLoc> cmbTrangThai;
    private final JButton btnDatLaiLoc;
    private final JButton btnThemNhanVien;
    private final DefaultTableModel modelBang;
    private final JTable tblNhanVien;
    private final PhanTrangPanel pnlPhanTrang;
    private final Timer timerTimKiem;

    private int trangHienTai = 1;
    private boolean dangDatLaiLoc;

    /** Khởi tạo màn hình quản lý nhân viên và kỹ năng. */
    public NhanVienPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Tieu de + nut "+ Them nhan vien"
        JPanel pnlHeader = new JPanel(new BorderLayout(12, 0));
        pnlHeader.setOpaque(false);

        JPanel pnlTieuDe = new JPanel();
        pnlTieuDe.setLayout(new BoxLayout(pnlTieuDe, BoxLayout.Y_AXIS));
        pnlTieuDe.setOpaque(false);

        JLabel lblTieuDe = new JLabel("Nhân viên & Kỹ năng");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblMoTa = new JLabel("Kỹ năng là căn cứ để hệ thống tự động phân công NV kiểm tra và thợ sửa chữa "
                + "(hoặc xếp hàng chờ).");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTieuDe.add(lblTieuDe);
        pnlTieuDe.add(Box.createVerticalStrut(3));
        pnlTieuDe.add(lblMoTa);

        btnThemNhanVien = ThemeFlatLaf.taoNutChinh("+ Thêm nhân viên");
        btnThemNhanVien.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                moDialogNhanVien(null);
            }
        });

        JPanel pnlNutPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNutPhai.setOpaque(false);
        pnlNutPhai.add(btnThemNhanVien);

        pnlHeader.add(pnlTieuDe, BorderLayout.CENTER);
        pnlHeader.add(pnlNutPhai, BorderLayout.EAST);
        add(pnlHeader, BorderLayout.NORTH);

        // Khung the trang chua bo loc + bang + phan trang
        TheBoGocPanel pnlThe = new TheBoGocPanel(new BorderLayout(0, 12), 10, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlThe.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JPanel pnlBoLoc = new JPanel(new BorderLayout(12, 0));
        pnlBoLoc.setOpaque(false);

        txtTimKiem = ThemeFlatLaf.taoOTimKiem("Tìm tên, mã NV hoặc số điện thoại...", 28);
        txtTimKiem.setPreferredSize(new Dimension(320, 34));

        JPanel pnlComboPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlComboPhai.setOpaque(false);

        cmbVaiTro = new JComboBox<>(new MucLoc[] {
                new MucLoc("TAT_CA", "Vai trò: Tất cả 4 vai trò"),
                new MucLoc("QUAN_LY", "Vai trò: Quản lý"),
                new MucLoc("LE_TAN", "Vai trò: Lễ tân"),
                new MucLoc("NHAN_VIEN_KIEM_TRA", "Vai trò: NV Kiểm tra"),
                new MucLoc("NHAN_VIEN_SUA_CHUA", "Vai trò: NV Sửa chữa")
        });
        cmbVaiTro.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        cmbVaiTro.setPreferredSize(new Dimension(190, 34));

        cmbTrangThai = new JComboBox<>(new MucLoc[] {
                new MucLoc("TAT_CA", "Tài khoản: Tất cả"),
                new MucLoc("DANG_HOAT_DONG", "Tài khoản: Đang hoạt động"),
                new MucLoc("BI_KHOA", "Tài khoản: Đã khóa"),
                new MucLoc("DA_NGHI", "Nhân sự: Đã nghỉ")
        });
        cmbTrangThai.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        cmbTrangThai.setPreferredSize(new Dimension(185, 34));

        btnDatLaiLoc = taoNutNhoBang("Đặt lại");
        btnDatLaiLoc.setToolTipText("Xóa bộ lọc và tải lại danh sách (F5)");
        btnDatLaiLoc.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                datLaiBoLoc();
            }
        });

        pnlComboPhai.add(cmbVaiTro);
        pnlComboPhai.add(cmbTrangThai);
        pnlComboPhai.add(btnDatLaiLoc);

        pnlBoLoc.add(txtTimKiem, BorderLayout.WEST);
        pnlBoLoc.add(pnlComboPhai, BorderLayout.EAST);
        pnlThe.add(pnlBoLoc, BorderLayout.NORTH);

        // Bang 6 cot: tach rieng cot Ma NV va cot Ho va ten
        String[] cot = {"MÃ NV", "HỌ VÀ TÊN", "VAI TRÒ", "KỸ NĂNG PHÂN CÔNG", "TRẠNG THÁI", "THAO TÁC"};
        modelBang = new DefaultTableModel(cot, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == COT_THAO_TAC;
            }
        };

        tblNhanVien = new JTable(modelBang);
        ThemeFlatLaf.chuanHoaBang(tblNhanVien);
        tblNhanVien.setRowHeight(52);
        tblNhanVien.setRowSelectionAllowed(false);

        tblNhanVien.getColumnModel().getColumn(COT_MA_NV).setPreferredWidth(85);
        tblNhanVien.getColumnModel().getColumn(COT_HO_TEN).setPreferredWidth(195);
        tblNhanVien.getColumnModel().getColumn(2).setPreferredWidth(125);
        tblNhanVien.getColumnModel().getColumn(3).setPreferredWidth(240);
        tblNhanVien.getColumnModel().getColumn(COT_TRANG_THAI).setPreferredWidth(130);
        tblNhanVien.getColumnModel().getColumn(COT_THAO_TAC).setPreferredWidth(210);

        tblNhanVien.getColumnModel().getColumn(COT_MA_NV).setCellRenderer(new RendererTenNhanVien());
        tblNhanVien.getColumnModel().getColumn(COT_HO_TEN).setCellRenderer(new RendererTenNhanVien());
        tblNhanVien.getColumnModel().getColumn(COT_TRANG_THAI).setCellRenderer(new RendererTrangThai());
        tblNhanVien.getColumnModel().getColumn(COT_THAO_TAC).setCellRenderer(new RendererThaoTac());
        tblNhanVien.getColumnModel().getColumn(COT_THAO_TAC).setCellEditor(new EditorThaoTac());
        tblNhanVien.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int viewRow = tblNhanVien.rowAtPoint(e.getPoint());
                    int viewCol = tblNhanVien.columnAtPoint(e.getPoint());
                    if (viewRow >= 0 && viewCol != COT_THAO_TAC) {
                        int modelRow = tblNhanVien.convertRowIndexToModel(viewRow);
                        if (modelRow >= 0 && modelRow < danhSachHienTai.size()) {
                            moDialogNhanVien(danhSachHienTai.get(modelRow));
                        }
                    }
                }
            }
        });

        JScrollPane scrBang = new JScrollPane(tblNhanVien);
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

    /** Tải lại danh mục kỹ năng và danh sách nhân viên. */
    public void lamMoi() {
        taiDuLieu(true);
    }

    private void datLaiBoLoc() {
        dangDatLaiLoc = true;
        try {
            timerTimKiem.stop();
            txtTimKiem.setText("");
            cmbVaiTro.setSelectedIndex(0);
            cmbTrangThai.setSelectedIndex(0);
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

        ActionListener locLai = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (dangDatLaiLoc) {
                    return;
                }
                trangHienTai = 1;
                taiDuLieu(false);
            }
        };
        cmbVaiTro.addActionListener(locLai);
        cmbTrangThai.addActionListener(locLai);
    }

    private void taiDuLieu() {
        taiDuLieu(false);
    }

    private void taiDuLieu(final boolean taiLaiDanhMucKyNang) {
        if (tblNhanVien.isEditing()) {
            tblNhanVien.getCellEditor().stopCellEditing();
        }
        final String tuKhoa = txtTimKiem.getText().trim();
        final String vaiTro = ((MucLoc) cmbVaiTro.getSelectedItem()).ma;
        final String trangThai = ((MucLoc) cmbTrangThai.getSelectedItem()).ma;
        final int trangCanTai = trangHienTai;
        final boolean canTaiKyNang = taiLaiDanhMucKyNang || danhMucKyNang.isEmpty();
        final long phien = phienTaiDuLieu.incrementAndGet();

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<KyNang> dsKyNang = canTaiKyNang ? nhanVienDAO.layTatCaKyNang() : null;
                    final int tong = nhanVienDAO.demNhanVien(tuKhoa, vaiTro, trangThai);
                    int tongTrang = Math.max(1, (int) Math.ceil((double) tong / PhanTrangPanel.SO_DONG_MOI_TRANG));
                    final int trangHopLe = Math.min(Math.max(1, trangCanTai), tongTrang);
                    final List<HoSoNhanVien> ds = nhanVienDAO.layDanhSachPhanTrang(
                            tuKhoa, vaiTro, trangThai, trangHopLe, PhanTrangPanel.SO_DONG_MOI_TRANG);

                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                return;
                            }
                            trangHienTai = trangHopLe;
                            if (dsKyNang != null) {
                                danhMucKyNang.clear();
                                danhMucKyNang.addAll(dsKyNang);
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
                                    NhanVienPanel.this,
                                    "Không tải được danh sách nhân viên: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-load-nhanvien");
        luong.setDaemon(true);
        luong.start();
    }

    private void capNhatBang(List<HoSoNhanVien> ds, int tong) {
        danhSachHienTai.clear();
        danhSachHienTai.addAll(ds);
        modelBang.setRowCount(0);

        for (HoSoNhanVien hs : ds) {
            NhanVien nv = hs.getNhanVien();
            TaiKhoan tk = hs.getTaiKhoan();
            String tenVaiTro = tk != null ? tk.getTenVaiTroHienThi() : dinhDangTenVaiTro(nv.getBoPhan());
            modelBang.addRow(new Object[] {
                    nv.getMaNhanVien(),
                    nv.getHoTen(),
                    tenVaiTro,
                    hs.getChuoiKyNangHienThi(),
                    hs.getTrangThaiVanHanh(),
                    ""
            });
        }
        pnlPhanTrang.capNhatDuLieu(trangHienTai, tong);
    }

    private void moDialogNhanVien(HoSoNhanVien hoSo) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        NhanVienKyNangDialog dialog = new NhanVienKyNangDialog(owner, nhanVienDAO, hoSo, danhMucKyNang);
        dialog.setVisible(true);
        if (dialog.isDaLuuThanhCong()) {
            taiDuLieu();
        }
    }

    private void xuLyDatLaiMatKhau(final HoSoNhanVien hoSo) {
        final NhanVien nv = hoSo.getNhanVien();
        int chon = JOptionPane.showConfirmDialog(
                this,
                "Đặt lại mật khẩu cho nhân viên " + nv.getHoTen() + " (" + nv.getMaNhanVien() + ")?\n"
                        + "Mật khẩu mới sẽ là \"" + MatKhauUtil.MAT_KHAU_MAC_DINH
                        + "\" và nhân viên bắt buộc phải đổi mật khẩu ở lần đăng nhập kế tiếp.",
                "Xác nhận đặt lại mật khẩu",
                JOptionPane.YES_NO_OPTION
        );
        if (chon != JOptionPane.YES_OPTION) {
            return;
        }

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    nhanVienDAO.datLaiMatKhauMacDinh(nv.getMaNhanVien());
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(
                                    NhanVienPanel.this,
                                    "Đã đặt lại mật khẩu tài khoản " + nv.getMaNhanVien()
                                            + " về \"" + MatKhauUtil.MAT_KHAU_MAC_DINH + "\".",
                                    "Đặt lại mật khẩu thành công",
                                    JOptionPane.INFORMATION_MESSAGE
                            );
                            taiDuLieu();
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(
                                    NhanVienPanel.this,
                                    "Không thể đặt lại mật khẩu: " + ex.getMessage(),
                                    "Lỗi",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-reset-mk");
        luong.setDaemon(true);
        luong.start();
    }

    private String dinhDangTenVaiTro(String boPhan) {
        if ("QUAN_LY".equals(boPhan)) {
            return "Quản lý";
        }
        if ("LE_TAN".equals(boPhan)) {
            return "Lễ tân";
        }
        if ("NHAN_VIEN_KIEM_TRA".equals(boPhan)) {
            return "NV Kiểm tra";
        }
        return "NV Sửa chữa";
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

    private static class RendererTenNhanVien extends DefaultTableCellRenderer {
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

    private static class RendererTrangThai implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String trangThai = value == null ? "" : value.toString();
            Color nen;
            Color chu;
            Color vien;

            if ("Đang kiểm tra".equals(trangThai) || "Đang sửa".equals(trangThai)) {
                nen = ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN;
                chu = ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU;
                vien = ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN;
            } else if ("TK bị khóa".equals(trangThai)) {
                nen = ThemeFlatLaf.MAU_DO_NEN;
                chu = ThemeFlatLaf.MAU_DO_CHU;
                vien = ThemeFlatLaf.MAU_DO_VIEN;
            } else if ("Đã nghỉ".equals(trangThai)) {
                nen = ThemeFlatLaf.MAU_NEN_CHI_DOC;
                chu = ThemeFlatLaf.MAU_CHU_PHU;
                vien = ThemeFlatLaf.MAU_VIEN;
            } else {
                nen = ThemeFlatLaf.MAU_CHINH_NHE;
                chu = ThemeFlatLaf.MAU_CHINH;
                vien = ThemeFlatLaf.MAU_CHINH_VIEN;
            }

            JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 11));
            pnl.setBackground(Color.WHITE);
            pnl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            NhanBoGocLabel pill = new NhanBoGocLabel(trangThai, 6, nen, chu, vien, 4, 10);
            pill.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            pnl.add(pill);
            return pnl;
        }
    }

    private static JButton taoNutNhoBang(String nhan) {
        JButton btn = ThemeFlatLaf.taoNutPhu(nhan);
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 4,10,4,10; borderColor: #D1DFDC; hoverBackground: #F2F5F4");
        return btn;
    }

    private boolean laVaiTroKyThuat(int modelRow) {
        if (modelRow < 0 || modelRow >= danhSachHienTai.size()) {
            return false;
        }
        String boPhan = danhSachHienTai.get(modelRow).getNhanVien().getBoPhan();
        return "NHAN_VIEN_KIEM_TRA".equals(boPhan) || "NHAN_VIEN_SUA_CHUA".equals(boPhan);
    }

    private class RendererThaoTac implements TableCellRenderer {
        private final JPanel pnl;
        private final JButton btnSua;

        RendererThaoTac() {
            pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 10));
            pnl.setBackground(Color.WHITE);
            btnSua = taoNutNhoBang("Sửa kỹ năng");
            pnl.add(btnSua);
            pnl.add(taoNutNhoBang("Đặt lại MK"));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            int modelRow = table.convertRowIndexToModel(row);
            btnSua.setText(laVaiTroKyThuat(modelRow) ? "Sửa kỹ năng" : "Chỉnh sửa");
            return pnl;
        }
    }

    private class EditorThaoTac extends AbstractCellEditor implements TableCellEditor {
        private static final long serialVersionUID = 1L;
        private final JPanel pnl;
        private final JButton btnSua;
        private int dongDangChon = -1;

        EditorThaoTac() {
            pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 10));
            pnl.setBackground(Color.WHITE);

            btnSua = taoNutNhoBang("Sửa kỹ năng");
            JButton btnDatLaiMK = taoNutNhoBang("Đặt lại MK");

            btnSua.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int idx = dongDangChon;
                    fireEditingStopped();
                    if (idx >= 0 && idx < danhSachHienTai.size()) {
                        moDialogNhanVien(danhSachHienTai.get(idx));
                    }
                }
            });
            btnDatLaiMK.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int idx = dongDangChon;
                    fireEditingStopped();
                    if (idx >= 0 && idx < danhSachHienTai.size()) {
                        xuLyDatLaiMatKhau(danhSachHienTai.get(idx));
                    }
                }
            });

            pnl.add(btnSua);
            pnl.add(btnDatLaiMK);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                                                     int row, int column) {
            dongDangChon = table.convertRowIndexToModel(row);
            btnSua.setText(laVaiTroKyThuat(dongDangChon) ? "Sửa kỹ năng" : "Chỉnh sửa");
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
