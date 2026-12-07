import dao.DichVuDAO;
import entity.DichVu;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import ui.screen.letan.BanGiaoXePanel;
import utils.DinhDangUtil;

/** Service-only supplement form/preview/read pagination; headless, no real DB. */
public final class VatSupplementSmoke {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        kiemTraTien();
        kiemTraPhanTrang();
        SwingUtilities.invokeAndWait(() -> {
            try { kiemTraForm(); } catch (Exception ex) { throw new AssertionError(ex); }
        });
        System.out.println("PASS VatSupplementSmoke: " + assertions + " assertions (headless/fake catalog, no DB)");
    }

    private static void kiemTraTien() throws Exception {
        for (String raw : List.of("100000", "100.000", "100,000", " 100000 ")) {
            check((Long) goi(BanGiaoXePanel.class, null, "docTienCong", new Class<?>[] {String.class}, raw) == 100000L, "Read pre-tax integer " + raw);
        }
        for (String raw : new String[] {null, "", "0", "-1", "1,5", "1.5", "1e5", "1.000,000", "NaN", "9223372036854775808"}) {
            chan(() -> goi(BanGiaoXePanel.class, null, "docTienCong", new Class<?>[] {String.class}, raw));
        }
        String preview = (String) goi(BanGiaoXePanel.class, null, "xemTruocBoSung", new Class<?>[] {long.class, long.class}, 101L, 8250L);
        check(preview.contains("8.25%") && preview.contains(DinhDangUtil.dinhDangTien(8))
                && preview.contains(DinhDangUtil.dinhDangTien(109)), "Exact rounded VAT and total");
        String zero = (String) goi(BanGiaoXePanel.class, null, "xemTruocBoSung", new Class<?>[] {long.class, long.class}, 100L, 0L);
        check(zero.contains("0%") && zero.contains(DinhDangUtil.dinhDangTien(100)), "Zero VAT retained without global tax");
        try {
            goi(BanGiaoXePanel.class, null, "xemTruocBoSung", new Class<?>[] {long.class, long.class}, Long.MAX_VALUE, 10000L);
            throw new AssertionError("Must detect overflow");
        } catch (InvocationTargetException ex) { check(ex.getCause() instanceof ArithmeticException, "Gross overflow blocked"); }
    }

    private static void kiemTraPhanTrang() throws Exception {
        List<DichVu> all = new ArrayList<>(); for (int i = 0; i < 23; i++) all.add(dv(i, true));
        int[] calls = {0};
        DichVuDAO fake = new DichVuDAO() {
            @Override public List<DichVu> layDanhSachPhanTrang(String key, String skill, String active, int page, int size) {
                check(!SwingUtilities.isEventDispatchThread(), "Catalog reads off EDT");
                check("DANG_AP_DUNG".equals(active) && size == 10 && page == ++calls[0], "Active catalog ordered full pagination");
                return all.subList((page - 1) * size, Math.min(page * size, all.size()));
            }
        };
        @SuppressWarnings("unchecked") List<DichVu> read = (List<DichVu>) goi(BanGiaoXePanel.class, null, "taiDichVuBoSung", new Class<?>[] {DichVuDAO.class}, fake);
        check(read.size() == 23 && calls[0] == 3 && read.get(22).getMaDichVu().equals("DV22"), "Loads beyond first page through exhaustion");
        DichVuDAO empty = new DichVuDAO() {
            @Override public List<DichVu> layDanhSachPhanTrang(String a, String b, String c, int p, int s) { return List.of(); }
        };
        check(((List<?>) goi(BanGiaoXePanel.class, null, "taiDichVuBoSung", new Class<?>[] {DichVuDAO.class}, empty)).isEmpty(), "Empty catalog returns no selectable service");
        DichVuDAO error = new DichVuDAO() {
            @Override public List<DichVu> layDanhSachPhanTrang(String a, String b, String c, int p, int s) throws SQLException { throw new SQLException("fake unavailable"); }
        };
        try {
            goi(BanGiaoXePanel.class, null, "taiDichVuBoSung", new Class<?>[] {DichVuDAO.class}, error);
            throw new AssertionError("Read error must not allow submission");
        } catch (InvocationTargetException ex) { check(ex.getCause() instanceof SQLException, "Catalog errors propagate to UI error handling"); }
    }

    private static void kiemTraForm() throws Exception {
        Class<?> type = Class.forName("ui.screen.letan.BanGiaoXePanel$FormBoSung");
        Constructor<?> ctor = type.getDeclaredConstructor(List.class); ctor.setAccessible(true);
        Object form = ctor.newInstance(List.of(dv(1, true), dv(2, false), dv(3, true)));
        @SuppressWarnings("unchecked") JComboBox<DichVu> combo = (JComboBox<DichVu>) lay(form, "cmbDichVu");
        JTextField money = (JTextField) lay(form, "txtTienCong");
        JLabel vat = (JLabel) lay(form, "lblVAT"), total = (JLabel) lay(form, "lblTong");
        JTextArea desc = (JTextArea) lay(form, "txaMoTa"), result = (JTextArea) lay(form, "txaXuLy");
        check(combo.getItemCount() == 2, "Inactive service excluded");
        check(combo.getSelectedItem() == null, "User must explicitly select service");
        chan(() -> goi(type, form, "kiemTra", new Class<?>[0]));
        combo.setSelectedIndex(0);
        check(money.getText().equals("100000") && money.isEditable(), "Prefill catalog price but allow agreed labor amount");
        check(vat.getText().contains("8.25%") && vat.getText().contains("chỉ đọc"), "Selected VAT visible read-only");
        chan(() -> goi(type, form, "kiemTra", new Class<?>[0]));
        desc.setText("Khách yêu cầu công sửa thêm"); result.setText("Công sửa đã hoàn tất, nghiệm thu đạt");
        money.setText("101");
        check(total.getText().contains(DinhDangUtil.dinhDangTien(109)), "Preview reacts to agreed pre-tax edit");
        check((Long) goi(type, form, "kiemTra", new Class<?>[0]) == 101, "Submission sends base amount, not gross");
        money.setText("9223372036854775807"); chan(() -> goi(type, form, "kiemTra", new Class<?>[0]));
        money.setText("101"); desc.setText("x".repeat(1001)); chan(() -> goi(type, form, "kiemTra", new Class<?>[0]));
        check(money.getText().equals("101") && result.getText().contains("nghiệm thu"), "Validation preserves entered content");
        combo.setSelectedIndex(1);
        check(money.getText().equals("100000"), "Changing service refreshes catalog pre-tax price");
    }

    private static DichVu dv(int i, boolean active) {
        return new DichVu("DV" + i, "Công " + i, "Nhóm", null, "Lần", 100000, 30, "", active, 8250L);
    }
    private static Object lay(Object o, String name) throws Exception { Field f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); }
    private static Object goi(Class<?> type, Object o, String name, Class<?>[] types, Object... args) throws Exception {
        Method m = type.getDeclaredMethod(name, types); m.setAccessible(true); return m.invoke(o, args);
    }
    private interface Thu { void chay() throws Exception; }
    private static void chan(Thu action) throws Exception {
        try { action.chay(); throw new AssertionError("Invalid input must be blocked"); }
        catch (InvocationTargetException ex) { check(ex.getCause() instanceof IllegalArgumentException, "Invalid input blocked before write"); }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); assertions++; }
}