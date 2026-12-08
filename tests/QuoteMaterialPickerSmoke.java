import dao.BaoGiaDAO;
import entity.ChiTietBaoGia;
import entity.DichVu;
import entity.KyNang;
import entity.PhuTung;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import ui.component.ThemeFlatLaf;
import ui.dialog.kiemtra.ChonPhuTungDialog;
import ui.dialog.kiemtra.VatTuDichVuDialog;

/** Desktop fixtures only: no SQL connection, no production DAO methods invoked. */
public final class QuoteMaterialPickerSmoke {
    private static int assertions;
    private static final DichVu SERVICE = new DichVu("DV", "Bảo dưỡng động cơ", "Bảo dưỡng",
            new KyNang("KN", "Máy", ""), "Lần", 100, 30, "", true);

    private static final DichVu OTHER_SERVICE = new DichVu("DV-KHAC", "Dịch vụ khác", "Bảo dưỡng",
            new KyNang("KN", "Máy", ""), "Lần", 100, 30, "", true);

    private static final class FakeDAO extends BaoGiaDAO {
        final List<PhuTung> catalog = new ArrayList<>();
        int searches;
        int lastCount;
        int lastPage;
        Set<String> countExclusions = Set.of();
        Set<String> pageExclusions = Set.of();
        Set<String> expectedExclusions;
        boolean fail;
        FakeDAO() {
            for (int i = 0; i < 14; i++) catalog.add(part(i));
        }
        @Override public List<String> layHangVatTu() { return List.of("Toyota", "Bosch tên hãng rất dài ".repeat(5)); }
        private List<PhuTung> filter(String key, String type, String brand, boolean stock, Set<String> excluded) {
            if (fail) throw new IllegalStateException("Fixture load failure");
            if (expectedExclusions != null) check(expectedExclusions.equals(excluded),
                    "Every count/page query receives same-service exclusions before filtering");
            return catalog.stream().filter(p -> p.isHoatDong()
                    && !excluded.contains(p.getMaPhuTung())
                    && (key.isBlank() || p.getMaPhuTung().contains(key) || p.getTenPhuTung().contains(key))
                    && (type.isEmpty() || type.equals(p.getLoaiSanPham()))
                    && (brand.isEmpty() || brand.equals(p.getHangSanXuat()))
                    && (!stock || p.getTonKhaDung() > 0)).toList();
        }
        @Override public int demVatTu(String k, String t, String h, boolean c) {
            return demVatTu(k,t,h,c,Set.of());
        }
        @Override public int demVatTu(String k, String t, String h, boolean c, Set<String> excluded) {
            countExclusions = Set.copyOf(excluded);
            lastCount = filter(k,t,h,c,excluded).size();
            return lastCount;
        }
        @Override public List<VatTuGoiY> timVatTu(String k, String t, String h, boolean c, String dv, int page) {
            return timVatTu(k,t,h,c,dv,page,Set.of());
        }
        @Override public List<VatTuGoiY> timVatTu(String k, String t, String h, boolean c, String dv, int page,
                Set<String> excluded) {
            searches++;
            lastPage = page;
            pageExclusions = Set.copyOf(excluded);
            List<PhuTung> all = filter(k,t,h,c,excluded);
            int start = Math.min((page - 1) * 10, all.size());
            return all.subList(start, Math.min(start + 10, all.size())).stream().map(p -> new VatTuGoiY(p, 2)).toList();
        }
    }

    private static PhuTung part(int i) {
        return new PhuTung("PT" + String.format("%02d", i), i == 0 ? "Vật tư tên rất dài ".repeat(30) : "Vật tư " + i,
                i % 2 == 0 ? "Dầu nhớt" : "Phụ tùng", i % 2 == 0 ? "Toyota" : "Bosch tên hãng rất dài ".repeat(5),
                i % 2 == 0 ? "lít" : "cái", 1, 101, 10, 0, 0, "", true, 8250);
    }

    public static void main(String[] args) throws Exception {
        Path output = args.length == 0 ? Files.createTempDirectory("material-picker-shots") : Path.of(args[0]);
        edt(() -> { ThemeFlatLaf.caiDat(); verify(output); crossPageSuccess(); exclusions(); nestedParent(); });
        verifyRobot();
        System.out.println("PASS QuoteMaterialPickerSmoke: " + assertions + " assertions; fake DAO/no SQL; screenshots " + output);
    }

