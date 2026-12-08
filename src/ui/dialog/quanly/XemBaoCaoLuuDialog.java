package ui.dialog.quanly;

import entity.BaoCaoLuu;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.JRootPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ui.component.NhanBoGocLabel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import utils.DinhDangUtil;
import utils.ThongKeDoanhThuUtil;

/** Xem bản chụp đã lưu, không truy vấn hoặc tính lại số liệu lịch sử. */
public class XemBaoCaoLuuDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final String DAU_TIEU_CHI = "TIÊU CHÍ THỐNG KÊ\n";
    private static final String DAU_KET_LUAN = "\n\nKẾT LUẬN\n";
    private static final String DAU_BIEU_DO = "\n\nDỮ LIỆU BIỂU ĐỒ\n";
    private static final String KHONG_CO = "Không có nội dung tách riêng đáng tin cậy trong bản chụp này. "
            + "Vui lòng xem tab Văn bản gốc; không suy diễn từ dữ liệu hiện tại.";
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter THANG = DateTimeFormatter.ofPattern("MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    /**
     * @param cha cửa sổ cha (có thể null)
     * @param bc báo cáo chứa số tổng hợp và văn bản snapshot đã lưu
     * @param xemDuLieuHienTai callback tự lên lịch điều hướng sau khi dialog dispose;
     *                        null nếu không cung cấp điều hướng
     */
    public XemBaoCaoLuuDialog(Window cha, BaoCaoLuu bc, Runnable xemDuLieuHienTai) {
        super(cha, "Xem báo cáo đã lưu", ModalityType.APPLICATION_MODAL);
        Objects.requireNonNull(bc, "Báo cáo đã lưu không được null.");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);
        getRootPane().putClientProperty("JRootPane.titleBarBackground", ThemeFlatLaf.MAU_TITLE_BAR);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", ThemeFlatLaf.MAU_SIDEBAR_CHU);

        String vanBanGoc = bc.getDuLieuChiTiet() == null ? "" : bc.getDuLieuChiTiet();
        Snapshot snapshot = docSnapshot(vanBanGoc);
        JPanel pnlGoc = new JPanel(new BorderLayout(0, 12));
        pnlGoc.setBackground(ThemeFlatLaf.MAU_NEN_APP);
        pnlGoc.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        NoiDungCuonPanel pnlNoiDung = new NoiDungCuonPanel();
        JPanel pnlDau = new JPanel(new BorderLayout(0, 12));
        pnlDau.setOpaque(false);
        pnlDau.add(taoDauTrang(bc), BorderLayout.CENTER);
        JPanel pnlKpi = new JPanel(new GridLayout(1, 3, 10, 0));
        pnlKpi.setOpaque(false);
        pnlKpi.add(taoKpi("TỔNG DOANH THU", DinhDangUtil.dinhDangTien(bc.getTongDoanhThu()),
                "Giá trị tại thời điểm lập", true));
        pnlKpi.add(taoKpi("HÓA ĐƠN ĐÃ THU", String.valueOf(bc.getSoHoaDon()), "Số lượng đã lưu", false));
        pnlKpi.add(taoKpi("Xe đã bàn giao", String.valueOf(bc.getSoXeHoanThanh()), "Số lượng đã lưu", false));
        pnlDau.add(pnlKpi, BorderLayout.SOUTH);
        pnlNoiDung.add(pnlDau, BorderLayout.NORTH);
        pnlNoiDung.add(taoTabs(snapshot, vanBanGoc), BorderLayout.CENTER);
        JScrollPane scrNoiDung = taoKhungCuon(pnlNoiDung);
        scrNoiDung.setBorder(BorderFactory.createEmptyBorder());
        pnlGoc.add(scrNoiDung, BorderLayout.CENTER);
        pnlGoc.add(taoChanTrang(xemDuLieuHienTai), BorderLayout.SOUTH);
        setContentPane(pnlGoc);

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dongBaoCaoLuu");
        getRootPane().getActionMap().put("dongBaoCaoLuu", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
        gioiHanTheoManHinh(cha);
    }

    private JPanel taoDauTrang(BaoCaoLuu bc) {
        TheBoGocPanel pnl = taoThe();
        JPanel pnlTieuDe = new JPanel(new BorderLayout(10, 8));
        pnlTieuDe.setOpaque(false);
        JTextArea txaTieuDe = taoVanBan(hienThi(bc.getTieuDe()), true);
        txaTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_LON);
        pnlTieuDe.add(txaTieuDe, BorderLayout.CENTER);
        JPanel pnlNhan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pnlNhan.setOpaque(false);
        NhanBoGocLabel lblNhan = new NhanBoGocLabel("Bản chụp đã lưu", 999,
                ThemeFlatLaf.MAU_CHINH_NHE, ThemeFlatLaf.MAU_CHINH, ThemeFlatLaf.MAU_CHINH_VIEN, 5, 10);
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        pnlNhan.add(lblNhan);
        pnlTieuDe.add(pnlNhan, BorderLayout.EAST);
        pnl.add(pnlTieuDe, BorderLayout.NORTH);

        String nguoiLap = bc.getNguoiLap() == null ? "—"
                : hienThi(bc.getNguoiLap().getHoTen()) + " (" + hienThi(bc.getNguoiLap().getMaNhanVien()) + ")";
        JPanel pnlThongTin = new JPanel(new GridLayout(2, 2, 16, 6));
        pnlThongTin.setOpaque(false);
        pnlThongTin.add(taoVanBan("Mã báo cáo: " + hienThi(bc.getMaBaoCao()), true));
        pnlThongTin.add(taoVanBan("Kỳ: " + hienThi(DinhDangUtil.dinhDangNgay(bc.getTuNgay()))
                + " – " + hienThi(DinhDangUtil.dinhDangNgay(bc.getDenNgay())), true));
        pnlThongTin.add(taoVanBan("Người lập: " + nguoiLap, true));
        pnlThongTin.add(taoVanBan("Lập lúc: " + hienThi(DinhDangUtil.dinhDangNgayGio(bc.getThoiDiemLap())), true));
        pnl.add(pnlThongTin, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel taoKpi(String nhan, String giaTri, String moTa, boolean tien) {
        TheBoGocPanel pnl = taoThe();
        JLabel lblNhan = new JLabel(nhan);
        lblNhan.setFont(ThemeFlatLaf.FONT_CHU_NHO_DAM);
        lblNhan.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        JLabel lblGiaTri = new JLabel(giaTri, tien ? SwingConstants.RIGHT : SwingConstants.LEFT);
        lblGiaTri.setFont(new Font(ThemeFlatLaf.TEN_FONT, Font.BOLD, 23));
        lblGiaTri.setForeground(ThemeFlatLaf.MAU_CHINH);
        lblGiaTri.setToolTipText(giaTri);
        pnl.add(lblNhan, BorderLayout.NORTH);
        pnl.add(lblGiaTri, BorderLayout.CENTER);
        pnl.add(taoVanBan(moTa, true), BorderLayout.SOUTH);
        return pnl;
    }

    private JTabbedPane taoTabs(Snapshot snapshot, String vanBanGoc) {
        JTabbedPane tab = new JTabbedPane();
        tab.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        tab.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        tab.setPreferredSize(new Dimension(760, 285));
        tab.addTab("Tiêu chí", taoMucVanBan("Tiêu chí thống kê đã lưu",
                snapshot == null ? KHONG_CO : snapshot.tieuChi()));
        tab.addTab("Kết luận", taoMucVanBan("Kết luận tại thời điểm lưu",
                snapshot == null ? KHONG_CO : snapshot.ketLuan()));
        tab.addTab("Dữ liệu biểu đồ", snapshot == null
                ? taoMucVanBan("Không tách được dữ liệu biểu đồ", KHONG_CO) : taoDuLieuBieuDo(snapshot));

        TheBoGocPanel pnlGoc = taoThe();
        String trangThai = snapshot == null
                ? "Bản cũ hoặc không đúng định dạng V2: hiển thị nguyên văn, không suy diễn tiêu chí / kết luận."
                : "Nguyên văn snapshot đã lưu (bao gồm dấu phiên bản và mọi giá trị định dạng).";
        pnlGoc.add(taoVanBan(trangThai, true), BorderLayout.NORTH);
        JTextArea txaGoc = taoVanBan(vanBanGoc, false);
        txaGoc.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        if (vanBanGoc.isEmpty()) {
            txaGoc.setToolTipText("Báo cáo không có văn bản chi tiết đã lưu.");
        }
        pnlGoc.add(taoKhungCuon(txaGoc), BorderLayout.CENTER);
        tab.addTab("Văn bản gốc", pnlGoc);
        if (snapshot == null) {
            tab.setSelectedComponent(pnlGoc);
        } else {
            tab.setSelectedIndex(2);
        }
        return tab;
    }

    private JPanel taoMucVanBan(String tieuDe, String noiDung) {
        TheBoGocPanel pnl = taoThe();
        JLabel lblTieuDe = new JLabel(tieuDe);
        lblTieuDe.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
        lblTieuDe.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        pnl.add(lblTieuDe, BorderLayout.NORTH);
        pnl.add(taoKhungCuon(taoVanBan(noiDung, true)), BorderLayout.CENTER);
        return pnl;
    }

    private JComponent taoDuLieuBieuDo(Snapshot snapshot) {
        JTabbedPane tabHienThi = new JTabbedPane();
        tabHienThi.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        try {
            BieuDoBanLuuPanel pnlBieuDo = new BieuDoBanLuuPanel(snapshot);
            tabHienThi.addTab("Biểu đồ", taoKhungCuon(pnlBieuDo));
        } catch (NumberFormatException ex) {
            tabHienThi.addTab("Biểu đồ", taoMucVanBan("Không thể dựng biểu đồ",
                    "Giá trị tiền đã lưu nằm ngoài phạm vi hỗ trợ. Xem Bảng số liệu hoặc Văn bản gốc; "
                            + "không thay thế bằng dữ liệu hiện tại."));
        }
        tabHienThi.addTab("Bảng số liệu", taoBang(snapshot));
        JPanel pnl = new JPanel(new BorderLayout(0, 8));
        pnl.setOpaque(false);
        pnl.add(taoVanBan("Biểu đồ từ bản chụp ngày/tháng đã lưu; không có dữ liệu theo giờ. "
                + "Bản một ngày hiển thị một cột tổng ngày, không lấy giao dịch hiện tại để dựng lại lịch sử.", true),
                BorderLayout.NORTH);
        pnl.add(tabHienThi, BorderLayout.CENTER);
        return pnl;
    }

    private JPanel taoBang(Snapshot snapshot) {
        TheBoGocPanel pnl = taoThe();
        pnl.add(taoVanBan("Các giá trị biểu đồ được lưu nguyên dạng; không tính lại hoặc bổ sung kỳ trống.", true),
                BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(new String[] {snapshot.cotKy(), "DOANH THU"}, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tbl = new JTable(model);
        ThemeFlatLaf.chuanHoaBang(tbl);
        ganEnterDong(tbl);
        tbl.setFillsViewportHeight(true);
        tbl.getTableHeader().setResizingAllowed(true);
        DefaultTableCellRenderer rendererTien = new DefaultTableCellRenderer();
        rendererTien.setHorizontalAlignment(SwingConstants.RIGHT);
        tbl.getColumnModel().getColumn(1).setCellRenderer(rendererTien);
        JScrollPane scrBang = taoKhungCuon(tbl);
        pnl.add(scrBang, BorderLayout.CENTER);
        PhanTrangPanel pnlPhanTrang = new PhanTrangPanel(0, "kỳ đã lưu");
        pnlPhanTrang.datSuKienChuyenTrang(trang ->
                hienThiTrang(snapshot, model, tbl, scrBang, pnlPhanTrang, trang));
        pnl.add(pnlPhanTrang, BorderLayout.SOUTH);
        hienThiTrang(snapshot, model, tbl, scrBang, pnlPhanTrang, 1);
        return pnl;
    }

    /** Chỉ chia trang các dòng snapshot trong bộ nhớ, giữ nguyên thứ tự và giá trị. */
    private void hienThiTrang(Snapshot snapshot, DefaultTableModel model, JTable tbl,
            JScrollPane scrBang, PhanTrangPanel pnlPhanTrang, int trang) {
        pnlPhanTrang.capNhatDuLieu(trang, snapshot.cacDong().size());
        int batDau = (pnlPhanTrang.getTrangHienTai() - 1) * PhanTrangPanel.SO_DONG_MOI_TRANG;
        int ketThuc = Math.min(batDau + PhanTrangPanel.SO_DONG_MOI_TRANG, snapshot.cacDong().size());
        tbl.clearSelection();
        model.setRowCount(0);
        for (int i = batDau; i < ketThuc; i++) {
            model.addRow(snapshot.cacDong().get(i));
        }
        scrBang.getVerticalScrollBar().setValue(0);
    }

    private JPanel taoChanTrang(Runnable xemDuLieuHienTai) {
        JPanel pnl = new JPanel(new BorderLayout(0, 10));
        pnl.setOpaque(false);
        JTextArea txaLuuY = taoVanBan("Bản chụp không lưu từng giao dịch riêng lẻ. "
                + "Dữ liệu hiện tại của kỳ này có thể đã thay đổi và không thay thế bản chụp đã lưu.", true);
        txaLuuY.setForeground(ThemeFlatLaf.MAU_CHU_PHU);
        pnl.add(txaLuuY, BorderLayout.NORTH);
        JPanel pnlNut = new JPanel(new BorderLayout(12, 0));
        pnlNut.setOpaque(false);
        JButton btnHienTai = ThemeFlatLaf.taoNutPhu("Xem dữ liệu hiện tại của kỳ này");
        btnHienTai.setEnabled(xemDuLieuHienTai != null);
        btnHienTai.setToolTipText(xemDuLieuHienTai == null ? "Chưa cung cấp điều hướng dữ liệu hiện tại."
                : "Đóng bản chụp và mở số liệu hiện tại của cùng kỳ.");
        btnHienTai.addActionListener(e -> {
            btnHienTai.setEnabled(false);
            dispose();
            if (xemDuLieuHienTai != null) {
                xemDuLieuHienTai.run();
            }
        });
        JButton btnDong = ThemeFlatLaf.taoNutChinh("Đóng");
        btnDong.addActionListener(e -> dispose());
        pnlNut.add(btnHienTai, BorderLayout.WEST);
        pnlNut.add(btnDong, BorderLayout.EAST);
        pnl.add(pnlNut, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(btnDong);
        return pnl;
    }

    private static TheBoGocPanel taoThe() {
        TheBoGocPanel pnl = new TheBoGocPanel(new BorderLayout(0, 10), 10,
                ThemeFlatLaf.MAU_NEN_THE, ThemeFlatLaf.MAU_VIEN);
        pnl.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        return pnl;
    }

    private static JTextArea taoVanBan(String noiDung, boolean xuongDong) {
        JTextArea txa = new JTextArea(noiDung);
        txa.setEditable(false);
        txa.setLineWrap(xuongDong);
        txa.setWrapStyleWord(xuongDong);
        txa.setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        txa.setForeground(ThemeFlatLaf.MAU_CHU_CHINH);
        txa.setOpaque(false);
        txa.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        txa.setCaretPosition(0);
        ganEnterDong(txa);
        return txa;
    }

    /** Vùng văn bản/bảng chỉ đọc không được nuốt Enter của nút Đóng mặc định. */
    private static void ganEnterDong(JComponent thanhPhan) {
        thanhPhan.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "nhanNutDongMacDinh");
        thanhPhan.getActionMap().put("nhanNutDongMacDinh", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                JRootPane pnlGoc = SwingUtilities.getRootPane(thanhPhan);
                if (pnlGoc != null && pnlGoc.getDefaultButton() != null) {
                    pnlGoc.getDefaultButton().doClick();
                }
            }
        });
    }

    private static JScrollPane taoKhungCuon(JComponent noiDung) {
        JScrollPane scr = new JScrollPane(noiDung);
        scr.setBorder(BorderFactory.createEmptyBorder());
        scr.getViewport().setBackground(Color.WHITE);
        scr.getVerticalScrollBar().setUnitIncrement(16);
        scr.getHorizontalScrollBar().setUnitIncrement(16);
        return scr;
    }

    private static String hienThi(String noiDung) {
        return noiDung == null || noiDung.isBlank() ? "—" : noiDung;
    }

    /** Chỉ nhận đúng các mục của taoSnapshot V2; lỗi bất kỳ thì dùng nguyên văn. */
    private static Snapshot docSnapshot(String goc) {
        String noiDung = goc.replace("\r\n", "\n");
        String dau = ThongKeDoanhThuUtil.DAU_SNAPSHOT + DAU_TIEU_CHI;
        if (!noiDung.startsWith(dau)) {
            return null;
        }
        int ketLuan = noiDung.indexOf(DAU_KET_LUAN, dau.length());
        int bieuDo = noiDung.indexOf(DAU_BIEU_DO, dau.length());
        if (ketLuan < dau.length() || bieuDo <= ketLuan
                || noiDung.indexOf(DAU_KET_LUAN, ketLuan + 1) >= 0
                || noiDung.indexOf(DAU_BIEU_DO, bieuDo + 1) >= 0) {
            return null;
        }
        String tieuChi = noiDung.substring(dau.length(), ketLuan);
        String ketLuanLuu = noiDung.substring(ketLuan + DAU_KET_LUAN.length(), bieuDo);
        // V2 hiện tại sinh mỗi phần văn xuôi trên một dòng, không diễn giải nội dung.
        if (!laVanXuoiV2(tieuChi) || !laVanXuoiV2(ketLuanLuu)) {
            return null;
        }
        String bang = noiDung.substring(bieuDo + DAU_BIEU_DO.length());
        if (bang.endsWith("\n")) {
            bang = bang.substring(0, bang.length() - 1);
        }
        String[] cacDong = bang.split("\n", -1);
        boolean theoThang = cacDong[0].equals("THÁNG | DOANH THU");
        if ((!theoThang && !cacDong[0].equals("NGÀY | DOANH THU")) || cacDong.length < 2) {
            return null;
        }
        List<String[]> giaTri = new ArrayList<>();
        for (int i = 1; i < cacDong.length; i++) {
            String[] cot = cacDong[i].split(" \\| ", -1);
            if (cot.length != 2 || !laKyV2(cot[0], theoThang)
                    || !cot[1].matches("(?:0|[1-9][0-9]{0,2}(?:\\.[0-9]{3})*) đ")) {
                return null;
            }
            // Giữ chuỗi gốc cho bảng; biểu đồ chỉ đọc giá trị để dựng chiều cao, không cộng lại KPI.
            giaTri.add(cot);
        }
        return new Snapshot(tieuChi, ketLuanLuu, theoThang ? "THÁNG" : "NGÀY", List.copyOf(giaTri));
    }

    private static boolean laVanXuoiV2(String giaTri) {
        return !giaTri.isBlank() && !giaTri.contains("\n") && !giaTri.contains("\r");
    }

    private static boolean laKyV2(String giaTri, boolean theoThang) {
        if (!giaTri.matches(theoThang ? "[0-9]{2}/[0-9]{4}" : "[0-9]{2}/[0-9]{2}/[0-9]{4}")) {
            return false;
        }
        try {
            if (theoThang) {
                YearMonth.parse(giaTri, THANG);
            } else {
                LocalDate.parse(giaTri, NGAY);
            }
            return true;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }

    private void gioiHanTheoManHinh(Window cha) {
        GraphicsConfiguration cauHinh = cha == null ? getGraphicsConfiguration() : cha.getGraphicsConfiguration();
        Rectangle vung = new Rectangle(cauHinh.getBounds());
        Insets le = Toolkit.getDefaultToolkit().getScreenInsets(cauHinh);
        vung.x += le.left;
        vung.y += le.top;
        vung.width = Math.max(1, vung.width - le.left - le.right);
        vung.height = Math.max(1, vung.height - le.top - le.bottom);
        int rong = Math.min(900, vung.width);
        int cao = Math.min(720, vung.height);
        setMinimumSize(new Dimension(Math.min(640, rong), Math.min(500, cao)));
        setSize(rong, cao);
        setLocationRelativeTo(cha);
        setLocation(Math.max(vung.x, Math.min(getX(), vung.x + vung.width - rong)),
                Math.max(vung.y, Math.min(getY(), vung.y + vung.height - cao)));
    }

    private record Snapshot(String tieuChi, String ketLuan, String cotKy, List<String[]> cacDong) {
    }

    /** Chỉ chuyển chuỗi snapshot sang chiều cao cột, không tổng hợp hoặc truy vấn lại. */
    private static final class BieuDoBanLuuPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        private final Snapshot snapshot;
        private final List<Long> soTien = new ArrayList<>();
        private final long lonNhat;
        private int cotHover = -1;

        BieuDoBanLuuPanel(Snapshot snapshot) {
            this.snapshot = snapshot;
            long max = 0;
            for (String[] dong : snapshot.cacDong()) {
                long tien = DinhDangUtil.docTien(dong[1].substring(0, dong[1].length() - 2));
                soTien.add(tien);
                max = Math.max(max, tien);
            }
            lonNhat = max;
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(Math.max(620, soTien.size() * 60 + 180), 240));
            setToolTipText("");
            addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    int cot = layCot(e);
                    if (cot != cotHover) {
                        cotHover = cot;
                        repaint();
                    }
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) {
                    cotHover = -1;
                    repaint();
                }
            });
        }

        private int leTrai() {
            return Math.max(76, getFontMetrics(ThemeFlatLaf.FONT_CHU_NHO)
                    .stringWidth(DinhDangUtil.dinhDangTien(lonNhat)) + 18);
        }

        private Rectangle vungCot(int i) {
            int trai = leTrai();
            int caoVe = Math.max(1, getHeight() - 122);
            double khoang = Math.max(1, getWidth() - trai - 24) / (double) soTien.size();
            int rong = Math.max(1, Math.min(48, (int) (khoang * 0.65)));
            int x = trai + (int) Math.round((i + 0.5) * khoang - rong / 2.0);
            int cao = lonNhat == 0 ? 0 : (int) Math.round(soTien.get(i) / (double) lonNhat * caoVe);
            cao = soTien.get(i) > 0 ? Math.max(1, cao) : 3;
            return new Rectangle(x, 70 + caoVe - cao, rong, cao);
        }

        private int layCot(MouseEvent e) {
            for (int i = 0; i < soTien.size(); i++) {
                Rectangle vung = vungCot(i);
                vung.grow(4, 4);
                if (vung.contains(e.getPoint())) return i;
            }
            return -1;
        }

        @Override public String getToolTipText(MouseEvent e) {
            int i = layCot(e);
            if (i < 0) return null;
            String[] dong = snapshot.cacDong().get(i);
            return dong[0] + " · Doanh thu đã lưu: " + dong[1];
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
                g2.setColor(ThemeFlatLaf.MAU_CHU_CHINH);
                g2.drawString("Doanh thu đã lưu theo " + (snapshot.cotKy().equals("THÁNG") ? "tháng" : "ngày"), 16, 23);
                g2.setFont(ThemeFlatLaf.FONT_CHU_NHO);
                g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                g2.drawString("Số liệu tại thời điểm lập · Di chuột lên cột để xem giá trị", 16, 41);
                int trai = leTrai();
                int day = getHeight() - 52;
                g2.setColor(ThemeFlatLaf.MAU_VIEN);
                g2.drawLine(trai, 70, trai, day);
                g2.drawLine(trai, day, getWidth() - 24, day);
                g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                if (lonNhat > 0) g2.drawString(DinhDangUtil.dinhDangTien(lonNhat), 8, 79);
                g2.drawString("0 đ", trai - 30, day + 4);
                FontMetrics fm = g2.getFontMetrics();
                int buocNhan = snapshot.cotKy().equals("THÁNG") ? 1 : 2;
                for (int i = 0; i < soTien.size(); i++) {
                    Rectangle cot = vungCot(i);
                    g2.setColor(soTien.get(i) == 0 ? ThemeFlatLaf.MAU_VIEN
                            : i == cotHover ? ThemeFlatLaf.MAU_CHINH.brighter() : ThemeFlatLaf.MAU_CHINH);
                    g2.fillRoundRect(cot.x, cot.y, cot.width, cot.height, 5, 5);
                    if (i % buocNhan == 0 || i == soTien.size() - 1) {
                        String ky = snapshot.cacDong().get(i)[0];
                        g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
                        g2.drawString(ky, cot.x + (cot.width - fm.stringWidth(ky)) / 2, day + 20);
                    }
                    if (soTien.size() == 1) {
                        String tien = snapshot.cacDong().get(i)[1];
                        g2.setColor(ThemeFlatLaf.MAU_CHINH);
                        g2.drawString(tien, cot.x + (cot.width - fm.stringWidth(tien)) / 2,
                                Math.max(63, cot.y - 7));
                    }
                }
            } finally {
                g2.dispose();
            }
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(620, 240); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return Math.max(16, (o == SwingConstants.HORIZONTAL ? r.width : r.height) - 16);
        }
        @Override public boolean getScrollableTracksViewportWidth() {
            return getParent() != null && getParent().getWidth() >= getPreferredSize().width;
        }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() >= getPreferredSize().height;
        }
    }

    /** Cuộn toàn bộ nội dung trên màn hình nhỏ, giữ nút đóng luôn ở chân dialog. */
    private static class NoiDungCuonPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        NoiDungCuonPanel() {
            super(new BorderLayout(0, 14));
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(16, (orientation == SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width) - 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() >= getPreferredSize().height;
        }
    }
}