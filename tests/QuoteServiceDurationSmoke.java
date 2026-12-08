import dao.BaoGiaDAO;
import dao.PhatSinhDAO;
import entity.BaoCaoKiemTra;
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
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import ui.component.ThemeFlatLaf;
import ui.screen.kiemtra.BaoGiaPanel;

/** Real quotation panel, fake persistence, no JDBC. Java 17, no additional libraries.
 * Run: java -cp "<classes>:lib/*" QuoteServiceDurationSmoke [--desktop outputdir]
 * Desktop is deliberately opt-in; run serially with other GUI smoke tests.
 */
public final class QuoteServiceDurationSmoke {
    private static final String CAPTURE = "Duration smoke: intentional fake save failure";
    private static final Pattern TOTAL = Pattern.compile("Tổng theo dịch vụ: (\\d+) phút");
    private static int assertions;

    public static void main(String[] args) throws Exception {
        boolean desktop = args.length == 2 && "--desktop".equals(args[0]);
        if (args.length != 0 && !desktop) throw new IllegalArgumentException(
                "Usage: QuoteServiceDurationSmoke [--desktop outputdir]");
        if (!desktop) System.setProperty("java.awt.headless", "true");
        edt(() -> {
            ThemeFlatLaf.caiDat();
            verifyReferenceAndMoney();
            verifyMissingMetadata();
            verifyPreciseCatalogFallback();
            verifyMutationsAutoAndManualOverride();
            verifyNoOpQuantityAndPrice();
            verifyAutoGuards();
            verifyDefaultsAndSaved();
            verifyManualSave();
            verifySupplement();
            verifyOverflow();
            if (desktop) verifyDesktop(Path.of(args[1]));
        });
        System.out.println("PASS QuoteServiceDurationSmoke: " + assertions
                + " assertions; desktop=" + desktop + "; Swing EDT, fake DAOs, no DB");
        if (!desktop) System.out.println("NOT_RUN: screenshots / actual delete confirmation (use --desktop outputdir)");
    }

    private static void verifyReferenceAndMoney() throws Exception {
        TestPanel p = fixture();
        DichVu a = service("A", 30), b = service("B", 30), c = service("C", 31);
        rows(p).add(row("A", a, null, 1.25, 12345, 8250));
        rows(p).add(row("A-M", a, part("M"), 7.25, 23456, 10000));
        rows(p).add(row("B", b, null, 1.25, 34567, 0));
        rows(p).add(row("C", c, null, 0.01, 76543, 10000));
        rows(p).add(row("ORPHAN", null, part("ORPHAN"), 99, 123, 0));
        call(p, "veDong");
        JTable t = table(p);
        String[] columns = {"Duyệt", "Mã dịch vụ", "Dịch vụ", "Thao tác", "SL", "ĐVT",
                "Giá công", "VAT công", "Tổng DV + VT", "TG tham khảo"};
        check(t.getModel().getColumnCount() == 10, "Reference appends exactly one model column");
        for (int i = 0; i < columns.length; i++) check(columns[i].equals(t.getModel().getColumnName(i)),
                "Old model indices stable; column " + i);
        check("38 phút".equals(t.getModel().getValueAt(0, 9))
                && "38 phút".equals(t.getModel().getValueAt(1, 9))
                && "1 phút".equals(t.getModel().getValueAt(2, 9)), "Per row ceil(30*1.25)=38 and ceil(31*.01)=1");
        reference(p, 77); // ceil each row, NOT ceil(sum)=76
        check(manual(p).getText().equals("137"), "Rendering never replaces manual time with reference");
        check(label(p, "lblThoiGianQuyetDinh").getText().toLowerCase(java.util.Locale.ROOT)
                .contains("kiểm tra viên quyết định"), "Input clearly identifies inspector's decision");
        String note = label(p, "lblGhiChuThoiGian").getText().toLowerCase(java.util.Locale.ROOT);
        check(note.contains("lưu") && note.contains("sửa") && note.contains("thêm")
                && note.contains("xóa") && (note.contains("số lượng") || note.contains("sl")) && !note.contains("độc lập"),
                "Explanation describes auto add/delete/quantity, editable and saved manual time");
        List<Snapshot> before = snapshots(p); String money = money(p), ref = ref(p).getText();
        for (String filter : List.of("B", "no-matching-service", "")) {
            search(p).setText(filter);
            reference(p, 77);
            check(money.equals(money(p)) && before.equals(snapshots(p)), "Filtering never recomputes money or replaces snapshots");
        }
        group(p).setSelectedItem("Nhóm A"); search(p).setText("B");
        check(t.getRowCount() == 0, "Combined filters can hide every service");
        reference(p, 77);
        a.setDonGia(9999999); a.setThueSuatVAT(0);
        call(p, "veDong");
        check(before.equals(snapshots(p)) && money.equals(money(p)) && ref.equals(ref(p).getText()),
                "Catalog money/VAT changes do not alter snapshots, monetary total or reference");
        a.setThoiGianDuKienPhut(40); call(p, "veDong");
        reference(p, 89);
        check(before.equals(snapshots(p)) && money.equals(money(p)), "Duration metadata changes reference only, not money snapshots");
    }

