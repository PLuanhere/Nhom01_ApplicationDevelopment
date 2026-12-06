import entity.HoSoLeTan;
import entity.KhachHang;
import entity.PhieuTiepNhan;
import entity.ThongTinGarage;
import entity.Xe;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.io.File;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import ui.component.ThemeFlatLaf;
import ui.screen.letan.HoSoLeTanPanel;
import ui.screen.letan.XemInPhieuTiepNhanPanel;

/** Kiểm tra bản giao khách và render trang in, không DB hoặc máy in vật lý. */
public final class ReceptionPrintSmoke {
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        AtomicReference<Printable> banIn = new AtomicReference<>();
        AtomicReference<Printable> banInNgan = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                ThemeFlatLaf.caiDat();
                KhachHang khach = new KhachHang("KH001", "Nguyễn <An> & Bình", "0900123456");
                Xe xe = new Xe("XE001", khach, "51A-12345", "Toyota", "Vios");
                PhieuTiepNhan phieu = new PhieuTiepNhan("TN001", xe, 12345,
                        "Trầy cửa trái\nKính nguyên vẹn", "1 chìa khóa & túi <đồ>",
                        "Kiểm tra phanh\n" + "Mô tả yêu cầu dài để kiểm tra phân trang. ".repeat(400),
                        LocalDateTime.of(2026, 12, 6, 9, 30), null, "", null);
                HoSoLeTan hoSo = new HoSoLeTan(phieu, "CHO_KIEM_TRA", null, 0, 0, false);
                boolean[] daQuayLai = {false};
                XemInPhieuTiepNhanPanel panel = new XemInPhieuTiepNhanPanel(hoSo,
                        new ThongTinGarage(1, "Garage kiểm thử", "Địa chỉ kiểm thử", "0281234567"),
                        () -> daQuayLai[0] = true);
                check(nut(panel, "Đóng") == null && nut(panel, "Quay lại") != null,
                        "Page dùng Quay lại giống hóa đơn, không dùng Đóng dialog");
                nut(panel, "Quay lại").doClick();
                check(daQuayLai[0], "Quay lại đúng màn nguồn qua callback");
                panel.setSize(1000, 700);
                panel.doLayout();
                check(nut(panel, "In phiếu tiếp nhận").getParent().getY() > 0,
                        "Nút in nằm cuối page như hóa đơn");
                JEditorPane vanBan = (JEditorPane) doc(panel, XemInPhieuTiepNhanPanel.class, "txtPhieu");
                String noiDung = vanBan.getDocument().getText(0, vanBan.getDocument().getLength());
                check(!vanBan.isEditable(), "Xem trước chỉ đọc");
                for (String giaTri : new String[] {"PHIẾU TIẾP NHẬN XE", "BẢN GIAO KHÁCH HÀNG", "TN001",
                        "06/12/2026 09:30", "Nguyễn <An> & Bình", "0900123456", "51A-12345", "12345",
                        "1 chìa khóa & túi <đồ>", "Trầy cửa trái", "Kính nguyên vẹn", "Kiểm tra phanh",
                        "GARAGE TIẾP NHẬN", "không phải hóa đơn"}) {
                    check(noiDung.contains(giaTri), "Phiếu chứa đúng: " + giaTri);
                }
                check(noiDung.contains("Garage kiểm thử") && noiDung.contains("0281234567"),
                        "Thông tin garage lấy từ cấu hình");
                banIn.set(panel.taoBanIn());
                PhieuTiepNhan phieuNgan = new PhieuTiepNhan("PTN-LHD-CL-02", xe, 17200,
                        "Động cơ rung nhẹ khi chạy không tải", "Bộ sạc điện thoại", "Thay bugi đánh lửa",
                        LocalDateTime.of(2026, 12, 5, 12, 45), null, "", null);
                banInNgan.set(new XemInPhieuTiepNhanPanel(
                        new HoSoLeTan(phieuNgan, "CHO_KIEM_TRA", null, 0, 0, false),
                        new ThongTinGarage(1, "Garage Ô Tô Đức Dũng",
                                "12 Nguyễn Văn Bảo, Phường 4, Quận Gò Vấp, TP. Hồ Chí Minh", "02838940390"),
                        () -> { }).taoBanIn());
                javax.swing.JScrollPane cuon = (javax.swing.JScrollPane) doc(panel,
                        XemInPhieuTiepNhanPanel.class, "scrPhieu");
                for (int[] kichThuoc : new int[][] {{1000, 700}, {1600, 1000}, {760, 600}}) {
                    panel.setSize(kichThuoc[0], kichThuoc[1]);
                    sapXep(panel);
                    check(cuon.getWidth() <= 860 && cuon.getHeight() <= 600,
                            "Khung gọn không vượt 860x600 ở " + kichThuoc[0]);
                    check(cuon.getX() >= 0 && cuon.getX() + cuon.getWidth() <= cuon.getParent().getWidth(),
                            "Khung nằm trong vùng xem, không tràn ngang");
                    check(cuon.getHorizontalScrollBarPolicy() == javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_NEVER,
                            "Không có thanh cuộn ngang");
                    check(cuon.getVerticalScrollBar().isVisible(), "Phiếu dài có cuộn trong khung");
                    check(cuon.getViewport().getViewSize().height > cuon.getViewport().getExtentSize().height,
                            "Nội dung dài không bị cắt mất, viewport cuộn được");
                }
                panel.setSize(1000, 700);
                sapXep(panel);
                BufferedImage xemTruoc = new BufferedImage(1000, 700, BufferedImage.TYPE_INT_RGB);
                Graphics2D gx = xemTruoc.createGraphics();
                try { panel.printAll(gx); } finally { gx.dispose(); }
                ImageIO.write(xemTruoc, "png", new File("/tmp/garage-reception-preview.png"));

