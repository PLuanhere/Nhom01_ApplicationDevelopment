import dao.HoaDonDAO;
import dao.HoaDonDAO.HoaDonTomTat;
import entity.DuLieuChiTietHoaDon;
import entity.LoaiDongHoaDon;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.lang.reflect.Method;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import ui.screen.letan.XemInHoaDonPanel;
import utils.BanInHoaDon;

/** No DB, no PrinterJob: invoice snapshots, rounded VAT, confirmation guard and read-only UI. */
public final class VatInvoiceSmoke {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        DuLieuChiTietHoaDon cong = dong("DV-1", 1, 100005, "8");
        DuLieuChiTietHoaDon pt = dong("PT-1", 1.25, 99999, "10");
        DuLieuChiTietHoaDon cu = dong("CU-1", 1, 500, "0");
        List<DuLieuChiTietHoaDon> ds = List.of(cong, pt, cu);
        HoaDonTomTat hd = new HoaDonTomTat("HD-VAT", "SC-VAT", null, "Test", "0900000000",
                "TEST", "Test", "CHINH", "CHO_THANH_TOAN", "Test", LocalDateTime.of(2026, 12, 7, 10, 0),
                "", 246004, ds);
        check(hd.tongTienTruocThue() == 225504, "sum rounded pre-tax lines");
        check(hd.tongTienVAT() == 20500, "sum rounded line VAT, mixed rates");
        check(cong.getThanhTien() == 108005, "service includes VAT exactly once");
        check(pt.getThanhTien() == 137499, "fractional part rounding");
        Method khop = HoaDonDAO.class.getDeclaredMethod("khopSnapshot", List.class, List.class);
        khop.setAccessible(true);
        HoaDonDAO dao = new HoaDonDAO();
        check((boolean) khop.invoke(dao, ds, List.of(dong("DV-1", 1, 100005, "8.00"), pt, cu)),
                "rate scale does not cause false stale preview");
        check(!(boolean) khop.invoke(dao, ds, List.of(dong("DV-1", 1, 100005, "10"), pt, cu)),
                "changed catalog VAT requires new confirmation");
        check(!(boolean) khop.invoke(dao, ds, List.of(cong, dong("PT-1", 1.5, 99999, "10"), cu)),
                "changed actual quantity requires new confirmation");
        check(!(boolean) khop.invoke(dao, ds, List.of(dong("DV-1", 1, 100006, "8"), pt, cu)),
                "changed pre-tax price requires new confirmation");
        check(!(boolean) khop.invoke(dao, ds, List.of(dong("DV-2", 1, 100005, "8"), pt, cu)),
                "changed source requires new confirmation");
        try {
            dao.lapHoaDonBoSung("SC", "NV", "test", "test", 100);
            throw new AssertionError("legacy aggregate must not guess VAT");
        } catch (SQLException ex) {
            check(ex.getMessage().contains("chọn dịch vụ/phụ tùng"), "legacy aggregate blocked before DB");
        }
        PageFormat a4 = new PageFormat();
        Paper paper = new Paper();
        paper.setSize(595, 842);
        paper.setImageableArea(36, 36, 523, 770);
        a4.setPaper(paper);
        BanInHoaDon ban = new BanInHoaDon(hd, null, false);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < ban.demSoTrang(a4); i++) text.append(ban.layNoiDungTrang(a4, i));
        check(text.toString().contains("VAT 8%:") && text.toString().contains("VAT 10%:")
                && text.toString().contains("VAT 0%:"), "mixed per-line VAT in print snapshot");
        check(text.toString().contains("Trước thuế:") && text.toString().contains("Tiền VAT:"), "print subtotals");
        check(text.toString().contains("TỔNG THANH TOÁN: " + utils.DinhDangUtil.dinhDangTien(246004)),
                "print inclusive total matches sum of rounded line totals");
        BufferedImage image = new BufferedImage(595, 842, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            check(ban.print(graphics, a4, 0) == Printable.PAGE_EXISTS, "mixed VAT vector rendering to image only");
        } finally {
            graphics.dispose();
        }
        SwingUtilities.invokeAndWait(() -> {
            XemInHoaDonPanel pnl = new XemInHoaDonPanel(null);
            pnl.hienThi(hd, null);
            check(noiDung(pnl).contains("VAT 8%:") && noiDung(pnl).contains("Tiền VAT:"), "read-only screen VAT");
        });
        kiemTraQuyenTruocKetNoi();
        System.out.println("PASS VatInvoiceSmoke: " + assertions + " assertions; no DB/PrinterJob");
    }

    private static void kiemTraQuyenTruocKetNoi() throws Exception {
        entity.TaiKhoan cu = session.SessionNguoiDung.getTaiKhoanHienTai();
        try {
            for (String vaiTro : new String[] {"", "QUAN_LY", "NHAN_VIEN_KIEM_TRA", "LE_TAN"}) {
                session.SessionNguoiDung.dangXuat();
                if (!vaiTro.isEmpty()) {
                    entity.TaiKhoan tk = new entity.TaiKhoan();
                    tk.setNhanVien(new entity.NhanVien("NV-SELF", "Test"));
                    tk.setVaiTro(vaiTro);
                    session.SessionNguoiDung.dangNhap(tk);
                }
                try {
                    new HoaDonDAO().lapHoaDonChinh("SC-TEST", "NV-OTHER", List.of());
                    throw new AssertionError("Main invoice must bind authenticated receptionist");
                } catch (IllegalArgumentException ex) {
                    check(ex.getMessage().contains("Lễ tân"), "invoice rejects wrong session before DB: " + vaiTro);
                }
                try {
                    new dao.ThanhToanDAO().thanhToanTienMat("HD-TEST", 100, "NV-OTHER");
                    throw new AssertionError("Payment must bind authenticated receptionist");
                } catch (IllegalArgumentException ex) {
                    check(ex.getMessage().contains("Lễ tân"), "payment rejects wrong session before DB: " + vaiTro);
                }
            }
        } finally {
            session.SessionNguoiDung.dangNhap(cu);
        }
    }

    private static DuLieuChiTietHoaDon dong(String ma, double sl, long gia, String vat) {
        return new DuLieuChiTietHoaDon(ma, LoaiDongHoaDon.PHAT_SINH, ma, "lần", sl, gia, entity.TinhTienVAT.docThueSuat(vat));
    }

    private static String noiDung(Component c) {
        String s = c instanceof JLabel l ? l.getText() : c instanceof JTextArea a ? a.getText() : "";
        if (c instanceof Container p) for (Component con : p.getComponents()) s += "\n" + noiDung(con);
        return s;
    }

    private static void check(boolean value, String message) {
        assertions++;
        if (!value) throw new AssertionError(message);
    }
}