    private static void verifyMissingMetadata() throws Exception {
        TestPanel p = fixture();
        DichVu missing = new DichVu(); missing.setMaDichVu("ZERO"); missing.setTenDichVu("Thiếu phút");
        DichVu negative = service("NEGATIVE", 30); set(negative, "thoiGianDuKienPhut", -9);
        ChiTietBaoGia nullService = row("NULL", service("NULL-OLD", 30), null, 1, 10, 0);
        // Legacy/corrupt catalog relationship cannot be constructed through today's validated entity API.
        set(nullService, "dichVu", null);
        rows(p).add(row("KNOWN", service("KNOWN", 30), null, 1.25, 1, 0));
        rows(p).add(row("ZERO", missing, null, 2, 2, 0));
        rows(p).add(row("NEGATIVE", negative, null, 3, 3, 0));
        rows(p).add(nullService);
        rows(p).add(row("MATERIAL", null, part("MISSING-PARENT"), 9, 9, 0));
        call(p, "veDong");
        check(table(p).getModel().getRowCount() == 4, "Missing service metadata stays visible; material never becomes service row");
        for (int i = 1; i < 4; i++) check("Chưa có".equals(table(p).getModel().getValueAt(i, 9)),
                "Missing/null/nonpositive service duration has explicit unavailable cell " + i);
        reference(p, 38);
        check(manual(p).getText().equals("137"), "Missing metadata never changes manual duration");
        call(p, "capNhatThoiGianTheoDichVu"); reference(p, 38);
        preserved(p, "137", "zero/negative/null service metadata auto guard");
    }

    private static void verifyMutationsAutoAndManualOverride() throws Exception {
        for (String raw : List.of("137", " 00137 ", "", "not minutes", "-9", "1,25")) {
            TestPanel p = fixture(); manual(p).setText(raw);
            DichVu a = service("ADD-A", 30), b = service("ADD-B", 47);
            p.nextBatch = List.of(a, b); add(p).doClick(0);
            check(rows(p).size() == 2, "Actual batch action adds services for raw manual '" + raw + "'");
            reference(p, 77); preserved(p, "77", "successful batch auto");
            search(p).setText("ADD-A");
            JTable t = table(p);
            check(t.editCellAt(0, t.convertColumnIndexToView(4)), "Real quantity editor available under filter");
            Container editor = (Container) t.getEditorComponent();
            button(editor, "+").doClick(0);
            reference(p, 78); preserved(p, "78", "changed quantity plus auto");
            check("31 phút".equals(t.getModel().getValueAt(0, 9)), "Liter +.01 refreshes same-row ceil reference cell");
            text(editor).setText("1,25");
            check(t.getCellEditor().stopCellEditing(), "Actual decimal quantity edit commits");
            reference(p, 85); preserved(p, "85", "changed quantity commit auto");
            check("38 phút".equals(t.getModel().getValueAt(0, 9)), "Committed fractional quantity refreshes reference cell");
            manual(p).setText("137");
            List<Snapshot> before = snapshots(p); boolean dirty = (Boolean) get(p, "coThayDoi");
            call(p, "veDong"); call(p, "doiCheDo");
            call(p, "tinhThoiGian");
            check(before.equals(snapshots(p)) && dirty == (Boolean) get(p, "coThayDoi"), "Recompute changes reference only");
            preserved(p, "137", "manual override after redraw/mode/display-only recompute");
            search(p).setText("ADD-A");
            check(t.editCellAt(0, t.convertColumnIndexToView(4)), "Reopen quantity editor after manual override");
            text((Container) t.getEditorComponent()).setText("1.26");
            check(t.getCellEditor().stopCellEditing(), "Next changed quantity commits even when rounded total is same");
            reference(p, 85); preserved(p, "85", "next changed quantity resets manual override");
            manual(p).setText("137"); p.nextBatch = List.of(service("ADD-C", 7)); add(p).doClick(0);
            reference(p, 92); preserved(p, "92", "next successful add resets manual override");

            TestPanel ps = fixture();
            rows(ps).add(row("PS", a, null, 1, 100, 8250));
            rows(ps).add(row("PS-M", a, part("PS-M"), 3, 111, 10000));
            set(ps, "phatSinhDangMo", supplement(a, 19, "CHO_KHACH_DUYET")); call(ps, "doiCheDo");
            manual(ps).setText(raw); List<Snapshot> old = snapshots(ps);
            ps.next = service("REPLACEMENT", 83); add(ps).doClick(0);
            check(rows(ps).get(0).getDichVu() == ps.next && rows(ps).get(1).getDichVu() == ps.next,
                    "Actual replacement updates service and material parent");
            check(rows(ps).get(1).getDonGia() == old.get(1).price()
                    && rows(ps).get(1).getThueSuatVAT() == old.get(1).vat(), "Replacement retains material price/VAT snapshot");
            reference(ps, 83); preserved(ps, "83", "supplement replacement auto");
        }
    }

