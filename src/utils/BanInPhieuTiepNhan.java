package utils;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.lang.reflect.InvocationTargetException;
import java.text.MessageFormat;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JEditorPane;
import javax.swing.SwingUtilities;

/** Giữ mẫu HTML và phân trang Swing; preview vẽ chữ gốc thay vì phóng ảnh raster. */
public final class BanInPhieuTiepNhan implements BanInChungTu {
    // Giữ cùng FontRenderContext khi dàn trang như mẫu cũ, không phụ thuộc zoom/DPI màn hình.
    private static final double TY_LE_BO_CUC = 1.5;
    private static final int GIOI_HAN_SO_TRANG = 100;
    private final String html;
    private volatile BoCuc boCuc;

    public BanInPhieuTiepNhan(String html) {
        this.html = Objects.requireNonNull(html);
    }

    /** Không giữ khóa trong lúc Swing Printable chuyển việc sang EDT. */
    public int demSoTrang(PageFormat dinhDang) {
        BoCuc cu = boCuc;
        if (cu != null && cungGiay(cu.giay, dinhDang)) return cu.soTrang;
        if (SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Cần chuẩn bị preview phiếu tiếp nhận ở luồng nền.");
        }
        kiemTraGiay(dinhDang);
        Printable banIn = taoPrintable(html);
        // Chỉ cần Graphics để dàn trang và đếm trang; không cấp phát ảnh A4 cho từng trang.
        BufferedImage mauDo = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = mauDo.createGraphics();
        int soTrang = 0;
        try {
            g.scale(TY_LE_BO_CUC, TY_LE_BO_CUC);
            for (int trang = 0; ; trang++) {
                if (Thread.currentThread().isInterrupted()) throw new CancellationException("Đã đổi cấu hình in.");
                if (banIn.print(g, dinhDang, trang) == NO_SUCH_PAGE) break;
                if (trang >= GIOI_HAN_SO_TRANG) {
                    throw new IllegalArgumentException("Phiếu quá dài để xem trước an toàn; hãy rút gọn nội dung tiếp nhận.");
                }
                soTrang++;
            }
        } catch (PrinterException ex) {
            throw new IllegalArgumentException("Không thể dựng bản xem trước: " + ex.getMessage(), ex);
        } finally { g.dispose(); }
        if (soTrang == 0) throw new IllegalArgumentException("Phiếu không có trang để in.");
        if (Thread.currentThread().isInterrupted()) throw new CancellationException("Đã đổi cấu hình in.");
        boCuc = new BoCuc((PageFormat) dinhDang.clone(), soTrang, banIn);
        return soTrang;
    }

    @Override public boolean canChuanBiNen() { return true; }

    @Override public Printable layBanXemTruoc(PageFormat giay) {
        BoCuc daChuanBi = boCuc;
        if (daChuanBi == null || !cungGiay(daChuanBi.giay, giay)) {
            throw new IllegalStateException("Cần dàn trang phiếu ở luồng nền trước khi xem.");
        }
        return (graphics, dinhDang, trang) -> {
            if (trang < 0 || trang >= daChuanBi.soTrang) return NO_SUCH_PAGE;
            // Snapshot đã dàn hết trang ở nền: trên EDT chỉ vẽ, không layout/wait/giữ khóa.
            // Giữ nguyên transform của Graphics để chữ được vẽ theo Retina và zoom thực tế.
            return daChuanBi.banIn.print(graphics, daChuanBi.giay, trang);
        };
    }

    @Override public int print(Graphics graphics, PageFormat dinhDang, int trang) throws PrinterException {
        if (trang < 0) return NO_SUCH_PAGE;
        if (SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Không gọi bộ in văn bản Swing trên EDT.");
        }
        demSoTrang(dinhDang);
        BoCuc hienTai = boCuc;
        if (trang >= hienTai.soTrang) return NO_SUCH_PAGE;
        // Cùng lệnh vẽ văn bản gốc với preview, không qua ảnh trung gian.
        return hienTai.banIn.print(graphics, dinhDang, trang);
    }