    private static void verify(Path output) throws Exception {
        FakeDAO dao = new FakeDAO();
        PhuTung old = part(0);
        List<ChiTietBaoGia> existing = List.of(snapshot(OTHER_SERVICE, old, 1, 20), snapshot(OTHER_SERVICE, old, 2, 30));
        ChonPhuTungDialog d = open(dao, existing);
        try {
            JButton confirm = (JButton) get(d, "btnChon");
            check(!confirm.isEnabled() && d.getDanhSachKetQua() == null, "Empty selection disables confirmation");
            check(d.getRootPane().getDefaultButton() == confirm, "Root Enter targets batch confirmation");
            check(labels(row(d, 0)).stream().anyMatch(s -> s != null && s.contains("Đã có 3")), "Existing snapshots aggregate by code");
            checkCardColor(d, 0, false, "Initially unchecked");
            select(d, 0); qty(d, 0).setText(" 1,001 invalid ");
            checkCardColor(d, 0, true, "Checking immediately highlights whole card");
            checkCardColor(d, 1, false, "Other unchecked card remains neutral");
            qty(d, 1).setText("bad unchecked");
            page(d, "Sau ›"); select(d, 10); qty(d, 10).setText("2,50");
            check(((JLabel)get(d,"lblDaChon")).getText().equals("Đã chọn 2"), "Selection count includes other pages");
            JComboBox<?> type = (JComboBox<?>) get(d,"cmbLoai");
            JComboBox<?> brand = (JComboBox<?>) get(d,"cmbHang");
            type.setSelectedItem("Phụ tùng"); brand.setSelectedIndex(2);
            ((JCheckBox)get(d,"chkConHang")).doClick(0);
            JTextField search = (JTextField) get(d,"txtTim");
            search.setText("PT11"); int before = dao.searches;
            check(before > 0 && d.getDanhSachKetQua() == null, "Typing does not auto-confirm");
            search.postActionEvent();
            check(dao.searches == before + 1 && d.getDanhSachKetQua() == null, "Search Enter searches, not batch confirm");
            confirm.doClick(0);
            check(d.getDanhSachKetQua() == null && qty(d,0).getText().equals(" 1,001 invalid "), "Hidden invalid item blocks entire batch and retains raw text");
            check(qty(d,0).isShowing(), "Hidden error item shown inline without clearing filters");
            checkCardColor(d, 0, true, "Pinned checked error retains green background");
            check(search.getText().equals("PT11") && type.getSelectedItem().equals("Phụ tùng"), "Validation retains filters");
            search.setText(""); type.setSelectedIndex(0); brand.setSelectedIndex(0);
            check(qty(d,0).getText().equals(" 1,001 invalid ") && checked(d,0), "Raw and check restored across filters");
            checkCardColor(d, 0, true, "Checked color restored across filters");
            check(qty(d,1).getText().equals("bad unchecked"), "Unchecked raw value also persists");
            qty(d,0).setText("7,01"); confirm.doClick(0);
            check(d.getDanhSachKetQua() == null && error(d).contains("tồn"), "Existing 3 plus added 7.01 exceeds stock 10");
            for (String invalid : List.of("NaN", "Infinity", "0", "-1", "1.001", "9999999999999999999")) {
                qty(d,0).setText(invalid); confirm.doClick(0);
                check(d.getDanhSachKetQua() == null && qty(d,0).getText().equals(invalid), "Invalid input retained: " + invalid);
            }
            qty(d,0).setText("1");
            button(row(d,0), "+").doClick(0);
            check(qty(d,0).getText().equals("1.01"), "Liter plus uses exact 0.01");
            button(row(d,0), "−").doClick(0);
            check(qty(d,0).getText().equals("1"), "Liter minus has no drift");
            qty(d,0).setText("bad"); button(row(d,0), "+").doClick(0);
            check(qty(d,0).getText().equals("bad"), "Plus never normalizes invalid raw");
            ((JButton)get(d,"btnBoChon")).doClick(0);
            check(!confirm.isEnabled() && !checked(d,0) && qty(d,0).getText().equals("bad"), "Clear all only clears checks");
            checkCardColor(d, 0, false, "Clear all removes selected color");
            page(d, "Sau ›");
            checkCardColor(d, 10, false, "Clear all also removes hidden-page selected color");
            page(d, "‹ Trước");
            select(d,1); qty(d,1).setText("1.5"); confirm.doClick(0);
            check(d.getDanhSachKetQua() == null, "Discrete fractional quantity rejected");
            qty(d,1).setText("1"); button(row(d,1), "+").doClick(0);
            check(qty(d,1).getText().equals("2"), "Discrete plus increments one");
            ((JButton)get(d,"btnBoChon")).doClick(0);
            select(d,0); qty(d,0).setText("2,25");
            select(d,0);
            checkCardColor(d, 0, false, "Unchecking immediately restores neutral background");
            select(d,0);
            for (Dimension size : List.of(new Dimension(820,500), new Dimension(1280,768))) {
                d.setSize(size); d.validate(); layout(d);
                JPanel card = row(d,0);
                JCheckBox chk = (JCheckBox) named(card,"chon:PT00");
                check(chk.getWidth() > 0 && SwingUtilities.convertPoint(chk,chk.getWidth(),0,card).x <= card.getWidth(), "Last checkbox fits card at " + size.width);
                check(qty(d,0).getWidth() >= 50 && button(card,"+").getHeight() >= 28, "Quantity controls fit at " + size.width);
                JLabel title = (JLabel)((Container)card.getComponent(1)).getComponent(0);
                check(title.getToolTipText() != null && title.getWidth() < title.getPreferredSize().width, "Long text truncated with tooltip at " + size.width);
                Files.createDirectories(output);
                BufferedImage image = new BufferedImage(d.getWidth(),d.getHeight(),BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics(); try { d.printAll(g); } finally { g.dispose(); }
                ImageIO.write(image,"png",output.resolve("material-picker-" + size.width + "x" + size.height + ".png").toFile());
            }
            dao.catalog.get(0).setHoatDong(false); confirm.doClick(0);
            check(d.getDanhSachKetQua() == null && error(d).contains("ngừng"), "Selected item revalidated active");
            dao.catalog.get(0).setHoatDong(true);
            dao.catalog.get(0).setTenPhuTung("Tên mới hiện tại"); dao.catalog.get(0).setGiaBan(222); dao.catalog.get(0).setThueSuatVAT(10000);
            qty(d,0).postActionEvent();
            check(d.getDanhSachKetQua().size() == 1 && d.getDanhSachKetQua().get(0).getSoLuong() == 2.25, "Quantity Enter confirms whole batch, unchecked bad raw ignored");
            ChiTietBaoGia result = d.getDanhSachKetQua().get(0);
            check(result.getTenHangMuc().equals("Tên mới hiện tại") && result.getDonGia() == 222 && result.getThueSuatVAT() == 10000, "Result snapshots current selection catalog");
            invoke(d,"xacNhan"); check(d.getDanhSachKetQua().size() == 1, "Repeated confirm guarded");
            check(existing.get(0).getSoLuong() == 1 && existing.get(0).getDonGia() == 20, "Existing lines never mutated");
        } finally { d.dispose(); }
        verifyOverflow();
        for (String how : List.of("Hủy","Esc","X")) {
            ChonPhuTungDialog cancel = open(new FakeDAO(),List.of());
            try {
                select(cancel,0);
                if (how.equals("Hủy")) button(cancel,"Hủy").doClick(0);
                else if (how.equals("X")) cancel.dispatchEvent(new WindowEvent(cancel,WindowEvent.WINDOW_CLOSING));
                else {
                    JComponent root = cancel.getRootPane();
                    Object key = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke("ESCAPE"));
                    root.getActionMap().get(key).actionPerformed(new java.awt.event.ActionEvent(root,0,""));
                }
                invoke(cancel,"xacNhan");
                check(cancel.getDanhSachKetQua() == null && !cancel.isDisplayable(), how + " cancels without result and stale confirm blocked");
            } finally { cancel.dispose(); }
        }
    }

