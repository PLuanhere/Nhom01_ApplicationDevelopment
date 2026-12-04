package ui.screen.suachua;

import dao.ThucHienHangMucDAO;
import entity.BaoGia;
import entity.ChiTietSuaChua;
import entity.HoSoThucHienHangMuc;
import entity.HoSoThucHienHangMuc.VatTuDaCap;
import entity.HoSoThucHienHangMuc.VatTuChoCap;
import entity.PhieuTiepNhan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.dialog.suachua.BaoPhatSinhDialog;
import utils.BieuTuongUtil;

// Màn 03.2 cho thợ ghi vật tư thực dùng, kết quả sửa và báo hoàn tất.
public class ThucHienHangMucPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final String[] CAC_COT = {
        "VẬT TƯ ĐÃ XUẤT KHO", "SL ĐÃ CẤP", "SL THỰC DÙNG *", "HOÀN VỀ KHO (TỰ TÍNH)"
    };
    private static final int[] DO_RONG_COT = {260, 100, 140, 280};
    private final transient ThucHienHangMucDAO dao = new ThucHienHangMucDAO();
    private final transient Runnable quayLai;
    private final transient Consumer<String> capNhatBreadcrumb;
    private final Map<VatTuDaCap, JTextField> cacOThucDung = new LinkedHashMap<>();
    private final JPanel trang = taoCot();
    private final JScrollPane cuon;
    private HoSoThucHienHangMuc hoSo;
    private JTextArea txtKetQua;
    private JTextArea txtBuocTiep;
    private JButton btnPhatSinh;
    private JButton btnHoanTat;
    private boolean daSua;
    private boolean dangLuu;
    private int lanMo;

    public ThucHienHangMucPanel(Runnable quayLai, Consumer<String> capNhatBreadcrumb) {
        super(new BorderLayout());
        this.quayLai = quayLai;
        this.capNhatBreadcrumb = capNhatBreadcrumb;
        trang.setOpaque(true);
        trang.setBackground(Color.WHITE);
        trang.setBorder(BorderFactory.createEmptyBorder(15, 22, 18, 22));
        JPanel nenTrang = new JPanel(new BorderLayout());
        nenTrang.setBackground(Color.WHITE);
        nenTrang.add(trang, BorderLayout.NORTH);
        cuon = new JScrollPane(nenTrang);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        add(cuon, BorderLayout.CENTER);
    }

    // Mở đúng việc đang sửa và tải SQL ngoài luồng giao diện.
    public void moHangMuc(String maChiTiet) {
        taiHangMuc(maChiTiet, true);
    }

    // Tải dữ liệu và hỏi xác nhận xuất kho trước khi hiển thị form 03.2.
    private void taiHangMuc(String maChiTiet, boolean kiemTraCapVatTu) {
        int lanTai = ++lanMo;
        daSua = false;
        hoSo = null;
        capNhatBreadcrumb.accept("Thực hiện hạng mục");
        hienTrangThai("Đang tải hạng mục…", false);
        Thread luongTai = new Thread(() -> {
            try {
                HoSoThucHienHangMuc ketQua = dao.taiHoSo(maChiTiet);
                SwingUtilities.invokeLater(() -> {
                    if (lanTai == lanMo && isVisible()) {
                        if (kiemTraCapVatTu && !ketQua.vatTuChoCap().isEmpty()) {
                            xacNhanVatTuChoCap(ketQua);
                        } else {
                            hienHoSo(ketQua);
                        }
                    }
                });
            } catch (SQLException | RuntimeException loi) {
                SwingUtilities.invokeLater(() -> {
                    if (lanTai == lanMo && isVisible()) {
                        hienTrangThai(loi.getMessage(), true);
                    }
                });
            }
        }, "tai-hang-muc-dang-sua");
        luongTai.setDaemon(true);
        luongTai.start();
    }

    // Thợ xác nhận dòng vật tư nào thực sự thuộc hạng mục đang mở.
    private void xacNhanVatTuChoCap(HoSoThucHienHangMuc duLieu) {
        JPanel noiDung = taoCot();
        noiDung.add(taoNhan(duLieu.hangMuc().getTenHangMuc(),
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH));
        themKhoi(noiDung, taoNhan("Chỉ nhập số lượng đã nhận từ kho cho hạng mục này. Để trống các dòng còn lại.",
                ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_PHU));
        Map<VatTuChoCap, JTextField> cacDong = new LinkedHashMap<>();
        JPanel bang = new JPanel(new GridLayout(0, 1, 0, 6));
        bang.setOpaque(false);
        for (VatTuChoCap vatTu : duLieu.vatTuChoCap()) {
            String ten = vatTu.phuTung().getTenPhuTung() + " (" + vatTu.phuTung().getMaPhuTung() + ")";
            String gioiHan = dinhDangSo(vatTu.soLuongConLai()) + " " + vatTu.phuTung().getDonViTinh();
            JPanel dong = new JPanel(new BorderLayout(12, 0));
            dong.setOpaque(false);
            JLabel nhan = taoNhan(ten + " · Còn được cấp " + gioiHan,
                    ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_CHINH);
            dong.add(nhan, BorderLayout.CENTER);
            JTextField oNhap = ThemeFlatLaf.taoOThongTin("SL cấp", 7);
            nhan.setLabelFor(oNhap);
            dong.add(oNhap, BorderLayout.EAST);
            bang.add(dong);
            cacDong.put(vatTu, oNhap);
        }
        if (cacDong.size() > 6) {
            JScrollPane cuonVatTu = new JScrollPane(bang);
            cuonVatTu.setPreferredSize(new Dimension(bang.getPreferredSize().width + 20, 220));
            themKhoi(noiDung, cuonVatTu);
        } else {
            themKhoi(noiDung, bang);
        }

        String[] luaChon = {"Xác nhận cấp", "Mở hạng mục"};
        while (JOptionPane.showOptionDialog(this, noiDung, "Vật tư đã duyệt chưa cấp",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, luaChon, luaChon[1]) == 0) {
            Map<String, Double> soLuongCap = docSoLuongCap(cacDong);
            if (soLuongCap != null) {
                capVatTuVaMoHangMuc(duLieu.hangMuc(), soLuongCap);
                return;
            }
        }
        hienHoSo(duLieu);
    }

    // Bỏ các dòng để trống; chỉ gửi lượng cấp hợp lệ sang DAO.
    private Map<String, Double> docSoLuongCap(Map<VatTuChoCap, JTextField> cacDong) {
        Map<String, Double> soLuongCap = new LinkedHashMap<>();
        for (Map.Entry<VatTuChoCap, JTextField> dong : cacDong.entrySet()) {
            String soLuong = dong.getValue().getText().trim();
            if (soLuong.isEmpty()) {
                continue;
            }
            VatTuChoCap vatTu = dong.getKey();
            double luongCap = docSoLuong(soLuong);
            if (!vatTu.hopLe(luongCap)) {
                hienLoi("Kiểm tra số lượng cấp cho " + vatTu.phuTung().getTenPhuTung() + ".");
                return null;
            }
            soLuongCap.put(vatTu.maDong(), luongCap);
        }
        if (soLuongCap.isEmpty()) {
            hienLoi("Nhập số lượng của ít nhất một vật tư để xác nhận cấp.");
            return null;
        }
        return soLuongCap;
    }

    // Xuất kho ngoài EDT rồi tải lại để 03.2 hiện số đã cấp từ SQL.
    private void capVatTuVaMoHangMuc(ChiTietSuaChua hangMuc, Map<String, Double> soLuongCap) {
        String maChiTiet = hangMuc.getMaChiTietSC();
        dangLuu = true;
        hienTrangThai("Đang ghi nhận xuất kho…", false);
        Thread luongCap = new Thread(() -> {
            try {
                dao.capVatTu(maChiTiet, hangMuc.getPhieuSuaChua().getMaPhieuSC(), soLuongCap);
                SwingUtilities.invokeLater(() -> {
                    dangLuu = false;
                    taiHangMuc(maChiTiet, false);
                });
            } catch (SQLException | RuntimeException loi) {
                SwingUtilities.invokeLater(() -> {
                    hienLoi(loi.getMessage());
                    dangLuu = false;
                    taiHangMuc(maChiTiet, true);
                });
            }
        }, "cap-vat-tu-hang-muc");
        luongCap.setDaemon(true);
        luongCap.start();
    }

    // Tránh bỏ mất kết quả và số lượng đang nhập khi người dùng rời màn.
    public boolean coTheRoiMan() {
        if (dangLuu) {
            return false;
        }
        return !daSua || JOptionPane.showConfirmDialog(this, "Rời màn và bỏ dữ liệu chưa lưu?",
                "Thực hiện hạng mục", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    // Đưa ra lỗi hoặc trạng thái tải, luôn có nút quay về danh sách.
    private void hienTrangThai(String noiDung, boolean loi) {
        trang.removeAll();
        themKhoi(trang, taoTieuDe(null));
        themKhoi(trang, taoNhan(noiDung, ThemeFlatLaf.FONT_CHU_THUONG,
                loi ? ThemeFlatLaf.MAU_DO_CHU : ThemeFlatLaf.MAU_CHU_PHU));
        trang.revalidate();
        trang.repaint();
    }

    // Dựng lại toàn bộ bố cục cho cùng một hạng mục, theo frame 03.2.
    private void hienHoSo(HoSoThucHienHangMuc duLieu) {
        hoSo = duLieu;
        daSua = false;
        cacOThucDung.clear();
        trang.removeAll();
        themKhoi(trang, taoTieuDe(duLieu.hangMuc()));
        themKhoi(trang, taoTienTrinh());
        themKhoi(trang, taoThongTinXe(duLieu.hangMuc()));
        themKhoi(trang, taoHaiCot(taoKhungThucHien(duLieu), taoQuyTac(duLieu)));
        capNhatBreadcrumb.accept("Thực hiện · " + duLieu.hangMuc().getPhieuSuaChua().getPhieuTiepNhan().getMaPhieu());
        trang.revalidate();
        trang.repaint();
        SwingUtilities.invokeLater(() -> cuon.getVerticalScrollBar().setValue(0));
    }

    // Hiện nút quay lại, tên việc và phiên bản báo giá đã duyệt.
    private JPanel taoTieuDe(ChiTietSuaChua hangMuc) {
        JPanel dau = new JPanel(new BorderLayout(10, 0));
        dau.setOpaque(false);
        JButton nutQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại");
        nutQuayLai.setIcon(BieuTuongUtil.iconMuiTenTrai(14, ThemeFlatLaf.MAU_CHINH));
        nutQuayLai.setForeground(ThemeFlatLaf.MAU_CHINH);
        nutQuayLai.addActionListener(suKien -> quayLai.run());
        dau.add(nutQuayLai, BorderLayout.WEST);
        String ten = hangMuc == null ? "Thực hiện hạng mục" : "Thực hiện hạng mục: " + hangMuc.getTenHangMuc();
        JTextArea tieuDe = taoVanBan(ten, ThemeFlatLaf.FONT_TIEU_DE_LON, ThemeFlatLaf.MAU_CHU_CHINH);
        int rongChu = tieuDe.getFontMetrics(tieuDe.getFont()).stringWidth(ten);
        tieuDe.setRows(rongChu > Math.max(420, getWidth() - 435) ? 2 : 1);
        dau.add(tieuDe, BorderLayout.CENTER);
        if (hangMuc != null) {
            BaoGia baoGia = hangMuc.getPhieuSuaChua().getBaoGia();
            String phamVi = "Phạm vi đã duyệt · " + baoGia.getMaBaoGiaGoc()
                    + " (Bản " + String.format(Locale.ROOT, "%02d", baoGia.getPhienBan()) + ")";
            dau.add(taoCanTrai(taoBadge(phamVi, ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH,
                    ThemeFlatLaf.MAU_CHINH_VIEN)), BorderLayout.EAST);
        }
        JPanel canDoc = new JPanel(new GridBagLayout());
        canDoc.setOpaque(false);
        GridBagConstraints can = new GridBagConstraints();
        can.weightx = 1;
        can.fill = GridBagConstraints.HORIZONTAL;
        canDoc.add(dau, can);
        return canDoc;
    }

    // Đánh dấu bước sửa chữa và hai bước đã hoàn tất trong tiến trình.
    private JPanel taoTienTrinh() {
        String[] buoc = {"1 Tiếp nhận", "2 Kiểm tra & Báo giá", "3 Sửa chữa", "4 Nghiệm thu",
            "5 Hóa đơn & Thu tiền", "6 Bàn giao"};
        TheBoGocPanel tienTrinh = taoThe(new GridLayout(1, buoc.length, 4, 0), 14, 8);
        for (int i = 0; i < buoc.length; i++) {
            Color nen = i == 2 ? ThemeFlatLaf.MAU_CHINH : i < 2 ? ThemeFlatLaf.MAU_CHINH_NHE : Color.WHITE;
            Color chu = i == 2 ? Color.WHITE : i < 2 ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_PHU;
            JPanel canBuoc = new JPanel(new FlowLayout(i == buoc.length - 1 ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
            canBuoc.setOpaque(false);
            canBuoc.add(taoBadge(buoc[i], nen, chu, null));
            tienTrinh.add(canBuoc);
        }
        return tienTrinh;
    }

    // Hiện biển số, khách, giờ dự kiến, thợ phụ trách và trạng thái.
    private JPanel taoThongTinXe(ChiTietSuaChua hangMuc) {
        PhieuTiepNhan phieu = hangMuc.getPhieuSuaChua().getPhieuTiepNhan();
        TheBoGocPanel the = taoThe(new BorderLayout(12, 0), 14, 10);
        the.add(taoCanTrai(taoBadge(phieu.getXe().getBienSo(), ThemeFlatLaf.MAU_NEN_CHI_DOC,
                ThemeFlatLaf.MAU_CHU_CHINH, ThemeFlatLaf.MAU_VIEN)), BorderLayout.WEST);
        JPanel noiDung = taoCot();
        noiDung.add(taoNhan(phieu.getXe().ghepTenXe() + " · " + phieu.getKhachHang().getHoTen(),
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH));
        noiDung.add(Box.createVerticalStrut(3));
        noiDung.add(taoNhan(phieu.getMaPhieu() + " · Lịch dự kiến: " + dinhDangLich(hangMuc)
                + " · Phụ trách: " + hangMuc.getThoThucHien().getHoTen(),
                ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU));
        the.add(noiDung, BorderLayout.CENTER);
        the.add(taoCanTrai(taoBadge("Đang sửa chữa", ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN)), BorderLayout.EAST);
        return the;
    }

    // Xếp thẻ nhập liệu và thẻ quy tắc cạnh nhau, căn cùng mép trên.
    private JPanel taoHaiCot(JPanel thucHien, JPanel quyTac) {
        JPanel haiCot = new JPanel(new GridBagLayout());
        haiCot.setOpaque(false);
        GridBagConstraints trai = new GridBagConstraints();
        trai.gridx = 0;
        trai.weightx = 1;
        trai.fill = GridBagConstraints.HORIZONTAL;
        trai.anchor = GridBagConstraints.NORTH;
        trai.insets.right = 16;
        haiCot.add(thucHien, trai);
        GridBagConstraints phai = new GridBagConstraints();
        phai.gridx = 1;
        phai.anchor = GridBagConstraints.NORTH;
        haiCot.add(quyTac, phai);
        return haiCot;
    }

    // Dựng bảng vật tư, ô kết quả và hai nút ở đáy thẻ trái.
    private JPanel taoKhungThucHien(HoSoThucHienHangMuc duLieu) {
        TheBoGocPanel khung = taoThe(new BorderLayout(), 15, 14);
        JPanel noiDung = taoCot();
        JTextArea tieuDe = taoVanBan("1. Ghi nhận vật tư thực dùng & hoàn trả kho "
                + "(Hỗ trợ số lẻ theo lít — tự động đối chiếu hóa đơn)",
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH);
        tieuDe.setRows(1);
        if (tieuDe.getFontMetrics(tieuDe.getFont()).stringWidth(tieuDe.getText()) > Math.max(570, getWidth() - 420)) {
            tieuDe.setRows(2);
        }
        themKhoi(noiDung, tieuDe);
        themKhoi(noiDung, taoBangVatTu(duLieu));
        JLabel nhanKetQua = taoNhan("2. Ghi nhận kết quả thực hiện *",
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH);
        nhanKetQua.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        nhanKetQua.setAlignmentX(LEFT_ALIGNMENT);
        noiDung.add(nhanKetQua);

        txtKetQua = taoVanBan("", ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_CHINH);
        txtKetQua.setEditable(true);
        txtKetQua.setFocusable(true);
        txtKetQua.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9));
        nhanKetQua.setLabelFor(txtKetQua);
        ngheNhap(txtKetQua.getDocument(), () -> daSua = true);
        JScrollPane oKetQua = new JScrollPane(txtKetQua);
        oKetQua.setBorder(BorderFactory.createEmptyBorder());
        oKetQua.setOpaque(false);
        oKetQua.getViewport().setOpaque(false);
        themKhoi(noiDung, bocOBoGoc(oKetQua, 0, 42));
        themKhoi(noiDung, taoNutCuoiMan());
        khung.add(noiDung);
        khung.setPreferredSize(new Dimension(0, khung.getPreferredSize().height));
        return khung;
    }

    // Mở hộp thoại phát sinh hoặc báo hoàn tất hạng mục đang sửa.
    private JPanel taoNutCuoiMan() {
        JPanel hangNut = new JPanel(new BorderLayout(10, 0));
        hangNut.setOpaque(false);
        btnPhatSinh = ThemeFlatLaf.taoNutPhu("Báo lỗi phát sinh ngoài báo giá");
        btnPhatSinh.addActionListener(suKien -> moBaoPhatSinh());
        hangNut.add(btnPhatSinh, BorderLayout.WEST);
        btnHoanTat = ThemeFlatLaf.taoNutChinh("Báo hoàn tất hạng mục");
        btnHoanTat.addActionListener(suKien -> hoanTatHangMuc());
        hangNut.add(btnHoanTat, BorderLayout.EAST);
        return hangNut;
    }

    // Giữ các số lượng và kết quả đang nhập sau khi đóng hộp thoại.
    private void moBaoPhatSinh() {
        if (dangLuu || hoSo == null) {
            return;
        }
        BaoPhatSinhDialog hopThoai = new BaoPhatSinhDialog(SwingUtilities.getWindowAncestor(this),
                hoSo.hangMuc(), hoSo.nguoiKiemTra(), dao);
        hopThoai.setVisible(true);
        String maPhatSinh = hopThoai.getMaDaGui();
        if (maPhatSinh != null) {
            txtBuocTiep.setText(moTaBuocTiep(hoSo, true));
            txtBuocTiep.setPreferredSize(null);
            chuanBiDoan(txtBuocTiep, 252);
            JOptionPane.showMessageDialog(this, "Đã gửi đề xuất " + maPhatSinh + ". Đang chờ khách duyệt.",
                    "Báo phát sinh", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // Dựng bốn cột và các đường phân cách ngang theo mẫu Figma.
    private JPanel taoBangVatTu(HoSoThucHienHangMuc duLieu) {
        TheBoGocPanel bang = new TheBoGocPanel(new BorderLayout(), 4, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        bang.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        JPanel cacDong = taoCot();
        JPanel dauBang = taoDong(ThemeFlatLaf.MAU_STATUS_BAR, 30);
        for (int i = 0; i < CAC_COT.length; i++) {
            themCot(dauBang, taoNhan(CAC_COT[i], ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_CHU_PHU), i);
        }
        cacDong.add(dauBang);
        for (VatTuDaCap vatTu : duLieu.vatTu()) {
            cacDong.add(taoDongVatTu(vatTu));
        }
        if (duLieu.vatTu().isEmpty()) {
            JLabel rong = taoNhan("Chưa ghi nhận cấp vật tư cho hạng mục này.",
                    ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_PHU);
            rong.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
            cacDong.add(rong);
        }
        bang.add(cacDong, BorderLayout.CENTER);
        return bang;
    }

    // Ghim ô số lượng tại cột 3 và cập nhật lượng hoàn ngay khi nhập.
    private JPanel taoDongVatTu(VatTuDaCap vatTu) {
        JPanel dong = taoDong(Color.WHITE, 48);
        String ten = vatTu.phuTung().getTenPhuTung() + " (" + vatTu.phuTung().getMaPhuTung() + ")";
        JTextArea lblTen = taoVanBan(ten, ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH);
        int rongCotTen = Math.max(180, (getWidth() - 445) / 3 - 15);
        lblTen.setRows(lblTen.getFontMetrics(lblTen.getFont()).stringWidth(ten) > rongCotTen ? 2 : 1);
        lblTen.setToolTipText(ten);
        themCot(dong, lblTen, 0);
        String donVi = vatTu.phuTung().getDonViTinh();
        themCot(dong, taoNhan(dinhDangSo(vatTu.daCap()) + " " + donVi,
                ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_PHU), 1);

        JTextField oNhap = new JTextField();
        oNhap.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        oNhap.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        oNhap.setOpaque(false);
        oNhap.setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 4));
        if (vatTu.thucDung() > 0 || vatTu.tinhConLai() == 0) {
            oNhap.setText(dinhDangSo(vatTu.thucDung()));
        }
        int rongONhap = Math.max(64, Math.min(79, (getWidth() - 660) / 7));
        oNhap.getAccessibleContext().setAccessibleName("Số lượng thực dùng cho " + ten);
        oNhap.setToolTipText("Đơn vị: " + donVi + " · Còn tại hạng mục: " + dinhDangSo(vatTu.tinhConLai()));
        JPanel oNhapVaDonVi = new JPanel(new BorderLayout(6, 0));
        oNhapVaDonVi.setOpaque(false);
        oNhapVaDonVi.add(bocOBoGoc(oNhap, rongONhap, 29), BorderLayout.CENTER);
        oNhapVaDonVi.add(taoNhan(donVi, ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU), BorderLayout.EAST);
        themCot(dong, oNhapVaDonVi, 2);

        JLabel hoan = taoNhan("", ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_PHU);
        themCot(dong, hoan, 3);
        cacOThucDung.put(vatTu, oNhap);
        capNhatLuongHoan(vatTu, oNhap, hoan);
        ngheNhap(oNhap.getDocument(), () -> {
            daSua = true;
            capNhatLuongHoan(vatTu, oNhap, hoan);
        });
        return dong;
    }

    // Dùng khung vẽ bo góc của nhóm để cả ô số lượng và ô kết quả có cùng viền xanh.
    private JPanel bocOBoGoc(JComponent noiDung, int rong, int cao) {
        TheBoGocPanel khung = new TheBoGocPanel(new BorderLayout(), 5, Color.WHITE, ThemeFlatLaf.MAU_CHINH);
        khung.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        khung.setPreferredSize(new Dimension(rong, cao));
        khung.add(noiDung, BorderLayout.CENTER);
        return khung;
    }

    // Hiện phần hoàn dự kiến, làm rõ khi số lượng nhập sai.
    private void capNhatLuongHoan(VatTuDaCap vatTu, JTextField oNhap, JLabel hoan) {
        if (oNhap.getText().isBlank()) {
            hoan.setText("—");
            hoan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
            return;
        }
        double thucDung = docSoLuong(oNhap.getText());
        if (!vatTu.hopLe(thucDung)) {
            hoan.setText("Số lượng không hợp lệ");
            hoan.setForeground(ThemeFlatLaf.MAU_DO_CHU);
            return;
        }
        double soHoan = vatTu.tinhCanHoan(thucDung);
        hoan.setText(dinhDangSo(soHoan) + " " + vatTu.phuTung().getDonViTinh()
                + (soHoan > 0 ? " (Nhập lại kho)" : ""));
        hoan.setFont(soHoan > 0 ? ThemeFlatLaf.FONT_CHU_DAM : ThemeFlatLaf.FONT_CHU_THUONG);
        hoan.setForeground(soHoan > 0 ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_PHU);
    }

    // Hiện hướng dẫn và ngoại lệ đa hạng mục từ dữ liệu của phiếu.
    private JPanel taoQuyTac(HoSoThucHienHangMuc duLieu) {
        TheBoGocPanel the = taoThe(new BorderLayout(), 15, 14);
        JPanel noiDung = taoCot();
        themKhoi(noiDung, taoNhan("Quy tắc & Bước tiếp theo",
                ThemeFlatLaf.FONT_TIEU_DE_VUA, ThemeFlatLaf.MAU_CHU_CHINH));
        JTextArea quyTac = taoVanBan("• Chỉ sửa đúng phạm vi khách đã duyệt. Nếu phát hiện lỗi mới, báo lỗi "
                + "phát sinh để NV kiểm tra xin khách duyệt giá bổ sung.",
                ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_CHINH);
        chuanBiDoan(quyTac, 298);
        themKhoi(noiDung, quyTac);
        TheBoGocPanel canhBao = new TheBoGocPanel(new BorderLayout(8, 0), 5,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        canhBao.setBorder(BorderFactory.createEmptyBorder(9, 10, 9, 10));
        JLabel icon = new JLabel(BieuTuongUtil.iconThongTin(14, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU));
        icon.setVerticalAlignment(JLabel.TOP);
        canhBao.add(icon, BorderLayout.WEST);
        txtBuocTiep = taoVanBan(moTaBuocTiep(duLieu, duLieu.choDuyetPhatSinh()), ThemeFlatLaf.FONT_CHU_NHO,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        chuanBiDoan(txtBuocTiep, 252);
        canhBao.add(txtBuocTiep, BorderLayout.CENTER);
        themKhoi(noiDung, canhBao);
        the.add(noiDung, BorderLayout.NORTH);
        the.setPreferredSize(new Dimension(330, Math.max(340, the.getPreferredSize().height)));
        return the;
    }

    // Mô tả công việc còn lại theo số mục và người đang phụ trách.
    private String moTaBuocTiep(HoSoThucHienHangMuc duLieu, boolean choDuyet) {
        if (duLieu.hangMucConLai().isEmpty()) {
            return choDuyet
                    ? "Hồ sơ còn đề xuất phát sinh chờ khách duyệt. Xử lý đề xuất trước khi hoàn tất hạng mục cuối."
                    : "Đây là hạng mục cuối. Khi báo hoàn tất, hồ sơ sẽ chuyển sang NV kiểm tra nghiệm thu.";
        }
        ChiTietSuaChua muc = duLieu.hangMucConLai().get(0);
        String nguoiPhuTrach = muc.getThoThucHien() == null ? "" : " · " + muc.getThoThucHien().getHoTen();
        return "Ngoại lệ đa hạng mục: Hồ sơ còn " + duLieu.hangMucConLai().size() + " hạng mục chưa xong, gồm “"
                + muc.getTenHangMuc() + "”" + nguoiPhuTrach + ". Xe chỉ chuyển nghiệm thu khi toàn bộ hạng mục xong."
                + (choDuyet ? " Hồ sơ còn đề xuất phát sinh chờ khách duyệt." : "");
    }

    // Kiểm tra form rồi ghi trong luồng nền, khóa thao tác khi đang lưu.
    private void hoanTatHangMuc() {
        if (dangLuu || hoSo == null) {
            return;
        }
        Map<String, Double> soLuong = new LinkedHashMap<>();
        for (Map.Entry<VatTuDaCap, JTextField> o : cacOThucDung.entrySet()) {
            double thucDung = docSoLuong(o.getValue().getText());
            if (!o.getKey().hopLe(thucDung)) {
                hienLoi("Kiểm tra số lượng thực dùng cho " + o.getKey().phuTung().getTenPhuTung() + ".");
                o.getValue().requestFocusInWindow();
                return;
            }
            soLuong.put(o.getKey().maCap(), thucDung);
        }
        String ketQua = txtKetQua.getText().trim();
        if (ketQua.isBlank() || ketQua.length() > 1000) {
            hienLoi("Nhập kết quả thực hiện từ 1 đến 1.000 ký tự.");
            txtKetQua.requestFocusInWindow();
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Xác nhận hoàn tất và nhập lại kho vật tư còn dư?",
                "Báo hoàn tất hạng mục", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        ChiTietSuaChua hangMuc = hoSo.hangMuc();
        khoaNhap(true);
        Thread luongLuu = new Thread(() -> {
            try {
                boolean chuyen = dao.hoanTat(hangMuc.getMaChiTietSC(), hangMuc.getPhieuSuaChua().getMaPhieuSC(),
                        soLuong, ketQua);
                SwingUtilities.invokeLater(() -> hienThanhCong(chuyen));
            } catch (SQLException | RuntimeException loi) {
                SwingUtilities.invokeLater(() -> {
                    khoaNhap(false);
                    hienLoi(loi.getMessage());
                });
            }
        }, "hoan-tat-hang-muc");
        luongLuu.setDaemon(true);
        luongLuu.start();
    }

    // Báo đúng kết quả và trở về danh sách để tải lại trạng thái.
    private void hienThanhCong(boolean chuyen) {
        daSua = false;
        khoaNhap(false);
        String thongBao = chuyen ? "Đã hoàn tất hạng mục và chuyển phiếu sang Chờ nghiệm thu."
                : "Đã hoàn tất hạng mục. Phiếu vẫn còn hạng mục khác đang xử lý.";
        JOptionPane.showMessageDialog(this, thongBao, "Thực hiện hạng mục", JOptionPane.INFORMATION_MESSAGE);
        quayLai.run();
    }

    // Tạm khóa nút lưu và các trường đang ghi.
    private void khoaNhap(boolean khoa) {
        dangLuu = khoa;
        btnHoanTat.setEnabled(!khoa);
        btnPhatSinh.setEnabled(!khoa);
        txtKetQua.setEditable(!khoa);
        for (JTextField oNhap : cacOThucDung.values()) {
            oNhap.setEditable(!khoa);
        }
    }

    // Hiện thông báo lỗi ngay trên màn thao tác.
    private void hienLoi(String noiDung) {
        JOptionPane.showMessageDialog(this, noiDung, "Thực hiện hạng mục", JOptionPane.WARNING_MESSAGE);
    }

    // Chấp nhận dấu phẩy hoặc dấu chấm thập phân, tối đa hai chữ số lẻ.
    private double docSoLuong(String chu) {
        String sach = chu.trim().replace(',', '.');
        return sach.matches("[0-9]{1,8}(\\.[0-9]{1,2})?") ? Double.parseDouble(sach) : Double.NaN;
    }

    // Định dạng số lượng tiếng Việt dùng chung cho giá trị đã cấp và hoàn.
    private String dinhDangSo(double soLuong) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN")))
                .format(soLuong);
    }

    // Hiện cả ngày nếu giờ dự kiến trải qua hai ngày khác nhau.
    private String dinhDangLich(ChiTietSuaChua hangMuc) {
        LocalDateTime batDau = hangMuc.getThoiDiemDuKienBatDau();
        LocalDateTime ketThuc = hangMuc.getThoiDiemDuKienXong();
        if (batDau == null) {
            return ketThuc == null ? "Chưa có lịch" : "Đến " + NGAY_GIO.format(ketThuc);
        }
        if (ketThuc == null) {
            return NGAY_GIO.format(batDau);
        }
        DateTimeFormatter mau = batDau.toLocalDate().equals(ketThuc.toLocalDate()) ? GIO : NGAY_GIO;
        return mau.format(batDau) + " – " + mau.format(ketThuc);
    }

    // Dùng cùng lưới cho đầu bảng và hàng dữ liệu, căn giữa theo chiều dọc.
    private JPanel taoDong(Color mauNen, int cao) {
        JPanel dong = new JPanel(new GridBagLayout());
        dong.setBackground(mauNen);
        dong.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN));
        dong.setPreferredSize(new Dimension(0, cao));
        dong.setMaximumSize(new Dimension(Integer.MAX_VALUE, cao));
        dong.setAlignmentX(LEFT_ALIGNMENT);
        return dong;
    }

    // Dành bề rộng theo cột và tránh Panel bị co lại theo riêng từng nhãn.
    private void themCot(JPanel dong, JComponent noiDung, int viTri) {
        JPanel o = new JPanel(new BorderLayout());
        o.setOpaque(false);
        o.setPreferredSize(new Dimension(0, 0));
        o.add(taoCanTrai(noiDung), BorderLayout.CENTER);
        GridBagConstraints cot = new GridBagConstraints();
        cot.gridx = viTri;
        cot.weightx = DO_RONG_COT[viTri];
        cot.weighty = 1;
        cot.fill = GridBagConstraints.BOTH;
        cot.insets = new Insets(0, 10, 0, 5);
        dong.add(o, cot);
    }

    // Canh nội dung trái, giữ căn giữa theo chiều cao của khối.
    private JPanel taoCanTrai(JComponent noiDung) {
        JPanel canTrai = new JPanel(new GridBagLayout());
        canTrai.setOpaque(false);
        GridBagConstraints viTri = new GridBagConstraints();
        viTri.weightx = 1;
        viTri.anchor = GridBagConstraints.WEST;
        if (noiDung instanceof JTextArea) {
            viTri.fill = GridBagConstraints.HORIZONTAL;
        }
        canTrai.add(noiDung, viTri);
        return canTrai;
    }

    // Dùng cùng mức bo góc, nền và viền của các màn đã làm.
    private TheBoGocPanel taoThe(java.awt.LayoutManager boCuc, int ngang, int doc) {
        TheBoGocPanel the = new TheBoGocPanel(boCuc, 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(doc, ngang, doc, ngang));
        return the;
    }

    // Tạo cột dọc và giữ khoảng cách ổn định giữa các phần.
    private JPanel taoCot() {
        JPanel cot = new JPanel();
        cot.setLayout(new BoxLayout(cot, BoxLayout.Y_AXIS));
        cot.setOpaque(false);
        return cot;
    }

    // Căn chung mép trái và chừa 12px giữa các khối nghiệp vụ.
    private void themKhoi(JPanel cha, JComponent con) {
        if (cha.getComponentCount() > 0) {
            cha.add(Box.createVerticalStrut(12));
        }
        con.setAlignmentX(LEFT_ALIGNMENT);
        Dimension kichThuoc = con.getPreferredSize();
        con.setMaximumSize(new Dimension(Integer.MAX_VALUE, kichThuoc.height));
        cha.add(con);
    }

    // Nhãn dùng font và màu rõ ràng theo thư viện giao diện của nhóm.
    private JLabel taoNhan(String chu, Font font, Color mau) {
        JLabel nhan = new JLabel(chu);
        nhan.setFont(font);
        nhan.setForeground(mau);
        return nhan;
    }

    // Badge nhỏ dùng cho trạng thái, biển số và phạm vi báo giá.
    private NhanBoGocLabel taoBadge(String chu, Color nen, Color mauChu, Color vien) {
        NhanBoGocLabel nhan = new NhanBoGocLabel(chu, 4, nen, mauChu, vien, 3, 8);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        return nhan;
    }

    // Văn bản mềm, tự xuống dòng khi thu hẹp màn hình.
    private JTextArea taoVanBan(String chu, Font font, Color mau) {
        JTextArea vanBan = new JTextArea(chu);
        vanBan.setFont(font);
        vanBan.setForeground(mau);
        vanBan.setLineWrap(true);
        vanBan.setWrapStyleWord(true);
        vanBan.setEditable(false);
        vanBan.setFocusable(false);
        vanBan.setOpaque(false);
        vanBan.setBorder(BorderFactory.createEmptyBorder());
        return vanBan;
    }

    // Đo chiều cao đoạn văn theo chiều rộng của cột hướng dẫn.
    private void chuanBiDoan(JTextArea doan, int rong) {
        doan.setSize(rong, Short.MAX_VALUE);
        doan.setPreferredSize(new Dimension(rong, doan.getPreferredSize().height));
    }

    // Gọi cập nhật khi người dùng thêm, xóa hoặc sửa nội dung một ô.
    private void ngheNhap(javax.swing.text.Document duLieu, Runnable thayDoi) {
        duLieu.addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent suKien) { thayDoi.run(); }
            @Override public void removeUpdate(DocumentEvent suKien) { thayDoi.run(); }
            @Override public void changedUpdate(DocumentEvent suKien) { thayDoi.run(); }
        });
    }
}
