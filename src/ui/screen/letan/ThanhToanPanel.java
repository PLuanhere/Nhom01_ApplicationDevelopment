package ui.screen.letan;

import com.formdev.flatlaf.FlatClientProperties;
import dao.HoaDonDAO.HoaDonTomTat;
import dao.ThanhToanDAO;
import dao.ThanhToanDAO.KetQuaThanhToan;
import entity.ThongTinGarage;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import session.SessionNguoiDung;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

/** Màn 01.8–01.9: thu đủ 100% hóa đơn bằng tiền mặt hoặc VietQR mô phỏng. */
public class ThanhToanPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    public interface SuKienThanhToan {
        void khiQuayLai();
        void khiXemHoaDon(String maHoaDon);
        void khiThanhToanThanhCong(String maHoaDon, KetQuaThanhToan ketQua);
    }

    private final transient ThanhToanDAO thanhToanDAO = new ThanhToanDAO();
    private final transient SuKienThanhToan suKien;

    private final JLabel lblMaHoaDon = new JLabel("Hóa đơn —");
    private final JLabel lblMaPhieu = new JLabel("Phiếu sửa chữa —");
    private final JLabel lblKhachHang = new JLabel("—");
    private final JLabel lblSoDienThoai = new JLabel("—");
    private final JLabel lblBienSo = new JLabel("—");
    private final JLabel lblTenXe = new JLabel("—");
    private final JLabel lblTongTienLon = new JLabel("0 đ", SwingConstants.RIGHT);
    private final JTextField txtTienKhachDua = ThemeFlatLaf.taoOThongTin("Nhập số tiền khách đưa...", 20);
    private final JLabel lblTienThua = new JLabel("0 đ", SwingConstants.RIGHT);
    private final JLabel lblLoiTienMat = new JLabel(" ");
    private final JLabel lblNganHang = new JLabel("—");
    private final JLabel lblSoTaiKhoan = new JLabel("—");
    private final JLabel lblChuTaiKhoan = new JLabel("—");
    private final JLabel lblTienVietQR = new JLabel("0 đ");
    private final JLabel lblNoiDungVietQR = new JLabel("—");
    private final JTabbedPane tabPhuongThuc = new JTabbedPane();
    private final JButton btnQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại danh sách");
    private final JButton btnXemHoaDon = ThemeFlatLaf.taoNutPhu("Xem hóa đơn");
    private final JButton btnDungSoTien = ThemeFlatLaf.taoNutPhu("Đúng số tiền");
    private final JButton btnXacNhan = ThemeFlatLaf.taoNutChinh("Xác nhận thanh toán");

    private HoaDonTomTat hoaDon;
    private boolean dangXuLy;

    public ThanhToanPanel(SuKienThanhToan suKien) {
        super(new BorderLayout());
        this.suKien = suKien;
        setBackground(Color.WHITE);
        add(taoNoiDung(), BorderLayout.CENTER);
        ganSuKien();
    }

    public void hienThi(HoaDonTomTat hoaDonMoi, ThongTinGarage thongTinGarage) {
        hoaDon = hoaDonMoi;
        dangXuLy = false;
        lblMaHoaDon.setText("Hóa đơn " + hoaDon.maHoaDon());
        lblMaPhieu.setText("Lập cho phiếu sửa chữa " + hoaDon.maPhieuSC());
        lblKhachHang.setText(giaTriHienThi(hoaDon.tenKhachHang()));
        lblSoDienThoai.setText(giaTriHienThi(hoaDon.soDienThoai()));
        lblBienSo.setText(giaTriHienThi(hoaDon.bienSo()));
        lblTenXe.setText(giaTriHienThi(hoaDon.tenXe()));
        String tongTien = DinhDangUtil.dinhDangTien(hoaDon.tongTien());
        lblTongTienLon.setText(tongTien);
        lblTienVietQR.setText(tongTien);
        lblNganHang.setText(thongTinGarage == null ? "Chưa cấu hình" : giaTriHienThi(thongTinGarage.getTenNganHang()));
        lblSoTaiKhoan.setText(thongTinGarage == null ? "—" : giaTriHienThi(thongTinGarage.getSoTaiKhoan()));
        lblChuTaiKhoan.setText(thongTinGarage == null ? "—" : giaTriHienThi(thongTinGarage.getChuTaiKhoan()));
        lblNoiDungVietQR.setText(taoNoiDungVietQR());
        txtTienKhachDua.setText("");
        lblTienThua.setText("0 đ");
        lblLoiTienMat.setText(" ");
        tabPhuongThuc.setSelectedIndex(0);
        capNhatTrangThaiNut();
        SwingUtilities.invokeLater(() -> txtTienKhachDua.requestFocusInWindow());
    }

    private JPanel taoNoiDung() {
        JPanel pnlTrang = new JPanel(new BorderLayout(0, 14));
        pnlTrang.setBackground(Color.WHITE);
        pnlTrang.setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));
        pnlTrang.add(taoTieuDe(), BorderLayout.NORTH);

        tabPhuongThuc.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        tabPhuongThuc.putClientProperty(FlatClientProperties.STYLE,
                "tabHeight: 42; tabArc: 8; tabType: card; selectedBackground: #E2F3EB;"
                        + " selectedForeground: #116653; hoverColor: #F2F5F4; contentSeparatorHeight: 0;"
                        + " showTabSeparators: true; tabSeparatorColor: #D1DFDC");
        tabPhuongThuc.addTab("Tiền mặt", taoTabTienMat());
        tabPhuongThuc.addTab("Chuyển khoản VietQR", taoTabVietQR());
        pnlTrang.add(taoKhuVucHaiCot(), BorderLayout.CENTER);
        return pnlTrang;
    }

    private JPanel taoTieuDe() {
        JPanel pnl = new JPanel(new BorderLayout(12, 0));
        pnl.setOpaque(false);

        JPanel pnlTieuDe = new JPanel();
        pnlTieuDe.setLayout(new BoxLayout(pnlTieuDe, BoxLayout.Y_AXIS));
        pnlTieuDe.setOpaque(false);
        JLabel lblTieuDe = new JLabel("Thanh toán hóa đơn");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel(
                "Kiểm tra đúng phiếu sửa chữa, khách hàng và xe trước khi xác nhận đã thu tiền.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTieuDe.add(lblTieuDe);
        pnlTieuDe.add(Box.createVerticalStrut(3));
        pnlTieuDe.add(lblMoTa);

        btnQuayLai.setIcon(BieuTuongUtil.iconMuiTenTrai(14, ThemeFlatLaf.MAU_CHU_CHINH));
        btnQuayLai.setIconTextGap(7);
        pnl.add(pnlTieuDe, BorderLayout.WEST);
        pnl.add(btnQuayLai, BorderLayout.EAST);
        return pnl;
    }

    private JPanel taoKhuVucHaiCot() {
        JPanel pnl = new JPanel(new GridBagLayout());
        pnl.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;

        gbc.gridx = 0;
        gbc.weightx = 43;
        gbc.insets = new Insets(0, 0, 0, 12);
        JPanel pnlNhanDien = taoTheNhanDienHoaDon();
        pnlNhanDien.setMinimumSize(new Dimension(0, 0));
        pnl.add(pnlNhanDien, gbc);

        gbc.gridx = 1;
        gbc.weightx = 57;
        gbc.insets = new Insets(0, 0, 0, 0);
        JPanel pnlThanhToan = taoTheThanhToan();
        pnlThanhToan.setMinimumSize(new Dimension(0, 0));
        pnl.add(pnlThanhToan, gbc);
        return pnl;
    }

    private JPanel taoTheNhanDienHoaDon() {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 16), 8,
                Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(22, 22, 22, 22));

        JPanel pnlTrai = taoCotDoc();
        JPanel pnlDongMa = new JPanel(new GridBagLayout());
        pnlDongMa.setOpaque(false);
        pnlDongMa.setAlignmentX(LEFT_ALIGNMENT);
        lblMaHoaDon.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 19));
        lblMaHoaDon.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        NhanBoGocLabel lblTrangThai = ThemeFlatLaf.taoNhanTrangThai(
                "Chờ thanh toán", ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_CHU);
        GridBagConstraints gbcMa = new GridBagConstraints();
        gbcMa.gridx = 0;
        gbcMa.gridy = 0;
        gbcMa.weightx = 1;
        gbcMa.fill = GridBagConstraints.HORIZONTAL;
        gbcMa.anchor = GridBagConstraints.WEST;
        gbcMa.insets = new Insets(0, 0, 0, 8);
        pnlDongMa.add(lblMaHoaDon, gbcMa);
        gbcMa.gridx = 1;
        gbcMa.weightx = 0;
        gbcMa.fill = GridBagConstraints.NONE;
        gbcMa.insets = new Insets(0, 0, 0, 0);
        pnlDongMa.add(lblTrangThai, gbcMa);
        pnlTrai.add(pnlDongMa);
        lblMaPhieu.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblMaPhieu.setForeground(ThemeFlatLaf.MAU_CHINH);
        lblMaPhieu.setBorder(BorderFactory.createEmptyBorder(8, 0, 18, 0));
        lblMaPhieu.setAlignmentX(LEFT_ALIGNMENT);
        pnlTrai.add(lblMaPhieu);
        pnlTrai.add(taoDuongPhanCach());
        pnlTrai.add(Box.createVerticalStrut(18));

        JPanel pnlThongTin = new JPanel(new GridBagLayout());
        pnlThongTin.setOpaque(false);
        pnlThongTin.setAlignmentX(LEFT_ALIGNMENT);
        themThongTinNhanDien(pnlThongTin, "Khách hàng", lblKhachHang, 0, 0);
        themThongTinNhanDien(pnlThongTin, "Số điện thoại", lblSoDienThoai, 1, 0);
        themThongTinNhanDien(pnlThongTin, "Biển số", lblBienSo, 0, 1);
        themThongTinNhanDien(pnlThongTin, "Xe", lblTenXe, 1, 1);
        pnlTrai.add(pnlThongTin);
        pnlTrai.add(Box.createVerticalStrut(18));
        pnlTrai.add(taoDuongPhanCach());

        btnXemHoaDon.setAlignmentX(LEFT_ALIGNMENT);
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlNut.setOpaque(false);
        pnlNut.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        pnlNut.add(btnXemHoaDon);

        pnl.add(pnlTrai, BorderLayout.NORTH);
        pnl.add(pnlNut, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel taoTheThanhToan() {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 14), 8,
                Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        TheBoGocPanel pnlTongTien = new TheBoGocPanel(new BorderLayout(), 7,
                ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH_VIEN);
        pnlTongTien.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JPanel pnlGiaTri = taoCotDoc();
        JLabel lblNhan = new JLabel("Số tiền phải thu");
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblTongTienLon.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 25));
        lblTongTienLon.setForeground(ThemeFlatLaf.MAU_CHINH);
        lblTongTienLon.setHorizontalAlignment(SwingConstants.LEFT);
        lblTongTienLon.setAlignmentX(LEFT_ALIGNMENT);
        pnlGiaTri.add(lblNhan);
        pnlGiaTri.add(Box.createVerticalStrut(5));
        pnlGiaTri.add(lblTongTienLon);
        pnlTongTien.add(pnlGiaTri, BorderLayout.CENTER);

        JPanel pnlGiua = new JPanel(new BorderLayout(0, 7));
        pnlGiua.setOpaque(false);
        JLabel lblPhuongThuc = new JLabel("Phương thức thanh toán");
        lblPhuongThuc.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblPhuongThuc.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlGiua.add(lblPhuongThuc, BorderLayout.NORTH);
        pnlGiua.add(tabPhuongThuc, BorderLayout.CENTER);

        JPanel pnlChan = new JPanel(new BorderLayout(10, 0));
        pnlChan.setOpaque(false);
        JPanel pnlLoi = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 7));
        pnlLoi.setOpaque(false);
        pnlLoi.add(lblLoiTienMat);
        pnlChan.add(pnlLoi, BorderLayout.CENTER);
        pnlChan.add(btnXacNhan, BorderLayout.EAST);

        pnl.add(pnlTongTien, BorderLayout.NORTH);
        pnl.add(pnlGiua, BorderLayout.CENTER);
        pnl.add(pnlChan, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel taoTabTienMat() {
        JPanel pnlNen = new JPanel(new BorderLayout(0, 12));
        pnlNen.setBackground(Color.WHITE);
        pnlNen.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        JPanel pnlNhap = new JPanel(new BorderLayout(10, 0));
        pnlNhap.setOpaque(false);
        JPanel pnlO = new JPanel(new BorderLayout(0, 6));
        pnlO.setOpaque(false);
        pnlO.add(taoNhanForm("Tiền khách đưa *"), BorderLayout.NORTH);

        txtTienKhachDua.setPreferredSize(new Dimension(0, 42));
        txtTienKhachDua.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderWidth: 1; borderColor: #D1DFDC; focusedBorderColor: #116653; margin: 5,11,5,11");
        pnlO.add(txtTienKhachDua, BorderLayout.CENTER);
        btnDungSoTien.setPreferredSize(new Dimension(120, 42));
        JPanel pnlNutDung = new JPanel(new BorderLayout());
        pnlNutDung.setOpaque(false);
        pnlNutDung.setBorder(BorderFactory.createEmptyBorder(23, 0, 0, 0));
        pnlNutDung.add(btnDungSoTien, BorderLayout.CENTER);
        pnlNhap.add(pnlO, BorderLayout.CENTER);
        pnlNhap.add(pnlNutDung, BorderLayout.EAST);

        JPanel pnlKetQua = new JPanel(new BorderLayout(0, 10));
        pnlKetQua.setOpaque(false);
        pnlKetQua.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)));
        TheBoGocPanel pnlThua = new TheBoGocPanel(new BorderLayout(12, 0), 7,
                ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH_VIEN);
        pnlThua.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JLabel lblNhanThua = new JLabel("Tiền thừa trả khách");
        lblNhanThua.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblNhanThua.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        lblTienThua.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 17));
        lblTienThua.setForeground(ThemeFlatLaf.MAU_CHINH);
        pnlThua.add(lblNhanThua, BorderLayout.WEST);
        pnlThua.add(lblTienThua, BorderLayout.EAST);
        JLabel lblQuyDinh = new JLabel("Cần thu đủ số tiền hóa đơn.");
        lblQuyDinh.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblQuyDinh.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlKetQua.add(pnlThua, BorderLayout.NORTH);
        pnlKetQua.add(lblQuyDinh, BorderLayout.CENTER);

        lblLoiTienMat.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblLoiTienMat.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        JPanel pnlNoiDung = taoCotDoc();
        pnlNoiDung.add(pnlNhap);
        pnlNoiDung.add(Box.createVerticalStrut(12));
        pnlNoiDung.add(pnlKetQua);
        pnlNen.add(pnlNoiDung, BorderLayout.NORTH);
        return pnlNen;
    }

    private JPanel taoTabVietQR() {
        JPanel pnlNen = new JPanel(new BorderLayout(0, 14));
        pnlNen.setBackground(Color.WHITE);
        pnlNen.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        TheBoGocPanel pnlThongBao = new TheBoGocPanel(new BorderLayout(10, 0), 7,
                ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_VIEN);
        pnlThongBao.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JLabel lblThongBao = new JLabel("Môi trường hiện tại dùng Payment Gateway Simulator; chưa kết nối cổng VietQR thật.");
        lblThongBao.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblThongBao.setForeground(ThemeFlatLaf.MAU_CAM_CHU);
        pnlThongBao.add(lblThongBao, BorderLayout.CENTER);
        pnlThongBao.add(ThemeFlatLaf.taoNhanTrangThai("MÔ PHỎNG", Color.WHITE, ThemeFlatLaf.MAU_CAM_CHU), BorderLayout.EAST);
        pnlNen.add(pnlThongBao, BorderLayout.NORTH);

        TheBoGocPanel pnlQr = new TheBoGocPanel(new BorderLayout(18, 0), 8,
                ThemeFlatLaf.MAU_NEN_THE_MOI, ThemeFlatLaf.MAU_VIEN);
        pnlQr.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JLabel lblKhungQr = new JLabel("VIETQR", SwingConstants.CENTER);
        lblKhungQr.setOpaque(true);
        lblKhungQr.setBackground(Color.WHITE);
        lblKhungQr.setForeground(ThemeFlatLaf.MAU_CHINH);
        lblKhungQr.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 20));
        lblKhungQr.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_CHINH_VIEN));
        lblKhungQr.setPreferredSize(new Dimension(170, 170));
        pnlQr.add(lblKhungQr, BorderLayout.WEST);

        JPanel pnlTaiKhoan = taoCotDoc();
        JLabel lblHuongDan = new JLabel("Thông tin chuyển khoản");
        lblHuongDan.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblHuongDan.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlTaiKhoan.add(lblHuongDan);
        pnlTaiKhoan.add(Box.createVerticalStrut(10));
        pnlTaiKhoan.add(taoDongVietQR("Ngân hàng", lblNganHang));
        pnlTaiKhoan.add(taoDongVietQR("Số tài khoản", lblSoTaiKhoan));
        pnlTaiKhoan.add(taoDongVietQR("Chủ tài khoản", lblChuTaiKhoan));
        pnlTaiKhoan.add(taoDongVietQR("Số tiền khóa cứng", lblTienVietQR));
        pnlTaiKhoan.add(taoDongVietQR("Nội dung chuyển khoản", lblNoiDungVietQR));
        pnlTaiKhoan.add(Box.createVerticalStrut(8));
        JLabel lblMoTa = new JLabel("Simulator sẽ trả về giao dịch thành công khi lễ tân xác nhận chạy mô phỏng.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTaiKhoan.add(lblMoTa);
        pnlQr.add(pnlTaiKhoan, BorderLayout.CENTER);
        pnlNen.add(pnlQr, BorderLayout.CENTER);
        return pnlNen;
    }

    private void ganSuKien() {
        txtTienKhachDua.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { capNhatTienThua(); }
            @Override public void removeUpdate(DocumentEvent e) { capNhatTienThua(); }
            @Override public void changedUpdate(DocumentEvent e) { capNhatTienThua(); }
        });
        btnDungSoTien.addActionListener(e -> {
            if (!dangXuLy && hoaDon != null) {
                txtTienKhachDua.setText(String.valueOf(hoaDon.tongTien()));
                txtTienKhachDua.requestFocusInWindow();
            }
        });
        tabPhuongThuc.addChangeListener(e -> capNhatTrangThaiNut());
        btnQuayLai.addActionListener(e -> {
            if (!dangXuLy && suKien != null) {
                suKien.khiQuayLai();
            }
        });
        btnXemHoaDon.addActionListener(e -> {
            if (!dangXuLy && hoaDon != null && suKien != null) {
                suKien.khiXemHoaDon(hoaDon.maHoaDon());
            }
        });
        btnXacNhan.addActionListener(e -> xuLyThanhToan());
    }

    private void capNhatTienThua() {
        if (hoaDon == null) {
            return;
        }
        try {
            long tienKhachDua = docTienKhachDua();
            long chenhLech = tienKhachDua - hoaDon.tongTien();
            lblTienThua.setText(DinhDangUtil.dinhDangTien(Math.max(0, chenhLech)));
            lblLoiTienMat.setText(chenhLech < 0
                    ? "Khách còn thiếu " + DinhDangUtil.dinhDangTien(-chenhLech) + "." : " ");
        } catch (IllegalArgumentException ex) {
            lblTienThua.setText("0 đ");
            lblLoiTienMat.setText(txtTienKhachDua.getText().isBlank() ? " " : ex.getMessage());
        }
        capNhatTrangThaiNut();
    }

    private void capNhatTrangThaiNut() {
        boolean coHoaDon = hoaDon != null;
        boolean tienMatHopLe = false;
        if (coHoaDon && tabPhuongThuc.getSelectedIndex() == 0) {
            try {
                tienMatHopLe = docTienKhachDua() >= hoaDon.tongTien();
            } catch (IllegalArgumentException ex) {
                tienMatHopLe = false;
            }
        }
        boolean choPhep = coHoaDon && !dangXuLy
                && (tabPhuongThuc.getSelectedIndex() == 1 || tienMatHopLe);
        btnXacNhan.setEnabled(choPhep);
        btnQuayLai.setEnabled(!dangXuLy);
        btnXemHoaDon.setEnabled(coHoaDon && !dangXuLy);
        btnDungSoTien.setEnabled(coHoaDon && !dangXuLy && tabPhuongThuc.getSelectedIndex() == 0);
        btnXacNhan.setText(dangXuLy ? "Đang xử lý..."
                : tabPhuongThuc.getSelectedIndex() == 0
                        ? "Xác nhận đã thu đủ" : "Chạy mô phỏng VietQR");
    }

    private void xuLyThanhToan() {
        if (hoaDon == null || dangXuLy) {
            return;
        }
        if (!SessionNguoiDung.daDangNhap() || !"LE_TAN".equals(SessionNguoiDung.getVaiTro())) {
            JOptionPane.showMessageDialog(this, "Chỉ tài khoản Lễ tân được phép xác nhận thanh toán.",
                    "Không có quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean tienMat = tabPhuongThuc.getSelectedIndex() == 0;
        long tienKhachDua = hoaDon.tongTien();
        if (tienMat) {
            try {
                tienKhachDua = docTienKhachDua();
            } catch (IllegalArgumentException ex) {
                lblLoiTienMat.setText(ex.getMessage());
                txtTienKhachDua.requestFocusInWindow();
                return;
            }
            if (tienKhachDua < hoaDon.tongTien()) {
                lblLoiTienMat.setText("Tiền khách đưa phải đủ 100% số tiền cần thu.");
                txtTienKhachDua.requestFocusInWindow();
                return;
            }
        }

        final HoaDonTomTat hoaDonDangThanhToan = hoaDon;
        String thongBao = tienMat
                ? "Xác nhận đã nhận " + DinhDangUtil.dinhDangTien(tienKhachDua)
                        + " cho hóa đơn " + hoaDonDangThanhToan.maHoaDon() + " của phiếu "
                        + hoaDonDangThanhToan.maPhieuSC() + "?"
                : "Chạy Payment Gateway Simulator cho hóa đơn " + hoaDonDangThanhToan.maHoaDon()
                        + " với số tiền " + DinhDangUtil.dinhDangTien(hoaDonDangThanhToan.tongTien()) + "?";
        int chon = JOptionPane.showConfirmDialog(this, thongBao, "Xác nhận thanh toán đủ 100%",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (chon != JOptionPane.YES_OPTION) {
            return;
        }

        dangXuLy = true;
        capNhatTrangThaiNut();
        final long soTienKhachDua = tienKhachDua;
        Thread luong = new Thread(() -> {
            try {
                KetQuaThanhToan ketQua = tienMat
                        ? thanhToanDAO.thanhToanTienMat(hoaDonDangThanhToan.maHoaDon(), soTienKhachDua,
                                SessionNguoiDung.getMaNhanVien())
                        : thanhToanDAO.thanhToanVietQRMoPhong(hoaDonDangThanhToan.maHoaDon(),
                                taoNoiDungVietQR(hoaDonDangThanhToan),
                                SessionNguoiDung.getMaNhanVien());
                SwingUtilities.invokeLater(() -> {
                    dangXuLy = false;
                    capNhatTrangThaiNut();
                    JOptionPane.showMessageDialog(this,
                            "Thanh toán thành công.\nMã giao dịch: " + ketQua.maGiaoDich()
                                    + (ketQua.tienThua() > 0
                                            ? "\nTiền thừa trả khách: "
                                                    + DinhDangUtil.dinhDangTien(ketQua.tienThua()) : ""),
                            "Thanh toán thành công", JOptionPane.INFORMATION_MESSAGE);
                    if (suKien != null) {
                        suKien.khiThanhToanThanhCong(hoaDonDangThanhToan.maHoaDon(), ketQua);
                    }
                });
            } catch (SQLException | IllegalArgumentException ex) {
                SwingUtilities.invokeLater(() -> {
                    dangXuLy = false;
                    capNhatTrangThaiNut();
                    JOptionPane.showMessageDialog(this,
                            ex.getMessage() == null || ex.getMessage().isBlank()
                                    ? "Không thể thực hiện thanh toán." : ex.getMessage(),
                            "Thanh toán thất bại", JOptionPane.ERROR_MESSAGE);
                });
            }
        }, "garage-thanh-toan-hoa-don");
        luong.setDaemon(true);
        luong.start();
    }

    private long docTienKhachDua() {
        String giaTri = txtTienKhachDua.getText().trim().replace(".", "").replace(",", "");
        if (giaTri.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập số tiền khách đưa.");
        }
        if (!giaTri.matches("\\d+")) {
            throw new IllegalArgumentException("Số tiền khách đưa chỉ được chứa chữ số.");
        }
        try {
            return Long.parseLong(giaTri);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Số tiền khách đưa vượt giới hạn cho phép.");
        }
    }

    private void themThongTinNhanDien(JPanel pnl, String nhan, JLabel lblGiaTri, int cot, int dong) {
        JPanel pnlThongTin = taoCotDoc();
        JLabel lblNhan = new JLabel(nhan.toUpperCase());
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblGiaTri.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblGiaTri.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlThongTin.add(lblNhan);
        pnlThongTin.add(Box.createVerticalStrut(3));
        pnlThongTin.add(lblGiaTri);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = cot;
        gbc.gridy = dong;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, dong == 0 ? 20 : 0, cot == 0 ? 28 : 0);
        pnl.add(pnlThongTin, gbc);
    }

    private JPanel taoDuongPhanCach() {
        JPanel pnl = new JPanel();
        pnl.setBackground(ThemeFlatLaf.MAU_VIEN);
        pnl.setOpaque(true);
        pnl.setPreferredSize(new Dimension(1, 1));
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        pnl.setAlignmentX(LEFT_ALIGNMENT);
        return pnl;
    }

    private JPanel taoDongVietQR(String nhan, JLabel lblGiaTri) {
        JPanel pnl = new JPanel(new BorderLayout(12, 0));
        pnl.setOpaque(false);
        JLabel lblNhan = new JLabel(nhan + ":");
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblNhan.setPreferredSize(new Dimension(145, 24));
        lblGiaTri.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblGiaTri.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnl.add(lblNhan, BorderLayout.WEST);
        pnl.add(lblGiaTri, BorderLayout.CENTER);
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        return pnl;
    }

    private JLabel taoNhanForm(String noiDung) {
        JLabel lbl = new JLabel(noiDung);
        lbl.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lbl.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        return lbl;
    }

    private JPanel taoCotDoc() {
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setOpaque(false);
        return pnl;
    }

    private String taoNoiDungVietQR() {
        if (hoaDon == null) {
            return "—";
        }
        return taoNoiDungVietQR(hoaDon);
    }

    private String taoNoiDungVietQR(HoaDonTomTat hoaDonNguon) {
        return "GARAGE DD " + hoaDonNguon.maHoaDon() + " "
                + giaTriHienThi(hoaDonNguon.bienSo()).replaceAll("[^A-Za-z0-9]", "");
    }

    private String giaTriHienThi(String giaTri) {
        return giaTri == null || giaTri.isBlank() ? "—" : giaTri.trim();
    }
}