    private static void verifyOverflow() throws Exception {
        for (boolean total : List.of(false,true)) {
            FakeDAO dao = new FakeDAO();
            dao.catalog.get(0).setGiaBan(total ? Long.MAX_VALUE / 2 : Long.MAX_VALUE);
            dao.catalog.get(0).setThueSuatVAT(total ? 0 : 10000);
            dao.catalog.get(1).setGiaBan(Long.MAX_VALUE / 2 + 2); dao.catalog.get(1).setThueSuatVAT(0);
            ChonPhuTungDialog d = open(dao,List.of());
            try {
                select(d,0); if (total) select(d,1);
                ((JButton)get(d,"btnChon")).doClick(0);
                check(d.getDanhSachKetQua() == null && error(d).contains("giới hạn"), total ? "Batch sum overflow atomic" : "VAT line overflow atomic");
            } finally { d.dispose(); }
        }
    }

    private static void crossPageSuccess() throws Exception {
        FakeDAO dao = new FakeDAO();
        dao.catalog.get(12).setSoLuongTon(0);
        ChonPhuTungDialog d = open(dao,List.of());
        try {
            select(d,0); qty(d,0).setText("0,01");
            check(!button(row(d,0),"−").isEnabled(), "Minimum liter quantity disables minus");
            page(d,"Sau ›"); select(d,10); qty(d,10).setText("3,14");
            checkCardColor(d, 10, true, "Second-page selected row is green");
            page(d, "‹ Trước");
            checkCardColor(d, 0, true, "Returning to first page restores selected green");
            page(d, "Sau ›");
            check(row(d,12) == null, "Stock-only DAO filter excludes empty part");
            ((JCheckBox)get(d,"chkConHang")).doClick(0);
            page(d,"Sau ›");
            check(row(d,12) != null && !((JCheckBox)named(d,"chon:PT12")).isEnabled(), "Empty stock can be viewed but not selected");
            dao.fail=true;
            ((JTextField)get(d,"txtTim")).postActionEvent();
            check(error(d).contains("Không tải") && ((JLabel)get(d,"lblDaChon")).getText().equals("Đã chọn 2"), "DAO load failure retains all checked states");
            dao.fail=false;
            ((JTextField)get(d,"txtTim")).setText("PT01");
            ((JTextField)get(d,"txtTim")).postActionEvent();
            ((JButton)get(d,"btnChon")).doClick(0);
            check(d.getDanhSachKetQua().size()==2 && d.getDanhSachKetQua().get(0).getSoLuong()==0.01
                    && d.getDanhSachKetQua().get(1).getSoLuong()==3.14, "Successful confirmation includes both hidden pages and comma values");
        } finally {d.dispose();}
    }

