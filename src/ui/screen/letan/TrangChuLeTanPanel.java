package ui.screen.letan;

import dao.HoSoLeTanDAO;
import dao.TrangChuLeTanDAO;
import dao.ThongBaoDAO;
import entity.HoSoLeTan;
import entity.TaiKhoan;
import entity.ThongBao;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import ui.component.TheTongQuanPanel;
import ui.component.TheBoGocPanel;
import ui.component.NhanBoGocLabel;
import ui.component.ThemeFlatLaf;
import session.SessionNguoiDung;

/** Tổng quan công việc tại quầy, số liệu được đọc lại mỗi lần mở màn hình. */
public class TrangChuLeTanPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JLabel[] lblKpi = { new JLabel("—"), new JLabel("—"), new JLabel("—"), new JLabel("—") };
    private final JLabel lblTomTat = new JLabel("Chưa tải dữ liệu.");
    private final JLabel lblKetQua = new JLabel(" ");
    private final DefaultTableModel mau = GiaoDienLeTan.mau("Hồ sơ", "Biển số", "Khách hàng", "Giai đoạn", "Cần chú ý");
    private final JTable tbl = GiaoDienLeTan.bang(mau);
    private List<HoSoLeTan> danhSach = new ArrayList<>();
    private final TrangChuLeTanDAO tongQuanDAO;
    private final HoSoLeTanDAO hoSoDAO;
    private final ThongBaoDAO thongBaoDAO;
    private final String maNhanVien;
    private final Consumer<ThongBao> moThongBao;
    private final Runnable lamMoiChamDo;
    private final NhanBoGocLabel lblChuaDoc = new NhanBoGocLabel("Chưa tải", 10,
            ThemeFlatLaf.MAU_DO_DAM, java.awt.Color.WHITE, null, 2, 8);
    private final JLabel lblTrangThaiThongBao = new JLabel("Chưa tải thông báo.");
    private final JPanel pnlDanhSachThongBao = new JPanel();
    private final JButton btnDanhDau = ThemeFlatLaf.taoNutPhu("Đánh dấu đã đọc tất cả");
    private final JButton btnXemTatCa = ThemeFlatLaf.taoNutPhu("Xem tất cả");
    private final JButton btnThuLaiThongBao = ThemeFlatLaf.taoNutPhu("Thử lại");
    // Các cờ chỉ đọc/ghi trên EDT. Mỗi khối gộp nhiều yêu cầu thành một lượt tải kế tiếp.
    private boolean dangTaiTongQuan;
    private boolean choLamMoiTongQuan;
    private boolean daTaiTongQuan;
    private boolean dangTaiThongBao;
    private boolean choLamMoiThongBao;
    private boolean xemTatCaThongBao;
    private boolean dangHienTatCaThongBao;
    private boolean daTaiThongBao;
    private int soChuaDoc;
    private List<ThongBao> thongBaoHienTai = List.of();

    public TrangChuLeTanPanel(Runnable tiepNhan, Consumer<String> moDanhSach, Consumer<HoSoLeTan> moHoSo,
                              Runnable moKhachXe) {
        this(tiepNhan, moDanhSach, moHoSo, moKhachXe, SessionNguoiDung.getTaiKhoanHienTai(), null, null);
    }

    public TrangChuLeTanPanel(Runnable tiepNhan, Consumer<String> moDanhSach, Consumer<HoSoLeTan> moHoSo,
            Runnable moKhachXe, TaiKhoan taiKhoan, Consumer<ThongBao> moThongBao, Runnable lamMoiChamDo) {
        this(tiepNhan, moDanhSach, moHoSo, moKhachXe, taiKhoan, moThongBao, lamMoiChamDo,
                new TrangChuLeTanDAO(), new HoSoLeTanDAO(), new ThongBaoDAO());
    }

    /** Điểm tiêm DAO cho kiểm thử không DB; định danh người nhận chụp một lần khi tạo panel. */
    public TrangChuLeTanPanel(Runnable tiepNhan, Consumer<String> moDanhSach, Consumer<HoSoLeTan> moHoSo,
            Runnable moKhachXe, TaiKhoan taiKhoan, Consumer<ThongBao> moThongBao, Runnable lamMoiChamDo,
            TrangChuLeTanDAO tongQuanDAO, HoSoLeTanDAO hoSoDAO, ThongBaoDAO thongBaoDAO) {
        this.tongQuanDAO = java.util.Objects.requireNonNull(tongQuanDAO);
        this.hoSoDAO = java.util.Objects.requireNonNull(hoSoDAO);
        this.thongBaoDAO = java.util.Objects.requireNonNull(thongBaoDAO);
        this.moThongBao = moThongBao;
        this.lamMoiChamDo = lamMoiChamDo;
        String ma = taiKhoan != null && taiKhoan.isHoatDong() && "LE_TAN".equals(taiKhoan.getVaiTro())
                && taiKhoan.getNhanVien() != null ? taiKhoan.getNhanVien().getMaNhanVien() : null;
        maNhanVien = ma == null || ma.isBlank() ? null : ma;
        setLayout(new BorderLayout(12, 12));
        setBackground(ThemeFlatLaf.MAU_NEN_APP);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        JButton btnThem = ThemeFlatLaf.taoNutChinh("+ Tiếp nhận xe");
        btnThem.addActionListener(e -> tiepNhan.run());
        JButton btnMoi = ThemeFlatLaf.taoNutPhu("Làm mới");
        btnMoi.addActionListener(e -> lamMoi());
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);
        pnlDau.add(GiaoDienLeTan.dau("Tổng quan quầy Lễ tân", btnMoi, btnThem), BorderLayout.NORTH);
        JPanel pnlKpi = new JPanel(new GridLayout(1, 4, 10, 0));
        pnlKpi.setOpaque(false);
        String[] ten = { "Hồ sơ đang xử lý", "Chờ lập hóa đơn", "Quá giờ hẹn giao", "Chờ bàn giao xe" };
        String[] loc = { "DANG_XU_LY", "CHO_LAP_HD", "TRE_HEN", "CHO_BAN_GIAO" };
        for (int i = 0; i < ten.length; i++) {
            if (i == 2) {
                lblKpi[i].setForeground(ThemeFlatLaf.MAU_DO_CHU);
            }
            String boLoc = loc[i];
            pnlKpi.add(new TheTongQuanPanel(ten[i], lblKpi[i], "Xem hồ sơ", () -> moDanhSach.accept(boLoc)));
        }
        pnlDau.add(pnlKpi, BorderLayout.CENTER);
        pnlDau.add(lblTomTat, BorderLayout.SOUTH);
        NoiDungCuon pnlNoiDung = new NoiDungCuon();
        themKhoi(pnlNoiDung, pnlDau);
        themKhoi(pnlNoiDung, taoKhoiThongBao());
        JPanel pnlBang = new JPanel(new BorderLayout(0, 10));
        pnlBang.setOpaque(false);
        tbl.setPreferredScrollableViewportSize(new Dimension(800, tbl.getRowHeight() * 10));
        pnlBang.add(GiaoDienLeTan.cuon(tbl), BorderLayout.CENTER);
        JButton btnXem = ThemeFlatLaf.taoNutChinh("Mở hồ sơ đã chọn");
        btnXem.setEnabled(false);
        tbl.getSelectionModel().addListSelectionListener(e -> btnXem.setEnabled(tbl.getSelectedRow() >= 0));
        btnXem.addActionListener(e -> {
            if (tbl.getSelectedRow() >= 0) {
                moHoSo.accept(danhSach.get(tbl.convertRowIndexToModel(tbl.getSelectedRow())));
            }
        });
        pnlBang.add(GiaoDienLeTan.hang(lblKetQua, btnXem), BorderLayout.SOUTH);
        themKhoi(pnlNoiDung, GiaoDienLeTan.the("Việc ưu tiên · tối đa 10 hồ sơ · trễ hẹn → chờ thu/giao → hàng chờ", pnlBang));
        JScrollPane scrNoiDung = GiaoDienLeTan.cuon(pnlNoiDung);
        scrNoiDung.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrNoiDung, BorderLayout.CENTER);
    }

    public void lamMoi() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::lamMoi);
            return;
        }
        taiTongQuan();
        lamMoiThongBao();
    }

    private void taiTongQuan() {
        if (dangTaiTongQuan) {
            choLamMoiTongQuan = true;
            return;
        }
        dangTaiTongQuan = true;
        lblKetQua.setText(daTaiTongQuan ? "Đang cập nhật · giữ dữ liệu lần trước…" : "Đang tải hồ sơ…");
        chayNen("garage-le-tan-tong-quan", () -> {
            try {
                Map<String, Integer> so = tongQuanDAO.laySoLieu();
                List<HoSoLeTan> hoSo = hoSoDAO.layUuTien();
                // Chuẩn bị toàn bộ dòng ở nền, tránh cập nhật dở dang nếu DTO không hợp lệ.
                List<Object[]> dong = new ArrayList<>();
                for (HoSoLeTan h : hoSo.stream().limit(10).toList()) {
                    var p = h.getPhieu();
                    String chuY = h.isTreHen() ? "Trễ hẹn: " + GiaoDienLeTan.luc(h.getHanHoanThanh())
                            : "HANG_CHO".equals(p.getTrangThaiPhanCong()) ? "Chờ kiểm tra: " + GiaoDienLeTan.luc(p.getGioHen())
                            : p.isXeQuayLai() ? "Xe quay lại" : "Theo dõi bước tiếp theo";
                    dong.add(new Object[] { p.getMaPhieu(), p.getXe().getBienSo(), p.getKhachHang().getHoTen(),
                            HoSoLeTan.tenTrangThai(h.getTrangThai()), chuY });
                }
                SwingUtilities.invokeLater(() -> {
                    hienTongQuan(so, hoSo.stream().limit(10).toList(), dong);
                    ketThucTongQuan();
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    lblTomTat.setText(daTaiTongQuan ? "Không cập nhật được số liệu · dữ liệu cũ. Bấm Làm mới để thử lại."
                            : "Không tải được số liệu, không coi dữ liệu lỗi là số 0.");
                    lblKetQua.setText("Bấm Làm mới để thử lại.");
                    lblKetQua.setToolTipText(ex.getMessage());
                    ketThucTongQuan();
                });
            }
        });
    }

    private void hienTongQuan(Map<String, Integer> so, List<HoSoLeTan> hoSo, List<Object[]> dong) {
        String[] khoa = { "DANG_XU_LY", "CHO_LAP_HD", "TRE_HEN", "CHO_BAN_GIAO" };
        for (int i = 0; i < khoa.length; i++) {
            lblKpi[i].setText(String.valueOf(so.get(khoa[i])));
        }
        lblTomTat.setText("Hôm nay nhận: " + so.get("MoiHomNay") + " xe · Đã giao: " + so.get("GiaoHomNay")
                + " · Hàng chờ kiểm tra: " + so.get("HangCho") + " · Xe quay lại đang xử lý: " + so.get("QuayLai"));
        danhSach = hoSo;
        mau.setRowCount(0);
        for (Object[] d : dong) {
            mau.addRow(d);
        }
        lblKetQua.setText(danhSach.isEmpty() ? "Không có hồ sơ đang xử lý." : "Chọn dòng để mở chi tiết.");
        lblKetQua.setToolTipText(null);
        daTaiTongQuan = true;
    }

    private void ketThucTongQuan() {
        dangTaiTongQuan = false;
        if (choLamMoiTongQuan) {
            choLamMoiTongQuan = false;
            taiTongQuan();
        }
    }

    private JPanel taoKhoiThongBao() {
        JPanel pnl = new TheBoGocPanel(new BorderLayout(0, 10), 8,
                ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel lblTieuDe = new JLabel("Thông báo mới tại quầy");
        lblTieuDe.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        JPanel pnlDau = new JPanel(new BorderLayout(8, 8));
        pnlDau.setOpaque(false);
        pnlDau.add(GiaoDienLeTan.hang(lblTieuDe, lblChuaDoc), BorderLayout.WEST);
        pnlDau.add(GiaoDienLeTan.hang(btnDanhDau, btnXemTatCa), BorderLayout.EAST);
        btnDanhDau.setEnabled(false);
        btnDanhDau.addActionListener(e -> taiThongBao(true));
        btnXemTatCa.setVisible(false);
        btnXemTatCa.addActionListener(e -> {
            xemTatCaThongBao = !xemTatCaThongBao;
            if (!xemTatCaThongBao) {
                hienDanhSachThongBao();
            }
            lamMoiThongBao();
        });
        btnThuLaiThongBao.addActionListener(e -> lamMoiThongBao());
        btnThuLaiThongBao.setVisible(false);
        pnlDanhSachThongBao.setLayout(new BoxLayout(pnlDanhSachThongBao, BoxLayout.Y_AXIS));
        pnlDanhSachThongBao.setOpaque(false);
        pnl.add(pnlDau, BorderLayout.NORTH);
        pnl.add(pnlDanhSachThongBao, BorderLayout.CENTER);
        pnl.add(GiaoDienLeTan.hang(lblTrangThaiThongBao, btnThuLaiThongBao), BorderLayout.SOUTH);
        return pnl;
    }

    /** MainFrame gọi ngay sau khi mở thành công và đánh dấu một thông báo đã đọc. */
    public void lamMoiThongBao() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::lamMoiThongBao);
            return;
        }
        taiThongBao(false);
    }

    private void taiThongBao(boolean danhDauTatCa) {
        if (maNhanVien == null) {
            lblChuaDoc.setText("Không khả dụng");
            lblTrangThaiThongBao.setText("Chỉ tài khoản Lễ tân đang hoạt động có người nhận mới được tải thông báo.");
            return;
        }
        if (dangTaiThongBao) {
            if (!danhDauTatCa) {
                choLamMoiThongBao = true;
            }
            return;
        }
        dangTaiThongBao = true;
        btnDanhDau.setEnabled(false);
        btnXemTatCa.setEnabled(false);
        btnThuLaiThongBao.setEnabled(false);
        lblTrangThaiThongBao.setText(danhDauTatCa ? "Đang đánh dấu đã đọc…"
                : daTaiThongBao ? "Đang cập nhật · giữ dữ liệu lần trước…" : "Đang tải thông báo…");
        boolean layTatCa = xemTatCaThongBao;
        chayNen("garage-le-tan-thong-bao", () -> {
            try {
                if (danhDauTatCa) {
                    thongBaoDAO.danhDauTatCaDaDoc(maNhanVien);
                    SwingUtilities.invokeLater(() -> {
                        if (lamMoiChamDo != null) {
                            lamMoiChamDo.run();
                        }
                    });
                }
                int dem = thongBaoDAO.demChuaDoc(maNhanVien);
                List<ThongBao> doc = thongBaoDAO.layDanhSachChuaDoc(maNhanVien, layTatCa);
                if (dem < 0) {
                    throw new IllegalStateException("Số chưa đọc không hợp lệ.");
                }
                // Phòng vệ ngay tại UI: DAO trả sai người nhận cũng không được lộ nội dung.
                List<ThongBao> hopLe = new ArrayList<>();
                for (ThongBao tb : doc) {
                    if (tb != null && !tb.isDaDoc() && tb.getNguoiNhan() != null
                            && maNhanVien.equals(tb.getNguoiNhan().getMaNhanVien())) {
                        hopLe.add(tb);
                    }
                }
                SwingUtilities.invokeLater(() -> {
                    soChuaDoc = dem;
                    thongBaoHienTai = List.copyOf(hopLe);
                    daTaiThongBao = true;
                    lblChuaDoc.setText(dem + " chưa đọc");
                    lblTrangThaiThongBao.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
                    lblTrangThaiThongBao.setText(dem == 0 ? "Bạn đã đọc hết thông báo."
                            : hopLe.isEmpty() ? "Có " + dem + " mục chưa đọc nhưng chưa có nội dung phù hợp. Thử lại."
                            : "Mở thông báo để xem hồ sơ liên quan.");
                    lblTrangThaiThongBao.setToolTipText(null);
                    btnThuLaiThongBao.setVisible(dem > 0 && hopLe.isEmpty());
                    hienDanhSachThongBao();
                    ketThucThongBao();
                });
            } catch (SQLException | RuntimeException ex) {
                SwingUtilities.invokeLater(() -> {
                    xemTatCaThongBao = dangHienTatCaThongBao;
                    lblTrangThaiThongBao.setForeground(ThemeFlatLaf.MAU_DO_CHU);
                    lblTrangThaiThongBao.setText(daTaiThongBao
                            ? "Không cập nhật được · dữ liệu cũ, chưa xác nhận số chưa đọc. Thử lại."
                            : "Không tải được thông báo · chưa xác định số chưa đọc. Thử lại.");
                    lblTrangThaiThongBao.setToolTipText(ex.getMessage());
                    btnThuLaiThongBao.setVisible(true);
                    ketThucThongBao();
                });
            }
        });
    }

    private void ketThucThongBao() {
        dangTaiThongBao = false;
        btnDanhDau.setEnabled(daTaiThongBao && soChuaDoc > 0);
        btnXemTatCa.setEnabled(true);
        btnThuLaiThongBao.setEnabled(true);
        revalidate();
        repaint();
        if (choLamMoiThongBao) {
            choLamMoiThongBao = false;
            taiThongBao(false);
        }
    }

    private void hienDanhSachThongBao() {
        pnlDanhSachThongBao.removeAll();
        int gioiHan = xemTatCaThongBao ? thongBaoHienTai.size() : Math.min(3, thongBaoHienTai.size());
        for (int i = 0; i < gioiHan; i++) {
            themKhoi(pnlDanhSachThongBao, taoTheThongBao(thongBaoHienTai.get(i)));
        }
        dangHienTatCaThongBao = xemTatCaThongBao;
        btnXemTatCa.setText(xemTatCaThongBao ? "Thu gọn" : "Xem tất cả");
        btnXemTatCa.setVisible(soChuaDoc > 3 || thongBaoHienTai.size() > 3);
        pnlDanhSachThongBao.revalidate();
        pnlDanhSachThongBao.repaint();
    }

    private JPanel taoTheThongBao(ThongBao tb) {
        JPanel pnl = new TheBoGocPanel(new BorderLayout(12, 6), 6,
                ThemeFlatLaf.MAU_DO_THE_TB, ThemeFlatLaf.MAU_DO_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JPanel pnlChu = new JPanel(new GridLayout(3, 1, 0, 3));
        pnlChu.setOpaque(false);
        JLabel lblTieuDe = new JLabel(tb.getTieuDe());
        lblTieuDe.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        JLabel lblNoiDung = new JLabel(tb.getNoiDung());
        // Không dùng HTML; chuỗi dài co theo chiều ngang và vẫn đọc đủ qua tooltip.
        for (JLabel lbl : new JLabel[] { lblTieuDe, lblNoiDung }) {
            lbl.putClientProperty("html.disable", Boolean.TRUE);
            lbl.setToolTipText(lbl.getText());
            lbl.setPreferredSize(new Dimension(0, lbl.getPreferredSize().height));
        }
        JLabel lblThoiDiem = new JLabel("● Chưa đọc · " + GiaoDienLeTan.luc(tb.getThoiDiemTao()));
        lblThoiDiem.setForeground(ThemeFlatLaf.MAU_DO_CHU);
        pnlChu.add(lblTieuDe);
        pnlChu.add(lblNoiDung);
        pnlChu.add(lblThoiDiem);
        pnl.add(pnlChu, BorderLayout.CENTER);
        JButton btnMo = ThemeFlatLaf.taoNutChinh("Mở hồ sơ");
        btnMo.setEnabled(moThongBao != null);
        btnMo.setToolTipText(tb.getMaLienKet());
        btnMo.addActionListener(e -> moThongBao.accept(tb));
        JPanel pnlNut = new JPanel(new java.awt.GridBagLayout());
        pnlNut.setOpaque(false);
        pnlNut.add(btnMo);
        pnl.add(pnlNut, BorderLayout.EAST);
        return pnl;
    }

    private static void chayNen(String ten, Runnable congViec) {
        Thread luong = new Thread(congViec, ten);
        luong.setDaemon(true);
        luong.start();
    }

    private static void themKhoi(JPanel cot, JPanel khoi) {
        // Tính lại chiều cao khi mở rộng/thu gọn, không khóa maximumSize lúc khởi tạo.
        JPanel boc = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;
            @Override public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        boc.setOpaque(false);
        boc.setAlignmentX(LEFT_ALIGNMENT);
        boc.add(khoi);
        cot.add(boc);
        cot.add(Box.createVerticalStrut(12));
    }

    private static final class NoiDungCuon extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        private NoiDungCuon() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int huong, int chieu) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int huong, int chieu) { return 160; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
