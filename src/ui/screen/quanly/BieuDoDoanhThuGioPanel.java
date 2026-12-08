package ui.screen.quanly;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import ui.component.ThemeFlatLaf;
import utils.DinhDangUtil;

/**
 * Biểu đồ 24 giờ, đặt trong JScrollPane bên ngoài để cuộn ngang.
 * Các hàm cập nhật được gọi trên EDT như các component Swing khác.
 */
class BieuDoDoanhThuGioPanel extends JPanel implements Scrollable {
    private static final long serialVersionUID = 1L;
    private static final int SO_GIO = 24;
    private static final int LE_TRAI = 64, LE_PHAI = 24, LE_TREN = 76, LE_DUOI = 40;
    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String THONG_BAO_MAC_DINH = "Chưa có dữ liệu doanh thu theo giờ.";

    private LocalDate ngay;
    private LocalDateTime thoiDiemCapNhat;
    private long[] doanhThuTheoGio;
    private String thongBao = THONG_BAO_MAC_DINH;
    private Point viTriChuot;

    BieuDoDoanhThuGioPanel() {
        setOpaque(false);
        setFont(ThemeFlatLaf.FONT_CHU_THUONG);
        setCursor(Cursor.getDefaultCursor());
        setPreferredSize(new Dimension(960, 320));
        setMinimumSize(new Dimension(960, 180));
        MouseAdapter suKienChuot = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { capNhatHover(e); }
            @Override public void mouseMoved(MouseEvent e) { capNhatHover(e); }
            @Override public void mouseDragged(MouseEvent e) { capNhatHover(e); }
            @Override public void mouseExited(MouseEvent e) { xoaHover(); }
        };
        addMouseListener(suKienChuot);
        addMouseMotionListener(suKienChuot);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { xoaHover(); }
            @Override public void componentMoved(ComponentEvent e) { xoaHover(); }
        });
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) xoaHover();
        });
    }

    /**
     * Nhận bản sao đủ 24 giá trị không âm (chỉ số 0..23).
     * Dữ liệu thiếu/không hợp lệ chuyển sang thông báo, không tự bù số 0.
     * Giữ mốc thời gian nhận dữ liệu để giờ tương lai không tự trở thành
     * giờ doanh thu 0 khi đồng hồ bước sang giờ mới mà chưa tải lại.
     */
    void datDuLieu(LocalDate ngay, long[] doanhThuTheoGio) {
        datDuLieu(ngay, doanhThuTheoGio, LocalDateTime.now());
    }

    void datDuLieu(LocalDate ngay, long[] doanhThuTheoGio, LocalDateTime batDauDoc) {
        if (ngay == null || doanhThuTheoGio == null || doanhThuTheoGio.length != SO_GIO) {
            datThongBao("Chưa có dữ liệu hợp lệ cho đủ 24 giờ.");
            return;
        }
        long[] banSao = doanhThuTheoGio.clone();
        for (long doanhThu : banSao) {
            if (doanhThu < 0) {
                datThongBao("Dữ liệu doanh thu theo giờ không hợp lệ.");
                return;
            }
        }
        this.ngay = ngay;
        this.doanhThuTheoGio = banSao;
        thoiDiemCapNhat = java.util.Objects.requireNonNull(batDauDoc);
        thongBao = null;
        xoaHover();
    }

    /** Xóa dữ liệu/hover để hiển thị trạng thái chờ, đang tải hoặc lỗi. */
    void datThongBao(String thongBao) {
        this.thongBao = thongBao == null || thongBao.isBlank()
                ? THONG_BAO_MAC_DINH : thongBao.trim();
        ngay = null;
        thoiDiemCapNhat = null;
        doanhThuTheoGio = null;
        xoaHover();
    }

    private void capNhatHover(MouseEvent e) {
        viTriChuot = doanhThuTheoGio == null ? null : e.getPoint();
        repaint();
    }

    private void xoaHover() {
        viTriChuot = null;
        repaint();
    }

    private boolean laNgayHienTaiKhiCapNhat() {
        return ngay.equals(thoiDiemCapNhat.toLocalDate());
    }

    private boolean laGioTuongLai(int gio) {
        return laGioChuaToi(gio) && doanhThuTheoGio[gio] == 0;
    }

    private boolean laGioChuaToi(int gio) {
        return ngay.isAfter(thoiDiemCapNhat.toLocalDate())
                || (laNgayHienTaiKhiCapNhat() && gio > thoiDiemCapNhat.getHour());
    }

    private long layDoanhThuLonNhat() {
        long lonNhat = 0;
        for (int gio = 0; gio < SO_GIO; gio++) {
            if (!laGioTuongLai(gio)) lonNhat = Math.max(lonNhat, doanhThuTheoGio[gio]);
        }
        return lonNhat;
    }

    /** Chung hình học cho vẽ và hit region, không nhân hai số long. */
    private Rectangle taoVungCot(int gio, long lonNhat) {
        int rongVe = Math.max(0, getWidth() - LE_TRAI - LE_PHAI);
        int caoVe = Math.max(0, getHeight() - LE_TREN - LE_DUOI);
        double khoang = rongVe / (double) SO_GIO;
        int rongCot = Math.max(0, Math.min(42, (int) (khoang * 0.7)));
        int x = LE_TRAI + (int) Math.round(gio * khoang + (khoang - rongCot) / 2);
        int caoCot = 0;
        if (!laGioTuongLai(gio) && doanhThuTheoGio[gio] > 0 && lonNhat > 0 && caoVe > 0) {
            double tiLe = (double) doanhThuTheoGio[gio] / (double) lonNhat;
            caoCot = Math.min(caoVe, Math.max(1, (int) Math.round(tiLe * caoVe)));
        }
        return new Rectangle(x, LE_TREN + caoVe - caoCot, rongCot, caoCot);
    }

    private int layGioDangHover(long lonNhat) {
        if (viTriChuot == null || doanhThuTheoGio == null
                || getWidth() <= LE_TRAI + LE_PHAI || getHeight() <= LE_TREN + LE_DUOI) return -1;
        double khoang = (getWidth() - LE_TRAI - LE_PHAI) / (double) SO_GIO;
        for (int gio = 0; gio < SO_GIO; gio++) {
            Rectangle cot = taoVungCot(gio, lonNhat);
            double trai = Math.max(LE_TRAI + gio * khoang, cot.x - 4);
            double phai = Math.min(LE_TRAI + (gio + 1) * khoang, cot.x + cot.width + 4);
            int day = cot.y + cot.height;
            // Vạch số 0 và vạch giờ chưa có dữ liệu vẫn có vùng hover cao ít nhất 8px.
            if (viTriChuot.x >= trai && viTriChuot.x < phai
                    && viTriChuot.y >= Math.max(LE_TREN, Math.min(cot.y, day - 8))
                    && viTriChuot.y <= day + 3) return gio;
        }
        return -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(ThemeFlatLaf.FONT_TIEU_DE_VUA);
            g2.setColor(ThemeFlatLaf.MAU_CHU_CHINH);
            g2.drawString("Doanh thu theo giờ" + (ngay == null ? "" : " · " + DinhDangUtil.dinhDangNgay(ngay)), 8, 18);
            g2.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
            if (doanhThuTheoGio == null) {
                g2.drawString(thongBao, 20, 82);
                return;
            }
            String ghiChu = "Di chuột để xem doanh thu · Vạch mờ: giờ chưa có dữ liệu";
            if (laNgayHienTaiKhiCapNhat()) {
                ghiChu += " · Bắt đầu tải lúc " + thoiDiemCapNhat.format(DINH_DANG_GIO)
                        + " (giờ hiện tại chưa chốt)";
            }
            g2.drawString(ghiChu, 8, 36);
            int rongVe = Math.max(0, getWidth() - LE_TRAI - LE_PHAI);
            int caoVe = Math.max(0, getHeight() - LE_TREN - LE_DUOI);
            if (rongVe == 0 || caoVe == 0) return;
            int day = LE_TREN + caoVe;
            long lonNhat = layDoanhThuLonNhat();
            if (lonNhat == 0 && !ngay.isAfter(thoiDiemCapNhat.toLocalDate())) {
                g2.drawString("Không phát sinh doanh thu" + (laNgayHienTaiKhiCapNhat()
                        ? " đến thời điểm cập nhật." : " trong ngày."), 8, 53);
            }
            int gioHover = layGioDangHover(lonNhat);
            g2.setColor(ThemeFlatLaf.MAU_VIEN);
            g2.drawLine(LE_TRAI, LE_TREN, LE_TRAI, day);
            g2.drawLine(LE_TRAI, day, LE_TRAI + rongVe, day);
            for (int gio = 0; gio < SO_GIO; gio++) {
                Rectangle cot = taoVungCot(gio, lonNhat);
                boolean tuongLai = laGioTuongLai(gio);
                if (tuongLai) {
                    g2.setColor(gio == gioHover ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_VIEN_DAM);
                    g2.drawRoundRect(cot.x, day - 3, cot.width, 3, 3, 3);
                } else if (doanhThuTheoGio[gio] == 0) {
                    g2.setColor(gio == gioHover ? ThemeFlatLaf.MAU_CHINH : ThemeFlatLaf.MAU_VIEN);
                    g2.fillRoundRect(cot.x, day - 3, cot.width, 3, 3, 3);
                } else {
                    g2.setColor(gio == gioHover ? ThemeFlatLaf.MAU_CHINH.brighter() : ThemeFlatLaf.MAU_CHINH);
                    g2.fillRoundRect(cot.x, cot.y, cot.width, cot.height, 5, 5);
                }
                String nhan = dinhDangGio(gio);
                g2.setColor(tuongLai ? ThemeFlatLaf.MAU_PLACEHOLDER : ThemeFlatLaf.MAU_CHU_PHU);
                int tamX = cot.x + cot.width / 2;
                g2.drawString(nhan, tamX - g2.getFontMetrics().stringWidth(nhan) / 2, day + 18);
            }
            g2.setColor(ThemeFlatLaf.MAU_CHU_PHU);
            // Nhãn trên cùng không chèn vào cột, kể cả giá trị Long.MAX_VALUE.
            if (lonNhat > 0) g2.drawString("Cao nhất: " + DinhDangUtil.dinhDangTien(lonNhat), LE_TRAI, LE_TREN - 10);
            g2.drawString(DinhDangUtil.dinhDangTien(0), 28, day + 4);
            if (gioHover >= 0) veBoxHover(g2, gioHover);
        } finally {
            g2.dispose();
        }
    }

    private static String dinhDangGio(int gio) {
        return gio < 10 ? "0" + gio : Integer.toString(gio);
    }

    /** Box trực tiếp giống biểu đồ tổng hợp, giới hạn trong viewport khi cuộn ngang. */
    private void veBoxHover(Graphics2D g2, int gio) {
        boolean tuongLai = laGioTuongLai(gio);
        String ky = dinhDangGio(gio) + ":00–" + dinhDangGio(gio) + ":59 · " + DinhDangUtil.dinhDangNgay(ngay);
        String doanhThu = tuongLai ? "Doanh thu: Chưa có dữ liệu (giờ tương lai)"
                : "Doanh thu: " + DinhDangUtil.dinhDangTien(doanhThuTheoGio[gio]);
        String trangThai = tuongLai ? "Chưa chốt / chưa khả dụng; không phải doanh thu 0."
                : laGioChuaToi(gio) ? "Giờ sau mốc bắt đầu tải; đối chiếu ở tab Giao dịch."
                : laNgayHienTaiKhiCapNhat() && gio == thoiDiemCapNhat.getHour()
                        ? "Giờ đang diễn ra, doanh thu tạm tính / chưa chốt."
                        : doanhThuTheoGio[gio] == 0 ? "Không phát sinh doanh thu trong giờ này."
                        : "Doanh thu thu tiền thành công trong giờ này.";
        String mocThoiGian = "Bắt đầu đọc lúc " + thoiDiemCapNhat.format(DINH_DANG_GIO)
                + " ngày " + DinhDangUtil.dinhDangNgay(thoiDiemCapNhat.toLocalDate());
        g2.setFont(ThemeFlatLaf.FONT_CHU_DAM);
        FontMetrics chuDam = g2.getFontMetrics();
        g2.setFont(ThemeFlatLaf.FONT_CHU_NHO);
        FontMetrics chuNho = g2.getFontMetrics();
        int rongBox = Math.max(Math.max(chuDam.stringWidth(ky), chuDam.stringWidth(doanhThu)),
                Math.max(chuNho.stringWidth(trangThai), chuNho.stringWidth(mocThoiGian))) + 24;
        int caoBox = chuDam.getHeight() * 2 + chuNho.getHeight() * 2 + 32;
        Rectangle vungNhin = getVisibleRect().intersection(new Rectangle(0, 0, getWidth(), getHeight()));
        if (vungNhin.width <= 12 || vungNhin.height <= 12) return;
        rongBox = Math.min(rongBox, vungNhin.width - 12);
        caoBox = Math.min(caoBox, vungNhin.height - 12);
        int trai = vungNhin.x + 6, tren = vungNhin.y + 6;
        int phai = vungNhin.x + vungNhin.width - rongBox - 6;
        int duoi = vungNhin.y + vungNhin.height - caoBox - 6;
        int x = viTriChuot.x + 14;
        int y = viTriChuot.y - caoBox - 12;
        if (x > phai) x = viTriChuot.x - rongBox - 14;
        if (y < tren) y = viTriChuot.y + 16;
        x = Math.max(trai, Math.min(x, phai));
        y = Math.max(tren, Math.min(y, duoi));
        g2.setColor(new Color(0, 0, 0, 28));
        g2.fillRoundRect(x + 2, y + 3, rongBox, caoBox, 10, 10);
        g2.setColor(ThemeFlatLaf.MAU_NEN_THE);
        g2.fillRoundRect(x, y, rongBox, caoBox, 10, 10);
        g2.setColor(ThemeFlatLaf.MAU_CHINH_VIEN);
        g2.drawRoundRect(x, y, rongBox, caoBox, 10, 10);
        Graphics2D chu = (Graphics2D) g2.create();
        try {
            chu.clipRect(x + 8, y + 4, Math.max(0, rongBox - 16), Math.max(0, caoBox - 8));
            int dongY = y + 10 + chuDam.getAscent();
            chu.setFont(ThemeFlatLaf.FONT_CHU_DAM);
            chu.setColor(ThemeFlatLaf.MAU_CHU_CHINH);
            chu.drawString(ky, x + 12, dongY);
            dongY += chuDam.getHeight() + 4;
            chu.setColor(tuongLai ? ThemeFlatLaf.MAU_CHU_PHU : ThemeFlatLaf.MAU_CHINH);
            chu.drawString(doanhThu, x + 12, dongY);
            dongY += chuDam.getDescent() + 4 + chuNho.getAscent();
            chu.setFont(ThemeFlatLaf.FONT_CHU_NHO);
            chu.setColor(ThemeFlatLaf.MAU_CHU_PHU);
            chu.drawString(trangThai, x + 12, dongY);
            chu.drawString(mocThoiGian, x + 12, dongY + chuNho.getHeight() + 4);
        } finally {
            chu.dispose();
        }
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(960, 320); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int huong, int chieu) { return 48; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int huong, int chieu) {
        return Math.max(48, huong == SwingConstants.HORIZONTAL ? r.width - 48 : r.height - 48);
    }
    @Override public boolean getScrollableTracksViewportWidth() {
        return getParent() != null && getParent().getWidth() >= getPreferredSize().width;
    }
    @Override public boolean getScrollableTracksViewportHeight() { return true; }
}