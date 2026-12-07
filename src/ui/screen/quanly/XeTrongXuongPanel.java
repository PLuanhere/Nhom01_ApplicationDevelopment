package ui.screen.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.XeTrongXuongDAO;
import entity.HoSoXeTrongXuong;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EventObject;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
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
import javax.swing.table.TableColumn;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.quanly.ChiTietXeXuongDialog;
import utils.DinhDangUtil;

/** Màn hình theo dõi xe đang trong xưởng và xe trễ hẹn giao (04.2). */
public class XeTrongXuongPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO_NGAN = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private static final int COT_MA_HO_SO = 0;
    private static final int COT_BIEN_SO = 1;
    private static final int COT_XE_KHACH = 2;
    private static final int COT_BUOC = 3;
    private static final int COT_VAN_DE = 4;
    private static final int COT_HEN_GIAO = 5;
    private static final int COT_PHU_TRACH = 6;
    private static final int COT_THAO_TAC = 7;

    private final transient XeTrongXuongDAO xeTrongXuongDAO = new XeTrongXuongDAO();
    private final transient List<HoSoXeTrongXuong> danhSachHienTai = new ArrayList<>();
    private final transient AtomicLong phienTaiDuLieu = new AtomicLong(0);

    private final NhanBoGocLabel lblCanhBaoTre;
    private final JButton btnTabTatCa;
    private final JButton btnTabTreHen;
    private final JButton btnTabChoTho;
    private final JTextField txtTimKiem;
    private final JButton btnDatLaiLoc;
    private final DefaultTableModel modelBang;
    private final JTable tblXeXuong;
    private final JPanel pnlTrangThaiTrong;
    private final JLabel lblTrangThaiTrong;
    private final PhanTrangPanel pnlPhanTrang;
    private final Timer timerTimKiem;

    private String cheDoLoc = XeTrongXuongDAO.LOC_TAT_CA;
    private int trangHienTai = 1;
    private boolean dangDatLaiLoc;

    /** Khởi tạo màn hình Xe trong xưởng & Trễ hẹn giao (04.2). */
    public XeTrongXuongPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Tiêu đề + nhãn cảnh báo xe trễ hẹn đỏ
        JPanel pnlHeader = new JPanel(new BorderLayout(12, 0));
        pnlHeader.setOpaque(false);

        JPanel pnlTieuDe = new JPanel(new BorderLayout(0, 3));
        pnlTieuDe.setOpaque(false);

        JLabel lblTieuDe = new JLabel("Theo dõi xe đang ở xưởng & Xe trễ hẹn");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblMoTa = new JLabel("Nhìn rõ từng xe đang ở bước nào, thợ phụ trách là ai và thời điểm hẹn giao khách. "
                + "Bấm đúp hoặc chọn Chi tiết để xem từng hạng mục.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTieuDe.add(lblTieuDe, BorderLayout.NORTH);
        pnlTieuDe.add(lblMoTa, BorderLayout.SOUTH);

        lblCanhBaoTre = new NhanBoGocLabel("0 xe trễ hẹn giao", 8,
                ThemeFlatLaf.MAU_DO_NEN, ThemeFlatLaf.MAU_DO_CHU, ThemeFlatLaf.MAU_DO_VIEN, 6, 12);
        lblCanhBaoTre.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblCanhBaoTre.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCanhBaoTre.setToolTipText("Bấm để lọc nhanh danh sách xe trễ hẹn giao");
        lblCanhBaoTre.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                chuyenTab(XeTrongXuongDAO.LOC_TRE_HEN);
            }
        });

        JPanel pnlPhaiHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        pnlPhaiHeader.setOpaque(false);
        pnlPhaiHeader.add(lblCanhBaoTre);

        pnlHeader.add(pnlTieuDe, BorderLayout.CENTER);
        pnlHeader.add(pnlPhaiHeader, BorderLayout.EAST);
        add(pnlHeader, BorderLayout.NORTH);

        // Thẻ nội dung chính: 3 tab + ô tìm kiếm + bảng 8 cột + phân trang
        TheBoGocPanel pnlThe = new TheBoGocPanel(new BorderLayout(0, 12), 10, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlThe.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JPanel pnlThanhLoc = new JPanel(new BorderLayout(10, 0));
        pnlThanhLoc.setOpaque(false);

        JPanel pnlTab = new JPanel();
        pnlTab.setLayout(new BoxLayout(pnlTab, BoxLayout.X_AXIS));
        pnlTab.setOpaque(false);

        btnTabTatCa = taoNutTab("Tất cả (0)", XeTrongXuongDAO.LOC_TAT_CA);
        btnTabTreHen = taoNutTab("Trễ hẹn giao (0)", XeTrongXuongDAO.LOC_TRE_HEN);
        btnTabChoTho = taoNutTab("Chờ thợ / phát sinh (0)", XeTrongXuongDAO.LOC_CHO_THO_VAT_TU);

        pnlTab.add(btnTabTatCa);
        pnlTab.add(Box.createHorizontalStrut(8));
        pnlTab.add(btnTabTreHen);
        pnlTab.add(Box.createHorizontalStrut(8));
        pnlTab.add(btnTabChoTho);

        JPanel pnlTimPhai = new JPanel();
        pnlTimPhai.setLayout(new BoxLayout(pnlTimPhai, BoxLayout.X_AXIS));
        pnlTimPhai.setOpaque(false);

        txtTimKiem = ThemeFlatLaf.taoOTimKiem("Tìm mã phiếu, biển số, tên xe, khách...", 20);
        txtTimKiem.setPreferredSize(new Dimension(245, 34));
        txtTimKiem.setMaximumSize(new Dimension(245, 34));

        btnDatLaiLoc = taoNutNhoPhu("Đặt lại");
        btnDatLaiLoc.setToolTipText("Xóa bộ lọc và tải lại danh sách (F5)");
        btnDatLaiLoc.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                datLaiBoLoc();
            }
        });

        pnlTimPhai.add(txtTimKiem);
        pnlTimPhai.add(Box.createHorizontalStrut(8));
        pnlTimPhai.add(btnDatLaiLoc);

        pnlThanhLoc.add(pnlTab, BorderLayout.WEST);
        pnlThanhLoc.add(pnlTimPhai, BorderLayout.EAST);
        pnlThe.add(pnlThanhLoc, BorderLayout.NORTH);

        String[] cot = {
                "MÃ HỒ SƠ", "BIỂN SỐ", "XE · KHÁCH HÀNG", "BƯỚC HIỆN TẠI",
                "VẤN ĐỀ / TIẾN ĐỘ", "HẸN GIAO", "PHỤ TRÁCH", "THAO TÁC"
        };
        modelBang = new DefaultTableModel(cot, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == COT_THAO_TAC;
            }
        };

        tblXeXuong = new JTable(modelBang);
        ThemeFlatLaf.chuanHoaBang(tblXeXuong);
        tblXeXuong.setRowHeight(52);
        tblXeXuong.setRowSelectionAllowed(false);

        cauHinhCot(COT_MA_HO_SO, 84, 90, 102);
        cauHinhCot(COT_BIEN_SO, 94, 102, 116);
        cauHinhCot(COT_XE_KHACH, 125, 160, 0);
        cauHinhCot(COT_BUOC, 146, 152, 172);
        cauHinhCot(COT_VAN_DE, 145, 200, 0);
        cauHinhCot(COT_HEN_GIAO, 118, 132, 160);
        cauHinhCot(COT_PHU_TRACH, 110, 132, 0);
        cauHinhCot(COT_THAO_TAC, 86, 90, 96);

        tblXeXuong.getColumnModel().getColumn(COT_MA_HO_SO).setCellRenderer(new RendererDam());
        tblXeXuong.getColumnModel().getColumn(COT_BIEN_SO).setCellRenderer(new RendererDam());
        tblXeXuong.getColumnModel().getColumn(COT_XE_KHACH).setCellRenderer(new RendererThuong());
        tblXeXuong.getColumnModel().getColumn(COT_BUOC).setCellRenderer(new RendererBuoc());
        tblXeXuong.getColumnModel().getColumn(COT_VAN_DE).setCellRenderer(new RendererThuong());
        tblXeXuong.getColumnModel().getColumn(COT_HEN_GIAO).setCellRenderer(new RendererHenGiao());
        tblXeXuong.getColumnModel().getColumn(COT_PHU_TRACH).setCellRenderer(new RendererThuong());
        tblXeXuong.getColumnModel().getColumn(COT_THAO_TAC).setCellRenderer(new RendererThaoTac());
        tblXeXuong.getColumnModel().getColumn(COT_THAO_TAC).setCellEditor(new EditorThaoTac());

        tblXeXuong.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int viewRow = tblXeXuong.rowAtPoint(e.getPoint());
                    int viewCol = tblXeXuong.columnAtPoint(e.getPoint());
                    if (viewRow >= 0 && viewCol != COT_THAO_TAC) {
                        int modelRow = tblXeXuong.convertRowIndexToModel(viewRow);
                        if (modelRow >= 0 && modelRow < danhSachHienTai.size()) {
                            moDialogChiTiet(danhSachHienTai.get(modelRow));
                        }
                    }
                }
            }
        });

        JScrollPane scrBang = new JScrollPane(tblXeXuong);
        scrBang.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrBang.getViewport().setBackground(Color.WHITE);
        scrBang.getVerticalScrollBar().setUnitIncrement(16);

        pnlTrangThaiTrong = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        pnlTrangThaiTrong.setBackground(ThemeFlatLaf.MAU_NEN_THE_MOI);
        pnlTrangThaiTrong.setBorder(BorderFactory.createMatteBorder(0, 1, 1, 1, ThemeFlatLaf.MAU_VIEN));
        lblTrangThaiTrong = new JLabel("");
        lblTrangThaiTrong.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblTrangThaiTrong.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTrangThaiTrong.add(lblTrangThaiTrong);
        pnlTrangThaiTrong.setVisible(false);

        JPanel pnlVungBang = new JPanel(new BorderLayout());
        pnlVungBang.setOpaque(false);
        pnlVungBang.add(scrBang, BorderLayout.CENTER);
        pnlVungBang.add(pnlTrangThaiTrong, BorderLayout.SOUTH);
        pnlThe.add(pnlVungBang, BorderLayout.CENTER);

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

        capNhatStyleTab();
    }

    /** Tải lại danh sách xe trong xưởng từ SQL Server. */
    public void lamMoi() {
        taiDuLieu();
    }

    /** Chuyển thẳng sang tab Tất cả trong xưởng. */
    public void moTabTatCa() {
        chuyenTab(XeTrongXuongDAO.LOC_TAT_CA);
    }

    /** Chuyển thẳng sang tab Xe trễ hẹn giao. */
    public void moTabTreHen() {
        chuyenTab(XeTrongXuongDAO.LOC_TRE_HEN);
    }

    private void cauHinhCot(int chiSo, int minW, int prefW, int maxW) {
        TableColumn col = tblXeXuong.getColumnModel().getColumn(chiSo);
        col.setMinWidth(minW);
        col.setPreferredWidth(prefW);
        if (maxW > 0) {
            col.setMaxWidth(maxW);
        }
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
        cheDoLoc = maTab;
        trangHienTai = 1;
        capNhatStyleTab();
        taiDuLieu();
    }

    private void datLaiBoLoc() {
        dangDatLaiLoc = true;
        try {
            timerTimKiem.stop();
            txtTimKiem.setText("");
            cheDoLoc = XeTrongXuongDAO.LOC_TAT_CA;
            trangHienTai = 1;
            capNhatStyleTab();
        } finally {
            dangDatLaiLoc = false;
        }
        taiDuLieu();
    }

    private void capNhatStyleTab() {
        apStyleTab(btnTabTatCa, XeTrongXuongDAO.LOC_TAT_CA.equals(cheDoLoc), "CHINH");
        apStyleTab(btnTabTreHen, XeTrongXuongDAO.LOC_TRE_HEN.equals(cheDoLoc), "DO");
        apStyleTab(btnTabChoTho, XeTrongXuongDAO.LOC_CHO_THO_VAT_TU.equals(cheDoLoc), "CAM");
    }

    private void apStyleTab(JButton btn, boolean dangChon, String nhomMau) {
        if ("DO".equals(nhomMau)) {
            if (dangChon) {
                btn.setBackground(ThemeFlatLaf.MAU_DO_DAM);
                btn.setForeground(Color.WHITE);
                btn.putClientProperty(FlatClientProperties.STYLE,
                        "arc: 8; margin: 6,12,6,12; borderColor: #B91C1C; hoverBackground: #B91C1C");
            } else {
                btn.setBackground(ThemeFlatLaf.MAU_DO_NEN);
                btn.setForeground(ThemeFlatLaf.MAU_DO_CHU);
                btn.putClientProperty(FlatClientProperties.STYLE,
                        "arc: 8; margin: 6,12,6,12; borderColor: #FCA5A5; hoverBackground: #FECACA");
            }
        } else if ("CAM".equals(nhomMau)) {
            if (dangChon) {
                btn.setBackground(ThemeFlatLaf.MAU_CAM_DAM);
                btn.setForeground(Color.WHITE);
                btn.putClientProperty(FlatClientProperties.STYLE,
                        "arc: 8; margin: 6,12,6,12; borderColor: #B45309; hoverBackground: #B45309");
            } else {
                btn.setBackground(ThemeFlatLaf.MAU_CAM_NEN);
                btn.setForeground(ThemeFlatLaf.MAU_CAM_CHU);
                btn.putClientProperty(FlatClientProperties.STYLE,
                        "arc: 8; margin: 6,12,6,12; borderColor: #FCD34D; hoverBackground: #FDE68A");
            }
        } else {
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
    }

    private void taiDuLieu() {
        if (tblXeXuong.isEditing()) {
            tblXeXuong.getCellEditor().stopCellEditing();
        }
        final String tuKhoa = txtTimKiem.getText().trim();
        final String cheDo = cheDoLoc;
        final int trangCanTai = trangHienTai;
        final long phien = phienTaiDuLieu.incrementAndGet();

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final XeTrongXuongDAO.KetQuaTrangXeXuong kq = xeTrongXuongDAO.taiTrangXeTrongXuong(
                            tuKhoa, cheDo, trangCanTai, PhanTrangPanel.SO_DONG_MOI_TRANG);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                return;
                            }
                            trangHienTai = kq.getTrangHopLe();
                            capNhatSoDem(kq);
                            capNhatBang(kq.getDanhSach(), kq.getTongKhopBoLoc());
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
                                    XeTrongXuongPanel.this,
                                    "Không tải được danh sách xe trong xưởng: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-load-xexuong");
        luong.setDaemon(true);
        luong.start();
    }

    private void capNhatSoDem(XeTrongXuongDAO.KetQuaTrangXeXuong kq) {
        btnTabTatCa.setText("Tất cả (" + kq.getTongTatCa() + ")");
        btnTabTreHen.setText("Trễ hẹn giao (" + kq.getTongTreHen() + ")");
        btnTabChoTho.setText("Chờ thợ / phát sinh (" + kq.getTongChoThoVatTu() + ")");
        lblCanhBaoTre.setText(kq.getTongTreHen() + " xe trễ hẹn giao");
        lblCanhBaoTre.setVisible(kq.getTongTreHen() > 0);
    }

    private void capNhatBang(List<HoSoXeTrongXuong> ds, int tongLoc) {
        danhSachHienTai.clear();
        danhSachHienTai.addAll(ds);
        modelBang.setRowCount(0);

        LocalDateTime hienTai = LocalDateTime.now();
        for (HoSoXeTrongXuong hs : ds) {
            PhieuTiepNhan ptn = hs.getPhieuTiepNhan();
            Xe xe = ptn.getXe();
            String xeKhach = xe.ghepTenXe() + " · " + ptn.getKhachHang().getHoTen();
            String henGiao;
            if (hs.getHanGiao() == null) {
                henGiao = "Chưa hẹn giờ";
            } else if (hs.isTreHen(hienTai)) {
                henGiao = hs.getChuoiThoiGianTre(hienTai);
            } else {
                henGiao = DINH_DANG_NGAY_GIO_NGAN.format(hs.getHanGiao());
            }
            NhanVien pt = hs.getNguoiPhuTrach();
            String phuTrach = pt == null ? "Chờ phân công" : pt.getHoTen() + " (" + pt.getMaNhanVien() + ")";

            modelBang.addRow(new Object[] {
                    ptn.getMaPhieu(),
                    xe.getBienSo(),
                    xeKhach,
                    hs.getBuocHienTaiHienThi(),
                    hs.getVanDeDangVuong(),
                    henGiao,
                    phuTrach,
                    ""
            });
        }
        pnlPhanTrang.capNhatDuLieu(trangHienTai, tongLoc);
        capNhatTrangThaiTrong(ds.isEmpty());
    }

    private void capNhatTrangThaiTrong(boolean rong) {
        if (!rong) {
            pnlTrangThaiTrong.setVisible(false);
            return;
        }
        String tuKhoa = txtTimKiem.getText().trim();
        if (!tuKhoa.isEmpty()) {
            lblTrangThaiTrong.setText("Không tìm thấy xe trong xưởng nào khớp từ khóa \"" + tuKhoa + "\".");
        } else if (XeTrongXuongDAO.LOC_TRE_HEN.equals(cheDoLoc)) {
            lblTrangThaiTrong.setText("Hiện không có xe nào trễ hẹn giao.");
        } else if (XeTrongXuongDAO.LOC_CHO_THO_VAT_TU.equals(cheDoLoc)) {
            lblTrangThaiTrong.setText("Hiện không có xe nào đang kẹt hàng chờ thợ hoặc chờ duyệt phát sinh.");
        } else {
            lblTrangThaiTrong.setText("Hiện chưa có xe nào đang xử lý trong xưởng.");
        }
        pnlTrangThaiTrong.setVisible(true);
        pnlTrangThaiTrong.revalidate();
        pnlTrangThaiTrong.repaint();
    }

    private Color layMauNenDong(int modelRow) {
        if (modelRow >= 0 && modelRow < danhSachHienTai.size()
                && danhSachHienTai.get(modelRow).isTreHen(LocalDateTime.now())) {
            return ThemeFlatLaf.MAU_DO_THE_TB;
        }
        return Color.WHITE;
    }

    private void moDialogChiTiet(HoSoXeTrongXuong hs) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        ChiTietXeXuongDialog dialog = new ChiTietXeXuongDialog(owner, xeTrongXuongDAO, hs);
        dialog.setVisible(true);
        if (dialog.isDaThayDoi()) {
            taiDuLieu();
        }
    }

    private static JButton taoNutNhoPhu(String nhan) {
        JButton btn = ThemeFlatLaf.taoNutPhu(nhan);
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 4,10,4,10; borderColor: #D1DFDC; hoverBackground: #F2F5F4");
        return btn;
    }

    private class RendererDam extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            String txt = value == null ? "" : value.toString();
            lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            lbl.setBackground(layMauNenDong(modelRow));
            lbl.setToolTipText(txt);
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
            String txt = value == null ? "" : value.toString();
            lbl.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            lbl.setBackground(layMauNenDong(modelRow));
            lbl.setToolTipText(txt);
            return lbl;
        }
    }

    private class RendererHenGiao extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            HoSoXeTrongXuong hs = (modelRow >= 0 && modelRow < danhSachHienTai.size())
                    ? danhSachHienTai.get(modelRow)
                    : null;
            boolean tre = hs != null && hs.isTreHen(LocalDateTime.now());
            String txt = value == null ? "" : value.toString();
            lbl.setFont(tre ? ThemeFlatLaf.FONT_CHU_NHO_DAM : ThemeFlatLaf.FONT_CHU_NHO);
            lbl.setForeground(tre ? ThemeFlatLaf.MAU_DO_DAM : ThemeFlatLaf.MAU_CHU_PHU);
            lbl.setBackground(layMauNenDong(modelRow));
            if (hs != null && hs.getHanGiao() != null) {
                lbl.setToolTipText("Hạn giao: " + DinhDangUtil.dinhDangNgayGio(hs.getHanGiao())
                        + (tre ? " (" + hs.getChuoiThoiGianTre(LocalDateTime.now()) + ")" : ""));
            } else {
                lbl.setToolTipText(txt);
            }
            return lbl;
        }
    }

    private class RendererBuoc implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            int modelRow = table.convertRowIndexToModel(row);
            String buoc = value == null ? "" : value.toString();
            Color nen;
            Color chu;
            Color vien;
            if ("Cần sửa lại".equals(buoc)) {
                nen = ThemeFlatLaf.MAU_DO_NEN;
                chu = ThemeFlatLaf.MAU_DO_CHU;
                vien = ThemeFlatLaf.MAU_DO_VIEN;
            } else if (buoc.contains("Hàng chờ") || buoc.contains("Chờ")) {
                nen = ThemeFlatLaf.MAU_CAM_NEN;
                chu = ThemeFlatLaf.MAU_CAM_CHU;
                vien = ThemeFlatLaf.MAU_CAM_VIEN;
            } else if ("Đang sửa chữa".equals(buoc) || "Đang kiểm tra".equals(buoc)) {
                nen = ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN;
                chu = ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU;
                vien = ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN;
            } else {
                nen = ThemeFlatLaf.MAU_CHINH_NHE;
                chu = ThemeFlatLaf.MAU_CHINH;
                vien = ThemeFlatLaf.MAU_CHINH_VIEN;
            }

            JPanel pnl = new JPanel(new BorderLayout());
            pnl.setBackground(layMauNenDong(modelRow));
            pnl.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            pnl.setToolTipText(buoc);

            JPanel pnlGiua = new JPanel(new GridBagLayout());
            pnlGiua.setOpaque(false);
            NhanBoGocLabel pill = new NhanBoGocLabel(buoc, 6, nen, chu, vien, 4, 8);
            pill.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            pill.setToolTipText(buoc);
            pnlGiua.add(pill);
            pnl.add(pnlGiua, BorderLayout.WEST);
            return pnl;
        }
    }

    private class RendererThaoTac implements TableCellRenderer {
        private final JPanel pnl;
        private final JButton btnChiTiet;

        RendererThaoTac() {
            pnl = new JPanel(new GridBagLayout());
            btnChiTiet = taoNutNhoPhu("Chi tiết");
            pnl.add(btnChiTiet);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            int modelRow = table.convertRowIndexToModel(row);
            pnl.setBackground(layMauNenDong(modelRow));
            return pnl;
        }
    }

    private class EditorThaoTac extends AbstractCellEditor implements TableCellEditor {
        private static final long serialVersionUID = 1L;
        private final JPanel pnl;
        private int dongDangChon = -1;

        EditorThaoTac() {
            pnl = new JPanel(new GridBagLayout());
            JButton btnChiTiet = taoNutNhoPhu("Chi tiết");
            btnChiTiet.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int idx = dongDangChon;
                    fireEditingStopped();
                    if (idx >= 0 && idx < danhSachHienTai.size()) {
                        moDialogChiTiet(danhSachHienTai.get(idx));
                    }
                }
            });
            pnl.add(btnChiTiet);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                                                     int row, int column) {
            dongDangChon = table.convertRowIndexToModel(row);
            pnl.setBackground(layMauNenDong(dongDangChon));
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
