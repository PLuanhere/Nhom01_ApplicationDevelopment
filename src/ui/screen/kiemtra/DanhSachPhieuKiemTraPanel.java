package ui.screen.kiemtra;

import com.formdev.flatlaf.FlatClientProperties;
import dao.DanhSachPhieuKiemTraDAO;
import dao.DanhSachPhieuKiemTraDAO.BoLoc;
import dao.DanhSachPhieuKiemTraDAO.TrangPhieu;
import dao.KiemTraXeDAO;
import entity.PhieuTiepNhan;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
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
import ui.component.DongBangPanel;
import ui.component.BangTuyBienPanel;
import utils.BieuTuongUtil;

// Màn 02.2: tìm, lọc và mở các phiếu được giao cho nhân viên kiểm tra.
public class DanhSachPhieuKiemTraPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final double[] DO_RONG_COT = {210, 300, 150, 200, 160};
    private static final Color MAU_DONG_TRE = new Color(0xFFF5F5);
    private static final Color MAU_DONG_MOI = new Color(0xF5FBF8);
    private static final String[] TEN_TAB = {"Chờ kiểm tra", "Trễ hẹn", "Chưa kiểm tra đủ", "Đã kiểm tra"};

    private static final int DEM_VIEN_BANG = 1;
    private static final int DEM_NGANG_DONG = 12;

    private final transient TaiKhoan taiKhoan;
    private final transient Runnable lamMoiChamDo;
    private final transient Consumer<String> sangBaoGia;
    private final transient Consumer<String> capNhatTieuDe;
    private KiemTraXePanel kiemTraXePanel;
    private KiemTraXeQuayLaiPanel xeQuayLaiPanel;
    private final transient DanhSachPhieuKiemTraDAO dao;
    private final transient KiemTraXeDAO kiemTraDAO;

    // Khung danh sách và phần xem thông tin phiếu nằm trong cùng màn.
    private final CardLayout boCuc = new CardLayout();
    private final JPanel pnlCacTrang = new JPanel(boCuc);
    private final JPanel pnlChiTiet = new JPanel(new BorderLayout());
    private final BangTuyBienPanel pnlDong = new BangTuyBienPanel(taoDauBang());
    private final PhanTrangPanel phanTrang = new PhanTrangPanel(DEM_VIEN_BANG + DEM_NGANG_DONG);
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Tìm biển số hoặc mã phiếu...", 25);
    private final JToggleButton[] nutTab = new JToggleButton[BoLoc.values().length];
    private final NhanBoGocLabel[] demTab = new NhanBoGocLabel[BoLoc.values().length];
    private final Timer henTimKiem;
    private BoLoc boLoc = BoLoc.CHO_KIEM_TRA;
    private int lanYeuCau;
    private int trangYeuCau = 1;
    private boolean dangTai;
    private String maPhieuCanFocus;

    public DanhSachPhieuKiemTraPanel(TaiKhoan taiKhoan, Runnable lamMoiChamDo, Runnable sangBaoGia,
            Consumer<String> capNhatTieuDe) {
        this(taiKhoan, lamMoiChamDo, ma -> sangBaoGia.run(), capNhatTieuDe);
    }

    public DanhSachPhieuKiemTraPanel(TaiKhoan taiKhoan, Runnable lamMoiChamDo, Consumer<String> sangBaoGia,
            Consumer<String> capNhatTieuDe) {
        this(taiKhoan, lamMoiChamDo, sangBaoGia, capNhatTieuDe,
                new DanhSachPhieuKiemTraDAO(), new KiemTraXeDAO());
    }

    // Cho phép kiểm thử tải danh sách và lưu phiếu mà không truy cập CSDL thật.
    public DanhSachPhieuKiemTraPanel(TaiKhoan taiKhoan, Runnable lamMoiChamDo, Consumer<String> sangBaoGia,
            Consumer<String> capNhatTieuDe, DanhSachPhieuKiemTraDAO dao, KiemTraXeDAO kiemTraDAO) {
        super(new BorderLayout());
        this.dao = java.util.Objects.requireNonNull(dao);
        this.kiemTraDAO = java.util.Objects.requireNonNull(kiemTraDAO);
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
        trang.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        trang.setBorder(BorderFactory.createEmptyBorder(15, 22, 16, 22));

        JPanel pnlTieuDe = taoCotDoc();
        themKhoi(pnlTieuDe, taoNhan("Danh sách phiếu kiểm tra được phân công", 19, Font.BOLD,
                ThemeFlatLaf.MAU_CHU_CHINH), 2);
        themKhoi(pnlTieuDe, taoNhan("Phiếu mới có chấm đỏ. Phiếu quá giờ hẹn trả kết quả tự động đẩy lên đầu và tô nền đỏ nhạt.",
                12, Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU), 12);

        trang.add(pnlTieuDe, BorderLayout.NORTH);
        TheBoGocPanel khung = new TheBoGocPanel(new BorderLayout(), 8, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        khung.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        JPanel pnlBoLoc = taoCotDoc();
        pnlBoLoc.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        themKhoi(pnlBoLoc, taoThanhTab(), 12);
        themKhoi(pnlBoLoc, taoThanhTimKiem(), 0);
        khung.add(pnlBoLoc, BorderLayout.NORTH);
        khung.add(pnlDong, BorderLayout.CENTER);
        khung.add(phanTrang, BorderLayout.SOUTH);
        phanTrang.datSuKienChuyenTrang(this::lamMoi);
        phanTrang.capNhatDuLieu(1, 0);
        themDongThongTin("Đang tải phiếu kiểm tra…");
        // Chỉ cuộn dữ liệu; khung bảng giãn hết vùng còn lại, phân trang luôn hiện.
        trang.add(khung, BorderLayout.CENTER);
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
            nut.setFont(ThemeFlatLaf.FONT_CHU_DAM);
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
                maPhieuCanFocus = null;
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
        JPanel thanh = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        thanh.setOpaque(false);
        txtTim.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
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
        JButton btnLamMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnLamMoi.putClientProperty(FlatClientProperties.MINIMUM_WIDTH, 108);
        btnLamMoi.addActionListener(suKien -> lamMoi(trangYeuCau));
        thanh.add(txtTim);
        thanh.add(Box.createHorizontalStrut(8));
        thanh.add(btnLamMoi);
        return thanh;
    }

    // Hủy áp dụng kết quả cũ khi nội dung tìm kiếm đã đổi.
    private void lenLichTimKiem() {
        maPhieuCanFocus = null;
        lanYeuCau++;
        trangYeuCau = 1;
        henTimKiem.restart();
    }

    // Mở lại danh sách khi chọn Phiếu kiểm tra từ Sidebar.
    public void moDanhSach() {
        maPhieuCanFocus = null;
        kiemTraXePanel = null;
        xeQuayLaiPanel = null;
        pnlChiTiet.removeAll();
        boCuc.show(pnlCacTrang, "DANH_SACH");
        lamMoi(1);
    }

    // Mở tab tương ứng với thẻ Tổng quan, bắt đầu ở trang đầu.
    public void moDanhSach(BoLoc muc) {
        boLoc = muc;
        nutTab[muc.ordinal()].setSelected(true);
        capNhatMauTab();
        txtTim.setText("");
        moDanhSach();
    }

    // Hỏi trước khi chuyển mục Sidebar nếu đang sửa kết quả.
    public boolean coTheDoiMuc() {
        boolean roiKiemTra = kiemTraXePanel == null || !kiemTraXePanel.isShowing() || kiemTraXePanel.coTheRoiTrang();
        return roiKiemTra && (xeQuayLaiPanel == null || !xeQuayLaiPanel.isShowing() || xeQuayLaiPanel.coTheRoiTrang());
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
                        pnlDong.datLoi(ex.getMessage());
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
        pnlDong.xoaDuLieu();
        pnlDong.setToolTipText(null);
        for (BoLoc muc : BoLoc.values()) {
            demTab[muc.ordinal()].setText(String.valueOf(trang.getSoLuong(muc)));
        }
        LocalDateTime hienTai = LocalDateTime.now();
        int soDong = trang.getDanhSach().size();
        for (int i = 0; i < soDong; i++) {
            pnlDong.themDong(taoDongPhieu(trang.getDanhSach().get(i), hienTai, i < soDong - 1));
        }
        if (trang.getDanhSach().isEmpty()) {
            themDongThongTin("Không có phiếu phù hợp.");
        }
        phanTrang.capNhatDuLieu(trang.getTrang(), trang.getSoLuong(boLoc));
        pnlDong.capNhatHienThi();
        for (int i = 0; i < soDong; i++) {
            if (trang.getDanhSach().get(i).getMaPhieu().equals(maPhieuCanFocus)) {
                int chiSo = i;
                int lan = lanYeuCau;
                maPhieuCanFocus = null;
                // Chờ CardLayout và bảng hoàn tất bố cục trước khi lấy focus/cuộn tới dòng.
                SwingUtilities.invokeLater(() -> {
                    if (lan == lanYeuCau && kiemTraXePanel == null && xeQuayLaiPanel == null) {
                        pnlDong.chonDong(chiSo);
                    }
                });
                break;
            }
        }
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
    private DongBangPanel taoDauBang() {
        return DongBangPanel.taoDauBang(DO_RONG_COT, "PHIẾU / BIỂN SỐ", "XE & YÊU CẦU KHÁCH",
                "GIỜ NHẬN / HẸN", "TRẠNG THÁI", "THAO TÁC");
    }

    // Gắn trạng thái, chấm đỏ và thao tác của đúng đối tượng phiếu.
    private JPanel taoDongPhieu(PhieuTiepNhan phieu, LocalDateTime hienTai, boolean keDuoi) {
        long phutTre = phieu.tinhSoPhutTre(hienTai);
        Color nen = phutTre > 0 ? MAU_DONG_TRE : phieu.isPhieuMoi() ? MAU_DONG_MOI : Color.WHITE;
        DongBangPanel dong = new DongBangPanel(DO_RONG_COT, nen, 52, false, keDuoi);
        JLabel ma = taoNhan(phieu.getMaPhieu() + " · " + phieu.getXe().getBienSo(), 12, Font.BOLD,
                ThemeFlatLaf.MAU_CHU_CHINH);
        if (phieu.isPhieuMoi()) {
            ma.setIcon(BieuTuongUtil.iconChamTron(8, ThemeFlatLaf.MAU_DO_DAM));
            ma.setIconTextGap(5);
        }
        dong.themCot(ma, 0);

        String yeuCau = phieu.getXe().ghepTenXe() + " · " + phieu.getYeuCauKhachHang();
        if (phieu.isXeQuayLai() && phieu.getPhieuGoc() != null) {
            yeuCau += " (Liên kết " + phieu.getPhieuGoc().getMaPhieu() + ")";
        }
        dong.themCotVanBan(yeuCau, ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_CHINH, null, 1);

        String gioHen = phieu.getGioHen() == null ? "Chưa hẹn" : "Hẹn " + DINH_DANG_GIO.format(phieu.getGioHen());
        JLabel gio = taoNhan(DINH_DANG_GIO.format(phieu.getThoiGianNhan()) + " · " + gioHen,
                11, Font.PLAIN, ThemeFlatLaf.MAU_CHU_PHU);
        if (phieu.getGioHen() != null) {
            gio.setToolTipText("Hẹn " + DINH_DANG_NGAY.format(phieu.getGioHen()));
        }
        dong.themCot(gio, 2);

        dong.themCotGon(taoTrangThai(phieu, phutTre), 3);

        boolean nutPhu = phieu.isXeQuayLai() || phieu.isDaKiemTra();
        String tenNut = phieu.isXeQuayLai() ? "Mở đối chiếu" : phieu.isDaKiemTra() ? "Xem phiếu"
                : phutTre > 0 ? "Kiểm tra ngay" : "Mở kiểm tra";
        JButton nut = nutPhu ? ThemeFlatLaf.taoNutPhu(tenNut) : ThemeFlatLaf.taoNutChinh(tenNut);
        nut.addActionListener(e -> moPhieu(phieu));
        dong.themCotGon(nut, 4);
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

    // Chọn màn kiểm tra thường hoặc đối chiếu xe quay lại theo loại phiếu.
    private void moPhieu(PhieuTiepNhan phieu) {
        if (!phieu.isXeQuayLai()) {
            moKiemTraXe(phieu);
            return;
        }
        pnlChiTiet.removeAll();
        pnlChiTiet.setBorder(BorderFactory.createEmptyBorder());
        xeQuayLaiPanel = new KiemTraXeQuayLaiPanel(phieu, this::quayLaiTuXeQuayLai,
                () -> sangBaoGia.accept(phieu.getMaPhieu()), lamMoiChamDo);
        pnlChiTiet.add(xeQuayLaiPanel, BorderLayout.CENTER);
        capNhatTieuDe.accept("Kiểm tra xe quay lại · " + phieu.getMaPhieu());
        boCuc.show(pnlCacTrang, "CHI_TIET");
        if (phieu.isPhieuMoi()) {
            danhDauDaXem(phieu);
        }
    }

    // Trở lại danh sách ở đúng trang đã mở phiếu quay lại.
    private void quayLaiTuXeQuayLai() {
        xeQuayLaiPanel = null;
        capNhatTieuDe.accept("Phiếu kiểm tra");
        pnlChiTiet.removeAll();
        boCuc.show(pnlCacTrang, "DANH_SACH");
        lamMoi(phanTrang.getTrangHienTai());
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
        }, () -> sangBaoGia.accept(phieu.getMaPhieu()), lamMoiChamDo,
                () -> quayLaiSauLuuTam(phieu.getMaPhieu()), kiemTraDAO);
        pnlChiTiet.add(kiemTraXePanel);
        capNhatTieuDe.accept("Kiểm tra xe · " + phieu.getMaPhieu());
        boCuc.show(pnlCacTrang, "CHI_TIET");
        if (phieu.isPhieuMoi()) {
            danhDauDaXem(phieu);
        }
    }

    // Hiển thị ngay phiếu vừa lưu, không để từ khóa/trang cũ che khuất kết quả.
    private void quayLaiSauLuuTam(String maPhieu) {
        kiemTraXePanel = null;
        xeQuayLaiPanel = null;
        pnlChiTiet.removeAll();
        capNhatTieuDe.accept("Phiếu kiểm tra");
        boLoc = BoLoc.CHUA_KIEM_TRA_DU;
        nutTab[boLoc.ordinal()].setSelected(true);
        capNhatMauTab();
        txtTim.setText(maPhieu);
        maPhieuCanFocus = maPhieu;
        boCuc.show(pnlCacTrang, "DANH_SACH");
        lamMoi(1);
    }

    // Cập nhật chấm đỏ sau khi mở phiếu mới.
    private void danhDauDaXem(PhieuTiepNhan phieu) {
        int lan = lanYeuCau;
        Thread luong = new Thread(() -> {
            try {
                dao.danhDauDaXem(taiKhoan.getNhanVien().getMaNhanVien(), phieu.getMaPhieu());
                SwingUtilities.invokeLater(() -> {
                    lamMoiChamDo.run();
                    // Không để callback của phiếu mới xóa lựa chọn sau khi lưu tạm/đổi bộ lọc.
                    if (lan == lanYeuCau) {
                        lamMoi(phanTrang.getTrangHienTai());
                    }
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> javax.swing.JOptionPane.showMessageDialog(this,
                        "Không thể đánh dấu phiếu đã xem: " + ex.getMessage()));
            }
        }, "garage-danh-dau-phieu");
        luong.setDaemon(true);
        luong.start();
    }

    // Căn giữa vùng bảng cho trạng thái chờ tải, lỗi hoặc danh sách trống.
    private void themDongThongTin(String thongTin) {
        pnlDong.hienThongTinGiua(thongTin);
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

    // Đặt rõ font và màu thay vì lấy typography mặc định của Swing.
    private static JLabel taoNhan(String chu, int co, int kieu, Color mau) {
        JLabel nhan = new JLabel(chu);
        nhan.putClientProperty("html.disable", true);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_THUONG.deriveFont(kieu, (float) co));
        nhan.setForeground(mau);
        nhan.setToolTipText(chu);
        return nhan;
    }

    // Dùng component bo góc chung cho nhãn trạng thái và số đếm.
    private static NhanBoGocLabel taoNhanMau(String chu, int boGoc, Color nen, Color mauChu) {
        NhanBoGocLabel nhan = new NhanBoGocLabel(chu, boGoc, nen, mauChu, null, 2, 7);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        return nhan;
    }
}
