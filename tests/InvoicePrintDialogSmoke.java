import dao.HoaDonDAO.HoaDonTomTat;
import entity.DuLieuChiTietHoaDon;
import entity.ThongTinGarage;
import entity.HoSoLeTan;
import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Pageable;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javax.print.PrintService;
import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import ui.component.ThemeFlatLaf;
import ui.dialog.letan.InHoaDonDialog;
import ui.component.InChungTuDialog;
import ui.dialog.letan.InPhieuTiepNhanDialog;
import utils.BanInHoaDon;
import utils.BanInPhieuTiepNhan;
import utils.MauPhieuTiepNhan;

/** Actual desktop windows with injected fake drivers only. Run with -Djava.awt.headless=false. */
public final class InvoicePrintDialogSmoke {
    private static final long TIMEOUT_MS = 12_000;
    private static final double PT_MM = 72.0 / 25.4;
    private static final List<Window> WINDOWS = new ArrayList<>();
    private static final AtomicReference<Throwable> ASYNC_FAILURE = new AtomicReference<>();
    private static int assertions;

    public static void main(String[] args) {
        int exit = 0;
        Thread.setDefaultUncaughtExceptionHandler((thread, failure) -> {
            failure.printStackTrace();
            ASYNC_FAILURE.compareAndSet(null, failure);
        });
        try {
            check(!GraphicsEnvironment.isHeadless(), "requires real desktop, not headless emulation");
            edt(() -> { ThemeFlatLaf.caiDat(); return null; });
            System.out.println("Desktop Java " + System.getProperty("java.version") + "; headless="
                    + GraphicsEnvironment.isHeadless());
            layoutPreviewAndCancel();
            if (List.of(args).contains("--skip-pointer-zoom")) {
                System.out.println("NOT_RUN pointer/keyboard zoom: desktop mouse automation unavailable; reception button zoom still tested");
            } else {
                zoomPreview();
            }
            noPrinterAndEscape();
            unsupportedPaper();
            staleValidation();
            clampAfterValidation();
            fakePrintFailure();
            cancelDuringFakePrint();
            receptionPreview();
            check(ASYNC_FAILURE.get() == null, "no asynchronous EDT/worker failures");
            System.out.println("PASS InvoicePrintDialogSmoke: " + assertions + " assertions; no physical print");
        } catch (Throwable failure) {
            failure.printStackTrace();
            exit = 1;
        } finally {
            try {
                edt(() -> { for (Window window : WINDOWS) window.dispose(); return null; });
            } catch (Exception failure) {
                failure.printStackTrace();
                exit = 1;
            }
        }
        // Explicit termination prevents desktop toolkit threads from retaining a finished smoke run.
        System.exit(exit);
    }

    private static void layoutPreviewAndCancel() throws Exception {
        Driver driver = new Driver(format -> (PageFormat) format.clone());
        TestDialog dialog = open(driver, services("Smoke printer"));
        await("initial A4 validation", () -> button(dialog, "btnIn").isEnabled());
        verifyOptionsLayout(dialog);
        edt(() -> {
            verifyA4Controls(dialog);
            check(format(dialog).getOrientation() == PageFormat.PORTRAIT, "portrait default");
            verifyA4Format(dialog);
            check(dialog.isShowing(), "actual desktop Swing window showing");
            check(dialog.getRootPane().getDefaultButton() == button(dialog, "btnIn"), "Enter bound to print");
            Component preview = field(dialog, "pnlXemTruoc", Component.class);
            Point left = SwingUtilities.convertPoint(preview, 0, 0, dialog.getContentPane());
            Point right = SwingUtilities.convertPoint(combo(dialog, "cmbMayIn"), 0, 0, dialog.getContentPane());
            check(left.x + preview.getWidth() <= right.x, "preview left, settings right, no overlap");
            check(preview.getWidth() > 200 && preview.getHeight() > 200, "preview has usable laid-out bounds");
            check(combo(dialog, "cmbHuongGiay").isShowing() && spinner(dialog, "spnLeGiay").isShowing(),
                    "A4 orientation and margins visible");
            check(button(dialog, "btnTrangSau").isEnabled() && !button(dialog, "btnTrangTruoc").isEnabled(),
                    "long invoice starts on first of multiple pages");
            String first = label(dialog, "lblSoTrang").getText();
            button(dialog, "btnTrangSau").doClick(0);
            check(label(dialog, "lblSoTrang").getText().startsWith("Trang 2 /"), "next goes to page 2");
            button(dialog, "btnTrangTruoc").doClick(0);
            check(first.equals(label(dialog, "lblSoTrang").getText()), "back restores page 1");
            int total = Integer.parseInt(first.substring(first.lastIndexOf(' ') + 1));
            for (int page = 1; page < total; page++) button(dialog, "btnTrangSau").doClick(0);
            check(!button(dialog, "btnTrangSau").isEnabled(), "last page disables next");
            for (int page = 1; page < total; page++) button(dialog, "btnTrangTruoc").doClick(0);
            check(!button(dialog, "btnTrangTruoc").isEnabled(), "first page disables back");
            PageFormat before = format(dialog);
            combo(dialog, "cmbHuongGiay").setSelectedIndex(1);
            check(format(dialog) == before, "debounce does not replace preview synchronously");
            check(!button(dialog, "btnIn").isEnabled(), "print disabled while selection pending validation");
            return null;
        });
        await("landscape preview after debounce", () -> format(dialog).getOrientation() == PageFormat.LANDSCAPE
                && button(dialog, "btnIn").isEnabled());
        edt(() -> { text(dialog, "spnLeGiay", "15"); return null; });
        await("margin preview after debounce", () -> Math.abs(format(dialog).getImageableX() - 15 * PT_MM) < 0.01
                && button(dialog, "btnIn").isEnabled());
        edt(() -> {
            text(dialog, "spnSoBan", "1.5");
            check(!button(dialog, "btnIn").isEnabled(), "invalid copies disable print immediately");
            check(label(dialog, "lblLoiSoBan").getText().contains("1 đến 99"), "invalid copies show inline explanation");
            check("1.5".equals(((JSpinner.DefaultEditor) spinner(dialog, "spnSoBan").getEditor())
                    .getTextField().getText()), "invalid copies remain editable");
            text(dialog, "spnSoBan", "2");
            check(button(dialog, "btnIn").isEnabled(), "valid copies recover print");
            check(label(dialog, "lblLoiSoBan").getText().isBlank(), "valid copies clear inline explanation");
            verifyA4Format(dialog);
            check(pageTotal(dialog) > 1, "landscape A4 keeps long invoice paginated");
            check(combo(dialog, "cmbHuongGiay").isShowing() && spinner(dialog, "spnLeGiay").isShowing(),
                    "landscape retains orientation and margin controls");
            return null;
        });
        capture(dialog, "invoice-print-dialog-a4-landscape-");
        edt(() -> { combo(dialog, "cmbHuongGiay").setSelectedIndex(0); return null; });
        await("switch back to portrait A4", () -> format(dialog).getOrientation() == PageFormat.PORTRAIT
                && button(dialog, "btnIn").isEnabled());
        edt(() -> {
            verifyA4Format(dialog);
            check(Math.abs(format(dialog).getImageableX() - 15 * PT_MM) < 0.01,
                    "orientation change retains selected margin");
            check(combo(dialog, "cmbHuongGiay").isShowing() && spinner(dialog, "spnLeGiay").isShowing(),
                    "portrait retains orientation and margin controls");
            return null;
        });
        capture(dialog, "invoice-print-dialog-a4-");
        edt(() -> { button(dialog, "btnDong").doClick(0); return null; });
        await("cancel preprint closes", () -> !dialog.isDisplayable());
        check(driver.printCalls.get() == 0, "cancel never invokes fake print");
        driver.assertSafe();
        System.out.println("PASS layout, options, debounced preview, page navigation, preprint cancel");
    }