                XemInPhieuTiepNhanPanel thieu = new XemInPhieuTiepNhanPanel(
                        new HoSoLeTan(new PhieuTiepNhan("TN002", xe, 0, null, null, null,
                                null, null, "", null), "CHO_KIEM_TRA", null, 0, 0, false), null, () -> { });
                check(thieu.taoBanIn() != null, "Dữ liệu tùy chọn trống không gây lỗi");

                HoSoLeTanPanel ds = new HoSoLeTanPanel(() -> { }, h -> { });
                JTable bang = (JTable) doc(ds, HoSoLeTanPanel.class, "tbl");
                JButton in = nut(ds, "In phiếu tiếp nhận");
                check(in != null && !in.isEnabled(), "Chưa chọn hồ sơ không được in");
                Field danhSach = HoSoLeTanPanel.class.getDeclaredField("danhSach");
                danhSach.setAccessible(true);
                danhSach.set(ds, List.of(hoSo, new HoSoLeTan(phieu, "DA_HUY", null, 0, 0, false)));
                DefaultTableModel mau = (DefaultTableModel) bang.getModel();
                mau.addRow(new Object[] {"TN002"});
                mau.addRow(new Object[] {"TN001"});
                bang.getRowSorter().toggleSortOrder(0);
                bang.setRowSelectionInterval(0, 0);
                check(!in.isEnabled(), "Sau khi sắp xếp: hồ sơ đã hủy không được in");
                bang.setRowSelectionInterval(1, 1);
                check(in.isEnabled(), "Sau khi sắp xếp: hồ sơ hợp lệ được in");
                AtomicReference<HoSoLeTan> duocMo = new AtomicReference<>();
                ds.datSuKienInPhieu((h, nutMo) -> duocMo.set(h));
                in.doClick();
                check(duocMo.get() == hoSo, "Mở page đúng hồ sơ sau sắp xếp, không mở dialog");
                check(bang.getSelectedRow() == 1, "Mở page giữ nguyên dòng đang chọn");
                mau.setRowCount(0);
                check(!in.isEnabled(), "Tải lại bảng xóa lựa chọn in cũ");
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });
        Paper giay = new Paper();
        giay.setSize(595, 842);
        giay.setImageableArea(36, 36, 523, 770);
        PageFormat trang = new PageFormat();
        trang.setPaper(giay);
        BufferedImage ngan = new BufferedImage(595, 842, BufferedImage.TYPE_INT_RGB);
        Graphics2D gn = ngan.createGraphics();
        try {
            gn.setColor(java.awt.Color.WHITE);
            gn.fillRect(0, 0, 595, 842);
            check(banInNgan.get().print(gn, trang, 0) == Printable.PAGE_EXISTS,
                    "Phiếu thông thường render được trên A4");
            check(banInNgan.get().print(gn, trang, 1) == Printable.NO_SUCH_PAGE,
                    "Phiếu thông thường gọn trong một trang A4, không phóng lớn gây sang trang");
        } finally { gn.dispose(); }
        ImageIO.write(ngan, "png", new File("/tmp/garage-reception-print-short.png"));
        int soCanhNgang = 0;
        int soCanhDoc = 0;
        int mauVien = ThemeFlatLaf.MAU_VIEN.getRGB();
        for (int y = 100; y < 300; y++) {
            int dem = 0;
            for (int x = 40; x < 555; x++) if (ngan.getRGB(x, y) == mauVien) dem++;
            if (dem > 400) soCanhNgang++;
        }
        for (int x = 40; x < 555; x++) {
            int dem = 0;
            for (int y = 100; y < 300; y++) if (ngan.getRGB(x, y) == mauVien) dem++;
            if (dem > 100) soCanhDoc++;
        }
        check(soCanhNgang >= 2 && soCanhDoc >= 2,
                "Bản in A4 giữ đủ viền trên/dưới/trái/phải sau khi thu tỷ lệ");
        int soTrang = 0;
        for (int i = 0; i < 100; i++) {
            BufferedImage anh = new BufferedImage(595, 842, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = anh.createGraphics();
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, 595, 842);
            int ketQua;
            try { ketQua = banIn.get().print(g, trang, i); } finally { g.dispose(); }
            if (ketQua == Printable.NO_SUCH_PAGE) break;
            soTrang++;
            if (i == 0) ImageIO.write(anh, "png", new File("/tmp/garage-reception-print-first.png"));
        }
        check(soTrang > 1 && soTrang < 100, "Phiếu dài tự phân trang và kết thúc đúng (" + soTrang + " trang)");
    }

    private static Object doc(Object root, Class<?> lop, String ten) throws Exception {
        Field f = lop.getDeclaredField(ten);
        f.setAccessible(true);
        return f.get(root);
    }

    private static void sapXep(Container root) {
        root.doLayout();
        for (Component c : root.getComponents()) if (c instanceof Container con) sapXep(con);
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

    private static void check(boolean dung, String ten) {
        if (!dung) throw new AssertionError(ten);
        System.out.println("PASS: " + ten);
    }
}