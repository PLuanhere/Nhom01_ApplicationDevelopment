package ui.screen.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.BaoCaoDAO;
import dao.BaoCaoDAO.DoanhThuNgay;
import dao.BaoCaoDAO.KpiDoanhThu;
import dao.ThanhToanDAO;
import dao.ThanhToanDAO.DongGiaoDich;
import dao.ThanhToanDAO.TrangGiaoDich;
import entity.BaoCaoLuu;
import entity.HinhThucThanhToan;
import entity.TrangThaiGiaoDich;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import session.SessionNguoiDung;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.quanly.ChiTietGiaoDichDialog;
import ui.dialog.quanly.LuuBaoCaoDialog;
import utils.DinhDangUtil;
import utils.ThongKeDoanhThuUtil;

/** Màn 04.8, 06.6, 06.7: thống kê doanh thu, giao dịch và báo cáo snapshot. */
public class BaoCaoThongKePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final transient BaoCaoDAO baoCaoDAO;
    private final transient ThanhToanDAO thanhToanDAO;
    private final CardLayout boCucManHinh = new CardLayout();
    private final JPanel pnlManHinh = new JPanel(boCucManHinh);
    private final JPanel pnlDoanhThu = new JPanel(new BorderLayout(0, 14));
    private final BaoCaoDaLuuPanel pnlBaoCaoDaLuu;
    private boolean dangXemBaoCaoDaLuu;
    private final JButton btnBaoCaoDaLuu = ThemeFlatLaf.taoNutPhu("Báo cáo đã lưu");
    private final JButton btnLamMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
    private final JTabbedPane tabNoiDung = new JTabbedPane();
    private final JComboBox<String> cmbKy = new JComboBox<>(new String[] {
            "Hôm nay", "7 ngày gần nhất", "Tháng này", "Quý này", "Năm nay", "Tùy chọn"
    });
    private final JTextField txtTuNgay = ThemeFlatLaf.taoOThongTin("dd/MM/yyyy", 10);
    private final JTextField txtDenNgay = ThemeFlatLaf.taoOThongTin("dd/MM/yyyy", 10);
    private final JLabel lblTrangThaiKy = new JLabel(" ");
    private final JPanel pnlNgayTuyChon = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel lblPhamVi = new JLabel(" ");
    private final JTextArea txtKetLuan = new JTextArea();
    private final JButton btnLuuBaoCao = ThemeFlatLaf.taoNutPhu("Lưu báo cáo");
    private final JPanel pnlBoLoc = new JPanel(new BorderLayout());
    private final JPanel pnlNguCanh = new JPanel(new BorderLayout(12, 0));
    private final JLabel lblNguCanh = new JLabel();
    private final JButton btnVeTongQuan = ThemeFlatLaf.taoNutPhu("Về kỳ trước");

    private final JLabel lblTongDoanhThu = taoGiaTriKpi();
    private final JLabel lblSoHoaDon = taoGiaTriKpi();
    private final JLabel lblSoXe = taoGiaTriKpi();
    private final BieuDoDoanhThuPanel pnlBieuDo = new BieuDoDoanhThuPanel();
    private final BieuDoDoanhThuGioPanel pnlBieuDoGio = new BieuDoDoanhThuGioPanel();
    private final CardLayout boCucBieuDo = new CardLayout();
    private final JPanel pnlCacBieuDo = new JPanel(boCucBieuDo);
    private final JScrollPane scrBieuDo = new JScrollPane(pnlBieuDo);
    private final JScrollPane scrBieuDoGio = new JScrollPane(pnlBieuDoGio);
    private JPanel pnlTongQuan;
    private JPanel pnlGiaoDich;
    private JPanel pnlKpi;
    private JPanel pnlNhanXet;

    private final JTextField txtTimGiaoDich = ThemeFlatLaf.taoOTimKiem(
            "Tìm mã giao dịch, hóa đơn, khách hàng hoặc biển số...", 28);
    private final JComboBox<String> cmbHinhThuc = new JComboBox<>(new String[] {
            "Tất cả loại giao dịch", "Thu tiền", "Miễn thu"
    });
    private final JComboBox<String> cmbTrangThai = new JComboBox<>(new String[] {
            "Tất cả trạng thái", "Thành công", "Chờ xác nhận", "Thất bại"
    });
    private final DefaultTableModel modelGiaoDich = taoModel(new String[] {
            "Mã giao dịch", "Hóa đơn", "Khách hàng / Xe", "Loại giao dịch", "Phải thu", "Khách đưa / Thừa",
            "Trạng thái", "Thời điểm / Người thực hiện"
    });
    private final JTable tblGiaoDich = new JTable(modelGiaoDich);
    private final JButton btnChiTietGiaoDich = ThemeFlatLaf.taoNutPhu("Xem chi tiết");
    private final JLabel lblGiaoDich = new JLabel(" ");
    private final PhanTrangPanel phanTrangGiaoDich = new PhanTrangPanel(12, "giao dịch");

    private final Timer henTimGiaoDich;
    private final Timer henDoiNgay;
    private LocalDate tuNgay;
    private LocalDate denNgay;
    private List<DongGiaoDich> danhSachGiaoDichHienTai = List.of();
    private volatile int yeuCauTongQuan;
    private int yeuCauGiaoDich;
    private boolean dangDatNgay;
    private boolean dangDieuHuong;
    private boolean khoangNgayHopLe = true;
    private final Deque<TrangThaiTongQuan> lichSuKy = new ArrayDeque<>();

    private record TrangThaiTongQuan(int ky, LocalDate tu, LocalDate den, String tuKhoa,
            int hinhThuc, int trangThai, int trangGiaoDich, int tab, String nguCanh) { }

    public BaoCaoThongKePanel() {
        this(new BaoCaoDAO(), new ThanhToanDAO());
    }

    public BaoCaoThongKePanel(BaoCaoDAO baoCaoDAO, ThanhToanDAO thanhToanDAO) {
        super(new BorderLayout(0, 14));
        this.baoCaoDAO = java.util.Objects.requireNonNull(baoCaoDAO);
        this.thanhToanDAO = java.util.Objects.requireNonNull(thanhToanDAO);
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(16, 22, 18, 22));
        henTimGiaoDich = taoHenGio(() -> taiGiaoDich(1));
        henDoiNgay = taoHenGio(this::apDungKhoangNgay);
        henDoiNgay.setInitialDelay(500);
        cmbKy.setSelectedIndex(2);
        datKyNhanh(2);
        pnlDoanhThu.setOpaque(false);
        pnlDoanhThu.add(taoDauTrang(), BorderLayout.NORTH);
        pnlDoanhThu.add(taoTabs(), BorderLayout.CENTER);
        pnlBaoCaoDaLuu = new BaoCaoDaLuuPanel(baoCaoDAO, this::veManHinhDoanhThu, this::moDuLieuHienTai);
        pnlManHinh.setOpaque(false);
        pnlManHinh.add(pnlDoanhThu, "DOANH_THU");
        pnlManHinh.add(pnlBaoCaoDaLuu, "BAO_CAO_DA_LUU");
        add(pnlManHinh, BorderLayout.CENTER);
        ganSuKien();
        SwingUtilities.invokeLater(this::taiTatCa);
    }

    /** Làm mới màn đang xem, không làm mất kỳ/bộ lọc của màn còn lại. */
    public void lamMoi() {
        if (dangXemBaoCaoDaLuu) pnlBaoCaoDaLuu.lamMoi();
        else taiTatCa();
    }

    private JPanel taoDauTrang() {
        JPanel pnl = new JPanel(new BorderLayout(12, 10));
        pnl.setOpaque(false);
        JPanel pnlTieuDe = taoCotDoc();
        JLabel lblTieuDe = new JLabel("Doanh thu");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel("Theo dõi kết quả kinh doanh và báo cáo theo kỳ.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTieuDe.add(lblTieuDe);
        pnlTieuDe.add(Box.createVerticalStrut(3));
        pnlTieuDe.add(lblMoTa);
        JPanel pnlDau = new JPanel(new BorderLayout(12, 0));
        pnlDau.setOpaque(false);
        pnlDau.add(pnlTieuDe, BorderLayout.CENTER);
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnLamMoi);
        pnlNut.add(btnBaoCaoDaLuu);
        pnlNut.add(btnLuuBaoCao);
        pnlDau.add(pnlNut, BorderLayout.EAST);
        pnl.add(pnlDau, BorderLayout.NORTH);

        TheBoGocPanel pnlLoc = new TheBoGocPanel(new FlowLayout(FlowLayout.LEFT, 8, 9), 8,
                Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlLoc.setBorder(BorderFactory.createEmptyBorder(1, 6, 1, 6));
        cauHinhCombo(cmbKy, 180);
        cauHinhCombo(cmbHinhThuc, 175);
        cauHinhCombo(cmbTrangThai, 145);
        txtTuNgay.setPreferredSize(new Dimension(118, 34));
        txtDenNgay.setPreferredSize(new Dimension(118, 34));
        pnlLoc.add(new JLabel("Kỳ:"));
        pnlLoc.add(cmbKy);
        pnlNgayTuyChon.setOpaque(false);
        pnlNgayTuyChon.add(new JLabel("Từ ngày:"));
        pnlNgayTuyChon.add(txtTuNgay);
        pnlNgayTuyChon.add(new JLabel("Đến ngày:"));
        pnlNgayTuyChon.add(txtDenNgay);
        pnlNgayTuyChon.setVisible(false);
        lblPhamVi.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblPhamVi.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblPhamVi.setToolTipText("Chỉ tính giao dịch thu tiền thành công; không cộng miễn thu. Các kỳ hiện tại tính đến hôm nay.");
        lblTrangThaiKy.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlBoLoc.setOpaque(false);
        pnlBoLoc.add(pnlLoc, BorderLayout.NORTH);
        pnlBoLoc.add(pnlNgayTuyChon, BorderLayout.CENTER);
        JPanel pnlMoTaKy = new JPanel(new BorderLayout(12, 0));
        pnlMoTaKy.setOpaque(false);
        pnlMoTaKy.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 2));
        pnlMoTaKy.add(lblPhamVi, BorderLayout.CENTER);
        pnlMoTaKy.add(lblTrangThaiKy, BorderLayout.EAST);
        pnlBoLoc.add(pnlMoTaKy, BorderLayout.SOUTH);
        pnl.add(pnlBoLoc, BorderLayout.CENTER);
        pnlNguCanh.setOpaque(false);
        pnlNguCanh.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 2));
        lblNguCanh.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblNguCanh.setForeground(ThemeFlatLaf.MAU_CHINH);
        pnlNguCanh.add(lblNguCanh, BorderLayout.CENTER);
        pnlNguCanh.add(btnVeTongQuan, BorderLayout.EAST);
        pnlNguCanh.setVisible(false);
        pnl.add(pnlNguCanh, BorderLayout.SOUTH);
        return pnl;
    }

    private JTabbedPane taoTabs() {
        tabNoiDung.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        tabNoiDung.putClientProperty(FlatClientProperties.STYLE,
                "tabHeight: 40; tabArc: 8; tabType: card; selectedBackground: #E2F3EB;"
                        + " selectedForeground: #116653; contentSeparatorHeight: 0");
        pnlTongQuan = taoTabTongQuan();
        pnlGiaoDich = taoTabGiaoDich();
        tabNoiDung.addTab("Tổng quan", pnlTongQuan);
        tabNoiDung.addTab("Giao dịch trong kỳ", pnlGiaoDich);
        return tabNoiDung;
    }

    private JPanel taoTabTongQuan() {
        JPanel pnl = new JPanel(new BorderLayout(0, 12));
        pnl.setOpaque(false);
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        pnlKpi = new JPanel(new GridLayout(1, 3, 10, 0));
        pnlKpi.setOpaque(false);
        pnlKpi.add(taoTheKpi("Tổng doanh thu", lblTongDoanhThu, ThemeFlatLaf.MAU_CHINH));
        pnlKpi.add(taoTheKpi("Hóa đơn đã thu", lblSoHoaDon, ThemeFlatLaf.MAU_CAM_CHU));
        pnlKpi.add(taoTheKpi("Xe đã bàn giao", lblSoXe, ThemeFlatLaf.MAU_CHU_CHINH));
        pnl.add(pnlKpi, BorderLayout.NORTH);
        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 9, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlKhung.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        pnlCacBieuDo.setOpaque(false);
        for (JScrollPane scr : new JScrollPane[] {scrBieuDo, scrBieuDoGio}) {
            scr.setBorder(BorderFactory.createEmptyBorder());
            scr.setOpaque(false);
            scr.getViewport().setOpaque(false);
            scr.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
            scr.getHorizontalScrollBar().setUnitIncrement(48);
        }
        pnlCacBieuDo.setPreferredSize(new Dimension(0, 360));
        pnlCacBieuDo.add(scrBieuDo, "NGAY_THANG");
        pnlCacBieuDo.add(scrBieuDoGio, "GIO");
        pnlKhung.add(pnlCacBieuDo, BorderLayout.CENTER);
        pnl.add(pnlKhung, BorderLayout.CENTER);
        pnlNhanXet = taoKhungNhanXet("Nhận xét", txtKetLuan);
        pnl.add(pnlNhanXet, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel taoKhungNhanXet(String ten, JTextArea txt) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 4), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JLabel lbl = new JLabel(ten);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        txt.setEditable(false);
        txt.setLineWrap(true);
        txt.setWrapStyleWord(true);
        txt.setRows(3);
        txt.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txt.setBackground(Color.WHITE);
        txt.setText("Chưa có kết quả thống kê.");
        JScrollPane scr = new JScrollPane(txt);
        scr.setBorder(BorderFactory.createEmptyBorder());
        scr.getVerticalScrollBar().setUnitIncrement(16);
        pnl.add(lbl, BorderLayout.NORTH);
        pnl.add(scr, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel taoTabGiaoDich() {
        JPanel pnl = new JPanel(new BorderLayout());
        pnl.setOpaque(false);
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        JPanel pnlLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        pnlLoc.setOpaque(false);
        txtTimGiaoDich.setPreferredSize(new Dimension(390, 34));
        pnlLoc.add(txtTimGiaoDich);
        pnlLoc.add(cmbHinhThuc);
        pnlLoc.add(cmbTrangThai);
        JPanel pnlDauBang = new JPanel(new BorderLayout());
        pnlDauBang.setOpaque(false);
        pnlDauBang.add(pnlLoc, BorderLayout.NORTH);
        lblGiaoDich.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblGiaoDich.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblGiaoDich.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 12));
        pnlDauBang.add(lblGiaoDich, BorderLayout.SOUTH);
        pnlKhung.add(pnlDauBang, BorderLayout.NORTH);
        ThemeFlatLaf.chuanHoaBang(tblGiaoDich);
        canPhaiCot(tblGiaoDich, 4, 5);
        JScrollPane scr = new JScrollPane(tblGiaoDich);
        scr.getVerticalScrollBar().setUnitIncrement(16);
        scr.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN));
        pnlKhung.add(scr, BorderLayout.CENTER);
        phanTrangGiaoDich.datSuKienChuyenTrang(this::taiGiaoDich);
        phanTrangGiaoDich.datThaoTac(btnChiTietGiaoDich);
        pnlKhung.add(phanTrangGiaoDich, BorderLayout.SOUTH);
        pnl.add(pnlKhung, BorderLayout.CENTER);
        return pnl;
    }

    private void ganSuKien() {
        cmbKy.addActionListener(e -> {
            if (dangDieuHuong) return;
            xoaLichSuKy();
            henDoiNgay.stop();
            boolean tuyChon = cmbKy.getSelectedIndex() == 5;
            pnlNgayTuyChon.setVisible(tuyChon);
            revalidate();
            repaint();
            if (!tuyChon) {
                datKyNhanh(cmbKy.getSelectedIndex());
            }
            apDungKhoangNgay();
        });
        DocumentListener doiNgay = new DocumentListener() {
            private void thayDoi() {
                if (dangDatNgay || dangDieuHuong)
                    return;
                xoaLichSuKy();
                khoangNgayHopLe = false;
                yeuCauTongQuan++;
                yeuCauGiaoDich++;
                btnLuuBaoCao.setEnabled(false);
                lblTongDoanhThu.setText("—");
                lblSoHoaDon.setText("—");
                lblSoXe.setText("—");
                xoaGiaoDichDangHienThi();
                lblGiaoDich.setText("Chờ khoảng ngày hợp lệ…");
                pnlBieuDo.datDuLieu(List.of(), false);
                pnlBieuDoGio.datThongBao("Chờ khoảng ngày hợp lệ để thống kê theo giờ.");
                lblPhamVi.setText("Khoảng ngày đang thay đổi…");
                txtKetLuan.setText("Chờ khoảng ngày hợp lệ để thống kê.");
                lblTrangThaiKy.setText("Đang nhập khoảng ngày…");
                henDoiNgay.restart();
            }
            @Override public void insertUpdate(DocumentEvent e) {
                thayDoi();
            }
            @Override public void removeUpdate(DocumentEvent e) {
                thayDoi();
            }
            @Override public void changedUpdate(DocumentEvent e) {
                thayDoi();
            }
        };
        txtTuNgay.getDocument().addDocumentListener(doiNgay);
        txtDenNgay.getDocument().addDocumentListener(doiNgay);
        txtTuNgay.addActionListener(e -> {
            henDoiNgay.stop(); apDungKhoangNgay();
        });
        txtDenNgay.addActionListener(e -> {
            henDoiNgay.stop(); apDungKhoangNgay();
        });
        btnLuuBaoCao.addActionListener(e -> luuBaoCao());
        btnBaoCaoDaLuu.addActionListener(e -> moKhoBaoCao());
        btnLamMoi.addActionListener(e -> taiTatCa());
        cmbHinhThuc.addActionListener(e -> { if (!dangDieuHuong) taiGiaoDich(1); });
        cmbTrangThai.addActionListener(e -> { if (!dangDieuHuong) taiGiaoDich(1); });
        ganTimKiem(txtTimGiaoDich, henTimGiaoDich);
        ganMoChiTiet(tblGiaoDich, btnChiTietGiaoDich,
                () -> moChiTietGiaoDich(tblGiaoDich, danhSachGiaoDichHienTai));
        pnlBieuDo.datSuKienChonKy(this::thuHepKyTuCot);
        btnVeTongQuan.addActionListener(e -> veKyTruoc());
        tabNoiDung.addChangeListener(e -> {
            capNhatDauTrang();
            if (dangDieuHuong) return;
            if (tabNoiDung.getSelectedComponent() == pnlGiaoDich) taiGiaoDich(phanTrangGiaoDich.getTrangHienTai());
        });
    }

    private void taiTatCa() {
        henDoiNgay.stop();
        if (!docKhoangNgay()) return;
        taiTongQuan();
        taiGiaoDich(1);
    }

    private void taiTongQuan() {
        if (!khoangNgayHopLe) return;
        final int yeuCau = ++yeuCauTongQuan;
        final LocalDate tu = tuNgay;
        final LocalDate den = denNgay;
        final boolean theoThang = hienThiTheoThang();
        final boolean motNgay = tu.equals(den);
        boCucBieuDo.show(pnlCacBieuDo, motNgay ? "GIO" : "NGAY_THANG");
        scrBieuDo.getHorizontalScrollBar().setValue(0);
        scrBieuDoGio.getHorizontalScrollBar().setValue(0);
        pnlBieuDoGio.datThongBao("Đang đọc toàn bộ giao dịch thu tiền thành công trong ngày…");
        pnlBieuDo.datPhamVi(tu, den);
        btnLuuBaoCao.setEnabled(false);
        lblTongDoanhThu.setText("—");
        lblSoHoaDon.setText("—");
        lblSoXe.setText("—");
        pnlBieuDo.datDuLieu(List.of(), theoThang);
        lblPhamVi.setText(tu.format(DINH_DANG_NGAY) + " – " + den.format(DINH_DANG_NGAY)
                + " · Biểu đồ theo " + (motNgay ? "giờ" : theoThang ? "tháng" : "ngày"));
        lblPhamVi.setToolTipText(motNgay
                ? "24 mốc giờ · Chỉ tính thu tiền thành công, không cộng miễn thu. Bộ lọc bảng không thay đổi biểu đồ."
                : ThongKeDoanhThuUtil.taoTieuChi(tu, den, theoThang));
        txtKetLuan.setText("Đang tải kết quả thống kê…");
        lblTrangThaiKy.setText("Đang tải…");
        Thread luong = new Thread(() -> {
            try {
                LocalDateTime batDauDoc = LocalDateTime.now();
                KpiDoanhThu kpi = baoCaoDAO.layKpi(tu, den);
                List<DoanhThuNgay> bieuDo = ThongKeDoanhThuUtil.tongHopTrongKhoang(
                        baoCaoDAO.layDoanhThuTheoNgay(tu, den), tu, den, theoThang);
                long[] theoGio = motNgay ? docDoanhThuTheoGio(tu, kpi, yeuCau) : null;
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau != yeuCauTongQuan) return;
                    lblTongDoanhThu.setText(DinhDangUtil.dinhDangTien(kpi.tongDoanhThu()));
                    lblSoHoaDon.setText(String.valueOf(kpi.soHoaDon()));
                    lblSoXe.setText(String.valueOf(kpi.soXeHoanThanh()));
                    if (motNgay) pnlBieuDoGio.datDuLieu(tu, theoGio, batDauDoc);
                    else pnlBieuDo.datDuLieu(bieuDo, theoThang);
                    txtKetLuan.setText(motNgay ? taoNhanXetTheoGio(kpi, theoGio)
                            : ThongKeDoanhThuUtil.taoKetLuan(kpi, bieuDo, theoThang));
                    txtKetLuan.setCaretPosition(0);
                    btnLuuBaoCao.setEnabled(true);
                    lblTrangThaiKy.setText("Đã cập nhật");
                });
            } catch (CancellationException ex) {
                // Đã đổi kỳ; không tiếp tục đọc các trang của yêu cầu cũ.
            } catch (SQLException | IllegalArgumentException | ArithmeticException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau != yeuCauTongQuan) return;
                    lblTrangThaiKy.setText("Không tải được thống kê.");
                    pnlBieuDoGio.datThongBao("Không tải đủ dữ liệu theo giờ. Nhấn Làm mới để thử lại.");
                    txtKetLuan.setText("Chưa thể kết luận vì không tải được dữ liệu. Vui lòng thống kê lại.");
                    baoLoi("Không tải được thống kê doanh thu: " + ex.getMessage());
                });
            }
        }, "garage-bao-cao-tong-quan");
        luong.setDaemon(true);
        luong.start();
    }

    private boolean hienThiTheoThang() {
        return !tuNgay.equals(denNgay)
                && ThongKeDoanhThuUtil.nenNhomTheoThang(cmbKy.getSelectedIndex(), tuNgay, denNgay);
    }

    /** Đọc tất cả các trang, độc lập với bộ lọc và trang đang xem trong bảng. */
    private long[] docDoanhThuTheoGio(LocalDate ngay, KpiDoanhThu kpi, int yeuCau) throws SQLException {
        long[] doanhThu = new long[24];
        Set<String> maDaDoc = new HashSet<>();
        Set<String> hoaDonDaThu = new HashSet<>();
        int tongBanGhi = -1;
        int tongTrang = 1;
        long tongTien = 0;
        for (int trang = 1; trang <= tongTrang; trang++) {
            if (yeuCau != yeuCauTongQuan) throw new CancellationException();
            TrangGiaoDich ketQua = thanhToanDAO.layTrangGiaoDich("", HinhThucThanhToan.TIEN_MAT,
                    TrangThaiGiaoDich.THANH_CONG, ngay, ngay, trang);
            if (tongBanGhi < 0) {
                tongBanGhi = ketQua.tongBanGhi();
                tongTrang = Math.max(1, (int) ((tongBanGhi + (long) ThanhToanDAO.SO_DONG_MOI_TRANG - 1)
                        / ThanhToanDAO.SO_DONG_MOI_TRANG));
            }
            if (ketQua.tongBanGhi() != tongBanGhi || ketQua.trang() != trang)
                throw new SQLException("Dữ liệu thay đổi trong lúc đọc các trang. Vui lòng làm mới kỳ này.");
            for (DongGiaoDich gd : ketQua.danhSach()) {
                if (!maDaDoc.add(gd.maGiaoDich()) || gd.thoiDiemThanhToan() == null
                        || gd.soTienPhaiThu() < 0
                        || !ngay.equals(gd.thoiDiemThanhToan().toLocalDate())
                        || gd.hinhThuc() != HinhThucThanhToan.TIEN_MAT
                        || gd.trangThai() != TrangThaiGiaoDich.THANH_CONG)
                    throw new SQLException("Không đọc được bộ giao dịch đầy đủ, nhất quán. Vui lòng làm mới kỳ này.");
                int gio = gd.thoiDiemThanhToan().getHour();
                doanhThu[gio] = Math.addExact(doanhThu[gio], gd.soTienPhaiThu());
                tongTien = Math.addExact(tongTien, gd.soTienPhaiThu());
                hoaDonDaThu.add(gd.maHoaDon());
            }
        }
        if (maDaDoc.size() != tongBanGhi || tongTien != kpi.tongDoanhThu()
                || hoaDonDaThu.size() != kpi.soHoaDon())
            throw new SQLException("Tổng dữ liệu theo giờ chưa khớp KPI, có thể dữ liệu vừa thay đổi. Vui lòng làm mới.");
        return doanhThu;
    }

    private String taoNhanXetTheoGio(KpiDoanhThu kpi, long[] doanhThu) {
        String noiDung = "Trong ngày, doanh thu đạt " + DinhDangUtil.dinhDangTien(kpi.tongDoanhThu())
                + " từ " + kpi.soHoaDon() + " hóa đơn đã thu; có " + kpi.soXeHoanThanh() + " xe đã bàn giao.";
        long lonNhat = 0;
        for (long tien : doanhThu) lonNhat = Math.max(lonNhat, tien);
        if (lonNhat == 0) return "Không phát sinh doanh thu trong ngày. Có " + kpi.soXeHoanThanh()
                + " xe đã bàn giao. Xem tab Giao dịch trong kỳ để tra cứu giao dịch.";
        List<String> cacGio = new ArrayList<>();
        for (int gio = 0; gio < doanhThu.length; gio++) {
            if (doanhThu[gio] == lonNhat) cacGio.add(String.format("%02d:00–%02d:59", gio, gio));
        }
        return noiDung + " Khung giờ " + String.join(", ", cacGio) + " có doanh thu cao nhất: "
                + DinhDangUtil.dinhDangTien(lonNhat) + (cacGio.size() > 1 ? " mỗi khung giờ." : ".")
                + " Xem từng giao dịch tại tab Giao dịch trong kỳ.";
    }

    private void taiGiaoDich(int trang) {
        if (dangDieuHuong || !khoangNgayHopLe) return;
        final int yeuCau = ++yeuCauGiaoDich;
        final String tuKhoa = txtTimGiaoDich.getText().trim();
        final HinhThucThanhToan hinhThuc = layHinhThuc();
        final TrangThaiGiaoDich trangThai = layTrangThai();
        final LocalDate tu = tuNgay;
        final LocalDate den = denNgay;
        xoaGiaoDichDangHienThi();
        lblGiaoDich.setText("Đang tải giao dịch…");
        Thread luong = new Thread(() -> {
            try {
                TrangGiaoDich ketQua = thanhToanDAO.layTrangGiaoDich(tuKhoa,
                        hinhThuc, trangThai, tu, den, trang);
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau == yeuCauGiaoDich) hienThiGiaoDich(ketQua);
                });
            } catch (SQLException | IllegalArgumentException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau == yeuCauGiaoDich) {
                        lblGiaoDich.setText("Không tải được giao dịch. Đổi bộ lọc hoặc mở lại tab để thử lại.");
                        baoLoi("Không tải được giao dịch: " + ex.getMessage());
                    }
                });
            }
        }, "garage-bao-cao-giao-dich");
        luong.setDaemon(true);
        luong.start();
    }

    private void hienThiGiaoDich(TrangGiaoDich trang) {
        modelGiaoDich.setRowCount(0);
        danhSachGiaoDichHienTai = List.copyOf(trang.danhSach());
        for (DongGiaoDich gd : trang.danhSach()) {
            modelGiaoDich.addRow(new Object[] {
                    gd.maGiaoDich(), gd.maHoaDon(), gd.tenKhachHang() + " · " + gd.bienSo(),
                    hienThiHinhThuc(gd.hinhThuc()), DinhDangUtil.dinhDangTien(gd.soTienPhaiThu()),
                    DinhDangUtil.dinhDangTien(gd.soTienKhachDua()) + " / "
                            + DinhDangUtil.dinhDangTien(gd.tienThua()),
                    hienThiTrangThai(gd.trangThai()), DinhDangUtil.dinhDangNgayGio(gd.thoiDiemThanhToan())
                            + " · " + gd.nguoiThucHien()
            });
        }
        phanTrangGiaoDich.capNhatDuLieu(trang.trang(), trang.tongBanGhi());
        lblGiaoDich.setText(trang.tongBanGhi() == 0 ? "Không có giao dịch phù hợp với kỳ và bộ lọc đã chọn."
                : trang.tongBanGhi() + " giao dịch phù hợp · Chọn dòng rồi bấm Xem chi tiết (hoặc nhấn Enter / nhấp đúp).");
    }

    private void luuBaoCao() {
        if (!SessionNguoiDung.daDangNhap() || !"QUAN_LY".equals(SessionNguoiDung.getVaiTro())) {
            baoLoi("Chỉ Quản lý được phép lưu báo cáo.");
            return;
        }
        henDoiNgay.stop();
        if (!docKhoangNgay())
            return;
        final LocalDate tu = tuNgay;
        final LocalDate den = denNgay;
        final String maNhanVien = SessionNguoiDung.getMaNhanVien();
        final boolean theoThang = hienThiTheoThang();
        btnLuuBaoCao.setEnabled(false);
        LuuBaoCaoDialog win;
        try {
            win = new LuuBaoCaoDialog(SwingUtilities.getWindowAncestor(this),
                    tu, den, theoThang, baoCaoDAO, maNhanVien);
            win.setVisible(true);
        } finally {
            btnLuuBaoCao.setEnabled(khoangNgayHopLe);
        }
        String ma = win.getMaBaoCaoDaLuu();
        if (ma == null) return;
        int chon = JOptionPane.showOptionDialog(this, "Đã lưu bản chụp " + ma + ".",
                "Lưu báo cáo", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                null, new String[] {"Mở bản vừa lưu", "Đóng"}, "Mở bản vừa lưu");
        if (chon == 0) {
            moKhoBaoCao();
            pnlBaoCaoDaLuu.moBaoCaoTheoMa(ma);
        }
    }

    private void moKhoBaoCao() {
        dangXemBaoCaoDaLuu = true;
        boCucManHinh.show(pnlManHinh, "BAO_CAO_DA_LUU");
        pnlBaoCaoDaLuu.lamMoi();
    }

    private void veManHinhDoanhThu() {
        dangXemBaoCaoDaLuu = false;
        boCucManHinh.show(pnlManHinh, "DOANH_THU");
        revalidate();
        repaint();
    }

    private void thuHepKyTuCot(LocalDate ngayCot) {
        if (!khoangNgayHopLe) return;
        boolean theoThang = hienThiTheoThang();
        LocalDate tu = theoThang ? ngayCot.withDayOfMonth(1) : ngayCot;
        LocalDate den = theoThang ? tu.withDayOfMonth(tu.lengthOfMonth()) : ngayCot;
        if (tu.isBefore(tuNgay)) tu = tuNgay;
        if (den.isAfter(denNgay)) den = denNgay;
        if (tu.isAfter(den)) return;
        ghiNhoTongQuan();
        dieuHuongKy(tu, den, "Đang phân tích theo " + (tu.equals(den) ? "giờ" : "ngày")
                + " · Thu tiền thành công · Xem từng giao dịch ở tab Giao dịch trong kỳ", false);
    }

    private void moDuLieuHienTai(BaoCaoLuu bc) {
        veManHinhDoanhThu();
        ghiNhoTongQuan();
        dieuHuongKy(bc.getTuNgay(), bc.getDenNgay(),
                "Dữ liệu hiện tại của " + bc.getMaBaoCao() + " · Không phải bản chụp lúc lưu", true);
    }

    private void ghiNhoTongQuan() {
        if (!khoangNgayHopLe) return;
        lichSuKy.push(new TrangThaiTongQuan(cmbKy.getSelectedIndex(), tuNgay, denNgay,
                txtTimGiaoDich.getText(), cmbHinhThuc.getSelectedIndex(), cmbTrangThai.getSelectedIndex(),
                phanTrangGiaoDich.getTrangHienTai(), tabNoiDung.getSelectedIndex(), lblNguCanh.getText()));
    }

    private void dieuHuongKy(LocalDate tu, LocalDate den, String nguCanh, boolean moGiaoDich) {
        henDoiNgay.stop();
        henTimGiaoDich.stop();
        dangDieuHuong = true;
        try {
            cmbKy.setSelectedIndex(5);
            thietLapKhoangNgay(tu, den);
            khoangNgayHopLe = true;
            pnlNgayTuyChon.setVisible(true);
            if (moGiaoDich) {
                txtTimGiaoDich.setText("");
                cmbHinhThuc.setSelectedIndex(1);
                cmbTrangThai.setSelectedIndex(1);
            }
            tabNoiDung.setSelectedComponent(moGiaoDich ? pnlGiaoDich : pnlTongQuan);
            lblNguCanh.setText(nguCanh);
            lblNguCanh.setToolTipText(nguCanh);
        } finally {
            dangDieuHuong = false;
            henTimGiaoDich.stop();
        }
        capNhatDauTrang();
        taiTongQuan();
        taiGiaoDich(1);
    }

    private void veKyTruoc() {
        if (lichSuKy.isEmpty()) return;
        TrangThaiTongQuan cu = lichSuKy.pop();
        henDoiNgay.stop();
        henTimGiaoDich.stop();
        dangDieuHuong = true;
        try {
            cmbKy.setSelectedIndex(cu.ky());
            thietLapKhoangNgay(cu.tu(), cu.den());
            khoangNgayHopLe = true;
            pnlNgayTuyChon.setVisible(cu.ky() == 5);
            txtTimGiaoDich.setText(cu.tuKhoa());
            cmbHinhThuc.setSelectedIndex(cu.hinhThuc());
            cmbTrangThai.setSelectedIndex(cu.trangThai());
            tabNoiDung.setSelectedIndex(cu.tab());
            lblNguCanh.setText(cu.nguCanh());
            lblNguCanh.setToolTipText(cu.nguCanh());
        } finally {
            dangDieuHuong = false;
            henTimGiaoDich.stop();
        }
        capNhatDauTrang();
        taiTongQuan();
        taiGiaoDich(cu.trangGiaoDich());
    }

    private void xoaLichSuKy() {
        lichSuKy.clear();
        lblNguCanh.setText("");
        lblNguCanh.setToolTipText(null);
        capNhatDauTrang();
    }

    private void capNhatDauTrang() {
        TrangThaiTongQuan truoc = lichSuKy.peek();
        btnVeTongQuan.setToolTipText(truoc == null ? null : "Trở về " + truoc.tu().format(DINH_DANG_NGAY)
                + " – " + truoc.den().format(DINH_DANG_NGAY) + ", khôi phục bộ lọc và trang giao dịch.");
        pnlNguCanh.setVisible(truoc != null || !lblNguCanh.getText().isEmpty());
        btnVeTongQuan.setVisible(truoc != null);
        revalidate();
        repaint();
    }

    private void xoaGiaoDichDangHienThi() {
        modelGiaoDich.setRowCount(0);
        danhSachGiaoDichHienTai = List.of();
        phanTrangGiaoDich.capNhatDuLieu(1, 0);
    }

    private void moChiTietGiaoDich(JTable tbl, List<DongGiaoDich> danhSach) {
        int dong = tbl.getSelectedRow();
        if (dong < 0) return;
        int dongModel = tbl.convertRowIndexToModel(dong);
        if (dongModel < 0 || dongModel >= danhSach.size()) return;
        new ChiTietGiaoDichDialog(SwingUtilities.getWindowAncestor(this), danhSach.get(dongModel))
                .setVisible(true);
    }

    private void ganMoChiTiet(JTable tbl, JButton btn, Runnable mo) {
        tbl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tbl.setToolTipText("Chọn dòng rồi bấm nút xem chi tiết; nhấp đúp hoặc nhấn Enter để mở nhanh.");
        btn.setEnabled(false);
        btn.addActionListener(e -> mo.run());
        tbl.getSelectionModel().addListSelectionListener(e -> btn.setEnabled(tbl.getSelectedRow() >= 0));
        tbl.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2
                        && tbl.rowAtPoint(e.getPoint()) >= 0) mo.run();
            }
        });
        tbl.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "moChiTietBaoCao");
        tbl.getActionMap().put("moChiTietBaoCao", new AbstractAction() {
            private static final long serialVersionUID = 1L;
            @Override public void actionPerformed(ActionEvent e) {
                if (btn.isEnabled()) mo.run();
            }
        });
    }

    private void canPhaiCot(JTable tbl, int... cacCot) {
        DefaultTableCellRenderer hienThi = new DefaultTableCellRenderer();
        hienThi.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int cot : cacCot) tbl.getColumnModel().getColumn(cot).setCellRenderer(hienThi);
    }

    private String taoNoiDungBaoCao(BaoCaoLuu bc) {
        return bc.getTieuDe() + "\n"
                + "Kỳ báo cáo: " + DinhDangUtil.dinhDangNgay(bc.getTuNgay()) + " - "
                + DinhDangUtil.dinhDangNgay(bc.getDenNgay()) + "\n"
                + "Tổng doanh thu: " + DinhDangUtil.dinhDangTien(bc.getTongDoanhThu()) + "\n"
                + "Số hóa đơn: " + bc.getSoHoaDon() + "\nSố xe đã bàn giao: " + bc.getSoXeHoanThanh()
                + "\nNgười lập: " + bc.getNguoiLap().getHoTen() + " · "
                + DinhDangUtil.dinhDangNgayGio(bc.getThoiDiemLap()) + "\n\n"
                + noiDungSnapshot(bc);
    }

    private String noiDungSnapshot(BaoCaoLuu bc) {
        String duLieu = bc.getDuLieuChiTiet();
        if (duLieu.startsWith(ThongKeDoanhThuUtil.DAU_SNAPSHOT)) {
            return duLieu.substring(ThongKeDoanhThuUtil.DAU_SNAPSHOT.length());
        }
        return "TIÊU CHÍ THỐNG KÊ\nKỳ báo cáo: " + DinhDangUtil.dinhDangNgay(bc.getTuNgay())
                + " – " + DinhDangUtil.dinhDangNgay(bc.getDenNgay())
                + "\nBản chụp cũ chưa lưu tiêu chí nhóm theo ngày/tháng."
                + "\n\nKẾT LUẬN\n"
                + ThongKeDoanhThuUtil.taoKetLuan(new KpiDoanhThu(bc.getTongDoanhThu(),
                        bc.getDoanhThuTienMat(), bc.getSoHoaDon(), bc.getSoXeHoanThanh()), List.of(), false)
                + "\n\nDỮ LIỆU CHI TIẾT ĐÃ LƯU\n" + duLieu.replace("TIEN_MAT", "DOANH_THU");
    }

    private boolean docKhoangNgay() {
        try {
            LocalDate tu = LocalDate.parse(txtTuNgay.getText().trim(), DINH_DANG_NGAY);
            LocalDate den = LocalDate.parse(txtDenNgay.getText().trim(), DINH_DANG_NGAY);
            if (tu.isAfter(den)) {
                throw new IllegalArgumentException("Từ ngày không được sau Đến ngày.");
            }
            thietLapKhoangNgay(tu, den);
            khoangNgayHopLe = true;
            return true;
        } catch (DateTimeParseException ex) {
            lblTrangThaiKy.setText("Nhập ngày hợp lệ theo định dạng dd/MM/yyyy.");
        } catch (IllegalArgumentException ex) {
            lblTrangThaiKy.setText(ex.getMessage());
        }
        txtKetLuan.setText("Chưa thể kết luận: khoảng ngày chưa hợp lệ.");
        khoangNgayHopLe = false;
        btnLuuBaoCao.setEnabled(false);
        yeuCauTongQuan++;
        lblTongDoanhThu.setText("—");
        lblSoHoaDon.setText("—");
        lblSoXe.setText("—");
        pnlBieuDo.datDuLieu(List.of(), false);
        pnlBieuDoGio.datThongBao("Chờ khoảng ngày hợp lệ để thống kê theo giờ.");
        yeuCauGiaoDich++;
        xoaGiaoDichDangHienThi();
        lblGiaoDich.setText("Chờ khoảng ngày hợp lệ…");
        return false;
    }

    private void apDungKhoangNgay() {
        boolean hopLe = docKhoangNgay();
        btnLuuBaoCao.setEnabled(hopLe);
        if (hopLe) {
            taiTongQuan();
            taiGiaoDich(1);
        }
    }

    private void datKyNhanh(int luaChon) {
        LocalDate homNay = LocalDate.now();
        if (luaChon == 1)
            thietLapKhoangNgay(homNay.minusDays(6), homNay);
        else if (luaChon == 2)
            thietLapKhoangNgay(homNay.withDayOfMonth(1), homNay);
        else if (luaChon == 3)
            thietLapKhoangNgay(
                LocalDate.of(homNay.getYear(), ((homNay.getMonthValue() - 1) / 3) * 3 + 1, 1), homNay);
        else if (luaChon == 4)
            thietLapKhoangNgay(homNay.withDayOfYear(1), homNay);
        else
            thietLapKhoangNgay(homNay, homNay);
    }

    private void thietLapKhoangNgay(LocalDate tu, LocalDate den) {
        tuNgay = tu;
        denNgay = den;
        dangDatNgay = true;
        try {
            txtTuNgay.setText(tu.format(DINH_DANG_NGAY));
            txtDenNgay.setText(den.format(DINH_DANG_NGAY));
        } finally {
            dangDatNgay = false;
        }
    }

    private HinhThucThanhToan layHinhThuc() {
        return switch (cmbHinhThuc.getSelectedIndex()) {
            case 1 -> HinhThucThanhToan.TIEN_MAT;
            case 2 -> HinhThucThanhToan.MIEN_THU;
            default -> null;
        };
    }

    private TrangThaiGiaoDich layTrangThai() {
        return switch (cmbTrangThai.getSelectedIndex()) {
            case 1 -> TrangThaiGiaoDich.THANH_CONG;
            case 2 -> TrangThaiGiaoDich.CHO_XAC_NHAN;
            case 3 -> TrangThaiGiaoDich.THAT_BAI;
            default -> null;
        };
    }

    private String hienThiHinhThuc(HinhThucThanhToan hinhThuc) {
        if (hinhThuc == HinhThucThanhToan.TIEN_MAT)
            return "Thu tiền";
        if (hinhThuc == HinhThucThanhToan.MIEN_THU)
            return "Miễn thu";
        return "Không xác định";
    }

    private String hienThiTrangThai(TrangThaiGiaoDich trangThai) {
        return switch (trangThai) {
            case THANH_CONG -> "Thành công";
            case CHO_XAC_NHAN -> "Chờ xác nhận";
            case THAT_BAI -> "Thất bại";
        };
    }

    private TheBoGocPanel taoTheKpi(String ten, JLabel lblGiaTri, Color mau) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 5), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel lblTen = new JLabel(ten);
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTen.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblGiaTri.setForeground(mau);
        pnl.add(lblTen, BorderLayout.NORTH);
        pnl.add(lblGiaTri, BorderLayout.CENTER);
        return pnl;
    }

    private static JLabel taoGiaTriKpi() {
        JLabel lbl = new JLabel("—");
        lbl.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 19));
        return lbl;
    }

    private static DefaultTableModel taoModel(String[] cot) {
        return new DefaultTableModel(cot, 0) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JPanel taoCotDoc() {
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setOpaque(false);
        return pnl;
    }

    private void cauHinhCombo(JComboBox<String> cmb, int rong) {
        cmb.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        cmb.setPreferredSize(new Dimension(rong, 34));
    }

    private void ganTimKiem(JTextField txt, Timer timer) {
        txt.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) {
                if (!dangDieuHuong) timer.restart();
            }
            @Override public void removeUpdate(DocumentEvent e) {
                if (!dangDieuHuong) timer.restart();
            }
            @Override public void changedUpdate(DocumentEvent e) {
                if (!dangDieuHuong) timer.restart();
            }
        });
    }

    private Timer taoHenGio(Runnable hanhDong) {
        Timer timer = new Timer(250, e -> hanhDong.run());
        timer.setRepeats(false);
        return timer;
    }

    private void baoLoi(String noiDung) {
        JOptionPane.showMessageDialog(this, noiDung, "Báo cáo thống kê", JOptionPane.ERROR_MESSAGE);
    }

    /** Biểu đồ doanh thu bằng Core Graphics2D. */
    private static final class BieuDoDoanhThuPanel extends JPanel implements javax.swing.Scrollable {
        private static final long serialVersionUID = 1L;
        private static final Logger LOG = Logger.getLogger(BieuDoDoanhThuPanel.class.getName());
        private static final int LE_TRAI = 64, LE_PHAI = 24, LE_TREN = 46, LE_DUOI = 48;
        private List<DoanhThuNgay> duLieu = List.of();
        private boolean theoThang;
        private Point viTriChuot;
        private int cotDaGhiLog = -1;
        private long lanGhiLogChuot;
        private Consumer<LocalDate> suKienChonKy;
        private LocalDate phamViTu;
        private LocalDate phamViDen;

        private BieuDoDoanhThuPanel() {
            setOpaque(false);
            MouseAdapter suKienChuot = new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() != 1) return;
                    viTriChuot = e.getPoint();
                    int cot = layCotDangHover(layDoanhThuLonNhat());
                    if (cot >= 0 && suKienChonKy != null) {
                        LocalDate ngay = duLieu.get(cot).ngay();
                        xoaHover();
                        suKienChonKy.accept(ngay);
                    }
                }

                @Override public void mouseEntered(MouseEvent e) {
                    LOG.info("[CHART-HOVER] ENTER x=" + e.getX() + ", y=" + e.getY()
                            + ", chart=" + getWidth() + "x" + getHeight() + ", soCot=" + duLieu.size());
                    capNhatHover(e);
                }

                @Override public void mouseMoved(MouseEvent e) {
                    capNhatHover(e);
                }

                @Override public void mouseDragged(MouseEvent e) {
                    mouseMoved(e);
                }

                @Override public void mouseExited(MouseEvent e) {
                    LOG.info("[CHART-HOVER] EXIT: an box");
                    xoaHover();
                }
            };
            addMouseListener(suKienChuot);
            addMouseMotionListener(suKienChuot);
            addComponentListener(new ComponentAdapter() {
                @Override public void componentResized(ComponentEvent e) {
                    xoaHover();
                }
                @Override public void componentMoved(ComponentEvent e) {
                    xoaHover();
                }
            });
            addHierarchyListener(e -> {
                if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) xoaHover();
            });
            LOG.info("[CHART-HOVER] INIT direct-box-v2, class="
                    + BieuDoDoanhThuPanel.class.getResource("BaoCaoThongKePanel$BieuDoDoanhThuPanel.class"));
        }

        private void capNhatHover(MouseEvent e) {
            try {
                viTriChuot = e.getPoint();
                int cot = layCotDangHover(layDoanhThuLonNhat());
                setCursor(Cursor.getPredefinedCursor(cot >= 0 && suKienChonKy != null
                        ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                long hienTai = System.currentTimeMillis();
                // Tối đa hai dòng MOVE mỗi giây, không in liên tục theo từng pixel chuột.
                if (hienTai - lanGhiLogChuot >= 500) {
                    lanGhiLogChuot = hienTai;
                    LOG.info("[CHART-HOVER] MOVE x=" + e.getX() + ", y=" + e.getY()
                            + ", cot=" + cot + ", soCot=" + duLieu.size()
                            + (cot < 0 ? ", ngoai vung cot" : ", bounds=" + taoVungCot(cot, layDoanhThuLonNhat())));
                }
                if (cot < 0) cotDaGhiLog = -1;
                repaint();
            } catch (RuntimeException ex) {
                LOG.log(Level.SEVERE, "[CHART-HOVER] ERROR handler, point=" + e.getPoint(), ex);
                xoaHover();
            }
        }

        private void datDuLieu(List<DoanhThuNgay> duLieuMoi, boolean theoThangMoi) {
            duLieu = duLieuMoi == null ? List.of() : new ArrayList<>(duLieuMoi);
            theoThang = theoThangMoi;
            setPreferredSize(new Dimension(Math.max(640, 88 + duLieu.size() * 48), 360));
            revalidate();
            LOG.info("[CHART-HOVER] DATA soCot=" + duLieu.size() + ", theoThang=" + theoThang);
            xoaHover();
        }

        private void datSuKienChonKy(Consumer<LocalDate> suKien) {
            suKienChonKy = suKien;
        }

        private void datPhamVi(LocalDate tu, LocalDate den) {
            phamViTu = tu;
            phamViDen = den;
        }

        private void xoaHover() {
            viTriChuot = null;
            cotDaGhiLog = -1;
            setCursor(Cursor.getDefaultCursor());
            repaint();
        }

        private int layCotDangHover(long lonNhat) {
            if (viTriChuot == null || duLieu.isEmpty()) return -1;
            int rongVe = Math.max(1, getWidth() - LE_TRAI - LE_PHAI);
            double khoang = (double) rongVe / duLieu.size();
            for (int i = 0; i < duLieu.size(); i++) {
                Rectangle cot = taoVungCot(i, lonNhat);
                // Nới vùng hover cho cột mảnh/thấp nhưng không lấn sang kỳ bên cạnh.
                double trai = Math.max(LE_TRAI + i * khoang, cot.x - 4);
                double phai = Math.min(LE_TRAI + (i + 1) * khoang, cot.x + cot.width + 4);
                int day = cot.y + cot.height;
                if (viTriChuot.x >= trai && viTriChuot.x < phai
                        && viTriChuot.y >= Math.min(cot.y, day - 8) && viTriChuot.y <= day + 3)
                    return i;
            }
            return -1;
        }

        /** Vẽ sau các cột để box hiện ngay, không phụ thuộc thời gian chờ tooltip Swing. */
        private void veBoxHover(Graphics2D g2, int chiSo) {
            DoanhThuNgay dong = duLieu.get(chiSo);
            String ky = (theoThang ? "Tháng " : "Ngày ") + dong.ngay().format(
                    DateTimeFormatter.ofPattern(theoThang ? "MM/uuuu" : "dd/MM/uuuu"));
            String doanhThu = "Doanh thu: " + DinhDangUtil.dinhDangTien(dong.tienMat());
            if (theoThang && phamViTu != null && phamViDen != null) {
                LocalDate dau = dong.ngay().isBefore(phamViTu) ? phamViTu : dong.ngay();
                LocalDate cuoiThang = dong.ngay().withDayOfMonth(dong.ngay().lengthOfMonth());
                LocalDate cuoi = cuoiThang.isAfter(phamViDen) ? phamViDen : cuoiThang;
                ky += " · " + dau.format(DINH_DANG_NGAY) + " – " + cuoi.format(DINH_DANG_NGAY);
            }
            String ghiChu = "Thu tiền thành công trong kỳ đã chọn";
            String huongDan = theoThang ? "Nhấn cột để xem doanh thu từng ngày"
                    : "Nhấn cột để xem doanh thu từng giờ";
            g2.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            FontMetrics chuDam = g2.getFontMetrics();
            g2.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            FontMetrics chuNho = g2.getFontMetrics();
            int rongBox = Math.max(Math.max(chuDam.stringWidth(ky), chuDam.stringWidth(doanhThu)),
                    Math.max(chuNho.stringWidth(ghiChu), chuNho.stringWidth(huongDan))) + 24;
            int caoBox = chuDam.getHeight() * 2 + chuNho.getHeight() * 2 + 32;
            Rectangle vungNhin = getVisibleRect();
            if (vungNhin.width <= 12 || vungNhin.height <= 12) return;
            rongBox = Math.min(rongBox, vungNhin.width - 12);
            caoBox = Math.min(caoBox, vungNhin.height - 12);
            int x = viTriChuot.x + 14;
            int y = viTriChuot.y - caoBox - 12;
            if (x + rongBox > vungNhin.x + vungNhin.width - 6) x = viTriChuot.x - rongBox - 14;
            if (y < vungNhin.y + 6) y = viTriChuot.y + 16;
            x = Math.max(vungNhin.x + 6, Math.min(x, vungNhin.x + vungNhin.width - rongBox - 6));
            y = Math.max(vungNhin.y + 6, Math.min(y, vungNhin.y + vungNhin.height - caoBox - 6));
            g2.setColor(new Color(0, 0, 0, 28));
            g2.fillRoundRect(x + 2, y + 3, rongBox, caoBox, 10, 10);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(x, y, rongBox, caoBox, 10, 10);
            g2.setColor(ThemeFlatLaf.MAU_CHINH_VIEN);
            g2.drawRoundRect(x, y, rongBox, caoBox, 10, 10);
            int dongY = y + 10 + chuDam.getAscent();
            g2.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            g2.setColor(ThemeFlatLaf.MAU_CHU_CHINH);
            g2.drawString(ky, x + 12, dongY);
            dongY += chuDam.getHeight() + 4;
            g2.setColor(ThemeFlatLaf.MAU_CHINH);
            g2.drawString(doanhThu, x + 12, dongY);
            dongY += chuDam.getDescent() + 4 + chuNho.getAscent();
            g2.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
            g2.drawString(ghiChu, x + 12, dongY);
            g2.setColor(ThemeFlatLaf.MAU_CHINH);
            g2.drawString(huongDan, x + 12, dongY + chuNho.getHeight() + 4);
            if (cotDaGhiLog != chiSo) {
                cotDaGhiLog = chiSo;
                LOG.info("[CHART-HOVER] BOX cot=" + chiSo + ", " + ky + ", " + doanhThu
                        + ", box=" + new Rectangle(x, y, rongBox, caoBox)
                        + ", clip=" + g2.getClipBounds());
            }
        }

        private long layDoanhThuLonNhat() {
            long lonNhat = 1;
            for (DoanhThuNgay dong : duLieu)
                lonNhat = Math.max(lonNhat, dong.tienMat());
            return lonNhat;
        }

        /** Dùng chung tọa độ cho việc vẽ và hover, kể cả sau khi đổi kích thước. */
        private Rectangle taoVungCot(int chiSo, long lonNhat) {
            int rongVe = Math.max(1, getWidth() - LE_TRAI - LE_PHAI);
            int caoVe = Math.max(1, getHeight() - LE_TREN - LE_DUOI);
            double khoang = (double) rongVe / duLieu.size();
            int rongCot = Math.max(1, Math.min(42, (int) (khoang * 0.7)));
            int x = LE_TRAI + (int) Math.round(chiSo * khoang + Math.max(0, (khoang - rongCot) / 2));
            long doanhThu = duLieu.get(chiSo).tienMat();
            int caoCot = doanhThu > 0
                    ? Math.max(1, (int) Math.round((double) doanhThu / lonNhat * caoVe)) : 0;
            return new Rectangle(x, LE_TREN + caoVe - caoCot, rongCot, caoCot);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int rong = getWidth();
                int cao = getHeight();
                int trai = LE_TRAI, phai = LE_PHAI, tren = LE_TREN, duoi = LE_DUOI;
                g2.setColor(ThemeFlatLaf.MAU_CHU_CHINH);
                g2.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
                g2.drawString("Doanh thu theo " + (theoThang ? "tháng" : "ngày"), 8, 18);
                g2.setFont(ThemeFlatLaf.FONT_CHU_NHO);
                g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                if (duLieu.isEmpty()) {
                    g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                    g2.drawString("Chưa có dữ liệu biểu đồ. Chọn kỳ hợp lệ để tải thống kê.", 20, 82);
                    return;
                }
                long lonNhat = layDoanhThuLonNhat();
                boolean coDoanhThu = duLieu.stream().anyMatch(dong -> dong.tienMat() > 0);
                g2.drawString((coDoanhThu ? "Di chuột để xem nhanh · " : "Không phát sinh doanh thu · ")
                        + (theoThang ? "Nhấn cột/vạch tháng để xem từng ngày"
                                : "Nhấn cột/vạch ngày để xem từng giờ"), 8, 36);
                int cotDangHover = layCotDangHover(lonNhat);
                int rongVe = Math.max(1, rong - trai - phai);
                int caoVe = Math.max(1, cao - tren - duoi);
                g2.setColor(ThemeFlatLaf.MAU_VIEN);
                g2.drawLine(trai, tren, trai, tren + caoVe);
                g2.drawLine(trai, tren + caoVe, trai + rongVe, tren + caoVe);
                int buocNhan = Math.max(1, (int) Math.ceil(duLieu.size() / (double) Math.max(1, rongVe / 75)));
                for (int i = 0; i < duLieu.size(); i++) {
                    DoanhThuNgay dong = duLieu.get(i);
                    Rectangle vungCot = taoVungCot(i, lonNhat);
                    int yDay = tren + caoVe;
                    g2.setColor(i == cotDangHover ? ThemeFlatLaf.MAU_CHINH.brighter() : ThemeFlatLaf.MAU_CHINH);
                    g2.fillRoundRect(vungCot.x, vungCot.y, vungCot.width, vungCot.height, 5, 5);
                    if (dong.tienMat() == 0) {
                        g2.setColor(i == cotDangHover ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_VIEN);
                        g2.fillRoundRect(vungCot.x, yDay - 3, vungCot.width, 3, 3, 3);
                    }
                    if (i % buocNhan == 0) {
                        String nhan = dong.ngay().format(DateTimeFormatter.ofPattern(theoThang ? "MM/uuuu" : "dd/MM"));
                        g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                        g2.drawString(nhan, vungCot.x - 3, yDay + 18);
                    }
                }
                g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                if (coDoanhThu) g2.drawString(DinhDangUtil.dinhDangTien(lonNhat), 4, tren + 4);
                g2.drawString("0 đ", 30, tren + caoVe + 4);
                if (cotDangHover >= 0) {
                    try {
                        veBoxHover(g2, cotDangHover);
                    } catch (RuntimeException ex) {
                        LOG.log(Level.SEVERE, "[CHART-HOVER] ERROR ve box, cot=" + cotDangHover, ex);
                        xoaHover();
                    }
                }
            } finally {
                g2.dispose();
            }
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(640, 360); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int huong, int chieu) { return 48; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int huong, int chieu) {
            return Math.max(48, huong == SwingConstants.HORIZONTAL ? r.width - 48 : r.height - 48);
        }
        @Override public boolean getScrollableTracksViewportWidth() {
            return getParent() != null && getParent().getWidth() >= getPreferredSize().width;
        }
        @Override public boolean getScrollableTracksViewportHeight() { return true; }
    }
}