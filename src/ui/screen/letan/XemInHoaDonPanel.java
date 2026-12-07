package ui.screen.letan;

import dao.HoaDonDAO.HoaDonTomTat;
import entity.DuLieuChiTietHoaDon;
import entity.ThongTinGarage;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.letan.InHoaDonDialog;
import utils.DinhDangUtil;

/** Chi tiết hóa đơn chỉ đọc; bản xem trước và tùy chỉnh in nằm trong dialog riêng. */
public class XemInHoaDonPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int RONG_BANG_CHI_TIET = 800;
    private static final double[] TY_LE_COT_CHI_TIET = {0.06, 0.38, 0.09, 0.08, 0.18, 0.21};
    private static final int[] CAN_COT_CHI_TIET = {
            SwingConstants.CENTER,
            SwingConstants.LEFT,
            SwingConstants.CENTER,
            SwingConstants.RIGHT,
            SwingConstants.RIGHT,
            SwingConstants.RIGHT
    };

    private final transient Runnable suKienQuayLai;
    private final JPanel pnlVungHoaDon = new JPanel(new BorderLayout());
    private final JButton btnQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại");
    private final JButton btnInHoaDon = ThemeFlatLaf.taoNutChinh("In hóa đơn");

    private HoaDonTomTat hoaDon;
    private ThongTinGarage thongTinGarage;

    public XemInHoaDonPanel(Runnable suKienQuayLai) {
        super(new BorderLayout());
        this.suKienQuayLai = suKienQuayLai == null ? () -> { } : suKienQuayLai;
        setBackground(Color.WHITE);
        add(taoNoiDung(), BorderLayout.CENTER);
        btnQuayLai.addActionListener(e -> this.suKienQuayLai.run());
        btnInHoaDon.addActionListener(e -> inHoaDon());
        capNhatNutIn();
    }

    public void hienThi(HoaDonTomTat hoaDonMoi, ThongTinGarage thongTinGarageMoi) {
        hoaDon = hoaDonMoi;
        thongTinGarage = thongTinGarageMoi;
        pnlVungHoaDon.removeAll();
        if (hoaDon != null) {
            pnlVungHoaDon.add(taoChiTietHoaDon(), BorderLayout.NORTH);
        }
        pnlVungHoaDon.revalidate();
        pnlVungHoaDon.repaint();
        capNhatNutIn();
    }

    private JPanel taoNoiDung() {
        JPanel pnlTrang = new JPanel(new BorderLayout(0, 14));
        pnlTrang.setBackground(Color.WHITE);
        pnlTrang.setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));

        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setOpaque(false);
        JPanel pnlTieuDe = new JPanel();
        pnlTieuDe.setLayout(new BoxLayout(pnlTieuDe, BoxLayout.Y_AXIS));
        pnlTieuDe.setOpaque(false);
        JLabel lblTieuDe = new JLabel("Chi tiết hóa đơn");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblMoTa = new JLabel("Chứng từ chỉ đọc từ snapshot tại thời điểm lập hóa đơn.");
        lblMoTa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        lblMoTa.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnlTieuDe.add(lblTieuDe);
        pnlTieuDe.add(Box.createVerticalStrut(3));
        pnlTieuDe.add(lblMoTa);
        pnlDau.add(pnlTieuDe, BorderLayout.WEST);
        pnlDau.add(btnQuayLai, BorderLayout.EAST);
        pnlTrang.add(pnlDau, BorderLayout.NORTH);

        pnlVungHoaDon.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        JScrollPane scrHoaDon = new JScrollPane(pnlVungHoaDon,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrHoaDon.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN));
        scrHoaDon.getViewport().setBackground(ThemeFlatLaf.MAU_NEN_APP);
        scrHoaDon.getVerticalScrollBar().setUnitIncrement(16);
        pnlTrang.add(scrHoaDon, BorderLayout.CENTER);

        JPanel pnlNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNut.setOpaque(false);
        pnlNut.add(btnInHoaDon);
        pnlTrang.add(pnlNut, BorderLayout.SOUTH);
        return pnlTrang;
    }

    private JPanel taoChiTietHoaDon() {
        JPanel pnl = new JPanel(new BorderLayout(0, 18));
        pnl.setBackground(Color.WHITE);
        pnl.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel pnlDau = new JPanel(new BorderLayout(16, 0));
        pnlDau.setOpaque(false);
        JLabel lblMa = new JLabel("Hóa đơn " + hoaDon.maHoaDon());
        lblMa.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        lblMa.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlDau.add(lblMa, BorderLayout.CENTER);
        pnlDau.add(taoBadgeTrangThai(), BorderLayout.EAST);
        pnl.add(pnlDau, BorderLayout.NORTH);
        pnl.add(taoThanChungTu(), BorderLayout.CENTER);
        pnl.add(taoChanChungTu(), BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel taoThanChungTu() {
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setOpaque(false);
        JPanel pnlThongTin = taoThongTinHoaDon();
        pnlThongTin.setAlignmentX(LEFT_ALIGNMENT);
        pnl.add(pnlThongTin);
        Component khoangCach = Box.createVerticalStrut(16);
        if (khoangCach instanceof javax.swing.JComponent jComponent) {
            jComponent.setAlignmentX(LEFT_ALIGNMENT);
        }
        pnl.add(khoangCach);
        pnl.add(taoKhungBangChiTiet());
        return pnl;
    }

    private JPanel taoKhungBangChiTiet() {
        JPanel pnl = new JPanel(new BorderLayout());
        pnl.setOpaque(false);
        pnl.setAlignmentX(LEFT_ALIGNMENT);
        JPanel pnlBang = taoBangChiTiet();
        int chieuCao = pnlBang.getPreferredSize().height;
        Dimension kichThuoc = new Dimension(RONG_BANG_CHI_TIET, chieuCao);
        pnl.setMinimumSize(new Dimension(0, chieuCao));
        pnl.setPreferredSize(kichThuoc);
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, chieuCao));
        pnl.add(pnlBang, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel taoThongTinHoaDon() {
        TheBoGocPanel pnl = new TheBoGocPanel(new GridBagLayout(), 5,
                ThemeFlatLaf.MAU_NEN_THE_MOI, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        themDongThongTin(pnl, "Phiếu sửa chữa", hoaDon.maPhieuSC(), 0, 0);
        themDongThongTin(pnl, "Loại hóa đơn", hienThiLoaiHoaDon(), 1, 0);
        themDongThongTin(pnl, "Khách hàng", hoaDon.tenKhachHang(), 0, 1);
        themDongThongTin(pnl, "Số điện thoại", hoaDon.soDienThoai(), 1, 1);
        themDongThongTin(pnl, "Biển số", hoaDon.bienSo(), 0, 2);
        themDongThongTin(pnl, "Xe", hoaDon.tenXe(), 1, 2);
        themDongThongTin(pnl, "Người lập", hoaDon.nguoiLap(), 0, 3);
        themDongThongTin(pnl, "Thời điểm lập", DinhDangUtil.dinhDangNgayGio(hoaDon.thoiDiemLap()), 1, 3);
        if (hoaDon.maHoaDonGoc() != null && !hoaDon.maHoaDonGoc().isBlank()) {
            themDongThongTin(pnl, "Hóa đơn gốc", hoaDon.maHoaDonGoc(), 0, 4);
        }
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, pnl.getPreferredSize().height));
        return pnl;
    }

    private JPanel taoBangChiTiet() {
        JPanel pnl = new JPanel(new GridBagLayout());
        pnl.setOpaque(false);
        pnl.setAlignmentX(LEFT_ALIGNMENT);
        pnl.setMinimumSize(new Dimension(0, 0));
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        int dongBang = 0;
        themDongChiTiet(pnl, dongBang++,
                new String[] {"STT", "HẠNG MỤC", "ĐVT", "SL", "ĐƠN GIÁ", "THÀNH TIỀN"},
                true, false);
        int stt = 1;
        for (DuLieuChiTietHoaDon dong : hoaDon.chiTiet()) {
            long thanhTien = dong.getThanhTien();
            themDongChiTiet(pnl, dongBang++, new String[] {
                    String.valueOf(stt++),
                    dong.tenHangMuc() + (hoaDon.chiTiet().stream().noneMatch(d -> d.thueSuatVAT() != 0) ? "" : "\nVAT "
                            + entity.TinhTienVAT.dinhDangThueSuat(dong.thueSuatVAT())
                            + "%: " + DinhDangUtil.dinhDangTien(dong.getTienVAT())),
                    dong.donViTinh(),
                    DinhDangUtil.dinhDangSoLuong(dong.soLuong()),
                    DinhDangUtil.dinhDangTien(dong.donGia()),
                    DinhDangUtil.dinhDangTien(thanhTien)
            }, false, true);
        }
        if (hoaDon.chiTiet().isEmpty()) {
            themDongChiTiet(pnl, dongBang,
                    new String[] {"", "Không có dòng chi tiết", "", "", "", ""},
                    false, true);
        }
        return pnl;
    }

    private void themDongChiTiet(JPanel pnlBang, int dong, String[] giaTri,
                                 boolean dauBang, boolean keDuoi) {
        int chieuCao = dauBang ? 34 : 38;
        if (!dauBang) {
            JTextArea txa = taoVanBanChiTiet(giaTri[1]);
            txa.setSize(Math.max(30, (int) (RONG_BANG_CHI_TIET * TY_LE_COT_CHI_TIET[1]) - 14),
                    Short.MAX_VALUE);
            chieuCao = Math.max(chieuCao, txa.getPreferredSize().height + 12);
        }
        for (int i = 0; i < giaTri.length; i++) {
            JLabel lbl = new JLabel(giaTri[i] == null ? "—" : giaTri[i], CAN_COT_CHI_TIET[i]);
            lbl.setToolTipText(giaTri[i]);
            lbl.setFont(dauBang ? ThemeFlatLaf.FONT_CHU_NHO_DAM : ThemeFlatLaf.FONT_CHU_NHO);
            lbl.setForeground(dauBang ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_CHU_CHINH);
            JPanel pnlO = new JPanel(new BorderLayout());
            pnlO.setBackground(dauBang ? ThemeFlatLaf.MAU_NEN_CHI_DOC : Color.WHITE);
            pnlO.setOpaque(true);
            pnlO.setBorder(keDuoi
                    ? BorderFactory.createCompoundBorder(
                            new VienNgangDongHoaDon(),
                            BorderFactory.createEmptyBorder(5, 7, 5, 7))
                    : BorderFactory.createEmptyBorder(5, 7, 5, 7));
            pnlO.add(!dauBang && i == 1 ? taoVanBanChiTiet(giaTri[i]) : lbl,
                    BorderLayout.CENTER);
            pnlO.setMinimumSize(new Dimension(0, chieuCao));
            pnlO.setPreferredSize(new Dimension(0, chieuCao));

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = i;
            gbc.gridy = dong;
            gbc.weightx = TY_LE_COT_CHI_TIET[i];
            gbc.weighty = 0;
            gbc.fill = GridBagConstraints.BOTH;
            gbc.anchor = GridBagConstraints.CENTER;
            pnlBang.add(pnlO, gbc);
        }
    }

    private JTextArea taoVanBanChiTiet(String giaTri) {
        JTextArea txa = new JTextArea(giaTriHienThi(giaTri));
        txa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        txa.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        txa.setEditable(false);
        txa.setLineWrap(true);
        txa.setWrapStyleWord(true);
        txa.setOpaque(false);
        txa.setBorder(null);
        return txa;
    }

    private JPanel taoChanChungTu() {
        JPanel pnl = new JPanel(new BorderLayout(15, 0));
        pnl.setOpaque(false);
        JLabel lblGhiChu = new JLabel(hoaDon.chiTiet().stream().allMatch(d -> d.thueSuatVAT() == 0)
                ? "Snapshot chỉ đọc — VAT mỗi dòng: 0%."
                : "<html>Snapshot chỉ đọc.<br>Đơn giá chưa VAT; thành tiền gồm VAT.</html>");
        lblGhiChu.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        lblGhiChu.setForeground(ThemeFlatLaf.MAU_CHU_PHU);

        JPanel pnlTong = new JPanel(new BorderLayout(20, 0));
        pnlTong.setOpaque(false);
        JLabel lblNhan = new JLabel("TỔNG CỘNG");
        lblNhan.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        JLabel lblTong = new JLabel(DinhDangUtil.dinhDangTien(hoaDon.tongTien()), SwingConstants.RIGHT);
        lblTong.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 19));
        lblTong.setForeground(ThemeFlatLaf.MAU_CHINH);
        pnlTong.add(lblNhan, BorderLayout.WEST);
        pnlTong.add(lblTong, BorderLayout.EAST);
        JLabel lblThue = new JLabel("<html>Trước thuế: "
                + DinhDangUtil.dinhDangTien(hoaDon.tongTienTruocThue())
                + "<br>Tiền VAT: " + DinhDangUtil.dinhDangTien(hoaDon.tongTienVAT()) + "</html>",
                SwingConstants.RIGHT);
        lblThue.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        pnlTong.add(lblThue, BorderLayout.NORTH);
        pnl.add(lblGhiChu, BorderLayout.CENTER);
        pnl.add(pnlTong, BorderLayout.EAST);
        return pnl;
    }

    private void themDongThongTin(JPanel pnl, String nhan, String giaTri, int cot, int dong) {
        JPanel pnlO = taoCotDoc();
        JLabel lblNhan = new JLabel(nhan.toUpperCase());
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        JLabel lblGiaTri = new JLabel(giaTriHienThi(giaTri));
        lblGiaTri.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblGiaTri.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnlO.add(lblNhan);
        pnlO.add(Box.createVerticalStrut(2));
        pnlO.add(lblGiaTri);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = cot;
        gbc.gridy = dong;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 8, cot == 0 ? 28 : 0);
        pnl.add(pnlO, gbc);
    }

    private NhanBoGocLabel taoBadgeTrangThai() {
        boolean daThanhToan = "DA_THANH_TOAN".equals(hoaDon.trangThai());
        boolean mienThu = "MIEN_THU_0D".equals(hoaDon.trangThai());
        String chu = daThanhToan ? "ĐÃ THANH TOÁN" : mienThu ? "MIỄN THU 0 Đ" : "CHỜ THANH TOÁN";
        Color nen = daThanhToan ? ThemeFlatLaf.MAU_CHINH_NHE
                : mienThu ? ThemeFlatLaf.MAU_NEN_CHI_DOC : ThemeFlatLaf.MAU_CAM_NEN;
        Color mauChu = daThanhToan ? ThemeFlatLaf.MAU_CHINH
                : mienThu ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_CAM_CHU;
        NhanBoGocLabel lbl = ThemeFlatLaf.taoNhanTrangThai(chu, nen, mauChu);
        lbl.setAlignmentX(RIGHT_ALIGNMENT);
        return lbl;
    }

    private void inHoaDon() {
        if (hoaDon == null || !btnInHoaDon.isEnabled()) {
            return;
        }
        btnInHoaDon.setEnabled(false);
        try {
            InHoaDonDialog winIn = new InHoaDonDialog(SwingUtilities.getWindowAncestor(this),
                    hoaDon, thongTinGarage);
            winIn.setVisible(true);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Không mở được bản in: " + ex.getMessage(),
                    "In hóa đơn", JOptionPane.ERROR_MESSAGE);
        } finally {
            capNhatNutIn();
        }
    }

    private void capNhatNutIn() {
        btnInHoaDon.setEnabled(hoaDon != null);
    }

    private String hienThiLoaiHoaDon() {
        return switch (hoaDon.loaiHoaDon()) {
            case "BO_SUNG" -> "Hóa đơn bổ sung";
            case "MIEN_THU" -> "Hóa đơn miễn thu";
            default -> "Hóa đơn chính";
        };
    }

    private JPanel taoCotDoc() {
        JPanel pnl = new JPanel();
        pnl.setLayout(new BoxLayout(pnl, BoxLayout.Y_AXIS));
        pnl.setOpaque(false);
        return pnl;
    }

    private String giaTriHienThi(String giaTri) {
        return giaTri == null || giaTri.isBlank() ? "—" : giaTri.trim();
    }

    /** Chỉ vẽ cạnh dưới, không phát lệnh vẽ hình chữ nhật có chiều rộng bằng 0.
     * Một số bộ xuất PDF biến các cạnh 0px của MatteBorder thành đường hairline. */
    private static final class VienNgangDongHoaDon extends javax.swing.border.AbstractBorder {
        private static final long serialVersionUID = 1L;

        @Override public Insets getBorderInsets(Component c) {
            return new Insets(0, 0, 1, 0);
        }

        @Override public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(0, 0, 1, 0);
            return insets;
        }

        @Override public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            if (width <= 0 || height <= 0)
                return;
            Graphics copy = g.create();
            try {
                copy.setColor(ThemeFlatLaf.MAU_VIEN);
                copy.fillRect(x, y + height - 1, width, 1);
            } finally {
                copy.dispose();
            }
        }
    }

}