    private static final class ParentFixture extends VatTuDichVuDialog {
        private static final long serialVersionUID=1L;
        private final boolean supplement;
        private final FakeDAO dao;
        private int opens;
        ParentFixture(List<ChiTietBaoGia> existing) {
            this(existing,false,new FakeDAO());
        }
        ParentFixture(List<ChiTietBaoGia> existing,boolean supplement,FakeDAO dao) {
            super(null,new ChiTietBaoGia(null,null,SERVICE,null,"Dịch vụ","Lần",1,100,true),
                    existing,true,false,supplement,true,Set.of());
            this.supplement=supplement;
            this.dao=dao;
        }
        @Override protected List<ChiTietBaoGia> chonVatTu() {
            final List<ChiTietBaoGia> current;
            try { current=List.copyOf(draft(this)); }
            catch(Exception ex) { throw new AssertionError(ex); }
            dao.expectedExclusions=current.stream().map(r -> r.getPhuTung().getMaPhuTung())
                    .collect(java.util.stream.Collectors.toSet());
            ChonPhuTungDialog picker = new ChonPhuTungDialog(this,SERVICE,current,supplement,dao);
            int first=2+2*opens++;
            AtomicReference<Throwable> failure = new AtomicReference<>();
            // Timer chạy trong event loop modal thật, không gọi production DAO.
            javax.swing.Timer timer = new javax.swing.Timer(100,e -> {
                try {
                    for (int i=0;i<first;i++) check(row(picker,i)==null,"Reopened parent Add hides current draft code "+code(i));
                    check(row(picker,first)!=null && row(picker,first+1)!=null,"Next new codes remain selectable");
                    select(picker,first); qty(picker,first).setText("2"); select(picker,first+1);
                    ((JButton)get(picker,"btnChon")).doClick(0);
                    check(picker.getDanhSachKetQua()!=null,"Nested new-code batch confirmed");
                } catch(Throwable ex) { failure.set(ex); }
                finally { picker.dispose(); }
            });
            timer.setRepeats(false); timer.start(); picker.setVisible(true);
            if (failure.get()!=null) throw new AssertionError(failure.get());
            return picker.getDanhSachKetQua();
        }
        @Override protected void baoLoi(RuntimeException ex) {throw new AssertionError(ex);}
    }