    private static void noPrinterAndEscape() throws Exception {
        Driver driver = new Driver(format -> (PageFormat) format.clone());
        TestDialog dialog = open(driver, new PrintService[0]);
        await("no-printer discovery", () -> label(dialog, "lblTrangThai").getText().contains("Chưa có máy in"));
        edt(() -> {
            check(!button(dialog, "btnIn").isEnabled(), "no printer disables In");
            verifyA4Controls(dialog);
            verifyA4Format(dialog);
            check(combo(dialog, "cmbHuongGiay").isEnabled() && spinner(dialog, "spnLeGiay").isEnabled()
                    && button(dialog, "btnTrangSau").isEnabled(), "no printer keeps preview options/navigation enabled");
            combo(dialog, "cmbHuongGiay").setSelectedIndex(1);
            text(dialog, "spnLeGiay", "15");
            return null;
        });
        await("no printer landscape margin preview", () -> format(dialog) != null
                && format(dialog).getOrientation() == PageFormat.LANDSCAPE
                && Math.abs(format(dialog).getImageableX() - 15 * PT_MM) < 0.01);
        edt(() -> {
            verifyA4Format(dialog);
            check(pageTotal(dialog) > 1, "offline landscape A4 retains multipage preview");
            check(!button(dialog, "btnIn").isEnabled(), "no printer still cannot print landscape A4");
            Object binding = dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
            Action escape = dialog.getRootPane().getActionMap().get(binding);
            check(escape != null, "Esc action registered");
            escape.actionPerformed(new ActionEvent(dialog, ActionEvent.ACTION_PERFORMED, "smoke-Esc"));
            return null;
        });
        await("Esc preprint closes", () -> !dialog.isDisplayable());
        check(driver.jobs.get() == 0 && driver.printCalls.get() == 0, "no printer never creates driver job");
        System.out.println("PASS no printer preview and preprint Esc");
    }

