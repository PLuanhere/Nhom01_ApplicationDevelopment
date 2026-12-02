package ui.screen.kiemtra;

import com.formdev.flatlaf.FlatClientProperties;
import dao.DanhSachPhieuKiemTraDAO;
import dao.DanhSachPhieuKiemTraDAO.BoLoc;
import dao.DanhSachPhieuKiemTraDAO.TrangPhieu;
import entity.PhieuTiepNhan;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;

// Màn 02.2: tìm, lọc và mở các phiếu được giao cho nhân viên kiểm tra.
public class DanhSachPhieuKiemTraPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String TEN_FONT = layTenFont();
    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final double[] DO_RONG_COT = {210, 300, 150, 200, 160};
    private static final Color MAU_DONG_TRE = new Color(0xFFF5F5);
    private static final Color MAU_DONG_MOI = new Color(0xF5FBF8);
    private static final String[] TEN_TAB = {"Chờ kiểm tra", "Trễ hẹn", "Chưa kiểm tra đủ", "Đã kiểm tra"};

    private final transient TaiKhoan taiKhoan;
    private final transient Runnable lamMoiChamDo;
    private final transient Runnable sangBaoGia;
    private final transient Consumer<String> capNhatTieuDe;
    private KiemTraXePanel kiemTraXePanel;
    private final transient DanhSachPhieuKiemTraDAO dao = new DanhSachPhieuKiemTraDAO();

    // Khung danh sách và phần xem thông tin phiếu nằm trong cùng màn.
    private final CardLayout boCuc = new CardLayout();
    private final JPanel pnlCacTrang = new JPanel(boCuc);
    private final JPanel pnlChiTiet = new JPanel(new BorderLayout());
    private final JPanel pnlDong = taoCotDoc();
    private final PhanTrangPanel phanTrang = new PhanTrangPanel(true);
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Gõ biển số hoặc mã phiếu để lọc tức thì...", 25);
    private final JToggleButton[] nutTab = new JToggleButton[BoLoc.values().length];
    private final NhanBoGocLabel[] demTab = new NhanBoGocLabel[BoLoc.values().length];
    private final Timer henTimKiem;
    private BoLoc boLoc = BoLoc.CHO_KIEM_TRA;
    private int lanYeuCau;
    private int trangYeuCau = 1;
    private boolean dangTai;

    public DanhSachPhieuKiemTraPanel(TaiKhoan taiKhoan, Runnable lamMoiChamDo, Runnable sangBaoGia,
            Consumer<String> capNhatTieuDe) {
        super(new BorderLayout());
        this.taiKhoan = taiKhoan;
        this.lamMoiChamDo = lamMoiChamDo;
        this.sangBaoGia = sangBaoGia;
        this.capNhatTieuDe = capNhatTieuDe;
        henTimKiem = new Timer(250, e -> lamMoi(1));
        henTimKiem.setRepeats(false);
        pnlCacTrang.add(taoTrangDanhSach(), "DANH_SACH");
        pnlCacTrang.add(pnlChiTiet, "CHI_TIET");
        add(pnlCacTrang, BorderLayout.CENTER);
    }

    // Bố trí tiêu đề, bộ lọc, bảng và chân trang theo frame 02.2.
    private JPanel taoTrangDanhSach() {
        JPanel trang = new JPanel(new BorderLayout());
        trang.setBackground(Color.WHITE);
        trang.setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));

        JPanel noiDung = taoCotDoc();
        themKhoi(noiDung, taoNhan("Danh sách phiếu kiểm tra được phân công", 19, Font.BOLD,
                ThemeFlatLaf.MAU_CHU_CHINH), 2);
        themKhoi(noiDung, taoNhan("Phiếu mới có chấm đỏ. Phiếu quá giờ hẹn trả kết quả tự động đẩy lên đầu và tô nền đỏ nhạt.",
                12, Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU), 12);

        TheBoGocPanel khung = new TheBoGocPanel(new BorderLayout(), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN) {
            private static final long serialVersionUID = 1L;

            // Cập nhật chiều cao khi số dòng trong trang thay đổi.
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        khung.setBorder(BorderFactory.createEmptyBorder(14, 14, 12, 14));
        JPanel benTrong = taoCotDoc();
        themKhoi(benTrong, taoThanhTab(), 16);
        themKhoi(benTrong, taoThanhTimKiem(), 14);

        JPanel bang = new TheBoGocPanel(new BorderLayout(), 5, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        bang.setBorder(BorderFactory.createEmptyBorder(2, 1, 1, 1));
        JPanel ruotBang = taoCotDoc();
        bang.add(ruotBang);
        themKhoi(ruotBang, taoDauBang(), 0);
        themKhoi(ruotBang, pnlDong, 0);
        themKhoi(benTrong, bang, 12);
        themKhoi(benTrong, phanTrang, 0);
        phanTrang.datSuKienChuyenTrang(this::lamMoi);
        phanTrang.capNhatDuLieu(1, 0);
        khung.add(benTrong);
        themKhoi(noiDung, khung, 0);
        noiDung.add(Box.createVerticalGlue());
        themDongThongTin("Đang tải phiếu kiểm tra…");

        JScrollPane cuon = new JScrollPane(noiDung);
        cuon.getViewport().setBackground(Color.WHITE);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        trang.add(cuon, BorderLayout.CENTER);
        return trang;
    }

    // Tạo bốn tab và nhãn số lượng.
    private JPanel taoThanhTab() {
        JPanel thanh = new JPanel();
        thanh.setLayout(new BoxLayout(thanh, BoxLayout.X_AXIS));
        thanh.setOpaque(false);
        ButtonGroup nhom = new ButtonGroup();
        for (BoLoc muc : BoLoc.values()) {
            int i = muc.ordinal();
            JToggleButton nut = new JToggleButton(TEN_TAB[i]);
            nut.setFont(new Font(TEN_FONT, Font.BOLD, 12));
            nut.setFocusPainted(false);
            nut.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 7));
            nut.setContentAreaFilled(false);
            nut.setOpaque(false);
            demTab[i] = taoNhanMau("—", 4, Color.WHITE, ThemeFlatLaf.MAU_CHU_PHU);
            nut.setHorizontalAlignment(JToggleButton.LEFT);

            TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(), 5, ThemeFlatLaf.MAU_NEN_APP, null);
            the.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
            the.add(nut, BorderLayout.CENTER);
            JPanel viTriDem = new JPanel(new GridBagLayout());
            viTriDem.setOpaque(false);
            viTriDem.add(demTab[i]);
            the.add(viTriDem, BorderLayout.EAST);
            nut.setPreferredSize(new Dimension(nut.getPreferredSize().width, 34));
            nutTab[i] = nut;
            nhom.add(nut);
            the.setMaximumSize(new Dimension(the.getPreferredSize().width + 16, 34));
            thanh.add(the);
            thanh.add(Box.createHorizontalStrut(6));
            nut.addActionListener(e -> {
                boLoc = muc;
                capNhatMauTab();
                lamMoi(1);
            });
        }
        thanh.add(Box.createHorizontalGlue());
        nutTab[0].setSelected(true);
        capNhatMauTab();
        return thanh;
    }

    // Hiển thị phạm vi phiếu của tài khoản và lọc sau khi ngừng gõ.
    private JPanel taoThanhTimKiem() {
        JPanel thanh = new JPanel(new BorderLayout());
        thanh.setOpaque(false);
        txtTim.setFont(new Font(TEN_FONT, Font.PLAIN, 11));
        txtTim.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; focusWidth: 0; borderColor: #D1DFDC; focusedBorderColor: #9CD8BC; margin: 4,10,4,10");
        JLabel kinhLup = new JLabel(BieuTuongUtil.iconKinhLup(13, new Color(0x7E9493)));
        kinhLup.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 8));
        txtTim.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, null);
        txtTim.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_COMPONENT, kinhLup);
        txtTim.setPreferredSize(new Dimension(320, 32));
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
        thanh.add(txtTim, BorderLayout.WEST);

        // Phạm vi được cố định theo tài khoản, trình bày hai nhãn như Figma.
        TheBoGocPanel phamVi = new TheBoGocPanel(new FlowLayout(FlowLayout.LEFT, 6, 6),
                5, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        phamVi.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        phamVi.add(taoNhan("Lọc:", 11, Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU));
        JLabel tenNguoi = taoNhan("Phiếu của " + taiKhoan.getHoTen(), 11, Font.BOLD, ThemeFlatLaf.MAU_CHU_CHINH);
        tenNguoi.setIcon(BieuTuongUtil.iconMuiTenXuong(12, ThemeFlatLaf.MAU_CHU_PHU));
        tenNguoi.setHorizontalTextPosition(JLabel.LEFT);
        tenNguoi.setIconTextGap(6);
        phamVi.add(tenNguoi);
        phamVi.setToolTipText("Chỉ hiển thị phiếu được phân công cho tài khoản hiện tại.");
        JPanel viTriLoc = new JPanel(new GridBagLayout());
        viTriLoc.setOpaque(false);
        viTriLoc.add(phamVi);
        thanh.add(viTriLoc, BorderLayout.EAST);
        return thanh;
    }

    // Hủy áp dụng kết quả cũ khi nội dung tìm kiếm đã đổi.
    private void lenLichTimKiem() {
        lanYeuCau++;
        trangYeuCau = 1;
        henTimKiem.restart();
    }

    // Mở lại danh sách khi chọn Phiếu kiểm tra từ Sidebar.
    public void moDanhSach() {
        kiemTraXePanel = null;
        pnlChiTiet.removeAll();
        boCuc.show(pnlCacTrang, "DANH_SACH");
        lamMoi(1);
    }

    // Hỏi trước khi chuyển mục Sidebar nếu đang sửa kết quả.
    public boolean coTheDoiMuc() {
        return kiemTraXePanel == null || !kiemTraXePanel.isShowing() || kiemTraXePanel.coTheRoiTrang();
    }

    // Đưa con trỏ vào ô lọc của màn khi nhấn Ctrl+K.
    public void focusTimKiem() {
        if (txtTim.isShowing()) {
            txtTim.requestFocusInWindow();
            txtTim.selectAll();
        }
    }

    // Ghi nhận trang mới và tải dữ liệu trên luồng nền.
    private void lamMoi(int trang) {
        henTimKiem.stop();
        trangYeuCau = trang;
        lanYeuCau++;
        if (!dangTai) {
            taiTrang();
        }
    }

    // Chỉ áp dụng kết quả còn khớp với tab và từ khóa hiện tại.
    private void taiTrang() {
        dangTai = true;
        int lan = lanYeuCau;
        int trang = trangYeuCau;
        BoLoc muc = boLoc;
        String tuKhoa = txtTim.getText().trim();
        Thread luong = new Thread(() -> {
            try {
                TrangPhieu ketQua = dao.layTrang(taiKhoan.getNhanVien().getMaNhanVien(), tuKhoa, muc, trang);
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanYeuCau) {
                        hienTrang(ketQua);
                    }
                    ketThucTaiTrang(lan);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanYeuCau) {
                        themDongThongTin("Không tải được phiếu kiểm tra.");
                        pnlDong.setToolTipText(ex.getMessage());
                        phanTrang.capNhatDuLieu(1, 0);
                    }
                    ketThucTaiTrang(lan);
                });
            }
        }, "garage-danh-sach-phieu");
        luong.setDaemon(true);
        luong.start();
    }

    // Tải tiếp nếu bộ lọc đổi khi truy vấn trước đang chạy.
    private void ketThucTaiTrang(int lan) {
        dangTai = false;
        if (lan != lanYeuCau && !henTimKiem.isRunning()) {
            taiTrang();
        }
    }

    // Thay dữ liệu ở bảng và cập nhật số lượng của các tab.
    private void hienTrang(TrangPhieu trang) {
        pnlDong.removeAll();
        pnlDong.setToolTipText(null);
        for (BoLoc muc : BoLoc.values()) {
            demTab[muc.ordinal()].setText(String.valueOf(trang.getSoLuong(muc)));
        }
        LocalDateTime hienTai = LocalDateTime.now();
        int soDong = trang.getDanhSach().size();
        for (int i = 0; i < soDong; i++) {
            themKhoi(pnlDong, taoDongPhieu(trang.getDanhSach().get(i), hienTai, i < soDong - 1), 0);
        }
        if (trang.getDanhSach().isEmpty()) {
            themDongThongTin("Không có phiếu phù hợp.");
        }
        phanTrang.capNhatDuLieu(trang.getTrang(), trang.getSoLuong(boLoc));
        pnlDong.revalidate();
        pnlDong.repaint();
    }

    // Dùng màu xanh cho tab đang chọn và đỏ cho số phiếu cần chú ý.
    private void capNhatMauTab() {
        for (BoLoc muc : BoLoc.values()) {
            int i = muc.ordinal();
            Color nen = muc == boLoc ? ThemeFlatLaf.MAU_CHINH_NHE : ThemeFlatLaf.MAU_NEN_APP;
            nutTab[i].setBackground(nen);
            TheBoGocPanel the = (TheBoGocPanel) nutTab[i].getParent();
            the.setMauNenBoGoc(nen);
            the.setMauVienBoGoc(muc == boLoc ? ThemeFlatLaf.MAU_CHINH_VIEN : null);
            nutTab[i].setForeground(muc == boLoc ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_PHU);
            boolean canChuY = i < 2;
            demTab[i].setMauNen(canChuY ? ThemeFlatLaf.MAU_DO_DAM : Color.WHITE);
            demTab[i].setForeground(canChuY ? Color.WHITE : ThemeFlatLaf.MAU_CHU_PHU);
        }
    }

    // Dùng cùng tỉ lệ cột cho tiêu đề và các dòng nội dung.
    private JPanel taoDauBang() {
        JPanel dong = taoDongBang(new Color(0xE8EFED), 31, true);
        String[] cot = {"PHIẾU / BIỂN SỐ", "XE & YÊU CẦU KHÁCH", "GIỜ NHẬN / HẸN", "TRẠNG THÁI", "THAO TÁC"};
        for (int i = 0; i < cot.length; i++) {
            themCot(dong, taoNhan(cot[i], 10, Font.BOLD, ThemeFlatLaf.MAU_CHU_PHU), i);
        }
        return dong;
    }

    // Gắn trạng thái, chấm đỏ và thao tác của đúng đối tượng phiếu.
    private JPanel taoDongPhieu(PhieuTiepNhan phieu, LocalDateTime hienTai, boolean keDuoi) {
        long phutTre = phieu.tinhSoPhutTre(hienTai);
        Color nen = phutTre > 0 ? MAU_DONG_TRE : phieu.isPhieuMoi() ? MAU_DONG_MOI : Color.WHITE;
        JPanel dong = taoDongBang(nen, 52, keDuoi);
        JLabel ma = taoNhan(phieu.getMaPhieu() + " · " + phieu.getXe().getBienSo(), 12, Font.BOLD,
                ThemeFlatLaf.MAU_CHU_CHINH);
        if (phieu.isPhieuMoi()) {
            ma.setIcon(BieuTuongUtil.iconChamTron(8, ThemeFlatLaf.MAU_DO_DAM));
            ma.setIconTextGap(5);
        }
        themCot(dong, ma, 0);

        String yeuCau = phieu.getXe().ghepTenXe() + " · " + phieu.getYeuCauKhachHang();
        if (phieu.isXeQuayLai() && phieu.getPhieuGoc() != null) {
            yeuCau += " (Liên kết " + phieu.getPhieuGoc().getMaPhieu() + ")";
        }
        themCot(dong, taoOYeuCau(dong, yeuCau), 1);

        String gioHen = phieu.getGioHen() == null ? "Chưa hẹn" : "Hẹn " + DINH_DANG_GIO.format(phieu.getGioHen());
        JLabel gio = taoNhan(DINH_DANG_GIO.format(phieu.getThoiGianNhan()) + " · " + gioHen,
                11, Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU);
        if (phieu.getGioHen() != null) {
            gio.setToolTipText("Hẹn " + DINH_DANG_NGAY.format(phieu.getGioHen()));
        }
        themCot(dong, gio, 2);

        JPanel trangThai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        trangThai.setOpaque(false);
        trangThai.add(taoTrangThai(phieu, phutTre));
        themCot(dong, trangThai, 3);

        boolean nutPhu = phieu.isXeQuayLai() || phieu.isDaKiemTra();
        String tenNut = phieu.isXeQuayLai() ? "Mở đối chiếu" : phieu.isDaKiemTra() ? "Xem phiếu"
                : phutTre > 0 ? "Kiểm tra ngay" : "Mở kiểm tra";
        JButton nut = nutPhu ? ThemeFlatLaf.taoNutPhu(tenNut) : ThemeFlatLaf.taoNutChinh(tenNut);
        nut.setFont(new Font(TEN_FONT, Font.BOLD, 12));
        nut.setBorderPainted(nutPhu);
        nut.putClientProperty(FlatClientProperties.STYLE, "arc: 9; margin: 6,13,6,13; borderColor: #D1DFDC");
        nut.addActionListener(e -> moPhieu(phieu));
        JPanel thaoTac = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        thaoTac.setOpaque(false);
        thaoTac.add(nut);
        themCot(dong, thaoTac, 4);
        return dong;
    }

    // Ưu tiên nhãn trễ, sau đó đến trạng thái hoàn tất và loại phiếu.
    private NhanBoGocLabel taoTrangThai(PhieuTiepNhan phieu, long phutTre) {
        if (phutTre > 0) {
            return taoNhanMau("Trễ " + phutTre + " phút", 4, ThemeFlatLaf.MAU_DO_NEN, ThemeFlatLaf.MAU_DO_CHU);
        }
        if (phieu.isDaKiemTra()) {
            return taoNhanMau("Đã kiểm tra", 4, ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH);
        }
        if (phieu.isXeQuayLai()) {
            return taoNhanMau("Xe quay lại", 4, ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_CHU);
        }
        if (phieu.isPhieuMoi()) {
            return taoNhanMau("Phiếu mới · Chờ KT", 4, ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH);
        }
        String nhan = boLoc == BoLoc.CHUA_KIEM_TRA_DU ? "Chưa kiểm tra đủ" : "Chờ kiểm tra";
        return taoNhanMau(nhan, 4, ThemeFlatLaf.MAU_NEN_APP, ThemeFlatLaf.MAU_CHU_PHU);
    }

    // Mở thông tin phiếu trong vùng nội dung để sẵn điểm nối màn 02.3 hoặc 02.7.
    private void moPhieu(PhieuTiepNhan phieu) {
        if (!phieu.isXeQuayLai()) {
            moKiemTraXe(phieu);
            return;
        }
        pnlChiTiet.removeAll();
        pnlChiTiet.setBackground(Color.WHITE);
        pnlChiTiet.setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));
        JPanel noiDung = taoCotDoc();
        JButton quayLai = ThemeFlatLaf.taoNutPhu("‹ Danh sách phiếu");
        quayLai.addActionListener(e -> {
            boCuc.show(pnlCacTrang, "DANH_SACH");
            lamMoi(phanTrang.getTrangHienTai());
        });
        noiDung.add(quayLai);
        noiDung.add(Box.createVerticalStrut(12));
        themKhoi(noiDung, taoNhan("Phiếu " + phieu.getMaPhieu(), 19, Font.BOLD, ThemeFlatLaf.MAU_CHU_CHINH), 12);
        themKhoi(noiDung, taoNhan("Xe: " + phieu.getXe().ghepTenXe() + " · " + phieu.getXe().getBienSo(),
                12, Font.PLAIN, ThemeFlatLaf.MAU_CHU_CHINH), 8);
        themKhoi(noiDung, taoNhan("Khách hàng: " + phieu.getKhachHang().getHoTen() + " · " + phieu.getKhachHang().getSoDienThoai(),
                12, Font.PLAIN, ThemeFlatLaf.MAU_CHU_CHINH), 8);
        if (phieu.getPhieuGoc() != null) {
            themKhoi(noiDung, taoNhan("Phiếu gốc: " + phieu.getPhieuGoc().getMaPhieu(),
                    12, Font.PLAIN, ThemeFlatLaf.MAU_CHU_CHINH), 8);
        }
        themKhoi(noiDung, taoNhan("Yêu cầu khách hàng", 12, Font.BOLD, ThemeFlatLaf.MAU_CHU_CHINH), 4);
        JTextArea yeuCau = new JTextArea(phieu.getYeuCauKhachHang(), 4, 36);
        yeuCau.setFont(new Font(TEN_FONT, Font.PLAIN, 12));
        yeuCau.setEditable(false);
        yeuCau.setLineWrap(true);
        yeuCau.setWrapStyleWord(true);
        noiDung.add(new JScrollPane(yeuCau));
        pnlChiTiet.add(noiDung, BorderLayout.NORTH);
        boCuc.show(pnlCacTrang, "CHI_TIET");
        pnlChiTiet.revalidate();
        pnlChiTiet.repaint();
        if (phieu.isPhieuMoi()) {
            danhDauDaXem(phieu);
        }
    }

    // Truyền đúng phiếu được chọn sang 02.3, giữ trang hiện tại khi quay lại.
    private void moKiemTraXe(PhieuTiepNhan phieu) {
        pnlChiTiet.removeAll();
        pnlChiTiet.setBorder(BorderFactory.createEmptyBorder());
        kiemTraXePanel = new KiemTraXePanel(taiKhoan, phieu, () -> {
            kiemTraXePanel = null;
            capNhatTieuDe.accept("Phiếu kiểm tra");
            pnlChiTiet.removeAll();
            boCuc.show(pnlCacTrang, "DANH_SACH");
            lamMoi(phanTrang.getTrangHienTai());
        }, sangBaoGia, lamMoiChamDo);
        pnlChiTiet.add(kiemTraXePanel);
        capNhatTieuDe.accept("Kiểm tra xe · " + phieu.getMaPhieu());
        boCuc.show(pnlCacTrang, "CHI_TIET");
        if (phieu.isPhieuMoi()) {
            danhDauDaXem(phieu);
        }
    }

    // Cập nhật chấm đỏ sau khi mở phiếu mới.
    private void danhDauDaXem(PhieuTiepNhan phieu) {
        Thread luong = new Thread(() -> {
            try {
                dao.danhDauDaXem(taiKhoan.getNhanVien().getMaNhanVien(), phieu.getMaPhieu());
                SwingUtilities.invokeLater(() -> {
                    lamMoiChamDo.run();
                    lamMoi(phanTrang.getTrangHienTai());
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> javax.swing.JOptionPane.showMessageDialog(this,
                        "Không thể đánh dấu phiếu đã xem: " + ex.getMessage()));
            }
        }, "garage-danh-dau-phieu");
        luong.setDaemon(true);
        luong.start();
    }

    // Xuống dòng theo chiều rộng thực của cột và tăng chiều cao hàng khi cần.
    private JTextArea taoOYeuCau(JPanel dong, String noiDung) {
        JTextArea o = new JTextArea(noiDung);
        o.setFont(new Font(TEN_FONT, Font.PLAIN, 12));
        o.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        o.setOpaque(false);
        o.setEditable(false);
        o.setLineWrap(true);
        o.setWrapStyleWord(true);
        o.setBorder(BorderFactory.createEmptyBorder());
        o.setFocusable(false);
        Runnable canChieuCao = () -> {
            int rong = o.getWidth();
            if (rong <= 0) {
                return;
            }
            o.setSize(rong, Short.MAX_VALUE);
            int caoChu = o.getPreferredSize().height;
            int caoDong = Math.max(52, caoChu + 20);
            JPanel oCot = (JPanel) o.getParent();
            if (oCot.getPreferredSize().height != caoChu || dong.getPreferredSize().height != caoDong) {
                oCot.setPreferredSize(new Dimension(0, caoChu));
                dong.setPreferredSize(new Dimension(1, caoDong));
                dong.setMaximumSize(new Dimension(Integer.MAX_VALUE, caoDong));
                for (Container cha = dong.getParent(); cha != null && cha != this; cha = cha.getParent()) {
                    if (cha.getLayout() instanceof BoxLayout boCucDoc) {
                        boCucDoc.invalidateLayout(cha);
                    }
                }
                revalidate();
            }
            o.setSize(rong, caoChu);
        };
        dong.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                SwingUtilities.invokeLater(canChieuCao);
            }
        });
        return o;
    }

    // Vẽ một hàng với đường phân cách ngang và chiều cao theo Figma.
    private JPanel taoDongBang(Color nen, int cao, boolean keDuoi) {
        JPanel dong = new JPanel(new GridBagLayout());
        dong.setBackground(nen);
        dong.setPreferredSize(new Dimension(1, cao));
        dong.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, keDuoi ? 1 : 0, 0, ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(0, 12, 0, 12)));
        return dong;
    }

    // Chia chiều rộng theo cột, cho phép rút gọn chữ khi cửa sổ nhỏ.
    private void themCot(JPanel dong, JComponent noiDung, int cot) {
        JPanel o = new JPanel(new BorderLayout());
        o.setOpaque(false);
        o.setPreferredSize(new Dimension(0, noiDung.getPreferredSize().height));
        o.add(noiDung, BorderLayout.CENTER);
        GridBagConstraints viTri = new GridBagConstraints();
        viTri.gridx = cot;
        viTri.weightx = DO_RONG_COT[cot];
        viTri.fill = GridBagConstraints.HORIZONTAL;
        viTri.insets.right = cot == DO_RONG_COT.length - 1 ? 0 : 14;
        dong.add(o, viTri);
    }

    // Hiển thị trạng thái chờ tải, lỗi hoặc danh sách trống.
    private void themDongThongTin(String thongTin) {
        pnlDong.removeAll();
        JLabel nhan = taoNhan(thongTin, 12, Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU);
        nhan.setBorder(BorderFactory.createEmptyBorder(14, 12, 14, 12));
        themKhoi(pnlDong, nhan, 0);
        pnlDong.revalidate();
        pnlDong.repaint();
    }

    // Tạo cột bố cục dùng BoxLayout như các màn Swing của nhóm.
    private static JPanel taoCotDoc() {
        JPanel cot = new JPanel() {
            private static final long serialVersionUID = 1L;

            // Chiều cao thay đổi theo dữ liệu trong cột.
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        cot.setLayout(new BoxLayout(cot, BoxLayout.Y_AXIS));
        cot.setOpaque(false);
        return cot;
    }

    // Đặt khối theo chiều dọc, giới hạn chiều cao theo nội dung Swing.
    private static void themKhoi(JPanel cot, JComponent khoi, int khoangCach) {
        khoi.setAlignmentX(LEFT_ALIGNMENT);
        if (!(khoi.getLayout() instanceof BoxLayout) && !(khoi instanceof TheBoGocPanel)) {
            khoi.setMaximumSize(new Dimension(Integer.MAX_VALUE, khoi.getPreferredSize().height));
        }
        cot.add(khoi);
        if (khoangCach > 0) {
            cot.add(Box.createVerticalStrut(khoangCach));
        }
    }

    // Ưu tiên Noto Sans theo thiết kế và dùng font của nhóm khi chưa cài.
    private static String layTenFont() {
        for (String ten : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            if ("Noto Sans".equals(ten)) {
                return ten;
            }
        }
        return ThemeFlatLaf.TEN_FONT;
    }

    // Đặt rõ font và màu thay vì lấy typography mặc định của Swing.
    private static JLabel taoNhan(String chu, int co, int kieu, Color mau) {
        JLabel nhan = new JLabel(chu);
        nhan.putClientProperty("html.disable", true);
        nhan.setFont(new Font(TEN_FONT, kieu, co));
        nhan.setForeground(mau);
        nhan.setToolTipText(chu);
        return nhan;
    }

    // Dùng component bo góc chung cho nhãn trạng thái và số đếm.
    private static NhanBoGocLabel taoNhanMau(String chu, int boGoc, Color nen, Color mauChu) {
        NhanBoGocLabel nhan = new NhanBoGocLabel(chu, boGoc, nen, mauChu, null, 2, 7);
        nhan.setFont(new Font(TEN_FONT, Font.BOLD, 11));
        return nhan;
    }
}