    private static void verifyPreciseCatalogFallback() throws Exception {
        TestPanel p = fixture();
        DichVu partial = new DichVu(); partial.setMaDichVu("PARTIAL"); partial.setTenDichVu("Dịch vụ chỉ tải một phần");
        @SuppressWarnings("unchecked") List<DichVu> catalog = (List<DichVu>) get(p, "danhSachDichVu");
        catalog.add(service("PARTIAL", 50));
        rows(p).add(row("PARTIAL", partial, null, 1.1, 12345, 8250));
        call(p, "veDong"); reference(p, 55);
        check("55 phút".equals(table(p).getModel().getValueAt(0, 9)),
                "Catalog fallback rounds exact decimal 50*1.1 to55, never binary-double ceil56");
        check(partial.getThoiGianDuKienPhut() == 0, "Fallback does not mutate partial service entity");
        preserved(p, "137", "catalog fallback");
        call(p, "capNhatThoiGianTheoDichVu"); reference(p, 55);
        preserved(p, "55", "auto uses exact catalog fallback");
    }

    private static void verifyNoOpQuantityAndPrice() throws Exception {
        for (String raw : List.of("137", " 00137 ", "", "not minutes", "-9", "1,25")) {
            TestPanel p = fixture(); DichVu service = service("NOOP", 30);
            rows(p).add(row("NOOP", service, null, 1.25, 100, 8250));
            call(p, "veDong"); manual(p).setText(raw); set(p, "coThayDoi", false);
            List<Snapshot> before = snapshots(p); JTable t = table(p);
            check(t.editCellAt(0, t.convertColumnIndexToView(4)), "Open real quantity editor for no-op");
            text((Container) t.getEditorComponent()).setText("1,25");
            check(t.getCellEditor().stopCellEditing(), "Equivalent quantity commits successfully");
            preserved(p, raw, "no-op quantity commit");
            check(before.equals(snapshots(p)) && !(Boolean) get(p, "coThayDoi"),
                    "No-op quantity does not mutate snapshots or dirty state");
            check(t.editCellAt(0, t.convertColumnIndexToView(4)), "Open pending unchanged editor before filter");
            search(p).setText("no-visible-service");
            check(!t.isEditing() && t.getRowCount() == 0, "Filter commits unchanged quantity");
            preserved(p, raw, "filter commit of unchanged quantity");
            p.nextBatch = null; add(p).doClick(0); preserved(p, raw, "add cancel");
            p.nextBatch = List.of(service); add(p).doClick(0); preserved(p, raw, "rejected duplicate add");
            check(before.equals(snapshots(p)) && !(Boolean) get(p, "coThayDoi"), "Cancelled/rejected adds are atomic");

            TestPanel ps = fixture();
            call(ps, "napPhatSinh", new Class<?>[] {HoSoPhatSinh.class}, supplement(service, 19, "CHO_KHACH_DUYET"));
            manual(ps).setText(raw); JTable psTable = table(ps);
            check(psTable.editCellAt(0, psTable.convertColumnIndexToView(6)), "Open actual PS labor-price editor");
            text((Container) psTable.getEditorComponent()).setText("222222");
            check(psTable.getCellEditor().stopCellEditing(), "PS price-only edit commits");
            check(rows(ps).get(0).getDonGia() == 222222, "PS price-only edit changes price");
            reference(ps, 30); preserved(ps, raw, "PS price-only edit");
            ps.next = service; add(ps).doClick(0); preserved(ps, raw, "same PS service no-op");
            ps.next = null; add(ps).doClick(0); preserved(ps, raw, "PS replacement cancel");

            // Material-only changes redraw the panel, never trigger service-duration synchronization.
            rows(p).add(row("NOOP-M", service, part("NOOP-M"), 2, 100, 10000));
            call(p, "veDong"); preserved(p, raw, "material add/redraw");
            rows(p).set(1, row("NOOP-M", service, part("NOOP-M"), 3, 200, 10000));
            call(p, "veDong"); preserved(p, raw, "material quantity/price/redraw");
            rows(p).remove(1); call(p, "veDong"); preserved(p, raw, "material removal/redraw");
        }
    }

    private static void verifyAutoGuards() throws Exception {
        TestPanel incomplete = fixture();
        rows(incomplete).add(row("KNOWN", service("KNOWN", 30), null, 1, 0, 0));
        DichVu unknown = new DichVu(); unknown.setMaDichVu("UNKNOWN"); unknown.setTenDichVu("Thiếu metadata");
        rows(incomplete).add(row("UNKNOWN", unknown, null, 1, 0, 0));
        for (String raw : List.of("137", " 00137 ", "", "invalid")) {
            manual(incomplete).setText(raw); call(incomplete, "capNhatThoiGianTheoDichVu");
            reference(incomplete, 30); preserved(incomplete, raw, "incomplete auto guard (never partial30)");
            check(ref(incomplete).getText().contains("1 dịch vụ chưa có"), "Incomplete reference explicitly reports unknown count");
        }
        set(rows(incomplete).get(1), "dichVu", null);
        call(incomplete, "capNhatThoiGianTheoDichVu"); preserved(incomplete, "invalid", "null service auto guard");

        TestPanel bounded = fixture();
        rows(bounded).add(row("MAX", service("MAX", 525600), null, 1, 0, 0));
        call(bounded, "capNhatThoiGianTheoDichVu"); reference(bounded, 525600);
        preserved(bounded, "525600", "inclusive maximum auto bound");
        manual(bounded).setText(" 00137 ");
        rows(bounded).add(row("ONE", service("ONE", 1), null, 1, 0, 0));
        call(bounded, "capNhatThoiGianTheoDichVu"); reference(bounded, 525601);
        preserved(bounded, " 00137 ", "overbound auto guard never clamps");
        rows(bounded).clear(); call(bounded, "capNhatThoiGianTheoDichVu");
        reference(bounded, 0); preserved(bounded, "0", "empty total auto bound");
    }

