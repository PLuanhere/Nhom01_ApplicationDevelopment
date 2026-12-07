import dao.HoaDonDAO.HoaDonTomTat;
import entity.DuLieuChiTietHoaDon;
import entity.ThongTinGarage;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Font;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import utils.BanInHoaDon;
import utils.DinhDangUtil;
import ui.component.ThemeFlatLaf;

/** Không DB, không PrinterJob: render vào Graphics2D và kiểm tra phân trang/snapshot. */
public final class InvoicePrintLayoutSmoke {
    private static int soCa;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        for (int soDong : new int[] {0, 1, 40, 100}) {
            for (int huong : new int[] {PageFormat.PORTRAIT, PageFormat.LANDSCAPE}) {
                kiemTraHoaDon(soDong, huong, false);
            }
            kiemTraHoaDon(soDong, PageFormat.PORTRAIT, true);
        }
        kiemTraSnapshot();
        kiemTraSoLeVaDoiKhoGiay();
        kiemTraCanCot();
        kiemTraPhongCachChungTu();
        kiemTraTongCongGon();
        kiemTraLoi();
        System.out.println("PASS InvoicePrintLayoutSmoke: " + soCa
                + " ca; 0/1/40/100 dòng, A4 dọc/ngang, bill80, wrap, tổng, snapshot, lỗi khổ giấy.");
    }

    private static void kiemTraHoaDon(int soDong, int huong, boolean bill80) throws Exception {
        List<DuLieuChiTietHoaDon> cacDong = taoDong(soDong);
        boolean mienThu = soDong <= 1;
        long tong = mienThu ? 0 : 9876543210L; // Cố ý khác tổng dòng: phải giữ tổng chốt.
        HoaDonTomTat hoaDon = hoaDon(cacDong, mienThu ? "MIEN_THU" : "BO_SUNG", tong);
        ThongTinGarage garage = new ThongTinGarage(1,
                "Garage kiểm thử tên dài để xuống dòng " + "chuyên sửa chữa ".repeat(3),
                "Địa chỉ dòng một\nĐịaChỉKhôngCóKhoảngTrắng".repeat(2), "0281234567");
        BanInHoaDon banIn = new BanInHoaDon(hoaDon, garage, bill80);
        PageFormat giay = bill80 ? banIn.taoDinhDangBill() : a4(huong);
        if (bill80) {
            gan(giay.getWidth(), 80 * 72 / 25.4, "Giấy rộng 80mm");
            gan(giay.getImageableX(), 4 * 72 / 25.4, "Lề trái 4mm");
            gan(giay.getImageableY(), 4 * 72 / 25.4, "Lề trên 4mm");
            gan(giay.getWidth() - giay.getImageableX() - giay.getImageableWidth(), 4 * 72 / 25.4, "Lề phải");
            gan(giay.getHeight() - giay.getImageableY() - giay.getImageableHeight(), 4 * 72 / 25.4, "Lề dưới");
        }
        int soTrang = banIn.demSoTrang(giay);
        check(soTrang >= 1, "Ít nhất một trang");
        if (bill80) check(soTrang == 1, "Bill tự cao đúng một trang");
        if (!bill80 && soDong >= 40) check(soTrang > 1, "A4 nhiều dòng phải phân trang");
        StringBuilder tatCa = new StringBuilder();
        for (int trang = 0; trang < soTrang; trang++) {
            String text = banIn.layNoiDungTrang(giay, trang);
            check(text.contains("Mã hóa đơn: HD-TEST"), "Lặp mã hóa đơn");
            check(text.contains("Garage kiểm thử"), "Lặp header");
            check(text.contains("Trạng thái: " + (mienThu ? "Miễn thu 0 đ" : "Đã thanh toán")), "Trạng thái");
            check(text.contains("TỔNG THANH TOÁN:") == (trang == soTrang - 1), "Tổng chỉ trang cuối");
            check(text.contains("Ghi chú:") == (trang == soTrang - 1), "Ghi chú chỉ trang cuối");
            if (!bill80) check(text.contains("HẠNG MỤC | ĐVT | SL | ĐƠN GIÁ | THÀNH TIỀN"), "Lặp tiêu đề cột");
            else check(!text.contains("STT | HẠNG MỤC"), "Bill không thu nhỏ bảng A4");
            tatCa.append(text).append('\n');
            kiemTraRender(banIn, giay, trang);
        }
        String text = tatCa.toString();
        check(text.contains("TỔNG THANH TOÁN: " + DinhDangUtil.dinhDangTien(tong)), "Giữ nguyên tổng");
        check(text.contains("Ghi chú: Dòng ghi chú một\nDòng ghi chú hai"), "Giữ newline ghi chú");
        if (!mienThu) check(text.contains("Hóa đơn bổ sung") && text.contains("Hóa đơn gốc: HD-GOC"), "Bổ sung");
        else check(text.contains(bill80 ? "Hóa đơn miễn thu 0 đ" : "Trạng thái: Miễn thu 0 đ"), "Miễn thu");
        if (soDong == 0) check(text.contains("Không có dòng chi tiết"), "Hóa đơn rỗng");
        for (int i = 0; i < soDong; i++) {
            String dau = "[HANG-" + i + "]";
            check(dem(text, dau) == 1, "Không mất/trùng hàng " + i);
            String trangChua = "";
            for (int p = 0; p < soTrang; p++) {
                String noiDung = banIn.layNoiDungTrang(giay, p);
                if (noiDung.contains(dau)) trangChua = noiDung;
            }
            check(trangChua.contains("[HET-" + i + "]"), "Không cắt hàng qua trang");
        }
        if (soDong > 0) check(text.contains("1,25"), "Số lượng lẻ");
        check(banIn.print(null, giay, -1) == Printable.NO_SUCH_PAGE, "Trang âm");
        check(banIn.print(null, giay, soTrang) == Printable.NO_SUCH_PAGE, "Trang cuối + 1");
        check(banIn.layNoiDungTrang(giay, -1).isEmpty() && banIn.layNoiDungTrang(giay, soTrang).isEmpty(), "Text ngoài phạm vi");
        System.out.println("PASS layout: rows=" + soDong + ", mode="
                + (bill80 ? "bill80" : huong == PageFormat.PORTRAIT ? "A4 portrait" : "A4 landscape") + ", pages=" + soTrang);
        soCa++;
    }

    private static void kiemTraRender(BanInHoaDon banIn, PageFormat giay, int trang) throws Exception {
        int rong = (int) Math.ceil(giay.getWidth());
        int cao = (int) Math.ceil(giay.getHeight());
        BufferedImage anh = new BufferedImage(rong, cao, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = anh.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, rong, cao);
            check(banIn.print(g, giay, trang) == Printable.PAGE_EXISTS, "Render Graphics2D");
        } finally { g.dispose(); }
        int coMuc = 0;
        for (int y = 0; y < cao; y++) {
            for (int x = 0; x < rong; x++) {
                if (anh.getRGB(x, y) != Color.WHITE.getRGB()) {
                    coMuc++;
                    check(x >= Math.floor(giay.getImageableX()) && y >= Math.floor(giay.getImageableY())
                            && x < Math.ceil(giay.getImageableX() + giay.getImageableWidth())
                            && y < Math.ceil(giay.getImageableY() + giay.getImageableHeight()), "Không tràn lề");
                }
            }
        }
        check(coMuc > 100, "Có nội dung được vẽ");
    }

    private static void kiemTraSnapshot() {
        List<DuLieuChiTietHoaDon> cacDong = taoDong(1);
        ThongTinGarage garage = new ThongTinGarage(1, "Tên ban đầu", "Địa chỉ ban đầu", "0281234567");
        BanInHoaDon banIn = new BanInHoaDon(hoaDon(cacDong, "CHINH", 123), garage, false);
        PageFormat giay = a4(PageFormat.PORTRAIT);
        String truoc = banIn.layNoiDungTrang(giay, 0);
        cacDong.clear();
        garage.setTenGarage("Đã sửa");
        garage.setDiaChi("Đã sửa");
        garage.setSoDienThoai("Đã sửa");
        check(truoc.equals(banIn.layNoiDungTrang(giay, 0)), "Snapshot độc lập nguồn mutable");
        soCa++;
    }

    private static void kiemTraLoi() {
        BanInHoaDon banIn = new BanInHoaDon(hoaDon(taoDong(1), "CHINH", 1), null, false);
        phaiLoi(() -> banIn.demSoTrang(null), "Giấy null");
        phaiLoi(() -> banIn.demSoTrang(giay(100, 842)), "Giấy hẹp");
        phaiLoi(() -> banIn.demSoTrang(giay(595, 100)), "Giấy thấp");
        phaiLoi(() -> banIn.demSoTrang(giay(595, 0)), "Chiều cao 0");
        List<DuLieuChiTietHoaDon> quaCao = List.of(new DuLieuChiTietHoaDon("X", null, "Quá cao\n".repeat(1200), "cái", 1, 1));
        BanInHoaDon a4 = new BanInHoaDon(hoaDon(quaCao, "CHINH", 1), null, false);
        phaiLoi(() -> a4.demSoTrang(a4(PageFormat.PORTRAIT)), "Hàng A4 quá cao");
        BanInHoaDon bill = new BanInHoaDon(hoaDon(quaCao, "CHINH", 1), null, true);
        phaiLoi(bill::taoDinhDangBill, "Hàng bill quá cao");
        BanInHoaDon billNhieuDong = new BanInHoaDon(hoaDon(taoDong(40), "CHINH", 1), null, true);
        phaiLoi(() -> billNhieuDong.demSoTrang(giay(227, 600)), "Bill thiếu chiều cao");
        ThongTinGarage dai = new ThongTinGarage(1, "Header\n".repeat(200), "", "");
        phaiLoi(() -> new BanInHoaDon(hoaDon(taoDong(0), "CHINH", 0), dai, false)
                .demSoTrang(a4(PageFormat.PORTRAIT)), "Header quá cao");
        soCa++;
    }

    /** Kiểm tra tọa độ vector thực của từng dòng, không suy từ biểu diễn text. */
    private static void kiemTraCanCot() throws Exception {
        BanInHoaDon banIn = new BanInHoaDon(hoaDon(taoDong(0), "CHINH", 0), null, false);
        Method taoDong = BanInHoaDon.class.getDeclaredMethod("taoDongBang", String[].class, Font.class, double.class);
        taoDong.setAccessible(true);
        String[] giaTri = {"1", "Tên", "lít", "1,125", "12345678901234567890\n10 đ", "20 đ"};
        Object dong = taoDong.invoke(banIn, giaTri, ThemeFlatLaf.FONT_CHU_THUONG.deriveFont(10f), 523.0);
        Field cacChu = dong.getClass().getDeclaredField("cacChu");
        cacChu.setAccessible(true);
        double[] tyLe = {0.06, 0.34, 0.10, 0.10, 0.19, 0.21};
        int soDongGia = 0;
        for (Object chu : (List<?>) cacChu.get(dong)) {
            Field toaDo = chu.getClass().getDeclaredField("x");
            Field layoutField = chu.getClass().getDeclaredField("layout");
            toaDo.setAccessible(true);
            layoutField.setAccessible(true);
            double x = toaDo.getDouble(chu);
            double rongChu = ((TextLayout) layoutField.get(chu)).getVisibleAdvance();
            double trai = 0;
            for (int i = 0; i < tyLe.length; i++) {
                double rong = 523 * tyLe[i];
                if (x >= trai && x < trai + rong) {
                    check(x >= trai + 4 - 0.01 && x + rongChu <= trai + rong - 4 + 0.01, "Giữ padding mỗi cột");
                    if (i >= 3) gan(x + rongChu, trai + rong - 4, "Căn phải cột số " + i);
                    else if (i == 0 || i == 2) gan(x + rongChu / 2, trai + rong / 2, "Căn giữa STT/ĐVT");
                    else gan(x, trai + 4, "Tên căn trái");
                    if (i == 4) soDongGia++;
                    break;
                }
                trai += rong;
            }
        }
        check(soDongGia > 2, "Giá dài và newline thực sự wrap nhiều dòng");
        soCa++;
    }

    private static void kiemTraSoLeVaDoiKhoGiay() throws Exception {
        List<DuLieuChiTietHoaDon> cacDong = new ArrayList<>(taoDong(40));
        cacDong.add(new DuLieuChiTietHoaDon("LE", null, "Số lượng lẻ chính xác", "lít", 0.12, 0));
        BanInHoaDon banIn = new BanInHoaDon(hoaDon(cacDong, "CHINH", 12345), null, false);
        PageFormat doc = a4(PageFormat.PORTRAIT);
        Paper paper = doc.getPaper();
        paper.setImageableArea(36, 36, paper.getWidth() - 72, paper.getHeight() - 72);
        doc.setPaper(paper);
        PageFormat ngang = (PageFormat) doc.clone();
        ngang.setOrientation(PageFormat.LANDSCAPE);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < banIn.demSoTrang(doc); i++) text.append(banIn.layNoiDungTrang(doc, i));
        check(text.toString().contains("0,12"), "Giữ đúng số lẻ DECIMAL(10,2) đã lưu trên chứng từ");
        int soTrangDoc = banIn.demSoTrang(doc);
        kiemTraRender(banIn, ngang, 0);
        check(banIn.demSoTrang(doc) == soTrangDoc, "Đổi khổ giấy tính lại layout đúng");
        kiemTraRender(banIn, doc, soTrangDoc - 1);
        soCa++;
    }

    /** Khóa bố cục cũ: header hai cột, thẻ thông tin, badge và tổng cộng xanh căn phải. */
    private static void kiemTraPhongCachChungTu() throws Exception {
        for (String trangThai : new String[] {"CHO_THANH_TOAN", "DA_THANH_TOAN", "MIEN_THU_0D"}) {
            for (boolean bill : new boolean[] {false, true}) {
                HoaDonTomTat hoaDon = new HoaDonTomTat("HD-00125", "SC-00125", null,
                        "Nguyễn Văn An", "0900123456", "51A-12345", "Toyota Vios", "CHINH", trangThai,
                        "Lễ tân", LocalDateTime.of(2026, 12, 7, 10, 0), "Bảo hành theo hạng mục đã thực hiện.",
                        850000, List.of(
                                new DuLieuChiTietHoaDon("CT1", null, "Bảo dưỡng điều hòa", "Lần", 1, 250000),
                                new DuLieuChiTietHoaDon("CT2", null, "Thay dầu động cơ", "lít", 4, 150000)));
                BanInHoaDon banIn = new BanInHoaDon(hoaDon,
                        new ThongTinGarage(1, "GARAGE Ô TÔ ĐỨC DŨNG", "123 Nguyễn Văn Linh, TP. Hồ Chí Minh", "0281234567"), bill);
                PageFormat giay = bill ? banIn.taoDinhDangBill() : a4(PageFormat.PORTRAIT);
                double rong = giay.getImageableWidth();
                Method dauMethod = BanInHoaDon.class.getDeclaredMethod("taoDau", double.class);
                Method cuoiMethod = BanInHoaDon.class.getDeclaredMethod("taoCuoi", double.class);
                dauMethod.setAccessible(true);
                cuoiMethod.setAccessible(true);
                Object dau = dauMethod.invoke(banIn, rong);
                Object cuoi = cuoiMethod.invoke(banIn, rong);
                List<?> nen = (List<?>) docTruong(dau, "cacNen");
                check(nen.size() == (bill ? 2 : 3), "Có badge, thẻ thông tin và nền header bảng A4");
                Color mauBadge = "DA_THANH_TOAN".equals(trangThai) ? ThemeFlatLaf.MAU_CHINH_NHE
                        : "MIEN_THU_0D".equals(trangThai) ? ThemeFlatLaf.MAU_NEN_CHI_DOC : ThemeFlatLaf.MAU_CAM_NEN;
                check(nen.stream().anyMatch(n -> mauBadge.equals(docTruong(n, "mau"))), "Badge giữ màu trạng thái " + trangThai);
                List<?> chuDau = (List<?>) docTruong(dau, "cacChu");
                Object tieuDe = chuDau.stream().filter(c -> ThemeFlatLaf.MAU_CHINH.equals(docTruong(c, "mau")))
                        .findFirst().orElseThrow();
                check((double) docTruong(tieuDe, "x") > rong * (bill ? 0.05 : 0.5), "Tiêu đề A4 bên phải, bill căn giữa");
                if (!bill) {
                    gan((double) docTruong(chuDau.get(0), "x"), 4, "Garage giữ bên trái");
                    check((double) docTruong(tieuDe, "y") < 20, "Tiêu đề ngang hàng đầu garage");
                }
                List<?> chuCuoi = (List<?>) docTruong(cuoi, "cacChu");
                List<?> tong = chuCuoi.stream().filter(c -> ThemeFlatLaf.MAU_CHINH.equals(docTruong(c, "mau"))).toList();
                check(!tong.isEmpty(), "Tổng tiền màu xanh");
                for (Object chu : tong) {
                    TextLayout layout = (TextLayout) docTruong(chu, "layout");
                    gan((double) docTruong(chu, "x") + layout.getVisibleAdvance(), rong - 4, "Tổng tiền căn phải");
                }
                check(banIn.demSoTrang(giay) == 1, "Hóa đơn ngắn vừa một trang");
                kiemTraRender(banIn, giay, 0);
                if ("DA_THANH_TOAN".equals(trangThai)) {
                    int scale = 2;
                    BufferedImage anh = new BufferedImage((int) Math.ceil(giay.getWidth() * scale),
                            (int) Math.ceil(giay.getHeight() * scale), BufferedImage.TYPE_INT_RGB);
                    Graphics2D g = anh.createGraphics();
                    try {
                        g.setColor(Color.WHITE);
                        g.fillRect(0, 0, anh.getWidth(), anh.getHeight());
                        g.scale(scale, scale);
                        banIn.print(g, giay, 0);
                    } finally { g.dispose(); }
                    Path png = Files.createTempFile("invoice-restored-style-" + (bill ? "bill-" : "a4-"), ".png");
                    ImageIO.write(anh, "png", png.toFile());
                    System.out.println("PNG restored style: " + png);
                }
            }
        }
        System.out.println("PASS phong cách cũ: header, thẻ hai cột, badge 3 trạng thái, nền bảng, tổng cộng; A4/Bill");
        soCa++;
    }

    private static Object docTruong(Object doiTuong, String ten) {
        try {
            Field truong = doiTuong.getClass().getDeclaredField(ten);
            truong.setAccessible(true);
            return truong.get(doiTuong);
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }

    private static void kiemTraTongCongGon() throws Exception {
        for (double rong : new double[] {300, 420, 523, 770}) {
            for (long tongTien : new long[] {0, 850000, Long.MAX_VALUE}) {
                HoaDonTomTat goc = hoaDon(List.of(), "CHINH", tongTien);
                HoaDonTomTat hoaDon = new HoaDonTomTat(goc.maHoaDon(), goc.maPhieuSC(), null,
                        goc.tenKhachHang(), goc.soDienThoai(), goc.bienSo(), goc.tenXe(), goc.loaiHoaDon(),
                        goc.trangThai(), goc.nguoiLap(), goc.thoiDiemLap(), "  ", tongTien, goc.chiTiet());
                BanInHoaDon ban = new BanInHoaDon(hoaDon, null, false);
                Method cuoiMethod = BanInHoaDon.class.getDeclaredMethod("taoCuoi", double.class);
                cuoiMethod.setAccessible(true);
                Object cuoi = cuoiMethod.invoke(ban, rong);
                List<?> chu = (List<?>) docTruong(cuoi, "cacChu");
                Object tien = chu.get(chu.size() - 1);
                Object nhan = chu.get(chu.size() - 2);
                TextLayout layoutTien = (TextLayout) docTruong(tien, "layout");
                TextLayout layoutNhan = (TextLayout) docTruong(nhan, "layout");
                gan((double) docTruong(tien, "x") + layoutTien.getVisibleAdvance(), rong - 4, "Tiền thẳng mép cột thành tiền");
                if (layoutTien.getVisibleAdvance() + layoutNhan.getVisibleAdvance() + 20 <= rong - 8) {
                    gan((double) docTruong(tien, "x") - ((double) docTruong(nhan, "x") + layoutNhan.getVisibleAdvance()),
                            20, "Nhãn và tiền cách nhau 20 point, không chia theo tỷ lệ");
                    gan((double) docTruong(nhan, "y"), (double) docTruong(tien, "y"), "Nhãn và tiền chung baseline");
                } else {
                    gan((double) docTruong(nhan, "x") + layoutNhan.getVisibleAdvance(), rong - 4, "Giấy hẹp nhãn xuống bố cục hai dòng căn phải");
                    check((double) docTruong(nhan, "y") + layoutNhan.getDescent()
                            < (double) docTruong(tien, "y") - layoutTien.getAscent(), "Số cực lớn không chồng nhãn");
                }
                check((double) docTruong(nhan, "x") >= 4, "Tổng không tràn trái");
                for (int i = 0; i < chu.size() - 2; i++) {
                    Object snapshot = chu.get(i);
                    TextLayout layout = (TextLayout) docTruong(snapshot, "layout");
                    if (Math.abs((double) docTruong(snapshot, "y") - (double) docTruong(nhan, "y")) < 0.01) {
                        check((double) docTruong(snapshot, "x") + layout.getVisibleAdvance() + 16
                                <= (double) docTruong(nhan, "x"), "Snapshot và cụm tổng không chồng nhau");
                    } else check((double) docTruong(snapshot, "y") < (double) docTruong(nhan, "y"), "Giấy hẹp đưa snapshot lên trên");
                }
                if (rong == 523 && tongTien == 0) check(chu.size() == 3, "Mẫu 0 đ gọn đúng 3 nhãn một hàng");
                String text = (String) docTruong(cuoi, "noiDung");
                check(!text.contains("Ghi chú:") && !text.contains("Cảm ơn"), "A4 không thêm ghi chú trống hay lời cảm ơn");
                kiemTraRender(ban, giay(rong + 24, 842), 0);
            }
        }
        System.out.println("PASS tổng cộng gọn sát phải: 0 đ/850.000 đ/Long.MAX_VALUE, rộng 300/420/523/770, không chồng snapshot");
        soCa++;
    }

    private static List<DuLieuChiTietHoaDon> taoDong(int soDong) {
        List<DuLieuChiTietHoaDon> cacDong = new ArrayList<>();
        for (int i = 0; i < soDong; i++) {
            String ten = "[HANG-" + i + "] Bảo dưỡng động cơ";
            if (i == 0) ten += " tên rất dài\n" + "TuKhongCoKhoangTrang".repeat(6);
            ten += " [HET-" + i + "]";
            cacDong.add(new DuLieuChiTietHoaDon("CT" + i, null, ten,
                    i == 0 ? "lít\nDonViRatDaiKhongCoKhoangTrang" : "lần", 1.25,
                    i == 0 ? Long.MAX_VALUE / 2 : 125000)); // Giá lớn nhưng tích vẫn nằm trong long.
        }
        return cacDong;
    }

    private static HoaDonTomTat hoaDon(List<DuLieuChiTietHoaDon> cacDong, String loai, long tong) {
        return new HoaDonTomTat("HD-TEST", "SC-TEST", "BO_SUNG".equals(loai) ? "HD-GOC" : null,
                "Khách hàng kiểm thử", "0900123456", "51A-12345", "Xe kiểm thử", loai,
                "MIEN_THU".equals(loai) ? "MIEN_THU_0D" : "DA_THANH_TOAN", "Lễ tân",
                LocalDateTime.of(2026, 12, 6, 10, 0), "Dòng ghi chú một\nDòng ghi chú hai", tong, cacDong);
    }

    private static PageFormat a4(int huong) {
        PageFormat giay = giay(210 * 72 / 25.4, 297 * 72 / 25.4);
        giay.setOrientation(huong);
        return giay;
    }

    private static PageFormat giay(double rong, double cao) {
        Paper paper = new Paper();
        paper.setSize(rong, cao);
        paper.setImageableArea(12, 12, rong - 24, Math.max(0, cao - 24));
        PageFormat giay = new PageFormat();
        giay.setPaper(paper);
        return giay;
    }

    private static int dem(String text, String tu) {
        int dem = 0;
        for (int p = 0; (p = text.indexOf(tu, p)) >= 0; p += tu.length()) dem++;
        return dem;
    }

    private static void phaiLoi(Runnable viec, String ten) {
        try { viec.run(); }
        catch (IllegalArgumentException ex) {
            check(ex.getMessage().contains("Không thể bố trí bản in"), "Thông báo rõ: " + ten);
            return;
        }
        throw new AssertionError("Phải từ chối: " + ten);
    }

    private static void gan(double thucTe, double mongDoi, String ten) {
        check(Math.abs(thucTe - mongDoi) < 0.01, ten);
    }

    private static void check(boolean dung, String ten) {
        if (!dung) throw new AssertionError(ten);
    }
}