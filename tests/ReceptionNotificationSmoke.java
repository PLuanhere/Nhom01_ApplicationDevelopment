import dao.HoSoLeTanDAO;
import dao.ThongBaoDAO;
import dao.TrangChuLeTanDAO;
import entity.HoSoLeTan;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuTiepNhan;
import entity.TaiKhoan;
import entity.ThongBao;
import entity.Xe;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.io.File;
import java.lang.reflect.Field;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.RepaintManager;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.TrangChuLeTanPanel;

/** Fake DAO/DTO only, no SQL or production Session changes. --desktop captures real windows. */
public final class ReceptionNotificationSmoke {
    private static final AtomicReference<Throwable> loiNen = new AtomicReference<>();
    private static final AtomicInteger soKiemTra = new AtomicInteger();
    private static final AtomicInteger moThongBao = new AtomicInteger();
    private static final AtomicInteger chamDo = new AtomicInteger();
    private static final AtomicInteger moHoSo = new AtomicInteger();

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length > 0 && "--desktop".equals(args[0]);
        System.setProperty("java.awt.headless", String.valueOf(!desktop));
        Thread.setDefaultUncaughtExceptionHandler((t, ex) -> { ex.printStackTrace(); loiNen.compareAndSet(null, ex); });
        edt(() -> {
            ThemeFlatLaf.caiDat();
            RepaintManager.setCurrentManager(new RepaintManager() {
                @Override public void addInvalidComponent(JComponent c) {
                    if (c.isShowing() && !SwingUtilities.isEventDispatchThread()) {
                        loiNen.compareAndSet(null, new AssertionError("UI invalidated off EDT: " + c));
                    }
                    super.addInvalidComponent(c);
                }
                @Override public void addDirtyRegion(JComponent c, int x, int y, int w, int h) {
                    if (c.isShowing() && !SwingUtilities.isEventDispatchThread()) {
                        loiNen.compareAndSet(null, new AssertionError("UI repaint off EDT: " + c));
                    }
                    super.addDirtyRegion(c, x, y, w, h);
                }
            });
        });
        FakeTongQuan so = new FakeTongQuan();
        FakeHoSo hoSo = new FakeHoSo();
        FakeThongBao tb = new FakeThongBao();
        TaiKhoan tk = taiKhoan("LE_TAN", "LT01");
        TrangChuLeTanPanel p = taoPanel(tk, so, hoSo, tb);
        edt(() -> {
            nhan(p, "lblChuaDoc").addPropertyChangeListener("text", e -> kiemTraEdt());
            for (JLabel lbl : (JLabel[]) lay(p, "lblKpi")) {
                lbl.addPropertyChangeListener("text", e -> kiemTraEdt());
            }
            nhan(p, "lblTrangThaiThongBao").addPropertyChangeListener("text", e -> kiemTraEdt());
            bang(p).getModel().addTableModelListener(e -> kiemTraEdt());
        });

        // Slow/failing statistics must not delay notifications or block the EDT.
        so.loi = true;
        so.chan = new CountDownLatch(1);
        p.lamMoi(); // Deliberately called off EDT: public API must marshal itself.
        doi(() -> nhan(p, "lblChuaDoc").getText().equals("5 chưa đọc"), "notifications independent of blocked stats");
        check(so.chan.getCount() == 1, "stats still blocked while notifications visible");
        edt(() -> {
            check(the(p) == 3, "preview exactly three, header counts all five");
            check(timNut(p, "Mở hồ sơ") != null, "green notification action exists");
            timNut(p, "Mở hồ sơ").doClick(0);
            check(moThongBao.get() == 1 && tb.ghi.get() == 0 && tb.docDon.get() == 0,
                    "card callback only: does not mark before Main successful open");
        });
        so.chan.countDown();
        doi(() -> !co(p, "dangTaiTongQuan"), "stats error completed");
        edt(() -> check(nhan(p, "lblTomTat").getText().contains("Không tải"), "stats failure visible"));
        System.out.println("PASS independent async stats/notifications, callback-only card, EDT responsive");