    private static void verifyDefaultsAndSaved() throws Exception {
        TestPanel p = fixture();
        set(p, "baoCao", report()); set(p, "daDoc", null);
        call(p, "hienChiTiet");
        check(manual(p).getText().equals("0"), "Empty new quotation initializes auto duration zero");
        reference(p, 0);
        BaoGia saved = new BaoGia(); saved.setMaBaoGia("BG-DURATION"); saved.setTrangThai("DA_CHOT");
        saved.setThoiGianDuKienPhut(137); saved.themChiTiet(row("SAVED", service("SAVED", 30), null, 1.25, 1234, 8250));
        List<Snapshot> expected = saved.getChiTiet().stream().map(QuoteServiceDurationSmoke::snapshot).toList();
        set(p, "daDoc", saved); set(p, "dangNhapGia", false); call(p, "hienChiTiet");
        reference(p, 38);
        check(manual(p).getText().equals("137") && !manual(p).isEditable(), "Loaded saved/manual duration independent of today's reference");
        check(expected.equals(snapshots(p)), "Reading saved quote retains monetary snapshots");
        for (String status : List.of("DA_CHOT", "CHO_KHACH_DUYET", "TU_CHOI")) {
            saved.setTrangThai(status); set(p, "dangNhapGia", false); call(p, "doiCheDo");
            readOnlyReference(p, status);
        }
        set(p, "dangNhapGia", true); call(p, "doiCheDo"); readOnlyReference(p, "editable quote");
        check(manual(p).isEditable() && manual(p).getText().equals("137"), "Edit mode keeps loaded duration rather than resetting reference");
    }

    private static void verifyManualSave() throws Exception {
        TestPanel p = fixture();
        rows(p).add(row("SAVE-A", service("SAVE-A", 30), null, 1.25, 100, 8250));
        rows(p).add(row("SAVE-B", service("SAVE-B", 47), null, 2, 200, 10000));
        call(p, "veDong"); reference(p, 132);
        List<Snapshot> expected = snapshots(p);
        for (String filter : List.of("SAVE-A", "no-visible-rows")) {
            search(p).setText(filter); manual(p).setText(" 00137 "); call(p, "luu");
            check(p.quotes.savedMinutes == 137 && p.quotes.savedRows.equals(expected),
                    "Fake DAO captures MANUAL minutes and ALL rows despite filter " + filter);
            check(p.messages.get(p.messages.size() - 1).equals(CAPTURE),
                    "Intentional fake failure avoids post-save database loads or callbacks");
            reference(p, 132); preserved(p, " 00137 ", "save failure");
        }
        check(p.quotes.saves == 2 && table(p).getRowCount() == 0, "Zero-visible save still reaches fake persistence");
        for (String invalid : List.of("", "abc", "1.25", "999999999999999999999999", "0", "-9", "525601")) {
            int saves = p.quotes.saves, errors = p.messages.size();
            manual(p).setText(invalid); call(p, "luu");
            check(p.quotes.saves == saves && p.messages.size() == errors + 1,
                    "Invalid manual minutes rejected even when valid reference is available: " + invalid);
            preserved(p, invalid, "invalid save"); reference(p, 132);
            check(expected.equals(snapshots(p)), "Invalid manual save preserves full draft");
        }
    }

