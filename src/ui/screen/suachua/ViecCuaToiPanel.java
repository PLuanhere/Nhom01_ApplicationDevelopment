package ui.screen.suachua;

import com.formdev.flatlaf.util.UIScale;
import dao.ViecCuaToiDAO;
import dao.ViecCuaToiDAO.TrangCongViec;
import entity.ChiTietSuaChua;
import entity.HangMucDuocPhanCong;
import entity.HangMucDuocPhanCong.Nhom;
import entity.TaiKhoan;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.OverlayLayout;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.BieuTuongUtil;

// Màn 03.1 cho Nhân viên sửa chữa, theo bố cục Tổng quan & Việc của tôi.
public class ViecCuaToiPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color NEN_VIEC_MOI = new Color(0xF2F9F7);
    private static final Color NEN_TAB = new Color(0xEEF2F1);
    private static final Color NEN_BANG = new Color(0xFCFDFC);
    private static final String[] TIEU_DE_COT = {
        "HẠNG MỤC / HỒ SƠ", "KỸ NĂNG", "LỊCH DỰ KIẾN", "TRẠNG THÁI / LÝ DO CHỜ", "THAO TÁC"
    };
    private static final double[] DO_RONG_COT = {270, 120, 140, 280, 184};

    private final transient ViecCuaToiDAO dao = new ViecCuaToiDAO();
    private final transient Runnable capNhatThongBao;
    private final transient Consumer<String> moThucHienHangMuc;
    private final transient Consumer<String> moSuaLaiHangMuc;
    private final Map<Nhom, JButton> cacTab = new EnumMap<>(Nhom.class);
    private final Map<Nhom, JLabel> cacSoTongQuan = new EnumMap<>(Nhom.class);
    private final JPanel pnlDong = new JPanel();
    private final JPanel pnlChiTiet = new JPanel(new BorderLayout(8, 8));
    private final PhanTrangPanel phanTrang = new PhanTrangPanel(true, "hạng mục");
    private final JLabel lblTrangThai = taoNhan("", ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_PHU);
    private final JTextField txtTimKiem = ThemeFlatLaf.taoOTimKiem("Tìm biển số hoặc mã phiếu...", 0);
    private final Timer henTimKiem;
    private Nhom nhomDangChon = Nhom.TAT_CA;
    private String tuKhoa = "";
    private int trang = 1;
    private int lanYeuCau;
    private boolean dangTai;
    private boolean dangBatDau;

    public ViecCuaToiPanel(TaiKhoan taiKhoan, Runnable capNhatThongBao, Consumer<String> moThucHienHangMuc,
            Consumer<String> moSuaLaiHangMuc) {
        super(new BorderLayout());
        this.capNhatThongBao = capNhatThongBao;
        this.moThucHienHangMuc = moThucHienHangMuc;
        this.moSuaLaiHangMuc = moSuaLaiHangMuc;
        henTimKiem = new Timer(250, suKien -> lamMoi());
        henTimKiem.setRepeats(false);
        caiDatTimKiem();

        JPanel noiDung = new JPanel(new GridBagLayout());
        noiDung.setBackground(ThemeFlatLaf.MAU_NEN_THE);
        noiDung.setBorder(BorderFactory.createEmptyBorder(15, 22, 15, 22));
        themKhoi(noiDung, taoDauTrang(taiKhoan), 0);
        themKhoi(noiDung, taoTongQuan(), 12);
        themKhoi(noiDung, taoKhungDanhSach(), 12);

        GridBagConstraints dayLenTren = new GridBagConstraints();
        dayLenTren.gridx = 0;
        dayLenTren.weighty = 1;
        noiDung.add(Box.createVerticalGlue(), dayLenTren);

        JScrollPane cuonTrang = new JScrollPane(noiDung);
        cuonTrang.setBorder(BorderFactory.createEmptyBorder());
        cuonTrang.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuonTrang.getVerticalScrollBar().setUnitIncrement(16);
        add(cuonTrang, BorderLayout.CENTER);
    }

    // Tìm trực tiếp trong danh sách hạng mục của 03.1.
    private void caiDatTimKiem() {
        txtTimKiem.setPreferredSize(new Dimension(250, 32));
        txtTimKiem.setBackground(Color.WHITE);
        txtTimKiem.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent suKien) { timKiem(txtTimKiem.getText()); }
            @Override public void removeUpdate(DocumentEvent suKien) { timKiem(txtTimKiem.getText()); }
            @Override public void changedUpdate(DocumentEvent suKien) { timKiem(txtTimKiem.getText()); }
        });
    }

    // Tìm theo biển số hoặc mã phiếu sau khi người dùng ngừng nhập.
    private void timKiem(String noiDung) {
        tuKhoa = noiDung.trim();
        trang = 1;
        lanYeuCau++;
        pnlChiTiet.setVisible(false);
        henTimKiem.restart();
    }

    // Tìm một hạng mục từ thông báo hoặc khi quay lại từ màn chi tiết.
    public void moHangMuc(String maChiTiet) {
        txtTimKiem.setText(maChiTiet);
        chonNhom(Nhom.TAT_CA);
    }

    // Đồng bộ danh sách khi vào màn hoặc khi bộ đếm thông báo được làm mới.
    public void lamMoi() {
        if (dangTai || dangBatDau || henTimKiem.isRunning()) {
            return;
        }
        dangTai = true;
        int lanTai = lanYeuCau;
        Nhom nhom = nhomDangChon;
        String tuKhoaTim = tuKhoa;
        int trangYeuCau = trang;
        Thread luongTai = new Thread(() -> {
            TrangCongViec ketQua = null;
            String loi = null;
            try {
                ketQua = dao.taiTrang(nhom, tuKhoaTim, trangYeuCau, PhanTrangPanel.SO_DONG_MOI_TRANG);
            } catch (SQLException ex) {
                loi = "Không tải được danh sách hạng mục. " + ex.getMessage();
            }
            TrangCongViec duLieu = ketQua;
            String thongBaoLoi = loi;
            SwingUtilities.invokeLater(() -> nhanKetQua(lanTai, duLieu, thongBaoLoi));
        }, "tai-viec-cua-toi");
        luongTai.setDaemon(true);
        luongTai.start();
    }

    // Bỏ kết quả cũ nếu người dùng đã đổi trang, từ khóa hoặc bộ lọc.
    private void nhanKetQua(int lanTai, TrangCongViec ketQua, String loi) {
        dangTai = false;
        if (lanTai != lanYeuCau) {
            lamMoi();
            return;
        }
        if (loi != null) {
            pnlDong.removeAll();
            hienTrangThai(loi);
            phanTrang.capNhatDuLieu(1, 0);
            pnlDong.revalidate();
            pnlDong.repaint();
            return;
        }
        trang = ketQua.trang();
        veDanhSach(ketQua);
    }

    // Dựng tiêu đề và dòng mô tả theo frame 03.1.
    private JPanel taoDauTrang(TaiKhoan taiKhoan) {
        JPanel tieuDe = taoCot();
        themNhan(tieuDe, taoNhan("Danh sách hạng mục được phân công · " + taiKhoan.getHoTen(),
                ThemeFlatLaf.FONT_TIEU_DE_LON, ThemeFlatLaf.MAU_CHU_CHINH), 26);
        tieuDe.add(Box.createVerticalStrut(2));
        themNhan(tieuDe, taoNhan("Chỉ hiển thị các hạng mục khách đã duyệt. Ưu tiên xử lý mục Sửa lại (đỏ) và Việc mới (chấm đỏ).",
                ThemeFlatLaf.FONT_CHU_THUONG, ThemeFlatLaf.MAU_CHU_PHU), 16);
        return tieuDe;
    }

    // Dựng bốn thẻ thống kê có cùng chiều cao và khoảng cách.
    private JPanel taoTongQuan() {
        JPanel pnl = new JPanel(new GridLayout(1, 4, 12, 0));
        pnl.setOpaque(false);
        pnl.add(taoThe(Nhom.VIEC_MOI, "Việc mới được giao", "Vừa phân công (chấm đỏ)",
                ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH_VIEN, ThemeFlatLaf.MAU_CHINH));
        pnl.add(taoThe(Nhom.DANG_SUA, "Đang thực hiện", "Đang sửa chữa",
                Color.WHITE, ThemeFlatLaf.MAU_VIEN, ThemeFlatLaf.MAU_CHU_CHINH));
        pnl.add(taoThe(Nhom.DANG_CHO, "Đang chờ (Hàng chờ)", "Chờ vật tư / Xếp chờ rảnh sớm nhất",
                ThemeFlatLaf.MAU_CAM_NEN, ThemeFlatLaf.MAU_CAM_VIEN, ThemeFlatLaf.MAU_CAM_CHU));
        pnl.add(taoThe(Nhom.SUA_LAI, "Cần sửa lại (Chưa đạt)", "Nghiệm thu trả về — ưu tiên xử lý!",
                ThemeFlatLaf.MAU_DO_NEN, ThemeFlatLaf.MAU_DO_VIEN, ThemeFlatLaf.MAU_DO_CHU));
        return pnl;
    }

    // Gắn nhãn số của từng thẻ để cập nhật từ kết quả DAO.
    private JPanel taoThe(Nhom nhom, String tieuDe, String moTa, Color nen, Color vien, Color chu) {
        TheBoGocPanel the = new TheBoGocPanel(new BorderLayout(), 7, nen, vien);
        the.setPreferredSize(new Dimension(0, 96));
        the.setBorder(BorderFactory.createEmptyBorder(12, 15, 12, 15));
        Color chuPhu = nhom == Nhom.DANG_SUA ? ThemeFlatLaf.MAU_CHU_PHU : chu;
        JPanel noiDung = taoCot();
        themNhan(noiDung, taoNhan(tieuDe, ThemeFlatLaf.FONT_CHU_DAM, chuPhu), 17);
        noiDung.add(Box.createVerticalStrut(3));
        JLabel soLuong = taoNhan("00", ThemeFlatLaf.FONT_CHU_DAM.deriveFont(24f), chu);
        cacSoTongQuan.put(nhom, soLuong);
        themNhan(noiDung, soLuong, 33);
        noiDung.add(Box.createVerticalStrut(3));
        themNhan(noiDung, taoNhan(moTa, ThemeFlatLaf.FONT_CHU_NHO, chuPhu), 16);
        the.add(noiDung, BorderLayout.CENTER);

        // Phủ nút trong suốt để nhấp vào chữ, số hoặc nền thẻ đều lọc được.
        JButton nutLoc = new JButton();
        nutLoc.setContentAreaFilled(false);
        nutLoc.setBorder(BorderFactory.createEmptyBorder());
        nutLoc.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        nutLoc.getAccessibleContext().setAccessibleName("Lọc " + tieuDe);
        nutLoc.addActionListener(suKien -> chonNhom(nhom));
        nutLoc.getModel().addChangeListener(suKien -> capNhatVienThe(the, nutLoc, vien));
        nutLoc.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent suKien) {
                capNhatVienThe(the, nutLoc, vien);
            }

            @Override
            public void focusLost(FocusEvent suKien) {
                capNhatVienThe(the, nutLoc, vien);
            }
        });
        JPanel khung = new JPanel();
        khung.setOpaque(false);
        khung.setLayout(new OverlayLayout(khung));
        nutLoc.setAlignmentX(CENTER_ALIGNMENT);
        nutLoc.setAlignmentY(CENTER_ALIGNMENT);
        nutLoc.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        the.setAlignmentX(CENTER_ALIGNMENT);
        the.setAlignmentY(CENTER_ALIGNMENT);
        khung.add(nutLoc);
        khung.add(the);
        return khung;
    }

    // Đổi viền khi rê chuột hoặc dùng bàn phím chọn thẻ.
    private void capNhatVienThe(TheBoGocPanel the, JButton nutLoc, Color vien) {
        the.setMauVienBoGoc(nutLoc.isFocusOwner() || nutLoc.getModel().isRollover() ? ThemeFlatLaf.MAU_CHINH : vien);
    }

    // Khóa chiều cao các dòng chữ để nhãn không bị cắt khi font hệ thống thay đổi.
    private void themNhan(JPanel cot, JLabel nhan, int chieuCao) {
        Dimension kichThuoc = new Dimension(nhan.getPreferredSize().width, chieuCao);
        nhan.setPreferredSize(kichThuoc);
        nhan.setMinimumSize(new Dimension(0, chieuCao));
        nhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, chieuCao));
        cot.add(nhan);
    }

    // Dựng cụm lọc, bảng có viền riêng và chân phân trang của Figma.
    private JPanel taoKhungDanhSach() {
        TheBoGocPanel khung = new TheBoGocPanel(new BorderLayout(0, 10), 7, Color.WHITE, ThemeFlatLaf.MAU_VIEN);
        khung.setBorder(BorderFactory.createEmptyBorder(14, 15, 15, 15));
        JPanel tab = new JPanel();
        tab.setLayout(new BoxLayout(tab, BoxLayout.X_AXIS));
        tab.setOpaque(false);
        for (Nhom nhom : Nhom.values()) {
            JButton nut = new JButton();
            nut.setAlignmentY(TOP_ALIGNMENT);
            nut.setFocusPainted(false);
            nut.setHorizontalAlignment(SwingConstants.LEFT);
            nut.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            nut.addActionListener(suKien -> chonNhom(nhom));
            cacTab.put(nhom, nut);
            if (nhom != Nhom.TAT_CA) {
                tab.add(Box.createHorizontalStrut(6));
            }
            tab.add(nut);
        }
        JPanel tabCanTrai = new JPanel(new BorderLayout());
        tabCanTrai.setOpaque(false);
        tabCanTrai.add(tab, BorderLayout.WEST);
        JPanel timCanTrai = new JPanel(new BorderLayout());
        timCanTrai.setOpaque(false);
        timCanTrai.add(txtTimKiem, BorderLayout.WEST);
        JPanel boLoc = new JPanel(new BorderLayout(0, 10));
        boLoc.setOpaque(false);
        boLoc.add(tabCanTrai, BorderLayout.NORTH);
        boLoc.add(timCanTrai, BorderLayout.SOUTH);
        khung.add(boLoc, BorderLayout.NORTH);
        capNhatTab(null);

        TheBoGocPanel bang = new TheBoGocPanel(new BorderLayout(), 5, NEN_BANG, ThemeFlatLaf.MAU_VIEN);
        bang.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        bang.add(taoDauBang(), BorderLayout.NORTH);
        pnlDong.setLayout(new BoxLayout(pnlDong, BoxLayout.Y_AXIS));
        pnlDong.setOpaque(false);
        bang.add(pnlDong, BorderLayout.CENTER);
        khung.add(bang, BorderLayout.CENTER);

        JPanel chan = taoCot();
        phanTrang.datSuKienChuyenTrang(trangMoi -> {
            trang = trangMoi;
            lanYeuCau++;
            pnlChiTiet.setVisible(false);
            lamMoi();
        });
        phanTrang.setAlignmentX(LEFT_ALIGNMENT);
        chan.add(phanTrang);
        pnlChiTiet.setOpaque(false);
        pnlChiTiet.setAlignmentX(LEFT_ALIGNMENT);
        pnlChiTiet.setVisible(false);
        chan.add(pnlChiTiet);
        khung.add(chan, BorderLayout.SOUTH);
        hienTrangThai("Đang tải danh sách hạng mục…");
        return khung;
    }

    // Đổi nhóm hiển thị và đưa phân trang về trang đầu.
    private void chonNhom(Nhom nhom) {
        nhomDangChon = nhom;
        trang = 1;
        lanYeuCau++;
        pnlChiTiet.setVisible(false);
        lamMoi();
    }

    // Dùng nút chuẩn Swing, áp màu, viền và badge riêng theo từng tab.
    private void capNhatTab(TrangCongViec duLieu) {
        String[] ten = {"Tất cả đang mở", "Việc mới", "Đang sửa", "Đang chờ", "Sửa lại"};
        for (Nhom nhom : Nhom.values()) {
            JButton nut = cacTab.get(nhom);
            boolean dangChon = nhom == nhomDangChon;
            int soViec = duLieu == null ? 0 : duLieu.dem(nhom);
            boolean canChuY = soViec > 0 && (nhom == Nhom.VIEC_MOI || nhom == Nhom.SUA_LAI);
            nut.setText(ten[nhom.ordinal()]);
            nut.getAccessibleContext().setAccessibleName(nut.getText() + ", " + soViec + " hạng mục");
            NhanBoGocLabel dem = new NhanBoGocLabel(String.valueOf(soViec), 4,
                    canChuY ? ThemeFlatLaf.MAU_DO_DAM : Color.WHITE,
                    canChuY ? Color.WHITE : ThemeFlatLaf.MAU_CHU_PHU, null, 2, 7);
            dem.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            nut.setIcon(new BieuTuongNhan(dem));
            nut.setHorizontalTextPosition(SwingConstants.LEFT);
            nut.setIconTextGap(6);
            nut.setFont(dangChon ? ThemeFlatLaf.FONT_CHU_DAM : ThemeFlatLaf.FONT_CHU_THUONG);
            nut.setForeground(dangChon ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_CHU_PHU);
            nut.setBackground(dangChon ? ThemeFlatLaf.MAU_CHINH_NHE : NEN_TAB);
            nut.putClientProperty("FlatLaf.style", "arc: 8; margin: 4,10,4,10; borderColor: "
                    + (dangChon ? "#9CD8BC" : "#EEF2F1") + "; hoverBackground: #E2F3EB");
            canKichThuocNut(nut);
        }
    }

    // Hiện một dòng tiêu đề dùng chung tỷ lệ cột với các dòng dữ liệu.
    private JPanel taoDauBang() {
        JPanel dong = taoDong(ThemeFlatLaf.MAU_STATUS_BAR, 30);
        for (int cot = 0; cot < TIEU_DE_COT.length; cot++) {
            themCot(dong, taoNhan(TIEU_DE_COT[cot], ThemeFlatLaf.FONT_CHU_DAM.deriveFont(10f),
                    ThemeFlatLaf.MAU_CHU_PHU), cot);
        }
        return dong;
    }

    // Hiện thẻ, số đếm và dữ liệu đúng trang.
    private void veDanhSach(TrangCongViec duLieu) {
        for (Map.Entry<Nhom, JLabel> muc : cacSoTongQuan.entrySet()) {
            muc.getValue().setText(String.format(Locale.ROOT, "%02d", duLieu.dem(muc.getKey())));
        }
        capNhatTab(duLieu);
        pnlDong.removeAll();
        for (HangMucDuocPhanCong hangMuc : duLieu.danhSach()) {
            pnlDong.add(taoDongHangMuc(hangMuc));
        }
        if (duLieu.danhSach().isEmpty()) {
            hienTrangThai("Không có hạng mục phù hợp.");
        }
        phanTrang.capNhatDuLieu(trang, duLieu.dem(nhomDangChon));
        pnlDong.revalidate();
        pnlDong.repaint();
    }

    // Căn giữa theo chiều dọc, dùng màu hàng và nút riêng theo trạng thái.
    private JPanel taoDongHangMuc(HangMucDuocPhanCong hangMuc) {
        ChiTietSuaChua chiTiet = hangMuc.getChiTiet();
        Nhom nhom = hangMuc.getNhom();
        Color nen = switch (nhom) {
            case SUA_LAI -> ThemeFlatLaf.MAU_DO_THE_TB;
            case VIEC_MOI -> NEN_VIEC_MOI;
            case DANG_CHO -> ThemeFlatLaf.MAU_CAM_NEN;
            default -> NEN_BANG;
        };
        JPanel dong = taoDong(nen, 51);
        String ten = chiTiet.getTenHangMuc() + " · " + chiTiet.getPhieuSuaChua().getPhieuTiepNhan().getMaPhieu();
        JPanel tenVaCham = new JPanel(new BorderLayout(6, 0));
        tenVaCham.setOpaque(false);
        JTextArea lblTen = taoVanBan(ten);
        lblTen.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        lblTen.setToolTipText(ten);
        tenVaCham.add(lblTen, BorderLayout.CENTER);
        if ((nhom == Nhom.VIEC_MOI && hangMuc.isChuaDoc()) || nhom == Nhom.SUA_LAI) {
            tenVaCham.add(new JLabel(BieuTuongUtil.iconChamTron(8, ThemeFlatLaf.MAU_DO_DAM)), BorderLayout.WEST);
        }
        themCot(dong, tenVaCham, 0);
        String kyNang = chiTiet.getKyNangYeuCau() == null ? "—" : chiTiet.getKyNangYeuCau().getTenKyNang();
        themCot(dong, taoNhan(kyNang, ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_PHU), 1);
        themCot(dong, taoNhan(dinhDangLich(hangMuc), ThemeFlatLaf.FONT_CHU_NHO, ThemeFlatLaf.MAU_CHU_CHINH), 2);
        themCot(dong, taoNhanTrangThai(hangMuc), 3);
        themCot(dong, taoNutThaoTac(hangMuc), 4);
        return dong;
    }

    // Nhãn trạng thái của bảng giữ nguyên kích cỡ và màu theo 03.1.
    private JComponent taoNhanTrangThai(HangMucDuocPhanCong hangMuc) {
        return switch (hangMuc.getNhom()) {
            case SUA_LAI -> taoBadge("Cần sửa lại (Không đạt NT)", ThemeFlatLaf.MAU_DO_DAM, Color.WHITE);
            case VIEC_MOI -> taoBadge("Việc mới · Vừa tự động phân", ThemeFlatLaf.MAU_CHINH, Color.WHITE);
            case DANG_SUA -> taoBadge("Đang sửa chữa", ThemeFlatLaf.MAU_XANH_HUONG_DAN_NEN,
                    ThemeFlatLaf.MAU_XANH_HUONG_DAN_CHU);
            default -> hangMuc.getChiTiet().getThoiDiemDuKienBatDau() == null
                    ? taoBadge("Đang chờ: Chưa có lịch", ThemeFlatLaf.MAU_CAM_DAM, Color.WHITE)
                    : taoNhan("Hàng chờ: Tự xếp sau hạng mục hiện tại",
                            ThemeFlatLaf.FONT_CHU_NHO_DAM, ThemeFlatLaf.MAU_CAM_CHU);
        };
    }

    // Giữ đúng nhãn nút của mỗi loại việc và nối sự kiện vào hạng mục tương ứng.
    private JButton taoNutThaoTac(HangMucDuocPhanCong hangMuc) {
        JButton nut = switch (hangMuc.getNhom()) {
            case SUA_LAI -> ThemeFlatLaf.taoNutCanhBao("Mở sửa lại");
            case VIEC_MOI -> ThemeFlatLaf.taoNutChinh("Bắt đầu sửa");
            case DANG_SUA -> ThemeFlatLaf.taoNutPhu("Cập nhật");
            default -> ThemeFlatLaf.taoNutPhu(
                    hangMuc.getChiTiet().getThoiDiemDuKienBatDau() == null ? "Xem lý do" : "Xem lịch");
        };
        canKichThuocNut(nut);
        switch (hangMuc.getNhom()) {
            case VIEC_MOI -> nut.addActionListener(suKien -> batDauSua(hangMuc, nut));
            case DANG_SUA -> nut.addActionListener(
                    suKien -> moThucHienHangMuc.accept(hangMuc.getChiTiet().getMaChiTietSC()));
            case SUA_LAI -> nut.addActionListener(
                    suKien -> moSuaLaiHangMuc.accept(hangMuc.getChiTiet().getMaChiTietSC()));
            default -> nut.addActionListener(suKien -> moChiTiet(hangMuc, null));
        }
        return nut;
    }

    // Đo chữ, badge và lề theo font và tỷ lệ hiển thị hiện tại để tránh dấu ba chấm.
    private void canKichThuocNut(JButton nut) {
        nut.setPreferredSize(null);
        Insets le = nut.getInsets();
        Icon bieuTuong = nut.getIcon();
        int rongChu = nut.getFontMetrics(nut.getFont()).stringWidth(nut.getText());
        int rongBieuTuong = bieuTuong == null ? 0 : bieuTuong.getIconWidth() + nut.getIconTextGap();
        int rongToiThieu = rongChu + rongBieuTuong + le.left + le.right + UIScale.scale(12);
        Dimension kichThuocTuNhien = nut.getPreferredSize();
        Dimension kichThuoc = new Dimension(Math.max(rongToiThieu, kichThuocTuNhien.width),
                Math.max(32, kichThuocTuNhien.height));
        nut.setMinimumSize(kichThuoc);
        nut.setPreferredSize(kichThuoc);
        nut.setMaximumSize(kichThuoc);
    }

    // Mở thông tin hạng mục ngay trong trang 03.1.
    private void moChiTiet(HangMucDuocPhanCong hangMuc, String loi) {
        ChiTietSuaChua chiTiet = hangMuc.getChiTiet();
        pnlChiTiet.removeAll();
        pnlChiTiet.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        JLabel tieuDe = taoNhan(chiTiet.getTenHangMuc() + " · " + chiTiet.getMaChiTietSC(),
                ThemeFlatLaf.FONT_CHU_DAM, ThemeFlatLaf.MAU_CHU_CHINH);
        JButton dong = ThemeFlatLaf.taoNutPhu("Đóng");
        dong.addActionListener(suKien -> pnlChiTiet.setVisible(false));
        JPanel hangDau = new JPanel(new BorderLayout(8, 0));
        hangDau.setOpaque(false);
        hangDau.add(tieuDe, BorderLayout.CENTER);
        hangDau.add(dong, BorderLayout.EAST);
        pnlChiTiet.add(hangDau, BorderLayout.NORTH);
        String bienSo = chiTiet.getPhieuSuaChua().getPhieuTiepNhan().getXe().getBienSo();
        String noiDung = "Xe " + bienSo + " · " + chiTiet.getPhieuSuaChua().getMaPhieuSC()
                + "\nLịch dự kiến: " + dinhDangLichDayDu(chiTiet);
        if (hangMuc.getNhom() == Nhom.SUA_LAI) {
            noiDung += "\nLý do nghiệm thu chưa đạt: " + (chiTiet.getLyDoChuaDat().isBlank()
                    ? "Chưa ghi nhận" : chiTiet.getLyDoChuaDat());
        } else if (hangMuc.getNhom() == Nhom.DANG_CHO) {
            noiDung += "\nHạng mục đang nằm trong hàng chờ phân công.";
        }
        JTextArea chiTietHienThi = taoVanBan(loi == null ? noiDung : loi);
        chiTietHienThi.setForeground(loi == null ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_DO_CHU);
        pnlChiTiet.add(chiTietHienThi, BorderLayout.CENTER);
        pnlChiTiet.setVisible(true);
        pnlChiTiet.revalidate();
        pnlChiTiet.repaint();
        SwingUtilities.invokeLater(() -> pnlChiTiet.scrollRectToVisible(new java.awt.Rectangle(pnlChiTiet.getSize())));
    }

    // Chống bấm lặp và giữ thao tác SQL ngoài luồng giao diện.
    private void batDauSua(HangMucDuocPhanCong hangMuc, JButton nut) {
        if (dangBatDau) {
            return;
        }
        dangBatDau = true;
        nut.setEnabled(false);
        Thread luongGhi = new Thread(() -> {
            String loi = null;
            try {
                dao.batDauSua(hangMuc.getChiTiet().getMaChiTietSC());
            } catch (SQLException ex) {
                loi = "Không bắt đầu được hạng mục. " + ex.getMessage();
            }
            String ketQua = loi;
            SwingUtilities.invokeLater(() -> {
                dangBatDau = false;
                nut.setEnabled(true);
                if (ketQua == null) {
                    capNhatThongBao.run();
                    if (isShowing()) {
                        moThucHienHangMuc.accept(hangMuc.getChiTiet().getMaChiTietSC());
                    }
                } else if (isShowing()) {
                    moChiTiet(hangMuc, ketQua);
                    lamMoi();
                }
            });
        }, "bat-dau-sua");
        luongGhi.setDaemon(true);
        luongGhi.start();
    }

    // Hiện giờ theo cột lịch, dùng nhãn riêng cho các việc đang xếp chờ.
    private String dinhDangLich(HangMucDuocPhanCong hangMuc) {
        ChiTietSuaChua chiTiet = hangMuc.getChiTiet();
        LocalDateTime batDau = chiTiet.getThoiDiemDuKienBatDau();
        LocalDateTime ketThuc = chiTiet.getThoiDiemDuKienXong();
        if (hangMuc.getNhom() == Nhom.DANG_CHO) {
            return batDau == null ? "Chưa có lịch" : "Dự kiến " + GIO.format(batDau);
        }
        if (batDau == null) {
            return ketThuc == null ? "Chưa có lịch" : "Đến " + GIO.format(ketThuc);
        }
        return ketThuc == null ? GIO.format(batDau) : GIO.format(batDau) + " – " + GIO.format(ketThuc);
    }

    // Hiện cả ngày khi xem chi tiết để tránh nhầm các hạng mục khác ngày.
    private String dinhDangLichDayDu(ChiTietSuaChua chiTiet) {
        LocalDateTime batDau = chiTiet.getThoiDiemDuKienBatDau();
        LocalDateTime ketThuc = chiTiet.getThoiDiemDuKienXong();
        if (batDau == null) {
            return ketThuc == null ? "Chưa có lịch" : "Đến " + NGAY_GIO.format(ketThuc);
        }
        return ketThuc == null ? NGAY_GIO.format(batDau)
                : NGAY_GIO.format(batDau) + " – " + NGAY_GIO.format(ketThuc);
    }

    // Gắn thông báo tải, lỗi hoặc danh sách rỗng vào vùng bảng.
    private void hienTrangThai(String chu) {
        lblTrangThai.setText(chu);
        lblTrangThai.setBorder(BorderFactory.createEmptyBorder(15, 12, 15, 12));
        pnlDong.add(lblTrangThai);
    }

    // Tạo dòng có đường phân cách ngang và chiều cao thiết kế.
    private JPanel taoDong(Color nen, int chieuCao) {
        JPanel dong = new JPanel(new GridBagLayout());
        dong.setBackground(nen);
        dong.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeFlatLaf.MAU_VIEN));
        dong.setPreferredSize(new Dimension(0, chieuCao));
        dong.setMaximumSize(new Dimension(Integer.MAX_VALUE, chieuCao));
        return dong;
    }

    // Chia cột đồng nhất giữa header và thân bảng, canh giữa theo chiều dọc.
    private void themCot(JPanel dong, JComponent noiDung, int viTri) {
        JPanel o = new JPanel(new BorderLayout());
        o.setOpaque(false);
        o.setPreferredSize(new Dimension(0, noiDung.getPreferredSize().height));
        o.setMinimumSize(new Dimension(0, 0));
        JPanel can = new JPanel(new GridBagLayout());
        can.setOpaque(false);
        GridBagConstraints viTriNoiDung = new GridBagConstraints();
        viTriNoiDung.weightx = 1;
        viTriNoiDung.anchor = GridBagConstraints.WEST;
        if (noiDung instanceof JPanel) {
            viTriNoiDung.fill = GridBagConstraints.HORIZONTAL;
        }
        can.add(noiDung, viTriNoiDung);
        o.add(can, BorderLayout.CENTER);

        GridBagConstraints cot = new GridBagConstraints();
        cot.gridx = viTri;
        cot.weightx = DO_RONG_COT[viTri];
        cot.weighty = 1;
        cot.fill = GridBagConstraints.BOTH;
        cot.insets = new java.awt.Insets(0, 12, 0, 0);
        dong.add(o, cot);
    }

    // Xếp các khối dọc và cho mỗi khối giãn theo chiều ngang.
    private void themKhoi(JPanel cha, JComponent con, int demTren) {
        GridBagConstraints viTri = new GridBagConstraints();
        viTri.gridx = 0;
        viTri.weightx = 1;
        viTri.fill = GridBagConstraints.HORIZONTAL;
        viTri.insets.top = demTren;
        cha.add(con, viTri);
    }

    // Tạo vùng xếp phần tử theo chiều dọc.
    private JPanel taoCot() {
        JPanel cot = new JPanel();
        cot.setLayout(new BoxLayout(cot, BoxLayout.Y_AXIS));
        cot.setOpaque(false);
        return cot;
    }

    // Dùng font và màu tường minh thay cho nhãn mặc định của Swing.
    private JLabel taoNhan(String chu, Font font, Color mauChu) {
        JLabel nhan = new JLabel(chu);
        nhan.setFont(font);
        nhan.setForeground(mauChu);
        return nhan;
    }

    // Giữ nhãn trạng thái gọn, có đệm ngang theo mẫu.
    private NhanBoGocLabel taoBadge(String chu, Color nen, Color mauChu) {
        NhanBoGocLabel nhan = new NhanBoGocLabel(chu, 4, nen, mauChu, null, 2, 8);
        nhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        return nhan;
    }

    // Cho tên hạng mục và lý do dài tự xuống dòng theo bề rộng ô.
    private JTextArea taoVanBan(String chu) {
        JTextArea vanBan = new JTextArea(chu);
        vanBan.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        vanBan.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        vanBan.setBorder(BorderFactory.createEmptyBorder());
        vanBan.setLineWrap(true);
        vanBan.setWrapStyleWord(true);
        vanBan.setEditable(false);
        vanBan.setFocusable(false);
        vanBan.setOpaque(false);
        return vanBan;
    }

    // Vẽ badge của bộ đếm vào nút tab và giữ hành vi bàn phím của JButton.
    private static class BieuTuongNhan implements javax.swing.Icon {
        private final NhanBoGocLabel nhan;

        BieuTuongNhan(NhanBoGocLabel nhan) {
            this.nhan = nhan;
            nhan.setSize(nhan.getPreferredSize());
        }

        @Override
        public int getIconWidth() {
            return nhan.getWidth();
        }

        @Override
        public int getIconHeight() {
            return nhan.getHeight();
        }

        // Vẽ nhãn bên phải tên tab.
        @Override
        public void paintIcon(java.awt.Component con, java.awt.Graphics g, int x, int y) {
            java.awt.Graphics hinh = g.create(x, y, getIconWidth(), getIconHeight());
            nhan.paint(hinh);
            hinh.dispose();
        }
    }
}