        // Expanding uses DAO(true); collapsing returns to preview and false on next read.
        edt(() -> nut(p, "btnXemTatCa").doClick(0));
        doi(() -> !co(p, "dangTaiThongBao") && the(p) == 5, "expand all unread");
        check(tb.daLayTatCa, "expand asks DAO true");
        edt(() -> nut(p, "btnXemTatCa").doClick(0));
        doi(() -> !co(p, "dangTaiThongBao") && the(p) == 3, "collapse preview");
        check(!tb.lanCuoiTatCa, "collapse asks DAO false");

        // Account object may be mutable elsewhere: panel must retain employee captured on creation.
        tk.setNhanVien(new NhanVien("OTHER", "Nhân viên khác"));
        tb.soLuong = 6;
        tb.phienBan = 2;
        int lanSo = so.doc.get();
        p.lamMoiThongBao();
        doi(() -> !co(p, "dangTaiThongBao") && nhan(p, "lblChuaDoc").getText().equals("6 chưa đọc"), "new count refreshed");
        edt(() -> {
            check(coChu(p, "Thông báo v2 #0"), "new notification content reloaded");
            check(!coChu(p, "OTHER-SECRET"), "foreign recipient filtered from returned DTOs");
            check(so.doc.get() == lanSo, "notification-only refresh does not query stats");
        });
        check("LT01".equals(tb.nguoiNhan), "owner captured per panel, not mutable account or Session");

        // Failed read must keep BOTH old count and old cards; retry must recover actual count/content.
        tb.loiDoc = true;
        p.lamMoiThongBao();
        doi(() -> !co(p, "dangTaiThongBao") && nut(p, "btnThuLaiThongBao").isVisible(), "read failure labelled retry");
        edt(() -> {
            check(nhan(p, "lblChuaDoc").getText().equals("6 chưa đọc"), "failed read not false zero");
            check(coChu(p, "Thông báo v2 #0") && the(p) == 3, "failed read retains old cards");
            check(nhan(p, "lblTrangThaiThongBao").getText().contains("dữ liệu cũ"), "old data explicitly stale");
        });
        tb.loiDoc = false;
        tb.phienBan = 3;
        edt(() -> nut(p, "btnThuLaiThongBao").doClick(0));
        doi(() -> !co(p, "dangTaiThongBao") && coChu(p, "Thông báo v3 #0"), "retry restores content");
        System.out.println("PASS preview/expand/collapse, actual new count/content, captured owner/filter, stale read + retry");

        // Failure of first load is unknown, never an empty/zero success state.
        FakeThongBao firstBad = new FakeThongBao();
        firstBad.loiDem = true;
        TrangChuLeTanPanel bad = taoPanel(taiKhoan("LE_TAN", "LT01"), new FakeTongQuan(), new FakeHoSo(), firstBad);
        bad.lamMoiThongBao();
        doi(() -> !co(bad, "dangTaiThongBao") && nut(bad, "btnThuLaiThongBao").isVisible(), "initial failure");
        edt(() -> check(nhan(bad, "lblChuaDoc").getText().equals("Chưa tải")
                && nhan(bad, "lblTrangThaiThongBao").getText().contains("chưa xác định"), "initial failure unknown not zero"));
        firstBad.loiDem = false;
        edt(() -> nut(bad, "btnThuLaiThongBao").doClick(0));
        doi(() -> !co(bad, "dangTaiThongBao") && the(bad) == 3, "initial failure retry recovers");

