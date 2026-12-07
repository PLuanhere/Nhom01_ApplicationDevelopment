package ui.screen.quanly;

import com.formdev.flatlaf.FlatClientProperties;
import dao.BaoCaoDAO;
import dao.BaoCaoDAO.DoanhThuNgay;
import dao.BaoCaoDAO.KpiDoanhThu;
import dao.BaoCaoDAO.TrangBaoCao;
import dao.ThanhToanDAO;
import dao.ThanhToanDAO.DongGiaoDich;
import dao.ThanhToanDAO.TrangGiaoDich;
import entity.BaoCaoLuu;
import entity.HinhThucThanhToan;
import entity.TrangThaiGiaoDich;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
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
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import session.SessionNguoiDung;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.DinhDangUtil;
import utils.ThongKeDoanhThuUtil;

/** Màn 04.8, 06.6, 06.7: thống kê doanh thu, giao dịch và báo cáo snapshot. */
public class BaoCaoThongKePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final transient BaoCaoDAO baoCaoDAO;
    private final transient ThanhToanDAO thanhToanDAO;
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

    private final JLabel lblTongDoanhThu = taoGiaTriKpi();
    private final JLabel lblSoHoaDon = taoGiaTriKpi();
    private final JLabel lblSoXe = taoGiaTriKpi();
    private final BieuDoDoanhThuPanel pnlBieuDo = new BieuDoDoanhThuPanel();
    private final CardLayout boCucKetQua = new CardLayout();
    private final JPanel pnlKetQua = new JPanel(boCucKetQua);
    private final DefaultTableModel modelTrongNgay = taoModel(new String[] {
            "Thời điểm", "Hóa đơn", "Khách hàng / Xe", "Đã thu", "Người thực hiện"
    });
    private final PhanTrangPanel phanTrangTrongNgay = new PhanTrangPanel(12, "giao dịch đã thu");
    private final JLabel lblTrongNgay = new JLabel("Giao dịch đã thu trong ngày");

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
    private final PhanTrangPanel phanTrangGiaoDich = new PhanTrangPanel(12, "giao dịch");

    private final JTextField txtTimBaoCao = ThemeFlatLaf.taoOTimKiem("Tìm mã hoặc tiêu đề báo cáo...", 28);
    private final DefaultTableModel modelBaoCao = taoModel(new String[] {
            "Mã báo cáo", "Tiêu đề", "Khoảng kỳ", "Tổng doanh thu",
            "Hóa đơn / Xe", "Người lập / Thời điểm"
    });
    private final JTable tblBaoCao = new JTable(modelBaoCao);
    private final PhanTrangPanel phanTrangBaoCao = new PhanTrangPanel(12, "báo cáo");
    private final JButton btnMoBaoCao = ThemeFlatLaf.taoNutPhu("Mở báo cáo đã chọn");

    private final Timer henTimGiaoDich;
    private final Timer henTimBaoCao;
    private final Timer henDoiNgay;
    private LocalDate tuNgay;
    private LocalDate denNgay;
    private List<BaoCaoLuu> danhSachBaoCaoHienTai = List.of();
    private int yeuCauTongQuan;
    private int yeuCauGiaoDich;
    private int yeuCauBaoCao;
    private boolean dangDatNgay;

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
        henTimBaoCao = taoHenGio(() -> taiBaoCao(1));
        henDoiNgay = taoHenGio(this::apDungKhoangNgay);
        henDoiNgay.setInitialDelay(500);
        cmbKy.setSelectedIndex(2);
        datKyNhanh(2);
        add(taoDauTrang(), BorderLayout.NORTH);
        add(taoTabs(), BorderLayout.CENTER);
        ganSuKien();
        SwingUtilities.invokeLater(this::taiTatCa);
    }

    /** Làm mới toàn bộ KPI, biểu đồ, giao dịch và danh sách báo cáo đã lưu. */
    public void lamMoi() {
        taiTatCa();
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
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNut.setOpaque(false);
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
        JPanel pnlBoLoc = new JPanel(new BorderLayout());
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
        return pnl;
    }

    private JTabbedPane taoTabs() {
        tabNoiDung.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        tabNoiDung.putClientProperty(FlatClientProperties.STYLE,
                "tabHeight: 40; tabArc: 8; tabType: card; selectedBackground: #E2F3EB;"
                        + " selectedForeground: #116653; contentSeparatorHeight: 0");
        tabNoiDung.addTab("Tổng quan", taoTabTongQuan());
        tabNoiDung.addTab("Giao dịch trong kỳ", taoTabGiaoDich());
        tabNoiDung.addTab("Báo cáo đã lưu", taoTabBaoCao());
        return tabNoiDung;
    }

    private JPanel taoTabTongQuan() {
        JPanel pnl = new JPanel(new BorderLayout(0, 12));
        pnl.setOpaque(false);
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        JPanel pnlKpi = new JPanel(new GridLayout(1, 3, 10, 0));
        pnlKpi.setOpaque(false);
        pnlKpi.add(taoTheKpi("Tổng doanh thu", lblTongDoanhThu, ThemeFlatLaf.MAU_CHINH));
        pnlKpi.add(taoTheKpi("Hóa đơn đã thu", lblSoHoaDon, ThemeFlatLaf.MAU_CAM_CHU));
        pnlKpi.add(taoTheKpi("Xe đã bàn giao", lblSoXe, ThemeFlatLaf.MAU_CHU_CHINH));
        pnl.add(pnlKpi, BorderLayout.NORTH);
        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 9, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlKhung.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        pnlBieuDo.setPreferredSize(new Dimension(0, 360));
        pnlKetQua.setOpaque(false);
        pnlKetQua.add(pnlBieuDo, "BIEU_DO");
        JPanel pnlTrongNgay = new JPanel(new BorderLayout(0, 10));
        pnlTrongNgay.setOpaque(false);
        lblTrongNgay.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        pnlTrongNgay.add(lblTrongNgay, BorderLayout.NORTH);
        JTable tblTrongNgay = new JTable(modelTrongNgay);
        ThemeFlatLaf.chuanHoaBang(tblTrongNgay);
        pnlTrongNgay.add(new JScrollPane(tblTrongNgay), BorderLayout.CENTER);
        phanTrangTrongNgay.datSuKienChuyenTrang(this::taiTongQuan);
        pnlTrongNgay.add(phanTrangTrongNgay, BorderLayout.SOUTH);
        pnlKetQua.add(pnlTrongNgay, "TRONG_NGAY");
        pnlKhung.add(pnlKetQua, BorderLayout.CENTER);
        pnl.add(pnlKhung, BorderLayout.CENTER);
        pnl.add(taoKhungNhanXet("Nhận xét", txtKetLuan), BorderLayout.SOUTH);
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
        pnlKhung.add(pnlLoc, BorderLayout.NORTH);
        ThemeFlatLaf.chuanHoaBang(tblGiaoDich);
        JScrollPane scr = new JScrollPane(tblGiaoDich);
        scr.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN));
        pnlKhung.add(scr, BorderLayout.CENTER);
        phanTrangGiaoDich.datSuKienChuyenTrang(this::taiGiaoDich);
        pnlKhung.add(phanTrangGiaoDich, BorderLayout.SOUTH);
        pnl.add(pnlKhung, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel taoTabBaoCao() {
        JPanel pnl = new JPanel(new BorderLayout());
        pnl.setOpaque(false);
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        JPanel pnlLoc = new JPanel(new BorderLayout(8, 0));
        pnlLoc.setOpaque(false);
        pnlLoc.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        txtTimBaoCao.setPreferredSize(new Dimension(390, 34));
        pnlLoc.add(txtTimBaoCao, BorderLayout.WEST);
        pnlLoc.add(btnMoBaoCao, BorderLayout.EAST);
        pnlKhung.add(pnlLoc, BorderLayout.NORTH);
        ThemeFlatLaf.chuanHoaBang(tblBaoCao);
        pnlKhung.add(new JScrollPane(tblBaoCao), BorderLayout.CENTER);
        phanTrangBaoCao.datSuKienChuyenTrang(this::taiBaoCao);
        pnlKhung.add(phanTrangBaoCao, BorderLayout.SOUTH);
        pnl.add(pnlKhung, BorderLayout.CENTER);
        return pnl;
    }

    private void ganSuKien() {
        cmbKy.addActionListener(e -> {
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
                if (dangDatNgay)
                    return;
                yeuCauTongQuan++;
                yeuCauGiaoDich++;
                btnLuuBaoCao.setEnabled(false);
                lblTongDoanhThu.setText("—");
                lblSoHoaDon.setText("—");
                lblSoXe.setText("—");
                modelTrongNgay.setRowCount(0);
                lblTrongNgay.setText("Chờ khoảng ngày hợp lệ…");
                pnlBieuDo.datDuLieu(List.of(), false);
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
        cmbHinhThuc.addActionListener(e -> taiGiaoDich(1));
        cmbTrangThai.addActionListener(e -> taiGiaoDich(1));
        ganTimKiem(txtTimGiaoDich, henTimGiaoDich);
        ganTimKiem(txtTimBaoCao, henTimBaoCao);
        btnMoBaoCao.addActionListener(e -> moBaoCaoDaChon());
        tabNoiDung.addChangeListener(e -> {
            if (tabNoiDung.getSelectedIndex() == 1) taiGiaoDich(phanTrangGiaoDich.getTrangHienTai());
            if (tabNoiDung.getSelectedIndex() == 2) taiBaoCao(phanTrangBaoCao.getTrangHienTai());
        });
    }

    private void taiTatCa() {
        taiTongQuan();
        taiGiaoDich(1);
        taiBaoCao(1);
    }

    private void taiTongQuan() {
        taiTongQuan(1);
    }

    private void taiTongQuan(int trangTrongNgay) {
        final int yeuCau = ++yeuCauTongQuan;
        final LocalDate tu = tuNgay;
        final LocalDate den = denNgay;
        final boolean theoThang = ThongKeDoanhThuUtil.nenNhomTheoThang(cmbKy.getSelectedIndex(), tu, den);
        final boolean motNgay = tu.equals(den);
        btnLuuBaoCao.setEnabled(false);
        lblTongDoanhThu.setText("—");
        lblSoHoaDon.setText("—");
        lblSoXe.setText("—");
        pnlBieuDo.datDuLieu(List.of(), theoThang);
        modelTrongNgay.setRowCount(0);
        lblTrongNgay.setText("Đang tải giao dịch đã thu…");
        boCucKetQua.show(pnlKetQua, motNgay ? "TRONG_NGAY" : "BIEU_DO");
        lblPhamVi.setText(tu.format(DINH_DANG_NGAY) + " – " + den.format(DINH_DANG_NGAY)
                + (motNgay ? " · Chi tiết giao dịch" : " · Biểu đồ theo " + (theoThang ? "tháng" : "ngày")));
        lblPhamVi.setToolTipText(ThongKeDoanhThuUtil.taoTieuChi(tu, den, theoThang));
        txtKetLuan.setText("Đang tải kết quả thống kê…");
        lblTrangThaiKy.setText("Đang tải…");
        Thread luong = new Thread(() -> {
            try {
                KpiDoanhThu kpi = baoCaoDAO.layKpi(tu, den);
                List<DoanhThuNgay> bieuDo = ThongKeDoanhThuUtil.tongHopTrongKhoang(
                        baoCaoDAO.layDoanhThuTheoNgay(tu, den), tu, den, theoThang);
                TrangGiaoDich giaoDichNgay = motNgay ? thanhToanDAO.layTrangGiaoDich("",
                        HinhThucThanhToan.TIEN_MAT, TrangThaiGiaoDich.THANH_CONG, tu, den, trangTrongNgay) : null;
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau != yeuCauTongQuan) return;
                    lblTongDoanhThu.setText(DinhDangUtil.dinhDangTien(kpi.tongDoanhThu()));
                    lblSoHoaDon.setText(String.valueOf(kpi.soHoaDon()));
                    lblSoXe.setText(String.valueOf(kpi.soXeHoanThanh()));
                    pnlBieuDo.datDuLieu(bieuDo, theoThang);
                    if (giaoDichNgay != null) hienThiTrongNgay(giaoDichNgay);
                    txtKetLuan.setText(ThongKeDoanhThuUtil.taoKetLuan(kpi, bieuDo, theoThang));
                    txtKetLuan.setCaretPosition(0);
                    btnLuuBaoCao.setEnabled(true);
                    lblTrangThaiKy.setText("Đã cập nhật");
                });
            } catch (SQLException | IllegalArgumentException | ArithmeticException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau != yeuCauTongQuan) return;
                    lblTrangThaiKy.setText("Không tải được thống kê.");
                    txtKetLuan.setText("Chưa thể kết luận vì không tải được dữ liệu. Vui lòng thống kê lại.");
                    lblTrongNgay.setText("Không tải được giao dịch trong ngày.");
                    baoLoi("Không tải được thống kê doanh thu: " + ex.getMessage());
                });
            }
        }, "garage-bao-cao-tong-quan");
        luong.setDaemon(true);
        luong.start();
    }

    private void hienThiTrongNgay(TrangGiaoDich trang) {
        modelTrongNgay.setRowCount(0);
        for (DongGiaoDich gd : trang.danhSach()) {
            modelTrongNgay.addRow(new Object[] {
                    DinhDangUtil.dinhDangNgayGio(gd.thoiDiemThanhToan()), gd.maHoaDon(),
                    gd.tenKhachHang() + " · " + gd.bienSo(), DinhDangUtil.dinhDangTien(gd.soTienPhaiThu()),
                    gd.nguoiThucHien()
            });
        }
        lblTrongNgay.setText(trang.tongBanGhi() == 0 ? "Chưa có giao dịch thu tiền thành công trong ngày."
                : "Giao dịch đã thu · " + trang.tongBanGhi() + " giao dịch");
        phanTrangTrongNgay.capNhatDuLieu(trang.trang(), trang.tongBanGhi());
    }

    private void taiGiaoDich(int trang) {
        final int yeuCau = ++yeuCauGiaoDich;
        final String tuKhoa = txtTimGiaoDich.getText().trim();
        final HinhThucThanhToan hinhThuc = layHinhThuc();
        final TrangThaiGiaoDich trangThai = layTrangThai();
        final LocalDate tu = tuNgay;
        final LocalDate den = denNgay;
        Thread luong = new Thread(() -> {
            try {
                TrangGiaoDich ketQua = thanhToanDAO.layTrangGiaoDich(tuKhoa,
                        hinhThuc, trangThai, tu, den, trang);
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau == yeuCauGiaoDich) hienThiGiaoDich(ketQua);
                });
            } catch (SQLException | IllegalArgumentException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau == yeuCauGiaoDich) baoLoi("Không tải được giao dịch: " + ex.getMessage());
                });
            }
        }, "garage-bao-cao-giao-dich");
        luong.setDaemon(true);
        luong.start();
    }

    private void hienThiGiaoDich(TrangGiaoDich trang) {
        modelGiaoDich.setRowCount(0);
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
    }

    private void taiBaoCao(int trang) {
        final String tuKhoa = txtTimBaoCao.getText().trim();
        final int yeuCau = ++yeuCauBaoCao;
        Thread luong = new Thread(() -> {
            try {
                TrangBaoCao ketQua = baoCaoDAO.layTrangBaoCaoDaLuu(tuKhoa, trang);
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau == yeuCauBaoCao) {
                        hienThiBaoCao(ketQua);
                    }
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (yeuCau == yeuCauBaoCao) {
                        baoLoi("Không tải được báo cáo đã lưu: " + ex.getMessage());
                    }
                });
            }
        }, "garage-bao-cao-da-luu");
        luong.setDaemon(true);
        luong.start();
    }

    private void hienThiBaoCao(TrangBaoCao trang) {
        danhSachBaoCaoHienTai = trang.danhSach();
        modelBaoCao.setRowCount(0);
        for (BaoCaoLuu bc : danhSachBaoCaoHienTai) {
            modelBaoCao.addRow(new Object[] {
                    bc.getMaBaoCao(), bc.getTieuDe(), DinhDangUtil.dinhDangNgay(bc.getTuNgay()) + " – "
                            + DinhDangUtil.dinhDangNgay(bc.getDenNgay()),
                    DinhDangUtil.dinhDangTien(bc.getTongDoanhThu()),
                    bc.getSoHoaDon() + " hóa đơn / " + bc.getSoXeHoanThanh() + " xe",
                    bc.getNguoiLap().getHoTen() + " · " + DinhDangUtil.dinhDangNgayGio(bc.getThoiDiemLap())
            });
        }
        phanTrangBaoCao.capNhatDuLieu(trang.trang(), trang.tongBanGhi());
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
        final boolean theoThang = ThongKeDoanhThuUtil.nenNhomTheoThang(cmbKy.getSelectedIndex(), tu, den);
        final int phienThongKe = yeuCauTongQuan;
        String macDinh = "Báo cáo doanh thu " + DinhDangUtil.dinhDangNgay(tuNgay)
                + " - " + DinhDangUtil.dinhDangNgay(denNgay);
        String tieuDe = JOptionPane.showInputDialog(this, "Nhập tiêu đề bản chụp báo cáo:", macDinh);
        if (tieuDe == null)
            return;
        btnLuuBaoCao.setEnabled(false);
        Thread luong = new Thread(() -> {
            try {
                String ma = baoCaoDAO.luuBaoCao(tieuDe, tu, den, maNhanVien, theoThang);
                SwingUtilities.invokeLater(() -> {
                    if (phienThongKe == yeuCauTongQuan) btnLuuBaoCao.setEnabled(true);
                    taiBaoCao(1);
                    JOptionPane.showMessageDialog(this, "Đã lưu bản chụp " + ma + ".",
                            "Lưu báo cáo", JOptionPane.INFORMATION_MESSAGE);
                });
            } catch (SQLException | IllegalArgumentException | ArithmeticException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (phienThongKe == yeuCauTongQuan) btnLuuBaoCao.setEnabled(true);
                    baoLoi("Không thể lưu báo cáo: " + ex.getMessage());
                });
            }
        }, "garage-luu-bao-cao");
        luong.setDaemon(true);
        luong.start();
    }

    private void moBaoCaoDaChon() {
        int dong = tblBaoCao.getSelectedRow();
        if (dong < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một báo cáo trong bảng.",
                    "Mở báo cáo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int dongModel = tblBaoCao.convertRowIndexToModel(dong);
        if (dongModel >= danhSachBaoCaoHienTai.size())
            return;
        BaoCaoLuu bc = danhSachBaoCaoHienTai.get(dongModel);
        JTextArea txa = new JTextArea(taoNoiDungBaoCao(bc), 24, 72);
        txa.setEditable(false);
        txa.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        txa.setCaretPosition(0);
        JScrollPane scr = new JScrollPane(txa);
        scr.getVerticalScrollBar().setUnitIncrement(16);
        JOptionPane.showMessageDialog(this, scr, bc.getMaBaoCao() + " · " + bc.getTieuDe(),
                JOptionPane.INFORMATION_MESSAGE);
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
            return true;
        } catch (DateTimeParseException ex) {
            lblTrangThaiKy.setText("Nhập ngày hợp lệ theo định dạng dd/MM/yyyy.");
        } catch (IllegalArgumentException ex) {
            lblTrangThaiKy.setText(ex.getMessage());
        }
        txtKetLuan.setText("Chưa thể kết luận: khoảng ngày chưa hợp lệ.");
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
                timer.restart();
            }
            @Override public void removeUpdate(DocumentEvent e) {
                timer.restart();
            }
            @Override public void changedUpdate(DocumentEvent e) {
                timer.restart();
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
    private static final class BieuDoDoanhThuPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private List<DoanhThuNgay> duLieu = List.of();
        private boolean theoThang;

        private BieuDoDoanhThuPanel() {
            setOpaque(false);
        }

        private void datDuLieu(List<DoanhThuNgay> duLieuMoi, boolean theoThangMoi) {
            duLieu = duLieuMoi == null ? List.of() : new ArrayList<>(duLieuMoi);
            theoThang = theoThangMoi;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int rong = getWidth();
                int cao = getHeight();
                int trai = 64, phai = 24, tren = 46, duoi = 48;
                g2.setColor(ThemeFlatLaf.MAU_CHU_CHINH);
                g2.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
                g2.drawString("Doanh thu theo " + (theoThang ? "tháng" : "ngày"), 8, 18);
                g2.setFont(ThemeFlatLaf.FONT_CHU_NHO);
                g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                if (duLieu.stream().noneMatch(dong -> dong.tienMat() > 0)) {
                    g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                    g2.drawString("Chưa có giao dịch thành công trong kỳ đã chọn.", 20, 82);
                    return;
                }
                long lonNhat = 1;
                for (DoanhThuNgay dong : duLieu)
                    lonNhat = Math.max(lonNhat, dong.tienMat());
                int rongVe = Math.max(1, rong - trai - phai);
                int caoVe = Math.max(1, cao - tren - duoi);
                g2.setColor(ThemeFlatLaf.MAU_VIEN);
                g2.drawLine(trai, tren, trai, tren + caoVe);
                g2.drawLine(trai, tren + caoVe, trai + rongVe, tren + caoVe);
                double khoang = (double) rongVe / duLieu.size();
                int rongCot = Math.max(1, Math.min(42, (int) (khoang * 0.7)));
                int buocNhan = Math.max(1, (int) Math.ceil(duLieu.size() / (double) Math.max(1, rongVe / 75)));
                for (int i = 0; i < duLieu.size(); i++) {
                    DoanhThuNgay dong = duLieu.get(i);
                    int x = trai + (int) Math.round(i * khoang + Math.max(0, (khoang - rongCot) / 2));
                    int caoTienMat = (int) Math.round((double) dong.tienMat() / lonNhat * caoVe);
                    int yDay = tren + caoVe;
                    g2.setColor(ThemeFlatLaf.MAU_CHINH);
                    g2.fillRoundRect(x, yDay - caoTienMat, rongCot, caoTienMat, 5, 5);
                    if (i % buocNhan == 0) {
                        String nhan = dong.ngay().format(DateTimeFormatter.ofPattern(theoThang ? "MM/uuuu" : "dd/MM"));
                        g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                        g2.drawString(nhan, x - 3, yDay + 18);
                    }
                }
                g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                g2.drawString(DinhDangUtil.dinhDangTien(lonNhat), 4, tren + 4);
                g2.drawString("0 đ", 30, tren + caoVe + 4);
            } finally {
                g2.dispose();
            }
        }
    }
}