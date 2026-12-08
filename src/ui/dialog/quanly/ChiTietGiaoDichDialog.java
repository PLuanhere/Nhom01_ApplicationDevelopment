package ui.dialog.quanly;

import dao.HoaDonDAO;
import dao.ThanhToanDAO;
import entity.HinhThucThanhToan;
import entity.TrangThaiGiaoDich;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.XemInHoaDonPanel;
import utils.DinhDangUtil;

/** Chi tiết chỉ đọc; không thực hiện thanh toán hay thay đổi chứng từ. */
public class ChiTietGiaoDichDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final ThanhToanDAO.DongGiaoDich giaoDich;
    private final JButton btnDong = ThemeFlatLaf.taoNutPhu("Đóng");
    private final JButton btnXemHoaDon = ThemeFlatLaf.taoNutChinh("Xem hóa đơn");
    private final JTextArea txaThongBao = taoVanBan("", ThemeFlatLaf.MAU_CHU_PHU);
    private boolean dangTaiHoaDon;

    public ChiTietGiaoDichDialog(Window cha, ThanhToanDAO.DongGiaoDich gd) {
        super(cha, "Chi tiết giao dịch", ModalityType.APPLICATION_MODAL);
        giaoDich = gd;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);

        JPanel pnlGoc = new JPanel(new BorderLayout(0, 12));
        pnlGoc.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlGoc.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
        JLabel lblTieuDe = new JLabel("Thông tin giao dịch · Chỉ đọc");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlGoc.add(lblTieuDe, BorderLayout.NORTH);

        JPanel pnlNoiDung = new JPanel(new GridBagLayout());
        pnlNoiDung.setOpaque(false);
        if (gd == null) {
            themThe(pnlNoiDung, taoVanBan("Không có dữ liệu giao dịch để hiển thị.",
                    ThemeFlatLaf.MAU_DO_CHU), 0);
        } else {
            boolean tinhDoanhThu = gd.hinhThuc() == HinhThucThanhToan.TIEN_MAT
                    && gd.trangThai() == TrangThaiGiaoDich.THANH_CONG;
            TheBoGocPanel pnlDoanhThu = new TheBoGocPanel(new BorderLayout(), 10,
                    tinhDoanhThu ? ThemeFlatLaf.MAU_CHINH_NHE : ThemeFlatLaf.MAU_CAM_NEN,
                    tinhDoanhThu ? ThemeFlatLaf.MAU_CHINH_VIEN : ThemeFlatLaf.MAU_CAM_VIEN);
            pnlDoanhThu.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            String thongTinDoanhThu = tinhDoanhThu
                    ? "Có tính vào doanh thu · " + DinhDangUtil.dinhDangTien(gd.soTienPhaiThu())
                            + ". Giao dịch thu tiền thành công."
                    : gd.hinhThuc() == HinhThucThanhToan.MIEN_THU
                            ? "Không tính vào doanh thu · Giao dịch miễn thu không ghi nhận doanh thu."
                            : "Không tính vào doanh thu · Giao dịch chưa được xác nhận thu tiền thành công."
                                    + " Các số tiền ghi nhận bên dưới không xác nhận đã thu tiền.";
            pnlDoanhThu.add(taoVanBan(thongTinDoanhThu,
                    tinhDoanhThu ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CAM_CHU));
            themThe(pnlNoiDung, pnlDoanhThu, 0);

            JPanel pnlChung = taoThe("Giao dịch & hóa đơn");
            themTruong(pnlChung, "Mã giao dịch", gd.maGiaoDich(), false, 1);
            themTruong(pnlChung, "Mã hóa đơn", gd.maHoaDon(), false, 2);
            themTruong(pnlChung, "Khách hàng", gd.tenKhachHang(), false, 3);
            themTruong(pnlChung, "Biển số", gd.bienSo(), false, 4);
            themTruong(pnlChung, "Hình thức", hienThiHinhThuc(gd.hinhThuc()), false, 5);
            themTruong(pnlChung, "Trạng thái", hienThiTrangThai(gd.trangThai()), false, 6);
            themThe(pnlNoiDung, pnlChung, 1);

            JPanel pnlTien = taoThe("Số tiền ghi nhận trong giao dịch");
            themTruong(pnlTien, "Số tiền phải thu", DinhDangUtil.dinhDangTien(gd.soTienPhaiThu()), true, 1);
            themTruong(pnlTien, "Tiền khách đưa (ghi nhận)", DinhDangUtil.dinhDangTien(gd.soTienKhachDua()), true, 2);
            themTruong(pnlTien, "Tiền thừa (ghi nhận)", DinhDangUtil.dinhDangTien(gd.tienThua()), true, 3);
            themThe(pnlNoiDung, pnlTien, 2);

            JPanel pnlThucHien = taoThe("Thông tin thực hiện");
            themTruong(pnlThucHien, "Người thực hiện", gd.nguoiThucHien(), false, 1);
            themTruong(pnlThucHien, "Thời điểm thanh toán",
                    DinhDangUtil.dinhDangNgayGio(gd.thoiDiemThanhToan()), false, 2);
            themThe(pnlNoiDung, pnlThucHien, 3);
        }
        JPanel pnlVungCuon = new JPanel(new BorderLayout());
        pnlVungCuon.setOpaque(false);
        pnlVungCuon.add(pnlNoiDung, BorderLayout.NORTH);
        JScrollPane scrNoiDung = new JScrollPane(pnlVungCuon);
        scrNoiDung.setBorder(BorderFactory.createEmptyBorder());
        scrNoiDung.getViewport().setBackground(ThemeFlatLaf.MAU_NEN_APP);
        scrNoiDung.getVerticalScrollBar().setUnitIncrement(16);
        pnlGoc.add(scrNoiDung, BorderLayout.CENTER);

        JPanel pnlChan = new JPanel(new BorderLayout(0, 8));
        pnlChan.setOpaque(false);
        pnlChan.add(txaThongBao, BorderLayout.CENTER);
        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnDong);
        pnlNut.add(btnXemHoaDon);
        pnlChan.add(pnlNut, BorderLayout.SOUTH);
        pnlGoc.add(pnlChan, BorderLayout.SOUTH);
        setContentPane(pnlGoc);

        btnDong.addActionListener(e -> dispose());
        btnXemHoaDon.addActionListener(e -> xemHoaDon());
        boolean coHoaDon = gd != null && gd.maHoaDon() != null && !gd.maHoaDon().isBlank();
        btnXemHoaDon.setEnabled(coHoaDon);
        if (!coHoaDon) {
            txaThongBao.setText("Không có mã hóa đơn để tra cứu.");
        }
        getRootPane().setDefaultButton(coHoaDon ? btnXemHoaDon : btnDong);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        gioiHanManHinh(this, cha, 740, 760);
    }

    private void xemHoaDon() {
        if (dangTaiHoaDon || giaoDich == null || !isShowing() || !btnXemHoaDon.isEnabled()) {
            return;
        }
        dangTaiHoaDon = true;
        btnXemHoaDon.setEnabled(false);
        btnXemHoaDon.setText("Đang tải...");
        txaThongBao.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        txaThongBao.setText("Đang đọc hóa đơn và thông tin garage...");
        Thread luong = new Thread(() -> {
            try {
                HoaDonDAO dao = new HoaDonDAO();
                var hoaDon = dao.timHoaDonTheoMa(giaoDich.maHoaDon());
                var garage = dao.layThongTinGarage();
                SwingUtilities.invokeLater(() -> {
                    if (!isDisplayable() || !isShowing()) {
                        return;
                    }
                    try {
                        if (hoaDon == null) {
                            hienThiLoi("Không tìm thấy hóa đơn " + giaoDich.maHoaDon() + ".");
                        } else {
                            txaThongBao.setText(garage == null
                                    ? "Chưa có thông tin garage. Vẫn có thể xem hóa đơn; cần bổ sung thông tin trước khi in."
                                    : "");
                            moHoaDon(hoaDon, garage);
                        }
                    } catch (RuntimeException ex) {
                        hienThiLoi("Không thể hiển thị hóa đơn: " + noiDungLoi(ex));
                    } finally {
                        khoiPhucNutXem();
                    }
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (!isDisplayable() || !isShowing()) {
                        return;
                    }
                    hienThiLoi("Không tải được hóa đơn: " + noiDungLoi(ex));
                    khoiPhucNutXem();
                });
            }
        }, "garage-quanly-xem-giao-dich-hoa-don");
        luong.setDaemon(true);
        luong.start();
    }

    private void moHoaDon(HoaDonDAO.HoaDonTomTat hoaDon, entity.ThongTinGarage garage) {
        JDialog winHoaDon = new JDialog(this, "Hóa đơn · " + hoaDon.maHoaDon(),
                ModalityType.APPLICATION_MODAL);
        winHoaDon.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        winHoaDon.getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
        winHoaDon.getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);
        try {
            XemInHoaDonPanel pnlHoaDon = new XemInHoaDonPanel(winHoaDon::dispose);
            // Giữ nguyên snapshot và VAT do DAO đọc; không tính lại số tiền tại dialog này.
            pnlHoaDon.hienThi(hoaDon, garage);
            JPanel pnlGoc = new JPanel(new BorderLayout());
            if (garage == null) {
                JTextArea txaCanhBao = taoVanBan("Chưa có thông tin garage. Vẫn có thể xem hóa đơn;"
                        + " cần bổ sung thông tin trước khi in.", ThemeFlatLaf.MAU_CAM_CHU);
                txaCanhBao.setOpaque(true);
                txaCanhBao.setBackground(ThemeFlatLaf.MAU_CAM_NEN);
                txaCanhBao.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
                pnlGoc.add(txaCanhBao, BorderLayout.NORTH);
            }
            pnlGoc.add(pnlHoaDon, BorderLayout.CENTER);
            JButton btnDongHoaDon = ThemeFlatLaf.taoNutPhu("Đóng hóa đơn");
            btnDongHoaDon.addActionListener(e -> winHoaDon.dispose());
            JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 8));
            pnlNut.setBackground(Color.WHITE);
            pnlNut.add(btnDongHoaDon);
            pnlGoc.add(pnlNut, BorderLayout.SOUTH);
            winHoaDon.setContentPane(pnlGoc);
            winHoaDon.getRootPane().setDefaultButton(btnDongHoaDon);
            winHoaDon.getRootPane().registerKeyboardAction(e -> winHoaDon.dispose(),
                    KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
            gioiHanManHinh(winHoaDon, this, 1080, 800);
            winHoaDon.setVisible(true);
        } finally {
            winHoaDon.dispose();
        }
    }

    private void khoiPhucNutXem() {
        dangTaiHoaDon = false;
        if (isDisplayable()) {
            btnXemHoaDon.setText("Xem hóa đơn");
            btnXemHoaDon.setEnabled(true);
        }
    }

    private void hienThiLoi(String thongBao) {
        txaThongBao.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        txaThongBao.setText(thongBao);
    }

    private static String noiDungLoi(Exception ex) {
        return ex.getMessage() == null || ex.getMessage().isBlank()
                ? "Vui lòng thử lại sau." : ex.getMessage();
    }

    private static JPanel taoThe(String tieuDe) {
        TheBoGocPanel pnlThe = new TheBoGocPanel(new GridBagLayout(), 10,
                ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnlThe.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 8, 0);
        JLabel lblTieuDe = new JLabel(tieuDe);
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlThe.add(lblTieuDe, gbc);
        return pnlThe;
    }

    private static void themTruong(JPanel pnlThe, String nhan, String giaTri, boolean tien, int dong) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = dong;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(5, 0, 5, 12);
        JLabel lblNhan = new JLabel(nhan);
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlThe.add(lblNhan, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 0, 5, 0);
        String hienThi = giaTri == null || giaTri.isBlank() ? "—" : giaTri;
        if (tien) {
            JTextField txtTien = new JTextField(hienThi);
            txtTien.setEditable(false);
            txtTien.setBorder(BorderFactory.createEmptyBorder());
            txtTien.setOpaque(false);
            txtTien.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            txtTien.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            txtTien.setHorizontalAlignment(SwingConstants.RIGHT);
            txtTien.setMinimumSize(new Dimension(0, txtTien.getPreferredSize().height));
            pnlThe.add(txtTien, gbc);
        } else {
            pnlThe.add(taoVanBan(hienThi, ThemeFlatLaf.MAU_CHU_CHINH), gbc);
        }
    }

    private static JTextArea taoVanBan(String noiDung, Color mau) {
        JTextArea txa = new JTextArea(noiDung);
        txa.setEditable(false);
        txa.setFocusable(false);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        txa.setOpaque(false);
        txa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txa.setForeground(mau);
        txa.setBorder(BorderFactory.createEmptyBorder());
        return txa;
    }

    private static void themThe(JPanel pnl, JComponent the, int dong) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = dong;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 10, 0);
        pnl.add(the, gbc);
    }

    private static String hienThiHinhThuc(HinhThucThanhToan hinhThuc) {
        if (hinhThuc == null) {
            return "Chưa rõ";
        }
        return hinhThuc == HinhThucThanhToan.TIEN_MAT ? "Thu tiền" : "Miễn thu";
    }

    private static String hienThiTrangThai(TrangThaiGiaoDich trangThai) {
        if (trangThai == null) {
            return "Chưa rõ";
        }
        return switch (trangThai) {
            case CHO_XAC_NHAN -> "Chờ xác nhận";
            case THANH_CONG -> "Thành công";
            case THAT_BAI -> "Thất bại";
        };
    }

    private static void gioiHanManHinh(JDialog win, Window cha, int rong, int cao) {
        Rectangle vung = new Rectangle(win.getGraphicsConfiguration().getBounds());
        Insets le = Toolkit.getDefaultToolkit().getScreenInsets(win.getGraphicsConfiguration());
        vung.x += le.left;
        vung.y += le.top;
        vung.width -= le.left + le.right;
        vung.height -= le.top + le.bottom;
        int rongToiDa = Math.max(1, vung.width - 24);
        int caoToiDa = Math.max(1, vung.height - 24);
        win.setMinimumSize(new Dimension(Math.min(480, rongToiDa), Math.min(320, caoToiDa)));
        win.setSize(Math.min(rong, rongToiDa), Math.min(cao, caoToiDa));
        win.setLocationRelativeTo(cha);
        win.setLocation(Math.max(vung.x, Math.min(win.getX(), vung.x + vung.width - win.getWidth())),
                Math.max(vung.y, Math.min(win.getY(), vung.y + vung.height - win.getHeight())));
    }
}