    private static void nestedParent() throws Exception {
        for (boolean supplement : List.of(false,true)) {
            List<ChiTietBaoGia> originals=historicalRows();
            List<SnapshotState> before=states(originals);
            FakeDAO dao=new FakeDAO();
            for (int i=0;i<2;i++) {
                dao.catalog.get(i).setGiaBan(Long.MAX_VALUE); dao.catalog.get(i).setThueSuatVAT(10000);
            }
            ParentFixture parent=new ParentFixture(originals,supplement,dao);
            try {
                parent.setModalityType(Dialog.ModalityType.MODELESS); parent.setVisible(true);
                Field add=VatTuDichVuDialog.class.getDeclaredField("btnThem"); add.setAccessible(true);
                ((JButton)add.get(parent)).doClick(0);
                List<ChiTietBaoGia> rows=draft(parent);
                check(rows.size()==5 && before.equals(states(rows.subList(0,3))),
                        "First parent Add appends PT02/PT03 without merging or changing old snapshots");
                check(rows.get(3).getPhuTung().getMaPhuTung().equals(code(2)) && rows.get(3).getSoLuong()==2
                        && rows.get(4).getPhuTung().getMaPhuTung().equals(code(3)) && rows.get(4).getDonGia()==101,
                        "First nested picker selects only new codes 2/3");
                List<SnapshotState> afterFirst=states(rows);
                ((JButton)add.get(parent)).doClick(0);
                rows=draft(parent);
                check(parent.opens==2 && rows.size()==7 && afterFirst.equals(states(rows.subList(0,5))),
                        "Second Add uses current draft, hides 2/3 and preserves all previous snapshots");
                check(rows.get(5).getPhuTung().getMaPhuTung().equals(code(4))
                        && rows.get(6).getPhuTung().getMaPhuTung().equals(code(5)),"Second nested picker appends new codes 4/5");
                Method save=VatTuDichVuDialog.class.getDeclaredMethod("luu"); save.setAccessible(true); save.invoke(parent);
                check(parent.getKetQua().size()==7 && before.equals(states(parent.getKetQua().subList(0,3)))
                        && before.equals(states(originals)),
                        "Nested parent saves both batches with historical snapshots intact despite unused catalog overflow, supplement="+supplement);
            } finally { parent.dispose(); }
        }
    }

    @SuppressWarnings("unchecked")
    private static List<ChiTietBaoGia> draft(VatTuDichVuDialog parent) throws Exception {
        Field f=VatTuDichVuDialog.class.getDeclaredField("banNhap"); f.setAccessible(true);
        return (List<ChiTietBaoGia>)f.get(parent);
    }

    private static void exclusionPages(boolean supplement) throws Exception {
        FakeDAO dao = new FakeDAO();
        for (int i=14;i<102;i++) dao.catalog.add(part(i));
        List<ChiTietBaoGia> existing = new ArrayList<>(historicalRows());
        existing.add(snapshot(OTHER_SERVICE,part(2),1,15));
        existing.add(snapshot(OTHER_SERVICE,part(2),2,25));
        existing.add(snapshot(null,part(3),1,35));
        List<SnapshotState> before = states(existing);
        dao.expectedExclusions = Set.of(code(0),code(1));
        // Neither hidden catalog price may be evaluated when confirming unrelated new codes.
        for (int i=0;i<2;i++) {
            dao.catalog.get(i).setGiaBan(Long.MAX_VALUE);
            dao.catalog.get(i).setThueSuatVAT(10000);
            dao.catalog.get(i).setTenPhuTung("Tên danh mục riêng đã thêm #"+i);
        }
        ChonPhuTungDialog d = open(dao,existing,supplement);
        try {
            check(dao.lastCount==100 && dao.countExclusions.equals(dao.pageExclusions),
                    "Duplicate historical codes count once: 102 catalog - 2 excluded = 100, supplement="+supplement);
            for (int page=1;page<=10;page++) {
                assertPage(d,dao,page,100,10);
                for (int offset=0;offset<10;offset++) check(row(d,2+(page-1)*10+offset)!=null,
                        "Exclusions applied BEFORE paging: full ordered page "+page+", supplement="+supplement);
                check(row(d,0)==null && row(d,1)==null,"All snapshots hidden on every page regardless of name/unit/price/VAT/DaChon");
                if (page==1) {
                    check(row(d,2)!=null && row(d,3)!=null,"Other-service and unlinked rows do not exclude codes");
                    check(labels(row(d,2)).stream().anyMatch(s -> s!=null && s.contains("Đã có 3")),
                            "Stock map still aggregates all other-service snapshots");
                    select(d,2); qty(d,2).setText("7.01");
                    ((JButton)get(d,"btnChon")).doClick(0);
                    check(d.getDanhSachKetQua()==null && error(d).contains("tồn"),
                            "Other-service existing 3 + new 7.01 still exceeds stock");
                    qty(d,2).setText("1");
                }
                if (page<10) page(d,"Sau ›");
            }
            select(d,101);
            JTextField search = (JTextField)get(d,"txtTim");
            JComboBox<?> type = (JComboBox<?>)get(d,"cmbLoai");
            JComboBox<?> brand = (JComboBox<?>)get(d,"cmbHang");
            for (int i=0;i<2;i++) {
                search.setText(code(i)); search.postActionEvent();
                assertPage(d,dao,1,0,0);
                type.setSelectedItem(dao.catalog.get(i).getLoaiSanPham());
                brand.setSelectedItem(dao.catalog.get(i).getHangSanXuat());
                assertPage(d,dao,1,0,0);
                ((JCheckBox)get(d,"chkConHang")).doClick(0);
                assertPage(d,dao,1,0,0);
                search.setText(dao.catalog.get(i).getTenPhuTung()); search.postActionEvent();
                assertPage(d,dao,1,0,0);
                type.setSelectedIndex(0); brand.setSelectedIndex(0);
                ((JCheckBox)get(d,"chkConHang")).doClick(0);
            }
            search.setText(""); search.postActionEvent();
            type.setSelectedItem("Dầu nhớt"); assertPage(d,dao,1,50,10);
            brand.setSelectedItem("Toyota"); assertPage(d,dao,1,50,10);
            type.setSelectedIndex(0); brand.setSelectedIndex(0);
            check(((JLabel)get(d,"lblDaChon")).getText().equals("Đã chọn 2"),"Filter exclusions never clear new-code batch selection");
            ((JButton)get(d,"btnChon")).doClick(0);
            List<ChiTietBaoGia> result = d.getDanhSachKetQua();
            check(result!=null && result.size()==2 && result.get(0).getPhuTung().getMaPhuTung().equals(code(2))
                    && result.get(1).getPhuTung().getMaPhuTung().equals(code(101)),
                    "Only new codes confirmed; unused excluded catalog overflow ignored, supplement="+supplement);
            check(before.equals(states(existing)),"No historical snapshot mutated by filtering, stock failure or successful add");
        } finally { d.dispose(); }
    }