    private static void zoomPreview() throws Exception {
        Driver driver = new Driver(format -> (PageFormat) format.clone());
        TestDialog dialog = open(driver, services("Zoom fake printer"));
        await("zoom ready", () -> button(dialog, "btnIn").isEnabled());
        Robot robot = new Robot();
        Point originalPointer = java.awt.MouseInfo.getPointerInfo().getLocation();
        try {
            PageFormat originalFormat = edt(() -> format(dialog));
            String originalPages = edt(() -> label(dialog, "lblSoTrang").getText());
            int originalJobs = driver.jobs.get();
            Dimension originalSize = edt(() -> field(dialog, "pnlXemTruoc", JComponent.class).getPreferredSize());
            edt(() -> {
                check(zoom(dialog) == 100 && "100%".equals(button(dialog, "btnZoomMacDinh").getText()), "default zoom 100% of fit width");
                button(dialog, "btnPhongTo").doClick(0);
                check(zoom(dialog) == 125, "plus increases zoom by 25%");
                Dimension enlarged = field(dialog, "pnlXemTruoc", JComponent.class).getPreferredSize();
                check(enlarged.width > originalSize.width && enlarged.height > originalSize.height, "zoom changes both preview dimensions");
                button(dialog, "btnThuNho").doClick(0);
                check(zoom(dialog) == 100, "minus reverses plus");
                for (int i = 0; i < 20; i++) button(dialog, "btnPhongTo").doClick(0);
                dialog.validate();
                check(zoom(dialog) == 300 && !button(dialog, "btnPhongTo").isEnabled(), "max zoom clamps at 300%");
                JScrollPane scroll = field(dialog, "scrXemTruoc", JScrollPane.class);
                check(scroll.getHorizontalScrollBar().isVisible() && scroll.getVerticalScrollBar().isVisible(), "zoomed preview scrolls on both axes");
                scroll.getHorizontalScrollBar().setValue(scroll.getHorizontalScrollBar().getMaximum());
                scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum());
                check(scroll.getViewport().getViewPosition().x > 0 && scroll.getViewport().getViewPosition().y > 0, "right and bottom of zoomed page reachable");
                for (int i = 0; i < 20; i++) button(dialog, "btnThuNho").doClick(0);
                check(zoom(dialog) == 25 && !button(dialog, "btnThuNho").isEnabled(), "min zoom clamps at 25%");
                button(dialog, "btnZoomMacDinh").doClick(0);
                dialog.validate();
                check(zoom(dialog) == 100 && !scroll.getHorizontalScrollBar().isVisible(), "reset returns to fit width without horizontal overflow");
                check(scroll.getViewport().getViewPosition().x == 0, "reset clamps old horizontal scroll position");
                check(format(dialog) == originalFormat && originalPages.equals(label(dialog, "lblSoTrang").getText()), "zoom never changes print format or pagination");
                ((JSpinner.DefaultEditor) spinner(dialog, "spnSoBan").getEditor()).getTextField().requestFocusInWindow();
                return null;
            });
            movePointer(robot, dialog, false);
            edt(() -> {
                zoomKey(dialog, KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK);
                check(zoom(dialog) == 100, "Ctrl plus ignored outside preview");
                return null;
            });
            movePointer(robot, dialog, true);
            edt(() -> {
                zoomKey(dialog, KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
                check(zoom(dialog) == 125, "Ctrl Shift equals zooms with pointer in preview even when focus is in options");
                zoomKey(dialog, KeyEvent.VK_ADD, InputEvent.CTRL_DOWN_MASK);
                check(zoom(dialog) == 150, "Ctrl numpad plus supported");
                zoomKey(dialog, KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK);
                zoomKey(dialog, KeyEvent.VK_SUBTRACT, InputEvent.CTRL_DOWN_MASK);
                check(zoom(dialog) == 100, "Ctrl minus and numpad minus supported");
                zoomKey(dialog, KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK);
                zoomKey(dialog, KeyEvent.VK_0, InputEvent.CTRL_DOWN_MASK);
                check(zoom(dialog) == 100, "Ctrl 0 resets");
                return null;
            });
            // Exercise the actual Swing keyboard dispatch, not only ActionMap calls.
            robot.keyPress(KeyEvent.VK_CONTROL);
            robot.keyPress(KeyEvent.VK_EQUALS);
            robot.keyRelease(KeyEvent.VK_EQUALS);
            robot.keyRelease(KeyEvent.VK_CONTROL);
            await("real Ctrl equals dispatch", () -> zoom(dialog) == 125);
            robot.keyPress(KeyEvent.VK_CONTROL);
            robot.keyPress(KeyEvent.VK_0);
            robot.keyRelease(KeyEvent.VK_0);
            robot.keyRelease(KeyEvent.VK_CONTROL);
            await("real Ctrl 0 dispatch", () -> zoom(dialog) == 100);
            check(driver.jobs.get() == originalJobs && driver.printCalls.get() == 0, "zoom does not validate driver again or submit printing");
            edt(() -> {
                button(dialog, "btnPhongTo").doClick(0);
                button(dialog, "btnTrangSau").doClick(0);
                check(zoom(dialog) == 125 && pageIndex(dialog) == 1, "page navigation retains zoom");
                combo(dialog, "cmbHuongGiay").setSelectedIndex(1);
                text(dialog, "spnLeGiay", "15");
                return null;
            });
            await("zoom landscape A4 ready", () -> format(dialog).getOrientation() == PageFormat.LANDSCAPE
                    && Math.abs(format(dialog).getImageableX() - 15 * PT_MM) < 0.01
                    && button(dialog, "btnIn").isEnabled());
            PageFormat landscapeFormat = edt(() -> format(dialog));
            int landscapePages = edt(() -> pageTotal(dialog));
            int landscapeJobs = driver.jobs.get();
            edt(() -> {
                verifyA4Format(dialog);
                check(zoom(dialog) == 125, "orientation and margin changes retain zoom");
                for (int i = 0; i < 8; i++) button(dialog, "btnPhongTo").doClick(0);
                dialog.validate();
                check(pageTotal(dialog) > 1 && zoom(dialog) == 300, "long A4 invoice remains multipage at 300% zoom");
                check(format(dialog) == landscapeFormat && pageTotal(dialog) == landscapePages,
                        "300% zoom preserves landscape print format and pagination");
                button(dialog, "btnTrangTruoc").doClick(0);
                button(dialog, "btnTrangSau").doClick(0);
                check(pageIndex(dialog) == 1 && zoom(dialog) == 300, "multipage navigation retains 300% zoom");
                JScrollPane scroll = field(dialog, "scrXemTruoc", JScrollPane.class);
                check(scroll.getHorizontalScrollBar().isVisible() && scroll.getVerticalScrollBar().isVisible(),
                        "landscape A4 scrolls on both axes at large zoom");
                return null;
            });
            check(driver.jobs.get() == landscapeJobs && driver.printCalls.get() == 0,
                    "300% multipage zoom does not revalidate or print");
            capture(dialog, "invoice-print-dialog-zoom-a4-landscape-");
            edt(() -> { combo(dialog, "cmbHuongGiay").setSelectedIndex(0); dialog.setSize(900, 580); return null; });
            await("zoom portrait A4 ready", () -> format(dialog).getOrientation() == PageFormat.PORTRAIT
                    && button(dialog, "btnIn").isEnabled());
            edt(() -> {
                verifyA4Format(dialog);
                check(zoom(dialog) == 300 && pageTotal(dialog) > 1, "portrait switch retains 300% multipage preview");
                dialog.validate();
                for (String name : new String[] {"btnThuNho", "btnZoomMacDinh", "btnPhongTo"}) {
                    JButton button = button(dialog, name);
                    Rectangle bounds = SwingUtilities.convertRectangle(button.getParent(), button.getBounds(), dialog.getContentPane());
                    check(new Rectangle(dialog.getContentPane().getSize()).contains(bounds), name + " visible at minimum size");
                    check(button.getWidth() >= button.getPreferredSize().width, name + " text not clipped at minimum size");
                }
                return null;
            });
            capture(dialog, "invoice-print-dialog-zoom-a4-min-");
            driver.assertSafe();
            System.out.println("PASS preview zoom buttons, 25-300% bounds, hover Ctrl +/-/0, real key dispatch, scrolling, unchanged print format");
        } finally {
            robot.keyRelease(KeyEvent.VK_CONTROL);
            robot.keyRelease(KeyEvent.VK_EQUALS);
            robot.keyRelease(KeyEvent.VK_0);
            robot.mouseMove(originalPointer.x, originalPointer.y);
            edt(() -> { dialog.dispose(); return null; });
        }
    }

    private static int zoom(TestDialog dialog) { return field(dialog, "mucZoom", Integer.class); }

    private static void movePointer(Robot robot, TestDialog dialog, boolean preview) throws Exception {
        Point point = edt(() -> {
            Component target = preview ? field(dialog, "scrXemTruoc", JScrollPane.class).getViewport()
                    : combo(dialog, "cmbHuongGiay");
            Point location = target.getLocationOnScreen();
            location.translate(target.getWidth() / 2, target.getHeight() / 2);
            return location;
        });
        robot.mouseMove(point.x, point.y);
        robot.waitForIdle();
        await("pointer reaches " + (preview ? "preview" : "options"), () ->
                (field(dialog, "scrXemTruoc", JScrollPane.class).getViewport().getMousePosition(true) != null) == preview);
    }

    private static void zoomKey(TestDialog dialog, int key, int modifiers) {
        Object binding = dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .get(KeyStroke.getKeyStroke(key, modifiers));
        check(binding != null, "zoom shortcut registered " + key);
        Action action = dialog.getRootPane().getActionMap().get(binding);
        check(action != null, "zoom shortcut has action " + key);
        action.actionPerformed(new ActionEvent(dialog, ActionEvent.ACTION_PERFORMED, "smoke-zoom"));
    }

