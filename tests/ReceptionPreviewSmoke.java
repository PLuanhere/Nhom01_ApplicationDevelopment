import entity.HoSoLeTan;
import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.ThongTinGarage;
import entity.Xe;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import utils.MauPhieuTiepNhan;
import utils.BanInPhieuTiepNhan;

/** Preview từng trang phải trùng Printable gốc, không dùng ảnh để in thật. */
public final class ReceptionPreviewSmoke {
    private static int soKiemTra;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        AtomicReference<Throwable> loiNen = new AtomicReference<>();
        Thread.setDefaultUncaughtExceptionHandler((thread, ex) -> { ex.printStackTrace(); loiNen.set(ex); });
        AtomicReference<String> html = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                ThemeFlatLaf.caiDat();
                KhachHang khach = new KhachHang("KH1", "Nguyễn <An> & Bình", "0900123456");
                Xe xe = new Xe("XE1", khach, "51A-12345", "Toyota", "Vios");
                PhieuTiepNhan phieu = new PhieuTiepNhan("PTN-PREVIEW", xe, 17200,
                        "Trầy cửa trái\nKính nguyên vẹn", "1 chìa khóa & túi <đồ>",
                        "Kiểm tra phanh\n" + "Mô tả yêu cầu dài để kiểm tra phân trang. ".repeat(400),
                        LocalDateTime.of(2026, 12, 7, 10, 0), null, "", null);
                html.set(MauPhieuTiepNhan.taoNoiDung(
                        new HoSoLeTan(phieu, "CHO_KIEM_TRA", null, 0, 0, false),
                        new ThongTinGarage(1, "Garage kiểm thử", "Địa chỉ kiểm thử", "0281234567")));
            } catch (Exception ex) { throw new AssertionError(ex); }
        });
        BanInPhieuTiepNhan ban = new BanInPhieuTiepNhan(html.get());
        for (boolean ngang : new boolean[] {false, true}) {
            for (int le : new int[] {5, 10, 30}) {
                PageFormat giay = a4(le, ngang);
                int soTrang = ban.demSoTrang(giay);
                check(soTrang > 1, "phiếu dài phân trang");
                Printable preview = ban.layBanXemTruoc(giay);
                SwingUtilities.invokeAndWait(() -> {
                    check(ban.demSoTrang(giay) == soTrang, "EDT đọc cache không dựng lại nội dung");
                });
                for (int trang = 0; trang < soTrang; trang++) {
                    BufferedImage inGoc = new BufferedImage((int) Math.ceil(giay.getWidth() * 1.5),
                            (int) Math.ceil(giay.getHeight() * 1.5),
                            BufferedImage.TYPE_INT_RGB);
                    Graphics2D g = inGoc.createGraphics();
                    try {
                        g.setColor(Color.WHITE);
                        g.fillRect(0, 0, inGoc.getWidth(), inGoc.getHeight());
                        g.scale(1.5, 1.5);
                        check(ban.print(g, giay, trang) == Printable.PAGE_EXISTS, "in lại trang gốc");
                    } finally { g.dispose(); }
                    BufferedImage anh = vePreview(preview, giay, trang, 1.5);
                    int[] xem = anh.getRGB(0, 0, inGoc.getWidth(), inGoc.getHeight(), null, 0, inGoc.getWidth());
                    int[] in = inGoc.getRGB(0, 0, inGoc.getWidth(), inGoc.getHeight(), null, 0, inGoc.getWidth());
                    check(java.util.Arrays.equals(xem, in), "preview trùng từng pixel với bản in gốc, trang " + trang);
                    boolean coChu = false;
                    for (int pixel : in) if (pixel != Color.WHITE.getRGB()) { coChu = true; break; }
                    check(coChu, "không có trang trắng thừa");
                }
                Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
                try {
                    check(ban.print(g, giay, -1) == Printable.NO_SUCH_PAGE, "từ chối trang âm");
                    check(ban.print(g, giay, soTrang) == Printable.NO_SUCH_PAGE, "kết thúc tài liệu đúng số trang");
                } finally { g.dispose(); }
                check(ban.demSoTrang(giay) == soTrang, "render lại giữ số trang");
                System.out.println("PASS A4 " + (ngang ? "ngang" : "dọc") + ", lề " + le + " mm: " + soTrang + " trang khớp bản in");
            }
        }
        PageFormat giay = a4(10, false);
        ban.demSoTrang(giay);
        Printable preview = ban.layBanXemTruoc(giay);
        for (double tyLe : new double[] {0.625, 1.25, 2.5, 5, 7.5}) {
            BufferedImage anh = vePreview(preview, giay, 0, tyLe);
            BufferedImage goc = new BufferedImage(anh.getWidth(), anh.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = goc.createGraphics();
            try {
                g.setColor(Color.WHITE); g.fillRect(0, 0, goc.getWidth(), goc.getHeight());
                g.scale(tyLe, tyLe);
                ban.print(g, giay, 0);
            } finally { g.dispose(); }
            for (int y = 0; y < anh.getHeight(); y++) {
                int[] a = anh.getRGB(0, y, anh.getWidth(), 1, null, 0, anh.getWidth());
                int[] b = goc.getRGB(0, y, goc.getWidth(), 1, null, 0, goc.getWidth());
                if (!java.util.Arrays.equals(a, b)) throw new AssertionError("Preview khác vector gốc ở tỷ lệ " + tyLe);
            }
            check(true, "preview vẽ chữ gốc theo DPI/zoom " + tyLe);
            System.out.println("PASS preview vector " + tyLe + "x: trùng bản vẽ gốc, không phóng ảnh 1.5x");
        }
        for (PageFormat giayLoi : new PageFormat[] {null, new PageFormat() {{
            Paper p = new Paper(); p.setSize(200, 400); p.setImageableArea(0, 0, 200, 400); setPaper(p);
        }}, new PageFormat() {{
            Paper p = new Paper(); p.setSize(595, 842); p.setImageableArea(100, 100, 600, 800); setPaper(p);
        }}}) {
            boolean loi = false;
            try { ban.demSoTrang(giayLoi); } catch (IllegalArgumentException ex) { loi = true; }
            check(loi, "chặn định dạng giấy không hợp lệ");
        }
        SwingUtilities.invokeAndWait(() -> {
            boolean loi = false;
            try { new BanInPhieuTiepNhan(html.get()).demSoTrang(a4(10, false)); }
            catch (IllegalStateException ex) { loi = true; }
            check(loi, "ngăn dựng Swing Printable trên EDT");
        });
        SwingUtilities.invokeAndWait(() -> { });
        check(loiNen.get() == null, "không có lỗi caret/Document hoặc exception nền");
        System.out.println("PASS ReceptionPreviewSmoke: " + soKiemTra + " assertions");
    }

    private static BufferedImage vePreview(Printable preview, PageFormat giay, int trang, double tyLe) throws Exception {
        // Clip một phần ở zoom lớn để test Retina 300% mà không cấp phát nguyên trang khổng lồ.
        BufferedImage anh = new BufferedImage(Math.min(4600, (int) Math.ceil(giay.getWidth() * tyLe)),
                Math.min(2300, (int) Math.ceil(giay.getHeight() * tyLe)), BufferedImage.TYPE_INT_RGB);
        long batDau = System.nanoTime();
        SwingUtilities.invokeAndWait(() -> {
            Graphics2D g = anh.createGraphics();
            try {
                g.setColor(Color.WHITE); g.fillRect(0, 0, anh.getWidth(), anh.getHeight());
                g.scale(tyLe, tyLe);
                check(preview.print(g, giay, trang) == Printable.PAGE_EXISTS, "EDT vẽ snapshot dàn sẵn");
            } catch (Exception ex) { throw new AssertionError(ex); }
            finally { g.dispose(); }
        });
        check(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - batDau) < 3000, "preview không deadlock EDT");
        return anh;
    }

    private static PageFormat a4(int leMm, boolean ngang) {
        double pt = 72.0 / 25.4, le = leMm * pt;
        Paper paper = new Paper();
        paper.setSize(210 * pt, 297 * pt);
        paper.setImageableArea(le, le, paper.getWidth() - 2 * le, paper.getHeight() - 2 * le);
        PageFormat giay = new PageFormat();
        giay.setPaper(paper);
        giay.setOrientation(ngang ? PageFormat.LANDSCAPE : PageFormat.PORTRAIT);
        return giay;
    }

    private static void check(boolean dieuKien, String ten) {
        if (!dieuKien) throw new AssertionError(ten);
        soKiemTra++;
    }
}