    /** Snapshot HTML riêng, không chia sẻ Document/layout với màn hình đang xem. */
    public static Printable taoPrintable(String html) {
        AtomicReference<Printable> ketQua = new AtomicReference<>();
        Runnable tao = () -> {
            JEditorPane txt = new JEditorPane("text/html", html);
            txt.setEditable(false);
            txt.setBackground(Color.WHITE);
            ketQua.set(txt.getPrintable(null, new MessageFormat("Trang {0}")));
        };
        if (SwingUtilities.isEventDispatchThread()) tao.run();
        else {
            try { SwingUtilities.invokeAndWait(tao); }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new CancellationException("Đã hủy dựng phiếu tiếp nhận.");
            } catch (InvocationTargetException ex) {
                throw new IllegalArgumentException("Không tạo được bản in phiếu tiếp nhận.", ex.getCause());
            }
        }
        Printable noiDung = ketQua.get();
        Printable veVanBan = (graphics, pageFormat, pageIndex) -> {
            double rongGiay = pageFormat.getImageableWidth();
            double caoGiay = pageFormat.getImageableHeight();
            if (rongGiay <= 0 || caoGiay <= 0 || pageIndex < 0) return NO_SUCH_PAGE;
            double tiLe = Math.min(1, rongGiay / 840);
            Paper giayBoCuc = new Paper();
            giayBoCuc.setSize(rongGiay / tiLe, caoGiay / tiLe);
            giayBoCuc.setImageableArea(0, 0, rongGiay / tiLe, caoGiay / tiLe);
            PageFormat boCuc = new PageFormat();
            boCuc.setPaper(giayBoCuc);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
                g.clip(new Rectangle2D.Double(0, 0, rongGiay, caoGiay));
                g.scale(tiLe, tiLe);
                return noiDung.print(g, boCuc, pageIndex);
            } finally { g.dispose(); }
        };
        return (graphics, pageFormat, pageIndex) -> {
            if (SwingUtilities.isEventDispatchThread()) return veVanBan.print(graphics, pageFormat, pageIndex);
            // Chuyển toàn bộ thao tác với Document sang EDT, kể cả lần dàn trang đầu.
            // Tránh TextComponentPrintable tự readUnlock Document từ luồng nền trong khi caret đang dùng nó.
            FutureTask<Integer> ve = new FutureTask<>(() -> veVanBan.print(graphics, pageFormat, pageIndex));
            SwingUtilities.invokeLater(ve);
            boolean biNgat = false;
            try {
                while (true) {
                    try { return ve.get(); }
                    // Chờ vẽ xong trước khi bên gọi dispose Graphics, rồi khôi phục cờ hủy.
                    catch (InterruptedException ex) { biNgat = true; }
                    catch (ExecutionException ex) { throw loiIn(ex.getCause()); }
                }
            } finally { if (biNgat) Thread.currentThread().interrupt(); }
        };
    }

    private static PrinterException loiIn(Throwable loi) {
        if (loi instanceof RuntimeException runtime) throw runtime;
        if (loi instanceof Error error) throw error;
        if (loi instanceof PrinterException printer) return printer;
        PrinterException ketQua = new PrinterException("Không vẽ được phiếu: " + loi.getMessage());
        ketQua.initCause(loi);
        return ketQua;
    }

    private static void kiemTraGiay(PageFormat giay) {
        if (giay == null || !Double.isFinite(giay.getWidth() + giay.getHeight() + giay.getImageableX()
                + giay.getImageableY() + giay.getImageableWidth() + giay.getImageableHeight())
                || giay.getImageableX() < 0 || giay.getImageableY() < 0
                || giay.getImageableWidth() < 300 || giay.getImageableHeight() < 100
                || giay.getImageableX() + giay.getImageableWidth() > giay.getWidth() + 0.01
                || giay.getImageableY() + giay.getImageableHeight() > giay.getHeight() + 0.01
                || giay.getWidth() > 2000 || giay.getHeight() > 2000) {
            throw new IllegalArgumentException("Vùng in phiếu tiếp nhận không hợp lệ hoặc quá hẹp.");
        }
    }

    private static boolean cungGiay(PageFormat a, PageFormat b) {
        return b != null && a.getWidth() == b.getWidth() && a.getHeight() == b.getHeight()
                && a.getImageableX() == b.getImageableX() && a.getImageableY() == b.getImageableY()
                && a.getImageableWidth() == b.getImageableWidth() && a.getImageableHeight() == b.getImageableHeight();
    }

    private record BoCuc(PageFormat giay, int soTrang, Printable banIn) { }
}