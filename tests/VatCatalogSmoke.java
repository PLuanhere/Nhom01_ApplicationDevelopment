import dao.DichVuDAO;
import dao.PhuTungDAO;
import entity.DichVu;
import entity.PhuTung;
import entity.TaiKhoan;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JTable;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import session.SessionNguoiDung;
import ui.component.ThemeFlatLaf;
import ui.dialog.quanly.DichVuDialog;
import ui.dialog.quanly.PhuTungDialog;
import ui.screen.quanly.DichVuPanel;
import ui.screen.quanly.KhoVatTuPanel;

/** Smoke test VAT danh mục, không kết nối SQL, không mở cửa sổ. */
public final class VatCatalogSmoke {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        kiemTraParser(DichVuDialog.class);
        kiemTraParser(PhuTungDialog.class);
        kiemTraQuyenDAO();
        SwingUtilities.invokeAndWait(() -> {
            ThemeFlatLaf.caiDat();
            try {
                kiemTraBang();
            } catch (Exception ex) {
                throw new AssertionError(ex);
            } finally {
                SessionNguoiDung.dangXuat();
            }
        });
        System.out.println("PASS VatCatalogSmoke: " + assertions + " assertions (no DB)");
    }

    private static void kiemTraParser(Class<?> dialog) throws Exception {
        Method doc = dialog.getDeclaredMethod("docThueSuatVAT", String.class);
        doc.setAccessible(true);
        String[][] hopLe = {{"0", "0.00"}, {"100", "100.00"}, {"100.00", "100.00"},
                {"8", "8.00"}, {"10", "10.00"}, {"8.25", "8.25"}, {" 8,25 ", "8.25"},
                {"0.01", "0.01"}, {"99,99", "99.99"}, {"8.5", "8.50"}};
        for (String[] cap : hopLe) {
            long value = (Long) doc.invoke(null, cap[0]);
            check(value == entity.TinhTienVAT.docThueSuat(cap[1]), dialog.getSimpleName() + " exact " + cap[0]);
        }
        String[] sai = {null, "", " ", "-1", "+8", "100.01", "101", "999", "8.001", "8.000",
                "NaN", "Infinity", "1e1", "1E+1", "8%", "8 25", "8.", ".25", "8,2.5", "0.001"};
        for (String raw : sai) {
            try {
                doc.invoke(null, raw);
                throw new AssertionError("Phải chặn VAT: " + raw);
            } catch (InvocationTargetException ex) {
                check(ex.getCause() instanceof IllegalArgumentException, "Chặn đầu vào " + raw);
            }
        }
    }

    private static void kiemTraQuyenDAO() throws Exception {
        for (String vaiTro : new String[] {null, "LE_TAN", "NHAN_VIEN_KIEM_TRA", "NHAN_VIEN_SUA_CHUA"}) {
            SessionNguoiDung.dangXuat();
            if (vaiTro != null) {
                TaiKhoan taiKhoan = new TaiKhoan();
                taiKhoan.setVaiTro(vaiTro);
                SessionNguoiDung.dangNhap(taiKhoan);
            }
            chanGhi(() -> new DichVuDAO().themDichVu(null));
            chanGhi(() -> new DichVuDAO().capNhatDichVu(null));
            chanGhi(() -> new PhuTungDAO().themPhuTung(null));
            chanGhi(() -> new PhuTungDAO().capNhatPhuTung(null));
        }
        SessionNguoiDung.dangXuat();
    }

    private static void chanGhi(GhiDAO ghi) throws Exception {
        try {
            ghi.chay();
            throw new AssertionError("DAO phải chặn trước truy cập DB");
        } catch (SQLException ex) {
            check(ex.getMessage().startsWith("Chỉ tài khoản Quản lý"), "DAO kiểm tra đúng quyền trước DB");
        }
    }

    private static void kiemTraBang() throws Exception {
        TaiKhoan quanLy = new TaiKhoan();
        quanLy.setVaiTro("QUAN_LY");
        SessionNguoiDung.dangNhap(quanLy);
        DichVu dv = new DichVu("DVTEST", "Dịch vụ test", "Nhóm test", null, "Lần", 100000, 30, "", true);
        dv.setThueSuatVAT(8250L);
        DichVuPanel dichVu = new DichVuPanel();
        napBang(dichVu, "capNhatBang", List.of(dv));
        JTable tblDV = bang(dichVu, "tblDichVu");
        check(tblDV.getModel().getColumnCount() == 8, "Bảng dịch vụ thêm một cột");
        check("Đang áp dụng".equals(tblDV.getModel().getValueAt(0, 5)), "Giữ index hiệu lực dịch vụ");
        check(tblDV.getModel().isCellEditable(0, 6), "Giữ index thao tác dịch vụ");
        check("8.25".equals(tblDV.getModel().getValueAt(0, 7)), "Hiển thị VAT dịch vụ chính xác");
        check(tblDV.convertColumnIndexToModel(5) == 7, "VAT dịch vụ hiển thị sau giá");
        check(tblDV.getModel().getColumnName(4).contains("CHƯA VAT"), "Giá dịch vụ chưa VAT");

        PhuTung pt = new PhuTung("PTTEST", "Vật tư test", "Phụ tùng", "", "cái", 1000, 2000,
                10, 2, 1, "", true);
        pt.setThueSuatVAT(0L);
        KhoVatTuPanel kho = new KhoVatTuPanel(null);
        napBang(kho, "capNhatBangKho", List.of(pt));
        JTable tblKho = bang(kho, "tblKho");
        check(tblKho.getModel().getColumnCount() == 10, "Bảng kho thêm một cột");
        check("10 cái".equals(tblKho.getModel().getValueAt(0, 4)), "Giữ index tồn thực tế");
        check("2 cái".equals(tblKho.getModel().getValueAt(0, 5)), "Giữ index giữ chỗ");
        check("8 cái".equals(tblKho.getModel().getValueAt(0, 6)), "Giữ index khả dụng");
        check("Còn hàng".equals(tblKho.getModel().getValueAt(0, 7)), "Giữ index trạng thái");
        check(tblKho.getModel().isCellEditable(0, 8), "Giữ index thao tác kho");
        check("0".equals(tblKho.getModel().getValueAt(0, 9)), "Hiển thị VAT 0 rõ ràng");
        check(tblKho.convertColumnIndexToModel(4) == 9, "VAT kho hiển thị sau giá");
        check(tblKho.getModel().getColumnName(3).contains("CHƯA VAT"), "Giá bán chưa VAT");
        kiemTraBoCuc(dichVu, tblDV, 7);
        kiemTraBoCuc(kho, tblKho, 9);
        SessionNguoiDung.dangXuat();
        check(!tblDV.getModel().isCellEditable(0, 6), "Dịch vụ kiểm tra lại quyền khi sửa");
    }

    private static void napBang(Object panel, String tenHam, List<?> duLieu) throws Exception {
        Method method = panel.getClass().getDeclaredMethod(tenHam, List.class, int.class);
        method.setAccessible(true);
        method.invoke(panel, duLieu, duLieu.size());
    }

    private static JTable bang(Object panel, String tenBien) throws Exception {
        Field field = panel.getClass().getDeclaredField(tenBien);
        field.setAccessible(true);
        return (JTable) field.get(panel);
    }

    private static void kiemTraBoCuc(JComponent panel, JTable table, int cotVAT) {
        // Headless panel khong addNotify: gan header nhu JTable lam khi hien thi.
        JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, table);
        scroll.setColumnHeaderView(table.getTableHeader());
        for (int[] kichThuoc : new int[][] {{1280, 768}, {1440, 900}}) {
            panel.setSize(kichThuoc[0], kichThuoc[1]);
            sapXep(panel);
            table.setSize(table.getParent().getWidth(), table.getPreferredSize().height);
            table.doLayout();
            sapXep(panel);
            int cotHienThi = table.convertColumnIndexToView(cotVAT);
            Rectangle vat = table.getCellRect(0, cotHienThi, true);
            check(vat.width >= 40 && vat.height >= 30, "VAT có vùng hiển thị tại " + kichThuoc[0]);
            check(vat.x >= 0 && vat.x + vat.width <= table.getWidth(), "VAT không tràn bảng tại " + kichThuoc[0]);
            Component renderer = table.prepareRenderer(table.getCellRenderer(0, cotHienThi), 0, cotHienThi);
            check(renderer.getPreferredSize().width <= vat.width, "VAT không cắt giá trị tại " + kichThuoc[0]);
            check(table.getParent().getHeight() >= table.getRowHeight(), "Bảng đủ cao tại " + kichThuoc[0]);
            check(table.getTableHeader().getHeight() >= table.getTableHeader().getPreferredSize().height,
                    "Header giá chưa VAT không cắt chiều cao tại " + kichThuoc[0]);
        }
    }

    private static void sapXep(Container cha) {
        cha.doLayout();
        for (Component con : cha.getComponents()) {
            if (con instanceof Container container) sapXep(container);
        }
    }

    private static void check(boolean dieuKien, String thongBao) {
        if (!dieuKien) throw new AssertionError(thongBao);
        assertions++;
    }

    private interface GhiDAO {
        void chay() throws SQLException;
    }
}