        // Mark all is asynchronous, non-overlapping, double-click safe, no optimistic zero.
        tb.loiGhi = true;
        edt(() -> nut(p, "btnDanhDau").doClick(0));
        doi(() -> !co(p, "dangTaiThongBao") && nut(p, "btnThuLaiThongBao").isVisible(), "mark failure");
        edt(() -> check(the(p) == 3 && nhan(p, "lblChuaDoc").getText().equals("6 chưa đọc"), "failed mark preserves unread"));
        tb.loiGhi = false;
        tb.loiDoc = true;
        tb.chanGhi = new CountDownLatch(1);
        int ghiTruoc = tb.ghi.get();
        edt(() -> {
            nut(p, "btnDanhDau").doClick(0);
            nut(p, "btnDanhDau").doClick(0);
            check(!nut(p, "btnDanhDau").isEnabled(), "mark button disables immediately");
        });
        doi(() -> tb.ghi.get() == ghiTruoc + 1, "mark started off EDT");
        tb.chanGhi.countDown();
        doi(() -> !co(p, "dangTaiThongBao") && chamDo.get() > 0, "successful write notifies Main even readback fails");
        edt(() -> check(the(p) == 3 && nhan(p, "lblChuaDoc").getText().equals("6 chưa đọc"), "failed read after successful mark still not fake zero"));
        check(tb.ghi.get() == ghiTruoc + 1, "double click wrote once");
        tb.loiDoc = false;
        edt(() -> nut(p, "btnThuLaiThongBao").doClick(0));
        doi(() -> !co(p, "dangTaiThongBao") && nhan(p, "lblChuaDoc").getText().equals("0 chưa đọc"), "actual zero after retry");
        edt(() -> check(the(p) == 0 && !nut(p, "btnDanhDau").isEnabled()
                && nhan(p, "lblTrangThaiThongBao").getText().contains("đọc hết"), "real zero has explicit empty state"));
        System.out.println("PASS initial error unknown, mark-all/write error/double-click/readback error/retry/real zero");

        // Repeated timer requests coalesce to one pending refresh per independent block.
        tb.soLuong = 5;
        tb.chanDoc = new CountDownLatch(1);
        so.loi = false;
        so.chan = new CountDownLatch(1);
        int demTruoc = tb.dem.get();
        int soTruoc = so.doc.get();
        edt(p::lamMoi);
        doi(() -> tb.dem.get() == demTruoc + 1 && so.doc.get() == soTruoc + 1, "both workers started");
        edt(() -> { for (int i = 0; i < 30; i++) p.lamMoi(); });
        tb.chanDoc.countDown();
        so.chan.countDown();
        doi(() -> !co(p, "dangTaiThongBao") && !co(p, "dangTaiTongQuan")
                && tb.dem.get() == demTruoc + 2 && so.doc.get() == soTruoc + 2, "one pending reload after burst");
        check(tb.toiDa.get() == 1 && so.toiDa.get() == 1, "DAO requests do not overlap within block");
        edt(() -> {
            check(bang(p).getRowCount() == 10, "priority remains at most ten rows");
            check(((JLabel[]) lay(p, "lblKpi")).length == 4, "four KPI retained");
            bang(p).setRowSelectionInterval(0, 0);
            timNut(p, "Mở hồ sơ đã chọn").doClick(0);
            check(moHoSo.get() == 1, "priority callback retained");
        });
        so.loi = true;
        edt(p::lamMoi);
        doi(() -> !co(p, "dangTaiTongQuan") && !co(p, "dangTaiThongBao"), "later stats error complete");
        edt(() -> check(bang(p).getRowCount() == 10 && nhan(p, "lblTomTat").getText().contains("dữ liệu cũ"), "stats read failure retains data + stale"));
        System.out.println("PASS no overlap + pending coalesced refresh, four KPI/ten priorities/callbacks/stale stats");