    private static void verifySupplement() throws Exception {
        DichVu service = service("PS-SERVICE", 83);
        for (int savedMinutes : new int[] {19, 0}) {
            TestPanel p = fixture(); call(p, "napPhatSinh", new Class<?>[] {HoSoPhatSinh.class},
                    supplement(service, savedMinutes, "CHO_KHACH_DUYET"));
            check(manual(p).getText().equals(savedMinutes > 0 ? "19" : "83"), "Supplement preserves positive stored duration; missing duration defaults to service83");
            reference(p, 83); readOnlyReference(p, "editable supplement");
            manual(p).setText("137"); search(p).setText("nothing-visible"); call(p, "luu");
            check(p.supplements.saves == 1 && p.supplements.savedMinutes == 137
                    && p.supplements.savedService == service, "Supplement fake DAO captures manual, not83 reference, under zero-view filter");
            preserved(p, "137", "supplement save failure");
            for (String invalid : List.of("", "invalid", "0", "-9", "525601")) {
                int errors = p.messages.size(); manual(p).setText(invalid); call(p, "luu");
                check(p.supplements.saves == 1 && p.messages.size() == errors + 1,
                        "Supplement still rejects invalid manual despite valid reference: " + invalid);
                preserved(p, invalid, "invalid supplement save"); reference(p, 83);
            }
        }
        TestPanel saved = fixture(); call(saved, "napPhatSinh", new Class<?>[] {HoSoPhatSinh.class},
                supplement(service, 19, "DA_DONG_Y"));
        reference(saved, 83); readOnlyReference(saved, "saved supplement");
        check(manual(saved).getText().equals("19") && !manual(saved).isEditable(), "Read-only supplement duration remains saved19");
        DichVu partial = new DichVu(); partial.setMaDichVu("PS-PARTIAL"); partial.setTenDichVu("Thiếu thời gian"); partial.setDonViTinh("lít");
        TestPanel fromCatalog = fixture(); fromCatalog.quotes.catalog = List.of(service("PS-PARTIAL", 83));
        call(fromCatalog, "napPhatSinh", new Class<?>[] {HoSoPhatSinh.class}, supplement(partial, 0, "CHO_KHACH_DUYET"));
        reference(fromCatalog, 83); preserved(fromCatalog, "83", "missing stored PS duration defaults from loaded catalog");
        TestPanel fallback = fixture();
        call(fallback, "napPhatSinh", new Class<?>[] {HoSoPhatSinh.class}, supplement(partial, 0, "CHO_KHACH_DUYET"));
        reference(fallback, 0); preserved(fallback, "30", "PS fallback30 when no usable service duration");
        TestPanel noService = fixture();
        call(noService, "napPhatSinh", new Class<?>[] {HoSoPhatSinh.class}, supplement(null, 0, "CHO_KHACH_DUYET"));
        reference(noService, 0); preserved(noService, "30", "PS fallback30 when service is absent");
    }

    private static void verifyOverflow() throws Exception {
        TestPanel p = fixture();
        long perRow = new java.math.BigDecimal("99999999.99").multiply(java.math.BigDecimal.valueOf(Integer.MAX_VALUE))
                .setScale(0, java.math.RoundingMode.CEILING).longValueExact();
        for (int i = 0; i < 42; i++) rows(p).add(row("HUGE-" + i, service("HUGE-" + i, Integer.MAX_VALUE),
                null, 99999999.99, 0, 0));
        call(p, "veDong"); reference(p, Math.multiplyExact(perRow, 42));
        call(p, "capNhatThoiGianTheoDichVu"); preserved(p, "137", "huge but long-safe total auto guard");
        check((perRow + " phút").equals(table(p).getModel().getValueAt(0, 9)), "Maximum valid quantity and catalog minutes preserve long precision");
        rows(p).add(row("HUGE-43", service("HUGE-43", Integer.MAX_VALUE), null, 99999999.99, 0, 0));
        call(p, "veDong");
        check(ref(p).getText().contains("vượt giới hạn") && ref(p).getText().contains("không lưu"),
                "43 individually valid rows explicitly report checked long-sum overflow rather than wrapping");
        preserved(p, "137", "overflow display");
        manual(p).setText(" 00137 "); call(p, "capNhatThoiGianTheoDichVu");
        preserved(p, " 00137 ", "long-overflow auto guard");
        manual(p).setText("137"); search(p).setText("no rows visible"); call(p, "luu");
        check(p.quotes.saves == 1 && p.quotes.savedMinutes == 137, "Reference overflow does not block valid manual save");
    }

    private static TestPanel fixture() throws Exception {
        check(SwingUtilities.isEventDispatchThread(), "Construct panel on EDT");
        TestPanel p = new TestPanel(); set(p, "dangNhapGia", true); set(p, "baoCao", report());
        manual(p).setText("137"); call(p, "doiCheDo");
        JPanel cards = (JPanel) get(p, "pnlThe"); ((CardLayout) cards.getLayout()).show(cards, "CT");
        set(p, "coThayDoi", false); p.setSize(1012, 700); layout(p); return p;
    }

    private static DichVu service(String code, int minutes) {
        return new DichVu(code, "Dịch vụ " + code, code.contains("B") ? "Nhóm B" : "Nhóm A",
                new KyNang("KN-TIME", "Máy", ""), "lít", 100000, minutes, "", true, 8250);
    }
    private static PhuTung part(String code) {
        return new PhuTung(code, "Vật tư " + code, "Phụ tùng", "Fixture", "lít", 0, 12345, 100, 0, 0, "", true);
    }
    private static ChiTietBaoGia row(String code, DichVu service, PhuTung part, double quantity, long price, long vat) {
        return new ChiTietBaoGia(code, null, service, part, "Snapshot " + code, "lít", quantity, price, true, vat);
    }
    private static BaoCaoKiemTra report() {
        KhachHang customer = new KhachHang("KH-TIME", "Khách kiểm thử", "0901234567");
        Xe car = new Xe("XE-TIME", customer, "51A-12345", "Toyota", "Vios");
        LocalDateTime now = LocalDateTime.of(2026, 1, 2, 3, 4);
        PhieuTiepNhan ticket = new PhieuTiepNhan("PTN-TIME", customer, car, "Kiểm tra", now, now.plusHours(2), null, false, true, false);
        return new BaoCaoKiemTra("BC-TIME", ticket, null, 10000, "Kiểm tra hoàn tất", true, List.of());
    }
    private static HoSoPhatSinh supplement(DichVu service, int minutes, String status) {
        PhieuSuaChua work = new PhieuSuaChua(); work.setMaPhieuSC("PSC-TIME"); work.setPhieuTiepNhan(report().getPhieu());
        return new HoSoPhatSinh("PS-TIME", work, "Kiểm thử thời gian", "Đổi dịch vụ", service,
                null, 1, 200000, 0, minutes, status, LocalDateTime.of(2026, 1, 2, 3, 4), 0, true, "");
    }

