package ui.screen.letan;

import com.formdev.flatlaf.FlatClientProperties;
import dao.HoaDonDAO;
import dao.HoaDonDAO.HoaDonDanhSach;
import dao.HoaDonDAO.HoaDonTomTat;
import dao.HoaDonDAO.HoSoLapHoaDon;
import dao.HoaDonDAO.SapXepHoSo;
import dao.HoaDonDAO.TrangHoaDon;
import dao.HoaDonDAO.TrangHoSo;
import dao.HoaDonDAO.TrangThaiLocHoaDon;
import entity.DuLieuChiTietHoaDon;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import session.SessionNguoiDung;
import ui.component.BangTuyBienPanel;
import ui.component.DongBangPanel;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

/** Quản lý phiếu chờ lập hóa đơn và toàn bộ hóa đơn đã phát hành. */
public class HoaDonPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String THE_DANH_SACH = "DANH_SACH";
    private static final String THE_THANH_TOAN = "THANH_TOAN";
    private static final String THE_XEM_HOA_DON = "XEM_HOA_DON";
    private static final int TAB_CHO_LAP = 0;
    private static final int TAB_DA_LAP = 1;
    private static final double[] COT_CHO_LAP = {185, 250, 210, 205, 170};
    private static final double[] COT_HOA_DON = {190, 135, 200, 175, 175, 145, 160};

    private final transient HoaDonDAO hoaDonDAO = new HoaDonDAO();
    private final transient Runnable suKienDuLieuThayDoi;
    private final CardLayout boCucThe;
    private final ThanhToanPanel pnlThanhToan;
    private final XemInHoaDonPanel pnlXemHoaDon;
    private final JTabbedPane tabHoaDon = new JTabbedPane();

    private final JTextField txtTimChoLap = ThemeFlatLaf.taoOTimKiem(
            "Tìm mã phiếu, khách hàng, SĐT hoặc biển số...", 30);
    private final JComboBox<String> cmbSapXepChoLap = new JComboBox<>(new String[] {"Mới nhất", "Cũ nhất"});
    private final BangTuyBienPanel pnlBangChoLap = new BangTuyBienPanel(taoDauBang(COT_CHO_LAP,
            new String[] {"PHIẾU SỬA CHỮA / TIẾP NHẬN", "KHÁCH HÀNG", "XE",
                    "HOÀN TẤT NGHIỆM THU", "THAO TÁC"}));
    private final PhanTrangPanel phanTrangChoLap = new PhanTrangPanel(13, "phiếu");
    private final Timer henTimChoLap;

    private final JTextField txtTimHoaDon = ThemeFlatLaf.taoOTimKiem(
            "Tìm mã hóa đơn, phiếu sửa chữa, khách hàng, SĐT hoặc biển số...", 30);
    private final JComboBox<String> cmbSapXepHoaDon = new JComboBox<>(new String[] {"Mới nhất", "Cũ nhất"});
    private final JComboBox<String> cmbTrangThaiHoaDon = new JComboBox<>(new String[] {
            "Tất cả trạng thái", "Chờ thanh toán", "Đã thanh toán", "Miễn thu 0 đ"
    });
    private final BangTuyBienPanel pnlBangHoaDon = new BangTuyBienPanel(taoDauBang(COT_HOA_DON,
            new String[] {"HÓA ĐƠN", "PHIẾU SỬA CHỮA", "KHÁCH HÀNG", "XE",
                    "TỔNG TIỀN / NGÀY LẬP", "TRẠNG THÁI", "THAO TÁC"}));
    private final PhanTrangPanel phanTrangHoaDon = new PhanTrangPanel(13, "hóa đơn");
    private final Timer henTimHoaDon;

    private int lanChoLap;
    private int trangChoLap = 1;
    private boolean dangTaiChoLap;
    private int lanHoaDon;
    private int trangHoaDon = 1;
    private boolean dangTaiHoaDon;
    private String maHoaDonCanFocus;
    private String theTruocKhiXem = THE_DANH_SACH;

    public HoaDonPanel(Runnable suKienDuLieuThayDoi) {
        super(new CardLayout());
        this.suKienDuLieuThayDoi = suKienDuLieuThayDoi == null ? () -> { } : suKienDuLieuThayDoi;
        boCucThe = (CardLayout) getLayout();
        setBackground(Color.WHITE);
        henTimChoLap = taoHenGio(() -> lamMoiChoLap(1));
        henTimHoaDon = taoHenGio(() -> lamMoiHoaDon(1));

        pnlThanhToan = new ThanhToanPanel(new ThanhToanPanel.SuKienThanhToan() {
            @Override
            public void khiQuayLai() {
                moDanhSachHoaDonVaFocus();
            }

            @Override
            public void khiXemHoaDon(String maHoaDon) {
                theTruocKhiXem = THE_THANH_TOAN;
                moHoaDonDaLap(maHoaDon, null);
            }

            @Override
            public void khiThanhToanThanhCong(String maHoaDon, dao.ThanhToanDAO.KetQuaThanhToan ketQua) {
                maHoaDonCanFocus = maHoaDon;
                theTruocKhiXem = THE_DANH_SACH;
                if (cmbTrangThaiHoaDon.getSelectedIndex() == 1) {
                    cmbTrangThaiHoaDon.setSelectedIndex(0);
                }
                HoaDonPanel.this.suKienDuLieuThayDoi.run();
                moHoaDonDaLap(maHoaDon, null);
            }
        });
        pnlXemHoaDon = new XemInHoaDonPanel(() -> {
            if (THE_THANH_TOAN.equals(theTruocKhiXem)) {
                theTruocKhiXem = THE_DANH_SACH;
                boCucThe.show(this, THE_THANH_TOAN);
                return;
            }
            moDanhSachHoaDonVaFocus();
        });
        add(taoNoiDung(), THE_DANH_SACH);
        add(pnlThanhToan, THE_THANH_TOAN);
        add(pnlXemHoaDon, THE_XEM_HOA_DON);
        boCucThe.show(this, THE_DANH_SACH);
    }

    private Timer taoHenGio(Runnable hanhDong) {
        Timer timer = new Timer(250, e -> hanhDong.run());
        timer.setRepeats(false);
        return timer;
    }

    private JPanel taoNoiDung() {
        JPanel pnlTrang = new JPanel(new BorderLayout(0, 14));
        pnlTrang.setBackground(Color.WHITE);
        pnlTrang.setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);
        pnlDau.add(taoTieuDe(), BorderLayout.NORTH);
        pnlDau.add(taoBanner(), BorderLayout.CENTER);
        pnlTrang.add(pnlDau, BorderLayout.NORTH);

        tabHoaDon.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        tabHoaDon.putClientProperty(FlatClientProperties.STYLE,
                "tabHeight: 40; tabArc: 8; tabType: card; selectedBackground: #E2F3EB;"
                        + " selectedForeground: #116653; hoverColor: #F2F5F4; contentSeparatorHeight: 0;"
                        + " showTabSeparators: true; tabSeparatorColor: #D1DFDC");
        tabHoaDon.addTab("Chờ lập hóa đơn", taoTabChoLap());
        tabHoaDon.addTab("Hóa đơn đã lập", taoTabHoaDon());
        tabHoaDon.addChangeListener(e -> lamMoiTabDangChon());
        pnlTrang.add(tabHoaDon, BorderLayout.CENTER);
        return pnlTrang;
    }

    private JPanel taoTieuDe() {
        JPanel pnl = taoCotDoc();
        JLabel lblTieuDe = new JLabel("Hóa đơn");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel("Lập hóa đơn cho phiếu đã nghiệm thu, thanh toán và tra cứu chứng từ đã phát hành.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnl.add(lblTieuDe);
        pnl.add(Box.createVerticalStrut(3));
        pnl.add(lblMoTa);
        return pnl;
    }

    private JPanel taoBanner() {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(8, 0), 6,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        JLabel lbl = new JLabel(
                "Chờ lập hóa đơn chỉ gồm phiếu đã nghiệm thu. Hóa đơn đã lập dùng để thanh toán, xem và in chứng từ bất biến.",
                BieuTuongUtil.iconThongTin(15, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU), JLabel.LEFT);
        lbl.setIconTextGap(8);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnl.add(lbl, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel taoTabChoLap() {
        return taoTab(taoThanhLocChoLap(), pnlBangChoLap, phanTrangChoLap,
                "Đang tải các phiếu chờ lập hóa đơn…", this::lamMoiChoLap);
    }

    private JPanel taoTabHoaDon() {
        return taoTab(taoThanhLocHoaDon(), pnlBangHoaDon, phanTrangHoaDon,
                "Chọn tab để tải danh sách hóa đơn…", this::lamMoiHoaDon);
    }

    private JPanel taoTab(JPanel pnlLoc, BangTuyBienPanel pnlBang, PhanTrangPanel phanTrang,
                           String thongBao, PhanTrangPanel.SuKienChuyenTrang suKien) {
        JButton btnLamMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnLamMoi.setPreferredSize(new Dimension(btnLamMoi.getPreferredSize().width, 34));
        btnLamMoi.setToolTipText("Tải lại dữ liệu, giữ nguyên bộ lọc và trang đang xem.");
        btnLamMoi.addActionListener(e -> suKien.khiChuyenTrang(phanTrang.getTrangHienTai()));
        pnlLoc.add(btnLamMoi);
        JPanel pnlTab = new JPanel(new BorderLayout());
        pnlTab.setOpaque(false);
        pnlTab.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlKhung.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        pnlKhung.add(pnlLoc, BorderLayout.NORTH);
        pnlKhung.add(pnlBang, BorderLayout.CENTER);
        phanTrang.datSuKienChuyenTrang(suKien);
        phanTrang.capNhatDuLieu(1, 0);
        pnlKhung.add(phanTrang, BorderLayout.SOUTH);
        pnlBang.hienThongTinGiua(thongBao);
        pnlTab.add(pnlKhung, BorderLayout.CENTER);
        return pnlTab;
    }

    private JPanel taoThanhLocChoLap() {
        JPanel pnl = taoNenThanhLoc();
        cauHinhTimKiem(txtTimChoLap, 390, this::lenLichChoLap);
        cauHinhBoLoc(cmbSapXepChoLap, 126);
        cmbSapXepChoLap.addActionListener(e -> lenLichChoLap());
        pnl.add(txtTimChoLap);
        pnl.add(cmbSapXepChoLap);
        return pnl;
    }

    private JPanel taoThanhLocHoaDon() {
        JPanel pnl = taoNenThanhLoc();
        cauHinhTimKiem(txtTimHoaDon, 440, this::lenLichHoaDon);
        cauHinhBoLoc(cmbSapXepHoaDon, 126);
        cauHinhBoLoc(cmbTrangThaiHoaDon, 168);
        cmbSapXepHoaDon.addActionListener(e -> lenLichHoaDon());
        cmbTrangThaiHoaDon.addActionListener(e -> lenLichHoaDon());
        pnl.add(txtTimHoaDon);
        pnl.add(cmbTrangThaiHoaDon);
        pnl.add(cmbSapXepHoaDon);
        return pnl;
    }

    private JPanel taoNenThanhLoc() {
        JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnl.setOpaque(false);
        pnl.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        return pnl;
    }

    private void cauHinhTimKiem(JTextField txt, int chieuRong, Runnable suKien) {
        txt.setPreferredSize(new Dimension(chieuRong, 34));
        txt.setMinimumSize(new Dimension(240, 34));
        txt.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; focusWidth: 0; borderColor: #D1DFDC; focusedBorderColor: #9CD8BC; margin: 4,10,4,10");
        txt.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) {
                suKien.run();
            }
            @Override public void removeUpdate(DocumentEvent e) {
                suKien.run();
            }
            @Override public void changedUpdate(DocumentEvent e) {
                suKien.run();
            }
        });
    }

    private void cauHinhBoLoc(JComboBox<String> cmb, int chieuRong) {
        cmb.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        cmb.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        cmb.setBackground(Color.WHITE);
        cmb.setPreferredSize(new Dimension(chieuRong, 34));
        cmb.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderColor: #D1DFDC; focusedBorderColor: #9CD8BC; padding: 4,10,4,10");
    }

    private DongBangPanel taoDauBang(double[] cot, String[] tenCot) {
        DongBangPanel pnl = new DongBangPanel(cot, ThemeFlatLaf.MAU_NEN_CHI_DOC, 34, true, true);
        for (int i = 0; i < tenCot.length; i++) {
            pnl.themCot(taoNhan(tenCot[i], Font.BOLD, ThemeFlatLaf.MAU_CHU_PHU), i);
        }
        return pnl;
    }

    private JPanel taoDongChoLap(HoSoLapHoaDon hoSo, boolean keDuoi) {
        DongBangPanel pnl = new DongBangPanel(COT_CHO_LAP, Color.WHITE, 58, false, keDuoi);
        pnl.themCot(taoHaiDong(hoSo.maPhieuSC(), hoSo.maPhieuTiepNhan()), 0);
        pnl.themCot(taoHaiDong(hoSo.tenKhachHang(), hoSo.soDienThoai()), 1);
        pnl.themCot(taoHaiDong(hoSo.bienSo(), hoSo.tenXe()), 2);
        pnl.themCot(taoNhan(DinhDangUtil.dinhDangNgayGio(hoSo.thoiDiemHoanTat()),
                Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU), 3);
        JButton btnLapHoaDon = hoSo.daDuyetMienThu()
                ? ThemeFlatLaf.taoNutPhu("Miễn thu 0 đ") : ThemeFlatLaf.taoNutChinh("Lập hóa đơn");
        if (hoSo.daDuyetMienThu()) {
            btnLapHoaDon.addActionListener(e -> xacNhanLapHoaDonMienThu(hoSo, btnLapHoaDon));
        } else {
            btnLapHoaDon.addActionListener(e -> moXemTruocVaLapHoaDon(hoSo, btnLapHoaDon));
        }
        pnl.themCot(taoKhungNut(btnLapHoaDon), 4);
        return pnl;
    }

    private void xacNhanLapHoaDonMienThu(HoSoLapHoaDon hoSo, JButton btnMienThu) {
        if (!SessionNguoiDung.daDangNhap() || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())) {
            JOptionPane.showMessageDialog(this, "Chỉ tài khoản Lễ tân được phép xác nhận miễn thu.",
                    "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int chon = JOptionPane.showConfirmDialog(this,
                "Hồ sơ " + hoSo.maPhieuSC() + " đã được Quản lý duyệt bảo hành miễn thu.\n"
                        + "Xác nhận phát hành hóa đơn 0 đồng và giao dịch MIỄN THU?",
                "Xác nhận miễn thu 0 đồng", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (chon != JOptionPane.YES_OPTION) {
            return;
        }
        btnMienThu.setEnabled(false);
        btnMienThu.setText("Đang xác nhận...");
        Thread luong = new Thread(() -> {
            try {
                String maHoaDon = hoaDonDAO.lapHoaDonMienThu(
                        hoSo.maPhieuSC(), SessionNguoiDung.getMaNhanVien());
                SwingUtilities.invokeLater(() -> {
                    suKienDuLieuThayDoi.run();
                    maHoaDonCanFocus = maHoaDon;
                    tabHoaDon.setSelectedIndex(TAB_DA_LAP);
                    lamMoiHoaDon(1);
                    JOptionPane.showMessageDialog(this,
                            "Đã phát hành hóa đơn miễn thu " + maHoaDon
                                    + ". Hồ sơ đã đủ điều kiện tài chính để bàn giao.",
                            "Miễn thu thành công", JOptionPane.INFORMATION_MESSAGE);
                });
            } catch (SQLException | IllegalArgumentException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không thể xác nhận miễn thu: " + ex.getMessage(),
                            "Lỗi miễn thu", JOptionPane.ERROR_MESSAGE);
                    khoiPhucNut(btnMienThu, "Miễn thu 0 đ");
                });
            }
        }, "garage-lap-hoa-don-mien-thu");
        luong.setDaemon(true);
        luong.start();
    }

    private JPanel taoDongHoaDon(HoaDonDanhSach hoaDon, boolean keDuoi) {
        DongBangPanel pnl = new DongBangPanel(COT_HOA_DON, Color.WHITE, 62, false, keDuoi);
        String dongPhuHoaDon = hoaDon.maHoaDonGoc() == null || hoaDon.maHoaDonGoc().isBlank()
                ? hienThiLoaiHoaDon(hoaDon.loaiHoaDon()) : "Gốc: " + hoaDon.maHoaDonGoc();
        pnl.themCot(taoHaiDong(hoaDon.maHoaDon(), dongPhuHoaDon), 0);
        pnl.themCot(taoNhan(hoaDon.maPhieuSC(), Font.BOLD, ThemeFlatLaf.MAU_CHU_CHINH), 1);
        pnl.themCot(taoHaiDong(hoaDon.tenKhachHang(), hoaDon.soDienThoai()), 2);
        pnl.themCot(taoHaiDong(hoaDon.bienSo(), hoaDon.tenXe()), 3);
        pnl.themCot(taoHaiDong(DinhDangUtil.dinhDangTien(hoaDon.tongTien()),
                DinhDangUtil.dinhDangNgayGio(hoaDon.thoiDiemLap())), 4);

        JPanel pnlTrangThai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlTrangThai.setOpaque(false);
        pnlTrangThai.add(taoNhanTrangThai(hoaDon.trangThai()));
        pnl.themCot(pnlTrangThai, 5);

        JButton btnThaoTac;
        if ("CHO_THANH_TOAN".equals(hoaDon.trangThai())) {
            btnThaoTac = ThemeFlatLaf.taoNutChinh("Thanh toán");
            btnThaoTac.addActionListener(e -> moThanhToan(hoaDon.maHoaDon(), btnThaoTac));
        } else {
            btnThaoTac = ThemeFlatLaf.taoNutPhu("Xem hóa đơn");
            btnThaoTac.addActionListener(e -> moHoaDonDaLap(hoaDon.maHoaDon(), btnThaoTac));
        }
        pnl.themCot(taoKhungNut(btnThaoTac), 6);
        return pnl;
    }

    private JPanel taoHaiDong(String dongChinh, String dongPhu) {
        JPanel pnl = taoCotDoc();
        pnl.add(taoNhan(dongChinh, Font.BOLD, ThemeFlatLaf.MAU_CHU_CHINH));
        JLabel lblDongPhu = taoNhan(dongPhu, Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU);
        lblDongPhu.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        pnl.add(Box.createVerticalStrut(3));
        pnl.add(lblDongPhu);
        return pnl;
    }

    private JPanel taoKhungNut(JButton btn) {
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 9; margin: 6,12,6,12; borderColor: #D1DFDC");
        JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnl.setOpaque(false);
        pnl.add(btn);
        return pnl;
    }

    private NhanBoGocLabel taoNhanTrangThai(String trangThai) {
        if ("CHO_THANH_TOAN".equals(trangThai)) {
            return ThemeFlatLaf.taoNhanTrangThai("Chờ thanh toán", ThemeFlatLaf.MAU_CAM_NEN,
                    ThemeFlatLaf.MAU_CAM_CHU);
        }
        if ("MIEN_THU_0D".equals(trangThai)) {
            return ThemeFlatLaf.taoNhanTrangThai("Miễn thu 0 đ", ThemeFlatLaf.MAU_NEN_CHI_DOC,
                    ThemeFlatLaf.MAU_CHU_PHU);
        }
        return ThemeFlatLaf.taoNhanTrangThai("Đã thanh toán", ThemeFlatLaf.MAU_CHINH_NHE,
                ThemeFlatLaf.MAU_CHINH);
    }

    private String hienThiLoaiHoaDon(String loaiHoaDon) {
        return switch (loaiHoaDon == null ? "" : loaiHoaDon) {
            case "BO_SUNG" -> "Hóa đơn bổ sung";
            case "MIEN_THU" -> "Hóa đơn miễn thu";
            default -> "Hóa đơn chính";
        };
    }

    public void moDanhSach() {
        theTruocKhiXem = THE_DANH_SACH;
        henTimChoLap.stop();
        henTimHoaDon.stop();
        if (!txtTimChoLap.getText().isEmpty()) {
            txtTimChoLap.setText("");
        }
        if (!txtTimHoaDon.getText().isEmpty()) {
            txtTimHoaDon.setText("");
        }
        henTimChoLap.stop();
        henTimHoaDon.stop();
        boCucThe.show(this, THE_DANH_SACH);
        lamMoiTabDangChon();
    }

    /** Mở đúng hàng chờ từ thông báo nghiệm thu/miễn thu, không tự lập hóa đơn. */
    public void moTuThongBao(String maPhieuSC) {
        theTruocKhiXem = THE_DANH_SACH;
        maHoaDonCanFocus = null;
        boCucThe.show(this, THE_DANH_SACH);
        txtTimChoLap.setText(maPhieuSC == null ? "" : maPhieuSC.trim());
        tabHoaDon.setSelectedIndex(TAB_CHO_LAP);
        henTimHoaDon.stop();
        lamMoiChoLap(1);
    }

    private void moDanhSachHoaDonVaFocus() {
        boCucThe.show(this, THE_DANH_SACH);
        tabHoaDon.setSelectedIndex(TAB_DA_LAP);
        if (maHoaDonCanFocus == null || maHoaDonCanFocus.isBlank()) {
            lamMoiHoaDon(phanTrangHoaDon.getTrangHienTai());
            return;
        }
        taiTrangChuaHoaDonCanFocus();
    }

    private void taiTrangChuaHoaDonCanFocus() {
        final String maHoaDon = maHoaDonCanFocus;
        final String tuKhoa = txtTimHoaDon.getText().trim();
        final SapXepHoSo sapXep = laySapXepHoaDon();
        final TrangThaiLocHoaDon trangThai = layTrangThaiLocHoaDon();
        pnlBangHoaDon.hienThongTinGiua("Đang trở lại hóa đơn " + maHoaDon + "…");
        Thread luong = new Thread(() -> {
            try {
                int trang = hoaDonDAO.timTrangChuaHoaDon(maHoaDon, tuKhoa, sapXep, trangThai);
                SwingUtilities.invokeLater(() -> {
                    if (maHoaDon.equals(maHoaDonCanFocus)) {
                        lamMoiHoaDon(trang);
                    }
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (maHoaDon.equals(maHoaDonCanFocus)) {
                        lamMoiHoaDon(phanTrangHoaDon.getTrangHienTai());
                    }
                });
            }
        }, "garage-tim-trang-hoa-don-focus");
        luong.setDaemon(true);
        luong.start();
    }

    private void lamMoiTabDangChon() {
        if (tabHoaDon.getSelectedIndex() == TAB_DA_LAP) {
            lamMoiHoaDon(phanTrangHoaDon.getTrangHienTai());
        } else {
            lamMoiChoLap(phanTrangChoLap.getTrangHienTai());
        }
    }

    private void lenLichChoLap() {
        lanChoLap++;
        trangChoLap = 1;
        henTimChoLap.restart();
    }

    private void lenLichHoaDon() {
        lanHoaDon++;
        trangHoaDon = 1;
        henTimHoaDon.restart();
    }

    private void lamMoiChoLap(int trang) {
        henTimChoLap.stop();
        trangChoLap = trang;
        lanChoLap++;
        if (!dangTaiChoLap) {
            taiTrangChoLap();
        }
    }

    private void taiTrangChoLap() {
        dangTaiChoLap = true;
        int lan = lanChoLap;
        int trang = trangChoLap;
        String tuKhoa = txtTimChoLap.getText().trim();
        SapXepHoSo sapXep = cmbSapXepChoLap.getSelectedIndex() == 1
                ? SapXepHoSo.LAU_NHAT : SapXepHoSo.MOI_NHAT;
        pnlBangChoLap.hienThongTinGiua("Đang tải các phiếu chờ lập hóa đơn…");
        Thread luong = new Thread(() -> {
            try {
                TrangHoSo ketQua = hoaDonDAO.layTrangHoSoChoLap(tuKhoa, trang, sapXep);
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanChoLap) {
                        hienTrangChoLap(ketQua);
                    }
                    ketThucTaiChoLap(lan);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanChoLap) {
                        pnlBangChoLap.hienThongTinGiua("Không tải được các phiếu chờ lập hóa đơn.");
                        pnlBangChoLap.datLoi(ex.getMessage());
                        phanTrangChoLap.capNhatDuLieu(1, 0);
                    }
                    ketThucTaiChoLap(lan);
                });
            }
        }, "garage-hoa-don-cho-lap");
        luong.setDaemon(true);
        luong.start();
    }

    private void ketThucTaiChoLap(int lan) {
        dangTaiChoLap = false;
        if (lan != lanChoLap && !henTimChoLap.isRunning()) {
            taiTrangChoLap();
        }
    }

    private void hienTrangChoLap(TrangHoSo trang) {
        pnlBangChoLap.xoaDuLieu();
        List<HoSoLapHoaDon> danhSach = trang.danhSach();
        for (int i = 0; i < danhSach.size(); i++) {
            pnlBangChoLap.themDong(taoDongChoLap(danhSach.get(i), i < danhSach.size() - 1));
        }
        if (danhSach.isEmpty()) {
            pnlBangChoLap.hienThongTinGiua("Không có phiếu sửa chữa nào đang chờ lập hóa đơn.");
        }
        phanTrangChoLap.capNhatDuLieu(trang.trang(), trang.tongBanGhi());
        pnlBangChoLap.capNhatHienThi();
    }

    private void lamMoiHoaDon(int trang) {
        henTimHoaDon.stop();
        trangHoaDon = trang;
        lanHoaDon++;
        if (!dangTaiHoaDon) {
            taiTrangHoaDon();
        }
    }

    private void taiTrangHoaDon() {
        dangTaiHoaDon = true;
        int lan = lanHoaDon;
        int trang = trangHoaDon;
        String tuKhoa = txtTimHoaDon.getText().trim();
        SapXepHoSo sapXep = laySapXepHoaDon();
        TrangThaiLocHoaDon trangThai = layTrangThaiLocHoaDon();
        pnlBangHoaDon.hienThongTinGiua("Đang tải danh sách hóa đơn đã lập…");
        Thread luong = new Thread(() -> {
            try {
                TrangHoaDon ketQua = hoaDonDAO.layTrangHoaDonDaLap(tuKhoa, trang, sapXep, trangThai);
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanHoaDon) {
                        hienTrangHoaDon(ketQua);
                    }
                    ketThucTaiHoaDon(lan);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanHoaDon) {
                        pnlBangHoaDon.hienThongTinGiua("Không tải được danh sách hóa đơn đã lập.");
                        pnlBangHoaDon.datLoi(ex.getMessage());
                        phanTrangHoaDon.capNhatDuLieu(1, 0);
                    }
                    ketThucTaiHoaDon(lan);
                });
            }
        }, "garage-hoa-don-da-lap");
        luong.setDaemon(true);
        luong.start();
    }

    private void ketThucTaiHoaDon(int lan) {
        dangTaiHoaDon = false;
        if (lan != lanHoaDon && !henTimHoaDon.isRunning()) {
            taiTrangHoaDon();
        }
    }

    private void hienTrangHoaDon(TrangHoaDon trang) {
        pnlBangHoaDon.xoaDuLieu();
        List<HoaDonDanhSach> danhSach = trang.danhSach();
        for (int i = 0; i < danhSach.size(); i++) {
            pnlBangHoaDon.themDong(taoDongHoaDon(danhSach.get(i), i < danhSach.size() - 1));
        }
        if (danhSach.isEmpty()) {
            pnlBangHoaDon.hienThongTinGiua("Không có hóa đơn phù hợp với điều kiện tìm kiếm.");
        }
        phanTrangHoaDon.capNhatDuLieu(trang.trang(), trang.tongBanGhi());
        pnlBangHoaDon.capNhatHienThi();
        focusHoaDonVuaLap(danhSach);
    }

    private void focusHoaDonVuaLap(List<HoaDonDanhSach> danhSach) {
        if (!tabHoaDon.isShowing() || maHoaDonCanFocus == null || maHoaDonCanFocus.isBlank()) {
            return;
        }
        for (int i = 0; i < danhSach.size(); i++) {
            if (maHoaDonCanFocus.equals(danhSach.get(i).maHoaDon())) {
                if (pnlBangHoaDon.chonDong(i)) {
                    maHoaDonCanFocus = null;
                }
                return;
            }
        }
    }

    private SapXepHoSo laySapXepHoaDon() {
        return cmbSapXepHoaDon.getSelectedIndex() == 1
                ? SapXepHoSo.LAU_NHAT : SapXepHoSo.MOI_NHAT;
    }

    private TrangThaiLocHoaDon layTrangThaiLocHoaDon() {
        return switch (cmbTrangThaiHoaDon.getSelectedIndex()) {
            case 1 -> TrangThaiLocHoaDon.CHO_THANH_TOAN;
            case 2 -> TrangThaiLocHoaDon.DA_THANH_TOAN;
            case 3 -> TrangThaiLocHoaDon.MIEN_THU_0D;
            default -> TrangThaiLocHoaDon.TAT_CA;
        };
    }

    private void moXemTruocVaLapHoaDon(HoSoLapHoaDon hoSo, JButton btnLapHoaDon) {
        if (!SessionNguoiDung.daDangNhap() || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())) {
            JOptionPane.showMessageDialog(this, "Chỉ tài khoản Lễ tân được phép lập hóa đơn.",
                    "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        btnLapHoaDon.setEnabled(false);
        btnLapHoaDon.setText("Đang tải...");
        Thread luong = new Thread(() -> {
            try {
                List<DuLieuChiTietHoaDon> chiTiet = hoaDonDAO.layChiPhiThucTe(hoSo.maPhieuSC());
                if (chiTiet.isEmpty()) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this, "Hồ sơ chưa có chi phí hợp lệ để lập hóa đơn.",
                                "Không thể lập hóa đơn", JOptionPane.WARNING_MESSAGE);
                        khoiPhucNut(btnLapHoaDon, "Lập hóa đơn");
                    });
                    return;
                }
                String xemTruoc = taoNoiDungHoaDon(hoSo, chiTiet)
                        + "\n\nHóa đơn sau khi lập không thể thêm, sửa hoặc xóa.\nBạn có chắc chắn muốn lập hóa đơn?";
                SwingUtilities.invokeLater(() -> xacNhanLapHoaDon(hoSo, btnLapHoaDon, xemTruoc, chiTiet));
            } catch (SQLException | IllegalArgumentException | ArithmeticException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không tải được chi phí thực tế: " + ex.getMessage(),
                            "Hóa đơn", JOptionPane.ERROR_MESSAGE);
                    khoiPhucNut(btnLapHoaDon, "Lập hóa đơn");
                });
            }
        }, "garage-xem-truoc-hoa-don");
        luong.setDaemon(true);
        luong.start();
    }

    private void xacNhanLapHoaDon(HoSoLapHoaDon hoSo, JButton btnLapHoaDon, String xemTruoc,
            List<DuLieuChiTietHoaDon> snapshotDaXacNhan) {
        int chon = JOptionPane.showConfirmDialog(this, xemTruoc, "Xác nhận lập hóa đơn bất biến",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (chon != JOptionPane.YES_OPTION) {
            khoiPhucNut(btnLapHoaDon, "Lập hóa đơn");
            return;
        }
        btnLapHoaDon.setText("Đang lập...");
        Thread luong = new Thread(() -> {
            try {
                String maHoaDon = hoaDonDAO.lapHoaDonChinh(hoSo.maPhieuSC(),
                        SessionNguoiDung.getMaNhanVien(), snapshotDaXacNhan);
                SwingUtilities.invokeLater(() -> {
                    suKienDuLieuThayDoi.run();
                    lamMoiChoLap(phanTrangChoLap.getTrangHienTai());
                    txtTimHoaDon.setText("");
                    cmbSapXepHoaDon.setSelectedIndex(0);
                    cmbTrangThaiHoaDon.setSelectedIndex(0);
                    maHoaDonCanFocus = maHoaDon;
                    tabHoaDon.setSelectedIndex(TAB_DA_LAP);
                    lamMoiHoaDon(1);
                    JOptionPane.showMessageDialog(this,
                            "Đã lập hóa đơn " + maHoaDon + ". Hóa đơn đang chờ thanh toán.",
                            "Lập hóa đơn thành công", JOptionPane.INFORMATION_MESSAGE);
                });
            } catch (SQLException | IllegalArgumentException | ArithmeticException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không thể lập hóa đơn: " + ex.getMessage(),
                            "Lỗi lập hóa đơn", JOptionPane.ERROR_MESSAGE);
                    khoiPhucNut(btnLapHoaDon, "Lập hóa đơn");
                });
            }
        }, "garage-lap-hoa-don");
        luong.setDaemon(true);
        luong.start();
    }

    private void moThanhToan(String maHoaDon, JButton btnThanhToan) {
        if (!SessionNguoiDung.daDangNhap() || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())) {
            JOptionPane.showMessageDialog(this, "Chỉ tài khoản Lễ tân được phép thanh toán hóa đơn.",
                    "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        maHoaDonCanFocus = maHoaDon;
        btnThanhToan.setEnabled(false);
        btnThanhToan.setText("Đang tải...");
        Thread luong = new Thread(() -> {
            try {
                HoaDonTomTat hoaDon = hoaDonDAO.timHoaDonTheoMa(maHoaDon);
                SwingUtilities.invokeLater(() -> {
                    if (hoaDon == null) {
                        JOptionPane.showMessageDialog(this, "Không tìm thấy hóa đơn " + maHoaDon + ".",
                                "Thanh toán", JOptionPane.WARNING_MESSAGE);
                        khoiPhucNut(btnThanhToan, "Thanh toán");
                        return;
                    }
                    if (!"CHO_THANH_TOAN".equals(hoaDon.trangThai())) {
                        JOptionPane.showMessageDialog(this, "Hóa đơn không còn ở trạng thái chờ thanh toán.",
                                "Thanh toán", JOptionPane.WARNING_MESSAGE);
                        lamMoiHoaDon(phanTrangHoaDon.getTrangHienTai());
                        khoiPhucNut(btnThanhToan, "Thanh toán");
                        return;
                    }
                    pnlThanhToan.hienThi(hoaDon);
                    boCucThe.show(this, THE_THANH_TOAN);
                    khoiPhucNut(btnThanhToan, "Thanh toán");
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không tải được thông tin thanh toán: " + ex.getMessage(),
                            "Thanh toán", JOptionPane.ERROR_MESSAGE);
                    khoiPhucNut(btnThanhToan, "Thanh toán");
                });
            }
        }, "garage-mo-thanh-toan");
        luong.setDaemon(true);
        luong.start();
    }

    private void moHoaDonDaLap(String maHoaDon, JButton btnXemHoaDon) {
        maHoaDonCanFocus = maHoaDon;
        if (btnXemHoaDon != null) {
            theTruocKhiXem = THE_DANH_SACH;
            btnXemHoaDon.setEnabled(false);
            btnXemHoaDon.setText("Đang tải...");
        }
        Thread luong = new Thread(() -> {
            try {
                HoaDonTomTat hoaDon = hoaDonDAO.timHoaDonTheoMa(maHoaDon);
                var thongTinGarage = hoaDonDAO.layThongTinGarage();
                SwingUtilities.invokeLater(() -> {
                    if (hoaDon == null) {
                        JOptionPane.showMessageDialog(this, "Không tìm thấy hóa đơn " + maHoaDon + ".",
                                "Xem hóa đơn", JOptionPane.WARNING_MESSAGE);
                    } else {
                        pnlXemHoaDon.hienThi(hoaDon, thongTinGarage);
                        boCucThe.show(this, THE_XEM_HOA_DON);
                    }
                    if (btnXemHoaDon != null) {
                        khoiPhucNut(btnXemHoaDon, "Xem hóa đơn");
                    }
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không tải được hóa đơn: " + ex.getMessage(),
                            "Xem hóa đơn", JOptionPane.ERROR_MESSAGE);
                    if (btnXemHoaDon != null) {
                        khoiPhucNut(btnXemHoaDon, "Xem hóa đơn");
                    }
                });
            }
        }, "garage-xem-hoa-don");
        luong.setDaemon(true);
        luong.start();
    }

    private String taoNoiDungHoaDon(HoSoLapHoaDon hoSo, List<DuLieuChiTietHoaDon> chiTiet) {
        String thongTin = "Phiếu sửa chữa: " + hoSo.maPhieuSC()
                + "\nKhách hàng: " + hoSo.tenKhachHang()
                + "\nXe: " + hoSo.bienSo() + " · " + hoSo.tenXe();
        long tongTien = 0;
        long truocThue = 0;
        long tienVAT = 0;
        StringBuilder noiDung = new StringBuilder(thongTin).append("\n\n");
        for (DuLieuChiTietHoaDon dong : chiTiet) {
            long thanhTien = dong.getThanhTien();
            tongTien = Math.addExact(tongTien, thanhTien);
            truocThue = Math.addExact(truocThue, dong.getTienTruocThue());
            tienVAT = Math.addExact(tienVAT, dong.getTienVAT());
            noiDung.append("• ").append(dong.tenHangMuc()).append(" — ")
                    .append(DinhDangUtil.dinhDangSoLuong(dong.soLuong())).append(' ')
                    .append(dong.donViTinh()).append(" × ")
                    .append(DinhDangUtil.dinhDangTien(dong.donGia())).append(" (chưa thuế), VAT ")
                    .append(entity.TinhTienVAT.dinhDangThueSuat(dong.thueSuatVAT())).append("%: ")
                    .append(DinhDangUtil.dinhDangTien(dong.getTienVAT())).append(" = ")
                    .append(DinhDangUtil.dinhDangTien(thanhTien)).append('\n');
        }
        return noiDung.append("\nTRƯỚC THUẾ: ").append(DinhDangUtil.dinhDangTien(truocThue))
                .append("\nTIỀN VAT: ").append(DinhDangUtil.dinhDangTien(tienVAT))
                .append("\nTỔNG TIỀN: ").append(DinhDangUtil.dinhDangTien(tongTien))
                .append("\n\nVAT hóa đơn lấy mức danh mục hiện tại; có thể khác báo giá; kiểm tra trước xác nhận")
                .append("\nNgười lập phải rà soát mức áp dụng VAT; hệ thống không tự xác định điều kiện pháp lý.")
                .toString();
    }

    private void khoiPhucNut(JButton btn, String noiDung) {
        btn.setText(noiDung);
        btn.setEnabled(true);
    }

    private JPanel taoCotDoc() {
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setOpaque(false);
        return pnl;
    }

    private JLabel taoNhan(String noiDung, int kieuChu, Color mauChu) {
        JLabel lbl = new JLabel(noiDung == null || noiDung.isBlank() ? "—" : noiDung);
        lbl.setFont(new Font(ThemeFlatLaf.TEN_FONT, kieuChu, 12));
        lbl.setForeground(mauChu);
        return lbl;
    }
}