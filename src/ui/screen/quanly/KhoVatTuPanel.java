package ui.screen.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.PhieuNhapKhoDAO;
import dao.PhuTungDAO;
import entity.PhuTung;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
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
import ui.dialog.quanly.NhapKhoDialog;
import ui.dialog.quanly.PhuTungDialog;
import utils.DinhDangUtil;
import utils.HinhAnhUtil;

/** Màn hình quản lý kho phụ tùng và vật tư tiêu hao. */
public class KhoVatTuPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Color MAU_NEN_DONG_CANH_BAO = new Color(255, 251, 235);
    private static final int COT_MA_VT = 0;
    private static final int COT_HINH_TEN = 1;
    private static final int COT_LOAI_HANG = 2;
    private static final int COT_DON_GIA = 3;
    private static final int COT_TON_THUC_TE = 4;
    private static final int COT_DANG_GIU = 5;
    private static final int COT_CO_THE_CAP = 6;
    private static final int COT_TRANG_THAI = 7;
    private static final int COT_THAO_TAC = 8;
    private static final int COT_VAT = 9;

    private static final String TAB_TON_KHO = "TON_KHO";
    private static final String TAB_SAP_HET = "SAP_HET";
    private static final String TAB_NHAT_KY = "NHAT_KY";

    private final transient PhuTungDAO phuTungDAO = new PhuTungDAO();
    private final transient PhieuNhapKhoDAO phieuNhapKhoDAO = new PhieuNhapKhoDAO();
    private final transient Runnable khiCanDongBoThongBao;
    private final transient List<PhuTung> danhSachHienTai = new ArrayList<>();
    private final transient Map<String, ImageIcon> cacheAnhNho = new HashMap<>();
    private final transient AtomicLong phienTaiDuLieu = new AtomicLong(0);

    private final NhanBoGocLabel lblCanhBaoSapHet;
    private final JButton btnThemVatTu;
    private final JButton btnNhapKhoNhanh;

    private final JButton btnTabTonKho;
    private final JButton btnTabSapHet;
    private final JButton btnTabNhatKy;

    private final CardLayout cardNoiDungTab;
    private final JPanel pnlNoiDungTab;

    private final JTextField txtTimKiem;
    private final JComboBox<MucLoc> cmbLoaiSanPham;
    private final JComboBox<MucLoc> cmbHieuLuc;
    private final JButton btnDatLaiLoc;
    private final DefaultTableModel modelBang;
    private final JTable tblKho;
    private final PhanTrangPanel pnlPhanTrang;
    private final NhatKyKhoPanel pnlNhatKyKho;
    private final Timer timerTimKiem;

    private String tabDangMo = TAB_TON_KHO;
    private int trangHienTai = 1;
    private boolean dangDatLaiLoc;

    /** Khởi tạo màn hình kho vật tư. */
    public KhoVatTuPanel(Runnable khiCanDongBoThongBao) {
        this.khiCanDongBoThongBao = khiCanDongBoThongBao;

        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Header tieu de + pill canh bao Cam + 2 nut hanh dong
        JPanel pnlHeader = new JPanel(new BorderLayout(12, 0));
        pnlHeader.setOpaque(false);

        JPanel pnlTieuDe = new JPanel();
        pnlTieuDe.setLayout(new BoxLayout(pnlTieuDe, BoxLayout.Y_AXIS));
        pnlTieuDe.setOpaque(false);

        JLabel lblTieuDe = new JLabel("Kho phụ tùng & vật tư tiêu hao");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblMoTa = new JLabel("Số có thể cấp = Tồn thực tế trừ lượng đã giữ cho phiếu đang sửa. "
                + "Hỗ trợ số lẻ theo lít.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTieuDe.add(lblTieuDe);
        pnlTieuDe.add(Box.createVerticalStrut(3));
        pnlTieuDe.add(lblMoTa);

        JPanel pnlNutPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNutPhai.setOpaque(false);

        lblCanhBaoSapHet = new NhanBoGocLabel("0 vật tư sắp hết hàng", 8,
                ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_CHU, ThemeFlatLaf.MAU_CAM_VIEN, 6, 12);
        lblCanhBaoSapHet.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblCanhBaoSapHet.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCanhBaoSapHet.setToolTipText("Bấm để lọc nhanh danh sách vật tư sắp hết hàng");
        lblCanhBaoSapHet.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                chuyenTab(TAB_SAP_HET);
            }
        });

        btnThemVatTu = ThemeFlatLaf.taoNutPhu("+ Thêm vật tư");
        btnThemVatTu.setVisible(SessionNguoiDung.daDangNhap() && "QUAN_LY".equals(SessionNguoiDung.getVaiTro()));
        btnThemVatTu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                moDialogPhuTung(null);
            }
        });

        btnNhapKhoNhanh = ThemeFlatLaf.taoNutChinh("Nhập kho");
        btnNhapKhoNhanh.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                moDialogNhapKho(null);
            }
        });

        pnlNutPhai.add(lblCanhBaoSapHet);
        pnlNutPhai.add(btnThemVatTu);
        pnlNutPhai.add(btnNhapKhoNhanh);

        pnlHeader.add(pnlTieuDe, BorderLayout.CENTER);
        pnlHeader.add(pnlNutPhai, BorderLayout.EAST);
        add(pnlHeader, BorderLayout.NORTH);

        // Khung the trang chua 3 tab + noi dung
        TheBoGocPanel pnlThe = new TheBoGocPanel(new BorderLayout(0, 12), 10, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlThe.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JPanel pnlThanhTab = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlThanhTab.setOpaque(false);

        btnTabTonKho = taoNutTab("Tồn kho hiện tại (0)", TAB_TON_KHO);
        btnTabSapHet = taoNutTab("Sắp hết hàng (0)", TAB_SAP_HET);
        btnTabNhatKy = taoNutTab("Nhật ký nhập – xuất – hoàn", TAB_NHAT_KY);

        pnlThanhTab.add(btnTabTonKho);
        pnlThanhTab.add(btnTabSapHet);
        pnlThanhTab.add(btnTabNhatKy);
        pnlThe.add(pnlThanhTab, BorderLayout.NORTH);

        // Noi dung chuyen giua view Ton kho (04.5) va view Nhat ky (04.6)
        cardNoiDungTab = new CardLayout();
        pnlNoiDungTab = new JPanel(cardNoiDungTab);
        pnlNoiDungTab.setOpaque(false);

        // View 04.5: bo loc + bang vat tu + phan trang
        JPanel pnlViewKho = new JPanel(new BorderLayout(0, 12));
        pnlViewKho.setOpaque(false);

        JPanel pnlBoLoc = new JPanel(new BorderLayout(12, 0));
        pnlBoLoc.setOpaque(false);

        txtTimKiem = ThemeFlatLaf.taoOTimKiem("Tìm mã, tên vật tư hoặc hãng sản xuất...", 28);
        txtTimKiem.setPreferredSize(new Dimension(320, 34));

        JPanel pnlComboPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlComboPhai.setOpaque(false);

        cmbLoaiSanPham = new JComboBox<>(new MucLoc[] {
                new MucLoc("TAT_CA", "Loại: Tất cả sản phẩm"),
                new MucLoc("Phụ tùng", "Loại: Phụ tùng"),
                new MucLoc("Dầu nhớt", "Loại: Dầu nhớt"),
                new MucLoc("Nước làm mát", "Loại: Nước làm mát"),
                new MucLoc("Vật tư tiêu hao", "Loại: Vật tư tiêu hao")
        });
        cmbLoaiSanPham.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        cmbLoaiSanPham.setPreferredSize(new Dimension(185, 34));

        cmbHieuLuc = new JComboBox<>(new MucLoc[] {
                new MucLoc("DANG_SU_DUNG", "Trạng thái: Đang sử dụng"),
                new MucLoc("TAT_CA", "Trạng thái: Tất cả"),
                new MucLoc("NGUNG_SU_DUNG", "Trạng thái: Ngừng sử dụng")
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

        pnlComboPhai.add(cmbLoaiSanPham);
        pnlComboPhai.add(cmbHieuLuc);
        pnlComboPhai.add(btnDatLaiLoc);

        pnlBoLoc.add(txtTimKiem, BorderLayout.WEST);
        pnlBoLoc.add(pnlComboPhai, BorderLayout.EAST);
        pnlViewKho.add(pnlBoLoc, BorderLayout.NORTH);

        String[] cot = {
                "MÃ VT", "HÌNH & TÊN VẬT TƯ", "LOẠI · HÃNG SẢN XUẤT", "<html>GIÁ BÁN<br>CHƯA VAT</html>",
                "TỒN THỰC TẾ", "ĐANG GIỮ", "CÓ THỂ CẤP", "TRẠNG THÁI", "THAO TÁC", "VAT (%)"
        };
        modelBang = new DefaultTableModel(cot, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == COT_THAO_TAC;
            }
        };

        tblKho = new JTable(modelBang);
        ThemeFlatLaf.chuanHoaBang(tblKho);
        tblKho.setRowHeight(56);
        tblKho.setRowSelectionAllowed(false);

        tblKho.getColumnModel().getColumn(COT_MA_VT).setPreferredWidth(76);
        tblKho.getColumnModel().getColumn(COT_HINH_TEN).setPreferredWidth(235);
        tblKho.getColumnModel().getColumn(COT_LOAI_HANG).setPreferredWidth(140);
        tblKho.getColumnModel().getColumn(COT_DON_GIA).setPreferredWidth(125);
        tblKho.getColumnModel().getColumn(COT_TON_THUC_TE).setPreferredWidth(92);
        tblKho.getColumnModel().getColumn(COT_DANG_GIU).setPreferredWidth(82);
        tblKho.getColumnModel().getColumn(COT_CO_THE_CAP).setPreferredWidth(92);
        tblKho.getColumnModel().getColumn(COT_TRANG_THAI).setPreferredWidth(112);
        tblKho.getColumnModel().getColumn(COT_THAO_TAC).setPreferredWidth(160);

        tblKho.getColumnModel().getColumn(COT_MA_VT).setCellRenderer(new RendererMaVatTu());
        tblKho.getColumnModel().getColumn(COT_HINH_TEN).setCellRenderer(new RendererHinhVatTu());
        tblKho.getColumnModel().getColumn(COT_LOAI_HANG).setCellRenderer(new RendererThuong());
        tblKho.getColumnModel().getColumn(COT_DON_GIA).setCellRenderer(new RendererDonGia());
        tblKho.getColumnModel().getColumn(COT_TON_THUC_TE).setCellRenderer(new RendererSoTon(false, false));
        tblKho.getColumnModel().getColumn(COT_DANG_GIU).setCellRenderer(new RendererSoTon(true, false));
        tblKho.getColumnModel().getColumn(COT_CO_THE_CAP).setCellRenderer(new RendererSoTon(false, true));
        tblKho.getColumnModel().getColumn(COT_TRANG_THAI).setCellRenderer(new RendererTrangThai());
        tblKho.getColumnModel().getColumn(COT_THAO_TAC).setCellRenderer(new RendererThaoTac());
        tblKho.getColumnModel().getColumn(COT_THAO_TAC).setCellEditor(new EditorThaoTac());
        // VAT o cuoi model, chi doi vi tri hien thi; khong dich chi so ton/giu/thao tac.
        tblKho.getColumnModel().getColumn(COT_VAT).setPreferredWidth(65);
        tblKho.getColumnModel().getColumn(COT_VAT).setCellRenderer(new RendererDonGia());
        tblKho.moveColumn(COT_VAT, COT_TON_THUC_TE);
        tblKho.setToolTipText("Giá bán chưa VAT; thuế suất áp dụng hiển thị tại cột VAT (%).");
        tblKho.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int viewRow = tblKho.rowAtPoint(e.getPoint());
                    int viewCol = tblKho.columnAtPoint(e.getPoint());
                    if (viewRow >= 0 && viewCol >= 0
                            && tblKho.convertColumnIndexToModel(viewCol) != COT_THAO_TAC) {
                        int modelRow = tblKho.convertRowIndexToModel(viewRow);
                        if (modelRow >= 0 && modelRow < danhSachHienTai.size()) {
                            moDialogPhuTung(danhSachHienTai.get(modelRow));
                        }
                    }
                }
            }
        });

        JScrollPane scrBang = new JScrollPane(tblKho);
        scrBang.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrBang.getViewport().setBackground(Color.WHITE);
        scrBang.getVerticalScrollBar().setUnitIncrement(16);
        pnlViewKho.add(scrBang, BorderLayout.CENTER);

        pnlPhanTrang = new PhanTrangPanel(0);
        pnlPhanTrang.datSuKienChuyenTrang(new PhanTrangPanel.SuKienChuyenTrang() {
            @Override
            public void khiChuyenTrang(int trangMoi) {
                trangHienTai = trangMoi;
                taiDuLieuKho();
            }
        });
        pnlViewKho.add(pnlPhanTrang, BorderLayout.SOUTH);

        pnlNhatKyKho = new NhatKyKhoPanel(phieuNhapKhoDAO);

        pnlNoiDungTab.add(pnlViewKho, "KHO");
        pnlNoiDungTab.add(pnlNhatKyKho, "NHAT_KY");
        pnlThe.add(pnlNoiDungTab, BorderLayout.CENTER);

        add(pnlThe, BorderLayout.CENTER);

        timerTimKiem = new Timer(260, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                trangHienTai = 1;
                taiDuLieuKho();
            }
        });
        timerTimKiem.setRepeats(false);

        ganSuKienLoc();
        capNhatStyleTab();
    }

    /** Tải lại dữ liệu kho hoặc nhật ký kho hiện tại. */
    public void lamMoi() {
        cacheAnhNho.clear();
        if (TAB_NHAT_KY.equals(tabDangMo)) {
            taiSoDemHeader();
            pnlNhatKyKho.lamMoi();
        } else {
            taiDuLieuKho();
        }
    }

    /** Chuyển thẳng sang tab Sắp hết hàng. */
    public void moTabSapHetHang() {
        chuyenTab(TAB_SAP_HET);
    }

    private JButton taoNutTab(String nhan, final String maTab) {
        JButton btn = new JButton(nhan);
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chuyenTab(maTab);
            }
        });
        return btn;
    }

    private void chuyenTab(String maTab) {
        tabDangMo = maTab;
        capNhatStyleTab();
        if (TAB_NHAT_KY.equals(maTab)) {
            cardNoiDungTab.show(pnlNoiDungTab, "NHAT_KY");
            taiSoDemHeader();
            pnlNhatKyKho.lamMoi();
        } else {
            cardNoiDungTab.show(pnlNoiDungTab, "KHO");
            cmbHieuLuc.setVisible(!TAB_SAP_HET.equals(maTab));
            trangHienTai = 1;
            taiDuLieuKho();
        }
    }

    private void capNhatStyleTab() {
        apStyleTab(btnTabTonKho, TAB_TON_KHO.equals(tabDangMo), false);
        apStyleTab(btnTabSapHet, TAB_SAP_HET.equals(tabDangMo), true);
        apStyleTab(btnTabNhatKy, TAB_NHAT_KY.equals(tabDangMo), false);
    }

    private void apStyleTab(JButton btn, boolean dangChon, boolean laCanhBaoCam) {
        if (dangChon) {
            if (laCanhBaoCam) {
                btn.setBackground(ThemeFlatLaf.MAU_CAM_DAM);
                btn.setForeground(Color.WHITE);
                btn.putClientProperty(FlatClientProperties.STYLE,
                        "arc: 8; margin: 6,13,6,13; borderColor: #B45309; hoverBackground: #B45309");
            } else {
                btn.setBackground(ThemeFlatLaf.MAU_CHINH_NHE);
                btn.setForeground(ThemeFlatLaf.MAU_CHINH);
                btn.putClientProperty(FlatClientProperties.STYLE,
                        "arc: 8; margin: 6,13,6,13; borderColor: #9CD8BC; hoverBackground: #D5EFE2");
            }
        } else {
            if (laCanhBaoCam) {
                btn.setBackground(ThemeFlatLaf.MAU_CAM_NEN);
                btn.setForeground(ThemeFlatLaf.MAU_CAM_CHU);
                btn.putClientProperty(FlatClientProperties.STYLE,
                        "arc: 8; margin: 6,13,6,13; borderColor: #FCD34D; hoverBackground: #FDE68A");
            } else {
                btn.setBackground(ThemeFlatLaf.MAU_NEN_APP);
                btn.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
                btn.putClientProperty(FlatClientProperties.STYLE,
                        "arc: 8; margin: 6,13,6,13; borderColor: #D1DFDC; hoverBackground: #E6EEEC");
            }
        }
    }

    private void datLaiBoLoc() {
        dangDatLaiLoc = true;
        try {
            timerTimKiem.stop();
            txtTimKiem.setText("");
            cmbLoaiSanPham.setSelectedIndex(0);
            cmbHieuLuc.setSelectedIndex(0);
            trangHienTai = 1;
        } finally {
            dangDatLaiLoc = false;
        }
        taiDuLieuKho();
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
                taiDuLieuKho();
            }
        };
        cmbLoaiSanPham.addActionListener(locLai);
        cmbHieuLuc.addActionListener(locLai);
    }

    private void taiSoDemHeader() {
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final int[] dem = phuTungDAO.demTongVaSapHetHang();
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            capNhatSoDemHeader(dem[0], dem[1]);
                        }
                    });
                } catch (SQLException ex) {
                    System.err.println("Loi dem canh bao kho: " + ex.getMessage());
                }
            }
        }, "garage-count-kho");
        luong.setDaemon(true);
        luong.start();
    }

    private void taiDuLieuKho() {
        if (tblKho.isEditing()) {
            tblKho.getCellEditor().stopCellEditing();
        }
        final String tuKhoa = txtTimKiem.getText().trim();
        final String loaiSP = ((MucLoc) cmbLoaiSanPham.getSelectedItem()).ma;
        final boolean chiSapHet = TAB_SAP_HET.equals(tabDangMo);
        final String hieuLuc = ((MucLoc) cmbHieuLuc.getSelectedItem()).ma;
        final int trangCanTai = trangHienTai;
        final long phien = phienTaiDuLieu.incrementAndGet();

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final PhuTungDAO.KetQuaTrangKho ketQua = phuTungDAO.taiTrangKho(
                            tuKhoa, loaiSP, chiSapHet, hieuLuc, trangCanTai, PhanTrangPanel.SO_DONG_MOI_TRANG);

                    // Giai ma va thu phong anh thumbnail ngay tren luong nen de tranh giat EDT khi cuon bang.
                    final Map<String, ImageIcon> anhTaiTruoc = new HashMap<>();
                    for (PhuTung pt : ketQua.getDanhSach()) {
                        String key = pt.getDuongDanAnh() == null ? HinhAnhUtil.ANH_MAC_DINH : pt.getDuongDanAnh();
                        if (!anhTaiTruoc.containsKey(key)) {
                            anhTaiTruoc.put(key, HinhAnhUtil.taiAnhThuPhong(key, 38, 38));
                        }
                    }

                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                return;
                            }
                            cacheAnhNho.putAll(anhTaiTruoc);
                            trangHienTai = ketQua.getTrangHopLe();
                            capNhatSoDemHeader(ketQua.getTongDangHoatDong(), ketQua.getSoSapHetHang());
                            capNhatBangKho(ketQua.getDanhSach(), ketQua.getTongKhopBoLoc());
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
                                    KhoVatTuPanel.this,
                                    "Không tải được dữ liệu kho vật tư: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-load-kho");
        luong.setDaemon(true);
        luong.start();
    }

    private void capNhatSoDemHeader(int tongHoatDong, int soSapHet) {
        btnTabTonKho.setText("Tồn kho hiện tại (" + tongHoatDong + ")");
        btnTabSapHet.setText("Sắp hết hàng (" + soSapHet + ")");
        lblCanhBaoSapHet.setText("⚠ " + soSapHet + " vật tư sắp hết hàng");
        lblCanhBaoSapHet.setVisible(soSapHet > 0);
    }

    private void capNhatBangKho(List<PhuTung> ds, int tongLoc) {
        danhSachHienTai.clear();
        danhSachHienTai.addAll(ds);
        modelBang.setRowCount(0);

        for (PhuTung pt : ds) {
            String loaiHang = pt.getHangSanXuat().isEmpty()
                    ? pt.getLoaiSanPham()
                    : pt.getLoaiSanPham() + " · " + pt.getHangSanXuat();
            String donGiaText = DinhDangUtil.dinhDangTien(pt.getGiaBan()) + " / " + pt.getDonViTinh();
            String dvt = pt.getDonViTinh();
            String tonThucTeText = DinhDangUtil.dinhDangSoLuong(pt.getSoLuongTon()) + " " + dvt;
            String dangGiuText = pt.getSoLuongGiuCho() > 0
                    ? DinhDangUtil.dinhDangSoLuong(pt.getSoLuongGiuCho()) + " " + dvt
                    : "0";
            String coTheCapText = DinhDangUtil.dinhDangSoLuong(pt.getTonKhaDung()) + " " + dvt;
            String trangThai;
            if (!pt.isHoatDong()) {
                trangThai = "Ngừng dùng";
            } else if (laSapHetHang(pt)) {
                trangThai = "Sắp hết hàng";
            } else {
                trangThai = "Còn hàng";
            }

            modelBang.addRow(new Object[] {
                    pt.getMaPhuTung(),
                    pt.getTenPhuTung(),
                    loaiHang,
                    donGiaText,
                    tonThucTeText,
                    dangGiuText,
                    coTheCapText,
                    trangThai,
                    "",
                    entity.TinhTienVAT.dinhDangThueSuat(pt.getThueSuatVAT())
            });
        }
        pnlPhanTrang.capNhatDuLieu(trangHienTai, tongLoc);
    }

    private boolean laSapHetHang(PhuTung pt) {
        return pt != null && pt.isHoatDong() && pt.getTonKhaDung() <= pt.getMucToiThieu();
    }

    private Color layMauNenDong(int modelRow) {
        if (modelRow >= 0 && modelRow < danhSachHienTai.size() && laSapHetHang(danhSachHienTai.get(modelRow))) {
            return MAU_NEN_DONG_CANH_BAO;
        }
        return Color.WHITE;
    }

    private ImageIcon layAnhThumbnail(String duongDan) {
        String key = duongDan == null ? HinhAnhUtil.ANH_MAC_DINH : duongDan;
        ImageIcon icon = cacheAnhNho.get(key);
        if (icon == null) {
            icon = HinhAnhUtil.taiAnhThuPhong(key, 38, 38);
            cacheAnhNho.put(key, icon);
        }
        return icon;
    }

    private void moDialogPhuTung(PhuTung phuTung) {
        if (!SessionNguoiDung.daDangNhap() || !"QUAN_LY".equals(SessionNguoiDung.getVaiTro())) {
            JOptionPane.showMessageDialog(this, "Chỉ tài khoản Quản lý mới được cập nhật vật tư và VAT.",
                    "Không đủ quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        PhuTungDialog dialog = new PhuTungDialog(owner, phuTungDAO, phuTung);
        dialog.setVisible(true);
        if (dialog.isDaLuuThanhCong()) {
            cacheAnhNho.clear();
            lamMoi();
            if (khiCanDongBoThongBao != null) {
                khiCanDongBoThongBao.run();
            }
            if (dialog.isMuonNhapKhoNgay() && dialog.getVatTuVuaThem() != null) {
                moDialogNhapKho(dialog.getVatTuVuaThem());
            }
        }
    }

    private void moDialogNhapKho(final PhuTung vatTuUuTien) {
        btnNhapKhoNhanh.setEnabled(false);
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<PhuTung> dsHoatDong = phuTungDAO.layTatCaDangHoatDong();
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnNhapKhoNhanh.setEnabled(true);
                            if (dsHoatDong.isEmpty() && vatTuUuTien == null) {
                                JOptionPane.showMessageDialog(
                                        KhoVatTuPanel.this,
                                        "Chưa có vật tư đang sử dụng nào trong kho. "
                                                + "Vui lòng thêm vật tư trước khi nhập kho.",
                                        "Kho chưa có vật tư",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                return;
                            }
                            Frame owner = (Frame) SwingUtilities.getWindowAncestor(KhoVatTuPanel.this);
                            NhapKhoDialog dialog = new NhapKhoDialog(
                                    owner, phieuNhapKhoDAO, dsHoatDong, vatTuUuTien);
                            dialog.setVisible(true);
                            if (dialog.isDaNhapThanhCong()) {
                                lamMoi();
                                if (khiCanDongBoThongBao != null) {
                                    khiCanDongBoThongBao.run();
                                }
                            }
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnNhapKhoNhanh.setEnabled(true);
                            JOptionPane.showMessageDialog(
                                    KhoVatTuPanel.this,
                                    "Không tải được danh sách vật tư: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-open-nhapkho");
        luong.setDaemon(true);
        luong.start();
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

    private class RendererMaVatTu extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            lbl.setBackground(layMauNenDong(modelRow));
            return lbl;
        }
    }

    private class RendererHinhVatTu extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            lbl.setBackground(layMauNenDong(modelRow));
            lbl.setIconTextGap(10);
            if (modelRow >= 0 && modelRow < danhSachHienTai.size()) {
                lbl.setIcon(layAnhThumbnail(danhSachHienTai.get(modelRow).getDuongDanAnh()));
            } else {
                lbl.setIcon(null);
            }
            return lbl;
        }
    }

    private class RendererThuong extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            lbl.setBackground(layMauNenDong(modelRow));
            return lbl;
        }
    }

    private class RendererDonGia extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        RendererDonGia() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lbl.setForeground(ThemeFlatLaf.MAU_CHINH);
            lbl.setBackground(layMauNenDong(modelRow));
            return lbl;
        }
    }

    private class RendererSoTon extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final boolean laCotDangGiu;
        private final boolean laCotCoTheCap;

        RendererSoTon(boolean laCotDangGiu, boolean laCotCoTheCap) {
            this.laCotDangGiu = laCotDangGiu;
            this.laCotCoTheCap = laCotCoTheCap;
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            PhuTung pt = (modelRow >= 0 && modelRow < danhSachHienTai.size())
                    ? danhSachHienTai.get(modelRow)
                    : null;
            boolean sapHet = laSapHetHang(pt);

            if (laCotDangGiu) {
                boolean coGiu = pt != null && pt.getSoLuongGiuCho() > 0;
                lbl.setFont(coGiu ? ThemeFlatLaf.FONT_CHU_DAM : ThemeFlatLaf.FONT_CHU_THUONG);
                lbl.setForeground(coGiu ? ThemeFlatLaf.MAU_CAM_CHU : ThemeFlatLaf.MAU_PLACEHOLDER);
            } else if (laCotCoTheCap) {
                lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
                lbl.setForeground(sapHet ? ThemeFlatLaf.MAU_CAM_CHU : ThemeFlatLaf.MAU_CHINH);
            } else {
                lbl.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
                lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            }
            lbl.setBackground(layMauNenDong(modelRow));
            return lbl;
        }
    }

    private class RendererTrangThai implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            int modelRow = table.convertRowIndexToModel(row);
            String trangThai = value == null ? "" : value.toString();
            Color nen;
            Color chu;
            Color vien;

            if ("Sắp hết hàng".equals(trangThai)) {
                nen = ThemeFlatLaf.MAU_CAM_DAM;
                chu = Color.WHITE;
                vien = ThemeFlatLaf.MAU_CAM_DAM;
            } else if ("Ngừng dùng".equals(trangThai)) {
                nen = ThemeFlatLaf.MAU_NEN_CHI_DOC;
                chu = ThemeFlatLaf.MAU_CHU_PHU;
                vien = ThemeFlatLaf.MAU_VIEN;
            } else {
                nen = ThemeFlatLaf.MAU_CHINH_NHE;
                chu = ThemeFlatLaf.MAU_CHINH;
                vien = ThemeFlatLaf.MAU_CHINH_VIEN;
            }

            JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 14));
            pnl.setBackground(layMauNenDong(modelRow));
            pnl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            NhanBoGocLabel pill = new NhanBoGocLabel(trangThai, 6, nen, chu, vien, 4, 10);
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

    private static JButton taoNutNhapCam() {
        JButton btn = new JButton("Nhập kho");
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.setBackground(ThemeFlatLaf.MAU_CAM_DAM);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 4,11,4,11; hoverBackground: #B45309; pressedBackground: #92400E");
        return btn;
    }

    private class RendererThaoTac implements TableCellRenderer {
        private final JPanel pnl;
        private final JButton btnChiTiet;
        private final JButton btnNhapCam;
        private final JButton btnNhapPhu;

        RendererThaoTac() {
            pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 12));
            btnChiTiet = taoNutNhoPhu("Chi tiết");
            btnNhapCam = taoNutNhapCam();
            btnNhapPhu = taoNutNhoPhu("Nhập kho");
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            int modelRow = table.convertRowIndexToModel(row);
            pnl.setBackground(layMauNenDong(modelRow));
            pnl.removeAll();
            PhuTung pt = (modelRow >= 0 && modelRow < danhSachHienTai.size())
                    ? danhSachHienTai.get(modelRow)
                    : null;
            if (pt != null && laSapHetHang(pt)) {
                pnl.add(btnNhapCam);
                pnl.add(btnChiTiet);
            } else if (pt != null && pt.isHoatDong()) {
                pnl.add(btnChiTiet);
                pnl.add(btnNhapPhu);
            } else {
                pnl.add(btnChiTiet);
            }
            return pnl;
        }
    }

    private class EditorThaoTac extends AbstractCellEditor implements TableCellEditor {
        private static final long serialVersionUID = 1L;
        private final JPanel pnl;
        private final JButton btnChiTiet;
        private final JButton btnNhapCam;
        private final JButton btnNhapPhu;
        private int dongDangChon = -1;

        EditorThaoTac() {
            pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 12));
            btnChiTiet = taoNutNhoPhu("Chi tiết");
            btnNhapCam = taoNutNhapCam();
            btnNhapPhu = taoNutNhoPhu("Nhập kho");

            btnChiTiet.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int idx = dongDangChon;
                    fireEditingStopped();
                    if (idx >= 0 && idx < danhSachHienTai.size()) {
                        moDialogPhuTung(danhSachHienTai.get(idx));
                    }
                }
            });

            ActionListener suKienNhap = new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int idx = dongDangChon;
                    fireEditingStopped();
                    if (idx >= 0 && idx < danhSachHienTai.size()) {
                        moDialogNhapKho(danhSachHienTai.get(idx));
                    }
                }
            };
            btnNhapCam.addActionListener(suKienNhap);
            btnNhapPhu.addActionListener(suKienNhap);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                                                     int row, int column) {
            dongDangChon = table.convertRowIndexToModel(row);
            pnl.setBackground(layMauNenDong(dongDangChon));
            pnl.removeAll();
            PhuTung pt = (dongDangChon >= 0 && dongDangChon < danhSachHienTai.size())
                    ? danhSachHienTai.get(dongDangChon)
                    : null;
            if (pt != null && laSapHetHang(pt)) {
                pnl.add(btnNhapCam);
                pnl.add(btnChiTiet);
            } else if (pt != null && pt.isHoatDong()) {
                pnl.add(btnChiTiet);
                pnl.add(btnNhapPhu);
            } else {
                pnl.add(btnChiTiet);
            }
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