    private static void assertPage(ChonPhuTungDialog d,FakeDAO dao,int page,int count,int cards) throws Exception {
        Container pagination = (Container)get(d,"pnlTrang");
        check(dao.lastCount==count && dao.lastPage==page,"Count/page DAO queries use filtered totals");
        check(((Container)get(d,"pnlDanhSach")).getComponentCount()==cards,"Expected complete page card count: "+cards);
        check(labels(pagination).contains("Trang "+page+" / "+Math.max(1,(count+9)/10)),"Pagination reflects exclusion count");
        check(button(pagination,"Sau ›").isEnabled()==(page<Math.max(1,(count+9)/10))
                && button(pagination,"‹ Trước").isEnabled()==(page>1),"Pagination navigation boundaries");
    }

    private static void exclusionReopen(boolean supplement) throws Exception {
        FakeDAO dao = new FakeDAO();
        List<ChiTietBaoGia> original = historicalRows();
        List<ChiTietBaoGia> draft = new ArrayList<>(original);
        List<SnapshotState> before = states(original);
        dao.expectedExclusions = Set.of(code(0),code(1));
        ChonPhuTungDialog d = open(dao,draft,supplement);
        try { check(row(d,0)==null && row(d,1)==null,"Initial open hides historical codes"); }
        finally { d.dispose(); }
        draft.remove(0); // Another historical snapshot still holds PT00.
        d = open(dao,draft,supplement);
        try { check(row(d,0)==null,"Removing only one of multiple historical snapshots keeps code excluded"); }
        finally { d.dispose(); }
        draft.removeIf(r -> r.getPhuTung().getMaPhuTung().equals(code(0)));
        dao.expectedExclusions = Set.of(code(1));
        d = open(dao,draft,supplement);
        try {
            assertPage(d,dao,1,13,10);
            check(row(d,0)!=null && row(d,1)==null,"Reopening after last same-code row removed makes code available");
            select(d,0); ((JButton)get(d,"btnChon")).doClick(0);
            check(d.getDanhSachKetQua()!=null && d.getDanhSachKetQua().get(0).getDonGia()==101
                    && d.getDanhSachKetQua().get(0).getThueSuatVAT()==8250,
                    "Re-added removed code uses current catalog snapshot, supplement="+supplement);
            check(before.equals(states(original)),"Removing draft rows and reopening never mutates source snapshots");
        } finally { d.dispose(); }
        dao = new FakeDAO();
        dao.catalog.get(2).setGiaBan(Long.MAX_VALUE); dao.catalog.get(2).setThueSuatVAT(10000);
        dao.expectedExclusions = Set.of(code(0),code(1));
        d = open(dao,original,supplement);
        try {
            select(d,2); ((JButton)get(d,"btnChon")).doClick(0);
            check(d.getDanhSachKetQua()==null && error(d).contains("giới hạn"),"NEW code still validates catalog VAT overflow");
            check(before.equals(states(original)),"New-code overflow leaves every historical snapshot intact");
        } finally { d.dispose(); }
    }

