package ui.screen.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.PhieuNhapKhoDAO;
import entity.BienDongKho;
import entity.NhanVien;
import entity.PhuTung;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.BorderFactory;
import javax.swing.JButton;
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
import javax.swing.table.TableCellRenderer;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import utils.DinhDangUtil;

/** Màn hình nhật ký biến động kho (nhập, cấp sửa chữa, hoàn kho). */
public class NhatKyKhoPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int COT_LOAI = 1;
    private static final int COT_MA_VT = 2;
    private static final int COT_BIEN_DONG = 4;
    private static final int COT_TON_TRUOC_SAU = 5;
    private static final int COT_THOI_DIEM = 7;

    private final transient PhieuNhapKhoDAO phieuNhapKhoDAO;
    private final transient AtomicLong phienTaiDuLieu = new AtomicLong(0);

    private final JButton btnTatCa;
    private final JButton btnNhapKho;
    private final JButton btnCapSuaChua;
    private final JButton btnHoanKho;
    private final JTextField txtTimKiem;
    private final JTextField txtTuNgay;
    private final JTextField txtDenNgay;
    private final JButton btnLocNgay;
    private final JButton btnDatLai;
    private final DefaultTableModel modelBang;
    private final JTable tblNhatKy;
    private final PhanTrangPanel pnlPhanTrang;
    private final Timer timerTimKiem;

    private String loaiDangLoc = "TAT_CA";
    private int trangHienTai = 1;
    private boolean dangDatLaiLoc;

    /** Khởi tạo panel nhật ký biến động kho. */
    public NhatKyKhoPanel(PhieuNhapKhoDAO phieuNhapKhoDAO) {
        this.phieuNhapKhoDAO = phieuNhapKhoDAO == null ? new PhieuNhapKhoDAO() : phieuNhapKhoDAO;

        setLayout(new BorderLayout(0, 12));
        setOpaque(false);

        JPanel pnlBoLocTong = new JPanel(new BorderLayout(0, 8));
        pnlBoLocTong.setOpaque(false);

        // Hang 1: 4 nut loai giao dich ben trai + O tim kiem ben phai (khong tran ngang o 1280x768)
        JPanel pnlHang1 = new JPanel(new BorderLayout(12, 0));
        pnlHang1.setOpaque(false);

        JPanel pnlNutLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlNutLoc.setOpaque(false);

        btnTatCa = taoNutLoc("Tất cả giao dịch", "TAT_CA");
        btnNhapKho = taoNutLoc("Nhập kho", "NHAP_KHO");
        btnCapSuaChua = taoNutLoc("Cấp sửa chữa", "CAP_SUA_CHUA");
        btnHoanKho = taoNutLoc("Hoàn về kho", "HOAN_KHO");

        pnlNutLoc.add(btnTatCa);
        pnlNutLoc.add(btnNhapKho);
        pnlNutLoc.add(btnCapSuaChua);
        pnlNutLoc.add(btnHoanKho);

        txtTimKiem = ThemeFlatLaf.taoOTimKiem("Tìm chứng từ, vật tư, người thực hiện...", 24);
        txtTimKiem.setPreferredSize(new Dimension(280, 34));

        pnlHang1.add(pnlNutLoc, BorderLayout.WEST);
        pnlHang1.add(txtTimKiem, BorderLayout.EAST);

        // Hang 2: Bo loc khoang ngay (Tu ngay - Den ngay) + Loc ngay + Dat lai
        JPanel pnlHang2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlHang2.setOpaque(false);

        JLabel lblTu = new JLabel("Từ ngày:");
        lblTu.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTu.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        txtTuNgay = ThemeFlatLaf.taoOThongTin("dd/MM/yyyy", 9);
        txtTuNgay.setPreferredSize(new Dimension(112, 32));
        txtTuNgay.setToolTipText("Lọc từ ngày (định dạng dd/MM/yyyy)");

        JLabel lblDen = new JLabel("Đến ngày:");
        lblDen.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblDen.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        txtDenNgay = ThemeFlatLaf.taoOThongTin("dd/MM/yyyy", 9);
        txtDenNgay.setPreferredSize(new Dimension(112, 32));
        txtDenNgay.setToolTipText("Lọc đến hết ngày (định dạng dd/MM/yyyy)");

        btnLocNgay = ThemeFlatLaf.taoNutPhu("Lọc ngày");
        btnLocNgay.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btnLocNgay.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 5,11,5,11; borderColor: #9CD8BC; hoverBackground: #E2F3EB");
        btnLocNgay.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                trangHienTai = 1;
                taiDuLieu();
            }
        });

        btnDatLai = ThemeFlatLaf.taoNutPhu("Đặt lại");
        btnDatLai.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btnDatLai.setToolTipText("Xóa toàn bộ bộ lọc nhật ký kho");
        btnDatLai.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 5,11,5,11; borderColor: #D1DFDC; hoverBackground: #F2F5F4");
        btnDatLai.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                datLaiBoLoc();
            }
        });

        ActionListener enterLocNgay = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                trangHienTai = 1;
                taiDuLieu();
            }
        };
        txtTuNgay.addActionListener(enterLocNgay);
        txtDenNgay.addActionListener(enterLocNgay);

        pnlHang2.add(lblTu);
        pnlHang2.add(txtTuNgay);
        pnlHang2.add(lblDen);
        pnlHang2.add(txtDenNgay);
        pnlHang2.add(btnLocNgay);
        pnlHang2.add(btnDatLai);

        pnlBoLocTong.add(pnlHang1, BorderLayout.NORTH);
        pnlBoLocTong.add(pnlHang2, BorderLayout.SOUTH);
        add(pnlBoLocTong, BorderLayout.NORTH);

        String[] cot = {
                "CHỨNG TỪ", "LOẠI GIAO DỊCH", "MÃ VT", "TÊN VẬT TƯ", "BIẾN ĐỘNG",
                "TỒN TRƯỚC → SAU", "HỒ SƠ / NGƯỜI THỰC HIỆN", "THỜI ĐIỂM"
        };
        modelBang = new DefaultTableModel(cot, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblNhatKy = new JTable(modelBang);
        ThemeFlatLaf.chuanHoaBang(tblNhatKy);
        tblNhatKy.setRowHeight(48);
        tblNhatKy.setRowSelectionAllowed(false);

        tblNhatKy.getColumnModel().getColumn(0).setPreferredWidth(100);
        tblNhatKy.getColumnModel().getColumn(COT_LOAI).setPreferredWidth(125);
        tblNhatKy.getColumnModel().getColumn(COT_MA_VT).setPreferredWidth(72);
        tblNhatKy.getColumnModel().getColumn(3).setPreferredWidth(210);
        tblNhatKy.getColumnModel().getColumn(COT_BIEN_DONG).setPreferredWidth(95);
        tblNhatKy.getColumnModel().getColumn(COT_TON_TRUOC_SAU).setPreferredWidth(120);
        tblNhatKy.getColumnModel().getColumn(6).setPreferredWidth(220);
        tblNhatKy.getColumnModel().getColumn(COT_THOI_DIEM).setPreferredWidth(125);

        tblNhatKy.getColumnModel().getColumn(0).setCellRenderer(new RendererDam());
        tblNhatKy.getColumnModel().getColumn(COT_LOAI).setCellRenderer(new RendererLoaiGiaoDich());
        tblNhatKy.getColumnModel().getColumn(COT_MA_VT).setCellRenderer(new RendererDam());
        tblNhatKy.getColumnModel().getColumn(COT_BIEN_DONG).setCellRenderer(new RendererBienDong());
        tblNhatKy.getColumnModel().getColumn(COT_TON_TRUOC_SAU).setCellRenderer(new RendererCanPhai());
        tblNhatKy.getColumnModel().getColumn(COT_THOI_DIEM).setCellRenderer(new RendererCanPhai());

        JScrollPane scrBang = new JScrollPane(tblNhatKy);
        scrBang.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrBang.getViewport().setBackground(Color.WHITE);
        scrBang.getVerticalScrollBar().setUnitIncrement(16);
        add(scrBang, BorderLayout.CENTER);

        pnlPhanTrang = new PhanTrangPanel(0);
        pnlPhanTrang.datSuKienChuyenTrang(new PhanTrangPanel.SuKienChuyenTrang() {
            @Override
            public void khiChuyenTrang(int trangMoi) {
                trangHienTai = trangMoi;
                taiDuLieu();
            }
        });
        add(pnlPhanTrang, BorderLayout.SOUTH);

        timerTimKiem = new Timer(260, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                trangHienTai = 1;
                taiDuLieu();
            }
        });
        timerTimKiem.setRepeats(false);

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

        capNhatStyleNutLoc();
    }

    /** Tải lại danh sách biến động kho. */
    public void lamMoi() {
        taiDuLieu();
    }

    private void datLaiBoLoc() {
        dangDatLaiLoc = true;
        try {
            timerTimKiem.stop();
            loaiDangLoc = "TAT_CA";
            txtTimKiem.setText("");
            txtTuNgay.setText("");
            txtDenNgay.setText("");
            trangHienTai = 1;
            capNhatStyleNutLoc();
        } finally {
            dangDatLaiLoc = false;
        }
        taiDuLieu();
    }

    private JButton taoNutLoc(String nhan, final String maLoai) {
        JButton btn = new JButton(nhan);
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loaiDangLoc = maLoai;
                trangHienTai = 1;
                capNhatStyleNutLoc();
                taiDuLieu();
            }
        });
        return btn;
    }

    private void capNhatStyleNutLoc() {
        apStyleNutLoc(btnTatCa, "TAT_CA".equals(loaiDangLoc));
        apStyleNutLoc(btnNhapKho, "NHAP_KHO".equals(loaiDangLoc));
        apStyleNutLoc(btnCapSuaChua, "CAP_SUA_CHUA".equals(loaiDangLoc));
        apStyleNutLoc(btnHoanKho, "HOAN_KHO".equals(loaiDangLoc));
    }

    private void apStyleNutLoc(JButton btn, boolean dangChon) {
        if (dangChon) {
            btn.setBackground(ThemeFlatLaf.MAU_CHINH_NHE);
            btn.setForeground(ThemeFlatLaf.MAU_CHINH);
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 6,12,6,12; borderColor: #9CD8BC; hoverBackground: #D5EFE2");
        } else {
            btn.setBackground(ThemeFlatLaf.MAU_NEN_APP);
            btn.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            btn.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 6,12,6,12; borderColor: #D1DFDC; hoverBackground: #E6EEEC");
        }
    }

    private LocalDate docNgayLoc(JTextField txt, String nhan) {
        String raw = txt.getText().trim();
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(raw, DINH_DANG_NGAY);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    nhan + " không đúng định dạng dd/MM/yyyy (ví dụ 04/12/2026).",
                    "Ngày lọc chưa hợp lệ",
                    JOptionPane.WARNING_MESSAGE
            );
            txt.requestFocusInWindow();
            txt.selectAll();
            throw ex;
        }
    }

    private void taiDuLieu() {
        final LocalDate tuNgay;
        final LocalDate denNgay;
        try {
            tuNgay = docNgayLoc(txtTuNgay, "Từ ngày");
            denNgay = docNgayLoc(txtDenNgay, "Đến ngày");
        } catch (DateTimeParseException ex) {
            return;
        }
        if (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Từ ngày không được lớn hơn Đến ngày.",
                    "Khoảng ngày chưa hợp lệ",
                    JOptionPane.WARNING_MESSAGE
            );
            txtTuNgay.requestFocusInWindow();
            txtTuNgay.selectAll();
            return;
        }

        final String tuKhoa = txtTimKiem.getText().trim();
        final String loai = loaiDangLoc;
        final int trangCanTai = trangHienTai;
        final long phien = phienTaiDuLieu.incrementAndGet();

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final int tong = phieuNhapKhoDAO.demBienDongKho(tuKhoa, loai, tuNgay, denNgay);
                    int tongTrang = Math.max(1, (int) Math.ceil((double) tong / PhanTrangPanel.SO_DONG_MOI_TRANG));
                    final int trangHopLe = Math.min(Math.max(1, trangCanTai), tongTrang);
                    final List<BienDongKho> ds = phieuNhapKhoDAO.layNhatKyKhoPhanTrang(
                            tuKhoa, loai, tuNgay, denNgay, trangHopLe, PhanTrangPanel.SO_DONG_MOI_TRANG);

                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                return;
                            }
                            trangHienTai = trangHopLe;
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
                                    NhatKyKhoPanel.this,
                                    "Không tải được nhật ký kho: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-load-nhatky-kho");
        luong.setDaemon(true);
        luong.start();
    }

    private void capNhatBang(List<BienDongKho> ds, int tong) {
        modelBang.setRowCount(0);
        for (BienDongKho bdk : ds) {
            PhuTung pt = bdk.getPhuTung();
            NhanVien nv = bdk.getNguoiThucHien();
            double delta = bdk.getSoLuongThayDoi();
            String dau = delta >= 0 ? "+" : "-";
            String bienDongText = dau + DinhDangUtil.dinhDangSoLuong(Math.abs(delta))
                    + " " + pt.getDonViTinh();
            String tonTruocSau = DinhDangUtil.dinhDangSoLuong(bdk.getTonTruoc())
                    + " → " + DinhDangUtil.dinhDangSoLuong(bdk.getTonSau())
                    + " " + pt.getDonViTinh();
            String nguoiThucHien = nv.getHoTen() + " (" + nv.getMaNhanVien() + ")";
            if (!bdk.getLyDo().isEmpty()) {
                nguoiThucHien = nguoiThucHien + " · " + bdk.getLyDo();
            }

            modelBang.addRow(new Object[] {
                    bdk.getMaChungTu(),
                    bdk.getTenLoaiHienThi(),
                    pt.getMaPhuTung(),
                    pt.getTenPhuTung(),
                    bienDongText,
                    tonTruocSau,
                    nguoiThucHien,
                    DinhDangUtil.dinhDangNgayGio(bdk.getThoiDiem())
            });
        }
        pnlPhanTrang.capNhatDuLieu(trangHienTai, tong);
    }

    private static class RendererDam extends DefaultTableCellRenderer {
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

    private static class RendererCanPhai extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        RendererCanPhai() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            lbl.setBackground(Color.WHITE);
            return lbl;
        }
    }

    private static class RendererBienDong extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        RendererBienDong() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            String text = value == null ? "" : value.toString();
            lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lbl.setForeground(text.startsWith("-") ? ThemeFlatLaf.MAU_CAM_CHU : ThemeFlatLaf.MAU_CHINH);
            lbl.setBackground(Color.WHITE);
            return lbl;
        }
    }

    private static class RendererLoaiGiaoDich implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String loai = value == null ? "" : value.toString();
            Color nen;
            Color chu;
            Color vien;
            if ("Cấp sửa chữa".equals(loai)) {
                nen = ThemeFlatLaf.MAU_CAM_NEN;
                chu = ThemeFlatLaf.MAU_CAM_CHU;
                vien = ThemeFlatLaf.MAU_CAM_VIEN;
            } else if ("Hoàn về kho".equals(loai)) {
                nen = ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN;
                chu = ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU;
                vien = ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN;
            } else {
                nen = ThemeFlatLaf.MAU_CHINH_NHE;
                chu = ThemeFlatLaf.MAU_CHINH;
                vien = ThemeFlatLaf.MAU_CHINH_VIEN;
            }

            JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 10));
            pnl.setBackground(Color.WHITE);
            pnl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            NhanBoGocLabel pill = new NhanBoGocLabel(loai, 6, nen, chu, vien, 4, 10);
            pill.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            pnl.add(pill);
            return pnl;
        }
    }
}