    private static final class TestPanel extends BaoGiaPanel {
        private static final long serialVersionUID = 1L;
        final FakeQuote quotes; final FakeSupplement supplements;
        final List<String> messages = new ArrayList<>();
        List<DichVu> nextBatch; DichVu next;
        TestPanel() { this(new FakeQuote(), new FakeSupplement()); }
        private TestPanel(FakeQuote quotes, FakeSupplement supplements) {
            super(() -> { throw new AssertionError("Capture-only smoke must not complete a save"); }, quotes, supplements);
            this.quotes = quotes; this.supplements = supplements;
        }
        @Override protected List<DichVu> chonNhieuDichVu() { return nextBatch; }
        @Override protected DichVu chonDichVu() { return next; }
        @Override protected void thongBao(String message) { messages.add(message); }
    }
    private static final class FakeQuote extends BaoGiaDAO {
        @Override public List<entity.PhanCongDichVu> layPhanCongBaoGia(String id) { return List.of(); }
        @Override public List<entity.PhanCongDichVu> layPhanCongPhatSinh(String id) { return List.of(); }
        int saves; int savedMinutes; List<Snapshot> savedRows;
        List<DichVu> catalog = List.of();
        @Override public List<DichVu> layDichVu() { return catalog; }
        @Override public Map<String, Double> layTonKhaDung(List<ChiTietBaoGia> rows) {
            Map<String, Double> stock = new HashMap<>();
            for (ChiTietBaoGia r : rows) if (r.getPhuTung() != null) stock.put(r.getPhuTung().getMaPhuTung(), 1_000_000d);
            return stock;
        }
        @Override public BaoGia luu(BaoCaoKiemTra report, BaoGia previous, List<ChiTietBaoGia> rows, int minutes) throws SQLException {
            check(SwingUtilities.isEventDispatchThread(), "Fake quote save on EDT");
            // Retain real DAO's pure validation; substitute only database persistence.
            BaoGiaDAO.kiemTraDong(rows, minutes);
            saves++; savedMinutes = minutes; savedRows = rows.stream().map(QuoteServiceDurationSmoke::snapshot).toList();
            throw new SQLException(CAPTURE);
        }
        @Override public int demCanCu(String q) { throw new AssertionError("Unexpected database/list load"); }
        @Override public int demBaoGia(String q) { throw new AssertionError("Unexpected database/list load"); }
        @Override public List<BaoGia> timKiem(String q, int page) { throw new AssertionError("Unexpected database/list load"); }
    }
    private static final class FakeSupplement extends PhatSinhDAO {
        int saves; int savedMinutes; DichVu savedService;
        @Override public String thongTinXuLy(String code) { return "Thông tin giả lập, không JDBC"; }
        @Override public void luuGia(HoSoPhatSinh previous, DichVu service, List<VatTuPhatSinh> parts, long labor, int minutes) throws SQLException {
            check(SwingUtilities.isEventDispatchThread(), "Fake supplement save on EDT");
            saves++; savedMinutes = minutes; savedService = service; throw new SQLException(CAPTURE);
        }
    }
    private record Snapshot(String id, String name, String unit, double quantity, long price, long vat,
            boolean chosen, long net, long tax, long gross) { }
    private static Snapshot snapshot(ChiTietBaoGia r) {
        return new Snapshot(r.getMaChiTiet(), r.getTenHangMuc(), r.getDonViTinh(), r.getSoLuong(), r.getDonGia(),
                r.getThueSuatVAT(), r.isDaChon(), r.getTienTruocThue(), r.getTienVAT(), r.getThanhTien());
    }
    private static List<Snapshot> snapshots(TestPanel p) throws Exception { return rows(p).stream().map(QuoteServiceDurationSmoke::snapshot).toList(); }

    private static void reference(TestPanel p, long minutes) throws Exception {
        Matcher matcher = TOTAL.matcher(ref(p).getText());
        check(matcher.find() && Long.parseLong(matcher.group(1)) == minutes,
                "Reference total=" + minutes + "; actual: " + ref(p).getText());
        check(ref(p).getText().contains("Chỉ tham khảo") && ref(p).getText().contains("không lưu"), "Reference clearly not persisted");
    }
    private static void preserved(TestPanel p, String raw, String action) throws Exception {
        check(manual(p).getText().equals(raw), action + " preserves raw manual text exactly: '" + raw + "'");
    }
    private static void readOnlyReference(TestPanel p, String mode) throws Exception {
        JTable t = table(p); search(p).setText(""); group(p).setSelectedIndex(0);
        check(!t.getModel().isCellEditable(0, 9) && !t.editCellAt(0, t.convertColumnIndexToView(9)),
                "Reference column read-only: " + mode);
    }