    private static void exclusionEmpty(boolean supplement) throws Exception {
        FakeDAO dao = new FakeDAO();
        List<ChiTietBaoGia> existing = new ArrayList<>();
        for (int i=0;i<14;i++) existing.add(new ChiTietBaoGia("OLD"+i,null,sameService(),part(i),
                "Cũ "+i,i%2==0 ? "lít" : "cái",1,20,i%2==0,i%2==0 ? 0 : 8250));
        List<SnapshotState> before = states(existing);
        dao.expectedExclusions = existing.stream().map(r -> r.getPhuTung().getMaPhuTung())
                .collect(java.util.stream.Collectors.toSet());
        ChonPhuTungDialog d = open(dao,existing,supplement);
        try {
            assertPage(d,dao,1,0,0);
            check(error(d).contains("Không tìm thấy") && !((JButton)get(d,"btnChon")).isEnabled(),
                    "All catalog codes already present: explicit empty state and confirmation disabled");
            check(((JLabel)get(d,"lblDaChon")).getText().equals("Đã chọn 0"),"Empty result has zero selected codes");
            invoke(d,"xacNhan");
            check(d.getDanhSachKetQua()==null && before.equals(states(existing)),"Empty confirm cannot export or mutate snapshots");
        } finally { d.dispose(); }
    }

    private static void exclusions() throws Exception {
        for (boolean supplement : List.of(false,true)) {
            exclusionPages(supplement);
            exclusionReopen(supplement);
            exclusionEmpty(supplement);
        }
    }

    // Exclusion scenarios deliberately use distinct entity instances with equal service/code IDs.
    private static DichVu sameService() {
        return new DichVu(SERVICE.getMaDichVu(),"Autre snapshot service","Bảo dưỡng",
                new KyNang("KN","Máy",""),"Lần",200,30,"",true);
    }

    private static List<ChiTietBaoGia> historicalRows() {
        return List.of(snapshot(part(0),1,20),
                new ChiTietBaoGia("H2",null,sameService(),part(0),"Tên khác","cái",2,30,false,8250),
                new ChiTietBaoGia("H3",null,sameService(),part(1),"Chưa duyệt","bộ",1,40,false,10000));
    }

    private record SnapshotState(String id, Object quote, DichVu service, PhuTung part,
            String name, String unit, double quantity, long price, long vat, boolean selected, long total) {
        static SnapshotState of(ChiTietBaoGia row) {
            return new SnapshotState(row.getMaChiTiet(),row.getBaoGia(),row.getDichVu(),row.getPhuTung(),
                    row.getTenHangMuc(),row.getDonViTinh(),row.getSoLuong(),row.getDonGia(),
                    row.getThueSuatVAT(),row.isDaChon(),row.getThanhTien());
        }
    }

    private static List<SnapshotState> states(List<ChiTietBaoGia> rows) {
        return rows.stream().map(SnapshotState::of).toList();
    }

