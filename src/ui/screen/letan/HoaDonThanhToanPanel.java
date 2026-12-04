package ui.screen.letan;

import com.formdev.flatlaf.FlatClientProperties;
import dao.HoaDonDAO;
import dao.HoaDonDAO.HoaDonTomTat;
import dao.HoaDonDAO.HoSoLapHoaDon;
import dao.HoaDonDAO.TrangHoSo;
import entity.DuLieuChiTietHoaDon;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import session.SessionNguoiDung;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;
import utils.DinhDangUtil;

/** Màn 01.7–01.9: danh sách hồ sơ đã nghiệm thu để lập hóa đơn và thu tiền. */
public class HoaDonThanhToanPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String THE_DANH_SACH = "DANH_SACH";
    private static final String THE_THANH_TOAN = "THANH_TOAN";
    private static final String THE_XEM_HOA_DON = "XEM_HOA_DON";
    private static final double[] DO_RONG_COT = {170, 235, 190, 175, 150, 165};

    private final transient HoaDonDAO hoaDonDAO = new HoaDonDAO();
    private final transient Runnable suKienDuLieuThayDoi;
    private final CardLayout boCucThe;
    private final ThanhToanPanel pnlThanhToan;
    private final XemInHoaDonPanel pnlXemHoaDon;
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem(
            "Tìm mã phiếu, khách hàng, số điện thoại hoặc biển số...", 30);
    private final JPanel pnlDong = taoCotDoc();
    private final PhanTrangPanel phanTrang = new PhanTrangPanel(13);
    private final Timer henTimKiem;

    private int lanYeuCau;
    private int trangYeuCau = 1;
    private boolean dangTai;

    public HoaDonThanhToanPanel() {
        this(() -> { });
    }

    public HoaDonThanhToanPanel(Runnable suKienDuLieuThayDoi) {
        super(new CardLayout());
        this.suKienDuLieuThayDoi = suKienDuLieuThayDoi == null ? () -> { } : suKienDuLieuThayDoi;
        this.boCucThe = (CardLayout) getLayout();
        setBackground(Color.WHITE);
        henTimKiem = new Timer(250, e -> lamMoi(1));
        henTimKiem.setRepeats(false);
        pnlThanhToan = new ThanhToanPanel(new ThanhToanPanel.SuKienThanhToan() {
            @Override
            public void khiQuayLai() {
                moDanhSach();
            }

            @Override
            public void khiXemHoaDon(String maHoaDon) {
                moHoaDonDaLap(maHoaDon, null);
            }

            @Override
            public void khiThanhToanThanhCong(String maHoaDon, dao.ThanhToanDAO.KetQuaThanhToan ketQua) {
                lamMoi(phanTrang.getTrangHienTai());
                HoaDonThanhToanPanel.this.suKienDuLieuThayDoi.run();
                moHoaDonDaLap(maHoaDon, null);
            }
        });
        pnlXemHoaDon = new XemInHoaDonPanel(this::moDanhSach);
        add(taoNoiDung(), THE_DANH_SACH);
        add(pnlThanhToan, THE_THANH_TOAN);
        add(pnlXemHoaDon, THE_XEM_HOA_DON);
        boCucThe.show(this, THE_DANH_SACH);
    }

    private JPanel taoNoiDung() {
        JPanel pnlTrang = new JPanel(new BorderLayout(0, 14));
        pnlTrang.setBackground(Color.WHITE);
        pnlTrang.setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));

        JPanel pnlDauTrang = new JPanel(new BorderLayout(0, 12));
        pnlDauTrang.setOpaque(false);
        pnlDauTrang.add(taoTieuDe(), BorderLayout.NORTH);
        pnlDauTrang.add(taoBannerHuongDan(), BorderLayout.CENTER);

        pnlTrang.add(pnlDauTrang, BorderLayout.NORTH);
        pnlTrang.add(taoKhungDanhSach(), BorderLayout.CENTER);
        return pnlTrang;
    }

    private JPanel taoTieuDe() {
        JPanel pnlTieuDe = new JPanel(new BorderLayout(0, 3));
        pnlTieuDe.setOpaque(false);
        JLabel lblTieuDe = new JLabel("Hóa đơn & thanh toán");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel("Lập hóa đơn cho hồ sơ đã nghiệm thu và theo dõi trạng thái thanh toán.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTieuDe.add(lblTieuDe, BorderLayout.NORTH);
        pnlTieuDe.add(lblMoTa, BorderLayout.SOUTH);
        return pnlTieuDe;
    }

    private JPanel taoBannerHuongDan() {
        TheBoGocPanel pnlBanner = new TheBoGocPanel(new BorderLayout(8, 0), 6,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        pnlBanner.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        JLabel lblHuongDan = new JLabel(
                "Chi phí được tự động tổng hợp từ công sửa chữa đã nghiệm thu, vật tư thực dùng và phát sinh được duyệt. "
                        + "Hóa đơn sau khi lập không thể thêm, sửa hoặc xóa.",
                BieuTuongUtil.iconThongTin(15, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU), JLabel.LEFT);
        lblHuongDan.setIconTextGap(8);
        lblHuongDan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblHuongDan.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        pnlBanner.add(lblHuongDan, BorderLayout.CENTER);
        return pnlBanner;
    }

    private JPanel taoKhungDanhSach() {
        TheBoGocPanel pnlKhung = new TheBoGocPanel(new BorderLayout(), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        pnlKhung.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));

        JPanel pnlLoc = taoThanhLoc();
        pnlLoc.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        pnlKhung.add(pnlLoc, BorderLayout.NORTH);

        JPanel pnlVungBang = new JPanel(new BorderLayout());
        pnlVungBang.setBackground(Color.WHITE);
        pnlVungBang.add(taoDauBang(), BorderLayout.NORTH);

        JPanel pnlNenDong = new JPanel(new BorderLayout());
        pnlNenDong.setBackground(Color.WHITE);
        pnlNenDong.add(pnlDong, BorderLayout.NORTH);
        JScrollPane scrBang = new JScrollPane(pnlNenDong,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrBang.setBorder(BorderFactory.createEmptyBorder());
        scrBang.getViewport().setBackground(Color.WHITE);
        scrBang.getVerticalScrollBar().setUnitIncrement(16);
        pnlVungBang.add(scrBang, BorderLayout.CENTER);
        pnlKhung.add(pnlVungBang, BorderLayout.CENTER);

        phanTrang.datSuKienChuyenTrang(this::lamMoi);
        phanTrang.capNhatDuLieu(1, 0);
        pnlKhung.add(phanTrang, BorderLayout.SOUTH);
        themDongThongTin("Đang tải danh sách hồ sơ…");
        return pnlKhung;
    }

    private JPanel taoThanhLoc() {
        JPanel pnlLoc = new JPanel(new BorderLayout(12, 0));
        pnlLoc.setOpaque(false);
        txtTim.setPreferredSize(new Dimension(390, 34));
        txtTim.setMinimumSize(new Dimension(260, 34));
        txtTim.setMaximumSize(new Dimension(500, 34));
        txtTim.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; focusWidth: 0; borderColor: #D1DFDC; focusedBorderColor: #9CD8BC; margin: 4,10,4,10");
        txtTim.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                lenLichTimKiem();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                lenLichTimKiem();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                lenLichTimKiem();
            }
        });
        pnlLoc.add(txtTim, BorderLayout.WEST);

        NhanBoGocLabel lblGioiHan = ThemeFlatLaf.taoNhanTrangThai(
                "10 hồ sơ / trang · Phân trang SQL", ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH);
        JPanel pnlNhan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 3));
        pnlNhan.setOpaque(false);
        pnlNhan.add(lblGioiHan);
        pnlLoc.add(pnlNhan, BorderLayout.EAST);
        return pnlLoc;
    }

    private JPanel taoDauBang() {
        JPanel pnlDau = taoDongBang(new Color(0xE8EFED), 34, false);
        String[] tenCot = {"PHIẾU SỬA CHỮA", "KHÁCH HÀNG", "XE", "HOÀN TẤT NGHIỆM THU", "TRẠNG THÁI", "THAO TÁC"};
        for (int i = 0; i < tenCot.length; i++) {
            themCot(pnlDau, taoNhan(tenCot[i], Font.BOLD, ThemeFlatLaf.MAU_CHU_PHU), i);
        }
        return pnlDau;
    }

    private JPanel taoDongHoSo(HoSoLapHoaDon hoSo, boolean keDuoi) {
        JPanel pnlDongHoSo = taoDongBang(Color.WHITE, 58, keDuoi);

        JPanel pnlMa = taoCotDoc();
        pnlMa.add(taoNhan(hoSo.maPhieuSC(), Font.BOLD, ThemeFlatLaf.MAU_CHU_CHINH));
        JLabel lblMaTiepNhan = taoNhan(hoSo.maPhieuTiepNhan(), Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU);
        lblMaTiepNhan.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        pnlMa.add(Box.createVerticalStrut(3));
        pnlMa.add(lblMaTiepNhan);
        themCot(pnlDongHoSo, pnlMa, 0);

        JPanel pnlKhach = taoCotDoc();
        pnlKhach.add(taoNhan(hoSo.tenKhachHang(), Font.BOLD, ThemeFlatLaf.MAU_CHU_CHINH));
        JLabel lblSoDienThoai = taoNhan(hoSo.soDienThoai(), Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU);
        lblSoDienThoai.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        pnlKhach.add(Box.createVerticalStrut(3));
        pnlKhach.add(lblSoDienThoai);
        themCot(pnlDongHoSo, pnlKhach, 1);

        JPanel pnlXe = taoCotDoc();
        pnlXe.add(taoNhan(hoSo.bienSo(), Font.BOLD, ThemeFlatLaf.MAU_CHU_CHINH));
        JLabel lblTenXe = taoNhan(hoSo.tenXe(), Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU);
        lblTenXe.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        pnlXe.add(Box.createVerticalStrut(3));
        pnlXe.add(lblTenXe);
        themCot(pnlDongHoSo, pnlXe, 2);

        themCot(pnlDongHoSo, taoNhan(DinhDangUtil.dinhDangNgayGio(hoSo.thoiDiemHoanTat()),
                Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU), 3);

        JPanel pnlTrangThai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlTrangThai.setOpaque(false);
        pnlTrangThai.add(taoNhanTrangThai(hoSo));
        themCot(pnlDongHoSo, pnlTrangThai, 4);

        JButton btnThaoTac = taoNutThaoTac(hoSo);
        btnThaoTac.putClientProperty(FlatClientProperties.STYLE,
                "arc: 9; margin: 6,12,6,12; borderColor: #D1DFDC");
        JPanel pnlThaoTac = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlThaoTac.setOpaque(false);
        pnlThaoTac.add(btnThaoTac);
        themCot(pnlDongHoSo, pnlThaoTac, 5);
        return pnlDongHoSo;
    }

    private NhanBoGocLabel taoNhanTrangThai(HoSoLapHoaDon hoSo) {
        if (!hoSo.daCoHoaDon()) {
            return ThemeFlatLaf.taoNhanTrangThai("Sẵn sàng lập", ThemeFlatLaf.MAU_CHINH_NHE,
                    ThemeFlatLaf.MAU_CHINH);
        }
        if ("CHO_THANH_TOAN".equals(hoSo.trangThaiHoaDon())) {
            return ThemeFlatLaf.taoNhanTrangThai("Chờ thanh toán", ThemeFlatLaf.MAU_CAM_NEN,
                    ThemeFlatLaf.MAU_CAM_CHU);
        }
        if ("MIEN_THU_0D".equals(hoSo.trangThaiHoaDon())) {
            return ThemeFlatLaf.taoNhanTrangThai("Miễn thu 0 đ", ThemeFlatLaf.MAU_NEN_CHI_DOC,
                    ThemeFlatLaf.MAU_CHU_PHU);
        }
        return ThemeFlatLaf.taoNhanTrangThai("Đã thanh toán", ThemeFlatLaf.MAU_CHINH_NHE,
                ThemeFlatLaf.MAU_CHINH);
    }

    private JButton taoNutThaoTac(HoSoLapHoaDon hoSo) {
        if (!hoSo.daCoHoaDon()) {
            JButton btnLapHoaDon = ThemeFlatLaf.taoNutChinh("Lập hóa đơn");
            btnLapHoaDon.addActionListener(e -> moXemTruocVaLapHoaDon(hoSo, btnLapHoaDon));
            return btnLapHoaDon;
        }
        if ("CHO_THANH_TOAN".equals(hoSo.trangThaiHoaDon())) {
            JButton btnThanhToan = ThemeFlatLaf.taoNutChinh("Thanh toán");
            btnThanhToan.addActionListener(e -> moThanhToan(hoSo.maHoaDon(), btnThanhToan));
            return btnThanhToan;
        }
        JButton btnXemHoaDon = ThemeFlatLaf.taoNutPhu("Xem hóa đơn");
        btnXemHoaDon.addActionListener(e -> moHoaDonDaLap(hoSo.maHoaDon(), btnXemHoaDon));
        return btnXemHoaDon;
    }

    public void moDanhSach() {
        boCucThe.show(this, THE_DANH_SACH);
        lamMoi(phanTrang.getTrangHienTai());
    }

    private void lenLichTimKiem() {
        lanYeuCau++;
        trangYeuCau = 1;
        henTimKiem.restart();
    }

    private void lamMoi(int trang) {
        henTimKiem.stop();
        trangYeuCau = trang;
        lanYeuCau++;
        if (!dangTai) {
            taiTrang();
        }
    }

    private void taiTrang() {
        dangTai = true;
        int lan = lanYeuCau;
        int trang = trangYeuCau;
        String tuKhoa = txtTim.getText().trim();
        themDongThongTin("Đang tải danh sách hồ sơ…");
        Thread luong = new Thread(() -> {
            try {
                TrangHoSo ketQua = hoaDonDAO.layTrangHoSoChoLap(tuKhoa, trang);
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanYeuCau) {
                        hienTrang(ketQua);
                    }
                    ketThucTaiTrang(lan);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanYeuCau) {
                        themDongThongTin("Không tải được danh sách hóa đơn.");
                        pnlDong.setToolTipText(ex.getMessage());
                        phanTrang.capNhatDuLieu(1, 0);
                    }
                    ketThucTaiTrang(lan);
                });
            }
        }, "garage-hoa-don-danh-sach");
        luong.setDaemon(true);
        luong.start();
    }

    private void ketThucTaiTrang(int lan) {
        dangTai = false;
        if (lan != lanYeuCau && !henTimKiem.isRunning()) {
            taiTrang();
        }
    }

    private void hienTrang(TrangHoSo trang) {
        pnlDong.removeAll();
        pnlDong.setToolTipText(null);
        List<HoSoLapHoaDon> danhSach = trang.danhSach();
        for (int i = 0; i < danhSach.size(); i++) {
            pnlDong.add(taoDongHoSo(danhSach.get(i), i < danhSach.size() - 1));
        }
        if (danhSach.isEmpty()) {
            themDongThongTin("Không có hồ sơ phù hợp để lập hóa đơn.");
        }
        phanTrang.capNhatDuLieu(trang.trang(), trang.tongBanGhi());
        pnlDong.revalidate();
        pnlDong.repaint();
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
                SwingUtilities.invokeLater(() -> xacNhanLapHoaDon(hoSo, btnLapHoaDon, xemTruoc));
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                        "Không tải được chi phí thực tế: " + ex.getMessage(),
                        "Hóa đơn & thanh toán", JOptionPane.ERROR_MESSAGE));
                SwingUtilities.invokeLater(() -> khoiPhucNut(btnLapHoaDon, "Lập hóa đơn"));
            }
        }, "garage-xem-truoc-hoa-don");
        luong.setDaemon(true);
        luong.start();
    }

    private void xacNhanLapHoaDon(HoSoLapHoaDon hoSo, JButton btnLapHoaDon, String xemTruoc) {
        int chon = JOptionPane.showConfirmDialog(this, xemTruoc, "Xác nhận lập hóa đơn bất biến",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (chon != JOptionPane.YES_OPTION) {
            khoiPhucNut(btnLapHoaDon, "Lập hóa đơn");
            return;
        }
        btnLapHoaDon.setText("Đang lập...");
        Thread luong = new Thread(() -> {
            try {
                String maHoaDon = hoaDonDAO.lapHoaDonChinh(hoSo.maPhieuSC(), SessionNguoiDung.getMaNhanVien());
                SwingUtilities.invokeLater(() -> {
                    lamMoi(phanTrang.getTrangHienTai());
                    suKienDuLieuThayDoi.run();
                    moThanhToan(maHoaDon, null);
                });
            } catch (SQLException | IllegalArgumentException ex) {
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
        if (btnThanhToan != null) {
            btnThanhToan.setEnabled(false);
            btnThanhToan.setText("Đang tải...");
        }
        Thread luong = new Thread(() -> {
            try {
                HoaDonTomTat hoaDon = hoaDonDAO.timHoaDonTheoMa(maHoaDon);
                var thongTinGarage = hoaDonDAO.layThongTinGarage();
                SwingUtilities.invokeLater(() -> {
                    if (hoaDon == null) {
                        JOptionPane.showMessageDialog(this, "Không tìm thấy hóa đơn " + maHoaDon + ".",
                                "Thanh toán", JOptionPane.WARNING_MESSAGE);
                        khoiPhucNutThanhToan(btnThanhToan);
                        return;
                    }
                    if (!"CHO_THANH_TOAN".equals(hoaDon.trangThai())) {
                        JOptionPane.showMessageDialog(this, "Hóa đơn không còn ở trạng thái chờ thanh toán.",
                                "Thanh toán", JOptionPane.WARNING_MESSAGE);
                        lamMoi(phanTrang.getTrangHienTai());
                        khoiPhucNutThanhToan(btnThanhToan);
                        return;
                    }
                    pnlThanhToan.hienThi(hoaDon, thongTinGarage);
                    boCucThe.show(this, THE_THANH_TOAN);
                    khoiPhucNutThanhToan(btnThanhToan);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Không tải được thông tin thanh toán: " + ex.getMessage(),
                            "Thanh toán", JOptionPane.ERROR_MESSAGE);
                    khoiPhucNutThanhToan(btnThanhToan);
                });
            }
        }, "garage-mo-thanh-toan");
        luong.setDaemon(true);
        luong.start();
    }

    private void moHoaDonDaLap(String maHoaDon, JButton btnXemHoaDon) {
        if (btnXemHoaDon != null) {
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
        return taoNoiDungChiTiet("Phiếu sửa chữa: " + hoSo.maPhieuSC()
                + "\nKhách hàng: " + hoSo.tenKhachHang()
                + "\nXe: " + hoSo.bienSo() + " · " + hoSo.tenXe(), chiTiet);
    }

    private String taoNoiDungChiTiet(String thongTinDau, List<DuLieuChiTietHoaDon> chiTiet) {
        long tongTien = 0;
        StringBuilder noiDung = new StringBuilder(thongTinDau).append("\n\n");
        for (DuLieuChiTietHoaDon dong : chiTiet) {
            long thanhTien = Math.round(dong.soLuong() * dong.donGia());
            tongTien += thanhTien;
            noiDung.append("• ").append(dong.tenHangMuc()).append(" — ")
                    .append(DinhDangUtil.dinhDangSoLuong(dong.soLuong())).append(' ')
                    .append(dong.donViTinh()).append(" × ")
                    .append(DinhDangUtil.dinhDangTien(dong.donGia())).append(" = ")
                    .append(DinhDangUtil.dinhDangTien(thanhTien)).append('\n');
        }
        noiDung.append("\nTỔNG TIỀN: ").append(DinhDangUtil.dinhDangTien(tongTien));
        return noiDung.toString();
    }

    private void khoiPhucNut(JButton btn, String noiDung) {
        btn.setText(noiDung);
        btn.setEnabled(true);
    }

    private void khoiPhucNutThanhToan(JButton btnThanhToan) {
        if (btnThanhToan != null) {
            khoiPhucNut(btnThanhToan, "Thanh toán");
        }
    }

    private JPanel taoDongBang(Color mauNen, int chieuCao, boolean keDuoi) {
        JPanel pnlDongBang = new JPanel(new GridBagLayout());
        pnlDongBang.setBackground(mauNen);
        pnlDongBang.setOpaque(true);
        pnlDongBang.setPreferredSize(new Dimension(1, chieuCao));
        pnlDongBang.setMaximumSize(new Dimension(Integer.MAX_VALUE, chieuCao));
        if (keDuoi) {
            pnlDongBang.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN));
        }
        return pnlDongBang;
    }

    private void themCot(JPanel pnlDongBang, java.awt.Component noiDung, int viTri) {
        JPanel pnlCot = new JPanel(new BorderLayout());
        pnlCot.setOpaque(false);
        pnlCot.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        pnlCot.add(noiDung, BorderLayout.CENTER);
        GridBagConstraints rangBuoc = new GridBagConstraints();
        rangBuoc.gridx = viTri;
        rangBuoc.gridy = 0;
        rangBuoc.weightx = DO_RONG_COT[viTri];
        rangBuoc.weighty = 1;
        rangBuoc.fill = GridBagConstraints.BOTH;
        pnlDongBang.add(pnlCot, rangBuoc);
    }

    private void themDongThongTin(String noiDung) {
        pnlDong.removeAll();
        JPanel pnlThongTin = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 15));
        pnlThongTin.setOpaque(false);
        JLabel lblThongTin = taoNhan(noiDung, Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU);
        pnlThongTin.add(lblThongTin);
        pnlDong.add(pnlThongTin);
        pnlDong.revalidate();
        pnlDong.repaint();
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