    private static void verifyDesktop(Path output) throws Exception {
        Files.createDirectories(output);
        TestPanel p = fixture(); p.nextBatch = List.of(service("LAYOUT-A", 30), service("LAYOUT-B", 47)); add(p).doClick(0);
        rows(p).add(row("LAYOUT-M", rows(p).get(0).getDichVu(), part("LAYOUT-M"), 2, 20000, 10000)); call(p, "veDong");
        JFrame frame = new JFrame("Báo giá — thời gian tham khảo (DAO giả, không DB)");
        try {
            frame.setContentPane(p); frame.setVisible(true);
            for (int width : new int[] {1012, 1172, 1396}) {
                p.setPreferredSize(new Dimension(width, 700)); frame.pack(); layout(p);
                check(p.getWidth() == width, "Actual application CONTENT width " + width + " (not full-frame width)");
                for (String name : List.of("lblTongThoiGianDichVu", "lblThoiGianQuyetDinh", "lblGhiChuThoiGian")) {
                    JLabel l = label(p, name); Rectangle r = SwingUtilities.convertRectangle(l.getParent(), l.getBounds(), p);
                    check(l.isShowing() && r.x >= 0 && r.y >= 0 && r.x + r.width <= width
                            && r.y + r.height <= p.getHeight(), "Time label inside actual content " + width + ": " + name);
                    check(l.getWidth() >= l.getPreferredSize().width && l.getHeight() >= l.getPreferredSize().height,
                            "Time label not clipped at content " + width + ": " + name);
                }
                JTable t = table(p); int column = t.convertColumnIndexToView(9);
                Component rendered = t.prepareRenderer(t.getCellRenderer(0, column), 0, column);
                check(t.getColumnModel().getColumn(column).getWidth() >= rendered.getPreferredSize().width,
                        "Reference cell text fits at content width " + width);
                for (int c = 0; c < t.getColumnCount(); c++) {
                    javax.swing.table.TableColumn col = t.getColumnModel().getColumn(c);
                    Component header = t.getTableHeader().getDefaultRenderer().getTableCellRendererComponent(
                            t, col.getHeaderValue(), false, false, -1, c);
                    check(col.getWidth() >= header.getPreferredSize().width,
                            "Complete header fits at content width " + width + ": " + col.getHeaderValue());
                }
                int action = t.convertColumnIndexToView(3); Rectangle cell = t.getCellRect(0, action, false);
                Container controls = (Container) t.prepareRenderer(t.getCellRenderer(0, action), 0, action);
                controls.setSize(cell.width, cell.height); layout(controls);
                for (Component child : controls.getComponents()) if (child instanceof JButton b && b.isVisible()) {
                    check(b.getWidth() >= b.getPreferredSize().width && b.getX() >= 0
                            && b.getX() + b.getWidth() <= cell.width, "Row action not clipped at content width " + width + ": " + b.getText());
                }
                screenshot(p, output.resolve("quote-service-duration-content-" + width + ".png"));
            }
            verifyDelete(p);
        } finally { frame.dispose(); }
    }

    private static void verifyDelete(TestPanel p) throws Exception {
        for (String raw : List.of("", "invalid manual", " 00137 ")) {
            search(p).setText("LAYOUT-A");
            if (table(p).getRowCount() == 0) { p.nextBatch = List.of(service("LAYOUT-A", 30)); add(p).doClick(0); search(p).setText("LAYOUT-A"); }
            manual(p).setText(raw);
            for (String rejected : List.of("Giữ lại", "close")) {
                set(p, "coThayDoi", false); List<Snapshot> draft = snapshots(p); String time = ref(p).getText(), amount = money(p);
                confirmDelete(p, rejected);
                check(draft.equals(snapshots(p)) && time.equals(ref(p).getText()) && amount.equals(money(p))
                        && !(Boolean) get(p, "coThayDoi"), "No/cancel deletion preserves complete draft, money, reference and dirty state");
                preserved(p, raw, "No/cancel deletion");
            }
            int count = rows(p).size(); long before = totalMinutes(p);
            confirmDelete(p, "Xóa dịch vụ");
            check(rows(p).size() < count, "Actual confirmation deletes service and attached materials");
            reference(p, before - 30); preserved(p, String.valueOf(before - 30), "actual delete auto");
        }
        search(p).setText("LAYOUT-B"); manual(p).setText("137"); confirmDelete(p, "Xóa dịch vụ");
        check(rows(p).isEmpty(), "Actual last service deletion leaves empty draft");
        reference(p, 0); preserved(p, "0", "delete last service auto");
    }

