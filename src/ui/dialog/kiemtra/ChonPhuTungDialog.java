package ui.dialog.kiemtra;

import dao.BaoGiaDAO;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.PhuTung;
import entity.TinhTienVAT;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import session.SessionNguoiDung;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import ui.component.PhanTrangPanel;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.GiaoDienBaoGia;
import utils.HinhAnhUtil;

/** Chọn một đợt vật tư bổ sung; chỉ xuất kết quả khi toàn bộ đợt hợp lệ. */
public class ChonPhuTungDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final BaoGiaDAO dao;
    private final DichVu dichVu;
    // Trạng thái độc lập với trang/bộ lọc; không chuẩn hóa mất chuỗi nhập sai.
    private final Map<String, LuaChon> luaChon = new LinkedHashMap<>();
    private final Map<String, Long> luongDaCo = new LinkedHashMap<>();
    private final Set<String> maDaCoTrongDichVu = new HashSet<>();
    // Phát sinh gộp theo mã: giữ snapshot thỏa thuận đầu tiên như phía cha.
    private final Map<String, ChiTietBaoGia> giaDaThoaThuan = new LinkedHashMap<>();
    private final Map<String, javax.swing.ImageIcon> anhVatTu = new java.util.HashMap<>();
    private final JTextField txtTim = ThemeFlatLaf.taoOTimKiem("Tên / mã vật tư", 20);
    private final JComboBox<String> cmbLoai = new JComboBox<>(new String[] {
        "Tất cả loại", "Phụ tùng", "Dầu nhớt", "Nước làm mát", "Vật tư tiêu hao"
    });
    private final JComboBox<String> cmbHang = new JComboBox<>();
    private final JCheckBox chkConHang = new JCheckBox("Còn hàng", true);
    private final JPanel pnlDanhSach = new JPanel(new GridLayout(0, 1, 0, 6));
    // Lựa chọn lỗi bị bộ lọc che được đưa ra đây, không xóa bộ lọc đang nhập.
    private final JPanel pnlDongLoi = new JPanel(new BorderLayout());
    private final JLabel lblTrangThai = new JLabel();
    private final JLabel lblDaChon = new JLabel();
    private final JButton btnChon = ThemeFlatLaf.taoNutChinh("Thêm 0 vật tư");
    private final JButton btnBoChon = ThemeFlatLaf.taoNutPhu("Bỏ chọn tất cả");
    private final PhanTrangPanel pnlTrang = new PhanTrangPanel(true, "vật tư", true);
    private int trang = 1;
    private boolean dangXacNhan;
    private boolean daDong;
    private long lanTai;
    private boolean dangDongBoHang;
    private List<ChiTietBaoGia> danhSachKetQua;

    private static final class LuaChon {
        private PhuTung phuTung;
        private double luongDaDung;
        private String luongNhap = "1";
        private boolean chon;
        private JTextField txtLuong;
    }

    /** Luôn bám chiều rộng viewport, kể cả khi tên vật tư rất dài. */
    private static final class KhungDanhSach extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        KhungDanhSach() { super(new BorderLayout()); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return Math.max(16, r.height - 16); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    public ChonPhuTungDialog(Window chu, DichVu dichVu) {
        this(chu, dichVu, List.of());
    }

    public ChonPhuTungDialog(Window chu, DichVu dichVu, List<ChiTietBaoGia> existing) {
        this(chu, dichVu, existing, false);
    }

    public ChonPhuTungDialog(Window chu, DichVu dichVu, List<ChiTietBaoGia> existing, boolean phatSinh) {
        this(chu, dichVu, existing, phatSinh, new BaoGiaDAO());
    }

    /** DAO có thể thay bằng fixture desktop; constructor không ghi dữ liệu. */
    public ChonPhuTungDialog(Window chu, DichVu dichVu, List<ChiTietBaoGia> existing, BaoGiaDAO dao) {
        this(chu, dichVu, existing, false, dao);
    }

    /** Vật tư đã có trong dịch vụ không được chọn lại; không đổi snapshot bản nháp. */
    public ChonPhuTungDialog(Window chu, DichVu dichVu, List<ChiTietBaoGia> existing, boolean phatSinh, BaoGiaDAO dao) {
        super(chu, "Chọn vật tư · " + Objects.requireNonNull(dichVu).getTenDichVu(), ModalityType.APPLICATION_MODAL);
        this.dichVu = dichVu;
        this.dao = Objects.requireNonNull(dao);
        if (existing != null) {
            for (ChiTietBaoGia dong : existing) {
                if (dong == null || dong.getPhuTung() == null) continue;
                String ma = dong.getPhuTung().getMaPhuTung();
                if (dong.getDichVu() != null && Objects.equals(dichVu.getMaDichVu(), dong.getDichVu().getMaDichVu())) {
                    maDaCoTrongDichVu.add(ma);
                }
                long luong = TinhTienVAT.soLuongPhanTram(dong.getSoLuong());
                luongDaCo.put(ma, Math.addExact(luongDaCo.getOrDefault(ma, 0L), luong));
                if (phatSinh) giaDaThoaThuan.putIfAbsent(ma, dong);
            }
        }
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);
        JPanel pnl = new JPanel(new BorderLayout(8, 10));
        pnl.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnl.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JButton btnTim = ThemeFlatLaf.taoNutPhu("Tìm");
        cmbHang.addItem("Tất cả hãng");
        cmbLoai.setPreferredSize(new Dimension(175, 34));
        cmbHang.setPreferredSize(new Dimension(190, 34));
        // Hai hàng cố định để bộ lọc không bị FlowLayout giấu ở chiều rộng 820.
        JPanel pnlTim = new JPanel(new BorderLayout(8, 0));
        pnlTim.setOpaque(false);
        pnlTim.add(txtTim, BorderLayout.CENTER);
        pnlTim.add(btnTim, BorderLayout.EAST);
        JPanel pnlDau = new JPanel(new BorderLayout(0, 5));
        pnlDau.setOpaque(false);
        pnlDau.add(pnlTim, BorderLayout.NORTH);
        pnlDau.add(GiaoDienBaoGia.hang(cmbLoai, cmbHang, chkConHang), BorderLayout.CENTER);
        pnlDau.add(nhan("RCM: lượng thực dùng trong 90 ngày · Tự đối chiếu tương thích xe."), BorderLayout.SOUTH);
        pnl.add(pnlDau, BorderLayout.NORTH);
        JPanel pnlCanTren = new KhungDanhSach();
        pnlCanTren.add(pnlDanhSach, BorderLayout.NORTH);
        JScrollPane scr = GiaoDienBaoGia.cuon(pnlCanTren);
        scr.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        JPanel pnlGiua = new JPanel(new BorderLayout(0, 6));
        pnlGiua.add(pnlDongLoi, BorderLayout.NORTH);
        pnlDongLoi.setVisible(false);
        pnlGiua.add(scr, BorderLayout.CENTER);
        pnl.add(pnlGiua, BorderLayout.CENTER);
        JPanel pnlDuoi = new JPanel(new BorderLayout(0, 7));
        pnlDuoi.setOpaque(false);
        lblTrangThai.setPreferredSize(new Dimension(0, 22));
        lblTrangThai.putClientProperty("html.disable", true);
        pnlDuoi.add(lblTrangThai, BorderLayout.NORTH);
        pnlDuoi.add(pnlTrang, BorderLayout.CENTER);
        JButton btnHuy = ThemeFlatLaf.taoNutPhu("Hủy");
        btnHuy.addActionListener(e -> dispose());
        JPanel pnlTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlTrai.setOpaque(false);
        pnlTrai.add(lblDaChon);
        pnlTrai.add(btnBoChon);
        JPanel pnlPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlPhai.setOpaque(false);
        pnlPhai.add(btnHuy);
        pnlPhai.add(btnChon);
        JPanel pnlNut = new JPanel(new BorderLayout());
        pnlNut.setOpaque(false);
        pnlNut.add(pnlTrai, BorderLayout.WEST);
        pnlNut.add(pnlPhai, BorderLayout.EAST);
        pnlDuoi.add(pnlNut, BorderLayout.SOUTH);
        pnl.add(pnlDuoi, BorderLayout.SOUTH);
        setContentPane(pnl);
        btnTim.addActionListener(e -> { trang = 1; tai(); });
        // Enter trong tìm kiếm chỉ tìm; Enter ở quantity/root xác nhận cả đợt.
        txtTim.addActionListener(e -> btnTim.doClick());
        cmbLoai.addActionListener(e -> { trang = 1; tai(); });
        cmbHang.addActionListener(e -> { if (!dangDongBoHang) { trang = 1; tai(); } });
        chkConHang.addActionListener(e -> { trang = 1; tai(); });
        pnlTrang.datSuKienChuyenTrang(t -> { trang = t; tai(); });
        btnChon.addActionListener(e -> xacNhan());
        btnBoChon.addActionListener(e -> {
            for (LuaChon muc : luaChon.values()) muc.chon = false;
            tai();
            capNhatLuaChon();
        });
        getRootPane().setDefaultButton(btnChon);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        txtTim.getAccessibleContext().setAccessibleName("Tìm tên hoặc mã vật tư");
        setSize(930, 680);
        setMinimumSize(new Dimension(820, 500));
        setLocationRelativeTo(chu);
        capNhatLuaChon();
        tai();
        taiHang();
    }

    /** Null nếu Hủy/Esc/X; toàn bộ snapshot chỉ xuất sau xác nhận thành công. */
    public List<ChiTietBaoGia> getDanhSachKetQua() { return danhSachKetQua; }

    /** API cũ: chỉ lấy dòng đầu; phía gọi mới phải dùng getDanhSachKetQua(). */
    public ChiTietBaoGia getKetQua() {
        return danhSachKetQua == null || danhSachKetQua.isEmpty() ? null : danhSachKetQua.get(0);
    }

    @Override public void dispose() {
        daDong = true;
        lanTai++;
        super.dispose();
    }

    private void taiHang() {
        var phien = SessionNguoiDung.getTaiKhoanHienTai();
        Thread luong = new Thread(() -> {
            try {
                List<String> cacHang = dao.layHangVatTu();
                SwingUtilities.invokeLater(() -> {
                    if (daDong || phien != SessionNguoiDung.getTaiKhoanHienTai()) return;
                    dangDongBoHang = true;
                    try { for (String hang : cacHang) cmbHang.addItem(hang); }
                    finally { dangDongBoHang = false; }
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (!daDong && phien == SessionNguoiDung.getTaiKhoanHienTai())
                        baoLoi("Không tải được danh sách hãng: " + ex.getMessage());
                });
            }
        }, "garage-tai-hang-vat-tu");
        luong.setDaemon(true);
        luong.start();
    }

    private void tai() {
        final long lan = ++lanTai;
        final String loai = cmbLoai.getSelectedIndex() == 0 ? "" : (String) cmbLoai.getSelectedItem();
        final String hang = cmbHang.getSelectedIndex() == 0 ? "" : (String) cmbHang.getSelectedItem();
        final String tuKhoa = txtTim.getText();
        final boolean conHang = chkConHang.isSelected();
        final int trangCanTai = trang;
        final Set<String> maLoaiTru = Set.copyOf(maDaCoTrongDichVu);
        final Map<String, javax.swing.ImageIcon> anhDaCo = new java.util.HashMap<>(anhVatTu);
        final var phien = SessionNguoiDung.getTaiKhoanHienTai();
        pnlDongLoi.removeAll();
        pnlDongLoi.setVisible(false);
        pnlDanhSach.removeAll();
        pnlDanhSach.revalidate();
        pnlDanhSach.repaint();
        thongBao("Đang tải vật tư…", false);
        Thread luong = new Thread(() -> {
            try {
                int tong = dao.demVatTu(tuKhoa, loai, hang, conHang, maLoaiTru);
                int trangHopLe = Math.max(1, Math.min(trangCanTai, Math.max(1, (tong + 9) / 10)));
                List<BaoGiaDAO.VatTuGoiY> ds = dao.timVatTu(tuKhoa, loai, hang,
                        conHang, dichVu.getMaDichVu(), trangHopLe, maLoaiTru);
                Map<String, javax.swing.ImageIcon> anhMoi = new java.util.HashMap<>();
                for (BaoGiaDAO.VatTuGoiY goiY : ds) {
                    String duongDan = goiY.phuTung().getDuongDanAnh();
                    if (!anhDaCo.containsKey(duongDan))
                        anhMoi.computeIfAbsent(duongDan, p -> HinhAnhUtil.taiAnhThuPhong(p, 52, 52));
                }
                SwingUtilities.invokeLater(() -> {
                    if (daDong || lan != lanTai || phien != SessionNguoiDung.getTaiKhoanHienTai()) return;
                    trang = trangHopLe;
                    anhVatTu.putAll(anhMoi);
                    pnlDanhSach.removeAll();
                    for (BaoGiaDAO.VatTuGoiY goiY : ds) {
                        PhuTung p = goiY.phuTung();
                        LuaChon muc = luaChon.computeIfAbsent(p.getMaPhuTung(), ma -> new LuaChon());
                        muc.phuTung = p;
                        muc.luongDaDung = goiY.luongDaDung();
                        pnlDanhSach.add(taoDong(muc));
                    }
                    thongBao(tong == 0 ? "Không tìm thấy vật tư phù hợp."
                            : "Ẩn vật tư đã có trong dịch vụ · Chỉ lít cho phép số lẻ (tối đa 2 số).", false);
                    pnlTrang.capNhatDuLieu(trang, tong);
                    pnlDanhSach.revalidate();
                    pnlDanhSach.repaint();
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    if (daDong || lan != lanTai || phien != SessionNguoiDung.getTaiKhoanHienTai()) return;
                    pnlDanhSach.removeAll();
                    baoLoi("Không tải được vật tư: " + ex.getMessage());
                    pnlDanhSach.revalidate();
                    pnlDanhSach.repaint();
                });
            }
        }, "garage-tai-vat-tu-bao-gia");
        luong.setDaemon(true);
        luong.start();
    }

    private JPanel taoDong(LuaChon muc) {
        PhuTung p = muc.phuTung;
        ChiTietBaoGia giaCu = giaDaThoaThuan.get(p.getMaPhuTung());
        String donVi = donViHieuLuc(muc);
        JPanel pnl = new JPanel(new BorderLayout(10, 5));
        capNhatMauDong(pnl, muc.chon);
        pnl.setName("vatTu:" + p.getMaPhuTung());
        pnl.add(new JLabel(anhVatTu.get(p.getDuongDanAnh())), BorderLayout.WEST);
        JPanel pnlChu = new JPanel(new GridLayout(0, 1, 0, 2));
        pnlChu.setOpaque(false);
        pnlChu.setMinimumSize(new Dimension(0, 0));
        pnlChu.add(nhan(p.getMaPhuTung() + " · " + (giaCu == null ? p.getTenPhuTung() : giaCu.getTenHangMuc())));
        pnlChu.add(nhan((giaCu == null ? "" : "Giữ giá đã thỏa thuận · ")
                + GiaoDienBaoGia.tien(giaCu == null ? p.getGiaBan() : giaCu.getDonGia()) + " / " + donVi + " chưa VAT · VAT "
                + GiaoDienBaoGia.thueSuat(giaCu == null ? p.getThueSuatVAT() : giaCu.getThueSuatVAT())
                + " · Có thể cấp: " + TinhTienVAT.dinhDangSoLuong(p.getTonKhaDung())));
        pnlChu.add(nhan(muc.luongDaDung > 0 ? "RCM · đã dùng " + muc.luongDaDung + " " + p.getDonViTinh() + "/90 ngày"
                : "Chưa có lịch sử dùng cho dịch vụ này"));
        long daCo = luongDaCo.getOrDefault(p.getMaPhuTung(), 0L);
        pnlChu.add(nhan((daCo > 0 ? "Đã có " + TinhTienVAT.dinhDangSoLuong(daCo / 100.0) + " " + donVi + " · " : "")
                + (p.isHoatDong() ? "Nhập lượng thêm" : "Ngừng hoạt động")));
        pnl.add(pnlChu, BorderLayout.CENTER);
        JTextField txtLuong = ThemeFlatLaf.taoOThongTin("Số lượng thêm", 5);
        muc.txtLuong = txtLuong;
        txtLuong.setName("luong:" + p.getMaPhuTung());
        txtLuong.getAccessibleContext().setAccessibleName("Số lượng thêm " + p.getMaPhuTung());
        txtLuong.setHorizontalAlignment(JTextField.RIGHT);
        txtLuong.setText(muc.luongNhap);
        JButton btnTru = ThemeFlatLaf.taoNutPhu("−");
        JButton btnCong = ThemeFlatLaf.taoNutPhu("+");
        for (JButton btn : new JButton[] {btnTru, btnCong}) {
            btn.setPreferredSize(new Dimension(28, 30));
            btn.setMargin(new java.awt.Insets(0, 0, 0, 0));
            btn.setFocusable(false);
        }
        Runnable capNhatTru = () -> {
            try { btnTru.setEnabled(docLuong(muc.luongNhap, donVi) > ("lít".equals(donVi) ? 1 : 100)); }
            catch (IllegalArgumentException ex) { btnTru.setEnabled(false); }
        };
        txtLuong.getDocument().addDocumentListener(new DocumentListener() {
            private void doi() { muc.luongNhap = txtLuong.getText(); capNhatTru.run(); }
            @Override public void insertUpdate(DocumentEvent e) { doi(); }
            @Override public void removeUpdate(DocumentEvent e) { doi(); }
            @Override public void changedUpdate(DocumentEvent e) { doi(); }
        });
        capNhatTru.run();
        btnTru.addActionListener(e -> doiLuong(muc, -1));
        btnCong.addActionListener(e -> doiLuong(muc, 1));
        txtLuong.addActionListener(e -> btnChon.doClick());
        JCheckBox chkChon = new JCheckBox("Chọn", muc.chon);
        chkChon.setOpaque(false);
        chkChon.setName("chon:" + p.getMaPhuTung());
        chkChon.setEnabled(muc.chon || p.isHoatDong() && p.getTonKhaDung() > 0);
        chkChon.addItemListener(e -> {
            muc.chon = chkChon.isSelected();
            capNhatMauDong(pnl, muc.chon);
            capNhatLuaChon();
        });
        JPanel pnlLuong = new JPanel(new BorderLayout(3, 0));
        pnlLuong.setOpaque(false);
        pnlLuong.add(btnTru, BorderLayout.WEST);
        pnlLuong.add(txtLuong, BorderLayout.CENTER);
        pnlLuong.add(btnCong, BorderLayout.EAST);
        pnlLuong.setPreferredSize(new Dimension(154, 34));
        JPanel pnlChon = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 16));
        pnlChon.setOpaque(false);
        pnlChon.add(pnlLuong);
        pnlChon.add(chkChon);
        pnl.add(pnlChon, BorderLayout.EAST); // Chọn luôn là thao tác cuối dòng.
        return pnl;
    }

    /** Màu theo checkbox, không phụ thuộc focus của ô nhập hoặc chuột. */
    private void capNhatMauDong(JPanel pnl, boolean chon) {
        pnl.setBackground(chon ? ThemeFlatLaf.MAU_CHINH_NHE : ThemeFlatLaf.MAU_NEN_THE);
        pnl.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(
                chon ? ThemeFlatLaf.MAU_CHINH_VIEN : ThemeFlatLaf.MAU_VIEN),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        pnl.repaint();
    }

    private static JLabel nhan(String chu) {
        JLabel lbl = new JLabel(chu);
        lbl.putClientProperty("html.disable", true);
        lbl.setToolTipText(chu);
        lbl.setMinimumSize(new Dimension(0, 0));
        return lbl;
    }

    private void capNhatLuaChon() {
        int so = 0;
        for (LuaChon muc : luaChon.values()) if (muc.chon) so++;
        lblDaChon.setText("Đã chọn " + so);
        btnChon.setText("Thêm " + so + " vật tư");
        btnChon.setEnabled(so > 0 && !dangXacNhan && !daDong);
        btnBoChon.setEnabled(so > 0 && !dangXacNhan && !daDong);
    }

    private String donViHieuLuc(LuaChon muc) {
        ChiTietBaoGia giaCu = giaDaThoaThuan.get(muc.phuTung.getMaPhuTung());
        return giaCu == null ? muc.phuTung.getDonViTinh() : giaCu.getDonViTinh();
    }

    private static long docLuong(String raw, String donVi) {
        String chu = raw.trim().replace(',', '.');
        if (!chu.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Số lượng phải là số dương, tối đa 2 số lẻ; chỉ lít được lẻ.");
        }
        long luong = TinhTienVAT.soLuongPhanTram(Double.parseDouble(chu));
        if (luong <= 0 || !"lít".equals(donVi) && luong % 100 != 0) {
            throw new IllegalArgumentException("Số lượng phải dương; chỉ đơn vị lít được nhập số lẻ.");
        }
        return luong;
    }

    private ChiTietBaoGia kiemTra(LuaChon muc, long luong) {
        PhuTung p = muc.phuTung;
        if (!p.isHoatDong()) throw new IllegalArgumentException("Vật tư đã ngừng hoạt động.");
        long tongLuong = Math.addExact(luongDaCo.getOrDefault(p.getMaPhuTung(), 0L), luong);
        if (tongLuong > TinhTienVAT.soLuongPhanTram(p.getTonKhaDung())) {
            throw new IllegalArgumentException("Lượng đã có + lượng thêm vượt tồn khả dụng (" + TinhTienVAT.dinhDangSoLuong(p.getTonKhaDung()) + ").");
        }
        ChiTietBaoGia giaCu = giaDaThoaThuan.get(p.getMaPhuTung());
        return new ChiTietBaoGia(null, null, dichVu, p,
                giaCu == null ? p.getTenPhuTung() : giaCu.getTenHangMuc(), donViHieuLuc(muc),
                luong / 100.0, giaCu == null ? p.getGiaBan() : giaCu.getDonGia(), true,
                giaCu == null ? p.getThueSuatVAT() : giaCu.getThueSuatVAT());
    }

    private void doiLuong(LuaChon muc, int huong) {
        try {
            String donVi = donViHieuLuc(muc);
            long buoc = "lít".equals(donVi) ? 1 : 100;
            long luong = Math.addExact(docLuong(muc.luongNhap, donVi), huong * buoc);
            kiemTra(muc, luong);
            muc.txtLuong.setText(TinhTienVAT.dinhDangSoLuong(luong / 100.0));
        } catch (IllegalArgumentException | ArithmeticException ex) {
            loiLuaChon(muc, ex);
        }
    }

    private void xacNhan() {
        if (dangXacNhan || daDong || danhSachKetQua != null) return;
        dangXacNhan = true;
        capNhatLuaChon();
        List<ChiTietBaoGia> ketQua = new ArrayList<>();
        long tong = 0;
        try {
            for (LuaChon muc : luaChon.values()) {
                if (!muc.chon) continue;
                try {
                    ChiTietBaoGia dong = kiemTra(muc, docLuong(muc.luongNhap, donViHieuLuc(muc)));
                    tong = Math.addExact(tong, dong.getThanhTien());
                    ketQua.add(dong);
                } catch (IllegalArgumentException | ArithmeticException ex) {
                    loiLuaChon(muc, ex);
                    return;
                }
            }
            if (ketQua.isEmpty()) return;
            danhSachKetQua = List.copyOf(ketQua);
            dispose();
        } finally {
            dangXacNhan = false;
            capNhatLuaChon();
        }
    }

    private void loiLuaChon(LuaChon muc, RuntimeException ex) {
        baoLoi(muc.phuTung.getMaPhuTung() + ": " + (ex instanceof ArithmeticException
                ? "Số lượng hoặc tổng tiền gồm VAT vượt giới hạn." : ex.getMessage()));
        if (muc.txtLuong == null || !SwingUtilities.isDescendingFrom(muc.txtLuong, pnlDanhSach)
                && !SwingUtilities.isDescendingFrom(muc.txtLuong, pnlDongLoi)) {
            pnlDongLoi.removeAll();
            pnlDongLoi.add(taoDong(muc), BorderLayout.CENTER);
            pnlDongLoi.setVisible(true);
            pnlDongLoi.revalidate();
        }
        JTextField txtLoi = muc.txtLuong;
        txtLoi.scrollRectToVisible(new java.awt.Rectangle(0, 0, txtLoi.getWidth(), txtLoi.getHeight()));
        txtLoi.requestFocusInWindow();
        // Card lỗi vừa ghim cần một lượt layout trước khi nhận focus trên desktop.
        SwingUtilities.invokeLater(() -> {
            if (!daDong && txtLoi.isShowing()) txtLoi.requestFocusInWindow();
        });
    }

    private void baoLoi(String chu) { thongBao(chu, true); }

    private void thongBao(String chu, boolean loi) {
        lblTrangThai.setText(chu);
        lblTrangThai.setToolTipText(chu);
        lblTrangThai.setForeground(loi ? ThemeFlatLaf.MAU_DO_CHU : ThemeFlatLaf.MAU_CHU_PHU);
    }
}
