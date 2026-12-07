package ui.screen.kiemtra;

import com.formdev.flatlaf.FlatClientProperties;
import dao.KiemTraXeDAO;
import entity.BaoCaoKiemTra;
import entity.ChiTietKiemTra;
import entity.ChiTietKiemTra.TrangThai;
import entity.PhieuTiepNhan;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.AWTEvent;
import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import javax.swing.Scrollable;
import java.awt.event.AWTEventListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.Icon;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import utils.BieuTuongUtil;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import ui.component.NhanBoGocLabel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.component.DongBangPanel;
import ui.component.BangTuyBienPanel;

// Màn 02.3: ghi kết quả kiểm tra trực tiếp trên từng hạng mục.
public class KiemTraXePanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final double[] DO_RONG_COT = {210, 175, 380, 135};

    private final TaiKhoan taiKhoan;
    private final PhieuTiepNhan phieu;
    private final Runnable quayLai;
    private final Runnable sangBaoGia;
    private final Runnable capNhatThongBao;
    private final KiemTraXeDAO dao;
    private final JPanel noiDung = new NoiDungCuon();
    private final BangTuyBienPanel danhSach = BangTuyBienPanel.taoTrongTrang(DongBangPanel.taoDauBang(DO_RONG_COT,
            "HẠNG MỤC KIỂM TRA", "TRẠNG THÁI", "KẾT QUẢ", "THAO TÁC"));
    private final List<DongHangMuc> cacDong = new ArrayList<>();
    private final JCheckBox locChuaKiemTra = new JCheckBox("Chỉ mục chưa kiểm tra");
    private final JButton btnThem = ThemeFlatLaf.taoNutPhu("+ Thêm dòng hạng mục (Inline)");
    private final JButton btnLuuTam = ThemeFlatLaf.taoNutPhu("Lưu tạm (Còn mục chưa KT)");
    private final JButton btnHoanTat = ThemeFlatLaf.taoNutChinh("Lưu kết quả & Sang lập báo giá");
    private final JButton btnQuayLai = ThemeFlatLaf.taoNutPhu("Quay lại");
    private final Icon iconHoanTat = BieuTuongUtil.iconDauTich(12, ThemeFlatLaf.MAU_CHINH);
    private final NhanBoGocLabel lblKiemTra = new NhanBoGocLabel("", 4, ThemeFlatLaf.MAU_CHINH_NHE,
            ThemeFlatLaf.MAU_CHINH, null, 3, 8);
    private BaoCaoKiemTra baoCao;
    private boolean daSua;
    private boolean dangXuLy;
    private final AWTEventListener ngheBamNgoaiO = this::boFocusKhiBamNgoaiO;

    public KiemTraXePanel(TaiKhoan taiKhoan, PhieuTiepNhan phieu, Runnable quayLai, Runnable sangBaoGia,
            Runnable capNhatThongBao) {
        this(taiKhoan, phieu, quayLai, sangBaoGia, capNhatThongBao, new KiemTraXeDAO());
    }

    // Cho phép kiểm thử luồng tải/lưu bằng DAO giả mà không truy cập CSDL thật.
    public KiemTraXePanel(TaiKhoan taiKhoan, PhieuTiepNhan phieu, Runnable quayLai, Runnable sangBaoGia,
            Runnable capNhatThongBao, KiemTraXeDAO dao) {
        super(new BorderLayout());
        this.dao = java.util.Objects.requireNonNull(dao);
        setFocusable(true);
        this.taiKhoan = taiKhoan;
        this.phieu = phieu;
        this.quayLai = quayLai;
        this.sangBaoGia = sangBaoGia;
        this.capNhatThongBao = capNhatThongBao;
        noiDung.setBorder(BorderFactory.createEmptyBorder(15, 22, 18, 22));
        JScrollPane cuon = new JScrollPane(noiDung);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.getViewport().setBackground(Color.WHITE);
        cuon.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        add(cuon);
        lblKiemTra.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        dinhDangNut(btnQuayLai, "#D1DFDC", 6, 11);
        btnQuayLai.setIcon(new MuiTenQuayLai());
        btnQuayLai.setIconTextGap(7);
        btnQuayLai.setForeground(ThemeFlatLaf.MAU_CHINH);
        btnQuayLai.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        dinhDangNut(btnLuuTam, "#D1DFDC", 7, 13);
        dinhDangNut(btnHoanTat, "#116653", 7, 13);
        btnQuayLai.addActionListener(e -> xuLyQuayLai());
        btnThem.setBackground(ThemeFlatLaf.MAU_CHINH_NHE);
        btnThem.setForeground(ThemeFlatLaf.MAU_CHINH);
        btnThem.setToolTipText("Dòng vừa thêm có thể xóa trước khi lưu; các hạng mục đã lưu và bắt buộc được giữ nguyên.");
        dinhDangNut(btnThem, "#9CD8BC", 7, 13);
        btnThem.addActionListener(e -> themHangMuc());
        btnLuuTam.addActionListener(e -> luu(false));
        btnHoanTat.addActionListener(e -> luu(true));
        locChuaKiemTra.setOpaque(false);
        locChuaKiemTra.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        locChuaKiemTra.addActionListener(e -> locDanhSach());
        hienTrangThaiTai("Đang tải kết quả kiểm tra…");
        taiBaoCao();
    }

    // Theo dõi chuột trong thời gian màn kiểm tra được gắn vào cửa sổ.
    @Override
    public void addNotify() {
        super.addNotify();
        Toolkit.getDefaultToolkit().addAWTEventListener(ngheBamNgoaiO, AWTEvent.MOUSE_EVENT_MASK);
    }

    @Override
    public void removeNotify() {
        Toolkit.getDefaultToolkit().removeAWTEventListener(ngheBamNgoaiO);
        super.removeNotify();
    }

    // Chuyển focus sang vùng màn hình khi bấm ngoài ô đang nhập.
    private void boFocusKhiBamNgoaiO(AWTEvent suKien) {
        if (!(suKien instanceof MouseEvent chuot) || chuot.getID() != MouseEvent.MOUSE_PRESSED || !isShowing()) {
            return;
        }
        Component dich = chuot.getComponent();
        Component dangNhap = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (!(dangNhap instanceof JTextComponent) || !SwingUtilities.isDescendingFrom(dangNhap, this)
                || !SwingUtilities.isDescendingFrom(dich, this) || dich instanceof JTextComponent) {
            return;
        }
        JScrollPane cuonO = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, dangNhap);
        if (cuonO != null && cuonO.getViewport().getView() == dangNhap
                && SwingUtilities.isDescendingFrom(dich, cuonO)) {
            return;
        }
        requestFocusInWindow();
    }

    // Cho màn cha xác nhận trước khi đổi trang khi còn dữ liệu chưa lưu.
    public boolean coTheRoiTrang() {
        if (dangXuLy) {
            return false;
        }
        return !daSua || JOptionPane.showConfirmDialog(this, "Rời phiếu và bỏ các sửa đổi chưa lưu?",
                "Kiểm tra xe", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    // Quay lại đúng trang danh sách vừa mở.
    private void xuLyQuayLai() {
        if (coTheRoiTrang()) {
            quayLai.run();
        }
    }

    // Nạp báo cáo ở luồng nền, cập nhật Swing trên EDT.
    private void taiBaoCao() {
        Thread luongTai = new Thread(() -> {
            try {
                BaoCaoKiemTra ketQua = dao.taiBaoCao(phieu, taiKhoan.getNhanVien().getMaNhanVien());
                SwingUtilities.invokeLater(() -> dungManHinh(ketQua));
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> hienTrangThaiTai("Không tải được phiếu: " + ex.getMessage()));
            }
        }, "garage-tai-kiem-tra");
        luongTai.setDaemon(true);
        luongTai.start();
    }

    // Hiển thị trạng thái ngay trong vùng nội dung.
    private void hienTrangThaiTai(String thongBao) {
        noiDung.removeAll();
        themKhoi(noiDung, taoTieuDe(), 12);
        themKhoi(noiDung, taoNhan(thongBao, ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_PHU), 0);
        noiDung.revalidate();
        noiDung.repaint();
    }

    // Dựng bố cục đúng thứ tự của frame 02.3.
    private void dungManHinh(BaoCaoKiemTra duLieu) {
        baoCao = duLieu;
        daSua = false;
        dangXuLy = false;
        noiDung.removeAll();
        cacDong.clear();
        for (ChiTietKiemTra muc : duLieu.getHangMuc()) {
            cacDong.add(new DongHangMuc(muc, false));
        }
        themKhoi(noiDung, taoTieuDe(), 12);
        themKhoi(noiDung, taoTomTat(), 12);
        // Đặt thông tin tiếp nhận cạnh yêu cầu khách, dành trọn bề rộng cho bảng nhập liệu.
        JPanel haiCot = new JPanel(new BorderLayout(16, 0)) {
            private static final long serialVersionUID = 1L;
            // Chiều cao theo nội dung yêu cầu/thông tin, không kéo giãn thẻ.
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        haiCot.setOpaque(false);
        haiCot.add(taoYeuCauKhach(), BorderLayout.CENTER);
        JPanel cotPhai = taoThanh();
        cotPhai.add(taoThongTinTiepNhan(), BorderLayout.NORTH);
        haiCot.add(cotPhai, BorderLayout.EAST);
        haiCot.setAlignmentX(LEFT_ALIGNMENT);
        themKhoi(noiDung, haiCot, 12);
        noiDung.add(taoBangKiemTra());
        noiDung.add(Box.createVerticalGlue());
        locDanhSach();
    }

    // Tiêu đề có nút quay lại và nhãn kiểm tra miễn phí.
    private JPanel taoTieuDe() {
        JPanel thanh = taoThanh();
        thanh.add(canGiua(btnQuayLai), BorderLayout.WEST);
        thanh.add(taoNhan("Ghi nhận kết quả kiểm tra ban đầu · " + phieu.getMaPhieu(),
                ThemeFlatLaf.FONT_TIEU_DE_LON, ThemeFlatLaf.MAU_CHU_CHINH), BorderLayout.CENTER);
        thanh.add(canGiua(taoNhanMau("Kiểm tra ban đầu miễn phí", ThemeFlatLaf.MAU_CHINH_NHE,
                ThemeFlatLaf.MAU_CHINH)), BorderLayout.EAST);
        return thanh;
    }

    // Khối tóm tắt xe, khách hàng gửi sửa và số kilomet.
    private JPanel taoTomTat() {
        TheBoGocPanel the = taoThe(new BorderLayout(12, 0), 12);
        the.add(canGiua(taoNhanMau(phieu.getXe().getBienSo(), ThemeFlatLaf.MAU_NEN_CHI_DOC, ThemeFlatLaf.MAU_CHU_CHINH)),
                BorderLayout.WEST);
        JPanel thongTin = taoCot();
        themKhoi(thongTin, taoNhan(phieu.getXe().ghepTenXe() + " · " + phieu.getKhachHang().getHoTen(),
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH), 3);
        String moTa = phieu.getMaPhieu() + " · KM: "
                + String.format(java.util.Locale.forLanguageTag("vi-VN"), "%,d", baoCao.getSoKm());
        themKhoi(thongTin, taoNhanNhieuDong(moTa, ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU,
                360, false), 0);
        JPanel viTriThongTin = new JPanel(new GridBagLayout());
        viTriThongTin.setOpaque(false);
        GridBagConstraints viTri = new GridBagConstraints();
        viTri.weightx = 1;
        viTri.fill = GridBagConstraints.HORIZONTAL;
        viTriThongTin.add(thongTin, viTri);
        the.add(viTriThongTin, BorderLayout.CENTER);
        the.add(canGiua(taoNhanMau(baoCao.isHoanTat() ? "Chỉ đọc" : "Đang kiểm tra ban đầu",
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN, ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU)), BorderLayout.EAST);
        return the;
    }

    // Yêu cầu từ lễ tân nằm riêng đầu phiếu, không phải một dòng trong bảng hạng mục.
    // Vẫn dùng chi tiết đã tải để giữ nguyên mã, trạng thái và kết quả khi lưu lại.
    private JPanel taoYeuCauKhach() {
        TheBoGocPanel pnlYeuCau = taoThe(new BorderLayout(0, 10), 14);
        pnlYeuCau.setName("yeuCauKhachHang");
        JPanel pnlDau = taoCot();
        themKhoi(pnlDau, taoNhan("Yêu cầu của khách hàng", ThemeFlatLaf.FONT_TIEU_DE_VUA,
                ThemeFlatLaf.MAU_CHU_CHINH), 4);
        themKhoi(pnlDau, taoNhan("Nội dung lễ tân ghi nhận khi tiếp nhận xe · Chỉ đọc",
                ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU), 6);
        JTextArea txaYeuCau = taoVanBan(phieu.getYeuCauKhachHang(), false);
        txaYeuCau.setName("noiDungYeuCauKhachHang");
        txaYeuCau.getAccessibleContext().setAccessibleName("Yêu cầu của khách hàng từ lễ tân");
        pnlDau.add(bocVanBan(txaYeuCau, 3));
        pnlYeuCau.add(pnlDau, BorderLayout.NORTH);
        JPanel pnlKetQua = taoCot();
        for (DongHangMuc dong : cacDong) {
            if (!dong.muc.isYeuCauKhach()) {
                continue;
            }
            JPanel pnlDong = new JPanel(new BorderLayout(14, 0));
            pnlDong.setOpaque(false);
            JPanel pnlTrangThai = taoCot();
            JScrollPane scrTen = bocVanBan(taoVanBan(dong.muc.getTen(), false), 2);
            scrTen.setPreferredSize(new Dimension(180, scrTen.getPreferredSize().height));
            themKhoi(pnlTrangThai, scrTen, 6);
            pnlTrangThai.add(canGiua(dong.nutTrangThai));
            pnlDong.add(pnlTrangThai, BorderLayout.WEST);
            JPanel pnlNhapKetQua = new JPanel(new BorderLayout(0, 4));
            pnlNhapKetQua.setOpaque(false);
            pnlNhapKetQua.add(taoNhan("Kết quả", ThemeFlatLaf.FONT_CHU_NHO_DAM,
                    ThemeFlatLaf.MAU_CHU_CHINH), BorderLayout.NORTH);
            pnlNhapKetQua.add(dong.taoKhungKetQua(), BorderLayout.CENTER);
            pnlDong.add(pnlNhapKetQua, BorderLayout.CENTER);
            themKhoi(pnlKetQua, pnlDong, 6);
        }
        pnlYeuCau.add(pnlKetQua, BorderLayout.CENTER);
        return pnlYeuCau;
    }

    // Dựng thẻ bảng với cột thao tác cuối dòng, bộ lọc và các nút lưu.
    private JPanel taoBangKiemTra() {
        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(0, 10), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN) {
            private static final long serialVersionUID = 1L;
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        the.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        the.setAlignmentX(LEFT_ALIGNMENT);
        JPanel dau = taoThanh();
        dau.add(taoNhanNhieuDong("Hạng mục kiểm tra",
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH, 365, false), BorderLayout.CENTER);
        dau.add(canGiua(btnThem), BorderLayout.EAST);
        the.add(dau, BorderLayout.NORTH);

        JPanel giua = taoCot();
        themKhoi(giua, locChuaKiemTra, 6);
        danhSach.setBorder(BorderFactory.createLineBorder(ThemeFlatLaf.MAU_VIEN));
        themKhoi(giua, danhSach, 0);
        the.add(giua, BorderLayout.CENTER);

        JPanel chan = taoThanh();
        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        nut.setOpaque(false);
        nut.add(btnLuuTam);
        nut.add(btnHoanTat);
        lblKiemTra.setToolTipText("Tiến độ yêu cầu khách hàng và các hạng mục kiểm tra");
        JPanel viTriBadge = new JPanel(new GridBagLayout());
        viTriBadge.setOpaque(false);
        GridBagConstraints viTri = new GridBagConstraints();
        viTri.weightx = 1;
        viTri.anchor = GridBagConstraints.WEST;
        viTriBadge.add(lblKiemTra, viTri);
        chan.add(viTriBadge, BorderLayout.CENTER);
        chan.add(nut, BorderLayout.EAST);
        the.add(chan, BorderLayout.SOUTH);
        capNhatDieuKhien();
        return the;
    }

    // Thẻ thông tin tiếp nhận chỉ đọc và gợi ý bước kế tiếp.
    private JPanel taoThongTinTiepNhan() {
        TheBoGocPanel the = taoThe(new BorderLayout(), 14);
        the.setPreferredSize(new Dimension(300, 280));
        JPanel cot = taoCot();
        themKhoi(cot, taoNhan("Thông tin tiếp nhận (Chỉ đọc)", ThemeFlatLaf.FONT_TIEU_DE_VUA,
                ThemeFlatLaf.MAU_CHU_CHINH), 10);
        themDongThongTin(cot, "Mã phiếu", phieu.getMaPhieu());
        themDongThongTin(cot, "Khách hàng", phieu.getKhachHang().getHoTen());
        themDongThongTin(cot, "Hiện trạng lúc nhận", baoCao.getHienTrang());
        themDongThongTin(cot, "Giờ tiếp nhận", dinhDangGio(phieu.getThoiGianNhan()));
        themDongThongTin(cot, "Hẹn trả kết quả", dinhDangGio(phieu.getGioHen()));
        TheBoGocPanel goiY = new TheBoGocPanel(new BorderLayout(), 5, ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN,
                ThemeFlatLaf.MAU_XANH_HUONG_DAN_VIEN);
        goiY.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        String huongDan = baoCao.isHoanTat()
                ? "Bạn đang xem lại phiếu kiểm tra ở chế độ chỉ đọc."
                : "Bước tiếp theo: Lưu kết quả để sang Lập báo giá và chọn hạng mục phù hợp với xe.";
        JTextArea chu = taoVanBan(huongDan, false);
        chu.setForeground(ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
        JLabel bieuTuong = new JLabel(BieuTuongUtil.iconThongTin(13, new Color(0x0284C7)));
        bieuTuong.setBorder(BorderFactory.createEmptyBorder(0, 3, 0, 5));
        goiY.add(bieuTuong, BorderLayout.WEST);
        goiY.add(bocVanBan(chu, 3), BorderLayout.CENTER);
        themKhoi(cot, goiY, 0);
        the.add(cot, BorderLayout.NORTH);
        return the;
    }

    // Đặt nhãn bên trái và giá trị bên phải, giữ đầy đủ nội dung dài trong tooltip.
    private void themDongThongTin(JPanel cot, String ten, String giaTri) {
        JPanel dong = taoThanh();
        JLabel chu = taoNhanNhieuDong(giaTri == null || giaTri.isBlank() ? "—" : giaTri,
                ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_CHU_CHINH, 106, true);
        chu.setToolTipText(giaTri);
        chu.setHorizontalAlignment(JLabel.RIGHT);
        dong.add(taoNhan(ten, ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU), BorderLayout.WEST);
        dong.add(chu, BorderLayout.CENTER);
        themKhoi(cot, dong, 8);
    }

    // Thêm một mục tổng quát ngay dưới các mục hiện có.
    private void themHangMuc() {
        DongHangMuc dong = new DongHangMuc(new ChiTietKiemTra(null, baoCao, "Tổng quát", "", false,
                TrangThai.CHUA_KIEM_TRA, ""), true);
        cacDong.add(dong);
        daSua = true;
        locDanhSach();
        dong.ten.requestFocusInWindow();
    }

    // Chỉ bỏ dòng vừa thêm trên form; các mục bắt buộc và kết quả đã lưu được giữ nguyên.
    private void xoaHangMuc(DongHangMuc dong) {
        if (dangXuLy || baoCao.isHoanTat() || !dong.choNhapTen || dong.muc.getMa() != null) {
            return;
        }
        if ((!dong.ten.getText().isBlank() || !dong.ketQua.getText().isBlank())
                && JOptionPane.showConfirmDialog(this, "Bỏ dòng hạng mục và nội dung đang nhập?",
                        "Xóa dòng chưa lưu", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        cacDong.remove(dong);
        daSua = true;
        locDanhSach();
        btnThem.requestFocusInWindow();
    }

    // Lọc phần hiển thị, các hạng mục đang ẩn vẫn được giữ để lưu.
    private void locDanhSach() {
        danhSach.xoaDuLieu();
        boolean coDongHienThi = false;
        for (DongHangMuc dong : cacDong) {
            if (dong.muc.isYeuCauKhach()) {
                continue;
            }
            if (!locChuaKiemTra.isSelected() || dong.layTrangThai() == TrangThai.CHUA_KIEM_TRA) {
                danhSach.themDong(dong.panel);
                coDongHienThi = true;
            }
        }
        if (!coDongHienThi) {
            String thongBao = baoCao.isHoanTat() && cacDong.isEmpty()
                    ? "Phiếu này không có chi tiết hạng mục đã lưu."
                    : "Không có hạng mục phù hợp.";
            danhSach.hienThongTin(thongBao);
        }
        danhSach.capNhatHienThi();
        capNhatDieuKhien();
        noiDung.revalidate();
        noiDung.repaint();
    }

    // Hiển thị tiến độ toàn phiếu và ngăn hoàn tất khi còn thiếu trạng thái/kết quả.
    private void capNhatDieuKhien() {
        List<ChiTietKiemTra> ketQua = new ArrayList<>();
        boolean hopLe = true;
        for (DongHangMuc dong : cacDong) {
            ChiTietKiemTra muc = dong.docDuLieu();
            ketQua.add(muc);
            hopLe &= !muc.getTen().isBlank() && muc.getTen().length() <= 200 && muc.getGhiChu().length() <= 1000;
        }
        boolean daDu = hopLe && new BaoCaoKiemTra(baoCao.getMaBaoCaoKT(), phieu,
                baoCao.getNguoiKiemTra(), baoCao.getSoKm(), baoCao.getHienTrang(), false, ketQua).duKetQuaDeHoanTat();
        boolean chiDoc = baoCao.isHoanTat();
        if (daDu) {
            lblKiemTra.setText("Đã đủ kết quả kiểm tra");
        } else if (chiDoc) {
            lblKiemTra.setText("Phiếu chỉ đọc");
        } else {
            lblKiemTra.setText("Chưa đủ kết quả kiểm tra");
        }
        lblKiemTra.setIcon(daDu ? iconHoanTat : null);
        lblKiemTra.setIconTextGap(5);
        lblKiemTra.setMauNen(daDu ? ThemeFlatLaf.MAU_CHINH_NHE
                : chiDoc ? ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN : ThemeFlatLaf.MAU_CAM_NEN);
        lblKiemTra.setForeground(daDu ? ThemeFlatLaf.MAU_CHINH
                : chiDoc ? ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU : ThemeFlatLaf.MAU_CAM_CHU);
        lblKiemTra.setToolTipText(chiDoc && !daDu ? null : "Cần kiểm tra xong và nhập kết quả cho yêu cầu khách hàng và mọi hạng mục");
        boolean duocSua = !dangXuLy && !baoCao.isHoanTat();
        btnThem.setEnabled(duocSua);
        btnLuuTam.setEnabled(duocSua);
        btnHoanTat.setEnabled(duocSua && daDu);
        btnQuayLai.setEnabled(!dangXuLy);
        for (DongHangMuc dong : cacDong) {
            dong.ten.setEditable(duocSua && dong.choNhapTen);
            dong.ten.setFocusable(duocSua && dong.choNhapTen);
            dong.nutTrangThai.setEnabled(duocSua);
            dong.nutXoa.setEnabled(duocSua);
            dong.ketQua.setEditable(duocSua);
            dong.ketQua.setFocusable(duocSua);
        }
    }

    // Chụp dữ liệu trên EDT rồi lưu ở luồng nền.
    private void luu(boolean hoanTat) {
        if (dangXuLy || baoCao.isHoanTat()) {
            return;
        }
        List<ChiTietKiemTra> ketQua = new ArrayList<>();
        for (DongHangMuc dong : cacDong) {
            ketQua.add(dong.docDuLieu());
        }
        BaoCaoKiemTra banLuu = new BaoCaoKiemTra(baoCao.getMaBaoCaoKT(), phieu,
                baoCao.getNguoiKiemTra(), baoCao.getSoKm(), baoCao.getHienTrang(), false, ketQua);
        if (hoanTat && !banLuu.duKetQuaDeHoanTat()) {
            JOptionPane.showMessageDialog(this, "Kiểm tra xong và nhập kết quả cho yêu cầu khách hàng và tất cả hạng mục trước khi hoàn tất.");
            return;
        }
        dangXuLy = true;
        capNhatDieuKhien();
        new Thread(() -> {
            try {
                dao.luuBaoCao(banLuu, taiKhoan.getNhanVien().getMaNhanVien(), hoanTat);
                SwingUtilities.invokeLater(() -> sauKhiLuu(hoanTat));
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    dangXuLy = false;
                    capNhatDieuKhien();
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Không lưu được phiếu",
                            JOptionPane.ERROR_MESSAGE);
                });
            }
        }, "garage-luu-kiem-tra").start();
    }

    // Sau khi lưu tạm, tải lại để nhận đúng mã các hạng mục mới.
    private void sauKhiLuu(boolean hoanTat) {
        daSua = false;
        dangXuLy = false;
        capNhatThongBao.run();
        if (hoanTat) {
            sangBaoGia.run();
        } else {
            hienTrangThaiTai("Đã lưu tạm. Đang tải lại kết quả…");
            btnQuayLai.setEnabled(true);
            taiBaoCao();
        }
    }

    // Ô văn bản xuống dòng, dùng cho yêu cầu và kết quả kiểm tra.
    private JTextArea taoVanBan(String noiDung, boolean sua) {
        JTextArea o = new JTextArea(noiDung);
        o.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        o.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        o.setLineWrap(true);
        o.setWrapStyleWord(true);
        o.setEditable(sua);
        o.setOpaque(false);
        o.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        return o;
    }

    // Giới hạn chiều cao vùng nhập và cho cuộn khi nội dung dài.
    private JScrollPane bocVanBan(JTextArea o, int soDong) {
        JScrollPane cuon = new JScrollPane(o);
        cuon.setBorder(BorderFactory.createEmptyBorder());
        cuon.setOpaque(false);
        cuon.getViewport().setOpaque(false);
        cuon.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        cuon.setPreferredSize(new Dimension(20, soDong * o.getFontMetrics(o.getFont()).getHeight() + 6));
        return cuon;
    }

    // Định dạng giờ tiếp nhận và giờ hẹn.
    private String dinhDangGio(LocalDateTime gio) {
        return gio == null ? "Chưa hẹn" : DINH_DANG_GIO.format(gio);
    }

    // Giữ nhãn ở giữa theo chiều dọc mà không kéo giãn nền nhãn.
    private static JPanel canGiua(JComponent nhan) {
        JPanel viTri = new JPanel(new GridBagLayout());
        viTri.setOpaque(false);
        viTri.add(nhan);
        return viTri;
    }

    // Chevron xanh vẽ trực tiếp để rõ nét ở mọi tỷ lệ màn hình.
    private static class MuiTenQuayLai implements Icon {
        @Override
        public int getIconWidth() {
            return 10;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D net = (Graphics2D) g.create();
            try {
                net.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                net.setColor(ThemeFlatLaf.MAU_CHINH);
                net.translate(x, y);
                net.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                net.drawPolyline(new int[]{7, 3, 7}, new int[]{2, 6, 10}, 3);
            } finally {
                net.dispose();
            }
        }
    }

    // Nội dung luôn bám chiều rộng cửa sổ, chỉ cuộn theo chiều dọc.
    private static class NoiDungCuon extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        private NoiDungCuon() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
        }
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }
        public int getScrollableUnitIncrement(Rectangle vung, int huong, int chieu) {
            return 16;
        }
        public int getScrollableBlockIncrement(Rectangle vung, int huong, int chieu) {
            return Math.max(16, vung.height - 16);
        }
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    // Tạo hàng BorderLayout trong suốt.
    private static JPanel taoThanh() {
        JPanel thanh = new JPanel(new BorderLayout(8, 0));
        thanh.setOpaque(false);
        return thanh;
    }

    // Tạo cột có chiều cao theo nội dung, kể cả khi thêm hạng mục.
    private static JPanel taoCot() {
        JPanel cot = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        cot.setLayout(new BoxLayout(cot, BoxLayout.Y_AXIS));
        cot.setOpaque(false);
        return cot;
    }

    // Xếp một khối chiếm chiều rộng vùng cha mà không kéo giãn chiều cao.
    private static void themKhoi(JPanel cot, JComponent khoi, int khoangSau) {
        khoi.setAlignmentX(LEFT_ALIGNMENT);
        if (!(khoi instanceof JPanel) || !(khoi.getLayout() instanceof BoxLayout)) {
            khoi.setMaximumSize(new Dimension(Integer.MAX_VALUE, khoi.getPreferredSize().height));
        }
        cot.add(khoi);
        if (khoangSau > 0) {
            cot.add(Box.createVerticalStrut(khoangSau));
        }
    }

    // Dùng thẻ bo góc của giao diện chung.
    private static TheBoGocPanel taoThe(java.awt.LayoutManager layout, int dem) {
        TheBoGocPanel the = new TheBoGocPanel(layout, 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        the.setBorder(BorderFactory.createEmptyBorder(dem, dem, dem, dem));
        return the;
    }

    // Chỉ định font và màu cho nhãn.
    private static JLabel taoNhan(String chu, Font font, Color mau) {
        JLabel nhan = new JLabel(chu);
        nhan.putClientProperty("html.disable", true);
        nhan.setFont(font);
        nhan.setForeground(mau);
        return nhan;
    }

    // Chừa đệm dọc và ngang cho nút theo khung Figma.
    private void dinhDangNut(JButton nut, String mauVien, int doc, int ngang) {
        nut.setMargin(new java.awt.Insets(doc, ngang, doc, ngang));
        nut.putClientProperty(FlatClientProperties.STYLE, "arc: 10; focusWidth: 0; borderColor: " + mauVien
                + "; margin: " + doc + "," + ngang + "," + doc + "," + ngang);
    }

    // Hiển thị dữ liệu dài thành nhiều dòng, giữ chữ theo font của màn.
    private static JLabel taoNhanNhieuDong(String chu, Font font, Color mau, int rong, boolean benPhai) {
        JLabel nhan = new JLabel(vanBanNhieuDong(chu, rong, benPhai));
        nhan.setFont(font);
        nhan.setForeground(mau);
        return nhan;
    }

    // Thoát ký tự dữ liệu trước khi dùng HTML của Swing để xuống dòng.
    private static String vanBanNhieuDong(String chu, int rong, boolean benPhai) {
        String anToan = chu.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\r", "").replace("\n", "<br>");
        return "<html><div style='width:" + rong + "px;text-align:" + (benPhai ? "right" : "left")
                + "'>" + anToan + "</div></html>";
    }

    // Dùng nhãn bo góc cho biển số, nhãn trạng thái và tiến trình.
    private static NhanBoGocLabel taoNhanMau(String chu, Color nen, Color mauChu) {
        NhanBoGocLabel nhan = new NhanBoGocLabel(chu, 4, nen, mauChu, null, 3, 8);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        return nhan;
    }

    // Giữ cùng dòng giao diện và đối tượng hạng mục để lọc mà không mất dữ liệu.
    private class DongHangMuc {
        private final ChiTietKiemTra muc;
        private final boolean choNhapTen;
        private final DongBangPanel panel = new DongBangPanel(DO_RONG_COT, Color.WHITE, 60, false, true);
        private final JTextField ten;
        private final JButton nutTrangThai = ThemeFlatLaf.taoNutPhu("");
        private final JButton nutXoa = ThemeFlatLaf.taoNutPhu("Xóa dòng");
        private TrangThai trangThai;
        private final JTextArea ketQua;

        private DongHangMuc(ChiTietKiemTra muc, boolean choNhapTen) {
            this.muc = muc;
            this.choNhapTen = choNhapTen;
            ten = ThemeFlatLaf.taoOThongTin("Nhập tên hạng mục", 12);
            ten.setText(muc.getTen());
            ten.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            ketQua = new JTextArea(muc.getGhiChu()) {
                private static final long serialVersionUID = 1L;

                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (isEditable() && getDocument().getLength() == 0 && !hasFocus()) {
                        Graphics chu = g.create();
                        try {
                            chu.setFont(getFont());
                            chu.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                            String goiY = "Nhập kết quả";
                            chu.drawString(goiY, getInsets().left, getInsets().top + chu.getFontMetrics().getAscent());
                        } finally {
                            chu.dispose();
                        }
                    }
                }
            };
            ketQua.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
            ketQua.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
            ketQua.setOpaque(false);
            ketQua.setLineWrap(true);
            ketQua.setWrapStyleWord(true);
            ketQua.setBorder(BorderFactory.createEmptyBorder(4, 7, 4, 7));
            ketQua.getAccessibleContext().setAccessibleName("Kết quả · " + muc.getTen());
            ketQua.getAccessibleContext().setAccessibleDescription("Nhập kết quả");
            trangThai = muc.getTrangThai();
            nutTrangThai.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
            nutTrangThai.setHorizontalTextPosition(JLabel.LEFT);
            nutTrangThai.setIconTextGap(6);
            nutTrangThai.addActionListener(e -> moLuaChonTrangThai());
            capNhatMau();

            if (choNhapTen) {
                panel.themCotCanGiuaDoc(ten, 0);
                nutXoa.setFont(ThemeFlatLaf.FONT_CHU_NHO);
                nutXoa.setForeground(ThemeFlatLaf.MAU_CAM_CHU);
                nutXoa.setToolTipText("Bỏ dòng hạng mục vừa thêm, chưa lưu vào phiếu");
                nutXoa.addActionListener(e -> xoaHangMuc(this));
            } else {
                panel.themCotVanBan(muc.getTen(), ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH, null, 0);
            }
            panel.themCotGon(nutTrangThai, 1);
            panel.themCot(taoKhungKetQua(), 2);
            if (choNhapTen) {
                panel.themCotGon(nutXoa, 3);
            } else {
                JPanel pnlTrong = new JPanel();
                pnlTrong.setOpaque(false);
                panel.themCot(pnlTrong, 3);
            }
            if (choNhapTen) {
                theoDoiVanBan(ten);
            }
            theoDoiVanBan(ketQua);
        }

        // Viền và nền riêng giúp nhận ra ô có thể nhập ngay cả khi đang trống.
        private JPanel taoKhungKetQua() {
            TheBoGocPanel khung = taoThe(new BorderLayout(), 1);
            khung.add(bocVanBan(ketQua, 2));
            ketQua.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    khung.setMauVienBoGoc(ThemeFlatLaf.MAU_CHINH);
                    ketQua.repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    khung.setMauVienBoGoc(ThemeFlatLaf.MAU_VIEN);
                    ketQua.repaint();
                }
            });
            return khung;
        }

        // Hộp chọn hỗ trợ đủ 4 trạng thái kiểm tra theo chuẩn CSDL.
        private void moLuaChonTrangThai() {
            JPopupMenu menu = new JPopupMenu();
            themMucTrangThai(menu, "Bình thường", TrangThai.BINH_THUONG);
            themMucTrangThai(menu, "Cần sửa", TrangThai.CAN_SUA);
            themMucTrangThai(menu, "Cần thay", TrangThai.CAN_THAY);
            themMucTrangThai(menu, "Chưa kiểm tra", TrangThai.CHUA_KIEM_TRA);
            menu.show(nutTrangThai, 0, nutTrangThai.getHeight());
        }

        private void themMucTrangThai(JPopupMenu menu, String nhan, TrangThai giaTri) {
            JMenuItem muc = new JMenuItem(nhan);
            muc.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            muc.addActionListener(e -> chonTrangThai(giaTri));
            menu.add(muc);
        }

        // Cập nhật hàng sau khi chọn trạng thái kiểm tra.
        private void chonTrangThai(TrangThai luaChon) {
            trangThai = luaChon;
            daSua = true;
            capNhatMau();
            locDanhSach();
        }

        // Đánh dấu đã sửa khi nhập tên hoặc kết quả.
        private void theoDoiVanBan(javax.swing.text.JTextComponent o) {
            o.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) {
                    daThayDoi();
                }
                public void removeUpdate(DocumentEvent e) {
                    daThayDoi();
                }
                public void changedUpdate(DocumentEvent e) {
                    daThayDoi();
                }

                // Làm mới tiến độ các mục khách yêu cầu khi nội dung đổi.
                private void daThayDoi() {
                    daSua = true;
                    capNhatDieuKhien();
                }
            });
        }

        // Tô màu rõ ngữ nghĩa cho đủ 4 trạng thái kiểm tra.
        private void capNhatMau() {
            TrangThai tt = layTrangThai();
            boolean chuaKiemTra = tt == TrangThai.CHUA_KIEM_TRA;
            panel.setBackground(chuaKiemTra ? ThemeFlatLaf.MAU_CAM_NEN : Color.WHITE);
            String nhan;
            Color mauNenNut;
            Color mauChu;
            String hexNen;
            if (tt == TrangThai.CHUA_KIEM_TRA) {
                nhan = "Chưa kiểm tra";
                mauNenNut = ThemeFlatLaf.MAU_CAM_DAM;
                mauChu = Color.WHITE;
                hexNen = "#D97706";
            } else if (tt == TrangThai.CAN_THAY) {
                nhan = "Cần thay";
                mauNenNut = ThemeFlatLaf.MAU_DO_NEN;
                mauChu = ThemeFlatLaf.MAU_DO_CHU;
                hexNen = "#FEE2E2";
            } else if (tt == TrangThai.CAN_SUA) {
                nhan = "Cần sửa";
                mauNenNut = ThemeFlatLaf.MAU_CAM_NEN;
                mauChu = ThemeFlatLaf.MAU_CAM_CHU;
                hexNen = "#FEF3C7";
            } else {
                nhan = "Bình thường";
                mauNenNut = ThemeFlatLaf.MAU_CHINH_NHE;
                mauChu = ThemeFlatLaf.MAU_CHINH;
                hexNen = "#E2F3EB";
            }
            nutTrangThai.setText(nhan);
            nutTrangThai.setBackground(mauNenNut);
            nutTrangThai.setForeground(mauChu);
            nutTrangThai.setIcon(BieuTuongUtil.iconMuiTenXuong(9, mauChu));
            nutTrangThai.setToolTipText(nhan);
            nutTrangThai.putClientProperty(FlatClientProperties.STYLE, "arc: 8; focusWidth: 0; borderWidth: 0;"
                    + " margin: 3,8,3,8; hoverBackground: " + hexNen + "; pressedBackground: " + hexNen);
            ketQua.repaint();
            ketQua.setToolTipText("Kết quả");
        }

        private TrangThai layTrangThai() {
            return trangThai;
        }

        // Tạo đối tượng hạng mục từ dữ liệu nhập trên dòng.
        private ChiTietKiemTra docDuLieu() {
            return new ChiTietKiemTra(muc.getMa(), baoCao, muc.getKhuVuc(), ten.getText().trim(), muc.isYeuCauKhach(),
                    layTrangThai(), ketQua.getText().trim());
        }
    }
}