    private static void confirmDelete(TestPanel p, String option) throws Exception {
        JTable t = table(p); int view = t.convertColumnIndexToView(3);
        check(t.editCellAt(0, view), "Start actual service action editor for delete");
        JButton delete = button((Container) t.getEditorComponent(), "Xóa dịch vụ");
        if (delete == null) delete = button((Container) t.getEditorComponent(), "Xóa");
        check(delete != null, "Delete action exposed by real row editor");
        AtomicReference<Throwable> failure = new AtomicReference<>(); boolean[] answered = {false};
        java.awt.SecondaryLoop loop = java.awt.Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        Timer timer = new Timer(100, e -> {
            try {
                for (Window w : Window.getWindows()) if (w instanceof JDialog dialog && dialog.isShowing()
                        && "Xóa dịch vụ".equals(dialog.getTitle())) {
                    answered[0] = true;
                    if ("close".equals(option)) dialog.dispatchEvent(new java.awt.event.WindowEvent(dialog, java.awt.event.WindowEvent.WINDOW_CLOSING));
                    else { JButton confirm = button(dialog, option); check(confirm != null, "Actual delete option " + option); confirm.doClick(0); }
                    SwingUtilities.invokeLater(loop::exit); return;
                }
                throw new AssertionError("Actual delete confirmation not shown");
            } catch (Throwable ex) {
                failure.set(ex);
                for (Window w : Window.getWindows()) if (w instanceof JDialog) w.dispose();
                SwingUtilities.invokeLater(loop::exit);
            }
        });
        timer.setRepeats(false);
        try { timer.start(); delete.doClick(0); loop.enter(); } finally { timer.stop(); }
        if (failure.get() != null) throw new AssertionError("Delete workflow", failure.get());
        check(answered[0], "Answered actual deletion confirmation: " + option);
    }

    private static long totalMinutes(TestPanel p) throws Exception {
        Matcher m = TOTAL.matcher(ref(p).getText()); check(m.find(), "Readable reference before mutation"); return Long.parseLong(m.group(1));
    }
    private static void screenshot(Component p, Path output) throws Exception {
        BufferedImage image = new BufferedImage(p.getWidth(), p.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics(); try { p.printAll(g); } finally { g.dispose(); }
        check(ImageIO.write(image, "png", output.toFile()), "Wrote " + output.getFileName());
    }
    @SuppressWarnings("unchecked") private static List<ChiTietBaoGia> rows(Object p) throws Exception { return (List<ChiTietBaoGia>) get(p, "cacDong"); }
    private static JTable table(Object p) throws Exception { return (JTable) get(p, "tblDong"); }
    private static JTextField manual(Object p) throws Exception { return (JTextField) get(p, "txtThoiGian"); }
    private static JTextField search(Object p) throws Exception { return (JTextField) get(p, "txtTimDichVu"); }
    private static JComboBox<?> group(Object p) throws Exception { return (JComboBox<?>) get(p, "cmbNhomDichVu"); }
    private static JButton add(Object p) throws Exception { return (JButton) get(p, "btnThemDichVu"); }
    private static JLabel label(Object p, String name) throws Exception { return (JLabel) get(p, name); }
    private static JLabel ref(Object p) throws Exception { return label(p, "lblTongThoiGianDichVu"); }
    private static String money(Object p) throws Exception {
        StringBuilder text = new StringBuilder();
        for (String name : List.of("lblPhamViTong", "lblTruocThue", "lblVAT", "lblTieuDeTong", "lblTong", "lblGhiChuTong")) {
            JLabel label = label(p, name);
            if (label.isVisible()) text.append(name).append('=').append(label.getText()).append('\n');
        }
        return text.toString();
    }
    private static Object get(Object target, String name) throws Exception { return field(target, name).get(target); }
    private static void set(Object target, String name, Object value) throws Exception { field(target, name).set(target, value); }
    private static Field field(Object target, String name) throws Exception {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f; }
            catch (NoSuchFieldException ex) { if (c.getSuperclass() == null) throw ex; }
        }
        throw new NoSuchFieldException(name);
    }
    private static void call(Object p, String name) throws Exception { call(p, name, new Class<?>[0]); }
    private static void call(Object p, String name, Class<?>[] types, Object... args) throws Exception {
        Method m = BaoGiaPanel.class.getDeclaredMethod(name, types); m.setAccessible(true);
        try { m.invoke(p, args); }
        catch (InvocationTargetException ex) { throw new AssertionError("Panel invocation: " + name, ex.getCause()); }
    }
    private static JTextField text(Container root) {
        if (root instanceof JTextField t) return t;
        for (Component c : root.getComponents()) if (c instanceof Container nested) { JTextField t = text(nested); if (t != null) return t; }
        return null;
    }
    private static JButton button(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) return b;
            if (c instanceof Container nested) { JButton b = button(nested, text); if (b != null) return b; }
        }
        return null;
    }
    private static void layout(Container root) {
        root.doLayout(); for (Component c : root.getComponents()) if (c instanceof Container nested) layout(nested);
    }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
    private static void edt(Checked action) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> { try { action.run(); } catch (Throwable ex) { error.set(ex); } });
        if (error.get() != null) throw new AssertionError(error.get());
    }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
}