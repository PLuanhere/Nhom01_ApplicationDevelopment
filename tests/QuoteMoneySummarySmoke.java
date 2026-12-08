import dao.BaoGiaDAO;
import dao.PhatSinhDAO;
import entity.BaoGia;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.HoSoPhatSinh;
import entity.KhachHang;
import entity.KyNang;
import entity.PhieuSuaChua;
import entity.PhieuTiepNhan;
import entity.PhuTung;
import entity.VatTuPhatSinh;
import entity.Xe;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.BaoGiaPanel;
import ui.screen.kiemtra.GiaoDienBaoGia;
import ui.screen.kiemtra.GiaoDienBaoGia.TongTien;

/** Java 17; real Swing panel on EDT, fake DAOs, no JDBC, no writes.
 * Run: java -cp "<classes>:lib/*" QuoteMoneySummarySmoke [--desktop outputdir]
 * Desktop uses actual showing components; run serially with other GUI tests.
 */
public final class QuoteMoneySummarySmoke {
    private static final List<String> LABELS = List.of("lblPhamViTong", "lblTruocThue", "lblVAT",
            "lblTieuDeTong", "lblTong", "lblGhiChuTong");
    private static int assertions;

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length == 2 && "--desktop".equals(args[0]);
        if (args.length != 0 && !desktop) throw new IllegalArgumentException(
                "Usage: QuoteMoneySummarySmoke [--desktop outputdir]");
        if (!desktop) System.setProperty("java.awt.headless", "true");
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                ThemeFlatLaf.caiDat();
                verifyAggregation();
                verifyQuoteScopesAndFilters();
                verifyQuantityAndAtomicity();
                verifySupplement();
                if (desktop) verifyDesktop(Path.of(args[1]));
            } catch (Throwable ex) { failure.set(ex); }
        });
        if (failure.get() != null) throw new AssertionError(failure.get());
        System.out.println("PASS QuoteMoneySummarySmoke: " + assertions + " assertions; desktop="
                + desktop + "; Swing EDT, fake DAOs, no DB");
        if (!desktop) System.out.println("NOT_RUN desktop screenshots (use --desktop outputdir)");
    }

    private static void verifyAggregation() throws Exception {
        check(TongTien.class.isRecord(), "Shared typed money summary is a record");
        check(GiaoDienBaoGia.tinhTongTien(List.of()).equals(new TongTien(0, 0, 0)), "Empty aggregation");
        TestPanel p = quote();
        TongTien expected = oracle(rows(p));
        check(expected.equals(new TongTien(101 + 29321 + 35, 8 + 2932 + 18, 109 + 32253 + 53)),
                "Independent HALF_UP per-row fixture, 0/8.25/10/50% including fractional quantities");
        check(GiaoDienBaoGia.tinhTongTien(rows(p)).equals(expected), "Typed aggregation equals independent integer oracle");
        check(GiaoDienBaoGia.tongTien(rows(p)).equals("Trước thuế: " + GiaoDienBaoGia.tien(expected.truocThue())
                + " · VAT: " + GiaoDienBaoGia.tien(expected.vat()) + " · Tổng: " + GiaoDienBaoGia.tien(expected.tong())),
                "Legacy tongTien string remains byte-for-byte compatible");
        check(GiaoDienBaoGia.tinhTongTien(List.of(new GetterRow(7, 3, 42))).equals(new TongTien(7, 3, 42)),
                "Summary consumes entity getters independently, never reconstructs money/formulas");
        ChiTietBaoGia fullTax = row("FULL-TAX", service("FULL-TAX"), null, .5, 101, 100000, true);
        check(GiaoDienBaoGia.tinhTongTien(List.of(fullTax)).equals(new TongTien(51, 51, 102)),
                "100% VAT and half-dong net rounding retain entity arithmetic");
        for (int index = 0; index < 3; index++) {
            long[] first = {0, 0, 0}, second = {0, 0, 0};
            first[index] = Long.MAX_VALUE; second[index] = 1;
            List<ChiTietBaoGia> overflow = List.of(new GetterRow(first[0], first[1], first[2]),
                    new GetterRow(second[0], second[1], second[2]));
            rejectsOverflow(() -> GiaoDienBaoGia.tinhTongTien(overflow), "Typed sum checks overflow component " + index);
            rejectsOverflow(() -> GiaoDienBaoGia.tongTien(overflow), "Legacy delegate checks overflow component " + index);
        }
        ChiTietBaoGia max = row("MAX", service("MAX"), null, 1, Long.MAX_VALUE, 0, true);
        check(GiaoDienBaoGia.tinhTongTien(List.of(max)).equals(new TongTien(Long.MAX_VALUE, 0, Long.MAX_VALUE)),
                "Long.MAX_VALUE exact money without overflow or floating-point precision loss");
        rejectsOverflow(() -> GiaoDienBaoGia.tinhTongTien(List.of(max, max)), "Real entity document overflow");
    }

    private static void verifyQuoteScopesAndFilters() throws Exception {
        TestPanel p = quote();
        summary(p, oracle(rows(p)), "Báo giá", "TỔNG CỘNG", "Đã gồm VAT");
        style(p);
        String before = visibleSummary(p), duration = manual(p).getText(), reference = label(p, "lblTongThoiGianDichVu").getText();
        List<Snapshot> snapshots = snapshots(p);
        List<ChiTietBaoGia> identities = List.copyOf(rows(p));
        for (String filter : List.of("A", "NO-MATCH", "")) {
            search(p).setText(filter);
            check(before.equals(visibleSummary(p)), "Quote filtering preserves ALL monetary rows: " + filter);
        }
        group(p).setSelectedItem("Nhóm A"); search(p).setText("B");
        check(table(p).getRowCount() == 0 && before.equals(visibleSummary(p)), "Search/group can hide every row without changing total");
        for (ChiTietBaoGia r : rows(p)) {
            if (r.getDichVu() != null) { r.getDichVu().setDonGia(999999); r.getDichVu().setThueSuatVAT(0); }
            if (r.getPhuTung() != null) { r.getPhuTung().setGiaBan(888888); r.getPhuTung().setThueSuatVAT(100000); }
        }
        call(p, "veDong");
        check(before.equals(visibleSummary(p)) && snapshots.equals(snapshots(p)), "Catalog money/VAT changes never rewrite quote snapshots");
        for (int i = 0; i < identities.size(); i++) check(identities.get(i) == rows(p).get(i), "Summary preserves row identity " + i);
        check(duration.equals(manual(p).getText()) && reference.equals(label(p, "lblTongThoiGianDichVu").getText())
                && !(Boolean) get(p, "coThayDoi"), "Display/filter/catalog money never changes saved/manual time/reference/dirty state");

        BaoGia saved = new BaoGia(); saved.setTrangThai("CHO_KHACH_DUYET");
        set(p, "daDoc", saved); set(p, "dangNhapGia", false);
        chosen(p).clear(); chosen(p).add("A"); chosen(p).add("B-M"); call(p, "doiCheDo");
        summary(p, oracle(rows(p).stream().filter(r -> chosenUnchecked(p).contains(r.getMaChiTiet())).toList()),
                "Khách duyệt", "TỔNG KHÁCH DUYỆT", "Đã gồm VAT");
        check(!rows(p).get(3).isDaChon(), "Approval set intentionally differs from persisted row chosen flag");
        check(snapshots.equals(snapshots(p)), "Partial approval display does not mutate persisted chosen flags or money");
        chosen(p).clear(); call(p, "capNhatTong");
        summary(p, new TongTien(0, 0, 0), "Khách duyệt", "TỔNG KHÁCH DUYỆT", "Đã gồm VAT");
        chosen(p).addAll(rows(p).stream().map(ChiTietBaoGia::getMaChiTiet).toList()); call(p, "capNhatTong");
        summary(p, oracle(rows(p)), "Khách duyệt", "TỔNG KHÁCH DUYỆT", "Đã gồm VAT");
        TestPanel empty = fixture(); call(empty, "veDong");
        summary(empty, new TongTien(0, 0, 0), "Báo giá", "TỔNG CỘNG", "Đã gồm VAT");
    }

    private static void verifyQuantityAndAtomicity() throws Exception {
        TestPanel p = quote(); search(p).setText("A");
        JTable table = table(p);
        check(table.editCellAt(0, table.convertColumnIndexToView(4)), "Real quantity editor under active filter");
        text((Container) table.getEditorComponent()).setText("2");
        check(table.getCellEditor().stopCellEditing(), "Real changed quantity commits");
        check(rows(p).get(0).getSoLuong() == 2 && manual(p).getText().equals("60"),
                "Changed quantity preserves existing auto-time behavior, including hidden service");
        summary(p, oracle(rows(p)), "Báo giá", "TỔNG CỘNG", "Đã gồm VAT");
        TestPanel limit = fixture();
        rows(limit).add(row("LIMIT-A", service("LIMIT-A"), null, 1, Long.MAX_VALUE / 3, 0, true));
        rows(limit).add(row("LIMIT-B", service("LIMIT-B"), null, 1, Long.MAX_VALUE / 2, 0, true));
        call(limit, "veDong"); set(limit, "coThayDoi", false); search(limit).setText("LIMIT-A");
        String before = visibleSummary(limit), time = manual(limit).getText(); List<Snapshot> old = snapshots(limit);
        JTable t = table(limit); check(t.editCellAt(0, t.convertColumnIndexToView(4)), "Open overflow quantity editor");
        JTextField input = text((Container) t.getEditorComponent()); input.setText("2");
        check(!t.getCellEditor().stopCellEditing(), "Full monetary sum overflow blocks edit");
        check(old.equals(snapshots(limit)) && before.equals(visibleSummary(limit)) && time.equals(manual(limit).getText())
                && !(Boolean) get(limit, "coThayDoi") && input.getText().equals("2"),
                "Overflow preserves all summary labels/draft/manual/dirty state and invalid input atomically");
        t.getCellEditor().cancelCellEditing();
    }

    private static void verifySupplement() throws Exception {
        DichVu service = service("PS"); PhuTung part = part("PS-M");
        TestPanel edit = fixture(); loadSupplement(edit, supplement(service, part, "CHO_KHACH_DUYET", true));
        summary(edit, oracle(rows(edit)), "Dự tính phát sinh", "TỔNG CỘNG", "VAT theo danh mục hiện tại");
        String original = visibleSummary(edit); List<Snapshot> old = snapshots(edit);
        Method confirm = BaoGiaPanel.class.getDeclaredMethod("chotPhatSinh", boolean.class); confirm.setAccessible(true);
        invoke(confirm, edit, false);
        HoSoPhatSinh savedProposal = (HoSoPhatSinh) get(edit, "phatSinhDangMo");
        check(edit.confirmation != null && edit.confirmation.contains("giá phát sinh đã lưu chưa VAT: "
                + GiaoDienBaoGia.tien(savedProposal.tongTien()))
                && edit.confirmation.contains("Dự tính theo VAT danh mục hiện tại · " + GiaoDienBaoGia.tongTien(rows(edit)))
                && edit.confirmation.contains("VAT hóa đơn được rà soát độc lập khi lập."),
                "Actual PS confirm retains saved pre-VAT amount, complete net/VAT/gross estimate and independent invoice VAT");
        check(original.equals(visibleSummary(edit)) && old.equals(snapshots(edit)) && manual(edit).getText().equals("19")
                && !(Boolean) get(edit, "coThayDoi"), "Cancelled PS confirmation preserves entire summary/snapshots/manual/dirty state");
        search(edit).setText("NO-MATCH");
        check(original.equals(visibleSummary(edit)) && table(edit).getRowCount() == 0, "PSedit includes hidden labor and material rows");
        check(!plain(label(edit, "lblGhiChuTong").getText()).contains("Đã gồm VAT"), "PSedit never claims saved VAT snapshot");
        service.setThueSuatVAT(10000); part.setThueSuatVAT(0); service.setDonGia(999999); part.setGiaBan(999999);
        call(edit, "veDong");
        check(original.equals(visibleSummary(edit)) && old.equals(snapshots(edit)), "Open draft keeps row snapshots on catalog change/redraw");
        TestPanel reopened = fixture(); loadSupplement(reopened, supplement(service, part, "CHO_KHACH_DUYET", true));
        summary(reopened, oracle(rows(reopened)), "Dự tính phát sinh", "TỔNG CỘNG", "VAT theo danh mục hiện tại");
        check(!original.equals(visibleSummary(reopened)) && rows(reopened).get(0).getDonGia() == 101,
                "Reload PS estimate takes current catalog VAT, not catalog price or historical VAT snapshot");
        for (String status : List.of("DA_DONG_Y", "TU_CHOI")) {
            for (boolean linked : new boolean[] {true, false}) {
                HoSoPhatSinh ps = supplement(service, part, status, linked);
                TestPanel view = fixture(); loadSupplement(view, ps); historical(view, ps.tongTien());
                check(manual(view).getText().equals("19") && !manual(view).isEditable(), "Historical saved/manual duration remains19");
                String saved = visibleSummary(view); service.setThueSuatVAT(100000); part.setThueSuatVAT(100000);
                search(view).setText("NO-MATCH"); call(view, "capNhatTong");
                check(saved.equals(visibleSummary(view)), "Historical summary independent from current catalog VAT and filters");
                // Poison getters prove the historical summary NEVER estimates VAT, including when rows are unusable.
                rows(view).clear(); rows(view).add(new GetterRow(0, 0, 0) {
                    @Override public long getTienTruocThue() { throw new AssertionError("Historical net must not be estimated"); }
                    @Override public long getTienVAT() { throw new AssertionError("Historical VAT must not be estimated"); }
                    @Override public long getThanhTien() { throw new AssertionError("Historical total must come from HoSoPhatSinh"); }
                });
                call(view, "capNhatTong"); historical(view, ps.tongTien());
            }
        }
    }

    private static void summary(TestPanel p, TongTien expected, String scope, String title, String note) throws Exception {
        check(label(p, "lblTong").getText().equals(GiaoDienBaoGia.tien(expected.tong())), "Amount ONLY, exact formatted gross");
        check(label(p, "lblTong").getAccessibleContext().getAccessibleName().contains(GiaoDienBaoGia.tien(expected.tong())),
                "Accessible total name includes exact current formatted amount");
        check(label(p, "lblTruocThue").getText().equals("Trước thuế: " + GiaoDienBaoGia.tien(expected.truocThue()))
                && label(p, "lblTruocThue").isVisible(), "Visible exact net breakdown");
        check(label(p, "lblVAT").getText().equals("Tiền VAT: " + GiaoDienBaoGia.tien(expected.vat()))
                && label(p, "lblVAT").isVisible(), "Visible exact VAT breakdown");
        check(label(p, "lblPhamViTong").getText().equals(scope) && label(p, "lblPhamViTong").isVisible(), "Scope: " + scope);
        check(label(p, "lblTieuDeTong").getText().equals(title), "Title: " + title);
        check(plain(label(p, "lblGhiChuTong").getText()).equals(note), "Note: " + note);
    }

    private static void historical(TestPanel p, long amount) throws Exception {
        check(label(p, "lblTong").getText().equals(GiaoDienBaoGia.tien(amount)), "Historical amount equals saved HoSoPhatSinh.tongTien only");
        check(label(p, "lblTong").getAccessibleContext().getAccessibleName().contains("chưa VAT: " + GiaoDienBaoGia.tien(amount)),
                "Historical accessible name includes saved amount and pre-VAT context");
        check(!label(p, "lblTruocThue").isVisible() && !label(p, "lblVAT").isVisible(), "Historical net/VAT labels hidden, not estimated");
        check(label(p, "lblPhamViTong").getText().equals("Phát sinh đã lưu") && label(p, "lblPhamViTong").isVisible()
                && label(p, "lblPhamViTong").getParent().isVisible(), "Historical context and left parent remain visible");
        check(label(p, "lblTieuDeTong").getText().equals("TỔNG ĐÃ LƯU (CHƯA VAT)"), "Historical heading explicitly pre-VAT");
        check(plain(label(p, "lblGhiChuTong").getText()).equals("Không có snapshot VAT; hóa đơn chốt VAT độc lập."), "Historical caveat complete, no VAT-included claim");
    }

    private static void style(TestPanel p) throws Exception {
        JLabel amount = label(p, "lblTong");
        check(amount.getFont().getSize() == 24 && amount.getFont().isBold(), "Amount 24pt bold");
        check(amount.getForeground().equals(ThemeFlatLaf.MAU_CHINH), "Amount primary green");
        check(amount.getHorizontalAlignment() == SwingConstants.RIGHT, "Amount explicitly right aligned");
        for (String name : List.of("lblTruocThue", "lblVAT")) check(label(p, name).getFont().getSize() < 24,
                "Breakdown smaller than total: " + name);
        check(get(p, "pnlTongTien") instanceof TheBoGocPanel, "Rounded summary card");
        TheBoGocPanel card = (TheBoGocPanel) get(p, "pnlTongTien");
        check(card.getMauNenBoGoc().equals(ThemeFlatLaf.MAU_CHINH_NHE)
                && get(card, "mauVien").equals(ThemeFlatLaf.MAU_CHINH_VIEN), "Light green fill and matching green border");
    }

    private static void verifyDesktop(Path output) throws Exception {
        Files.createDirectories(output);
        TestPanel normal = quote(), partial = quote(), empty = fixture(), max = fixture(), psEdit = fixture(), psView = fixture();
        BaoGia saved = new BaoGia(); saved.setTrangThai("CHO_KHACH_DUYET");
        set(partial, "daDoc", saved); set(partial, "dangNhapGia", false); chosen(partial).add("A"); call(partial, "doiCheDo");
        rows(max).add(row("LONG-MAX", service("LONG-MAX"), null, 1, Long.MAX_VALUE, 0, true)); call(max, "veDong");
        loadSupplement(psEdit, supplement(service("PS-DESKTOP"), part("PS-DESKTOP-M"), "CHO_KHACH_DUYET", true));
        loadSupplement(psView, supplement(service("PS-DESKTOP"), part("PS-DESKTOP-M"), "DA_DONG_Y", true));
        JFrame frame = new JFrame("Báo giá — tổng tiền (DAO giả, không DB)");
        try {
            List<TestPanel> panels = List.of(normal, partial, empty, max, psEdit, psView);
            List<String> names = List.of("quote", "partial", "empty", "longmax", "psedit", "psview");
            for (int i = 0; i < panels.size(); i++) {
                TestPanel p = panels.get(i); frame.setContentPane(p);
                for (int height : new int[] {700, 660}) for (int width : new int[] {1012, 1172, 1396}) {
                    p.setPreferredSize(new Dimension(width, height)); frame.pack(); frame.setVisible(true); layout(p);
                    check(p.getWidth() == width && p.getHeight() == height, "Actual content dimensions " + width + "x" + height);
                    style(p); verifyVisibleGeometry(p);
                    screenshot(p, output.resolve("quote-money-" + names.get(i) + "-content-" + width + "x" + height + ".png"));
                }
            }
        } finally { frame.dispose(); }
    }

    private static void verifyVisibleGeometry(TestPanel p) throws Exception {
        JPanel card = (JPanel) get(p, "pnlTongTien"); check(card.isShowing(), "Money card really showing (not merely visible flag)");
        insideAncestors(card, p);
        for (String name : LABELS) {
            JLabel l = label(p, name);
            if (!l.isVisible()) { check(!l.isShowing(), "Hidden historical label not showing: " + name); continue; }
            check(l.isShowing(), "Label actually showing: " + name); insideAncestors(l, p);
            Insets insets = l.getInsets(); int w = l.getWidth() - insets.left - insets.right, h = l.getHeight() - insets.top - insets.bottom;
            View html = (View) l.getClientProperty(BasicHTML.propertyKey);
            if (html != null) {
                html.setSize(w, 0);
                check(html.getMinimumSpan(View.X_AXIS) <= w && html.getPreferredSpan(View.Y_AXIS) <= h + 1,
                        "Complete wrapped note fits width AND height: " + name + " actual=" + w + "x" + h);
            } else {
                check(l.getFontMetrics(l.getFont()).stringWidth(l.getText()) <= w
                        && l.getFontMetrics(l.getFont()).getHeight() <= h,
                        "Text no clipping/ellipsis: " + name + " at " + p.getWidth() + "x" + p.getHeight());
            }
        }
        Rectangle amount = bounds(label(p, "lblTong"), card), left = bounds(label(p, "lblPhamViTong"), card);
        check(left.x + left.width <= amount.x && amount.x + amount.width == card.getWidth() - card.getInsets().right,
                "Left breakdown separated from right total; total anchored to inner right edge");
        for (String name : List.of("lblTongThoiGianDichVu", "lblThoiGianQuyetDinh", "lblGhiChuThoiGian")) {
            JLabel label = label(p, name); check(label.isShowing(), "Time context remains showing: " + name); insideAncestors(label, p);
            check(label.getWidth() >= label.getPreferredSize().width && label.getHeight() >= label.getPreferredSize().height,
                    "Time context unclipped after footer change: " + name);
        }
    }

    private static void insideAncestors(Component c, Container root) {
        check(c.getWidth() > 0 && c.getHeight() > 0, "Positive visible component size");
        for (Container parent = c.getParent(); parent != null; parent = parent.getParent()) {
            Rectangle r = bounds(c, parent); Insets i = parent.getInsets();
            check(r.x >= i.left && r.y >= i.top && r.x + r.width <= parent.getWidth() - i.right
                    && r.y + r.height <= parent.getHeight() - i.bottom,
                    "No ancestor clips " + c.getClass().getSimpleName() + " in " + parent.getClass().getSimpleName() + ": " + r);
            if (parent == root) return;
        }
        throw new AssertionError("Component not under test root");
    }

    private static TestPanel fixture() throws Exception {
        check(SwingUtilities.isEventDispatchThread(), "Fixture on EDT");
        TestPanel p = new TestPanel(); set(p, "dangNhapGia", true); manual(p).setText("137"); call(p, "doiCheDo");
        JPanel cards = (JPanel) get(p, "pnlThe"); ((CardLayout) cards.getLayout()).show(cards, "CT");
        p.setSize(1012, 700); layout(p); set(p, "coThayDoi", false); return p;
    }
    private static TestPanel quote() throws Exception {
        TestPanel p = fixture(); DichVu a = service("A"), b = service("B");
        rows(p).add(row("A", a, null, 1, 101, 8250, true));
        rows(p).add(row("A-M", a, part("A-M"), 1.25, 23457, 10000, false));
        rows(p).add(row("B", b, null, 1, 0, 0, true));
        rows(p).add(row("B-M", b, part("B-M"), .5, 70, 50000, false));
        call(p, "veDong"); set(p, "coThayDoi", false); return p;
    }
    private static DichVu service(String code) {
        return new DichVu(code, "Dịch vụ " + code, code.contains("B") ? "Nhóm B" : "Nhóm A", new KyNang("KN-MONEY", "Máy", ""),
                "lít", 9999, 20, "", true, 8250);
    }
    private static PhuTung part(String code) {
        PhuTung p = new PhuTung(code, "Vật tư " + code, "Phụ tùng", "Fixture", "lít", 0, 9999, 100, 0, 0, "", true);
        p.setThueSuatVAT(10000); return p;
    }
    private static ChiTietBaoGia row(String id, DichVu service, PhuTung part, double quantity, long price, long vat, boolean chosen) {
        return new ChiTietBaoGia(id, null, service, part, "Snapshot " + id, "lít", quantity, price, chosen, vat);
    }
    private static HoSoPhatSinh supplement(DichVu service, PhuTung part, String status, boolean linked) {
        KhachHang customer = new KhachHang("KH-MONEY", "Khách kiểm thử", "0901234567");
        Xe car = new Xe("XE-MONEY", customer, "51A-12345", "Toyota", "Vios");
        LocalDateTime now = LocalDateTime.of(2026, 1, 2, 3, 4);
        PhieuTiepNhan ticket = new PhieuTiepNhan("PTN-MONEY", customer, car, "Kiểm tra", now, now.plusHours(2), null, false, true, false);
        PhieuSuaChua work = new PhieuSuaChua(); work.setMaPhieuSC("PSC-MONEY"); work.setPhieuTiepNhan(ticket);
        return new HoSoPhatSinh("PS-MONEY", work, "Kiểm thử tổng tiền", "Dịch vụ và vật tư", service, part,
                1.25, 101, 23457, 19, status, now, 777777, linked, "",
                List.of(new VatTuPhatSinh(part, 1.25, 23457)));
    }
    private static void loadSupplement(TestPanel p, HoSoPhatSinh ps) throws Exception {
        Method m = BaoGiaPanel.class.getDeclaredMethod("napPhatSinh", HoSoPhatSinh.class); m.setAccessible(true); invoke(m, p, ps);
    }

    private static class GetterRow extends ChiTietBaoGia {
        private final long net, tax, gross;
        GetterRow(long net, long tax, long gross) { super("GETTER", null, service("GETTER"), null, "Getter sentinel", "lít", 1, 0, true, 0); this.net = net; this.tax = tax; this.gross = gross; }
        @Override public long getTienTruocThue() { return net; }
        @Override public long getTienVAT() { return tax; }
        @Override public long getThanhTien() { return gross; }
    }
    private static final class TestPanel extends BaoGiaPanel {
        private static final long serialVersionUID = 1L;
        final List<String> messages = new ArrayList<>();
        String confirmation;
        TestPanel() { super(() -> { throw new AssertionError("No save expected"); }, new FakeQuote(), new FakeSupplement()); }
        @Override protected void thongBao(String message) { messages.add(message); }
        @Override protected boolean xacNhanPhatSinh(String prompt) { confirmation = prompt; return false; }
    }
    private static final class FakeQuote extends BaoGiaDAO {
        @Override public List<entity.PhanCongDichVu> layPhanCongBaoGia(String id) { return List.of(); }
        @Override public List<entity.PhanCongDichVu> layPhanCongPhatSinh(String id) { return List.of(); }
        @Override public List<DichVu> layDichVu() { check(SwingUtilities.isEventDispatchThread(), "Fake catalog on EDT"); return List.of(); }
        @Override public int demCanCu(String q) { throw new AssertionError("Unexpected database load"); }
        @Override public int demBaoGia(String q) { throw new AssertionError("Unexpected database load"); }
        @Override public List<BaoGia> timKiem(String q, int page) { throw new AssertionError("Unexpected database load"); }
    }
    private static final class FakeSupplement extends PhatSinhDAO {
        @Override public String thongTinXuLy(String id) { check(SwingUtilities.isEventDispatchThread(), "Fake PS read on EDT"); return "Dữ liệu giả, không DB"; }
        @Override public String quyetDinh(HoSoPhatSinh previous, boolean agreed, String feedback) {
            throw new AssertionError("Cancelled confirmation must never write database");
        }
    }
    private record Snapshot(String id, String name, String unit, double qty, long price, long rate, boolean chosen, long net, long vat, long gross) { }
    private static List<Snapshot> snapshots(TestPanel p) throws Exception {
        return rows(p).stream().map(r -> new Snapshot(r.getMaChiTiet(), r.getTenHangMuc(), r.getDonViTinh(), r.getSoLuong(),
                r.getDonGia(), r.getThueSuatVAT(), r.isDaChon(), r.getTienTruocThue(), r.getTienVAT(), r.getThanhTien())).toList();
    }
    /** Independent integer oracle deliberately outside production monetary helper. */
    private static TongTien oracle(List<ChiTietBaoGia> rows) {
        BigInteger net = BigInteger.ZERO, tax = BigInteger.ZERO, gross = BigInteger.ZERO;
        for (ChiTietBaoGia r : rows) {
            BigInteger qty = BigInteger.valueOf(Math.round(r.getSoLuong() * 100));
            BigInteger n = qty.multiply(BigInteger.valueOf(r.getDonGia())).add(BigInteger.valueOf(50)).divide(BigInteger.valueOf(100));
            BigInteger v = n.multiply(BigInteger.valueOf(r.getThueSuatVAT())).add(BigInteger.valueOf(50000)).divide(BigInteger.valueOf(100000));
            net = net.add(n); tax = tax.add(v); gross = gross.add(n).add(v);
        }
        return new TongTien(net.longValueExact(), tax.longValueExact(), gross.longValueExact());
    }
    private static String plain(String text) { return text.replaceAll("(?i)<br\\s*/?>", " ").replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim(); }
    private static String visibleSummary(Object p) throws Exception {
        StringBuilder out = new StringBuilder();
        for (String name : LABELS) { JLabel l = label(p, name); if (l.isVisible()) out.append(name).append('=').append(l.getText()).append('\n'); }
        return out.toString();
    }
    private static void screenshot(Component p, Path file) throws Exception {
        BufferedImage image = new BufferedImage(p.getWidth(), p.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics(); try { p.printAll(g); } finally { g.dispose(); }
        check(ImageIO.write(image, "png", file.toFile()), "Write screenshot " + file.getFileName());
    }
    private static Rectangle bounds(Component c, Container parent) { return SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), parent); }
    @SuppressWarnings("unchecked") private static List<ChiTietBaoGia> rows(Object p) throws Exception { return (List<ChiTietBaoGia>) get(p, "cacDong"); }
    @SuppressWarnings("unchecked") private static Set<String> chosen(Object p) throws Exception { return (Set<String>) get(p, "duocChon"); }
    private static Set<String> chosenUnchecked(Object p) { try { return chosen(p); } catch (Exception ex) { throw new AssertionError(ex); } }
    private static JTable table(Object p) throws Exception { return (JTable) get(p, "tblDong"); }
    private static JTextField search(Object p) throws Exception { return (JTextField) get(p, "txtTimDichVu"); }
    private static JTextField manual(Object p) throws Exception { return (JTextField) get(p, "txtThoiGian"); }
    private static JComboBox<?> group(Object p) throws Exception { return (JComboBox<?>) get(p, "cmbNhomDichVu"); }
    private static JLabel label(Object p, String name) throws Exception { return (JLabel) get(p, name); }
    private static Object get(Object target, String name) throws Exception { return field(target, name).get(target); }
    private static void set(Object target, String name, Object value) throws Exception { field(target, name).set(target, value); }
    private static Field field(Object target, String name) throws Exception {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f; }
            catch (NoSuchFieldException ex) { if (c.getSuperclass() == null) throw ex; }
        }
        throw new NoSuchFieldException(name);
    }
    private static void call(Object p, String name) throws Exception {
        Method m = BaoGiaPanel.class.getDeclaredMethod(name); m.setAccessible(true); invoke(m, p);
    }
    private static void invoke(Method m, Object p, Object... args) throws Exception {
        try { m.invoke(p, args); } catch (InvocationTargetException ex) { throw new AssertionError("Panel method " + m.getName(), ex.getCause()); }
    }
    private static JTextField text(Container root) {
        if (root instanceof JTextField t) return t;
        for (Component c : root.getComponents()) if (c instanceof Container nested) { JTextField t = text(nested); if (t != null) return t; }
        return null;
    }
    private static void layout(Container root) { root.doLayout(); for (Component c : root.getComponents()) if (c instanceof Container nested) layout(nested); }
    private static void rejectsOverflow(Runnable action, String message) {
        try { action.run(); throw new AssertionError("Expected ArithmeticException: " + message); }
        catch (ArithmeticException expected) { check(true, message); }
    }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}