        FakeThongBao noOwner = new FakeThongBao();
        TaiKhoan thieuNguoiNhan = new TaiKhoan();
        thieuNguoiNhan.setVaiTro("LE_TAN");
        thieuNguoiNhan.setHoatDong(true);
        TaiKhoan ngungHoatDong = taiKhoan("LE_TAN", "LT01");
        ngungHoatDong.setHoatDong(false);
        for (TaiKhoan sai : new TaiKhoan[] {null, taiKhoan("QUAN_LY", "LT01"), thieuNguoiNhan, ngungHoatDong}) {
            TrangChuLeTanPanel denied = taoPanel(sai, new FakeTongQuan(), new FakeHoSo(), noOwner);
            edt(denied::lamMoiThongBao);
            edt(() -> check(the(denied) == 0 && nhan(denied, "lblChuaDoc").getText().equals("Không khả dụng"), "role/owner denied explicitly"));
        }
        check(noOwner.dem.get() == 0 && noOwner.ghi.get() == 0, "no DAO access without reception owner");
        edt(() -> new TrangChuLeTanPanel(() -> {}, s -> {}, h -> {}, () -> {}));
        System.out.println("PASS role/owner guard and old four-argument constructor compatibility");
        if (desktop) chupDesktop(p);
        check(loiNen.get() == null, "no background/EDT errors: " + loiNen.get());
        System.out.println("PASS ReceptionNotificationSmoke: " + soKiemTra.get() + " assertions; DB=NONE; desktop=" + desktop);
        System.exit(0);
    }

    private static TrangChuLeTanPanel taoPanel(TaiKhoan tk, FakeTongQuan so, FakeHoSo hoSo, FakeThongBao tb) throws Exception {
        AtomicReference<TrangChuLeTanPanel> p = new AtomicReference<>();
        edt(() -> p.set(new TrangChuLeTanPanel(() -> {}, s -> {}, h -> { kiemTraEdt(); moHoSo.incrementAndGet(); },
                () -> {}, tk, t -> { kiemTraEdt(); moThongBao.incrementAndGet(); },
                () -> { kiemTraEdt(); chamDo.incrementAndGet(); }, so, hoSo, tb)));
        return p.get();
    }

    private static TaiKhoan taiKhoan(String vaiTro, String ma) {
        return new TaiKhoan(new NhanVien(ma, "Lễ tân kiểm thử"), "smoke", vaiTro, "", "", false, true);
    }

    private static void chupDesktop(TrangChuLeTanPanel p) throws Exception {
        System.out.println("GUI_START ReceptionNotificationSmoke reserved desktop slot");
        AtomicReference<JFrame> frame = new AtomicReference<>();
        edt(() -> {
            JFrame f = new JFrame("Reception notifications — fake DAO only");
            f.setUndecorated(true);
            f.setContentPane(p);
            f.setSize(1012, 660);
            f.setLocation(20, 40);
            f.setVisible(true);
            frame.set(f);
        });
        Robot robot = new Robot();
        robot.setAutoDelay(80);
        for (int[] size : new int[][] {{1012, 660}, {1396, 700}}) {
            edt(() -> { frame.get().setSize(size[0], size[1]); frame.get().validate(); });
            robot.waitForIdle();
            Thread.sleep(250);
            AtomicReference<Rectangle> bounds = new AtomicReference<>();
            edt(() -> {
                Point at = frame.get().getLocationOnScreen();
                bounds.set(new Rectangle(at.x, at.y, size[0], size[1]));
                check(nut(p, "btnDanhDau").isShowing(), "notification actions visible at " + size[0]);
                JScrollPane scr = (JScrollPane) p.getComponent(0);
                check(scr.getHorizontalScrollBar().isVisible() == false, "no horizontal overflow at " + size[0]);
                check(scr.getVerticalScrollBar().isVisible(), "vertical scrolling available at " + size[0]);
                check(scr.getViewport().getView().getWidth() == scr.getViewport().getWidth(), "content tracks viewport width");
            });
            File image = new File(System.getProperty("java.io.tmpdir"), "reception-notification-" + size[0] + "x" + size[1] + ".png");
            ImageIO.write(robot.createScreenCapture(bounds.get()), "png", image);
            System.out.println("SCREENSHOT " + image.getAbsolutePath());
            // Verify priorities remain reachable below notifications, not clipped away.
            edt(() -> {
                JScrollPane scr = (JScrollPane) p.getComponent(0);
                scr.getVerticalScrollBar().setValue(scr.getVerticalScrollBar().getMaximum());
            });
            robot.waitForIdle();
            edt(() -> check(bang(p).isShowing() && timNut(p, "Mở hồ sơ đã chọn").isShowing(), "priority table accessible by scroll"));
            edt(() -> ((JScrollPane) p.getComponent(0)).getVerticalScrollBar().setValue(0));
        }
        edt(() -> frame.get().dispose());
        System.out.println("GUI_END ReceptionNotificationSmoke");
    }

    private static final class FakeTongQuan extends TrangChuLeTanDAO {
        final AtomicInteger doc = new AtomicInteger();
        final AtomicInteger dang = new AtomicInteger();
        final AtomicInteger toiDa = new AtomicInteger();
        volatile CountDownLatch chan;
        volatile boolean loi;
        @Override public Map<String, Integer> laySoLieu() throws SQLException {
            offEdt();
            toiDa.accumulateAndGet(dang.incrementAndGet(), Math::max);
            doc.incrementAndGet();
            try {
                cho(chan);
                if (loi) throw new SQLException("fake stats error");
                return Map.of("DANG_XU_LY", 12, "CHO_LAP_HD", 3, "TRE_HEN", 1, "CHO_BAN_GIAO", 2,
                        "MoiHomNay", 6, "GiaoHomNay", 2, "HangCho", 1, "QuayLai", 1);
            } finally { dang.decrementAndGet(); }
        }
    }

    private static final class FakeHoSo extends HoSoLeTanDAO {
        @Override public List<HoSoLeTan> layUuTien() {
            offEdt();
            List<HoSoLeTan> ds = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                KhachHang kh = new KhachHang("KH" + i, "Khách kiểm thử " + i, "0900123456");
                Xe xe = new Xe("XE" + i, kh, "51A-12345", "Toyota", "Vios");
                PhieuTiepNhan phieu = new PhieuTiepNhan("PTN-" + i, xe, 12000, "", "", "Kiểm tra phanh",
                        LocalDateTime.now(), null, "", null);
                ds.add(new HoSoLeTan(phieu, "CHO_KIEM_TRA", null, 0, 0, false));
            }
            return ds;
        }
    }

    private static final class FakeThongBao extends ThongBaoDAO {
        final AtomicInteger dem = new AtomicInteger();
        final AtomicInteger ghi = new AtomicInteger();
        final AtomicInteger docDon = new AtomicInteger();
        final AtomicInteger dang = new AtomicInteger();
        final AtomicInteger toiDa = new AtomicInteger();
        volatile int soLuong = 5;
        volatile int phienBan = 1;
        volatile boolean loiDoc;
        volatile boolean loiDem;
        volatile boolean loiGhi;
        volatile boolean daLayTatCa;
        volatile boolean lanCuoiTatCa;
        volatile String nguoiNhan;
        volatile CountDownLatch chanDoc;
        volatile CountDownLatch chanGhi;
        private void vao(String ma) {
            offEdt();
            check("LT01".equals(ma), "fake receives captured owner only");
            nguoiNhan = ma;
            toiDa.accumulateAndGet(dang.incrementAndGet(), Math::max);
        }
        @Override public int demChuaDoc(String ma) throws SQLException {
            vao(ma);
            dem.incrementAndGet();
            try {
                cho(chanDoc);
                if (loiDem) throw new SQLException("fake count failure");
                return soLuong;
            } finally { dang.decrementAndGet(); }
        }
        @Override public List<ThongBao> layDanhSachChuaDoc(String ma, boolean tatCa) throws SQLException {
            vao(ma);
            try {
                if (loiDoc) throw new SQLException("fake list failure");
                lanCuoiTatCa = tatCa;
                daLayTatCa |= tatCa;
                List<ThongBao> ds = new ArrayList<>();
                for (int i = 0; i < (tatCa ? soLuong : Math.min(3, soLuong)); i++) {
                    ds.add(new ThongBao("TB" + i, new NhanVien(ma, "Lễ tân"), "Thông báo v" + phienBan + " #" + i,
                            "Hồ sơ đã nghiệm thu, cần lập hóa đơn và bàn giao xe.", "NGHIEM_THU", "PTN-" + i, false, LocalDateTime.now()));
                }
                ds.add(new ThongBao("FOREIGN", new NhanVien("OTHER", "Khác"), "OTHER-SECRET", "Không được lộ", "HOA_DON", "X", false, LocalDateTime.now()));
                ds.add(new ThongBao("READ", new NhanVien(ma, "Lễ tân"), "READ-SECRET", "Đã đọc", "HOA_DON", "X", true, LocalDateTime.now()));
                return ds;
            } finally { dang.decrementAndGet(); }
        }
        @Override public void danhDauTatCaDaDoc(String ma) throws SQLException {
            vao(ma);
            ghi.incrementAndGet();
            try {
                cho(chanGhi);
                if (loiGhi) throw new SQLException("fake write failure");
                soLuong = 0;
            } finally { dang.decrementAndGet(); }
        }
        @Override public void danhDauDaDoc(String ma) { offEdt(); docDon.incrementAndGet(); }
    }

    private static void cho(CountDownLatch latch) throws SQLException {
        try {
            if (latch != null && !latch.await(8, TimeUnit.SECONDS)) throw new SQLException("fake latch timeout");
        } catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new SQLException(ex); }
    }
    private static void offEdt() { check(!SwingUtilities.isEventDispatchThread(), "DAO off EDT"); }
    private static void kiemTraEdt() { check(SwingUtilities.isEventDispatchThread(), "UI/callback on EDT"); }
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        soKiemTra.incrementAndGet();
    }
    private static void edt(Runnable r) throws Exception { SwingUtilities.invokeAndWait(r); }
    private static void doi(BooleanSupplier dk, String msg) throws Exception {
        for (int i = 0; i < 300; i++) {
            if (loiNen.get() != null) throw new AssertionError("async failure", loiNen.get());
            AtomicReference<Boolean> ok = new AtomicReference<>(false);
            edt(() -> ok.set(dk.getAsBoolean()));
            if (ok.get()) { check(true, msg); return; }
            Thread.sleep(20);
        }
        throw new AssertionError("Timed out: " + msg);
    }
    private static Object lay(Object o, String ten) {
        try { Field f = TrangChuLeTanPanel.class.getDeclaredField(ten); f.setAccessible(true); return f.get(o); }
        catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static boolean co(Object p, String ten) { return (Boolean) lay(p, ten); }
    private static JLabel nhan(Object p, String ten) { return (JLabel) lay(p, ten); }
    private static JButton nut(Object p, String ten) { return (JButton) lay(p, ten); }
    private static JTable bang(Object p) { return (JTable) lay(p, "tbl"); }
    private static int the(Object p) { return ((JPanel) lay(p, "pnlDanhSachThongBao")).getComponentCount() / 2; }
    private static JButton timNut(Container c, String chu) {
        for (Component x : c.getComponents()) {
            if (x instanceof JButton b && b.getText().equals(chu)) return b;
            if (x instanceof Container con) { JButton b = timNut(con, chu); if (b != null) return b; }
        }
        return null;
    }
    private static boolean coChu(Container c, String chu) {
        for (Component x : c.getComponents()) {
            if (x instanceof JLabel lbl && chu.equals(lbl.getText())) return true;
            if (x instanceof Container con && coChu(con, chu)) return true;
        }
        return false;
    }
}