    private static void unsupportedPaper() throws Exception {
        Driver driver = new Driver(format -> {
            PageFormat changed = (PageFormat) format.clone();
            Paper paper = changed.getPaper();
            paper.setSize(paper.getWidth() + 50, paper.getHeight());
            changed.setPaper(paper);
            return changed;
        });
        TestDialog dialog = open(driver, services("Unsupported paper driver"));
        await("unsupported-paper error", () -> label(dialog, "lblTrangThai").getText().contains("không nhận đúng khổ"));
        edt(() -> {
            check(!button(dialog, "btnIn").isEnabled(), "unsupported paper disables In");
            check(format(dialog) != null && button(dialog, "btnTrangSau").isEnabled(), "unsupported driver keeps preview");
            button(dialog, "btnDong").doClick(0);
            return null;
        });
        driver.assertSafe();
        System.out.println("PASS unsupported driver paper rejected without losing preview");
    }

    private static void staleValidation() throws Exception {
        CountDownLatch oldStarted = new CountDownLatch(1);
        CountDownLatch releaseOld = new CountDownLatch(1);
        CountDownLatch oldReturned = new CountDownLatch(1);
        Driver driver = new Driver(format -> {
            if (format.getOrientation() == PageFormat.PORTRAIT) {
                oldStarted.countDown();
                try {
                    if (!releaseOld.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)) throw new AssertionError("old validation latch timeout");
                    PageFormat wrong = (PageFormat) format.clone();
                    Paper paper = wrong.getPaper();
                    paper.setSize(999, 999);
                    wrong.setPaper(paper);
                    return wrong;
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    // A cancellable driver may finish its stale validation on interruption.
                    return (PageFormat) format.clone();
                } finally { oldReturned.countDown(); }
            }
            return (PageFormat) format.clone();
        });
        TestDialog dialog = open(driver, services("Slow A4 driver"));
        try {
            check(oldStarted.await(TIMEOUT_MS, TimeUnit.MILLISECONDS), "old portrait validation started off EDT");
            edt(() -> { combo(dialog, "cmbHuongGiay").setSelectedIndex(1); return null; });
            await("newer landscape ready while portrait validation blocked", () -> format(dialog) != null
                    && format(dialog).getOrientation() == PageFormat.LANDSCAPE && button(dialog, "btnIn").isEnabled());
            String newerStatus = edt(() -> label(dialog, "lblTrangThai").getText());
            releaseOld.countDown();
            check(oldReturned.await(TIMEOUT_MS, TimeUnit.MILLISECONDS), "old worker returned");
            // SwingWorker batches done() events. Poll stability off EDT after at least 350 ms.
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(400);
            do {
                edt(() -> {
                    check(format(dialog).getOrientation() == PageFormat.LANDSCAPE && button(dialog, "btnIn").isEnabled(),
                            "stale validation cannot replace landscape or disable In");
                    verifyA4Format(dialog);
                    check(newerStatus.equals(label(dialog, "lblTrangThai").getText()), "stale error cannot overwrite newer status");
                    return null;
                });
                Thread.sleep(25);
            } while (System.nanoTime() < deadline);
        } finally {
            releaseOld.countDown();
            edt(() -> { dialog.dispose(); return null; });
        }
        driver.assertSafe();
        System.out.println("PASS stale portrait validation ignored after newer landscape selection");
    }

    private static void clampAfterValidation() throws Exception {
        CountDownLatch validationStarted = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Driver driver = new Driver(format -> {
            if (format.getImageableX() < 29 * PT_MM) return (PageFormat) format.clone();
            validationStarted.countDown();
            try {
                if (!release.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)) throw new AssertionError("clamp validation timeout");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return (PageFormat) format.clone();
            }
            PageFormat expanded = (PageFormat) format.clone();
            Paper paper = expanded.getPaper();
            paper.setImageableArea(5, 5, paper.getWidth() - 10, paper.getHeight() - 10);
            expanded.setPaper(paper);
            return expanded;
        });
        TestDialog dialog = open(driver, services("Expanded imageable area"));
        try {
            await("clamp initial driver ready", () -> button(dialog, "btnIn").isEnabled());
            edt(() -> { text(dialog, "spnLeGiay", "30"); return null; });
            check(validationStarted.await(TIMEOUT_MS, TimeUnit.MILLISECONDS), "expanded-area validation blocked");
            int preliminary = edt(() -> {
                int pages = pageTotal(dialog);
                while (button(dialog, "btnTrangSau").isEnabled()) button(dialog, "btnTrangSau").doClick(0);
                check(pageIndex(dialog) == pages - 1, "navigate to preliminary last page while validation pending");
                check(!button(dialog, "btnIn").isEnabled(), "pending clamp validation keeps In disabled");
                return pages;
            });
            release.countDown();
            await("expanded-area validation ready", () -> button(dialog, "btnIn").isEnabled());
            edt(() -> {
                int total = pageTotal(dialog);
                int index = pageIndex(dialog);
                check(total < preliminary, "driver increased area and reduced page count: " + preliminary + " -> " + total);
                check(index >= 0 && index < total && index == total - 1, "validated format clamps index to last remaining page");
                check(!button(dialog, "btnTrangSau").isEnabled(), "clamped last page disables next");
                System.out.println("Clamp evidence: preliminary " + preliminary + " pages -> validated " + total
                        + "; displayed page " + (index + 1));
                dialog.dispose();
                return null;
            });
        } finally {
            release.countDown();
            edt(() -> { dialog.dispose(); return null; });
        }
        driver.assertSafe();
        System.out.println("PASS page index clamps when driver expands imageable area");
    }

    private static void cancelDuringFakePrint() throws Exception {
        CountDownLatch printStarted = new CountDownLatch(1);
        CountDownLatch releasePrint = new CountDownLatch(1);
        CountDownLatch printReturned = new CountDownLatch(1);
        AtomicInteger confirmations = new AtomicInteger();
        Driver driver = new Driver(format -> (PageFormat) format.clone(), job -> {
            printStarted.countDown();
            try {
                if (!releasePrint.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)) throw new PrinterException("fake print release timeout");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new PrinterException("fake print interrupted");
            } finally { printReturned.countDown(); }
            // Return normally after cancellation to prove that no success alert appears.
        });
        TestDialog dialog = open(driver, services("Blocking cancel driver"));
        try {
            await("blocking fake print ready", () -> button(dialog, "btnIn").isEnabled());
            edt(() -> { button(dialog, "btnIn").doClick(0); return null; });
            check(printStarted.await(TIMEOUT_MS, TimeUnit.MILLISECONDS), "fake print started in background");
            long started = System.nanoTime();
            edt(() -> {
                Timer confirm = new Timer(25, null);
                long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(TIMEOUT_MS);
                confirm.addActionListener(event -> {
                    for (Window window : dialog.getOwnedWindows()) {
                        JOptionPane pane = findOptionPane(window);
                        if (window.isShowing() && pane != null) {
                            confirmations.incrementAndGet();
                            pane.setValue(JOptionPane.YES_OPTION);
                            confirm.stop();
                            return;
                        }
                    }
                    if (System.nanoTime() > deadline) {
                        confirm.stop();
                        for (Window window : dialog.getOwnedWindows()) window.dispose();
                    }
                });
                confirm.start();
                button(dialog, "btnDong").doClick(0);
                return null;
            });
            await("cancel closes promptly while print blocked", () -> !dialog.isDisplayable());
            check(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started) < 3_000, "cancel closes within 3 seconds");
            check(confirmations.get() == 1, "cancel confirmation programmatically answered YES exactly once");
            await("off-EDT driver cancellation", () -> driver.cancelCalls.get() > 0);
            check(printReturned.getCount() == 1, "dialog closes without waiting for blocked print to return");
            releasePrint.countDown();
            check(printReturned.await(TIMEOUT_MS, TimeUnit.MILLISECONDS), "fake background print eventually released");
            await("print completion processed", () -> !field(dialog, "dangIn", Boolean.class));
            long stableUntil = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(350);
            do {
                edt(() -> {
                    for (Window window : dialog.getOwnedWindows()) {
                        check(!window.isShowing(), "no success alert after cancelled fake print returns normally");
                    }
                    return null;
                });
                Thread.sleep(25);
            } while (System.nanoTime() < stableUntil);
            check(driver.printCalls.get() == 1, "cancellation never resubmits fake print");
        } finally {
            releasePrint.countDown();
            edt(() -> {
                for (Window window : dialog.getOwnedWindows()) window.dispose();
                dialog.dispose();
                return null;
            });
        }
        driver.assertSafe();
        System.out.println("PASS cancel during blocking fake print; off-EDT cancel, prompt close, no success alert");
    }

    private static JOptionPane findOptionPane(Container root) {
        for (Component child : root.getComponents()) {
            if (child instanceof JOptionPane pane) return pane;
            if (child instanceof Container nested) {
                JOptionPane found = findOptionPane(nested);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void verifyOptionsLayout(TestDialog dialog) throws Exception {
        Dimension original = edt(dialog::getSize);
        for (Dimension size : new Dimension[] {original, new Dimension(900, 580)}) {
            edt(() -> { dialog.setSize(size); dialog.validate(); return null; });
            await("resized options layout", () -> dialog.getWidth() == size.width && dialog.getHeight() == size.height);
            edt(() -> {
                verifyA4Controls(dialog);
                JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, combo(dialog, "cmbHuongGiay"));
                for (String name : new String[] {"spnSoBan", "spnLeGiay"}) {
                    JSpinner.DefaultEditor editor = (JSpinner.DefaultEditor) spinner(dialog, name).getEditor();
                    check(editor.getTextField().getHorizontalAlignment() == javax.swing.JTextField.LEFT,
                            name + " number left aligned at " + size);
                }
                check(scroll != null && !scroll.getHorizontalScrollBar().isVisible(), "options have no horizontal scrollbar at " + size);
                Component form = scroll.getViewport().getView();
                check(form.getWidth() <= scroll.getViewport().getExtentSize().width, "form tracks viewport width at " + size);
                for (String name : new String[] {"cmbMayIn", "spnSoBan", "cmbHuongGiay", "spnLeGiay"}) {
                    JComponent control = field(dialog, name, JComponent.class);
                    Point position = SwingUtilities.convertPoint(control, 0, 0, form);
                    check(position.x >= 0 && position.x + control.getWidth() <= form.getWidth(), name + " not cut horizontally at " + size);
                    check(control.getWidth() >= 100 && control.getHeight() >= 20, name + " usable bounds at " + size);
                    control.scrollRectToVisible(new Rectangle(0, 0, control.getWidth(), control.getHeight()));
                    Rectangle inViewport = SwingUtilities.convertRectangle(control,
                            new Rectangle(0, 0, control.getWidth(), control.getHeight()), scroll.getViewport());
                    check(new Rectangle(scroll.getViewport().getExtentSize()).contains(inViewport),
                            name + " fully reachable via vertical scroll, not cut at " + size);
                }
                for (String name : new String[] {"btnDong", "btnIn"}) {
                    JButton button = button(dialog, name);
                    Point position = SwingUtilities.convertPoint(button, 0, 0, dialog.getContentPane());
                    check(position.x >= 0 && position.y >= 0
                            && position.x + button.getWidth() <= dialog.getContentPane().getWidth()
                            && position.y + button.getHeight() <= dialog.getContentPane().getHeight(), name + " within window at " + size);
                    check(button.getWidth() >= button.getPreferredSize().width, name + " text not clipped at " + size);
                }
                scroll.getViewport().setViewPosition(new Point(0, 0));
                return null;
            });
            capture(dialog, size.width == 900 && size.height == 580
                    ? "invoice-print-dialog-min-900x580-" : "invoice-print-dialog-default-");
        }
        edt(() -> { dialog.setSize(original); dialog.validate(); return null; });
        System.out.println("PASS default and 900x580 options layout, no horizontal scroll/cut controls");
    }

    private static int pageTotal(TestDialog dialog) {
        String text = label(dialog, "lblSoTrang").getText();
        return Integer.parseInt(text.substring(text.lastIndexOf(' ') + 1));
    }

    private static int pageIndex(TestDialog dialog) { return field(dialog, "trangHienTai", Integer.class); }

    private static void fakePrintFailure() throws Exception {
        Driver driver = new Driver(format -> (PageFormat) format.clone());
        TestDialog dialog = open(driver, services("Fake failure only"));
        await("fake failure ready", () -> button(dialog, "btnIn").isEnabled());
        edt(() -> {
            button(dialog, "btnIn").doClick(0);
            check(!button(dialog, "btnIn").isEnabled(), "fake print immediately disables repeat submission");
            check(!combo(dialog, "cmbHuongGiay").isEnabled() && !spinner(dialog, "spnLeGiay").isEnabled(),
                    "orientation and margins locked during fake print");
            return null;
        });
        await("fake print failure recovers", () -> driver.printCalls.get() == 1 && button(dialog, "btnIn").isEnabled());
        edt(() -> {
            check(dialog.isShowing(), "fake print failure retains dialog and preview");
            check(combo(dialog, "cmbHuongGiay").isEnabled() && spinner(dialog, "spnLeGiay").isEnabled(),
                    "fake print failure unlocks orientation and margins");
            verifyA4Format(dialog);
            button(dialog, "btnDong").doClick(0);
            return null;
        });
        driver.assertSafe();
        System.out.println("PASS injected print failure recovers; no system print dialog or physical print");
    }

    private static TestDialog open(Driver driver, PrintService[] services) throws Exception {
        TestDialog dialog = edt(() -> {
            TestDialog created = new TestDialog(driver::newJob, () -> {
                if (SwingUtilities.isEventDispatchThread()) driver.edtViolation.set(new AssertionError("discovery on EDT"));
                return services;
            });
            WINDOWS.add(created);
            return created;
        });
        // Keep production modality: setVisible enters Swing's nested modal loop, never blocks test polling.
        SwingUtilities.invokeLater(() -> dialog.setVisible(true));
        await("desktop dialog visible", dialog::isShowing);
        return dialog;
    }

    private static void receptionPreview() throws Exception {
        String html = edt(() -> {
            KhachHang khach = new KhachHang("KH1", "Nguyễn <An> & Bình", "0900123456");
            Xe xe = new Xe("XE1", khach, "51A-12345", "Toyota", "Vios");
            PhieuTiepNhan phieu = new PhieuTiepNhan("PTN-PREVIEW", xe, 17200,
                    "Trầy cửa trái\nKính nguyên vẹn", "1 chìa khóa & túi <đồ>",
                    "Kiểm tra phanh\n" + "Mô tả yêu cầu dài để kiểm tra phân trang. ".repeat(400),
                    LocalDateTime.of(2026, 12, 7, 10, 0), null, "", null);
            return MauPhieuTiepNhan.taoNoiDung(
                    new HoSoLeTan(phieu, "CHO_KIEM_TRA", null, 0, 0, false),
                    new ThongTinGarage(1, "Garage kiểm thử", "Địa chỉ kiểm thử", "0281234567"));
        });
        Driver driver = new Driver(format -> (PageFormat) format.clone(), job -> {
            check("Phieu tiep nhan PTN-PREVIEW".equals(job.getJobName()), "reception print job named correctly");
            check(job.getCopies() == 2 && job.document.getNumberOfPages() > 1, "copies and page count passed to driver");
            BufferedImage image = new BufferedImage(850, 850, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            try {
                check(job.document.getPrintable(0).print(g, job.document.getPageFormat(0), 0) == Printable.PAGE_EXISTS,
                        "fake print renders original reception Printable off EDT");
            } finally { g.dispose(); }
            throw new PrinterException("SMOKE reception injected failure, no physical print");
        });
        TestDialog dialog = openReception(driver, services("Reception fake printer"), html);
        try {
            await("reception preview ready", () -> button(dialog, "btnIn").isEnabled());
            edt(() -> {
                check(dialog.getTitle().contains("phiếu tiếp nhận PTN-PREVIEW"), "reception dialog title");
                check("In phiếu tiếp nhận".equals(button(dialog, "btnIn").getText()), "reception print button not invoice");
                verifyA4Controls(dialog);
                verifyA4Format(dialog);
                check(pageTotal(dialog) > 1, "long reception paginated in preview");
                check(field(dialog, "banXemTruoc", Printable.class) != null, "reception preview prepared before enabling print");
                check(InHoaDonDialog.class.getSuperclass() == InChungTuDialog.class
                        && InPhieuTiepNhanDialog.class.getSuperclass() == InChungTuDialog.class,
                        "invoice and reception share the same reusable print component");
                button(dialog, "btnTrangSau").doClick(0);
                check(pageIndex(dialog) == 1, "reception next page");
                button(dialog, "btnTrangTruoc").doClick(0);
                int pages = pageTotal(dialog);
                button(dialog, "btnPhongTo").doClick(0);
                check(zoom(dialog) == 125 && pageTotal(dialog) == pages, "reception zoom independent of printing");
                button(dialog, "btnZoomMacDinh").doClick(0);
                text(dialog, "spnSoBan", "1.5");
                check(!button(dialog, "btnIn").isEnabled(), "reception rejects decimal copies");
                text(dialog, "spnSoBan", "2");
                check(button(dialog, "btnIn").isEnabled(), "reception copies correction recovers");
                text(dialog, "spnLeGiay", "2abc");
                check(!button(dialog, "btnIn").isEnabled(), "reception invalid margins block print");
                return null;
            });
            await("invalid reception margin reported", () -> format(dialog) == null);
            edt(() -> { text(dialog, "spnLeGiay", "15"); return null; });
            await("reception margin recovered", () -> button(dialog, "btnIn").isEnabled());
            edt(() -> { combo(dialog, "cmbHuongGiay").setSelectedIndex(1); return null; });
            await("reception landscape ready", () -> button(dialog, "btnIn").isEnabled()
                    && format(dialog).getOrientation() == PageFormat.LANDSCAPE);
            // Several rapid changes must never publish stale orientation/margins/preview.
            edt(() -> {
                verifyA4Format(dialog);
                text(dialog, "spnLeGiay", "30");
                text(dialog, "spnLeGiay", "10");
                combo(dialog, "cmbHuongGiay").setSelectedIndex(0);
                return null;
            });
            await("reception latest config ready", () -> button(dialog, "btnIn").isEnabled()
                    && format(dialog).getOrientation() == PageFormat.PORTRAIT
                    && Math.abs(format(dialog).getImageableX() - 10 * PT_MM) < 0.01);
            edt(() -> { verifyA4Format(dialog); return null; });
            verifyOptionsLayout(dialog);
            capture(dialog, "reception-print-dialog-preview-");
            edt(() -> { button(dialog, "btnIn").doClick(0); return null; });
            await("reception fake print failure recovery", () -> driver.printCalls.get() == 1 && button(dialog, "btnIn").isEnabled());
            driver.assertSafe();
        } finally { edt(() -> { dialog.dispose(); return null; }); }
        Driver noPrinter = new Driver(format -> (PageFormat) format.clone());
        TestDialog offline = openReception(noPrinter, new PrintService[0], html);
        try {
            await("offline reception preview", () -> label(offline, "lblTrangThai").getText().contains("Chưa có máy in"));
            edt(() -> {
                verifyA4Controls(offline);
                verifyA4Format(offline);
                check(!button(offline, "btnIn").isEnabled() && pageTotal(offline) > 1, "offline reception has preview but cannot print");
                button(offline, "btnDong").doClick(0);
                check(!offline.isDisplayable(), "reception cancel closes without printing");
                return null;
            });
            check(noPrinter.jobs.get() == 0, "offline preview does not create printer jobs");
        } finally { edt(() -> { offline.dispose(); return null; }); }
        Driver adjusted = new Driver(format -> {
            PageFormat copy = (PageFormat) format.clone();
            Paper paper = copy.getPaper();
            paper.setImageableArea(15 * PT_MM, 15 * PT_MM,
                    paper.getWidth() - 30 * PT_MM, paper.getHeight() - 30 * PT_MM);
            copy.setPaper(paper);
            return copy;
        });
        String shortHtml = html.replace("Mô tả yêu cầu dài để kiểm tra phân trang. ".repeat(400), "Thay bugi đánh lửa");
        TestDialog shortDialog = openReception(adjusted, services("Reception adjusted margins"), shortHtml);
        try {
            await("reception driver margins applied", () -> button(shortDialog, "btnIn").isEnabled());
            edt(() -> {
                check(Math.abs(format(shortDialog).getImageableX() - 15 * PT_MM) < 0.01,
                        "reception preview matches driver margins");
                check(pageTotal(shortDialog) == 1, "normal reception fits one A4 page");
                check(label(shortDialog, "lblTrangThai").getText().contains("lề thực tế"), "driver-adjusted margins explained");
                return null;
            });
            capture(shortDialog, "reception-print-dialog-short-");
            capture(shortDialog, "reception-print-dialog-sharp-retina-100-", 2);
            PageFormat beforeZoom = edt(() -> format(shortDialog));
            int jobsBeforeZoom = adjusted.jobs.get();
            edt(() -> {
                for (int i = 0; i < 8; i++) button(shortDialog, "btnPhongTo").doClick(0);
                check(zoom(shortDialog) == 300, "reception vector preview reaches 300 percent");
                check(format(shortDialog) == beforeZoom && pageTotal(shortDialog) == 1,
                        "high-DPI preview zoom leaves print format and pagination unchanged");
                return null;
            });
            capture(shortDialog, "reception-print-dialog-sharp-retina-300-", 2);
            check(adjusted.jobs.get() == jobsBeforeZoom, "vector zoom does not revalidate printer or create jobs");
        } finally { edt(() -> { shortDialog.dispose(); return null; }); }
        Driver rejected = new Driver(format -> {
            PageFormat copy = (PageFormat) format.clone();
            Paper paper = copy.getPaper();
            paper.setSize(300, 400);
            copy.setPaper(paper);
            return copy;
        });
        TestDialog unsupported = openReception(rejected, services("Reception unsupported paper"), shortHtml);
        try {
            await("reception unsupported paper rejected", () -> label(unsupported, "lblTrangThai").getText().contains("không nhận đúng"));
            edt(() -> {
                check(!button(unsupported, "btnIn").isEnabled(), "unsupported receipt paper blocks printing");
                check(format(unsupported) != null && pageTotal(unsupported) == 1, "unsupported driver preserves A4 preview");
                return null;
            });
        } finally { edt(() -> { unsupported.dispose(); return null; }); }
        System.out.println("PASS reception preview A4: original layout, background pagination, options, zoom, offline, fake vector print and failure recovery");
    }

    private static TestDialog openReception(Driver driver, PrintService[] services, String html) throws Exception {
        TestDialog dialog = edt(() -> {
            TestDialog created = new TestDialog(html, driver::newJob, () -> {
                driver.offEdt("reception discovery");
                return services;
            });
            WINDOWS.add(created);
            return created;
        });
        SwingUtilities.invokeLater(() -> dialog.setVisible(true));
        await("reception desktop visible", dialog::isShowing);
        return dialog;
    }

    private static HoaDonTomTat invoice() {
        List<DuLieuChiTietHoaDon> rows = new ArrayList<>();
        for (int i = 1; i <= 65; i++) rows.add(new DuLieuChiTietHoaDon("CT-SMOKE-" + i, null,
                "Hạng mục kiểm thử " + i, "Lần", 1, 100_000));
        return new HoaDonTomTat("HD-UI-SMOKE", "SC-SMOKE", null, "Khách kiểm thử", "0900000000",
                "51A-12345", "Xe kiểm thử", "CHINH", "CHO_THANH_TOAN", "NV-SMOKE",
                LocalDateTime.of(2026, 12, 6, 10, 0), "Chỉ kiểm thử, không in vật lý", 6_500_000, rows);
    }

    private static final class TestDialog extends InChungTuDialog {
        private static final long serialVersionUID = 1L;
        private TestDialog(Supplier<PrinterJob> jobs, Supplier<PrintService[]> printers) {
            super(null, "hóa đơn", invoice().maHoaDon(), "Hoa don " + invoice().maHoaDon(),
                    new BanInHoaDon(invoice(), new ThongTinGarage(1, "Garage smoke", "Địa chỉ kiểm thử", "0280000000"), false),
                    jobs, printers);
        }
        private TestDialog(String html, Supplier<PrinterJob> jobs, Supplier<PrintService[]> printers) {
            super(null, "phiếu tiếp nhận", "PTN-PREVIEW", "Phieu tiep nhan PTN-PREVIEW",
                    new BanInPhieuTiepNhan(html), jobs, printers);
        }

    }

    private interface Validation { PageFormat apply(PageFormat format); }
    private interface PrintAction { void run(FakeJob job) throws PrinterException; }

    private static final class Driver {
        private final Validation validation;
        private final PrintAction printAction;
        private final AtomicInteger jobs = new AtomicInteger();
        private final AtomicInteger printCalls = new AtomicInteger();
        private final AtomicInteger cancelCalls = new AtomicInteger();
        private final AtomicReference<Throwable> edtViolation = new AtomicReference<>();
        private Driver(Validation validation) {
            this(validation, job -> { throw new PrinterException("SMOKE injected failure; no physical print"); });
        }
        private Driver(Validation validation, PrintAction printAction) {
            this.validation = validation;
            this.printAction = printAction;
        }
        private PrinterJob newJob() {
            offEdt("job creation");
            jobs.incrementAndGet();
            return new FakeJob(this);
        }
        private void offEdt(String action) {
            if (SwingUtilities.isEventDispatchThread()) edtViolation.compareAndSet(null, new AssertionError(action + " on EDT"));
        }
        private void assertSafe() {
            check(edtViolation.get() == null, "driver/discovery/validation/print never run on EDT");
        }
    }

    /** Never delegates to PrinterJob.getPrinterJob(), lookupPrintServices(), native dialogs or native printing. */
    private static final class FakeJob extends PrinterJob {
        private final Driver driver;
        private PrintService service;
        private Pageable document;
        private int copies = 1;
        private String name = "";
        private volatile boolean cancelled;
        private FakeJob(Driver driver) { this.driver = driver; }
        @Override public void setPrintService(PrintService value) { driver.offEdt("setPrintService"); service = value; }
        @Override public PrintService getPrintService() { return service; }
        @Override public PageFormat validatePage(PageFormat format) { driver.offEdt("validatePage"); return driver.validation.apply(format); }
        @Override public void setPrintable(Printable value) { throw new AssertionError("expected pageable path"); }
        @Override public void setPrintable(Printable value, PageFormat format) { throw new AssertionError("expected pageable path"); }
        @Override public void setPageable(Pageable value) { document = value; }
        @Override public boolean printDialog() { throw new AssertionError("system print dialog forbidden"); }
        @Override public PageFormat pageDialog(PageFormat format) { throw new AssertionError("system page dialog forbidden"); }
        @Override public PageFormat defaultPage(PageFormat format) { return (PageFormat) format.clone(); }
        @Override public void print() throws PrinterException {
            driver.offEdt("print");
            driver.printCalls.incrementAndGet();
            if (document == null || document.getNumberOfPages() < 1) throw new AssertionError("missing print document");
            driver.printAction.run(this);
        }
        @Override public void setCopies(int value) { copies = value; }
        @Override public int getCopies() { return copies; }
        @Override public String getUserName() { return "smoke"; }
        @Override public void setJobName(String value) { name = value; }
        @Override public String getJobName() { return name; }
        @Override public void cancel() { driver.offEdt("cancel"); driver.cancelCalls.incrementAndGet(); cancelled = true; }
        @Override public boolean isCancelled() { return cancelled; }
    }

    private static PrintService[] services(String name) {
        PrintService service = (PrintService) Proxy.newProxyInstance(InvoicePrintDialogSmoke.class.getClassLoader(),
                new Class<?>[] {PrintService.class}, (proxy, method, args) -> {
                    if ("getName".equals(method.getName()) || "toString".equals(method.getName())) return name;
                    if ("equals".equals(method.getName())) return proxy == args[0];
                    if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
                    throw new AssertionError("Unexpected PrintService API: " + method.getName());
                });
        return new PrintService[] {service};
    }

    private static void capture(TestDialog dialog, String prefix) throws Exception {
        capture(dialog, prefix, 1);
    }

    private static void capture(TestDialog dialog, String prefix, int scale) throws Exception {
        BufferedImage image = edt(() -> {
            BufferedImage result = new BufferedImage(dialog.getContentPane().getWidth() * scale,
                    dialog.getContentPane().getHeight() * scale, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = result.createGraphics();
            try { graphics.scale(scale, scale); dialog.getContentPane().printAll(graphics); } finally { graphics.dispose(); }
            return result;
        });
        Path png = Files.createTempFile(prefix, ".png");
        ImageIO.write(image, "png", png.toFile());
        check(Files.size(png) > 1000, "contentPane screenshot captured");
        System.out.println("PNG: " + png);
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) throw new AssertionError("test helper must be called outside EDT");
        AtomicReference<T> value = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try { value.set(action.call()); } catch (Throwable failure) { error.set(failure); }
        });
        if (error.get() != null) throw new AssertionError("EDT assertion failed", error.get());
        return value.get();
    }

    private static void await(String message, BooleanSupplier condition) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) throw new AssertionError("polling on EDT forbidden");
        long until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(TIMEOUT_MS);
        do {
            if (ASYNC_FAILURE.get() != null) throw new AssertionError("asynchronous failure", ASYNC_FAILURE.get());
            if (edt(condition::getAsBoolean)) return;
            Thread.sleep(25);
        } while (System.nanoTime() < until);
        throw new AssertionError("Timed out: " + message);
    }

    private static <T> T field(TestDialog dialog, String name, Class<T> type) {
        if (!SwingUtilities.isEventDispatchThread()) throw new AssertionError("Swing reads must be on EDT");
        try {
            Field field = InChungTuDialog.class.getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(dialog));
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static JButton button(TestDialog dialog, String name) { return field(dialog, name, JButton.class); }
    private static JComboBox<?> combo(TestDialog dialog, String name) { return field(dialog, name, JComboBox.class); }
    private static JLabel label(TestDialog dialog, String name) { return field(dialog, name, JLabel.class); }
    private static JSpinner spinner(TestDialog dialog, String name) { return field(dialog, name, JSpinner.class); }
    private static PageFormat format(TestDialog dialog) { return field(dialog, "dinhDangTrang", PageFormat.class); }
    private static void verifyA4Format(TestDialog dialog) {
        PageFormat format = format(dialog);
        check(format != null, "A4 preview format exists");
        Paper paper = format.getPaper();
        check(Math.abs(paper.getWidth() - 210 * PT_MM) < 0.01
                && Math.abs(paper.getHeight() - 297 * PT_MM) < 0.01, "physical Paper remains true 210 x 297 mm A4");
        boolean landscape = format.getOrientation() == PageFormat.LANDSCAPE;
        check(Math.abs(format.getWidth() - (landscape ? 297 : 210) * PT_MM) < 0.01
                && Math.abs(format.getHeight() - (landscape ? 210 : 297) * PT_MM) < 0.01,
                "A4 page dimensions match selected orientation");
    }

    private static void verifyA4Controls(TestDialog dialog) {
        List<JComboBox<?>> combos = new ArrayList<>();
        collectA4Controls(dialog.getContentPane(), combos);
        check(combos.size() == 2 && combos.contains(combo(dialog, "cmbMayIn"))
                && combos.contains(combo(dialog, "cmbHuongGiay")),
                "component tree contains only printer and orientation combo boxes, no paper selector");
    }

    private static void collectA4Controls(Component component, List<JComboBox<?>> combos) {
        if (component instanceof JLabel label) {
            check(label.getText() == null || !label.getText().contains("Khổ giấy"),
                    "component tree has no Khổ giấy label");
        }
        if (component instanceof JComboBox<?> combo) combos.add(combo);
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) collectA4Controls(child, combos);
        }
    }
    private static void text(TestDialog dialog, String name, String value) {
        ((JSpinner.DefaultEditor) spinner(dialog, name).getEditor()).getTextField().setText(value);
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        assertions++;
    }
}