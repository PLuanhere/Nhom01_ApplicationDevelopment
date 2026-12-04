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

        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);
        pnlDau.add(taoTieuDe(), BorderLayout.NORTH);
        pnlDau.add(taoTheNhanDienHoaDon(), BorderLayout.CENTER);
        pnlTrang.add(pnlDau, BorderLayout.NORTH);

        tabPhuongThuc.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        tabPhuongThuc.putClientProperty(FlatClientProperties.STYLE,
                "tabHeight: 38; tabArc: 10; selectedBackground: #E2F3EB; selectedForeground: #116653;"
                        + " hoverColor: #F2F5F4; contentSeparatorHeight: 1");
        tabPhuongThuc.addTab("Tiền mặt", taoTabTienMat());
        tabPhuongThuc.addTab("Chuyển khoản VietQR", taoTabVietQR());

        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlKhung.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        pnlKhung.add(tabPhuongThuc, BorderLayout.CENTER);
        pnlTrang.add(pnlKhung, BorderLayout.CENTER);
        pnlTrang.add(taoThanhHanhDong(), BorderLayout.SOUTH);
        return pnlTrang;
    }

    private JPanel taoTieuDe() {
        JPanel pnl = new JPanel(new BorderLayout(0, 3));
        pnl.setOpaque(false);
        JLabel lblTieuDe = new JLabel("Thanh toán hóa đơn");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel("Kiểm tra đúng phiếu sửa chữa, khách hàng và xe trước khi xác nhận đã thu tiền.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnl.add(lblTieuDe, BorderLayout.NORTH);
        pnl.add(lblMoTa, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel taoTheNhanDienHoaDon() {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(18, 0), 8,
                ThemeFlatLaf.MAU_NEN_THE_MOI, ThemeFlatLaf.MAU_CHINH_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel pnlTrai = taoCotDoc();
        JPanel pnlDongMa = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlDongMa.setOpaque(false);
        pnlDongMa.setAlignmentX(LEFT_ALIGNMENT);
        lblMaHoaDon.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 17));
        lblMaHoaDon.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        NhanBoGocLabel lblTrangThai = ThemeFlatLaf.taoNhanTrangThai(
                "Chờ thanh toán", ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_CHU);
        pnlDongMa.add(lblMaHoaDon);
        pnlDongMa.add(lblTrangThai);
        pnlTrai.add(pnlDongMa);
        lblMaPhieu.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblMaPhieu.setForeground(ThemeFlatLaf.MAU_CHINH);
        lblMaPhieu.setBorder(BorderFactory.createEmptyBorder(5, 0, 10, 0));
        lblMaPhieu.setAlignmentX(LEFT_ALIGNMENT);
        pnlTrai.add(lblMaPhieu);

        JPanel pnlThongTin = new JPanel(new GridBagLayout());
        pnlThongTin.setOpaque(false);
        pnlThongTin.setAlignmentX(LEFT_ALIGNMENT);
        themThongTinNhanDien(pnlThongTin, "Khách hàng", lblKhachHang, 0, 0);
        themThongTinNhanDien(pnlThongTin, "Số điện thoại", lblSoDienThoai, 1, 0);
        themThongTinNhanDien(pnlThongTin, "Biển số", lblBienSo, 0, 1);
        themThongTinNhanDien(pnlThongTin, "Xe", lblTenXe, 1, 1);
        pnlTrai.add(pnlThongTin);

        JPanel pnlTien = taoCotDoc();
        JLabel lblNhanTien = new JLabel("SỐ TIỀN PHẢI THU", SwingConstants.RIGHT);
        lblNhanTien.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblNhanTien.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        lblNhanTien.setAlignmentX(RIGHT_ALIGNMENT);
        lblTongTienLon.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 24));
        lblTongTienLon.setForeground(ThemeFlatLaf.MAU_CHINH);
        lblTongTienLon.setAlignmentX(RIGHT_ALIGNMENT);
        pnlTien.add(lblNhanTien);
        pnlTien.add(Box.createVerticalStrut(5));
        pnlTien.add(lblTongTienLon);

        pnl.add(pnlTrai, BorderLayout.CENTER);
        pnl.add(pnlTien, BorderLayout.EAST);
        return pnl;
    }

    private JPanel taoTabTienMat() {
        JPanel pnlNen = new JPanel(new BorderLayout());
        pnlNen.setBackground(Color.WHITE);
        pnlNen.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JPanel pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 6, 12);
        pnlForm.add(taoNhanForm("Tiền khách đưa *"), datViTri(gbc, 0, 0));
        gbc.insets = new Insets(0, 0, 6, 0);
        pnlForm.add(taoNhanForm("Tiền thừa trả khách (Tự động tính)"), datViTri(gbc, 1, 0));

        txtTienKhachDua.setPreferredSize(new Dimension(0, 42));
        txtTienKhachDua.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; borderWidth: 1; borderColor: #D1DFDC; focusedBorderColor: #116653; margin: 5,11,5,11");
        gbc.insets = new Insets(0, 0, 14, 12);
        pnlForm.add(txtTienKhachDua, datViTri(gbc, 0, 1));

        TheBoGocPanel pnlThua = taoKhungGiaTri(lblTienThua, ThemeFlatLaf.MAU_NEN_CHI_DOC, ThemeFlatLaf.MAU_VIEN);
        gbc.insets = new Insets(0, 0, 14, 0);
        pnlForm.add(pnlThua, datViTri(gbc, 1, 1));

        TheBoGocPanel pnlQuyDinh = new TheBoGocPanel(new BorderLayout(8, 0), 7,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        pnlQuyDinh.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JLabel lblQuyDinh = new JLabel("Phải thu đủ 100%, không hỗ trợ thanh toán một phần.",
                BieuTuongUtil.iconThongTin(14, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU), JLabel.LEFT);
        lblQuyDinh.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblQuyDinh.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnlQuyDinh.add(lblQuyDinh, BorderLayout.CENTER);
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 0, 0);
        pnlForm.add(pnlQuyDinh, datViTri(gbc, 0, 2));

        lblLoiTienMat.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblLoiTienMat.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        lblLoiTienMat.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        pnlNen.add(pnlForm, BorderLayout.NORTH);
        pnlNen.add(lblLoiTienMat, BorderLayout.CENTER);
        return pnlNen;
    }

    private JPanel taoTabVietQR() {
        JPanel pnlNen = new JPanel(new BorderLayout(0, 14));
        pnlNen.setBackground(Color.WHITE);
        pnlNen.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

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

    private JPanel taoThanhHanhDong() {
        JPanel pnl = new JPanel(new BorderLayout(10, 0));
        pnl.setOpaque(false);
        JPanel pnlTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlTrai.setOpaque(false);
        pnlTrai.add(btnQuayLai);
        pnlTrai.add(btnXemHoaDon);
        JPanel pnlPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlPhai.setOpaque(false);
        pnlPhai.add(btnXacNhan);
        pnl.add(pnlTrai, BorderLayout.WEST);
        pnl.add(pnlPhai, BorderLayout.EAST);
        return pnl;
    }

    private void ganSuKien() {
        txtTienKhachDua.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { capNhatTienThua(); }
            @Override public void removeUpdate(DocumentEvent e) { capNhatTienThua(); }
            @Override public void changedUpdate(DocumentEvent e) { capNhatTienThua(); }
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
        gbc.insets = new Insets(0, 0, dong == 0 ? 9 : 0, cot == 0 ? 30 : 0);
        pnl.add(pnlThongTin, gbc);
    }

    private TheBoGocPanel taoKhungGiaTri(JLabel lblGiaTri, Color mauNen, Color mauVien) {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(), 7, mauNen, mauVien);
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        lblGiaTri.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblGiaTri.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnl.add(lblGiaTri, BorderLayout.CENTER);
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

    private GridBagConstraints datViTri(GridBagConstraints mau, int cot, int dong) {
        GridBagConstraints gbc = (GridBagConstraints) mau.clone();
        gbc.gridx = cot;
        gbc.gridy = dong;
        return gbc;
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