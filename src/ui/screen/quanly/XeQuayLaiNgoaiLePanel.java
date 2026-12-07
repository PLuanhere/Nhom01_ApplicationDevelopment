package ui.screen.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.PheDuyetNgoaiLeDAO;
import entity.HoSoNgoaiLeQuayLai;
import entity.HoaDon;
import entity.NhanVien;
import entity.PheDuyetNgoaiLe;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.Rectangle;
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
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import session.SessionNguoiDung;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

/** Màn hình Xe quay lại và Duyệt ngoại lệ trách nhiệm của Quản lý (04.7). */
public class XeQuayLaiNgoaiLePanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String CARD_DANH_SACH = "DANH_SACH";
    private static final String CARD_CHI_TIET = "CHI_TIET";
    private static final int TAB_CHO_DUYET = 0;
    private static final int TAB_DA_XU_LY = 1;
    private static final int TAB_PHIEU_CHO = 2;

    private static final int COT_MA_PD = 0;
    private static final int COT_MA_PHIEU = 1;
    private static final int COT_BIEN_SO = 2;
    private static final int COT_KHACH_HANG = 3;
    private static final int COT_HO_SO_GOC = 4;
    private static final int COT_LOAI = 5;
    private static final int COT_TRANG_THAI = 6;
    private static final int COT_THAO_TAC = 7;

    private final transient PheDuyetNgoaiLeDAO ngoaiLeDAO = new PheDuyetNgoaiLeDAO();
    private final transient Runnable khiCanDongBoThongBao;
    private final transient List<HoSoNgoaiLeQuayLai> danhSachHienTai = new ArrayList<>();
    private final transient List<PheDuyetNgoaiLeDAO.PhieuChoPhanCong> danhSachPhieuCho = new ArrayList<>();
    private final transient AtomicLong phienTaiDuLieu = new AtomicLong(0);

    private final CardLayout cardManHinh;
    private final JPanel pnlGocCard;

    // Thành phần màn danh sách
    private final JButton btnTabChoDuyet;
    private final JButton btnTabDaXuLy;
    private final JButton btnTabPhieuCho;
    private final JTextField txtTimKiem;
    private final JButton btnDatLaiLoc;
    private final DefaultTableModel modelBang;
    private final JTable tblNgoaiLe;
    private final JPanel pnlTrangThaiTrong;
    private final JLabel lblTrangThaiTrong;
    private final JButton btnChuyenSangDaXuLy;
    private final PhanTrangPanel pnlPhanTrang;
    private final Timer timerTimKiem;

    // Thành phần màn chi tiết đối chiếu & phê duyệt (Figma 04.7)
    private final JButton btnQuayLai;
    private final JLabel lblTieuDeChiTiet;
    private final NhanBoGocLabel lblBadgeTrangThaiCT;
    private final JLabel lblTieuDePhanAnh;
    private final JTextArea txaPhanAnhKhach;
    private final JLabel lblTieuDeKetLuan;
    private final JTextArea txaKetLuanKiemTra;
    private final JRadioButton radBaoHanhMienPhi;
    private final JRadioButton radKhachTraPhi;
    private final JTextArea txaGhiChuQuanLy;
    private final JLabel lblLuuVetDuyet;
    private final JButton btnPheDuyet;

    private final JLabel lblTieuDeHoSoGoc;
    private final JLabel lblMaHoSoGoc;
    private final JLabel lblThoSuaGoc;
    private final JLabel lblNvKiemTraGoc;
    private final JLabel lblHoaDonGoc;
    private final JLabel lblLeTanTiepNhan;

    private int tabDangChon = TAB_CHO_DUYET;
    private boolean dangXemChiTiet;
    private String ghiChuBanDau = "";
    private int trangHienTai = 1;
    private boolean dangDatLaiLoc;
    private transient HoSoNgoaiLeQuayLai hoSoDangXem;

    /** Khởi tạo màn hình Xe quay lại & Duyệt ngoại lệ (04.7). */
    public XeQuayLaiNgoaiLePanel(Runnable khiCanDongBoThongBao) {
        this.khiCanDongBoThongBao = khiCanDongBoThongBao;

        setLayout(new BorderLayout());
        setBackground(ThemeFlatLaf.MAU_NEN_APP);

        cardManHinh = new CardLayout();
        pnlGocCard = new JPanel(cardManHinh);
        pnlGocCard.setOpaque(false);

        // Khởi tạo màn Danh sách
        btnTabChoDuyet = taoNutTab("Chờ Quản lý duyệt (0)", TAB_CHO_DUYET);
        btnTabDaXuLy = taoNutTab("Đã xử lý (0)", TAB_DA_XU_LY);
        btnTabPhieuCho = taoNutTab("Phiếu đang chờ (0)", TAB_PHIEU_CHO);
        txtTimKiem = ThemeFlatLaf.taoOTimKiem("Tìm mã phiếu, mã duyệt, biển số, khách...", 24);
        txtTimKiem.setPreferredSize(new Dimension(285, 34));
        btnDatLaiLoc = taoNutNhoPhu("Đặt lại");

        String[] cot = {
                "MÃ DUYỆT", "MÃ PHIẾU", "BIỂN SỐ", "KHÁCH HÀNG",
                "HỒ SƠ GỐC", "LOẠI NGOẠI LỆ", "TRẠNG THÁI", "THAO TÁC"
        };
        modelBang = new DefaultTableModel(cot, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == COT_THAO_TAC;
            }
        };
        tblNgoaiLe = new JTable(modelBang);
        pnlTrangThaiTrong = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        lblTrangThaiTrong = new JLabel("");
        btnChuyenSangDaXuLy = taoNutNhoPhu("Xem hồ sơ đã xử lý");
        pnlPhanTrang = new PhanTrangPanel(0);

        timerTimKiem = new Timer(260, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                trangHienTai = 1;
                taiDanhSach();
            }
        });
        timerTimKiem.setRepeats(false);

        // Khởi tạo màn Chi tiết đối chiếu & duyệt
        btnQuayLai = ThemeFlatLaf.taoNutPhu("← Quay lại danh sách");
        lblTieuDeChiTiet = new JLabel("Xử lý ngoại lệ xe quay lại");
        lblBadgeTrangThaiCT = new NhanBoGocLabel("Chờ Quản lý duyệt", 8,
                ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_CHU, ThemeFlatLaf.MAU_CAM_VIEN, 5, 12);
        lblTieuDePhanAnh = new JLabel("Phản ánh của khách hàng");
        txaPhanAnhKhach = taoOChiDocNhieuDong();
        lblTieuDeKetLuan = new JLabel("Kết luận của NV Kiểm tra");
        txaKetLuanKiemTra = taoOChiDocNhieuDong();

        radBaoHanhMienPhi = taoNutRadio("Garage bảo hành miễn phí phần lỗi cũ (0 đ)");
        radKhachTraPhi = taoNutRadio("Từ chối bảo hành — Khách trả phí phát sinh mới (Lập báo giá)");
        ButtonGroup nhomQuyetDinh = new ButtonGroup();
        nhomQuyetDinh.add(radBaoHanhMienPhi);
        nhomQuyetDinh.add(radKhachTraPhi);
        radBaoHanhMienPhi.setSelected(true);

        txaGhiChuQuanLy = new JTextArea(3, 30);
        txaGhiChuQuanLy.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txaGhiChuQuanLy.setLineWrap(true);
        txaGhiChuQuanLy.setWrapStyleWord(true);
        txaGhiChuQuanLy.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        lblLuuVetDuyet = new JLabel(" ");
        btnPheDuyet = ThemeFlatLaf.taoNutChinh("Phê duyệt phương án & Chuyển xử lý");

        lblTieuDeHoSoGoc = new JLabel("Hồ sơ gốc liên kết");
        lblMaHoSoGoc = taoNhanGiaTriGoc();
        lblThoSuaGoc = taoNhanGiaTriGoc();
        lblNvKiemTraGoc = taoNhanGiaTriGoc();
        lblHoaDonGoc = taoNhanGiaTriGoc();
        lblLeTanTiepNhan = taoNhanGiaTriGoc();

        pnlGocCard.add(dungManDanhSach(), CARD_DANH_SACH);
        pnlGocCard.add(dungManChiTiet(), CARD_CHI_TIET);
        add(pnlGocCard, BorderLayout.CENTER);

        capNhatStyleTab();
        cardManHinh.show(pnlGocCard, CARD_DANH_SACH);
    }

    /** Mở lại màn danh sách và tải mới dữ liệu ngoại lệ/xe quay lại. */
    public void lamMoi() {
        dangXemChiTiet = false;
        hoSoDangXem = null;
        ghiChuBanDau = "";
        cardManHinh.show(pnlGocCard, CARD_DANH_SACH);
        taiDanhSach();
    }

    /** Làm mới theo đúng ngữ cảnh đang mở (F5 trong chi tiết sẽ nạp lại đúng hồ sơ, không đá ra danh sách). */
    public void lamMoiTheoNguCanh() {
        if (!dangXemChiTiet || hoSoDangXem == null) {
            lamMoi();
            return;
        }
        if (!coTheRoiMan()) {
            return;
        }
        String ma = layMaMoHoSo(hoSoDangXem);
        moHoSoTheoMa(ma);
    }

    /** Kiểm tra có thể rời màn hình chi tiết mà không làm mất ghi chú phê duyệt đang gõ dở hay không. */
    public boolean coTheRoiMan() {
        if (!dangXemChiTiet || hoSoDangXem == null || !hoSoDangXem.isChoDuyet()) {
            return true;
        }
        String hienTai = txaGhiChuQuanLy.getText().trim();
        if (hienTai.equals(ghiChuBanDau.trim())) {
            return true;
        }
        int chon = JOptionPane.showConfirmDialog(
                this,
                "Bạn đang nhập dở lý do phê duyệt cho hồ sơ " + hoSoDangXem.getPhieuTiepNhan().getMaPhieu()
                        + ".\nBạn có chắc chắn muốn hủy nội dung chưa lưu?",
                "Xác nhận rời màn hình",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        return chon == JOptionPane.YES_OPTION;
    }

    private String layMaMoHoSo(HoSoNgoaiLeQuayLai hs) {
        if (hs.getPheDuyet() != null && hs.getPheDuyet().getMaPheDuyet() != null) {
            return hs.getPheDuyet().getMaPheDuyet();
        }
        return hs.getPhieuTiepNhan().getMaPhieu();
    }

    /** Mở thẳng màn đối chiếu chi tiết của một mã phê duyệt hoặc mở tab Phiếu đang chờ phân công lại. */
    public void moHoSoTheoMa(final String maCanMo) {
        if (maCanMo == null || maCanMo.isBlank()) {
            lamMoi();
            return;
        }
        if ("CHO_PHAN_CONG".equals(maCanMo)) {
            dangXemChiTiet = false;
            hoSoDangXem = null;
            ghiChuBanDau = "";
            tabDangChon = TAB_PHIEU_CHO;
            trangHienTai = 1;
            cardManHinh.show(pnlGocCard, CARD_DANH_SACH);
            capNhatStyleTab();
            capNhatTieuDeCot();
            taiDanhSach();
            return;
        }
        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final HoSoNgoaiLeQuayLai hs = ngoaiLeDAO.layChiTietTheoMa(maCanMo);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            if (hs != null) {
                                hienThiChiTiet(hs);
                            } else {
                                lamMoi();
                            }
                        }
                    });
                } catch (SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            JOptionPane.showMessageDialog(XeQuayLaiNgoaiLePanel.this,
                                    "Không tải được chi tiết hồ sơ ngoại lệ: " + ex.getMessage(),
                                    "Lỗi dữ liệu", JOptionPane.ERROR_MESSAGE);
                            lamMoi();
                        }
                    });
                }
            }
        }, "garage-open-ngoaile");
        luong.setDaemon(true);
        luong.start();
    }

    private JPanel dungManDanhSach() {
        JPanel pnl = new JPanel(new BorderLayout(0, 14));
        pnl.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnl.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel pnlHeader = new JPanel(new BorderLayout(0, 3));
        pnlHeader.setOpaque(false);

        JLabel lblTieuDe = new JLabel("Xe quay lại & Duyệt ngoại lệ trách nhiệm");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JLabel lblMoTa = new JLabel("Đối chiếu hồ sơ gốc, phê duyệt bảo hành 0 đ / khách trả phí "
                + "và phân công lại phiếu đang chờ khi nhân viên nghỉ việc hoặc bị khóa tài khoản.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlHeader.add(lblTieuDe, BorderLayout.NORTH);
        pnlHeader.add(lblMoTa, BorderLayout.SOUTH);
        pnl.add(pnlHeader, BorderLayout.NORTH);

        TheBoGocPanel pnlThe = new TheBoGocPanel(new BorderLayout(0, 12), 10, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlThe.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JPanel pnlThanhLoc = new JPanel(new BorderLayout(12, 0));
        pnlThanhLoc.setOpaque(false);

        JPanel pnlTab = new JPanel();
        pnlTab.setLayout(new BoxLayout(pnlTab, BoxLayout.X_AXIS));
        pnlTab.setOpaque(false);
        pnlTab.add(btnTabChoDuyet);
        pnlTab.add(Box.createHorizontalStrut(8));
        pnlTab.add(btnTabDaXuLy);
        pnlTab.add(Box.createHorizontalStrut(8));
        pnlTab.add(btnTabPhieuCho);

        JPanel pnlTimPhai = new JPanel();
        pnlTimPhai.setLayout(new BoxLayout(pnlTimPhai, BoxLayout.X_AXIS));
        pnlTimPhai.setOpaque(false);
        txtTimKiem.setMaximumSize(new Dimension(285, 34));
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

        ThemeFlatLaf.chuanHoaBang(tblNgoaiLe);
        tblNgoaiLe.setRowHeight(52);
        tblNgoaiLe.setRowSelectionAllowed(false);

        cauHinhCot(COT_MA_PD, 82, 88, 98);
        cauHinhCot(COT_MA_PHIEU, 86, 92, 102);
        cauHinhCot(COT_BIEN_SO, 94, 102, 114);
        cauHinhCot(COT_KHACH_HANG, 120, 155, 0);
        cauHinhCot(COT_HO_SO_GOC, 84, 92, 102);
        cauHinhCot(COT_LOAI, 130, 165, 0);
        cauHinhCot(COT_TRANG_THAI, 134, 144, 165);
        cauHinhCot(COT_THAO_TAC, 112, 118, 124);

        tblNgoaiLe.getColumnModel().getColumn(COT_MA_PD).setCellRenderer(new RendererDam());
        tblNgoaiLe.getColumnModel().getColumn(COT_MA_PHIEU).setCellRenderer(new RendererDam());
        tblNgoaiLe.getColumnModel().getColumn(COT_BIEN_SO).setCellRenderer(new RendererDam());
        tblNgoaiLe.getColumnModel().getColumn(COT_KHACH_HANG).setCellRenderer(new RendererThuong());
        tblNgoaiLe.getColumnModel().getColumn(COT_HO_SO_GOC).setCellRenderer(new RendererThuong());
        tblNgoaiLe.getColumnModel().getColumn(COT_LOAI).setCellRenderer(new RendererThuong());
        tblNgoaiLe.getColumnModel().getColumn(COT_TRANG_THAI).setCellRenderer(new RendererTrangThai());
        tblNgoaiLe.getColumnModel().getColumn(COT_THAO_TAC).setCellRenderer(new RendererThaoTac());
        tblNgoaiLe.getColumnModel().getColumn(COT_THAO_TAC).setCellEditor(new EditorThaoTac());

        tblNgoaiLe.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int viewRow = tblNgoaiLe.rowAtPoint(e.getPoint());
                    int viewCol = tblNgoaiLe.columnAtPoint(e.getPoint());
                    if (viewRow >= 0 && viewCol != COT_THAO_TAC) {
                        int modelRow = tblNgoaiLe.convertRowIndexToModel(viewRow);
                        if (tabDangChon == TAB_PHIEU_CHO) {
                            if (modelRow >= 0 && modelRow < danhSachPhieuCho.size()) {
                                moHopThoaiPhanCongLai(danhSachPhieuCho.get(modelRow));
                            }
                        } else if (modelRow >= 0 && modelRow < danhSachHienTai.size()) {
                            moHoSoTheoMa(layMaMoHoSo(danhSachHienTai.get(modelRow)));
                        }
                    }
                }
            }
        });

        JScrollPane scrBang = new JScrollPane(tblNgoaiLe);
        scrBang.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrBang.getViewport().setBackground(Color.WHITE);
        scrBang.getVerticalScrollBar().setUnitIncrement(16);

        pnlTrangThaiTrong.setBackground(ThemeFlatLaf.MAU_NEN_THE_MOI);
        pnlTrangThaiTrong.setBorder(BorderFactory.createMatteBorder(0, 1, 1, 1, ThemeFlatLaf.MAU_VIEN));
        lblTrangThaiTrong.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblTrangThaiTrong.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        btnChuyenSangDaXuLy.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tabDangChon = TAB_DA_XU_LY;
                trangHienTai = 1;
                capNhatStyleTab();
                capNhatTieuDeCot();
                taiDanhSach();
            }
        });
        pnlTrangThaiTrong.add(lblTrangThaiTrong);
        pnlTrangThaiTrong.add(btnChuyenSangDaXuLy);
        pnlTrangThaiTrong.setVisible(false);

        JPanel pnlVungBang = new JPanel(new BorderLayout());
        pnlVungBang.setOpaque(false);
        pnlVungBang.add(scrBang, BorderLayout.CENTER);
        pnlVungBang.add(pnlTrangThaiTrong, BorderLayout.SOUTH);
        pnlThe.add(pnlVungBang, BorderLayout.CENTER);

        pnlPhanTrang.datSuKienChuyenTrang(new PhanTrangPanel.SuKienChuyenTrang() {
            @Override
            public void khiChuyenTrang(int trangMoi) {
                trangHienTai = trangMoi;
                taiDanhSach();
            }
        });
        pnlThe.add(pnlPhanTrang, BorderLayout.SOUTH);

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

        pnl.add(pnlThe, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel dungManChiTiet() {
        JPanel pnl = new JPanel(new BorderLayout(0, 14));
        pnl.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnl.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Thanh tiêu đề màn chi tiết
        JPanel pnlHeaderCT = new JPanel(new BorderLayout(12, 0));
        pnlHeaderCT.setOpaque(false);

        JPanel pnlTraiCT = new JPanel(new BorderLayout(0, 4));
        pnlTraiCT.setOpaque(false);

        JPanel pnlDongTren = new JPanel(new BorderLayout(10, 0));
        pnlDongTren.setOpaque(false);

        btnQuayLai.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (coTheRoiMan()) {
                    lamMoi();
                }
            }
        });

        lblTieuDeChiTiet.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDeChiTiet.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblTieuDeChiTiet.setMinimumSize(new Dimension(0, 0));

        pnlDongTren.add(btnQuayLai, BorderLayout.WEST);
        pnlDongTren.add(lblTieuDeChiTiet, BorderLayout.CENTER);

        JLabel lblMoTaCT = new JLabel("Quản lý xem kết luận kiểm tra và phê duyệt phương án trách nhiệm, chi phí khắc phục.");
        lblMoTaCT.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTaCT.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        pnlTraiCT.add(pnlDongTren, BorderLayout.NORTH);
        pnlTraiCT.add(lblMoTaCT, BorderLayout.SOUTH);

        JPanel pnlPhaiCT = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        pnlPhaiCT.setOpaque(false);
        lblBadgeTrangThaiCT.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        pnlPhaiCT.add(lblBadgeTrangThaiCT);

        pnlHeaderCT.add(pnlTraiCT, BorderLayout.CENTER);
        pnlHeaderCT.add(pnlPhaiCT, BorderLayout.EAST);
        pnl.add(pnlHeaderCT, BorderLayout.NORTH);

        // Thân 2 cột giống Figma 04.7 bằng BorderLayout: Trái co giãn + Phải cố định 352px
        JPanel pnlHaiCot = new JPanel(new BorderLayout(14, 0));
        pnlHaiCot.setOpaque(false);

        // Cột trái
        TheBoGocPanel pnlTheTrai = new TheBoGocPanel(new BorderLayout(0, 12), 10, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlTheTrai.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        pnlTheTrai.setPreferredSize(new Dimension(0, 0));
        pnlTheTrai.setMinimumSize(new Dimension(0, 0));

        JLabel lblTieuDeTrai = new JLabel("Thông tin đối chiếu & Phê duyệt phương án");
        lblTieuDeTrai.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTieuDeTrai.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlTheTrai.add(lblTieuDeTrai, BorderLayout.NORTH);

        PanelCuonTheoChieuRong pnlNoiDungTrai = new PanelCuonTheoChieuRong();
        pnlNoiDungTrai.setLayout(new BoxLayout(pnlNoiDungTrai, BoxLayout.Y_AXIS));
        pnlNoiDungTrai.setBackground(Color.WHITE);

        pnlNoiDungTrai.add(taoKhoiThongTin(lblTieuDePhanAnh, txaPhanAnhKhach,
                ThemeFlatLaf.MAU_NEN_THE_MOI, ThemeFlatLaf.MAU_VIEN));
        pnlNoiDungTrai.add(Box.createVerticalStrut(10));
        pnlNoiDungTrai.add(taoKhoiThongTin(lblTieuDeKetLuan, txaKetLuanKiemTra,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN));
        pnlNoiDungTrai.add(Box.createVerticalStrut(14));

        JLabel lblChonQD = new JLabel("Chọn quyết định của Quản lý *");
        lblChonQD.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblChonQD.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblChonQD.setAlignmentX(LEFT_ALIGNMENT);
        pnlNoiDungTrai.add(lblChonQD);
        pnlNoiDungTrai.add(Box.createVerticalStrut(6));

        JPanel pnlRadio = new JPanel();
        pnlRadio.setLayout(new BoxLayout(pnlRadio, BoxLayout.Y_AXIS));
        pnlRadio.setOpaque(false);
        pnlRadio.setAlignmentX(LEFT_ALIGNMENT);
        pnlRadio.add(radBaoHanhMienPhi);
        pnlRadio.add(Box.createVerticalStrut(4));
        pnlRadio.add(radKhachTraPhi);
        pnlNoiDungTrai.add(pnlRadio);
        pnlNoiDungTrai.add(Box.createVerticalStrut(12));

        JLabel lblGhiChu = new JLabel("Lý do / Ghi chú phê duyệt của Quản lý *");
        lblGhiChu.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblGhiChu.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblGhiChu.setAlignmentX(LEFT_ALIGNMENT);
        pnlNoiDungTrai.add(lblGhiChu);
        pnlNoiDungTrai.add(Box.createVerticalStrut(6));

        JScrollPane scrGhiChu = new JScrollPane(txaGhiChuQuanLy);
        scrGhiChu.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN, 1));
        scrGhiChu.setAlignmentX(LEFT_ALIGNMENT);
        scrGhiChu.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        scrGhiChu.setPreferredSize(new Dimension(0, 84));
        pnlNoiDungTrai.add(scrGhiChu);
        pnlNoiDungTrai.add(Box.createVerticalGlue());

        JScrollPane scrTrai = new JScrollPane(pnlNoiDungTrai);
        scrTrai.setBorder(null);
        scrTrai.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrTrai.getViewport().setBackground(Color.WHITE);
        scrTrai.getVerticalScrollBar().setUnitIncrement(16);
        pnlTheTrai.add(scrTrai, BorderLayout.CENTER);

        // Chân thẻ trái: Lưu vết + Nút phê duyệt
        JPanel pnlChanTrai = new JPanel(new BorderLayout(12, 0));
        pnlChanTrai.setOpaque(false);
        pnlChanTrai.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)
        ));

        lblLuuVetDuyet.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblLuuVetDuyet.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblLuuVetDuyet.setMinimumSize(new Dimension(0, 0));

        btnPheDuyet.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                xuLyPheDuyet();
            }
        });

        pnlChanTrai.add(lblLuuVetDuyet, BorderLayout.CENTER);
        pnlChanTrai.add(btnPheDuyet, BorderLayout.EAST);
        pnlTheTrai.add(pnlChanTrai, BorderLayout.SOUTH);

        // Cột phải: Hồ sơ gốc liên kết
        TheBoGocPanel pnlThePhai = new TheBoGocPanel(new BorderLayout(0, 12), 10, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlThePhai.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        pnlThePhai.setPreferredSize(new Dimension(352, 0));
        pnlThePhai.setMinimumSize(new Dimension(320, 0));

        lblTieuDeHoSoGoc.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTieuDeHoSoGoc.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlThePhai.add(lblTieuDeHoSoGoc, BorderLayout.NORTH);

        PanelCuonTheoChieuRong pnlThongTinGoc = new PanelCuonTheoChieuRong();
        pnlThongTinGoc.setLayout(new BoxLayout(pnlThongTinGoc, BoxLayout.Y_AXIS));
        pnlThongTinGoc.setBackground(Color.WHITE);

        pnlThongTinGoc.add(taoDongHoSoGoc("Mã hồ sơ gốc", lblMaHoSoGoc));
        pnlThongTinGoc.add(taoDongHoSoGoc("Thợ sửa lần trước", lblThoSuaGoc));
        pnlThongTinGoc.add(taoDongHoSoGoc("NV kiểm tra cũ", lblNvKiemTraGoc));
        pnlThongTinGoc.add(taoDongHoSoGoc("Hóa đơn gốc", lblHoaDonGoc));
        pnlThongTinGoc.add(taoDongHoSoGoc("Lễ tân tiếp nhận lại", lblLeTanTiepNhan));
        pnlThongTinGoc.add(Box.createVerticalStrut(14));
        pnlThongTinGoc.add(taoBannerQuyTacBaoHanh());
        pnlThongTinGoc.add(Box.createVerticalGlue());

        JScrollPane scrPhai = new JScrollPane(pnlThongTinGoc);
        scrPhai.setBorder(null);
        scrPhai.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrPhai.getViewport().setBackground(Color.WHITE);
        scrPhai.getVerticalScrollBar().setUnitIncrement(16);
        pnlThePhai.add(scrPhai, BorderLayout.CENTER);

        pnlHaiCot.add(pnlTheTrai, BorderLayout.CENTER);
        pnlHaiCot.add(pnlThePhai, BorderLayout.EAST);

        pnl.add(pnlHaiCot, BorderLayout.CENTER);
        return pnl;
    }

    private void cauHinhCot(int chiSo, int minW, int prefW, int maxW) {
        TableColumn col = tblNgoaiLe.getColumnModel().getColumn(chiSo);
        col.setMinWidth(minW);
        col.setPreferredWidth(prefW);
        if (maxW > 0) {
            col.setMaxWidth(maxW);
        }
    }

    private TheBoGocPanel taoKhoiThongTin(JLabel lblTieuDe, JTextArea txaNoiDung, Color nen, Color vien) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 6), 8, nen, vien) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        pnl.setAlignmentX(LEFT_ALIGNMENT);

        lblTieuDe.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        pnl.add(lblTieuDe, BorderLayout.NORTH);
        pnl.add(txaNoiDung, BorderLayout.CENTER);
        return pnl;
    }

    private JTextArea taoOChiDocNhieuDong() {
        JTextArea txa = new JTextArea(2, 20);
        txa.setEditable(false);
        txa.setOpaque(false);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        txa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        return txa;
    }

    private JRadioButton taoNutRadio(String text) {
        JRadioButton rad = new JRadioButton(text);
        rad.setOpaque(false);
        rad.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        rad.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        rad.setFocusPainted(false);
        rad.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return rad;
    }

    private JPanel taoDongHoSoGoc(String nhan, JLabel lblGiaTri) {
        JPanel pnl = new JPanel(new BorderLayout(8, 0));
        pnl.setOpaque(false);
        pnl.setAlignmentX(LEFT_ALIGNMENT);
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        pnl.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));

        JLabel lblTen = new JLabel(nhan);
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblTen.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        lblGiaTri.setMinimumSize(new Dimension(0, 0));

        pnl.add(lblTen, BorderLayout.WEST);
        pnl.add(lblGiaTri, BorderLayout.CENTER);
        return pnl;
    }

    private TheBoGocPanel taoBannerQuyTacBaoHanh() {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(8, 0), 8,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        pnl.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblIcon = new JLabel(BieuTuongUtil.iconThongTin(16, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        lblIcon.setVerticalAlignment(SwingConstants.TOP);

        JLabel lbl = new JLabel("<html>Khi Quản lý phê duyệt, hệ thống tự chuyển hồ sơ sang Báo giá để NV Kiểm tra "
                + "tạo lệnh sửa; sau nghiệm thu đạt, hồ sơ Bảo hành miễn phí tự mở khóa Miễn thu 0 đ tại Lễ tân.</html>");
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lbl.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);

        pnl.add(lblIcon, BorderLayout.WEST);
        pnl.add(lbl, BorderLayout.CENTER);
        return pnl;
    }

    private JLabel taoNhanGiaTriGoc() {
        JLabel lbl = new JLabel("—", SwingConstants.RIGHT);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        return lbl;
    }

    private JButton taoNutTab(String nhan, final int tabMucTieu) {
        JButton btn = new JButton(nhan);
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tabDangChon = tabMucTieu;
                trangHienTai = 1;
                capNhatStyleTab();
                capNhatTieuDeCot();
                taiDanhSach();
            }
        });
        return btn;
    }

    private void capNhatStyleTab() {
        if (tabDangChon == TAB_CHO_DUYET) {
            btnTabChoDuyet.setBackground(ThemeFlatLaf.MAU_CAM_DAM);
            btnTabChoDuyet.setForeground(Color.WHITE);
            btnTabChoDuyet.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 6,13,6,13; borderColor: #B45309; hoverBackground: #B45309");
        } else {
            btnTabChoDuyet.setBackground(ThemeFlatLaf.MAU_CAM_NEN);
            btnTabChoDuyet.setForeground(ThemeFlatLaf.MAU_CAM_CHU);
            btnTabChoDuyet.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 6,13,6,13; borderColor: #FCD34D; hoverBackground: #FDE68A");
        }

        if (tabDangChon == TAB_DA_XU_LY) {
            btnTabDaXuLy.setBackground(ThemeFlatLaf.MAU_CHINH_NHE);
            btnTabDaXuLy.setForeground(ThemeFlatLaf.MAU_CHINH);
            btnTabDaXuLy.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 6,13,6,13; borderColor: #9CD8BC; hoverBackground: #D5EFE2");
        } else {
            btnTabDaXuLy.setBackground(ThemeFlatLaf.MAU_NEN_APP);
            btnTabDaXuLy.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            btnTabDaXuLy.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 6,13,6,13; borderColor: #D1DFDC; hoverBackground: #E6EEEC");
        }

        if (tabDangChon == TAB_PHIEU_CHO) {
            btnTabPhieuCho.setBackground(ThemeFlatLaf.MAU_CHINH);
            btnTabPhieuCho.setForeground(Color.WHITE);
            btnTabPhieuCho.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 6,13,6,13; borderColor: #0E5544; hoverBackground: #0E5544");
        } else {
            btnTabPhieuCho.setBackground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN);
            btnTabPhieuCho.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
            btnTabPhieuCho.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 8; margin: 6,13,6,13; borderColor: #BAE6FD; hoverBackground: #DBEAFE");
        }
    }

    private void capNhatTieuDeCot() {
        String[] tieuDe = tabDangChon == TAB_PHIEU_CHO
                ? new String[] {
                        "MÃ VIỆC", "MÃ PHIẾU", "BIỂN SỐ", "KHÁCH HÀNG",
                        "VAI TRÒ / KỸ NĂNG", "NỘI DUNG CÔNG VIỆC", "TRẠNG THÁI", "THAO TÁC"
                }
                : new String[] {
                        "MÃ DUYỆT", "MÃ PHIẾU", "BIỂN SỐ", "KHÁCH HÀNG",
                        "HỒ SƠ GỐC", "LOẠI NGOẠI LỆ", "TRẠNG THÁI", "THAO TÁC"
                };
        for (int i = 0; i < tieuDe.length; i++) {
            tblNgoaiLe.getColumnModel().getColumn(i).setHeaderValue(tieuDe[i]);
        }
        if (tblNgoaiLe.getTableHeader() != null) {
            tblNgoaiLe.getTableHeader().repaint();
        }
    }

    private void datLaiBoLoc() {
        dangDatLaiLoc = true;
        try {
            timerTimKiem.stop();
            txtTimKiem.setText("");
            trangHienTai = 1;
        } finally {
            dangDatLaiLoc = false;
        }
        taiDanhSach();
    }

    private void taiDanhSach() {
        if (tblNgoaiLe.isEditing()) {
            tblNgoaiLe.getCellEditor().stopCellEditing();
        }
        final String tuKhoa = txtTimKiem.getText().trim();
        final int tabMucTieu = tabDangChon;
        final int trangCanTai = trangHienTai;
        final long phien = phienTaiDuLieu.incrementAndGet();

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (tabMucTieu == TAB_PHIEU_CHO) {
                        final PheDuyetNgoaiLeDAO.KetQuaTrangPhieuCho kq = ngoaiLeDAO.taiTrangPhieuChoPhanCong(
                                tuKhoa, trangCanTai, PhanTrangPanel.SO_DONG_MOI_TRANG);
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                    return;
                                }
                                trangHienTai = kq.getTrangHopLe();
                                btnTabChoDuyet.setText("Chờ Quản lý duyệt (" + kq.getTongChoDuyet() + ")");
                                btnTabDaXuLy.setText("Đã xử lý (" + kq.getTongDaXuLy() + ")");
                                btnTabPhieuCho.setText("Phiếu đang chờ (" + kq.getTongPhieuCho() + ")");
                                capNhatBangPhieuCho(kq.getDanhSach(), kq.getTongKhopBoLoc());
                            }
                        });
                    } else {
                        final PheDuyetNgoaiLeDAO.KetQuaTrangNgoaiLe kq = ngoaiLeDAO.taiTrangNgoaiLe(
                                tuKhoa, tabMucTieu == TAB_CHO_DUYET, trangCanTai, PhanTrangPanel.SO_DONG_MOI_TRANG);
                        SwingUtilities.invokeLater(new Runnable() {
                            @Override
                            public void run() {
                                if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                    return;
                                }
                                trangHienTai = kq.getTrangHopLe();
                                btnTabChoDuyet.setText("Chờ Quản lý duyệt (" + kq.getTongChoDuyet() + ")");
                                btnTabDaXuLy.setText("Đã xử lý (" + kq.getTongDaXuLy() + ")");
                                btnTabPhieuCho.setText("Phiếu đang chờ (" + kq.getTongPhieuCho() + ")");
                                capNhatBang(kq.getDanhSach(), kq.getTongKhopBoLoc(), kq.getTongDaXuLy());
                            }
                        });
                    }
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable() || phien != phienTaiDuLieu.get()) {
                                return;
                            }
                            JOptionPane.showMessageDialog(
                                    XeQuayLaiNgoaiLePanel.this,
                                    "Không tải được danh sách ngoại lệ: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-load-ngoaile");
        luong.setDaemon(true);
        luong.start();
    }

    private void capNhatBang(List<HoSoNgoaiLeQuayLai> ds, int tongLoc, int tongDaXuLy) {
        danhSachPhieuCho.clear();
        danhSachHienTai.clear();
        danhSachHienTai.addAll(ds);
        modelBang.setRowCount(0);

        for (HoSoNgoaiLeQuayLai hs : ds) {
            PheDuyetNgoaiLe pd = hs.getPheDuyet();
            PhieuTiepNhan ptn = hs.getPhieuTiepNhan();
            String maPD = pd == null ? "(Chưa lập)" : pd.getMaPheDuyet();
            String maGoc = ptn.getPhieuGoc() == null ? "—" : ptn.getPhieuGoc().getMaPhieu();
            modelBang.addRow(new Object[] {
                    maPD,
                    ptn.getMaPhieu(),
                    ptn.getXe().getBienSo(),
                    ptn.getKhachHang().getHoTen(),
                    maGoc,
                    hs.getTenLoaiNgoaiLeHienThi(),
                    hs.getTenTrangThaiHienThi(),
                    ""
            });
        }
        pnlPhanTrang.capNhatDuLieu(trangHienTai, tongLoc);
        capNhatTrangThaiTrong(ds.isEmpty(), tongDaXuLy);
    }

    private void capNhatBangPhieuCho(List<PheDuyetNgoaiLeDAO.PhieuChoPhanCong> ds, int tongLoc) {
        danhSachHienTai.clear();
        danhSachPhieuCho.clear();
        danhSachPhieuCho.addAll(ds);
        modelBang.setRowCount(0);

        for (PheDuyetNgoaiLeDAO.PhieuChoPhanCong pc : ds) {
            String vaiTroVaKyNang = pc.getTenLoaiHienThi() + " · " + pc.getTenKyNangYeuCau();
            modelBang.addRow(new Object[] {
                    pc.getMaDoiTuong(),
                    pc.getMaPhieu(),
                    pc.getBienSo(),
                    pc.getTenKhachHang(),
                    vaiTroVaKyNang,
                    pc.getMoTaViec(),
                    "Chờ phân công lại",
                    ""
            });
        }
        pnlPhanTrang.capNhatDuLieu(trangHienTai, tongLoc);
        capNhatTrangThaiTrong(ds.isEmpty(), 0);
    }

    private void capNhatTrangThaiTrong(boolean rong, int tongDaXuLy) {
        if (!rong) {
            pnlTrangThaiTrong.setVisible(false);
            return;
        }
        String tuKhoa = txtTimKiem.getText().trim();
        if (!tuKhoa.isEmpty()) {
            lblTrangThaiTrong.setText("Không tìm thấy dữ liệu nào khớp từ khóa \"" + tuKhoa + "\".");
            btnChuyenSangDaXuLy.setVisible(false);
        } else if (tabDangChon == TAB_PHIEU_CHO) {
            lblTrangThaiTrong.setText("Hiện không có phiếu hoặc hạng mục nào bị gián đoạn cần phân công lại.");
            btnChuyenSangDaXuLy.setVisible(false);
        } else if (tabDangChon == TAB_CHO_DUYET) {
            lblTrangThaiTrong.setText("Hiện không có hồ sơ ngoại lệ nào đang chờ Quản lý duyệt.");
            if (tongDaXuLy > 0) {
                btnChuyenSangDaXuLy.setText("Xem " + tongDaXuLy + " hồ sơ đã xử lý");
                btnChuyenSangDaXuLy.setVisible(true);
            } else {
                btnChuyenSangDaXuLy.setVisible(false);
            }
        } else {
            lblTrangThaiTrong.setText("Chưa có hồ sơ ngoại lệ nào đã xử lý.");
            btnChuyenSangDaXuLy.setVisible(false);
        }
        pnlTrangThaiTrong.setVisible(true);
        pnlTrangThaiTrong.revalidate();
        pnlTrangThaiTrong.repaint();
    }

    private void moHopThoaiPhanCongLai(final PheDuyetNgoaiLeDAO.PhieuChoPhanCong phieu) {
        Thread luongTaiNV = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<NhanVien> dsNV = ngoaiLeDAO.layDanhSachNhanVienPhuHop(
                            phieu.getLoaiViec(), phieu.getMaKyNangYeuCau());
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            if (dsNV.isEmpty()) {
                                JOptionPane.showMessageDialog(
                                        XeQuayLaiNgoaiLePanel.this,
                                        "Hiện chưa có nhân viên đang làm việc phù hợp ("
                                                + phieu.getTenLoaiHienThi() + " · " + phieu.getTenKyNangYeuCau()
                                                + ") để phân công lại.",
                                        "Chưa có nhân viên phù hợp",
                                        JOptionPane.WARNING_MESSAGE
                                );
                                return;
                            }
                            String[] luaChon = new String[dsNV.size()];
                            for (int i = 0; i < dsNV.size(); i++) {
                                NhanVien nv = dsNV.get(i);
                                luaChon[i] = nv.getMaNhanVien() + " — " + nv.getHoTen();
                            }
                            JComboBox<String> cmbNhanVien = new JComboBox<>(luaChon);
                            JPanel pnlChon = new JPanel(new BorderLayout(0, 8));
                            pnlChon.add(new JLabel("<html>Phân công lại <b>" + phieu.getMaDoiTuong()
                                    + "</b> (Xe " + phieu.getBienSo() + " — " + phieu.getMoTaViec()
                                    + ")<br>Chọn nhân viên thay thế (" + phieu.getTenLoaiHienThi() + "):</html>"),
                                    BorderLayout.NORTH);
                            pnlChon.add(cmbNhanVien, BorderLayout.CENTER);

                            int kq = JOptionPane.showConfirmDialog(
                                    XeQuayLaiNgoaiLePanel.this,
                                    pnlChon,
                                    "Phân công lại nhân viên phụ trách",
                                    JOptionPane.OK_CANCEL_OPTION,
                                    JOptionPane.PLAIN_MESSAGE
                            );
                            if (kq != JOptionPane.OK_OPTION) {
                                return;
                            }
                            int chiSo = cmbNhanVien.getSelectedIndex();
                            if (chiSo < 0 || chiSo >= dsNV.size()) {
                                return;
                            }
                            final NhanVien nvDuocChon = dsNV.get(chiSo);
                            thucHienPhanCongLai(phieu, nvDuocChon);
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            JOptionPane.showMessageDialog(
                                    XeQuayLaiNgoaiLePanel.this,
                                    "Không tải được danh sách nhân viên phù hợp: " + ex.getMessage(),
                                    "Lỗi dữ liệu",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-load-nv-phancong");
        luongTaiNV.setDaemon(true);
        luongTaiNV.start();
    }

    private void thucHienPhanCongLai(final PheDuyetNgoaiLeDAO.PhieuChoPhanCong phieu, final NhanVien nvMoi) {
        Thread luongLuu = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    ngoaiLeDAO.phanCongLaiNhanVien(phieu.getLoaiViec(), phieu.getMaDoiTuong(),
                            nvMoi.getMaNhanVien());
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            if (khiCanDongBoThongBao != null) {
                                khiCanDongBoThongBao.run();
                            }
                            JOptionPane.showMessageDialog(
                                    XeQuayLaiNgoaiLePanel.this,
                                    "Đã phân công " + phieu.getMaDoiTuong() + " cho "
                                            + nvMoi.getHoTen() + " (" + nvMoi.getMaNhanVien() + ").",
                                    "Phân công lại thành công",
                                    JOptionPane.INFORMATION_MESSAGE
                            );
                            taiDanhSach();
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            JOptionPane.showMessageDialog(
                                    XeQuayLaiNgoaiLePanel.this,
                                    "Không thể phân công lại: " + ex.getMessage(),
                                    "Lỗi phân công",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                }
            }
        }, "garage-save-phancong");
        luongLuu.setDaemon(true);
        luongLuu.start();
    }

    private void hienThiChiTiet(HoSoNgoaiLeQuayLai hs) {
        this.hoSoDangXem = hs;
        PhieuTiepNhan ptn = hs.getPhieuTiepNhan();
        Xe xe = ptn.getXe();
        PheDuyetNgoaiLe pd = hs.getPheDuyet();

        lblTieuDeChiTiet.setText("Xử lý ngoại lệ · " + ptn.getMaPhieu()
                + " (" + xe.ghepTenXe() + " · " + xe.getBienSo() + ")");
        lblTieuDeChiTiet.setToolTipText(lblTieuDeChiTiet.getText());

        if (hs.isChoDuyet()) {
            lblBadgeTrangThaiCT.setText("Cần Quản lý phê duyệt");
            lblBadgeTrangThaiCT.capNhatMau(ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_CHU, ThemeFlatLaf.MAU_CAM_VIEN);
        } else if ("DA_DUYET".equals(hs.getTrangThaiDuyet())) {
            lblBadgeTrangThaiCT.setText("Đã phê duyệt bảo hành 0 đ");
            lblBadgeTrangThaiCT.capNhatMau(ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH, ThemeFlatLaf.MAU_CHINH_VIEN);
        } else {
            lblBadgeTrangThaiCT.setText("Đã xử lý (Không miễn thu)");
            lblBadgeTrangThaiCT.capNhatMau(ThemeFlatLaf.MAU_NEN_CHI_DOC, ThemeFlatLaf.MAU_CHU_PHU, ThemeFlatLaf.MAU_VIEN);
        }

        String ngayNhan = ptn.getThoiGianNhan() == null ? "" : " · " + DinhDangUtil.dinhDangNgay(ptn.getThoiGianNhan().toLocalDate());
        lblTieuDePhanAnh.setText("Phản ánh của khách (" + ptn.getKhachHang().getHoTen() + ngayNhan + ")");
        String phanAnh = ptn.getYeuCauKhachHang();
        if (!hs.getTinhTrangBanDau().isEmpty()) {
            phanAnh = phanAnh + "\nHiện trạng tiếp nhận: " + hs.getTinhTrangBanDau();
        }
        txaPhanAnhKhach.setText(phanAnh);

        NhanVien nvKT = hs.getNhanVienKiemTra();
        lblTieuDeKetLuan.setText("Kết luận của NV Kiểm tra"
                + (nvKT == null ? "" : " (" + nvKT.getHoTen() + " · " + nvKT.getMaNhanVien() + ")"));
        String ketLuan = !hs.getKetLuanKiemTra().isEmpty()
                ? hs.getKetLuanKiemTra()
                : (pd != null ? pd.getLyDo() : "Chưa có biên bản kết luận kiểm tra.");
        txaKetLuanKiemTra.setText(ketLuan);

        // Thông tin hồ sơ gốc liên kết
        String maGoc = ptn.getPhieuGoc() == null ? "Không có" : ptn.getPhieuGoc().getMaPhieu();
        lblTieuDeHoSoGoc.setText("Hồ sơ gốc liên kết · " + maGoc);
        String giaoGoc = hs.getNgayBanGiaoGoc() == null
                ? maGoc
                : maGoc + " (Giao " + DinhDangUtil.dinhDangNgay(hs.getNgayBanGiaoGoc().toLocalDate()) + ")";
        lblMaHoSoGoc.setText(giaoGoc);
        lblMaHoSoGoc.setToolTipText(giaoGoc);
        lblThoSuaGoc.setText(hs.getThoSuaGoc() == null
                ? "—"
                : hs.getThoSuaGoc().getHoTen() + " (" + hs.getThoSuaGoc().getMaNhanVien() + ")");
        lblThoSuaGoc.setToolTipText(lblThoSuaGoc.getText());
        lblNvKiemTraGoc.setText(hs.getNvKiemTraGoc() == null
                ? "—"
                : hs.getNvKiemTraGoc().getHoTen() + " (" + hs.getNvKiemTraGoc().getMaNhanVien() + ")");
        lblNvKiemTraGoc.setToolTipText(lblNvKiemTraGoc.getText());
        HoaDon hdGoc = hs.getHoaDonGoc();
        lblHoaDonGoc.setText(hdGoc == null
                ? "—"
                : hdGoc.getMaHoaDon() + " · " + DinhDangUtil.dinhDangTien(hdGoc.getTongTien()));
        lblHoaDonGoc.setToolTipText(lblHoaDonGoc.getText());
        lblLeTanTiepNhan.setText(hs.getNguoiTiepNhan() == null
                ? "—"
                : hs.getNguoiTiepNhan().getHoTen() + " (" + hs.getNguoiTiepNhan().getMaNhanVien() + ")");
        lblLeTanTiepNhan.setToolTipText(lblLeTanTiepNhan.getText());

        boolean choSua = hs.isChoDuyet();
        radBaoHanhMienPhi.setEnabled(choSua);
        radKhachTraPhi.setEnabled(choSua);
        txaGhiChuQuanLy.setEditable(choSua);
        txaGhiChuQuanLy.setBackground(choSua ? Color.WHITE : ThemeFlatLaf.MAU_NEN_CHI_DOC);
        btnPheDuyet.setVisible(choSua);

        if (choSua) {
            radBaoHanhMienPhi.setSelected(true);
            ghiChuBanDau = pd != null ? pd.getLyDo() : "";
            txaGhiChuQuanLy.setText(ghiChuBanDau);
            String tenQL = SessionNguoiDung.getTaiKhoanHienTai() != null
                    ? SessionNguoiDung.getTaiKhoanHienTai().getHoTen()
                    : "Quản lý";
            lblLuuVetDuyet.setText("Lưu vết người duyệt (" + tenQL + "), thời điểm và lý do vào hồ sơ "
                    + ptn.getMaPhieu() + ".");
        } else {
            String lyDoLuu = pd == null ? "" : pd.getLyDo();
            ghiChuBanDau = lyDoLuu;
            if ("DA_DUYET".equals(hs.getTrangThaiDuyet())) {
                radBaoHanhMienPhi.setSelected(true);
            } else {
                radKhachTraPhi.setSelected(true);
            }
            txaGhiChuQuanLy.setText(lyDoLuu);
            String tenDuyet = (pd != null && pd.getNguoiDuyet() != null)
                    ? pd.getNguoiDuyet().getHoTen() + " (" + pd.getNguoiDuyet().getMaNhanVien() + ")"
                    : "Quản lý";
            String thoiDiem = (pd != null && pd.getThoiDiemDuyet() != null)
                    ? DinhDangUtil.dinhDangNgayGio(pd.getThoiDiemDuyet())
                    : "—";
            lblLuuVetDuyet.setText("Đã lưu quyết định bởi " + tenDuyet + " lúc " + thoiDiem + " (chỉ đọc).");
        }

        dangXemChiTiet = true;
        cardManHinh.show(pnlGocCard, CARD_CHI_TIET);
    }

    private void xuLyPheDuyet() {
        if (hoSoDangXem == null || !hoSoDangXem.isChoDuyet()) {
            return;
        }
        final String ghiChu = txaGhiChuQuanLy.getText().trim().replaceAll("\\s+", " ");
        if (ghiChu.length() < 5 || ghiChu.length() > 900) {
            JOptionPane.showMessageDialog(
                    this,
                    "Vui lòng nhập lý do / ghi chú quyết định từ 5 đến 900 ký tự.",
                    "Thiếu lý do quyết định",
                    JOptionPane.WARNING_MESSAGE
            );
            txaGhiChuQuanLy.requestFocusInWindow();
            return;
        }

        final String phuongAn;
        final String tenPhuongAn;
        if (radBaoHanhMienPhi.isSelected()) {
            phuongAn = PheDuyetNgoaiLeDAO.PHUONG_AN_BAO_HANH_0D;
            tenPhuongAn = "Bảo hành miễn phí phần lỗi cũ (0 đ)";
        } else {
            phuongAn = PheDuyetNgoaiLeDAO.PHUONG_AN_KHACH_TRA_PHI;
            tenPhuongAn = "Từ chối bảo hành — Khách trả phí phát sinh mới (Lập báo giá)";
        }

        int chon = JOptionPane.showConfirmDialog(
                this,
                "Xác nhận phê duyệt hồ sơ " + hoSoDangXem.getPhieuTiepNhan().getMaPhieu()
                        + " (" + hoSoDangXem.getPhieuTiepNhan().getXe().getBienSo() + ")?\n"
                        + "Phương án: " + tenPhuongAn + "\n"
                        + "Quyết định sau khi lưu sẽ được lưu vết và gửi thông báo tới bộ phận liên quan.",
                "Xác nhận quyết định của Quản lý",
                JOptionPane.YES_NO_OPTION
        );
        if (chon != JOptionPane.YES_OPTION) {
            return;
        }

        btnPheDuyet.setEnabled(false);
        btnQuayLai.setEnabled(false);
        final HoSoNgoaiLeQuayLai hoSoLuu = hoSoDangXem;

        Thread luong = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String maPD = ngoaiLeDAO.xuLyQuyetDinhQuanLy(hoSoLuu, phuongAn, ghiChu);
                    final HoSoNgoaiLeQuayLai hoSoMoi = ngoaiLeDAO.layChiTietTheoMa(maPD);
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            if (!isDisplayable()) {
                                return;
                            }
                            if (khiCanDongBoThongBao != null) {
                                khiCanDongBoThongBao.run();
                            }
                            JOptionPane.showMessageDialog(
                                    XeQuayLaiNgoaiLePanel.this,
                                    "Đã lưu quyết định phê duyệt " + maPD + " và gửi thông báo xử lý thành công.",
                                    "Phê duyệt thành công",
                                    JOptionPane.INFORMATION_MESSAGE
                            );
                            if (hoSoMoi != null) {
                                hienThiChiTiet(hoSoMoi);
                            } else {
                                lamMoi();
                            }
                        }
                    });
                } catch (final SQLException ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            JOptionPane.showMessageDialog(
                                    XeQuayLaiNgoaiLePanel.this,
                                    "Không thể lưu quyết định: " + ex.getMessage(),
                                    "Lỗi phê duyệt",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    });
                } finally {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            btnPheDuyet.setEnabled(true);
                            btnQuayLai.setEnabled(true);
                        }
                    });
                }
            }
        }, "garage-approve-ngoaile");
        luong.setDaemon(true);
        luong.start();
    }

    private static JButton taoNutNhoPhu(String nhan) {
        JButton btn = ThemeFlatLaf.taoNutPhu(nhan);
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 4,10,4,10; borderColor: #D1DFDC; hoverBackground: #F2F5F4");
        return btn;
    }

    private static JButton taoNutDuyetChinh() {
        JButton btn = ThemeFlatLaf.taoNutChinh("Xử lý duyệt");
        btn.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        btn.putClientProperty(FlatClientProperties.STYLE, "arc: 8; margin: 4,10,4,10");
        return btn;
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
            lbl.setToolTipText(value == null ? "" : value.toString());
            return lbl;
        }
    }

    private static class RendererThuong extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
            lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            lbl.setBackground(Color.WHITE);
            lbl.setToolTipText(value == null ? "" : value.toString());
            return lbl;
        }
    }

    private static class RendererTrangThai implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String tt = value == null ? "" : value.toString();
            Color nen;
            Color chu;
            Color vien;
            if ("Đã phê duyệt".equals(tt)) {
                nen = ThemeFlatLaf.MAU_CHINH_NHE;
                chu = ThemeFlatLaf.MAU_CHINH;
                vien = ThemeFlatLaf.MAU_CHINH_VIEN;
            } else if ("Từ chối miễn thu".equals(tt)) {
                nen = ThemeFlatLaf.MAU_NEN_CHI_DOC;
                chu = ThemeFlatLaf.MAU_CHU_PHU;
                vien = ThemeFlatLaf.MAU_VIEN;
            } else {
                nen = ThemeFlatLaf.MAU_CAM_NEN;
                chu = ThemeFlatLaf.MAU_CAM_CHU;
                vien = ThemeFlatLaf.MAU_CAM_VIEN;
            }
            JPanel pnl = new JPanel(new BorderLayout());
            pnl.setBackground(Color.WHITE);
            pnl.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            pnl.setToolTipText(tt);
            JPanel pnlGiua = new JPanel(new GridBagLayout());
            pnlGiua.setOpaque(false);
            NhanBoGocLabel pill = new NhanBoGocLabel(tt, 6, nen, chu, vien, 4, 8);
            pill.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            pill.setToolTipText(tt);
            pnlGiua.add(pill);
            pnl.add(pnlGiua, BorderLayout.WEST);
            return pnl;
        }
    }

    private class RendererThaoTac implements TableCellRenderer {
        private final JPanel pnl;
        private final JButton btnDuyet;
        private final JButton btnXem;
        private final JButton btnPhanCong;

        RendererThaoTac() {
            pnl = new JPanel(new GridBagLayout());
            pnl.setBackground(Color.WHITE);
            btnDuyet = taoNutDuyetChinh();
            btnXem = taoNutNhoPhu("Xem chi tiết");
            btnPhanCong = ThemeFlatLaf.taoNutChinh("Phân công lại");
            btnPhanCong.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            btnPhanCong.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 6; margin: 4,10,4,10; hoverBackground: #0E5544");
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            int modelRow = table.convertRowIndexToModel(row);
            pnl.removeAll();
            if (tabDangChon == TAB_PHIEU_CHO) {
                pnl.add(btnPhanCong);
            } else {
                boolean cho = modelRow >= 0 && modelRow < danhSachHienTai.size()
                        && danhSachHienTai.get(modelRow).isChoDuyet();
                pnl.add(cho ? btnDuyet : btnXem);
            }
            return pnl;
        }
    }

    private class EditorThaoTac extends AbstractCellEditor implements TableCellEditor {
        private static final long serialVersionUID = 1L;
        private final JPanel pnl;
        private final JButton btnDuyet;
        private final JButton btnXem;
        private final JButton btnPhanCong;
        private int dongDangChon = -1;

        EditorThaoTac() {
            pnl = new JPanel(new GridBagLayout());
            pnl.setBackground(Color.WHITE);
            btnDuyet = taoNutDuyetChinh();
            btnXem = taoNutNhoPhu("Xem chi tiết");
            btnPhanCong = ThemeFlatLaf.taoNutChinh("Phân công lại");
            btnPhanCong.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            btnPhanCong.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 6; margin: 4,10,4,10; hoverBackground: #0E5544");

            ActionListener moCT = new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int idx = dongDangChon;
                    fireEditingStopped();
                    if (idx >= 0 && idx < danhSachHienTai.size()) {
                        moHoSoTheoMa(layMaMoHoSo(danhSachHienTai.get(idx)));
                    }
                }
            };
            btnDuyet.addActionListener(moCT);
            btnXem.addActionListener(moCT);
            btnPhanCong.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int idx = dongDangChon;
                    fireEditingStopped();
                    if (idx >= 0 && idx < danhSachPhieuCho.size()) {
                        moHopThoaiPhanCongLai(danhSachPhieuCho.get(idx));
                    }
                }
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected,
                                                     int row, int column) {
            dongDangChon = table.convertRowIndexToModel(row);
            pnl.removeAll();
            if (tabDangChon == TAB_PHIEU_CHO) {
                pnl.add(btnPhanCong);
            } else {
                boolean cho = dongDangChon >= 0 && dongDangChon < danhSachHienTai.size()
                        && danhSachHienTai.get(dongDangChon).isChoDuyet();
                pnl.add(cho ? btnDuyet : btnXem);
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

    /** Panel khóa chiều rộng theo viewport của JScrollPane để tránh tràn ngang. */
    private static class PanelCuonTheoChieuRong extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