    private static void verifyRobot() throws Exception {
        AtomicReference<ChonPhuTungDialog> ref = new AtomicReference<>();
        try {
            edt(() -> ref.set(open(new FakeDAO(),List.of())));
            Robot robot = new Robot(); robot.setAutoDelay(100); robot.waitForIdle(); robot.delay(700);
            AtomicReference<Point> p = new AtomicReference<>();
            edt(() -> { JCheckBox chk = (JCheckBox)named(row(ref.get(),0),"chon:PT00"); p.set(chk.getLocationOnScreen()); p.get().translate(chk.getWidth()/2,chk.getHeight()/2); });
            robot.mouseMove(p.get().x,p.get().y); robot.mousePress(InputEvent.BUTTON1_DOWN_MASK); robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK); robot.waitForIdle();
            edt(() -> check(checked(ref.get(),0) && ref.get().getDanhSachKetQua() == null, "Robot checkbox toggles without adding"));
            edt(() -> checkCardColor(ref.get(), 0, true, "Real checkbox click paints selected card"));
            edt(() -> { JPanel card = row(ref.get(),0); p.set(card.getLocationOnScreen()); p.get().translate(100,15); });
            robot.mouseMove(p.get().x,p.get().y); robot.mousePress(InputEvent.BUTTON1_DOWN_MASK); robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK); robot.waitForIdle();
            edt(() -> check(checked(ref.get(),0) && ref.get().getDanhSachKetQua() == null, "Robot row click never adds"));
            edt(() -> { qty(ref.get(), 1).requestFocusInWindow(); });
            robot.waitForIdle(); robot.delay(200);
            edt(() -> {
                check(qty(ref.get(), 1).isFocusOwner(), "Focus moved to an unchecked row quantity");
                checkCardColor(ref.get(), 0, true, "Selected row stays green after focus leaves");
                checkCardColor(ref.get(), 1, false, "Focus alone does not paint unchecked row green");
            });
            edt(() -> { qty(ref.get(),0).setText("raw invalid"); page(ref.get(),"Sau ›"); ((JButton)get(ref.get(),"btnChon")).doClick(0); });
            robot.waitForIdle(); robot.delay(200);
            edt(() -> check(qty(ref.get(),0).isFocusOwner() && qty(ref.get(),0).getText().equals("raw invalid"),
                    "Hidden error gets actual desktop focus after layout without losing raw input"));
        } finally { edt(() -> { if (ref.get()!=null) ref.get().dispose(); }); }
    }

    private static ChiTietBaoGia snapshot(PhuTung p,double q,long price) { return snapshot(SERVICE,p,q,price); }
    private static ChiTietBaoGia snapshot(DichVu service,PhuTung p,double q,long price) {
        return new ChiTietBaoGia(null,null,service,p,"Tên snapshot cũ","lít",q,price,true,0);
    }
    private static void checkCardColor(ChonPhuTungDialog d, int i, boolean selected, String message) {
        JPanel card = row(d, i);
        javax.swing.border.CompoundBorder border = (javax.swing.border.CompoundBorder) card.getBorder();
        javax.swing.border.LineBorder line = (javax.swing.border.LineBorder) border.getOutsideBorder();
        check(card.isOpaque() && card.getBackground().equals(selected ? ThemeFlatLaf.MAU_CHINH_NHE : ThemeFlatLaf.MAU_NEN_THE)
                        && line.getLineColor().equals(selected ? ThemeFlatLaf.MAU_CHINH_VIEN : ThemeFlatLaf.MAU_VIEN), message);
    }
    private static ChonPhuTungDialog open(FakeDAO dao,List<ChiTietBaoGia> existing) {
        ChonPhuTungDialog d = new ChonPhuTungDialog(null,SERVICE,existing,dao);
        d.setModalityType(Dialog.ModalityType.MODELESS); d.setVisible(true); d.toFront(); return d;
    }
    private static ChonPhuTungDialog open(FakeDAO dao,List<ChiTietBaoGia> existing,boolean supplement) {
        ChonPhuTungDialog d = new ChonPhuTungDialog(null,SERVICE,existing,supplement,dao);
        d.setModalityType(Dialog.ModalityType.MODELESS); d.setVisible(true); d.toFront(); return d;
    }
    private static String code(int i) { return "PT" + String.format("%02d",i); }
    private static JPanel row(ChonPhuTungDialog d,int i) { return (JPanel)named(d,"vatTu:"+code(i)); }
    private static JTextField qty(ChonPhuTungDialog d,int i) { return (JTextField)named(d,"luong:"+code(i)); }
    private static boolean checked(ChonPhuTungDialog d,int i) { return ((JCheckBox)named(d,"chon:"+code(i))).isSelected(); }
    private static void select(ChonPhuTungDialog d,int i) { ((JCheckBox)named(d,"chon:"+code(i))).doClick(0); }
    private static void page(ChonPhuTungDialog d,String text) throws Exception { button((Container)get(d,"pnlTrang"),text).doClick(0); }
    private static String error(Object d) throws Exception { return ((JLabel)get(d,"lblTrangThai")).getText(); }
    private static Object get(Object d,String n) throws Exception { Field f=ChonPhuTungDialog.class.getDeclaredField(n); f.setAccessible(true); return f.get(d); }
    private static void invoke(Object d,String n) throws Exception { Method m=ChonPhuTungDialog.class.getDeclaredMethod(n); m.setAccessible(true); m.invoke(d); }
    private static Component named(Container c,String n) { for(Component x:c.getComponents()) { if(n.equals(x.getName())) return x; if(x instanceof Container y) { Component z=named(y,n); if(z!=null)return z; } } return null; }
    private static JButton button(Container c,String n) { for(Component x:c.getComponents()) { if(x instanceof JButton b && n.equals(b.getText()))return b; if(x instanceof Container y) { JButton z=button(y,n);if(z!=null)return z; } } return null; }
    private static List<String> labels(Container c) { List<String> all=new ArrayList<>(); for(Component x:c.getComponents()) { if(x instanceof JLabel l)all.add(l.getText()); if(x instanceof Container y)all.addAll(labels(y)); } return all; }
    private static void layout(Container c) { c.doLayout(); for(Component x:c.getComponents())if(x instanceof Container y)layout(y); }
    private interface Work { void run() throws Exception; }
    private static void edt(Work work) throws Exception { AtomicReference<Throwable> error=new AtomicReference<>(); SwingUtilities.invokeAndWait(() -> { try { work.run(); }catch(Throwable t){error.set(t);} }); if(error.get()!=null)throw new AssertionError(error.get()); }
    private static void check(boolean yes,String message) { assertions++; if(!yes)throw new AssertionError(message); }
}