import entity.HoSoLeTan;
import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.Xe;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import ui.component.PhanTrangPanel;
import ui.component.TheBoGocPanel;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.HoSoLeTanPanel;

/** Kiểm tra bố cục và sự kiện hồ sơ tiếp nhận trên EDT, không kết nối DB. */
public final class ReceptionTableLayoutSmoke {
    private ReceptionTableLayoutSmoke() { }

    private static final class PanelKhongDb extends HoSoLeTanPanel {
        private int soLanTai;

        PanelKhongDb(Consumer<HoSoLeTan> moChiTiet) {
            super(() -> { }, moChiTiet);
        }

        @Override public void lamMoi() { soLanTai++; }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SwingUtilities.invokeAndWait(() -> {
            ThemeFlatLaf.caiDat();
            try {
                kiemTra();
            } catch (ReflectiveOperationException | IOException ex) {
                throw new AssertionError(ex);
            }
        });
    }

    private static void kiemTra() throws ReflectiveOperationException, IOException {
        AtomicReference<HoSoLeTan> daMo = new AtomicReference<>();
        PanelKhongDb panel = new PanelKhongDb(daMo::set);
        JTextField tim = (JTextField) doc(panel, "txtTim");
        JComboBox<?> loc = (JComboBox<?>) doc(panel, "cmbTrangThai");
        JTable bang = (JTable) doc(panel, "tbl");
        PhanTrangPanel trang = (PhanTrangPanel) doc(panel, "pnlTrang");
        Container thanhLoc = tim.getParent();
        Container khung = thanhLoc.getParent();
        check(khung instanceof TheBoGocPanel && loc.getParent() == thanhLoc,
                "Tìm kiếm và bộ lọc giai đoạn nằm chung trên đầu khung bảng");
        check(loc.getItemCount() == 3 && !coNut(panel, "Tất cả") && !coNut(panel, "Chờ kiểm tra")
                        && !coNut(panel, "Đã hủy"), "Ba nút giai đoạn được thay bằng một dropdown");
        check(SwingUtilities.isDescendingFrom(trang, khung)
                        && SwingUtilities.isDescendingFrom(bang, khung)
                        && ((BorderLayout) panel.getLayout()).getLayoutComponent(BorderLayout.SOUTH) == null,
                "Bảng, thanh lọc và phân trang cùng một khung, không còn phân trang bên ngoài");
        for (int rong : new int[] {850, 1200}) {
            thanhLoc.setSize(rong, thanhLoc.getPreferredSize().height);
            thanhLoc.doLayout();
            Component truoc = null;
            for (Component c : thanhLoc.getComponents()) {
                check(c.getY() == tim.getY() && c.getX() + c.getWidth() <= rong
                                && (truoc == null || c.getX() == truoc.getX() + truoc.getWidth() + 8),
                        "Cụm tìm/lọc không tách hoặc tràn ở chiều rộng " + rong);
                truoc = c;
            }
        }

        gan(panel, "trang", 3);
        loc.setSelectedIndex(1);
        check("CHO_KIEM_TRA".equals(doc(panel, "trangThai")) && (int) doc(panel, "trang") == 1
                && panel.soLanTai == 1, "Đổi bộ lọc tải một lần và về trang 1");
        Method dongBo = HoSoLeTanPanel.class.getDeclaredMethod("dongBoBoLoc", Map.class);
        dongBo.setAccessible(true);
        dongBo.invoke(panel, Map.of("", 25, "CHO_KIEM_TRA", 12, "DA_HUY", 3));
        check("Chờ kiểm tra (12)".equals(loc.getSelectedItem()) && panel.soLanTai == 1,
                "Giữ số lượng theo giai đoạn, không tải lặp khi đồng bộ dropdown");
        panel.moToanBo("HOM_NAY");
        check("Tiếp nhận hôm nay".equals(loc.getSelectedItem()) && loc.getItemCount() == 4,
                "Lối tắt hôm nay hiển thị đúng, không giả thành Tất cả");
        panel.moToanBo("DANG_SUA_CHUA");
        check("Đang sửa chữa".equals(loc.getSelectedItem()), "Giữ lối tắt giai đoạn ngoài bộ lọc tại quầy");
        panel.moLichSu("XE001");
        check("XE001".equals(doc(panel, "maXe")) && loc.getSelectedIndex() == 0
                        && loc.getItemCount() == 3, "Giữ lọc lịch sử theo xe");
        tim.setText("51A");
        gan(panel, "trang", 2);
        tim.postActionEvent();
        check((int) doc(panel, "trang") == 1 && "XE001".equals(doc(panel, "maXe")),
                "Enter tìm kiếm về trang 1 và giữ lịch sử xe");
        nut(panel, "Làm mới").doClick();
        check(tim.getText().isEmpty() && "".equals(doc(panel, "maXe"))
                        && "".equals(doc(panel, "trangThai")), "Làm mới xóa tìm kiếm và bộ lọc xe/giai đoạn");
        trang.capNhatDuLieu(1, 25);
        nut(trang, "Sau ›").doClick();
        check((int) doc(panel, "trang") == 2, "Phân trang trong bảng vẫn chuyển tới trang 2");
        nut(trang, "‹ Trước").doClick();
        check((int) doc(panel, "trang") == 1, "Giữ thao tác về trang trước");

        KhachHang khach = new KhachHang("KH001", "Khách kiểm thử", "0900000000");
        Xe xe = new Xe("XE001", khach, "51A-12345", "Toyota", "Vios");
        PhieuTiepNhan phieu = new PhieuTiepNhan("HS001", xe, 0, "", "", "",
                LocalDateTime.of(2026, 12, 5, 9, 0), null, "", null);
        HoSoLeTan hoSo = new HoSoLeTan(phieu, "CHO_KIEM_TRA", null, 0, 0, false);
        HoSoLeTan hoSoKhac = new HoSoLeTan(phieu, "DA_HUY", null, 0, 0, false);
        gan(panel, "danhSach", List.of(hoSo, hoSoKhac));
        DefaultTableModel mau = (DefaultTableModel) bang.getModel();
        mau.addRow(new Object[] {"HS002", "51A-12345", "Khách B"});
        mau.addRow(new Object[] {"HS001", "51A-12345", "Khách A"});
        JButton xem = nut(panel, "Xem chi tiết hồ sơ");
        check(!xem.isEnabled(), "Chưa chọn hồ sơ không bật xem chi tiết");
        bang.getRowSorter().toggleSortOrder(0);
        bang.setRowSelectionInterval(0, 0);
        xem.doClick();
        check(daMo.get() == hoSoKhac, "Xem đúng hồ sơ sau khi sắp xếp theo cột");
        mau.setRowCount(0);
        check(!xem.isEnabled(), "Xóa/chuyển dữ liệu không giữ lựa chọn chi tiết cũ");
        mau.addRow(new Object[] {"HS001", "51A-12345", "Khách kiểm thử", "05/12/2026 09:00",
                "Chờ kiểm tra", "Chưa phân công", "0/0", "—"});
        for (int rong : new int[] {1000, 1200}) {
            panel.setSize(rong, 700);
            boTri(panel);
            Rectangle viTriLoc = SwingUtilities.convertRectangle(thanhLoc.getParent(), thanhLoc.getBounds(), panel);
            Rectangle viTriTrang = SwingUtilities.convertRectangle(trang.getParent(), trang.getBounds(), panel);
            check(viTriLoc.y + viTriLoc.height < viTriTrang.y
                            && viTriTrang.y + viTriTrang.height <= panel.getHeight(),
                    "Thanh lọc và phân trang nằm đúng trong màn " + rong + "x700");
            BufferedImage anh = new BufferedImage(rong, 700, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = anh.createGraphics();
            try { panel.printAll(g); } finally { g.dispose(); }
            ImageIO.write(anh, "png", new File("/tmp/garage-reception-layout-" + rong + ".png"));
        }
    }

    private static void boTri(Container root) {
        root.doLayout();
        for (Component c : root.getComponents()) {
            if (c instanceof Container con) boTri(con);
        }
    }

    private static Object doc(Object panel, String ten) throws ReflectiveOperationException {
        Field f = HoSoLeTanPanel.class.getDeclaredField(ten);
        f.setAccessible(true);
        return f.get(panel);
    }

    private static void gan(Object panel, String ten, Object giaTri) throws ReflectiveOperationException {
        Field f = HoSoLeTanPanel.class.getDeclaredField(ten);
        f.setAccessible(true);
        f.set(panel, giaTri);
    }

    private static JButton nut(Container root, String ten) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && ten.equals(b.getText())) return b;
            if (c instanceof Container con) {
                JButton b = nut(con, ten);
                if (b != null) return b;
            }
        }
        return null;
    }

    private static boolean coNut(Container root, String ten) { return nut(root, ten) != null; }

    private static void check(boolean dung, String ten) {
        if (!dung) throw new AssertionError(ten);
        System.out.println("PASS: " + ten);
    }
}