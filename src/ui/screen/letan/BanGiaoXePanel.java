package ui.screen.letan;

import com.formdev.flatlaf.FlatClientProperties;
import dao.BanGiaoXeDAO;
import dao.BanGiaoXeDAO.HoSoBanGiao;
import dao.BanGiaoXeDAO.KetQuaBanGiao;
import dao.BanGiaoXeDAO.SapXepBanGiao;
import dao.BanGiaoXeDAO.TrangBanGiao;
import dao.HoaDonDAO;
import dao.DichVuDAO;
import entity.DichVu;
import entity.TinhTienVAT;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import session.SessionNguoiDung;
import ui.component.BangTuyBienPanel;
import ui.component.DongBangPanel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

/** Màn 01.10: xác nhận bàn giao và tra cứu lịch sử bàn giao xe. */
public class BanGiaoXePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String THE_DANH_SACH = "DANH_SACH";
    private static final String THE_XAC_NHAN = "XAC_NHAN";
    private static final String THE_HOA_DON = "HOA_DON";
    private static final String THE_KET_QUA = "KET_QUA";
    private static final int TAB_CHO = 0;
    private static final int TAB_DA_GIAO = 1;
    private static final double[] COT_CHO = {155, 215, 175, 185, 175, 155};
    private static final double[] COT_DA_GIAO = {145, 145, 195, 160, 185, 170, 135};

    private final transient BanGiaoXeDAO banGiaoXeDAO = new BanGiaoXeDAO();
    private final transient HoaDonDAO hoaDonDAO = new HoaDonDAO();
    private final transient Runnable suKienDuLieuThayDoi;
    private final CardLayout boCucThe;
    private final JTabbedPane tabBanGiao = new JTabbedPane();
    private final XemInHoaDonPanel pnlXemHoaDon;

    private final JTextField txtTimCho = ThemeFlatLaf.taoOTimKiem(
            "Tìm phiếu, hóa đơn, khách hàng, SĐT hoặc biển số...", 30);
    private final JComboBox<String> cmbSapXepCho = new JComboBox<>(new String[] {"Mới nhất", "Cũ nhất"});
    private final BangTuyBienPanel pnlBangCho = new BangTuyBienPanel(taoDauBang(COT_CHO,
            new String[] {"PHIẾU SỬA CHỮA", "KHÁCH HÀNG", "XE", "HÓA ĐƠN ĐÃ HOÀN TẤT",
                     "SẴN SÀNG BÀN GIAO", "THAO TÁC"}));
    private final PhanTrangPanel phanTrangCho = new PhanTrangPanel(13, "hồ sơ");
    private final Timer henTimCho;

    private final JTextField txtTimDaGiao = ThemeFlatLaf.taoOTimKiem(
            "Tìm mã bàn giao, phiếu, hóa đơn, khách hàng hoặc biển số...", 30);
    private final JComboBox<String> cmbSapXepDaGiao = new JComboBox<>(new String[] {"Mới nhất", "Cũ nhất"});
    private final BangTuyBienPanel pnlBangDaGiao = new BangTuyBienPanel(taoDauBang(COT_DA_GIAO,
            new String[] {"BÀN GIAO", "PHIẾU / HÓA ĐƠN", "KHÁCH HÀNG", "XE", "NGƯỜI NHẬN",
                    "THỜI ĐIỂM / NGƯỜI GIAO", "THAO TÁC"}));
    private final PhanTrangPanel phanTrangDaGiao = new PhanTrangPanel(13, "phiếu bàn giao");
    private final Timer henTimDaGiao;

    private final JPanel pnlVungForm = new JPanel(new BorderLayout());
    private final JPanel pnlVungKetQua = new JPanel(new BorderLayout());
    private HoSoBanGiao hoSoDangBanGiao;
    private String theTruocKhiXemHoaDon = THE_DANH_SACH;
    private String maBanGiaoCanFocus;
    private int lanCho;
    private int trangCho = 1;
    private boolean dangTaiCho;
    private int lanDaGiao;
    private int trangDaGiao = 1;
    private boolean dangTaiDaGiao;
    private boolean dangLapBoSung;
    private static final String CANH_BAO_VAT_BO_SUNG =
            "VAT hóa đơn lấy mức danh mục hiện tại; có thể khác báo giá; kiểm tra trước xác nhận";

    public BanGiaoXePanel(Runnable suKienDuLieuThayDoi) {
        super(new CardLayout());
        this.suKienDuLieuThayDoi = suKienDuLieuThayDoi == null ? () -> { } : suKienDuLieuThayDoi;
        boCucThe = (CardLayout) getLayout();
        setBackground(Color.WHITE);
        henTimCho = taoHenGio(() -> lamMoiCho(1));
        henTimDaGiao = taoHenGio(() -> lamMoiDaGiao(1));
        cmbSapXepCho.setSelectedIndex(1);
        pnlXemHoaDon = new XemInHoaDonPanel(() -> boCucThe.show(this, theTruocKhiXemHoaDon));
        add(taoNoiDungDanhSach(), THE_DANH_SACH);
        add(pnlVungForm, THE_XAC_NHAN);
        add(pnlXemHoaDon, THE_HOA_DON);
        add(pnlVungKetQua, THE_KET_QUA);
        boCucThe.show(this, THE_DANH_SACH);
    }

    public void moDanhSach() {
        boCucThe.show(this, THE_DANH_SACH);
        lamMoiTabDangChon();
    }

    private JPanel taoNoiDungDanhSach() {
        JPanel pnlTrang = new JPanel(new BorderLayout(0, 14));
        pnlTrang.setBackground(Color.WHITE);
        pnlTrang.setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);
        pnlDau.add(taoTieuDe(), BorderLayout.NORTH);
        pnlDau.add(taoBanner(), BorderLayout.CENTER);
        pnlTrang.add(pnlDau, BorderLayout.NORTH);

        tabBanGiao.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        tabBanGiao.putClientProperty(FlatClientProperties.STYLE,
                "tabHeight: 40; tabArc: 8; tabType: card; selectedBackground: #E2F3EB;"
                        + " selectedForeground: #116653; hoverColor: #F2F5F4; contentSeparatorHeight: 0;"
                        + " showTabSeparators: true; tabSeparatorColor: #D1DFDC");
        tabBanGiao.addTab("Chờ bàn giao", taoTabCho());
        tabBanGiao.addTab("Đã bàn giao", taoTabDaGiao());
        tabBanGiao.addChangeListener(e -> lamMoiTabDangChon());
        pnlTrang.add(tabBanGiao, BorderLayout.CENTER);
        return pnlTrang;
    }

    private JPanel taoTieuDe() {
        JPanel pnl = taoCotDoc();
        JLabel lblTieuDe = new JLabel("Bàn giao xe");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel("Bàn giao xe sau khi toàn bộ hóa đơn đã thanh toán hoặc được miễn thu hợp lệ.");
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
        JLabel lbl = new JLabel("Chỉ hồ sơ nghiệm thu đạt 100%, không còn hóa đơn chờ thanh toán và chưa từng bàn giao mới xuất hiện tại đây.",
                BieuTuongUtil.iconThongTin(15, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU), JLabel.LEFT);
        lbl.setIconTextGap(8);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnl.add(lbl, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel taoTabCho() {
        ganTimKiem(txtTimCho, () -> {
            lanCho++; trangCho = 1; henTimCho.restart();
        });
        cmbSapXepCho.addActionListener(e -> lamMoiCho(1));
        return taoKhungDanhSach(txtTimCho, cmbSapXepCho, pnlBangCho, phanTrangCho, this::lamMoiCho);
    }

    private JPanel taoTabDaGiao() {
        ganTimKiem(txtTimDaGiao, () -> {
            lanDaGiao++; trangDaGiao = 1; henTimDaGiao.restart();
        });
        cmbSapXepDaGiao.addActionListener(e -> lamMoiDaGiao(1));
        return taoKhungDanhSach(txtTimDaGiao, cmbSapXepDaGiao, pnlBangDaGiao,
                phanTrangDaGiao, this::lamMoiDaGiao);
    }

    private JPanel taoKhungDanhSach(JTextField txtTim, JComboBox<String> cmbSapXep,
            BangTuyBienPanel pnlBang, PhanTrangPanel phanTrang,
            PhanTrangPanel.SuKienChuyenTrang suKien) {
        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlKhung.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        JPanel pnlLoc = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        pnlLoc.setOpaque(false);
        txtTim.setPreferredSize(new Dimension(430, 34));
        cauHinhBoLoc(cmbSapXep, 130);
        pnlLoc.add(txtTim);
        pnlLoc.add(cmbSapXep);
        JButton btnLamMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnLamMoi.setPreferredSize(new Dimension(btnLamMoi.getPreferredSize().width, 34));
        btnLamMoi.setToolTipText("Tải lại dữ liệu, giữ nguyên bộ lọc và trang đang xem.");
        btnLamMoi.addActionListener(e -> suKien.khiChuyenTrang(phanTrang.getTrangHienTai()));
        pnlLoc.add(btnLamMoi);
        pnlKhung.add(pnlLoc, BorderLayout.NORTH);
        pnlKhung.add(pnlBang, BorderLayout.CENTER);
        phanTrang.datSuKienChuyenTrang(suKien);
        phanTrang.capNhatDuLieu(1, 0);
        pnlKhung.add(phanTrang, BorderLayout.SOUTH);
        pnlBang.hienThongTinGiua("Chọn tab để tải danh sách bàn giao…");
        return pnlKhung;
    }

    private DongBangPanel taoDauBang(double[] cot, String[] tenCot) {
        DongBangPanel pnl = new DongBangPanel(cot, ThemeFlatLaf.MAU_NEN_CHI_DOC, 34, true, true);
        for (int i = 0; i < tenCot.length; i++) {
            pnl.themCot(taoNhan(tenCot[i], Font.BOLD, ThemeFlatLaf.MAU_CHU_PHU), i);
        }
        return pnl;
    }

    private JPanel taoDongCho(HoSoBanGiao hoSo, boolean keDuoi) {
        DongBangPanel pnl = new DongBangPanel(COT_CHO, Color.WHITE, 62, false, keDuoi);
        pnl.themCot(taoHaiDong(hoSo.maPhieuSC(), hoSo.maPhieuTiepNhan()), 0);
        pnl.themCot(taoHaiDong(hoSo.tenKhachHang(), hoSo.soDienThoai()), 1);
        pnl.themCot(taoHaiDong(hoSo.bienSo(), hoSo.tenXe()), 2);
        pnl.themCot(taoHaiDong(hoSo.tongHoaDon() + " hóa đơn · Đã hoàn tất",
                DinhDangUtil.dinhDangTien(hoSo.tongTien())), 3);
        pnl.themCot(taoHaiDong("Đủ điều kiện giao lúc",
                DinhDangUtil.dinhDangNgayGio(hoSo.thoiDiemSanSangBanGiao())), 4);
        JButton btnBanGiao = ThemeFlatLaf.taoNutChinh("Bàn giao");
        btnBanGiao.addActionListener(e -> moFormBanGiao(hoSo));
        pnl.themCot(taoKhungNut(btnBanGiao), 5);
        return pnl;
    }

    private JPanel taoDongDaGiao(HoSoBanGiao hoSo, boolean keDuoi) {
        DongBangPanel pnl = new DongBangPanel(COT_DA_GIAO, Color.WHITE, 62, false, keDuoi);
        pnl.themCot(taoHaiDong(hoSo.maBanGiao(), "Đã hoàn tất"), 0);
        pnl.themCot(taoHaiDong(hoSo.maPhieuSC(), hoSo.maHoaDon()), 1);
        pnl.themCot(taoHaiDong(hoSo.tenKhachHang(), hoSo.soDienThoai()), 2);
        pnl.themCot(taoHaiDong(hoSo.bienSo(), hoSo.tenXe()), 3);
        pnl.themCot(taoHaiDong(hoSo.nguoiNhan(), hoSo.soDienThoaiNguoiNhan()), 4);
        pnl.themCot(taoHaiDong(DinhDangUtil.dinhDangNgayGio(hoSo.thoiDiemGiao()), hoSo.nguoiGiao()), 5);
        JButton btnHoaDon = ThemeFlatLaf.taoNutPhu("Xem hóa đơn");
        btnHoaDon.addActionListener(e -> moHoaDon(hoSo.maHoaDon(), THE_DANH_SACH, btnHoaDon));
        pnl.themCot(taoKhungNut(btnHoaDon), 6);
        return pnl;
    }

    private void moFormBanGiao(HoSoBanGiao hoSo) {
        if (!SessionNguoiDung.daDangNhap() || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())) {
            JOptionPane.showMessageDialog(this, "Chỉ tài khoản Lễ tân được phép bàn giao xe.",
                    "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        hoSoDangBanGiao = hoSo;
        pnlVungForm.removeAll();
        pnlVungForm.add(taoFormBanGiao(hoSo), BorderLayout.CENTER);
        pnlVungForm.revalidate();
        pnlVungForm.repaint();
        boCucThe.show(this, THE_XAC_NHAN);
    }

    private JPanel taoFormBanGiao(HoSoBanGiao hoSo) {
        JPanel pnlTrang = new JPanel(new BorderLayout(0, 14));
        pnlTrang.setBackground(Color.WHITE);
        pnlTrang.setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));
        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setOpaque(false);
        JPanel pnlTieuDe = taoCotDoc();
        JLabel lblTieuDe = new JLabel("Xác nhận bàn giao xe · " + hoSo.maPhieuSC());
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel("Đối chiếu người nhận, hiện trạng xe và toàn bộ tài sản trước khi giao chìa khóa.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTieuDe.add(lblTieuDe);
        pnlTieuDe.add(Box.createVerticalStrut(3));
        pnlTieuDe.add(lblMoTa);
        JButton btnQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại");
        btnQuayLai.addActionListener(e -> boCucThe.show(this, THE_DANH_SACH));
        pnlDau.add(pnlTieuDe, BorderLayout.WEST);
        pnlDau.add(btnQuayLai, BorderLayout.EAST);
        pnlTrang.add(pnlDau, BorderLayout.NORTH);

        JPanel pnlHaiCot = new JPanel(new GridLayout(1, 2, 12, 0));
        pnlHaiCot.setOpaque(false);
        pnlHaiCot.setMinimumSize(new Dimension(0, 0));
        pnlHaiCot.add(taoTheThongTinHoSo(hoSo));
        pnlHaiCot.add(taoTheNhapBanGiao(hoSo));
        JPanel pnlVungThe = new PanelCuonTheoChieuRong();
        pnlVungThe.setBackground(Color.WHITE);
        pnlVungThe.setMinimumSize(new Dimension(0, 0));
        pnlVungThe.add(pnlHaiCot, BorderLayout.NORTH);
        JScrollPane scrNoiDung = new JScrollPane(pnlVungThe,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrNoiDung.setBorder(BorderFactory.createEmptyBorder());
        scrNoiDung.getViewport().setBackground(Color.WHITE);
        scrNoiDung.getVerticalScrollBar().setUnitIncrement(16);
        pnlTrang.add(scrNoiDung, BorderLayout.CENTER);
        return pnlTrang;
    }

    private JPanel taoTheThongTinHoSo(HoSoBanGiao hoSo) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 14), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel pnlDau = taoCotDoc();
        JLabel lblTieuDe = new JLabel("Thông tin đối chiếu");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblTieuDe.setAlignmentX(LEFT_ALIGNMENT);
        pnlDau.add(lblTieuDe);
        JLabel lblMoTa = new JLabel("Kiểm tra lại hồ sơ, xe và tài sản trước khi xác nhận giao chìa khóa.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblMoTa.setAlignmentX(LEFT_ALIGNMENT);
        pnlDau.add(Box.createVerticalStrut(3));
        pnlDau.add(lblMoTa);
        pnl.add(pnlDau, BorderLayout.NORTH);

        JPanel pnlThongTin = taoCotDoc();
        pnlThongTin.setOpaque(false);
        themKhoiThongTin(pnlThongTin, "Khách hàng",
                hoSo.tenKhachHang() + " · " + hoSo.soDienThoai());
        themKhoiThongTin(pnlThongTin, "Xe", hoSo.bienSo() + " · " + hoSo.tenXe());
        themKhoiThongTin(pnlThongTin, "Hóa đơn hoàn tất", hoSo.tongHoaDon() + " hóa đơn · "
                + DinhDangUtil.dinhDangTien(hoSo.tongTien()));
        themKhoiThongTin(pnlThongTin, "Sẵn sàng bàn giao",
                DinhDangUtil.dinhDangNgayGio(hoSo.thoiDiemSanSangBanGiao()));
        themKhoiThongTin(pnlThongTin, "Tình trạng khi tiếp nhận", giaTriHienThi(hoSo.tinhTrangBanDau()));
        themKhoiThongTin(pnlThongTin, "Tài sản khách gửi", giaTriHienThi(hoSo.taiSanGuiKem()));
        pnl.add(pnlThongTin, BorderLayout.CENTER);

        JButton btnHoaDon = ThemeFlatLaf.taoNutPhu("Xem hóa đơn gần nhất");
        btnHoaDon.addActionListener(e -> moHoaDon(hoSo.maHoaDon(), THE_XAC_NHAN, btnHoaDon));
        JButton btnSuaThem = ThemeFlatLaf.taoNutCanhBao("Khách sửa thêm");
        btnSuaThem.addActionListener(e -> moSuaThemTruocBanGiao(hoSo, btnSuaThem));
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnHoaDon);
        if (hoSo.tongTien() > 0) {
            pnlNut.add(Box.createHorizontalStrut(8));
            pnlNut.add(btnSuaThem);
        }
        pnl.add(pnlNut, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel taoTheNhapBanGiao(HoSoBanGiao hoSo) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 14), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel pnlNoiDung = taoCotDoc();
        JLabel lblTieuDe = new JLabel("Thông tin bàn giao");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblTieuDe.setAlignmentX(LEFT_ALIGNMENT);
        pnlNoiDung.add(lblTieuDe);
        pnlNoiDung.add(Box.createVerticalStrut(16));
        JPanel pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setOpaque(false);
        JTextField txtNguoiNhan = ThemeFlatLaf.taoOThongTin("Họ tên người trực tiếp nhận xe", 28);
        txtNguoiNhan.setText(hoSo.tenKhachHang());
        txtNguoiNhan.setEditable(false);
        txtNguoiNhan.setBackground(ThemeFlatLaf.MAU_NEN_CHI_DOC);
        JCheckBox chkNguoiNhanKhac = new JCheckBox("Người nhận khác khách hàng gửi xe");
        chkNguoiNhanKhac.setOpaque(false);
        chkNguoiNhanKhac.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        chkNguoiNhanKhac.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);

        JTextField txtSoDienThoaiNguoiNhan = ThemeFlatLaf.taoOThongTin("Số điện thoại người nhận", 14);
        txtSoDienThoaiNguoiNhan.setText(hoSo.soDienThoai());
        txtSoDienThoaiNguoiNhan.setEditable(false);
        txtSoDienThoaiNguoiNhan.setBackground(ThemeFlatLaf.MAU_NEN_CHI_DOC);

        JTextArea txaTinhTrang = taoONhapNhieuDong("Ví dụ: Xe vận hành ổn định, ngoại thất nguyên vẹn...", 3);
        JTextArea txaTaiSan = taoONhapNhieuDong("Liệt kê chìa khóa, giấy tờ và tài sản đã trả...", 3);
        JTextArea txaGhiChu = taoONhapNhieuDong("Ghi chú bàn giao thêm nếu có", 2);
        themTruong(pnlForm, "Người nhận *", txtNguoiNhan, 0);
        themTruong(pnlForm, "Số điện thoại người nhận *", txtSoDienThoaiNguoiNhan, 1);
        themThanhPhan(pnlForm, chkNguoiNhanKhac, 2, 10);
        themTruong(pnlForm, "Tình trạng lúc giao *", taoScroll(txaTinhTrang), 3);
        themTruong(pnlForm, "Tài sản đã trả *", taoScroll(txaTaiSan), 4);
        themTruong(pnlForm, "Ghi chú", taoScroll(txaGhiChu), 5);

        chkNguoiNhanKhac.addActionListener(e -> {
            boolean nguoiNhanKhac = chkNguoiNhanKhac.isSelected();
            txtNguoiNhan.setEditable(nguoiNhanKhac);
            txtSoDienThoaiNguoiNhan.setEditable(nguoiNhanKhac);
            Color mauNen = nguoiNhanKhac ? Color.WHITE : ThemeFlatLaf.MAU_NEN_CHI_DOC;
            txtNguoiNhan.setBackground(mauNen);
            txtSoDienThoaiNguoiNhan.setBackground(mauNen);
            txtNguoiNhan.setText(nguoiNhanKhac ? "" : hoSo.tenKhachHang());
            txtSoDienThoaiNguoiNhan.setText(nguoiNhanKhac ? "" : hoSo.soDienThoai());
            pnlForm.revalidate();
            pnlForm.repaint();
            (nguoiNhanKhac ? txtNguoiNhan : txaTinhTrang).requestFocusInWindow();
        });

        JButton btnXacNhan = ThemeFlatLaf.taoNutChinh("Xác nhận bàn giao");
        btnXacNhan.addActionListener(e -> xacNhanBanGiao(hoSo, chkNguoiNhanKhac, txtNguoiNhan,
                txtSoDienThoaiNguoiNhan, txaTinhTrang,
                txaTaiSan, txaGhiChu, btnXacNhan));
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnXacNhan);
        GridBagConstraints gbcNut = new GridBagConstraints();
        gbcNut.gridx = 0;
        gbcNut.gridy = 6;
        gbcNut.weightx = 1;
        gbcNut.fill = GridBagConstraints.HORIZONTAL;
        gbcNut.insets = new Insets(8, 0, 0, 0);
        pnlForm.add(pnlNut, gbcNut);
        pnlForm.setAlignmentX(LEFT_ALIGNMENT);
        pnlNoiDung.add(pnlForm);
        pnl.add(pnlNoiDung, BorderLayout.NORTH);
        SwingUtilities.invokeLater(() -> txaTinhTrang.requestFocusInWindow());
        return pnl;
    }

    private void xacNhanBanGiao(HoSoBanGiao hoSo, JCheckBox chkNguoiNhanKhac,
            JTextField txtNguoiNhan, JTextField txtSoDienThoaiNguoiNhan,
            JTextArea txaTinhTrang, JTextArea txaTaiSan,
            JTextArea txaGhiChu, JButton btnXacNhan) {
        if (hoSoDangBanGiao != hoSo || !SessionNguoiDung.daDangNhap()
                || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())) return;
        boolean nguoiNhanKhac = chkNguoiNhanKhac.isSelected();
        String nguoiNhan = txtNguoiNhan.getText().trim().replaceAll("\\s+", " ");
        String soDienThoaiNguoiNhan = txtSoDienThoaiNguoiNhan.getText().replaceAll("[\\s-]", "");
        String tinhTrang = txaTinhTrang.getText().trim();
        String taiSan = txaTaiSan.getText().trim();
        String ghiChuNhap = txaGhiChu.getText().trim();
        if (nguoiNhan.length() < 2) {
            baoLoiNhap("Vui lòng nhập đầy đủ họ tên người nhận.", txtNguoiNhan);
            return;
        }
        if (!soDienThoaiNguoiNhan.matches("^0\\d{9}$")) {
            baoLoiNhap("Số điện thoại người nhận phải gồm 10 chữ số và bắt đầu bằng 0.",
                    txtSoDienThoaiNguoiNhan);
            return;
        }
        if (tinhTrang.isEmpty()) {
            baoLoiNhap("Vui lòng ghi tình trạng xe lúc giao.", txaTinhTrang);
            return;
        }
        if (taiSan.isEmpty()) {
            baoLoiNhap("Vui lòng xác nhận tài sản đã trả.", txaTaiSan);
            return;
        }
        if (ghiChuNhap.length() > 500) {
            baoLoiNhap("Ghi chú bàn giao không được vượt quá 500 ký tự.", txaGhiChu);
            return;
        }
        String canhBaoNguoiNhan = nguoiNhanKhac
                ? "\n\nLƯU Ý: Người nhận khác khách hàng gửi xe " + hoSo.tenKhachHang()
                        + ". Nhân viên thực hiện chịu trách nhiệm đã đối chiếu thông tin bàn giao."
                : "";
        int chon = JOptionPane.showConfirmDialog(this,
                "Xác nhận đã đối chiếu xe, người nhận và tài sản?\nSau khi bàn giao, hồ sơ "
                        + hoSo.maPhieuSC() + " sẽ được đóng." + canhBaoNguoiNhan,
                "Xác nhận bàn giao xe", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (chon != JOptionPane.YES_OPTION)
            return;
        btnXacNhan.setEnabled(false);
        btnXacNhan.setText("Đang bàn giao...");
        Thread luong = new Thread(() -> {
            try {
                KetQuaBanGiao ketQua = banGiaoXeDAO.xacNhanBanGiao(hoSo.maPhieuSC(),
                        SessionNguoiDung.getMaNhanVien(), nguoiNhan,
                        soDienThoaiNguoiNhan, tinhTrang, taiSan, ghiChuNhap);
                SwingUtilities.invokeLater(() -> {
                    hoSoDangBanGiao = null;
                    suKienDuLieuThayDoi.run();
                    txtTimDaGiao.setText(""); cmbSapXepDaGiao.setSelectedIndex(0);
                    maBanGiaoCanFocus = ketQua.maBanGiao();
                    hienThiKetQuaBanGiao(hoSo, ketQua, nguoiNhan, soDienThoaiNguoiNhan,
                            tinhTrang, taiSan, ghiChuNhap);
                });
            } catch (SQLException | IllegalArgumentException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không thể bàn giao xe: " + ex.getMessage(),
                            "Lỗi bàn giao", JOptionPane.ERROR_MESSAGE);
                    btnXacNhan.setEnabled(true); btnXacNhan.setText("Xác nhận bàn giao");
                });
            }
        }, "garage-xac-nhan-ban-giao");
        luong.setDaemon(true);
        luong.start();
    }

    private void moSuaThemTruocBanGiao(HoSoBanGiao hoSo, JButton btnSuaThem) {
        if (dangLapBoSung || hoSoDangBanGiao != hoSo || !SessionNguoiDung.daDangNhap()
                || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())) {
            return;
        }
        dangLapBoSung = true;
        btnSuaThem.setEnabled(false);
        btnSuaThem.setText("Đang tải dịch vụ...");
        Thread tai = new Thread(() -> {
            try {
                List<DichVu> dichVu = taiDichVuBoSung(new DichVuDAO());
                SwingUtilities.invokeLater(() -> {
                    if (hoSoDangBanGiao != hoSo || !SessionNguoiDung.daDangNhap()
                            || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())) { ketThucBoSung(btnSuaThem); return; }
                    if (dichVu.isEmpty()) {
                        JOptionPane.showMessageDialog(this, "Không có dịch vụ đang áp dụng. Nhờ Quản lý rà soát danh mục trước khi lập bổ sung.",
                                "Chưa có dịch vụ", JOptionPane.WARNING_MESSAGE);
                        ketThucBoSung(btnSuaThem); return;
                    }
                    nhapHoaDonBoSung(hoSo, btnSuaThem, dichVu);
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không tải được dịch vụ: " + ex.getMessage(), "Lỗi danh mục", JOptionPane.ERROR_MESSAGE);
                    ketThucBoSung(btnSuaThem);
                });
            }
        }, "garage-bo-sung-tai-dich-vu");
        tai.setDaemon(true); tai.start();
    }

    private static List<DichVu> taiDichVuBoSung(DichVuDAO dao) throws SQLException {
        List<DichVu> ketQua = new ArrayList<>();
        for (int trang = 1; ; trang++) {
            List<DichVu> dong = dao.layDanhSachPhanTrang("", "TAT_CA", "DANG_AP_DUNG", trang, 10);
            for (DichVu dv : dong) { if (dv.isHoatDong()) ketQua.add(dv); }
            if (dong.size() < 10) return List.copyOf(ketQua);
        }
    }

    private void nhapHoaDonBoSung(HoSoBanGiao hoSo, JButton btnSuaThem, List<DichVu> dichVu) {
        FormBoSung pnl = new FormBoSung(dichVu);
        long soTien;
        while (true) {
            int chon = JOptionPane.showConfirmDialog(this, pnl,
                    "Bổ sung TIỀN CÔNG · " + hoSo.maPhieuSC(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (chon != JOptionPane.OK_OPTION) { ketThucBoSung(btnSuaThem); return; }
            try { soTien = pnl.kiemTra(); break; }
            catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
            }
        }
        DichVu dv = (DichVu) pnl.cmbDichVu.getSelectedItem();
        String maDV = dv.getMaDichVu(); long vat = dv.getThueSuatVAT();
        String moTa = pnl.txaMoTa.getText().trim(), xuLy = pnl.txaXuLy.getText().trim();
        int xacNhan = JOptionPane.showConfirmDialog(this,
                "CHỈ TIỀN CÔNG: " + dv.getTenDichVu() + " (" + maDV + ")\n"
                        + xemTruocBoSung(soTien, vat) + "\n" + CANH_BAO_VAT_BO_SUNG
                        + "\nKhông gồm phụ tùng/vật tư. Vật tư phải qua phát sinh được duyệt → sửa chữa → cấp vật tư."
                        + "\nXác nhận khách đồng ý, công sửa thêm hoàn tất và nghiệm thu đạt?"
                        + "\nHóa đơn bổ sung riêng bất biến: sau khi lập không thêm/sửa/xóa; không sửa hóa đơn gốc.",
                "Phát hành hóa đơn bổ sung", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (xacNhan != JOptionPane.YES_OPTION || hoSoDangBanGiao != hoSo || !SessionNguoiDung.daDangNhap()
                || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())) { ketThucBoSung(btnSuaThem); return; }
        String nguoiLap = SessionNguoiDung.getMaNhanVien();
        long tienTruocThue = soTien;
        btnSuaThem.setText("Đang phát hành...");
        Thread luong = new Thread(() -> {
            try {
                String maHoaDon = hoaDonDAO.lapHoaDonBoSung(hoSo.maPhieuSC(),
                        nguoiLap, moTa, xuLy, tienTruocThue, maDV, vat);
                SwingUtilities.invokeLater(() -> {
                    hoSoDangBanGiao = null;
                    suKienDuLieuThayDoi.run();
                    boCucThe.show(this, THE_DANH_SACH);
                    lamMoiCho(1);
                    JOptionPane.showMessageDialog(this,
                            "Đã phát hành " + maHoaDon + ". Vui lòng thanh toán hóa đơn bổ sung trước khi bàn giao.",
                            "Hóa đơn bổ sung", JOptionPane.INFORMATION_MESSAGE);
                    ketThucBoSung(btnSuaThem);
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không thể lập hóa đơn bổ sung: " + ex.getMessage(),
                            "Lỗi sửa thêm", JOptionPane.ERROR_MESSAGE);
                    ketThucBoSung(btnSuaThem);
                });
            }
        }, "garage-hoa-don-bo-sung");
        luong.setDaemon(true);
        luong.start();
    }

    private void ketThucBoSung(JButton btn) {
        dangLapBoSung = false; btn.setEnabled(true); btn.setText("Khách sửa thêm");
    }

    private static long docTienCong(String raw) {
        String chu = raw == null ? "" : raw.trim();
        // Chỉ nhận số nguyên hoặc nhóm nghìn đúng; không hiểu nhầm 1,5 thành 15 đồng.
        if (!chu.matches("[0-9]+|[0-9]{1,3}([.][0-9]{3})+|[0-9]{1,3}(,[0-9]{3})+"))
            throw new IllegalArgumentException("Tiền công chưa VAT phải là số nguyên dương (có thể phân nhóm nghìn).");
        try {
            long tien = DinhDangUtil.docTien(chu);
            if (tien <= 0) throw new NumberFormatException();
            return tien;
        } catch (NumberFormatException ex) { throw new IllegalArgumentException("Tiền công phải lớn hơn 0 và trong giới hạn số tiền."); }
    }

    private static String xemTruocBoSung(long tien, long vat) {
        return "Trước thuế: " + DinhDangUtil.dinhDangTien(TinhTienVAT.tienTruocThue(1, tien))
                + " · VAT " + entity.TinhTienVAT.dinhDangThueSuat(vat) + "%: " + DinhDangUtil.dinhDangTien(TinhTienVAT.tienVAT(1, tien, vat))
                + " · Tổng gồm VAT: " + DinhDangUtil.dinhDangTien(TinhTienVAT.tongTien(1, tien, vat));
    }

    /** Form tiền công duy nhất; không có đầu vào VAT hoặc dòng vật tư nhập tay. */
    private static final class FormBoSung extends JPanel {
        private static final long serialVersionUID = 1L;
        private final JComboBox<DichVu> cmbDichVu = new JComboBox<>();
        private final JTextField txtTienCong = ThemeFlatLaf.taoOThongTin("Tiền công thỏa thuận chưa VAT", 20);
        private final JTextArea txaMoTa = new JTextArea(2, 40), txaXuLy = new JTextArea(2, 40);
        private final JLabel lblVAT = new JLabel(), lblTong = new JLabel();

        FormBoSung(List<DichVu> dichVu) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            add(new JLabel("Chỉ bổ sung tiền công dịch vụ đã hoàn tất / nghiệm thu. Không nhập gộp tiền vật tư."));
            add(new JLabel("Dịch vụ đang áp dụng *")); add(cmbDichVu);
            cmbDichVu.setRenderer(new javax.swing.DefaultListCellRenderer() {
                private static final long serialVersionUID = 1L;
                @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                        int index, boolean selected, boolean focus) {
                    return super.getListCellRendererComponent(list, value instanceof DichVu dv
                            ? dv.getMaDichVu() + " · " + dv.getTenDichVu() : "Chọn dịch vụ", index, selected, focus);
                }
            });
            add(new JLabel("Tiền công thỏa thuận chưa VAT (đ) *")); add(txtTienCong); add(lblVAT); add(lblTong);
            for (JTextArea txa : new JTextArea[] {txaMoTa, txaXuLy}) { txa.setLineWrap(true); txa.setWrapStyleWord(true); }
            add(new JLabel("Mô tả yêu cầu * (tối đa 1000 ký tự)")); add(cuon(txaMoTa));
            add(new JLabel("Kết quả công việc / nghiệm thu * (tối đa 1000 ký tự)")); add(cuon(txaXuLy));
            JTextArea txaCanhBao = new JTextArea(CANH_BAO_VAT_BO_SUNG
                    + "\nVật tư: dùng luồng phát sinh được duyệt → sửa chữa → cấp vật tư; không tính tại đây.", 3, 40);
            txaCanhBao.setEditable(false); txaCanhBao.setOpaque(false); txaCanhBao.setLineWrap(true); txaCanhBao.setWrapStyleWord(true); add(txaCanhBao);
            txtTienCong.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { capNhat(); }
                public void removeUpdate(DocumentEvent e) { capNhat(); }
                public void changedUpdate(DocumentEvent e) { capNhat(); }
            });
            cmbDichVu.addActionListener(e -> {
                DichVu dv = (DichVu) cmbDichVu.getSelectedItem();
                txtTienCong.setText(dv == null ? "" : Long.toString(dv.getDonGia())); capNhat();
            });
            for (DichVu dv : dichVu) { if (dv.isHoatDong()) cmbDichVu.addItem(dv); }
            cmbDichVu.setSelectedIndex(-1); capNhat();
        }

        private static JScrollPane cuon(JTextArea txa) {
            JScrollPane scr = new JScrollPane(txa); scr.getVerticalScrollBar().setUnitIncrement(16); return scr;
        }

        private void capNhat() {
            DichVu dv = (DichVu) cmbDichVu.getSelectedItem();
            lblVAT.setText(dv == null ? "VAT: chọn dịch vụ (chỉ đọc)" : "VAT danh mục (chỉ đọc): " + entity.TinhTienVAT.dinhDangThueSuat(dv.getThueSuatVAT()) + "%");
            try { lblTong.setText(dv == null ? "Chưa có tổng tiền" : xemTruocBoSung(docTienCong(txtTienCong.getText()), dv.getThueSuatVAT())); }
            catch (IllegalArgumentException | ArithmeticException ex) { lblTong.setText("Kiểm tra tiền công và giới hạn tổng sau VAT."); }
        }

        private long kiemTra() {
            DichVu dv = (DichVu) cmbDichVu.getSelectedItem();
            if (dv == null || !dv.isHoatDong()) { cmbDichVu.requestFocusInWindow(); throw new IllegalArgumentException("Chọn một dịch vụ đang áp dụng."); }
            for (JTextArea txa : new JTextArea[] {txaMoTa, txaXuLy}) {
                if (txa.getText().isBlank() || txa.getText().trim().length() > 1000) {
                    txa.requestFocusInWindow(); throw new IllegalArgumentException("Nhập mô tả và kết quả nghiệm thu, mỗi nội dung từ 1 đến 1000 ký tự.");
                }
            }
            try {
                long tien = docTienCong(txtTienCong.getText());
                TinhTienVAT.tongTien(1, tien, dv.getThueSuatVAT()); return tien;
            } catch (ArithmeticException ex) {
                txtTienCong.requestFocusInWindow(); throw new IllegalArgumentException("Tổng sau VAT vượt giới hạn số tiền.");
            } catch (IllegalArgumentException ex) { txtTienCong.requestFocusInWindow(); throw ex; }
        }
    }

    private void hienThiKetQuaBanGiao(HoSoBanGiao hoSo, KetQuaBanGiao ketQua,
            String nguoiNhan, String soDienThoai, String tinhTrang, String taiSan, String ghiChu) {
        pnlVungKetQua.removeAll();
        JPanel pnlTrang = new JPanel(new BorderLayout(0, 16));
        pnlTrang.setBackground(Color.WHITE);
        pnlTrang.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        JPanel pnlTieuDe = taoCotDoc();
        JLabel lblTieuDe = new JLabel("Bàn giao xe thành công");
        lblTieuDe.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 24));
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHINH);
        JLabel lblMoTa = new JLabel("Hồ sơ đã đóng và chứng từ bàn giao đã được lưu trong hệ thống.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTieuDe.add(lblTieuDe);
        pnlTieuDe.add(Box.createVerticalStrut(4));
        pnlTieuDe.add(lblMoTa);
        pnlTrang.add(pnlTieuDe, BorderLayout.NORTH);

        TheBoGocPanel pnlThongTin = new TheBoGocPanel(new GridLayout(0, 2, 12, 12), 10,
                ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH_VIEN);
        pnlThongTin.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        pnlThongTin.add(taoTheKetQua("Mã bàn giao", ketQua.maBanGiao()));
        pnlThongTin.add(taoTheKetQua("Phiếu sửa chữa", ketQua.maPhieuSC()));
        pnlThongTin.add(taoTheKetQua("Khách hàng / Xe", hoSo.tenKhachHang() + " · " + hoSo.bienSo()));
        pnlThongTin.add(taoTheKetQua("Người nhận", nguoiNhan + " · " + soDienThoai));
        pnlThongTin.add(taoTheKetQua("Thời điểm giao", DinhDangUtil.dinhDangNgayGio(ketQua.thoiDiemGiao())));
        pnlThongTin.add(taoTheKetQua("Hóa đơn gần nhất", ketQua.maHoaDon()));
        pnlThongTin.add(taoTheKetQua("Tình trạng lúc giao", tinhTrang));
        pnlThongTin.add(taoTheKetQua("Tài sản đã trả", taiSan));
        if (ghiChu != null && !ghiChu.isBlank()) {
            pnlThongTin.add(taoTheKetQua("Ghi chú", ghiChu));
        }
        pnlTrang.add(pnlThongTin, BorderLayout.CENTER);

        JButton btnHoaDon = ThemeFlatLaf.taoNutPhu("Xem hóa đơn");
        btnHoaDon.addActionListener(e -> moHoaDon(ketQua.maHoaDon(), THE_KET_QUA, btnHoaDon));
        JButton btnDanhSach = ThemeFlatLaf.taoNutChinh("Về danh sách bàn giao");
        btnDanhSach.addActionListener(e -> {
            boCucThe.show(this, THE_DANH_SACH);
            tabBanGiao.setSelectedIndex(TAB_DA_GIAO);
            taiTrangChuaBanGiaoCanFocus();
        });
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnHoaDon);
        pnlNut.add(btnDanhSach);
        pnlTrang.add(pnlNut, BorderLayout.SOUTH);
        pnlVungKetQua.add(pnlTrang, BorderLayout.CENTER);
        pnlVungKetQua.revalidate();
        pnlVungKetQua.repaint();
        boCucThe.show(this, THE_KET_QUA);
    }

    private JPanel taoTheKetQua(String nhan, String giaTri) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 4), 7,
                Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel lblNhan = new JLabel(nhan.toUpperCase());
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        JLabel lblGiaTri = new JLabel("<html>" + giaTriHienThi(giaTri) + "</html>");
        lblGiaTri.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblGiaTri.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnl.add(lblNhan, BorderLayout.NORTH);
        pnl.add(lblGiaTri, BorderLayout.CENTER);
        return pnl;
    }

    private void moHoaDon(String maHoaDon, String theQuayLai, JButton btn) {
        if (maHoaDon == null || maHoaDon.isBlank())
            return;
        btn.setEnabled(false);
        String nhanCu = btn.getText();
        btn.setText("Đang tải...");
        Thread luong = new Thread(() -> {
            try {
                var hoaDon = hoaDonDAO.timHoaDonTheoMa(maHoaDon);
                var garage = hoaDonDAO.layThongTinGarage();
                SwingUtilities.invokeLater(() -> {
                    if (hoaDon == null) {
                        JOptionPane.showMessageDialog(this, "Không tìm thấy hóa đơn " + maHoaDon + ".",
                                "Xem hóa đơn", JOptionPane.WARNING_MESSAGE);
                    } else {
                        theTruocKhiXemHoaDon = theQuayLai;
                        pnlXemHoaDon.hienThi(hoaDon, garage);
                        boCucThe.show(this, THE_HOA_DON);
                    }
                    btn.setEnabled(true); btn.setText(nhanCu);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không tải được hóa đơn: " + ex.getMessage(),
                            "Xem hóa đơn", JOptionPane.ERROR_MESSAGE);
                    btn.setEnabled(true); btn.setText(nhanCu);
                });
            }
        }, "garage-ban-giao-xem-hoa-don");
        luong.setDaemon(true);
        luong.start();
    }

    private void lamMoiTabDangChon() {
        if (tabBanGiao.getSelectedIndex() == TAB_DA_GIAO)
            lamMoiDaGiao(phanTrangDaGiao.getTrangHienTai());
        else
            lamMoiCho(phanTrangCho.getTrangHienTai());
    }

    private void lamMoiCho(int trang) {
        henTimCho.stop();
        trangCho = trang;
        lanCho++;
        if (!dangTaiCho)
            taiTrangCho();
    }

    private void taiTrangCho() {
        dangTaiCho = true;
        int lan = lanCho;
        int trang = trangCho;
        String tuKhoa = txtTimCho.getText().trim();
        SapXepBanGiao sapXep = laySapXep(cmbSapXepCho);
        pnlBangCho.hienThongTinGiua("Đang tải các hồ sơ đủ điều kiện bàn giao...");
        Thread luong = new Thread(() -> {
            try {
                TrangBanGiao ketQua = banGiaoXeDAO.layTrangChoBanGiao(tuKhoa, trang, sapXep);
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanCho) hienTrangCho(ketQua); ketThucTaiCho(lan);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanCho) {
                        pnlBangCho.hienThongTinGiua("Không tải được danh sách chờ bàn giao.");
                        pnlBangCho.datLoi(ex.getMessage()); phanTrangCho.capNhatDuLieu(1, 0);
                    }
                    ketThucTaiCho(lan);
                });
            }
        }, "garage-ban-giao-cho");
        luong.setDaemon(true);
        luong.start();
    }

    private void ketThucTaiCho(int lan) {
        dangTaiCho = false;
        if (lan != lanCho && !henTimCho.isRunning())
            taiTrangCho();
    }

    private void hienTrangCho(TrangBanGiao trang) {
        pnlBangCho.xoaDuLieu();
        List<HoSoBanGiao> ds = trang.danhSach();
        for (int i = 0; i < ds.size(); i++)
            pnlBangCho.themDong(taoDongCho(ds.get(i), i < ds.size() - 1));
        if (ds.isEmpty())
            pnlBangCho.hienThongTinGiua("Không có hồ sơ nào đang chờ bàn giao.");
        phanTrangCho.capNhatDuLieu(trang.trang(), trang.tongBanGhi());
        pnlBangCho.capNhatHienThi();
    }

    private void lamMoiDaGiao(int trang) {
        henTimDaGiao.stop();
        trangDaGiao = trang;
        lanDaGiao++;
        if (!dangTaiDaGiao)
            taiTrangDaGiao();
    }

    private void taiTrangDaGiao() {
        dangTaiDaGiao = true;
        int lan = lanDaGiao;
        int trang = trangDaGiao;
        String tuKhoa = txtTimDaGiao.getText().trim();
        SapXepBanGiao sapXep = laySapXep(cmbSapXepDaGiao);
        pnlBangDaGiao.hienThongTinGiua("Đang tải lịch sử bàn giao xe...");
        Thread luong = new Thread(() -> {
            try {
                TrangBanGiao ketQua = banGiaoXeDAO.layTrangDaBanGiao(tuKhoa, trang, sapXep);
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanDaGiao) hienTrangDaGiao(ketQua); ketThucTaiDaGiao(lan);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanDaGiao) {
                        pnlBangDaGiao.hienThongTinGiua("Không tải được lịch sử bàn giao.");
                        pnlBangDaGiao.datLoi(ex.getMessage()); phanTrangDaGiao.capNhatDuLieu(1, 0);
                    }
                    ketThucTaiDaGiao(lan);
                });
            }
        }, "garage-ban-giao-lich-su");
        luong.setDaemon(true);
        luong.start();
    }

    private void ketThucTaiDaGiao(int lan) {
        dangTaiDaGiao = false;
        if (lan != lanDaGiao && !henTimDaGiao.isRunning())
            taiTrangDaGiao();
    }

    private void hienTrangDaGiao(TrangBanGiao trang) {
        pnlBangDaGiao.xoaDuLieu();
        List<HoSoBanGiao> ds = trang.danhSach();
        for (int i = 0; i < ds.size(); i++)
            pnlBangDaGiao.themDong(taoDongDaGiao(ds.get(i), i < ds.size() - 1));
        if (ds.isEmpty())
            pnlBangDaGiao.hienThongTinGiua("Chưa có phiếu bàn giao phù hợp.");
        phanTrangDaGiao.capNhatDuLieu(trang.trang(), trang.tongBanGhi());
        pnlBangDaGiao.capNhatHienThi();
        focusBanGiao(ds);
    }

    private void taiTrangChuaBanGiaoCanFocus() {
        String ma = maBanGiaoCanFocus;
        if (ma == null || ma.isBlank()) {
            lamMoiDaGiao(1);
            return;
        }
        Thread luong = new Thread(() -> {
            try {
                int trang = banGiaoXeDAO.timTrangDaBanGiao(ma, txtTimDaGiao.getText().trim(),
                        laySapXep(cmbSapXepDaGiao));
                SwingUtilities.invokeLater(() -> {
                    if (ma.equals(maBanGiaoCanFocus)) lamMoiDaGiao(trang);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> lamMoiDaGiao(1));
            }
        }, "garage-tim-trang-ban-giao");
        luong.setDaemon(true);
        luong.start();
    }

    private void focusBanGiao(List<HoSoBanGiao> ds) {
        if (!tabBanGiao.isShowing() || maBanGiaoCanFocus == null)
            return;
        for (int i = 0; i < ds.size(); i++) {
            if (maBanGiaoCanFocus.equals(ds.get(i).maBanGiao()) && pnlBangDaGiao.chonDong(i)) {
                maBanGiaoCanFocus = null;
                return;
            }
        }
    }

    private Timer taoHenGio(Runnable hanhDong) {
        Timer timer = new Timer(250, e -> hanhDong.run());
        timer.setRepeats(false);
        return timer;
    }

    private void ganTimKiem(JTextField txtTim, Runnable hanhDong) {
        txtTim.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                hanhDong.run();
            }
            public void removeUpdate(DocumentEvent e) {
                hanhDong.run();
            }
            public void changedUpdate(DocumentEvent e) {
                hanhDong.run();
            }
        });
    }

    private SapXepBanGiao laySapXep(JComboBox<String> cmb) {
        return cmb.getSelectedIndex() == 1 ? SapXepBanGiao.LAU_NHAT : SapXepBanGiao.MOI_NHAT;
    }

    private void cauHinhBoLoc(JComboBox<String> cmb, int chieuRong) {
        cmb.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        cmb.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        cmb.setBackground(Color.WHITE);
        cmb.setPreferredSize(new Dimension(chieuRong, 34));
        cmb.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderColor: #D1DFDC; focusedBorderColor: #9CD8BC; padding: 4,10,4,10");
    }

    private JTextArea taoONhapNhieuDong(String goiY, int soDong) {
        JTextArea txa = new JTextArea(soDong, 28);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        txa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txa.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        txa.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, goiY);
        return txa;
    }

    private JScrollPane taoScroll(JTextArea txa) {
        JScrollPane scr = new JScrollPane(txa);
        scr.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN));
        scr.getVerticalScrollBar().setUnitIncrement(16);
        return scr;
    }

    private void themThanhPhan(JPanel pnl, java.awt.Component thanhPhan, int dong, int khoangDuoi) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = dong;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, khoangDuoi, 0);
        pnl.add(thanhPhan, gbc);
    }

    private void themTruong(JPanel pnl, String ten, java.awt.Component oNhap, int dong) {
        JPanel pnlTruong = taoCotDoc();
        JLabel lbl = new JLabel(ten);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        if (oNhap instanceof javax.swing.JComponent thanhPhan)
            thanhPhan.setAlignmentX(LEFT_ALIGNMENT);
        pnlTruong.add(lbl);
        pnlTruong.add(Box.createVerticalStrut(5));
        pnlTruong.add(oNhap);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = dong;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 14, 0);
        gbc.anchor = GridBagConstraints.WEST;
        pnl.add(pnlTruong, gbc);
    }

    private void themKhoiThongTin(JPanel pnlDanhSach, String ten, String giaTri) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(), 7,
                ThemeFlatLaf.MAU_NEN_CHI_DOC, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        pnl.setAlignmentX(LEFT_ALIGNMENT);
        JPanel pnlNoiDung = taoCotDoc();
        JLabel lblTen = new JLabel(ten);
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblTen.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        JLabel lblGiaTri = new JLabel("<html><body style='width:500px'>" + giaTriHienThi(giaTri) + "</body></html>");
        lblGiaTri.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblGiaTri.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblTen.setAlignmentX(LEFT_ALIGNMENT);
        lblGiaTri.setAlignmentX(LEFT_ALIGNMENT);
        pnlNoiDung.add(lblTen);
        pnlNoiDung.add(Box.createVerticalStrut(4));
        pnlNoiDung.add(lblGiaTri);
        pnl.add(pnlNoiDung, BorderLayout.CENTER);
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, pnl.getPreferredSize().height));
        if (pnlDanhSach.getComponentCount() > 0)
            pnlDanhSach.add(Box.createVerticalStrut(9));
        pnlDanhSach.add(pnl);
    }

    private JPanel taoHaiDong(String dongChinh, String dongPhu) {
        JPanel pnl = taoCotDoc();
        pnl.add(taoNhan(dongChinh, Font.BOLD, ThemeFlatLaf.MAU_CHU_CHINH));
        JLabel lblPhu = taoNhan(dongPhu, Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU);
        lblPhu.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        pnl.add(Box.createVerticalStrut(3));
        pnl.add(lblPhu);
        return pnl;
    }

    private JPanel taoKhungNut(JButton btn) {
        btn.putClientProperty(FlatClientProperties.STYLE, "arc: 9; margin: 6,12,6,12; borderColor: #D1DFDC");
        JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnl.setOpaque(false);
        pnl.add(btn);
        return pnl;
    }

    private JPanel taoCotDoc() {
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setOpaque(false);
        return pnl;
    }

    private JLabel taoNhan(String noiDung, int kieuChu, Color mauChu) {
        JLabel lbl = new JLabel(giaTriHienThi(noiDung));
        lbl.setFont(new Font(ThemeFlatLaf.TEN_FONT, kieuChu, 12));
        lbl.setForeground(mauChu);
        return lbl;
    }

    private String giaTriHienThi(String giaTri) {
        return giaTri == null || giaTri.isBlank() ? "—" : giaTri;
    }

    private void baoLoiNhap(String noiDung, java.awt.Component oNhap) {
        JOptionPane.showMessageDialog(this, noiDung, "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
        oNhap.requestFocusInWindow();
    }

    private static final class PanelCuonTheoChieuRong extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        private PanelCuonTheoChieuRong() {
            super(new BorderLayout());
        }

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
            return Math.max(16, visibleRect.height - 16);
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